package qrmaster.web.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlinx.browser.window
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.coroutines.launch
import org.jetbrains.skia.Image as SkiaImage
import qrmaster.web.data.CoinWebConfig
import qrmaster.web.data.CoinsApi
import qrmaster.web.data.bool
import qrmaster.web.data.coinErrorMessage
import qrmaster.web.data.EarnApi
import qrmaster.web.data.FirebaseApi
import qrmaster.web.data.lng
import qrmaster.web.data.str
import qrmaster.web.data.applyCoupon
import qrmaster.web.data.applyTask
import qrmaster.web.data.claimAutoTask
import qrmaster.web.data.loadTasks
import qrmaster.web.data.markLinkOpened
import qrmaster.web.data.myRequests
import qrmaster.web.data.submitTaskProof
import qrmaster.web.data.withdraw
import qrmaster.web.data.HistoryItem
import qrmaster.web.data.Profile
import qrmaster.web.data.TaskItem
import qrmaster.web.data.nowMillis
import qrmaster.web.qr.QrCode
import qrmaster.web.qr.QrEcc

/* ---------------- shared helpers ---------------- */

fun floorDivLong(a: Long, b: Long): Long {
    val q = a / b
    return if ((a % b != 0L) && ((a < 0) != (b < 0))) q - 1 else q
}

fun todayIst(): String {
    val ist = nowMillis() + (5 * 60 + 30) * 60000L
    val days = floorDivLong(ist, 86400000L)
    val (y, m, d) = civilFromDays(days)
    return y.toString().padStart(4, '0') + "-" + m.toString().padStart(2, '0') + "-" + d.toString().padStart(2, '0')
}

fun civilFromDays(zIn: Long): Triple<Long, Long, Long> {
    val z = zIn + 719468L
    val era = floorDivLong(z, 146097L)
    val doe = z - era * 146097L
    val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    var y = yoe + era * 400
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = doy - (153 * mp + 2) / 5 + 1
    val m = if (mp < 10) mp + 3 else mp - 9
    if (m <= 2) y += 1
    return Triple(y, m, d)
}

fun fmtDateTime(ms: Long): String {
    if (ms <= 0) return ""
    val ist = ms + (5 * 60 + 30) * 60000L
    val days = floorDivLong(ist, 86400000L)
    val rem = ist - days * 86400000L
    val (y, m, d) = civilFromDays(days)
    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val hh = rem / 3600000L
    val mm = (rem % 3600000L) / 60000L
    val ampm = if (hh < 12) "AM" else "PM"
    val h12 = if (hh % 12 == 0L) 12 else hh % 12
    return "$d ${months[(m - 1).toInt()]} $y, $h12:${mm.toString().padStart(2, '0')} $ampm"
}

fun fmtRupees(paise: Long): String = "₹" + FirebaseApi.fmtPaise(paise)

@Composable
fun PageHeader(icon: IconKind, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(PurplePrimary),
            contentAlignment = Alignment.Center
        ) {
            QrIcon(icon, Color.White, size = 27.dp)
        }
        Spacer(Modifier.width(13.dp))
        Column {
            Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = NavyText)
            Text(subtitle, fontSize = 12.5.sp, color = MutedText)
        }
    }
}

@Composable
fun WhiteCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        content()
    }
}

/** Feature band hone par dikhne wali screen (Admin Panel Feature
 *  Control ke switches): feature ka naam + saaf sandesh. Har band
 *  feature ke liye ek hi aakar — sidebar se pravesh chhupne ke
 *  baad bhi seedha link yahi laata hai. */
@Composable
fun FeatureOffScreen(state: AppState, title: String, icon: IconKind) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp)
    ) {
        PageHeader(icon, title, "")
        Spacer(Modifier.height(16.dp))
        WhiteCard(Modifier.fillMaxWidth().widthIn(max = 820.dp)) {
            Column(
                Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                QrIcon(IconKind.Lock, PurplePrimary, size = 34.dp)
                Spacer(Modifier.height(10.dp))
                Text(
                    "$title is currently turned off",
                    fontSize = 16.sp, fontWeight = FontWeight.Bold, color = NavyText
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    "This feature is paused for a while. Please check back later.",
                    fontSize = 12.5.sp, color = MutedText, textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** Website Maintenance page — Admin Website Control ka
 *  webMaintenanceMode ON ho tab poori site ki jagah yahi dikhta
 *  hai. Sandesh Admin ka likha (webMaintenanceMessage); khaali ho
 *  to default. */
@Composable
fun MaintenanceScreen(state: AppState) {
    val msg = state.featureCfg?.webMaintenanceMessage?.takeIf { it.isNotBlank() }
        ?: "We are upgrading Kitnook to serve you better. Please check back in a little while."
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        QrIcon(IconKind.Gear, PurplePrimary, size = 52.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            "Kitnook is under maintenance",
            fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = NavyText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            msg,
            fontSize = 14.sp, color = MutedText, textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 520.dp)
        )
    }
}

/** Admin custom button ke icon naam -> website ka IconKind. Naam
 *  Admin builder ke preset list se aate hain (app bhi yahi naam
 *  padhega); ajnabi naam par Star. */
fun customIconKind(name: String): IconKind = when (name.lowercase()) {
    "gift" -> IconKind.Gift
    "wallet" -> IconKind.Wallet
    "crown" -> IconKind.Crown
    "task" -> IconKind.Task
    "users" -> IconKind.Users
    "chat" -> IconKind.Chat
    "link" -> IconKind.Share
    "info" -> IconKind.Info
    "help" -> IconKind.Help
    "upload" -> IconKind.Upload
    "download" -> IconKind.Download
    "qr" -> IconKind.Qr
    "pdf" -> IconKind.Pdf
    "image" -> IconKind.Image
    "spin" -> IconKind.Spin
    "calendar" -> IconKind.Calendar
    "phone" -> IconKind.Phone
    "zap" -> IconKind.Zap
    "shield" -> IconKind.Shield
    "book" -> IconKind.Book
    "music" -> IconKind.Music
    "share" -> IconKind.Share
    "home" -> IconKind.Home
    "grid" -> IconKind.Grid
    "bell" -> IconKind.Bell
    "gear" -> IconKind.Gear
    "check" -> IconKind.Check
    "ticket" -> IconKind.Ticket
    "bulb" -> IconKind.Bulb
    "target" -> IconKind.Target
    "card" -> IconKind.Card
    "percent" -> IconKind.Percent
    "calc" -> IconKind.Calc
    else -> IconKind.Star
}

/** Custom button ka action chalana: link = bahari page, route =
 *  website ki jaani-pehchani screen, page = Admin ka likha text page. */
fun openCustomButton(state: AppState, b: qrmaster.web.data.CustomButton) {
    when (b.action) {
        "route" -> when (b.route) {
            "spin" -> state.navigate(Screen.Spin)
            "coins" -> state.navigate(Screen.Coins)
            "wallet" -> state.navigate(Screen.Wallet)
            "tasks" -> state.navigate(Screen.Tasks)
            "bonus" -> state.navigate(Screen.Bonus)
            "invite" -> state.navigate(Screen.Invite)
            "premium" -> state.navigate(Screen.Premium)
            "support" -> state.navigate(Screen.Support)
            "file-share" -> state.navigate(Screen.FileShare)
            "all-tools" -> state.navigate(Screen.AllTools)
            else -> state.navigate(Screen.Dashboard)
        }
        "page" -> state.openCustomPage(b.id)
        else -> if (b.url.isNotBlank()) {
            try { openExternal(b.url) } catch (e: Exception) { }
        }
    }
}

/** Website par dikhne layak custom buttons (enabled + web surface). */
fun webCustomButtons(
    state: AppState, placement: String
): List<qrmaster.web.data.CustomButton> =
    (state.featureCfg?.customButtons ?: emptyList()).filter {
        it.enabled && (it.surface == "web" || it.surface == "both") &&
            (it.placement == placement || it.placement == "both")
    }

/** Admin ke likhe text page ki screen (/p/<id>). Button band ya
 *  gayab ho to saaf "not available" — jhootha page kabhi nahi. */
@Composable
fun CustomPageScreen(state: AppState) {
    val btn = (state.featureCfg?.customButtons ?: emptyList())
        .firstOrNull { it.id == state.customPageId && it.enabled && it.action == "page" }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp)
    ) {
        PageHeader(IconKind.FileText, btn?.title ?: "Page", "")
        Spacer(Modifier.height(16.dp))
        WhiteCard(Modifier.fillMaxWidth().widthIn(max = 820.dp)) {
            Column(Modifier.padding(22.dp)) {
                if (btn == null) {
                    Text(
                        "This page is not available.",
                        fontSize = 14.sp, color = NavyText
                    )
                } else {
                    Text(
                        btn.body.ifBlank { btn.title },
                        fontSize = 14.5.sp, color = NavyText, lineHeight = 21.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ScreenContent(state: AppState) {
    when (state.screen) {
        Screen.Dashboard -> DashboardScreen(state)
        Screen.AllTools -> AllToolsScreen(state)
        Screen.QrGenerator -> QrGeneratorScreen(state)
        Screen.PdfConverter -> PdfConverterScreen(state)
        Screen.Spin -> if (state.featureCfg?.spinEnabled == false) {
            FeatureOffScreen(state, "Spin & Earn", IconKind.Spin)
        } else SpinScreen(state)
        Screen.Wallet -> WalletScreen(state)
        Screen.Coins -> CoinsScreen(state)
        Screen.Tasks -> if (state.featureCfg?.tasksEnabled == false) {
            FeatureOffScreen(state, "Tasks & Earn", IconKind.Task)
        } else TasksScreen(state)
        Screen.Settings -> SettingsScreen(state)
        Screen.Premium -> if (state.featureCfg?.premiumEnabled == false) {
            FeatureOffScreen(state, "Premium", IconKind.Crown)
        } else PremiumScreen(state)
        Screen.Login -> LoginScreen(state)
        Screen.Placeholder -> PlaceholderScreen(state, state.placeholderTitle)
        Screen.Barcode -> BarcodeScreen(state)
        Screen.QrScan -> QrScanScreen(state)
        Screen.ImageTools -> ImageToolsScreen(state)
        Screen.Scanner -> ScannerScreen(state)
        Screen.RemoveBg -> RemoveBgScreen(state)
        Screen.ResizeImage -> ResizeImageScreen(state)
        Screen.AgeCalc -> AgeCalcScreen(state)
        Screen.BmiCalc -> BmiScreen(state)
        Screen.UnitConvert -> UnitScreen(state)
        Screen.CurrencyConvert -> CurrencyScreen(state)
        Screen.PercentCalc -> PercentScreen(state)
        Screen.GstCalc -> GstScreen(state)
        Screen.EmiCalc -> EmiScreen(state)
        Screen.SiCalc -> SiScreen(state)
        Screen.SipCalc -> SipScreen(state)
        Screen.CompressPdf -> CompressPdfScreen(state)
        Screen.CompressImage -> CompressImageScreen(state)
        Screen.CompressKb -> CompressKbScreen(state)
        Screen.SignatureMaker -> SignatureMakerScreen(state)
        Screen.CropRotate -> CropFlipScreen(state)
        Screen.JoinPhotos -> JoinPhotosScreen(state)
        Screen.PhotoEditor -> PhotoEditorScreen(state)
        Screen.PhotoWatermark -> PhotoWatermarkScreen(state)
        Screen.PdfEditor -> PdfEditorScreen(state)
        Screen.PassportPhoto -> PassportPhotoScreen(state)
        Screen.Bonus -> if (state.featureCfg?.bonusEnabled == false) {
            FeatureOffScreen(state, "Bonus Code", IconKind.Gift)
        } else BonusScreen(state)
        Screen.Invite -> if (state.featureCfg?.inviteEnabled == false) {
            FeatureOffScreen(state, "Invite & Earn", IconKind.Users)
        } else InviteScreen(state)
        Screen.History -> HistoryScreen(state)
        Screen.Notifications -> NotificationsScreen(state)
        Screen.Support -> if (state.featureCfg?.supportEnabled == false) {
            FeatureOffScreen(state, "Help & Support", IconKind.Help)
        } else SupportScreen(state)
        Screen.About -> AboutScreen(state)
        Screen.FileShare -> FileShareScreen(state)
        Screen.ZipExtract -> ZipExtractScreen(state)
        Screen.ShareDownload -> ShareDownloadScreen(state)
        Screen.CustomPage -> CustomPageScreen(state)
    }
}

/* ---------------- QR canvas (styled) ---------------- */

@Composable
fun QrCanvas(
    qr: QrCode,
    fg: Color,
    bg: Color?,
    style: PngEncoder.QrStyle,
    logo: ImageBitmap?,
    modifier: Modifier = Modifier,
    multiColor: Boolean = false
) {
    Canvas(modifier) {
        val total = qr.size + 8
        val cell = size.minDimension / total
        val ox = (size.width - cell * total) / 2f
        val oy = (size.height - cell * total) / 2f
        if (bg != null) {
            drawRoundRect(bg, topLeft = Offset(ox, oy), size = Size(cell * total, cell * total), cornerRadius = CornerRadius(10f, 10f))
        } else {
            // transparent: subtle checkerboard
            val chk = cell * 2
            var yy = 0
            while (yy < total / 2 + 1) {
                var xx = 0
                while (xx < total / 2 + 1) {
                    if ((xx + yy) % 2 == 0) {
                        drawRect(
                            Color(0xFFE9E9F2),
                            topLeft = Offset(ox + xx * chk, oy + yy * chk),
                            size = Size(chk, chk)
                        )
                    }
                    xx++
                }
                yy++
            }
        }
        fun isFinder(mx: Int, my: Int) =
            (mx < 9 && my < 9) || (mx >= qr.size - 8 && my < 9) || (mx < 9 && my >= qr.size - 8)
        for (my in 0 until qr.size) {
            for (mx in 0 until qr.size) {
                if (!qr.getModule(mx, my)) continue
                val px = ox + (mx + 4) * cell
                val py = oy + (my + 4) * cell
                val modColor = if (multiColor && !isFinder(mx, my)) {
                    HeroQrPalette[(mx * 31 + my * 17) % HeroQrPalette.size]
                } else fg
                when {
                    style == PngEncoder.QrStyle.SQUARE || isFinder(mx, my) ->
                        drawRect(modColor, topLeft = Offset(px, py), size = Size(cell + 0.6f, cell + 0.6f))
                    style == PngEncoder.QrStyle.DOTS ->
                        drawCircle(modColor, radius = cell * 0.46f, center = Offset(px + cell / 2, py + cell / 2))
                    else ->
                        drawRoundRect(
                            modColor, topLeft = Offset(px, py), size = Size(cell + 0.4f, cell + 0.4f),
                            cornerRadius = CornerRadius(cell * 0.34f, cell * 0.34f)
                        )
                }
            }
        }
        if (logo != null) {
            val ls = cell * total * 0.22f
            val lx = (size.width - ls) / 2f
            val ly = (size.height - ls) / 2f
            drawRoundRect(
                Color.White,
                topLeft = Offset(lx - 6f, ly - 6f),
                size = Size(ls + 12f, ls + 12f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawImage(
                logo,
                dstOffset = IntOffset(lx.toInt(), ly.toInt()),
                dstSize = IntSize(ls.toInt(), ls.toInt())
            )
        }
    }
}

/* ---------------- tool catalogue ---------------- */

data class ToolCardDef(
    val name: String,
    val categoryLabel: String,
    val chip: String,
    val icon: IconKind,
    val color: Color,
    val desc: String = "",
    val action: (AppState) -> Unit
)

fun homeTools(): List<ToolCardDef> = listOf(
    ToolCardDef("QR Generator", "QR Tools", "Productivity", IconKind.Qr, Color(0xFF4338CA)) { it.openQr(QrPreset("Website URL", "Website URL", "")) },
    ToolCardDef("PDF Converter", "PDF Tools", "PDF", IconKind.Pdf, Color(0xFFE11D48)) { it.navigate(Screen.PdfConverter) },
    ToolCardDef("Image Tools", "Edit & Convert", "Productivity", IconKind.Image, Color(0xFF16A34A)) { it.navigate(Screen.ImageTools) },
    ToolCardDef("Document Scanner", "Scan & PDF", "Productivity", IconKind.Scan, Color(0xFF2563EB)) { it.navigate(Screen.Scanner) },
    ToolCardDef("Image to PDF", "PDF Tools", "PDF", IconKind.FileText, Color(0xFF9333EA)) { it.openPdf("Images to PDF") },
    ToolCardDef("Merge PDF", "PDF Tools", "PDF", IconKind.Merge, Color(0xFFDC2626)) { it.openPdf("Merge PDF") },
    ToolCardDef("Compress PDF", "PDF Tools", "PDF", IconKind.Compress, Color(0xFFEA580C)) { it.navigate(Screen.CompressPdf) },
    ToolCardDef("Remove BG", "Photo Tools", "Productivity", IconKind.Star, Color(0xFF7C3AED)) { it.navigate(Screen.RemoveBg) },
    ToolCardDef("Passport Photo", "Photo Tools", "Productivity", IconKind.Users, Color(0xFF0284C7)) { it.navigate(Screen.PassportPhoto) },
    ToolCardDef("File Share", "File Tools", "Productivity", IconKind.Upload, Color(0xFF2563EB)) { it.navigate(Screen.FileShare) },
    ToolCardDef("ZIP Extract", "File Tools", "Productivity", IconKind.FileText, Color(0xFF0F766E)) { it.navigate(Screen.ZipExtract) },
    ToolCardDef("Resize Image", "Photo Tools", "Productivity", IconKind.Edit, Color(0xFF0D9488)) { it.navigate(Screen.ResizeImage) },
    ToolCardDef("Age Calculator", "Calculators", "Calculators", IconKind.Calendar, Color(0xFFDB2777)) { it.navigate(Screen.AgeCalc) },
    ToolCardDef("BMI Calculator", "Calculators & Converters", "Calculators", IconKind.Calc, Color(0xFF0284C7)) { it.navigate(Screen.BmiCalc) },
    ToolCardDef("Unit Converter", "Converters", "Calculators", IconKind.Swap, Color(0xFF65A30D)) { it.navigate(Screen.UnitConvert) },
    ToolCardDef("Currency Converter", "Converters", "Calculators", IconKind.Wallet, Color(0xFFCA8A04)) { it.navigate(Screen.CurrencyConvert) },
    ToolCardDef("Percentage Calculator", "Calculator", "Calculators", IconKind.Percent, Color(0xFFC026D3)) { it.navigate(Screen.PercentCalc) },
    ToolCardDef("GST Calculator", "Calculator", "Calculators", IconKind.Percent, Color(0xFF059669)) { it.navigate(Screen.GstCalc) },
    ToolCardDef("EMI Calculator", "Calculator", "Calculators", IconKind.Calc, Color(0xFF0D9488)) { it.navigate(Screen.EmiCalc) },
    ToolCardDef("Simple Interest Calculator", "Calculator", "Calculators", IconKind.Calc, Color(0xFF0D9488)) { it.navigate(Screen.SiCalc) },
    ToolCardDef("SIP Calculator", "Calculator", "Calculators", IconKind.Calc, Color(0xFF0D9488)) { it.navigate(Screen.SipCalc) }
)

val HeroQrPalette = listOf(
    Color(0xFF2563EB), Color(0xFF2563EB), Color(0xFF0D9488), Color(0xFF4F46E5), Color(0xFF7C3AED)
)

/* ---------------- 1) Home Dashboard (reference) ---------------- */

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(state: AppState) {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(Modifier.height(2.dp)) }
        item { HeroStrip(state) }
        item { WebNoticeBanner(state) }
        item { HomeToolsAndCategories(state) }
        item { AppDownloadCard(state) }
        item { UpdateNoticeCard(state) }
        item { CustomButtonsHomeSection(state) }
        item { SiteFooter() }
        item { Spacer(Modifier.height(10.dp)) }
    }
}

/** Admin Notification composer ki website broadcast (webNotice*):
 *  Home par banner; band (X) karne par usi notice id ke liye dobara
 *  nahi dikhta (localStorage). Channel band (broadcastEnabled=false)
 *  ho to kuch nahi dikhta. */
@Composable
fun WebNoticeBanner(state: AppState) {
    val cfg = state.featureCfg ?: return
    if (!cfg.broadcastEnabled) return
    if (cfg.webNoticeTitle.isBlank() && cfg.webNoticeText.isBlank()) return
    var dismissedId by remember {
        mutableStateOf(
            try { kotlinx.browser.window.localStorage.getItem("qm_notice_dismissed")?.toLongOrNull() ?: 0L }
            catch (e: Exception) { 0L }
        )
    }
    if (cfg.webNoticeId <= dismissedId) return
    WhiteCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QrIcon(IconKind.Bell, Color(0xFFF59E0B), size = 22.dp)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                if (cfg.webNoticeTitle.isNotBlank()) {
                    Text(cfg.webNoticeTitle, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NavyText)
                }
                if (cfg.webNoticeText.isNotBlank()) {
                    Text(cfg.webNoticeText, fontSize = 12.5.sp, color = MutedText)
                }
                if (cfg.webNoticeLink.isNotBlank()) {
                    Text(
                        "Open →",
                        fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = PurplePrimary,
                        modifier = Modifier.clickable {
                            try { openExternal(cfg.webNoticeLink) } catch (e: Exception) { }
                        }.padding(top = 4.dp)
                    )
                }
            }
            Text(
                "✕",
                fontSize = 15.sp, color = MutedText,
                modifier = Modifier.clickable {
                    dismissedId = cfg.webNoticeId
                    try {
                        kotlinx.browser.window.localStorage.setItem("qm_notice_dismissed", cfg.webNoticeId.toString())
                    } catch (e: Exception) { }
                }.padding(6.dp)
            )
        }
    }
}

/** Update Control (Admin) ki notice — App download card ke neeche
 *  tabhi dikhti hai jab Admin ne text likha ho. */
@Composable
fun UpdateNoticeCard(state: AppState) {
    val cfg = state.featureCfg ?: return
    if (cfg.appUpdateNoticeText.isBlank() && cfg.appUpdateNoticeTitle.isBlank()) return
    WhiteCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QrIcon(IconKind.Zap, Color(0xFF7C3AED), size = 22.dp)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                if (cfg.appUpdateNoticeTitle.isNotBlank()) {
                    Text(cfg.appUpdateNoticeTitle, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NavyText)
                }
                if (cfg.appUpdateNoticeText.isNotBlank()) {
                    Text(cfg.appUpdateNoticeText, fontSize = 12.5.sp, color = MutedText)
                }
            }
        }
    }
}

/** Admin custom buttons — Home placement wale, website surface. */
@Composable
fun CustomButtonsHomeSection(state: AppState) {
    val buttons = webCustomButtons(state, "home")
    if (buttons.isEmpty()) return
    Column {
        Text("Quick Links", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = NavyText)
        Spacer(Modifier.height(11.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            buttons.forEach { b ->
                PopularToolCard(
                    PopTool(
                        b.title,
                        when (b.action) {
                            "page" -> "Tap to read"
                            "route" -> "Tap to open"
                            else -> "Tap to open link"
                        },
                        customIconKind(b.icon), Color(0xFF2563EB)
                    ) { openCustomButton(it, b) },
                    Modifier.fillMaxWidth()
                ) { openCustomButton(state, b) }
            }
        }
    }
}

private data class PopTool(
    val name: String, val desc: String, val icon: IconKind, val color: Color,
    val target: (AppState) -> Unit
)

@Composable
private fun SectionHeaderRow(title: String, onViewAll: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = NavyText)
        Spacer(Modifier.weight(1f))
        Text(
            "View All \u2192",
            fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PurplePrimary,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onViewAll() }
                .padding(horizontal = 6.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun PopularToolsSection(state: AppState) {
    val popular = listOf(
        PopTool("PDF Editor", "Edit, annotate & manage PDF files", IconKind.Edit, Color(0xFF7C3AED)) { it.navigate(Screen.PdfEditor) },
        PopTool("PDF Compress", "Reduce PDF file size without quality loss", IconKind.Compress, Color(0xFFEA580C)) { it.navigate(Screen.CompressPdf) },
        PopTool("Image Compress", "Compress images (JPG, PNG, WebP)", IconKind.Compress, Color(0xFFC2410C)) { it.navigate(Screen.CompressImage) },
        PopTool("QR Generator", "Create custom QR codes", IconKind.Qr, Color(0xFF4338CA)) { it.openQr(QrPreset("Website URL", "Website URL", "")) }
    )
    Column {
        SectionHeaderRow("Popular Tools") { state.toolsChip = "All Tools"; state.navigate(Screen.AllTools) }
        Spacer(Modifier.height(11.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cols = when { maxWidth >= 1020.dp -> 4; maxWidth >= 600.dp -> 2; else -> 1 }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                popular.chunked(cols).forEach { rowTools ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        rowTools.forEach { t -> PopularToolCard(t, Modifier.weight(1f)) { t.target(state) } }
                        repeat(cols - rowTools.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PopularToolCard(t: PopTool, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(78.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(t.color),
            contentAlignment = Alignment.Center
        ) { QrIcon(t.icon, Color.White, size = 24.dp) }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(t.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = NavyText, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(t.desc, fontSize = 11.5.sp, color = MutedText, maxLines = 2, lineHeight = 14.sp)
        }
    }
}

private data class CatDef(
    val name: String, val chipKey: String, val icon: IconKind, val color: Color, val count: Int
)

@Composable
private fun ToolCategoriesSection(state: AppState) {
    val cats = listOf(
        CatDef("PDF Tools", "PDF Tools", IconKind.Pdf, Color(0xFFE11D48), pdfCatalog().size),
        CatDef("Image Tools", "Image Tools", IconKind.Image, Color(0xFF9333EA), imageCatalog().size),
        CatDef("QR & Barcode", "QR Tools", IconKind.Barcode, Color(0xFF2563EB), qrCatalog().size),
        CatDef("Converters", "Converters", IconKind.Swap, Color(0xFF16A34A), converterCatalog().size)
    )
    Column {
        SectionHeaderRow("All Tools by Category") { state.toolsChip = "All Tools"; state.navigate(Screen.AllTools) }
        Spacer(Modifier.height(11.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cols = when { maxWidth >= 1020.dp -> 4; maxWidth >= 600.dp -> 2; else -> 1 }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                cats.chunked(cols).forEach { rowCats ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        rowCats.forEach { c ->
                            CategoryCard(c, Modifier.weight(1f)) {
                                state.toolsChip = c.chipKey
                                state.navigate(Screen.AllTools)
                            }
                        }
                        repeat(cols - rowCats.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(c: CatDef, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(78.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(c.color),
            contentAlignment = Alignment.Center
        ) { QrIcon(c.icon, Color.White, size = 24.dp) }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(c.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = NavyText, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text("${c.count} Tools", fontSize = 11.5.sp, color = MutedText)
        }
        Text("\u203A", fontSize = 22.sp, color = MutedText)
    }
}

/**
 * "Get the Android App" card on Home. Version + download target come
 * live from the public version feed (AppState.loadAppRelease): while
 * loading the button shows a spinner, on failure it falls back to
 * the same-domain APK path (/app/Kitnook.apk).
 */
@Composable
fun AppDownloadCard(state: AppState) {
    val rel = state.appRelease
    val failed = state.appReleaseFailed
    val loading = rel == null && !failed
    BoxWithConstraints(
        Modifier.fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF0D3380), Color(0xFF1D4ED8))
                )
            )
    ) {
        val wide = maxWidth >= 680.dp
        if (wide) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(13.dp))
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) { QrIcon(IconKind.Download, Color.White, size = 26.dp) }
                Spacer(Modifier.width(15.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Get the Kitnook Android App",
                        color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.5.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Every tool from this website \u2014 plus Spin & Earn, Tasks and your Wallet \u2014 in one app on your phone.",
                        color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2
                    )
                }
                Spacer(Modifier.width(15.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        when {
                            rel != null -> "Version ${rel.versionName}"
                            failed -> "Version details unavailable"
                            else -> "Checking latest version\u2026"
                        },
                        color = Color.White.copy(alpha = 0.85f), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(7.dp))
                    AppDownloadButton(state, loading, rel != null, failed, Modifier)
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) { QrIcon(IconKind.Download, Color.White, size = 24.dp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Get the Kitnook Android App",
                            color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp
                        )
                        Text(
                            when {
                                rel != null -> "Version ${rel.versionName} (Build ${rel.versionCode}) \u2022 Latest release"
                                failed -> "Latest version details are unavailable right now"
                                else -> "Checking for the latest version\u2026"
                            },
                            color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Every tool from this website \u2014 plus Spin & Earn, Tasks and your Wallet \u2014 in one app on your phone.",
                    color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp, lineHeight = 16.sp
                )
                Spacer(Modifier.height(11.dp))
                AppDownloadButton(state, loading, rel != null, failed, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun AppDownloadButton(state: AppState, loading: Boolean, hasRelease: Boolean, failed: Boolean, modifier: Modifier) {
    Box(
        modifier.height(42.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Color.White)
            .clickable(enabled = !loading) { downloadAppAction(state) }
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(15.dp), color = PurplePrimary, strokeWidth = 2.dp)
            } else {
                QrIcon(IconKind.Download, PurplePrimary, size = 17.dp)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                when {
                    hasRelease -> "Download APK"
                    failed -> "Download APK"
                    else -> "Please wait\u2026"
                },
                color = PurplePrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp
            )
        }
    }
}

@Composable
fun HomeToolCard(t: ToolCardDef, onClick: () -> Unit) {
    Column(
        Modifier.width(216.dp).height(138.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onClick() }
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)).background(t.color),
            contentAlignment = Alignment.Center
        ) {
            QrIcon(t.icon, Color.White, size = 25.dp)
        }
        Spacer(Modifier.height(10.dp))
        Text(t.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = NavyText, maxLines = 1)
        Text(t.categoryLabel, fontSize = 12.sp, color = MutedText, maxLines = 1)
    }
}

@Composable
fun HeroBanner(state: AppState) {
    var heroQuery by remember { mutableStateOf("") }
    val heroQr = remember {
        try { QrCode.encodeText("https://kitnook.xyz/", QrEcc.MEDIUM) }
        catch (e: Exception) { null }
    }
    BoxWithConstraints(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFFD7E7FF), Color(0xFFE6E1FF), Color(0xFFDACFFF))
                )
            )
    ) {
        val wide = maxWidth >= 700.dp
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1.5f)) {
                Text("Everything You Need,", fontSize = 31.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF141433), lineHeight = 36.sp)
                Text("One Nook.", fontSize = 31.sp, fontWeight = FontWeight.ExtraBold, color = PurplePrimary, lineHeight = 36.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Create QR Codes, Edit Photos, Manage PDFs and Access Powerful Tools in One Platform.",
                    fontSize = 13.sp, color = Color(0xFF55516E), lineHeight = 18.sp
                )
                Spacer(Modifier.height(16.dp))
                // In-hero search (reference)
                Row(
                    Modifier.fillMaxWidth().widthIn(max = 470.dp).height(46.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White)
                        .clickable { state.applySearch(heroQuery) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QrIcon(IconKind.Search, MutedText, size = 18.dp)
                    Spacer(Modifier.width(10.dp))
                    androidx.compose.foundation.text.BasicTextField(
                        value = heroQuery,
                        onValueChange = { heroQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = NavyText, fontSize = 13.sp),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            imeAction = androidx.compose.ui.text.input.ImeAction.Search
                        ),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                            onSearch = { state.applySearch(heroQuery) }
                        ),
                        decorationBox = { inner ->
                            Box {
                                if (heroQuery.isEmpty()) {
                                    Text("Search for tools... (e.g., QR, PDF converter, calculator)", color = MutedText, fontSize = 12.5.sp, maxLines = 1)
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (wide) {
                Box(Modifier.weight(1f).height(208.dp), contentAlignment = Alignment.Center) {
                    // saturated blue-purple glow behind the illustration (reference)
                    Box(
                        Modifier.size(330.dp).clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0x8C7C9CFF), Color(0x4D38BDF8), Color(0x006D28D9))
                                )
                            )
                    )
                    // glowing platform
                    Box(
                        Modifier.width(300.dp).height(58.dp).offset(y = 66.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0x805B8CFF), Color(0x006D28D9))
                                )
                            )
                    )
                    // floating chips
                    FloatingChip(IconKind.Image, Color(0xFF16A34A), Modifier.align(Alignment.TopStart).offset(x = 30.dp, y = 10.dp))
                    FloatingChip(IconKind.Play, Color(0xFF2563EB), Modifier.align(Alignment.TopEnd).offset(x = (-16).dp, y = 2.dp))
                    FloatingChip(IconKind.Pdf, Color(0xFFE11D48), Modifier.align(Alignment.BottomEnd).offset(x = (-26).dp, y = (-10).dp))
                    FloatingChip(IconKind.Music, Color(0xFF9333EA), Modifier.align(Alignment.BottomStart).offset(x = 48.dp, y = (-4).dp))
                    // QR card — large, tilted, multicolour modules (reference illustration)
                    Box(
                        Modifier.rotate(-6f).width(178.dp).height(178.dp)
                            .shadow(14.dp, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(11.dp)
                    ) {
                        if (heroQr != null) {
                            QrCanvas(
                                heroQr, Color(0xFF312E81), Color.White, PngEncoder.QrStyle.SQUARE, null,
                                Modifier.fillMaxSize(), multiColor = true
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingChip(icon: IconKind, color: Color, modifier: Modifier) {
    Box(
        modifier.size(46.dp)
            .shadow(7.dp, RoundedCornerShape(13.dp))
            .clip(RoundedCornerShape(13.dp))
            .background(Color.White.copy(alpha = 0.96f)),
        contentAlignment = Alignment.Center
    ) {
        QrIcon(icon, color, size = 24.dp)
    }
}


/* ---------------- Home (approved design: one screen) ---------------- */

@Composable
fun HeroStrip(state: AppState) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF0D3380), Color(0xFF1D4ED8))))
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 760.dp) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1.05f)) { HeroHeadline() }
                    Spacer(Modifier.width(28.dp))
                    Column(Modifier.weight(1f)) { HeroSearch(state) }
                }
            } else {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
                    HeroHeadline()
                    Spacer(Modifier.height(12.dp))
                    HeroSearch(state)
                }
            }
        }
    }
}

