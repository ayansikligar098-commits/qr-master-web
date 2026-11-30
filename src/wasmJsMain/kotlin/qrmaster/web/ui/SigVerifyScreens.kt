package qrmaster.web.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

// ── Verify PDF Signature ─────────────────────────────────────────────────
// Real cryptographic verification, entirely in the browser (PKI.js,
// bundled locally): the picked PDF's signature dictionaries are read
// from the raw file bytes, the document digest is compared against the
// signed messageDigest (integrity) and the CMS signature is verified
// against the signer's certificate (validity). "Verified" is shown only
// when BOTH pass. The file is never uploaded. For password-protected
// PDFs (e-Aadhaar), the password only proves the file opens — the
// crypto check always runs on the raw bytes, exactly as signed.

private data class SigResult(
    val status: String, // valid | invalid | error
    val reason: String,
    val signerName: String,
    val signerSubject: String,
    val issuerName: String,
    val signingTime: String,
    val certValidFrom: String,
    val certValidTo: String,
    val digestAlgorithm: String,
    val coversWholeFile: Boolean
)

private fun sigJsonStr(s: String): String =
    "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"")
        .replace("\n", "\\n").replace("\r", "\\r") + "\""

private suspend fun awaitSigLib(): Boolean {
    loadSigLib()
    var waited = 0L
    while (waited < 20_000) {
        val s = sigLibStatus()
        if (s == "ready") return true
        if (s.startsWith("error")) return false
        delay(200)
        waited += 200
    }
    return sigLibStatus() == "ready"
}

private suspend fun awaitPdfLibs(): Boolean {
    loadPdfLibs()
    var waited = 0L
    while (waited < 30_000) {
        val s = pdfLibStatus()
        if (s == "ready") return true
        if (s.startsWith("error")) return false
        delay(250)
        waited += 250
    }
    return pdfLibStatus() == "ready"
}

/** "2026-11-30T09:50:13.000Z" → "30 Nov 2026 · 09:50 UTC" (as recorded). */
private fun fmtSigDate(iso: String): String {
    if (iso.length < 16) return iso
    val months = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    return try {
        val day = iso.substring(8, 10).toInt()
        val mon = months[iso.substring(5, 7).toInt() - 1]
        "$day $mon ${iso.substring(0, 4)} · ${iso.substring(11, 16)} UTC"
    } catch (e: Exception) { iso }
}

private fun parseSigResults(res: JsonObject): List<SigResult> {
    val arr = try { res["signatures"]?.jsonArray } catch (e: Exception) { null } ?: return emptyList()
    return arr.mapNotNull { el ->
        try {
            val o = el.jsonObject
            SigResult(
                status = o.asyncStr("status"),
                reason = o.asyncStr("reason"),
                signerName = o.asyncStr("signerName"),
                signerSubject = o.asyncStr("signerSubject"),
                issuerName = o.asyncStr("issuerName"),
                signingTime = o.asyncStr("signingTime"),
                certValidFrom = o.asyncStr("certValidFrom"),
                certValidTo = o.asyncStr("certValidTo"),
                digestAlgorithm = o.asyncStr("digestAlgorithm"),
                coversWholeFile = o.asyncStr("coversWholeFile") != "false"
            )
        } catch (e: Exception) { null }
    }
}

