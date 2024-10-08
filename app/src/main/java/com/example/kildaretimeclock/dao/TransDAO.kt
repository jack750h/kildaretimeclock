package com.example.kildaretimeclock.dao

import androidx.room.Dao
import androidx.room.Query
import com.example.kildaretimeclock.entity.TransEntity

@Dao
interface TransDAO {
    @Query("SELECT * FROM Trans WHERE Sent = 0")
    fun getUnsentTransRecords(): List<TransEntity>

    @Query("INSERT INTO Trans(CardNo, Date, Time, Status, Msg, DeviceIP, Sent) VALUES (:cardNo, :date, :time, :status, :msg, :deviceIP, 0)")
    fun insertTransRecord(cardNo: Int, date: Int, time: Int, status: String, msg: String, deviceIP: String)

    @Query("UPDATE Trans SET Sent = 1 WHERE TransID = :transID")
    fun updateSentStatus(transID: Int)

    @Query("SELECT * FROM Trans WHERE Sent = 0")
    fun getAllForDebug(): List<TransEntity>
}