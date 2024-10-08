package com.example.kildaretimeclock.dao

import androidx.room.Dao
import androidx.room.Query
import com.example.kildaretimeclock.entity.FunctionEntity

@Dao
interface FunctionDAO {
    @Query("SELECT * FROM Function")
    fun getAllFunctions(): List<FunctionEntity>

    @Query("INSERT INTO Function(FunctionNo, Description, Enabled, DepartmentNo) VALUES (:funcNo, :desc, :enabled, :deptNo)")
    fun insertFunction(funcNo: Int, desc: String, enabled: String, deptNo: Int)

    @Query("SELECT COUNT(*) FROM Function WHERE FunctionNo = :functionNo")
    fun doesFunctionExist(functionNo: Int): Int

    @Query("UPDATE Function SET Description = :desc, Enabled = :enabled, DepartmentNo = :deptNo WHERE FunctionNo = :funcNo")
    fun updateFunction(funcNo: Int, desc: String, enabled: String, deptNo: Int)
}