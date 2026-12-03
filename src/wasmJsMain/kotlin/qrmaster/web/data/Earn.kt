package qrmaster.web.data

import kotlinx.browser.window
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import qrmaster.web.calc.Sha256
import kotlin.random.Random

// ── Earn engine — a faithful port of the Android app's earn/EarnApi.kt +
// earn/EarnLogic.kt + wallet/premium/referral/support flows.
//
// Every money write follows the app's exact shapes:
//   1) read the FRESH user doc, 2) decide with the ported logic,
//   3) ONE atomic :commit with deterministic ids + exists preconditions,
//   4) the admin-fund deduction rides in the SAME commit.
// Fund missing/short -> fail closed (PAUSED). Nothing is invented locally.
//
// Web divergences (documented, money-safe):
//  - The notification-toggle reconcile (debt creation / toggle ban) is NOT
//    run: it is driven by the Android app's notification-permission state,
//    which a website cannot observe. The start-of-day spin-debt APPLICATION
//    (pure field logic) IS mirrored exactly.
//  - Notification extra spins are therefore displayed but not spendable on
//    the web (extraSpinsAvailable with notifEnabled = false).
//  - deviceIdHash is a persistent per-browser hash (localStorage id,
//    SHA-256, first 40 hex chars — the app's format), source "web".

const val PAUSED_MSG = "Rewards are paused right now. They will be back soon."
const val FROZEN_MSG = "❄️ Your wallet is frozen"
const val BAN_MSG = "Earning is paused for today because notifications were turned off and on repeatedly. It will be available again tomorrow."
const val CHECKIN_MSG = "Please check in first — then today's spins will unlock."
const val APPLY_FIRST_MSG = "Please apply first — then this task will start for you."
const val APPLY_EXPIRED_MSG = "Time expired — the days are over, so no reward will be given. Apply again and try once more."

private const val FS_DOCS =
    "https://firestore.googleapis.com/v1/projects/${FirebaseConfig.PROJECT_ID}/databases/(default)/documents"
private const val FS_COMMIT = "$FS_DOCS:commit"
private const val FS_RUNQUERY = "$FS_DOCS:runQuery"

private val earnJson = Json { ignoreUnknownKeys = true }

// ───────────────────────── Firestore value codec ─────────────────────────

fun fsStr(v: String): JsonObject = buildJsonObject { put("stringValue", JsonPrimitive(v)) }
fun fsInt(v: Long): JsonObject = buildJsonObject { put("integerValue", JsonPrimitive(v.toString())) }
fun fsBool(v: Boolean): JsonObject = buildJsonObject { put("booleanValue", JsonPrimitive(v)) }
fun fsTs(ms: Long): JsonObject = buildJsonObject { put("timestampValue", JsonPrimitive(isoFromMsE(ms))) }
fun fsMap(fields: Map<String, JsonObject>): JsonObject = buildJsonObject {
    put("mapValue", buildJsonObject { put("fields", JsonObject(fields)) })
}

fun isoFromMsE(ms: Long): String {
    val days = floorDivL(ms, 86400000L)
    var rem = ms - days * 86400000L
    val hh = rem / 3600000L; rem -= hh * 3600000L
    val mm = rem / 60000L; rem -= mm * 60000L
    val ss = rem / 1000L
    val mss = rem - ss * 1000L
    val (y, mo, d) = civilFromDaysE(days)
    fun p2(v: Long) = v.toString().padStart(2, '0')
    return "$y-${p2(mo)}-${p2(d)}T${p2(hh)}:${p2(mm)}:${p2(ss)}.${mss.toString().padStart(3, '0')}Z"
}

fun civilFromDaysE(zIn: Long): Triple<Long, Long, Long> {
    val z = zIn + 719468L
    val era = floorDivL(z, 146097L)
    val doe = z - era * 146097L
    val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
    var y = yoe + era * 400L
    val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
    val mp = (5L * doy + 2L) / 153L
    val d = doy - (153L * mp + 2L) / 5L + 1L
    val m = if (mp < 10L) mp + 3L else mp - 9L
    if (m <= 2L) y += 1L
    return Triple(y, m, d)
}

fun floorDivL(a: Long, b: Long): Long {
    val q = a / b
    return if ((a % b != 0L) && ((a < 0) != (b < 0))) q - 1 else q
}

