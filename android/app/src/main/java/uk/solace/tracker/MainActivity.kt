package uk.solace.tracker

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.DocumentsContract
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.lifecycleScope
import androidx.webkit.WebViewAssetLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var rootContainer: FrameLayout
    private lateinit var lockOverlay: FrameLayout
    private var fileUploadCallback: ValueCallback<Array<Uri>>? = null
    private var pageReady = false
    private var pendingNotificationAction: String? = null
    private var isUnlocked = false
    private var lastPausedAtMs = 0L

    private val securityPrefs by lazy {
        getSharedPreferences("solace_security", Context.MODE_PRIVATE)
    }

    private val vaultMirrorFile: File
        get() = File(filesDir, "solace_vault_mirror.json")

    // Android 13+ Notification permission launcher
    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        evalJs("window.onSolacePermissionResult && window.onSolacePermissionResult($granted);")
    }

    // Android Health Connect READ_SLEEP permission launcher
    private val healthConnectPermLauncher = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { grantedSet ->
        val ok = grantedSet.containsAll(HealthConnectHelper.SLEEP_PERMISSIONS)
        evalJs("window.onHealthConnectPermissionStatus && window.onHealthConnectPermissionStatus($ok);")
    }

    // Native File Chooser for importing .json / .solace backup files
    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val cb = fileUploadCallback
        fileUploadCallback = null
        if (cb == null) return@registerForActivityResult
        val uri = if (res.resultCode == RESULT_OK) res.data?.data else null
        cb.onReceiveValue(if (uri != null) arrayOf(uri) else null)
    }

    // Storage Access Framework folder picker for automatic backups
    private val backupFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                contentResolver.takePersistableUriPermission(treeUri, flags)
                securityPrefs.edit().putString("auto_backup_tree_uri", treeUri.toString()).apply()
                evalJs("window.onSolaceBackupFolderResult && window.onSolaceBackupFolderResult(true);")
            } catch (_: Exception) {
                evalJs("window.onSolaceBackupFolderResult && window.onSolaceBackupFolderResult(false);")
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ReminderScheduler.ensureChannel(this)

        pendingNotificationAction = intent?.getStringExtra(ReminderScheduler.EXTRA_SOLACE_ACTION)

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        webView = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#0D1216"))
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = true
                mediaPlaybackRequiresUserGesture = false
                cacheMode = WebSettings.LOAD_DEFAULT
                textZoom = 100
            }
            addJavascriptInterface(SolaceJsBridge(), "SolaceAndroid")

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ): WebResourceResponse? {
                    return assetLoader.shouldInterceptRequest(request.url)
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    super.onPageFinished(view, url)
                    pageReady = true
                    pendingNotificationAction?.let { act ->
                        pendingNotificationAction = null
                        dispatchNotificationActionToWeb(act)
                    }
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean {
                    val url = request.url.toString()
                    if (url.startsWith("https://appassets.androidplatform.net/")) {
                        return false
                    }
                    return try {
                        startActivity(Intent(Intent.ACTION_VIEW, request.url))
                        true
                    } catch (_: Exception) {
                        true
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    fileUploadCallback?.onReceiveValue(null)
                    fileUploadCallback = filePathCallback
                    return try {
                        val pickIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "*/*"
                        }
                        filePickerLauncher.launch(Intent.createChooser(pickIntent, "Select Solace Backup File"))
                        true
                    } catch (_: Exception) {
                        fileUploadCallback = null
                        false
                    }
                }
            }
        }

        lockOverlay = buildLockOverlay()
        rootContainer = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#0D1216"))
            addView(webView, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            ))
            addView(lockOverlay, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            ))
        }
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        setContentView(rootContainer)
        syncFlagSecure(isAppLockEnabled())

        if (isAppLockEnabled() && canUseBiometrics()) {
            lockOverlay.visibility = View.VISIBLE
            isUnlocked = false
            promptBiometricUnlock()
        } else {
            lockOverlay.visibility = View.GONE
            isUnlocked = true
        }

        webView.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (lockOverlay.visibility == View.VISIBLE) {
                    moveTaskToBack(true)
                    return
                }
                // Close open modals/sheets first or let Android minimize cleanly
                webView.evaluateJavascript(
                    """
                    (function() {
                      var q = document.getElementById('quiet-mode-overlay');
                      if (q && !q.classList.contains('hidden')) { q.classList.add('hidden'); return 'handled'; }
                      var m = document.getElementById('solace-modal');
                      if (m && !m.classList.contains('hidden')) { m.classList.add('hidden'); return 'handled'; }
                      var sheets = document.querySelectorAll('.sheet-backdrop:not(.hidden)');
                      if (sheets.length > 0) { sheets[sheets.length - 1].classList.add('hidden'); return 'handled'; }
                      var cNav = document.getElementById('checkin-nav-bar');
                      if (cNav && !cNav.classList.contains('hidden')) {
                        var b = document.getElementById('btn-checkin-back');
                        if (b) b.click();
                        return 'handled';
                      }
                      return 'none';
                    })();
                    """.trimIndent()
                ) { res ->
                    if (res != "\"handled\"") {
                        moveTaskToBack(true)
                    }
                }
            }
        })
    }

    override fun onPause() {
        super.onPause()
        lastPausedAtMs = System.currentTimeMillis()
    }

    override fun onResume() {
        super.onResume()
        if (isAppLockEnabled() && canUseBiometrics()) {
            val elapsed = System.currentTimeMillis() - lastPausedAtMs
            if (lastPausedAtMs > 0L && elapsed > 30_000L) {
                isUnlocked = false
            }
            if (!isUnlocked) {
                lockOverlay.visibility = View.VISIBLE
                promptBiometricUnlock()
            }
        } else {
            lockOverlay.visibility = View.GONE
            isUnlocked = true
        }
    }

    private fun isAppLockEnabled(): Boolean {
        return securityPrefs.getBoolean("biometric_lock_enabled", false)
    }

    private fun syncFlagSecure(enabled: Boolean) {
        runOnUiThread {
            if (enabled) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun canUseBiometrics(): Boolean {
        val bm = BiometricManager.from(this)
        val res = bm.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        return res == BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun buildLockOverlay(): FrameLayout {
        val overlay = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#0D1216"))
            isClickable = true
            isFocusable = true
            visibility = View.GONE
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
        }
        val title = TextView(this).apply {
            text = "Solace Locked"
            setTextColor(Color.parseColor("#E3E7E8"))
            textSize = 22f
            gravity = Gravity.CENTER
        }
        val sub = TextView(this).apply {
            text = "Verify your identity to view your health log"
            setTextColor(Color.parseColor("#9DA8AF"))
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 40)
        }
        val btn = Button(this).apply {
            text = "Unlock Solace"
            setBackgroundColor(Color.parseColor("#4D9E9D"))
            setTextColor(Color.parseColor("#0D1216"))
            setPadding(48, 24, 48, 24)
            setOnClickListener { promptBiometricUnlock() }
        }
        box.addView(title)
        box.addView(sub)
        box.addView(btn)
        overlay.addView(box, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        ))
        return overlay
    }

    private fun promptBiometricUnlock() {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                isUnlocked = true
                lockOverlay.visibility = View.GONE
            }
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Solace")
            .setSubtitle("Use fingerprint, face, or device PIN")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        try {
            prompt.authenticate(info)
        } catch (_: Exception) {
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val act = intent.getStringExtra(ReminderScheduler.EXTRA_SOLACE_ACTION)
        if (!act.isNullOrBlank()) {
            if (pageReady) dispatchNotificationActionToWeb(act)
            else pendingNotificationAction = act
        }
    }

    private fun dispatchNotificationActionToWeb(action: String) {
        val safe = JSONObject.quote(action)
        evalJs("window.onSolaceNotificationOpen && window.onSolaceNotificationOpen($safe);")
    }

    private fun evalJs(script: String) {
        runOnUiThread {
            if (::webView.isInitialized) {
                webView.evaluateJavascript(script, null)
            }
        }
    }

    inner class SolaceJsBridge {

        @JavascriptInterface
        fun saveVaultMirror(jsonStr: String) {
            try {
                vaultMirrorFile.writeText(jsonStr, Charsets.UTF_8)
            } catch (_: Exception) {
            }
        }

        @JavascriptInterface
        fun loadVaultMirror(): String {
            return try {
                if (vaultMirrorFile.exists()) vaultMirrorFile.readText(Charsets.UTF_8) else ""
            } catch (_: Exception) {
                ""
            }
        }

        // --- Notifications & Reminders ---
        @JavascriptInterface
        fun hasNotificationPermission(): Boolean {
            return ReminderScheduler.hasNotificationPermission(this@MainActivity)
        }

        @JavascriptInterface
        fun requestNotificationPermission() {
            runOnUiThread {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    val enabled = ReminderScheduler.hasNotificationPermission(this@MainActivity)
                    evalJs("window.onSolacePermissionResult && window.onSolacePermissionResult($enabled);")
                }
            }
        }

        @JavascriptInterface
        fun updateReminders(configJson: String) {
            try {
                ReminderScheduler.saveAndApplyConfig(this@MainActivity, configJson)
            } catch (_: Exception) {
            }
        }

        @JavascriptInterface
        fun sendTestNotification(patientName: String) {
            ReminderScheduler.postImmediateTestNotification(this@MainActivity, patientName)
        }

        @JavascriptInterface
        fun scheduleMedFollowup(medName: String, delayMinutes: Int) {
            ReminderScheduler.scheduleMedFollowup(this@MainActivity, medName, delayMinutes)
        }

        // --- Google Health Connect Smartwatch Sleep Integration ---
        @JavascriptInterface
        fun getHealthConnectStatus(): String {
            return HealthConnectHelper.getAvailabilityStatus(this@MainActivity)
        }

        @JavascriptInterface
        fun checkHealthConnectPermission() {
            lifecycleScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    HealthConnectHelper.hasSleepPermission(this@MainActivity)
                }
                evalJs("window.onHealthConnectPermissionStatus && window.onHealthConnectPermissionStatus($ok);")
            }
        }

        @JavascriptInterface
        fun requestHealthConnectPermissions() {
            runOnUiThread {
                try {
                    val status = HealthConnectHelper.getAvailabilityStatus(this@MainActivity)
                    if (status == "available") {
                        healthConnectPermLauncher.launch(HealthConnectHelper.SLEEP_PERMISSIONS)
                    } else {
                        HealthConnectHelper.openHealthConnectSettings(this@MainActivity)
                    }
                } catch (_: Exception) {
                    HealthConnectHelper.openHealthConnectSettings(this@MainActivity)
                }
            }
        }

        @JavascriptInterface
        fun syncSleepForDate(dateKey: String) {
            lifecycleScope.launch {
                val resJson = withContext(Dispatchers.IO) {
                    try {
                        HealthConnectHelper.readSleepForDateJson(this@MainActivity, dateKey).toString()
                    } catch (e: Exception) {
                        JSONObject().put("found", false).put("dateKey", dateKey).put("error", e.message ?: "error").toString()
                    }
                }
                val quoted = JSONObject.quote(resJson)
                evalJs("window.onHealthConnectSleepResult && window.onHealthConnectSleepResult($quoted);")
            }
        }

        @JavascriptInterface
        fun syncRecentSleep(days: Int) {
            lifecycleScope.launch {
                val resJson = withContext(Dispatchers.IO) {
                    try {
                        HealthConnectHelper.readRecentDaysBatchJson(this@MainActivity, days).toString()
                    } catch (e: Exception) {
                        JSONObject().put("error", e.message ?: "error").toString()
                    }
                }
                val quoted = JSONObject.quote(resJson)
                evalJs("window.onHealthConnectBatchResult && window.onHealthConnectBatchResult($quoted);")
            }
        }

        @JavascriptInterface
        fun openHealthConnectSettings() {
            HealthConnectHelper.openHealthConnectSettings(this@MainActivity)
        }

        // --- Native Android Print / Save PDF ---
        @JavascriptInterface
        fun printClinicalReport(jobTitle: String) {
            runOnUiThread {
                val printMgr = getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return@runOnUiThread
                val safeTitle = jobTitle.ifBlank { "Solace_Clinical_Summary" }
                val adapter = webView.createPrintDocumentAdapter(safeTitle)
                val attrs = PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                    .build()
                printMgr.print(safeTitle, adapter, attrs)
            }
        }

        // --- Native File Share Sheet & Clipboard ---
        @JavascriptInterface
        fun shareFile(content: String, filename: String, mimeType: String): Boolean {
            return try {
                val exportDir = File(cacheDir, "exports").apply { mkdirs() }
                val safeName = filename.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val outFile = File(exportDir, safeName)
                outFile.writeText(content, Charsets.UTF_8)

                val uri = FileProvider.getUriForFile(
                    this@MainActivity,
                    "${applicationContext.packageName}.fileprovider",
                    outFile
                )
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = mimeType.substringBefore(";").ifBlank { "text/plain" }
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, safeName)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runOnUiThread {
                    startActivity(Intent.createChooser(sendIntent, "Export / Share $safeName"))
                }
                true
            } catch (_: Exception) {
                false
            }
        }

        @JavascriptInterface
        fun copyToClipboard(text: String): Boolean {
            return try {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Solace Backup", text))
                true
            } catch (_: Exception) {
                false
            }
        }

        @JavascriptInterface
        fun readFromClipboard(): String {
            return try {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val item = cm.primaryClip?.getItemAt(0)
                item?.coerceToText(this@MainActivity)?.toString() ?: ""
            } catch (_: Exception) {
                ""
            }
        }

        // --- App Lock (Biometric / Device Credential) ---
        @JavascriptInterface
        fun isBiometricAvailable(): Boolean {
            return canUseBiometrics()
        }

        @JavascriptInterface
        fun isAppLockEnabled(): Boolean {
            return this@MainActivity.isAppLockEnabled()
        }

        @JavascriptInterface
        fun setAppLockEnabled(enabled: Boolean): Boolean {
            securityPrefs.edit().putBoolean("biometric_lock_enabled", enabled).apply()
            if (enabled) isUnlocked = true
            syncFlagSecure(enabled)
            return true
        }

        @JavascriptInterface
        fun setTextZoom(percent: Int) {
            runOnUiThread {
                if (::webView.isInitialized) {
                    webView.settings.textZoom = percent.coerceIn(90, 140)
                }
            }
        }

        // --- Auto-Backup (Rolling Documents + Optional SAF Folder) ---
        @JavascriptInterface
        fun chooseBackupFolder() {
            runOnUiThread {
                try {
                    backupFolderLauncher.launch(null)
                } catch (_: Exception) {
                    evalJs("window.onSolaceBackupFolderResult && window.onSolaceBackupFolderResult(false);")
                }
            }
        }

        @JavascriptInterface
        fun getBackupFolderLabel(): String {
            val uriStr = securityPrefs.getString("auto_backup_tree_uri", null) ?: return ""
            return try {
                val uri = Uri.parse(uriStr)
                uri.lastPathSegment?.substringAfterLast(':') ?: "Selected Folder"
            } catch (_: Exception) {
                "Selected Folder"
            }
        }

        @JavascriptInterface
        fun saveAutoBackup(jsonStr: String): Boolean {
            return try {
                // 1. App-scoped rolling daily backups in Documents/backups (survives app updates, zero extra permissions)
                val baseDoc = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: filesDir
                val backupDir = File(baseDoc, "backups").apply { mkdirs() }
                File(backupDir, "solace_auto_backup_latest.json").writeText(jsonStr, Charsets.UTF_8)
                val todayStamp = SimpleDateFormat("yyyy-MM-dd", Locale.UK).format(Date())
                File(backupDir, "solace_backup_$todayStamp.json").writeText(jsonStr, Charsets.UTF_8)
                val dailyFiles = backupDir.listFiles { f -> f.name.startsWith("solace_backup_") && f.name.endsWith(".json") }
                    ?.sortedByDescending { it.name } ?: emptyList()
                if (dailyFiles.size > 7) {
                    dailyFiles.drop(7).forEach { it.delete() }
                }

                // 2. Optional user-selected SAF folder (e.g., Downloads / Drive / Nextcloud)
                val treeStr = securityPrefs.getString("auto_backup_tree_uri", null)
                if (!treeStr.isNullOrBlank()) {
                    val treeUri = Uri.parse(treeStr)
                    val docId = DocumentsContract.getTreeDocumentId(treeUri)
                    val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
                    var existingUri: Uri? = null
                    contentResolver.query(
                        childrenUri,
                        arrayOf(
                            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                            DocumentsContract.Document.COLUMN_DISPLAY_NAME
                        ),
                        null, null, null
                    )?.use { cursor ->
                        while (cursor.moveToNext()) {
                            if (cursor.getString(1) == "solace_auto_backup.json") {
                                existingUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(0))
                                break
                            }
                        }
                    }
                    val targetUri = existingUri ?: DocumentsContract.createDocument(
                        contentResolver,
                        parentUri,
                        "application/json",
                        "solace_auto_backup.json"
                    )
                    if (targetUri != null) {
                        contentResolver.openOutputStream(targetUri, "wt")?.use { out ->
                            out.write(jsonStr.toByteArray(Charsets.UTF_8))
                        }
                    }
                }
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
