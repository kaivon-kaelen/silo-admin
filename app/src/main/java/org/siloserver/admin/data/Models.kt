package org.siloserver.admin.data

import kotlinx.serialization.json.JsonObject

data class Account(
    val id: String,
    val username: String,
    val email: String,
    val role: String,
    val permissions: List<String>,
    val raw: JsonObject,
) {
    val isAdmin: Boolean get() = role == "admin"

    companion object {
        fun from(raw: JsonObject) = Account(
            id = raw.text("id") ?: "",
            username = raw.text("username") ?: "",
            email = raw.text("email") ?: "",
            role = raw.text("role") ?: "user",
            permissions = raw.strings("permissions"),
            raw = raw,
        )
    }
}

data class Profile(
    val id: String,
    val name: String,
    val isPrimary: Boolean,
    val hasPin: Boolean,
    val isChild: Boolean,
    val avatarUrl: String?,
    val raw: JsonObject,
) {
    companion object {
        fun from(raw: JsonObject) = Profile(
            id = raw.text("id") ?: "",
            name = raw.text("name") ?: "Profil",
            isPrimary = raw.flag("is_primary") == true,
            hasPin = raw.flag("has_pin") == true,
            isChild = raw.flag("is_child") == true,
            avatarUrl = raw.text("avatar_url"),
            raw = raw,
        )
    }
}

data class DashboardStats(
    val totalItems: Long,
    val totalFiles: Long,
    val totalUsers: Long,
    val totalMovies: Long,
    val totalMovieFiles: Long,
    val totalShows: Long,
    val totalShowFiles: Long,
    val activeStreams: Long,
    val totalStorageBytes: Long,
    val advisoryTitles: Long,
) {
    companion object {
        fun from(raw: JsonObject) = DashboardStats(
            totalItems = raw.long("total_items") ?: 0,
            totalFiles = raw.long("total_files") ?: 0,
            totalUsers = raw.long("total_users") ?: 0,
            totalMovies = raw.long("total_movies") ?: 0,
            totalMovieFiles = raw.long("total_movie_files") ?: 0,
            totalShows = raw.long("total_shows") ?: 0,
            totalShowFiles = raw.long("total_show_files") ?: 0,
            activeStreams = raw.long("active_streams") ?: 0,
            totalStorageBytes = raw.long("total_storage_bytes") ?: 0,
            advisoryTitles = raw.long("advisory_titles") ?: 0,
        )
    }
}

data class TimeseriesPoint(
    val t: String?,
    val streams: Long,
    val direct: Long,
    val remux: Long,
    val transcode: Long,
    val egressKbps: Double,
)

data class Timeseries(
    val points: List<TimeseriesPoint>,
    val egressBytes: Long,
    val from: String?,
    val to: String?,
) {
    companion object {
        fun from(raw: JsonObject) = Timeseries(
            points = raw.arr("points").map {
                TimeseriesPoint(
                    t = it.text("t"),
                    streams = it.long("streams") ?: 0,
                    direct = it.long("direct") ?: 0,
                    remux = it.long("remux") ?: 0,
                    transcode = it.long("transcode") ?: 0,
                    egressKbps = it.number("egress_kbps") ?: 0.0,
                )
            },
            egressBytes = raw.long("egress_bytes") ?: 0,
            from = raw.text("from"),
            to = raw.text("to"),
        )
    }
}

data class TopTitle(
    val mediaItemId: String,
    val title: String,
    val mediaType: String,
    val plays: Long,
    val totalSeconds: Long,
)

data class TopProfile(
    val profileName: String,
    val username: String,
    val plays: Long,
    val totalSeconds: Long,
)

