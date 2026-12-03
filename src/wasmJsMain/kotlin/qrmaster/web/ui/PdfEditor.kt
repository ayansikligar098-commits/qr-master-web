package qrmaster.web.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import qrmaster.web.data.nowMillis
import kotlin.JsFun
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ── PDF Editor (Smallpdf-style) ────────────────────────────────────────────
// pdf.js renders page previews; the overlay objects live in Compose in
// DISPLAYED page points (origin top-left). On Download, the shell rebuilds
// the document with pdf-lib in the editor's page order and burns every
// object onto the real pages (see __qmEditorExport in index.html).
// Honest limits (also shown in the UI): the Edit Text tool replaces text
// that lives in the PDF's own text layer for real — the shell rewrites the
// page content stream so the old text is gone from the file, and draws the
// replacement at the same place/size/colour (see the qmte engine in
// index.html). Scanned/image pages have no text layer and are reported
// honestly instead of faked. Redaction draws an opaque cover box, it is
// not certified content removal.

@JsFun("(argsJson) => { window.__qmEditorExport(argsJson); }")
external fun editorExportStart(argsJson: String)

/**
 * Mobile editor focus mode: hides the shell's top ad bar (the
 * `qm-ads-off` class the bar's own close button uses) so the page
 * gets the height. If the user had already closed the bar
 * themselves, the class is left alone both ways — the data
 * attribute marks the class as OURS, and only ours is removed.
 */
@JsFun("(on) => { var r = document.documentElement; if (on) { if (!r.classList.contains('qm-ads-off')) { r.classList.add('qm-ads-off'); r.setAttribute('data-qm-editor-ads', '1'); } } else if (r.getAttribute('data-qm-editor-ads') === '1') { r.classList.remove('qm-ads-off'); r.removeAttribute('data-qm-editor-ads'); } }")
external fun editorAdsOff(on: Boolean)

@JsFun("(k) => { return window.__qmStoreGet ? window.__qmStoreGet(k) : ''; }")
external fun storeGet(k: String): String

@JsFun("(k, v) => { if (window.__qmStoreSet) window.__qmStoreSet(k, v); }")
external fun storeSet(k: String, v: String)

data class EdObj(
    val id: Int,
    val type: String, // text | image | rect | ellipse | highlight | redact | path
    val x: Float, val y: Float, val w: Float, val h: Float,
    val text: String = "",
    val fontSize: Float = 16f,
    val color: Long = 0xFF111827,
    val bold: Boolean = false,
    val opacity: Float = 1f,
    val dataUrl: String? = null,
    val points: List<Pair<Float, Float>> = emptyList(), // relative 0..1 in box; (-1,-1) = pen up
    val strokeWidth: Float = 2f,
    val fill: Boolean = false,
    val rotation: Float = 0f, // degrees, clockwise on screen (Smallpdf-style rotate handle)
    val fontFamily: String = "sans", // text only: sans | serif | mono | script
    val align: String = "left" // text only: left | center | right
)

data class EdPageState(
    val srcIndex: Int, // -1 = blank page
    val extraRotation: Int = 0,
    val crop: List<Float>? = null, // x, y, w, h in displayed points
    val objects: List<EdObj> = emptyList()
)

/**
 * The currently open document, held OUTSIDE the composable on purpose.
 * The app shell swaps between its desktop and mobile layouts at 760 dp,
 * which disposes and recreates this screen — with the document only in
 * `remember`, crossing that breakpoint (window resize, device rotation)
 * threw away the loaded PDF and every edit. The screen initialises from
 * this cache and mirrors back into it; previews/thumbnails are not
 * cached (they re-render from pdfB64 on restore).
 *
 * The cache hands its document back ONLY to a recreation under the same
 * navigation epoch ([ownerEpoch] — a layout flip while the user stays
 * on this screen). A real navigation (fresh visit, or away and back)
 * bumps the epoch, and the editor then starts EMPTY: the previous
 * document lives on only as the IndexedDB record, behind the explicit
 * "Resume last PDF" button (owner's order — the old PDF must never
 * pop back open unasked).
 */
private object PdfEditorDocCache {
    var pdfB64: String? = null
    var fileName: String = ""
    var pages: List<EdPageState> = emptyList()
    var previews: Map<Int, String> = emptyMap()
    var thumbs: Map<Int, String> = emptyMap()
    var dims: Map<Int, Pair<Float, Float>> = emptyMap()
    var ownerEpoch: Int = -1
}

private const val PDF_IDB_NAME = "pdf-session"

/** Base64 length cap for IndexedDB persistence (~48 MB of PDF). Beyond
 *  this the document still opens and works in-session via
 *  [PdfEditorDocCache]; it just isn't written to durable storage. */
private const val PDF_IDB_MAX_B64 = 64 * 1024 * 1024

private fun pdfJsonEsc(s: String): String =
    s.replace("\\", "\\\\").replace("\"", "\\\"")

/** Serialises the open document for IndexedDB (original PDF bytes as
 *  base64 — JSON-safe as-is — plus the file name). Mirrors the Passport
 *  tool's ppSaveSession: document-level only, edits are NOT saved. */
private fun pdfSessionJson(b64: String, name: String): String =
    "{\"v\":1,\"fileName\":\"${pdfJsonEsc(name)}\",\"pdf\":\"$b64\"}"

private fun pdfSaveSession(b64: String, name: String) {
    if (b64.length > PDF_IDB_MAX_B64) return
    idbSave(PDF_IDB_NAME, pdfSessionJson(b64, name))
}

private enum class EdTool { Select, Text, EditText, Draw, Highlight, Underline, Strike, Squiggle, Rect, Ellipse, Line, Check, Cross, Arrow, Redact, Crop, Eraser }
private enum class EdTab { Edit, Sign, Organize, Form }

/**
 * One fillable AcroForm field of the open document, as reported by the
 * shell's `formFields` op. [value] is the field's current value: the
 * text content, "true"/"false" for a checkbox, or the selected option
 * for a radio group / dropdown. On download the values travel in the
 * export args and the shell fills + flattens them into the real PDF
 * (see qmEditorExport in index.html).
 */
data class EdFormField(
    val name: String,
    val type: String, // text | checkbox | radio | dropdown | signature | button | other
    val value: String,
    val options: List<String> = emptyList()
)

/**
 * One run of EXISTING text inside the PDF, as reported by the shell's
 * `pageTextRuns` op (the qmte engine in index.html reads the page's real
 * content stream). Coordinates are DISPLAYED page points (origin
 * top-left), the same space overlay objects use, so hit-testing and the
 * outline boxes need no conversion. [editable] is false for rotated text
 * and fonts whose encoding can't be decoded safely — those runs are
 * shown greyed and tapping one explains instead of faking an edit.
 */
data class EdTextRun(
    val id: Int,
    val text: String,
    val x: Float, val y: Float, val w: Float, val h: Float,
    val size: Float,
    val colorHex: String,
    val editable: Boolean
)

/** Parses the `runs` array of a `pageTextRuns` op result. */
private fun parseEdTextRuns(res: JsonObject): List<EdTextRun> {
    val arr = res["runs"] as? JsonArray ?: return emptyList()
    return arr.mapNotNull { el ->
        val o = el as? JsonObject ?: return@mapNotNull null
        EdTextRun(
            id = o.asyncStr("id").toIntOrNull() ?: return@mapNotNull null,
            text = o.asyncStr("text"),
            x = o.asyncStr("x").toFloatOrNull() ?: 0f,
            y = o.asyncStr("y").toFloatOrNull() ?: 0f,
            w = o.asyncStr("w").toFloatOrNull() ?: 0f,
            h = o.asyncStr("h").toFloatOrNull() ?: 0f,
            size = o.asyncStr("size").toFloatOrNull() ?: 0f,
            colorHex = o.asyncStr("color"),
            editable = o.asyncStr("editable") == "true"
        )
    }
}

/** Parses the `fields` array of a `formFields` op result. */
private fun parseEdFormFields(res: JsonObject): List<EdFormField> {
    val arr = res["fields"] as? JsonArray ?: return emptyList()
    return arr.mapNotNull { el ->
        val o = el as? JsonObject ?: return@mapNotNull null
        val opts = (o["options"] as? JsonArray)
            ?.mapNotNull { (it as? kotlinx.serialization.json.JsonPrimitive)?.content } ?: emptyList()
        EdFormField(o.asyncStr("name"), o.asyncStr("type"), o.asyncStr("value"), opts)
    }
}

/** Parses "1-3, 5" style page ranges into 0-based page indices. */
private fun edParseRange(input: String, total: Int): List<Int> {
    val out = ArrayList<Int>()
    for (part in input.split(",")) {
        val p = part.trim()
        if (p.isEmpty()) continue
        val dash = p.indexOf('-', 1)
        if (dash > 0) {
            val a = p.substring(0, dash).trim().toIntOrNull()
            val b = p.substring(dash + 1).trim().toIntOrNull()
            if (a != null && b != null) {
                val lo = min(a, b); val hi = max(a, b)
                for (n in lo..hi) if (n in 1..total && (n - 1) !in out) out.add(n - 1)
            }
        } else {
            val n = p.toIntOrNull()
            if (n != null && n in 1..total && (n - 1) !in out) out.add(n - 1)
        }
    }
    return out
}

private val ED_COLORS = listOf(
    0xFF111827L, 0xFFFFFFFFL, 0xFFDC2626L, 0xFF2563EBL, 0xFF059669L,
    0xFFF59E0BL, 0xFF7C3AEDL, 0xFFFDE047L, 0xFFDB2777L, 0xFF64748BL
)

