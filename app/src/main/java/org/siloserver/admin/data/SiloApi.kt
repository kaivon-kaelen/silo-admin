package org.siloserver.admin.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

open class ApiException(
    val status: Int,
    message: String,
    val code: String? = null,
    val rawBody: String? = null,
) : Exception(message)

class SessionExpiredException(
    message: String = "Votre session a expiré. Reconnectez-vous.",
) : ApiException(401, message, "session_expired")

data class ApiResponse(
    val status: Int,
    val body: String?,
    val etag: String?,
    val headers: Headers,
)

/**
 * Small HTTP client for Silo's native /api/v2 admin API.
 *
 * It adds the device headers, the acting profile headers and the bearer token.
 * On a 401 it rotates the refresh token once and replays the request.
 */
class SiloApi(private val store: SessionStore) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .callTimeout(75, TimeUnit.SECONDS)
        .build()

    private val refreshClient: OkHttpClient = client.newBuilder()
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    private val refreshLock = Any()

    /** Called after the stored session was cleared because the server rejected it. */
    @Volatile
    var onSessionExpired: (() -> Unit)? = null

    suspend fun request(
        method: String,
        path: String,
        body: JsonElement? = null,
        query: Map<String, String?> = emptyMap(),
        headers: Map<String, String> = emptyMap(),
        auth: Boolean = true,
        useProfile: Boolean = true,
        retryOn401: Boolean = true,
    ): ApiResponse = withContext(Dispatchers.IO) {
        requestBlocking(method, path, body, query, headers, auth, useProfile, retryOn401)
    }

    /** Exchanges the stored refresh token for a new pair, used when restoring the session. */
    suspend fun refreshSession(): Boolean = withContext(Dispatchers.IO) {
        synchronized(refreshLock) { refreshAccessTokenLocked() }
    }

    private fun requestBlocking(
        method: String,
        path: String,
        body: JsonElement?,
        query: Map<String, String?>,
        headers: Map<String, String>,
        auth: Boolean,
        useProfile: Boolean,
        retryOn401: Boolean,
        retryUnavailable: Int = 2,
    ): ApiResponse {
        val base = store.baseUrl.trimEnd('/').toHttpUrlOrNull()
            ?: throw ApiException(0, "L'adresse du serveur est invalide.")
        val urlBuilder = base.newBuilder()
        path.split('/').filter { it.isNotEmpty() }.forEach { urlBuilder.addPathSegment(it) }
        query.forEach { (key, value) -> if (value != null) urlBuilder.addQueryParameter(key, value) }
        val url = urlBuilder.build()

        val builder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("X-Silo-Device-Id", store.deviceId)
            .header("X-Silo-Device-Name", "Silo Admin Android")
            .header("X-Silo-Device-Platform", "android")
        if (auth) {
            store.accessToken?.let { builder.header("Authorization", "Bearer $it") }
            if (useProfile) {
                store.profileId?.let { builder.header("X-Profile-Id", it) }
                store.profileToken?.let { builder.header("X-Profile-Token", it) }
            }
        }
        headers.forEach { (key, value) -> builder.header(key, value) }

        val upperMethod = method.uppercase()
        val requestBody = when {
            body != null -> appJson.encodeToString(JsonElement.serializer(), body).toRequestBody(jsonMedia)
            upperMethod in setOf("POST", "PUT", "PATCH") -> "{}".toRequestBody(jsonMedia)
            else -> null
        }
        builder.method(upperMethod, requestBody)

        val response = try {
            client.newCall(builder.build()).execute()
        } catch (error: IOException) {
            throw ApiException(0, "Impossible de joindre le serveur. Vérifiez l'adresse et le réseau.")
        }

        var unavailableDelayMs: Long? = null
        response.use { res ->
            if (res.code == 503 && retryUnavailable > 0) {
                // Silo answers 503 with Retry-After when the access policy times out.
                // Evaluations are short, so the next attempt usually succeeds.
                val retryAfterSeconds = res.header("Retry-After")?.trim()?.toLongOrNull() ?: 1L
                unavailableDelayMs = retryAfterSeconds.coerceIn(0L, 3L) * 1000L
                return@use
            }
            val text = res.body?.string()
            if (res.code == 401 && auth && retryOn401) {
                val refreshed = synchronized(refreshLock) { refreshAccessTokenLocked() }
                if (refreshed) {
                    return requestBlocking(
                        method, path, body, query, headers, auth, useProfile,
                        retryOn401 = false, retryUnavailable = retryUnavailable,
                    )
                }
            }
            if (res.isSuccessful) {
                return ApiResponse(res.code, text, res.header("ETag"), res.headers)
            }
            if (res.code == 401 && auth) {
                expireSession()
                throw SessionExpiredException()
            }
            val fallback = defaultHttpMessage(res.code)
            val rawMessage = errorMessageFrom(text, fallback)
            val message = if (res.code == 503 && rawMessage.contains("viewer's access", ignoreCase = true)) {
                "Le serveur n'a pas pu vérifier vos droits d'accès à temps. Réessayez dans un instant. Si le problème persiste, augmentez le délai d'évaluation de la politique d'accès (policy.eval_timeout_ms) dans les réglages Silo."
            } else {
                rawMessage
            }
            throw ApiException(res.code, message, codeFrom(text), text)
        }
        unavailableDelayMs?.let { waitMs ->
            if (waitMs > 0) Thread.sleep(waitMs)
            return requestBlocking(
                method, path, body, query, headers, auth, useProfile,
                retryOn401 = retryOn401, retryUnavailable = retryUnavailable - 1,
            )
        }
        throw ApiException(503, "Service temporairement indisponible.")
    }

    /** Must be called while holding [refreshLock]. */
    private fun refreshAccessTokenLocked(): Boolean {
        val failedAccess = store.accessToken
        val refreshToken = store.refreshToken
        if (refreshToken.isNullOrBlank()) {
            expireSession()
            throw SessionExpiredException()
        }
        val base = store.baseUrl.trimEnd('/').toHttpUrlOrNull()
            ?: throw ApiException(0, "L'adresse du serveur est invalide.")
        val url = base.newBuilder()
            .addPathSegment("api").addPathSegment("v2").addPathSegment("auth").addPathSegment("refresh")
            .build()
        val payload = buildJsonObject { put("refresh_token", refreshToken) }
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("X-Silo-Device-Id", store.deviceId)
            .header("X-Silo-Device-Name", "Silo Admin Android")
            .header("X-Silo-Device-Platform", "android")
            .post(appJson.encodeToString(JsonObject.serializer(), payload).toRequestBody(jsonMedia))
            .build()

        val response = try {
            refreshClient.newCall(request).execute()
        } catch (error: IOException) {
            throw ApiException(0, "Serveur injoignable. Vérifiez votre connexion.")
        }
        response.use { res ->
            val text = res.body?.string()
            if (res.isSuccessful) {
                val obj = runCatching { appJson.parseToJsonElement(text ?: "") as? JsonObject }.getOrNull()
                val access = obj?.text("access_token")
                val refresh = obj?.text("refresh_token")
                if (access.isNullOrBlank() || refresh.isNullOrBlank()) {
                    throw ApiException(res.code, "Réponse de session invalide.")
                }
                // Another request may have rotated the pair while this one waited.
                if (failedAccess != null && store.accessToken != failedAccess && store.refreshToken != refreshToken) {
                    return true
                }
                store.saveTokens(access, refresh)
                return true
            }
            if (res.code == 400 || res.code == 401 || res.code == 403) {
                expireSession()
                throw SessionExpiredException()
            }
            throw ApiException(
                res.code,
                errorMessageFrom(text, "Impossible d'actualiser la session (HTTP ${res.code})."),
                codeFrom(text),
                text,
            )
        }
    }

    private fun expireSession() {
        store.clearAuth()
        onSessionExpired?.invoke()
    }

    private fun codeFrom(text: String?): String? {
        val obj = runCatching { appJson.parseToJsonElement(text ?: "") as? JsonObject }.getOrNull() ?: return null
        return obj.text("code", "error")
    }

    private fun defaultHttpMessage(code: Int): String = when (code) {
        400 -> "Requête invalide."
        401 -> "Authentification requise."
        403 -> "Accès refusé."
        404 -> "Ressource introuvable."
        409 -> "Conflit avec l'état actuel du serveur."
        412 -> "La ressource a changé. Actualisez et réessayez."
        422 -> "Données invalides."
        428 -> "Précondition manquante."
        429 -> "Trop de requêtes. Réessayez plus tard."
        502, 503, 504 -> "Service temporairement indisponible."
        else -> "Erreur HTTP $code."
    }
}