data class TopActivity(
    val titles: List<TopTitle>,
    val profiles: List<TopProfile>,
) {
    companion object {
        fun from(raw: JsonObject) = TopActivity(
            titles = raw.arr("titles").map {
                TopTitle(
                    mediaItemId = it.text("media_item_id") ?: "",
                    title = it.text("title") ?: "Sans titre",
                    mediaType = it.text("media_type") ?: "",
                    plays = it.long("plays") ?: 0,
                    totalSeconds = it.long("total_seconds") ?: 0,
                )
            },
            profiles = raw.arr("profiles").map {
                TopProfile(
                    profileName = it.text("profile_name") ?: "Profil",
                    username = it.text("username") ?: "",
                    plays = it.long("plays") ?: 0,
                    totalSeconds = it.long("total_seconds") ?: 0,
                )
            },
        )
    }
}

data class DownloadsStats(
    val activeDownloads: Long,
    val usersWithDownloads: Long,
    val totalBytes: Long,
    val started24h: Long,
    val completed24h: Long,
) {
    companion object {
        fun from(raw: JsonObject) = DownloadsStats(
            activeDownloads = raw.long("active_downloads") ?: 0,
            usersWithDownloads = raw.long("users_with_downloads") ?: 0,
            totalBytes = raw.long("total_bytes") ?: 0,
            started24h = raw.long("downloads_started_24h") ?: 0,
            completed24h = raw.long("downloads_completed_24h") ?: 0,
        )
    }
}

data class ServerStatus(
    val restartRequired: Boolean,
    val restartRequested: Boolean,
    val errors24h: Long,
    val warnings24h: Long,
    val postgresLabel: String?,
    val redisLabel: String?,
    val startedAt: String?,
) {
    companion object {
        fun from(raw: JsonObject): ServerStatus {
            val health = raw.obj("health")
            return ServerStatus(
                restartRequired = raw.flag("restart_required") == true,
                restartRequested = raw.flag("restart_requested") == true,
                errors24h = health?.long("errors_24h") ?: 0,
                warnings24h = health?.long("warnings_24h") ?: 0,
                postgresLabel = health?.obj("postgres")?.text("status", "state", "message"),
                redisLabel = health?.obj("redis")?.text("status", "state", "message"),
                startedAt = raw.text("started_at"),
            )
        }
    }
}

data class LibraryItem(
    val id: String,
    val name: String,
    val type: String,
    val enabled: Boolean,
    val paths: List<String>,
    val lastScannedAt: String?,
    val posterUrl: String?,
    val scanWarningMessage: String?,
    val realtimeMonitoring: Boolean,
    val metadataLanguage: String?,
    val raw: JsonObject,
) {
    companion object {
        fun from(raw: JsonObject) = LibraryItem(
            id = raw.text("id") ?: "",
            name = raw.text("name") ?: "Bibliothèque",
            type = raw.text("type") ?: "",
            enabled = raw.flag("enabled") ?: true,
            paths = raw.strings("paths"),
            lastScannedAt = raw.text("last_scanned_at"),
            posterUrl = raw.text("poster_url"),
            scanWarningMessage = raw.text("scan_warning_message"),
            realtimeMonitoring = raw.flag("realtime_monitoring") == true,
            metadataLanguage = raw.text("metadata_language"),
            raw = raw,
        )
    }
}

