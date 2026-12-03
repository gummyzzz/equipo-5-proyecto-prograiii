package com.example.equipo5cuidados.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    /** API MyHealthfinder v4 (área 2 · Plan de hábitos). */
    const val URL_MY_HEALTHFINDER = "https://odphp.health.gov/myhealthfinder/api/v4/"

    /** API CIMA AEMPS (área de medicamentos). */
    const val URL_CIMA = "https://cima.aemps.es/cima/rest/"

    private val clienteHttp: OkHttpClient by lazy {
        val registro = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        OkHttpClient.Builder()
            .addInterceptor(registro)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun crearRetrofit(urlBase: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(urlBase)
            .client(clienteHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    /** Servicio de MyHealthfinder (área 2): temas de salud preventiva en español. */
    val myHealthfinderApi: MyHealthfinderApiService by lazy {
        crearRetrofit(URL_MY_HEALTHFINDER).create(MyHealthfinderApiService::class.java)
    }

    /** Servicio de CIMA (área de medicamentos): información en español. */
    val cimaApi: CimaApiService by lazy {
        crearRetrofit(URL_CIMA).create(CimaApiService::class.java)
    }
}
