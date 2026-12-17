package qrmaster.web.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.browser.window
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import qrmaster.web.data.AppReleaseInfo
import qrmaster.web.data.EarnApi
import qrmaster.web.data.FirebaseApi
import qrmaster.web.data.Profile
import qrmaster.web.data.APP_APK_PATH
import qrmaster.web.data.WebUser
import qrmaster.web.data.ensureReferralProfile
import qrmaster.web.data.fetchAppRelease
import qrmaster.web.data.loadCoinBalance
import qrmaster.web.data.loadWebConfig
import qrmaster.web.data.loadWebConfigStrict

enum class Screen {
    Dashboard, AllTools, QrGenerator, PdfConverter, Spin, Wallet, Coins, Tasks,
    Settings, Premium, Login, Placeholder,
    Barcode, QrScan, ImageTools, Scanner, RemoveBg, ResizeImage, CompressPdf, CompressImage, PdfEditor, PassportPhoto,
    CompressKb, SignatureMaker, CropRotate, JoinPhotos, PhotoEditor, PhotoWatermark,
    AgeCalc, BmiCalc, UnitConvert, CurrencyConvert, PercentCalc, GstCalc, EmiCalc, SiCalc, SipCalc,
    Bonus, Invite, History, Notifications, Support, About,
    FileShare, ShareDownload, CustomPage, ZipExtract
}

data class QrPreset(val typeLabel: String, val fieldLabel: String, val initialContent: String)

val NavyText = Color(0xFF0E1B33)
val MutedText = Color(0xFF43536E)

class AppState {
    private val _screen = mutableStateOf(Screen.Dashboard)

    /** The current screen. Assigning a DIFFERENT screen bumps
     *  [navEpoch]; the 760 dp shell swap never touches this property,
     *  which is how a screen can tell "the user navigated here" apart
     *  from "the shell recreated me after a layout flip". */
    var screen: Screen
        get() = _screen.value
        set(value) {
            if (_screen.value != value) navEpoch++
            _screen.value = value
        }

    /** Monotonic count of real navigations (see [screen]). */
    var navEpoch: Int = 0
        private set
    var placeholderTitle by mutableStateOf("")
    /** Share id for the public /s/<id> download route (case-sensitive). */
    var shareId by mutableStateOf("")
    /** Custom-page id for the /p/<id> route (Admin custom buttons). */
    var customPageId by mutableStateOf("")
    var user by mutableStateOf<WebUser?>(FirebaseApi.session)
    var profile by mutableStateOf<Profile?>(null)
    var profileLoading by mutableStateOf(false)
    var darkMode by mutableStateOf(false)
    var searchQuery by mutableStateOf("")
    var toolsChip by mutableStateOf("All Tools")
    var qrPreset by mutableStateOf<QrPreset?>(null)
    var pdfTool by mutableStateOf("PDF Converter")
    var notifDot by mutableStateOf(false)
    var toastMessage by mutableStateOf<String?>(null)
    val activity = mutableStateListOf<String>()

    // Latest Android app release (version feed) — shared by the Home
    // download card and the sidebar Download App button. Null + not
    // failed = still loading.
    var appRelease by mutableStateOf<AppReleaseInfo?>(null)
    var appReleaseFailed by mutableStateOf(false)

    suspend fun loadAppRelease() {
        if (appRelease != null || appReleaseFailed) return
        val r = fetchAppRelease()
        if (r != null) appRelease = r else appReleaseFailed = true
    }

    // Coin kill-switch (settings/config coinFeatureEnabled) — null =
    // abhi load nahi hua; false ho to Coins ka pravesh hi chhupta hai.
    var coinEnabled by mutableStateOf<Boolean?>(null)

    suspend fun loadCoinEnabled() {
        if (coinEnabled != null) return
        coinEnabled = try { loadWebConfig(null).coins.enabled } catch (e: Exception) { true }
    }

    // File Share switch (settings/config fileShareEnabled) — coin
    // switch wala hi pattern: null = load nahi hua; false ho to tool
    // ka pravesh (sidebar + All Tools) chhupta hai aur screen band
    // sandesh dikhati hai. Share Worker bhi naya upload rokta hai.
    var fileShareEnabled by mutableStateOf<Boolean?>(null)

    suspend fun loadFileShareEnabled() {
        if (fileShareEnabled != null) return
        fileShareEnabled = try { loadWebConfig(null).fileShareEnabled } catch (e: Exception) { true }
    }

    // Poora WebConfig ek baar — Feature Control ke switches, Admin
    // texts aur custom buttons ka saajha source (sidebar, All Tools,
    // Home aur band-screen ke faisle yahi se hote hain). null = abhi
    // load nahi hua; har jaanch "!= false" se hoti hai taaki load se
    // pehle sab kuch aaj ki tarah dikhe.
    var featureCfg by mutableStateOf<qrmaster.web.data.WebConfig?>(null)

    suspend fun loadFeatureCfg() {
        if (featureCfg != null) return
        featureCfg = try { loadWebConfig(null) } catch (e: Exception) { null }
    }

    // Live refresh (khule tab ka ~45s poll): taaza config asal me
    // mile to featureCfg + coin/file-share switches ek saath badal
    // jate hain — Admin ka maintenance/feature switch bina refresh
    // ke lag jata hai. Fetch fail ho to last-known config hi chalta
    // hai (kuch nahi badalta).
    suspend fun refreshFeatureCfg() {
        val cfg = try { loadWebConfigStrict(null) } catch (e: Exception) { null } ?: return
        featureCfg = cfg
        coinEnabled = cfg.coins.enabled
        fileShareEnabled = cfg.fileShareEnabled
    }

    // Header coin chip ka balance (users/{uid}.coins — app ke saath
    // EK hi balance). Login par aur har coin badlav ke baad refresh.
    var coinBalance by mutableStateOf<Long?>(null)

    suspend fun refreshCoinBalance() {
        if (user == null) { coinBalance = null; return }
        coinBalance = try { loadCoinBalance() } catch (e: Exception) { coinBalance }
    }

    fun navigate(s: Screen) { screen = s }

    fun openPlaceholder(title: String) {
        placeholderTitle = title
        screen = Screen.Placeholder
    }

    fun openShareDownload(id: String) {
        shareId = id
        screen = Screen.ShareDownload
    }

    fun openCustomPage(id: String) {
        customPageId = id
        screen = Screen.CustomPage
    }

    fun openQr(preset: QrPreset?) {
        qrPreset = preset
        screen = Screen.QrGenerator
    }

    fun openPdf(tool: String) {
        pdfTool = tool
        screen = Screen.PdfConverter
    }

    fun applySearch(q: String) {
        searchQuery = q
        screen = Screen.AllTools
    }

    fun toast(msg: String) { toastMessage = msg }