data class PlaybackSessionItem(
    val sessionId: String,
    val mediaTitle: String,
    val seriesTitle: String?,
    val seasonNumber: Int?,
    val episodeNumber: Int?,
    val username: String,
    val profileName: String?,
    val clientLabel: String?,
    val playMethod: String,
    val isPaused: Boolean,
    val progress: Float,
    val positionSeconds: Long,
    val fileDuration: Long?,
    val posterUrl: String?,
    val startedAt: String?,
    val transcodeAudio: Boolean,
    val raw: JsonObject,
) {
    val displayTitle: String
        get() = if (!seriesTitle.isNullOrBlank()) {
            buildString {
                append(seriesTitle)
                if (seasonNumber != null && episodeNumber != null) {
                    append(" · S${seasonNumber.toString().padStart(2, '0')}E${episodeNumber.toString().padStart(2, '0')}")
                }
            }
        } else mediaTitle

    companion object {
        fun from(raw: JsonObject): PlaybackSessionItem {
            val position = raw.number("position_seconds")
            val duration = raw.number("file_duration")
            return PlaybackSessionItem(
                sessionId = raw.text("session_id") ?: "",
                mediaTitle = raw.text("media_title") ?: raw.text("series_title") ?: "Lecture en cours",
                seriesTitle = raw.text("series_title"),
                seasonNumber = raw.int("season_number"),
                episodeNumber = raw.int("episode_number"),
                username = raw.text("username") ?: "Utilisateur",
                profileName = raw.text("profile_name"),
                clientLabel = raw.text("client_label", "client_label_full", "client_name"),
                playMethod = raw.text("effective_play_method", "play_method", "video_decision") ?: "",
                isPaused = raw.flag("is_paused") == true,
                progress = absoluteProgress(position, duration),
                positionSeconds = position?.toLong() ?: 0,
                fileDuration = duration?.toLong(),
                posterUrl = raw.text("poster_url"),
                startedAt = raw.text("started_at"),
                transcodeAudio = raw.flag("transcode_audio") == true,
                raw = raw,
            )
        }
    }
}

data class AdminUser(
    val id: String,
    val username: String,
    val email: String,
    val role: String,
    val enabled: Boolean,
    val isOwner: Boolean,
    val downloadAllowed: Boolean,
    val requestsAllowed: Boolean,
    val maxStreams: Long?,
    val maxTranscodes: Long?,
    val maxProfiles: Long?,
    val lastActiveAt: String?,
    val createdAt: String?,
    val permissions: List<String>,
    val raw: JsonObject,
) {
    companion object {
        fun from(raw: JsonObject) = AdminUser(
            id = raw.text("id") ?: "",
            username = raw.text("username") ?: "",
            email = raw.text("email") ?: "",
            role = raw.text("role") ?: "user",
            enabled = raw.flag("enabled") ?: true,
            isOwner = raw.flag("is_owner") == true,
            downloadAllowed = raw.flag("download_allowed") == true,
            requestsAllowed = raw.flag("requests_allowed") ?: true,
            maxStreams = raw.long("max_streams"),
            maxTranscodes = raw.long("max_transcodes"),
            maxProfiles = raw.long("max_profiles"),
            lastActiveAt = raw.text("last_active_at"),
            createdAt = raw.text("created_at"),
            permissions = raw.strings("permissions"),
            raw = raw,
        )
    }
}

data class UserDetail(
    val id: String,
    val username: String,
    val email: String,
    val role: String,
    val enabled: Boolean,
    val isOwner: Boolean,
    val downloadAllowed: Boolean,
    val requestsAllowed: Boolean,
    val maxStreams: Long?,
    val maxTranscodes: Long?,
    val maxProfiles: Long?,
    val permissions: List<String>,
    val accessGroupId: String?,
    val createdAt: String?,
    val lastActiveAt: String?,
    val etag: String,
    val raw: JsonObject,
) {
    companion object {
        fun from(raw: JsonObject, etag: String) = UserDetail(
            id = raw.text("id") ?: "",
            username = raw.text("username") ?: "",
            email = raw.text("email") ?: "",
            role = raw.text("role") ?: "user",
            enabled = raw.flag("enabled") ?: true,
            isOwner = raw.flag("is_owner") == true,
            downloadAllowed = raw.flag("download_allowed") == true,
            requestsAllowed = raw.flag("requests_allowed") ?: true,
            maxStreams = raw.long("max_streams"),
            maxTranscodes = raw.long("max_transcodes"),
            maxProfiles = raw.long("max_profiles"),
            permissions = raw.strings("permissions"),
            accessGroupId = raw.text("access_group_id"),
            createdAt = raw.text("created_at"),
            lastActiveAt = raw.text("last_active_at"),
            etag = etag,
            raw = raw,
        )
    }
}

