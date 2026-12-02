package qrmaster.web.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ── X Gift Checker ───────────────────────────────────────────────────────
// Checks whether an X (Twitter) account can receive a Premium gift.
// Honest by design: X shows the gift option only to signed-in users and
// offers no public check, so this tool parses the username, opens the
// REAL profile and the REAL direct gift page, and then confirms the
// answer with three quick questions. It never claims "Available" on
// its own — the verdict always comes from what the user actually saw.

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

private fun xGiftVerdict(user: String, opened: Boolean?, premium: Boolean?, giftSeen: Boolean?): XGiftVerdict? = when {
    opened == false -> XGiftVerdict(
        "Profile Not Found",
        "The profile for @$user didn't open. Check the username for typos and try again — " +
            "the account may have been renamed, suspended or deleted.",
        Color(0xFFC62F3B)
    )
    premium == true -> XGiftVerdict(
        "Gift Not Available",
        "@$user already has Premium. X only lets you gift Premium to accounts that don't have it yet.",
        Color(0xFFC62F3B)
    )
    giftSeen == true -> XGiftVerdict(
        "Gift Available",
        "The gift option is open for @$user. Open the gift page above to send an annual " +
            "Premium or Premium+ gift.",
        Color(0xFF12805C)
    )
    opened == true && premium == false && giftSeen == false -> XGiftVerdict(
        "Gift Not Available",
        "There is no gift icon on the profile and the gift page doesn't offer a gift for " +
            "@$user, so this account can't receive a Premium gift right now.",
        Color(0xFFC62F3B)
    )
    opened == true && premium == false -> XGiftVerdict(
        "One Step Left",
        "The profile is fine and the account has no Premium. Open the direct gift page " +
            "above to confirm: if it shows plan choices for @$user, the gift is available.",
        Color(0xFFB45309)
    )
    else -> null
}

@Composable
private fun YesNoRow(
    question: String,
    value: Boolean?,
    onAnswer: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(question, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = NavyText)
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            FilterChip(
                selected = value == true,
                onClick = { onAnswer(true) },
                label = { Text("Yes", fontSize = 12.5.sp) },
                shape = RoundedCornerShape(20.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PurplePrimary,
                    selectedLabelColor = Color.White
                )
            )
            FilterChip(
                selected = value == false,
                onClick = { onAnswer(false) },
                label = { Text("No", fontSize = 12.5.sp) },
                shape = RoundedCornerShape(20.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PurplePrimary,
                    selectedLabelColor = Color.White
                )
            )
        }
    }
}

@Composable
fun XGiftCheckerScreen(state: AppState) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var username by remember { mutableStateOf<String?>(null) }
    var opened by remember { mutableStateOf<Boolean?>(null) }
    var premium by remember { mutableStateOf<Boolean?>(null) }
    var giftSeen by remember { mutableStateOf<Boolean?>(null) }

    fun check() {
        val parsed = parseXUsername(input)
        if (parsed == null) {
            error = "That doesn't look like an X username. Enter a username (4–15 letters, " +
                "numbers or underscores), an @handle, or a full profile link like https://x.com/name."
            username = null
            return
        }
        error = null
        username = parsed
        opened = null
        premium = null
        giftSeen = null
        recordHistory("X Gift Checker", "@$parsed", "Gift check started")
    }

    ToolPage(
        IconKind.Gift, "X Gift Checker",
        "All Tools › More › X Gift Checker — find out if an X (Twitter) account can receive a " +
            "Premium gift. X shows the gift option only to signed-in users, so this tool opens " +
            "the real profile and gift pages and confirms the answer with you. It never guesses."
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
                    PrimaryToolButton("Check Gift Option", enabled = input.isNotBlank(), busy = false) { check() }
                }
            }
        }

        val user = username
        if (user != null) {
            item {
                WhiteCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        Text(
                            "@$user", fontSize = 17.sp,
                            fontWeight = FontWeight.Bold, color = NavyText
                        )
                        Text(
                            "Open these two pages (sign in to X first if asked) and look at what they show:",
                            fontSize = 12.5.sp, color = MutedText
                        )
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
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Now answer from what you saw:",
                            fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = NavyText
                        )
                        YesNoRow("1. Did the profile open?", opened) { opened = it }
                        YesNoRow("2. Does the account already have a Premium tick (blue tick) next to its name?", premium) { premium = it }
                        YesNoRow("3. Is a gift icon visible on the profile, or did the gift page open with plan choices for this account?", giftSeen) { giftSeen = it }

                        val verdict = xGiftVerdict(user, opened, premium, giftSeen)
                        if (verdict != null) {
                            Spacer(Modifier.height(2.dp))
                            Text(verdict.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = verdict.color)
                            Text(verdict.detail, fontSize = 13.sp, color = NavyText)
                        } else {
                            Text(
                                "Answer the questions above and the result will appear here.",
                                fontSize = 12.5.sp, color = MutedText
                            )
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