    fun logActivity(text: String) {
        activity.add(0, text)
        while (activity.size > 8) activity.removeAt(activity.size - 1)
    }

    suspend fun refreshProfile() {
        if (user == null) return
        profileLoading = true
        profile = FirebaseApi.fetchProfile()
        profileLoading = false
    }

    fun onLoggedIn(u: WebUser) { user = u }

    fun signOut() {
        FirebaseApi.signOut()
        user = null
        profile = null
        screen = Screen.Dashboard
        toastMessage = "Logged out"
    }
}


/** Path routing: every screen (plus the PDF mode and QR preset
 *  sub-states) owns a shareable clean URL, e.g. /pdf-editor.
 *  [slugOf] reads the current state; [applySlug] drives the state
 *  from a URL — used for the initial deep link and for the browser
 *  Back/Forward buttons (hashchange). */
private fun slugOf(state: AppState): String = when (state.screen) {
    Screen.Dashboard -> ""
    Screen.AllTools -> "all-tools"
    Screen.QrGenerator -> when (state.qrPreset?.typeLabel) {
        "Wi-Fi" -> "wifi-qr"
        "WhatsApp" -> "whatsapp-qr"
        "Instagram" -> "instagram-qr"
        "Telegram" -> "telegram-qr"
        "UPI Payment" -> "upi-qr"
        "Contact Card" -> "contact-qr"
        else -> "qr-generator"
    }
    Screen.PdfConverter -> when (state.pdfTool) {
        "Merge PDF" -> "merge-pdf"
        "Split PDF" -> "split-pdf"
        "Rotate PDF" -> "rotate-pdf"
        "PDF to Images" -> "pdf-to-images"
        "Images to PDF" -> "images-to-pdf"
        "Watermark" -> "watermark-pdf"
        "Page Numbers" -> "page-numbers"
        "PDF Metadata" -> "pdf-metadata"
        "N-Up Print" -> "n-up-print"
        "Mask PDF" -> "mask-pdf"
        "Organize PDF" -> "organize-pdf"
        "Sign PDF" -> "sign-pdf"
        "PDF to Word" -> "pdf-to-word"
        "PDF to Excel" -> "pdf-to-excel"
        "PDF to PowerPoint" -> "pdf-to-powerpoint"
        "Word to PDF" -> "word-to-pdf"
        "Excel to PDF" -> "excel-to-pdf"
        "PowerPoint to PDF" -> "powerpoint-to-pdf"
        "Crop PDF" -> "crop-pdf"
        "PDF to Text" -> "pdf-to-text"
        "Extract Images" -> "extract-images-from-pdf"
        "Grayscale PDF" -> "grayscale-pdf"
        "Resize PDF" -> "resize-pdf"
        "Header & Footer" -> "header-footer-pdf"
        "Unlock PDF" -> "unlock-pdf"
        "Protect PDF" -> "protect-pdf"
        "Scan to Text" -> "scan-to-text"
        else -> "pdf-converter"
    }
    Screen.PdfEditor -> "pdf-editor"
    Screen.CompressPdf -> "compress-pdf"
    Screen.CompressImage -> "compress-image"
    Screen.Barcode -> "barcode-generator"
    Screen.QrScan -> "qr-scanner"
    Screen.ImageTools -> "image-tools"
    Screen.Scanner -> "scanner"
    Screen.RemoveBg -> "remove-background"
    Screen.ResizeImage -> "resize-image"
    Screen.PassportPhoto -> "passport-photo"
    Screen.CompressKb -> "image-compress-kb"
    Screen.SignatureMaker -> "signature-maker"
    Screen.CropRotate -> "crop-rotate"
    Screen.JoinPhotos -> "join-photos"
    Screen.PhotoEditor -> "photo-editor"
    Screen.PhotoWatermark -> "photo-watermark"
    Screen.AgeCalc -> "age-calculator"
    Screen.BmiCalc -> "bmi-calculator"
    Screen.UnitConvert -> "unit-converter"
    Screen.CurrencyConvert -> "currency-converter"
    Screen.PercentCalc -> "percent-calculator"
    Screen.GstCalc -> "gst-calculator"
    Screen.EmiCalc -> "emi-calculator"
    Screen.SiCalc -> "simple-interest-calculator"
    Screen.SipCalc -> "sip-calculator"
    Screen.Spin -> "spin-earn"
    Screen.Wallet -> "wallet"
    Screen.Coins -> "coins"
    Screen.Tasks -> "tasks"
    Screen.Bonus -> "bonus-code"
    Screen.Invite -> "invite-earn"
    Screen.Premium -> "premium"
    Screen.History -> "history"
    Screen.Notifications -> "notifications"
    Screen.Support -> "support"
    Screen.About -> "about"
    Screen.Settings -> "settings"
    Screen.Login -> "login"
    Screen.Placeholder -> ""
    Screen.FileShare -> "file-share"
    Screen.ZipExtract -> "zip-extract"
    Screen.ShareDownload -> if (state.shareId.isNotBlank()) "s/${state.shareId}" else ""
    Screen.CustomPage -> if (state.customPageId.isNotBlank()) "p/${state.customPageId}" else ""
}


/** Kul tool ginti asal catalogue se — ginti kabhi purani nahi padti
 *  (haath se likhi "39" asal 42 se peeche reh gayi thi, 2026-12-03). */
internal fun totalToolCount(): Int =
    qrCatalog().size + pdfCatalog().size + imageCatalog().size +
        converterCatalog().size + fileCatalog().size + earnCatalog().size

/** SEO: har route ka apna title + description. slugOf ke slug se
 *  milta hai; App() ka URL-sync effect har navigation par
 *  setPageMeta() se document.title, meta description, canonical
 *  aur Open Graph tags isi se update karta hai, taaki Google aur
 *  share previews ko har page ka sahi parichay mile. */