private fun edHex(argb: Long): String =
    "#" + (argb and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')

/** Maps a shell/pdf.js failure to the honest message shown to the user. */
private fun friendlyPdfError(raw: String?): String {
    val m = (raw ?: "").trim()
    return when {
        m.contains("password", ignoreCase = true) ->
            "This PDF is password-protected and can't be opened here. If you know the password, remove it first (for example, open the file in a PDF viewer and save or print it to a new PDF), then try again."
        m.contains("timed out", ignoreCase = true) ->
            "Rendering timed out — this file may be too heavy for the browser right now. Please try again."
        m.contains("invalid", ignoreCase = true) || m.contains("corrupt", ignoreCase = true) ->
            "This PDF couldn't be opened — the file appears to be corrupt or invalid."
        m.isBlank() -> "Couldn't render this page. Please try again."
        else -> m
    }
}

private fun edTextBox(text: String, size: Float): Pair<Float, Float> {
    val lines = text.split("\n")
    val w = (lines.maxOfOrNull { it.length } ?: 0) * size * 0.56f + 10f
    val h = lines.size * size * 1.25f + 6f
    return max(30f, w) to max(18f, h)
}

private suspend fun ensureEditorLibs(): String? {
    loadPdfLibs()
    var tries = 0
    var status = pdfLibStatus()
    while (status != "ready" && tries < 120) {
        if (status.startsWith("error")) return status.removePrefix("error:")
        delay(300); tries++; status = pdfLibStatus()
    }
    return if (status == "ready") null else "The PDF engine is still loading. Try again in a moment."
}

@Composable
fun EditorHeaderButtons(onOpenNew: () -> Unit, onDownload: () -> Unit, busy: Boolean) {
    OutlinedButton(onClick = onOpenNew) { Text("Open PDF", fontSize = 13.sp) }
    Spacer(Modifier.width(10.dp))
    Button(onClick = onDownload, enabled = !busy,
        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
        shape = RoundedCornerShape(11.dp)) {
        if (busy) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
        else Text("Download PDF", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PdfEditorScreen(state: AppState) {
    val scope = rememberCoroutineScope()
    // The navigation epoch this screen instance was created under. The
    // doc cache only hands its document back when it was cached under
    // THIS epoch (a 760 dp layout flip recreating us mid-edit). Any
    // real navigation — a fresh visit, or leaving and coming back —
    // bumps the epoch, so the editor starts EMPTY and the previous
    // document can return only via Upload or "Resume last PDF".
    val entryEpoch = remember { state.navEpoch }
    val cacheLive = PdfEditorDocCache.ownerEpoch == entryEpoch && PdfEditorDocCache.pdfB64 != null
    var files by remember { mutableStateOf<List<WebFile>>(emptyList()) }
    var pdfB64 by remember { mutableStateOf<String?>(if (cacheLive) PdfEditorDocCache.pdfB64 else null) }
    var fileName by remember { mutableStateOf(if (cacheLive) PdfEditorDocCache.fileName else "") }
    var pages by remember { mutableStateOf(if (cacheLive) PdfEditorDocCache.pages else emptyList()) }
    // The IndexedDB record from a previous visit (base64 to file name),
    // once the entry check finds one. It is NEVER opened automatically —
    // it only arms the "Resume last PDF" button on the empty state.
    var savedSession by remember { mutableStateOf<Pair<String, String>?>(null) }
    var current by remember { mutableStateOf(0) }
    var tool by remember { mutableStateOf(EdTool.Select) }
    var tab by remember { mutableStateOf(EdTab.Edit) }
    var selectedId by remember { mutableStateOf<Int?>(null) }
    var nextId by remember { mutableStateOf(1) }
    var zoom by remember { mutableStateOf(1f) }
    var zoomMode by remember { mutableStateOf("page") } // "page" | "width" | "manual"
    // Default mode screen ki chaudi par nirbhar hai (neeche workspace me
    // set hota hai): tang screen par "width" (panna poori chaudi me),
    // badi screen par "page" (poora panna ek saath). Ek baar user khud
    // koi zoom button daba de to ye flag uske faisle ko default se
    // badalne nahi deta.
    var zoomTouched by remember { mutableStateOf(false) }
    // Jis pdf.js scale par maujooda page previews bane hain. Aam taur
    // par 2.0; bada zoom chunne par current page isse zyada scale par
    // dobara render hota hai (neeche wala LaunchedEffect) taaki zoom
    // asal re-render ho, sirf bitmap ka khinchna nahi.
    var previewScale by remember { mutableStateOf(2.0) }
    var vpSize by remember { mutableStateOf(IntSize.Zero) } // measured page-viewport size, px
    val vScroll = rememberScrollState() // hoisted: page switches scroll back to the top
    val hScroll = rememberScrollState() // page viewport ki dayein-baayein scroll (zoom par)
    var vpContentSize by remember { mutableStateOf(IntSize.Zero) } // render hue page + padding ka naap, px (canvas scrollbar ke liye)
    var propsOpen by remember { mutableStateOf(false) } // Properties panel: on demand (selection / toggle), never permanent
    var railOpen by remember { mutableStateOf(true) } // thumbnails rail: toggleable from the bottom bar
    var railInitDone by remember { mutableStateOf(false) } // narrow screen par rail band se shuru hota hai (neeche LaunchedEffect)
    var busy by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var previews by remember { mutableStateOf<Map<Int, String>>(if (cacheLive) PdfEditorDocCache.previews else emptyMap()) } // outPage -> dataUrl (2x)
    var thumbs by remember { mutableStateOf<Map<Int, String>>(if (cacheLive) PdfEditorDocCache.thumbs else emptyMap()) }
    var dims by remember { mutableStateOf<Map<Int, Pair<Float, Float>>>(if (cacheLive) PdfEditorDocCache.dims else emptyMap()) } // outPage -> displayed pts
    var pageErrors by remember { mutableStateOf<Map<Int, String>>(emptyMap()) } // outPage -> render error (never spin forever)
    var undoStack by remember { mutableStateOf<List<List<EdPageState>>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<List<EdPageState>>>(emptyList()) }
    // pdfB64 snapshots paired 1:1 with the page snapshots above: an
    // Edit Text replacement swaps the whole source document (the shell
    // rewrites its content stream), so undo/redo must restore the bytes
    // alongside the page list or the two would drift apart.
    var b64UndoStack by remember { mutableStateOf<List<String>>(emptyList()) }
    var b64RedoStack by remember { mutableStateOf<List<String>>(emptyList()) }
    // Edit Text tool state: the runs of existing text per output page,
    // an honest note for pages whose text can't be edited (scanned,
    // grouped, rotated), and the run currently open in the edit dialog.
    var textRuns by remember { mutableStateOf<Map<Int, List<EdTextRun>>>(emptyMap()) }
    var textPageNote by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var textRunsBusy by remember { mutableStateOf(false) }
    var editRun by remember { mutableStateOf<EdTextRun?>(null) }
    var editRunPage by remember { mutableStateOf(-1) }
    var editText by remember { mutableStateOf("") }
    var wmText by remember { mutableStateOf("") }
    var wmOpacity by remember { mutableStateOf(0.16f) }
    var wmColor by remember { mutableStateOf(0xFF7C3AEDL) }
    var wmPanel by remember { mutableStateOf(false) }
    var draftRect by remember { mutableStateOf<List<Float>?>(null) } // x,y,w,h displayed pts
    var draftPoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var sigStrokes by remember { mutableStateOf<List<List<Pair<Float, Float>>>>(emptyList()) }
    var savedSigs by remember { mutableStateOf<List<List<List<Pair<Float, Float>>>>>(emptyList()) }
    // Fillable form fields of the open document (Fill Form tab). Empty
    // for PDFs without an AcroForm — the tab then stays hidden.
    var formFields by remember { mutableStateOf<List<EdFormField>>(emptyList()) }
    var extractRange by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    val page = pages.getOrNull(current)
    val pageDims = dims[current] ?: (595.28f to 841.89f)
    val selected = page?.objects?.firstOrNull { it.id == selectedId }

    fun snapshot() {
        undoStack = (undoStack + listOf(pages)).takeLast(60)
        b64UndoStack = (b64UndoStack + listOf(pdfB64 ?: "")).takeLast(60)
        redoStack = emptyList()
        b64RedoStack = emptyList()
    }
    fun replacePage(idx: Int, p: EdPageState) {
        pages = pages.toMutableList().also { it[idx] = p }
    }
    fun mutateSelected(transform: (EdObj) -> EdObj) {
        val p = pages.getOrNull(current) ?: return; val id = selectedId ?: return
        replacePage(current, p.copy(objects = p.objects.map { if (it.id == id) transform(it) else it }))
    }
    fun deleteSelected() {
        val p = pages.getOrNull(current) ?: return; val id = selectedId ?: return
        snapshot()
        replacePage(current, p.copy(objects = p.objects.filter { it.id != id }))
        selectedId = null
    }
    fun duplicateSelected() {
        val p = pages.getOrNull(current) ?: return
        val sel = p.objects.firstOrNull { it.id == selectedId } ?: return
        val copy = sel.copy(id = nextId++, x = sel.x + 14f, y = sel.y + 14f)
        snapshot()
        replacePage(current, p.copy(objects = p.objects + copy))
        selectedId = copy.id
    }
    suspend fun renderOutPage(idx: Int, forThumb: Boolean): Boolean {
        val p = pages.getOrNull(idx) ?: return false
        val b64 = pdfB64 ?: return false
        if (p.srcIndex < 0) {
            dims = dims + (idx to (595.28f to 841.89f))
            return true
        }
        val scale = if (forThumb) 0.35 else previewScale
        val res = pdfCall("renderPage", buildJsonObject {
            put("pdf", b64); put("page", p.srcIndex + 1); put("scale", scale); put("rotation", p.extraRotation)
        }.toString(), 120_000)
        if (res == null) {
            pageErrors = pageErrors + (idx to friendlyPdfError("Rendering timed out"))
            return false
        }
        if (!res.asyncOk()) {
            pageErrors = pageErrors + (idx to friendlyPdfError(res.asyncError()))
            return false
        }
        val img = res.asyncStr("image")
        val pw = res.asyncStr("pw").toFloatOrNull()
        val ph = res.asyncStr("ph").toFloatOrNull()
        if (pw == null || ph == null) {
            pageErrors = pageErrors + (idx to friendlyPdfError(null))
            return false
        }
        pageErrors = pageErrors - idx
        if (forThumb) thumbs = thumbs + (idx to img)
        else { previews = previews + (idx to img); dims = dims + (idx to (pw to ph)) }
        return true
    }

    fun renderCurrent() { scope.launch { renderOutPage(current, false) } }
    fun renderThumb(idx: Int) { scope.launch { renderOutPage(idx, true) } }

    /** Puts a previous source document back (undo/redo across an Edit
     *  Text replacement): session, run cache and every preview follow,
     *  because they were all rendered from the other bytes. (Declared
     *  after the render helpers — Kotlin local functions must be
     *  declared before use.) */
    fun restoreB64(b64: String) {
        pdfB64 = b64
        pdfSaveSession(b64, fileName)
        textRuns = emptyMap(); textPageNote = emptyMap()
        previews = emptyMap(); thumbs = emptyMap(); dims = emptyMap(); pageErrors = emptyMap()
        if (pages.isNotEmpty()) {
            renderCurrent()
            pages.indices.forEach { renderThumb(it) }
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack = redoStack + listOf(pages)
        b64RedoStack = b64RedoStack + listOf(pdfB64 ?: "")
        pages = undoStack.last(); undoStack = undoStack.dropLast(1)
        val prevB64 = b64UndoStack.lastOrNull() ?: ""
        b64UndoStack = b64UndoStack.dropLast(1)
        selectedId = null
        if (current >= pages.size) current = max(0, pages.size - 1)
        if (prevB64.isNotBlank() && prevB64 != pdfB64) restoreB64(prevB64)
    }
    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack = undoStack + listOf(pages)
        b64UndoStack = b64UndoStack + listOf(pdfB64 ?: "")
        pages = redoStack.last(); redoStack = redoStack.dropLast(1)
        val nextB64 = b64RedoStack.lastOrNull() ?: ""
        b64RedoStack = b64RedoStack.dropLast(1)
        selectedId = null
        if (current >= pages.size) current = max(0, pages.size - 1)
        if (nextB64.isNotBlank() && nextB64 != pdfB64) restoreB64(nextB64)
    }

    // Mirror the open document into the cache so a shell layout flip
    // (desktop <-> mobile at 760 dp) can't lose it, and — when this screen
    // was recreated with a document still open — re-render its pages
    // (previews/thumbs/dims start empty after recreation).
    LaunchedEffect(pdfB64, fileName, pages, previews, thumbs, dims) {
        PdfEditorDocCache.pdfB64 = pdfB64
        PdfEditorDocCache.fileName = fileName
        PdfEditorDocCache.pages = pages
        PdfEditorDocCache.previews = previews
        PdfEditorDocCache.thumbs = thumbs
        PdfEditorDocCache.dims = dims
        PdfEditorDocCache.ownerEpoch = entryEpoch
    }
    LaunchedEffect(Unit) {
        if (pages.isNotEmpty() && pdfB64 != null && previews.isEmpty()) {
            statusText = "Opened ${pages.size} ${if (pages.size == 1) "page" else "pages"}."
            renderCurrent()
            pages.indices.forEach { renderThumb(it) }
        }
    }

    // Opens a document from its base64 bytes — the one pipeline both a
    // freshly picked file and an IndexedDB restore go through (page-count
    // check + page-1 render gate). Returns true when the document opened.
    suspend fun openDocument(b64: String, name: String, restored: Boolean): Boolean {
        busy = true; errorText = null; statusText = "Opening $name…"
        val libErr = ensureEditorLibs()
        if (libErr != null) { busy = false; errorText = libErr; return false }
        val res = pdfCall("count", buildJsonObject { put("pdf", b64) }.toString(), 60_000)
        if (res == null || !res.asyncOk()) {
            busy = false
            errorText = if (res == null) "Opening timed out. Please try again."
                else friendlyPdfError(res.asyncError())
            return false
        }
        val count = res.asyncStr("pages").toIntOrNull() ?: 0
        if (count <= 0) { busy = false; errorText = "This PDF has no pages."; return false }
        pdfB64 = b64; fileName = name
        val capped = min(count, 50)
        pages = (0 until capped).map { EdPageState(srcIndex = it) }
        current = 0; selectedId = null; undoStack = emptyList(); redoStack = emptyList()
        b64UndoStack = emptyList(); b64RedoStack = emptyList()
        textRuns = emptyMap(); textPageNote = emptyMap(); editRun = null
        formFields = emptyList()
        zoom = 1f; zoomMode = "page"; previewScale = 2.0; propsOpen = false
        previews = emptyMap(); thumbs = emptyMap(); dims = emptyMap(); pageErrors = emptyMap()
        // Gate on page 1 actually rendering. The pdf-lib page count above
        // ignores encryption, so without this gate a password-protected
        // (or otherwise unrenderable) file "opens" into a wall of endless
        // spinners. On failure: show the real reason and go back to the
        // file picker, usable for another file.
        val firstOk = renderOutPage(0, false)
        busy = false
        if (!firstOk) {
            val msg = pageErrors[0] ?: "Couldn't render this PDF."
            pages = emptyList(); pdfB64 = null
            previews = emptyMap(); thumbs = emptyMap(); dims = emptyMap(); pageErrors = emptyMap()
            statusText = null
            errorText = msg
            return false
        }
        statusText = when {
            restored -> "Your last document was restored — pick up right where you left off, or tap “Open PDF” to start over."
            count > 50 -> "Opened the first 50 of $count pages (editor limit)."
            else -> "Opened $count ${if (count == 1) "page" else "pages"}."
        }
        // Discover the document's fillable form fields (Fill Form tab).
        // Best-effort: a PDF without an AcroForm yields an empty list
        // and the tab simply never appears.
        val fres = pdfCall("formFields", buildJsonObject { put("pdf", b64) }.toString(), 60_000)
        if (fres != null && fres.asyncOk()) {
            formFields = parseEdFormFields(fres)
            if (formFields.isNotEmpty()) {
                statusText = (statusText ?: "") +
                    " This PDF has ${formFields.size} fillable form ${if (formFields.size == 1) "field" else "fields"} — see the Fill Form tab."
            }
        }
        if (tab == EdTab.Form && formFields.isEmpty()) tab = EdTab.Edit
        for (i in 0 until capped) renderThumb(i)
        // Persist the freshly opened document (a different file replaces
        // the previous record). A restore doesn't re-save — its record
        // is already the one in storage.
        if (!restored) pdfSaveSession(b64, name)
        return true
    }

    // Load a newly picked PDF.
    LaunchedEffect(files.firstOrNull()?.id) {
        val f = files.firstOrNull() ?: return@LaunchedEffect
        busy = true; errorText = null; statusText = "Opening ${f.name}…"
        val b64 = loadFileBase64(f.id)
        if (b64 == null) { busy = false; errorText = "Could not read this file."; return@LaunchedEffect }
        openDocument(b64, f.name, restored = false)
    }

    // Bring back the document saved in IndexedDB — ONLY when the user
    // taps "Resume last PDF" on the empty state (owner's order: the
    // editor must open empty; the old PDF must never appear unasked).
    // Document-level restore only: the original PDF comes back exactly
    // as opened; in-progress edits are not saved.
    fun resumeLastPdf() {
        val saved = savedSession ?: return
        if (pdfB64 != null || pages.isNotEmpty() || busy) return
        scope.launch {
            val ok = openDocument(saved.first, saved.second, restored = true)
            if (!ok) {
                // The saved copy no longer opens — drop the record so
                // the empty state comes up clean, quietly.
                idbClear(PDF_IDB_NAME)
                savedSession = null
                errorText = null; statusText = null
            }
        }
    }

    // Entry check: does IndexedDB hold a document from a previous
    // visit? The record is only READ here — it arms the "Resume last
    // PDF" button and is never opened automatically. (PdfEditorDocCache
    // covers layout flips inside one page load; this record is what
    // survives a discarded tab or a full page reload.)
    LaunchedEffect(Unit) {
        if (pdfB64 == null && pages.isEmpty()) {
            idbLoadStart(PDF_IDB_NAME, "pdf:restore")
            val res = awaitAsync("pdf:restore", 10_000)
            val json = if (res != null && res.asyncOk()) res.asyncStr("json") else ""
            // Re-check: the user may have picked a file meanwhile.
            if (json.isNotBlank() && pdfB64 == null && pages.isEmpty()) {
                val root = try {
                    toolsJson.parseToJsonElement(json).jsonObject
                } catch (e: Exception) { null }
                val savedB64 = root?.asyncStr("pdf") ?: ""
                val savedName = root?.asyncStr("fileName") ?: ""
                if (savedB64.isNotBlank()) {
                    savedSession = savedB64 to savedName.ifBlank { "Restored document.pdf" }
                }
            }
        }
    }

    // Saved signatures from local storage.
    LaunchedEffect(Unit) {
        try {
            val raw = storeGet("signatures")
            if (raw.isNotBlank()) {
                val arr = kotlinx.serialization.json.Json.parseToJsonElement(raw).jsonArray
                savedSigs = arr.map { sig ->
                    sig.jsonArray.map { stroke ->
                        stroke.jsonArray.map { pt ->
                            val a = pt.jsonArray
                            (a[0].jsonPrimitive.content.toFloat()) to (a[1].jsonPrimitive.content.toFloat())
                        }
                    }
                }
            }
        } catch (e: Exception) { /* no saved signatures yet */ }
    }

    fun persistSigs() {
        val arr = buildJsonArray {
            savedSigs.forEach { sig ->
                add(buildJsonArray {
                    sig.forEach { stroke ->
                        add(buildJsonArray {
                            stroke.forEach { pt -> add(buildJsonArray { add(kotlinx.serialization.json.JsonPrimitive(pt.first)); add(kotlinx.serialization.json.JsonPrimitive(pt.second)) }) }
                        })
                    }
                })
            }
        }
        storeSet("signatures", arr.toString())
    }

    fun addObject(obj: EdObj) {
        val p = pages.getOrNull(current) ?: return
        snapshot()
        replacePage(current, p.copy(objects = p.objects + obj))
        selectedId = obj.id
        tool = EdTool.Select
    }

    fun rotateCurrentPage(delta: Int) {
        val p = pages.getOrNull(current) ?: return
        snapshot()
        replacePage(current, p.copy(extraRotation = ((p.extraRotation + delta) % 360 + 360) % 360))
        previews = previews - current
        // Run boxes are in displayed points — rotation invalidates them.
        textRuns = textRuns - current; textPageNote = textPageNote - current
        renderCurrent(); renderThumb(current)
    }

    fun download() {
        val b64 = pdfB64 ?: return
        busy = true; errorText = null; statusText = "Building your edited PDF…"
        scope.launch {
            val args = buildJsonObject {
                put("pdf", b64)
                // Form values collected in the Fill Form tab: the shell
                // fills them into a scratch copy and flattens it before
                // rebuilding the pages, so they survive as real content.
                val formValues = buildJsonObject {
                    formFields.forEach { f ->
                        when (f.type) {
                            "text", "checkbox" -> put(f.name, f.value)
                            "radio", "dropdown" -> if (f.value.isNotBlank()) put(f.name, f.value)
                        }
                    }
                }
                if (formValues.isNotEmpty()) put("formValues", formValues)
                if (wmText.isNotBlank()) put("watermark", buildJsonObject {
                    put("text", wmText); put("opacity", wmOpacity.toDouble()); put("color", edHex(wmColor))
                })
                put("pages", buildJsonArray {
                    pages.forEach { p ->
                        add(buildJsonObject {
                            put("src", p.srcIndex); put("rot", p.extraRotation)
                            p.crop?.let { c -> put("crop", buildJsonObject {
                                put("x", c[0].toDouble()); put("y", c[1].toDouble()); put("w", c[2].toDouble()); put("h", c[3].toDouble())
                            }) }
                            put("objects", buildJsonArray {
                                p.objects.forEach { o ->
                                    add(buildJsonObject {
                                        put("t", o.type); put("x", o.x.toDouble()); put("y", o.y.toDouble())
                                        put("w", o.w.toDouble()); put("h", o.h.toDouble())
                                        put("color", edHex(o.color)); put("opacity", o.opacity.toDouble())
                                        put("border", o.strokeWidth.toDouble()); put("fill", o.fill)
                                        put("rot", o.rotation.toDouble()); put("font", o.fontFamily); put("align", o.align)
                                        if (o.type == "text") { put("text", o.text); put("size", o.fontSize.toDouble()); put("bold", o.bold) }
                                        if (o.type == "image" && o.dataUrl != null) put("dataUrl", o.dataUrl)
                                        if (o.type == "path") put("points", buildJsonArray {
                                            o.points.forEach { pt -> add(buildJsonArray {
                                                add(kotlinx.serialization.json.JsonPrimitive(pt.first)); add(kotlinx.serialization.json.JsonPrimitive(pt.second))
                                            }) }
                                        })
                                    })
                                }
                            })
                        })
                    }
                })
            }
            editorExportStart(args.toString())
            val res = awaitAsync("editor", 300_000)
            busy = false
            if (res == null) { errorText = "Export timed out. Try a smaller PDF."; return@launch }
            if (!res.asyncOk()) { errorText = res.asyncError(); return@launch }
            val outB64 = res.asyncStr("b64")
            val outName = fileName.substringBeforeLast(".").ifBlank { "document" } + "-edited.pdf"
            downloadFileBase64(outName, outB64, "application/pdf")
            recordHistory("PDF Editor", outName, "Edited PDF · ${pages.size} pages")
            statusText = "Downloaded $outName — open it to check your edits are in the file."
        }
    }

    // ── actions used by the toolbar / panels ──────────────────────────────
    fun addImageFlow() {
        launchPick(scope, IMAGE_SPEC, false, current = { emptyList() }) { incoming, err ->
            if (err != null) { errorText = err; return@launchPick }
            val f = incoming.firstOrNull() ?: return@launchPick
            scope.launch {
                var dataUrl = loadFileDataUrl(f) ?: run { errorText = "Could not read this image."; return@launch }
                var iw = 0; var ih = 0
                imgOp("info", buildJsonObject { put("dataUrl", dataUrl) }.toString())
                val info = awaitAsync("img", 60_000)
                if (info != null && info.asyncOk()) {
                    iw = info.asyncStr("w").toIntOrNull() ?: 0; ih = info.asyncStr("h").toIntOrNull() ?: 0
                }
                if (f.type.contains("webp") || f.name.lowercase().endsWith(".webp")) {
                    imgOp("convert", buildJsonObject { put("dataUrl", dataUrl); put("mime", "image/png"); put("quality", 1.0) }.toString())
                    val conv = awaitAsync("img", 60_000)
                    if (conv != null && conv.asyncOk()) dataUrl = conv.asyncStr("dataUrl")
                }
                // Sensible starting size: natural ratio, at most ~35% of the
                // page wide / ~45% tall (edFitNewImage) — never page-filling.
                val (w, h) = edFitNewImage(iw, ih, pageDims.first, pageDims.second)
                addObject(EdObj(nextId++, "image",
                    x = (pageDims.first - w) / 2f, y = (pageDims.second - h) / 2f,
                    w = w, h = h, dataUrl = dataUrl))
            }
        }
    }

    // New text objects start EMPTY with a "Type here" hint (placeholder,
    // never content): the old "Type here" default was real text, so an
    // untouched object burned those words into the downloaded PDF, and
    // editing it left fragments behind when select-all did not take.
    fun addTextAt(x: Float, y: Float, initial: String = "") {
        val (tw, th) = edTextBox(initial.ifBlank { "Type here" }, 18f)
        addObject(EdObj(nextId++, "text", x = x, y = y, w = tw, h = th, text = initial, fontSize = 18f))
    }

    fun placeSignature(sig: List<List<Pair<Float, Float>>>) {
        val flat = ArrayList<Pair<Float, Float>>()
        sig.forEachIndexed { i, stroke ->
            if (i > 0) flat.add(-1f to -1f)
            flat.addAll(stroke)
        }
        if (flat.isEmpty()) return
        addObject(EdObj(nextId++, "path",
            x = pageDims.first * 0.55f, y = pageDims.second * 0.62f, w = 210f, h = 74f,
            color = 0xFF1E3A8A, points = flat, strokeWidth = 2.4f))
        statusText = "Signature placed — drag it onto the signature line, resize with the corners."
    }

    val propsPanel: @Composable () -> Unit = {
        val propsListState = rememberLazyListState()
        Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = propsListState,
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val sel = selected
            if (sel == null) {
                item {
                    Text("Select an object on the page to edit it here — or use the tools above to add text, images, shapes and signatures.",
                        fontSize = 12.5.sp, color = MutedText)
                }
            } else {
                if (sel.type == "text") {
                    item {
                        OutlinedTextField(
                            value = sel.text,
                            onValueChange = { v ->
                                val (tw, th) = edTextBox(v, sel.fontSize)
                                mutateSelected { it.copy(text = v, w = tw, h = th) }
                            },
                            label = { Text("Text") },
                            placeholder = { Text("Type here") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Font size: ${sel.fontSize.toInt()} pt", fontSize = 12.sp, color = MutedText)
                        Slider(value = sel.fontSize, onValueChange = { v ->
                            val (tw, th) = edTextBox(sel.text, v)
                            mutateSelected { it.copy(fontSize = v, w = tw, h = th) }
                        }, valueRange = 8f..72f)
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = sel.bold, onClick = { mutateSelected { it.copy(bold = !it.bold) } },
                                label = { Text("Bold", fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White))
                        }
                    }
                    item {
                        Text("Font", fontSize = 12.sp, color = MutedText)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                            listOf("sans" to "Sans", "serif" to "Serif", "mono" to "Mono", "script" to "Script").forEach { (v, label) ->
                                FilterChip(selected = sel.fontFamily == v, onClick = { mutateSelected { it.copy(fontFamily = v) } },
                                    label = { Text(label, fontSize = 11.5.sp) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White))
                            }
                        }
                    }
                    item {
                        Text("Alignment", fontSize = 12.sp, color = MutedText)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                            listOf("left" to "Left", "center" to "Centre", "right" to "Right").forEach { (v, label) ->
                                FilterChip(selected = sel.align == v, onClick = { mutateSelected { it.copy(align = v) } },
                                    label = { Text(label, fontSize = 11.5.sp) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White))
                            }
                        }
                    }
                    item {
                        Text("Opacity: ${(sel.opacity * 100).toInt()}%", fontSize = 12.sp, color = MutedText)
                        Slider(value = sel.opacity, onValueChange = { v -> mutateSelected { it.copy(opacity = v) } },
                            valueRange = 0.05f..1f)
                    }
                }
                if (sel.type == "image" || sel.type == "rect" || sel.type == "ellipse" ||
                    sel.type == "highlight" || sel.type == "redact" || sel.type == "path") {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EdNumField("X", sel.x) { v -> mutateSelected { it.copy(x = v) } }
                            EdNumField("Y", sel.y) { v -> mutateSelected { it.copy(y = v) } }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // For images the two fields stay locked to the
                            // photo's ratio: editing one updates the other.
                            EdNumField("Width", sel.w) { v -> mutateSelected {
                                if (it.type == "image") {
                                    val r = edWithWidthLocked(EdBox(it.x, it.y, it.w, it.h), v)
                                    it.copy(w = r.w, h = r.h)
                                } else it.copy(w = max(8f, v))
                            } }
                            EdNumField("Height", sel.h) { v -> mutateSelected {
                                if (it.type == "image") {
                                    val r = edWithHeightLocked(EdBox(it.x, it.y, it.w, it.h), v)
                                    it.copy(w = r.w, h = r.h)
                                } else it.copy(h = max(8f, v))
                            } }
                        }
                    }
                    item {
                        Text("Opacity: ${(sel.opacity * 100).toInt()}%", fontSize = 12.sp, color = MutedText)
                        Slider(value = sel.opacity, onValueChange = { v -> mutateSelected { it.copy(opacity = v) } },
                            valueRange = 0.05f..1f)
                    }
                    if (sel.type == "image") {
                        item {
                            OutlinedButton(onClick = {
                                launchPick(scope, IMAGE_SPEC, false, current = { emptyList() }) { incoming, err ->
                                    if (err != null) { errorText = err; return@launchPick }
                                    val f = incoming.firstOrNull() ?: return@launchPick
                                    scope.launch {
                                        var dataUrl = loadFileDataUrl(f) ?: return@launch
                                        if (f.type.contains("webp") || f.name.lowercase().endsWith(".webp")) {
                                            imgOp("convert", buildJsonObject { put("dataUrl", dataUrl); put("mime", "image/png"); put("quality", 1.0) }.toString())
                                            val conv = awaitAsync("img", 60_000)
                                            if (conv != null && conv.asyncOk()) dataUrl = conv.asyncStr("dataUrl")
                                        }
                                        // Refit the box to the NEW photo's ratio
                                        // (width kept) so a differently-shaped
                                        // replacement is never stretched.
                                        var iw = 0; var ih = 0
                                        imgOp("info", buildJsonObject { put("dataUrl", dataUrl) }.toString())
                                        val info = awaitAsync("img", 60_000)
                                        if (info != null && info.asyncOk()) {
                                            iw = info.asyncStr("w").toIntOrNull() ?: 0
                                            ih = info.asyncStr("h").toIntOrNull() ?: 0
                                        }
                                        snapshot()
                                        mutateSelected {
                                            if (iw > 0 && ih > 0 && it.w > 0f)
                                                it.copy(dataUrl = dataUrl, h = it.w * ih / iw)
                                            else it.copy(dataUrl = dataUrl)
                                        }
                                    }
                                }
                            }, modifier = Modifier.fillMaxWidth()) { Text("Replace Image", fontSize = 13.sp) }
                        }
                    }
                    if (sel.type == "rect" || sel.type == "ellipse") {
                        item {
                            FilterChip(selected = sel.fill, onClick = { mutateSelected { it.copy(fill = !it.fill) } },
                                label = { Text("Filled shape", fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White))
                        }
                    }
                    if (sel.type == "path") {
                        item {
                            Text("Pen width: ${sel.strokeWidth.toInt()} pt", fontSize = 12.sp, color = MutedText)
                            Slider(value = sel.strokeWidth, onValueChange = { v -> mutateSelected { it.copy(strokeWidth = v) } },
                                valueRange = 1f..8f)
                        }
                    }
                }
                if (sel.type != "redact") {
                    item {
                        Text("Colour", fontSize = 12.sp, color = MutedText)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                            ED_COLORS.forEach { c ->
                                Box(Modifier.size(24.dp).clip(RoundedCornerShape(7.dp))
                                    .background(Color(c))
                                    .border(if (sel.color == c) 2.dp else 0.5.dp,
                                        if (sel.color == c) PurplePrimary else Color(0xFFCBD5E1), RoundedCornerShape(7.dp))
                                    .clickable { mutateSelected { it.copy(color = c) } })
                            }
                        }
                    }
                }
                item {
                    Text("Rotation: ${sel.rotation.toInt()}°", fontSize = 12.sp, color = MutedText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)) {
                        OutlinedButton(onClick = { mutateSelected { it.copy(rotation = (it.rotation - 15f + 360f) % 360f) } }) {
                            Text("−15°", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { mutateSelected { it.copy(rotation = (it.rotation + 15f) % 360f) } }) {
                            Text("+15°", fontSize = 12.sp)
                        }
                        if (sel.rotation != 0f) {
                            TextButton(onClick = { mutateSelected { it.copy(rotation = 0f) } }) { Text("Reset", fontSize = 12.sp) }
                        }
                    }
                }
                item {
                    OutlinedButton(onClick = { duplicateSelected() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Duplicate Object", fontSize = 13.sp)
                    }
                }
                item {
                    Button(onClick = { deleteSelected() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("Delete Object", fontSize = 13.sp)
                    }
                }
            }
            item {
                Spacer(Modifier.height(4.dp))
                Text("This Page", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = NavyText)
                Text("Size: ${pageDims.first.toInt()} × ${pageDims.second.toInt()} pt" +
                    (if (page != null && page.extraRotation != 0) " · rotated ${page.extraRotation}°" else ""),
                    fontSize = 12.sp, color = MutedText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    OutlinedButton(onClick = { rotateCurrentPage(-90) }) { Text("Rotate Left", fontSize = 12.sp) }
                    OutlinedButton(onClick = { rotateCurrentPage(90) }) { Text("Rotate Right", fontSize = 12.sp) }
                }
                if (page?.crop != null) {
                    Spacer(Modifier.height(6.dp))
                    Text("Crop is set on this page (applied on download).", fontSize = 12.sp, color = MutedText)
                    TextButton(onClick = { snapshot(); page?.let { replacePage(current, it.copy(crop = null)) } }) {
                        Text("Clear Crop", fontSize = 12.5.sp)
                    }
                    TextButton(onClick = {
                        val c = page?.crop
                        if (c != null) {
                            snapshot()
                            var applied = 0
                            pages = pages.mapIndexed { i, p ->
                                val d = dims[i]
                                if (d != null && d.first == pageDims.first && d.second == pageDims.second) {
                                    applied++; p.copy(crop = c)
                                } else p
                            }
                            statusText = "Crop applied to $applied page(s) of the same size."
                        }
                    }) { Text("Apply Crop to All Pages (same size)", fontSize = 12.5.sp) }
                    TextButton(onClick = {
                        snapshot()
                        pages = pages.map { it.copy(crop = null) }
                        statusText = "Crop cleared on all pages."
                    }) { Text("Clear Crop on All Pages", fontSize = 12.5.sp) }
                }
                TextButton(onClick = {
                    if (pages.size > 1) {
                        snapshot()
                        pages = pages.filterIndexed { i, _ -> i != current }
                        if (current >= pages.size) current = pages.size - 1
                        selectedId = null
                        previews = emptyMap(); thumbs = emptyMap(); dims = emptyMap()
                        renderCurrent()
                        pages.indices.forEach { renderThumb(it) }
                    }
                }) { Text("Delete This Page", fontSize = 12.5.sp, color = Color(0xFFDC2626)) }
            }
            item {
                Spacer(Modifier.height(4.dp))
                Text("Watermark", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = NavyText)
                OutlinedTextField(value = wmText, onValueChange = { wmText = it },
                    label = { Text("Watermark text (all pages)") }, singleLine = true,
                    shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth())
                if (wmText.isNotBlank()) {
                    Text("Opacity: ${(wmOpacity * 100).toInt()}%", fontSize = 12.sp, color = MutedText)
                    Slider(value = wmOpacity, onValueChange = { wmOpacity = it }, valueRange = 0.05f..0.5f)
                    Text("Colour", fontSize = 12.sp, color = MutedText)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                        ED_COLORS.forEach { c ->
                            Box(Modifier.size(24.dp).clip(RoundedCornerShape(7.dp))
                                .background(Color(c))
                                .border(if (wmColor == c) 2.dp else 0.5.dp,
                                    if (wmColor == c) PurplePrimary else Color(0xFFCBD5E1), RoundedCornerShape(7.dp))
                                .clickable { wmColor = c })
                        }
                    }
                }
            }
            item {
                Text("Note: to change text that's already inside the PDF, use Edit Text in the tool rail — tap the words and type the replacement; the old text is removed from the file itself. Text on scanned/image pages has no text layer and can't be edited that way. Redaction covers content with an opaque box.",
                    fontSize = 11.5.sp, color = MutedText)
            }
        }
        SlimVScrollbarList(propsListState, Modifier.align(Alignment.CenterEnd))
        }
    }

    // The page canvas: preview image + overlay objects + one unified pointer
    // handler (hit-testing done manually, so child gestures never conflict).
    // All state reads inside the handler go through the state delegates, so
    // they stay live for the whole drag.
    val pageCanvas: @Composable () -> Unit = {
        val d = dims[current] ?: (595.28f to 841.89f)
        val pg = pages.getOrNull(current)
        val previewBmp = remember(previews[current]) { previews[current]?.let { decodeBitmapFromDataUrl(it) } }
        Box(
            Modifier.size((d.first * zoom).dp, (d.second * zoom).dp)
                .background(Color.White)
                .border(1.dp, Color(0xFFCBD5E1))
                .pointerInput(tool, current) {
                    awaitPointerEventScope {
                        while (true) {
                            var down = awaitPointerEvent()
                            while (down.type != PointerEventType.Press) down = awaitPointerEvent()
                            val change = down.changes.firstOrNull() ?: continue
                            focusRequester.requestFocus()
                            val liveDims = dims[current] ?: (595.28f to 841.89f)
                            val pw = size.width.toFloat(); val ph = size.height.toFloat()
                            fun toPt(o: Offset) = ((o.x / pw) * liveDims.first) to ((o.y / ph) * liveDims.second)
                            val (sx, sy) = toPt(change.position)
                            val livePage = pages.getOrNull(current)
                            var mode = "none"
                            var dragId: Int? = null
                            var handle = -1
                            var grabDx = 0f; var grabDy = 0f
                            var didSnapshot = false
                            // Resize session anchor: the object exactly as it
                            // was at pointer-down. Every move recomputes the
                            // box from THIS plus the pointer's total
                            // displacement — per-event deltas accumulated
                            // onto live state could be corrupted by dropped
                            // or coalesced browser move events, which left
                            // edge-handle drags uncommitted (the object
                            // snapped back on release).
                            var dragStartObj: EdObj? = null
                            // Rotate-drag session anchors (handle index 8).
                            var startAngle = 0f
                            var startRotation = 0f
                            val liveSel = livePage?.objects?.firstOrNull { it.id == selectedId }
                            if (tool == EdTool.Select && liveSel != null) {
                                // Nearest handle within a zoom-aware tolerance
                                // (the old scan used a fixed ±11 pt box and let
                                // the LAST match win). Handles rotate with the
                                // object; text objects expose only the rotate
                                // handle (they have no resize handles).
                                val tol = (14f / zoom).coerceIn(11f, 40f)
                                val allHandles = edHandlesRotated(liveSel.x, liveSel.y, liveSel.w, liveSel.h,
                                    liveSel.rotation, 30f / zoom)
                                handle = if (liveSel.type == "text") {
                                    val rp = allHandles[8]
                                    if (max(abs(sx - rp.first), abs(sy - rp.second)) <= tol) 8 else -1
                                } else edPickHandle(allHandles, sx, sy, tol)
                                if (handle == 8) {
                                    startAngle = edAngleDeg(liveSel.x + liveSel.w / 2f, liveSel.y + liveSel.h / 2f, sx, sy)
                                    startRotation = liveSel.rotation
                                }
                            }
                            // Eraser: removes drawn strokes and highlights it
                            // touches — one undo snapshot per gesture.
                            var eraseSnap = false
                            fun eraseNow(px: Float, py: Float) {
                                val p = pages.getOrNull(current) ?: return
                                val hit = p.objects.lastOrNull {
                                    (it.type == "path" || it.type == "highlight") &&
                                        edHitTest(it.x, it.y, it.w, it.h, it.rotation, px, py)
                                } ?: return
                                if (!eraseSnap) { snapshot(); eraseSnap = true }
                                replacePage(current, p.copy(objects = p.objects.filter { o -> o.id != hit.id }))
                                if (selectedId == hit.id) selectedId = null
                            }
                            if (handle >= 0 && liveSel != null) {
                                mode = if (handle == 8) "rotate" else "resize"; dragId = liveSel.id; dragStartObj = liveSel
                            }
                            else when (tool) {
                                EdTool.Select -> {
                                    val hit = livePage?.objects?.lastOrNull {
                                        edHitTest(it.x, it.y, it.w, it.h, it.rotation, sx, sy)
                                    }
                                    if (hit != null) {
                                        selectedId = hit.id; mode = "move"; dragId = hit.id
                                        grabDx = sx - hit.x; grabDy = sy - hit.y
                                    } else selectedId = null
                                }
                                EdTool.Text -> mode = "text"
                                EdTool.EditText -> mode = "edittext"
                                EdTool.Draw -> { mode = "draw"; draftPoints = listOf(sx to sy) }
                                EdTool.Eraser -> { mode = "erase"; eraseNow(sx, sy) }
                                EdTool.Highlight, EdTool.Underline, EdTool.Strike, EdTool.Squiggle,
                                EdTool.Rect, EdTool.Ellipse, EdTool.Line, EdTool.Check, EdTool.Cross,
                                EdTool.Arrow, EdTool.Redact, EdTool.Crop -> {
                                    mode = "rect"; draftRect = listOf(sx, sy, 0f, 0f)
                                }
                            }
                            // A started gesture belongs to the canvas: consume
                            // the press (and the moves below) so the two scroll
                            // containers wrapping the canvas don't also claim
                            // the drag and scroll the page away mid-resize.
                            if (mode != "none") change.consume()
                            var released = false
                            while (!released) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull() ?: continue
                                val (cx, cy) = toPt(ch.position)
                                when (ev.type) {
                                    PointerEventType.Move -> {
                                        if (mode != "none") ch.consume()
                                        if (!didSnapshot && (mode == "move" || mode == "resize" || mode == "rotate") &&
                                            (abs(cx - sx) > 1f || abs(cy - sy) > 1f)) { snapshot(); didSnapshot = true }
                                        when (mode) {
                                            "rotate" -> {
                                                // Angle of the pointer around the
                                                // object's centre, relative to the
                                                // grab angle — snapped near 15° steps.
                                                val id = dragId; val startObj = dragStartObj; val p = pages.getOrNull(current)
                                                if (id != null && startObj != null && p != null) {
                                                    val ocx = startObj.x + startObj.w / 2f
                                                    val ocy = startObj.y + startObj.h / 2f
                                                    val rot = edSnapAngle(startRotation +
                                                        (edAngleDeg(ocx, ocy, cx, cy) - startAngle))
                                                    replacePage(current, p.copy(objects = p.objects.map {
                                                        if (it.id == id) it.copy(rotation = rot) else it
                                                    }))
                                                }
                                            }
                                            "erase" -> eraseNow(cx, cy)
                                            "move" -> {
                                                val id = dragId; val p = pages.getOrNull(current)
                                                if (id != null && p != null) replacePage(current, p.copy(objects = p.objects.map {
                                                    if (it.id == id) it.copy(
                                                        x = (cx - grabDx).coerceIn(-it.w / 2, liveDims.first - 16f),
                                                        y = (cy - grabDy).coerceIn(0f, liveDims.second - 12f)
                                                    ) else it
                                                }))
                                            }
                                            "resize" -> {
                                                // Session math: start object + TOTAL
                                                // displacement from the press point.
                                                // The rendered box IS the committed
                                                // box at every instant, so release
                                                // (or cancellation) simply keeps it.
                                                val id = dragId; val startObj = dragStartObj; val p = pages.getOrNull(current)
                                                if (id != null && startObj != null && p != null) replacePage(current, p.copy(objects = p.objects.map {
                                                    if (it.id == id) edResize(startObj, handle, cx - sx, cy - sy) else it
                                                }))
                                            }
                                            "draw" -> {
                                                val last = draftPoints.lastOrNull()
                                                if (last == null || abs(cx - last.first) > 2f || abs(cy - last.second) > 2f)
                                                    draftPoints = draftPoints + (cx to cy)
                                            }
                                            "rect" -> draftRect = listOf(min(sx, cx), min(sy, cy), abs(cx - sx), abs(cy - sy))
                                        }
                                    }
                                    PointerEventType.Release -> {
                                        released = true
                                        when (mode) {
                                            "text" -> if (abs(cx - sx) < 5f && abs(cy - sy) < 5f) addTextAt(sx, sy)
                                            "edittext" -> if (abs(cx - sx) < 5f && abs(cy - sy) < 5f) {
                                                // Tap = the topmost run whose box
                                                // holds the point (small padding:
                                                // lines are thin targets on mobile).
                                                val hit = (textRuns[current] ?: emptyList()).lastOrNull { r ->
                                                    sx >= r.x - 3f && sx <= r.x + r.w + 3f &&
                                                        sy >= r.y - 3f && sy <= r.y + r.h + 3f
                                                }
                                                if (hit != null) {
                                                    if (hit.editable) {
                                                        editRun = hit; editRunPage = current; editText = hit.text
                                                    } else {
                                                        statusText = "That text is rotated or uses a font that can't be replaced safely, so it can't be edited here."
                                                    }
                                                }
                                            }
                                            "draw" -> {
                                                val pts = draftPoints; draftPoints = emptyList()
                                                if (pts.size > 1) {
                                                    val minX = pts.minOf { it.first }; val minY = pts.minOf { it.second }
                                                    val maxX = pts.maxOf { it.first }; val maxY = pts.maxOf { it.second }
                                                    val w = max(4f, maxX - minX); val h = max(4f, maxY - minY)
                                                    addObject(EdObj(nextId++, "path", minX, minY, w, h,
                                                        color = 0xFF2563EB, strokeWidth = 2.2f,
                                                        points = pts.map { ((it.first - minX) / w) to ((it.second - minY) / h) }))
                                                }
                                            }
                                            "rect" -> {
                                                val dr = draftRect; draftRect = null
                                                // Text-markup strokes are thin by
                                                // nature: they need drag WIDTH,
                                                // not height.
                                                val isMarkup = tool == EdTool.Underline || tool == EdTool.Strike ||
                                                    tool == EdTool.Squiggle
                                                if (dr != null && (if (isMarkup) dr[2] > 10f else (dr[2] > 6f && dr[3] > 6f))) {
                                                    when (tool) {
                                                        EdTool.Highlight -> addObject(EdObj(nextId++, "highlight", dr[0], dr[1], dr[2], dr[3], color = 0xFFFDE047, opacity = 0.35f))
                                                        EdTool.Underline -> {
                                                            val b = edMarkupBox("underline", sx, sy, cx, cy)
                                                            addObject(EdObj(nextId++, "path", b.x, b.y, b.w, b.h, color = 0xFF111827, strokeWidth = 1.8f, points = listOf(0f to 0.5f, 1f to 0.5f)))
                                                        }
                                                        EdTool.Strike -> {
                                                            val b = edMarkupBox("strike", sx, sy, cx, cy)
                                                            addObject(EdObj(nextId++, "path", b.x, b.y, b.w, b.h, color = 0xFF111827, strokeWidth = 1.8f, points = listOf(0f to 0.5f, 1f to 0.5f)))
                                                        }
                                                        EdTool.Squiggle -> {
                                                            val b = edMarkupBox("squiggle", sx, sy, cx, cy)
                                                            addObject(EdObj(nextId++, "path", b.x, b.y, b.w, b.h, color = 0xFF111827, strokeWidth = 1.6f, points = edSquigglePoints()))
                                                        }
                                                        EdTool.Redact -> addObject(EdObj(nextId++, "redact", dr[0], dr[1], dr[2], dr[3]))
                                                        EdTool.Rect -> addObject(EdObj(nextId++, "rect", dr[0], dr[1], dr[2], dr[3], color = 0xFF7C3AED, strokeWidth = 1.5f))
                                                        EdTool.Ellipse -> addObject(EdObj(nextId++, "ellipse", dr[0], dr[1], dr[2], dr[3], color = 0xFF7C3AED, strokeWidth = 1.5f))
                                                        EdTool.Line -> addObject(EdObj(nextId++, "path", dr[0], dr[1], dr[2], dr[3], color = 0xFF111827, strokeWidth = 1.5f, points = listOf(0f to 0f, 1f to 1f)))
                                                        EdTool.Check -> addObject(EdObj(nextId++, "path", dr[0], dr[1], dr[2], dr[3], color = 0xFF059669, strokeWidth = 3.2f, points = edCheckPoints()))
                                                        EdTool.Cross -> addObject(EdObj(nextId++, "path", dr[0], dr[1], dr[2], dr[3], color = 0xFFDC2626, strokeWidth = 3.2f, points = edCrossPoints()))
                                                        EdTool.Arrow -> addObject(EdObj(nextId++, "path", dr[0], dr[1], dr[2], dr[3], color = 0xFF111827, strokeWidth = 2.6f, points = edArrowPoints()))
                                                        EdTool.Crop -> {
                                                            val p = pages.getOrNull(current)
                                                            if (p != null) {
                                                                snapshot()
                                                                replacePage(current, p.copy(crop = dr))
                                                                statusText = "Crop set on this page — it applies when you download."
                                                            }
                                                        }
                                                        else -> {}
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    else -> {}
                                }
                            }
                        }
                    }
                }
        ) {
            if (pg != null && pg.srcIndex < 0) {
                Text("Blank page", color = MutedText, fontSize = 13.sp, modifier = Modifier.align(Alignment.Center))
            } else if (previewBmp != null) {
                Image(previewBmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            } else if (pageErrors[current] != null) {
                Column(
                    Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(pageErrors[current]!!, color = Color(0xFFB91C1C), fontSize = 13.sp,
                        textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { renderCurrent(); renderThumb(current) }) { Text("Retry") }
                }
            } else {
                CircularProgressIndicator(color = PurplePrimary, modifier = Modifier.align(Alignment.Center).size(22.dp))
            }
            // crop mask
            val crop = pg?.crop
            if (crop != null) {
                val mask = Color(0x59000000)
                Box(Modifier.offset(0.dp, 0.dp).size((crop[0] * zoom).dp, (d.second * zoom).dp).background(mask))
                Box(Modifier.offset(((crop[0] + crop[2]) * zoom).dp, 0.dp)
                    .size((((d.first - crop[0] - crop[2]).coerceAtLeast(0f)) * zoom).dp, (d.second * zoom).dp).background(mask))
                Box(Modifier.offset((crop[0] * zoom).dp, 0.dp).size((crop[2] * zoom).dp, (crop[1] * zoom).dp).background(mask))
                Box(Modifier.offset((crop[0] * zoom).dp, ((crop[1] + crop[3]) * zoom).dp)
                    .size((crop[2] * zoom).dp, (((d.second - crop[1] - crop[3]).coerceAtLeast(0f)) * zoom).dp).background(mask))
                Box(Modifier.offset((crop[0] * zoom).dp, (crop[1] * zoom).dp)
                    .size((crop[2] * zoom).dp, (crop[3] * zoom).dp)
                    .border(1.5.dp, PurplePrimary))
            }
            // watermark preview
            if (wmText.isNotBlank()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(wmText, fontSize = (54 * zoom).sp, fontWeight = FontWeight.Bold,
                        color = Color(wmColor).copy(alpha = wmOpacity),
                        modifier = Modifier.graphicsLayer(rotationZ = -30f))
                }
            }
            // objects
            pg?.objects?.forEach { o -> EdObjView(o, zoom, o.id == selectedId) }
            // Edit Text mode: outline every run of existing text found
            // on this page (purple = tappable, grey = shown for honesty
            // but not safely replaceable).
            if (tool == EdTool.EditText) {
                (textRuns[current] ?: emptyList()).forEach { r ->
                    Box(Modifier.offset((r.x * zoom).dp, (r.y * zoom).dp)
                        .size((max(r.w, 8f) * zoom).dp, (max(r.h, 8f) * zoom).dp)
                        .border(1.dp, if (r.editable) PurplePrimary.copy(alpha = 0.6f)
                            else Color(0xFF94A3B8).copy(alpha = 0.65f)))
                }
                if (textRunsBusy) {
                    CircularProgressIndicator(color = PurplePrimary,
                        modifier = Modifier.align(Alignment.Center).size(22.dp))
                }
            }
            // draft shape
            val dr = draftRect
            if (dr != null && dr[2] > 0f) {
                Box(Modifier.offset((dr[0] * zoom).dp, (dr[1] * zoom).dp)
                    .size((dr[2] * zoom).dp, (dr[3] * zoom).dp)
                    .background(PurplePrimary.copy(alpha = 0.15f))
                    .border(1.5.dp, PurplePrimary))
            }
            // draft freehand
            if (draftPoints.size > 1) {
                Canvas(Modifier.fillMaxSize()) {
                    val col = Color(0xFF2563EB)
                    for (i in 0 until draftPoints.size - 1) {
                        drawLine(col,
                            Offset(draftPoints[i].first / d.first * size.width, draftPoints[i].second / d.second * size.height),
                            Offset(draftPoints[i + 1].first / d.first * size.width, draftPoints[i + 1].second / d.second * size.height),
                            strokeWidth = (2.2f * zoom).dp.toPx())
                    }
                }
            }
        }
    }

    fun afterStructureChange(newCurrent: Int) {
        current = newCurrent.coerceIn(0, max(0, pages.size - 1))
        selectedId = null
        previews = emptyMap(); thumbs = emptyMap(); dims = emptyMap(); pageErrors = emptyMap()
        // Runs are keyed by output-page position — a reorder moves them.
        textRuns = emptyMap(); textPageNote = emptyMap()
        renderCurrent()
        pages.indices.forEach { renderThumb(it) }
    }

    /**
     * Edit Text: reads the current page's existing text runs from the
     * shell (pageTextRuns). Runs are cached per output page; anything
     * that changes the source bytes or the page order clears the cache.
     * Pages with no safely-editable text get an honest note (scanned /
     * image page, grouped text, rotated or undecodable fonts) — never
     * a fake "tap to edit" promise.
     */
    fun fetchTextRuns(idx: Int) {
        val p = pages.getOrNull(idx) ?: return
        val b64 = pdfB64 ?: return
        if (p.srcIndex < 0) {
            textPageNote = textPageNote + (idx to "This is a blank page you added — there is no text inside it to edit.")
            return
        }
        if (textRuns.containsKey(idx) || textRunsBusy) return
        textRunsBusy = true
        scope.launch {
            val libErr = ensureEditorLibs()
            if (libErr != null) { textRunsBusy = false; errorText = libErr; return@launch }
            val res = pdfCall("pageTextRuns", buildJsonObject {
                put("pdf", b64); put("page", p.srcIndex + 1); put("rotation", p.extraRotation)
            }.toString(), 120_000)
            textRunsBusy = false
            if (res == null || !res.asyncOk()) {
                errorText = res?.asyncError() ?: "Could not read this page's text."
                return@launch
            }
            val runs = parseEdTextRuns(res)
            textRuns = textRuns + (idx to runs)
            val anyText = res.asyncStr("anyText") == "true"
            val hasForm = res.asyncStr("hasForm") == "true"
            val jsText = res.asyncStr("jsText").toIntOrNull()
            val note = when {
                runs.isEmpty() && !anyText && (jsText == null || jsText == 0) ->
                    "No editable text was found on this page — it looks like a scanned or image-only page. Text inside a picture can't be changed here; use Add Text to write over it."
                runs.isEmpty() && hasForm ->
                    "This page's text sits inside a grouped form/shape object, so it can't be edited here yet. Use Add Text to write over it."
                runs.isEmpty() ->
                    "No editable text was found on this page. Use Add Text to write over it."
                runs.none { it.editable } ->
                    "The text on this page is rotated or uses a font that can't be replaced safely, so it can't be edited here. Use Add Text to write over it."
                else -> null
            }
            if (note != null) textPageNote = textPageNote + (idx to note)
            else textPageNote = textPageNote - idx
        }
    }

    // Entering the Edit Text tool (or switching page / document while
    // it is active) reads that page's runs.
    LaunchedEffect(tool, current, pdfB64) {
        if (tool == EdTool.EditText) fetchTextRuns(current)
    }

    /**
     * Edit Text: sends the replacement to the shell (applyTextEdit),
     * which rewrites the page's content stream — the old text is
     * removed from the file itself — and returns the new document.
     * The new bytes become the editor's source (undoable via the
     * paired b64 snapshot), the page re-renders from them, and the
     * runs are re-read so the replacement can itself be edited again.
     */
    fun applyTextEditFlow(newText: String) {
        val run = editRun ?: return
        val outIdx = editRunPage
        val p = pages.getOrNull(outIdx) ?: return
        val b64 = pdfB64 ?: return
        editRun = null
        busy = true; errorText = null; statusText = "Replacing the text…"
        scope.launch {
            val libErr = ensureEditorLibs()
            if (libErr != null) { busy = false; errorText = libErr; return@launch }
            val res = pdfCall("applyTextEdit", buildJsonObject {
                put("pdf", b64); put("page", p.srcIndex + 1); put("run", run.id)
                put("expect", run.text); put("text", newText)
            }.toString(), 300_000)
            busy = false
            if (res == null || !res.asyncOk()) {
                errorText = res?.asyncError() ?: "Could not replace that text."
                return@launch
            }
            val newB64 = res.asyncStr("b64")
            if (newB64.isBlank()) { errorText = "Could not replace that text."; return@launch }
            snapshot()
            pdfB64 = newB64
            pdfSaveSession(newB64, fileName)
            textRuns = emptyMap(); textPageNote = emptyMap()
            previews = previews - outIdx; thumbs = thumbs - outIdx
            statusText = if (newText.isBlank()) "Text removed from the PDF. Tap Download to save the finished file."
                else "Text replaced in the PDF. Tap Download to save the finished file."
            renderCurrent(); renderThumb(outIdx)
        }
    }

    /**
     * Organize → "Add Pages from PDF": appends every page of another
     * PDF to the open document (the shell's appendTo op returns the
     * combined file, which becomes the editor's new source) and adds
     * the new pages at the end of the page list.
     */
    fun addPagesFlow() {
        val srcB64 = pdfB64 ?: return
        if (pages.size >= 50) { errorText = "This document already fills the editor's 50-page limit."; return }
        launchPick(scope, PDF_SPEC, false, current = { emptyList() }) { incoming, err ->
            if (err != null) { errorText = err; return@launchPick }
            val f = incoming.firstOrNull() ?: return@launchPick
            scope.launch {
                val other = loadFileBase64(f.id) ?: run { errorText = "Could not read ${f.name}."; return@launch }
                busy = true; errorText = null; statusText = "Adding pages from ${f.name}…"
                val libErr = ensureEditorLibs()
                if (libErr != null) { busy = false; errorText = libErr; return@launch }
                val res = pdfCall("appendTo", buildJsonObject {
                    put("pdf", srcB64); put("pdf2", other)
                }.toString(), 300_000)
                busy = false
                if (res == null || !res.asyncOk()) {
                    errorText = res?.asyncError() ?: "Could not add pages from that PDF."
                    return@launch
                }
                val combined = res.asyncStr("b64")
                val from = res.asyncStr("from").toIntOrNull() ?: 0
                val added = res.asyncStr("added").toIntOrNull() ?: 0
                if (combined.isBlank() || added <= 0) { errorText = "That PDF has no pages to add."; return@launch }
                snapshot()
                val oldSize = pages.size
                val take = min(added, max(0, 50 - oldSize))
                pdfB64 = combined
                if (take > 0) pages = pages + (0 until take).map { EdPageState(srcIndex = from + it) }
                pdfSaveSession(combined, fileName)
                statusText = when {
                    take < added -> "Added the first $take of $added pages from ${f.name} (50-page editor limit)."
                    else -> "Added $added page(s) from ${f.name} — they are at the end of the list; reorder them here if you need to."
                }
                // The combined document may carry different form fields.
                val fres = pdfCall("formFields", buildJsonObject { put("pdf", combined) }.toString(), 60_000)
                if (fres != null && fres.asyncOk()) formFields = parseEdFormFields(fres)
                afterStructureChange(if (take > 0) oldSize else current)
            }
        }
    }

    /**
     * Organize → "Extract to New PDF": downloads a new PDF holding the
     * chosen pages (numbers as shown in the page list) in list order.
     */
    fun extractFlow() {
        val srcB64 = pdfB64 ?: return
        val picked = edParseRange(extractRange, pages.size)
        if (picked.isEmpty()) { errorText = "Enter the pages to extract first, like 1-3, 5."; return }
        val srcPages = picked.mapNotNull { i ->
            pages.getOrNull(i)?.srcIndex?.takeIf { it >= 0 }?.plus(1)
        }
        if (srcPages.isEmpty()) { errorText = "Those are blank pages — there is nothing to extract."; return }
        busy = true; errorText = null
        scope.launch {
            val libErr = ensureEditorLibs()
            if (libErr != null) { busy = false; errorText = libErr; return@launch }
            val res = pdfCall("extract", buildJsonObject {
                put("pdf", srcB64)
                put("pages", buildJsonArray { srcPages.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } })
            }.toString(), 300_000)
            busy = false
            if (res == null || !res.asyncOk()) { errorText = res?.asyncError() ?: "Extract failed."; return@launch }
            val outName = fileName.substringBeforeLast(".").ifBlank { "document" } + "-extract.pdf"
            downloadFileBase64(outName, res.asyncStr("b64"), "application/pdf")
            recordHistory("PDF Editor", outName, "Extracted ${srcPages.size} page(s)")
            statusText = "Downloaded $outName with ${res.asyncStr("pages")} page(s)."
        }
    }

    // ── layout ────────────────────────────────────────────────────────────
    Column(
        Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 8.dp)
            .focusRequester(focusRequester).focusable()
            .onKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown || pages.isEmpty()) return@onKeyEvent false
                val sel = selected
                when {
                    ev.key == Key.D && ev.isCtrlPressed -> {
                        if (sel != null) { duplicateSelected(); true } else false
                    }
                    ev.key == Key.Delete || ev.key == Key.Backspace -> {
                        if (sel != null) { deleteSelected(); true } else false
                    }
                    ev.key == Key.Z && ev.isCtrlPressed -> { undo(); true }
                    ev.key == Key.Y && ev.isCtrlPressed -> { redo(); true }
                    sel != null && (ev.key == Key.DirectionLeft || ev.key == Key.DirectionRight ||
                        ev.key == Key.DirectionUp || ev.key == Key.DirectionDown) -> {
                        val step = if (ev.isShiftPressed) 10f else 1f
                        mutateSelected {
                            it.copy(
                                x = it.x + when (ev.key) { Key.DirectionLeft -> -step; Key.DirectionRight -> step; else -> 0f },
                                y = it.y + when (ev.key) { Key.DirectionUp -> -step; Key.DirectionDown -> step; else -> 0f }
                            )
                        }
                        true
                    }
                    else -> false
                }
            }
    ) {
        // Header: mobile (tang chaudi) par title + dono buttons ek hi Row
        // me rakhne se title column ~20dp ki patti ban jata tha aur har
        // akshar alag line par aa jata tha (Ayan ki photo, 2 Dec raat).
        // Chaudi < 640dp ho to buttons apni alag line par jate hain.
        val openNewPdf: () -> Unit = {
            files = emptyList(); pages = emptyList(); pdfB64 = null
            previews = emptyMap(); thumbs = emptyMap(); dims = emptyMap(); selectedId = null
            formFields = emptyList(); extractRange = ""
            savedSession = null
            idbClear(PDF_IDB_NAME)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val stackedHeader = maxWidth < 640.dp
            // Shell ki chaudi (< 760 dp = mobile shell) par ad bar bhi
            // focus mode me chhup jata hai; badi screen par sab jaisa
            // hai waisa (Ayan ka desktop order).
            val shellNarrow = maxWidth < 760.dp
            DisposableEffect(shellNarrow) {
                editorAdsOff(shellNarrow)
                onDispose { editorAdsOff(false) }
            }
            Column {
                // PDF khuli ho aur screen tang ho to title wali line
                // chhod do — page ko zyada unchai mile (mobile par
                // viewport bahut chhota pad jata tha, zoom 16%).
                if (!stackedHeader || pages.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (stackedHeader) {
                            // Mobile focus mode me shell ka nav chhupa
                            // hai — khaali haalat se bahar nikalne ka
                            // raasta yahi wapas wala nishan hai.
                            TextButton(onClick = {
                                state.toolsChip = "PDF Tools"; state.navigate(Screen.AllTools)
                            }) { Text("‹", fontSize = 20.sp, color = NavyText) }
                        }
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(PurplePrimary),
                            contentAlignment = Alignment.Center) {
                            QrIcon(IconKind.Edit, Color.White, size = 22.dp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("PDF Editor", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = NavyText)
                            Text("All Tools › PDF Tools › PDF Editor — edits are burned into the real PDF on download.",
                                fontSize = 12.5.sp, color = MutedText)
                        }
                        // Open / Download ab workspace ke TOP BAR me
                        // hain (redesign, 3 Dec 2026) — yahan dohra
                        // button nahi.
                    }
                }
                if (pages.isNotEmpty() && stackedHeader) {
                    // Mobile focus mode ki patli patti (Ayan, 3 Dec
                    // 2026): sirf wapas + file ka naam + Open + Download
                    // — baaki poori unchai page ki. File chip wali
                    // alag line tang screen par nahi aati (naam yahin
                    // hai), isliye page ko ek aur line milti hai.
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            state.toolsChip = "PDF Tools"; state.navigate(Screen.AllTools)
                        }) { Text("‹ Tools", fontSize = 12.5.sp) }
                        Text(fileName, fontSize = 12.5.sp, fontWeight = FontWeight.Medium,
                            color = NavyText, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f))
                        TextButton(onClick = openNewPdf) { Text("Open", fontSize = 12.5.sp) }
                        Button(onClick = { download() }, enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                            shape = RoundedCornerShape(10.dp)) {
                            if (busy) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(14.dp))
                            else Text("Download", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (errorText != null) {
            Text(errorText!!, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
        }
        if (statusText != null && pages.isNotEmpty()) {
            Text(statusText!!, color = MutedText, fontSize = 12.5.sp)
            Spacer(Modifier.height(6.dp))
        }

        if (pages.isEmpty()) {
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (busy) Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = PurplePrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(statusText ?: "Opening…", fontSize = 13.sp, color = MutedText)
                    }
                    FileZone(state, files, PDF_BIG_SPEC, "PDF only (max 100 MB) — forms, scans and documents",
                        bigUploadButton = true, bigUploadLabel = "Upload PDF", bigUploadPasteHint = false) { files = it.take(1) }
                    savedSession?.let { saved ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("You were editing “${saved.second}” on this device last time.",
                                fontSize = 12.5.sp, color = MutedText)
                            OutlinedButton(onClick = { resumeLastPdf() }, enabled = !busy,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(12.dp)) {
                                Text("Resume last PDF", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            }
                        }
                    }
                    Text("Open a PDF to add text, photos and signatures, highlight, redact, crop, rotate and organise pages — then download the finished file. Everything runs in your browser; your file never leaves this device.",
                        fontSize = 12.5.sp, color = MutedText)
                }
            }
        } else {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
              val wide = maxWidth >= 980.dp
              val narrowVp = maxWidth < 640.dp
              // Mobile par thumbnails rail khula rakhne se page ki chaudi
              // ~95dp hi bachti thi (zoom 16%) — tang screen par rail band
              // shuru ho; user bottom bar ke "Pages" se khol sakta hai.
              LaunchedEffect(wide) { if (!railInitDone) { railOpen = wide; railInitDone = true } }
              // DEFAULT ZOOM (Ayan ke orders, 3 Dec 2026 — 11:23 +
              // 11:25 IST, purana Fit-Width wala faisla RADD): har
              // screen par default FIT PAGE hai — poora panna ek
              // saath, chaaron kinare ke saath, Smallpdf ki tarah.
              // Mobile par isiliye focus mode hai (upar shell ki
              // bheed gayab) taaki panne ko itni unchai mile ki fit
              // kaam ka rahe. Fit hamesha USI page ke apne naap
              // (dims) se banta hai: portrait panna portrait dabbe
              // me poora, chauda (landscape) panna bhi portrait
              // screen ke andar poora fit — upar-neeche khaali jagah
              // chalegi, panna kabhi katega nahi aur editor khud
              // kabhi landscape nahi hoga. Fit Width sirf user ke
              // khud chunne par (neeche button hai). User ne khud
              // zoom chhua ho to default uske faisle ko nahi badalta.
              LaunchedEffect(narrowVp) {
                  if (!zoomTouched) zoomMode = "page"
              }
              // Full editor workspace (owner's order): opening a PDF opens
              // a real edit page — a full-width toolbar on top, page
              // thumbnails on the left, the page itself large and centred.
              // Properties is an on-demand panel (right side on wide
              // screens, floating overlay on narrow ones): it appears on
              // selection or via its toggle, never permanently — a
              // permanent panel crushed the page into a sliver.
              LaunchedEffect(selectedId, wide) {
                  // Selecting an object opens Properties on ANY layout
                  // (Smallpdf behaviour); on wide screens it used to sit
                  // there permanently, eating 300 dp of page width.
                  if (selectedId != null) propsOpen = true
              }
              // ── LAYOUT REDESIGN (Ayan, 3 Dec 2026) ──
              // Professional editor ki tarah: upar TOP BAR (page
              // nav + zoom pill + Undo/Redo + Open + Download),
              // badi screen par baayein TOOL RAIL (har tool icon +
              // naam ke saath), beech me bada page, aur tool chunne
              // par uske options DAayein SIDE PANEL me — page ke
              // upar bheed nahi. Chhoti screen par wahi tools
              // neeche ek saaf rail me, zoom top bar me, panel
              // overlay bankar khulta hai. Saare scroll wale hisso
              // par patli Kitnook-blue custom scrollbar — moti
              // browser wali nahi, gayab bhi nahi.
              val signContent: @Composable () -> Unit = {
    var curStroke by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var typedName by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(10.dp))
                .background(Color.White)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            var down = awaitPointerEvent()
    while (down.type != PointerEventType.Press) down = awaitPointerEvent()
                            val c0 = down.changes.firstOrNull() ?: continue
                            // Press + saari moves consume karo — warna
                            // panel ka scroll container mouse-drag ko
                            // beech me chheen leta tha aur signature
                            // pehle 1-2 point par hi ruk jati thi
                            // (page canvas wala handler yahi karta hai).
                            c0.consume()
                            curStroke = listOf((c0.position.x / size.width) to (c0.position.y / size.height))
                            var done = false
                            while (!done) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull() ?: continue
                                when (ev.type) {
                                    PointerEventType.Move -> { ch.consume(); curStroke = curStroke + ((ch.position.x / size.width) to (ch.position.y / size.height)) }
                                    PointerEventType.Release -> { ch.consume(); done = true; if (curStroke.size > 1) sigStrokes = sigStrokes + listOf(curStroke); curStroke = emptyList() }
                                    else -> {}
                                }
                            }
                        }
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val col = Color(0xFF1E3A8A)
                (sigStrokes + if (curStroke.isNotEmpty()) listOf(curStroke) else emptyList()).forEach { stroke ->
                    for (i in 0 until stroke.size - 1) {
                        drawLine(col,
                            Offset(stroke[i].first * size.width, stroke[i].second * size.height),
                            Offset(stroke[i + 1].first * size.width, stroke[i + 1].second * size.height),
                            strokeWidth = 2.4.dp.toPx())
                    }
                }
            }
            if (sigStrokes.isEmpty() && curStroke.isEmpty()) {
                Text("Draw your signature here", color = MutedText, fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.Center))
            }
        }
        // FlowRow: side panel (300dp) me saare button ek line me
        // nahi aate — aadha kata "Place on Page" dikhta tha; ab
        // button agli line par aa jate hain, scroll nahi karna padta.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()) {
            EdToolBtn("Clear", false, enabled = sigStrokes.isNotEmpty()) { sigStrokes = emptyList() }
            EdToolBtn("Save Signature", false, enabled = sigStrokes.isNotEmpty()) {
                savedSigs = savedSigs + listOf(sigStrokes); persistSigs()
                state.toast("Signature saved on this device")
            }
            EdToolBtn("Place on Page", false, enabled = sigStrokes.isNotEmpty()) { placeSignature(sigStrokes) }
            EdToolBtn("Add Text", false) { tab = EdTab.Edit; tool = EdTool.Text }
            EdToolBtn("Today's Date", false) {
                val parts = todayIst().split("-")
                val months = listOf("Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec")
                val label = if (parts.size == 3) "${parts[2].toIntOrNull() ?: parts[2]} ${months.getOrElse((parts[1].toIntOrNull() ?: 1) - 1) { "" }} ${parts[0]}" else todayIst()
                addTextAt(60f, 60f, label)
            }
        }
        if (savedSigs.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Saved:", fontSize = 12.sp, color = MutedText)
                savedSigs.forEachIndexed { si, sig ->
                    Box(Modifier.width(110.dp).height(44.dp).clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                        .clickable { placeSignature(sig) }) {
                        Canvas(Modifier.fillMaxSize().padding(4.dp)) {
                            val col = Color(0xFF1E3A8A)
                            sig.forEach { stroke ->
                                for (i in 0 until stroke.size - 1) {
                                    drawLine(col,
                                        Offset(stroke[i].first * size.width, stroke[i].second * size.height),
                                        Offset(stroke[i + 1].first * size.width, stroke[i + 1].second * size.height),
                                        strokeWidth = 1.6.dp.toPx())
                                }
                            }
                        }
                    }
                    TextButton(onClick = { savedSigs = savedSigs.filterIndexed { i, _ -> i != si }; persistSigs() }) {
                        Text("×", fontSize = 13.sp)
                    }
                }
            }
        }
        // Type-a-signature: the name becomes a
        // placeable signature in a script style —
        // no drawing needed.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(value = typedName, onValueChange = { typedName = it },
                label = { Text("Or type your name") }, singleLine = true,
                shape = RoundedCornerShape(10.dp), modifier = Modifier.width(230.dp))
            EdToolBtn("Place Typed Signature", false, enabled = typedName.isNotBlank()) {
                val name = typedName.trim()
                val (tw, th) = edTextBox(name, 30f)
                addObject(EdObj(nextId++, "text",
                    x = pageDims.first * 0.5f, y = pageDims.second * 0.62f, w = tw, h = th,
                    text = name, fontSize = 30f, color = 0xFF1E3A8A, fontFamily = "script"))
                statusText = "Signature placed — drag it onto the signature line, rotate it with the round handle if needed."
            }
        }
    }
              }
              val organizeContent: @Composable () -> Unit = {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        EdToolBtn("Add Blank Page", false) {
            snapshot()
            pages = pages.toMutableList().also { it.add(current + 1, EdPageState(srcIndex = -1)) }
            afterStructureChange(current + 1)
        }
        EdToolBtn("Duplicate Page", false) {
            val p = page
            if (p != null) {
                snapshot()
                pages = pages.toMutableList().also { it.add(current + 1, p.copy(objects = p.objects.map { o -> o.copy() })) }
                afterStructureChange(current + 1)
            }
        }
        EdToolBtn("Move Earlier", false, enabled = current > 0) {
            snapshot()
            pages = pages.toMutableList().also { val t = it[current - 1]; it[current - 1] = it[current]; it[current] = t }
            afterStructureChange(current - 1)
        }
        EdToolBtn("Move Later", false, enabled = current < pages.size - 1) {
            snapshot()
            pages = pages.toMutableList().also { val t = it[current + 1]; it[current + 1] = it[current]; it[current] = t }
            afterStructureChange(current + 1)
        }
        EdToolBtn("Delete Page", false, enabled = pages.size > 1) {
            snapshot()
            pages = pages.filterIndexed { i, _ -> i != current }
            afterStructureChange(min(current, pages.size - 1))
        }
        EdToolBtn("Add Pages from PDF", false) { addPagesFlow() }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 8.dp)) {
        OutlinedTextField(
            value = extractRange,
            onValueChange = { extractRange = it },
            label = { Text("Pages to extract, e.g. 1-3, 5") },
            singleLine = true, shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        )
        EdToolBtn("Extract to New PDF", false) { extractFlow() }
    }
    Text("Reorder with the ↑ ↓ buttons under each thumbnail, or select a page and use Move Earlier / Move Later. Page order applies on download.",
        fontSize = 12.sp, color = MutedText, modifier = Modifier.padding(top = 6.dp))
              }
              val formContent: @Composable () -> Unit = {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Fill this PDF's form fields below. The values are written into the file and flattened when you tap Download PDF, so they print and display everywhere.",
            fontSize = 12.sp, color = MutedText)
        formFields.forEach { f ->
            when (f.type) {
                "text" -> OutlinedTextField(
                    value = f.value,
                    onValueChange = { v ->
                        formFields = formFields.map { if (it.name == f.name) it.copy(value = v) else it }
                    },
                    label = { Text(f.name) }, singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                "checkbox" -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = f.value == "true",
                        onCheckedChange = { c ->
                            formFields = formFields.map {
                                if (it.name == f.name) it.copy(value = if (c) "true" else "false") else it
                            }
                        }
                    )
                    Text(f.name, fontSize = 13.sp, color = NavyText)
                }
                "radio", "dropdown" -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(f.name, fontSize = 12.5.sp, color = MutedText, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        f.options.forEach { opt ->
                            FilterChip(
                                selected = f.value == opt,
                                onClick = {
                                    formFields = formFields.map {
                                        if (it.name == f.name) it.copy(value = opt) else it
                                    }
                                },
                                label = { Text(opt, fontSize = 12.sp) },
                                shape = RoundedCornerShape(16.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PurplePrimary,
                                    selectedLabelColor = Color.White)
                            )
                        }
                    }
                }
                else -> Text("${f.name} — this field type can't be filled here.",
                    fontSize = 12.sp, color = MutedText)
            }
        }
    }
              }
              val wmContent: @Composable () -> Unit = {
                  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                      OutlinedTextField(value = wmText, onValueChange = { wmText = it },
                          label = { Text("Watermark (all pages)") }, singleLine = true,
                          shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth())
                      Text("Opacity ${(wmOpacity * 100).toInt()}%", fontSize = 11.5.sp, color = MutedText)
                      Slider(value = wmOpacity, onValueChange = { wmOpacity = it }, valueRange = 0.05f..0.5f)
                      Text("The watermark appears on every page of the downloaded PDF.",
                          fontSize = 11.5.sp, color = MutedText)
                  }
              }
              // Panel ka chunaav: mode wale panel pehle, phir
              // Watermark, phir Properties (selection par khud
              // khulta hai), phir tool ki salah (Edit Text /
              // Eraser). Koi panel nahi to page ko poori chaudi.
              val panelTitle: String? = when {
                  tab == EdTab.Sign -> "Signature"
                  tab == EdTab.Organize -> "Organize Pages"
                  tab == EdTab.Form -> "Fill Form"
                  wmPanel -> "Watermark"
                  propsOpen -> "Properties"
                  tool == EdTool.EditText -> "Edit Text"
                  tool == EdTool.Eraser -> "Eraser"
                  else -> null
              }
              val closePanel: () -> Unit = {
                  tab = EdTab.Edit; wmPanel = false; propsOpen = false
                  if (tool == EdTool.EditText || tool == EdTool.Eraser) tool = EdTool.Select
              }
              val panelBody: @Composable () -> Unit = {
                  when {
                      tab == EdTab.Sign -> signContent()
                      tab == EdTab.Organize -> organizeContent()
                      tab == EdTab.Form -> formContent()
                      wmPanel -> wmContent()
                      propsOpen -> propsPanel()
                      tool == EdTool.EditText -> Text(
                          textPageNote[current]
                              ?: if (textRunsBusy) "Reading this page's text…"
                              else "Tap any outlined text on the page to change it — the old text is removed from the PDF itself and your new text takes its place, in the same size and colour.",
                          fontSize = 12.5.sp, color = MutedText)
                      tool == EdTool.Eraser -> Text(
                          "Eraser: click or drag over drawings and highlights to remove them.",
                          fontSize = 12.5.sp, color = MutedText)
                      else -> propsPanel()
                  }
              }
              // Panel ka khaana (badi screen): sirli + band karne
              // ka button; Properties apni list khud scroll karti
              // hai, baaki EdPanelScroll (patli scrollbar ke saath).
              val panelCard: @Composable (String) -> Unit = { title ->
                  WhiteCard(Modifier.width(300.dp).fillMaxHeight()) {
                      Column(Modifier.fillMaxSize().padding(12.dp)) {
                          Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                              Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
                              Spacer(Modifier.weight(1f))
                              TextButton(onClick = closePanel) { Text("Close", fontSize = 12.5.sp) }
                          }
                          Spacer(Modifier.height(6.dp))
                          if (title == "Properties") Box(Modifier.weight(1f).fillMaxWidth()) { propsPanel() }
                          else EdPanelScroll(Modifier.weight(1f).fillMaxWidth()) { panelBody() }
                      }
                  }
              }
              Box(Modifier.fillMaxSize()) {
              Column(Modifier.fillMaxSize()) {
                // ── workspace toolbar (full width) ──
                    // file chip — tang screen par naam upar wali patli
                    // patti me hi hai, yahan dohrane se page ki ek line
                    // aur jaati thi; badi screen par jaisa tha waisa.
                    if (!narrowVp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            QrIcon(IconKind.Pdf, Color(0xFFDC2626), size = 18.dp)
                            Spacer(Modifier.width(7.dp))
                            Text(fileName, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = NavyText, maxLines = 1)
                            Spacer(Modifier.width(8.dp))
                            Text("${pages.size} pages", fontSize = 12.sp, color = MutedText)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    val btnPad = if (narrowVp) PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        else PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    val pageNavBtns: @Composable () -> Unit = {
                        if (narrowVp) {
                            // Compact arrows: Material ke OutlinedButton
                            // ki 58dp min-width chhoti screen par zoom
                            // pill ko bahar dhakel deti thi (+ aadha
                            // screen se bahar kat jata tha).
                            Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color.White)
                                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                                .clickable(enabled = current > 0) { if (current > 0) { current--; selectedId = null; if (previews[current] == null) renderCurrent() } }
                                .alpha(if (current > 0) 1f else 0.4f), contentAlignment = Alignment.Center) {
                                Text("‹", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = NavyText)
                            }
                        } else {
                            OutlinedButton(onClick = { if (current > 0) { current--; selectedId = null; if (previews[current] == null) renderCurrent() } },
                                enabled = current > 0, contentPadding = btnPad) { Text("‹ Prev", fontSize = 12.5.sp, maxLines = 1, softWrap = false) }
                        }
                        Spacer(Modifier.width(if (narrowVp) 4.dp else 10.dp))
                        Text("Page ${current + 1} / ${pages.size}", fontSize = if (narrowVp) 12.5.sp else 13.sp, color = NavyText, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                        Spacer(Modifier.width(if (narrowVp) 4.dp else 10.dp))
                        if (narrowVp) {
                            Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color.White)
                                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                                .clickable(enabled = current < pages.size - 1) { if (current < pages.size - 1) { current++; selectedId = null; if (previews[current] == null) renderCurrent() } }
                                .alpha(if (current < pages.size - 1) 1f else 0.4f), contentAlignment = Alignment.Center) {
                                Text("›", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = NavyText)
                            }
                        } else {
                            OutlinedButton(onClick = { if (current < pages.size - 1) { current++; selectedId = null; if (previews[current] == null) renderCurrent() } },
                                enabled = current < pages.size - 1, contentPadding = btnPad) { Text("Next ›", fontSize = 12.5.sp, maxLines = 1, softWrap = false) }
                        }
                    }
                    // ── Zoom control — viewer-style pill (Ayan, 3 Dec
                    // 2026: bank ke PDF viewer jaisa saaf zoom chahiye
                    // tha — "100%" ke aas-paas − aur +). Purane halke
                    // TextButton aam user ko milte hi nahi the. Ab ek
                    // gol safed pill hai: − | percentage ▾ | +, aur
                    // percentage par tap karne se preset menu khulta
                    // hai (50–200% + Fit Width + Fit Page), bilkul
                    // aam PDF viewer ki tarah. − / + ek tay seedhi
                    // (25%–300%) par chalte hain taaki har click par
                    // percentage saaf number par ruke aur page asal
                    // me bade/chhote scale par dobara bane.
                    val zoomLadder = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 3f)
                    fun stepZoom(dir: Int) {
                        zoomTouched = true; zoomMode = "manual"
                        zoom = if (dir > 0) zoomLadder.firstOrNull { it > zoom + 0.005f } ?: 3f
                               else zoomLadder.lastOrNull { it < zoom - 0.005f } ?: 0.25f
                    }
                    var zoomMenuOpen by remember { mutableStateOf(false) }
                    val zoomBtns: @Composable () -> Unit = {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                            shadowElevation = 2.dp
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { stepZoom(-1) }, contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.width(if (narrowVp) 34.dp else 42.dp)) {
                                    Text("−", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = NavyText, maxLines = 1, softWrap = false)
                                }
                                Box {
                                    TextButton(onClick = { zoomMenuOpen = true },
                                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
                                        modifier = Modifier.width(if (narrowVp) 66.dp else 78.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text("${(zoom * 100).roundToInt()}%", fontSize = 14.5.sp, fontWeight = FontWeight.Bold,
                                                color = NavyText, maxLines = 1, softWrap = false)
                                            // ▾ font me nahi tha (tofu dabba
                                            // dikhta tha) — Canvas ka teer.
                                            Canvas(Modifier.size(width = 8.dp, height = 5.dp)) {
                                                val tp = Path()
                                                tp.moveTo(0f, 0f); tp.lineTo(size.width, 0f)
                                                tp.lineTo(size.width / 2f, size.height); tp.close()
                                                drawPath(tp, NavyText)
                                            }
                                        }
                                    }
                                    DropdownMenu(expanded = zoomMenuOpen, onDismissRequest = { zoomMenuOpen = false }) {
                                        listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { p ->
                                            val activeP = zoomMode == "manual" && abs(zoom - p) < 0.01f
                                            DropdownMenuItem(
                                                text = { Text((if (activeP) "✓ " else "") + "${(p * 100).roundToInt()}%",
                                                    fontWeight = if (activeP) FontWeight.Bold else FontWeight.Normal) },
                                                onClick = { zoomTouched = true; zoomMode = "manual"; zoom = p; zoomMenuOpen = false })
                                        }
                                        DropdownMenuItem(
                                            text = { Text((if (zoomMode == "width") "✓ " else "") + "Fit Width",
                                                fontWeight = if (zoomMode == "width") FontWeight.Bold else FontWeight.Normal) },
                                            onClick = { zoomTouched = true; zoomMode = "width"; zoomMenuOpen = false })
                                        DropdownMenuItem(
                                            text = { Text((if (zoomMode == "page") "✓ " else "") + "Fit Page",
                                                fontWeight = if (zoomMode == "page") FontWeight.Bold else FontWeight.Normal) },
                                            onClick = { zoomTouched = true; zoomMode = "page"; zoomMenuOpen = false })
                                    }
                                }
                                TextButton(onClick = { stepZoom(1) }, contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.width(if (narrowVp) 34.dp else 42.dp)) {
                                    Text("+", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = NavyText, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                    // ── TOP BAR ──
                    if (narrowVp) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            pageNavBtns()
                            Spacer(Modifier.weight(1f))
                            zoomBtns()
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            pageNavBtns()
                            Spacer(Modifier.width(14.dp))
                            zoomBtns()
                            Spacer(Modifier.width(14.dp))
                            EdToolBtn("Undo", false, enabled = undoStack.isNotEmpty()) { undo() }
                            Spacer(Modifier.width(6.dp))
                            EdToolBtn("Redo", false, enabled = redoStack.isNotEmpty()) { redo() }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { tab = EdTab.Edit; wmPanel = false; propsOpen = !propsOpen }) {
                                Text("Properties", fontSize = 12.5.sp, fontWeight = if (propsOpen) FontWeight.Bold else FontWeight.Normal)
                            }
                            OutlinedButton(onClick = {
                                files = emptyList(); pages = emptyList(); pdfB64 = null
                                previews = emptyMap(); thumbs = emptyMap(); dims = emptyMap(); selectedId = null
                                formFields = emptyList(); extractRange = ""
                                savedSession = null
                                idbClear(PDF_IDB_NAME)
                            }) { Text("Open PDF", fontSize = 13.sp) }
                            Spacer(Modifier.width(10.dp))
                            Button(onClick = { download() }, enabled = !busy,
                                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                shape = RoundedCornerShape(11.dp)) {
                                if (busy) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                                else Text("Download PDF", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            }
                        }
                    }
                    // ── TOOL RAIL ke entries (badi screen par
                    // baayein khadi rail, chhoti par neeche ki rail
                    // — dono jagah yahi asal tools, koi nakli
                    // button nahi) ──
                    val railItemW = if (wide) 78.dp else 64.dp
                    val railEntries: @Composable () -> Unit = {
                        EdRailItem("Select", tab == EdTab.Edit && tool == EdTool.Select, railItemW,
                            icon = { tint -> EdGlyphIcon("select", tint) }) { tab = EdTab.Edit; tool = EdTool.Select }
                        EdRailItem("Edit Text", tab == EdTab.Edit && tool == EdTool.EditText, railItemW,
                            icon = { tint -> QrIcon(IconKind.Edit, tint, size = 20.dp) }) { tab = EdTab.Edit; tool = EdTool.EditText }
                        EdRailItem("Add Text", tab == EdTab.Edit && tool == EdTool.Text, railItemW,
                            icon = { tint -> Text("T", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = tint) }) { tab = EdTab.Edit; tool = EdTool.Text }
                        EdRailItem("Draw", tab == EdTab.Edit && tool == EdTool.Draw, railItemW,
                            icon = { tint -> EdGlyphIcon("draw", tint) }) { tab = EdTab.Edit; tool = EdTool.Draw }
                        Box {
                            var markOpen by remember { mutableStateOf(false) }
                            EdRailItem("Highlight", tab == EdTab.Edit && (tool == EdTool.Highlight || tool == EdTool.Underline ||
                                tool == EdTool.Strike || tool == EdTool.Squiggle), railItemW,
                                icon = { tint -> Box(Modifier.background(Color(0xFFFDE68A), RoundedCornerShape(3.dp))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)) {
                                    Text("A", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF92400E)) } }) { markOpen = true }
                            DropdownMenu(expanded = markOpen, onDismissRequest = { markOpen = false }) {
                                DropdownMenuItem(text = { Text("Highlight") }, onClick = { tab = EdTab.Edit; tool = EdTool.Highlight; markOpen = false })
                                DropdownMenuItem(text = { Text("Underline") }, onClick = { tab = EdTab.Edit; tool = EdTool.Underline; markOpen = false })
                                DropdownMenuItem(text = { Text("Strikethrough") }, onClick = { tab = EdTab.Edit; tool = EdTool.Strike; markOpen = false })
                                DropdownMenuItem(text = { Text("Squiggle") }, onClick = { tab = EdTab.Edit; tool = EdTool.Squiggle; markOpen = false })
                            }
                        }
                        Box {
                            var shapeOpen by remember { mutableStateOf(false) }
                            EdRailItem("Shapes", tab == EdTab.Edit && (tool == EdTool.Rect || tool == EdTool.Ellipse || tool == EdTool.Line ||
                                tool == EdTool.Check || tool == EdTool.Cross || tool == EdTool.Arrow), railItemW,
                                icon = { tint -> EdGlyphIcon("shapes", tint) }) { shapeOpen = true }
                            DropdownMenu(expanded = shapeOpen, onDismissRequest = { shapeOpen = false }) {
                                DropdownMenuItem(text = { Text("Rectangle") }, onClick = { tab = EdTab.Edit; tool = EdTool.Rect; shapeOpen = false })
                                DropdownMenuItem(text = { Text("Ellipse") }, onClick = { tab = EdTab.Edit; tool = EdTool.Ellipse; shapeOpen = false })
                                DropdownMenuItem(text = { Text("Line") }, onClick = { tab = EdTab.Edit; tool = EdTool.Line; shapeOpen = false })
                                DropdownMenuItem(text = { Text("Checkmark") }, onClick = { tab = EdTab.Edit; tool = EdTool.Check; shapeOpen = false })
                                DropdownMenuItem(text = { Text("Cross") }, onClick = { tab = EdTab.Edit; tool = EdTool.Cross; shapeOpen = false })
                                DropdownMenuItem(text = { Text("Arrow") }, onClick = { tab = EdTab.Edit; tool = EdTool.Arrow; shapeOpen = false })
                            }
                        }
                        EdRailItem("Redact", tab == EdTab.Edit && tool == EdTool.Redact, railItemW,
                            icon = { tint -> EdGlyphIcon("redact", tint) }) { tab = EdTab.Edit; tool = EdTool.Redact }
                        EdRailItem("Eraser", tab == EdTab.Edit && tool == EdTool.Eraser, railItemW,
                            icon = { tint -> EdGlyphIcon("eraser", tint) }) { tab = EdTab.Edit; tool = EdTool.Eraser }
                        EdRailItem("Add Image", false, railItemW,
                            icon = { tint -> QrIcon(IconKind.Image, tint, size = 20.dp) }) { addImageFlow() }
                        EdRailItem("Signature", tab == EdTab.Sign, railItemW,
                            icon = { tint -> Text("S", fontSize = 20.sp, fontFamily = FontFamily.Cursive, color = tint) }) { tab = EdTab.Sign }
                        EdRailItem("Watermark", wmPanel, railItemW,
                            icon = { tint -> Text("W", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = tint.copy(alpha = 0.5f)) }) { tab = EdTab.Edit; wmPanel = !wmPanel }
                        EdRailItem("Crop", tab == EdTab.Edit && tool == EdTool.Crop, railItemW,
                            icon = { tint -> Canvas(Modifier.size(18.dp)) {
                                val s = size.width; val w = 2.dp.toPx()
                                drawLine(tint, Offset(s * 0.28f, 0f), Offset(s * 0.28f, s * 0.72f), w)
                                drawLine(tint, Offset(0f, s * 0.72f), Offset(s, s * 0.72f), w)
                                drawLine(tint, Offset(s * 0.72f, s * 0.28f), Offset(s * 0.72f, s), w)
                                drawLine(tint, Offset(s * 0.28f, s * 0.28f), Offset(s, s * 0.28f), w)
                            } }) { tab = EdTab.Edit; tool = EdTool.Crop }
                        EdRailItem("Rotate", false, railItemW,
                            icon = { tint -> EdGlyphIcon("rotate", tint) }) { rotateCurrentPage(90) }
                        EdRailItem("Organize", tab == EdTab.Organize, railItemW,
                            icon = { tint -> QrIcon(IconKind.Grid, tint, size = 20.dp) }) { tab = EdTab.Organize }
                        EdRailItem("Pages", railOpen, railItemW,
                            icon = { tint -> QrIcon(IconKind.FileText, tint, size = 20.dp) }) { railOpen = !railOpen }
                        if (formFields.isNotEmpty()) {
                            EdRailItem("Form", tab == EdTab.Form, railItemW,
                                icon = { tint -> EdGlyphIcon("form", tint) }) { tab = EdTab.Form }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        // ── LEFT TOOL RAIL (sirf badi screen) ──
                        if (wide) {
                            val railScroll = rememberScrollState()
                            var railVpPx by remember { mutableStateOf(0) }
                            var railCtPx by remember { mutableStateOf(0) }
                            Box(Modifier.width(88.dp).fillMaxHeight().onSizeChanged { railVpPx = it.height }) {
                                Column(Modifier.fillMaxSize().verticalScroll(railScroll)) {
                                    Column(Modifier.fillMaxWidth().onSizeChanged { railCtPx = it.height },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        railEntries()
                                    }
                                }
                                SlimVScrollbar(railScroll, railVpPx, railCtPx, Modifier.align(Alignment.CenterEnd))
                            }
                            Spacer(Modifier.width(10.dp))
                        }
                        // ── thumbnails rail ("Pages" se khulta hai) ──
                        val thumbsListState = rememberLazyListState()
                if (railOpen) {
                Box(Modifier.width(96.dp).fillMaxHeight()) {
                LazyColumn(
                    state = thumbsListState, modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    itemsIndexed(pages) { idx, pg ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val thumbBmp = remember(thumbs[idx]) { thumbs[idx]?.let { decodeBitmapFromDataUrl(it) } }
                            Box(
                                Modifier.width(68.dp).height(92.dp).clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .border(if (idx == current) 2.dp else 1.dp,
                                        if (idx == current) PurplePrimary else Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                                    .clickable { current = idx; selectedId = null; if (previews[idx] == null) renderCurrent() },
                                contentAlignment = Alignment.Center
                            ) {
                                if (thumbBmp != null) Image(thumbBmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                                else if (pg.srcIndex < 0) Text("Blank", fontSize = 10.sp, color = MutedText)
                                else if (pageErrors[idx] != null) Text("!", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB91C1C))
                                else CircularProgressIndicator(color = PurplePrimary, modifier = Modifier.size(14.dp))
                            }
                            Text("${idx + 1}", fontSize = 11.sp, fontWeight = if (idx == current) FontWeight.Bold else FontWeight.Normal,
                                color = if (idx == current) PurplePrimary else MutedText)
                            if (tab == EdTab.Organize) {
                                Row {
                                    TextButton(onClick = {
                                        if (idx > 0) { snapshot(); pages = pages.toMutableList().also { val t = it[idx - 1]; it[idx - 1] = it[idx]; it[idx] = t }; afterStructureChange(idx - 1) }
                                    }, enabled = idx > 0) { Text("↑", fontSize = 13.sp) }
                                    TextButton(onClick = {
                                        if (idx < pages.size - 1) { snapshot(); pages = pages.toMutableList().also { val t = it[idx + 1]; it[idx + 1] = it[idx]; it[idx] = t }; afterStructureChange(idx + 1) }
                                    }, enabled = idx < pages.size - 1) { Text("↓", fontSize = 13.sp) }
                                }
                            }
                        }
                    }
                    item {
                        OutlinedButton(onClick = {
                            snapshot()
                            pages = pages.toMutableList().also { it.add(current + 1, EdPageState(srcIndex = -1)) }
                            afterStructureChange(current + 1)
                        }) { Text("+ Add Page", fontSize = 11.5.sp) }
                    }
                }
                SlimVScrollbarList(thumbsListState, Modifier.align(Alignment.CenterEnd))
                }
                Spacer(Modifier.width(12.dp))
                }
                        // ── centre: sirf page (nav/zoom upar top bar me) ──
                        Column(Modifier.weight(1f).fillMaxHeight()) {
                            if (!wide && tool == EdTool.EditText) {
                                Text(textPageNote[current]
                                    ?: if (textRunsBusy) "Reading this page's text…"
                                    else "Tap any outlined text on the page to change it.",
                                    fontSize = 12.sp, color = MutedText, modifier = Modifier.padding(bottom = 6.dp))
                            }
                            if (!wide && tool == EdTool.Eraser) {
                                Text("Eraser: click or drag over drawings and highlights to remove them.",
                                    fontSize = 12.sp, color = MutedText, modifier = Modifier.padding(bottom = 6.dp))
                            }
                    BoxWithConstraints(
                        Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFECECF3))
                            .onSizeChanged { vpSize = it }
                            .onPointerEvent(PointerEventType.Scroll) { ev ->
                                // Ctrl + mouse wheel zooms (Smallpdf-style);
                                // a plain wheel keeps scrolling the page.
                                val dy = ev.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                                if (ev.keyboardModifiers.isCtrlPressed && dy != 0f) {
                                    zoomTouched = true
                                    zoomMode = "manual"
                                    zoom = (zoom * if (dy < 0f) 1.12f else 0.89f).coerceIn(0.05f, 4f)
                                    ev.changes.forEach { it.consume() }
                                }
                            }
                    ) {
                        val vpW = maxWidth
                        val vpH = maxHeight
                        val densityNow = LocalDensity.current
                        // Zoom is computed from the MEASURED viewport size.
                        // Default har jagah Fit Page hai (Ayan ke orders,
                        // 3 Dec 2026): poora panna ek saath dikhe — fit
                        // usi page ke apne dims se banta hai, isliye
                        // chauda (landscape) panna bhi portrait screen
                        // me poora sama jata hai (kata kabhi nahi).
                        // Fit Width user khud bottom bar se chun sakta
                        // hai; mode wahi se ek tap par badalta hai.
                        LaunchedEffect(vpSize, current, dims[current], zoomMode) {
                            val d = dims[current]
                            if (d != null && d.first > 0f && d.second > 0f &&
                                vpSize.width > 0 && vpSize.height > 0 && zoomMode != "manual") {
                                val availW = vpSize.width / densityNow.density - 32f
                                val availH = vpSize.height / densityNow.density - 32f
                                val fitW = (availW / d.first).coerceIn(0.05f, 3f)
                                val fitP = min(availW / d.first, availH / d.second).coerceIn(0.05f, 3f)
                                val target = if (zoomMode == "page") fitP else fitW
                                if (abs(target - zoom) > 0.01f) zoom = target
                            }
                        }
                        // Zoom badhne par current page ko bade scale
                        // par dobara render karo — bada zoom dhundla
                        // na pade (asal re-render; pw/ph points me hi
                        // rehte hain, isliye layout/objects nahi
                        // badalte). Sirf upar ki taraf: zoom ghatne
                        // par maujooda tez render hi kaafi hai, aur
                        // previewScale wahin ruk jata hai.
                        LaunchedEffect(zoom, current) {
                            val want = (zoom * 1.6).coerceIn(2.0, 4.0)
                            if (want > previewScale + 0.25) {
                                delay(300)
                                previewScale = want
                                renderCurrent()
                            }
                        }
                        LaunchedEffect(current) { vScroll.scrollTo(0) }
                        Column(Modifier.fillMaxSize().verticalScroll(vScroll)) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(hScroll)) {
                                val pageDp = ((dims[current]?.first ?: 595.28f) * zoom).dp
                                val pageHDp = ((dims[current]?.second ?: 841.89f) * zoom).dp
                                val sidePad = maxOf(16.dp, (vpW - pageDp) / 2)
                                val topPad = maxOf(16.dp, (vpH - pageHDp) / 2)
                                Box(Modifier.padding(horizontal = sidePad, vertical = topPad).onSizeChanged { vpContentSize = it }) {
                                    pageCanvas()
                                }
                            }
                        }
                        if (busy) CircularProgressIndicator(color = PurplePrimary, modifier = Modifier.align(Alignment.Center))
                        SlimVScrollbar(vScroll, vpSize.height, vpContentSize.height,
                            Modifier.align(Alignment.CenterEnd).padding(vertical = 8.dp, horizontal = 2.dp))
                        SlimHScrollbar(hScroll, vpSize.width, vpContentSize.width,
                            Modifier.align(Alignment.BottomCenter).padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                        }
                        // ── SIDE PANEL (badi screen) ──
                        if (wide && panelTitle != null) {
                            Spacer(Modifier.width(12.dp))
                            panelCard(panelTitle)
                        }
                    }
                    // ── BOTTOM TOOL RAIL (chhoti screen) ──
                    if (!wide) {
                        val mRailScroll = rememberScrollState()
                        var mRailVpPx by remember { mutableStateOf(0) }
                        var mRailCtPx by remember { mutableStateOf(0) }
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth().onSizeChanged { mRailVpPx = it.width }) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(mRailScroll)) {
                                Row(Modifier.onSizeChanged { mRailCtPx = it.width },
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    railEntries()
                                    EdRailItem("Undo", false, railItemW, enabled = undoStack.isNotEmpty(),
                                        icon = { tint -> EdGlyphIcon("undo", tint) }) { undo() }
                                    EdRailItem("Redo", false, railItemW, enabled = redoStack.isNotEmpty(),
                                        icon = { tint -> EdGlyphIcon("redo", tint) }) { redo() }
                                }
                            }
                        }
                        SlimHScrollbar(mRailScroll, mRailVpPx, mRailCtPx,
                            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp))
                    }
              }
              // ── narrow screens: panel overlay (Signature /
              // Organize / Form / Watermark / Properties) ──
              val overlayTitle = panelTitle?.takeIf { it != "Edit Text" && it != "Eraser" }
              if (!wide && overlayTitle != null) {
                  Box(
                      Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(320.dp)
                          .padding(start = 4.dp, end = 10.dp, top = 2.dp, bottom = 2.dp)
                  ) {
                      WhiteCard(Modifier.fillMaxSize()) {
                          Column(Modifier.fillMaxSize().padding(12.dp)) {
                              Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                  Text(overlayTitle, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
                                  Spacer(Modifier.weight(1f))
                                  TextButton(onClick = closePanel) { Text("Close", fontSize = 12.5.sp) }
                              }
                              Spacer(Modifier.height(6.dp))
                              if (overlayTitle == "Properties") Box(Modifier.weight(1f).fillMaxWidth()) { propsPanel() }
                              else EdPanelScroll(Modifier.weight(1f).fillMaxWidth()) { panelBody() }
                          }
                      }
                  }
              }
              }
            }
        }
    }

    // Edit Text dialog: shows the tapped run's current text; replacing
    // rewrites the PDF itself (old text removed from the file), it is
    // NOT an overlay. An emptied field removes the text completely.
    if (editRun != null) {
        AlertDialog(
            onDismissRequest = { editRun = null },
            title = { Text("Edit text") },
            text = {
                Column {
                    Text("This text is part of the PDF. Your replacement takes its place — same spot, same size and colour — and the old text is removed from the file.",
                        fontSize = 12.5.sp, color = MutedText)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = editText,
                        onValueChange = { editText = it },
                        label = { Text("Text") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Clear the field completely to remove this text from the PDF.",
                        fontSize = 11.5.sp, color = MutedText)
                }
            },
            confirmButton = {
                Button(onClick = { applyTextEditFlow(editText) }, enabled = !busy) {
                    Text(if (editText.isBlank()) "Remove text" else "Replace text")
                }
            },
            dismissButton = {
                TextButton(onClick = { editRun = null }) { Text("Cancel") }
            }
        )
    }
}

