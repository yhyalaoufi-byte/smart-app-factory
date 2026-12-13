package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.GeneratedApp
import com.example.ui.components.AppExportHelper
import com.example.ui.components.GradientActionButton
import com.example.ui.components.parseHexColor
import com.example.ui.components.resolveAppIcon
import com.example.ui.i18n.AppCopy
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandOrangeSoft
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandPurpleDark
import com.example.ui.theme.BrandPurpleSoft
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessSoft

@Composable
fun AppExportHubDialog(
    copy: AppCopy,
    language: AppLanguage,
    app: GeneratedApp,
    onOpenLiveApp: (GeneratedApp) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeSlug by remember(app.id) {
        mutableStateOf(AppExportHelper.getSavedSlug(context, app))
    }
    var slugInput by remember(app.id) {
        mutableStateOf(activeSlug)
    }
    var showQrCode by remember(app.id) { mutableStateOf(false) }
    var statusMessage by remember(app.id) { mutableStateOf<String?>(null) }

    val worldLink = remember(activeSlug) {
        AppExportHelper.buildWorldLink(activeSlug)
    }
    val qrBitmap = remember(worldLink, showQrCode) {
        if (showQrCode) AppExportHelper.generateQrCodeBitmap(worldLink) else null
    }
    val accent = parseHexColor(app.accentHex)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = resolveAppIcon(app.iconKey),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = BrandOrangeSoft,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = copy.freeBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandOrange,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            color = SuccessSoft,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDone,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = copy.autoSavedLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessGreen
                                )
                            }
                        }
                    }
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
                // Global Link Card: https://appname.appfactory.world
                Surface(
                    color = BrandPurpleSoft,
                    border = BorderStroke(1.dp, BrandPurple.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Public,
                                    contentDescription = null,
                                    tint = BrandPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = copy.worldLinkLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BrandPurpleDark
                                )
                            }
                            IconButton(
                                onClick = {
                                    AppExportHelper.copyWorldLink(context, activeSlug)
                                    statusMessage = copy.linkCopiedLabel
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("export_copy_world_link_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = copy.copyLinkLabel,
                                    tint = BrandOrange,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = worldLink,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = BrandPurple,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = copy.browserLaunchNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 1. Primary Action: Open Live App
                GradientActionButton(
                    text = copy.openLiveApp,
                    icon = Icons.Filled.PlayArrow,
                    onClick = { onOpenLiveApp(app) },
                    testTagName = "export_open_live_button"
                )

                // 2. Real Browser Launch & Standalone Download
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val opened = AppExportHelper.openAppHtmlInExternalViewer(context, app, activeSlug)
                            if (!opened) {
                                statusMessage = when (language) {
                                    AppLanguage.AR -> "لا يوجد متصفح أو عارض HTML متاح."
                                    AppLanguage.FR -> "Aucun navigateur HTML disponible."
                                    AppLanguage.ES -> "No se encontró visor HTML externo."
                                    AppLanguage.DE -> "Kein externer HTML-Browser gefunden."
                                    AppLanguage.TR -> "Harici HTML tarayıcısı bulunamadı."
                                    AppLanguage.HI -> "कोई बाहरी HTML ब्राउज़र नहीं मिला।"
                                    AppLanguage.EN -> "No external HTML viewer found."
                                }
                            }
                        },
                        border = BorderStroke(1.dp, BrandPurple),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_open_browser_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInBrowser,
                            contentDescription = null,
                            tint = BrandPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = copy.openInBrowser,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = {
                            AppExportHelper.downloadStandaloneApp(context, app, activeSlug)
                                .onSuccess { fileName ->
                                    statusMessage = when (language) {
                                        AppLanguage.AR -> "تم التنزيل إلى Downloads/$fileName"
                                        AppLanguage.FR -> "Téléchargé dans Downloads/$fileName"
                                        AppLanguage.ES -> "Guardado en Downloads/$fileName"
                                        AppLanguage.DE -> "Gespeichert in Downloads/$fileName"
                                        AppLanguage.TR -> "Downloads/$fileName konumuna kaydedildi"
                                        AppLanguage.HI -> "Downloads/$fileName में सेव हो गया"
                                        AppLanguage.EN -> "Saved to Downloads/$fileName"
                                    }
                                }
                                .onFailure { err ->
                                    statusMessage = err.localizedMessage ?: "Download failed."
                                }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandOrange,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_download_html_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = copy.downloadAppHtml,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 3. QR Code + Publish to Play Store
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showQrCode = !showQrCode },
                        border = BorderStroke(1.dp, if (showQrCode) BrandOrange else MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_qr_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = BrandPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = copy.qrCodeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val opened = AppExportHelper.copyStoreListingAndOpenPlayConsole(context, app, activeSlug)
                            statusMessage = when (language) {
                                AppLanguage.AR -> if (opened) {
                                    "تم نسخ وصف المتجر وفتح Google Play Console."
                                } else {
                                    "تم نسخ بيانات المتجر؛ افتح play.google.com/console."
                                }
                                AppLanguage.FR -> if (opened) {
                                    "Fiche Play Store copiée & console ouverte."
                                } else {
                                    "Fiche copiée ; ouvrez play.google.com/console."
                                }
                                AppLanguage.ES -> if (opened) {
                                    "Ficha copiada y Play Console abierta."
                                } else {
                                    "Ficha copiada; abre play.google.com/console."
                                }
                                AppLanguage.DE -> if (opened) {
                                    "Store-Eintrag kopiert & Play Console geöffnet."
                                } else {
                                    "Eintrag kopiert; öffne play.google.com/console."
                                }
                                AppLanguage.TR -> if (opened) {
                                    "Mağaza bilgileri kopyalandı & Play Console açıldı."
                                } else {
                                    "Bilgiler kopyalandı; play.google.com/console açın."
                                }
                                AppLanguage.HI -> if (opened) {
                                    "स्टोर विवरण कॉपी किया गया और Play Console खोला गया।"
                                } else {
                                    "विवरण कॉपी किया गया; play.google.com/console खोलें।"
                                }
                                AppLanguage.EN -> if (opened) {
                                    "Store listing copied & Play Console opened."
                                } else {
                                    "Store listing copied; open play.google.com/console."
                                }
                            }
                        },
                        border = BorderStroke(1.dp, BrandPurple),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_play_store_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Publish,
                            contentDescription = null,
                            tint = BrandOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = copy.publishPlayStore,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2
                        )
                    }
                }

                // Real Scannable ZXing QR Code Panel encoding https://<slug>.appfactory.world
                AnimatedVisibility(visible = showQrCode && qrBitmap != null) {
                    qrBitmap?.let { bmp ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, BrandPurpleSoft),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_qr_bitmap_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = copy.qrCodeLabel,
                                    modifier = Modifier.size(190.dp)
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = worldLink,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = BrandPurpleDark,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. WhatsApp & System Share Bundle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            AppExportHelper.shareAppBundle(
                                context = context,
                                app = app,
                                slug = activeSlug,
                                targetPackage = "com.whatsapp"
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_share_whatsapp_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = copy.shareWhatsApp,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            AppExportHelper.shareAppBundle(
                                context = context,
                                app = app,
                                slug = activeSlug,
                                targetPackage = null
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_share_system_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = BrandPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = copy.shareAppLabel,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }

                // 5. Custom App Subdomain / Slug Editor
                Surface(
                    color = BrandPurpleSoft.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = copy.customSlugLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = BrandPurpleDark
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = slugInput,
                                onValueChange = { slugInput = it.take(40) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrandPurple,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_custom_slug_input")
                            )
                            Button(
                                onClick = {
                                    val saved = AppExportHelper.saveSlug(context, app.id, slugInput)
                                    activeSlug = saved
                                    slugInput = saved
                                    statusMessage = AppExportHelper.buildWorldLink(saved)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandPurple),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("export_save_slug_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = copy.saveSlugBtn,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "$worldLink • $activeSlug.html",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = statusMessage != null) {
                    Surface(
                        color = SuccessSoft,
                        shape = RoundedCornerShape(10.dp),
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
