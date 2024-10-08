package com.example.kildaretimeclock.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.kildaretimeclock.dao.FunctionDAO
import com.example.kildaretimeclock.entity.FunctionEntity

@Database(entities = [FunctionEntity::class], version = 2, exportSchema = false)
abstract class FunctionDatabase : RoomDatabase() {
    abstract fun functionDao(): FunctionDAO
}