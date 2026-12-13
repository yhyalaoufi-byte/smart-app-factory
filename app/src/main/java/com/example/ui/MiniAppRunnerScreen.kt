package com.example.ui

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.GeneratedApp
import com.example.ui.components.AppExportHelper
import com.example.ui.components.GradientActionButton
import com.example.ui.i18n.AppCopy
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandOrangeSoft
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandPurpleDark
import com.example.ui.theme.BrandPurpleSoft
import com.example.viewmodel.RefineUiState

private fun buildLocalSandboxedHtml(appId: String, rawHtml: String): String {
    val guardScript = AppExportHelper.buildPrivacyGuardScript(appId)
    val headIndex = rawHtml.indexOf("<head>", ignoreCase = true)
    return if (headIndex >= 0) {
        val insertPos = headIndex + "<head>".length
        rawHtml.substring(0, insertPos) + "\n" + guardScript + "\n" + rawHtml.substring(insertPos)
    } else {
        guardScript + "\n" + rawHtml
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiniAppRunnerScreen(
    language: AppLanguage,
    copy: AppCopy,
    app: GeneratedApp,
    refineState: RefineUiState,
    onBack: () -> Unit,
    onRefineApp: (String) -> Unit,
    onResetRefineState: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showRefineSheet by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var refineInput by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var clearSessionTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(refineState) {
        if (refineState is RefineUiState.Success) {
            refineInput = ""
            showRefineSheet = false
            reloadKey++
            onResetRefineState()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BrandPurpleDark,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("runner_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = copy.backLabel
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = app.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${app.category} • ${copy.privacyLocalBadge}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandPurpleSoft
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showExportDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("runner_export_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = copy.exportHubTitle,
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = { showRefineSheet = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_refine_sheet_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoFixHigh,
                            contentDescription = copy.refineApp,
                            tint = BrandOrange
                        )
                    }
                    IconButton(
                        onClick = {
                            clearSessionTrigger++
                            reloadKey++
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RestartAlt,
                            contentDescription = "Reset"
                        )
                    }
                },
                modifier = Modifier.statusBarsPadding()
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = BrandPurple
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(copy.liveTabLabel)
                        }
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Code,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(copy.codeAndFeatures)
                        }
                    }
                )
            }

            if (selectedTab == 0) {
                SandboxedMiniAppWebView(
                    appId = app.id,
                    htmlCode = app.htmlCode,
                    reloadTrigger = reloadKey,
                    clearTrigger = clearSessionTrigger,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AppDetailsAndCodePane(
                    language = language,
                    copy = copy,
                    app = app,
                    copiedNotice = copiedNotice,
                    onCopyCode = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("App HTML", app.htmlCode))
                        copiedNotice = true
                    },
                    onOpenRefine = { showRefineSheet = true },
                    onOpenExportHub = { showExportDialog = true }
                )
            }
        }
    }

    if (showExportDialog) {
        AppExportHubDialog(
            copy = copy,
            language = language,
            app = app,
            onOpenLiveApp = {
                selectedTab = 0
                showExportDialog = false
            },
            onDismiss = { showExportDialog = false }
        )
    }

    if (showRefineSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                if (refineState !is RefineUiState.Refining) {
                    showRefineSheet = false
                }
            },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AutoFixHigh,
                        contentDescription = null,
                        tint = BrandOrange
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = copy.refineApp,
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                Text(
                    text = when (language) {
                        AppLanguage.AR -> "اكتب أي تعديل أو ميزة جديدة لإضافتها إلى \"${app.title}\"."
                        AppLanguage.FR -> "Décrivez une amélioration ou nouvelle option pour \"${app.title}\"."
                        AppLanguage.ES -> "Describe cualquier mejora o nueva función para agregar a \"${app.title}\"."
                        AppLanguage.DE -> "Beschreibe eine Verbesserung oder neue Funktion für \"${app.title}\"."
                        AppLanguage.TR -> "\"${app.title}\" için eklemek istediğiniz iyileştirme veya yeni özelliği yazın."
                        AppLanguage.HI -> "\"${app.title}\" में जोड़ने के लिए कोई सुधार या नई सुविधा लिखें।"
                        AppLanguage.EN -> "Describe any improvement or new feature to add to \"${app.title}\"."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = refineInput,
                    onValueChange = { refineInput = it.take(1000) },
                    enabled = refineState !is RefineUiState.Refining,
                    placeholder = {
                        Text(
                            when (language) {
                                AppLanguage.AR -> "مثال: أضف وضعاً ليلياً وزر لتصدير التقرير..."
                                AppLanguage.FR -> "Ex: Ajoutez un mode sombre et un bouton de réinitialisation..."
                                AppLanguage.ES -> "Ej: Agrega modo oscuro y botón de reinicio..."
                                AppLanguage.DE -> "Bsp.: Dark Mode und Zurücksetzen-Button hinzufügen..."
                                AppLanguage.TR -> "Örn: Karanlık mod ve sıfırlama düğmesi ekle..."
                                AppLanguage.HI -> "उदा.: डार्क मोड और रीसेट बटन जोड़ें..."
                                AppLanguage.EN -> "e.g., Add dark mode toggle and reset button..."
                            }
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("refine_prompt_input")
                )

                if (refineState is RefineUiState.Refining) {
                    val pct = refineState.progressPercent.coerceIn(5, 100)
                    Surface(
                        color = BrandPurpleSoft,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${copy.creatingAppProgressPrefix} $pct%",
                                style = MaterialTheme.typography.labelLarge,
                                color = BrandPurpleDark
                            )
                            LinearProgressIndicator(
                                progress = { pct / 100f },
                                color = BrandOrange,
                                trackColor = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                            )
                        }
                    }
                } else if (refineState is RefineUiState.Error) {
                    Surface(
                        color = BrandOrangeSoft,
                        border = BorderStroke(1.dp, BrandOrange.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = refineState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandPurpleDark,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                val isRefining = refineState is RefineUiState.Refining
                GradientActionButton(
                    text = if (isRefining) {
                        "${copy.creatingAppProgressPrefix} ${refineState.progressPercent}%"
                    } else {
                        copy.refineApp
                    },
                    icon = Icons.Filled.AutoFixHigh,
                    enabled = refineInput.isNotBlank() && !isRefining,
                    isLoading = isRefining,
                    onClick = { onRefineApp(refineInput) },
                    testTagName = "submit_refine_button"
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SandboxedMiniAppWebView(
    appId: String,
    htmlCode: String,
    reloadTrigger: Int,
    clearTrigger: Int,
    modifier: Modifier = Modifier
) {
    val preparedHtml = remember(appId, htmlCode, reloadTrigger) {
        buildLocalSandboxedHtml(appId, htmlCode)
    }
    val safeOrigin = remember(appId) {
        AppExportHelper.sanitizeSlug(appId, "app")
    }
    val isEmulator = remember {
        Build.FINGERPRINT.contains("generic", ignoreCase = true) ||
            Build.FINGERPRINT.contains("emulator", ignoreCase = true) ||
            Build.MODEL.contains("Emulator", ignoreCase = true) ||
            Build.MODEL.contains("Android SDK built for", ignoreCase = true) ||
            Build.HARDWARE.contains("ranchu", ignoreCase = true) ||
            Build.HARDWARE.contains("goldfish", ignoreCase = true)
    }
    var renderRecoveryCount by remember(appId) { mutableIntStateOf(0) }
    var useSoftwareLayer by remember(appId) { mutableStateOf(isEmulator) }

    key(appId, renderRecoveryCount) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    setLayerType(
                        if (useSoftwareLayer) View.LAYER_TYPE_SOFTWARE else View.LAYER_TYPE_HARDWARE,
                        null
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        try {
                            setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_BOUND, false)
                            settings.safeBrowsingEnabled = false
                        } catch (_: Throwable) {
                        }
                    }
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.blockNetworkLoads = true
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                    settings.builtInZoomControls = false
                    settings.displayZoomControls = false
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean = true

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?
                        ): Boolean {
                            try {
                                (view?.parent as? ViewGroup)?.removeView(view)
                                view?.destroy()
                            } catch (_: Throwable) {
                            }
                            if (renderRecoveryCount < 3) {
                                useSoftwareLayer = true
                                renderRecoveryCount++
                            }
                            return true
                        }
                    }
                }
            },
            update = { webView ->
                try {
                    val currentTag = webView.tag as? Triple<*, *, *>
                    val targetTag = Triple(htmlCode, reloadTrigger, clearTrigger)
                    if (currentTag != targetTag) {
                        val previousClear = (currentTag?.third as? Int) ?: clearTrigger
                        if (clearTrigger != previousClear) {
                            webView.evaluateJavascript("try{localStorage.clear();}catch(e){}", null)
                        }
                        webView.tag = targetTag
                        webView.loadDataWithBaseURL(
                            "https://$safeOrigin.appfactory.local/",
                            preparedHtml,
                            "text/html",
                            "UTF-8",
                            null
                        )
                    }
                } catch (_: Throwable) {
                }
            },
            onRelease = { webView ->
                try {
                    webView.stopLoading()
                    webView.loadUrl("about:blank")
                    webView.clearHistory()
                    webView.removeAllViews()
                    webView.destroy()
                } catch (_: Throwable) {
                }
            },
            modifier = modifier.testTag("mini_app_webview")
        )
    }
}

