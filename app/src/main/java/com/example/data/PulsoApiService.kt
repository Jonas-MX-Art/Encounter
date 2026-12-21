package com.example.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Body
import java.util.concurrent.TimeUnit

data class ApiEndpointSpec(
    val method: String,
    val path: String,
    val summaryEs: String,
    val summaryEn: String,
    val authRequired: Boolean = true,
)

data class HealthResponse(
    val status: String? = null,
    val version: String? = null,
)

data class StripeSessionRequest(
    val tier: String,
    val userId: String,
)

data class StripeSessionResponse(
    val checkoutUrl: String? = null,
    val sessionId: String? = null,
)

interface PulsoRestApi {
    @GET("health")
    suspend fun health(@Header("Authorization") bearer: String? = null): Response<HealthResponse>

    @POST("v1/subscriptions/checkout")
    suspend fun createStripeCheckout(
        @Header("Authorization") bearer: String,
        @Body body: StripeSessionRequest,
    ): Response<StripeSessionResponse>
}

object PulsoApiClient {
    val endpoints = listOf(
        ApiEndpointSpec("GET", "/v1/profiles/nearby", "Lista perfiles cercanos filtrados por radio GPS", "List nearby profiles filtered by GPS radius"),
        ApiEndpointSpec("PATCH", "/v1/profiles/me", "Actualiza perfil, visibilidad y estado en línea", "Update profile, visibility, and online status"),
        ApiEndpointSpec("GET", "/v1/conversations", "Obtiene hilos cifrados E2EE del usuario", "List user E2EE encrypted threads"),
        ApiEndpointSpec("POST", "/v1/conversations/{id}/messages", "Envía mensaje cifrado AES-256-GCM", "Send AES-256-GCM encrypted message"),
        ApiEndpointSpec("POST", "/v1/rooms", "Crea sala de videollamada cifrada", "Create encrypted video room"),
        ApiEndpointSpec("POST", "/v1/subscriptions/checkout", "Inicia sesión de pago Stripe Checkout", "Create Stripe Checkout session"),
        ApiEndpointSpec("POST", "/v1/referrals/redeem", "Canjea código de referido y asigna días bonus", "Redeem referral code and award bonus days"),
        ApiEndpointSpec("POST", "/v1/backups", "Genera respaldo JSON con checksum SHA-256", "Create SHA-256 JSON backup snapshot"),
        ApiEndpointSpec("GET", "/v1/analytics/live", "Métricas en tiempo real y distribución de planes", "Real-time metrics and plan breakdown"),
        ApiEndpointSpec("PATCH", "/v1/admin/roles/{uid}", "Gestiona roles RBAC (USER/MOD/ADMIN)", "Manage RBAC roles (USER/MOD/ADMIN)"),
        ApiEndpointSpec("GET", "/v1/admin/audit-logs", "Consulta registro de auditoría inmutable", "Query immutable audit trail"),
        ApiEndpointSpec("GET", "/health", "Estado del servidor RESTful", "RESTful server health status", authRequired = false),
    )

    fun build(baseUrl: String): Result<PulsoRestApi> {
        val clean = baseUrl.trim().let { if (it.endsWith("/")) it else "$it/" }
        if (!clean.startsWith("https://")) {
            return Result.failure(IllegalArgumentException("Only HTTPS base URLs are permitted"))
        }
        return try {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(6, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()
            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val retrofit = Retrofit.Builder()
                .baseUrl(clean)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
            Result.success(retrofit.create(PulsoRestApi::class.java))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