@Composable
private fun HeroHeadline() {
    Text(
        buildAnnotatedString {
            append("All-in-One ")
            withStyle(SpanStyle(color = Color(0xFF9CC2FF))) { append("Online Tools") }
        },
        fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, lineHeight = 34.sp
    )
    Spacer(Modifier.height(6.dp))
    Text(
        "PDF, Photo, QR, Calculators, File Share and ${totalToolCount()} useful tools — free, fast and easy. Most tools work without sign-up, right on your device.",
        fontSize = 13.5.sp, color = Color(0xFFC7D8FB), lineHeight = 19.sp
    )
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun HeroSearch(state: AppState) {
    var q by remember { mutableStateOf("") }
    Row(
        Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp))
            .background(Color.White).padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        QrIcon(IconKind.Search, MutedText, size = 18.dp)
        Spacer(Modifier.width(9.dp))
        androidx.compose.foundation.text.BasicTextField(
            value = q,
            onValueChange = { q = it },
            singleLine = true,
            textStyle = TextStyle(color = NavyText, fontSize = 13.sp),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                imeAction = androidx.compose.ui.text.input.ImeAction.Search
            ),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                onSearch = { state.applySearch(q) }
            ),
            decorationBox = { inner ->
                Box {
                    if (q.isEmpty()) {
                        Text(
                            "Search tools… (e.g. Merge PDF, QR Code, Passport Photo)",
                            color = MutedText, fontSize = 12.5.sp, maxLines = 1
                        )
                    }
                    inner()
                }
            },
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(PurplePrimary)
                .clickable { state.applySearch(q) }.padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) { Text("Search", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
    }
    Spacer(Modifier.height(9.dp))
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        listOf("Start without sign-up", "Phone & computer", "100% Secure").forEach { label ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                QrIcon(IconKind.Check, Color(0xFF34D399), size = 14.dp)
                Spacer(Modifier.width(5.dp))
                Text(label, fontSize = 12.sp, color = Color(0xFFC7D8FB), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun HomeToolsAndCategories(state: AppState) {
    val popular = listOf(
        PopTool("PDF Tools", "Merge, Split, Compress, Scan to Text and more", IconKind.Pdf, Color(0xFFE11D48)) {
            it.toolsChip = "PDF Tools"; it.navigate(Screen.AllTools)
        },
        PopTool("Image Tools", "Passport photo, Resize, Remove BG, Compress", IconKind.Image, Color(0xFF16A34A)) {
            it.toolsChip = "Image Tools"; it.navigate(Screen.AllTools)
        },
        PopTool("QR Tools", "Create & scan QR codes, barcodes too", IconKind.Qr, Color(0xFF7C3AED)) {
            it.toolsChip = "QR Tools"; it.navigate(Screen.AllTools)
        },
        PopTool("Passport Photo", "Create passport size photos (all countries)", IconKind.Person, Color(0xFF0284C7)) {
            it.navigate(Screen.PassportPhoto)
        },
        PopTool("Merge PDF", "Combine many PDFs into one file", IconKind.Merge, Color(0xFFDC2626)) {
            it.openPdf("Merge PDF")
        },
        PopTool("File Share", "5 GB free — link, QR and a 6-letter code", IconKind.Share, Color(0xFF2563EB)) {
            it.navigate(Screen.FileShare)
        },
        PopTool("Spin & Earn", "Spin daily and earn coins", IconKind.Spin, Color(0xFFDB2777)) {
            it.navigate(Screen.Spin)
        },
        PopTool("QR Generator", "Link, UPI, Wi-Fi, WhatsApp and more", IconKind.Qr, Color(0xFF4338CA)) {
            it.openQr(QrPreset("Website URL", "Website URL", ""))
        },
        PopTool("Premium", "10 GB share, 5 spins daily, free credits", IconKind.Crown, Color(0xFFF59E0B)) {
            it.navigate(Screen.Premium)
        }
    )
    val cats = listOf(
        CatDef("QR & Barcode", "QR Tools", IconKind.Qr, Color(0xFF7C3AED), qrCatalog().size),
        CatDef("PDF Tools", "PDF Tools", IconKind.Pdf, Color(0xFFE11D48), pdfCatalog().size),
        CatDef("Image Tools", "Image Tools", IconKind.Image, Color(0xFF16A34A), imageCatalog().size),
        CatDef("Converters & Calculators", "Converters", IconKind.Calc, Color(0xFFEA580C), converterCatalog().size),
        CatDef("File Tools", "More", IconKind.Share, Color(0xFF2563EB), visibleFileTools(state).size),
        CatDef("Earn & Rewards", "More", IconKind.Gift, Color(0xFFDB2777), visibleEarnTools(state).size)
    )
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 1000.dp) {
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1.85f)) {
                    SectionHeaderRow("Popular Tools") {
                        state.toolsChip = "All Tools"; state.navigate(Screen.AllTools)
                    }
                    Spacer(Modifier.height(11.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        popular.chunked(3).forEach { rowTools ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                rowTools.forEach { t -> HomePopCard(t, Modifier.weight(1f)) { t.target(state) } }
                                repeat(3 - rowTools.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    SectionHeaderRow("Tool Categories") {
                        state.toolsChip = "All Tools"; state.navigate(Screen.AllTools)
                    }
                    Spacer(Modifier.height(11.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        cats.forEach { c ->
                            HomeCategoryRow(c, Modifier.fillMaxWidth()) {
                                state.toolsChip = c.chipKey
                                state.navigate(Screen.AllTools)
                            }
                        }
                    }
                }
            }
        } else {
            Column {
                SectionHeaderRow("Popular Tools") {
                    state.toolsChip = "All Tools"; state.navigate(Screen.AllTools)
                }
                Spacer(Modifier.height(11.dp))
                val cols = if (this@BoxWithConstraints.maxWidth >= 600.dp) 2 else 1
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    popular.chunked(cols).forEach { rowTools ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowTools.forEach { t -> HomePopCard(t, Modifier.weight(1f)) { t.target(state) } }
                            repeat(cols - rowTools.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                SectionHeaderRow("Tool Categories") {
                    state.toolsChip = "All Tools"; state.navigate(Screen.AllTools)
                }
                Spacer(Modifier.height(11.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cats.forEach { c ->
                        HomeCategoryRow(c, Modifier.fillMaxWidth()) {
                            state.toolsChip = c.chipKey
                            state.navigate(Screen.AllTools)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomePopCard(t: PopTool, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(104.dp)
            .shadow(4.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(t.color),
            contentAlignment = Alignment.Center
        ) { QrIcon(t.icon, Color.White, size = 26.dp) }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(t.name, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(t.desc, fontSize = 11.5.sp, color = MutedText, maxLines = 3, lineHeight = 14.sp)
        }
        Text("›", fontSize = 20.sp, color = MutedText)
    }
}

@Composable
private fun HomeCategoryRow(c: CatDef, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(60.dp)
            .shadow(4.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(c.color),
            contentAlignment = Alignment.Center
        ) { QrIcon(c.icon, Color.White, size = 26.dp) }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(c.name, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = NavyText, maxLines = 1)
            Text("${c.count} Tools", fontSize = 11.5.sp, color = MutedText)
        }
        Text("›", fontSize = 20.sp, color = MutedText)
    }
}

/* ---------------- 2) All Tools (reference) ---------------- */

/* The tool catalogue, shared by the All Tools page (sections)
   and the Home page (Popular Tools + category counts). */
fun qrCatalog(): List<ToolCardDef> = listOf(
        ToolCardDef("QR Generator", "", "QR Tools", IconKind.Qr, Color(0xFF4338CA), desc = "Create custom QR codes instantly") { it.openQr(QrPreset("Website URL", "Website URL", "")) },
        ToolCardDef("QR Scanner", "", "QR Tools", IconKind.Scan, Color(0xFF0891B2), desc = "Scan and read QR codes") { it.navigate(Screen.QrScan) },
        ToolCardDef("Barcode Generator", "", "QR Tools", IconKind.Barcode, Color(0xFF334155), desc = "Create barcodes in seconds") { it.navigate(Screen.Barcode) }
    )
fun pdfCatalog(): List<ToolCardDef> = listOf(
        ToolCardDef("PDF Editor", "", "PDF Tools", IconKind.Edit, Color(0xFF7C3AED), desc = "Edit, annotate and manage PDF files") { it.navigate(Screen.PdfEditor) },
        ToolCardDef("Merge PDF", "", "PDF Tools", IconKind.Merge, Color(0xFFDC2626), desc = "Combine many PDFs into one") { it.openPdf("Merge PDF") },
        ToolCardDef("Split PDF", "", "PDF Tools", IconKind.FileText, Color(0xFF7C3AED), desc = "Split a PDF into separate files") { it.openPdf("Split PDF") },
        ToolCardDef("Compress PDF", "", "PDF Tools", IconKind.Compress, Color(0xFFEA580C), desc = "Reduce PDF file size without quality loss") { it.navigate(Screen.CompressPdf) },
        ToolCardDef("Rotate PDF", "", "PDF Tools", IconKind.Swap, Color(0xFF0891B2), desc = "Rotate PDF pages the right way") { it.openPdf("Rotate PDF") },
        ToolCardDef("Watermark PDF", "", "PDF Tools", IconKind.Star, Color(0xFF9333EA), desc = "Add a text watermark to pages") { it.openPdf("Watermark") },
        ToolCardDef("Page Numbers", "", "PDF Tools", IconKind.FileText, Color(0xFF2563EB), desc = "Add page numbers to your PDF") { it.openPdf("Page Numbers") },
        ToolCardDef("Sign PDF", "", "PDF Tools", IconKind.Edit, Color(0xFFD97706), desc = "Sign a PDF with your signature") { it.openPdf("Sign PDF") },
        ToolCardDef("N-Up Print", "", "PDF Tools", IconKind.Grid, Color(0xFF059669), desc = "Fit 2 or 4 pages on one A4 sheet — save paper") { it.openPdf("N-Up Print") },
        ToolCardDef("Mask PDF", "", "PDF Tools", IconKind.EyeOff, Color(0xFF111827), desc = "Hide Aadhaar / PAN numbers behind a black box before sharing") { it.openPdf("Mask PDF") },
        ToolCardDef("Organize PDF", "", "PDF Tools", IconKind.Swap, Color(0xFF0D9488), desc = "Reorder or delete pages in a PDF") { it.openPdf("Organize PDF") },
        ToolCardDef("PDF Metadata", "", "PDF Tools", IconKind.Info, Color(0xFF64748B), desc = "View and edit PDF details") { it.openPdf("PDF Metadata") },
        ToolCardDef("PDF to Text", "", "PDF Tools", IconKind.FileText, Color(0xFF0F766E), desc = "Pull the text out of a PDF as a plain .txt file") { it.openPdf("PDF to Text") },
        ToolCardDef("Extract Images", "", "PDF Tools", IconKind.Image, Color(0xFFB45309), desc = "Pull the photos and pictures out of a PDF — photo, signature, logo") { it.openPdf("Extract Images") },
        ToolCardDef("Grayscale PDF", "", "PDF Tools", IconKind.Image, Color(0xFF374151), desc = "Turn a colour PDF black & white for cheap printing") { it.openPdf("Grayscale PDF") },
        ToolCardDef("Resize PDF", "", "PDF Tools", IconKind.FileText, Color(0xFF0369A1), desc = "Change every page to A4, A5, Letter or Legal size") { it.openPdf("Resize PDF") },
        ToolCardDef("Header & Footer", "", "PDF Tools", IconKind.FileText, Color(0xFF155E75), desc = "Add your shop or office name to every page") { it.openPdf("Header & Footer") },
        ToolCardDef("PDF to Word", "", "PDF Tools", IconKind.FileText, Color(0xFF1E40AF), desc = "Turn a PDF's text into an editable Word file") { it.openPdf("PDF to Word") },
        ToolCardDef("PDF to Excel", "", "PDF Tools", IconKind.FileText, Color(0xFF217346), desc = "Turn a PDF's tables and text into an editable Excel spreadsheet") { it.openPdf("PDF to Excel") },
        ToolCardDef("PDF to PowerPoint", "", "PDF Tools", IconKind.FileText, Color(0xFFD24726), desc = "Turn a PDF into editable slides — one slide per page") { it.openPdf("PDF to PowerPoint") },
        ToolCardDef("Word to PDF", "", "PDF Tools", IconKind.FileText, Color(0xFF2B579A), desc = "Turn a Word document into a PDF — ready to upload or print") { it.openPdf("Word to PDF") },
        ToolCardDef("Excel to PDF", "", "PDF Tools", IconKind.Grid, Color(0xFF217346), desc = "Turn an Excel spreadsheet into a PDF — ready to upload or print") { it.openPdf("Excel to PDF") },
        ToolCardDef("PowerPoint to PDF", "", "PDF Tools", IconKind.FileText, Color(0xFFD24726), desc = "Turn a PowerPoint presentation into a PDF — ready to upload or print") { it.openPdf("PowerPoint to PDF") },
        ToolCardDef("Crop PDF", "", "PDF Tools", IconKind.FileText, Color(0xFF0E7490), desc = "Trim white margins off PDF pages before printing") { it.openPdf("Crop PDF") },
        ToolCardDef("Scan to Text", "", "PDF Tools", IconKind.Scan, Color(0xFF0F766E), desc = "Read printed text from a scanned PDF or photo — no retyping") { it.openPdf("Scan to Text") },
        ToolCardDef("Unlock PDF", "", "PDF Tools", IconKind.Lock, Color(0xFFB45309), desc = "Remove the password from a PDF you can open") { it.openPdf("Unlock PDF") },
        ToolCardDef("Protect PDF", "", "PDF Tools", IconKind.Shield, Color(0xFF991B1B), desc = "Lock a PDF with a password before sharing it") { it.openPdf("Protect PDF") },
    )
fun imageCatalog(): List<ToolCardDef> = listOf(
        ToolCardDef("Document Scanner", "", "Image Tools", IconKind.Scan, Color(0xFF2563EB), desc = "Scan documents with your camera") { it.navigate(Screen.Scanner) },
        ToolCardDef("Compress Image", "", "Image Tools", IconKind.Compress, Color(0xFFEA580C), desc = "Reduce image size without quality loss") { it.navigate(Screen.CompressImage) },
        ToolCardDef("Compress to KB", "", "Image Tools", IconKind.Compress, Color(0xFF9D174D), desc = "Shrink a photo to an exact size in KB") { it.navigate(Screen.CompressKb) },
        ToolCardDef("Signature Maker", "", "Image Tools", IconKind.Edit, Color(0xFF1D4ED8), desc = "Make a clean signature from a photo") { it.navigate(Screen.SignatureMaker) },
        ToolCardDef("Crop & Flip", "", "Image Tools", IconKind.Swap, Color(0xFF0891B2), desc = "Crop, rotate and flip photos") { it.navigate(Screen.CropRotate) },
        ToolCardDef("Join Photos", "", "Image Tools", IconKind.Grid, Color(0xFF059669), desc = "Combine photos into one image") { it.navigate(Screen.JoinPhotos) },
        ToolCardDef("Photo Editor", "", "Image Tools", IconKind.Star, Color(0xFFDB2777), desc = "Filters, text and quick edits") { it.navigate(Screen.PhotoEditor) },
        ToolCardDef("Photo Watermark", "", "Image Tools", IconKind.FileText, Color(0xFF7C3AED), desc = "Add your name or logo to photos") { it.navigate(Screen.PhotoWatermark) },
        ToolCardDef("Remove BG", "", "Image Tools", IconKind.Star, Color(0xFF9333EA), desc = "Remove a photo background in one tap") { it.navigate(Screen.RemoveBg) },
        ToolCardDef("Passport Photo", "", "Image Tools", IconKind.Users, Color(0xFF0284C7), desc = "Make passport-size photos at home") { it.navigate(Screen.PassportPhoto) },
        ToolCardDef("Resize Image", "", "Image Tools", IconKind.Edit, Color(0xFF0D9488), desc = "Resize photos to exact pixels or inches") { it.navigate(Screen.ResizeImage) },
        ToolCardDef("Image to PDF", "", "Image Tools", IconKind.FileText, Color(0xFFDB2777), desc = "Turn photos into a single PDF") { it.openPdf("Images to PDF") }
    )
fun converterCatalog(): List<ToolCardDef> = listOf(
        ToolCardDef("Age Calculator", "", "Converters", IconKind.Calendar, Color(0xFFDB2777), desc = "Find your exact age in seconds") { it.navigate(Screen.AgeCalc) },
        ToolCardDef("BMI Calculator", "", "Converters", IconKind.Calc, Color(0xFF0284C7), desc = "Check your Body Mass Index") { it.navigate(Screen.BmiCalc) },
        ToolCardDef("Unit Converter", "", "Converters", IconKind.Swap, Color(0xFF65A30D), desc = "Convert between different units") { it.navigate(Screen.UnitConvert) },
        ToolCardDef("Currency Converter", "", "Converters", IconKind.Wallet, Color(0xFFCA8A04), desc = "Convert one currency to another") { it.navigate(Screen.CurrencyConvert) },
        ToolCardDef("Percentage Calculator", "", "Converters", IconKind.Percent, Color(0xFFC026D3), desc = "Calculate percentages in one tap") { it.navigate(Screen.PercentCalc) },
        ToolCardDef("GST Calculator", "", "Converters", IconKind.Percent, Color(0xFF059669), desc = "Add or remove GST — CGST + SGST split in seconds") { it.navigate(Screen.GstCalc) },
        ToolCardDef("EMI Calculator", "", "Converters", IconKind.Calc, Color(0xFF0D9488), desc = "Work out your loan EMI — monthly payment, interest and total") { it.navigate(Screen.EmiCalc) },
        ToolCardDef("Simple Interest Calculator", "", "Converters", IconKind.Calc, Color(0xFF0D9488), desc = "Work out udhaar interest — monthly interest, total interest and total to repay") { it.navigate(Screen.SiCalc) },
        ToolCardDef("SIP Calculator", "", "Converters", IconKind.Calc, Color(0xFF0D9488), desc = "Plan your monthly SIP — maturity value, invested amount and gains") { it.navigate(Screen.SipCalc) }
    )
fun fileCatalog(): List<ToolCardDef> = listOf(
        ToolCardDef("File Share", "", "More", IconKind.Upload, Color(0xFF2563EB), desc = "Send any file up to 5 GB free (10 GB Premium) with a link + QR") { it.navigate(Screen.FileShare) },
        ToolCardDef("ZIP Extract", "", "More", IconKind.FileText, Color(0xFF0F766E), desc = "Open a ZIP and download the files inside — right in your browser") { it.navigate(Screen.ZipExtract) },
    )
fun earnCatalog(): List<ToolCardDef> = listOf(
        ToolCardDef("Tasks & Earn", "", "More", IconKind.Task, Color(0xFFD97706), desc = "Complete tasks and earn rewards") { it.navigate(Screen.Tasks) },
        ToolCardDef("Spin & Earn", "", "More", IconKind.Spin, Color(0xFF7C3AED), desc = "Spin the wheel and win daily") { it.navigate(Screen.Spin) },
        ToolCardDef("Bonus Code", "", "More", IconKind.Gift, Color(0xFFDB2777), desc = "Redeem a bonus code for rewards") { it.navigate(Screen.Bonus) }
    )


/** Earn cards apne-apne Feature Control switch se band hote hain —
 *  All Tools, Home ke counts aur mega panel teeno yahi list use
 *  karte hain taaki pravesh har jagah ek saath band ho. */
fun visibleEarnTools(state: AppState): List<ToolCardDef> = earnCatalog().filter { t ->
    when (t.name) {
        "Tasks & Earn" -> state.featureCfg?.tasksEnabled != false
        "Coins" -> state.coinEnabled != false
        "Bonus Code" -> state.featureCfg?.bonusEnabled != false
        "Spin & Earn" -> state.featureCfg?.spinEnabled != false
        else -> true
    }
}

/** File Share switch band ho to File Share card har listing se
 *  gayab; ZIP Extract us switch se bandha NAHI hai — wo hamesha
 *  dikhta hai. */
fun visibleFileTools(state: AppState): List<ToolCardDef> =
    if (state.fileShareEnabled == false)
        fileCatalog().filter { it.name != "File Share" } else fileCatalog()

/** Mega panel ki 6 category columns (top bar wala All Tools panel). */
data class MegaCategory(
    val name: String, val chipKey: String, val icon: IconKind, val color: Color,
    val tools: List<ToolCardDef>
)

fun megaCategories(state: AppState): List<MegaCategory> = listOf(
    MegaCategory("QR & Barcode", "QR Tools", IconKind.Qr, Color(0xFF7C3AED), qrCatalog()),
    MegaCategory("PDF Tools", "PDF Tools", IconKind.Pdf, Color(0xFFE11D48), pdfCatalog()),
    MegaCategory("Image Tools", "Image Tools", IconKind.Image, Color(0xFF16A34A), imageCatalog()),
    MegaCategory("Converters & Calculators", "Converters", IconKind.Calc, Color(0xFFEA580C), converterCatalog()),
    MegaCategory("File Tools", "More", IconKind.Share, Color(0xFF2563EB), visibleFileTools(state)),
    MegaCategory("Earn & Rewards", "More", IconKind.Gift, Color(0xFFDB2777), visibleEarnTools(state))
)

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AllToolsScreen(state: AppState) {
    var chip by remember { mutableStateOf(state.toolsChip) }
    var query by remember { mutableStateOf(state.searchQuery) }
    LaunchedEffect(state.toolsChip) { if (chip != state.toolsChip) chip = state.toolsChip }
    // (filter key, label shown, icon) — keys stay stable, labels are display text.
    val tabs = listOf(
        Triple("All Tools", "All Tools", IconKind.Grid),
        Triple("PDF Tools", "PDF Tools", IconKind.Pdf),
        Triple("Image Tools", "Image Tools", IconKind.Image),
        Triple("QR Tools", "QR & Barcode", IconKind.Barcode),
        Triple("Converters", "Converters", IconKind.Swap),
        Triple("More", "More", IconKind.Gift)
    )

    data class SectionDef(val title: String, val chipKey: String, val tools: List<ToolCardDef>)

    val qrTools = qrCatalog()
    val pdfTools = pdfCatalog()
    val imageTools = imageCatalog()
    val converters = converterCatalog()
    val earnTools = visibleEarnTools(state)
    val fileTools = visibleFileTools(state)
    // Admin custom buttons — All Tools placement wale.
    val customTools = webCustomButtons(state, "tools").map { b ->
        ToolCardDef(
            b.title, "", "More", customIconKind(b.icon), Color(0xFF2563EB),
            desc = when (b.action) {
                "page" -> "Tap to read"
                "route" -> "Tap to open"
                else -> "Tap to open link"
            }
        ) { st -> openCustomButton(st, b) }
    }
    val sections = listOf(
        SectionDef("QR & Barcode Tools", "QR Tools", qrTools),
        SectionDef("PDF Tools", "PDF Tools", pdfTools),
        SectionDef("Image Tools", "Image Tools", imageTools),
        SectionDef("Converters & Calculators", "Converters", converters),
        SectionDef("File Tools", "More", fileTools),
        SectionDef("Earn & Rewards", "More", earnTools),
        SectionDef("Quick Links", "More", customTools)
    )
    val anyVisible = sections
        .filter { chip == "All Tools" || chip == "More" || it.chipKey == chip }
        .any { sec -> sec.tools.any { query.isBlank() || it.name.contains(query, ignoreCase = true) } }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item { Spacer(Modifier.height(2.dp)) }
        item {
            Column(
                Modifier.fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("All Tools", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = NavyText)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Every Kitnook tool in one place — big app-style cards grouped by category, each with its own logo. Search by name or pick a category.",
                            fontSize = 13.sp, color = MutedText
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(PurplePrimary),
                        contentAlignment = Alignment.Center
                    ) { QrIcon(IconKind.Grid, Color.White, size = 27.dp) }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search for tools... (e.g., QR, PDF, compress, convert)", fontSize = 13.sp) },
                    leadingIcon = { QrIcon(IconKind.Search, MutedText, size = 19.dp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        disabledContainerColor = Color.White,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp)
                )
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEach { (key, label, icon) ->
                    FilterChip(
                        selected = chip == key,
                        onClick = { chip = key; state.toolsChip = key },
                        label = { Text(label, fontSize = 12.5.sp) },
                        leadingIcon = { QrIcon(icon, if (chip == key) Color.White else PurplePrimary, size = 15.dp) },
                        shape = RoundedCornerShape(20.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PurplePrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
        if (!anyVisible) {
            item {
                Text(
                    "No tools found for \"$query\" — try another search.",
                    fontSize = 13.5.sp, color = MutedText
                )
            }
        }
        sections.filter { chip == "All Tools" || chip == "More" || it.chipKey == chip }.forEach { sec ->
            val visible = sec.tools.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
            if (visible.isNotEmpty()) {
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(sec.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = NavyText)
                        Spacer(Modifier.width(8.dp))
                        Text("${sec.tools.size} Tools", fontSize = 12.sp, color = MutedText)
                        Spacer(Modifier.weight(1f))
                        if (chip == "All Tools" && query.isBlank()) {
                            Text(
                                "View All \u2192",
                                fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = PurplePrimary,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                    .clickable { chip = sec.chipKey; state.toolsChip = sec.chipKey }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(13.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        visible.forEach { t -> AllToolCard(t) { t.action(state) } }
                    }
                }
            }
        }
        item { SiteFooter() }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AllToolCard(t: ToolCardDef, onClick: () -> Unit) {
    var hovered by remember { mutableStateOf(false) }
    Column(
        Modifier.width(216.dp).height(158.dp)
            .shadow(if (hovered) 10.dp else 4.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        t.color.copy(alpha = if (hovered) 0.16f else 0.09f),
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .border(1.dp, t.color.copy(alpha = 0.20f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .onPointerEvent(PointerEventType.Enter) { hovered = true }
            .onPointerEvent(PointerEventType.Exit) { hovered = false }
            .padding(14.dp)
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(t.color),
            contentAlignment = Alignment.Center
        ) { QrIcon(t.icon, Color.White, size = 24.dp) }
        Spacer(Modifier.height(10.dp))
        Text(t.name, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = NavyText, maxLines = 1)
        if (t.desc.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(t.desc, fontSize = 11.5.sp, color = MutedText, maxLines = 2, lineHeight = 14.5.sp)
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(t.color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) { Text("\u2192", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = t.color) }
        }
    }
}

/* ---------------- 3) QR Generator (reference, fully functional) ---------------- */

data class QrTypeDef(val label: String, val fieldLabel: String, val template: String)

val QrTypes = listOf(
    QrTypeDef("Website URL", "Website URL", ""),
    QrTypeDef("Plain Text", "Your Text", ""),
    QrTypeDef("UPI Payment", "UPI ID", "upi://pay?pa=&pn="),
    QrTypeDef("Wi-Fi", "Wi-Fi Name (SSID)", "WIFI:T:WPA;S:;P:;;"),
    QrTypeDef("WhatsApp", "WhatsApp Number", "https://wa.me/"),
    QrTypeDef("Phone Number", "Phone Number", "tel:+91"),
    QrTypeDef("Email", "Email Address", "mailto:")
)

val QrColorOptions = listOf(
    Color(0xFF2563EB), Color(0xFF2563EB), Color(0xFF16A34A),
    Color(0xFFEA580C), Color(0xFFDC2626), Color(0xFF111111),
    Color(0xFFFFFFFF)
)

@OptIn(ExperimentalEncodingApi::class)
@Composable
fun QrGeneratorScreen(state: AppState) {
    val scope = rememberCoroutineScope()
    var typeIndex by remember { mutableStateOf(0) }
    var content by remember { mutableStateOf("") }
    var colorIndex by remember { mutableStateOf(0) }
    var transparentBg by remember { mutableStateOf(false) }
    var styleIndex by remember { mutableStateOf(0) }
    var logoBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var logoName by remember { mutableStateOf("") }
    var typeMenuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(state.qrPreset) {
        val p = state.qrPreset ?: return@LaunchedEffect
        val idx = QrTypes.indexOfFirst { it.label == p.typeLabel }
        if (idx >= 0) typeIndex = idx
        content = p.initialContent
    }

    val styles = listOf(PngEncoder.QrStyle.SQUARE, PngEncoder.QrStyle.ROUNDED, PngEncoder.QrStyle.DOTS)
    val styleNames = listOf("Square", "Rounded", "Dots")
    val ecl = if (logoBitmap != null) QrEcc.HIGH else QrEcc.QUARTILE
    val qrResult = remember(content, ecl) {
        if (content.isBlank()) null
        else try { Result.success(QrCode.encodeText(content, ecl)) } catch (e: Exception) { Result.failure(e) }
    }
    val qr = qrResult?.getOrNull()
    val fgColor = QrColorOptions[colorIndex]
    // A white QR on a white background downloads as a blank white square
    // (invisible, unscannable). The background switches to black
    // automatically so a white QR stays visible and scannable, in the
    // preview and in the downloaded PNG.
    val bgColor: Color? = when {
        transparentBg -> null
        fgColor == Color.White -> Color(0xFF111111)
        else -> Color.White
    }
    val bgArgb: Int? = bgColor?.let { c ->
        (0xFF shl 24) or ((c.red * 255).toInt() shl 16) or
            ((c.green * 255).toInt() shl 8) or (c.blue * 255).toInt()
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(Modifier.height(2.dp)) }
        item { PageHeader(IconKind.Qr, "QR Generator", "Create a custom QR code for any purpose.") }
        item {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val settingsCard: @Composable () -> Unit = {
                    WhiteCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                            Text("QR Type", fontSize = 12.5.sp, color = MutedText, fontWeight = FontWeight.Medium)
                            Box {
                                Row(
                                    Modifier.fillMaxWidth().height(46.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                        .clickable { typeMenuOpen = true }
                                        .padding(horizontal = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(QrTypes[typeIndex].label, fontSize = 13.5.sp, color = NavyText, modifier = Modifier.weight(1f))
                                    Text("▾", color = MutedText, fontSize = 15.sp)
                                }
                                DropdownMenu(expanded = typeMenuOpen, onDismissRequest = { typeMenuOpen = false }) {
                                    QrTypes.forEachIndexed { i, t ->
                                        DropdownMenuItem(
                                            text = { Text(t.label) },
                                            onClick = {
                                                typeIndex = i
                                                content = t.template
                                                typeMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                            Text(QrTypes[typeIndex].fieldLabel, fontSize = 12.5.sp, color = MutedText, fontWeight = FontWeight.Medium)
                            OutlinedTextField(
                                value = content,
                                onValueChange = { content = it },
                                placeholder = { Text("https://example.com", color = MutedText) },
                                singleLine = false,
                                minLines = 1,
                                maxLines = 3,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Customization", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
                            Text("QR Color", fontSize = 12.5.sp, color = MutedText)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                QrColorOptions.forEachIndexed { i, c ->
                                    Box(
                                        Modifier.size(26.dp).clip(CircleShape).background(c)
                                            .border(
                                                if (colorIndex == i) 2.5.dp else 1.dp,
                                                if (colorIndex == i) NavyText else Color(0xFFD8D4E8),
                                                CircleShape
                                            )
                                            .clickable { colorIndex = i }
                                    )
                                }
                            }
                            if (fgColor == Color.White && !transparentBg) {
                                Text(
                                    "White QR needs a dark background to scan — the background switches to black automatically.",
                                    fontSize = 11.5.sp, color = Color(0xFFDC2626)
                                )
                            }
                            Text("Background", fontSize = 12.5.sp, color = MutedText)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = !transparentBg, onClick = { transparentBg = false })
                                Text("White", fontSize = 13.sp)
                                Spacer(Modifier.width(14.dp))
                                RadioButton(selected = transparentBg, onClick = { transparentBg = true })
                                Text("Transparent", fontSize = 13.sp)
                            }
                            Text("Logo (Optional)", fontSize = 12.5.sp, color = MutedText)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val id = pickFile("image/*", true)
                                            var tries = 0
                                            var result = ""
                                            while (tries < 150) {
                                                delay(200)
                                                result = pollPickedFile(id)
                                                if (result.isNotEmpty()) break
                                                tries++
                                            }
                                            if (result.isNotEmpty() && result != "CANCELLED") {
                                                val parts = result.split("|", limit = 3)
                                                logoName = parts.getOrNull(0) ?: ""
                                                val dataUrl = parts.getOrNull(2) ?: ""
                                                val b64 = dataUrl.substringAfter(",", "")
                                                if (b64.isNotEmpty()) {
                                                    try {
                                                        val bytes = Base64.decode(b64)
                                                        logoBitmap = SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
                                                        state.toast("Logo added")
                                                    } catch (e: Exception) {
                                                        state.toast("Could not read that image")
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(9.dp)
                                ) {
                                    QrIcon(IconKind.Image, PurplePrimary, size = 16.dp)
                                    Spacer(Modifier.width(7.dp))
                                    Text("Upload Logo", fontSize = 12.5.sp)
                                }
                                if (logoBitmap != null) {
                                    Spacer(Modifier.width(10.dp))
                                    Text(logoName.take(18), fontSize = 12.sp, color = MutedText, maxLines = 1)
                                    TextButton(onClick = { logoBitmap = null; logoName = "" }) {
                                        Text("Remove", fontSize = 12.sp)
                                    }
                                }
                            }
                            Text("QR Style", fontSize = 12.5.sp, color = MutedText)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                styleNames.forEachIndexed { i, n ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            Modifier.size(46.dp).clip(RoundedCornerShape(9.dp))
                                                .background(Color.White)
                                                .border(
                                                    if (styleIndex == i) 2.dp else 1.dp,
                                                    if (styleIndex == i) PurplePrimary else MaterialTheme.colorScheme.outline,
                                                    RoundedCornerShape(9.dp)
                                                )
                                                .clickable { styleIndex = i }
                                                .padding(7.dp)
                                        ) {
                                            Canvas(Modifier.fillMaxSize()) {
                                                val cell = size.minDimension / 5
                                                for (yy in 0 until 5) {
                                                    for (xx in 0 until 5) {
                                                        if ((xx * 7 + yy * 13) % 3 != 0) {
                                                            when (styles[i]) {
                                                                PngEncoder.QrStyle.SQUARE ->
                                                                    drawRect(Color(0xFF333355), Offset(xx * cell, yy * cell), Size(cell, cell))
                                                                PngEncoder.QrStyle.DOTS ->
                                                                    drawCircle(Color(0xFF333355), cell * 0.42f, Offset(xx * cell + cell / 2, yy * cell + cell / 2))
                                                                else ->
                                                                    drawRoundRect(Color(0xFF333355), Offset(xx * cell, yy * cell), Size(cell, cell), CornerRadius(cell * 0.35f, cell * 0.35f))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        Text(n, fontSize = 10.5.sp, color = MutedText)
                                    }
                                }
                            }
                        }
                    }
                }
                val previewCard: @Composable () -> Unit = {
                    WhiteCard(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("QR Preview", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText, modifier = Modifier.fillMaxWidth())
                            when {
                                content.isBlank() -> {
                                    Box(
                                        Modifier.size(230.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF3F2FA)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Type something to\ngenerate your QR", color = MutedText, textAlign = TextAlign.Center, fontSize = 13.sp)
                                    }
                                }
                                qr != null -> {
                                    Box(Modifier.size(230.dp)) {
                                        QrCanvas(
                                            qr, fgColor,
                                            bgColor,
                                            styles[styleIndex], logoBitmap,
                                            Modifier.fillMaxSize()
                                        )
                                    }
                                    Text("Kitnook", fontSize = 12.sp, color = MutedText)
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                try {
                                                    val fgArgb = (0xFF shl 24) or
                                                        ((fgColor.red * 255).toInt() shl 16) or
                                                        ((fgColor.green * 255).toInt() shl 8) or
                                                        (fgColor.blue * 255).toInt()
                                                    val png = PngEncoder.encodeQrStyled(
                                                        qr, 1024, fgArgb,
                                                        bgArgb,
                                                        styles[styleIndex]
                                                    )
                                                    downloadPngBase64("kitnook-qr.png", Base64.encode(png))
                                                    state.logActivity("QR downloaded — ${content.take(24)}")
                                                    recordHistory("QR Generator", "QR code downloaded", content.take(48))
                                                    state.toast("QR downloaded")
                                                } catch (e: Exception) {
                                                    state.toast("Download failed — please try again")
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(11.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                        modifier = Modifier.fillMaxWidth().height(44.dp)
                                    ) {
                                        Text("Download QR", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val r = shareText(content)
                                                state.toast(when (r) {
                                                    "copy" -> "Content copied to clipboard"
                                                    "share" -> "Share opened"
                                                    else -> "Sharing didn't work — use Copy content instead"
                                                })
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            QrIcon(IconKind.Share, PurplePrimary, size = 15.dp)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Share", fontSize = 12.5.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { printPage() },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            QrIcon(IconKind.Printer, PurplePrimary, size = 15.dp)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Print", fontSize = 12.5.sp)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val ok = copyTextToClipboard(content)
                                            state.toast(if (ok) "Copied to clipboard" else "Copy didn't work — please copy it manually")
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().height(44.dp)
                                    ) { Text("Copy content", fontWeight = FontWeight.SemiBold) }
                                }
                                else -> {
                                    Text(
                                        "This content is too long for a QR code. Please shorten it.",
                                        color = MaterialTheme.colorScheme.error, fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
                if (maxWidth >= 900.dp) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Box(Modifier.weight(1.3f)) { settingsCard() }
                        Box(Modifier.weight(1f)) { previewCard() }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        settingsCard()
                        previewCard()
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

/** Converts a Skia image to a Compose ImageBitmap. */
fun SkiaImage.toComposeImageBitmap(): ImageBitmap =
    org.jetbrains.skia.Bitmap.makeFromImage(this).asComposeImageBitmap()

/* ---------------- 4) PDF Converter (workspace — real pdf-lib tools) ---------------- */

private suspend fun ensurePdfLibsReady(): String? {
    loadPdfLibs()
    var tries = 0
    var status = pdfLibStatus()
    while (status != "ready" && tries < 120) {
        if (status.startsWith("error")) return status.removePrefix("error:")
        delay(300)
        tries++
        status = pdfLibStatus()
    }
    return if (status == "ready") null else "The PDF engine is still loading. Try again in a moment."
}

/**
 * Same wait loop for the OCR (Tesseract.js) engine. First use downloads
 * the reader + language data (~10 MB), so this can take a while on a
 * slow connection — the 36-second cap matches the download, not just
 * the script tag.
 */
private suspend fun ensureOcrLibReady(): String? {
    loadOcrLib()
    var tries = 0
    var status = ocrLibStatus()
    while (status != "ready" && tries < 120) {
        if (status.startsWith("error")) return status.removePrefix("error:")
        delay(300)
        tries++
        status = ocrLibStatus()
    }
    return if (status == "ready") null else "The text reader is still loading. Try again in a moment."
}

/** Minimal JSON string escaping for hand-built op arguments. */
private fun pdfJsonEsc(s: String): String =
    s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r")

private fun parsePageRange(input: String, total: Int): List<Int> {
    val out = mutableSetOf<Int>()
    for (part in input.split(",")) {
        val p = part.trim()
        if (p.isEmpty()) continue
        if (p.contains("-")) {
            val a = p.substringBefore("-").trim().toIntOrNull() ?: continue
            val b = p.substringAfter("-").trim().toIntOrNull() ?: continue
            for (n in minOf(a, b)..maxOf(a, b)) if (n in 1..total) out.add(n)
        } else {
            val n = p.toIntOrNull() ?: continue
            if (n in 1..total) out.add(n)
        }
    }
    return out.toList().sorted()
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PdfConverterScreen(state: AppState) {
    val scope = rememberCoroutineScope()
    var selectedTool by remember { mutableStateOf(state.pdfTool) }
    var files by remember { mutableStateOf<List<WebFile>>(emptyList()) }
    var pageRange by remember { mutableStateOf("") }
    var angle by remember { mutableStateOf(90) }
    // N-Up Print tool state: pages packed onto each A4 sheet (2 or 4).
    var nupPerSheet by remember { mutableStateOf(2) }
    // Resize PDF tool state: target sheet size name.
    var resizeSize by remember { mutableStateOf("A4") }
    // Header & Footer tool state: top / bottom line for every page.
    var hfHeader by remember { mutableStateOf("") }
    var hfFooter by remember { mutableStateOf("") }
    // Organize PDF tool state: the page order (1-based); pages missing
    // from the list are deleted from the downloaded PDF.
    var orgOrder by remember { mutableStateOf<List<Int>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var resultB64 by remember { mutableStateOf<String?>(null) }
    var resultName by remember { mutableStateOf("output.pdf") }
    var resultMime by remember { mutableStateOf("application/pdf") }
    // Plain-text result (PDF to Text only): shown so the user can copy the
    // extracted text straight into a form instead of downloading a file.
    var resultText by remember { mutableStateOf<String?>(null) }
    var pageImages by remember { mutableStateOf<List<String>>(emptyList()) }
    // Extract Images result: (file name, data URL, "page N · W×H") per
    // picture found inside the PDF, at its original resolution.
    var extractedImages by remember { mutableStateOf<List<Triple<String, String, String>>>(emptyList()) }
    var extractedBitmaps by remember { mutableStateOf<Map<Int, ImageBitmap>>(emptyMap()) }
    var pageBitmaps by remember { mutableStateOf<Map<Int, ImageBitmap>>(emptyMap()) }
    var pageCount by remember { mutableStateOf<Int?>(null) }
    // True when the loaded PDF is password-locked (has an /Encrypt entry):
    // most tools cannot work on it until it is unlocked.
    var pdfLocked by remember { mutableStateOf(false) }
    // Watermark tool state
    var wmText by remember { mutableStateOf("") }
    var wmOpacity by remember { mutableStateOf(0.16f) }
    var wmColor by remember { mutableStateOf("#7C3AED") }
    // Page Numbers tool state
    var pnPosition by remember { mutableStateOf("bottom-centre") }
    var pnStyle by remember { mutableStateOf("plain") }
    var pnStart by remember { mutableStateOf("1") }
    // PDF Metadata tool state
    var metaTitle by remember { mutableStateOf("") }
    var metaAuthor by remember { mutableStateOf("") }
    var metaSubject by remember { mutableStateOf("") }
    var metaKeywords by remember { mutableStateOf("") }
    var metaCreator by remember { mutableStateOf("") }
    var metaProducer by remember { mutableStateOf("") }
    var metaLoaded by remember { mutableStateOf(false) }
    // Sign PDF tool state
    var signFiles by remember { mutableStateOf<List<WebFile>>(emptyList()) }
    var signName by remember { mutableStateOf("") }
    var signPages by remember { mutableStateOf("last") }
    var signPosition by remember { mutableStateOf("bottom-right") }
    var signWidth by remember { mutableStateOf(150) }
    // Unlock PDF tool state: the password is kept only while this tool
    // is open and cleared on tool switch (see LaunchedEffect below).
    var unlockPassword by remember { mutableStateOf("") }
    // Protect PDF tool state: the new password (typed twice so a typo
    // cannot lock the user out of their own file) is kept only while
    // this tool is open and cleared on tool switch.
    var protectPassword by remember { mutableStateOf("") }
    var protectConfirm by remember { mutableStateOf("") }
    // Scan to Text tool state: 'eng' reads English print, 'hin' reads
    // Hindi (Devanagari) mixed with English.
    var ocrLang by remember { mutableStateOf("eng") }
    // Mask PDF tool state: black boxes per page (1-based page -> boxes in
    // DISPLAYED page points, origin top-left — the same coordinates the
    // PDF Editor's export burns as opaque rectangles). The current page
    // is rendered with the editor's renderPage op. Boxes are drawn by
    // dragging across the page image, moved by dragging, and resized by
    // dragging a corner of the selected box; the original two-tap flow
    // (tap one corner, then the opposite) still works for a plain tap.
    // One unified pointer handler (the PDF editor's pattern) hit-tests
    // manually and consumes the gesture, so the scrolling page cannot
    // swallow the drag the way a plain detectDragGestures was.
    var maskPage by remember { mutableStateOf(1) }
    var maskTotal by remember { mutableStateOf<Int?>(null) }
    var maskBoxes by remember { mutableStateOf<Map<Int, List<List<Float>>>>(emptyMap()) }
    var maskBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var maskPageW by remember { mutableStateOf(0f) }
    var maskPageH by remember { mutableStateOf(0f) }
    var maskLoading by remember { mutableStateOf(false) }
    var maskDisp by remember { mutableStateOf(IntSize.Zero) }
    var maskCorner by remember { mutableStateOf<List<Float>?>(null) }
    var maskSelected by remember { mutableStateOf<Int?>(null) }
    var maskDragRect by remember { mutableStateOf<List<Float>?>(null) }
    // Undo history for the Mask editor: a snapshot of (all pages' boxes,
    // the page it belongs to, the selection) taken BEFORE each committed
    // change — a box drawn, deleted, cleared, moved or resized. Undo
    // restores the newest snapshot. Capped so a long masking session
    // cannot grow it without bound.
    var maskHistory by remember { mutableStateOf<List<Triple<Map<Int, List<List<Float>>>, Int, Int?>>>(emptyList()) }

    // Crop PDF tool state: one keep-box per page in DISPLAYED page
    // points, origin top-left (the Mask preview's coordinates). The
    // JS auto-trim op returns bottom-left PDF points, so boxes are
    // flipped on the way in and back on the way out.
    var cropPage by remember { mutableStateOf(1) }
    var cropTotal by remember { mutableStateOf<Int?>(null) }
    var cropBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var cropPageW by remember { mutableStateOf(0f) }
    var cropPageH by remember { mutableStateOf(0f) }
    var cropLoading by remember { mutableStateOf(false) }
    var cropBoxes by remember { mutableStateOf<Map<Int, List<Float>>>(emptyMap()) }
    var cropSizes by remember { mutableStateOf<Map<Int, Pair<Float, Float>>>(emptyMap()) }
    var cropMode by remember { mutableStateOf("auto") }
    var cropScope by remember { mutableStateOf("all") }
    var cropAnalysed by remember { mutableStateOf(false) }
    var cropBusy by remember { mutableStateOf(false) }
    var cropMarginTop by remember { mutableStateOf("") }
    var cropMarginBottom by remember { mutableStateOf("") }
    var cropMarginLeft by remember { mutableStateOf("") }
    var cropMarginRight by remember { mutableStateOf("") }

    fun renderCropPage(page: Int) {
        val f = files.firstOrNull() ?: return
        scope.launch {
            if (ensurePdfLibsReady() != null) return@launch
            val b64 = loadFileBase64(f.id) ?: return@launch
            cropLoading = true; cropBitmap = null
            val res = pdfCall("renderPage", "{\"pdf\":\"$b64\",\"page\":$page,\"scale\":1.6}", 120_000)
            cropLoading = false
            if (res != null && res.asyncOk() && cropPage == page) {
                cropBitmap = res.asyncStr("image").let { decodeBitmapFromDataUrl(it) }
                cropPageW = res.asyncStr("pw").toFloatOrNull() ?: 0f
                cropPageH = res.asyncStr("ph").toFloatOrNull() ?: 0f
                cropTotal = res.asyncStr("pages").toIntOrNull()
            } else if (res != null && !res.asyncOk()) errorText = res.asyncError()
        }
    }

    // Auto-trim: ask the JS op for the content box of every page, then
    // show it on the preview so the user sees what will be kept.
    fun analyseCrop() {
        val f = files.firstOrNull() ?: return
        scope.launch {
            if (ensurePdfLibsReady() != null) return@launch
            val b64 = loadFileBase64(f.id) ?: return@launch
            cropBusy = true
            val res = pdfCall("cropPdfAuto", "{\"pdf\":\"$b64\",\"pad\":6}", 300_000)
            cropBusy = false
            if (res == null) { errorText = "Auto-trim timed out. Try a smaller file."; return@launch }
            if (!res.asyncOk()) { errorText = res.asyncError(); return@launch }
            val boxes = mutableMapOf<Int, List<Float>>()
            val sizes = mutableMapOf<Int, Pair<Float, Float>>()
            (res["boxes"] as? JsonArray)?.forEach { el ->
                val o = el.jsonObject
                val p = o["page"]?.jsonPrimitive?.content?.toIntOrNull() ?: return@forEach
                val x = o["x"]?.jsonPrimitive?.content?.toDoubleOrNull()?.toFloat() ?: return@forEach
                val y = o["y"]?.jsonPrimitive?.content?.toDoubleOrNull()?.toFloat() ?: return@forEach
                val w = o["w"]?.jsonPrimitive?.content?.toDoubleOrNull()?.toFloat() ?: return@forEach
                val h = o["h"]?.jsonPrimitive?.content?.toDoubleOrNull()?.toFloat() ?: return@forEach
                boxes[p] = listOf(x, y, w, h)
            }
            (res["sizes"] as? JsonArray)?.forEachIndexed { idx, el ->
                val o = el.jsonObject
                val w = o["w"]?.jsonPrimitive?.content?.toDoubleOrNull()?.toFloat() ?: return@forEachIndexed
                val h = o["h"]?.jsonPrimitive?.content?.toDoubleOrNull()?.toFloat() ?: return@forEachIndexed
                sizes[idx + 1] = w to h
            }
            // Flip bottom-left PDF points to top-left preview points.
            val flipped = boxes.mapValues { (p, b) ->
                val ph = sizes[p]?.second ?: cropPageH
                listOf(b[0], ph - b[1] - b[3], b[2], b[3])
            }
            cropBoxes = flipped
            cropSizes = sizes
            cropAnalysed = true
            statusText = "Content edges found on ${flipped.size} page(s) — the blue box on the preview is what will be kept. Tap Download Cropped PDF to download."
        }
    }

    fun renderMaskPage(page: Int) {
        val f = files.firstOrNull() ?: return
        scope.launch {
            if (ensurePdfLibsReady() != null) return@launch
            val b64 = loadFileBase64(f.id) ?: return@launch
            maskLoading = true; maskBitmap = null
            val res = pdfCall("renderPage", "{\"pdf\":\"$b64\",\"page\":$page,\"scale\":1.6}", 120_000)
            maskLoading = false
            if (res != null && res.asyncOk() && maskPage == page) {
                maskBitmap = res.asyncStr("image").let { decodeBitmapFromDataUrl(it) }
                maskPageW = res.asyncStr("pw").toFloatOrNull() ?: 0f
                maskPageH = res.asyncStr("ph").toFloatOrNull() ?: 0f
                maskTotal = res.asyncStr("pages").toIntOrNull()
            } else if (res != null && !res.asyncOk()) errorText = res.asyncError()
        }
    }

    LaunchedEffect(state.pdfTool) {
        if (state.pdfTool == "Compress PDF") {
            state.navigate(Screen.CompressPdf)
        } else if (state.pdfTool in listOf("Merge PDF", "Split PDF", "Rotate PDF", "PDF to Images", "Images to PDF", "Watermark", "Page Numbers", "PDF Metadata", "N-Up Print", "Organize PDF", "Sign PDF", "PDF to Word", "PDF to Excel", "PDF to PowerPoint", "Word to PDF", "Excel to PDF", "PowerPoint to PDF", "Crop PDF", "PDF to Text", "Extract Images", "Grayscale PDF", "Resize PDF", "Header & Footer", "Scan to Text", "Unlock PDF", "Protect PDF", "Mask PDF")) {
            selectedTool = state.pdfTool
        } else {
            selectedTool = "Merge PDF"
        }
    }
    LaunchedEffect(selectedTool) {
        files = emptyList()
        signFiles = emptyList()
        unlockPassword = ""
        protectPassword = ""
        protectConfirm = ""
        resultB64 = null; pageImages = emptyList(); pageCount = null; pdfLocked = false
        extractedImages = emptyList(); extractedBitmaps = emptyMap()
        resultMime = "application/pdf"
        resultText = null
        statusText = null; errorText = null
        orgOrder = emptyList()
        maskBoxes = emptyMap(); maskPage = 1; maskTotal = null
        maskBitmap = null; maskPageW = 0f; maskPageH = 0f
        maskCorner = null; maskSelected = null; maskDragRect = null
        maskHistory = emptyList()
        cropBoxes = emptyMap(); cropPage = 1; cropTotal = null
        cropBitmap = null; cropPageW = 0f; cropPageH = 0f
        cropAnalysed = false; cropMode = "auto"; cropScope = "all"
        cropMarginTop = ""; cropMarginBottom = ""; cropMarginLeft = ""; cropMarginRight = ""
    }
    // Mask PDF: a newly loaded file starts with no boxes, on page 1.
    LaunchedEffect(files.firstOrNull()?.id, selectedTool) {
        if (selectedTool == "Mask PDF" && files.isNotEmpty()) {
            maskBoxes = emptyMap(); maskPage = 1; maskTotal = null
            maskCorner = null; maskSelected = null; maskDragRect = null
            maskHistory = emptyList()
            renderMaskPage(1)
        }
    }
    // Crop PDF: a newly loaded file starts with no boxes, on page 1.
    LaunchedEffect(files.firstOrNull()?.id, selectedTool) {
        if (selectedTool == "Crop PDF" && files.isNotEmpty()) {
            cropBoxes = emptyMap(); cropPage = 1; cropTotal = null
            cropAnalysed = false
            renderCropPage(1)
        }
    }

    val toolSpec = if (selectedTool == "Images to PDF") IMAGE_SPEC
        else if (selectedTool == "Scan to Text") OCR_SPEC
        else if (selectedTool == "Word to PDF") WORD_SPEC
        else if (selectedTool == "Excel to PDF") EXCEL_SPEC
        else if (selectedTool == "PowerPoint to PDF") PPTX_SPEC else PDF_SPEC
    val multi = selectedTool == "Merge PDF" || selectedTool == "Images to PDF"

    fun runOp(op: String, args: String, onOk: (JsonObject) -> Unit) {
        busy = true; errorText = null; statusText = null
        scope.launch {
            val libErr = ensurePdfLibsReady()
            if (libErr != null) { busy = false; errorText = libErr; return@launch }
            if (op.startsWith("ocr")) {
                val ocrErr = ensureOcrLibReady()
                if (ocrErr != null) { busy = false; errorText = ocrErr; return@launch }
            }
            val res = pdfCall(op, args, 300_000)
            busy = false
            when {
                res == null -> errorText = "Processing timed out. Try a smaller file."
                res.asyncOk() -> onOk(res)
                else -> errorText = res.asyncError()
            }
        }
    }

    fun loadFirstPdfCount() {
        val f = files.firstOrNull() ?: return
        scope.launch {
            if (ensurePdfLibsReady() != null) return@launch
            val b64 = loadFileBase64(f.id) ?: return@launch
            val res = pdfCall("count", "{\"pdf\":\"$b64\"}", 60_000)
            if (res != null && res.asyncOk()) {
                pageCount = res.asyncStr("pages").toIntOrNull()
                pdfLocked = res.asyncStr("encrypted") == "true"
            }
        }
    }
    LaunchedEffect(files.firstOrNull()?.id, selectedTool) {
        pageCount = null
        pdfLocked = false
        if (selectedTool != "Images to PDF" && selectedTool != "Word to PDF" && selectedTool != "Excel to PDF" && selectedTool != "PowerPoint to PDF" && files.isNotEmpty()) loadFirstPdfCount()
    }
    // Organize PDF: a newly loaded file starts in its natural page order.
    LaunchedEffect(pageCount) {
        if (pageCount != null) orgOrder = (1..pageCount!!).toList()
    }
    // PDF Metadata: read the file's current metadata into the form.
    LaunchedEffect(files.firstOrNull()?.id, selectedTool) {
        if (selectedTool == "PDF Metadata") {
            metaLoaded = false
            val f = files.firstOrNull() ?: return@LaunchedEffect
            if (ensurePdfLibsReady() != null) return@LaunchedEffect
            val b64 = loadFileBase64(f.id) ?: return@LaunchedEffect
            val res = pdfCall("pdfMeta", "{\"pdf\":\"$b64\"}", 60_000)
            if (res != null && res.asyncOk()) {
                metaTitle = res.asyncStr("title")
                metaAuthor = res.asyncStr("author")
                metaSubject = res.asyncStr("subject")
                metaKeywords = res.asyncStr("keywords")
                metaCreator = res.asyncStr("creator")
                metaProducer = res.asyncStr("producer")
                metaLoaded = true
            }
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(Modifier.height(2.dp)) }
        item { PageHeader(IconKind.Pdf, "PDF Converter", "Convert, edit and manage your PDF files — everything runs in your browser.") }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(
                    Triple("PDF Editor", IconKind.Edit, Color(0xFF7C3AED)),
                    Triple("Merge PDF", IconKind.Merge, Color(0xFFDC2626)),
                    Triple("Split PDF", IconKind.FileText, Color(0xFF7C3AED)),
                    Triple("Compress PDF", IconKind.Compress, Color(0xFFEA580C)),
                    Triple("Rotate PDF", IconKind.Swap, Color(0xFF0891B2)),
                    Triple("PDF to Images", IconKind.Image, Color(0xFF2563EB)),
                    Triple("Images to PDF", IconKind.Pdf, Color(0xFFDB2777)),
                    Triple("Watermark", IconKind.Star, Color(0xFF9333EA)),
                    Triple("Page Numbers", IconKind.FileText, Color(0xFF2563EB)),
                    Triple("N-Up Print", IconKind.Grid, Color(0xFF059669)),
                    Triple("Mask PDF", IconKind.EyeOff, Color(0xFF111827)),
                    Triple("Organize PDF", IconKind.Swap, Color(0xFF0D9488)),
                    Triple("Sign PDF", IconKind.Edit, Color(0xFFD97706)),
                    Triple("PDF Metadata", IconKind.Info, Color(0xFF64748B)),
                    Triple("PDF to Word", IconKind.FileText, Color(0xFF1E40AF)),
                    Triple("PDF to Excel", IconKind.FileText, Color(0xFF217346)),
                    Triple("PDF to PowerPoint", IconKind.FileText, Color(0xFFD24726)),
                    Triple("Word to PDF", IconKind.FileText, Color(0xFF2B579A)),
                    Triple("Excel to PDF", IconKind.Grid, Color(0xFF217346)),
                    Triple("PowerPoint to PDF", IconKind.FileText, Color(0xFFD24726)),
                    Triple("Crop PDF", IconKind.FileText, Color(0xFF0E7490)),
                    Triple("PDF to Text", IconKind.FileText, Color(0xFF0F766E)),
                    Triple("Extract Images", IconKind.Image, Color(0xFFB45309)),
                    Triple("Grayscale PDF", IconKind.Image, Color(0xFF374151)),
                    Triple("Resize PDF", IconKind.FileText, Color(0xFF0369A1)),
                    Triple("Header & Footer", IconKind.FileText, Color(0xFF155E75)),
                    Triple("Scan to Text", IconKind.Scan, Color(0xFF0F766E)),
                    Triple("Unlock PDF", IconKind.Lock, Color(0xFFB45309)),
                    Triple("Protect PDF", IconKind.Shield, Color(0xFF991B1B))
                ).forEach { (name, icon, color) ->
                    Column(
                        Modifier.width(118.dp).height(96.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                if (selectedTool == name) 2.dp else 0.dp,
                                if (selectedTool == name) PurplePrimary else Color.Transparent,
                                RoundedCornerShape(13.dp)
                            )
                            .clickable {
                                if (name == "Compress PDF") state.navigate(Screen.CompressPdf)
                                else if (name == "PDF Editor") state.navigate(Screen.PdfEditor)
                                else selectedTool = name
                            }
                            .padding(9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        QrIcon(icon, color, size = 24.dp)
                        Spacer(Modifier.height(7.dp))
                        Text(name, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = NavyText, textAlign = TextAlign.Center, maxLines = 1)
                    }
                }
            }
        }
        item {
            WhiteCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    FileZone(
                        state, files, toolSpec,
                        if (selectedTool == "Images to PDF") "PNG or JPG images (up to 10)"
                        else if (selectedTool == "Scan to Text") "Scanned PDF or photo (max 25 MB)"
                        else if (selectedTool == "Word to PDF") "Word document .docx (max 25 MB)"
                        else if (selectedTool == "Excel to PDF") "Excel file .xlsx (max 25 MB)"
                        else if (selectedTool == "PowerPoint to PDF") "PowerPoint file .pptx (max 25 MB)"
                        else "PDF files (max 25 MB each)",
                        bigUploadButton = true,
                        bigUploadLabel = if (selectedTool == "Images to PDF") "Upload Images"
                            else if (selectedTool == "Scan to Text") "Upload PDF or Photo"
                            else if (selectedTool == "Word to PDF") "Upload Word File"
                            else if (selectedTool == "Excel to PDF") "Upload Excel File"
                            else if (selectedTool == "PowerPoint to PDF") "Upload PowerPoint File" else "Upload PDF"
                    ) { newFiles -> files = if (multi) newFiles else newFiles.take(1) }
                    if (pageCount != null && selectedTool != "Images to PDF") {
                        Text("This PDF has $pageCount page(s).", fontSize = 12.5.sp, color = MutedText)
                    }
                    if (pdfLocked && selectedTool != "Unlock PDF" && selectedTool != "Protect PDF" && selectedTool != "Images to PDF") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("This PDF is locked — unlock it first, then use this tool.", fontSize = 12.5.sp, color = Color(0xFF991B1B))
                            TextButton(onClick = { selectedTool = "Unlock PDF" }) { Text("Open Unlock PDF", fontSize = 12.5.sp) }
                        }
                    }
                    when (selectedTool) {
                        "Split PDF" -> {
                            OutlinedTextField(
                                value = pageRange,
                                onValueChange = { pageRange = it },
                                label = { Text("Pages to extract (e.g. 1-3, 5, 8)") },
                                singleLine = true, shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        "Rotate PDF" -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Rotate by:", fontSize = 13.sp, color = NavyText)
                                listOf(90, 180, 270).forEach { a ->
                                    FilterChip(
                                        selected = angle == a,
                                        onClick = { angle = a },
                                        label = { Text("$a°", fontSize = 12.5.sp) },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                        "Watermark" -> {
                            OutlinedTextField(
                                value = wmText,
                                onValueChange = { wmText = it },
                                label = { Text("Watermark text (e.g. your shop or office name)") },
                                singleLine = true, shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Colour:", fontSize = 13.sp, color = NavyText)
                                listOf(
                                    "#7C3AED" to "Purple", "#2563EB" to "Blue", "#DC2626" to "Red",
                                    "#059669" to "Green", "#111827" to "Black"
                                ).forEach { (hex, label) ->
                                    FilterChip(
                                        selected = wmColor == hex,
                                        onClick = { wmColor = hex },
                                        label = { Text(label, fontSize = 12.sp) },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Text("Strength: ${(wmOpacity * 100).toInt()}%", fontSize = 12.5.sp, color = MutedText)
                            Slider(value = wmOpacity, onValueChange = { wmOpacity = it }, valueRange = 0.05f..0.5f)
                            Text("The watermark is stamped diagonally across every page of the downloaded PDF.",
                                fontSize = 12.sp, color = MutedText)
                        }
                        "Page Numbers" -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Position:", fontSize = 13.sp, color = NavyText)
                                listOf(
                                    "bottom-centre" to "Bottom Centre", "bottom-left" to "Bottom Left",
                                    "bottom-right" to "Bottom Right", "top-centre" to "Top Centre",
                                    "top-left" to "Top Left", "top-right" to "Top Right"
                                ).forEach { (pos, label) ->
                                    FilterChip(
                                        selected = pnPosition == pos,
                                        onClick = { pnPosition = pos },
                                        label = { Text(label, fontSize = 12.sp) },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Style:", fontSize = 13.sp, color = NavyText)
                                listOf("plain" to "Just the number", "of" to "Page X of Y").forEach { (st, label) ->
                                    FilterChip(
                                        selected = pnStyle == st,
                                        onClick = { pnStyle = st },
                                        label = { Text(label, fontSize = 12.sp) },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White
                                        )
                                    )
                                }
                                OutlinedTextField(
                                    value = pnStart,
                                    onValueChange = { pnStart = it.filter { c -> c.isDigit() }.take(5) },
                                    label = { Text("Start at") },
                                    singleLine = true, shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.width(110.dp)
                                )
                            }
                        }
                        "PDF Metadata" -> {
                            if (files.isEmpty()) {
                                Text("Choose a PDF to see and edit its title, author, subject and keywords.",
                                    fontSize = 12.5.sp, color = MutedText)
                            } else if (!metaLoaded) {
                                Text("Reading this PDF's metadata…", fontSize = 12.5.sp, color = MutedText)
                            } else {
                                OutlinedTextField(
                                    value = metaTitle, onValueChange = { metaTitle = it },
                                    label = { Text("Title") }, singleLine = true,
                                    shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = metaAuthor, onValueChange = { metaAuthor = it },
                                    label = { Text("Author") }, singleLine = true,
                                    shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = metaSubject, onValueChange = { metaSubject = it },
                                    label = { Text("Subject") }, singleLine = true,
                                    shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = metaKeywords, onValueChange = { metaKeywords = it },
                                    label = { Text("Keywords (comma separated)") }, singleLine = true,
                                    shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    listOf(
                                        if (metaCreator.isNotBlank()) "Created by: $metaCreator" else "",
                                        if (metaProducer.isNotBlank()) "Producer: $metaProducer" else ""
                                    ).filter { it.isNotBlank() }.joinToString("  •  ").ifBlank { "No creator/producer info in this file." },
                                    fontSize = 12.sp, color = MutedText
                                )
                            }
                        }
                        "N-Up Print" -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Pages per sheet:", fontSize = 13.sp, color = NavyText)
                                listOf(2, 4).forEach { n ->
                                    FilterChip(
                                        selected = nupPerSheet == n,
                                        onClick = { nupPerSheet = n },
                                        label = { Text("$n per sheet", fontSize = 12.5.sp) },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Text(
                                if (pageCount != null)
                                    "$pageCount page(s) will be packed onto ${((pageCount!! + nupPerSheet - 1) / nupPerSheet)} A4 sheet(s) — pages stay sharp, nothing is rasterised."
                                else
                                    "Packs several pages onto each A4 sheet, so a print job uses half (2-up) or a quarter (4-up) of the paper. Pages stay sharp — nothing is rasterised.",
                                fontSize = 12.sp, color = MutedText
                            )
                        }
                        "Mask PDF" -> {
                            Text("Drag across anything private — an Aadhaar number, a photo, a signature — and it is covered with a solid black box in the downloaded PDF. You can also tap two opposite corners instead. Drag a box to move it; drag its corner square to make it bigger or smaller. Made a mistake? Undo and Delete box sit just above the page. Mask as many pages as you need; switch pages below.",
                                fontSize = 12.sp, color = MutedText)
                            Text("Masking hides the text on screen and in print, but the words underneath stay inside the file — it hides them, it does not erase them. Good for a masked copy to share; not certified removal.",
                                fontSize = 12.sp, color = MutedText)
                            if (files.isEmpty()) {
                                Text("Choose a PDF to start masking.", fontSize = 12.5.sp, color = MutedText)
                            } else if (maskLoading) {
                                Text("Loading page $maskPage…", fontSize = 12.5.sp, color = MutedText)
                            } else if (maskBitmap != null && maskPageW > 0f && maskPageH > 0f) {
                                val total = pageCount ?: maskTotal ?: 0
                                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(
                                        onClick = { if (maskPage > 1) { maskPage -= 1; maskSelected = null; maskDragRect = null; maskCorner = null; renderMaskPage(maskPage) } },
                                        enabled = maskPage > 1, shape = RoundedCornerShape(10.dp)
                                    ) { Text("‹ Prev", fontSize = 12.5.sp) }
                                    Text("Page $maskPage of $total", fontSize = 13.sp, color = NavyText,
                                        modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                                    OutlinedButton(
                                        onClick = { if (maskPage < total) { maskPage += 1; maskSelected = null; maskDragRect = null; maskCorner = null; renderMaskPage(maskPage) } },
                                        enabled = maskPage < total, shape = RoundedCornerShape(10.dp)
                                    ) { Text("Next ›", fontSize = 12.5.sp) }
                                }
                                val boxes = maskBoxes[maskPage].orEmpty()
                                // Action row ABOVE the page image, so Undo /
                                // Delete are always reachable without
                                // scrolling past the preview.
                                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val snap = maskHistory.lastOrNull()
                                            if (snap != null) {
                                                maskHistory = maskHistory.dropLast(1)
                                                maskBoxes = snap.first
                                                maskSelected = snap.third
                                                maskCorner = null; maskDragRect = null
                                                if (snap.second != maskPage) {
                                                    maskPage = snap.second
                                                    renderMaskPage(maskPage)
                                                }
                                            }
                                        },
                                        enabled = maskHistory.isNotEmpty(), shape = RoundedCornerShape(10.dp)
                                    ) { Text("↩ Undo", fontSize = 12.5.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            val sel = maskSelected
                                            if (sel != null && sel in boxes.indices) {
                                                maskHistory = (maskHistory + Triple(maskBoxes, maskPage, maskSelected)).takeLast(50)
                                                val list = boxes.toMutableList(); list.removeAt(sel)
                                                maskBoxes = maskBoxes + (maskPage to list); maskSelected = null
                                            }
                                        },
                                        enabled = maskSelected != null, shape = RoundedCornerShape(10.dp)
                                    ) { Text("✕ Delete box", fontSize = 12.5.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            if (boxes.isNotEmpty()) {
                                                maskHistory = (maskHistory + Triple(maskBoxes, maskPage, maskSelected)).takeLast(50)
                                                maskBoxes = maskBoxes + (maskPage to emptyList()); maskSelected = null
                                            }
                                        },
                                        enabled = boxes.isNotEmpty(), shape = RoundedCornerShape(10.dp)
                                    ) { Text("Clear this page", fontSize = 12.5.sp) }
                                }
                                Box(
                                    Modifier.fillMaxWidth()
                                        .aspectRatio(maskPageW / maskPageH)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFF3F2FA))
                                        .onSizeChanged { maskDisp = it }
                                        .pointerInput(maskPage, maskBitmap) {
                                            // One unified pointer handler, the PDF
                                            // editor's pattern: hit-testing is manual
                                            // and a started gesture is consumed, so
                                            // the scrolling page cannot claim the
                                            // drag and scroll away mid-draw/move.
                                            // Drag on empty page = draw a new box;
                                            // drag inside a box = move it; drag a
                                            // corner of the selected box = resize.
                                            // A plain tap (no drag) keeps the old
                                            // two-tap corner flow + tap-to-select.
                                            awaitPointerEventScope {
                                                while (true) {
                                                    var downEv = awaitPointerEvent()
                                                    while (downEv.type != PointerEventType.Press) downEv = awaitPointerEvent()
                                                    val downChange = downEv.changes.firstOrNull() ?: continue
                                                    if (maskDisp.width <= 0 || maskPageW <= 0f) continue
                                                    val dispW = maskDisp.width.toFloat()
                                                    val dispH = maskDisp.height.toFloat()
                                                    fun toPt(o: Offset) = (o.x * maskPageW / dispW) to (o.y * maskPageH / dispH)
                                                    val (sx0, sy0) = toPt(downChange.position)
                                                    // State before this press: if the
                                                    // gesture ends up changing the
                                                    // boxes (draw / move / resize),
                                                    // this becomes an Undo step.
                                                    val boxesAtDown = maskBoxes
                                                    val selectedAtDown = maskSelected
                                                    val list0 = maskBoxes[maskPage].orEmpty()
                                                    val sel0 = maskSelected?.takeIf { it in list0.indices }
                                                    // Corner-handle hit test on the
                                                    // selected box; tolerance ~16
                                                    // display px, in page points.
                                                    val tolX = 16f * maskPageW / dispW
                                                    val tolY = 16f * maskPageH / dispH
                                                    var mode = "draw"
                                                    var dragIdx = -1
                                                    var anchorX = sx0; var anchorY = sy0
                                                    var grabDx = 0f; var grabDy = 0f
                                                    var startBox: List<Float>? = null
                                                    // Dustbin chip: centred just above
                                                    // the selected box's top edge (7px
                                                    // gap), still attached to the box
                                                    // where the masking happens. The
                                                    // old spot (inside the top-right
                                                    // corner) overlapped the right
                                                    // resize handles and swallowed
                                                    // their grabs. If the box sits at
                                                    // the very top of the page the
                                                    // chip falls back inside the top
                                                    // edge instead of clipping. The
                                                    // overlay draws it with this same
                                                    // geometry (display px -> page
                                                    // points here). Corner handles are
                                                    // tested BEFORE the chip, so a
                                                    // grab exactly on a corner is
                                                    // always a resize — this also
                                                    // covers very narrow boxes where
                                                    // the centred chip could otherwise
                                                    // touch a corner's hit square.
                                                    var chipCxP = 0f; var chipCyP = 0f
                                                    if (sel0 != null) {
                                                        val b = list0[sel0]
                                                        val chipCxD = ((b[0] + b[2] / 2f) * dispW / maskPageW)
                                                            .coerceIn(17f, dispW - 17f)
                                                        val chipAboveD = b[1] * dispH / maskPageH - 7f - 15f
                                                        val chipCyD = if (chipAboveD >= 17f) chipAboveD
                                                            else (b[1] * dispH / maskPageH + 21f).coerceIn(17f, dispH - 17f)
                                                        chipCxP = chipCxD * maskPageW / dispW
                                                        chipCyP = chipCyD * maskPageH / dispH
                                                    }
                                                    if (sel0 != null && mode == "draw") {
                                                        val b = list0[sel0]
                                                        val corners = listOf(
                                                            b[0] to b[1], (b[0] + b[2]) to b[1],
                                                            b[0] to (b[1] + b[3]), (b[0] + b[2]) to (b[1] + b[3])
                                                        )
                                                        val hc = corners.indexOfFirst { (cx, cy) ->
                                                            abs(sx0 - cx) <= tolX && abs(sy0 - cy) <= tolY
                                                        }
                                                        if (hc >= 0) {
                                                            mode = "resize"; dragIdx = sel0; startBox = b
                                                            // Fixed anchor = opposite corner.
                                                            anchorX = if (hc == 0 || hc == 2) b[0] + b[2] else b[0]
                                                            anchorY = if (hc == 0 || hc == 1) b[1] + b[3] else b[1]
                                                        }
                                                    }
                                                    if (sel0 != null && mode == "draw") {
                                                        val b = list0[sel0]
                                                        if (abs(sx0 - chipCxP) <= 20f * maskPageW / dispW &&
                                                            abs(sy0 - chipCyP) <= 20f * maskPageH / dispH) {
                                                            mode = "delete"; dragIdx = sel0; startBox = b
                                                        }
                                                    }
                                                    if (mode == "draw") {
                                                        val hit = list0.indexOfLast { b ->
                                                            sx0 >= b[0] && sx0 <= b[0] + b[2] && sy0 >= b[1] && sy0 <= b[1] + b[3]
                                                        }
                                                        if (hit >= 0) {
                                                            mode = "move"; dragIdx = hit; startBox = list0[hit]
                                                            maskSelected = hit; maskCorner = null
                                                            grabDx = sx0 - list0[hit][0]; grabDy = sy0 - list0[hit][1]
                                                        } else {
                                                            maskSelected = null
                                                            maskDragRect = listOf(sx0, sy0, 0f, 0f)
                                                        }
                                                    }
                                                    downChange.consume()
                                                    var released = false
                                                    var cancelled = false
                                                    var lastX = sx0; var lastY = sy0
                                                    while (!released && !cancelled) {
                                                        val ev = awaitPointerEvent()
                                                        // A drag's Release can arrive
                                                        // coalesced — as a final Move
                                                        // with the button already up,
                                                        // or with no change at all.
                                                        // Both must end the gesture;
                                                        // waiting for a textbook
                                                        // Release left drags stuck
                                                        // ("Release to set the box"
                                                        // forever) and the box was
                                                        // lost when the next click
                                                        // landed elsewhere.
                                                        if (ev.type == PointerEventType.Release && ev.changes.isEmpty()) { released = true; continue }
                                                        val ch = ev.changes.firstOrNull() ?: continue
                                                        if (ev.type == PointerEventType.Move && !ch.pressed) {
                                                            if (mode == "delete") { val (ux, uy) = toPt(ch.position); lastX = ux; lastY = uy }
                                                            released = true; continue
                                                        }
                                                        val (cx, cy) = toPt(ch.position)
                                                        when (ev.type) {
                                                            PointerEventType.Move -> {
                                                                ch.consume()
                                                                lastX = cx; lastY = cy
                                                                when (mode) {
                                                                    "delete" -> {
                                                                        // Dustbin press: nothing
                                                                        // moves; the tap is
                                                                        // judged on release.
                                                                    }
                                                                    "move" -> {
                                                                        val b = startBox
                                                                        if (b != null) {
                                                                            val nx = (cx - grabDx).coerceIn(0f, (maskPageW - b[2]).coerceAtLeast(0f))
                                                                            val ny = (cy - grabDy).coerceIn(0f, (maskPageH - b[3]).coerceAtLeast(0f))
                                                                            val cur = maskBoxes[maskPage].orEmpty().toMutableList()
                                                                            if (dragIdx in cur.indices) {
                                                                                cur[dragIdx] = listOf(nx, ny, b[2], b[3])
                                                                                maskBoxes = maskBoxes + (maskPage to cur)
                                                                            }
                                                                        }
                                                                    }
                                                                    "resize" -> {
                                                                        val px = cx.coerceIn(0f, maskPageW)
                                                                        val py = cy.coerceIn(0f, maskPageH)
                                                                        val cur = maskBoxes[maskPage].orEmpty().toMutableList()
                                                                        if (dragIdx in cur.indices) {
                                                                            cur[dragIdx] = listOf(
                                                                                minOf(anchorX, px), minOf(anchorY, py),
                                                                                abs(px - anchorX), abs(py - anchorY)
                                                                            )
                                                                            maskBoxes = maskBoxes + (maskPage to cur)
                                                                        }
                                                                    }
                                                                    else -> { // draw
                                                                        val px = cx.coerceIn(0f, maskPageW)
                                                                        val py = cy.coerceIn(0f, maskPageH)
                                                                        maskDragRect = listOf(
                                                                            minOf(anchorX, px), minOf(anchorY, py),
                                                                            abs(px - anchorX), abs(py - anchorY)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                            PointerEventType.Release -> {
                                                                if (mode == "delete") { lastX = cx; lastY = cy }
                                                                released = true; ch.consume()
                                                            }
                                                            // No Exit branch: leaving the
                                                            // preview mid-drag must not abort
                                                            // the gesture (the PDF editor's
                                                            // canvas ends only on Release).
                                                            // A real-mouse drag that slips
                                                            // past the page edge used to
                                                            // restore/drop the box here.
                                                            else -> {}
                                                        }
                                                    }
                                                    if (cancelled) {
                                                        // Gesture aborted: drop the draft,
                                                        // restore a resized box.
                                                        maskDragRect = null
                                                        val sb = startBox
                                                        if (mode == "resize" && sb != null) {
                                                            val cur = maskBoxes[maskPage].orEmpty().toMutableList()
                                                            if (dragIdx in cur.indices) {
                                                                cur[dragIdx] = sb
                                                                maskBoxes = maskBoxes + (maskPage to cur)
                                                            }
                                                        }
                                                    } else if (mode == "resize") {
                                                        // A resize that ends too small is
                                                        // not a usable mask: restore it.
                                                        val cur = maskBoxes[maskPage].orEmpty()
                                                        val b = cur.getOrNull(dragIdx); val sb = startBox
                                                        if (b != null && sb != null && (b[2] < 6f || b[3] < 6f)) {
                                                            val m = cur.toMutableList(); m[dragIdx] = sb
                                                            maskBoxes = maskBoxes + (maskPage to m)
                                                        }
                                                    } else if (mode == "draw") {
                                                        val r = maskDragRect
                                                        maskDragRect = null
                                                        if (r != null) {
                                                            if (r[2] > 6f && r[3] > 6f) {
                                                                // A real drag: commit the box.
                                                                val cur = maskBoxes[maskPage].orEmpty()
                                                                val updated = cur + listOf(r)
                                                                maskBoxes = maskBoxes + (maskPage to updated)
                                                                maskSelected = updated.size - 1
                                                                maskCorner = null
                                                            } else {
                                                                // A plain tap: the original
                                                                // two-tap corner flow.
                                                                val corner = maskCorner
                                                                if (corner == null) {
                                                                    maskCorner = listOf(lastX, lastY)
                                                                } else {
                                                                    val x0 = minOf(corner[0], lastX); val y0 = minOf(corner[1], lastY)
                                                                    val w = abs(lastX - corner[0]); val h = abs(lastY - corner[1])
                                                                    if (w > 6f && h > 6f) {
                                                                        val cur = maskBoxes[maskPage].orEmpty()
                                                                        val updated = cur + listOf(listOf(x0, y0, w, h))
                                                                        maskBoxes = maskBoxes + (maskPage to updated)
                                                                        maskSelected = updated.size - 1
                                                                        maskCorner = null
                                                                    } else {
                                                                        maskCorner = listOf(lastX, lastY)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                    if (mode == "delete") {
                                                        // Released on the dustbin: remove
                                                        // the box. Dragging away from
                                                        // the chip cancels the delete.
                                                        // (The undo step is added by
                                                        // the check below — the boxes
                                                        // changed.)
                                                        if (abs(lastX - chipCxP) <= 20f * maskPageW / dispW &&
                                                            abs(lastY - chipCyP) <= 20f * maskPageH / dispH) {
                                                            val cur = maskBoxes[maskPage].orEmpty().toMutableList()
                                                            if (dragIdx in cur.indices) {
                                                                cur.removeAt(dragIdx)
                                                                maskBoxes = maskBoxes + (maskPage to cur)
                                                                maskSelected = null
                                                            }
                                                        }
                                                    }
                                                    // Undo step: the gesture changed
                                                    // the boxes (a box was drawn, a
                                                    // box moved, a box resized) —
                                                    // remember how things were
                                                    // before the press. A too-small
                                                    // resize restores the old box,
                                                    // so it compares equal and adds
                                                    // no step; a plain tap or a
                                                    // press that changed nothing
                                                    // adds none either.
                                                    if (!cancelled && maskBoxes != boxesAtDown) {
                                                        maskHistory = (maskHistory + Triple(boxesAtDown, maskPage, selectedAtDown)).takeLast(50)
                                                    }
                                                }
                                            }
                                        }
                                ) {
                                    androidx.compose.foundation.Image(
                                        maskBitmap!!, contentDescription = "Page $maskPage",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Canvas(Modifier.fillMaxSize()) {
                                        val sx = size.width / maskPageW
                                        val sy = size.height / maskPageH
                                        boxes.forEachIndexed { idx, b ->
                                            drawRect(Color.Black,
                                                topLeft = Offset(b[0] * sx, b[1] * sy),
                                                size = Size(b[2] * sx, b[3] * sy))
                                            if (idx == maskSelected) {
                                                drawRect(Color(0xFF7C3AED),
                                                    topLeft = Offset(b[0] * sx, b[1] * sy),
                                                    size = Size(b[2] * sx, b[3] * sy),
                                                    style = Stroke(width = 3f))
                                                // Corner handles (white squares with a
                                                // purple outline, matching the corner
                                                // dot): drag one to resize the box.
                                                val hs = 8f
                                                listOf(
                                                    Offset(b[0] * sx, b[1] * sy),
                                                    Offset((b[0] + b[2]) * sx, b[1] * sy),
                                                    Offset(b[0] * sx, (b[1] + b[3]) * sy),
                                                    Offset((b[0] + b[2]) * sx, (b[1] + b[3]) * sy)
                                                ).forEach { c ->
                                                    drawRect(Color.White,
                                                        topLeft = Offset(c.x - hs, c.y - hs),
                                                        size = Size(hs * 2, hs * 2))
                                                    drawRect(Color(0xFF7C3AED),
                                                        topLeft = Offset(c.x - hs, c.y - hs),
                                                        size = Size(hs * 2, hs * 2),
                                                        style = Stroke(width = 2.5f))
                                                }
                                                // Dustbin button attached to the
                                                // selected box — delete lives where
                                                // the masking happens. A small
                                                // white chip centred just above
                                                // the top edge (7px gap), clear of
                                                // every corner handle; if the box
                                                // sits at the very top of the page
                                                // the chip falls back inside the
                                                // top edge instead of clipping.
                                                // The pointer handler hit-tests
                                                // it with this same geometry; a
                                                // tap on it deletes this box.
                                                val chipR = 15f
                                                val chipCx = ((b[0] + b[2] / 2f) * sx)
                                                    .coerceIn(chipR + 2f, size.width - chipR - 2f)
                                                val chipAbove = b[1] * sy - 7f - chipR
                                                val chipCy = if (chipAbove >= chipR + 2f) chipAbove
                                                    else (b[1] * sy + chipR + 6f)
                                                        .coerceIn(chipR + 2f, size.height - chipR - 2f)
                                                val chipC = Offset(chipCx, chipCy)
                                                val ink = Color(0xFFDC2626)
                                                drawCircle(Color.White, radius = chipR, center = chipC)
                                                drawCircle(ink, radius = chipR, center = chipC, style = Stroke(width = 2f))
                                                // Trash glyph: handle, lid, body, slats.
                                                drawLine(ink, Offset(chipCx - 2.5f, chipCy - 6.5f), Offset(chipCx + 2.5f, chipCy - 6.5f), strokeWidth = 1.8f)
                                                drawLine(ink, Offset(chipCx - 2.5f, chipCy - 6.5f), Offset(chipCx - 2.5f, chipCy - 4f), strokeWidth = 1.8f)
                                                drawLine(ink, Offset(chipCx + 2.5f, chipCy - 6.5f), Offset(chipCx + 2.5f, chipCy - 4f), strokeWidth = 1.8f)
                                                drawLine(ink, Offset(chipCx - 7f, chipCy - 4f), Offset(chipCx + 7f, chipCy - 4f), strokeWidth = 2f)
                                                drawLine(ink, Offset(chipCx - 5.5f, chipCy - 2.5f), Offset(chipCx - 4f, chipCy + 7f), strokeWidth = 2f)
                                                drawLine(ink, Offset(chipCx + 5.5f, chipCy - 2.5f), Offset(chipCx + 4f, chipCy + 7f), strokeWidth = 2f)
                                                drawLine(ink, Offset(chipCx - 4f, chipCy + 7f), Offset(chipCx + 4f, chipCy + 7f), strokeWidth = 2f)
                                                drawLine(ink, Offset(chipCx - 1.8f, chipCy - 1f), Offset(chipCx - 1.8f, chipCy + 5f), strokeWidth = 1.6f)
                                                drawLine(ink, Offset(chipCx + 1.8f, chipCy - 1f), Offset(chipCx + 1.8f, chipCy + 5f), strokeWidth = 1.6f)
                                            }
                                        }
                                        maskDragRect?.let { r ->
                                            drawRect(Color.Black,
                                                topLeft = Offset(r[0] * sx, r[1] * sy),
                                                size = Size(r[2] * sx, r[3] * sy))
                                            drawRect(Color(0xFF7C3AED),
                                                topLeft = Offset(r[0] * sx, r[1] * sy),
                                                size = Size(r[2] * sx, r[3] * sy),
                                                style = Stroke(width = 2.5f))
                                        }
                                        maskCorner?.let { c ->
                                            drawCircle(Color(0xFF7C3AED), radius = 9f,
                                                center = Offset(c[0] * sx, c[1] * sy))
                                            drawCircle(Color.White, radius = 4f,
                                                center = Offset(c[0] * sx, c[1] * sy))
                                        }
                                    }
                                }
                                val totalBoxes = maskBoxes.values.sumOf { it.size }
                                Text(
                                    if (maskDragRect != null) "Release to set the box."
                                    else if (maskCorner != null) "First corner set — now tap the opposite corner of the area to hide."
                                    else if (totalBoxes == 0) "Drag across the text to hide — or tap one corner, then tap the opposite corner."
                                    else "$totalBoxes box(es) on ${maskBoxes.count { it.value.isNotEmpty() }} page(s) — drag a box to move it, drag a corner square to resize it, tap the dustbin above a selected box to delete it. Undo (above) takes back your last change.",
                                    fontSize = 12.sp, color = MutedText
                                )
                            } else {
                                Text("Could not render this page. Try another PDF.", fontSize = 12.5.sp, color = MutedText)
                            }
                        }
                        "Organize PDF" -> {
                            val order = orgOrder.ifEmpty { (1..(pageCount ?: 0)).toList() }
                            if (files.isEmpty()) {
                                Text("Choose a PDF to reorder or delete its pages.",
                                    fontSize = 12.5.sp, color = MutedText)
                            } else if (pageCount == null) {
                                Text("Reading page count…", fontSize = 12.5.sp, color = MutedText)
                            } else {
                                Text("Move pages up or down, or remove the ones you don't need. Removed pages are gone from the downloaded PDF.",
                                    fontSize = 12.sp, color = MutedText)
                                val movePage: (Int, Int) -> Unit = { from, to ->
                                    val m = order.toMutableList()
                                    val v = m.removeAt(from)
                                    m.add(to, v)
                                    orgOrder = m
                                }
                                order.forEachIndexed { idx, p ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Page $p", fontSize = 13.sp, color = NavyText,
                                            modifier = Modifier.weight(1f))
                                        TextButton(onClick = { movePage(idx, idx - 1) }, enabled = idx > 0) {
                                            Text("↑", fontSize = 15.sp)
                                        }
                                        TextButton(onClick = { movePage(idx, idx + 1) }, enabled = idx < order.size - 1) {
                                            Text("↓", fontSize = 15.sp)
                                        }
                                        TextButton(
                                            onClick = { orgOrder = order - p },
                                            enabled = order.size > 1
                                        ) { Text("✕", fontSize = 14.sp) }
                                    }
                                }
                            }
                        }
                        "PDF to Word" -> {
                            Text("Turns the PDF's text into an editable Word (.docx) file — the file never leaves your browser. Layout, images and tables are not kept; the text comes out as clean paragraphs. Scanned image-only PDFs have no text to convert.",
                                fontSize = 12.sp, color = MutedText)
                        }
                        "PDF to Excel" -> {
                            Text("Turns a PDF's tables and text into an editable Excel (.xlsx) spreadsheet — each PDF page becomes a sheet, and columns are detected from the spacing between words, so a bill, statement or rate list lands in real cells. Numbers stay numbers. Scanned image-only PDFs have no text to convert.",
                                fontSize = 12.sp, color = MutedText)
                        }
                        "PDF to PowerPoint" -> {
                            Text("Turns a PDF into an editable PowerPoint (.pptx) deck — each PDF page becomes one slide, and the page's text comes out as editable paragraphs in a text box, so a notice, rate list or school handout can be presented or restyled. Layout, images and tables are not kept; the text stays editable. Scanned image-only PDFs have no text to convert.",
                                fontSize = 12.sp, color = MutedText)
                        }
                        "Word to PDF" -> {
                            Text("Turns a Word (.docx) document into a PDF — a resume, application or letter becomes ready to upload on a form or print at the shop. Headings, bold, lists, tables and pictures are kept, and the text stays selectable. The file never leaves your browser. Old .doc files are not supported — save them as .docx first.",
                                fontSize = 12.sp, color = MutedText)
                        }
                        "Excel to PDF" -> {
                            Text("Turns an Excel (.xlsx) spreadsheet into a PDF — a rate list, bill or marks sheet becomes ready to upload on a form or print at the shop. Every sheet becomes a table with its header row repeated on each page, and the text stays selectable. The file never leaves your browser. Old .xls files are not supported — save them as .xlsx first.",
                                fontSize = 12.sp, color = MutedText)
                        }
                        "PowerPoint to PDF" -> {
                            Text("Turns a PowerPoint (.pptx) presentation into a PDF — school slides, a project or an office deck becomes ready to upload on a form or print at the shop. Every slide becomes one PDF page at the slide's own size, with titles, points, tables and pictures kept and the text selectable. The file never leaves your browser. Old .ppt files are not supported — save them as .pptx first.",
                                fontSize = 12.sp, color = MutedText)
                        }
                        "Crop PDF" -> {
                            Text("Cut the white margins off a scanned form, Aadhaar or certificate before printing — auto-trim finds the content edges, or set the margins yourself in millimetres. Text stays searchable; nothing is re-drawn as an image.",
                                fontSize = 12.sp, color = MutedText)
                            if (files.isEmpty()) {
                                Text("Choose a PDF to start cropping.", fontSize = 12.5.sp, color = MutedText)
                            } else if (cropLoading) {
                                Text("Loading page $cropPage…", fontSize = 12.5.sp, color = MutedText)
                            } else if (cropBitmap != null && cropPageW > 0f && cropPageH > 0f) {
                                val total = pageCount ?: cropTotal ?: 0
                                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(
                                        onClick = { if (cropPage > 1) { cropPage -= 1; renderCropPage(cropPage) } },
                                        enabled = cropPage > 1, shape = RoundedCornerShape(10.dp)
                                    ) { Text("‹ Prev", fontSize = 12.5.sp) }
                                    Text("Page $cropPage of $total", fontSize = 13.sp, color = NavyText,
                                        modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                                    OutlinedButton(
                                        onClick = { if (cropPage < total) { cropPage += 1; renderCropPage(cropPage) } },
                                        enabled = cropPage < total, shape = RoundedCornerShape(10.dp)
                                    ) { Text("Next ›", fontSize = 12.5.sp) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    FilterChip(
                                        selected = cropMode == "auto", onClick = { cropMode = "auto" },
                                        label = { Text("Auto-trim", fontSize = 12.5.sp) }, shape = RoundedCornerShape(20.dp)
                                    )
                                    FilterChip(
                                        selected = cropMode == "manual", onClick = { cropMode = "manual" },
                                        label = { Text("Set margins", fontSize = 12.5.sp) }, shape = RoundedCornerShape(20.dp)
                                    )
                                    if (cropMode == "auto") {
                                        OutlinedButton(
                                            onClick = { analyseCrop() }, enabled = !cropBusy,
                                            shape = RoundedCornerShape(10.dp)
                                        ) { Text(if (cropBusy) "Finding edges…" else "Find content edges", fontSize = 12.5.sp) }
                                    }
                                }
                                if (cropMode == "manual") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                        listOf(
                                            Triple("Top", cropMarginTop, { v: String -> cropMarginTop = v }),
                                            Triple("Bottom", cropMarginBottom, { v: String -> cropMarginBottom = v }),
                                            Triple("Left", cropMarginLeft, { v: String -> cropMarginLeft = v }),
                                            Triple("Right", cropMarginRight, { v: String -> cropMarginRight = v })
                                        ).forEach { (label, value, set) ->
                                            OutlinedTextField(
                                                value = value,
                                                onValueChange = { set(it.filter { c -> c.isDigit() || c == '.' }) },
                                                label = { Text(label, fontSize = 11.sp) },
                                                singleLine = true,
                                                modifier = Modifier.width(78.dp)
                                            )
                                        }
                                    }
                                    Text("All margins in mm — millimetres to cut from each edge; the blue box on the preview updates as you type.",
                                        fontSize = 12.sp, color = MutedText)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Apply to:", fontSize = 13.sp, color = NavyText)
                                    FilterChip(
                                        selected = cropScope == "all", onClick = { cropScope = "all" },
                                        label = { Text("All pages", fontSize = 12.5.sp) }, shape = RoundedCornerShape(20.dp)
                                    )
                                    FilterChip(
                                        selected = cropScope == "page", onClick = { cropScope = "page" },
                                        label = { Text("This page only", fontSize = 12.5.sp) }, shape = RoundedCornerShape(20.dp)
                                    )
                                }
                                // The keep-box for this page, in page
                                // points (top-left origin). Auto-trim
                                // boxes come from the analysis; manual
                                // boxes are computed live from the mm
                                // fields so the preview follows typing.
                                val previewBox: List<Float>? = if (cropMode == "manual") {
                                    val mm = 2.83465f
                                    val t = (cropMarginTop.toFloatOrNull() ?: 0f) * mm
                                    val b = (cropMarginBottom.toFloatOrNull() ?: 0f) * mm
                                    val l = (cropMarginLeft.toFloatOrNull() ?: 0f) * mm
                                    val r = (cropMarginRight.toFloatOrNull() ?: 0f) * mm
                                    if (t + b >= cropPageH || l + r >= cropPageW) null
                                    else listOf(l, t, cropPageW - l - r, cropPageH - t - b)
                                } else cropBoxes[cropPage]
                                Box(
                                    Modifier.fillMaxWidth()
                                        .aspectRatio(cropPageW / cropPageH)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFF3F2FA))
                                ) {
                                    androidx.compose.foundation.Image(
                                        cropBitmap!!, contentDescription = "Page $cropPage",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Canvas(Modifier.fillMaxSize()) {
                                        previewBox?.let { b ->
                                            val sx = size.width / cropPageW
                                            val sy = size.height / cropPageH
                                            val x0 = b[0] * sx; val y0 = b[1] * sy
                                            val w = b[2] * sx; val h = b[3] * sy
                                            val shade = Color.Black.copy(alpha = 0.45f)
                                            // Shade everything outside the
                                            // keep-box, then outline it.
                                            drawRect(shade, topLeft = Offset(0f, 0f), size = Size(size.width, y0))
                                            drawRect(shade, topLeft = Offset(0f, y0 + h), size = Size(size.width, size.height - y0 - h))
                                            drawRect(shade, topLeft = Offset(0f, y0), size = Size(x0, h))
                                            drawRect(shade, topLeft = Offset(x0 + w, y0), size = Size(size.width - x0 - w, h))
                                            drawRect(Color(0xFF0E7490),
                                                topLeft = Offset(x0, y0), size = Size(w, h),
                                                style = Stroke(width = 3f))
                                        }
                                    }
                                }
                                Text(
                                    if (previewBox == null && cropMode == "manual") "Margins are wider than the page — reduce them."
                                    else if (previewBox == null) "Tap “Find content edges” and the blue box will show what will be kept."
                                    else "The blue box is what will be kept — the shaded part is cut away. Check every page with Prev / Next, then tap Download Cropped PDF.",
                                    fontSize = 12.sp, color = MutedText
                                )
                            } else {
                                Text("Could not render this page. Try another PDF.", fontSize = 12.5.sp, color = MutedText)
                            }
                        }
                        "PDF to Text" -> {
                            Text("Pulls the PDF's text out as a plain .txt file — one paragraph per block, with a page marker between pages. Handy for copying text into a form or message. Scanned image-only PDFs have no text to extract.",
                                fontSize = 12.sp, color = MutedText)
                        }
                        "Extract Images" -> {
                            Text("Pulls the photos and pictures out of a PDF at their original size — the photo or signature inside an Aadhaar, PAN or form PDF, ready to use on another form. The whole page is not saved, only the pictures inside it. The file never leaves your browser.",
                                fontSize = 12.sp, color = MutedText)
                        }
                        "Resize PDF" -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Page size:", fontSize = 13.sp, color = NavyText)
                                listOf("A4", "A5", "Letter", "Legal").forEach { sz ->
                                    FilterChip(
                                        selected = resizeSize == sz,
                                        onClick = { resizeSize = sz },
                                        label = { Text(sz, fontSize = 12.5.sp) },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Text("Puts every page onto a standard $resizeSize sheet, centred with clean white margins — so a phone-scan or odd-size PDF prints properly on the paper in the printer. Pages stay sharp and text stays selectable; nothing is turned into a photo. The file never leaves your browser.",
                                fontSize = 12.sp, color = MutedText)
                        }
                        "Header & Footer" -> {
                            OutlinedTextField(
                                value = hfHeader, onValueChange = { hfHeader = it.take(90) },
                                label = { Text("Header — top of every page (e.g. shop or office name)") },
                                singleLine = true, shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = hfFooter, onValueChange = { hfFooter = it.take(90) },
                                label = { Text("Footer — bottom of every page (e.g. date or file note)") },
                                singleLine = true, shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Type one line or both — it is printed at the top and/or bottom centre of every page, so printed copies always show whose file it is. Tip: {page} and {pages} become the page numbers (Page {page} of {pages}) and {date} becomes today's date. Hindi text works too. The file never leaves your browser.",
                                fontSize = 12.sp, color = MutedText)
                        }
                        "Grayscale PDF" -> {
                            Text("Turns a colour PDF into black & white — the way it will print on a black & white printer, so colour ink is never wasted on forms and photos. Pages come out as images, so text is no longer selectable. First 30 pages are converted. The file never leaves your browser.",
                                fontSize = 12.sp, color = MutedText)
                        }
                        "Scan to Text" -> {
                            Text("Reads the printed text out of a scanned PDF or a photo — a form, letter or notice becomes text you can copy, without retyping. Scanned PDFs: the first 10 pages are read.",
                                fontSize = 12.sp, color = MutedText)
                            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Text language:", fontSize = 13.sp, color = NavyText)
                                listOf("eng" to "English", "hin" to "Hindi + English").forEach { (code, label) ->
                                    FilterChip(
                                        selected = ocrLang == code,
                                        onClick = { ocrLang = code },
                                        label = { Text(label, fontSize = 12.5.sp) },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Text("First run downloads the text reader (about 10 MB, once only) — reading then takes a few seconds per page. Works best on clear, straight photos of printed text; handwriting is not read.",
                                fontSize = 12.sp, color = MutedText)
                        }
                        "Unlock PDF" -> {
                            Text("Removes the password from a PDF you are allowed to open — e-Aadhaar, bank statements and other locked files. The password never leaves your browser; the unlocked file opens and prints anywhere. Pages come out as images, so text is no longer selectable.",
                                fontSize = 12.sp, color = MutedText)
                            OutlinedTextField(
                                value = unlockPassword,
                                onValueChange = { unlockPassword = it },
                                label = { Text("PDF password") },
                                singleLine = true, shape = RoundedCornerShape(10.dp),
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Tip: e-Aadhaar PDFs usually open with the first 4 letters of your name in CAPITALS + your birth year.",
                                fontSize = 12.sp, color = MutedText)
                        }
                        "Protect PDF" -> {
                            Text("Locks the PDF with a password — only someone with the password can open it. Handy before sharing Aadhaar, PAN or bank papers on WhatsApp. The password never leaves your browser; the locked file opens in any PDF reader. Printing stays allowed; copying and editing are blocked.",
                                fontSize = 12.sp, color = MutedText)
                            OutlinedTextField(
                                value = protectPassword,
                                onValueChange = { protectPassword = it },
                                label = { Text("New password") },
                                singleLine = true, shape = RoundedCornerShape(10.dp),
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = protectConfirm,
                                onValueChange = { protectConfirm = it },
                                label = { Text("Type the password again") },
                                singleLine = true, shape = RoundedCornerShape(10.dp),
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Use at least 4 characters — and remember it: a forgotten password cannot be recovered, not even by us.",
                                fontSize = 12.sp, color = MutedText)
                        }
                        "Sign PDF" -> {
                            Text("Your signature is stamped onto the PDF — the file never leaves your browser.",
                                fontSize = 12.sp, color = MutedText)
                            // Signature image via the file PICKER (not a second
                            // drop zone: two FileDropCollectors share one drop
                            // queue, so a dropped PNG could be swallowed by
                            // the PDF zone before this zone ever saw it).
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = {
                                        launchPick(scope, IMAGE_SPEC, false, current = { signFiles }) { incoming, err ->
                                            if (err != null) { errorText = err; return@launchPick }
                                            signFiles = incoming.take(1)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) { Text(if (signFiles.isEmpty()) "Upload Signature Image" else "Change Signature Image", fontSize = 12.5.sp) }
                                if (signFiles.isNotEmpty()) {
                                    Text(signFiles.first().name, fontSize = 12.5.sp, color = NavyText, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { signFiles = emptyList() }) { Text("✕", fontSize = 14.sp) }
                                }
                            }
                            Text("A transparent PNG from Signature Maker works best.",
                                fontSize = 12.sp, color = MutedText)
                            OutlinedTextField(
                                value = signName,
                                onValueChange = { signName = it },
                                label = { Text("Or type your name to sign") },
                                singleLine = true, shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("If both are given, the signature image is used.",
                                fontSize = 12.sp, color = MutedText)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Sign on:", fontSize = 13.sp, color = NavyText)
                                listOf("last" to "Last page", "first" to "First page", "all" to "Every page").forEach { (v, label) ->
                                    FilterChip(
                                        selected = signPages == v,
                                        onClick = { signPages = v },
                                        label = { Text(label, fontSize = 12.sp) },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Position:", fontSize = 13.sp, color = NavyText)
                                listOf(
                                    "bottom-right" to "Bottom Right", "bottom-left" to "Bottom Left",
                                    "bottom-centre" to "Bottom Centre"
                                ).forEach { (pos, label) ->
                                    FilterChip(
                                        selected = signPosition == pos,
                                        onClick = { signPosition = pos },
                                        label = { Text(label, fontSize = 12.sp) },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Size:", fontSize = 13.sp, color = NavyText)
                                listOf(110 to "Small", 150 to "Medium", 200 to "Large").forEach { (w, label) ->
                                    FilterChip(
                                        selected = signWidth == w,
                                        onClick = { signWidth = w },
                                        label = { Text(label, fontSize = 12.sp) },
                                        shape = RoundedCornerShape(20.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PurplePrimary, selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }
                    PrimaryToolButton(
                        when (selectedTool) {
                            "Merge PDF" -> "Merge PDFs"
                            "Split PDF" -> "Extract Pages"
                            "Rotate PDF" -> "Rotate PDF"
                            "PDF to Images" -> "Convert to Images"
                            "Images to PDF" -> "Create PDF"
                            "Watermark" -> "Add Watermark"
                            "Page Numbers" -> "Add Page Numbers"
                            "N-Up Print" -> "Make N-Up PDF"
                            "Mask PDF" -> "Download Masked PDF"
                            "Organize PDF" -> "Save Organized PDF"
                            "Sign PDF" -> "Sign PDF"
                            "PDF Metadata" -> "Save Metadata"
                            "PDF to Word" -> "Convert to Word"
                            "PDF to Excel" -> "Convert to Excel"
                            "PDF to PowerPoint" -> "Convert to Slides"
                            "Word to PDF" -> "Convert to PDF"
                            "Excel to PDF" -> "Convert to PDF"
                            "PowerPoint to PDF" -> "Convert to PDF"
                            "Crop PDF" -> "Download Cropped PDF"
                            "PDF to Text" -> "Convert to Text"
                            "Extract Images" -> "Extract Images"
                            "Grayscale PDF" -> "Make Black & White"
                            "Resize PDF" -> "Resize Pages"
                            "Header & Footer" -> "Add Header & Footer"
                            "Scan to Text" -> "Read Text"
                            "Unlock PDF" -> "Unlock PDF"
                            "Protect PDF" -> "Protect PDF"
                            else -> "Process"
                        },
                        enabled = files.isNotEmpty() && (selectedTool != "Merge PDF" || files.size >= 2)
                            && (selectedTool != "Sign PDF" || signFiles.isNotEmpty() || signName.isNotBlank())
                            && (selectedTool != "Unlock PDF" || unlockPassword.isNotBlank())
                            && (selectedTool != "Protect PDF" || (protectPassword.length >= 4 && protectPassword == protectConfirm))
                            && (selectedTool != "Mask PDF" || maskBoxes.values.any { it.isNotEmpty() })
                            && (selectedTool != "Crop PDF" || cropMode == "manual" && ((cropMarginTop.toFloatOrNull() ?: 0f) > 0f || (cropMarginBottom.toFloatOrNull() ?: 0f) > 0f || (cropMarginLeft.toFloatOrNull() ?: 0f) > 0f || (cropMarginRight.toFloatOrNull() ?: 0f) > 0f) || cropMode == "auto" && cropAnalysed),
                        busy = busy
                    ) {
                        resultB64 = null; pageImages = emptyList()
                        extractedImages = emptyList(); extractedBitmaps = emptyMap()
                        resultText = null
                        when (selectedTool) {
                            "Merge PDF" -> scope.launch {
                                busy = true
                                val b64s = ArrayList<String>()
                                for (f in files) {
                                    val b = loadFileBase64(f.id)
                                    if (b == null) { busy = false; errorText = "Could not read ${f.name}."; return@launch }
                                    b64s.add(b)
                                }
                                busy = false
                                val args = "{\"pdfs\":[${b64s.joinToString(",") { "\"$it\"" }}]}"
                                runOp("merge", args) { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "merged.pdf"
                                    statusText = "Merged ${files.size} PDFs into ${res.asyncStr("pages")} page(s)."
                                    recordHistory("Merge PDF", "PDFs merged", "${files.size} files")
                                }
                            }
                            "Split PDF" -> scope.launch {
                                val f = files.first()
                                val total = pageCount ?: run {
                                    busy = true
                                    if (ensurePdfLibsReady() != null) { busy = false; return@launch }
                                    val b = loadFileBase64(f.id) ?: run { busy = false; return@launch }
                                    val r = pdfCall("count", "{\"pdf\":\"$b\"}", 60_000)
                                    busy = false
                                    r?.asyncStr("pages")?.toIntOrNull() ?: 0
                                }
                                val pages = parsePageRange(pageRange, total)
                                if (pages.isEmpty()) { errorText = "Enter valid page numbers (this PDF has $total pages)."; return@launch }
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                runOp("extract", "{\"pdf\":\"$b64\",\"pages\":[${pages.joinToString(",")}]}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "extracted.pdf"
                                    statusText = "Extracted ${res.asyncStr("pages")} page(s)."
                                    recordHistory("Split PDF", "Pages extracted", pages.joinToString(","))
                                }
                            }
                            "Rotate PDF" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                runOp("rotate", "{\"pdf\":\"$b64\",\"angle\":$angle}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "rotated.pdf"
                                    statusText = "Rotated ${res.asyncStr("pages")} page(s) by $angle°."
                                    recordHistory("Rotate PDF", "PDF rotated", "$angle°")
                                }
                            }
                            "Watermark" -> scope.launch {
                                if (wmText.isBlank()) { errorText = "Enter the watermark text first."; return@launch }
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                val args = "{\"pdf\":\"$b64\",\"text\":\"${pdfJsonEsc(wmText)}\",\"color\":\"$wmColor\",\"opacity\":$wmOpacity}"
                                runOp("watermarkPdf", args) { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "watermarked.pdf"
                                    statusText = "Watermark added to ${res.asyncStr("pages")} page(s)."
                                    recordHistory("Watermark PDF", "Watermark added", wmText)
                                }
                            }
                            "Page Numbers" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                val startAt = pnStart.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                val args = "{\"pdf\":\"$b64\",\"startAt\":$startAt,\"style\":\"$pnStyle\",\"position\":\"$pnPosition\"}"
                                runOp("pageNumbers", args) { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "numbered.pdf"
                                    statusText = "Page numbers added to ${res.asyncStr("pages")} page(s)."
                                    recordHistory("Page Numbers", "Page numbers added", "$pnPosition, from $startAt")
                                }
                            }
                            "PDF Metadata" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                val args = "{\"pdf\":\"$b64\",\"title\":\"${pdfJsonEsc(metaTitle)}\",\"author\":\"${pdfJsonEsc(metaAuthor)}\"," +
                                    "\"subject\":\"${pdfJsonEsc(metaSubject)}\",\"keywords\":\"${pdfJsonEsc(metaKeywords)}\"}"
                                runOp("setMeta", args) { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "metadata.pdf"
                                    statusText = if (metaTitle.isBlank()) "Metadata saved — download the updated PDF."
                                        else "Metadata saved — Title \"$metaTitle\" — download the updated PDF."
                                    recordHistory("PDF Metadata", "Metadata updated", metaTitle)
                                }
                            }
                            "N-Up Print" -> scope.launch {
                                val f = files.first()
                                val total = pageCount ?: 0
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                runOp("nup", "{\"pdf\":\"$b64\",\"perSheet\":$nupPerSheet}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "n-up.pdf"
                                    val sheets = res.asyncStr("pages")
                                    statusText = "Packed $total page(s) onto $sheets A4 sheet(s) ($nupPerSheet per sheet)."
                                    recordHistory("N-Up Print", "N-up PDF made", "$total pages → $sheets sheets")
                                }
                            }
                            "Mask PDF" -> scope.launch {
                                val f = files.first()
                                val total = pageCount ?: maskTotal ?: 0
                                if (total <= 0) { errorText = "Could not read this PDF."; return@launch }
                                val maskedCount = maskBoxes.values.sumOf { it.size }
                                if (maskedCount == 0) { errorText = "Draw a box over the text to hide first."; return@launch }
                                busy = true; errorText = null; statusText = "Building your masked PDF…"
                                if (ensurePdfLibsReady() != null) { busy = false; errorText = "PDF library is still loading. Try again in a moment."; return@launch }
                                val b64 = loadFileBase64(f.id) ?: run { busy = false; errorText = "Could not read the file."; return@launch }
                                // Reuses the PDF Editor's export (editorExportStart):
                                // every page is copied as-is and each mask box
                                // is burned as an opaque black rectangle.
                                val args = buildJsonObject {
                                    put("pdf", b64)
                                    put("pages", buildJsonArray {
                                        for (p in 1..total) {
                                            add(buildJsonObject {
                                                put("src", p - 1); put("rot", 0)
                                                put("objects", buildJsonArray {
                                                    maskBoxes[p].orEmpty().forEach { b ->
                                                        add(buildJsonObject {
                                                            put("t", "redact")
                                                            put("x", b[0].toDouble()); put("y", b[1].toDouble())
                                                            put("w", b[2].toDouble()); put("h", b[3].toDouble())
                                                            put("color", "#000000"); put("opacity", 1.0)
                                                            put("border", 0.0); put("fill", true)
                                                            put("rot", 0.0); put("font", ""); put("align", "")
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
                                resultB64 = res.asyncStr("b64")
                                resultName = "masked.pdf"
                                statusText = "Masked $maskedCount area(s) on $total page(s) — download the masked PDF."
                                recordHistory("Mask PDF", "PDF masked", "$maskedCount area(s)")
                            }
                            "Organize PDF" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                val order = orgOrder.ifEmpty { (1..(pageCount ?: 0)).toList() }
                                if (order.isEmpty()) { errorText = "Keep at least one page."; return@launch }
                                runOp("organize", "{\"pdf\":\"$b64\",\"order\":[${order.joinToString(",")}]}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "organized.pdf"
                                    statusText = "Saved ${res.asyncStr("pages")} page(s) in your new order."
                                    recordHistory("Organize PDF", "Pages organized", order.joinToString(","))
                                }
                            }
                            "Sign PDF" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                val sigB64 = signFiles.firstOrNull()?.let { loadFileBase64(it.id) }
                                if (sigB64 == null && signName.isBlank()) {
                                    errorText = "Upload a signature image or type your name first."
                                    return@launch
                                }
                                val args = buildString {
                                    append("{\"pdf\":\"$b64\",")
                                    if (sigB64 != null) append("\"sig\":\"$sigB64\",")
                                    append("\"name\":\"${pdfJsonEsc(signName)}\",\"pages\":\"$signPages\",\"position\":\"$signPosition\",\"width\":$signWidth}")
                                }
                                runOp("signPdf", args) { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "signed.pdf"
                                    statusText = "Signed ${res.asyncStr("signed")} page(s) — download the signed PDF."
                                    recordHistory("Sign PDF", "PDF signed", "$signPages, $signPosition")
                                }
                            }
                            "PDF to Word" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                runOp("pdfToWord", "{\"pdf\":\"$b64\"}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "converted.docx"
                                    resultMime = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                    statusText = "Converted ${res.asyncStr("pages")} page(s) to Word — ${res.asyncStr("paragraphs")} paragraphs — download the .docx file."
                                    recordHistory("PDF to Word", "PDF converted to Word", "${res.asyncStr("pages")} pages")
                                }
                            }
                            "PDF to Excel" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                runOp("pdfToExcel", "{\"pdf\":\"$b64\"}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "converted.xlsx"
                                    resultMime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                    statusText = "Converted ${res.asyncStr("pages")} page(s) to Excel — ${res.asyncStr("rows")} rows — download the .xlsx file."
                                    recordHistory("PDF to Excel", "PDF converted to Excel", "${res.asyncStr("pages")} pages")
                                }
                            }
                            "PDF to PowerPoint" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                runOp("pdfToPptx", "{\"pdf\":\"$b64\"}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "converted.pptx"
                                    resultMime = "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                                    statusText = "Converted ${res.asyncStr("pages")} page(s) to PowerPoint — ${res.asyncStr("slides")} slides, ${res.asyncStr("paragraphs")} paragraphs — download the .pptx file."
                                    recordHistory("PDF to PowerPoint", "PDF converted to PowerPoint", "${res.asyncStr("pages")} pages")
                                }
                            }
                            "Word to PDF" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                runOp("wordToPdf", "{\"docx\":\"$b64\"}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = f.name.substringBeforeLast('.', f.name) + ".pdf"
                                    resultMime = "application/pdf"
                                    statusText = "Converted your Word document to a ${res.asyncStr("pages")}-page PDF — download the PDF file."
                                    recordHistory("Word to PDF", "Word converted to PDF", "${res.asyncStr("pages")} pages")
                                }
                            }
                            "Excel to PDF" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                runOp("excelToPdf", "{\"xlsx\":\"$b64\"}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = f.name.substringBeforeLast('.', f.name) + ".pdf"
                                    resultMime = "application/pdf"
                                    statusText = "Converted your Excel file to a ${res.asyncStr("pages")}-page PDF — download the PDF file."
                                    recordHistory("Excel to PDF", "Excel converted to PDF", "${res.asyncStr("pages")} pages")
                                }
                            }
                            "PowerPoint to PDF" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                runOp("pptxToPdf", "{\"pptx\":\"$b64\"}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = f.name.substringBeforeLast('.', f.name) + ".pdf"
                                    resultMime = "application/pdf"
                                    statusText = "Converted your PowerPoint file to a ${res.asyncStr("pages")}-page PDF — download the PDF file."
                                    recordHistory("PowerPoint to PDF", "PowerPoint converted to PDF", "${res.asyncStr("pages")} pages")
                                }
                            }
                            "Crop PDF" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                val scopeArg = if (cropScope == "page") ",\"scope\":\"page\",\"page\":$cropPage" else ",\"scope\":\"all\""
                                if (cropMode == "manual") {
                                    val mm = 2.83465f
                                    val t = (cropMarginTop.toFloatOrNull() ?: 0f) * mm
                                    val b = (cropMarginBottom.toFloatOrNull() ?: 0f) * mm
                                    val l = (cropMarginLeft.toFloatOrNull() ?: 0f) * mm
                                    val r = (cropMarginRight.toFloatOrNull() ?: 0f) * mm
                                    runOp("cropPdf", "{\"pdf\":\"$b64\",\"margins\":{\"t\":$t,\"b\":$b,\"l\":$l,\"r\":$r}$scopeArg}") { res ->
                                        resultB64 = res.asyncStr("b64")
                                        resultName = "cropped.pdf"
                                        resultMime = "application/pdf"
                                        statusText = "Cropped ${res.asyncStr("pages")} page(s): ${res.asyncStr("before")} pt → ${res.asyncStr("after")} pt — download the cropped PDF."
                                        recordHistory("Crop PDF", "PDF cropped", "${res.asyncStr("pages")} pages")
                                    }
                                } else {
                                    // Flip preview boxes back to
                                    // bottom-left PDF points for the op.
                                    val boxesJson = cropBoxes.entries.joinToString(",") { (p, b) ->
                                        val ph = cropSizes[p]?.second ?: cropPageH
                                        val yBl = ph - b[1] - b[3]
                                        "\"$p\":[${b[0]},$yBl,${b[2]},${b[3]}]"
                                    }
                                    runOp("cropPdf", "{\"pdf\":\"$b64\",\"boxes\":{$boxesJson}$scopeArg}") { res ->
                                        resultB64 = res.asyncStr("b64")
                                        resultName = "cropped.pdf"
                                        resultMime = "application/pdf"
                                        statusText = "Cropped ${res.asyncStr("pages")} page(s): ${res.asyncStr("before")} pt → ${res.asyncStr("after")} pt — download the cropped PDF."
                                        recordHistory("Crop PDF", "PDF cropped", "${res.asyncStr("pages")} pages")
                                    }
                                }
                            }
                            "PDF to Text" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                runOp("pdfToText", "{\"pdf\":\"$b64\"}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "extracted.txt"
                                    resultMime = "text/plain"
                                    resultText = b64Decode(res.asyncStr("b64"))?.decodeToString()
                                    val chars = resultText?.length ?: 0
                                    statusText = "Extracted text from ${res.asyncStr("pages")} page(s) — $chars characters — download the .txt file or copy the text."
                                    recordHistory("PDF to Text", "PDF text extracted", "${res.asyncStr("pages")} pages")
                                }
                            }
                            "Extract Images" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                runOp("extractImages", "{\"pdf\":\"$b64\"}") { res ->
                                    val arr = res["images"] as? kotlinx.serialization.json.JsonArray
                                    extractedImages = arr?.mapNotNull { el ->
                                        val o = el as? kotlinx.serialization.json.JsonObject ?: return@mapNotNull null
                                        val nm = (o["name"] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: return@mapNotNull null
                                        val url = (o["dataUrl"] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: return@mapNotNull null
                                        val pg = (o["page"] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: "?"
                                        val w = (o["w"] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: "?"
                                        val h = (o["h"] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: "?"
                                        Triple(nm, url, "Page $pg · $w×$h")
                                    } ?: emptyList()
                                    extractedBitmaps = extractedImages.mapIndexedNotNull { idx, t ->
                                        decodeBitmapFromDataUrl(t.second)?.let { idx to it }
                                    }.toMap()
                                    statusText = "Found ${extractedImages.size} picture(s) inside ${res.asyncStr("pages")} page(s) — download each picture, or all of them as a ZIP."
                                    recordHistory("Extract Images", "Images extracted from PDF", "${extractedImages.size} images")
                                }
                            }
                            "Resize PDF" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                runOp("resizePdf", "{\"pdf\":\"$b64\",\"size\":\"$resizeSize\"}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = f.name.removeSuffix(".pdf").removeSuffix(".PDF") + "-" + resizeSize.lowercase() + ".pdf"
                                    resultMime = "application/pdf"
                                    val pages = res.asyncStr("pages")
                                    statusText = "Resized $pages page(s) to $resizeSize — download the PDF below."
                                    recordHistory("Resize PDF", "PDF resized to $resizeSize", "$pages pages")
                                }
                            }
                            "Header & Footer" -> scope.launch {
                                if (hfHeader.isBlank() && hfFooter.isBlank()) { errorText = "Type a header or a footer first."; return@launch }
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                val args = "{\"pdf\":\"$b64\",\"header\":\"${pdfJsonEsc(hfHeader.trim())}\",\"footer\":\"${pdfJsonEsc(hfFooter.trim())}\"}"
                                runOp("headerFooterPdf", args) { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = f.name.removeSuffix(".pdf").removeSuffix(".PDF") + "-header-footer.pdf"
                                    resultMime = "application/pdf"
                                    val pages = res.asyncStr("pages")
                                    statusText = "Header & footer added to $pages page(s) — download the PDF below."
                                    recordHistory("Header & Footer", "Header & footer added", "$pages pages")
                                }
                            }
                            "Grayscale PDF" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                runOp("grayscalePdf", "{\"pdf\":\"$b64\"}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = f.name.removeSuffix(".pdf").removeSuffix(".PDF") + "-grayscale.pdf"
                                    resultMime = "application/pdf"
                                    val total = res.asyncStr("totalPages")
                                    val pages = res.asyncStr("pages")
                                    statusText = if (total != pages) "Made $pages of $total page(s) black & white — download the PDF below."
                                        else "Made $pages page(s) black & white — download the PDF below."
                                    recordHistory("Grayscale PDF", "PDF made black & white", "$pages pages")
                                }
                            }
                            "Scan to Text" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                val isPdf = f.name.lowercase().endsWith(".pdf") || f.dataUrlMime().contains("pdf")
                                if (isPdf) {
                                    runOp("ocrPdf", "{\"pdf\":\"$b64\",\"lang\":\"$ocrLang\"}") { res ->
                                        resultB64 = res.asyncStr("b64")
                                        resultName = "scanned-text.txt"
                                        resultMime = "text/plain"
                                        resultText = b64Decode(res.asyncStr("b64"))?.decodeToString()
                                        val chars = resultText?.length ?: 0
                                        val total = res.asyncStr("totalPages")
                                        val pages = res.asyncStr("pages")
                                        statusText = if (total != pages) "Read text from $pages of $total page(s) — $chars characters — download the .txt file or copy the text."
                                            else "Read text from $pages page(s) — $chars characters — download the .txt file or copy the text."
                                        recordHistory("Scan to Text", "Scanned text read", "$pages pages")
                                    }
                                } else {
                                    runOp("ocrImage", "{\"image\":\"$b64\",\"mime\":\"${f.dataUrlMime()}\",\"lang\":\"$ocrLang\"}") { res ->
                                        resultB64 = res.asyncStr("b64")
                                        resultName = "scanned-text.txt"
                                        resultMime = "text/plain"
                                        resultText = b64Decode(res.asyncStr("b64"))?.decodeToString()
                                        val chars = resultText?.length ?: 0
                                        statusText = "Read $chars characters from the photo — download the .txt file or copy the text."
                                        recordHistory("Scan to Text", "Photo text read", "$chars characters")
                                    }
                                }
                            }
                            "Unlock PDF" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                if (unlockPassword.isBlank()) { errorText = "Enter the PDF password first."; return@launch }
                                runOp("unlockPdf", "{\"pdf\":\"$b64\",\"password\":\"${pdfJsonEsc(unlockPassword)}\"}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "unlocked.pdf"
                                    val pages = res.asyncStr("pages")
                                    val total = res.asyncStr("totalPages")
                                    statusText = if (total != pages) "Unlocked $pages of $total pages — download the unlocked PDF."
                                        else "Unlocked $pages page(s) — download the unlocked PDF."
                                    recordHistory("Unlock PDF", "PDF unlocked", "$pages pages")
                                }
                            }
                            "Protect PDF" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                if (protectPassword.length < 4) { errorText = "Use a password of at least 4 characters."; return@launch }
                                if (protectPassword != protectConfirm) { errorText = "The two passwords do not match — type them again."; return@launch }
                                runOp("protectPdf", "{\"pdf\":\"$b64\",\"password\":\"${pdfJsonEsc(protectPassword)}\"}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "protected.pdf"
                                    val pages = res.asyncStr("pages")
                                    statusText = "Locked $pages page(s) with your password — download the protected PDF."
                                    recordHistory("Protect PDF", "PDF protected", "$pages pages")
                                }
                            }
                            "PDF to Images" -> scope.launch {
                                val f = files.first()
                                val b64 = loadFileBase64(f.id) ?: run { errorText = "Could not read the file."; return@launch }
                                runOp("render", "{\"pdf\":\"$b64\",\"scale\":1.6,\"maxPages\":20}") { res ->
                                    val arr = res["images"] as? kotlinx.serialization.json.JsonArray
                                    pageImages = arr?.mapNotNull { (it as? kotlinx.serialization.json.JsonPrimitive)?.content } ?: emptyList()
                                    pageBitmaps = pageImages.mapIndexedNotNull { idx, u ->
                                        decodeBitmapFromDataUrl(u)?.let { idx to it }
                                    }.toMap()
                                    val totalPages = res.asyncStr("pages")
                                    statusText = "Rendered ${pageImages.size} of $totalPages page(s) as images."
                                    recordHistory("PDF to Images", "PDF rendered", "${pageImages.size} pages")
                                }
                            }
                            "Images to PDF" -> scope.launch {
                                busy = true
                                val imgs = ArrayList<String>()
                                for (f in files) {
                                    val b = loadFileBase64(f.id)
                                    if (b == null) { busy = false; errorText = "Could not read ${f.name}."; return@launch }
                                    val mime = if (f.dataUrlMime().contains("png")) "image/png" else "image/jpeg"
                                    imgs.add("{\"b64\":\"$b\",\"mime\":\"$mime\"}")
                                }
                                busy = false
                                runOp("imagesToPdf", "{\"images\":[${imgs.joinToString(",")}]}") { res ->
                                    resultB64 = res.asyncStr("b64")
                                    resultName = "images.pdf"
                                    statusText = "Created a ${res.asyncStr("pages")}-page PDF from ${files.size} image(s)."
                                    recordHistory("Images to PDF", "PDF created", "${files.size} images")
                                }
                            }
                        }
                    }
                    if (selectedTool == "Merge PDF" && files.isNotEmpty() && files.size < 2) {
                        Text("Merge needs at least 2 PDFs — upload one more file.",
                            fontSize = 12.5.sp, color = MutedText)
                    }
                    if (busy) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = PurplePrimary, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(9.dp))
                            Text("Working…", fontSize = 13.sp, color = MutedText)
                        }
                    }
                    if (errorText != null) Text(errorText!!, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    if (statusText != null) Text(statusText!!, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF15803D))
                    if (resultB64 != null) {
                        Button(
                            onClick = {
                                val okDl = downloadFileBase64(resultName, resultB64!!, resultMime)
                                state.toast(if (okDl) "Downloaded $resultName" else "Download didn't work — please try again")
                            },
                            shape = RoundedCornerShape(11.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) { Text("Download $resultName", fontWeight = FontWeight.SemiBold) }
                    }
                    if (resultText != null) {
                        OutlinedButton(
                            onClick = {
                                val ok = copyTextToClipboard(resultText!!)
                                state.toast(if (ok) "Text copied to clipboard" else "Copy didn't work — download the .txt file instead")
                            },
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) { Text("Copy text", fontWeight = FontWeight.SemiBold) }
                        // Show the text on screen too (first 4,000 chars) so
                        // the user can check it before copying — the full
                        // text is in the downloaded .txt file.
                        val shown = resultText!!.take(4000)
                        Text(shown, fontSize = 13.sp, color = NavyText)
                        if (resultText!!.length > 4000) Text("… (full text in the downloaded file)", fontSize = 12.sp, color = MutedText)
                    }
                    pageImages.forEachIndexed { i, url ->
                        val bmp = pageBitmaps[i]
                        WhiteCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                if (bmp != null) {
                                    androidx.compose.foundation.Image(
                                        bmp, contentDescription = "Page ${i + 1}",
                                        modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp)
                                            .clip(RoundedCornerShape(8.dp)).background(Color(0xFFF3F2FA))
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        val okDl = downloadFileBase64("page-${i + 1}.png", url.substringAfter(",", ""), "image/png")
                                        state.toast(if (okDl) "Downloaded page-${i + 1}.png" else "Download didn't work — please try again")
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) { Text("Download Page ${i + 1} (PNG)", fontSize = 12.5.sp) }
                            }
                        }
                    }
                    if (extractedImages.size > 1) {
                        Button(
                            onClick = {
                                fun esc(s: String) = s.replace("\\", "\\\\").replace("\"", "\\\"")
                                val entries = extractedImages.joinToString(",") { t ->
                                    "{\"name\":\"${esc(t.first)}\",\"b64\":\"${t.second.substringAfter(",", "")}\"}"
                                }
                                zipDownload("extracted-images.zip", "[$entries]")
                                state.toast("Downloading extracted-images.zip")
                            },
                            shape = RoundedCornerShape(11.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) { Text("Download All as ZIP", fontWeight = FontWeight.SemiBold) }
                    }
                    extractedImages.forEachIndexed { i, t ->
                        val bmp = extractedBitmaps[i]
                        WhiteCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                if (bmp != null) {
                                    androidx.compose.foundation.Image(
                                        bmp, contentDescription = t.first,
                                        modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp)
                                            .clip(RoundedCornerShape(8.dp)).background(Color(0xFFF3F2FA))
                                    )
                                }
                                Text(t.third, fontSize = 12.sp, color = MutedText)
                                OutlinedButton(
                                    onClick = {
                                        val okDl = downloadFileBase64(t.first, t.second.substringAfter(",", ""), "image/png")
                                        state.toast(if (okDl) "Downloaded ${t.first}" else "Download didn't work — please try again")
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) { Text("Download ${t.first}", fontSize = 12.5.sp) }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

/* ---------------- 5) Spin & Earn (COIN wheel — app v51 wala hi, real engine) ---------------- */

// Aam pahiye ke hisse aur rang — Android app ke CoinSpinLogic wale
// hi (kram: 1, 5, 10, 2, 20, 15, 100, 200; gehre jewel rang, 100/200
// ke liye sona + kansya, premium look). Har hisse par sunehra sikka +
// sirf number banta hai — ₹ ka nishan pahiye par KABHI nahi (spin
// sirf coins deta hai; 100/200 durlabh hain, ~1% har ek, 2026-12-03).
val CoinWheelSegments: List<Int> = qrmaster.web.data.CoinSpinLogic.SEGMENTS
val CoinWheelColors = listOf(
    Color(0xFF1D4ED8), Color(0xFF047857), Color(0xFFBE123C),
    Color(0xFF6D28D9), Color(0xFF0F766E), Color(0xFF3730A3),
    Color(0xFFCA8A04), Color(0xFF92400E)
)

// Special Spin pahiya (100/200) — gehri kansya + sunehra, aam
// pahiye se alag aur premium (app ke SPECIAL_SEGMENT_COLORS wale hi).
val SpecialWheelSegments: List<Int> = qrmaster.web.data.CoinSpinLogic.SPECIAL_SEGMENTS
val SpecialWheelColors = listOf(Color(0xFF92400E), Color(0xFFB45309))

/** Prize call pending reh gaya ho to usi spin ki tasdeek ki chaabi —
 *  key dobara bhejne par Worker wahi inaam lautata hai (dobara
 *  credit nahi), isliye naya spin kharch kiye bina "Collect" hota hai. */
data class PendingSpinPrize(
    val key: String,
    val spinDate: String,
    val usedToday: Int,
    val giftUsed: Int
)

/**
 * Sona sikka — PROPER coin logo (Ayan 2026-11-28: "coin ka proper
 * logo banao, lage ki coin hai"). EK hi drawing har jagah: header
 * chip, pahiye ka coin hissa, Your Coins card, Coins page aur
 * coin-jeet ka natija. Pehchan: sunehra radial rang, utha hua mota
 * kinara (rim) jisme kinare ki khaanch (reeding), andar ki ring,
 * ubhra hua tara (embossed star) aur upar-bayein chamak. Coin par
 * ₹ ka nishan KABHI nahi — ₹ sirf rupaye wale hisso par rehta hai.
 */
fun DrawScope.drawGoldCoin(center: Offset, radius: Float) {
    val r = radius
    val coinPath = Path().apply {
        addOval(Rect(Offset(center.x - r, center.y - r), Offset(center.x + r, center.y + r)))
    }
    // Sikke ka pith: halke kendr se gehare kinare tak sunehra rang
    // aur upar-bayein chamak — dono coin ke ghare ke andar (clip).
    clipPath(coinPath) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF7CC), Color(0xFFFFD54F),
                    Color(0xFFFFB300), Color(0xFFE08A00)
                ),
                center = Offset(center.x - r * 0.35f, center.y - r * 0.35f),
                radius = r * 1.65f
            ),
            radius = r, center = center
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.55f),
                    Color.White.copy(alpha = 0f)
                ),
                center = Offset(center.x - r * 0.38f, center.y - r * 0.45f),
                radius = r * 0.62f
            ),
            radius = r * 0.62f,
            center = Offset(center.x - r * 0.38f, center.y - r * 0.45f)
        )
    }
    // Utha hua mota kinara (rim) — gehara sunehra ghata + halki si
    // andar wali chamak-rekha.
    drawCircle(
        Color(0xFF9C6B00), radius = r * 0.93f, center = center,
        style = Stroke(width = r * 0.14f)
    )
    drawCircle(
        Color(0xFFFFE082), radius = r * 0.855f, center = center,
        style = Stroke(width = r * 0.03f)
    )
    // Kinare ki khaanch (reeding): ghare bhar me chhoti gehri rekhaen.
    val notches = 28
    for (n in 0 until notches) {
        val a = n * (2.0 * PI / notches)
        val c1 = Offset(
            center.x + (cos(a) * r * 0.885f).toFloat(),
            center.y + (sin(a) * r * 0.885f).toFloat()
        )
        val c2 = Offset(
            center.x + (cos(a) * r * 0.975f).toFloat(),
            center.y + (sin(a) * r * 0.975f).toFloat()
        )
        drawLine(
            Color(0xFF7A5200).copy(alpha = 0.45f), c1, c2,
            strokeWidth = maxOf(0.8f, r * 0.045f)
        )
    }
    // Andar ki ring.
    drawCircle(
        Color(0xFFC07D00), radius = r * 0.70f, center = center,
        style = Stroke(width = r * 0.06f)
    )
    drawCircle(
        Color(0xFFFFECB3).copy(alpha = 0.8f), radius = r * 0.75f, center = center,
        style = Stroke(width = r * 0.022f)
    )
    // Ubhra hua tara (embossed star): neeche gehara saaya, upar
    // halka tara — dabi hui mohar jaisa asar.
    drawPath(coinStarPath(Offset(center.x, center.y + r * 0.05f), r * 0.40f), Color(0xFFA66A00))
    drawPath(coinStarPath(center, r * 0.40f), Color(0xFFFFE066))
}

/** Panch-nok tara ka path — coin ke ubhre nishan ke liye. */
private fun coinStarPath(center: Offset, outerR: Float): Path {
    val p = Path()
    val innerR = outerR * 0.45f
    for (i in 0 until 10) {
        val a = -PI / 2 + i * (PI / 5)
        val rad = if (i % 2 == 0) outerR else innerR
        val x = center.x + (cos(a) * rad).toFloat()
        val y = center.y + (sin(a) * rad).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}

@Composable
fun CoinBadge(size: androidx.compose.ui.unit.Dp = 18.dp) {
    Canvas(Modifier.size(size)) {
        drawGoldCoin(
            Offset(this.size.width / 2f, this.size.height / 2f),
            this.size.minDimension / 2f
        )
    }
}

// ── Google ka ASAL "G" logo (chaar rang) — resmi Google "G" SVG ke
// hi path (48×48 canvas), Compose Canvas par asal code se bane hue;
// koi image file/hotlink nahi. Rang Google ke resmi: #FFC107
// (peela), #FF3D00 (laal), #4CAF50 (hara), #1976D2 (neela). Path
// data absolute M/L/C/Z roop me hai (usi resmi aakaar ka converted
// roop — gol hisse cubic vakr se bane hain), isliye chhota parser
// kaafi hai.
private val GOOGLE_G_PATHS: List<Pair<Long, String>> = listOf(
    0xFFFFC107L to "M 43.609375 20.082031 L 42 20.082031 L 42 20 L 24 20 L 24 28 L 35.304688 28 C 33.652344 32.65625 29.222656 36 24 36 C 17.371094 36 12 30.628906 12 24 C 12 17.371094 17.371094 12 24 12 C 27.058594 12 29.84375 13.152344 31.960938 15.039063 L 37.617188 9.382813 C 34.046875 6.054688 29.269531 4 24 4 C 12.953125 4 4 12.953125 4 24 C 4 35.046875 12.953125 44 24 44 C 35.046875 44 44 35.046875 44 24 C 44 22.660156 43.863281 21.351563 43.609375 20.082031 Z",
    0xFFFF3D00L to "M 6.304688 14.691406 L 12.878906 19.511719 C 14.65625 15.109375 18.960938 12 24 12 C 27.058594 12 29.84375 13.152344 31.960938 15.039063 L 37.617188 9.382813 C 34.046875 6.054688 29.269531 4 24 4 C 16.316406 4 9.65625 8.335938 6.304688 14.691406 Z",
    0xFF4CAF50L to "M 24 44 C 29.164063 44 33.859375 42.023438 37.410156 38.808594 L 31.21875 33.570313 C 29.210938 35.089844 26.714844 36 24 36 C 18.796875 36 14.382813 32.683594 12.71875 28.054688 L 6.195313 33.078125 C 9.503906 39.554688 16.226563 44 24 44 Z",
    0xFF1976D2L to "M 43.609375 20.082031 L 42 20.082031 L 42 20 L 24 20 L 24 28 L 35.304688 28 C 34.511719 30.238281 33.070313 32.164063 31.214844 33.570313 C 31.21875 33.570313 31.21875 33.570313 31.21875 33.570313 L 37.410156 38.808594 C 36.972656 39.203125 44 34 44 24 C 44 22.660156 43.863281 21.351563 43.609375 20.082031 Z"
)

/** Absolute M/L/C/Z wale SVG path data ko Compose Path me badlo. */
private fun svgPathCompose(pathData: String, scale: Float): Path {
    val tokens = Regex("[MLCZ]|\\d*\\.?\\d+").findAll(pathData).map { it.value }.toList()
    val p = Path()
    var i = 0
    var cmd = 'M'
    fun num(): Float = tokens[i++].toFloat() * scale
    while (i < tokens.size) {
        val t = tokens[i]
        if (t.length == 1 && (t[0] == 'M' || t[0] == 'L' || t[0] == 'C' || t[0] == 'Z')) {
            cmd = t[0]; i++
        }
        when (cmd) {
            'M' -> { p.moveTo(num(), num()); cmd = 'L' }
            'L' -> p.lineTo(num(), num())
            'C' -> p.cubicTo(num(), num(), num(), num(), num(), num())
            'Z' -> p.close()
        }
    }
    return p
}

@Composable
fun GoogleGLogo(size: androidx.compose.ui.unit.Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 48f
        for ((argb, d) in GOOGLE_G_PATHS) {
            drawPath(svgPathCompose(d, s), Color(argb))
        }
    }
}


@Composable
fun SpinScreen(state: AppState) {
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    var snapshot by remember { mutableStateOf<qrmaster.web.data.EarnSnapshot?>(null) }
    var snapLoading by remember { mutableStateOf(false) }
    var spinning by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf<String?>(null) }
    var checkingIn by remember { mutableStateOf(false) }
    val textMeasurer = rememberTextMeasurer()

    suspend fun reloadSnapshot() {
        snapLoading = true
        snapshot = try { EarnApi.loadSnapshot() } catch (e: Exception) { null }
        snapLoading = false
    }
    LaunchedEffect(state.user) {
        if (state.user != null) reloadSnapshot()
    }

    // ── Coin pravah (2026-12-02): spin = SIRF coins (app v51 parity) ──
    var adToken by remember { mutableStateOf<String?>(null) }
    var adStepDone by remember { mutableStateOf(0) }
    var adSecondsLeft by remember { mutableStateOf(0) }
    var adBusy by remember { mutableStateOf(false) }
    var adCapReached by remember { mutableStateOf(false) }
    // Ad-step tasdeek (2026-12-03): countdown tabhi ginati hai jab
    // user asal me sponsor tab par raha ho. adCounting = verifier
    // chal raha hai; adAwayMs = is step me page se door bita samay;
    // adUserAway = is pal user sponsor tab par hai (UI sandesh ke liye).
    var adCounting by remember { mutableStateOf(false) }
    var adAwayMs by remember { mutableStateOf(0) }
    var adUserAway by remember { mutableStateOf(false) }
    var resultCoinWin by remember { mutableStateOf(false) }
    // Pahiya abhi Special mode me hai kya (100/200 wala kansya pahiya).
    var wheelSpecial by remember { mutableStateOf(false) }
    // Prize call ka jawab na aaya ho to usi spin ki pending tasdeek —
    // key wahi, naya spin kharch nahi hota.
    var pendingPrize by remember { mutableStateOf<PendingSpinPrize?>(null) }

    // Pahiye ko diye hisse par ghumao (faisla pehle, animation baad
    // me — app parity). segDeg: aam 60°, Special 180°.
    suspend fun animateWheelTo(segIndex: Int, segDeg: Float) {
        val current = rotation.value
        val segCenter = segIndex * segDeg + segDeg / 2f
        val targetMod = (360f - segCenter) % 360f
        val currentMod = ((current % 360f) + 360f) % 360f
        var delta = targetMod - currentMod
        if (delta < 0) delta += 360f
        val target = current + 360f * 5 + delta
        rotation.animateTo(
            target,
            animationSpec = tween(
                durationMillis = 7000,
                easing = CubicBezierEasing(0.12f, 0.8f, 0.08f, 1f)
            )
        )
    }

    // Ek asal spin — Spin button aur ad-unlock ke baad ka auto-spin,
    // dono yahi chalate hain. Inaam hamesha Worker tay karke credit
    // karta hai; pahiya usi credit hue hisse par rukta hai.
    fun startSpin() {
        if (spinning) return
        spinning = true
        resultText = null
        resultCoinWin = false
        pendingPrize = null
        wheelSpecial = false
        scope.launch {
            when (val r = EarnApi.spin()) {
                is EarnApi.SpinOutcome.Ok -> {
                    val coinCfg0 = snapshot?.cfg?.coins ?: CoinWebConfig()
                    // Pehla spin poora — welcome coins ka daava Worker
                    // se (server hi faisla karta hai: ek baar, device
                    // lock ke saath). Animation ke saath-saath chalta
                    // hai, use rokta nahi (app parity).
                    if (r.wasFirstSpin && coinCfg0.enabled) {
                        scope.launch {
                            val w = CoinsApi.claimWelcome()
                            if (w.ok && !w.bool("duplicate") && w.lng("grantedCoins") > 0) {
                                state.toast("+${w.lng("grantedCoins")} Welcome Coins added! See the Coins page.")
                                state.refreshCoinBalance()
                            }
                        }
                    }
                    val prize = r.prizeCoins
                    if (prize != null) {
                        animateWheelTo(r.segmentIndex, 60f)
                        resultCoinWin = true
                        resultText = "You won $prize Coins!"
                    } else {
                        // Spin record ho gaya, prize ka jawab nahi
                        // aaya — pahiya NAHI ghumega (natija pata hi
                        // nahi); user "Collect Coins" se usi spin ke
                        // coins confirm karega.
                        pendingPrize = PendingSpinPrize(
                            r.pendingKey ?: "", r.todayStr, r.verifyUsedToday, r.verifyGiftUsed
                        )
                        resultText = "Your spin is saved — tap Collect Coins to see your prize."
                    }
                    reloadSnapshot()
                    state.refreshProfile()
                    state.refreshCoinBalance()
                }
                is EarnApi.SpinOutcome.Rejected -> {
                    resultText = null
                    state.toast(r.message)
                    reloadSnapshot()
                }
            }
            spinning = false
        }
    }

    // Pending prize ki tasdeek — wahi key, koi naya spin kharch nahi.
    fun collectPendingPrize() {
        val p = pendingPrize ?: return
        if (spinning) return
        spinning = true
        scope.launch {
            val r = EarnApi.confirmSpinPrize(p.key, p.spinDate, p.usedToday, p.giftUsed)
            if (r.ok) {
                pendingPrize = null
                wheelSpecial = false
                animateWheelTo(r.segmentIndex, 60f)
                resultCoinWin = true
                resultText = "You won ${r.prizeCoins} Coins!"
                reloadSnapshot()
                state.refreshProfile()
                state.refreshCoinBalance()
            } else {
                state.toast("Could not confirm yet — please try again in a moment.")
            }
            spinning = false
        }
    }

    // Special Spin — referral se mila hua; kansya pahiya (100/200),
    // roz ki 20-coin seema se bahar. Faisla Worker ka special mode.
    fun startSpecialSpin() {
        if (spinning) return
        spinning = true
        resultText = null
        resultCoinWin = false
        pendingPrize = null
        scope.launch {
            when (val r = EarnApi.specialSpin()) {
                is EarnApi.SpecialSpinOutcome.Ok -> {
                    wheelSpecial = true
                    animateWheelTo(r.segmentIndex, 180f)
                    resultCoinWin = true
                    resultText = "Special Spin — you won ${r.prizeCoins} Coins!"
                    reloadSnapshot()
                    state.refreshProfile()
                    state.refreshCoinBalance()
                }
                is EarnApi.SpecialSpinOutcome.Rejected -> {
                    resultText = null
                    state.toast(r.message)
                    reloadSnapshot()
                }
            }
            spinning = false
        }
    }

    // Sponsor tab kholo — asal me khula ya nahi, wohi jawab lautao.
    // Pehle ye jawab fek diya jata tha: popup block ho jaye to bhi
    // countdown chal padta tha aur step gin liya jata tha, jabki
    // user ne koi ad dekha hi nahi (Ayan ki shikayat, 2026-12-03).
    fun openSponsored(): Boolean {
        val url = snapshot?.cfg?.coins?.adSpinSmartlinkUrl?.takeIf { it.isNotBlank() } ?: return false
        return try { openExternal(url) } catch (e: Exception) { false }
    }

    // Countdown khatm — chal raha step server par poora karo.
    fun completeAdStep() {
        val t = adToken ?: return
        if (adBusy) return
        adBusy = true
        scope.launch {
            val r = CoinsApi.adStep(t)
            adBusy = false
            val coinCfg0 = snapshot?.cfg?.coins ?: CoinWebConfig()
            when {
                r.ok && r.bool("unlocked") -> {
                    adToken = null
                    adStepDone = 0
                    val usedTodayCount = r.lng("todayCount").toInt()
                    if (usedTodayCount >= coinCfg0.webSpinAdDailyCap) adCapReached = true
                    state.toast("Ad spin unlocked — spinning now!")
                    reloadSnapshot()
                    startSpin()
                }
                r.ok -> {
                    adStepDone = 1
                    state.toast("Ad 1 of 2 done — one more ad for your spin.")
                }
                else -> {
                    if (r.errorCode == "spin_ad_daily_cap") adCapReached = true
                    if (r.errorCode == "token_used" || r.errorCode == "token_expired" ||
                        r.errorCode == "invalid_token"
                    ) {
                        adToken = null
                        adStepDone = 0
                    }
                    state.toast(coinErrorMessage(r.errorCode, coinCfg0))
                }
            }
        }
    }

    // Watch-Ads-&-Spin shuru: PEHLE sponsor tab (click ke gesture ke
    // andar — network ke baad kholne par browser use popup samajh kar
    // rok deta tha), tab khule tabhi server token + tasdeek-wala
    // countdown. Tab na khule to na token, na ginati — sirf saaf
    // sandesh ki pop-ups allow karke dobara koshish kare.
    fun startAdFlow() {
        if (adBusy || spinning) return
        if (!openSponsored()) {
            state.toast("The sponsor page could not be opened — please allow pop-ups for Kitnook, then try again.")
            return
        }
        adBusy = true
        scope.launch {
            val r = CoinsApi.adStart()
            adBusy = false
            val coinCfg0 = snapshot?.cfg?.coins ?: CoinWebConfig()
            if (!r.ok) {
                if (r.errorCode == "spin_ad_daily_cap") adCapReached = true
                state.toast(coinErrorMessage(r.errorCode, coinCfg0))
                return@launch
            }
            adToken = r.str("token")
            adStepDone = 0
            adSecondsLeft = 15
            adCounting = true
        }
    }

    // Tasdeek na mile to step GINA NAHI jata: token yahi chhod do
    // (server par woh khud expire ho jayega, adStep kabhi call nahi
    // hota — isiliye koi count nahi badhta).
    fun failAdStep() {
        adToken = null
        adStepDone = 0
        adSecondsLeft = 0
        adUserAway = false
        state.toast("Ad step not counted — the sponsor page was not open long enough. Please keep it open for the full time, then try again.")
    }

    // Tasdeek-wala countdown (2026-12-03): 15 second ka timer sirf
    // ghadi nahi hai — har 200ms par asal signal naapa jata hai ki
    // user is page se door (sponsor tab par) hai ya nahi. Kul door-
    // samay 10 second se kam raha to step poora NAHI hota: bina ad
    // dekhe ginati badhna hi asal bug tha (timer andha chalta tha,
    // sponsor tab khule ya na khule, step gin liya jata tha).
    LaunchedEffect(adCounting) {
        if (!adCounting) return@LaunchedEffect
        adAwayMs = 0
        var elapsed = 0
        while (elapsed < 15000) {
            delay(200)
            elapsed += 200
            val away = try { isPageAway() } catch (e: Exception) { false }
            adUserAway = away
            if (away) adAwayMs += 200
            adSecondsLeft = 15 - elapsed / 1000
        }
        adCounting = false
        adUserAway = false
        if (adAwayMs >= 10000) completeAdStep() else failAdStep()
    }

    val snap = snapshot
    val checkedIn = snap?.checkedIn == true
    val spinsLeft = snap?.spinsLeft ?: 0

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item { Spacer(Modifier.height(2.dp)) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                QrIcon(IconKind.Gift, PurplePrimary, size = 30.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Spin & Earn", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = NavyText)
                    Text("Spin the wheel and win coins on every spin!", fontSize = 12.5.sp, color = MutedText)
                }
            }
        }
        item {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 860.dp
                val wheelBox: @Composable () -> Unit = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(330.dp), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val radius = size.minDimension / 2f - 6f
                                // Kaunsa pahiya: aam (6 hisse, jewel rang)
                                // ya Special (2 hisse, kansya/sunehra).
                                val wSegments = if (wheelSpecial) SpecialWheelSegments else CoinWheelSegments
                                val wColors = if (wheelSpecial) SpecialWheelColors else CoinWheelColors
                                val segDeg = 360f / wSegments.size
                                // Dhaatu-sunehra kinara (rim): gehri
                                // kansya rekha + chamakti sunehri patti.
                                drawCircle(Color(0xFF8A6D1F), radius = radius + 5f, center = Offset(cx, cy))
                                drawCircle(Color(0xFFD4AF37), radius = radius + 3f, center = Offset(cx, cy))
                                drawCircle(Color(0xFFFFF7E0), radius = radius, center = Offset(cx, cy))
                                for (i in wSegments.indices) {
                                    drawArc(
                                        color = wColors[i],
                                        startAngle = -90f + i * segDeg + rotation.value,
                                        sweepAngle = segDeg,
                                        useCenter = true,
                                        topLeft = Offset(cx - radius + 4f, cy - radius + 4f),
                                        size = Size((radius - 4f) * 2, (radius - 4f) * 2)
                                    )
                                }
                                for (i in wSegments.indices) {
                                    withTransform({
                                        rotate(i * segDeg + segDeg / 2f + rotation.value, Offset(cx, cy))
                                    }) {
                                        // Har hisse ka chehra: PROPER
                                        // sunehra sikka (tara wala) +
                                        // uske neeche sirf NUMBER.
                                        // ₹ ka nishan pahiye par kabhi
                                        // nahi — spin sirf coins deta hai.
                                        drawGoldCoin(
                                            Offset(cx, cy - radius * 0.815f),
                                            radius * if (wheelSpecial) 0.13f else 0.108f
                                        )
                                        val label = wSegments[i].toString()
                                        val layout = textMeasurer.measure(
                                            label,
                                            style = TextStyle(
                                                color = Color.White,
                                                fontSize = if (wheelSpecial) 21.sp else 16.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        drawText(
                                            layout,
                                            topLeft = Offset(
                                                cx - layout.size.width / 2f,
                                                cy - radius * 0.665f
                                            )
                                        )
                                    }
                                }
                                // Kendr: sunehri ring + gehra hub.
                                drawCircle(Color(0xFFD4AF37), radius = 37f, center = Offset(cx, cy))
                                drawCircle(PurplePrimary, radius = 34f, center = Offset(cx, cy))
                                drawCircle(Color.White, radius = 34f, center = Offset(cx, cy), style = Stroke(width = 3f))
                            }
                            Text("SPIN", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            Canvas(Modifier.size(26.dp).align(Alignment.TopCenter).offset(y = (-2).dp)) {
                                val path = androidx.compose.ui.graphics.Path()
                                path.moveTo(size.width / 2f, size.height)
                                path.lineTo(0f, 0f)
                                path.lineTo(size.width, 0f)
                                path.close()
                                drawPath(path, Color(0xFFDC2626))
                            }
                        }
                        if (resultText != null) {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (resultCoinWin) {
                                    CoinBadge(36.dp)
                                    Spacer(Modifier.width(9.dp))
                                }
                                Text(resultText!!, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PurplePrimary)
                            }
                        }
                        if (pendingPrize != null) {
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { collectPendingPrize() },
                                enabled = !spinning,
                                shape = RoundedCornerShape(11.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB45309)),
                                modifier = Modifier.height(44.dp)
                            ) {
                                if (spinning) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp))
                                else Text("Collect Coins", fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                            }
                        }
                    }
                }
                val sidePanel: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(13.dp), modifier = Modifier.widthIn(max = 330.dp)) {
                        WhiteCard(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                QrIcon(IconKind.Check, PurplePrimary, size = 18.dp)
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    when {
                                        state.user == null -> "Login to see your spins"
                                        snapLoading && snap == null -> "Loading your spins…"
                                        snap == null -> "Could not load — pull the page again"
                                        else -> "Spins Left Today:  $spinsLeft"
                                    },
                                    fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = NavyText
                                )
                            }
                            if (snap != null) {
                                val dailyTotal = if (snap.premium) snap.cfg.spin.dailyPremium else snap.cfg.spin.dailyFree
                                Text(
                                    "Daily spins: ${snap.dailyLeft} of $dailyTotal" +
                                        (if (snap.giftSpins > 0) "  •  Gift spins: ${snap.giftSpins}" else "") +
                                        (if (snap.user.checkinStreak > 0) "  •  Streak: ${snap.user.checkinStreak} day(s)" else ""),
                                    fontSize = 12.sp, color = MutedText,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp)
                                )
                                if (snap.extraGranted > 0) {
                                    Text(
                                        "Bonus spins (${snap.extraGranted}) are spent in the Android app.",
                                        fontSize = 11.5.sp, color = MutedText,
                                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 11.dp)
                                    )
                                } else {
                                    Spacer(Modifier.height(5.dp))
                                }
                            }
                        }
                        when {
                            state.user == null -> {
                                Button(
                                    onClick = { state.navigate(Screen.Login) },
                                    shape = RoundedCornerShape(11.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                    modifier = Modifier.fillMaxWidth().height(46.dp)
                                ) { Text("Login to Spin", fontWeight = FontWeight.SemiBold) }
                            }
                            snap?.cfg?.earnPaused == true -> {
                                Text(
                                    qrmaster.web.data.PAUSED_MSG,
                                    fontSize = 13.sp, color = Color(0xFFB45309), fontWeight = FontWeight.SemiBold
                                )
                            }
                            snap?.user?.walletFrozen == true -> {
                                Text(
                                    "❄️ Your wallet is frozen" +
                                        (snap?.user?.walletFreezeReason?.takeIf { it.isNotBlank() }?.let { " — $it" } ?: "") +
                                        ". Earning is paused until it is unfrozen.",
                                    fontSize = 13.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold
                                )
                            }
                            snap?.earnBanned == true -> {
                                Text(
                                    qrmaster.web.data.BAN_MSG,
                                    fontSize = 13.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold
                                )
                            }
                            !checkedIn -> {
                                Button(
                                    onClick = {
                                        checkingIn = true
                                        scope.launch {
                                            when (val r = EarnApi.checkIn()) {
                                                is EarnApi.CheckInOutcome.Ok -> {
                                                    state.toast(
                                                        if (r.milestone) "🎉 ${r.streak}-day streak! Checked in."
                                                        else "Checked in for today — spins unlocked!"
                                                    )
                                                    reloadSnapshot()
                                                    state.refreshProfile()
                                                }
                                                is EarnApi.CheckInOutcome.Rejected -> state.toast(r.message)
                                            }
                                            checkingIn = false
                                        }
                                    },
                                    enabled = !checkingIn,
                                    shape = RoundedCornerShape(11.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                    modifier = Modifier.fillMaxWidth().height(46.dp)
                                ) {
                                    if (checkingIn) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(19.dp))
                                    else Text("Daily Check-In", fontWeight = FontWeight.SemiBold)
                                }
                                Text(
                                    "Check in first — spins unlock after today's check-in, just like the app.",
                                    fontSize = 12.sp, color = MutedText
                                )
                            }
                            else -> {
                                // Spin button hamesha rehta hai (Ayan ka
                                // final pravah 2026-11-28): free spin
                                // khatm ho to yahi button ads ke badle
                                // spin deta hai — 2 sponsored steps = 1
                                // spin, roz webSpinAdDailyCap tak.
                                val coinCfg = snap?.cfg?.coins ?: CoinWebConfig()
                                val adFlowAvailable = coinCfg.enabled &&
                                    coinCfg.webSpinAdEnabled &&
                                    coinCfg.adSpinSmartlinkUrl.isNotBlank()
                                when {
                                    adToken != null -> {
                                        // Ad pravah chal raha hai.
                                        if (adSecondsLeft > 0) {
                                            Button(
                                                onClick = {},
                                                enabled = false,
                                                shape = RoundedCornerShape(11.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                                modifier = Modifier.fillMaxWidth().height(46.dp)
                                            ) {
                                                Text(
                                                    "Sponsored visit — ${adSecondsLeft}s…",
                                                    fontWeight = FontWeight.SemiBold, fontSize = 15.sp
                                                )
                                            }
                                            Text(
                                                if (adUserAway)
                                                    "You are on the sponsor page — stay there until the timer ends."
                                                else
                                                    "The sponsor page is open in a new tab — go to it and stay there until the timer ends. This step counts only while you are on it.",
                                                fontSize = 12.sp, color = MutedText
                                            )
                                        } else if (adStepDone == 1) {
                                            Button(
                                                onClick = {
                                                    if (openSponsored()) {
                                                        adSecondsLeft = 15
                                                        adCounting = true
                                                    } else {
                                                        state.toast("The sponsor page could not be opened — please allow pop-ups for Kitnook, then try again.")
                                                    }
                                                },
                                                enabled = !adBusy,
                                                shape = RoundedCornerShape(11.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                                modifier = Modifier.fillMaxWidth().height(46.dp)
                                            ) {
                                                if (adBusy) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(19.dp))
                                                else Text("Watch Ad 2 of 2", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                            }
                                            Text(
                                                "Ad 1 of 2 done — one more ad for your spin.",
                                                fontSize = 12.sp, color = MutedText
                                            )
                                        } else if (adBusy) {
                                            Button(
                                                onClick = {},
                                                enabled = false,
                                                shape = RoundedCornerShape(11.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                                modifier = Modifier.fillMaxWidth().height(46.dp)
                                            ) {
                                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(19.dp))
                                            }
                                        } else {
                                            Button(
                                                onClick = { completeAdStep() },
                                                shape = RoundedCornerShape(11.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                                modifier = Modifier.fillMaxWidth().height(46.dp)
                                            ) {
                                                Text("Continue", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                            }
                                        }
                                    }
                                    spinsLeft > 0 -> {
                                        Button(
                                            onClick = { startSpin() },
                                            enabled = !spinning && snap != null,
                                            shape = RoundedCornerShape(11.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                            modifier = Modifier.fillMaxWidth().height(46.dp)
                                        ) {
                                            if (spinning) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(19.dp))
                                            else Text("Spin Now", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                        }
                                    }
                                    adCapReached -> {
                                        Button(
                                            onClick = {},
                                            enabled = false,
                                            shape = RoundedCornerShape(11.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                            modifier = Modifier.fillMaxWidth().height(46.dp)
                                        ) {
                                            Text("Spin Now", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                        }
                                        Text(
                                            "Free Ads Limit (10 spins a day) reached — spins resume tomorrow. Come back tomorrow, or go Premium for more daily spins.",
                                            fontSize = 12.sp, color = MutedText
                                        )
                                    }
                                    adFlowAvailable -> {
                                        Button(
                                            onClick = { startAdFlow() },
                                            enabled = !adBusy && !spinning && snap != null,
                                            shape = RoundedCornerShape(11.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                            modifier = Modifier.fillMaxWidth().height(46.dp)
                                        ) {
                                            if (adBusy) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(19.dp))
                                            else Text("Watch Ads & Spin", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                        }
                                        Text(
                                            "Free spins finished. Watch 2 short sponsored ads to unlock one more spin — the sponsor page opens in a new tab; stay 15 seconds on each step, then the wheel spins.",
                                            fontSize = 12.sp, color = MutedText
                                        )
                                    }
                                    else -> {
                                        Button(
                                            onClick = { startSpin() },
                                            enabled = !spinning && snap != null,
                                            shape = RoundedCornerShape(11.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                            modifier = Modifier.fillMaxWidth().height(46.dp)
                                        ) {
                                            if (spinning) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(19.dp))
                                            else Text("Spin Now", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                        }
                                        Text(
                                            "No spins left today. Come back tomorrow — or go Premium for 5 spins a day.",
                                            fontSize = 12.sp, color = MutedText
                                        )
                                    }
                                }
                            }
                        }
                        if ((snap?.user?.specialSpins ?: 0) > 0) {
                            // Special Spin card — referral se mila hua
                            // santulan (app ke saath EK hi khaata:
                            // users.specialSpins, Worker hi ghata kar
                            // inaam deta hai). Roz ki seema se bahar.
                            WhiteCard(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CoinBadge(30.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text("Special Spin", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
                                            Text(
                                                "Win 100 or 200 coins — only on this special wheel.",
                                                fontSize = 12.sp, color = MutedText
                                            )
                                        }
                                        Text(
                                            "${snap?.user?.specialSpins} left",
                                            fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFB45309)
                                        )
                                    }
                                    Spacer(Modifier.height(11.dp))
                                    Button(
                                        onClick = { startSpecialSpin() },
                                        enabled = !spinning,
                                        shape = RoundedCornerShape(11.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB45309)),
                                        modifier = Modifier.fillMaxWidth().height(44.dp)
                                    ) {
                                        if (spinning) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp))
                                        else Text("Use Special Spin", fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                                    }
                                }
                            }
                        }
                        WhiteCard(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                QrIcon(IconKind.Gift, Color(0xFFDB2777), size = 26.dp)
                                Spacer(Modifier.width(11.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Your Rewards", fontSize = 12.5.sp, color = MutedText)
                                    Text(
                                        if (state.user == null) "—"
                                        else fmtRupees(snap?.user?.walletPaise ?: state.profile?.walletPaise ?: 0L),
                                        fontSize = 17.sp, fontWeight = FontWeight.Bold, color = NavyText
                                    )
                                }
                                Text("Wallet", fontSize = 11.5.sp, color = MutedText)
                            }
                        }
                        if (state.user != null && (snap?.cfg?.coins?.enabled ?: true)) {
                            WhiteCard(Modifier.fillMaxWidth()) {
                                Row(
                                    Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CoinBadge(26.dp)
                                    Spacer(Modifier.width(11.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("Your Coins", fontSize = 12.5.sp, color = MutedText)
                                        Text(
                                            "${snap?.user?.coins ?: 0}",
                                            fontSize = 17.sp, fontWeight = FontWeight.Bold, color = NavyText
                                        )
                                    }
                                    Text(
                                        "View",
                                        fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = PurplePrimary,
                                        modifier = Modifier.clickable { state.navigate(Screen.Coins) }
                                    )
                                }
                            }
                        }
                        Text(
                            // Admin ka likha note (settings spinPageNoteText)
                            // ho to wahi; warna bana-hua default.
                            (snapshot?.cfg?.spinPageNoteText ?: state.featureCfg?.spinPageNoteText)
                                ?.takeIf { it.isNotBlank() }
                                ?: "Every spin is decided and credited by the same rules as the Android app — the result is saved first, then the wheel lands on it. Winnings go straight to your coin balance.",
                            fontSize = 11.5.sp, color = MutedText
                        )
                    }
                }
                if (wide) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.Top
                    ) {
                        wheelBox()
                        sidePanel()
                    }
                } else {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        wheelBox()
                        sidePanel()
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}
/* ---------------- 6) Wallet (reference, real data) ---------------- */

@Composable
fun WalletScreen(state: AppState) {
    val scope = rememberCoroutineScope()
    var history by remember { mutableStateOf<List<HistoryItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var showWithdraw by remember { mutableStateOf(false) }
    var showTopup by remember { mutableStateOf(false) }
    var withdrawBusy by remember { mutableStateOf(false) }
    var withdrawError by remember { mutableStateOf<String?>(null) }
    var upiId by remember { mutableStateOf("") }

    LaunchedEffect(state.user, state.profile) {
        if (state.user != null) {
            loading = true
            history = FirebaseApi.fetchHistory()
            loading = false
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item { Spacer(Modifier.height(2.dp)) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(PurplePrimary),
                            contentAlignment = Alignment.Center
                        ) { QrIcon(IconKind.Wallet, Color.White, size = 23.dp) }
                        Spacer(Modifier.width(13.dp))
                        Column {
                            Text("Wallet", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = NavyText)
                            Text("Manage your earnings, rewards and withdrawals.", fontSize = 12.5.sp, color = MutedText)
                        }
                    }
                }
                if (state.featureCfg?.withdrawEnabled != false) {
                    Button(
                        onClick = {
                            if (state.user == null) state.navigate(Screen.Login) else showWithdraw = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                    ) { Text("Withdraw", fontSize = 13.sp) }
                }
            }
        }
        if (state.user == null) {
            item {
                WhiteCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(26.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        QrIcon(IconKind.Lock, PurplePrimary, size = 34.dp)
                        Spacer(Modifier.height(10.dp))
                        Text("Login to see your wallet", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NavyText)
                        Text("Your real balance and transactions appear here after login.", color = MutedText, fontSize = 12.5.sp)
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { state.navigate(Screen.Login) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                        ) { Text("Login") }
                    }
                }
            }
        } else {
            item {
                // Balance card (reference: purple gradient)
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF7C3AED), Color(0xFF1D4ED8))))
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Available Balance", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                            Spacer(Modifier.height(5.dp))
                            Text(
                                if (state.profileLoading && state.profile == null) "…"
                                else fmtRupees(state.profile?.walletPaise ?: 0L),
                                color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                "Credits: ${state.profile?.credits ?: 0}" +
                                    if (state.profile?.isPremium == true) "  •  Premium member" else "",
                                color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp
                            )
                        }
                        QrIcon(IconKind.Wallet, Color.White.copy(alpha = 0.5f), size = 52.dp)
                    }
                }
            }
            if (state.profile?.walletFrozen == true) {
                item {
                    WhiteCard(Modifier.fillMaxWidth()) {
                        Text(
                            qrmaster.web.data.frozenWalletText(state.profile?.walletFreezeReason),
                            fontSize = 13.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.fillMaxWidth()) {
                    WalletAction("Add Money", IconKind.Download, Modifier.weight(1f)) { showTopup = true }
                    if (state.featureCfg?.withdrawEnabled != false) {
                        WalletAction("Withdraw", IconKind.Wallet, Modifier.weight(1f)) { showWithdraw = true }
                    }
                    WalletAction("Transactions", IconKind.FileText, Modifier.weight(1f)) {
                        scopeToastHistory(state)
                    }
                    WalletAction("Payment Methods", IconKind.Gear, Modifier.weight(1f)) {
                        state.toast("Payments are received on your UPI ID")
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent Transactions", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = NavyText, modifier = Modifier.weight(1f))
                    Text("View All", fontSize = 12.5.sp, color = PurplePrimary, fontWeight = FontWeight.SemiBold)
                }
            }
            if (loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(22.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PurplePrimary)
                    }
                }
            } else if (history.isEmpty()) {
                item {
                    Text("No transactions yet. Your spin, task and bonus history will appear here.", color = MutedText, fontSize = 13.sp)
                }
            } else {
                items(history) { h ->
                    WhiteCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(horizontal = 15.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(38.dp).clip(CircleShape)
                                    .background(if (h.positive == false) Color(0xFFFEE2E2) else Color(0xFFDCFCE7)),
                                contentAlignment = Alignment.Center
                            ) {
                                QrIcon(
                                    if (h.positive == false) IconKind.Wallet else IconKind.Check,
                                    if (h.positive == false) Color(0xFFDC2626) else Color(0xFF16A34A),
                                    size = 18.dp
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(h.title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = NavyText, maxLines = 1)
                                Text(
                                    listOf(fmtDateTime(h.createdAtMs), h.status).filter { it.isNotBlank() }.joinToString("  •  "),
                                    fontSize = 11.5.sp, color = MutedText, maxLines = 1
                                )
                            }
                            Text(
                                h.amountText,
                                fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                color = when (h.positive) {
                                    true -> Color(0xFF16A34A)
                                    false -> Color(0xFFDC2626)
                                    else -> NavyText
                                }
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    if (showWithdraw) {
        AlertDialog(
            onDismissRequest = { showWithdraw = false },
            title = { Text("Withdraw") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Frozen wallet: say so plainly, up front, in the same
                    // words as the wallet banner — and the send button below
                    // stays disabled, so no write is ever attempted (the
                    // rules deny it anyway; a raw denial must never be what
                    // the user sees). EarnApi.withdraw also re-checks with a
                    // fresh read, and any mid-flow denial is translated by
                    // userCommitError — belt and braces.
                    if (state.profile?.walletFrozen == true) {
                        Text(
                            qrmaster.web.data.frozenWalletText(state.profile?.walletFreezeReason),
                            fontSize = 13.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text("Available balance: ${fmtRupees(state.profile?.walletPaise ?: 0L)} (minimum ₹20; the full balance is withdrawn).", fontSize = 13.sp)
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("Your UPI ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (withdrawError != null) {
                        Text(withdrawError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.5.sp)
                    }
                    Text(
                        "The request is verified by the admin and paid to this UPI ID. The same request appears in the Android app too.",
                        fontSize = 12.sp, color = MutedText
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        withdrawBusy = true
                        withdrawError = null
                        scope.launch {
                            when (val r = EarnApi.withdraw(upiId)) {
                                is qrmaster.web.data.SimpleOutcome.Ok -> {
                                    showWithdraw = false
                                    state.toast("Withdrawal request sent — payment after admin approval.")
                                    state.refreshProfile()
                                }
                                is qrmaster.web.data.SimpleOutcome.Rejected -> withdrawError = r.message
                            }
                            withdrawBusy = false
                        }
                    },
                    enabled = !withdrawBusy && state.profile?.walletFrozen != true
                ) { Text(if (withdrawBusy) "Sending…" else "Send Withdraw Request") }
            },
            dismissButton = {
                TextButton(onClick = { showWithdraw = false }) { Text("Cancel") }
            }
        )
    }

    if (showTopup) {
        TopupDialog(
            state = state,
            onClose = { showTopup = false },
            onCredited = {
                scope.launch {
                    loading = true
                    history = FirebaseApi.fetchHistory()
                    loading = false
                }
            }
        )
    }
}

@Composable
private fun TopupDialog(
    state: AppState,
    onClose: () -> Unit,
    onCredited: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var amountText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }

    // Whole rupees or up to 2 decimal places, converted to paise.
    fun parsedPaise(): Long? {
        val t = amountText.trim().replace(",", "")
        if (t.isBlank()) return null
        val v = t.toDoubleOrNull() ?: return null
        if (v.isNaN() || v.isInfinite()) return null
        return kotlin.math.round(v * 100).toLong()
    }
    val paise = parsedPaise()
    val inBounds = paise != null &&
        paise >= qrmaster.web.data.PaymentsApi.TOPUP_MIN_PAISE &&
        paise <= qrmaster.web.data.PaymentsApi.TOPUP_MAX_PAISE

    fun payOnline() {
        if (busy) return
        val amt = paise
        if (amt == null || !inBounds) {
            error = "Enter an amount between ₹10 and ₹10,000."
            return
        }
        busy = true; error = null
        scope.launch {
            val ordR = qrmaster.web.data.PaymentsApi.createTopupOrder(amt)
            val ord = ordR.getOrNull()
            if (ord == null) {
                error = ordR.exceptionOrNull()?.message ?: "Payment could not be started. Please try again."
                busy = false
                return@launch
            }
            val outcome = qrmaster.web.data.PaymentsApi.runCheckout(
                ord,
                "Kitnook Wallet Top-up",
                state.user?.email ?: "",
                state.profile?.name ?: ""
            )
            when (outcome) {
                is qrmaster.web.data.PaymentsApi.CheckoutOutcome.Granted -> {
                    state.refreshProfile()
                    val newBal = state.profile?.walletPaise ?: 0L
                    successMsg = "Payment successful — ${fmtRupees(amt)} added to your wallet. " +
                        "New balance: ${fmtRupees(newBal)}"
                    onCredited()
                }
                is qrmaster.web.data.PaymentsApi.CheckoutOutcome.Processing -> {
                    state.toast("Payment received — your balance will update in a moment.")
                    onClose()
                }
                is qrmaster.web.data.PaymentsApi.CheckoutOutcome.Failed -> error = outcome.message
                is qrmaster.web.data.PaymentsApi.CheckoutOutcome.Dismissed -> state.toast("Payment cancelled.")
            }
            busy = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text("Add Money") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (successMsg != null) {
                    Text(successMsg!!, fontSize = 13.5.sp, color = Color(0xFF15803D), fontWeight = FontWeight.SemiBold)
                    Text(
                        "The same balance shows in the Kitnook Android app.",
                        fontSize = 12.sp, color = MutedText
                    )
                } else {
                    Text(
                        "Add money to your wallet with a secure online payment. You can use the balance for Premium and credit packs.",
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; error = null },
                        label = { Text("Amount (₹)") },
                        prefix = { Text("₹") },
                        singleLine = true,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(50, 100, 250, 500).forEach { chip ->
                            OutlinedButton(
                                onClick = { amountText = chip.toString(); error = null },
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("₹$chip", fontSize = 12.5.sp) }
                        }
                    }
                    Text("Minimum ₹10 • Maximum ₹10,000 per top-up.", fontSize = 12.sp, color = MutedText)
                    Button(
                        onClick = { payOnline() },
                        enabled = !busy,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (busy) "Opening Secure Payment…"
                            else if (inBounds) "Pay Online — Add ${fmtRupees(paise ?: 0L)}"
                            else "Pay Online",
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (busy) {
                        Text("Complete the payment in the secure Razorpay window.", fontSize = 12.sp, color = MutedText)
                    }
                    if (error != null) {
                        Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 12.5.sp)
                    }
                    Text(
                        "Payments are processed securely by Razorpay. Money is added only after your payment is confirmed.",
                        fontSize = 11.5.sp, color = MutedText
                    )
                }
            }
        },
        confirmButton = {
            if (successMsg != null) {
                TextButton(onClick = onClose) { Text("Done") }
            }
        },
        dismissButton = {
            if (successMsg == null) {
                TextButton(onClick = onClose, enabled = !busy) { Text("Cancel") }
            }
        }
    )
}

fun scopeToastHistory(state: AppState) {
    state.toast("Your latest transactions are listed below")
}

@Composable
fun WalletAction(label: String, icon: IconKind, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.height(74.dp).clip(RoundedCornerShape(13.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onClick() }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        QrIcon(icon, PurplePrimary, size = 21.dp)
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 11.5.sp, color = NavyText, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1)
    }
}

/* ---------------- 7) Tasks & Earn (full app flow) ---------------- */

@Composable
fun TasksScreen(state: AppState) {
    val scope = rememberCoroutineScope()
    var tasks by remember { mutableStateOf<List<qrmaster.web.data.WebTask>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var chip by remember { mutableStateOf("All Tasks") }
    var selected by remember { mutableStateOf<qrmaster.web.data.WebTask?>(null) }
    val chips = listOf("All Tasks", "App Install", "Register", "Referral", "Survey")

    fun reload() {
        scope.launch {
            loading = true
            val bundle = try { EarnApi.loadTasks() } catch (e: Exception) { null }
            tasks = bundle?.tasks ?: emptyList()
            if (bundle?.error != null) state.toast(bundle.error)
            loading = false
            // keep the open dialog in sync with fresh data
            val sel = selected
            if (sel != null) selected = tasks.firstOrNull { it.id == sel.id } ?: sel
        }
    }
    LaunchedEffect(state.user) {
        if (state.user != null) reload()
    }

    fun chipMatch(t: qrmaster.web.data.WebTask): Boolean {
        val hay = (t.title + " " + t.desc).lowercase()
        return when (chip) {
            "All Tasks" -> true
            "App Install" -> listOf("install", "demat", "app", "open").any { hay.contains(it) }
            "Register" -> listOf("register", "sign up", "signup", "create account", "kyc").any { hay.contains(it) }
            "Referral" -> hay.contains("refer")
            "Survey" -> hay.contains("survey")
            else -> true
        }
    }
    val visible = tasks.filter { chipMatch(it) }

    fun statusLabel(t: qrmaster.web.data.WebTask): Pair<String, Color> = when {
        t.claimStatus == "claimed" || t.claimStatus == "approved" -> "Completed" to Color(0xFF16A34A)
        t.claimStatus == "pending" -> "Under Review" to Color(0xFFB45309)
        t.claimStatus == "rejected" && t.applyStatus == "active" -> "Rejected — Try Again" to Color(0xFFDC2626)
        t.applyStatus == "active" -> "Applied — In Progress" to PurplePrimary
        t.applyStatus == "submitted" -> "Under Review" to Color(0xFFB45309)
        t.applyStatus == "expired" -> "Expired — Apply Again" to Color(0xFFDC2626)
        else -> "" to MutedText
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item { Spacer(Modifier.height(2.dp)) }
        item { PageHeader(IconKind.Task, "Tasks & Earn", "Complete simple tasks and earn rewards.") }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                chips.forEach { c ->
                    FilterChip(
                        selected = chip == c,
                        onClick = { chip = c },
                        label = { Text(c, fontSize = 12.5.sp) },
                        shape = RoundedCornerShape(20.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PurplePrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
        if (state.user == null) {
            item {
                WhiteCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(26.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        QrIcon(IconKind.Lock, PurplePrimary, size = 34.dp)
                        Spacer(Modifier.height(10.dp))
                        Text("Login to see tasks", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NavyText)
                        Text("Tasks are personal — they appear after you log in.", color = MutedText, fontSize = 12.5.sp)
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { state.navigate(Screen.Login) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                        ) { Text("Login") }
                    }
                }
            }
        } else if (loading && tasks.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(26.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PurplePrimary)
                }
            }
        } else if (visible.isEmpty()) {
            item {
                Text("No tasks available right now. New tasks appear here as soon as they are published.", color = MutedText, fontSize = 13.sp)
            }
        } else {
            items(visible) { t ->
                val (label, labelColor) = statusLabel(t)
                WhiteCard(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(44.dp).clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFFEAF1FE)),
                            contentAlignment = Alignment.Center
                        ) {
                            QrIcon(IconKind.Task, PurplePrimary, size = 22.dp)
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = NavyText, maxLines = 1)
                            Text(t.desc, fontSize = 12.sp, color = MutedText, maxLines = 1)
                            if (label.isNotBlank()) {
                                Text(label, fontSize = 11.5.sp, color = labelColor, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(
                            Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFF4D6))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFF59E0B)))
                            Spacer(Modifier.width(5.dp))
                            Text(fmtRupees(t.rewardPaise), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF92400E))
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = { selected = t },
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                            modifier = Modifier.height(36.dp)
                        ) { Text(if (t.applyStatus == null && t.claimStatus == null) "Start Task" else "Open", fontSize = 12.5.sp) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    val sel = selected
    if (sel != null) {
        TaskDetailDialog(state, sel, onClose = { selected = null }, onChanged = { reload() })
    }
}

@Composable
private fun TaskDetailDialog(
    state: AppState,
    task: qrmaster.web.data.WebTask,
    onClose: () -> Unit,
    onChanged: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var agreed by remember(task.id) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var linkClickedAt by remember(task.id) { mutableStateOf(0L) }
    var nowTick by remember { mutableStateOf(nowMillis()) }
    var shotB64 by remember(task.id) { mutableStateOf<String?>(null) }
    var shotName by remember(task.id) { mutableStateOf("") }
    var note by remember(task.id) { mutableStateOf("") }

    val applied = task.applyStatus != null
    val agreedOk = task.conditions.isBlank() || agreed
    val timerTotal = maxOf(0, task.timerSec)
    val timerDone = when {
        task.linkOpenedAtMs > 0 && linkClickedAt == 0L -> true // opened in an earlier session
        linkClickedAt > 0L -> nowTick - linkClickedAt >= timerTotal * 1000L
        else -> timerTotal == 0
    }
    val timerLeft = if (linkClickedAt > 0L) {
        maxOf(0, timerTotal - ((nowTick - linkClickedAt) / 1000).toInt())
    } else 0

    LaunchedEffect(linkClickedAt) {
        while (linkClickedAt > 0L && nowMillis() - linkClickedAt < timerTotal * 1000L + 1000L) {
            delay(500)
            nowTick = nowMillis()
        }
    }

    fun encodeShot(f: WebFile) {
        scope.launch {
            val dataUrl = loadFileDataUrl(f) ?: return@launch
            imgOp("shotEncode", "{\"dataUrl\":\"$dataUrl\"}")
            val res = awaitAsync("img", 60_000)
            if (res != null && res.asyncOk()) {
                shotB64 = res.asyncStr("b64")
                shotName = f.name
                if ((shotB64?.length ?: 0) > 700_000) {
                    shotB64 = null
                    state.toast("This screenshot is too large. Please choose a smaller one.")
                }
            } else {
                state.toast("Could not process that screenshot")
            }
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(task.title) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (task.desc.isNotBlank()) Text(task.desc, fontSize = 13.sp)
                if (task.details.isNotBlank()) Text(task.details, fontSize = 12.5.sp, color = MutedText)
                Text(
                    "Reward: ${fmtRupees(task.rewardPaise)}" +
                        (if (task.payDays > 0) "  •  Payment within ${task.payDays} days of approval" else "") +
                        (if (task.mode == "admin") "  •  Proof required" else "  •  Instant claim"),
                    fontSize = 12.5.sp, color = MutedText
                )
                if (task.guideImageB64.isNotBlank()) {
                    val bmp = remember(task.id) { decodeBitmapFromDataUrl("data:image/jpeg;base64," + task.guideImageB64) }
                    if (bmp != null) {
                        androidx.compose.foundation.Image(
                            bmp, contentDescription = "Task guide",
                            modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp)
                                .clip(RoundedCornerShape(8.dp)).background(Color(0xFFF3F2FA))
                        )
                    }
                }
                if (task.conditions.isNotBlank()) {
                    Text("Conditions:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(task.conditions, fontSize = 12.5.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = agreed, onCheckedChange = { agreed = it })
                        Text("I have read and agree to all the conditions.", fontSize = 12.5.sp)
                    }
                }
                when {
                    task.claimStatus == "claimed" || task.claimStatus == "approved" -> {
                        Text("✅ You have completed this task. The reward is in your wallet.", fontSize = 13.sp, color = Color(0xFF15803D), fontWeight = FontWeight.SemiBold)
                    }
                    task.claimStatus == "pending" || task.applyStatus == "submitted" -> {
                        Text(
                            "⏳ Your proof is waiting for approval." +
                                (if (task.payDays > 0) " Payment is made within ${task.payDays} days of approval." else ""),
                            fontSize = 13.sp, color = Color(0xFFB45309), fontWeight = FontWeight.SemiBold
                        )
                    }
                    task.applyStatus == "expired" -> {
                        Text(
                            "The apply window for this attempt has expired, so no reward can be given for it. Apply again and finish within the days given.",
                            fontSize = 13.sp, color = Color(0xFFDC2626)
                        )
                    }
                    task.applyStatus == "active" -> {
                        if (task.applyExpiresAtMs > 0) {
                            Text(
                                "Finish by ${fmtDateTime(task.applyExpiresAtMs)} to earn the reward.",
                                fontSize = 12.sp, color = MutedText
                            )
                        }
                        if (task.mode == "admin") {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        launchPick(scope, IMAGE_SPEC, false, current = { emptyList() }) { incoming, err ->
                                            if (err != null) state.toast(err)
                                            incoming.firstOrNull()?.let { encodeShot(it) }
                                        }
                                    },
                                    shape = RoundedCornerShape(9.dp)
                                ) { Text("Attach Screenshot", fontSize = 12.sp) }
                                if (shotName.isNotBlank()) Text(shotName.take(20), fontSize = 12.sp, color = MutedText, maxLines = 1)
                            }
                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it },
                                label = { Text("Note (optional)") },
                                singleLine = true,
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            when {
                task.claimStatus == "claimed" || task.claimStatus == "approved" ||
                    task.claimStatus == "pending" || task.applyStatus == "submitted" -> {
                    TextButton(onClick = onClose) { Text("OK") }
                }
                !applied || task.applyStatus == "expired" -> {
                    TextButton(
                        onClick = {
                            busy = true
                            scope.launch {
                                when (val r = EarnApi.applyTask(task)) {
                                    is qrmaster.web.data.SimpleOutcome.Ok -> {
                                        state.toast("Task started — finish it within the given days.")
                                        onChanged()
                                    }
                                    is qrmaster.web.data.SimpleOutcome.Rejected -> state.toast(r.message)
                                }
                                busy = false
                            }
                        },
                        enabled = !busy
                    ) { Text(if (task.applyStatus == "expired") "Apply Again" else "Apply Now") }
                }
                task.mode == "admin" -> {
                    TextButton(
                        onClick = {
                            val shot = shotB64
                            if (!agreedOk) { state.toast("Please tick the conditions first."); return@TextButton }
                            if (shot == null) { state.toast("Please attach a screenshot of your proof."); return@TextButton }
                            busy = true
                            scope.launch {
                                when (val r = EarnApi.submitTaskProof(task, shot, note)) {
                                    is qrmaster.web.data.SimpleOutcome.Ok -> {
                                        state.toast("Proof submitted — waiting for approval.")
                                        onChanged()
                                        onClose()
                                    }
                                    is qrmaster.web.data.SimpleOutcome.Rejected -> state.toast(r.message)
                                }
                                busy = false
                            }
                        },
                        enabled = !busy
                    ) { Text("Submit Proof") }
                }
                else -> {
                    // Auto mode: open link -> timer -> claim
                    if (!timerDone && linkClickedAt == 0L && task.linkOpenedAtMs <= 0L) {
                        TextButton(
                            onClick = {
                                if (!agreedOk) { state.toast("Please tick the conditions first."); return@TextButton }
                                if (task.linkUrl.isNotBlank()) {
                                    linkClickedAt = nowMillis()
                                    scope.launch { EarnApi.markLinkOpened(task.id) }
                                    openExternal(task.linkUrl)
                                } else {
                                    linkClickedAt = nowMillis()
                                }
                            },
                            enabled = !busy
                        ) { Text("Open Task Link") }
                    } else if (!timerDone) {
                        TextButton(onClick = {}, enabled = false) { Text("Wait ${timerLeft}s…") }
                    } else {
                        TextButton(
                            onClick = {
                                if (!agreedOk) { state.toast("Please tick the conditions first."); return@TextButton }
                                busy = true
                                scope.launch {
                                    when (val r = EarnApi.claimAutoTask(task)) {
                                        is qrmaster.web.data.SimpleOutcome.Ok -> {
                                            state.toast("🎉 ${fmtRupees(task.rewardPaise)} added to your wallet!")
                                            state.refreshProfile()
                                            onChanged()
                                            onClose()
                                        }
                                        is qrmaster.web.data.SimpleOutcome.Rejected -> state.toast(r.message)
                                    }
                                    busy = false
                                }
                            },
                            enabled = !busy
                        ) { Text("Claim ${fmtRupees(task.rewardPaise)}") }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text("Close") }
        }
    )
}
/* ---------------- 8) Settings (reference) ---------------- */

@Composable
fun SettingsScreen(state: AppState) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf("Account") }
    val tabs = listOf("Account", "Appearance", "Notifications", "Security")
    val tabIcons = listOf(IconKind.Users, IconKind.Edit, IconKind.Bell, IconKind.Shield)
    val profile = state.profile
    var editing by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item { Spacer(Modifier.height(2.dp)) }
        item { PageHeader(IconKind.Gear, "Settings", "Manage your account and preferences.") }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { i, t ->
                    FilterChip(
                        selected = tab == t,
                        onClick = { tab = t },
                        label = { Text(t, fontSize = 12.5.sp) },
                        leadingIcon = { QrIcon(tabIcons[i], if (tab == t) Color.White else MutedText, size = 15.dp) },
                        shape = RoundedCornerShape(20.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PurplePrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
        if (state.user == null && tab == "Account") {
            item {
                WhiteCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(26.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        QrIcon(IconKind.Lock, PurplePrimary, size = 34.dp)
                        Spacer(Modifier.height(10.dp))
                        Text("Login to manage your account", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NavyText)
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { state.navigate(Screen.Login) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                        ) { Text("Login") }
                    }
                }
            }
        } else {
            when (tab) {
                "Account" -> {
                    item {
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val twoCol = maxWidth >= 860.dp
                            val profileCard: @Composable () -> Unit = {
                                WhiteCard(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                                        Text("Profile Information", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                Modifier.size(46.dp).clip(CircleShape).background(PurplePrimary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    (profile?.name?.firstOrNull() ?: state.user?.email?.firstOrNull() ?: 'G')
                                                        .uppercaseChar().toString(),
                                                    color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text(profile?.name?.ifBlank { "Kitnook User" } ?: "Kitnook User", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = NavyText)
                                                Text(state.user?.email ?: "", fontSize = 12.sp, color = MutedText)
                                            }
                                        }
                                        if (editing) {
                                            OutlinedTextField(
                                                value = nameInput,
                                                onValueChange = { nameInput = it },
                                                label = { Text("Full name") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                                Button(
                                                    onClick = {
                                                        saving = true
                                                        scope.launch {
                                                            val r = FirebaseApi.updateProfileName(nameInput.trim())
                                                            saving = false
                                                            if (r.isSuccess) {
                                                                editing = false
                                                                state.refreshProfile()
                                                                state.toast("Profile updated")
                                                            } else {
                                                                state.toast(r.exceptionOrNull()?.message ?: "Update failed")
                                                            }
                                                        }
                                                    },
                                                    enabled = !saving && nameInput.isNotBlank(),
                                                    shape = RoundedCornerShape(9.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                                                ) { Text("Save", fontSize = 12.5.sp) }
                                                OutlinedButton(onClick = { editing = false }, shape = RoundedCornerShape(9.dp)) {
                                                    Text("Cancel", fontSize = 12.5.sp)
                                                }
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = { nameInput = profile?.name ?: ""; editing = true },
                                                shape = RoundedCornerShape(9.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) { Text("Edit Profile", fontSize = 12.5.sp) }
                                        }
                                    }
                                }
                            }
                            val prefsCard: @Composable () -> Unit = {
                                WhiteCard(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                                        Text("App Preferences", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Dark Mode", fontSize = 13.5.sp, color = NavyText, modifier = Modifier.weight(1f))
                                            Switch(
                                                checked = state.darkMode,
                                                onCheckedChange = {
                                                    state.darkMode = it
                                                    try { window.localStorage.setItem("qm_dark", if (it) "1" else "0") } catch (e: Exception) { }
                                                }
                                            )
                                        }
                                        Text(
                                            "Language: English (the app and website are English-only).",
                                            fontSize = 12.sp, color = MutedText
                                        )
                                    }
                                }
                            }
                            if (twoCol) {
                                Row(horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                                    Box(Modifier.weight(1f)) { profileCard() }
                                    Box(Modifier.weight(1f)) { prefsCard() }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(15.dp)) {
                                    profileCard()
                                    prefsCard()
                                }
                            }
                        }
                    }
                    item {
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val twoCol = maxWidth >= 860.dp
                            val privacyCard: @Composable () -> Unit = {
                                WhiteCard(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            QrIcon(IconKind.Shield, Color(0xFF16A34A), size = 19.dp)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Privacy & Security", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            QrIcon(IconKind.Check, MutedText, size = 16.dp)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Two-Factor Authentication", fontSize = 13.sp, color = NavyText, modifier = Modifier.weight(1f))
                                            Text("Disabled", fontSize = 12.5.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            QrIcon(IconKind.Lock, MutedText, size = 16.dp)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Change Password", fontSize = 13.sp, color = NavyText, modifier = Modifier.weight(1f))
                                            Text(
                                                "Update", fontSize = 12.5.sp, color = PurplePrimary, fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.clickable {
                                                    val email = state.user?.email ?: ""
                                                    if (email.isNotBlank()) {
                                                        scope.launch {
                                                            val r = FirebaseApi.sendPasswordReset(email)
                                                            state.toast(
                                                                if (r.isSuccess) "Password reset email sent to $email"
                                                                else r.exceptionOrNull()?.message ?: "Could not send reset email"
                                                            )
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            val supportCard: @Composable () -> Unit = {
                                WhiteCard(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            QrIcon(IconKind.Help, BlueAccent, size = 19.dp)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Support", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
                                        }
                                        Text("Need help? Contact our support team.", fontSize = 12.5.sp, color = MutedText)
                                        Button(
                                            onClick = { state.navigate(Screen.Support) },
                                            shape = RoundedCornerShape(9.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                                        ) { Text("Get Support", fontSize = 12.5.sp) }
                                    }
                                }
                            }
                            if (twoCol) {
                                Row(horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                                    Box(Modifier.weight(1f)) { privacyCard() }
                                    Box(Modifier.weight(1f)) { supportCard() }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(15.dp)) {
                                    privacyCard()
                                    supportCard()
                                }
                            }
                        }
                    }
                }
                "Appearance" -> {
                    item {
                        WhiteCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Theme", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    listOf(false to "Light", true to "Dark").forEach { (dark, label) ->
                                        Row(
                                            Modifier.clip(RoundedCornerShape(10.dp))
                                                .border(
                                                    if (state.darkMode == dark) 2.dp else 1.dp,
                                                    if (state.darkMode == dark) PurplePrimary else MaterialTheme.colorScheme.outline,
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .clickable {
                                                    state.darkMode = dark
                                                    try { window.localStorage.setItem("qm_dark", if (dark) "1" else "0") } catch (e: Exception) { }
                                                }
                                                .padding(horizontal = 16.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            QrIcon(if (dark) IconKind.Moon else IconKind.Sun, PurplePrimary, size = 17.dp)
                                            Spacer(Modifier.width(8.dp))
                                            Text(label, fontSize = 13.sp, color = NavyText)
                                        }
                                    }
                                }
                                Text("The theme applies instantly across the whole website.", fontSize = 12.sp, color = MutedText)
                            }
                        }
                    }
                }
                "Notifications" -> {
                    item {
                        WhiteCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Notifications", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
                                Text(
                                    "Announcements and your request updates live on the Notifications page.",
                                    fontSize = 12.5.sp, color = MutedText
                                )
                                Button(
                                    onClick = { state.navigate(Screen.Notifications) },
                                    shape = RoundedCornerShape(9.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                                ) { Text("Open Notifications", fontSize = 12.5.sp) }
                                Text(
                                    "Your spins and rewards are shared between this website and the Kitnook Android app — it is one account, and spins work on both.",
                                    fontSize = 12.sp, color = MutedText
                                )
                            }
                        }
                    }
                }
                "Security" -> {
                    item {
                        WhiteCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Security", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
                                Text("Signed in as ${state.user?.email ?: "guest"}", fontSize = 13.sp, color = MutedText)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            val email = state.user?.email ?: ""
                                            if (email.isNotBlank()) {
                                                scope.launch {
                                                    val r = FirebaseApi.sendPasswordReset(email)
                                                    state.toast(
                                                        if (r.isSuccess) "Password reset email sent to $email"
                                                        else r.exceptionOrNull()?.message ?: "Could not send reset email"
                                                    )
                                                }
                                            } else {
                                                state.navigate(Screen.Login)
                                            }
                                        },
                                        shape = RoundedCornerShape(9.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                                    ) { Text("Change Password", fontSize = 12.5.sp) }
                                    if (state.user != null) {
                                        OutlinedButton(
                                            onClick = { state.signOut() },
                                            shape = RoundedCornerShape(9.dp)
                                        ) { Text("Logout", fontSize = 12.5.sp) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

/* ---------------- 9) Premium (app prices, online payment, My Requests) ---------------- */

@Composable
fun PremiumScreen(state: AppState) {
    val scope = rememberCoroutineScope()
    var cfg by remember { mutableStateOf<qrmaster.web.data.WebConfig?>(null) }
    var requests by remember { mutableStateOf<List<qrmaster.web.data.MyRequest>>(emptyList()) }
    var buyPlan by remember { mutableStateOf<String?>(null) }
    var buyPack by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    fun reloadRequests() {
        scope.launch {
            requests = try { EarnApi.myRequests() } catch (e: Exception) { emptyList() }
        }
    }
    LaunchedEffect(state.user) {
        cfg = try { qrmaster.web.data.loadWebConfig(null) } catch (e: Exception) { null }
        if (state.user != null) reloadRequests()
    }
    val prices = cfg?.prices ?: mapOf("1m" to 99, "3m" to 249, "6m" to 449, "1y" to 849)
    val planCredits = cfg?.planCredits ?: mapOf("1m" to 100, "3m" to 300, "6m" to 600, "1y" to 1200)
    val packs = cfg?.creditPacks ?: listOf(50 to 49, 120 to 99, 300 to 199)

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(Modifier.height(2.dp)) }
        item {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF312E81), Color(0xFF2563EB), Color(0xFF4338CA))))
                    .padding(22.dp)
            ) {
              BoxWithConstraints(Modifier.fillMaxWidth()) {
                val heroWide = maxWidth >= 640.dp
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1.6f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            QrIcon(IconKind.Crown, Color(0xFFFBBF24), size = 26.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Upgrade to Premium", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(Modifier.height(5.dp))
                        Text("Unlock more features and get the best experience!", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                        Spacer(Modifier.height(13.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf("5 Spins Every Day", "Free Credits With Every Plan", "Priority Support").forEach { f ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier.size(15.dp).clip(CircleShape).background(Color(0xFF22C55E)),
                                        contentAlignment = Alignment.Center
                                    ) { QrIcon(IconKind.Check, Color.White, size = 10.dp) }
                                    Spacer(Modifier.width(5.dp))
                                    Text(f, color = Color.White, fontSize = 11.5.sp)
                                }
                            }
                        }
                        if (state.profile?.isPremium == true) {
                            Spacer(Modifier.height(11.dp))
                            Text(
                                "You are a Premium member" +
                                    (if (state.profile!!.premiumExpiryMs > 0) " — valid till ${fmtDateTime(state.profile!!.premiumExpiryMs)}" else ""),
                                color = Color(0xFFFDE68A), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (heroWide) Box(Modifier.weight(0.7f).height(110.dp), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.size(74.dp).rotate(4f).clip(RoundedCornerShape(12.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFFEC4899), Color(0xFF9333EA))))
                        )
                        Box(Modifier.width(14.dp).height(74.dp).rotate(4f).background(Color(0xFFFDE68A)))
                        Box(Modifier.width(74.dp).height(14.dp).rotate(4f).background(Color(0xFFFDE68A)))
                        Box(
                            Modifier.offset(y = (-44).dp).size(17.dp).clip(CircleShape)
                                .border(4.dp, Color(0xFFFDE68A), CircleShape)
                        )
                        Box(
                            Modifier.offset(x = 16.dp, y = (-42).dp).size(15.dp).clip(CircleShape)
                                .border(4.dp, Color(0xFFFDE68A), CircleShape)
                        )
                    }
                }
              }
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(13.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                // Free card (reference)
                Column(
                    Modifier.width(196.dp).height(218.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Free", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
                    Text("Basic Access", fontSize = 11.5.sp, color = MutedText)
                    Spacer(Modifier.height(13.dp))
                    Text("₹0", fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, color = NavyText)
                    Text("Forever", fontSize = 11.5.sp, color = MutedText)
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(
                        onClick = { },
                        enabled = false,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (state.profile?.isPremium == true) "Basic Plan" else "Current Plan", fontSize = 12.5.sp) }
                }
                qrmaster.web.data.PremiumLogic.PLAN_KEYS.forEach { key ->
                    val price = prices[key] ?: 0
                    val name = qrmaster.web.data.PremiumLogic.planName(key)
                    val credits = planCredits[key] ?: 0
                    Box {
                        Column(
                            Modifier.width(196.dp).height(218.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(name, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
                            Text("+$credits free credits", fontSize = 11.5.sp, color = MutedText)
                            Spacer(Modifier.height(13.dp))
                            Text("₹$price", fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, color = NavyText)
                            Text("/ $name", fontSize = 11.5.sp, color = MutedText)
                            Spacer(Modifier.weight(1f))
                            Button(
                                onClick = {
                                    if (state.user == null) {
                                        state.navigate(Screen.Login)
                                        state.toast("Login first to upgrade")
                                    } else {
                                        buyPlan = key
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Upgrade Now", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) }
                        }
                        if (key == "6m") {
                            Box(
                                Modifier.align(Alignment.TopCenter).offset(y = (-9).dp)
                                    .clip(RoundedCornerShape(10.dp)).background(PurplePrimary)
                                    .padding(horizontal = 11.dp, vertical = 3.dp)
                            ) {
                                Text("Popular", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        item {
            Text("Credit Packs", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
            Text("Credits are used for HD passport sheets and premium tools. Your balance: ${state.profile?.credits ?: 0} credits.", fontSize = 12.5.sp, color = MutedText)
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(13.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                packs.forEach { (credits, price) ->
                    Column(
                        Modifier.width(196.dp).clip(RoundedCornerShape(15.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("$credits Credits", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
                        Spacer(Modifier.height(8.dp))
                        Text("₹$price", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, color = NavyText)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (state.user == null) {
                                    state.navigate(Screen.Login)
                                    state.toast("Login first to buy credits")
                                } else {
                                    buyPack = credits to price
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Buy Credits", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
        if (state.user != null && requests.isNotEmpty()) {
            item {
                Text("My Requests", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
            }
            items(requests) { r ->
                WhiteCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 15.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(r.title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = NavyText)
                            Text(
                                fmtDateTime(r.createdAtMs) +
                                    (if (r.status.equals("rejected", true) && r.rejectReason.isNotBlank()) "  •  ${r.rejectReason}" else ""),
                                fontSize = 11.5.sp, color = MutedText
                            )
                        }
                        Text("₹${r.amountPaid}", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = NavyText)
                        Spacer(Modifier.width(10.dp))
                        val (bg, fg) = when (r.status.lowercase()) {
                            "approved" -> Color(0xFFDCFCE7) to Color(0xFF15803D)
                            "rejected" -> Color(0xFFFEE2E2) to Color(0xFFDC2626)
                            else -> Color(0xFFFFF4D6) to Color(0xFF92400E)
                        }
                        Box(
                            Modifier.clip(RoundedCornerShape(9.dp)).background(bg)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(r.status.replaceFirstChar { it.uppercase() }, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = fg)
                        }
                    }
                }
            }
        }
        item {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                listOf(
                    Triple("Instant Access", IconKind.Zap, Color(0xFFF59E0B)),
                    Triple("Secure & Private", IconKind.Shield, Color(0xFF2563EB)),
                    Triple("24/7 Support", IconKind.Help, Color(0xFF16A34A)),
                    Triple("Cancel Anytime", IconKind.Check, Color(0xFF9333EA))
                ).forEach { (label, icon, color) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        QrIcon(icon, color, size = 17.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(label, fontSize = 12.sp, color = NavyText, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        item { SiteFooter() }
        item { Spacer(Modifier.height(8.dp)) }
    }

    val plan = buyPlan
    if (plan != null) {
        PremiumBuyDialog(
            state = state,
            planKey = plan,
            basePrice = prices[plan] ?: 0,
            onClose = { buyPlan = null },
            onDone = { buyPlan = null; reloadRequests() }
        )
    }
    val pack = buyPack
    if (pack != null) {
        CreditBuyDialog(
            state = state,
            packCredits = pack.first,
            packPrice = pack.second,
            onClose = { buyPack = null },
            onDone = { buyPack = null; reloadRequests() }
        )
    }
}

@Composable
private fun PremiumBuyDialog(
    state: AppState,
    planKey: String,
    basePrice: Int,
    onClose: () -> Unit,
    onDone: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var couponInput by remember { mutableStateOf("") }
    var coupon by remember { mutableStateOf<qrmaster.web.data.CouponOutcome.Ok?>(null) }
    var couponMsg by remember { mutableStateOf<String?>(null) }
    var couponBusy by remember { mutableStateOf(false) }
    var rzpBusy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun payOnline() {
        if (rzpBusy) return
        rzpBusy = true; error = null
        scope.launch {
            val ordR = qrmaster.web.data.PaymentsApi.createPremiumOrder(planKey, coupon?.code)
            val ord = ordR.getOrNull()
            if (ord == null) {
                error = ordR.exceptionOrNull()?.message ?: "Payment could not be started. Please try again."
                rzpBusy = false
                return@launch
            }
            val outcome = qrmaster.web.data.PaymentsApi.runCheckout(
                ord,
                "Kitnook Premium — ${qrmaster.web.data.PremiumLogic.planName(planKey)}",
                state.user?.email ?: "",
                state.profile?.name ?: ""
            )
            rzpBusy = false
            when (outcome) {
                is qrmaster.web.data.PaymentsApi.CheckoutOutcome.Granted -> {
                    state.refreshProfile()
                    state.toast("Payment successful — Premium is now active!")
                    onDone()
                }
                is qrmaster.web.data.PaymentsApi.CheckoutOutcome.Processing -> {
                    state.toast("Payment received — Premium will activate in a moment.")
                    onDone()
                }
                is qrmaster.web.data.PaymentsApi.CheckoutOutcome.Failed -> error = outcome.message
                is qrmaster.web.data.PaymentsApi.CheckoutOutcome.Dismissed -> state.toast("Payment cancelled.")
            }
        }
    }

    val discount = if (coupon != null) {
        qrmaster.web.data.PremiumLogic.discountFor(basePrice.toLong(), coupon!!.discountAmount, coupon!!.discountPct)
    } else 0L
    val finalAmt = basePrice - discount
    val freeClaim = finalAmt <= 0L

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Premium — ${qrmaster.web.data.PremiumLogic.planName(planKey)}") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Price: ₹$basePrice" + (if (discount > 0) "  •  Discount: −₹$discount  •  To pay: ₹$finalAmt" else ""), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = couponInput,
                        onValueChange = { couponInput = it.uppercase() },
                        label = { Text("Coupon code (optional)") },
                        singleLine = true, shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            couponBusy = true
                            scope.launch {
                                when (val r = EarnApi.applyCoupon(couponInput)) {
                                    is qrmaster.web.data.CouponOutcome.Ok -> {
                                        coupon = r; couponMsg = "Coupon applied!"
                                    }
                                    is qrmaster.web.data.CouponOutcome.Rejected -> {
                                        coupon = null; couponMsg = r.message
                                    }
                                }
                                couponBusy = false
                            }
                        },
                        enabled = !couponBusy && couponInput.isNotBlank(),
                        shape = RoundedCornerShape(9.dp)
                    ) { Text("Apply", fontSize = 12.5.sp) }
                }
                if (couponMsg != null) {
                    Text(couponMsg!!, fontSize = 12.5.sp, color = if (coupon != null) Color(0xFF15803D) else MaterialTheme.colorScheme.error)
                }
                if (freeClaim) {
                    Text(
                        "Your coupon covers the full price — no payment is needed. Full-price coupon claims are available in the Kitnook Android app.",
                        fontSize = 13.sp, color = Color(0xFF15803D)
                    )
                } else {
                    Button(
                        onClick = { payOnline() },
                        enabled = !rzpBusy && (coupon == null || coupon!!.discountAmount >= 0),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (rzpBusy) "Opening Secure Payment…" else "Pay Online — Instant Activation",
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (coupon != null && coupon!!.discountAmount < 0) {
                        Text(
                            "Percentage coupons can't be used with online payment on the website. You can use them in the Kitnook Android app.",
                            fontSize = 12.sp, color = MutedText
                        )
                    }
                    if (rzpBusy) {
                        Text(
                            "Complete the payment in the secure Razorpay window.",
                            fontSize = 12.sp, color = MutedText
                        )
                    }
                }
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 12.5.sp)
                Text(
                    "Payments are processed securely by Razorpay and your plan activates instantly.",
                    fontSize = 11.5.sp, color = MutedText
                )
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } },
        confirmButton = {}
    )
}


@Composable
private fun CreditBuyDialog(
    state: AppState,
    packCredits: Int,
    packPrice: Int,
    onClose: () -> Unit,
    onDone: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var qty by remember { mutableStateOf(1) }
    var rzpBusy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val total = packPrice * qty

    fun payOnline() {
        if (rzpBusy) return
        if (qty > 4) {
            error = "Online payment supports up to 4 packs at once. Please lower the quantity."
            return
        }
        rzpBusy = true; error = null
        scope.launch {
            val ordR = qrmaster.web.data.PaymentsApi.createCreditPackOrder(packCredits, qty)
            val ord = ordR.getOrNull()
            if (ord == null) {
                error = ordR.exceptionOrNull()?.message ?: "Payment could not be started. Please try again."
                rzpBusy = false
                return@launch
            }
            val outcome = qrmaster.web.data.PaymentsApi.runCheckout(
                ord,
                "Kitnook Credits — $packCredits × $qty",
                state.user?.email ?: "",
                state.profile?.name ?: ""
            )
            rzpBusy = false
            when (outcome) {
                is qrmaster.web.data.PaymentsApi.CheckoutOutcome.Granted -> {
                    state.refreshProfile()
                    state.toast("Payment successful — credits added to your account!")
                    onDone()
                }
                is qrmaster.web.data.PaymentsApi.CheckoutOutcome.Processing -> {
                    state.toast("Payment received — credits will arrive in a moment.")
                    onDone()
                }
                is qrmaster.web.data.PaymentsApi.CheckoutOutcome.Failed -> error = outcome.message
                is qrmaster.web.data.PaymentsApi.CheckoutOutcome.Dismissed -> state.toast("Payment cancelled.")
            }
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Buy $packCredits Credits") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Quantity:", fontSize = 13.sp)
                    OutlinedButton(onClick = { if (qty > 1) qty-- }, shape = RoundedCornerShape(8.dp)) { Text("−") }
                    Text(qty.toString(), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = { if (qty < 4) qty++ }, shape = RoundedCornerShape(8.dp)) { Text("+") }
                    Text("Total: ₹$total", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Text("Up to 4 packs per purchase — you can buy again anytime.", fontSize = 11.5.sp, color = MutedText)
                Button(
                    onClick = { payOnline() },
                    enabled = !rzpBusy,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (rzpBusy) "Opening Secure Payment…" else "Pay Online — Instant Credits",
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                    )
                }
                if (rzpBusy) {
                    Text(
                        "Complete the payment in the secure Razorpay window.",
                        fontSize = 12.sp, color = MutedText
                    )
                }
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 12.5.sp)
                Text("Payments are processed securely by Razorpay. Credits are added instantly.", fontSize = 11.5.sp, color = MutedText)
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } },
        confirmButton = {}
    )
}

/* ---------------- Login / Register ---------------- */

@Composable
fun LoginScreen(state: AppState) {
    val scope = rememberCoroutineScope()
    var isRegister by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var googleBusy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun googleSignIn() {
        if (googleBusy || busy) return
        error = null
        googleBusy = true
        scope.launch {
            val r = FirebaseApi.signInWithGoogle()
            googleBusy = false
            r.onSuccess { u ->
                state.onLoggedIn(u)
                state.refreshProfile()
                state.toast("Signed in with Google")
                state.navigate(Screen.Dashboard)
            }.onFailure {
                error = it.message ?: "Google sign-in failed. Please try again."
            }
        }
    }

    fun submit() {
        if (busy) return
        error = null
        if (email.isBlank() || password.isBlank() || (isRegister && name.isBlank())) {
            error = "Please fill all fields."
            return
        }
        busy = true
        scope.launch {
            val r = if (isRegister) FirebaseApi.signUp(name.trim(), email.trim(), password)
            else FirebaseApi.signIn(email.trim(), password)
            busy = false
            r.onSuccess { u ->
                state.onLoggedIn(u)
                state.refreshProfile()
                state.toast(if (isRegister) "Account created — welcome!" else "Welcome back!")
                state.navigate(Screen.Dashboard)
            }.onFailure {
                error = it.message ?: "Login failed. Please try again."
            }
        }
    }

    // verticalScroll ZAROORI hai: shell ka content hissa fixed-height
    // hai aur card ki kul height chhote mobile viewport se zyada hoti
    // hai — bina scroll ke card neeche se cap ho jata tha aur katai
    // thik Password field par padti thi (Ayan ki photo, 2 Dec).
    Box(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        WhiteCard(Modifier.widthIn(max = 430.dp).fillMaxWidth()) {
            Column(
                Modifier.padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                LogoMark(52.dp)
                Text("Welcome to Kitnook", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = NavyText)
                Text(
                    "Use the same account as the Kitnook Android app.",
                    fontSize = 12.5.sp, color = MutedText, textAlign = TextAlign.Center
                )
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(Color(0xFFF1F0FA)).padding(4.dp)
                ) {
                    listOf(false to "Login", true to "Create Account").forEach { (reg, label) ->
                        Box(
                            Modifier.weight(1f).height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isRegister == reg) PurplePrimary else Color.Transparent)
                                .clickable { isRegister = reg; error = null },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                color = if (isRegister == reg) Color.White else MutedText
                            )
                        }
                    }
                }
                // Google sign-in (both tabs — label follows the tab)
                OutlinedButton(
                    onClick = { googleSignIn() },
                    enabled = !googleBusy && !busy,
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    if (googleBusy) {
                        CircularProgressIndicator(color = PurplePrimary, modifier = Modifier.size(19.dp))
                    } else {
                        // Google ka asal chaar-rang "G" logo (upar
                        // GoogleGLogo dekho) — saada "G" akshar hata.
                        GoogleGLogo(22.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (isRegister) "Sign up with Google" else "Continue with Google",
                            fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = NavyText
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f).height(1.dp).background(Color(0xFFE6E4F2)))
                    Text("  or  ", fontSize = 12.sp, color = MutedText)
                    Box(Modifier.weight(1f).height(1.dp).background(Color(0xFFE6E4F2)))
                }
                if (isRegister) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full name") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    visualTransformation = if (showPassword) androidx.compose.ui.text.input.VisualTransformation.None
                    else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    trailingIcon = {
                        Box(
                            Modifier.size(36.dp).clickable { showPassword = !showPassword },
                            contentAlignment = Alignment.Center
                        ) {
                            QrIcon(if (showPassword) IconKind.EyeOff else IconKind.Eye, MutedText, size = 19.dp)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
                Button(
                    onClick = { submit() },
                    enabled = !busy,
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    if (busy) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(19.dp))
                    else Text(if (isRegister) "Create Account" else "Login", fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                }
                if (!isRegister) {
                    Text(
                        "Forgot password?",
                        fontSize = 12.5.sp, color = PurplePrimary, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            if (email.isBlank()) {
                                error = "Enter your email above first."
                            } else {
                                scope.launch {
                                    val r = FirebaseApi.sendPasswordReset(email.trim())
                                    if (r.isSuccess) state.toast("Password reset email sent")
                                    else error = r.exceptionOrNull()?.message
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

/* ---------------- Placeholder (pages outside the 9 core screens) ---------------- */

@Composable
fun PlaceholderScreen(state: AppState, title: String) {
    Box(Modifier.fillMaxSize().padding(22.dp), contentAlignment = Alignment.TopCenter) {
        WhiteCard(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
            Column(
                Modifier.padding(30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFFEAF1FE)),
                    contentAlignment = Alignment.Center
                ) {
                    QrIcon(IconKind.Gear, PurplePrimary, size = 27.dp)
                }
                Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = NavyText)
                Text(
                    "This page is part of the full website build and arrives after the design approval of the 9 core screens.",
                    fontSize = 13.sp, color = MutedText, textAlign = TextAlign.Center
                )
                Button(
                    onClick = { state.navigate(Screen.Dashboard) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                ) { Text("Back to Home") }
            }
        }
    }
}