fun parseIsoMsE(iso: String): Long {
    return try {
        val datePart = iso.substring(0, 10)
        val timePart = iso.substring(11, 19)
        val y = datePart.substring(0, 4).toInt()
        val mo = datePart.substring(5, 7).toInt()
        val d = datePart.substring(8, 10).toInt()
        val h = timePart.substring(0, 2).toInt()
        val mi = timePart.substring(3, 5).toInt()
        val s = timePart.substring(6, 8).toInt()
        val fracMs = if (iso.length > 20 && iso[19] == '.') {
            iso.substring(20).takeWhile { it.isDigit() }.padEnd(3, '0').take(3).toIntOrNull() ?: 0
        } else 0
        val yy = if (mo <= 2) y - 1 else y
        val era = if (yy >= 0) yy / 400 else -((-yy + 399) / 400)
        val yoe = yy - era * 400
        val mp = (mo + 9) % 12
        val doy = (153 * mp + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        val days = era * 146097L + doe - 719468L
        ((days * 24 + h) * 60 + mi) * 60000L + s * 1000L + fracMs
    } catch (e: Exception) { 0L }
}

/** IST date string (yyyy-MM-dd) for an epoch-ms instant. */
fun istDateOf(ms: Long): String {
    val ist = ms + (5 * 60 + 30) * 60000L
    val days = floorDivL(ist, 86400000L)
    val (y, m, d) = civilFromDaysE(days)
    return y.toString().padStart(4, '0') + "-" + m.toString().padStart(2, '0') + "-" + d.toString().padStart(2, '0')
}

fun todayIstE(): String = istDateOf(nowMillis())
fun yesterdayIstE(): String = istDateOf(nowMillis() - 86400000L)

// ───────────────────────── Field readers (typed-value JSON) ────────────────

fun JsonObject.eStr(key: String): String =
    this[key]?.jsonObject?.get("stringValue")?.jsonPrimitive?.content ?: ""

fun JsonObject.eLong(key: String): Long {
    val f = this[key]?.jsonObject ?: return 0L
    return f["integerValue"]?.jsonPrimitive?.content?.toLongOrNull()
        ?: f["doubleValue"]?.jsonPrimitive?.content?.toDoubleOrNull()?.toLong() ?: 0L
}

fun JsonObject.eBool(key: String): Boolean =
    this[key]?.jsonObject?.get("booleanValue")?.jsonPrimitive?.content?.toBooleanStrictOrNull() ?: false

fun JsonObject.eHas(key: String): Boolean = this.containsKey(key)

fun JsonObject.eTsMs(key: String): Long {
    val f = this[key]?.jsonObject ?: return 0L
    f["timestampValue"]?.jsonPrimitive?.content?.let { return parseIsoMsE(it) }
    f["integerValue"]?.jsonPrimitive?.content?.toLongOrNull()?.let { return it }
    f["stringValue"]?.jsonPrimitive?.content?.let { s ->
        val t = s.trim()
        t.toLongOrNull()?.let { return it }
        return parseIsoMsE(t)
    }
    return 0L
}

fun JsonObject.eDouble(key: String): Double? {
    val f = this[key]?.jsonObject ?: return null
    return f["doubleValue"]?.jsonPrimitive?.content?.toDoubleOrNull()
        ?: f["integerValue"]?.jsonPrimitive?.content?.toDoubleOrNull()
        ?: f["stringValue"]?.jsonPrimitive?.content?.trim()?.toDoubleOrNull()
}

fun JsonObject.eMapKeys(key: String): Set<String> {
    val mv = this[key]?.jsonObject?.get("mapValue")?.jsonObject ?: return emptySet()
    return mv["fields"]?.jsonObject?.keys ?: emptySet()
}

/** Text field that may be a plain string or an array of strings (task conditions). */
fun JsonObject.eText(key: String): String {
    val f = this[key]?.jsonObject ?: return ""
    f["stringValue"]?.jsonPrimitive?.content?.let { return it }
    val arr = f["arrayValue"]?.jsonObject?.get("values") as? JsonArray ?: return ""
    return arr.mapNotNull { (it as? JsonObject)?.get("stringValue")?.jsonPrimitive?.content }
        .joinToString("\n")
}

// ───────────────────────── HTTP primitives ─────────────────────────────────

sealed interface DocFetch {
    data class Found(val fields: JsonObject) : DocFetch
    data object Missing : DocFetch
    data class Fail(val message: String) : DocFetch
}

suspend fun fsGetDoc(path: String, token: String?): DocFetch {
    return try {
        val res = httpRequest("GET", "$FS_DOCS/$path", token = token)
        val doc = earnJson.parseToJsonElement(res).jsonObject
        val fields = doc["fields"]?.jsonObject ?: JsonObject(emptyMap())
        DocFetch.Found(fields)
    } catch (e: HttpException) {
        if (e.status == 404) DocFetch.Missing else DocFetch.Fail("HTTP ${e.status}")
    } catch (e: Exception) {
        DocFetch.Fail(e.message ?: "network")
    }
}

/** One write in a commit batch (Firestore REST commit format). */
fun updateWriteJson(
    path: String,
    fields: Map<String, JsonObject>,
    mask: List<String>?,
    exists: Boolean?
): JsonObject = buildJsonObject {
    put("update", buildJsonObject {
        put("name", JsonPrimitive("projects/${FirebaseConfig.PROJECT_ID}/databases/(default)/documents/$path"))
        put("fields", JsonObject(fields))
    })
    if (!mask.isNullOrEmpty()) {
        put("updateMask", buildJsonObject {
            put("fieldPaths", buildJsonArray { mask.forEach { add(JsonPrimitive(it)) } })
        })
    }
    if (exists != null) {
        put("currentDocument", buildJsonObject { put("exists", JsonPrimitive(exists)) })
    }
}

/**
 * Atomic :commit. Returns null on success, otherwise an INTERNAL code —
 * "DENIED" (permission denied), "EXISTS" (precondition / already-exists),
 * or "FAILED" (anything else). The raw protocol text ("HTTP 403
 * PERMISSION_DENIED on commit") must NEVER reach the user: it once leaked
 * verbatim into the Withdraw dialog. Callers that surface the failure pass
 * the code through [userCommitError]; the one internal branch that reads
 * it (referral REF-07/REF-08) matches on these codes.
 */
suspend fun fsCommit(writes: List<JsonObject>, token: String): String? {
    return try {
        val body = buildJsonObject {
            put("writes", buildJsonArray { writes.forEach { add(it) } })
        }
        httpRequest("POST", FS_COMMIT, body.toString(), token)
        null
    } catch (e: HttpException) {
        val status = try {
            earnJson.parseToJsonElement(e.body).jsonObject["error"]?.jsonObject?.get("status")
                ?.jsonPrimitive?.content ?: ""
        } catch (x: Exception) { "" }
        when {
            status == "PERMISSION_DENIED" || e.status == 403 -> "DENIED"
            status == "FAILED_PRECONDITION" || status == "ALREADY_EXISTS" || e.status == 409 -> "EXISTS"
            else -> "FAILED"
        }
    } catch (e: Exception) {
        "FAILED"
    }
}

const val COMMIT_DENIED_MSG =
    "This action couldn't be completed — it's not allowed for your account right now. Please try again later, or contact support if it keeps happening."
const val COMMIT_FAILED_MSG =
    "Something went wrong. Please check your connection and try again."

/** The one frozen-wallet sentence used everywhere (wallet banner, withdraw
 *  dialog, flow errors): the fact, the admin's reason when one is stored,
 *  and what is paused — earning AND withdrawals, matching the rules (a
 *  frozen wallet cannot withdraw; an older banner wrongly said it could). */
fun frozenWalletText(reason: String?): String =
    "❄️ Your wallet is frozen" +
        (reason?.takeIf { it.isNotBlank() }?.let { " — $it" } ?: "") +
        ". Earning and withdrawals are paused until it is unfrozen."

/**
 * User-facing text for a failed [fsCommit] — never the raw code or any
 * protocol string. Re-reads the user: if the wallet is frozen (including a
 * freeze that landed mid-flow, after the caller's own pre-check raced it),
 * the message says so plainly; otherwise a calm generic for the failure.
 */
suspend fun userCommitError(code: String, token: String): String {
    val u = try { EarnApi.freshUser(token) } catch (e: Exception) { null }
    if (u?.walletFrozen == true) return frozenWalletText(u.walletFreezeReason)
    return if (code == "DENIED") COMMIT_DENIED_MSG else COMMIT_FAILED_MSG
}

/** Masked PATCH (creates the doc when missing, like the app's patchDoc). */
suspend fun fsPatchDoc(path: String, fields: Map<String, JsonObject>, mask: List<String>, token: String) {
    val q = mask.joinToString("&") { "updateMask.fieldPaths=$it" }
    val body = buildJsonObject { put("fields", JsonObject(fields)) }
    httpRequest("PATCH", "$FS_DOCS/$path?$q", body.toString(), token)
}

/** Creates a doc with a server auto-id; returns the resource name. */
suspend fun fsCreateDoc(collection: String, fields: Map<String, JsonObject>, token: String): String {
    val body = buildJsonObject { put("fields", JsonObject(fields)) }
    val res = httpRequest("POST", "$FS_DOCS/$collection", body.toString(), token)
    return earnJson.parseToJsonElement(res).jsonObject["name"]?.jsonPrimitive?.content ?: ""
}

/** Lists a collection (pageSize=100): (id, fields) pairs; null on failure. */
suspend fun fsListCollection(path: String, token: String?): List<Pair<String, JsonObject>>? {
    return try {
        val res = httpRequest("GET", "$FS_DOCS/$path?pageSize=100", token = token)
        val docs = earnJson.parseToJsonElement(res).jsonObject["documents"] as? JsonArray
            ?: return emptyList()
        docs.mapNotNull { el ->
            val d = (el as? JsonObject) ?: return@mapNotNull null
            val name = d["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
            name.substringAfterLast("/") to (d["fields"]?.jsonObject ?: JsonObject(emptyMap()))
        }
    } catch (e: HttpException) {
        if (e.status == 404) emptyList() else null
    } catch (e: Exception) {
        null
    }
}

/**
 * field == value query — the app's strategy: ordered (createdAt DESC +
 * limit) first; if Firestore refuses (missing index), equality-only with
 * client-side sort + trim.
 */
suspend fun fsQueryEq(
    collection: String, field: String, value: String, limit: Int, token: String
): List<Pair<String, JsonObject>>? {
    suspend fun run(ordered: Boolean): List<Pair<String, JsonObject>>? {
        return try {
            val q = buildJsonObject {
                put("structuredQuery", buildJsonObject {
                    put("from", buildJsonArray {
                        add(buildJsonObject { put("collectionId", JsonPrimitive(collection)) })
                    })
                    put("where", buildJsonObject {
                        put("fieldFilter", buildJsonObject {
                            put("field", buildJsonObject { put("fieldPath", JsonPrimitive(field)) })
                            put("op", JsonPrimitive("EQUAL"))
                            put("value", fsStr(value))
                        })
                    })
                    if (ordered) {
                        put("orderBy", buildJsonArray {
                            add(buildJsonObject {
                                put("field", buildJsonObject { put("fieldPath", JsonPrimitive("createdAt")) })
                                put("direction", JsonPrimitive("DESCENDING"))
                            })
                        })
                        put("limit", JsonPrimitive(limit))
                    }
                })
            }
            val res = httpRequest("POST", FS_RUNQUERY, q.toString(), token)
            val arr = earnJson.parseToJsonElement(res) as? JsonArray ?: return emptyList()
            arr.mapNotNull { el ->
                val doc = (el as? JsonObject)?.get("document") as? JsonObject ?: return@mapNotNull null
                val name = doc["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
                name.substringAfterLast("/") to (doc["fields"]?.jsonObject ?: JsonObject(emptyMap()))
            }
        } catch (e: Exception) {
            null
        }
    }
    val ordered = run(true)
    if (ordered != null) return ordered
    val plain = run(false) ?: return null
    return plain.sortedByDescending { it.second.eTsMs("createdAt") }.take(limit)
}

/** Random UUID v4 (for commit doc ids, same role as the app's UUID.randomUUID()). */
fun randomUuid(): String {
    val hex = "0123456789abcdef"
    fun r(n: Int): String = buildString { repeat(n) { append(hex[Random.nextInt(16)]) } }
    return r(8) + "-" + r(4) + "-4" + r(3) + "-" + "89ab"[Random.nextInt(4)] + r(3) + "-" + r(12)
}

/** Persistent per-browser device hash — the app's format (SHA-256, 40 hex). */
fun webDeviceHash(): String {
    return try {
        val ls = window.localStorage
        var id = ls.getItem("qm_device_id")
        if (id.isNullOrBlank()) {
            id = randomUuid()
            ls.setItem("qm_device_id", id)
        }
        Sha256.hex40("$id|qrmaster.web")
    } catch (e: Exception) {
        ""
    }
}

// ───────────────────────── Ported pure logic (EarnLogic) ───────────────────

object SpinLogic {
    data class Config(
        val dailyFree: Int = 3,
        // Premium 5 / Normal 3 (Ayan ka naya niyam 2026-12-02 — purana
        // Premium 10 supersede; live settings me bhi 5 hi hai).
        val dailyPremium: Int = 5,
        val minWithdrawPaise: Long = 2000L,
        val prize1: Long = 100L,
        val prize2: Long = 200L,
        val a2: Int = 20, val a1: Int = 49,
        val b2: Int = 0, val b1: Int = 15,
        val c2: Int = 0, val c1: Int = 3,
        val e2: Int = 0, val e1: Int = 2,
        val f2: Int = 0, val f1: Int = 1,
        val gJackpotPct: Double = 1.0,
        val a5Pct: Double = 1.0,
        val jackpotPct: Double = 0.90,
        val win10Pct: Double = 0.05,
        val win15Pct: Double = 0.03,
        val win20Pct: Double = 0.02,
        val notifRewardSpins: Int = 3,
        val notifBanLimit: Int = 6,
        val adRewardPaise: Long = 5L,
        val adDailyCap: Int = 5,
        // SIRF WEBSITE (Ayan 2026-11-28): BLNT ka itna % sabse chhote
        // ₹ inaam me badalta hai. Android app is key ko nahi padhta.
        val blntCutPct: Int = 50
    ) {
        companion object {
            fun fromSettings(raw: Map<String, Double>): Config {
                fun intOf(key: String, def: Int, min: Int, max: Int): Int {
                    val v = raw[key] ?: return def
                    val i = v.toInt()
                    return if (i in min..max) i else def
                }
                fun longOf(key: String, def: Long, min: Long, max: Long): Long {
                    val v = raw[key] ?: return def
                    val l = v.toLong()
                    return if (l in min..max) l else def
                }
                fun pctOf(key: String, def: Double): Double {
                    val v = raw[key] ?: return def
                    return if (v >= 0.0 && v <= 100.0) v else def
                }
                return Config(
                    dailyFree = intOf("spinDailyFree", 3, 0, 50),
                    dailyPremium = intOf("spinDailyPremium", 5, 0, 50),
                    minWithdrawPaise = longOf("spinMinWithdrawPaise", 2000L, 100, 1000000),
                    prize1 = longOf("spinPrize1", 100L, 0, 100000),
                    prize2 = longOf("spinPrize2", 200L, 0, 100000),
                    a2 = intOf("spinA2", 20, 0, 100),
                    a1 = intOf("spinA1", 49, 0, 100),
                    b2 = intOf("spinB2", 0, 0, 100),
                    b1 = intOf("spinB1", 15, 0, 100),
                    c2 = intOf("spinC2", 0, 0, 100),
                    c1 = intOf("spinC1", 3, 0, 100),
                    e2 = intOf("spinE2", 0, 0, 100),
                    e1 = intOf("spinE1", 2, 0, 100),
                    f2 = intOf("spinF2", 0, 0, 100),
                    f1 = intOf("spinF1", 1, 0, 100),
                    gJackpotPct = pctOf("spinGJackpotPct", 1.0),
                    a5Pct = pctOf("spinA5Pct", 1.0),
                    jackpotPct = pctOf("spinJackpotPct", 0.90),
                    win10Pct = pctOf("spinWin10Pct", 0.05),
                    win15Pct = pctOf("spinWin15Pct", 0.03),
                    win20Pct = pctOf("spinWin20Pct", 0.02),
                    notifRewardSpins = intOf("notifRewardSpins", 3, 0, 50),
                    notifBanLimit = intOf("notifToggleBanLimit", 6, 0, 100),
                    adRewardPaise = longOf("adRewardPaise", 5L, 0, 100000),
                    adDailyCap = intOf("adDailyCap", 5, 0, 50),
                    blntCutPct = intOf("spinWebBlntCutPct", 50, 0, 100)
                )
            }
        }
    }

    fun isEarnBanned(earnBanDate: String?, todayIst: String?): Boolean =
        earnBanDate != null && todayIst != null && earnBanDate == todayIst

    fun extraSpinsAvailable(rewardSpins: Int, notifSpinsUsed: Int, notifEnabled: Boolean): Int {
        if (!notifEnabled) return 0
        var left = rewardSpins - notifSpinsUsed
        if (left < 0) left = 0
        if (left > rewardSpins) left = rewardSpins
        return left
    }

    fun giftSpinsAvailable(giftSpins: Int, giftSpinsUsed: Int): Int {
        var left = giftSpins - giftSpinsUsed
        if (left < 0) left = 0
        if (left > giftSpins) left = giftSpins
        return left
    }

    fun debtAppliedToday(spinDebt: Int, baseUsed: Int, dailyLimit: Int): Int {
        var room = dailyLimit - baseUsed
        if (room < 0) room = 0
        return minOf(maxOf(0, spinDebt), room)
    }

    fun usedForToday(spinDate: String?, usedToday: Int, todayIst: String?): Int =
        if (spinDate != null && todayIst != null && spinDate == todayIst) usedToday else 0

    fun dailyLimit(cfg: Config, premium: Boolean): Int =
        if (premium) cfg.dailyPremium else cfg.dailyFree

    fun spinsLeft(cfg: Config, premium: Boolean, spinDate: String?, usedToday: Int, todayIst: String): Int {
        val left = dailyLimit(cfg, premium) - usedForToday(spinDate, usedToday, todayIst)
        return maxOf(0, left)
    }

}


object CheckinLogic {
    fun isCheckedIn(checkinDate: String?, todayIst: String?): Boolean =
        todayIst != null && todayIst == checkinDate

    fun canSpin(checkinDate: String?, todayIst: String?): Boolean = isCheckedIn(checkinDate, todayIst)

    fun nextStreak(checkinDate: String?, streak: Int, todayIst: String, yesterdayIst: String): Int {
        if (isCheckedIn(checkinDate, todayIst)) return maxOf(0, streak)
        if (checkinDate != null && checkinDate == yesterdayIst) return maxOf(0, streak) + 1
        return 1
    }

    fun isMilestone(streak: Int): Boolean = streak > 0 && streak % 7 == 0
}

object BonusLogic {
    const val MSG_INVALID = "Invalid bonus code"
    const val MSG_EXPIRED = "This bonus code has expired"
    const val MSG_USED = "You have already used this code"

    const val OK = 0; const val NOT_FOUND = 1; const val EXPIRED = 2; const val ALREADY_USED = 3

    fun classify(
        found: Boolean, deleted: Boolean, active: Boolean,
        usageLimit: Long, usedCount: Long, alreadyRedeemed: Boolean
    ): Int {
        if (!found) return NOT_FOUND
        if (deleted || !active || (usageLimit > 0 && usedCount >= usageLimit)) return EXPIRED
        if (alreadyRedeemed) return ALREADY_USED
        return OK
    }

    fun messageFor(cls: Int): String = when (cls) {
        NOT_FOUND -> MSG_INVALID
        EXPIRED -> MSG_EXPIRED
        ALREADY_USED -> MSG_USED
        else -> ""
    }

    fun normalize(raw: String?): String = raw?.trim()?.uppercase() ?: ""
}

object TaskLogic {
    const val MSG_NOT_FOUND = "Task not found"
    const val MSG_ENDED = "This task has ended"
    const val MSG_FULL = "This task is full now. Try another task."
    const val MSG_DONE = "You already completed this task"
    const val MSG_PENDING = "Your proof is waiting for approval"

    const val OK = 0; const val NOT_FOUND = 1; const val ENDED = 2
    const val FULL = 3; const val DONE = 4; const val PENDING = 5

    fun classify(
        found: Boolean, deleted: Boolean, active: Boolean,
        usageLimit: Long, usedCount: Long, existingStatus: String?
    ): Int {
        if (!found) return NOT_FOUND
        if (deleted || !active) return ENDED
        if (existingStatus == "claimed" || existingStatus == "approved") return DONE
        if (existingStatus == "pending") return PENDING
        if (usageLimit > 0 && usedCount >= usageLimit) return FULL
        return OK
    }

    fun messageFor(cls: Int): String = when (cls) {
        NOT_FOUND -> MSG_NOT_FOUND
        ENDED -> MSG_ENDED
        FULL -> MSG_FULL
        DONE -> MSG_DONE
        PENDING -> MSG_PENDING
        else -> ""
    }

    fun claimId(uid: String, taskId: String, repeatDaily: Boolean, todayIst: String): String =
        if (repeatDaily) "${uid}_${taskId}_$todayIst" else "${uid}_$taskId"

    fun claimKey(taskId: String, repeatDaily: Boolean, todayIst: String): String =
        if (repeatDaily) "${taskId}_$todayIst" else taskId

    fun applyId(uid: String, taskId: String): String = "${uid}_$taskId"

    fun bonusRedeemId(uid: String, code: String): String = "${uid}_$code"

    fun spinWinId(uid: String, postSpinDate: String, postUsedToday: Int, postNotifUsed: Int): String =
        "${uid}_${postSpinDate}_${postUsedToday}_$postNotifUsed"

    fun spinWinIdGift(uid: String, postSpinDate: String, postUsedToday: Int, postNotifUsed: Int, postGiftUsed: Int): String =
        "${uid}_${postSpinDate}_${postUsedToday}_${postNotifUsed}_$postGiftUsed"

    fun applyState(status: String, expiresAtMs: Long, nowMs: Long): String {
        var st = status
        if (st == "active" && expiresAtMs > 0 && nowMs > expiresAtMs) st = "expired"
        return st
    }

    fun applyWindowMs(days: Long): Long = days * 86_400_000L
}

/** Paise -> rupee string without trailing zeros (the app's rupees()). */
fun rupeesStr(paise: Long): String {
    val r = paise / 100
    val p = paise % 100
    return if (p == 0L) r.toString() else "$r.${if (p < 10) "0" else ""}$p"
}

// ───────────────────────── User snapshot + site config ─────────────────────

data class EarnUser(
    val exists: Boolean = false,
    val name: String = "",
    val email: String = "",
    val premiumFlag: Boolean = false,
    val premiumUntilMs: Long = 0L,
    val banned: Boolean = false,
    val credits: Long = 0L,
    val coins: Long = 0L,
    val walletPaise: Long = 0L,
    val spinDate: String = "",
    val spinUsedToday: Int = 0,
    val spinFirstDone: Boolean = false,
    val checkinDate: String = "",
    val checkinStreak: Int = 0,
    val bonusUsed: Set<String> = emptySet(),
    val taskClaimed: Set<String> = emptySet(),
    val notifSpinsUsed: Int = 0,
    val notifDebtCounted: Int = 0,
    val spinDebt: Int = 0,
    val spinDebtDate: String = "",
    val notifToggleDate: String = "",
    val notifToggleCount: Int = 0,
    val earnBanDate: String = "",
    val walletFrozen: Boolean = false,
    val walletFreezeReason: String = "",
    val giftSpins: Int = 0,
    val giftSpinsUsed: Int = 0,
    // Special Spin khaata (referral par Worker deta hai; sirf Worker
    // badalta hai — client sirf padhta/dikhaata hai).
    val specialSpins: Int = 0,
    val plan: String = "",
    val referCode: String = "",
    val referralRedeemed: Boolean = false,
    val referralCount: Int = 0,
    val createdAtMs: Long = 0L,
    val lastIp: String = ""
) {
    companion object {
        fun parse(f: JsonObject): EarnUser = EarnUser(
            exists = true,
            name = f.eStr("name"),
            email = f.eStr("email"),
            // Production docs use premium/premiumUntil; legacy fallbacks kept.
            premiumFlag = if (f.eHas("premium")) f.eBool("premium") else f.eBool("isPremium"),
            premiumUntilMs = if (f.eHas("premiumUntil")) f.eTsMs("premiumUntil") else f.eTsMs("premiumExpiry"),
            banned = f.eBool("banned"),
            credits = f.eLong("credits"),
            coins = f.eLong("coins"),
            walletPaise = f.eLong("walletBalancePaise"),
            spinDate = f.eStr("spinDate"),
            spinUsedToday = f.eLong("spinUsedToday").toInt(),
            spinFirstDone = f.eBool("spinFirstDone"),
            checkinDate = f.eStr("checkinDate"),
            checkinStreak = f.eLong("checkinStreak").toInt(),
            bonusUsed = f.eMapKeys("bonusUsed"),
            taskClaimed = f.eMapKeys("taskClaimed"),
            notifSpinsUsed = f.eLong("notifSpinsUsed").toInt(),
            notifDebtCounted = f.eLong("notifDebtCounted").toInt(),
            spinDebt = f.eLong("spinDebt").toInt(),
            spinDebtDate = f.eStr("spinDebtDate"),
            notifToggleDate = f.eStr("notifToggleDate"),
            notifToggleCount = f.eLong("notifToggleCount").toInt(),
            earnBanDate = f.eStr("earnBanDate"),
            walletFrozen = f.eBool("walletFrozen"),
            walletFreezeReason = f.eStr("walletFreezeReason"),
            giftSpins = f.eLong("giftSpins").toInt(),
            giftSpinsUsed = f.eLong("giftSpinsUsed").toInt(),
            specialSpins = f.eLong("specialSpins").toInt(),
            plan = f.eStr("plan"),
            referCode = f.eStr("referCode"),
            referralRedeemed = f.eBool("referralRedeemed"),
            referralCount = f.eLong("referralCount").toInt(),
            createdAtMs = f.eTsMs("createdAt"),
            lastIp = f.eStr("lastIp")
        )

        /** App ProfileSyncEngine.derive: OWNER / ACTIVE / EXPIRED / FREE. */
        fun premiumStatus(email: String, flag: Boolean, untilMs: Long, nowMs: Long): String = when {
            email.equals("ayansikligar98@gmail.com", ignoreCase = true) -> "OWNER"
            flag && untilMs > nowMs -> "ACTIVE"
            flag && untilMs > 0L -> "EXPIRED"
            else -> "FREE"
        }

        fun isPremium(email: String, flag: Boolean, untilMs: Long, nowMs: Long): Boolean {
            val s = premiumStatus(email, flag, untilMs, nowMs)
            return s == "ACTIVE" || s == "OWNER"
        }
    }
}

/** Admin Panel se bane custom button/feature (settings/config ka
 *  customButtons array). Purane {title, url} entry bhi isi aakar me
 *  padhe jate hain (action=link, surface=both, placement=home). */
data class CustomButton(
    val id: String,
    val title: String,
    val icon: String = "star",
    val action: String = "link", // link | route | page
    val url: String = "",
    val route: String = "",
    val body: String = "",
    val placement: String = "home", // home | tools | both
    val surface: String = "both", // web | app | both
    val enabled: Boolean = true,
    val sort: Long = 0
)

data class WebConfig(
    val spin: SpinLogic.Config = SpinLogic.Config(),
    val earnPaused: Boolean = false,
    // Feature switches (Admin Panel Feature Control) — field ghayab
    // ho to ON; sirf explicit false par band.
    val spinEnabled: Boolean = true,
    val tasksEnabled: Boolean = true,
    val bonusEnabled: Boolean = true,
    val premiumEnabled: Boolean = true,
    val inviteEnabled: Boolean = true,
    val withdrawEnabled: Boolean = true,
    val supportEnabled: Boolean = true,
    // Website Maintenance Mode (alag switch — app wala
    // maintenanceMode isse juda hai). Default OFF.
    val webMaintenanceMode: Boolean = false,
    val webMaintenanceMessage: String = "",
    // Admin-editable texts — khaali ho to website apna bana-hua
    // default text dikhata hai.
    val spinPageNoteText: String = "",
    val appUpdateNoticeTitle: String = "",
    val appUpdateNoticeText: String = "",
    // Website-only broadcast (Admin Notification composer, target
    // Website/Both): Home banner + Notifications page. Id badhne
    // par hi nayi notice mani jati hai (dismiss yaad rehta hai).
    // broadcastEnabled = channel ka switch (Admin Notifications).
    val broadcastEnabled: Boolean = true,
    val webNoticeId: Long = 0,
    val webNoticeTitle: String = "",
    val webNoticeText: String = "",
    val webNoticeLink: String = "",
    val announcementId: Long = 0,
    val customButtons: List<CustomButton> = emptyList(),
    val taskApplyDays: Long = 0L,
    val upiId: String = "ayansikligar@slc",
    val prices: Map<String, Int> = mapOf("1m" to 99, "3m" to 249, "6m" to 449, "1y" to 849),
    val creditPacks: List<Pair<Int, Int>> = listOf(50 to 49, 120 to 99, 300 to 199),
    val planCredits: Map<String, Int> = mapOf("1m" to 100, "3m" to 300, "6m" to 600, "1y" to 1200),
    val freeLimit: Int = 5,
    val referDaysNew: Int = 3,
    val referDaysInviter: Int = 6,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "The app is under maintenance. Please try again in a little while.",
    val announcementTitle: String = "",
    val announcementText: String = "",
    val fileShareEnabled: Boolean = true,
    val coins: CoinWebConfig = CoinWebConfig()
)

/** settings/config -> numeric map + typed config (the app's AppConfig.load). */
suspend fun loadWebConfig(token: String?): WebConfig {
    val fields = when (val r = fsGetDoc("settings/config", token)) {
        is DocFetch.Found -> r.fields
        else -> return WebConfig()
    }
    return parseWebConfig(fields)
}

/** Live-poll ke liye sakht roop: doc asal me mile tabhi taaza config,
 *  warna null — bulane wala apni last-known config hi rakhta hai
 *  (kharab network par purani settings se aage badhna hai, defaults
 *  par girna nahi). */
suspend fun loadWebConfigStrict(token: String?): WebConfig? {
    val r = fsGetDoc("settings/config", token)
    return if (r is DocFetch.Found) parseWebConfig(r.fields) else null
}

private fun parseWebConfig(fields: JsonObject): WebConfig {
    val numRaw = HashMap<String, Double>()
    for ((k, _) in fields) fields.eDouble(k)?.let { numRaw[k] = it }

    val spin = SpinLogic.Config.fromSettings(numRaw)

    fun intOf(key: String, def: Int, min: Int, max: Int): Int {
        val v = numRaw[key] ?: return def
        val i = v.toInt()
        return if (i in min..max) i else def
    }
    fun longOf(key: String, def: Long, min: Long, max: Long): Long {
        val v = numRaw[key] ?: return def
        val l = v.toLong()
        return if (l in min..max) l else def
    }

    val prices = HashMap<String, Int>()
    val pricesMap = fields["prices"]?.jsonObject?.get("mapValue")?.jsonObject?.get("fields")?.jsonObject
    for (k in listOf("1m", "3m", "6m", "1y")) {
        val direct = intOf("price$k", -1, 1, 100000)
        if (direct > 0) { prices[k] = direct; continue }
        if (pricesMap != null) {
            val mv = pricesMap.eLong(k).toInt()
            if (mv in 1..100000) { prices[k] = mv; continue }
        }
    }
    if (prices.isEmpty()) prices.putAll(mapOf("1m" to 99, "3m" to 249, "6m" to 449, "1y" to 849))
    else for (k in listOf("1m", "3m", "6m", "1y")) if (!prices.containsKey(k)) {
        prices[k] = mapOf("1m" to 99, "3m" to 249, "6m" to 449, "1y" to 849)[k]!!
    }

    val packs = ArrayList<Pair<Int, Int>>()
    val packsArr = fields["creditPacks"]?.jsonObject?.get("arrayValue")?.jsonObject?.get("values") as? JsonArray
    if (packsArr != null) for (el in packsArr) {
        val mf = (el as? JsonObject)?.get("mapValue")?.jsonObject?.get("fields")?.jsonObject ?: continue
        val c = mf.eLong("credits").toInt(); val p = mf.eLong("price").toInt()
        if (c > 0 && p > 0) packs.add(c to p)
    }
    if (packs.isEmpty()) packs.addAll(listOf(50 to 49, 120 to 99, 300 to 199))

    val planCredits = HashMap<String, Int>()
    val pcMap = fields["planCredits"]?.jsonObject?.get("mapValue")?.jsonObject?.get("fields")?.jsonObject
    for (k in listOf("1m", "3m", "6m", "1y")) {
        if (pcMap != null) {
            val mv = pcMap.eLong(k).toInt()
            if (mv > 0) planCredits[k] = mv
        }
    }
    if (planCredits.isEmpty()) planCredits.putAll(mapOf("1m" to 100, "3m" to 300, "6m" to 600, "1y" to 1200))

    var annText = fields.eStr("announcementText")
    if (annText.isBlank()) annText = fields.eStr("announcement")
    val maintMsg = fields.eStr("maintenanceMessage")

    // Custom buttons (Admin builder) — har entry map; kharab entry
    // chhod di jati hai, baaki chalte hain. Sort kram Admin wala hi.
    val customButtons = ArrayList<CustomButton>()
    val cbArr = fields["customButtons"]?.jsonObject?.get("arrayValue")?.jsonObject?.get("values") as? JsonArray
    if (cbArr != null) for ((idx, el) in cbArr.withIndex()) {
        val mf = (el as? JsonObject)?.get("mapValue")?.jsonObject?.get("fields")?.jsonObject ?: continue
        val title = mf.eStr("title")
        if (title.isBlank()) continue
        val body = mf.eStr("body")
        val url = mf.eStr("url")
        val action = mf.eStr("action").ifBlank {
            when {
                mf.eStr("route").isNotBlank() -> "route"
                body.isNotBlank() && url.isBlank() -> "page"
                else -> "link"
            }
        }
        customButtons.add(
            CustomButton(
                id = mf.eStr("id").ifBlank { "legacy-$idx" },
                title = title,
                icon = mf.eStr("icon").ifBlank { "star" },
                action = action,
                url = url,
                route = mf.eStr("route"),
                body = body,
                placement = mf.eStr("placement").ifBlank { "home" },
                surface = mf.eStr("surface").ifBlank { "both" },
                enabled = if (mf.eHas("enabled")) mf.eBool("enabled") else true,
                sort = mf.eLong("sort")
            )
        )
    }
    customButtons.sortBy { it.sort }

    return WebConfig(
        spin = spin,
        earnPaused = fields.eBool("earnPaused"),
        spinEnabled = if (fields.eHas("spinEnabled")) fields.eBool("spinEnabled") else true,
        tasksEnabled = if (fields.eHas("tasksEnabled")) fields.eBool("tasksEnabled") else true,
        bonusEnabled = if (fields.eHas("bonusEnabled")) fields.eBool("bonusEnabled") else true,
        premiumEnabled = if (fields.eHas("premiumEnabled")) fields.eBool("premiumEnabled") else true,
        inviteEnabled = if (fields.eHas("inviteEnabled")) fields.eBool("inviteEnabled") else true,
        withdrawEnabled = if (fields.eHas("withdrawEnabled")) fields.eBool("withdrawEnabled") else true,
        supportEnabled = if (fields.eHas("supportEnabled")) fields.eBool("supportEnabled") else true,
        webMaintenanceMode = fields.eBool("webMaintenanceMode"),
        webMaintenanceMessage = fields.eStr("webMaintenanceMessage"),
        spinPageNoteText = fields.eStr("spinPageNoteText"),
        appUpdateNoticeTitle = fields.eStr("appUpdateNoticeTitle"),
        appUpdateNoticeText = fields.eStr("appUpdateNoticeText"),
        broadcastEnabled = if (fields.eHas("broadcastEnabled")) fields.eBool("broadcastEnabled") else true,
        webNoticeId = fields.eLong("webNoticeId"),
        webNoticeTitle = fields.eStr("webNoticeTitle"),
        webNoticeText = fields.eStr("webNoticeText"),
        webNoticeLink = fields.eStr("webNoticeLink"),
        announcementId = fields.eLong("announcementId"),
        customButtons = customButtons,
        taskApplyDays = longOf("taskApplyDays", 0L, 0, 365),
        upiId = fields.eStr("upiId").ifBlank { "ayansikligar@slc" },
        prices = prices,
        creditPacks = packs,
        planCredits = planCredits,
        freeLimit = intOf("freeLimit", 5, 0, 10000),
        referDaysNew = intOf("referDaysNew", 3, 0, 365),
        referDaysInviter = intOf("referDaysInviter", 6, 0, 365),
        maintenanceMode = fields.eBool("maintenanceMode"),
        maintenanceMessage = maintMsg.ifBlank { "The app is under maintenance. Please try again in a little while." },
        announcementTitle = fields.eStr("announcementTitle"),
        announcementText = annText,
        // fileShareEnabled ghayab ho to default ON (Admin switch pehli
        // baar likhe jaane tak tool aaj ki tarah dikhta rahe).
        fileShareEnabled = if (fields.eHas("fileShareEnabled")) fields.eBool("fileShareEnabled") else true,
        coins = CoinWebConfig(
            // coinFeatureEnabled ghayab ho to app ki tarah default ON.
            enabled = if (fields.eHas("coinFeatureEnabled")) fields.eBool("coinFeatureEnabled") else true,
            webSpinAdEnabled = if (fields.eHas("webSpinAdEnabled")) fields.eBool("webSpinAdEnabled") else true,
            coinsPerAd = intOf("coinsPerAd", 4, 0, 1000),
            playRedeemCoins = intOf("playRedeemCoins", 200, 1, 100000),
            amazonRedeemCoins = intOf("amazonRedeemCoins", 200, 1, 100000),
            spinAdCoins = intOf("spinAdCoins", 3, 0, 1000),
            welcomeCoins = intOf("welcomeCoins", 200, 0, 100000),
            redeemUnlockAds = intOf("redeemUnlockAds", 5, 0, 100),
            referralCoins = intOf("referralCoins", 100, 0, 10000),
            referralJoinCoins = intOf("referralJoinCoins", 200, 0, 10000),
            spinCoinPrizeDailyCap = intOf("spinCoinPrizeDailyCap", 20, 0, 100),
            webSpinAdDailyCap = intOf("webSpinAdDailyCap", 10, 0, 50),
            adSpinSmartlinkUrl = fields.eStr("adSpinSmartlinkUrl")
        )
    )
}

// ───────────────────────── Fund coupling (shared) ──────────────────────────

data class FundSnapshot(val balancePaise: Long, val totalGivenPaise: Long)

suspend fun checkFund(amountPaise: Long, token: String): FundSnapshot? {
    if (amountPaise <= 0) return FundSnapshot(0, 0)
    val f = when (val r = fsGetDoc("adminFund/main", token)) {
        is DocFetch.Found -> r.fields
        else -> return null
    }
    val bal = f.eLong("balancePaise")
    if (bal < amountPaise) return null
    return FundSnapshot(bal, f.eLong("totalGivenPaise"))
}

/** The two fund writes appended to the SAME commit as the user's credit. */
fun fundWrites(
    amountPaise: Long, type: String, uid: String,
    labelKey: String?, labelValue: String?, fund: FundSnapshot
): List<JsonObject> {
    val fundFields = mapOf(
        "balancePaise" to fsInt(fund.balancePaise - amountPaise),
        "totalGivenPaise" to fsInt(fund.totalGivenPaise + amountPaise)
    )
    val fundUpdate = updateWriteJson(
        "adminFund/main", fundFields, listOf("balancePaise", "totalGivenPaise"), null
    )
    val txnFields = HashMap<String, JsonObject>()
    txnFields["type"] = fsStr(type)
    txnFields["amountPaise"] = fsInt(-amountPaise)
    txnFields["uid"] = fsStr(uid)
    if (labelKey != null && labelValue != null) txnFields[labelKey] = fsStr(labelValue)
    txnFields["createdAt"] = fsTs(nowMillis())
    val txnCreate = updateWriteJson("adminFundTxns/${randomUuid()}", txnFields, null, false)
    return listOf(fundUpdate, txnCreate)
}

// ───────────────────────── Snapshot + debt reconcile ───────────────────────

data class EarnSnapshot(
    val cfg: WebConfig,
    val user: EarnUser,
    val premium: Boolean,
    val today: String,
    val dailyLeft: Int,
    val extraGranted: Int,
    val giftSpins: Int,
    val spinsLeft: Int,
    val checkedIn: Boolean,
    val earnBanned: Boolean,
    // Aaj aam spin (app + web, source "app_spin") se kamaye kul coins —
    // roz ki 20-coin seema ki ginati (Worker ki coinMeta ginati ka
    // client-side aaina; asal taala Worker hi hai).
    val spinCoinsToday: Int = 0
)

private fun snapshotOf(cfg: WebConfig, user: EarnUser, email: String): EarnSnapshot {
    val today = todayIstE()
    val premium = EarnUser.isPremium(email, user.premiumFlag, user.premiumUntilMs, nowMillis())
    val dailyLeft = SpinLogic.spinsLeft(cfg.spin, premium, user.spinDate, user.spinUsedToday, today)
    // Web cannot observe the Android notification toggle: extras are
    // reported as granted but are NOT spendable here (notifEnabled=false).
    val extraGranted = maxOf(0, cfg.spin.notifRewardSpins - user.notifSpinsUsed)
    val gift = SpinLogic.giftSpinsAvailable(user.giftSpins, user.giftSpinsUsed)
    return EarnSnapshot(
        cfg = cfg, user = user, premium = premium, today = today,
        dailyLeft = dailyLeft, extraGranted = extraGranted, giftSpins = gift,
        spinsLeft = dailyLeft + gift,
        checkedIn = CheckinLogic.isCheckedIn(user.checkinDate, today),
        earnBanned = SpinLogic.isEarnBanned(user.earnBanDate, today)
    )
}

/**
 * Start-of-day spin-debt application — the debt branch of the app's
 * reconcile, mirrored exactly (the toggle branch is not observable on web).
 */
private suspend fun reconcileDebt(user: EarnUser, cfg: WebConfig, email: String, token: String): EarnUser {
    if (user.spinDebt <= 0) return user
    val today = todayIstE()
    if (today == user.spinDebtDate) return user
    val premium = EarnUser.isPremium(email, user.premiumFlag, user.premiumUntilMs, nowMillis())
    val baseUsed = SpinLogic.usedForToday(user.spinDate, user.spinUsedToday, today)
    val limit = SpinLogic.dailyLimit(cfg.spin, premium)
    val applied = SpinLogic.debtAppliedToday(user.spinDebt, baseUsed, limit)
    if (applied <= 0 && today == user.spinDate) return user
    val newDebt = user.spinDebt - applied
    val newUsed = baseUsed + applied
    val fields = mapOf(
        "spinDebt" to fsInt(newDebt.toLong()),
        "spinDebtDate" to fsStr(today),
        "spinDate" to fsStr(today),
        "spinUsedToday" to fsInt(newUsed.toLong())
    )
    val w = updateWriteJson("users/${FirebaseApi.uid}", fields,
        listOf("spinDebt", "spinDebtDate", "spinDate", "spinUsedToday"), true)
    val err = fsCommit(listOf(w), token)
    return if (err == null) user.copy(
        spinDebt = newDebt, spinDebtDate = today, spinDate = today, spinUsedToday = newUsed
    ) else user
}

object EarnApi {

    suspend fun loadSnapshot(): EarnSnapshot? {
        val token = FirebaseApi.validToken() ?: return null
        val uid = FirebaseApi.uid ?: return null
        val cfg = loadWebConfig(token)
        var user = when (val r = fsGetDoc("users/$uid", token)) {
            is DocFetch.Found -> EarnUser.parse(r.fields)
            else -> EarnUser()
        }
        val email = FirebaseApi.currentEmail() ?: user.email
        user = reconcileDebt(user, cfg, email, token)
        val snap = snapshotOf(cfg, user, email)
        // Aaj ke spin coins (20-ki seema ki ginati) — best effort:
        // history na mile to 0; asal seema Worker par hai, ye sirf
        // dikhane + pehle-se-rokne ke liye hai (app wala hi pattern).
        val todayCoins = try { loadSpinCoinsToday(snap.today) } catch (e: Exception) { 0 }
        return snap.copy(spinCoinsToday = todayCoins)
    }

    suspend fun freshUser(token: String): EarnUser? {
        val uid = FirebaseApi.uid ?: return null
        return when (val r = fsGetDoc("users/$uid", token)) {
            is DocFetch.Found -> EarnUser.parse(r.fields)
            else -> null
        }
    }

    // ── Daily check-in (app EarnApi.checkIn) ────────────────────────────────
    sealed interface CheckInOutcome {
        data class Ok(val streak: Int, val already: Boolean, val milestone: Boolean) : CheckInOutcome
        data class Rejected(val message: String) : CheckInOutcome
    }

    suspend fun checkIn(): CheckInOutcome {
        val token = FirebaseApi.validToken()
            ?: return CheckInOutcome.Rejected("Please sign in again.")
        val uid = FirebaseApi.uid ?: return CheckInOutcome.Rejected("Please sign in again.")
        val user = freshUser(token) ?: return CheckInOutcome.Rejected(PAUSED_MSG)
        val today = todayIstE()
        if (CheckinLogic.isCheckedIn(user.checkinDate, today)) {
            return CheckInOutcome.Ok(user.checkinStreak, true, false)
        }
        val streak = CheckinLogic.nextStreak(user.checkinDate, user.checkinStreak, today, yesterdayIstE())
        val fields = mapOf(
            "checkinDate" to fsStr(today),
            "checkinStreak" to fsInt(streak.toLong())
        )
        val w = updateWriteJson("users/$uid", fields, listOf("checkinDate", "checkinStreak"), true)
        val err = fsCommit(listOf(w), token)
        return if (err == null) CheckInOutcome.Ok(streak, false, CheckinLogic.isMilestone(streak))
        else CheckInOutcome.Rejected(userCommitError(err, token))
    }

    // ── Spin (COIN system — Ayan ka naya niyam 2026-12-02, app v51 parity) ──
    // Website ka spin ab ₹ NAHI, sirf COINS deta hai (₹ sirf Tasks aur
    // Bonus se — woh pravah alag hain aur vaise ke vaise hain).
    // Pravah app wala hi hai:
    //   1) Client SIRF spin counters commit karta hai (spinDate /
    //      spinUsedToday ya giftSpinsUsed + spinFirstDone) — wallet,
    //      fund aur spinWins ko haath NAHI lagta.
    //   2) Inaam ka faisla + credit Payment Worker karta hai
    //      (POST /v1/spin/appcoinprize — app wala hi route): chhoti
    //      seedhi [1,2,5,10,15,20] se, roz ki 20-coin seema ke andar
    //      fit hone wale hisson me se hi draw (katauti/truncate
    //      KABHI nahi — pahiya jo dikhata hai wahi poora milta hai).
    //   3) Seema bhar gayi ho to spin KHARCH HI NAHI hota: pehle
    //      history se ginati (ye method) + Worker ka 429 dohra taala.
    sealed interface SpinOutcome {
        data class Ok(
            // Worker se credit hue coins; null = counters commit ho
            // gaye par prize call ka jawab nahi aaya — UI pendingKey
            // se BINA naya spin kharch kiye dobara confirm kar sakti
            // hai (idempotency key wahi hai, dobara credit nahi hota).
            val prizeCoins: Long?,
            val segmentIndex: Int,
            val todayCoinsAfter: Int,
            val dailyLeftAfter: Int,
            val giftLeftAfter: Int,
            val wasFirstSpin: Boolean,
            val pendingKey: String?,
            val todayStr: String,
            val verifyUsedToday: Int,
            val verifyGiftUsed: Int
        ) : SpinOutcome
        data class Rejected(val code: String, val message: String) : SpinOutcome
    }

    suspend fun spin(): SpinOutcome {
        val token = FirebaseApi.validToken()
            ?: return SpinOutcome.Rejected("NETWORK", "Please sign in again.")
        val uid = FirebaseApi.uid ?: return SpinOutcome.Rejected("NETWORK", "Please sign in again.")
        val cfg = loadWebConfig(token)
        // Admin ka jaan-bujh kar lagaya earn pause — coin spin par bhi
        // waisa hi lagu (nakli "chal raha hai" kabhi nahi dikhega).
        if (cfg.earnPaused) return SpinOutcome.Rejected("PAUSED", PAUSED_MSG)
        if (!cfg.coins.enabled) return SpinOutcome.Rejected("COINS_OFF", "Coin rewards are turned off right now.")
        var user = freshUser(token) ?: return SpinOutcome.Rejected("NETWORK", PAUSED_MSG)
        val email = FirebaseApi.currentEmail() ?: user.email
        user = reconcileDebt(user, cfg, email, token)
        val today = todayIstE()
        val c = cfg.spin

        if (user.walletFrozen) return SpinOutcome.Rejected("FROZEN", frozenWalletText(user.walletFreezeReason))
        if (SpinLogic.isEarnBanned(user.earnBanDate, today))
            return SpinOutcome.Rejected("BAN", BAN_MSG)
        if (!CheckinLogic.canSpin(user.checkinDate, today))
            return SpinOutcome.Rejected("CHECKIN", CHECKIN_MSG)

        // 2026-12-03: aam spin par roz ki coin seema NAHI rahi —
        // 100/200 wapas hain aur durlabhta hi taala hai; Worker poora
        // inaam credit karta hai. todayCoins sirf ginati ke liye hai.
        val todayCoins = try { loadSpinCoinsToday(today) } catch (e: Exception) { -1 }

        val premium = EarnUser.isPremium(email, user.premiumFlag, user.premiumUntilMs, nowMillis())
        val baseUsed = SpinLogic.usedForToday(user.spinDate, user.spinUsedToday, today)
        val dailyLeft = maxOf(0, SpinLogic.dailyLimit(c, premium) - baseUsed)
        val giftLeft = SpinLogic.giftSpinsAvailable(user.giftSpins, user.giftSpinsUsed)
        val useGift = dailyLeft <= 0
        if (useGift && giftLeft <= 0) return SpinOutcome.Rejected("NO_SPINS", "No spins left today")

        // SIRF counters commit hote hain — wallet/fund/spinWins is
        // pravah se poori tarah bahar (purana ₹ engine hata diya).
        val fields = HashMap<String, JsonObject>()
        fields["spinFirstDone"] = fsBool(true)
        val mask = arrayListOf("spinFirstDone")
        var postDate = user.spinDate
        var postUsed = user.spinUsedToday
        var postGift = user.giftSpinsUsed
        if (!useGift) {
            postDate = today; postUsed = baseUsed + 1
            fields["spinDate"] = fsStr(postDate)
            fields["spinUsedToday"] = fsInt(postUsed.toLong())
            mask.add("spinDate"); mask.add("spinUsedToday")
        } else {
            postGift = user.giftSpinsUsed + 1
            fields["giftSpinsUsed"] = fsInt(postGift.toLong())
            mask.add("giftSpinsUsed")
        }
        val err = fsCommit(listOf(updateWriteJson("users/$uid", fields, mask, true)), token)
        if (err != null) return SpinOutcome.Rejected("NETWORK", userCommitError(err, token))

        val verifyUsedToday = if (postDate == today) postUsed else 0
        val key = "webspin_${today}_${verifyUsedToday}_${postGift}"
        val prize = CoinsApi.appSpinPrize(today, verifyUsedToday, postGift, key)
        val dailyLeftAfter = if (useGift) dailyLeft else dailyLeft - 1
        val giftLeftAfter = if (useGift) giftLeft - 1 else giftLeft
        return when {
            prize.ok -> SpinOutcome.Ok(
                prizeCoins = prize.lng("grantedCoins"),
                segmentIndex = CoinSpinLogic.segmentIndex(prize.lng("grantedCoins").toInt()),
                todayCoinsAfter = prize.lng("todayCount").toInt(),
                dailyLeftAfter = dailyLeftAfter,
                giftLeftAfter = giftLeftAfter,
                wasFirstSpin = !user.spinFirstDone,
                pendingKey = null,
                todayStr = today,
                verifyUsedToday = verifyUsedToday,
                verifyGiftUsed = postGift
            )
            prize.errorCode == "spin_coin_prize_cap" ->
                SpinOutcome.Rejected("COIN_CAP", "Spin coin rewards are done for now. More coins tomorrow!")
            else -> SpinOutcome.Ok(
                // Prize call ka jawab nahi aaya — spin record ho gaya
                // hai; UI isi key se (bina naya spin kharch kiye)
                // coins confirm kar sakti hai.
                prizeCoins = null,
                segmentIndex = -1,
                todayCoinsAfter = maxOf(0, todayCoins),
                dailyLeftAfter = dailyLeftAfter,
                giftLeftAfter = giftLeftAfter,
                wasFirstSpin = !user.spinFirstDone,
                pendingKey = key,
                todayStr = today,
                verifyUsedToday = verifyUsedToday,
                verifyGiftUsed = postGift
            )
        }
    }

    /** Pending prize ki dobara tasdeek — wahi idempotency key, naya
     *  spin kharch NAHI hota; Worker wahi inaam lautata hai. */
    data class SpinPrizeConfirm(
        val ok: Boolean,
        val prizeCoins: Long = 0L,
        val segmentIndex: Int = -1,
        val todayCoinsAfter: Int = 0,
        val errorCode: String? = null
    )

    suspend fun confirmSpinPrize(key: String, spinDate: String, usedToday: Int, giftUsed: Int): SpinPrizeConfirm {
        val r = CoinsApi.appSpinPrize(spinDate, usedToday, giftUsed, key)
        return if (r.ok) {
            SpinPrizeConfirm(
                ok = true,
                prizeCoins = r.lng("grantedCoins"),
                segmentIndex = CoinSpinLogic.segmentIndex(r.lng("grantedCoins").toInt()),
                todayCoinsAfter = r.lng("todayCount").toInt()
            )
        } else {
            SpinPrizeConfirm(ok = false, errorCode = r.errorCode)
        }
    }

    // ── Special Spin (referral par mila hua; 100/200, seema se bahar) ──
    sealed interface SpecialSpinOutcome {
        data class Ok(
            val prizeCoins: Long,
            val segmentIndex: Int,
            val specialLeft: Int
        ) : SpecialSpinOutcome
        data class Rejected(val code: String, val message: String) : SpecialSpinOutcome
    }

    suspend fun specialSpin(): SpecialSpinOutcome {
        val token = FirebaseApi.validToken()
            ?: return SpecialSpinOutcome.Rejected("NETWORK", "Please sign in again.")
        FirebaseApi.uid ?: return SpecialSpinOutcome.Rejected("NETWORK", "Please sign in again.")
        val cfg = loadWebConfig(token)
        if (cfg.earnPaused) return SpecialSpinOutcome.Rejected("PAUSED", PAUSED_MSG)
        if (!cfg.coins.enabled) return SpecialSpinOutcome.Rejected("COINS_OFF", "Coin rewards are turned off right now.")
        val user = freshUser(token) ?: return SpecialSpinOutcome.Rejected("NETWORK", PAUSED_MSG)
        val today = todayIstE()
        if (user.walletFrozen) return SpecialSpinOutcome.Rejected("FROZEN", frozenWalletText(user.walletFreezeReason))
        if (SpinLogic.isEarnBanned(user.earnBanDate, today))
            return SpecialSpinOutcome.Rejected("BAN", BAN_MSG)
        if (user.specialSpins <= 0) {
            return SpecialSpinOutcome.Rejected(
                "NO_SPECIAL",
                "No Special Spin available. Refer a friend to earn one — it can win 100 or 200 coins!"
            )
        }
        // Faisla + katauti + credit — sab Worker ke usi route ke
        // special mode me (users.specialSpins -1, [100,200] se draw,
        // roz ki seema ko haath nahi). Key har koshish ki apni hai;
        // server par katauti ek hi transaction me hoti hai.
        val r = CoinsApi.appSpinSpecial("webspecial_" + randomUuid())
        return if (r.ok) {
            SpecialSpinOutcome.Ok(
                prizeCoins = r.lng("grantedCoins"),
                segmentIndex = CoinSpinLogic.specialSegmentIndex(r.lng("grantedCoins").toInt()),
                specialLeft = r.lng("specialSpins").toInt()
            )
        } else {
            SpecialSpinOutcome.Rejected(
                r.errorCode ?: "NETWORK",
                coinErrorMessage(r.errorCode, cfg.coins)
            )
        }
    }

    // ── Bonus codes (app EarnApi.redeemBonus) ───────────────────────────────
    sealed interface BonusOutcome {
        data class Ok(val amountPaise: Long, val walletAfterPaise: Long) : BonusOutcome
        data class Rejected(val message: String) : BonusOutcome
    }

    suspend fun redeemBonus(rawCode: String): BonusOutcome {
        val code = BonusLogic.normalize(rawCode)
        if (code.isEmpty()) return BonusOutcome.Rejected(BonusLogic.MSG_INVALID)
        if (code.contains('/') || code.contains('?') || code.contains('#'))
            return BonusOutcome.Rejected(BonusLogic.MSG_INVALID)
        val token = FirebaseApi.validToken()
            ?: return BonusOutcome.Rejected("Please sign in again.")
        val uid = FirebaseApi.uid ?: return BonusOutcome.Rejected("Please sign in again.")
        val user = freshUser(token) ?: return BonusOutcome.Rejected(PAUSED_MSG)
        if (user.walletFrozen) return BonusOutcome.Rejected(frozenWalletText(user.walletFreezeReason))

        val doc = fsGetDoc("bonusCodes/$code", token)
        val already = fsGetDoc("bonusRedeems/${TaskLogic.bonusRedeemId(uid, code)}", token) is DocFetch.Found
        val found = doc is DocFetch.Found
        val bf = (doc as? DocFetch.Found)?.fields
        val cls = BonusLogic.classify(
            found,
            bf?.eBool("deleted") ?: false,
            if (bf != null && bf.eHas("active")) bf.eBool("active") else true,
            bf?.eLong("usageLimit") ?: 0L,
            bf?.eLong("usedCount") ?: 0L,
            already
        )
        if (cls != BonusLogic.OK) return BonusOutcome.Rejected(BonusLogic.messageFor(cls))
        val amount = bf!!.eLong("amountPaise")
        if (amount <= 0) return BonusOutcome.Rejected(BonusLogic.MSG_INVALID)

        val fund = checkFund(amount, token) ?: return BonusOutcome.Rejected(PAUSED_MSG)

        val redeemFields = mapOf(
            "uid" to fsStr(uid),
            "code" to fsStr(code),
            "amountPaise" to fsInt(amount),
            "deviceIdHash" to fsStr(webDeviceHash()),
            "createdAt" to fsTs(nowMillis())
        )
        val codeFields = mapOf("usedCount" to fsInt((bf.eLong("usedCount") + 1)))
        val walletAfter = user.walletPaise + amount
        val bonusUsedFields = HashMap<String, JsonObject>()
        for (k in user.bonusUsed) bonusUsedFields[k] = fsBool(true)
        bonusUsedFields[code] = fsBool(true)
        val userFields = mapOf(
            "walletBalancePaise" to fsInt(walletAfter),
            "bonusUsed" to fsMap(bonusUsedFields)
        )
        val writes = arrayListOf(
            updateWriteJson("bonusRedeems/${TaskLogic.bonusRedeemId(uid, code)}", redeemFields, null, false),
            updateWriteJson("bonusCodes/$code", codeFields, listOf("usedCount"), true),
            updateWriteJson("users/$uid", userFields, listOf("walletBalancePaise", "bonusUsed"), true)
        )
        writes.addAll(fundWrites(amount, "bonus", uid, "code", code, fund))
        val err = fsCommit(writes, token)
        return if (err == null) BonusOutcome.Ok(amount, walletAfter)
        else BonusOutcome.Rejected(userCommitError(err, token))
    }
}
