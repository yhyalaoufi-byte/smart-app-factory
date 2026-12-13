package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.PrivacyVault
import com.example.data.PublishingAnalytics
import com.example.firebase.configureAppCheck
import com.example.ui.MainAppContent
import com.example.ui.i18n.AppCopy
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppPreferences
import com.example.ui.i18n.AppThemeMode
import com.example.ui.i18n.GlobalCurrency
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.AppFactoryTheme
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandPurpleDark
import com.example.ui.theme.BrandPurpleSoft
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import java.util.UUID

class MainActivity : ComponentActivity() {
    private var deepLinkAppIdState by mutableStateOf<String?>(null)
    private var deepLinkOpenAdminState by mutableStateOf(false)
    private var privateSpaceUuidState by mutableStateOf("space-${UUID.randomUUID()}")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Crash-safe App Check initialization (never crash if Firebase is offline/unconfigured)
        try {
            configureAppCheck(this, intent)
        } catch (_: Throwable) {
        }

        // Crash-safe private space UUID on first open
        privateSpaceUuidState = try {
            PrivacyVault.getOrCreatePrivateSpaceUuid(this)
        } catch (_: Throwable) {
            "space-${UUID.randomUUID()}"
        }

        // Crash-safe analytics visit counter
        try {
            PublishingAnalytics.recordVisit(this)
        } catch (_: Throwable) {
        }

        deepLinkAppIdState = try {
            extractDeepLinkAppId(intent)
        } catch (_: Throwable) {
            null
        }
        deepLinkOpenAdminState = try {
            extractDeepLinkAdminFlag(intent)
        } catch (_: Throwable) {
            false
        }

        try {
            enableEdgeToEdge()
        } catch (_: Throwable) {
        }

