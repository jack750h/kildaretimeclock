package com.example.kildaretimeclock

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.os.CountDownTimer
import com.example.kildaretimeclock.common.Utils
import com.example.kildaretimeclock.databinding.ActivityClockInOutBinding

class ClockInOut : AppCompatActivity() {
    private lateinit var countDownTimer: CountDownTimer
    private val timerDuration: Long = 30000 // 30 seconds
    private var timerRunning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityClockInOutBinding.inflate(layoutInflater)
        val view = binding.root
        setContentView(view)

        Utils.setupActivityUI(this, binding)

        val cardNo = intent.getIntExtra("cardNumber", -1)
        val functionNo = employeeDao.getEmployeeRegDept(cardNo)
        if (cardNo == -1 || functionNo == -1) { finish() }

        val emplName = employeeDao.getEmployeeName(cardNo)
        binding.txtWelcomeText.text = "Welcome, $emplName"

        startTimer()

        binding.btnClockIn.setOnClickListener {
            countDownTimer.cancel()
            timerRunning = false
            transDao.insertTransRecord(cardNo, Utils.getCurrentDateAsInt(), Utils.getCurrentTimeAsInt(), "IN", functionNo.toString(), Utils.getLocalIpAddress())
            Utils.showSuccessBox(this, "Success!", "You have been clocked IN!") {
                finish()
            }
        }

        binding.btnClockOut.setOnClickListener {
            countDownTimer.cancel()
            timerRunning = false
            transDao.insertTransRecord(cardNo, Utils.getCurrentDateAsInt(), Utils.getCurrentTimeAsInt(), "OUT", functionNo.toString(), Utils.getLocalIpAddress())
            Utils.showSuccessBox(this, "Success!", "You have been clocked OUT!") {
                finish()
            }
        }

        binding.btnSwitch.setOnClickListener {
            countDownTimer.cancel()
            timerRunning = false
            val intent = Intent(this, SupervisorPermission::class.java)
            intent.putExtra("cardNumber", cardNo)
            startActivity(intent)
        }

        binding.btnBack.setOnClickListener {
            countDownTimer.cancel()
            timerRunning = false
            finish()
        }
    }

    private fun startTimer() {
        if (timerRunning) {
            countDownTimer.cancel()
        }

        countDownTimer = object : CountDownTimer(timerDuration, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                // You can update UI here if needed
            }

            override fun onFinish() {
                autoClockOut()
            }
        }.start()

        timerRunning = true
    }

    private fun autoClockOut() {
        val cardNo = intent.getIntExtra("cardNumber", -1)
        val functionNo = employeeDao.getEmployeeRegDept(cardNo)

        if (cardNo != -1 && functionNo != -1) {
            transDao.insertTransRecord(cardNo, Utils.getCurrentDateAsInt(), Utils.getCurrentTimeAsInt(), "OUT", functionNo.toString(), Utils.getLocalIpAddress())
            Utils.showSuccessBox(this, "Auto Clock-Out", "You have been automatically clocked OUT due to inactivity.") {
                finish()
            }
        } else {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        if (finishToMain)
            finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (timerRunning) {
            countDownTimer.cancel()
            timerRunning = false
        }
    }
}