// ── editor helper composables / geometry ───────────────────────────────────

@Composable
fun EdToolBtn(text: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.height(38.dp).clip(RoundedCornerShape(10.dp))
            .background(if (selected) PurplePrimary else Color(0xFFF1EFFD))
            .border(1.dp, if (selected) PurplePrimary else Color(0xFFD9D2F7), RoundedCornerShape(10.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 13.dp)
            .alpha(if (enabled) 1f else 0.45f),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium,
            color = if (selected) Color.White else NavyText, maxLines = 1)
    }
}


/** Rail/top-bar ke un tools ke haath se bane Canvas icon jinke
 *  unicode nishan website ke font me hai hi nahi — ➤ ✎ ▢ ▬ ▱ ↻ ☑
 *  ↩ ↪ jaise akshar khaali dabba (tofu) ban kar dikhte the (live
 *  screenshot me pakda gaya). Har icon asal tool ki shakal ka hai:
 *  cursor, kalam ki lakeer, aakritiyan, kala redact dabba, rubber,
 *  ghumav-teer, form par sahi ka nishan, undo/redo ghumav-teer. */
@Composable
fun EdGlyphIcon(kind: String, tint: Color, size: androidx.compose.ui.unit.Dp = 20.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width
        val sw = 1.7.dp.toPx()
        when (kind) {
            "select" -> {
                val p = Path()
                p.moveTo(s * 0.30f, s * 0.06f); p.lineTo(s * 0.30f, s * 0.92f)
                p.lineTo(s * 0.50f, s * 0.72f); p.lineTo(s * 0.62f, s * 0.96f)
                p.lineTo(s * 0.77f, s * 0.89f); p.lineTo(s * 0.65f, s * 0.65f)
                p.lineTo(s * 0.88f, s * 0.65f); p.close()
                drawPath(p, tint)
            }
            "draw" -> {
                val p = Path()
                p.moveTo(s * 0.08f, s * 0.80f)
                p.cubicTo(s * 0.30f, s * 0.20f, s * 0.52f, s * 0.98f, s * 0.72f, s * 0.42f)
                p.cubicTo(s * 0.80f, s * 0.24f, s * 0.88f, s * 0.20f, s * 0.94f, s * 0.30f)
                drawPath(p, tint, style = Stroke(sw, cap = StrokeCap.Round))
            }
            "shapes" -> {
                drawRect(tint, topLeft = Offset(s * 0.06f, s * 0.20f),
                    size = Size(s * 0.52f, s * 0.52f), style = Stroke(sw))
                drawCircle(tint, radius = s * 0.21f, center = Offset(s * 0.70f, s * 0.68f), style = Stroke(sw))
            }
            "redact" -> drawRoundRect(tint, topLeft = Offset(s * 0.04f, s * 0.34f),
                size = Size(s * 0.92f, s * 0.32f), cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()))
            "eraser" -> {
                val p = Path()
                p.moveTo(s * 0.30f, s * 0.12f); p.lineTo(s * 0.92f, s * 0.12f)
                p.lineTo(s * 0.76f, s * 0.88f); p.lineTo(s * 0.14f, s * 0.88f); p.close()
                drawPath(p, tint, style = Stroke(sw, join = StrokeJoin.Round))
            }
            "rotate" -> {
                drawArc(tint, startAngle = 140f, sweepAngle = 260f, useCenter = false,
                    topLeft = Offset(s * 0.14f, s * 0.14f), size = Size(s * 0.72f, s * 0.72f),
                    style = Stroke(sw, cap = StrokeCap.Round))
                val p = Path()
                p.moveTo(s * 0.04f, s * 0.64f); p.lineTo(s * 0.30f, s * 0.58f); p.lineTo(s * 0.24f, s * 0.88f); p.close()
                drawPath(p, tint)
            }
            "undo", "redo" -> {
                // Redo = Undo ka aaina (mirror) — kone ulta karke
                // banaya hai, withTransform ki zaroorat nahi.
                drawArc(tint, startAngle = if (kind == "undo") 100f else -155f, sweepAngle = 235f, useCenter = false,
                    topLeft = Offset(s * 0.14f, s * 0.14f), size = Size(s * 0.72f, s * 0.72f),
                    style = Stroke(sw, cap = StrokeCap.Round))
                val p = Path()
                if (kind == "undo") {
                    p.moveTo(s * 0.22f, s * 0.80f); p.lineTo(s * 0.48f, s * 0.70f); p.lineTo(s * 0.44f, s * 0.96f)
                } else {
                    p.moveTo(s * 0.78f, s * 0.80f); p.lineTo(s * 0.52f, s * 0.70f); p.lineTo(s * 0.56f, s * 0.96f)
                }
                p.close()
                drawPath(p, tint)
            }
            "form" -> {
                drawRect(tint, topLeft = Offset(s * 0.10f, s * 0.10f),
                    size = Size(s * 0.80f, s * 0.80f), style = Stroke(sw))
                val p = Path()
                p.moveTo(s * 0.28f, s * 0.52f); p.lineTo(s * 0.45f, s * 0.68f); p.lineTo(s * 0.74f, s * 0.34f)
                drawPath(p, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/** One entry of the editor's tool rail: icon upar, naam neeche —
 *  chuna hua tool Kitnook purple me bhara dikhta hai. */
@Composable
fun EdRailItem(label: String, selected: Boolean, width: androidx.compose.ui.unit.Dp,
               enabled: Boolean = true,
               icon: @Composable (Color) -> Unit, onClick: () -> Unit) {
    Column(
        Modifier.width(width).clip(RoundedCornerShape(10.dp))
            .background(if (selected) PurplePrimary else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button) { onClick() }
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 8.dp, horizontal = 2.dp)
            .alpha(if (enabled) 1f else 0.45f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(Modifier.height(24.dp), contentAlignment = Alignment.Center) {
            icon(if (selected) Color.White else NavyText)
        }
        Text(label, fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.White else NavyText, maxLines = 1, softWrap = false)
    }
}

/** Patli custom scrollbar (upar-neeche wali) — ScrollState wale
 *  hisso ke liye. Track halki neeli patti, thumb naram neela gol;
 *  upar chhota sa teer (reference editor jaisa). Content viewport
 *  se bada ho tabhi dikhti hai; thumb ki jagah asal scroll
 *  position batati hai. */
@Composable
fun SlimVScrollbar(state: androidx.compose.foundation.ScrollState, viewportPx: Int, contentPx: Int,
                   modifier: Modifier = Modifier) {
    if (viewportPx <= 0 || contentPx <= viewportPx) return
    BoxWithConstraints(modifier.width(9.dp).fillMaxHeight()) {
        val frac = (viewportPx.toFloat() / contentPx).coerceIn(0.05f, 1f)
        val thumbH = maxOf(28.dp, maxHeight * frac)
        val prog = if (state.maxValue > 0) state.value.toFloat() / state.maxValue else 0f
        val offY = (maxHeight - thumbH) * prog.coerceIn(0f, 1f)
        Box(Modifier.align(Alignment.TopEnd).width(3.dp).fillMaxHeight()
            .background(Color(0x143B4A6B), RoundedCornerShape(2.dp)))
        Text("▴", fontSize = 7.sp, color = Color(0xFF8FA3BF),
            modifier = Modifier.align(Alignment.TopEnd))
        Box(Modifier.align(Alignment.TopStart).offset(y = offY).width(6.dp).height(thumbH)
            .clip(RoundedCornerShape(3.dp)).background(Color(0xFFA9BBD6)))
    }
}

/** Wahi patli scrollbar LazyColumn wale hisso ke liye (thumbnails,
 *  Properties) — position list ke asal scroll se banta hai. */
@Composable
fun SlimVScrollbarList(state: LazyListState, modifier: Modifier = Modifier) {
    val info = state.layoutInfo
    val total = info.totalItemsCount
    if (total == 0) return
    val visible = info.visibleItemsInfo
    if (visible.isEmpty()) return
    val viewport = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
    if (viewport <= 0f) return
    val avg = visible.sumOf { it.size }.toFloat() / visible.size
    if (avg <= 0f) return
    val content = avg * total
    if (content <= viewport) return
    val first = visible.first()
    val scrolled = first.index * avg - first.offset
    val prog = (scrolled / (content - viewport)).coerceIn(0f, 1f)
    val frac = (viewport / content).coerceIn(0.05f, 1f)
    BoxWithConstraints(modifier.width(9.dp).fillMaxHeight()) {
        val thumbH = maxOf(28.dp, maxHeight * frac)
        val offY = (maxHeight - thumbH) * prog
        Box(Modifier.align(Alignment.TopEnd).width(3.dp).fillMaxHeight()
            .background(Color(0x143B4A6B), RoundedCornerShape(2.dp)))
        Text("▴", fontSize = 7.sp, color = Color(0xFF8FA3BF),
            modifier = Modifier.align(Alignment.TopEnd))
        Box(Modifier.align(Alignment.TopStart).offset(y = offY).width(6.dp).height(thumbH)
            .clip(RoundedCornerShape(3.dp)).background(Color(0xFFA9BBD6)))
    }
}

/** Patli custom scrollbar (daayein-baayein wali) — zoom hue page
 *  aur mobile tool rail ke liye. */
@Composable
fun SlimHScrollbar(state: androidx.compose.foundation.ScrollState, viewportPx: Int, contentPx: Int,
                   modifier: Modifier = Modifier) {
    if (viewportPx <= 0 || contentPx <= viewportPx) return
    BoxWithConstraints(modifier.height(9.dp).fillMaxWidth()) {
        val frac = (viewportPx.toFloat() / contentPx).coerceIn(0.05f, 1f)
        val thumbW = maxOf(28.dp, maxWidth * frac)
        val prog = if (state.maxValue > 0) state.value.toFloat() / state.maxValue else 0f
        val offX = (maxWidth - thumbW) * prog.coerceIn(0f, 1f)
        Box(Modifier.align(Alignment.BottomStart).height(3.dp).fillMaxWidth()
            .background(Color(0x143B4A6B), RoundedCornerShape(2.dp)))
        Box(Modifier.align(Alignment.TopStart).offset(x = offX).height(6.dp).width(thumbW)
            .clip(RoundedCornerShape(3.dp)).background(Color(0xFFA9BBD6)))
    }
}

/** Side panel ka scroll wala khaana: andar ka content upar-neeche
 *  scroll hota hai, kinare par patli scrollbar ke saath. */
@Composable
fun EdPanelScroll(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val scroll = rememberScrollState()
    var vpPx by remember { mutableStateOf(0) }
    var ctPx by remember { mutableStateOf(0) }
    Box(modifier.onSizeChanged { vpPx = it.height }) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Column(Modifier.fillMaxWidth().onSizeChanged { ctPx = it.height }) { content() }
        }
        SlimVScrollbar(scroll, vpPx, ctPx, Modifier.align(Alignment.CenterEnd))
    }
}

@Composable
fun EdNumField(label: String, value: Float, onChange: (Float) -> Unit) {
    var text by remember(value) { mutableStateOf(value.toInt().toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { t ->
            text = t
            // Clamp to a sane range: an unbounded typed value (e.g. a height
            // of 357160 pt) makes the canvas try to render an object bigger
            // than any real page and kills the renderer.
            t.toFloatOrNull()?.let { onChange(it.coerceIn(-2000f, 4000f)) }
        },
        label = { Text(label, fontSize = 11.sp) },
        singleLine = true,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.width(84.dp)
    )
}

/** Handle anchor points in page points: 4 corners, then T / R / B / L edges. */
fun edHandles(o: EdObj): List<Pair<Float, Float>> = listOf(
    o.x to o.y, (o.x + o.w) to o.y, o.x to (o.y + o.h), (o.x + o.w) to (o.y + o.h),
    (o.x + o.w / 2) to o.y, (o.x + o.w) to (o.y + o.h / 2),
    (o.x + o.w / 2) to (o.y + o.h), o.x to (o.y + o.h / 2)
)

fun edResize(o: EdObj, handle: Int, dx: Float, dy: Float): EdObj {
    // Images resize aspect-ratio-locked (any handle — corners AND edges —
    // scales the photo uniformly, so it can never be stretched or squeezed);
    // every other object type keeps the free resize. Math lives in
    // EdGeometry.kt (pure, unit-tested). The drag wiring calls this with
    // the object as it was at pointer-down plus the pointer's TOTAL
    // displacement (a drag session — see edResizeSession).
    val r = edResizeSession(EdBox(o.x, o.y, o.w, o.h), o.type == "image", handle, dx, dy)
    return o.copy(x = r.x, y = r.y, w = r.w, h = r.h)
}

@Composable
fun EdObjView(o: EdObj, zoom: Float, selected: Boolean) {
    Box(
        Modifier.offset((o.x * zoom).dp, (o.y * zoom).dp)
            .size((o.w * zoom).dp, (o.h * zoom).dp)
            .graphicsLayer(rotationZ = o.rotation)
    ) {
        when (o.type) {
            "text" -> Text(
                // Empty text shows the hint in grey on the canvas only —
                // it is never burned into the exported PDF (o.text is "").
                if (o.text.isBlank()) "Type here" else o.text,
                color = if (o.text.isBlank()) Color(0xFF94A3B8) else Color(o.color),
                fontSize = (o.fontSize * zoom).sp,
                fontWeight = if (o.bold) FontWeight.Bold else FontWeight.Normal,
                fontFamily = when (o.fontFamily) {
                    "serif" -> FontFamily.Serif
                    "mono" -> FontFamily.Monospace
                    "script" -> FontFamily.Cursive
                    else -> FontFamily.SansSerif
                },
                textAlign = when (o.align) {
                    "center" -> TextAlign.Center
                    "right" -> TextAlign.Right
                    else -> TextAlign.Left
                },
                lineHeight = (o.fontSize * 1.25f * zoom).sp,
                modifier = Modifier.alpha(o.opacity).fillMaxWidth()
            )
            "image" -> {
                val bmp = remember(o.dataUrl) { o.dataUrl?.let { decodeBitmapFromDataUrl(it) } }
                if (bmp != null) Image(bmp, null, Modifier.fillMaxSize().alpha(o.opacity), contentScale = ContentScale.FillBounds)
                else Box(Modifier.fillMaxSize().background(Color(0xFFE2E8F0)))
            }
            "rect" -> Box(
                Modifier.fillMaxSize().then(
                    if (o.fill) Modifier.background(Color(o.color).copy(alpha = o.opacity))
                    else Modifier.border((o.strokeWidth * zoom).dp, Color(o.color).copy(alpha = o.opacity))
                )
            )
            "highlight" -> Box(Modifier.fillMaxSize().background(Color(o.color).copy(alpha = o.opacity)))
            "redact" -> Box(Modifier.fillMaxSize().background(Color.Black))
            "ellipse" -> Canvas(Modifier.fillMaxSize()) {
                val col = Color(o.color).copy(alpha = o.opacity)
                if (o.fill) drawOval(col)
                else drawOval(col, style = Stroke(width = (o.strokeWidth * zoom).dp.toPx()))
            }
            "path" -> Canvas(Modifier.fillMaxSize()) {
                val col = Color(o.color).copy(alpha = o.opacity)
                for (i in 0 until o.points.size - 1) {
                    val a = o.points[i]; val b = o.points[i + 1]
                    if (a.first < 0 || b.first < 0) continue
                    drawLine(col,
                        Offset(a.first * size.width, a.second * size.height),
                        Offset(b.first * size.width, b.second * size.height),
                        strokeWidth = (o.strokeWidth * zoom).dp.toPx())
                }
            }
        }
        if (selected) {
            Box(Modifier.fillMaxSize().border(1.5.dp, PurplePrimary))
            // Rotate handle: a knob floating 30 dp above the top-centre
            // edge, joined by a stem. It lives inside the rotated layer,
            // so it orbits the object exactly where the canvas hit-test
            // (edHandlesRotated, gap 30/zoom points) expects it.
            Box(
                Modifier.offset((o.w * zoom / 2).dp - 0.75.dp, (-22).dp)
                    .size(1.5.dp, 22.dp)
                    .background(PurplePrimary)
            )
            Box(
                Modifier.offset((o.w * zoom / 2).dp - 8.dp, (-38).dp)
                    .size(16.dp)
                    .background(Color.White, RoundedCornerShape(8.dp))
                    .border(1.5.dp, PurplePrimary, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                EdGlyphIcon("rotate", PurplePrimary, size = 10.dp)
            }
            if (o.type != "text") {
                edHandles(o).forEach { hp ->
                    Box(
                        Modifier.offset(((hp.first - o.x) * zoom).dp - 5.dp, ((hp.second - o.y) * zoom).dp - 5.dp)
                            .size(10.dp)
                            .background(Color.White, RoundedCornerShape(3.dp))
                            .border(1.5.dp, PurplePrimary, RoundedCornerShape(3.dp))
                    )
                }
            }
        }
    }
}
