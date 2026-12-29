package org.siloserver.admin.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

val appJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    explicitNulls = false
    encodeDefaults = false
}

private val prettyJson: Json = Json {
    prettyPrint = true
    encodeDefaults = false
}

fun JsonObject.text(key: String): String? {
    val element = this[key] ?: return null
    if (element is JsonNull) return null
    return (element as? JsonPrimitive)?.contentOrNull
}

fun JsonObject.text(vararg keys: String): String? = keys.firstNotNullOfOrNull { text(it) }

fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject

fun JsonObject.arr(key: String): List<JsonObject> =
    (this[key] as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()

fun JsonObject.strings(key: String): List<String> =
    (this[key] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: emptyList()

fun JsonObject.long(key: String): Long? = number(key)?.toLong()

fun JsonObject.int(key: String): Int? = number(key)?.toInt()

fun JsonObject.number(key: String): Double? {
    val primitive = this[key] as? JsonPrimitive ?: return null
    if (primitive is JsonNull) return null
    return primitive.content.toDoubleOrNull()
}

fun JsonObject.flag(key: String): Boolean? {
    val primitive = this[key] as? JsonPrimitive ?: return null
    if (primitive is JsonNull) return null
    return if (primitive.isString) primitive.content.toBooleanStrictOrNull() else primitive.booleanOrNull
}

fun JsonObject.objectList(key: String): List<JsonObject> = arr(key)

fun JsonObject.stringMap(): Map<String, String> = entries.mapNotNull { (key, value) ->
    val primitive = value as? JsonPrimitive ?: return@mapNotNull null
    if (primitive is JsonNull) null else key to primitive.content
}.toMap()

fun JsonObject.pretty(): String = prettyJson.encodeToString(JsonObject.serializer(), this)

fun errorMessageFrom(rawBody: String?, fallback: String): String {
    if (rawBody.isNullOrBlank()) return fallback
    val parsed = runCatching { appJson.parseToJsonElement(rawBody) as? JsonObject }.getOrNull()
        ?: return fallback
    val errors = parsed.arr("errors")
    val firstError = errors.firstOrNull()
    val fieldMessage = firstError?.text("message", "detail", "reason")
    val fieldLocation = firstError?.text("location", "field", "pointer")
    val base = parsed.text("detail", "message", "error_description", "error", "title")
    return when {
        fieldMessage != null && fieldLocation != null -> "$fieldMessage ($fieldLocation)"
        fieldMessage != null -> fieldMessage
        base != null -> base
        else -> fallback
    }
}

fun resolveUrl(baseUrl: String, path: String?): String? {
    if (path.isNullOrBlank()) return null
    if (path.startsWith("http://", ignoreCase = true) || path.startsWith("https://", ignoreCase = true)) return path
    return baseUrl.trimEnd('/') + "/" + path.trimStart('/')
}

fun formatCount(value: Long): String = NumberFormat.getIntegerInstance(Locale.FRENCH).format(value)

fun formatCount(value: Int): String = formatCount(value.toLong())

fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 o"
    val units = arrayOf("o", "Ko", "Mo", "Go", "To", "Po")
    var value = bytes.toDouble()
    var index = 0
    while (value >= 1024 && index < units.lastIndex) {
        value /= 1024
        index++
    }
    return if (index == 0) "$bytes o" else String.format(Locale.FRENCH, "%.1f %s", value, units[index])
}

fun formatDurationCompact(seconds: Long): String {
    if (seconds <= 0) return "0 min"
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    return when {
        hours > 0 && minutes > 0 -> "$hours h ${minutes.toString().padStart(2, '0')}"
        hours > 0 -> "$hours h"
        minutes > 0 -> "$minutes min"
        else -> "${seconds} s"
    }
}

private val zone: ZoneId get() = ZoneId.systemDefault()

fun parseInstantOrNull(iso: String?): Instant? {
    if (iso.isNullOrBlank()) return null
    return runCatching { Instant.parse(iso) }.getOrNull()
}

fun formatDateTime(iso: String?): String {
    val instant = parseInstantOrNull(iso) ?: return "—"
    return DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.FRENCH).withZone(zone).format(instant)
}

fun formatDate(iso: String?): String {
    val instant = parseInstantOrNull(iso) ?: return "—"
    return DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH).withZone(zone).format(instant)
}

fun formatTime(iso: String?): String {
    val instant = parseInstantOrNull(iso) ?: return "—"
    return DateTimeFormatter.ofPattern("HH:mm:ss", Locale.FRENCH).withZone(zone).format(instant)
}

fun formatShortDateTime(iso: String?): String {
    val instant = parseInstantOrNull(iso) ?: return "—"
    return DateTimeFormatter.ofPattern("dd/MM HH:mm", Locale.FRENCH).withZone(zone).format(instant)
}

fun formatRelativeTime(iso: String?, now: Instant = Instant.now()): String {
    val instant = parseInstantOrNull(iso) ?: return "—"
    val seconds = java.time.Duration.between(instant, now).seconds
    if (seconds < 0) return formatShortDateTime(iso)
    return when {
        seconds < 60 -> "à l'instant"
        seconds < 3600 -> "il y a ${seconds / 60} min"
        seconds < 86400 -> "il y a ${seconds / 3600} h"
        seconds < 7 * 86400 -> "il y a ${seconds / 86400} j"
        else -> formatDate(iso)
    }
}

fun formatRelativeFuture(iso: String?, now: Instant = Instant.now()): String {
    val instant = parseInstantOrNull(iso) ?: return "—"
    val seconds = java.time.Duration.between(now, instant).seconds
    if (seconds <= 0) return formatShortDateTime(iso)
    return when {
        seconds < 60 -> "dans moins d'une minute"
        seconds < 3600 -> "dans ${seconds / 60} min"
        seconds < 86400 -> "dans ${seconds / 3600} h"
        else -> formatShortDateTime(iso)
    }
}

fun humanizeKey(key: String): String {
    val leaf = key.substringAfterLast('.').replace('_', ' ').trim()
    if (leaf.isEmpty()) return key
    return leaf.replaceFirstChar { it.uppercase(Locale.FRENCH) }
}

fun absoluteProgress(position: Double?, duration: Double?): Float {
    if (position == null || duration == null || duration <= 0.0) return 0f
    return (position / duration).toFloat().coerceIn(0f, 1f)
}

fun versionLabel(versionName: String, versionCode: Int): String = "v$versionName ($versionCode)"

fun formatPercent(fraction: Float): String = "${(abs(fraction) * 100).toInt()} %"
