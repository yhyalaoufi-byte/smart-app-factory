package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppFactoryRepository
import com.example.data.AppGeneratorAiService
import com.example.data.GeneratedApp
import com.example.data.PublishingAnalytics
import com.example.firebase.signOut
import com.example.ui.components.PublishingAssetHelper
import com.example.ui.i18n.AppCopy
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppThemeMode
import com.example.ui.i18n.GlobalCurrency
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandOrangeSoft
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandPurpleDark
import com.example.ui.theme.BrandPurpleSoft
import com.example.viewmodel.AppFactoryViewModel
import com.example.viewmodel.AppsUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppContent(
    currentUserId: String,
    spaceUuid: String = currentUserId.removePrefix("local_"),
    language: AppLanguage,
    currencySetting: String,
    activeCurrency: GlobalCurrency,
    themeMode: AppThemeMode,
    copy: AppCopy,
    initialDeepLinkAppId: String?,
    initialOpenAdminDashboard: Boolean = false,
    onDeepLinkConsumed: () -> Unit,
    onAdminDeepLinkConsumed: () -> Unit = {},
    onLanguageChange: (AppLanguage) -> Unit,
    onCurrencySettingChange: (String) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit
) {
    val factoryViewModel: AppFactoryViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                AppFactoryViewModel(
                    repository = AppFactoryRepository.createSafe(app),
                    aiService = AppGeneratorAiService(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val appsState by factoryViewModel.appsState.collectAsStateWithLifecycle()
    val promptInput by factoryViewModel.promptInput.collectAsStateWithLifecycle()
    val selectedStyle by factoryViewModel.selectedStyle.collectAsStateWithLifecycle()
    val includePayments by factoryViewModel.includePayments.collectAsStateWithLifecycle()
    val includeChatbot by factoryViewModel.includeChatbot.collectAsStateWithLifecycle()
    val generationState by factoryViewModel.generationState.collectAsStateWithLifecycle()
    val refineState by factoryViewModel.refineState.collectAsStateWithLifecycle()
    val moneyMakerState by factoryViewModel.moneyMakerState.collectAsStateWithLifecycle()
    val growthToolState by factoryViewModel.growthToolState.collectAsStateWithLifecycle()
    val publishingToolState by factoryViewModel.publishingToolState.collectAsStateWithLifecycle()
    val analyticsStats by PublishingAnalytics.stats.collectAsStateWithLifecycle()
    val activeAppId by factoryViewModel.activeAppId.collectAsStateWithLifecycle()
    val newlyCreatedAppId by factoryViewModel.newlyCreatedAppId.collectAsStateWithLifecycle()
    val searchQuery by factoryViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by factoryViewModel.selectedCategory.collectAsStateWithLifecycle()
    val actionError by factoryViewModel.actionErrorMessage.collectAsStateWithLifecycle()

    val isOwnerUnlocked by factoryViewModel.isOwnerUnlocked.collectAsStateWithLifecycle()
    val visitorId by factoryViewModel.visitorId.collectAsStateWithLifecycle()
    val ownerChatHistory by factoryViewModel.ownerChatHistory.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionError) {
        val msg = actionError
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            factoryViewModel.dismissActionError()
        }
    }

    LaunchedEffect(initialDeepLinkAppId, appsState) {
        val deepId = initialDeepLinkAppId ?: return@LaunchedEffect
        val loaded = (appsState as? AppsUiState.Success)?.apps ?: return@LaunchedEffect
        val match = loaded.firstOrNull { it.id == deepId }
        if (match != null) {
            factoryViewModel.openAppById(match.id)
        }
        onDeepLinkConsumed()
    }

    val context = LocalContext.current
    LaunchedEffect(currentUserId) {
        try {
            PublishingAnalytics.refresh(context)
            PublishingAnalytics.refreshAdminDashboardFromCloud(context)
        } catch (_: Throwable) {
        }
        while (true) {
            delay(60_000L)
            try {
                PublishingAnalytics.sendPresenceHeartbeat(context)
            } catch (_: Throwable) {
            }
        }
    }

    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showWixStudio by rememberSaveable { mutableStateOf(false) }
    var showOptionalSignIn by rememberSaveable { mutableStateOf(false) }
    var showOwnerAdminDialog by remember { mutableStateOf(false) }
    var showAdminAnalyticsDashboard by rememberSaveable { mutableStateOf(false) }
    var activeGrowthTool by remember { mutableStateOf<UsGrowthToolType?>(null) }
    var publishingHubTab by remember { mutableStateOf<Int?>(null) }
    var manualExportApp by remember { mutableStateOf<GeneratedApp?>(null) }

    LaunchedEffect(initialOpenAdminDashboard) {
        if (initialOpenAdminDashboard) {
            showAdminAnalyticsDashboard = true
            onAdminDeepLinkConsumed()
        }
    }

    if (showOptionalSignIn) {
        AuthScreen(
            language = language,
            copy = copy,
            onLanguageChange = onLanguageChange,
            onAuthSuccess = { showOptionalSignIn = false },
            onContinueOffline = { showOptionalSignIn = false }
        )
        return
    }

    if (showPrivacyPolicy) {
        PrivacyPolicyScreen(
            copy = copy,
            language = language,
            onBack = { showPrivacyPolicy = false }
        )
        return
    }

    if (showWixStudio) {
        WixStudioEditorScreen(
            language = language,
            currency = activeCurrency,
            copy = copy,
            onBack = { showWixStudio = false },
            onPublishBuiltApp = { title, tagline, accentHex, features, htmlCode ->
                factoryViewModel.saveWixStudioApp(
                    context = context,
                    title = title,
                    tagline = tagline,
                    accentHex = accentHex,
                    features = features,
                    htmlCode = htmlCode,
                    onDone = { showWixStudio = false }
                )
            }
        )
        return
    }

    if (showSettings) {
        SettingsScreen(
            currentUserId = currentUserId,
            language = language,
            currencySetting = currencySetting,
            activeCurrency = activeCurrency,
            themeMode = themeMode,
            copy = copy,
            isOwnerUnlocked = isOwnerUnlocked,
            onBack = { showSettings = false },
            onLanguageChange = onLanguageChange,
            onCurrencySettingChange = onCurrencySettingChange,
            onThemeModeChange = onThemeModeChange,
            onClearMyChat = { factoryViewModel.clearMyChat(context) },
            onDeleteMyData = { factoryViewModel.deleteAllMyData(context) },
            onOpenOwnerDialog = { showOwnerAdminDialog = true },
            onOpenPrivacyPolicy = { showPrivacyPolicy = true }
        )
        if (showOwnerAdminDialog) {
            OwnerAdminDialog(
                copy = copy,
                language = language,
                ownerId = currentUserId,
                visitorId = visitorId,
                isOwnerUnlocked = isOwnerUnlocked,
                ownerChatHistory = ownerChatHistory,
                onUnlockSuccess = { factoryViewModel.unlockOwner(context) },
                onLockToViewer = { factoryViewModel.lockToViewer() },
                onClearOwnerHistory = { factoryViewModel.clearOwnerHistory(context) },
                onUseOwnerPrompt = { savedPrompt ->
                    factoryViewModel.onPromptChanged(savedPrompt)
                    showSettings = false
                },
                onOpenAnalyticsDashboard = {
                    showSettings = false
                    showAdminAnalyticsDashboard = true
                },
                onDismiss = { showOwnerAdminDialog = false }
            )
        }
        return
    }

    val activeApp = remember(appsState, activeAppId) {
        val id = activeAppId ?: return@remember null
        (appsState as? AppsUiState.Success)?.apps?.firstOrNull { it.id == id }
    }

    if (activeApp != null) {
        MiniAppRunnerScreen(
            language = language,
            copy = copy,
            app = activeApp,
            refineState = refineState,
            onBack = { factoryViewModel.closeAppRunner() },
            onRefineApp = { request ->
                factoryViewModel.refineExistingApp(
                    app = activeApp,
                    modificationRequest = request,
                    language = language
                )
            },
            onResetRefineState = { factoryViewModel.resetRefineState() }
        )
        return
    }

    val newlyCreatedApp = remember(appsState, newlyCreatedAppId) {
        val id = newlyCreatedAppId ?: return@remember null
        (appsState as? AppsUiState.Success)?.apps?.firstOrNull { it.id == id }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        try {
            CredentialManager.create(context)
        } catch (_: Throwable) {
            null
        }
    }
    var showAccountMenu by remember { mutableStateOf(false) }

    val firebaseUser = remember(currentUserId) { safeFirebaseUser() }
    val userDisplayInitial = remember(currentUserId, firebaseUser) {
        val name = firebaseUser?.displayName?.trim()
        name?.firstOrNull()?.uppercase() ?: "U"
    }

    val appCount = (appsState as? AppsUiState.Success)?.apps?.size ?: 0
    val latestApp = (appsState as? AppsUiState.Success)?.apps?.firstOrNull()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 640.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        var logoTapCount by remember { mutableIntStateOf(0) }
                        var lastLogoTapMs by remember { mutableLongStateOf(0L) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val now = System.currentTimeMillis()
                                    logoTapCount = if (now - lastLogoTapMs <= 2500L) logoTapCount + 1 else 1
                                    lastLogoTapMs = now
                                    if (logoTapCount >= 5) {
                                        logoTapCount = 0
                                        showAdminAnalyticsDashboard = true
                                    }
                                }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                                .testTag("top_bar_logo")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(BrandPurple, BrandOrange)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = copy.brandTitle,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        // Hidden Admin button: ONLY visible after Owner unlocks with Owner password
                        if (isOwnerUnlocked) {
                            Surface(
                                color = BrandPurple,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { showOwnerAdminDialog = true }
                                    .testTag("admin_panel_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AdminPanelSettings,
                                        contentDescription = copy.adminPanelTitle,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = copy.adminPanelTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // 100% Free Badge
                        Surface(
                            color = BrandOrangeSoft,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.padding(end = 2.dp)
                        ) {
                            Text(
                                text = copy.freeBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandOrange,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }

                        // Account Avatar Menu
                        Box {
                            IconButton(
                                onClick = { showAccountMenu = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("account_menu_button")
                            ) {
                                Surface(
                                    color = BrandPurpleSoft,
                                    shape = CircleShape,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = userDisplayInitial,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = BrandPurpleDark
                                        )
                                    }
                                }
                            }
                            DropdownMenu(
                                expanded = showAccountMenu,
                                onDismissRequest = { showAccountMenu = false }
                            ) {
                                firebaseUser?.email?.let { email ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = email,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        },
                                        onClick = {},
                                        enabled = false
                                    )
                                    HorizontalDivider()
                                }
                                DropdownMenuItem(
                                    text = { Text(copy.settingsTitle) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Settings,
                                            contentDescription = null,
                                            tint = BrandPurple
                                        )
                                    },
                                    onClick = {
                                        showAccountMenu = false
                                        showSettings = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(copy.privacyPolicy) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.PrivacyTip,
                                            contentDescription = null,
                                            tint = BrandPurple
                                        )
                                    },
                                    onClick = {
                                        showAccountMenu = false
                                        showPrivacyPolicy = true
                                    }
                                )
                                if (firebaseUser == null) {
                                    DropdownMenuItem(
                                        text = { Text(copy.signInGoogle) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Login,
                                                contentDescription = null,
                                                tint = BrandOrange
                                            )
                                        },
                                        onClick = {
                                            showAccountMenu = false
                                            showOptionalSignIn = true
                                        }
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = { Text(copy.signOut) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                                contentDescription = null,
                                                tint = BrandOrange
                                            )
                                        },
                                        onClick = {
                                            showAccountMenu = false
                                            factoryViewModel.lockToViewer()
                                            signOut(credentialManager, scope)
                                        }
                                    )
                                }
                            }
                        }

                        // Visible, clean Settings Gear Icon on top-right
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("settings_gear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = copy.settingsTitle,
                                tint = BrandPurple
                            )
                        }
                    },
                    modifier = Modifier.statusBarsPadding()
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 0) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome,
                                    contentDescription = copy.navFactory
                                )
                            },
                            label = { Text(copy.navFactory) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BrandPurple,
                                selectedTextColor = BrandPurple,
                                indicatorColor = BrandPurpleSoft
                            ),
                            modifier = Modifier.testTag("nav_factory_tab")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (appCount > 0) {
                                            Badge(
                                                containerColor = BrandOrange,
                                                contentColor = Color.White
                                            ) {
                                                Text(appCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (selectedTab == 1) Icons.Filled.Apps else Icons.Outlined.Apps,
                                        contentDescription = copy.navMyApps
                                    )
                                }
                            },
                            label = { Text(copy.navMyApps) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BrandOrange,
                                selectedTextColor = BrandOrange,
                                indicatorColor = BrandOrangeSoft
                            ),
                            modifier = Modifier.testTag("nav_my_apps_tab")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NavigationRailItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 0) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome,
                                    contentDescription = copy.navFactory
                                )
                            },
                            label = { Text(copy.navFactory) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = BrandPurple,
                                selectedTextColor = BrandPurple,
                                indicatorColor = BrandPurpleSoft
                            )
                        )
                        NavigationRailItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (appCount > 0) {
                                            Badge(
                                                containerColor = BrandOrange,
                                                contentColor = Color.White
                                            ) {
                                                Text(appCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (selectedTab == 1) Icons.Filled.Apps else Icons.Outlined.Apps,
                                        contentDescription = copy.navMyApps
                                    )
                                }
                            },
                            label = { Text(copy.navMyApps) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = BrandOrange,
                                selectedTextColor = BrandOrange,
                                indicatorColor = BrandOrangeSoft
                            )
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (selectedTab == 0) {
                        FactoryHomeScreen(
                            language = language,
                            activeCurrency = activeCurrency,
                            copy = copy,
                            promptInput = promptInput,
                            selectedStyle = selectedStyle,
                            includePayments = includePayments,
                            includeChatbot = includeChatbot,
                            generationState = generationState,
                            moneyMakerState = moneyMakerState,
                            appsState = appsState,
                            analytics = analyticsStats,
                            onPromptChange = factoryViewModel::onPromptChanged,
                            onStyleSelect = factoryViewModel::onStyleSelected,
                            onTogglePayments = factoryViewModel::onTogglePayments,
                            onToggleChatbot = factoryViewModel::onToggleChatbot,
                            onBuildApp = { overridePrompt ->
                                factoryViewModel.buildAppFromPrompt(
                                    context = context,
                                    language = language,
                                    currency = activeCurrency,
                                    customPromptOverride = overridePrompt
                                )
                            },
                            onSuggestMoneyMaker = {
                                factoryViewModel.suggestMoneyMakerApp(language, activeCurrency)
                            },
                            onDismissMoneyMaker = factoryViewModel::dismissMoneyMaker,
                            onOpenWixStudio = { showWixStudio = true },
                            onOpenGrowthTool = { tool ->
                                factoryViewModel.resetGrowthToolState()
                                activeGrowthTool = tool
                            },
                            onOpenPublishingHub = { tabIndex ->
                                factoryViewModel.resetPublishingToolState()
                                publishingHubTab = tabIndex
                            },
                            onInstallAsApp = {
                                val installed = PublishingAssetHelper.installAppToHomeScreen(
                                    context = context,
                                    appTitle = copy.brandTitle,
                                    deepLinkAppId = latestApp?.id
                                )
                                PublishingAnalytics.recordExportOrInstall(context)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (installed) {
                                            "${copy.installAsAppBtn} ✓"
                                        } else {
                                            "${copy.brandTitle} — ${copy.installAsAppBtn}"
                                        }
                                    )
                                }
                            },
                            onOpenApp = factoryViewModel::openApp,
                            onExportApp = { app -> manualExportApp = app },
                            onViewAllApps = { selectedTab = 1 }
                        )
                    } else {
                        MyAppsScreen(
                            currentUserId = currentUserId,
                            language = language,
                            copy = copy,
                            appsState = appsState,
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            onSearchChange = factoryViewModel::onSearchQueryChanged,
                            onCategorySelect = factoryViewModel::onCategorySelected,
                            onOpenApp = factoryViewModel::openApp,
                            onExportApp = { app -> manualExportApp = app },
                            onToggleFavorite = factoryViewModel::toggleFavorite,
                            onDeleteApp = factoryViewModel::deleteApp,
                            onGoToFactory = { selectedTab = 0 }
                        )
                    }
                }
            }
        }
    }

    activeGrowthTool?.let { tool ->
        UsGrowthSuiteDialog(
            toolType = tool,
            copy = copy,
            language = language,
            initialAppName = latestApp?.title.orEmpty(),
            initialSummary = promptInput.ifBlank { latestApp?.tagline.orEmpty() },
            growthState = growthToolState,
            onRunSeo = { name, desc -> factoryViewModel.generateSeoForApp(name, desc, language) },
            onRunAds = { name, desc -> factoryViewModel.generateAdsForApp(name, desc, language) },
            onRunBlogs = { name, desc -> factoryViewModel.generateBlogsForApp(name, desc, language) },
            onDismiss = {
                activeGrowthTool = null
                factoryViewModel.resetGrowthToolState()
            }
        )
    }

    if (showOwnerAdminDialog) {
        OwnerAdminDialog(
            copy = copy,
            language = language,
            ownerId = currentUserId,
            visitorId = visitorId,
            isOwnerUnlocked = isOwnerUnlocked,
            ownerChatHistory = ownerChatHistory,
            onUnlockSuccess = { factoryViewModel.unlockOwner(context) },
            onLockToViewer = { factoryViewModel.lockToViewer() },
            onClearOwnerHistory = { factoryViewModel.clearOwnerHistory(context) },
            onUseOwnerPrompt = { savedPrompt -> factoryViewModel.onPromptChanged(savedPrompt) },
            onOpenAnalyticsDashboard = { showAdminAnalyticsDashboard = true },
            onDismiss = { showOwnerAdminDialog = false }
        )
    }

    val hubTargetApp = manualExportApp ?: newlyCreatedApp
    if (hubTargetApp != null) {
        AppExportHubDialog(
            copy = copy,
            language = language,
            app = hubTargetApp,
            onOpenLiveApp = { appToRun ->
                manualExportApp = null
                factoryViewModel.openApp(appToRun)
            },
            onDismiss = {
                manualExportApp = null
                factoryViewModel.dismissNewlyCreatedHub()
            }
        )
    }

    publishingHubTab?.let { initialTab ->
        PublishingHubDialog(
            initialTab = initialTab,
            copy = copy,
            language = language,
            spaceUuid = spaceUuid,
            latestApp = latestApp,
            appsCount = appCount,
            analytics = analyticsStats,
            publishingState = publishingToolState,
            onGenerateViralPost = { appTitle, appUrl ->
                factoryViewModel.generateViralSocialPost(appTitle, appUrl, language)
            },
            onGeneratePlayStore = { appTitle, appSummary ->
                factoryViewModel.generatePlayStoreListing(appTitle, appSummary, language)
            },
            onGenerateAppStore = { appTitle, appSummary ->
                factoryViewModel.generateAppStoreListing(appTitle, appSummary, language)
            },
            onGenerateSeoTitles = { appTitle, appSummary ->
                factoryViewModel.generateSeoTitles(appTitle, appSummary, language)
            },
            onOpenPrivacyPolicy = {
                publishingHubTab = null
                showPrivacyPolicy = true
            },
            onDismiss = {
                publishingHubTab = null
                factoryViewModel.resetPublishingToolState()
            }
        )
    }

    if (showAdminAnalyticsDashboard) {
        AdminAnalyticsDashboardDialog(
            copy = copy,
            analytics = analyticsStats,
            savedAppsCount = appCount,
            onDismiss = { showAdminAnalyticsDashboard = false }
        )
    }
}

private fun safeFirebaseUser(): FirebaseUser? = try {
    Firebase.auth.currentUser
} catch (_: Throwable) {
    null
}