        setContent {
            val context = LocalContext.current
            var language by remember {
                mutableStateOf(
                    try {
                        AppPreferences.getLanguage(context)
                    } catch (_: Throwable) {
                        AppLanguage.EN
                    }
                )
            }
            var currencySetting by remember {
                mutableStateOf(
                    try {
                        AppPreferences.getCurrencySetting(context)
                    } catch (_: Throwable) {
                        GlobalCurrency.AUTO_CODE
                    }
                )
            }
            val activeCurrency = remember(currencySetting) {
                try {
                    if (currencySetting == GlobalCurrency.AUTO_CODE) {
                        GlobalCurrency.detectSystemCurrency()
                    } else {
                        GlobalCurrency.fromCode(currencySetting) ?: GlobalCurrency.detectSystemCurrency()
                    }
                } catch (_: Throwable) {
                    GlobalCurrency.USD
                }
            }
            var themeMode by remember {
                mutableStateOf(
                    try {
                        AppPreferences.getThemeMode(context)
                    } catch (_: Throwable) {
                        AppThemeMode.ORIGINAL
                    }
                )
            }
            val copy = remember(language) { stringsFor(language) }
            val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            AppFactoryTheme(
                themeMode = themeMode,
                isArabic = language == AppLanguage.AR
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    AppNavigation(
                        privateSpaceUuid = privateSpaceUuidState,
                        language = language,
                        currencySetting = currencySetting,
                        activeCurrency = activeCurrency,
                        themeMode = themeMode,
                        copy = copy,
                        initialDeepLinkAppId = deepLinkAppIdState,
                        initialOpenAdminDashboard = deepLinkOpenAdminState,
                        onDeepLinkConsumed = { deepLinkAppIdState = null },
                        onAdminDeepLinkConsumed = { deepLinkOpenAdminState = false },
                        onLanguageChange = { newLang ->
                            try {
                                AppPreferences.setLanguage(context, newLang)
                            } catch (_: Throwable) {
                            }
                            language = newLang
                        },
                        onCurrencySettingChange = { newCurrencyCode ->
                            try {
                                AppPreferences.setCurrencySetting(context, newCurrencyCode)
                            } catch (_: Throwable) {
                            }
                            currencySetting = newCurrencyCode
                        },
                        onThemeModeChange = { newMode ->
                            try {
                                AppPreferences.setThemeMode(context, newMode)
                            } catch (_: Throwable) {
                            }
                            themeMode = newMode
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        try {
            extractDeepLinkAppId(intent)?.let { id ->
                deepLinkAppIdState = id
            }
            if (extractDeepLinkAdminFlag(intent)) {
                deepLinkOpenAdminState = true
            }
        } catch (_: Throwable) {
        }
    }

    private fun extractDeepLinkAdminFlag(intent: Intent?): Boolean {
        val data = intent?.data ?: return false
        return data.getQueryParameter("admin")?.equals("true", ignoreCase = true) == true
    }

    private fun extractDeepLinkAppId(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (data.scheme == "appfactory" && data.host == "open") {
            return data.getQueryParameter("id")?.takeIf { it.isNotBlank() }
        }
        if (data.scheme == "https" && data.host?.endsWith(".appfactory.world") == true) {
            return data.getQueryParameter("id")?.takeIf { it.isNotBlank() }
                ?: data.host?.removeSuffix(".appfactory.world")?.takeIf { it.isNotBlank() }
        }
        return null
    }
}

@Composable
fun AppNavigation(
    privateSpaceUuid: String,
    language: AppLanguage,
    currencySetting: String,
    activeCurrency: GlobalCurrency,
    themeMode: AppThemeMode,
    copy: AppCopy,
    initialDeepLinkAppId: String?,
    initialOpenAdminDashboard: Boolean,
    onDeepLinkConsumed: () -> Unit,
    onAdminDeepLinkConsumed: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onCurrencySettingChange: (String) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit
) {
    var isInitializing by remember { mutableStateOf(true) }
    var firebaseUid by remember { mutableStateOf<String?>(null) }

    val authInstance = remember {
        try {
            Firebase.auth
        } catch (_: Throwable) {
            null
        }
    }

    DisposableEffect(authInstance) {
        if (authInstance == null) {
            onDispose {}
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                firebaseUid = try {
                    auth.currentUser?.uid
                } catch (_: Throwable) {
                    null
                }
            }
            try {
                firebaseUid = authInstance.currentUser?.uid
                authInstance.addAuthStateListener(listener)
            } catch (_: Throwable) {
                firebaseUid = null
            }
            onDispose {
                try {
                    authInstance.removeAuthStateListener(listener)
                } catch (_: Throwable) {
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        try {
            firebaseUid = authInstance?.currentUser?.uid
        } catch (_: Throwable) {
            firebaseUid = null
        }
        delay(160L)
        isInitializing = false
    }

    if (isInitializing) {
        LoadingSplashScreen(copy = copy)
        return
    }

    // Never block with a grey crash or mandatory login gate:
    // Use Firebase UID if signed in, or immediate private device space UUID offline/locally.
    val activeUserId = firebaseUid ?: "local_$privateSpaceUuid"

    key(activeUserId) {
        MainAppContent(
            currentUserId = activeUserId,
            spaceUuid = privateSpaceUuid,
            language = language,
            currencySetting = currencySetting,
            activeCurrency = activeCurrency,
            themeMode = themeMode,
            copy = copy,
            initialDeepLinkAppId = initialDeepLinkAppId,
            initialOpenAdminDashboard = initialOpenAdminDashboard,
            onDeepLinkConsumed = onDeepLinkConsumed,
            onAdminDeepLinkConsumed = onAdminDeepLinkConsumed,
            onLanguageChange = onLanguageChange,
            onCurrencySettingChange = onCurrencySettingChange,
            onThemeModeChange = onThemeModeChange
        )
    }
}

@Composable
private fun LoadingSplashScreen(copy: AppCopy) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        BrandPurpleDark,
                        BrandPurple,
                        Color(0xFF280E5C)
                    )
                )
            )
            .safeDrawingPadding()
            .testTag("loading_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Surface(
                color = BrandOrange,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = copy.brandTitle,
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = copy.brandTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            CircularProgressIndicator(
                color = BrandOrange,
                trackColor = Color.White.copy(alpha = 0.2f),
                strokeWidth = 3.dp,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = copy.loadingLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = BrandPurpleSoft,
                textAlign = TextAlign.Center
            )
        }
    }
}
