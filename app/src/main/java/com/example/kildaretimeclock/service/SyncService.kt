package com.example.kildaretimeclock.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.IBinder
import android.util.Log
import com.example.kildaretimeclock.api.ApiService
import com.example.kildaretimeclock.employeeDao
import com.example.kildaretimeclock.functionDao
import com.example.kildaretimeclock.transDao
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlin.random.Random
import android.content.BroadcastReceiver
import android.provider.Settings
import androidx.appcompat.app.AlertDialog
import com.example.kildaretimeclock.MainActivity
import com.example.kildaretimeclock.entity.UploadInitRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.*
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class SyncService : Service() {
    private val TAG: String = "SyncService"
    private lateinit var timer: Timer
    private val handler: Handler = Handler()

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onCreate() {
        super.onCreate()
        logError("Service Started")
        timer = Timer()
        startSyncTimer()

        // Schedule device restart
        scheduleAppRestart()
    }

    override fun onDestroy() {
        super.onDestroy()
        logError("Service Stopped")
        timer.cancel()

        // Cancel the device restart alarm
        cancelAppRestart()
    }

    private fun scheduleAppRestart() {
        logError("App Restart Start")
        val alarmMgr = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val alarmIntent = Intent(this, AppRestartReceiver::class.java).let { intent ->
            PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        }

        logError("calender thing")

        val calendar: Calendar = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, 13)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
        }

        logError("alarm manager")

        // Schedule alarm for 6 AM every day
        alarmMgr.setRepeating(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            alarmIntent
        )

        logError("App Restart Finish")
    }

    private fun cancelAppRestart() {
        val alarmMgr = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val alarmIntent = Intent(this, AppRestartReceiver::class.java).let { intent ->
            PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        }
        alarmMgr.cancel(alarmIntent)
    }

    private fun startSyncTimer() {
        timer.scheduleAtFixedRate(object : TimerTask() {
            override fun run() {
                handler.post {
                    syncDataIfConnected()
                }
            }
        }, 0, SYNC_INTERVAL)
    }

    enum class UserChoice {
        CONTINUE, ABORT
    }

    private fun syncDataIfConnected() {
        if (isNetworkAvailable(applicationContext)) {
            MainScope().launch {
                try {
                    val retrofit = Retrofit.Builder()
                        .baseUrl("http://192.168.2.70/KildareAPI/api/")
                        .addConverterFactory(GsonConverterFactory.create())
                        .build()

                    val apiService = retrofit.create(ApiService::class.java)

                    val employeeResponse = apiService.getEmployees()
                    if (employeeResponse.isSuccessful && employeeResponse.code() == 200) {
                        val employeeList = employeeResponse.body()
                        if (!employeeList.isNullOrEmpty()) {
                            employeeList.forEach {
                                if (employeeDao.doesEmployeeExist(it.emplNo) == 0) {
                                    employeeDao.insertEmployee(it.emplNo, it.card, it.firstName, it.lastName, it.regDept, it.supervisor, it.category)
                                    logError("Employee inserted")
                                } else {
                                    employeeDao.updateEmployee(it.emplNo, it.card, it.firstName, it.lastName, it.regDept, it.supervisor, it.category)
                                    logError("Employee updated")
                                }
                            }
                        } else {
                            logError("101 - Null or empty response body")
                        }
                    } else {
                        logError("101 - API error (non 200 status)")
                    }

                    val functionResponse = apiService.getFunctions()
                    if (functionResponse.isSuccessful && functionResponse.code() == 200) {
                        val functionList = functionResponse.body()
                        if (!functionList.isNullOrEmpty()) {
                            functionList.forEach {
                                if (functionDao.doesFunctionExist(it.functionNo) == 0) {
                                    functionDao.insertFunction(it.functionNo, it.description, it.enabled, it.departmentNo)
                                    logError("Function inserted")
                                } else {
                                    functionDao.updateFunction(it.functionNo, it.description, it.enabled, it.departmentNo)
                                    logError("Function updated")
                                }
                            }
                        } else {
                            logError("102 - Null or empty response body")
                        }
                    } else {
                        logError("102 - API error (non 200 status)")
                    }

                    val transactions = transDao.getUnsentTransRecords()
                    val recordCount = transactions.size

                    // 2. Send Upload Count Record to DB
                    val deviceId = Settings.Secure.getString(applicationContext.contentResolver, Settings.Secure.ANDROID_ID)
                    val uploadId = withContext(Dispatchers.IO) {
                        val request = UploadInitRequest(recordCount, deviceId)
                        apiService.initializeUpload(request).execute().body()
                    }

                    if (uploadId == null) {
                        logError("103 - Upload ID is null.")
                        return@launch
                    }

                    // 3. Send all data with assigned upload ID
                    var uploadedCount = 0

                    for (transaction in transactions) {
                        try {
                            val response = withContext(Dispatchers.IO) {
                                apiService.insertTrans(transaction).execute()
                            }

                            when (response.code()) {
                                in 200..299, 409 -> { // Success or Already Exists
                                    try {
                                        withContext(Dispatchers.IO) {
                                            transDao.updateSentStatus(transaction.transID)
                                        }
                                        uploadedCount++
                                    } catch (dbException: Exception) {
                                        logError("103 - Database Update Error: ${dbException.message}")
                                    }
                                }
                                else -> {
                                    logError("103 - ${transaction.transID} - (non-success status: ${response.code()})")
                                }
                            }
                        } catch (e: IOException) {
                            logError("103 - Transaction Upload Error: ${e.message}")
                        }
                    }

                    // 4. Validate total count of records for upload ID with retry logic
                    val maxRetries = 3
                    var retryCount = 0
                    var validationSuccessful = false

                    while (retryCount < maxRetries && !validationSuccessful) {
                        try {
                            val validationResponse = withContext(Dispatchers.IO) {
                                apiService.validateUpload(uploadId, uploadedCount).execute()
                            }

                            if (validationResponse.isSuccessful) {
                                validationSuccessful = true
                            } else {
                                retryCount++
                                if (retryCount < maxRetries) {
                                    delay(5000) // 5 seconds
                                }
                            }
                        } catch (e: Exception) {
                            logError("Validation attempt $retryCount failed: ${e.message}")
                            retryCount++
                            if (retryCount < maxRetries) {
                                delay(5000) // 5 seconds
                            }
                        }
                    }

                    // 5. Mark upload as complete regardless of validation result
                    try {
                        withContext(Dispatchers.IO) {
                            apiService.markUploadComplete(uploadId).execute()
                        }
                        if (validationSuccessful) {
                            logError("Upload completed successfully after $retryCount retries")
                        } else {
                            logError("Upload marked as complete after $maxRetries failed validation attempts")
                        }
                    } catch (e: Exception) {
                        logError("Error marking upload as complete: ${e.message}")
                    }

                } catch (e: Exception) {
                    logError("Error Fell into catch: " + e.message)
                }
            }
        }
    }

    private fun logError(message: String) {
        Log.e(TAG, message)
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        val network = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(network)

        return capabilities != null &&
                (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) &&
                isInternetAccessible()
    }

    private fun isInternetAccessible(): Boolean {
        try {
            val command = "ping -c 1 google.com"
            return Runtime.getRuntime().exec(command).waitFor() == 0
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    companion object {
        private var SYNC_INTERVAL: Long = 150000 + Random.nextLong(1000, 3001) // 2.5 minutes in milliseconds plus a random offset so all devices don't sync at the same time
    }
}

class AppRestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val i = Intent(context, MainActivity::class.java)
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(i)
    }
}