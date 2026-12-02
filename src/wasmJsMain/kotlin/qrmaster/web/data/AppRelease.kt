package qrmaster.web.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Latest Android app release, read at runtime from this website's own
 * release feed (/app/version.json, served from the same domain as the
 * site). The APK itself is served from the same domain too
 * (/app/Kitnook.apk) — no external host is involved in the download.
 */
data class AppReleaseInfo(
    val versionName: String,
    val versionCode: Long,
    val apkUrl: String
) {
    /** File name for the browser download (last path segment of the APK URL). */
    val fileName: String
        get() = apkUrl.substringAfterLast('/').ifBlank { "Kitnook.apk" }
}

/** Same-domain release feed (version name/code + APK path). */
const val RELEASE_FEED_URL = "/app/version.json"

/** Same-domain APK path, used when the feed cannot be loaded. */
const val APP_APK_PATH = "/app/Kitnook.apk"

/** Returns the latest release info, or null if the feed is unreachable/invalid. */
suspend fun fetchAppRelease(): AppReleaseInfo? {
    return try {
        val text = httpRequest("GET", RELEASE_FEED_URL)
        val obj = Json.parseToJsonElement(text).jsonObject
        val apkUrl = obj["apkUrl"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
            ?: return null
        val name = obj["versionName"]?.jsonPrimitive?.content.orEmpty()
        val code = obj["versionCode"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L
        AppReleaseInfo(versionName = name, versionCode = code, apkUrl = apkUrl)
    } catch (e: Exception) {
        null
    }
}
