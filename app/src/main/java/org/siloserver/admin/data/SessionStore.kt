package org.siloserver.admin.data

import android.content.Context
import java.util.UUID

data class SessionSnapshot(
    val baseUrl: String,
    val accessToken: String,
    val refreshToken: String,
    val account: Account,
    val profile: Profile?,
    val profileToken: String?,
    val deviceId: String,
)

class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("silo_admin_session", Context.MODE_PRIVATE)

    var baseUrl: String
        get() = prefs.getString(KEY_BASE_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_BASE_URL, value).apply()

    var accessToken: String?
        get() = prefs.getString(KEY_ACCESS_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_ACCESS_TOKEN, value).apply()

    var refreshToken: String?
        get() = prefs.getString(KEY_REFRESH_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_REFRESH_TOKEN, value).apply()

    var profileId: String?
        get() = prefs.getString(KEY_PROFILE_ID, null)
        set(value) = prefs.edit().putString(KEY_PROFILE_ID, value).apply()

    var profileToken: String?
        get() = prefs.getString(KEY_PROFILE_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_PROFILE_TOKEN, value).apply()

    var lastUsername: String
        get() = prefs.getString(KEY_LAST_USERNAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_USERNAME, value).apply()

    val deviceId: String
        get() {
            val existing = prefs.getString(KEY_DEVICE_ID, null)
            if (!existing.isNullOrBlank()) return existing
            val created = UUID.randomUUID().toString()
            prefs.edit().putString(KEY_DEVICE_ID, created).apply()
            return created
        }

    fun saveAccount(account: Account) {
        prefs.edit().putString(KEY_ACCOUNT, appJson.encodeToString(kotlinx.serialization.json.JsonObject.serializer(), account.raw)).apply()
    }

    fun readAccount(): Account? {
        val raw = prefs.getString(KEY_ACCOUNT, null) ?: return null
        val obj = runCatching { appJson.parseToJsonElement(raw) as? kotlinx.serialization.json.JsonObject }.getOrNull() ?: return null
        return Account.from(obj)
    }

    fun saveProfile(profile: Profile, token: String? = null) {
        prefs.edit()
            .putString(KEY_PROFILE_ID, profile.id)
            .putString(KEY_PROFILE_TOKEN, token)
            .putString(KEY_PROFILE_RAW, appJson.encodeToString(kotlinx.serialization.json.JsonObject.serializer(), profile.raw))
            .apply()
    }

    fun readProfile(): Profile? {
        val raw = prefs.getString(KEY_PROFILE_RAW, null) ?: return null
        val obj = runCatching { appJson.parseToJsonElement(raw) as? kotlinx.serialization.json.JsonObject }.getOrNull() ?: return null
        return Profile.from(obj)
    }

    fun readProfileRaw(): String? = prefs.getString(KEY_PROFILE_RAW, null)

    fun saveTokens(access: String, refresh: String) {
        prefs.edit().putString(KEY_ACCESS_TOKEN, access).putString(KEY_REFRESH_TOKEN, refresh).apply()
    }

    fun clearAuth() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_PROFILE_ID)
            .remove(KEY_PROFILE_TOKEN)
            .remove(KEY_PROFILE_RAW)
            .remove(KEY_ACCOUNT)
            .apply()
    }

    fun snapshot(): SessionSnapshot? {
        val url = baseUrl
        val access = accessToken
        val refresh = refreshToken
        val account = readAccount()
        if (url.isBlank() || access.isNullOrBlank() || refresh.isNullOrBlank() || account == null) return null
        return SessionSnapshot(
            baseUrl = url,
            accessToken = access,
            refreshToken = refresh,
            account = account,
            profile = readProfile(),
            profileToken = profileToken,
            deviceId = deviceId,
        )
    }

    companion object {
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_PROFILE_ID = "profile_id"
        private const val KEY_PROFILE_TOKEN = "profile_token"
        private const val KEY_PROFILE_RAW = "current_profile"
        private const val KEY_ACCOUNT = "account"
        private const val KEY_LAST_USERNAME = "last_username"
        private const val KEY_DEVICE_ID = "device_id"
    }
}
