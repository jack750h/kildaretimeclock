package com.example.kildaretimeclock.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.kildaretimeclock.dao.EmployeeDAO
import com.example.kildaretimeclock.entity.EmployeeEntity

@Database(entities = [EmployeeEntity::class], version = 3, exportSchema = false)
abstract class EmployeeDatabase : RoomDatabase() {
    abstract fun employeeDao(): EmployeeDAO
}