private fun pageMetaFor(slug: String): Pair<String, String> = when (slug) {
    "" -> "Kitnook | Free Online Tools: PDF, Image, QR, Calculators & File Share" to "Kitnook: Everything You Need, One Nook. Free QR code generator, PDF converter & editor, passport photo maker, calculators and Spin & Earn: all your tools in one place."
    "all-tools" -> "All ${totalToolCount()} Tools | Kitnook" to "Browse every free Kitnook tool in one place: PDF tools, image tools, QR tools, calculators, file sharing and rewards."
    "pdf-tools", "pdf-converter" -> "PDF Tools | Free Online PDF Converter & Editor | Kitnook" to "27 free PDF tools in one place: merge, split, compress, convert, edit, sign, watermark and unlock PDFs: files stay on your device."
    "image-tools" -> "Image Tools | Free Online Photo Tools | Kitnook" to "Free photo tools: passport photo maker, background remover, image compressor, resizer, crop, watermark and photo editor."
    "premium" -> "Kitnook Premium | Bigger File Share, More Spins, Free Credits" to "Go Premium on Kitnook: 10 GB file sharing, more daily spins, free credits and extra perks at a small price."
    "about" -> "About Kitnook | All-in-One Online Tools" to "Kitnook is your all-in-one online toolbox: PDF, photo, QR, calculators and file sharing in one place: fast, free and easy for everyone."
    "support" -> "Help & Support | Kitnook" to "Get help with Kitnook tools, Premium, wallet and rewards. Send a support ticket and track the reply here."
    "invite-earn" -> "Invite & Earn | Kitnook" to "Invite friends to Kitnook with your referral link and earn premium days for every friend who joins."
    "wallet" -> "Wallet | Kitnook" to "Your Kitnook wallet: balance, bonus codes, withdrawals and history in one place."
    "coins" -> "Coins | Kitnook" to "Your Kitnook coins balance and history."
    "history" -> "History | Kitnook" to "Your recent activity on Kitnook."
    "notifications" -> "Notifications | Kitnook" to "Your Kitnook notifications."
    "settings" -> "Profile & Settings | Kitnook" to "Manage your Kitnook profile and settings."
    "login" -> "Sign In | Kitnook" to "Sign in to Kitnook to use your wallet, Premium, file sharing and rewards across devices."
    "qr-generator" -> "QR Code Generator | Free Online Tool | Kitnook" to "Create custom QR codes instantly for links, text and more. Free, no sign-up, and your data stays on your device."
    "wifi-qr" -> "Wi-Fi QR Code Generator | Kitnook" to "Make a Wi-Fi QR code so guests join your network with one scan: free, no sign-up."
    "whatsapp-qr" -> "WhatsApp QR Code Generator | Kitnook" to "Create a QR code that opens a WhatsApp chat with your number: free and instant."
    "instagram-qr" -> "Instagram QR Code Generator | Kitnook" to "Make a QR code for your Instagram profile: free, instant, no sign-up."
    "telegram-qr" -> "Telegram QR Code Generator | Kitnook" to "Create a QR code for your Telegram username: free and instant."
    "upi-qr" -> "UPI QR Code Generator | Kitnook" to "Make a UPI payment QR code for your UPI ID: free, instant, works with all UPI apps."
    "contact-qr" -> "Contact Card QR Generator | Kitnook" to "Turn your contact details into a scannable vCard QR code: free, no sign-up."
    "qr-scanner" -> "QR Scanner | Free Online Tool | Kitnook" to "Scan and read QR codes with your camera or from an image: free online QR scanner."
    "barcode-generator" -> "Barcode Generator | Free Online Tool | Kitnook" to "Create barcodes in seconds in popular formats: free online barcode generator, no sign-up."
    "pdf-editor" -> "PDF Editor | Free Online Tool | Kitnook" to "Edit, annotate and manage PDF files online for free. Files stay on your device: no sign-up."
    "merge-pdf" -> "Merge PDF | Free Online Tool | Kitnook" to "Combine many PDFs into one file: free online, in seconds. Files stay on your device."
    "split-pdf" -> "Split PDF | Free Online Tool | Kitnook" to "Split a PDF into separate files: free online tool. Files stay on your device."
    "compress-pdf" -> "Compress PDF | Free Online Tool | Kitnook" to "Reduce PDF file size without quality loss: free online. Files stay on your device."
    "rotate-pdf" -> "Rotate PDF | Free Online Tool | Kitnook" to "Rotate PDF pages the right way: free online tool. Files stay on your device."
    "watermark-pdf" -> "Watermark PDF | Free Online Tool | Kitnook" to "Add a text watermark to PDF pages: free online tool. Files stay on your device."
    "page-numbers" -> "Add Page Numbers | Free Online Tool | Kitnook" to "Add page numbers to your PDF: free online tool. Files stay on your device."
    "sign-pdf" -> "Sign PDF | Free Online Tool | Kitnook" to "Sign a PDF with your signature: free online tool. Files stay on your device."
    "n-up-print" -> "N-Up Print | Free Online Tool | Kitnook" to "Fit 2 or 4 pages on one A4 sheet and save paper: free online tool."
    "mask-pdf" -> "Mask PDF | Free Online Tool | Kitnook" to "Hide Aadhaar / PAN numbers behind a black box before sharing: free online tool."
    "organize-pdf" -> "Organize PDF | Free Online Tool | Kitnook" to "Reorder or delete pages in a PDF: free online tool. Files stay on your device."
    "pdf-metadata" -> "PDF Metadata | Free Online Tool | Kitnook" to "View and edit PDF details like title and author: free online tool."
    "pdf-to-text" -> "PDF to Text | Free Online Tool | Kitnook" to "Pull the text out of a PDF as a plain .txt file: free online tool."
    "extract-images-from-pdf" -> "Extract Images from PDF | Free Online Tool | Kitnook" to "Pull the photos and pictures out of a PDF at original size: free online tool. Files stay on your device."
    "grayscale-pdf" -> "Grayscale PDF | Free Online Tool | Kitnook" to "Turn a colour PDF black & white for cheap printing: free online tool. Files stay on your device."
    "resize-pdf" -> "Resize PDF to A4 | Free Online Tool | Kitnook" to "Change every PDF page to A4, A5, Letter or Legal size for clean printing: free online tool. Files stay on your device."
    "header-footer-pdf" -> "Add Header & Footer to PDF | Free Online Tool | Kitnook" to "Print your shop or office name at the top and a date or note at the bottom of every PDF page: free online tool. Files stay on your device."
    "scan-to-text" -> "Scan to Text (OCR) | Free Online Tool | Kitnook" to "Read printed text from a scanned PDF or photo with OCR: no retyping, free online."
    "unlock-pdf" -> "Unlock PDF | Free Online Tool | Kitnook" to "Remove the password from a PDF you can open: free online tool."
    "pdf-to-images" -> "PDF to Images | Free Online Tool | Kitnook" to "Convert PDF pages into PNG or JPG images: free online tool. Files stay on your device."
    "pdf-to-word" -> "PDF to Word | Free Online Tool | Kitnook" to "Convert a PDF into an editable Word document: free online tool."
    "pdf-to-excel" -> "PDF to Excel | Free Online Tool | Kitnook" to "Convert a PDF into an editable Excel spreadsheet: free online tool."
    "pdf-to-powerpoint" -> "PDF to PowerPoint | Free Online Tool | Kitnook" to "Convert a PDF into editable PowerPoint slides: free online tool."
    "word-to-pdf" -> "Word to PDF | Free Online Tool | Kitnook" to "Convert a Word document into a PDF, ready to upload or print: free online tool. Files stay on your device."
    "excel-to-pdf" -> "Excel to PDF | Free Online Tool | Kitnook" to "Convert an Excel spreadsheet into a PDF, ready to upload or print: free online tool. Files stay on your device."
    "powerpoint-to-pdf" -> "PowerPoint to PDF | Free Online Tool | Kitnook" to "Convert a PowerPoint presentation into a PDF, ready to upload or print: free online tool. Files stay on your device."
    "crop-pdf" -> "Crop PDF | Free Online Tool | Kitnook" to "Trim white margins off PDF pages before printing: free online tool."
    "images-to-pdf" -> "Image to PDF | Free Online Tool | Kitnook" to "Turn photos into a single PDF: free online tool. Files stay on your device."
    "scanner" -> "Document Scanner | Free Online Tool | Kitnook" to "Scan documents with your camera and save clean PDFs: free online scanner."
    "compress-image" -> "Compress Image | Free Online Tool | Kitnook" to "Reduce image size without quality loss: free online image compressor."
    "image-compress-kb" -> "Compress Image to KB | Kitnook" to "Compress a photo to an exact KB size for online forms: free and instant."
    "signature-maker" -> "Signature Maker | Free Online Tool | Kitnook" to "Make a clean signature from a photo: free online signature maker."
    "crop-rotate" -> "Crop & Flip Photo | Free Online Tool | Kitnook" to "Crop, rotate and flip photos online for free."
    "join-photos" -> "Join Photos | Free Online Tool | Kitnook" to "Combine photos into one image: free online photo joiner."
    "photo-editor" -> "Photo Editor | Free Online Tool | Kitnook" to "Filters, text and quick edits for your photos: free online photo editor."
    "photo-watermark" -> "Photo Watermark | Free Online Tool | Kitnook" to "Add your name or logo to photos: free online watermark tool."
    "remove-background" -> "Remove Background | Free Online Tool | Kitnook" to "Remove a photo background in one tap: free online BG remover."
    "passport-photo" -> "Passport Photo Maker | Free Online Tool | Kitnook" to "Make passport-size photos at home with the right size and background: free."
    "resize-image" -> "Resize Image | Free Online Tool | Kitnook" to "Resize photos to exact pixels or inches: free online image resizer."
    "age-calculator" -> "Age Calculator | Free Online Tool | Kitnook" to "Find your exact age in years, months and days in seconds: free."
    "bmi-calculator" -> "BMI Calculator | Free Online Tool | Kitnook" to "Check your Body Mass Index instantly: free online BMI calculator."
    "unit-converter" -> "Unit Converter | Free Online Tool | Kitnook" to "Convert between different units: length, weight, temperature and more, free."
    "currency-converter" -> "Currency Converter | Free Online Tool | Kitnook" to "Convert one currency to another with live exchange rates: free."
    "percent-calculator" -> "Percentage Calculator | Free Online Tool | Kitnook" to "Calculate percentages in one tap: free online percentage calculator."
    "gst-calculator" -> "GST Calculator | Free Online Tool | Kitnook" to "Calculate GST, CGST and SGST instantly: add GST to a price or find the GST hidden inside it, free."
    "emi-calculator" -> "EMI Calculator | Free Online Tool | Kitnook" to "Work out your loan EMI instantly: monthly payment, total interest and total amount, free."
    "simple-interest-calculator" -> "Simple Interest Calculator | Free Online Tool | Kitnook" to "Work out simple interest instantly: monthly interest, total interest and total amount to repay, free."
    "sip-calculator" -> "SIP Calculator | Free Online Tool | Kitnook" to "Plan your monthly SIP instantly: maturity value, total invested and estimated gains, free."
    "file-share" -> "File Share | Send Files up to 5 GB Free | Kitnook" to "Send any file up to 5 GB free (10 GB Premium) with a link + QR code. Files auto-delete in 7 days."
    "zip-extract" -> "ZIP Extractor | Free Online Tool | Kitnook" to "Open a ZIP and download the files inside: right in your browser, free."
    "spin-earn" -> "Spin & Earn | Kitnook" to "Spin the wheel and win daily rewards on Kitnook."
    "tasks" -> "Tasks & Earn | Kitnook" to "Complete simple tasks and earn rewards in your Kitnook wallet."
    "bonus-code" -> "Bonus Code | Kitnook" to "Redeem a bonus code for rewards in your Kitnook wallet."
    else -> "Kitnook | Free Online Tools: PDF, Image, QR, Calculators & File Share" to "Kitnook: Everything You Need, One Nook. Free QR code generator, PDF converter & editor, passport photo maker, calculators and Spin & Earn: all your tools in one place."
}