data class BackupItem(
    val id: String,
    val kind: String,
    val status: String,
    val createdAt: String?,
    val completedAt: String?,
    val sizeBytes: Long,
    val objectCount: Int,
    val encrypted: Boolean,
    val clean: Boolean,
    val raw: JsonObject,
) {
    companion object {
        fun from(raw: JsonObject) = BackupItem(
            id = raw.text("id") ?: "",
            kind = raw.text("kind") ?: "backup",
            status = raw.text("status") ?: "",
            createdAt = raw.text("created_at"),
            completedAt = raw.text("completed_at"),
            sizeBytes = raw.long("size_bytes") ?: 0,
            objectCount = (raw["objects"] as? kotlinx.serialization.json.JsonArray)?.size ?: raw.long("blob_count")?.toInt() ?: 0,
            encrypted = raw.flag("encrypted") == true,
            clean = raw.flag("clean") == true,
            raw = raw,
        )
    }
}

data class BackupsState(
    val enabled: Boolean,
    val busy: Boolean,
    val destinationAvailable: Boolean,
    val destination: String,
    val keep: Long,
    val lastSuccessAt: String?,
    val warnings: List<String>,
    val items: List<BackupItem>,
) {
    companion object {
        fun from(raw: JsonObject) = BackupsState(
            enabled = raw.flag("enabled") ?: false,
            busy = raw.flag("busy") == true,
            destinationAvailable = raw.flag("destination_available") ?: false,
            destination = raw.text("destination") ?: "default",
            keep = raw.long("keep") ?: 0,
            lastSuccessAt = raw.text("last_success_at"),
            warnings = raw.arr("warnings").mapNotNull { it.text("message", "code") },
            items = raw.arr("items").map { BackupItem.from(it) },
        )
    }
}

data class MediaRequestItem(
    val id: String,
    val title: String,
    val year: Int?,
    val mediaType: String,
    val status: String,
    val state: String,
    val outcome: String?,
    val outcomeReason: String?,
    val lastError: String?,
    val posterUrl: String?,
    val requestedByUserId: String?,
    val requestedByProfileId: String?,
    val createdAt: String?,
    val updatedAt: String?,
    val raw: JsonObject,
) {
    val isPending: Boolean get() = status == "pending" && outcome.isNullOrBlank()
    val isFailed: Boolean get() = outcome == "failed" || state == "failed"
    val isActive: Boolean get() = outcome.isNullOrBlank() && status in listOf("approved", "queued", "downloading")
    val isFinished: Boolean get() = status == "completed" || outcome == "declined" || outcome == "cancelled"

    val statusLabel: String
        get() = when {
            !outcome.isNullOrBlank() -> when (outcome) {
                "declined" -> "Refusée"
                "cancelled" -> "Annulée"
                "failed" -> "Échouée"
                else -> outcome.replaceFirstChar { it.uppercase() }
            }
            status == "pending" -> "En attente"
            status == "approved" -> "Approuvée"
            status == "queued" -> "En file"
            status == "downloading" -> "Téléchargement"
            status == "completed" -> "Terminée"
            else -> status.ifBlank { "Inconnue" }.replaceFirstChar { it.uppercase() }
        }

    companion object {
        fun from(raw: JsonObject) = MediaRequestItem(
            id = raw.text("id") ?: "",
            title = raw.text("title") ?: "Sans titre",
            year = raw.int("year"),
            mediaType = raw.text("media_type") ?: "",
            status = raw.text("status") ?: "",
            state = raw.text("state") ?: "",
            outcome = raw.text("outcome"),
            outcomeReason = raw.text("outcome_reason"),
            lastError = raw.text("last_error"),
            posterUrl = raw.text("poster_url", "poster_path"),
            requestedByUserId = raw.text("requested_by_user_id"),
            requestedByProfileId = raw.text("requested_by_profile_id"),
            createdAt = raw.text("created_at"),
            updatedAt = raw.text("updated_at"),
            raw = raw,
        )
    }
}

