package com.example.kildaretimeclock

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.room.Room
import com.example.kildaretimeclock.common.Utils
import com.example.kildaretimeclock.dao.EmployeeDAO
import com.example.kildaretimeclock.dao.FunctionDAO
import com.example.kildaretimeclock.dao.TransDAO
import com.example.kildaretimeclock.database.EmployeeDatabase
import com.example.kildaretimeclock.database.FunctionDatabase
import com.example.kildaretimeclock.database.TransDatabase
import com.example.kildaretimeclock.databinding.ActivityMainBinding
import com.example.kildaretimeclock.entity.TransEntity
import com.example.kildaretimeclock.service.SyncService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

lateinit var employeeDao: EmployeeDAO
lateinit var functionDao: FunctionDAO
lateinit var transDao: TransDAO

var finishToMain: Boolean = false

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        var employeeDB: EmployeeDatabase
        var functionDB: FunctionDatabase
        var transDB: TransDatabase

        val binding = ActivityMainBinding.inflate(layoutInflater)
        val view = binding.root
        setContentView(view)

        startService(Intent(this, SyncService::class.java))

        Utils.setupActivityUI(this, binding)
        Toast.makeText(this, "Instantiating Databases, Please Wait a Moment", Toast.LENGTH_LONG).show()
        MainScope().launch {
            withContext(Dispatchers.Default) {
                employeeDB = instantiateEmployeeDatabase()
                employeeDao = employeeDB.employeeDao()

                functionDB = instantiateFunctionDatabase()
                functionDao = functionDB.functionDao()

                transDB = instantiateTransDatabase()
                transDao = transDB.transDao()
            }
            Toast.makeText(applicationContext, "Databases Successfully Instantiated", Toast.LENGTH_LONG).show()
        }

        binding.txtScanCard.requestFocus()

        binding.txtScanCard.setOnKeyListener(View.OnKeyListener { v, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_UP) {
                var text = binding.txtScanCard.text.toString()
                if (text.isNullOrEmpty() || text.isNullOrBlank()) {
                    Utils.showErrorBox(this, "ID Card Required!", "ID Card is required and cannot be left blank!")
                    binding.txtScanCard.setText("")
                    binding.txtScanCard.requestFocus()
                    return@OnKeyListener true
                }

                if (text.length <= 5 && !text.contains(":")) {
                    var intInput = text.toInt()
                    if (employeeDao.validateCardNo(intInput) == 0) {
                        Utils.showErrorBox(this, "Error", "Invalid card number, please try again!")
                        binding.txtScanCard.setText("")
                        binding.txtScanCard.requestFocus()
                        return@OnKeyListener true
                    } else {
                        binding.txtScanCard.setText("")
                        binding.txtScanCard.requestFocus()
                        val intent = Intent(this, ClockInOut::class.java)
                        intent.putExtra("cardNumber", intInput)
                        startActivity(intent)
                    }
                }

                if (text.contains(":")) {
                    var index = text.indexOf(':')
                    var input = text.substring(index + 1, text.length)
                    var intInput = input.toInt()
                    if (employeeDao.validateCardNo(intInput) == 0) {
                        Utils.showErrorBox(this, "Error", "Invalid card number, please try again!")
                        binding.txtScanCard.setText("")
                        binding.txtScanCard.requestFocus()
                        return@OnKeyListener true
                    } else {
                        binding.txtScanCard.setText("")
                        binding.txtScanCard.requestFocus()
                        val intent = Intent(this, ClockInOut::class.java)
                        intent.putExtra("cardNumber", intInput)
                        startActivity(intent)
                    }
                }

                if (text.length > 9) {
                    Utils.showErrorBox(this, "ID Card Required!", "ID Card is required and cannot be left blank!")
                    binding.txtScanCard.setText("")
                    binding.txtScanCard.requestFocus()
                    return@OnKeyListener true
                }

                return@OnKeyListener true
            }
            false
        })

        binding.btnAdminHidden.setOnClickListener {
            showPasswordDialog()
        }
    }

    private fun showPasswordDialog() {
        val passwordInput = EditText(this)
        AlertDialog.Builder(this)
            .setTitle("Enter Admin Password")
            .setView(passwordInput)
            .setPositiveButton("OK") { _, _ ->
                if (passwordInput.text.toString() == "70909") {
                    fetchAndDisplayData()
                } else {
                    Toast.makeText(this, "Incorrect password", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun fetchAndDisplayData() {
        MainScope().launch(Dispatchers.IO) {
            val records = transDao.getAllForDebug()
            withContext(Dispatchers.Main) {
                displayRecords(records)
            }
        }
    }

    private fun displayRecords(records: List<TransEntity>) {
        val recordsText = records.joinToString("\n") { record ->
            record.toString()
        }

        AlertDialog.Builder(this)
            .setTitle("Trans Records")
            .setMessage(recordsText)
            .setPositiveButton("OK", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        if (finishToMain)
            finishToMain = false
    }

    private fun instantiateEmployeeDatabase(): EmployeeDatabase{
        return Room.databaseBuilder(
            applicationContext,
            EmployeeDatabase::class.java, "employee"
        ).allowMainThreadQueries().fallbackToDestructiveMigration().build()
    }

    private fun instantiateFunctionDatabase(): FunctionDatabase{
        return Room.databaseBuilder(
            applicationContext,
            FunctionDatabase::class.java, "function"
        ).allowMainThreadQueries().fallbackToDestructiveMigration().build()
    }

    private fun instantiateTransDatabase(): TransDatabase{
        return Room.databaseBuilder(
            applicationContext,
            TransDatabase::class.java, "trans"
        ).allowMainThreadQueries().fallbackToDestructiveMigration().build()
    }
}