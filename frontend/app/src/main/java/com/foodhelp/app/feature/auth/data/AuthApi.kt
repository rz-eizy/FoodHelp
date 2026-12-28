package com.foodhelp.app.feature.auth.data

import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApi {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): AuthResponseDto

    @POST("api/auth/registro")
    suspend fun registro(@Body request: RegistroRequestDto): AuthResponseDto
}
