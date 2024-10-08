package com.example.kildaretimeclock.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.kildaretimeclock.dao.TransDAO
import com.example.kildaretimeclock.entity.TransEntity

@Database(entities = [TransEntity::class], version = 3, exportSchema = false)
abstract class TransDatabase : RoomDatabase() {
    abstract fun transDao(): TransDAO
}