data class RequestCounts(
    val enabled: Boolean,
    val needsApproval: Long,
    val inProgress: Long,
    val failed: Long,
    val done: Long,
) {
    companion object {
        fun from(raw: JsonObject) = RequestCounts(
            enabled = raw.flag("requests_enabled") ?: true,
            needsApproval = raw.long("needs_approval") ?: 0,
            inProgress = raw.long("in_progress") ?: 0,
            failed = raw.long("failed") ?: 0,
            done = raw.long("done") ?: 0,
        )
    }
}

data class IssueItem(
    val id: String,
    val etag: String,
    val status: String,
    val category: String,
    val title: String,
    val year: Int?,
    val latestDescription: String?,
    val reportCount: Long,
    val resolutionNote: String?,
    val createdAt: String?,
    val updatedAt: String?,
    val resolvedAt: String?,
    val posterUrl: String?,
    val raw: JsonObject,
) {
    val statusLabel: String get() = when (status) { "open" -> "Ouvert"; "resolved" -> "Résolu"; "dismissed" -> "Rejeté"; else -> status }

    companion object {
        fun from(raw: JsonObject): IssueItem {
            val target = raw.obj("target")
            return IssueItem(
                id = raw.text("id") ?: "",
                etag = raw.text("etag") ?: "",
                status = raw.text("status") ?: "open",
                category = raw.text("category") ?: "other",
                title = target?.text("title") ?: "Sans titre",
                year = target?.int("year"),
                latestDescription = raw.text("latest_description"),
                reportCount = raw.long("report_count") ?: 1,
                resolutionNote = raw.text("resolution_note"),
                createdAt = raw.text("created_at"),
                updatedAt = raw.text("updated_at"),
                resolvedAt = raw.text("resolved_at"),
                posterUrl = raw.text("poster_url"),
                raw = raw,
            )
        }
    }
}

data class TaskItem(
    val key: String,
    val name: String,
    val description: String,
    val category: String,
    val state: String,
    val nextRunAt: String?,
    val progress: Double?,
    val startedAt: String?,
    val manualOnly: Boolean,
    val lastStatus: String?,
    val lastErrorMessage: String?,
    val lastCompletedAt: String?,
    val raw: JsonObject,
) {
    val isRunning: Boolean get() = state in listOf("running", "in_progress", "queued")

    companion object {
        fun from(raw: JsonObject): TaskItem {
            val last = raw.obj("last_execution")
            return TaskItem(
                key = raw.text("key") ?: "",
                name = raw.text("name") ?: raw.text("key") ?: "Tâche",
                description = raw.text("description") ?: "",
                category = raw.text("category") ?: "general",
                state = raw.text("state") ?: "idle",
                nextRunAt = raw.text("next_run_at"),
                progress = raw.number("progress"),
                startedAt = raw.text("started_at"),
                manualOnly = raw.flag("manual_only") == true,
                lastStatus = last?.text("status"),
                lastErrorMessage = last?.text("error_message"),
                lastCompletedAt = last?.text("completed_at"),
                raw = raw,
            )
        }
    }
}

data class LogItem(
    val id: String,
    val timestamp: String?,
    val level: String,
    val component: String?,
    val message: String,
    val requestId: String?,
    val userId: String?,
    val raw: JsonObject,
) {
    companion object {
        fun from(raw: JsonObject) = LogItem(
            id = raw.text("id") ?: "",
            timestamp = raw.text("timestamp"),
            level = (raw.text("level") ?: "info").lowercase(),
            component = raw.text("component"),
            message = raw.text("message") ?: "",
            requestId = raw.text("request_id"),
            userId = raw.text("user_id"),
            raw = raw,
        )
    }
}

data class AuditLogItem(
    val id: String,
    val timestamp: String?,
    val method: String,
    val path: String,
    val statusCode: Int?,
    val action: String?,
    val userId: String?,
    val durationMs: Long?,
    val raw: JsonObject,
) {
    companion object {
        fun from(raw: JsonObject) = AuditLogItem(
            id = raw.text("id") ?: "",
            timestamp = raw.text("timestamp"),
            method = raw.text("method") ?: "",
            path = raw.text("path") ?: "",
            statusCode = raw.int("status_code"),
            action = raw.text("action"),
            userId = raw.text("user_id"),
            durationMs = raw.long("duration_ms"),
            raw = raw,
        )
    }
}

