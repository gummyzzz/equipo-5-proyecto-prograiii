package com.example.equipo5cuidados.data.remote

import com.example.equipo5cuidados.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import com.example.equipo5cuidados.BuildConfig

/**
 * Punto único para crear los servicios de Retrofit de todas las áreas.
 *
 * - Hay una URL base por API (constantes `URL_…`).
 * - Hay un servicio `by lazy` por API: se crea la primera vez que se usa y después se reutiliza.
 * - Todas comparten el mismo [OkHttpClient]: registra en Logcat cada petición (nivel BODY)
 *   y espera como máximo 15 segundos.
 *
 * Para agregar una API nueva, ver `docs/BASE_COMPARTIDA.md`.
 */
object RetrofitClient {

    /** API MyHealthfinder v4 (área 2 · Plan de hábitos). */
    const val URL_MY_HEALTHFINDER = "https://odphp.health.gov/myhealthfinder/api/v4/"

    /** API Gemini Google (área 1). */
    const val URL_GEMINI = "https://generativelanguage.googleapis.com/"

    /** API CIMA AEMPS (área de medicamentos). */
    const val URL_CIMA = "https://cima.aemps.es/cima/rest/"

    /** Cliente HTTP compartido: registro de peticiones y tiempos de espera. */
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

    private fun crearRetrofit(urlBase: String, client: OkHttpClient = clienteHttp): Retrofit =
        Retrofit.Builder()
            .baseUrl(urlBase)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    /** Crea un [Retrofit] con la [urlBase] dada (Edge Functions de SQLite Cloud). */
    fun <T> servicioNube(clase: Class<T>): T = crearRetrofit(BuildConfig.SQLITECLOUD_URL).create(clase)

    // Aquí cada área agrega su servicio `by lazy`.
    /** Cliente HTTP específico para SQLite Cloud: incluye autenticación Bearer en los encabezados (añadido después del interceptor de registro para no filtrar la clave en Logcat). */
    private val clienteNube: OkHttpClient by lazy {
        clienteHttp.newBuilder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Authorization", "Bearer ${BuildConfig.SQLITECLOUD_API_KEY}")
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    /**
     * Crea un servicio Retrofit para SQLite Cloud utilizando [clienteNube] y [BuildConfig.SQLITECLOUD_URL].
     */
    fun <T> servicioNube(clase: Class<T>): T =
        crearRetrofit(BuildConfig.SQLITECLOUD_URL, clienteNube).create(clase)

    /** Servicio de MyHealthfinder (área 2): temas de salud preventiva en español. */
    val myHealthfinderApi: MyHealthfinderApiService by lazy {
        crearRetrofit(URL_MY_HEALTHFINDER).create(MyHealthfinderApiService::class.java)
    }

    /** Servicio de Gemini (área 1): IA generativa para resúmenes y términos médicos. */
    val geminiApi: GeminiApiService by lazy {
        crearRetrofit(URL_GEMINI).create(GeminiApiService::class.java)
    }

    /** Servicio de CIMA (área de medicamentos): información en español. */
    val cimaApi: CimaApiService by lazy {
        crearRetrofit(URL_CIMA).create(CimaApiService::class.java)
    }
}