@Composable
private fun AppDetailsAndCodePane(
    language: AppLanguage,
    copy: AppCopy,
    app: GeneratedApp,
    copiedNotice: Boolean,
    onCopyCode: () -> Unit,
    onOpenRefine: () -> Unit,
    onOpenExportHub: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = copy.promptCardTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = BrandPurple
                )
                Text(
                    text = app.prompt,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (app.features.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    app.features.forEach { feature ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = BrandOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = feature,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        GradientActionButton(
            text = copy.refineApp,
            icon = Icons.Filled.AutoFixHigh,
            onClick = onOpenRefine,
            testTagName = "details_refine_button"
        )

        OutlinedButton(
            onClick = onOpenExportHub,
            border = BorderStroke(1.5.dp, BrandOrange),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("details_export_hub_button")
        ) {
            Icon(
                imageVector = Icons.Filled.QrCode2,
                contentDescription = null,
                tint = BrandOrange,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = copy.exportHubTitle,
                style = MaterialTheme.typography.titleSmall,
                color = BrandPurpleDark
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = BrandPurpleDark),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (language) {
                            AppLanguage.AR -> "الكود الكامل (HTML5 / JS)"
                            AppLanguage.FR -> "Code Source (HTML5 / JS)"
                            AppLanguage.ES -> "Código Fuente (HTML5 / JS)"
                            AppLanguage.DE -> "Quellcode (HTML5 / JS)"
                            AppLanguage.TR -> "Kaynak Kodu (HTML5 / JS)"
                            AppLanguage.HI -> "सोर्स कोड (HTML5 / JS)"
                            AppLanguage.EN -> "Source Code (HTML5 / JS)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = BrandPurpleSoft
                    )
                    TextButton(
                        onClick = onCopyCode,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = copy.copyCodeLabel,
                            tint = BrandOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (copiedNotice) copy.copiedLabel else copy.copyCodeLabel,
                            color = BrandOrange
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .background(Color(0xFF140C26), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = app.htmlCode,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = Color(0xFFE9D5FF)
                        )
                    }
                }
            }
        }
    }
}