data class DeviceItem(
    val userId: String,
    val deviceId: String,
    val deviceName: String,
    val devicePlatform: String,
    val clientVersion: String?,
    val username: String,
    val email: String,
    val profilesCount: Int,
    val lastUpdated: String?,
    val overrideCount: Int,
    val raw: JsonObject,
) {
    companion object {
        fun from(raw: JsonObject) = DeviceItem(
            userId = raw.text("user_id") ?: "",
            deviceId = raw.text("device_id") ?: "",
            deviceName = raw.text("device_name") ?: "Appareil",
            devicePlatform = raw.text("device_platform") ?: "",
            clientVersion = raw.text("client_version"),
            username = raw.text("username") ?: "",
            email = raw.text("email") ?: "",
            profilesCount = (raw["profiles"] as? kotlinx.serialization.json.JsonArray)?.size ?: raw.int("profile_count") ?: 0,
            lastUpdated = raw.text("last_updated"),
            overrideCount = raw.int("override_count") ?: 0,
            raw = raw,
        )
    }
}

data class ApiKeyItem(
    val id: String,
    val label: String,
    val keyPrefix: String,
    val username: String,
    val userId: String,
    val scopes: List<String>,
    val rateTier: String,
    val createdAt: String?,
    val lastUsedAt: String?,
    val raw: JsonObject,
) {
    companion object {
        fun from(raw: JsonObject) = ApiKeyItem(
            id = raw.text("id") ?: "",
            label = raw.text("label") ?: "Clé",
            keyPrefix = raw.text("key_prefix") ?: "",
            username = raw.text("username") ?: "",
            userId = raw.text("user_id") ?: "",
            scopes = raw.strings("scopes"),
            rateTier = raw.text("rate_tier") ?: "standard",
            createdAt = raw.text("created_at"),
            lastUsedAt = raw.text("last_used_at"),
            raw = raw,
        )
    }
}

data class ApiKeyScope(val name: String, val description: String, val audience: String)

data class ApiKeyCapabilities(
    val available: Boolean,
    val allowed: Boolean,
    val rateTiers: List<String>,
    val scopes: List<ApiKeyScope>,
) {
    companion object {
        fun from(raw: JsonObject) = ApiKeyCapabilities(
            available = raw.flag("available") ?: true,
            allowed = raw.flag("allowed") ?: true,
            rateTiers = raw.strings("rate_tiers").ifEmpty { listOf("standard", "elevated") },
            scopes = raw.arr("scopes").mapNotNull {
                val name = it.text("name") ?: return@mapNotNull null
                ApiKeyScope(
                    name = name,
                    description = it.text("description") ?: "",
                    audience = it.text("audience") ?: "admin",
                )
            },
        )
    }
}

data class CreatedApiKey(val id: String, val label: String, val key: String)

data class SettingsSnapshot(
    val values: Map<String, String>,
    val etag: String?,
    val configuredSecrets: List<String>,
    val managedByEnv: Map<String, String>,
)

data class SettingUpdateResult(val restartRequired: Boolean)

fun libraryTypeLabel(type: String): String = when (type) {
    "movies" -> "Films"
    "series" -> "Séries"
    "mixed" -> "Mixte"
    "audiobooks" -> "Livres audio"
    "ebooks" -> "Livres numériques"
    "podcasts" -> "Podcasts"
    "manga" -> "Mangas"
    else -> type.replaceFirstChar { it.uppercase() }.ifBlank { "Inconnu" }
}

val libraryTypes = listOf("movies" to "Films", "series" to "Séries", "mixed" to "Mixte", "audiobooks" to "Livres audio", "ebooks" to "Ebooks", "podcasts" to "Podcasts", "manga" to "Mangas")
