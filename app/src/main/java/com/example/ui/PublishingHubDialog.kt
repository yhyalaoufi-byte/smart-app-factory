package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.GeneratedApp
import com.example.data.PublishingAnalytics
import com.example.data.PublishingAnalyticsSnapshot
import com.example.ui.components.AppExportHelper
import com.example.ui.components.GradientActionButton
import com.example.ui.components.PublishingAssetHelper
import com.example.ui.components.SocialPlatform
import com.example.ui.i18n.AppCopy
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandOrangeSoft
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandPurpleDark
import com.example.ui.theme.BrandPurpleSoft
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessSoft
import com.example.viewmodel.PublishingToolUiState

@Composable
fun PublishingHubDialog(
    initialTab: Int = 0,
    copy: AppCopy,
    language: AppLanguage,
    spaceUuid: String,
    latestApp: GeneratedApp?,
    appsCount: Int,
    analytics: PublishingAnalyticsSnapshot,
    publishingState: PublishingToolUiState,
    onGenerateViralPost: (appTitle: String, appUrl: String) -> Unit,
    onGeneratePlayStore: (appTitle: String, appSummary: String) -> Unit,
    onGenerateAppStore: (appTitle: String, appSummary: String) -> Unit,
    onGenerateSeoTitles: (appTitle: String, appSummary: String) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var publishLatestApp by remember(latestApp?.id) { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showGeneratedGraphics by remember { mutableStateOf(false) }

    val targetTitle = if (publishLatestApp && latestApp != null) latestApp.title else copy.brandTitle
    val targetSummary = if (publishLatestApp && latestApp != null) {
        latestApp.tagline.ifBlank { latestApp.prompt.take(120) }
    } else {
        copy.heroSubtitle
    }
    val targetSlug = if (publishLatestApp && latestApp != null) {
        AppExportHelper.getSavedSlug(context, latestApp)
    } else {
        "smart-app-factory"
    }
    val shareUrl = if (publishLatestApp && latestApp != null) {
        AppExportHelper.buildWorldLink(targetSlug)
    } else {
        PublishingAssetHelper.buildFactoryShareLink(spaceUuid)
    }

    val qrBitmap = remember(shareUrl) {
        AppExportHelper.generateQrCodeBitmap(shareUrl, sizePx = 520)
    }
    val previewIcon512 = remember(targetTitle, showGeneratedGraphics) {
        if (showGeneratedGraphics) PublishingAssetHelper.generateAppIcon512(targetTitle).asImageBitmap() else null
    }
    val previewFeatureGraphic = remember(targetTitle, targetSummary, showGeneratedGraphics) {
        if (showGeneratedGraphics) {
            PublishingAssetHelper.generateFeatureGraphic1024x500(targetTitle, targetSummary).asImageBitmap()
        } else {
            null
        }
    }

    val tabs = listOf(
        "Link & PWA",
        "Share",
        "Google Play",
        "App Store",
        "SEO & Stats"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = BrandOrange,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.RocketLaunch,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = copy.publishSectionTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = targetTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandPurple
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Optional switch between whole Smart App Factory & latest generated app
                if (latestApp != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !publishLatestApp,
                            onClick = { publishLatestApp = false },
                            label = { Text(copy.brandTitle, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandPurple,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = publishLatestApp,
                            onClick = { publishLatestApp = true },
                            label = {
                                Text(
                                    latestApp.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandOrange,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                }

                // Section selector tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandOrange,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                when (activeTab) {
                    0 -> {
                        // 1. LIVE LINK + QR CODE + PWA INSTALL
                        Surface(
                            color = BrandPurpleSoft,
                            border = BorderStroke(1.dp, BrandPurple.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Public, contentDescription = null, tint = BrandPurple, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(copy.worldLinkLabel, style = MaterialTheme.typography.labelLarge, color = BrandPurpleDark)
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = shareUrl,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                        color = BrandPurple
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            PublishingAssetHelper.copyText(context, targetTitle, shareUrl)
                                            PublishingAnalytics.recordShare(context)
                                            statusMessage = copy.linkCopiedLabel
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("publish_copy_link_button")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(copy.copyLinkLabel, color = Color.White)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            PublishingAssetHelper.shareToSocial(
                                                context = context,
                                                platform = SocialPlatform.WHATSAPP,
                                                appTitle = targetTitle,
                                                url = shareUrl,
                                                caption = targetSummary
                                            )
                                        },
                                        border = BorderStroke(1.dp, BrandPurple),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, tint = BrandPurple, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(copy.shareWhatsApp, color = BrandPurple)
                                    }
                                }
                            }
                        }

                        // Real QR Code
                        qrBitmap?.let { bmp ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, BrandPurpleSoft),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("publish_qr_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.QrCode2, contentDescription = null, tint = BrandPurple, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(copy.qrCodeLabel, style = MaterialTheme.typography.labelLarge, color = BrandPurpleDark)
                                    }
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = copy.qrCodeLabel,
                                        modifier = Modifier.size(176.dp)
                                    )
                                }
                            }
                        }

                        // PWA Install & Manifest Export
                        GradientActionButton(
                            text = copy.installAsAppBtn,
                            icon = Icons.Filled.InstallMobile,
                            onClick = {
                                val pinned = PublishingAssetHelper.installAppToHomeScreen(
                                    context = context,
                                    appTitle = targetTitle,
                                    deepLinkAppId = if (publishLatestApp) latestApp?.id else null
                                )
                                statusMessage = if (pinned) {
                                    "Home Screen install requested! Works offline as an app."
                                } else {
                                    "Shortcut request sent to launcher (or export PWA bundle below)."
                                }
                            },
                            testTagName = "publish_install_pwa_button"
                        )

                        OutlinedButton(
                            onClick = {
                                PublishingAssetHelper.exportPwaBundleToDownloads(
                                    context = context,
                                    appTitle = targetTitle,
                                    slug = targetSlug,
                                    worldUrl = shareUrl
                                ).onSuccess { files ->
                                    statusMessage = "Saved ${files.size} PWA files (manifest, sw.js, icons) to Downloads/"
                                }.onFailure { err ->
                                    statusMessage = err.localizedMessage ?: "Export failed"
                                }
                            },
                            border = BorderStroke(1.dp, BrandPurple),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("publish_export_pwa_bundle_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, tint = BrandPurple, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(copy.exportPwaBundleBtn, color = BrandPurple)
                        }
                    }

                    1 -> {
                        // 2. SHARE TOOLS + AI VIRAL TIKTOK / IG POST
                        Text(copy.shareToolsLabel, style = MaterialTheme.typography.titleSmall, color = BrandPurpleDark)

                        val caption = if (publishingState is PublishingToolUiState.ViralPostReady) {
                            "${publishingState.result.tiktokHook}\n${publishingState.result.tiktokCaption}\n${publishingState.result.hashtags}"
                        } else {
                            "$targetTitle — $targetSummary"
                        }

                        val platformRows = SocialPlatform.entries.chunked(2)
                        platformRows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { platform ->
                                    OutlinedButton(
                                        onClick = {
                                            PublishingAssetHelper.shareToSocial(
                                                context = context,
                                                platform = platform,
                                                appTitle = targetTitle,
                                                url = shareUrl,
                                                caption = caption
                                            )
                                            statusMessage = "Shared via ${platform.displayName}"
                                        },
                                        border = BorderStroke(1.dp, BrandPurple.copy(alpha = 0.45f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("share_${platform.name.lowercase()}_btn")
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(platform.displayName, maxLines = 1)
                                    }
                                }
                            }
                        }

                        GradientActionButton(
                            text = copy.viralPostBtn,
                            icon = Icons.Filled.AutoAwesome,
                            enabled = publishingState !is PublishingToolUiState.Loading,
                            isLoading = publishingState is PublishingToolUiState.Loading,
                            onClick = { onGenerateViralPost(targetTitle, shareUrl) },
                            testTagName = "publish_viral_post_button"
                        )

                        if (publishingState is PublishingToolUiState.ViralPostReady) {
                            val r = publishingState.result
                            PublishResultCard(
                                title = "TikTok & Instagram Viral Post",
                                body = "Hook: ${r.tiktokHook}\n\nTikTok:\n${r.tiktokCaption}\n\nInstagram:\n${r.instagramCaption}\n\n${r.hashtags}",
                                copyLabel = copy.copyCodeLabel,
                                onCopy = {
                                    PublishingAssetHelper.copyText(
                                        context,
                                        "Viral Post",
                                        "${r.tiktokHook}\n\n${r.tiktokCaption}\n\n${r.instagramCaption}\n\n${r.hashtags}\n$shareUrl"
                                    )
                                    statusMessage = copy.copiedLabel
                                }
                            )
                        }
                    }

                    2 -> {
                        // 3. GOOGLE PLAY TOOLS
                        Text(copy.playStoreToolsLabel, style = MaterialTheme.typography.titleSmall, color = BrandPurpleDark)

                        GradientActionButton(
                            text = copy.generatePlayListingBtn,
                            icon = Icons.Filled.Shop,
                            enabled = publishingState !is PublishingToolUiState.Loading,
                            isLoading = publishingState is PublishingToolUiState.Loading,
                            onClick = { onGeneratePlayStore(targetTitle, targetSummary) },
                            testTagName = "publish_play_listing_button"
                        )

                        if (publishingState is PublishingToolUiState.PlayStoreReady) {
                            val r = publishingState.result
                            PublishResultCard(
                                title = r.title,
                                body = "Short: ${r.shortDescription}\n\n${r.fullDescription}\n\nKeywords: ${r.keywords}\n\nScreenshots:\n${r.screenshotsPlan}",
                                copyLabel = copy.copyCodeLabel,
                                onCopy = {
                                    PublishingAssetHelper.copyText(
                                        context,
                                        "Play Store Listing",
                                        "Title: ${r.title}\nShort: ${r.shortDescription}\n\n${r.fullDescription}\n\nKeywords: ${r.keywords}\n\nScreenshots:\n${r.screenshotsPlan}"
                                    )
                                    statusMessage = copy.copiedLabel
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    PublishingAssetHelper.exportPrivacyAndTerms(
                                        context = context,
                                        appTitle = targetTitle,
                                        slug = targetSlug,
                                        language = language
                                    ).onSuccess { files ->
                                        statusMessage = "Saved ${files.joinToString(", ")} to Downloads/"
                                    }.onFailure { err ->
                                        statusMessage = err.localizedMessage ?: "Export failed"
                                    }
                                },
                                border = BorderStroke(1.dp, BrandPurple),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("publish_legal_pages_button")
                            ) {
                                Icon(Icons.Filled.Policy, contentDescription = null, tint = BrandPurple, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(copy.generateLegalPagesBtn, style = MaterialTheme.typography.labelMedium, maxLines = 2)
                            }

                            OutlinedButton(
                                onClick = onOpenPrivacyPolicy,
                                border = BorderStroke(1.dp, BrandOrange),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("publish_view_privacy_button")
                            ) {
                                Text(copy.privacyPolicy, color = BrandOrange, style = MaterialTheme.typography.labelMedium, maxLines = 2)
                            }
                        }

                        Button(
                            onClick = {
                                showGeneratedGraphics = true
                                PublishingAssetHelper.exportPlayStoreGraphics(
                                    context = context,
                                    appTitle = targetTitle,
                                    subtitle = targetSummary,
                                    slug = targetSlug
                                ).onSuccess { files ->
                                    statusMessage = "Saved 512x512 Icon & 1024x500 Feature Graphic to Downloads/ (${files.joinToString(", ")})"
                                }.onFailure { err ->
                                    statusMessage = err.localizedMessage ?: "Export failed"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandPurple),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("publish_play_graphics_button")
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(copy.generateGraphicsBtn, color = Color.White)
                        }

                        AnimatedVisibility(visible = showGeneratedGraphics && previewIcon512 != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                previewIcon512?.let { iconBmp ->
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Image(
                                            bitmap = iconBmp,
                                            contentDescription = "512x512 App Icon",
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                        )
                                        Text(
                                            text = "512x512 App Icon PNG Ready",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BrandPurpleDark
                                        )
                                    }
                                }
                                previewFeatureGraphic?.let { bannerBmp ->
                                    Image(
                                        bitmap = bannerBmp,
                                        contentDescription = "1024x500 Feature Graphic",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/console")))
                                } catch (_: Throwable) {
                                    statusMessage = "Open play.google.com/console in browser"
                                }
                            },
                            border = BorderStroke(1.dp, BrandOrange),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("publish_open_play_console_button")
                        ) {
                            Icon(Icons.Filled.Publish, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(copy.publishPlayStore, color = BrandPurpleDark)
                        }
                    }

                    3 -> {
                        // 4. APP STORE (iPhone) TOOLS
                        Text(copy.appStoreToolsLabel, style = MaterialTheme.typography.titleSmall, color = BrandPurpleDark)

                        GradientActionButton(
                            text = copy.generateAppStoreBtn,
                            icon = Icons.Filled.PhoneIphone,
                            enabled = publishingState !is PublishingToolUiState.Loading,
                            isLoading = publishingState is PublishingToolUiState.Loading,
                            onClick = { onGenerateAppStore(targetTitle, targetSummary) },
                            testTagName = "publish_app_store_button"
                        )

                        if (publishingState is PublishingToolUiState.AppStoreReady) {
                            val r = publishingState.result
                            PublishResultCard(
                                title = "${r.title} — ${r.subtitle}",
                                body = "Keywords: ${r.keywords}\n\n${r.description}",
                                copyLabel = copy.copyCodeLabel,
                                onCopy = {
                                    PublishingAssetHelper.copyText(
                                        context,
                                        "App Store Listing",
                                        "Title: ${r.title}\nSubtitle: ${r.subtitle}\nKeywords: ${r.keywords}\n\n${r.description}"
                                    )
                                    statusMessage = copy.copiedLabel
                                }
                            )
                        }
                    }

                    else -> {
                        // 5. SEO + ANALYTICS
                        Text(copy.seoAnalyticsLabel, style = MaterialTheme.typography.titleSmall, color = BrandPurpleDark)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnalyticsStatCard(
                                label = copy.visitorsLabel,
                                value = analytics.visitsCount.toString(),
                                accent = BrandPurple,
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsStatCard(
                                label = copy.appsCreatedLabel,
                                value = maxOf(analytics.lifetimeAppsCreated, appsCount).toString(),
                                accent = BrandOrange,
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsStatCard(
                                label = copy.sharesCountLabel,
                                value = (analytics.sharesCount + analytics.exportsCount).toString(),
                                accent = SuccessGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        GradientActionButton(
                            text = copy.generateSeoTitlesBtn,
                            icon = Icons.Filled.Search,
                            enabled = publishingState !is PublishingToolUiState.Loading,
                            isLoading = publishingState is PublishingToolUiState.Loading,
                            onClick = { onGenerateSeoTitles(targetTitle, targetSummary) },
                            testTagName = "publish_seo_titles_button"
                        )

                        if (publishingState is PublishingToolUiState.SeoReady) {
                            val r = publishingState.result
                            PublishResultCard(
                                title = "Google SEO Titles",
                                body = r.seoTitles.joinToString("\n• ", prefix = "• ") +
                                    "\n\nMeta: ${r.metaDescription}\nKeywords: ${r.keywords}",
                                copyLabel = copy.copyCodeLabel,
                                onCopy = {
                                    PublishingAssetHelper.copyText(
                                        context,
                                        "Google SEO",
                                        r.seoTitles.joinToString("\n") + "\n\n${r.metaDescription}\n${r.keywords}"
                                    )
                                    statusMessage = copy.copiedLabel
                                }
                            )
                        }
                    }
                }

                if (publishingState is PublishingToolUiState.Loading) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = BrandOrange, modifier = Modifier.size(28.dp))
                    }
                } else if (publishingState is PublishingToolUiState.Error) {
                    Surface(
                        color = BrandOrangeSoft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = publishingState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandPurpleDark,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = statusMessage != null) {
                    Surface(
                        color = SuccessSoft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = SuccessGreen,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(copy.closeLabel, color = BrandPurple)
            }
        }
    )
}

@Composable
private fun AnalyticsStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(Icons.Filled.Analytics, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = BrandPurpleDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PublishResultCard(
    title: String,
    body: String,
    copyLabel: String,
    onCopy: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = BrandPurpleSoft),
        border = BorderStroke(1.dp, BrandPurple.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = BrandPurpleDark, modifier = Modifier.weight(1f))
                TextButton(onClick = onCopy) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(copyLabel, color = BrandOrange)
                }
            }
            Text(body, style = MaterialTheme.typography.bodySmall, color = BrandPurpleDark)
        }
    }
}