private fun applySlug(state: AppState, rawHash: String): Boolean {
    // Public share links /s/<id>: share ids are case-sensitive, so this
    // route is matched BEFORE the slug is lowercased below.
    val segs = rawHash.removePrefix("#").trim().trim('/').split('/')
    if (segs.size == 2 && segs[0].equals("s", ignoreCase = true) && segs[1].isNotBlank()) {
        state.openShareDownload(segs[1])
        return true
    }
    // Admin custom text pages /p/<buttonId> — wahi pattern.
    if (segs.size == 2 && segs[0].equals("p", ignoreCase = true) && segs[1].isNotBlank()) {
        state.openCustomPage(segs[1])
        return true
    }
    val slug = rawHash.removePrefix("#").removePrefix("/").trim().trim('/').lowercase()
    when (slug) {
        "", "home" -> state.navigate(Screen.Dashboard)
        "all-tools" -> state.navigate(Screen.AllTools)
        "qr-generator", "website-qr" -> state.openQr(QrPreset("Website URL", "Website URL", ""))
        "wifi-qr" -> state.openQr(QrPreset("Wi-Fi", "Wi-Fi Name (SSID)", "WIFI:T:WPA;S:;P:;;"))
        "whatsapp-qr" -> state.openQr(QrPreset("WhatsApp", "WhatsApp Number", "https://wa.me/"))
        "instagram-qr" -> state.openQr(QrPreset("Instagram", "Instagram Username", "https://instagram.com/"))
        "telegram-qr" -> state.openQr(QrPreset("Telegram", "Telegram Username", "https://t.me/"))
        "upi-qr" -> state.openQr(QrPreset("UPI Payment", "UPI ID", "upi://pay?pa=&pn="))
        "contact-qr" -> state.openQr(QrPreset("Contact Card", "Contact Details", "BEGIN:VCARD\nVERSION:3.0\nFN:\nTEL:\nEND:VCARD"))
        "pdf-converter" -> state.openPdf("PDF Converter")
        // Alias: the All Tools category for this hub is "PDF Tools", so
        // the natural slug must open it too (a mistyped slug otherwise
        // falls back to Home silently). Added 2 Dec 2026.
        "pdf-tools" -> state.openPdf("PDF Converter")
        "merge-pdf" -> state.openPdf("Merge PDF")
        "split-pdf" -> state.openPdf("Split PDF")
        "rotate-pdf" -> state.openPdf("Rotate PDF")
        "pdf-to-images" -> state.openPdf("PDF to Images")
        "images-to-pdf" -> state.openPdf("Images to PDF")
        "watermark-pdf" -> state.openPdf("Watermark")
        "page-numbers" -> state.openPdf("Page Numbers")
        "pdf-metadata" -> state.openPdf("PDF Metadata")
        "n-up-print" -> state.openPdf("N-Up Print")
        "mask-pdf" -> state.openPdf("Mask PDF")
        "organize-pdf" -> state.openPdf("Organize PDF")
        "sign-pdf" -> state.openPdf("Sign PDF")
        "pdf-to-word" -> state.openPdf("PDF to Word")
        "pdf-to-excel" -> state.openPdf("PDF to Excel")
        "pdf-to-powerpoint" -> state.openPdf("PDF to PowerPoint")
        "word-to-pdf" -> state.openPdf("Word to PDF")
        "excel-to-pdf" -> state.openPdf("Excel to PDF")
        "powerpoint-to-pdf" -> state.openPdf("PowerPoint to PDF")
        "crop-pdf" -> state.openPdf("Crop PDF")
        "pdf-to-text" -> state.openPdf("PDF to Text")
        "extract-images-from-pdf" -> state.openPdf("Extract Images")
        "grayscale-pdf" -> state.openPdf("Grayscale PDF")
        "resize-pdf" -> state.openPdf("Resize PDF")
        "header-footer-pdf" -> state.openPdf("Header & Footer")
        "scan-to-text" -> state.openPdf("Scan to Text")
        "unlock-pdf" -> state.openPdf("Unlock PDF")
        "protect-pdf" -> state.openPdf("Protect PDF")
        "pdf-editor" -> state.navigate(Screen.PdfEditor)
        "compress-pdf" -> state.navigate(Screen.CompressPdf)
        "compress-image" -> state.navigate(Screen.CompressImage)
        "barcode-generator" -> state.navigate(Screen.Barcode)
        "qr-scanner" -> state.navigate(Screen.QrScan)
        "image-tools" -> state.navigate(Screen.ImageTools)
        // Alias: the hub's tool pages call it "Photo Tools" in their
        // breadcrumbs, so the natural slug must open it too (a mistyped
        // slug otherwise falls back to Home silently). Added 2 Dec 2026.
        "photo-tools" -> state.navigate(Screen.ImageTools)
        "scanner" -> state.navigate(Screen.Scanner)
        // Alias: the All Tools card is titled "Document Scanner", so
        // the natural slug must open it too (a mistyped slug otherwise
        // falls back to Home silently). Added 2 Dec 2026, evening run.
        "document-scanner" -> state.navigate(Screen.Scanner)
        "remove-background" -> state.navigate(Screen.RemoveBg)
        "resize-image" -> state.navigate(Screen.ResizeImage)
        "passport-photo" -> state.navigate(Screen.PassportPhoto)
        "image-compress-kb" -> state.navigate(Screen.CompressKb)
        "signature-maker" -> state.navigate(Screen.SignatureMaker)
        "crop-rotate" -> state.navigate(Screen.CropRotate)
        "join-photos" -> state.navigate(Screen.JoinPhotos)
        "photo-editor" -> state.navigate(Screen.PhotoEditor)
        "photo-watermark" -> state.navigate(Screen.PhotoWatermark)
        "age-calculator" -> state.navigate(Screen.AgeCalc)
        "bmi-calculator" -> state.navigate(Screen.BmiCalc)
        "unit-converter" -> state.navigate(Screen.UnitConvert)
        "currency-converter" -> state.navigate(Screen.CurrencyConvert)
        "percent-calculator" -> state.navigate(Screen.PercentCalc)
        "gst-calculator" -> state.navigate(Screen.GstCalc)
        "emi-calculator" -> state.navigate(Screen.EmiCalc)
        "simple-interest-calculator" -> state.navigate(Screen.SiCalc)
        "sip-calculator" -> state.navigate(Screen.SipCalc)
        // Alias: the tool is titled "Percentage Calculator", so the
        // natural slug must open it too (a mistyped slug otherwise
        // falls back to Home silently). Added 1 Dec 2026, afternoon run.
        "percentage-calculator" -> state.navigate(Screen.PercentCalc)
        "spin-earn" -> state.navigate(Screen.Spin)
        // Alias: the feature is titled "Spin & Earn" on screen, so the
        // natural slug must open it too (a mistyped slug otherwise
        // falls back to Home silently). Added 1 Dec 2026, evening run.
        "spin-and-earn" -> state.navigate(Screen.Spin)
        "wallet" -> state.navigate(Screen.Wallet)
        "coins" -> state.navigate(Screen.Coins)
        "tasks" -> state.navigate(Screen.Tasks)
        "bonus-code" -> state.navigate(Screen.Bonus)
        "invite-earn" -> state.navigate(Screen.Invite)
        "premium" -> state.navigate(Screen.Premium)
        "history" -> state.navigate(Screen.History)
        "notifications" -> state.navigate(Screen.Notifications)
        "support" -> state.navigate(Screen.Support)
        "about" -> state.navigate(Screen.About)
        "settings" -> state.navigate(Screen.Settings)
        "login" -> state.navigate(Screen.Login)
        "file-share" -> state.navigate(Screen.FileShare)
        "zip-extract" -> state.navigate(Screen.ZipExtract)
        else -> return false
    }
    return true
}

