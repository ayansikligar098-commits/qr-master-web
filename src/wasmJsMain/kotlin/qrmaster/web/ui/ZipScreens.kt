package qrmaster.web.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

// ── ZIP Extract ──────────────────────────────────────────────────────────
// The ZIP is opened entirely in the browser (JSZip, bundled locally) —
// the file is never uploaded anywhere. The shell lists the entries;
// each one can be downloaded on its own, or all of them one after
// another via Download All.

private data class ZipEntry(val path: String, val name: String, val size: Long)

private fun zipJsonStr(s: String): String =
    "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

private suspend fun awaitZipLib(): Boolean {
    loadZipLib()
    var waited = 0L
    while (waited < 20_000) {
        val s = zipLibStatus()
        if (s == "ready") return true
        if (s.startsWith("error")) return false
        delay(200)
        waited += 200
    }
    return zipLibStatus() == "ready"
}

@Composable
fun ZipExtractScreen(state: AppState) {
    val scope = rememberCoroutineScope()
    var files by remember { mutableStateOf<List<WebFile>>(emptyList()) }
    var entries by remember { mutableStateOf<List<ZipEntry>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var doneNote by remember { mutableStateOf("") }
    val file = files.firstOrNull()

    LaunchedEffect(Unit) { loadZipLib() }

    LaunchedEffect(file?.id) {
        entries = emptyList()
        error = null
        doneNote = ""
        status = ""
        val f = file ?: return@LaunchedEffect
        busy = true
        status = "Reading the ZIP…"
        if (!awaitZipLib()) {
            busy = false
            status = ""
            error = "The ZIP engine couldn't load. Check your connection and reload the page."
            return@LaunchedEffect
        }
        val res = zipCall("list", "{\"fileId\":${zipJsonStr(f.id)}}", timeoutMs = 180_000)
        busy = false
        status = ""
        when {
            res == null -> error = "Reading the ZIP timed out. Please try again."
            !res.asyncOk() -> error = res.asyncError()
            else -> {
                val arr = try { res["entries"]?.jsonArray } catch (e: Exception) { null }
                entries = arr?.mapNotNull { el ->
                    try {
                        val o = el.jsonObject
                        ZipEntry(
                            path = o.asyncStr("path"),
                            name = o.asyncStr("name"),
                            size = o.asyncStr("size").toLongOrNull() ?: 0L
                        )
                    } catch (e: Exception) { null }
                }?.filter { it.path.isNotBlank() } ?: emptyList()
                if (entries.isEmpty()) {
                    error = "This ZIP is empty — there are no files inside it."
                } else {
                    recordHistory("ZIP Extract", f.name, "${entries.size} files inside")
                }
            }
        }
    }

    fun extractOne(e: ZipEntry) {
        val f = file ?: return
        scope.launch {
            error = null
            val res = zipCall(
                "extractOne",
                "{\"fileId\":${zipJsonStr(f.id)},\"path\":${zipJsonStr(e.path)}}",
                timeoutMs = 180_000
            )
            when {
                res == null -> error = "Extracting timed out. Please try again."
                !res.asyncOk() -> error = res.asyncError()
                else -> state.toast("Downloading ${e.name}")
            }
        }
    }

    fun extractAll() {
        val f = file ?: return
        if (busy) return
        busy = true
        error = null
        doneNote = ""
        status = "Extracting all files…"
        scope.launch {
            val res = zipCall(
                "extractAll",
                "{\"fileId\":${zipJsonStr(f.id)}}",
                timeoutMs = 600_000
            )
            busy = false
            status = ""
            when {
                res == null -> error = "Extracting timed out. Please try again."
                !res.asyncOk() -> error = res.asyncError()
                else -> {
                    val count = res.asyncStr("count").toIntOrNull() ?: entries.size
                    doneNote = "$count file${if (count == 1) "" else "s"} downloaded — check your downloads folder."
                    recordHistory("ZIP Extract", f.name, "Extracted all $count files")
                }
            }
        }
    }

    ToolPage(
        IconKind.FileText, "ZIP Extract",
        "All Tools › File Tools › ZIP Extract — open a ZIP file and download the files inside it. " +
            "Everything happens in your browser: your file is never uploaded."
    ) {
        item {
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    FileZone(
                        state, files, ZIP_SPEC, "ZIP only (max 200 MB)",
                        bigUploadButton = true, bigUploadLabel = "Upload ZIP"
                    ) { files = it.take(1) }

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
                    if (doneNote.isNotBlank()) {
                        Text(doneNote, fontSize = 13.sp, color = Color(0xFF12805C))
                    }

                    if (entries.isNotEmpty()) {
                        val total = entries.sumOf { it.size }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${entries.size} file${if (entries.size == 1) "" else "s"} inside · ${formatBytes(total)} total",
                                fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NavyText,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                files = emptyList()
                            }) { Text("Clear", color = Color(0xFFC62F3B), fontSize = 12.5.sp) }
                        }
                        entries.forEach { e ->
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        e.name, fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold, color = NavyText, maxLines = 1
                                    )
                                    val sub = if (e.path != e.name) {
                                        "${e.path} · ${formatBytes(e.size)}"
                                    } else {
                                        formatBytes(e.size)
                                    }
                                    Text(sub, fontSize = 11.5.sp, color = MutedText, maxLines = 1)
                                }
                                Spacer(Modifier.width(10.dp))
                                OutlinedButton(
                                    onClick = { extractOne(e) },
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier.height(38.dp)
                                ) {
                                    QrIcon(IconKind.Download, PurplePrimary, size = 15.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Download", fontSize = 12.5.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        PrimaryToolButton(
                            "Download All (${entries.size} files)",
                            enabled = !busy, busy = busy
                        ) { extractAll() }
                        Text(
                            "Downloads start one by one. If your browser asks, allow multiple downloads for this site. " +
                                "Files inside folders download with their file name only.",
                            fontSize = 11.5.sp, color = MutedText
                        )
                    }
                }
            }
        }
        item {
            Text(
                "Good to know: password-protected ZIP files can't be opened here. " +
                    "Large ZIPs are read into your browser's memory, so very large archives work best on a computer.",
                fontSize = 12.sp, color = MutedText
            )
        }
    }
}
