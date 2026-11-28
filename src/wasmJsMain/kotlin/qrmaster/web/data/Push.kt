package qrmaster.web.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Web Push — website ke browser notifications (Admin v0.11).
 *
 * Pravah: Notifications page par "Turn On" -> browser permission ->
 * PushManager subscription (Platform.kt ke JS bridge se) -> yahan se
 * Worker POST /v1/push/subscribe (Firebase token ke saath). Admin jab
 * Panel se browser push bhejta hai to Worker ka cron asal encrypted
 * push har subscription ko bhejta hai; qm-sw.js use dikhata hai.
 *
 * VAPID PUBLIC key yahan khule aam hai — yahi uska design hai (ye
 * chabi sirf subscription banane ke kaam aati hai). Private key sirf
 * Worker ke secret me hai, yahan kabhi nahi aati.
 */
object PushApi {
    private val json = Json { ignoreUnknownKeys = true }
    private const val API_BASE = "https://linktoqr-payment-api.ayansikligar98.workers.dev"

    const val VAPID_PUBLIC_KEY =
        "BO26aXZ-fIr8M-5lk1ZSDuavXav0yeXHuso7lTgvgHd_1fshmWOL2QWI2wj1RaeVBFkNuy6kgGhzd4NTsDOlKdc"

    /** subJson = PushSubscription.toJSON() ki asal shakal:
     *  {"endpoint":"...","keys":{"p256dh":"...","auth":"..."}} */
    suspend fun subscribe(subJson: String): Boolean = post("/v1/push/subscribe", subJson)

    suspend fun unsubscribe(endpoint: String): Boolean {
        val body = "{\"endpoint\":" + jsonStr(endpoint) + "}"
        return post("/v1/push/unsubscribe", body)
    }

    private fun jsonStr(s: String): String =
        "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

    private suspend fun post(path: String, bodyJson: String): Boolean {
        val token = FirebaseApi.validToken() ?: return false
        return try {
            val res = httpRequest("POST", API_BASE + path, bodyJson, token)
            json.parseToJsonElement(res).jsonObject["ok"]?.jsonPrimitive?.content == "true"
        } catch (e: Exception) {
            false
        }
    }
}
