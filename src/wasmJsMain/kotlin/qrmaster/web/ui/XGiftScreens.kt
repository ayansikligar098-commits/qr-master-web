package qrmaster.web.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import qrmaster.web.data.httpRequest

// ── X Gift Checker ───────────────────────────────────────────────────────
// Checks whether an X (Twitter) account can receive a Premium gift —
// automatically. X shows the gift option only to signed-in users and
// offers no public check, so the verdict comes from the Kitnook
// checker service, which reads the profile as a signed-in user.
// Honest by design: when that service is not connected to X yet (or
// its connection has expired) the tool says so plainly and shows NO
// verdict — it never guesses. The profile / gift-page buttons stay
// available so the user can always look for themselves.

private const val X_GIFT_API_BASE = "https://kitnook-xgift-api.ayansikligar98.workers.dev"

/**
 * Accepts a bare username, an @handle, or a full profile link
 * (x.com/name or twitter.com/name, with or without https://) and
 * returns the clean username, or null when the input can't be one.
 * X usernames are 4–15 characters: letters, numbers and underscores.
 */
private fun parseXUsername(raw: String): String? {
    var s = raw.trim()
    if (s.isBlank()) return null
    s = s.removePrefix("https://").removePrefix("http://").removePrefix("www.")
    val host = listOf("x.com/", "twitter.com/").firstOrNull { s.startsWith(it, ignoreCase = true) }
    if (host != null) s = s.substring(host.length)
    s = s.removePrefix("@")
    s = s.takeWhile { it != '/' && it != '?' && it != '#' && !it.isWhitespace() }
    if (s.length !in 4..15) return null
    if (!s.all { it.isLetterOrDigit() || it == '_' }) return null
    return s
}

private data class XGiftVerdict(val title: String, val detail: String, val color: Color)

private fun xGiftVerdict(user: String, status: String): XGiftVerdict = when (status) {
    "available" -> XGiftVerdict(
        "Gift Available",
        "@$user can receive a Premium gift. Use the Open Gift Page button below to send an " +
            "annual Premium or Premium+ gift.",
        Color(0xFF12805C)
    )
    "not_available" -> XGiftVerdict(
        "Gift Not Available",
        "X does not offer a Premium gift for @$user right now — there is no gift option on " +
            "this profile.",
        Color(0xFFC62F3B)
    )
    "already_premium" -> XGiftVerdict(
        "Gift Not Available",
        "@$user already has Premium. X only lets you gift Premium to accounts that don't " +
            "have it yet.",
        Color(0xFFC62F3B)
    )
    "not_found" -> XGiftVerdict(
        "Profile Not Found",
        "No X account named @$user could be found. Check the username for typos — the " +
            "account may have been renamed, suspended or deleted.",
        Color(0xFFC62F3B)
    )
    "checker_not_connected" -> XGiftVerdict(
        "Checker Not Connected Yet",
        "The automatic checker is not connected to X yet, so no verdict can be shown for " +
            "@$user. Please check back later — or open the profile and gift page below and " +
            "look for the gift icon yourself.",
        Color(0xFFB45309)
    )
    "session_expired" -> XGiftVerdict(
        "Checker Connection Expired",
        "The checker's connection to X has expired, so no verdict can be shown for @$user " +
            "right now. Please try again later — or open the profile and gift page below and " +
            "look for the gift icon yourself.",
        Color(0xFFB45309)
    )
    else -> XGiftVerdict(
        "Check Couldn't Be Completed",
        "Something went wrong while checking @$user. Please try again in a moment.",
        Color(0xFFC62F3B)
    )
}

