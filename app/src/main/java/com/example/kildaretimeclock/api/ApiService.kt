package com.example.kildaretimeclock.api

import com.example.kildaretimeclock.entity.EmployeeEntity
import com.example.kildaretimeclock.entity.FunctionEntity
import com.example.kildaretimeclock.entity.TransEntity
import com.example.kildaretimeclock.entity.UploadInitRequest
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface ApiService {
    @GET("getEmployees")
    suspend fun getEmployees(): Response<List<EmployeeEntity>>

    @GET("getFunctions")
    suspend fun getFunctions(): Response<List<FunctionEntity>>

    @POST("initializeUpload")
    fun initializeUpload(@Body request: UploadInitRequest): Call<Int>

    @POST("insertTrans")
    fun insertTrans(@Body info: TransEntity): Call<Void>

    @POST("validateUpload")
    fun validateUpload(@Query("uploadId") uploadId: Int, @Query("uploadedCount") uploadedCount: Int): Call<Void>

    @POST("markUploadIncomplete")
    fun markUploadIncomplete(@Query("uploadId") uploadId: Int): Call<Void>

    @POST("markUploadComplete")
    fun markUploadComplete(@Query("uploadId") uploadId: Int): Call<Void>
}