@Composable
private fun SigDetailRow(label: String, value: String) {
    if (value.isBlank()) return
    Row(Modifier.fillMaxWidth()) {
        Text(label, fontSize = 12.sp, color = MutedText, modifier = Modifier.width(118.dp))
        Text(value, fontSize = 12.5.sp, color = NavyText, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SigResultCard(r: SigResult, heading: String?) {
    val (badgeColor, title, titleColor) = when (r.status) {
        "valid" -> Triple(Color(0xFF16A34A), "Signature Verified", Color(0xFF12805C))
        "invalid" -> Triple(Color(0xFFDC2626), "Signature Invalid", Color(0xFFC62F3B))
        else -> Triple(Color(0xFFD97706), "Could Not Verify", Color(0xFFB45309))
    }
    WhiteCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (heading != null) {
                Text(heading, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MutedText)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).background(badgeColor, RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center
                ) {
                    when (r.status) {
                        "valid" -> QrIcon(IconKind.Check, Color.White, size = 28.dp)
                        "invalid" -> Text("✗", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        else -> Text("!", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = titleColor)
                    Text(
                        when (r.status) {
                            "valid" -> "This document has not been changed since it was signed."
                            "invalid" -> r.reason
                            else -> r.reason
                        },
                        fontSize = 12.5.sp, color = MutedText
                    )
                }
            }
            SigDetailRow("Signed by", r.signerName.ifBlank { r.signerSubject })
            if (r.signerName.isNotBlank() && r.signerSubject.isNotBlank() && r.signerName != r.signerSubject) {
                SigDetailRow("Certificate", r.signerSubject)
            }
            SigDetailRow("Issued by", r.issuerName)
            SigDetailRow("Signed on", fmtSigDate(r.signingTime))
            if (r.certValidFrom.isNotBlank() && r.certValidTo.isNotBlank()) {
                SigDetailRow("Certificate valid", "${fmtSigDate(r.certValidFrom)} to ${fmtSigDate(r.certValidTo)}")
            }
            SigDetailRow("Digest", r.digestAlgorithm)
            if (!r.coversWholeFile) {
                Text(
                    "Note: this signature covers an earlier version of this file — more content was added after it was signed.",
                    fontSize = 11.5.sp, color = Color(0xFFB45309)
                )
            }
        }
    }
}

@Composable
fun VerifySignatureScreen(state: AppState) {
    val scope = rememberCoroutineScope()
    var files by remember { mutableStateOf<List<WebFile>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var encrypted by remember { mutableStateOf(false) }
    var needsPassword by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<SigResult>?>(null) }
    var unlockBusy by remember { mutableStateOf(false) }
    var unlockNote by remember { mutableStateOf("") }
    val file = files.firstOrNull()

    suspend fun runVerify(f: WebFile, pw: String?) {
        busy = true
        status = "Verifying the signature…"
        error = null
        passwordError = null
        if (encrypted && !awaitPdfLibs()) {
            busy = false
            status = ""
            error = "The PDF viewer library couldn't load. Check your connection and reload the page."
            return
        }
        val args = if (pw != null) {
            "{\"fileId\":${sigJsonStr(f.id)},\"password\":${sigJsonStr(pw)}}"
        } else {
            "{\"fileId\":${sigJsonStr(f.id)}}"
        }
        val res = sigCall("verify", args, timeoutMs = 180_000)
        busy = false
        status = ""
        when {
            res == null -> error = "Verification timed out. Please try again."
            !res.asyncOk() -> {
                val code = res.asyncStr("code")
                if (code == "wrong_password" || code == "need_password") {
                    passwordError = res.asyncError()
                    needsPassword = true
                } else {
                    error = res.asyncError()
                }
            }
            else -> {
                results = parseSigResults(res)
                val first = results?.firstOrNull()
                recordHistory(
                    "Verify PDF Signature", f.name,
                    when {
                        results.isNullOrEmpty() -> "No signature found"
                        first?.status == "valid" -> "Signature verified"
                        first?.status == "invalid" -> "Signature invalid"
                        else -> "Could not verify"
                    }
                )
            }
        }
    }

    LaunchedEffect(file?.id) {
        results = null
        error = null
        passwordError = null
        password = ""
        needsPassword = false
        encrypted = false
        unlockNote = ""
        status = ""
        val f = file ?: return@LaunchedEffect
        busy = true
        status = "Reading the PDF…"
        if (!awaitSigLib()) {
            busy = false
            status = ""
            error = "The signature engine couldn't load. Check your connection and reload the page."
            return@LaunchedEffect
        }
        val res = sigCall("inspect", "{\"fileId\":${sigJsonStr(f.id)}}", timeoutMs = 60_000)
        if (res == null || !res.asyncOk()) {
            busy = false
            status = ""
            error = res?.asyncError() ?: "Reading the PDF timed out. Please try again."
            return@LaunchedEffect
        }
        if (res.asyncStr("isPdf") != "true") {
            busy = false
            status = ""
            error = "This file is not a PDF. Choose a PDF file to check its signature."
            return@LaunchedEffect
        }
        encrypted = res.asyncStr("encrypted") == "true"
        if (encrypted) {
            // Warm up the PDF viewer library: it confirms the password
            // (and later builds the unlocked copy). The signature check
            // itself runs on the raw bytes and needs no password.
            loadPdfLibs()
            busy = false
            status = ""
            needsPassword = true
        } else {
            runVerify(f, null)
        }
    }

    fun downloadUnlocked() {
        val f = file ?: return
        if (unlockBusy) return
        unlockBusy = true
        unlockNote = ""
        error = null
        scope.launch {
            if (!awaitPdfLibs()) {
                unlockBusy = false
                error = "The PDF viewer library couldn't load. Check your connection and reload the page."
                return@launch
            }
            val b64 = loadFileBase64(f.id)
            if (b64 == null) {
                unlockBusy = false
                error = "Could not read the file. Please pick it again."
                return@launch
            }
            val res = pdfCall(
                "unlockPdf",
                "{\"pdf\":\"$b64\",\"password\":${sigJsonStr(password)}}",
                timeoutMs = 300_000
            )
            unlockBusy = false
            when {
                res == null -> error = "Building the unlocked copy timed out. Please try again."
                !res.asyncOk() -> error = res.asyncError()
                else -> {
                    val outB64 = res.asyncStr("b64")
                    val pages = res.asyncStr("pages")
                    val total = res.asyncStr("totalPages")
                    val outName = f.name.removeSuffix(".pdf").removeSuffix(".PDF") + "-unlocked.pdf"
                    downloadFileBase64(outName, outB64, "application/pdf")
                    unlockNote = if (total.isNotBlank() && total != pages) {
                        "Unlocked copy downloaded — $pages of $total pages (pages are rebuilt as images, up to 20 pages). It opens without a password."
                    } else {
                        "Unlocked copy downloaded — it opens without a password."
                    }
                    recordHistory("Verify PDF Signature", f.name, "Unlocked copy downloaded")
                }
            }
        }
    }

    ToolPage(
        IconKind.Shield, "Verify PDF Signature",
        "All Tools › PDF Tools › Verify PDF Signature — check the digital signature on a PDF " +
            "(for example an e-Aadhaar) and see who signed it and whether it was changed after signing."
    ) {
        item {
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    FileZone(
                        state, files, SIG_PDF_SPEC, "PDF only (max 25 MB)",
                        bigUploadButton = true, bigUploadLabel = "Upload PDF"
                    ) { files = it.take(1) }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        QrIcon(IconKind.Shield, Color(0xFF12805C), size = 16.dp)
                        Spacer(Modifier.width(7.dp))
                        Text(
                            "Your file never leaves your device — the check runs entirely in your browser.",
                            fontSize = 12.5.sp, color = Color(0xFF12805C), fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (busy) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(17.dp), strokeWidth = 2.dp, color = PurplePrimary)
                            Spacer(Modifier.width(9.dp))
                            Text(status, fontSize = 12.5.sp, color = MutedText)
                        }
                    }
                    error?.let {
                        Text(it, fontSize = 13.sp, color = Color(0xFFC62F3B))
                    }

                    if (needsPassword && results == null) {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                QrIcon(IconKind.Lock, Color(0xFFB45309), size = 17.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "This PDF is password-protected.",
                                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NavyText
                                )
                            }
                            Text(
                                "Enter its password to open it and verify the signature. The password stays in your browser — it is never sent anywhere.",
                                fontSize = 12.5.sp, color = MutedText
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it; passwordError = null },
                                label = { Text("PDF password") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            passwordError?.let {
                                Text(it, fontSize = 13.sp, color = Color(0xFFC62F3B))
                            }
                            Text(
                                "Tip: e-Aadhaar PDFs usually open with the first 4 letters of your name in CAPITALS + your birth year (for example, RAJE1990).",
                                fontSize = 12.sp, color = MutedText
                            )
                            PrimaryToolButton("Verify Signature", enabled = !busy, busy = busy) {
                                val f = file
                                if (f != null) scope.launch { runVerify(f, password) }
                            }
                        }
                    }
                }
            }
        }

        val sigs = results
        if (sigs != null && sigs.isEmpty()) {
            item {
                WhiteCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(52.dp).background(Color(0xFF64748B), RoundedCornerShape(50)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("?", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(
                                "No digital signature found in this PDF.",
                                fontSize = 17.sp, fontWeight = FontWeight.Bold, color = NavyText,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            "This file was not digitally signed, or its signature is stored in a way this tool cannot read.",
                            fontSize = 12.5.sp, color = MutedText
                        )
                    }
                }
            }
        }
        if (sigs != null && sigs.isNotEmpty()) {
            if (sigs.size > 1) {
                item {
                    Text(
                        "This PDF has ${sigs.size} digital signatures:",
                        fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NavyText
                    )
                }
            }
            sigs.forEachIndexed { i, r ->
                item {
                    SigResultCard(r, if (sigs.size > 1) "Signature ${i + 1}" else null)
                }
            }
        }

        if (sigs != null && file != null) {
            item {
                WhiteCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Text("Download", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NavyText)
                        PrimaryToolButton("Download Original", enabled = !unlockBusy, busy = false) {
                            downloadRegisteredFile(file.id, file.name)
                            state.toast("Downloading the original file")
                            recordHistory("Verify PDF Signature", file.name, "Original downloaded")
                        }
                        Text(
                            "The original file, exactly as you picked it — its digital signature stays fully intact." +
                                if (encrypted) " It is still password-protected, so the password will be asked when it is opened." else "",
                            fontSize = 12.sp, color = MutedText
                        )
                        if (encrypted) {
                            OutlinedButton(
                                onClick = { downloadUnlocked() },
                                enabled = !unlockBusy,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(42.dp)
                            ) {
                                if (unlockBusy) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = PurplePrimary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Building the unlocked copy…", fontSize = 13.sp)
                                } else {
                                    Text("Download Unlocked Copy", fontSize = 13.sp)
                                }
                            }
                            Text(
                                "The unlocked copy is for printing and sharing — it does not carry the digital signature. " +
                                    "Keep the original file as the signed original.",
                                fontSize = 11.5.sp, color = MutedText
                            )
                            if (unlockNote.isNotBlank()) {
                                Text(unlockNote, fontSize = 12.5.sp, color = Color(0xFF12805C))
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    "What this check proves: the signature is cryptographically genuine and the document has not changed since it was signed. " +
                        "It does not check the signer's certificate against a trusted authority list — that chain-of-trust check needs the issuer's root certificate, which a browser tool cannot do.",
                    fontSize = 11.5.sp, color = MutedText
                )
            }
        }
    }
}