@Composable
fun XGiftCheckerScreen(state: AppState) {
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }

    fun check() {
        val parsed = parseXUsername(input)
        if (parsed == null) {
            error = "That doesn't look like an X username. Enter a username (4–15 letters, " +
                "numbers or underscores), an @handle, or a full profile link like https://x.com/name."
            username = null
            status = null
            return
        }
        error = null
        username = parsed
        status = null
        busy = true
        scope.launch {
            status = try {
                val resp = httpRequest(
                    "POST",
                    "$X_GIFT_API_BASE/v1/x-gift-check",
                    "{\"username\":\"$parsed\"}"
                )
                Json.parseToJsonElement(resp).jsonObject["status"]?.jsonPrimitive?.content ?: "check_failed"
            } catch (e: Exception) {
                "check_failed"
            }
            busy = false
            if (status != null && status != "check_failed") {
                recordHistory("X Gift Checker", "@$parsed", status!!)
            }
        }
    }

    ToolPage(
        IconKind.Gift, "X Gift Checker",
        "All Tools › More › X Gift Checker — find out instantly if an X (Twitter) account can " +
            "receive a Premium gift. The check reads the profile the way a signed-in X user " +
            "sees it, because X only shows the gift option after sign-in."
    ) {
        item {
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it; error = null },
                        label = { Text("X username or profile link") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Examples: elonmusk · @elonmusk · https://x.com/elonmusk",
                        fontSize = 12.sp, color = MutedText
                    )
                    error?.let {
                        Text(it, fontSize = 13.sp, color = Color(0xFFC62F3B))
                    }
                    PrimaryToolButton(
                        "Check Gift Option",
                        enabled = input.isNotBlank() && !busy, busy = busy
                    ) { check() }
                }
            }
        }

        val user = username
        if (user != null && (busy || status != null)) {
            item {
                WhiteCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        Text(
                            "@$user", fontSize = 17.sp,
                            fontWeight = FontWeight.Bold, color = NavyText
                        )
                        if (busy) {
                            Text(
                                "Checking the gift option for @$user…",
                                fontSize = 13.5.sp, color = MutedText
                            )
                        } else {
                            val verdict = xGiftVerdict(user, status ?: "check_failed")
                            Text(verdict.title, fontSize = 16.5.sp, fontWeight = FontWeight.Bold, color = verdict.color)
                            Text(verdict.detail, fontSize = 13.sp, color = NavyText)
                        }
                        Spacer(Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { try { openExternal("https://x.com/$user") } catch (e: Exception) { } },
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier.height(42.dp)
                            ) { Text("View Profile", fontSize = 13.sp) }
                            Button(
                                onClick = {
                                    try { openExternal("https://x.com/i/premium_sign_up?gift=$user") } catch (e: Exception) { }
                                },
                                shape = RoundedCornerShape(9.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                modifier = Modifier.height(42.dp)
                            ) { Text("Open Gift Page", fontSize = 13.sp, color = Color.White) }
                        }
                    }
                }
            }
        }

        item {
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("How to gift Premium on X", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NavyText)
                    Text("1. Sign in to X in your browser (gifting works on the web version).", fontSize = 13.sp, color = NavyText)
                    Text("2. Open the profile of the person you want to gift and tap the gift icon — or use the Open Gift Page button above.", fontSize = 13.sp, color = NavyText)
                    Text("3. Choose an annual Premium or Premium+ plan and pay. Monthly plans can't be gifted.", fontSize = 13.sp, color = NavyText)
                    Text("4. The gift starts right away for that account, and they get a notification from X.", fontSize = 13.sp, color = NavyText)
                    Spacer(Modifier.height(2.dp))
                    Text("Good to know", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NavyText)
                    Text("• A gift can only be sent to an account that does not already have Premium.", fontSize = 13.sp, color = NavyText)
                    Text("• Gifting is available on the X website — not inside the mobile app.", fontSize = 13.sp, color = NavyText)
                    Text("• Only annual Premium and Premium+ plans can be gifted.", fontSize = 13.sp, color = NavyText)
                    Text(
                        "• Stay safe: only gift through the official X pages above. Anyone asking you to pay " +
                            "outside X for a \"cheap Premium gift\" is running a scam.",
                        fontSize = 13.sp, color = NavyText
                    )
                }
            }
        }
    }
}
