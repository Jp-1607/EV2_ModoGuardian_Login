package com.example.vicente_parrra.remote

import com.example.vicente_parrra.model.IndicadorUf
import retrofit2.http.GET

interface IndicadoresApi {
    @GET("api/uf")
    suspend fun uf(): IndicadorUf
}
