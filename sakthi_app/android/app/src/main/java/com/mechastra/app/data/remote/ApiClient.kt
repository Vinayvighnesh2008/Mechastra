package com.mechastra.app.data.remote

import com.mechastra.app.util.Constants
import com.mechastra.app.util.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

data class HealthProbeResult(
    val ok: Boolean,
    val summary: String,
    val latencyMs: Long = 0L
)

object ApiClient {

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    private val authInterceptor = Interceptor { chain ->
        val reqBuilder = chain.request().newBuilder()
        TokenManager.accessToken?.takeIf { it.isNotBlank() }?.let { token ->
            reqBuilder.addHeader("Authorization", "Bearer $token")
        }
        chain.proceed(reqBuilder.build())
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private var retrofit: Retrofit = buildRetrofit(Constants.BASE_URL)

    private fun buildRetrofit(baseUrl: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(Constants.normalizeServerUrl(baseUrl))
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    var service: MechastraApiService = retrofit.create(MechastraApiService::class.java)
        private set

    fun updateBaseUrl(newUrl: String) {
        val cleaned = Constants.normalizeServerUrl(newUrl)
        Constants.BASE_URL = cleaned
        retrofit = buildRetrofit(cleaned)
        service = retrofit.create(MechastraApiService::class.java)
    }

    suspend fun probeServerHealth(candidateUrl: String): HealthProbeResult = withContext(Dispatchers.IO) {
        val normalized = Constants.normalizeServerUrl(candidateUrl)
        val start = System.currentTimeMillis()
        try {
            val probeService = buildRetrofit(normalized).create(MechastraApiService::class.java)
            val res = probeService.healthCheck()
            val ms = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            if (res.isSuccessful && res.body() != null) {
                val body = res.body()!!
                val llm = body["llm_provider"]?.toString() ?: "db_rag"
                val dbType = body["database_backend"]?.toString() ?: "sqlite"
                HealthProbeResult(
                    ok = true,
                    summary = "ONLINE (${ms}ms) • LLM: $llm • DB: $dbType",
                    latencyMs = ms
                )
            } else {
                HealthProbeResult(false, "HTTP ${res.code()} from $normalized", ms)
            }
        } catch (e: Exception) {
            val ms = System.currentTimeMillis() - start
            HealthProbeResult(
                ok = false,
                summary = "Unreachable (${e.javaClass.simpleName}): ${e.message ?: "Connection failed"}",
                latencyMs = ms
            )
        }
    }

    fun getRootHostUrl(): String = Constants.BASE_URL.removeSuffix("api/v1/")
}
