package org.siloserver.admin.data

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DataParsingTest {

    @Test
    fun normalizeBaseUrl_addsSchemeAndTrims() {
        assertEquals("http://192.168.1.20:8090", AdminRepository.normalizeBaseUrl("192.168.1.20:8090"))
        assertEquals("https://silo.example.com", AdminRepository.normalizeBaseUrl(" https://silo.example.com/ "))
        assertEquals("http://silo.local:8090", AdminRepository.normalizeBaseUrl("http://silo.local:8090///"))
        assertEquals("", AdminRepository.normalizeBaseUrl("   "))
    }

    @Test
    fun errorMessageFrom_readsDetailAndFieldErrors() {
        assertEquals(
            "Identifiants invalides.",
            errorMessageFrom("""{"detail":"Identifiants invalides."}""", "Erreur"),
        )
        assertEquals(
            "Valeur trop longue (body.name)",
            errorMessageFrom("""{"errors":[{"message":"Valeur trop longue","location":"body.name"}]}""", "Erreur"),
        )
        assertEquals("Erreur", errorMessageFrom("pas du json", "Erreur"))
        assertEquals("Erreur", errorMessageFrom("", "Erreur"))
    }

    @Test
    fun formatBytes_usesFrenchUnits() {
        assertEquals("0 o", formatBytes(0))
        assertEquals("512 o", formatBytes(512))
        assertEquals("1,0 Ko", formatBytes(1024))
        assertEquals("1,5 Mo", formatBytes(1572864))
    }

    @Test
    fun humanizeKey_readsLeaf() {
        assertEquals("Buffering quality mode", humanizeKey("playback.buffering_quality_mode"))
        assertEquals("Max requêtes", humanizeKey("requests.max_requêtes"))
    }

    @Test
    fun resolveUrl_handlesAbsoluteRelativeAndBlank() {
        assertNull(resolveUrl("http://srv:8090", null))
        assertNull(resolveUrl("http://srv:8090", "  "))
        assertEquals("http://srv:8090/poster/1.jpg", resolveUrl("http://srv:8090/", "/poster/1.jpg"))
        assertEquals("https://cdn.example.com/a.jpg", resolveUrl("http://srv:8090", "https://cdn.example.com/a.jpg"))
    }

    @Test
    fun formatDurationCompact_formatsHoursAndMinutes() {
        assertEquals("0 min", formatDurationCompact(0))
        assertEquals("45 s", formatDurationCompact(45))
        assertEquals("12 min", formatDurationCompact(12 * 60))
        assertEquals("2 h 05", formatDurationCompact(2 * 3600 + 5 * 60))
        assertEquals("3 h", formatDurationCompact(3 * 3600))
    }

    @Test
    fun accountAndProfile_parseFlags() {
        val account = Account.from(
            buildJsonObject {
                put("id", "7")
                put("username", "admin")
                put("email", "admin@example.com")
                put("role", "admin")
                putJsonArray("permissions") { add(kotlinx.serialization.json.JsonPrimitive("admin")) }
            },
        )
        assertTrue(account.isAdmin)
        assertEquals("admin", account.username)

        val profile = Profile.from(
            buildJsonObject {
                put("id", "3")
                put("name", "Maison")
                put("is_primary", true)
                put("has_pin", true)
            },
        )
        assertTrue(profile.isPrimary)
        assertTrue(profile.hasPin)
        assertEquals("Maison", profile.name)

        val user = Profile.from(buildJsonObject { put("id", "4"); put("name", "Invité") })
        assertFalse(user.isPrimary)
        assertFalse(user.hasPin)
    }

    @Test
    fun dashboardStats_andTimeseries_parse() {
        val stats = DashboardStats.from(
            buildJsonObject {
                put("total_items", 120)
                put("total_files", 340)
                put("total_users", 5)
                put("active_streams", 2)
                put("total_storage_bytes", 9876543210L)
            },
        )
        assertEquals(120L, stats.totalItems)
        assertEquals(2L, stats.activeStreams)
        assertEquals(9876543210L, stats.totalStorageBytes)

        val series = Timeseries.from(
            buildJsonObject {
                put("egress_bytes", 2048)
                putJsonArray("points") {
                    add(
                        buildJsonObject {
                            put("t", "2026-12-29T10:00:00Z")
                            put("streams", 3)
                            put("direct", 1)
                            put("remux", 1)
                            put("transcode", 1)
                            put("egress_kbps", 4500.0)
                        },
                    )
                }
            },
        )
        assertEquals(1, series.points.size)
        assertEquals(3L, series.points.first().streams)
        assertEquals(4500.0, series.points.first().egressKbps, 0.01)
    }

    @Test
    fun mediaRequest_parsesStatusAndOutcome() {
        val pending = MediaRequestItem.from(
            buildJsonObject {
                put("id", "r1")
                put("title", "Dune")
                put("year", 2021)
                put("media_type", "movie")
                put("status", "pending")
                put("requested_by_user_id", "2")
            },
        )
        assertTrue(pending.isPending)
        assertFalse(pending.isFailed)
        assertEquals("En attente", pending.statusLabel)

        val failed = MediaRequestItem.from(
            buildJsonObject {
                put("id", "r2")
                put("title", "Dune")
                put("status", "approved")
                put("outcome", "failed")
                put("last_error", "Indexeur indisponible")
            },
        )
        assertTrue(failed.isFailed)
        assertEquals("Échouée", failed.statusLabel)
        assertEquals("Indexeur indisponible", failed.lastError)
    }

    @Test
    fun issue_parsesTargetAndCount() {
        val issue = IssueItem.from(
            buildJsonObject {
                put("id", "i1")
                put("etag", "\"abc\"")
                put("status", "open")
                put("category", "subtitle")
                put("report_count", 4)
                putJsonObject("target") {
                    put("title", "Interstellar")
                    put("year", 2014)
                }
            },
        )
        assertEquals("Interstellar", issue.title)
        assertEquals(2014, issue.year)
        assertEquals(4L, issue.reportCount)
        assertEquals("\"abc\"", issue.etag)
        assertEquals("Ouvert", issue.statusLabel)
    }

    @Test
    fun library_parsesPathsAndWarning() {
        val library = LibraryItem.from(
            buildJsonObject {
                put("id", "l1")
                put("name", "Films")
                put("type", "movies")
                put("enabled", true)
                putJsonArray("paths") { add(kotlinx.serialization.json.JsonPrimitive("/media/films")) }
                put("scan_warning_message", "Dossier introuvable")
                put("realtime_monitoring", true)
            },
        )
        assertEquals("Films", library.name)
        assertEquals(listOf("/media/films"), library.paths)
        assertTrue(library.realtimeMonitoring)
        assertEquals("Dossier introuvable", library.scanWarningMessage)
        assertEquals("Films", libraryTypeLabel(library.type))
    }

    @Test
    fun taskAndBackups_parseNestedObjects() {
        val task = TaskItem.from(
            buildJsonObject {
                put("key", "scan_libraries")
                put("name", "Scan des bibliothèques")
                put("category", "libraries")
                put("state", "idle")
                putJsonObject("last_execution") {
                    put("status", "failed")
                    put("error_message", "Chemin manquant")
                    put("completed_at", "2026-12-29T09:00:00Z")
                }
            },
        )
        assertEquals("Scan des bibliothèques", task.name)
        assertEquals("failed", task.lastStatus)
        assertEquals("Chemin manquant", task.lastErrorMessage)

        val backups = BackupsState.from(
            buildJsonObject {
                put("enabled", true)
                put("busy", false)
                put("destination_available", true)
                put("destination", "s3")
                put("keep", 7)
                putJsonArray("warnings") {
                    add(buildJsonObject { put("message", "Espace faible") })
                }
                putJsonArray("items") {
                    add(
                        buildJsonObject {
                            put("id", "b1")
                            put("kind", "scheduled")
                            put("status", "completed")
                            put("size_bytes", 1048576)
                            put("encrypted", true)
                            put("clean", true)
                            putJsonArray("objects") { add(kotlinx.serialization.json.JsonPrimitive("a")); add(kotlinx.serialization.json.JsonPrimitive("b")) }
                        },
                    )
                }
            },
        )
        assertTrue(backups.enabled)
        assertEquals("s3", backups.destination)
        assertEquals(listOf("Espace faible"), backups.warnings)
        assertEquals(1, backups.items.size)
        assertEquals(2, backups.items.first().objectCount)
        assertTrue(backups.items.first().encrypted)
    }

    @Test
    fun jsonHelpers_handleNullsAndStrings() {
        val obj: JsonObject = buildJsonObject {
            put("name", "x")
            put("nothing", kotlinx.serialization.json.JsonNull)
        }
        assertEquals("x", obj.text("name"))
        assertNull(obj.text("nothing"))
        assertNull(obj.long("name"))
        assertNull(obj.flag("nothing"))
    }
}
