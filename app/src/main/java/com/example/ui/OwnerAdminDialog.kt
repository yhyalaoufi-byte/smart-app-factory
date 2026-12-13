package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PrivacyVault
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
fun OwnerAdminDialog(
    copy: AppCopy,
    language: AppLanguage,
    ownerId: String,
    visitorId: String,
    isOwnerUnlocked: Boolean,
    ownerChatHistory: List<String>,
    onUnlockSuccess: () -> Unit,
    onLockToViewer: () -> Unit,
    onClearOwnerHistory: () -> Unit,
    onUseOwnerPrompt: (String) -> Unit,
    onOpenAnalyticsDashboard: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var hasConfiguredPassword by remember {
        mutableStateOf(PrivacyVault.hasOwnerPassword(context))
    }
    var passwordInput by remember { mutableStateOf("") }
    var confirmInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (isOwnerUnlocked) Icons.Filled.AdminPanelSettings else Icons.Filled.Key,
                contentDescription = null,
                tint = if (isOwnerUnlocked) BrandOrange else BrandPurple,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = when {
                    isOwnerUnlocked -> copy.adminPanelTitle
                    hasConfiguredPassword -> copy.ownerUnlockTitle
                    else -> copy.setOwnerPasswordTitle
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isOwnerUnlocked) {
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it.take(64)
                            errorMessage = null
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text(copy.enterOwnerPasswordHint) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_password_input")
                    )

                    if (!hasConfiguredPassword) {
                        OutlinedTextField(
                            value = confirmInput,
                            onValueChange = {
                                confirmInput = it.take(64)
                                errorMessage = null
                            },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            label = { Text(copy.confirmPasswordHint) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_password_confirm_input")
                        )
                    }

                    AnimatedVisibility(visible = errorMessage != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (!hasConfiguredPassword) {
                                val pw = passwordInput.trim()
                                val cf = confirmInput.trim()
                                when {
                                    pw.length < 4 -> errorMessage = copy.passwordTooShortMsg
                                    pw != cf -> errorMessage = copy.passwordMismatchMsg
                                    PrivacyVault.setOwnerPassword(context, pw) -> {
                                        hasConfiguredPassword = true
                                        passwordInput = ""
                                        confirmInput = ""
                                        onUnlockSuccess()
                                    }
                                    else -> errorMessage = copy.passwordTooShortMsg
                                }
                            } else {
                                if (PrivacyVault.verifyOwnerPassword(context, passwordInput)) {
                                    passwordInput = ""
                                    onUnlockSuccess()
                                } else {
                                    errorMessage = copy.wrongPasswordMsg
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandPurple,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("owner_unlock_submit_button")
                    ) {
                        Text(if (hasConfiguredPassword) copy.unlockBtn else copy.savePasswordBtn)
                    }
                } else {
                    // Unlocked Owner Admin Panel
                    Surface(
                        color = SuccessSoft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = copy.privacyLocalBadge,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SuccessGreen
                                )
                            }
                            Text(
                                text = "ownerId: ${ownerId.take(12)}...",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = BrandPurpleDark
                            )
                            Text(
                                text = "visitorId: $visitorId",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            onOpenAnalyticsDashboard()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandPurple,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("owner_open_analytics_button")
                    ) {
                        Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(copy.analyticsDashboardTitle)
                    }

                    Text(
                        text = copy.ownerChatHistoryTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = BrandPurpleDark
                    )

                    if (ownerChatHistory.isEmpty()) {
                        Text(
                            text = when (language) {
                                AppLanguage.AR -> "لا يوجد سجل محلي للمالك بعد."
                                AppLanguage.FR -> "Aucun historique propriétaire local."
                                AppLanguage.ES -> "Aún no hay historial local del propietario."
                                AppLanguage.DE -> "Noch kein lokaler Eigentümer-Verlauf."
                                AppLanguage.TR -> "Henüz yerel sahip geçmişi kaydedilmedi."
                                AppLanguage.HI -> "अभी तक कोई स्थानीय ओनर इतिहास नहीं सहेजा गया।"
                                AppLanguage.EN -> "No local owner history saved yet."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ownerChatHistory.take(5).forEach { entry ->
                                Surface(
                                    onClick = {
                                        onUseOwnerPrompt(entry)
                                        onDismiss()
                                    },
                                    color = BrandPurpleSoft.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = entry,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BrandPurpleDark,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        TextButton(
                            onClick = onClearOwnerHistory,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(copy.clearLocalChatBtn, color = MaterialTheme.colorScheme.error)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onLockToViewer()
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, BrandOrange),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("lock_to_viewer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = BrandOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(copy.lockToViewerBtn, color = BrandOrange)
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