/**
 * The one download action behind the Home card and the sidebar button:
 * latest APK when the version feed loaded, the public releases page
 * when it failed, and an honest "still checking" toast while loading.
 */
fun downloadAppAction(state: AppState) {
    val rel = state.appRelease
    when {
        rel != null -> downloadUrl(rel.apkUrl, rel.fileName)
        state.appReleaseFailed -> downloadUrl(APP_APK_PATH, "Kitnook.apk")
        else -> state.toast("Checking for the latest app version…")
    }
}

/** Shell ke neeche har screen ko AppState dene ka local — taaki
 *  shared hisse (jaise page-end ka static SiteFooter) bina har
 *  signature badle state use kar saken. */
val LocalAppState = compositionLocalOf<AppState?> { null }

@Composable
fun App() {
    val state = remember { AppState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try {
            state.darkMode = window.localStorage.getItem("qm_dark") == "1"
            // Referral link landing (?ref=CODE): stash the code; the Invite
            // screen offers it for one-tap apply after sign-up/login.
            val search = window.location.search
            if (search.contains("ref=")) {
                val code = search.substringAfter("ref=")
                    .takeWhile { it.isLetterOrDigit() }
                if (code.isNotBlank()) window.localStorage.setItem("qm_pending_ref", code.uppercase())
            }
        } catch (e: Exception) { }
        if (state.user != null) state.refreshProfile()
        state.loadAppRelease()
        state.loadCoinEnabled()
        state.loadFileShareEnabled()
        state.loadFeatureCfg()
    }
    // Settings live-poll: tab khula rahe to settings/config har ~45s
    // me dobara padha jata hai — Admin ka maintenance/feature switch
    // bina manual refresh ke turant lag jata hai (aur band karne par
    // site khud wapas bhi aa jati hai). Ek chhota doc read per poll;
    // poll fail ho to last-known config, site is wajah se kabhi
    // nahi girti.
    LaunchedEffect(Unit) {
        while (true) {
            delay(45_000)
            try { state.refreshFeatureCfg() } catch (e: Exception) { }
        }
    }
    LaunchedEffect(state.user) {
        state.refreshCoinBalance()
        if (state.user != null) {
            // App-parity presence + referral-index maintenance (best effort).
            try { EarnApi.ensureReferralProfile() } catch (e: Exception) { }
        }
    }
    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2800)
            state.toastMessage = null
        }
    }

    // Path routing: open a shared link's tool directly, keep the URL
    // in sync with in-app navigation, and follow Back/Forward.
    LaunchedEffect(Unit) {
        try { applySlug(state, window.location.pathname) } catch (e: Exception) { }
    }
    LaunchedEffect(state.screen, state.pdfTool, state.qrPreset, state.shareId, state.customPageId) {
        try {
            val slug = slugOf(state)
            val want = if (slug.isEmpty()) "/" else "/$slug"
            if (window.location.pathname != want) {
                val url = if (want == "/")
                    want + window.location.search
                else want
                window.history.pushState(null, "", url)
            }
        } catch (e: Exception) { }
        try {
            val s2 = slugOf(state)
            val meta = pageMetaFor(s2)
            setPageMeta(meta.first, meta.second,
                "https://kitnook.xyz" + if (s2.isEmpty()) "/" else "/$s2")
        } catch (e: Exception) { }
    }
    DisposableEffect(Unit) {
        val listener: (org.w3c.dom.events.Event) -> Unit = {
            try { applySlug(state, window.location.pathname) } catch (e: Exception) { }
        }
        window.addEventListener("popstate", listener)
        onDispose { window.removeEventListener("popstate", listener) }
    }

    QrMasterTheme(darkTheme = state.darkMode) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize()) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    // Website Maintenance Mode (Admin Website Control,
                    // webMaintenanceMode): ON ho to poori site ki jagah
                    // saaf maintenance page — sidebar/content kuch nahi.
                    if (state.featureCfg?.webMaintenanceMode == true) {
                        MaintenanceScreen(state)
                    } else {
                        CompositionLocalProvider(LocalAppState provides state) {
                            if (maxWidth >= 760.dp) DesktopShell(state) else MobileShell(state)
                        }
                    }
                }
                // Toast
                val toast = state.toastMessage
                if (toast != null) {
                    Box(
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFF0A2A6C))
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(toast, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
    // keep scope referenced for future shell actions
    LaunchedEffect(scope) { }
}

