package org.siloserver.admin.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class AdminRepository(
    private val api: SiloApi,
    private val store: SessionStore,
) {
    // ---------------------------------------------------------------- auth

    suspend fun login(serverInput: String, username: String, password: String): Account {
        val baseUrl = normalizeBaseUrl(serverInput)
        if (baseUrl.isBlank()) throw ApiException(0, "Indiquez l'adresse de votre serveur Silo.")
        if (baseUrl.toHttpUrlOrNull() == null) throw ApiException(0, "Adresse de serveur invalide. Exemple : http://192.168.1.20:8090")
        val cleanUser = username.trim()
        if (cleanUser.isBlank() || password.isEmpty()) throw ApiException(0, "Saisissez votre identifiant et votre mot de passe.")

        store.baseUrl = baseUrl
        val payload = buildJsonObject {
            put("username", cleanUser)
            put("password", password)
        }
        val response = api.request(
            method = "POST",
            path = "api/v2/auth/login",
            body = payload,
            auth = false,
            useProfile = false,
        )
        val root = parseObject(response.body)
        val access = root.text("access_token") ?: throw ApiException(response.status, "Réponse de connexion invalide.")
        val refresh = root.text("refresh_token") ?: throw ApiException(response.status, "Réponse de connexion invalide.")
        val account = Account.from(root.obj("user") ?: root)
        store.saveTokens(access, refresh)
        store.saveAccount(account)
        store.lastUsername = cleanUser
        if (!account.isAdmin) {
            runCatching { api.request("POST", "api/v2/auth/logout", auth = true, useProfile = false) }
            store.clearAuth()
            throw ApiException(403, "Ce compte n'a pas le rôle administrateur. Utilisez un compte admin Silo.")
        }
        return account
    }

    suspend fun restoreSession(): Account {
        if (store.refreshToken.isNullOrBlank()) throw SessionExpiredException()
        api.refreshSession()
        val response = api.request("GET", "api/v2/account/me", auth = true, useProfile = false)
        val account = Account.from(parseObject(response.body))
        if (!account.isAdmin) {
            store.clearAuth()
            throw ApiException(403, "Ce compte n'a plus le rôle administrateur.")
        }
        store.saveAccount(account)
        return account
    }

    suspend fun logout() {
        if (store.accessToken != null) {
            runCatching { api.request("POST", "api/v2/auth/logout", auth = true, useProfile = false) }
        }
        store.clearAuth()
    }

    suspend fun fetchProfiles(): List<Profile> {
        val response = api.request("GET", "api/v2/profiles", useProfile = false)
        return parseObject(response.body).arr("items").map { Profile.from(it) }
    }

    suspend fun verifyProfilePin(profileId: String, pin: String): String {
        val response = api.request(
            method = "POST",
            path = "api/v2/profiles/$profileId/verify-pin",
            body = buildJsonObject { put("pin", pin) },
            useProfile = false,
        )
        val root = parseObject(response.body)
        if (root.flag("valid") != true) throw ApiException(401, "Code PIN incorrect.")
        return root.text("profile_token") ?: throw ApiException(401, "Le serveur n'a pas délivré d'accès pour ce profil.")
    }

    // ----------------------------------------------------------- dashboard

    suspend fun stats(refresh: Boolean = false): DashboardStats {
        val response = api.request("GET", "api/v2/admin/stats", query = mapOf("refresh" to refresh.takeIf { it }?.toString()))
        return DashboardStats.from(parseObject(response.body))
    }

    suspend fun timeseries(hours: Int): Timeseries {
        val response = api.request("GET", "api/v2/admin/stats/timeseries", query = mapOf("hours" to hours.toString()))
        return Timeseries.from(parseObject(response.body))
    }

    suspend fun topActivity(days: Int = 7, limit: Int = 5): TopActivity {
        val response = api.request("GET", "api/v2/admin/stats/top-activity", query = mapOf("days" to days.toString(), "limit" to limit.toString()))
        return TopActivity.from(parseObject(response.body))
    }

    suspend fun downloadsStats(): DownloadsStats {
        val response = api.request("GET", "api/v2/admin/stats/downloads")
        return DownloadsStats.from(parseObject(response.body))
    }

    suspend fun serverStatus(): ServerStatus {
        val response = api.request("GET", "api/v2/admin/server/status")
        return ServerStatus.from(parseObject(response.body))
    }

    suspend fun buildLabel(): String? {
        val response = api.request("GET", "api/v2/admin/system/build")
        val root = parseObject(response.body)
        if (root.flag("available") == false) return null
        val display = root.text("display") ?: return null
        val number = root.long("build_number") ?: 0
        return if (number > 0) "$display · build $number" else display
    }

    suspend fun sessions(limit: Int = 20): List<PlaybackSessionItem> {
        val response = api.request("GET", "api/v2/admin/sessions", query = mapOf("limit" to limit.toString()))
        return parseObject(response.body).arr("items").map { PlaybackSessionItem.from(it) }
    }

    suspend fun terminateSession(sessionId: String, reason: String? = null) {
        val payload = buildJsonObject { if (!reason.isNullOrBlank()) put("reason", reason) }
        api.request("POST", "api/v2/admin/sessions/$sessionId/terminate", body = payload)
    }

    // --------------------------------------------------------------- users

    suspend fun listUsers(): List<AdminUser> {
        val response = api.request("GET", "api/v2/admin/users", query = mapOf("limit" to "200"))
        return parseObject(response.body).arr("items").map { AdminUser.from(it) }
    }

    suspend fun getUser(userId: String): UserDetail {
        val response = api.request("GET", "api/v2/admin/users/$userId")
        val root = parseObject(response.body)
        return UserDetail.from(root, response.etag ?: root.text("etag") ?: "*")
    }

    suspend fun createUser(
        username: String,
        email: String,
        password: String,
        role: String,
        downloadAllowed: Boolean,
        requestsAllowed: Boolean,
        createDefaultProfile: Boolean,
    ): String {
        val payload = buildJsonObject {
            put("username", username.trim())
            put("email", email.trim())
            put("password", password)
            put("role", role)
            put("download_allowed", downloadAllowed)
            put("requests_allowed", requestsAllowed)
            put("create_default_profile", createDefaultProfile)
            if (createDefaultProfile) put("default_profile_name", username.trim())
        }
        val response = api.request("POST", "api/v2/admin/users", body = payload)
        val root = parseObject(response.body)
        return root.text("id") ?: ""
    }

    suspend fun updateUser(userId: String, etag: String, body: JsonObject) {
        api.request("PUT", "api/v2/admin/users/$userId", body = body, headers = mapOf("If-Match" to etag))
    }

    suspend fun deleteUser(userId: String, etag: String) {
        api.request("DELETE", "api/v2/admin/users/$userId", headers = mapOf("If-Match" to etag))
    }

    suspend fun requestPasswordReset(userId: String): String? {
        val response = api.request(
            "POST",
            "api/v2/admin/users/$userId/password-reset",
            body = buildJsonObject { put("delivery", "link") },
        )
        val root = parseObject(response.body)
        return root.text("reset_url")
    }

    // ---------------------------------------------------------- libraries

    suspend fun listLibraries(): List<LibraryItem> {
        val response = api.request("GET", "api/v2/libraries")
        return parseObject(response.body).arr("items").map { LibraryItem.from(it) }
    }

    suspend fun createLibrary(name: String, type: String, paths: List<String>): LibraryItem {
        val payload = buildJsonObject {
            put("name", name.trim())
            put("type", type)
            put("paths", buildJsonArray { paths.forEach { add(JsonPrimitive(it)) } })
        }
        val response = api.request("POST", "api/v2/libraries", body = payload)
        return LibraryItem.from(parseObject(response.body))
    }

    suspend fun updateLibrary(libraryId: String, body: JsonObject) {
        api.request("PATCH", "api/v2/libraries/$libraryId", body = body)
    }

    suspend fun deleteLibrary(libraryId: String) {
        api.request("DELETE", "api/v2/libraries/$libraryId")
    }

    suspend fun scanLibrary(libraryId: String) {
        api.request("POST", "api/v2/scan", body = buildJsonObject { put("library_id", libraryId) })
    }

    suspend fun scanAllLibraries() {
        api.request("POST", "api/v2/admin/tasks/scan_libraries/run", body = buildJsonObject { })
    }

    suspend fun refreshLibraryMetadata(libraryId: String) {
        api.request("POST", "api/v2/libraries/$libraryId/refresh-metadata", body = buildJsonObject { })
    }

    // ----------------------------------------------------------- requests

    suspend fun requestCounts(): RequestCounts {
        val response = api.request("GET", "api/v2/admin/requests/counts")
        return RequestCounts.from(parseObject(response.body))
    }

    suspend fun listRequests(view: String?): List<MediaRequestItem> {
        val query = buildMap {
            put("limit", "50")
            if (!view.isNullOrBlank()) put("view", view)
        }
        val response = api.request("GET", "api/v2/admin/requests", query = query)
        return parseObject(response.body).arr("items").map { MediaRequestItem.from(it) }
    }

    suspend fun requestAction(requestId: String, action: String, reason: String? = null) {
        val payload = buildJsonObject { if (!reason.isNullOrBlank()) put("reason", reason.trim()) }
        api.request("POST", "api/v2/admin/requests/$requestId/$action", body = payload)
    }

    // ------------------------------------------------------------- issues

    suspend fun issueCounts(): IssueCounts {
        val response = api.request("GET", "api/v2/admin/issues/counts")
        return IssueCounts.from(parseObject(response.body))
    }

    suspend fun listIssues(status: String?): List<IssueItem> {
        val query = buildMap {
            put("limit", "50")
            if (!status.isNullOrBlank()) put("status", status)
        }
        val response = api.request("GET", "api/v2/admin/issues", query = query)
        return parseObject(response.body).arr("items").map { IssueItem.from(it) }
    }

    suspend fun updateIssue(issueId: String, etag: String, status: String, note: String? = null) {
        val payload = buildJsonObject {
            put("status", status)
            if (!note.isNullOrBlank()) put("note", note.trim())
        }
        api.request(
            "PATCH",
            "api/v2/admin/issues/$issueId",
            body = payload,
            headers = mapOf("If-Match" to etag.ifBlank { "*" }),
        )
    }

    suspend fun replyIssue(issueId: String, body: String) {
        api.request("POST", "api/v2/admin/issues/$issueId/replies", body = buildJsonObject { put("body", body.trim()) })
    }

    suspend fun deleteIssue(issueId: String, etag: String) {
        api.request(
            "DELETE",
            "api/v2/admin/issues/$issueId",
            headers = mapOf("If-Match" to etag.ifBlank { "*" }),
        )
    }

    // -------------------------------------------------------------- tasks

    suspend fun listTasks(): List<TaskItem> {
        val response = api.request("GET", "api/v2/admin/tasks", query = mapOf("include_hidden" to "true"))
        return parseObject(response.body).arr("items").map { TaskItem.from(it) }
    }

    suspend fun runTask(key: String) {
        api.request("POST", "api/v2/admin/tasks/$key/run", body = buildJsonObject { })
    }

    // ------------------------------------------------------------ backups

    suspend fun backups(): BackupsState {
        val response = api.request("GET", "api/v2/admin/backups")
        return BackupsState.from(parseObject(response.body))
    }

    suspend fun startBackup() {
        api.request("POST", "api/v2/admin/backups", body = buildJsonObject { })
    }

    suspend fun deleteBackup(backupId: String) {
        api.request("DELETE", "api/v2/admin/backups/$backupId")
    }

    // --------------------------------------------------------------- logs

    suspend fun appLogs(level: String?, query: String?): List<LogItem> {
        val params = buildMap {
            put("limit", "100")
            if (!level.isNullOrBlank()) put("level", level)
            if (!query.isNullOrBlank()) put("q", query.trim())
        }
        val response = api.request("GET", "api/v2/admin/logs/app", query = params)
        return parseObject(response.body).arr("items").map { LogItem.from(it) }
    }

    suspend fun auditLogs(): List<AuditLogItem> {
        val response = api.request("GET", "api/v2/admin/logs/audit", query = mapOf("limit" to "100"))
        return parseObject(response.body).arr("items").map { AuditLogItem.from(it) }
    }

    // ------------------------------------------------------------ devices

    suspend fun devices(): List<DeviceItem> {
        val response = api.request("GET", "api/v2/admin/devices", query = mapOf("limit" to "100"))
        return parseObject(response.body).arr("items").map { DeviceItem.from(it) }
    }

    // ---------------------------------------------------------- API keys

    suspend fun apiKeyCapabilities(): ApiKeyCapabilities {
        val response = api.request("GET", "api/v2/admin/api-keys/capabilities")
        return ApiKeyCapabilities.from(parseObject(response.body))
    }

    suspend fun listApiKeys(): List<ApiKeyItem> {
        val response = api.request("GET", "api/v2/admin/api-keys", query = mapOf("limit" to "100"))
        return parseObject(response.body).arr("items").map { ApiKeyItem.from(it) }
    }

    suspend fun createApiKey(label: String, scopes: List<String>): CreatedApiKey {
        val payload = buildJsonObject {
            put("label", label.trim())
            if (scopes.isNotEmpty()) {
                put("scopes", buildJsonArray { scopes.forEach { add(JsonPrimitive(it)) } })
            }
        }
        val response = api.request("POST", "api/v2/admin/api-keys", body = payload)
        val root = parseObject(response.body)
        return CreatedApiKey(
            id = root.text("id") ?: "",
            label = root.text("label") ?: label.trim(),
            key = root.text("key") ?: "",
        )
    }

    suspend fun deleteApiKey(keyId: String) {
        api.request("DELETE", "api/v2/admin/api-keys/$keyId")
    }

    // ----------------------------------------------------------- settings

    suspend fun getSettings(): SettingsSnapshot {
        val response = api.request("GET", "api/v2/admin/settings/effective")
        val values = parseObject(response.body).stringMap()
        val sensitive = runCatching {
            parseObject(api.request("GET", "api/v2/admin/settings/sensitive-status").body)
        }.getOrNull()
        val configured = sensitive?.strings("configured") ?: emptyList()
        val managed = sensitive?.obj("managed_by_env_vars")?.stringMap() ?: emptyMap()
        return SettingsSnapshot(
            values = values,
            etag = response.etag ?: "*",
            configuredSecrets = configured,
            managedByEnv = managed,
        )
    }

    suspend fun updateSetting(key: String, value: String, etag: String): SettingUpdateResult {
        val response = api.request(
            method = "PUT",
            path = "api/v2/admin/settings/$key",
            body = buildJsonObject { put("value", value) },
            headers = mapOf("If-Match" to etag.ifBlank { "*" }),
        )
        val root = runCatching { parseObject(response.body) }.getOrNull()
        return SettingUpdateResult(restartRequired = root?.flag("restart_required") == true)
    }

    private fun parseObject(body: String?): JsonObject {
        if (body.isNullOrBlank()) return JsonObject(emptyMap())
        return runCatching { appJson.parseToJsonElement(body) as? JsonObject }.getOrNull()
            ?: throw ApiException(502, "Réponse inattendue du serveur.")
    }

    companion object {
        fun normalizeBaseUrl(input: String): String {
            var value = input.trim().trimEnd('/')
            if (value.isEmpty()) return ""
            if (!value.startsWith("http://", ignoreCase = true) && !value.startsWith("https://", ignoreCase = true)) {
                value = "http://$value"
            }
            return value
        }
    }
}

data class IssueCounts(
    val enabled: Boolean,
    val open: Long,
    val resolved: Long,
    val dismissed: Long,
) {
    companion object {
        fun from(raw: JsonObject) = IssueCounts(
            enabled = raw.flag("enabled") ?: true,
            open = raw.long("open") ?: 0,
            resolved = raw.long("resolved") ?: 0,
            dismissed = raw.long("dismissed") ?: 0,
        )
    }
}
