package com.example.baism_cw_5

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

// --- Modele JSON (nazwy pól takie same jak na serwerze) ---
data class KeyRequest(val public_key: String)
data class StatusResponse(val status: String)
data class SecretResponse(val encrypted_secret: String)
data class MessageResponse(val ciphertext: String)

// --- Endpointy serwera FastAPI ---
interface CryptoApi {
    @POST("register-key")
    suspend fun registerKey(@Body body: KeyRequest): StatusResponse

    @GET("get-secret")
    suspend fun getSecret(): SecretResponse

    @GET("get-message")
    suspend fun getMessage(): MessageResponse
}

// 10.0.2.2 = localhost komputera widziany z emulatora
val api: CryptoApi = Retrofit.Builder()
    .baseUrl("http://10.0.2.2:8000/")
    .addConverterFactory(GsonConverterFactory.create())
    .build()
    .create(CryptoApi::class.java)