@Composable
fun DesktopShell(state: AppState) {
    var megaOpen by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        TopBar(state, megaOpen) { megaOpen = !megaOpen }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            ScreenContent(state)
            if (megaOpen) {
                // The mega menu OVERLAYS the content (starting exactly under
                // the top bar, where it always appeared) instead of sitting
                // in the shell's column flow. In flow, opening it pushed the
                // WHOLE page down by the panel's full ~680dp height and
                // closing it snapped everything back — the site-wide
                // jump/"split" Ayan filmed on his shop PC (measured: the
                // "Popular Tools" heading moved cy 241 -> 920 on open).
                // As an overlay the page underneath does not move at all.
                // Layout behaviour only — same panel, same look; the scroll
                // wrapper only matters on short screens, where it keeps the
                // panel's last rows reachable instead of clipped.
                Box(
                    Modifier.fillMaxSize()
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) { megaOpen = false }
                ) {
                    Box(
                        Modifier.fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        MegaPanel(state) { megaOpen = false }
                    }
                }
            }
        }
        // NOTE: yahan koi footer NAHI hai — bada footer har page ke
        // scroll ke AAKHIR me static aata hai (SiteFooter() screens ke
        // andar). Shell me footer rakhne se woh screen par chipak
        // jata tha aur content ko dhak deta tha (Ayan ki shikayat).
    }
}

@Composable
fun MobileShell(state: AppState) {
    // PDF Editor focus mode (Ayan, 3 Dec 2026): editor khula ho to
    // shell ki bheed (top bar, pills, bottom nav) hat jati hai taaki
    // page ko screen ki zyada se zyada unchai mile aur poora page ek
    // saath dikhe (Smallpdf jaisa). Editor ke andar apni patli patti
    // (wapas + file naam + Download) hai. Editor se bahar aate hi
    // shell wapas aa jata hai; desktop shell bilkul alag hai.
    val editorFocus = state.screen == Screen.PdfEditor
    Column(Modifier.fillMaxSize()) {
        if (!editorFocus) {
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LogoMark(32.dp)
            Spacer(Modifier.width(8.dp))
            Text("Kitnook", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = NavyText)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(38.dp).clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable { state.navigate(Screen.AllTools) },
                contentAlignment = Alignment.Center
            ) { QrIcon(IconKind.Search, MutedText, size = 19.dp) }
            Spacer(Modifier.width(8.dp))
            if (state.user == null) {
                Box(
                    Modifier.height(38.dp).clip(RoundedCornerShape(11.dp))
                        .background(PurplePrimary)
                        .clickable { state.navigate(Screen.Login) }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) { Text("Sign Up", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp) }
            } else {
                if (state.coinEnabled != false) {
                    CoinChip(state)
                    Spacer(Modifier.width(8.dp))
                }
                AvatarButton(state)
            }
        }
        MobilePillsRow(state)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            ScreenContent(state)
        }
        if (!editorFocus) {
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            val items = listOf(
                Triple(Screen.Dashboard, IconKind.Home, "Home"),
                Triple(Screen.AllTools, IconKind.Grid, "Tools"),
                Triple(Screen.Wallet, IconKind.Wallet, "Wallet"),
                Triple(Screen.Premium, IconKind.Crown, "Premium"),
                Triple(Screen.Settings, IconKind.Person, "Profile")
            )
            items.forEach { (s, icon, label) ->
                val selected = if (s == Screen.Settings) {
                    state.screen == Screen.Settings || state.screen == Screen.Login
                } else state.screen == s
                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        if (s == Screen.Settings) {
                            state.navigate(if (state.user != null) Screen.Settings else Screen.Login)
                        } else state.navigate(s)
                    },
                    icon = { QrIcon(icon, if (selected) PurplePrimary else MutedText, size = 21.dp) },
                    label = { Text(label, fontSize = 11.sp) }
                )
            }
        }
        }
    }
}

/** Mobile category pills row (approved design): one-tap category
 *  jumps directly under the top bar. */
@Composable
private fun MobilePillsRow(state: AppState) {
    val pills = listOf(
        "Home" to "Home", "All Tools" to "All Tools", "PDF Tools" to "PDF Tools",
        "Image Tools" to "Image Tools", "QR Tools" to "QR Tools",
        "Calculators" to "Converters", "File Share" to "File Share", "Premium" to "Premium"
    )
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        pills.forEach { (label, key) ->
            val active = when (key) {
                "Home" -> state.screen == Screen.Dashboard
                "All Tools" -> state.screen == Screen.AllTools && state.toolsChip == "All Tools"
                "File Share" -> state.screen == Screen.FileShare
                "Premium" -> state.screen == Screen.Premium
                else -> state.screen == Screen.AllTools && state.toolsChip == key
            }
            Box(
                Modifier.height(36.dp).clip(RoundedCornerShape(18.dp))
                    .background(if (active) PurplePrimary else Color.White)
                    .border(1.dp, if (active) PurplePrimary else MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .clickable {
                        when (key) {
                            "Home" -> state.navigate(Screen.Dashboard)
                            "File Share" -> state.navigate(Screen.FileShare)
                            "Premium" -> state.navigate(Screen.Premium)
                            "All Tools" -> { state.toolsChip = "All Tools"; state.navigate(Screen.AllTools) }
                            else -> { state.toolsChip = key; state.navigate(Screen.AllTools) }
                        }
                    }
                    .padding(horizontal = 15.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    color = if (active) Color.White else MutedText
                )
            }
        }
    }
}

/** The Kitnook "K" logo (approved design): blue gradient tile with
 *  a bold white K — the website's official mark. */
@Composable
fun LogoMark(size: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.29f))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF4A86FF), Color(0xFF2563EB), Color(0xFF1E40AF))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "K",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * 0.58f).sp
        )
    }
}

@Composable
fun AvatarButton(state: AppState) {
    val initial = (state.profile?.name?.firstOrNull()
        ?: state.user?.email?.firstOrNull()
        ?: 'G').uppercaseChar().toString()
    Box(
        Modifier.size(38.dp).clip(CircleShape).background(PurplePrimary)
            .clickable { state.navigate(if (state.user != null) Screen.Settings else Screen.Login) },
        contentAlignment = Alignment.Center
    ) {
        Text(initial, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

/**
 * Header coin chip (Ayan 2026-11-28): upar wali safed patti me bell/
 * avatar ke paas — sona sikka + balance; tap = Coins page. Sirf
 * login par dikhta hai; kill-switch band ho to bilkul nahi.
 */
@Composable
fun CoinChip(state: AppState) {
    if (state.user == null || state.coinEnabled == false) return
    Row(
        Modifier.height(38.dp).clip(RoundedCornerShape(19.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(19.dp))
            .clickable { state.navigate(Screen.Coins) }
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoinBadge(18.dp)
        Spacer(Modifier.width(6.dp))
        Text(
            state.coinBalance?.toString() ?: "…",
            fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = NavyText
        )
    }
}

@Composable
private fun TopLink(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(10.dp))
            .background(if (active) Color(0xFFEAF1FE) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(
            label, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold,
            color = if (active) PurpleDeep else MutedText
        )
    }
}

@Composable
fun TopBar(state: AppState, megaOpen: Boolean, onToggleMega: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier.clip(RoundedCornerShape(10.dp))
                    .clickable { state.navigate(Screen.Dashboard) }
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LogoMark(36.dp)
                Spacer(Modifier.width(9.dp))
                Text("Kitnook", fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, color = NavyText)
            }
            Spacer(Modifier.width(16.dp))
            TopLink("Home", state.screen == Screen.Dashboard) { state.navigate(Screen.Dashboard) }
            TopLink("All Tools ▾", megaOpen) { onToggleMega() }
            TopLink("PDF Tools", state.screen == Screen.AllTools && state.toolsChip == "PDF Tools") {
                state.toolsChip = "PDF Tools"; state.navigate(Screen.AllTools)
            }
            TopLink("Image Tools", state.screen == Screen.AllTools && state.toolsChip == "Image Tools") {
                state.toolsChip = "Image Tools"; state.navigate(Screen.AllTools)
            }
            TopLink("QR Tools", state.screen == Screen.AllTools && state.toolsChip == "QR Tools") {
                state.toolsChip = "QR Tools"; state.navigate(Screen.AllTools)
            }
            TopLink("Calculators", state.screen == Screen.AllTools && state.toolsChip == "Converters") {
                state.toolsChip = "Converters"; state.navigate(Screen.AllTools)
            }
            TopLink("File Share", state.screen == Screen.FileShare) { state.navigate(Screen.FileShare) }
            TopLink("Premium", state.screen == Screen.Premium) { state.navigate(Screen.Premium) }
            Spacer(Modifier.weight(1f))
            // Search -> All Tools (its search field takes over there)
            Box(
                Modifier.size(40.dp).clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable { state.toolsChip = "All Tools"; state.navigate(Screen.AllTools) },
                contentAlignment = Alignment.Center
            ) { QrIcon(IconKind.Search, MutedText, size = 19.dp) }
            Spacer(Modifier.width(6.dp))
            // Theme toggle
            Box(
                Modifier.size(40.dp).clip(CircleShape)
                    .clickable {
                        state.darkMode = !state.darkMode
                        try {
                            window.localStorage.setItem("qm_dark", if (state.darkMode) "1" else "0")
                        } catch (e: Exception) { }
                    },
                contentAlignment = Alignment.Center
            ) { QrIcon(if (state.darkMode) IconKind.Moon else IconKind.Sun, MutedText, size = 20.dp) }
            // Bell -> Notifications; dot lights from the screen's checks.
            Box(
                Modifier.size(40.dp).clip(CircleShape)
                    .clickable { state.navigate(Screen.Notifications) },
                contentAlignment = Alignment.Center
            ) {
                QrIcon(IconKind.Bell, MutedText, size = 20.dp)
                if (state.notifDot) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(top = 7.dp, end = 8.dp)
                            .size(8.dp).clip(CircleShape).background(Color(0xFFEF4444))
                    )
                }
            }
            if (state.user != null) {
                if (state.coinEnabled != false) {
                    Spacer(Modifier.width(6.dp))
                    CoinChip(state)
                }
                Spacer(Modifier.width(8.dp))
                AvatarButton(state)
            } else {
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier.height(40.dp).clip(RoundedCornerShape(11.dp))
                        .border(1.5.dp, PurplePrimary, RoundedCornerShape(11.dp))
                        .clickable { state.navigate(Screen.Login) }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) { Text("Sign In", color = PurpleDeep, fontWeight = FontWeight.Bold, fontSize = 13.5.sp) }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.height(40.dp).clip(RoundedCornerShape(11.dp))
                        .background(PurplePrimary)
                        .clickable { state.navigate(Screen.Login) }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) { Text("Sign Up", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp) }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline))
    }
}

/** All Tools mega panel (approved design): full-width dropdown under
 *  the top bar — all tools in 6 category columns, small icon + name
 *  lines, one screen, no internal scrolling. */
@Composable
fun MegaPanel(state: AppState, onClose: () -> Unit) {
    val cats = megaCategories(state)
    val total = cats.sumOf { it.tools.size }
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            cats.forEach { cat ->
                Column(Modifier.weight(1f)) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                            .clickable {
                                state.toolsChip = cat.chipKey
                                state.navigate(Screen.AllTools)
                                onClose()
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(cat.color),
                            contentAlignment = Alignment.Center
                        ) { QrIcon(cat.icon, Color.White, size = 17.dp) }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(cat.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NavyText, maxLines = 2, lineHeight = 15.sp)
                            Text("${cat.tools.size} Tools", fontSize = 10.5.sp, color = MutedText)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    cat.tools.forEach { t ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                .clickable { t.action(state); onClose() }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(t.color),
                                contentAlignment = Alignment.Center
                            ) { QrIcon(t.icon, Color.White, size = 13.dp) }
                            Spacer(Modifier.width(8.dp))
                            Text(t.name, fontSize = 12.5.sp, color = Color(0xFF24334F), maxLines = 1)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline))
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$total tools in 6 categories — tap any tool to open it.", fontSize = 12.5.sp, color = MutedText)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.height(34.dp).clip(RoundedCornerShape(9.dp))
                    .border(1.5.dp, PurplePrimary, RoundedCornerShape(9.dp))
                    .clickable { onClose() }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) { Text("Close", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PurpleDeep) }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.height(34.dp).clip(RoundedCornerShape(9.dp))
                    .background(PurplePrimary)
                    .clickable {
                        state.toolsChip = "All Tools"
                        state.navigate(Screen.AllTools)
                        onClose()
                    }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) { Text("Open All Tools Page →", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White) }
        }
    }
}

/** Big navy footer (approved design) — brand + link columns, Kitnook
 *  only: no personal data anywhere. Narrow screens (<600dp) stack the
 *  four sections vertically — in one row they squeezed to ~85dp each and
 *  words broke mid-word ("Kitn ook", "Categorie s", "Suppo rt"). */
@Composable
fun SiteFooter() {
    val state = LocalAppState.current ?: return
    BoxWithConstraints(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(NavyFooter)
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        val narrow = maxWidth < 600.dp
        Column(Modifier.fillMaxWidth()) {
            if (narrow) {
                FooterBrand(state, Modifier.fillMaxWidth())
                Spacer(Modifier.height(16.dp))
                FooterColumn("Quick Links", footerQuickLinks(state), Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                FooterColumn("Tool Categories", footerToolCategories(state), Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                FooterColumn("Support", footerSupportLinks(state), Modifier.fillMaxWidth())
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                    FooterBrand(state, Modifier.weight(1.3f))
                    FooterColumn("Quick Links", footerQuickLinks(state), Modifier.weight(0.7f))
                    FooterColumn("Tool Categories", footerToolCategories(state), Modifier.weight(0.8f))
                    FooterColumn("Support", footerSupportLinks(state), Modifier.weight(0.7f))
                }
            }
            Spacer(Modifier.height(13.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.12f)))
            Spacer(Modifier.height(9.dp))
            if (narrow) {
                Column {
                    Text("© 2026 Kitnook — All-in-One Online Tools", color = Color(0xFF849CD2), fontSize = 12.sp)
                    Spacer(Modifier.height(3.dp))
                    Text("Photo · PDF · QR · File Share · Calculators", color = Color(0xFF849CD2), fontSize = 12.sp)
                }
            } else {
                Row(Modifier.fillMaxWidth()) {
                    Text("© 2026 Kitnook — All-in-One Online Tools", color = Color(0xFF849CD2), fontSize = 12.sp)
                    Spacer(Modifier.weight(1f))
                    Text("Photo · PDF · QR · File Share · Calculators", color = Color(0xFF849CD2), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun FooterBrand(state: AppState, modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoMark(30.dp)
            Spacer(Modifier.width(9.dp))
            Text("Kitnook", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        }
        Spacer(Modifier.height(9.dp))
        Text(
            "Kitnook is your all-in-one online toolbox — PDF, photo, QR, calculators and file sharing in one place, built to be fast and easy for everyone.",
            color = Color(0xFFA9C0EE), fontSize = 12.sp, lineHeight = 16.5.sp
        )
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Text("${totalToolCount()} Tools · ${megaCategories(state).size} Categories", color = Color(0xFFC7D8FB), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun footerQuickLinks(state: AppState): List<Pair<String, () -> Unit>> = listOf(
    "Home" to { state.navigate(Screen.Dashboard) },
    "All Tools" to { state.toolsChip = "All Tools"; state.navigate(Screen.AllTools) },
    "Premium" to { state.navigate(Screen.Premium) },
    "Download App" to { downloadAppAction(state) },
    "About Us" to { state.navigate(Screen.About) }
)

private fun footerToolCategories(state: AppState): List<Pair<String, () -> Unit>> = listOf(
    "PDF Tools" to { state.toolsChip = "PDF Tools"; state.navigate(Screen.AllTools) },
    "Image Tools" to { state.toolsChip = "Image Tools"; state.navigate(Screen.AllTools) },
    "QR & Barcode" to { state.toolsChip = "QR Tools"; state.navigate(Screen.AllTools) },
    "Calculators" to { state.toolsChip = "Converters"; state.navigate(Screen.AllTools) },
    "File Tools" to { state.toolsChip = "More"; state.navigate(Screen.AllTools) }
)

private fun footerSupportLinks(state: AppState): List<Pair<String, () -> Unit>> = listOf(
    "Help & Support" to { state.navigate(Screen.Support) },
    "My Tickets" to { state.navigate(Screen.Support) },
    "Spin & Earn" to { state.navigate(Screen.Spin) },
    "Wallet" to { state.navigate(Screen.Wallet) }
)

@Composable
private fun FooterColumn(title: String, links: List<Pair<String, () -> Unit>>, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.height(7.dp))
        links.forEach { (label, action) ->
            Text(
                label, color = Color(0xFFA9C0EE), fontSize = 12.5.sp,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { action() }
                    .padding(horizontal = 2.dp, vertical = 3.dp)
            )
        }
    }
}
