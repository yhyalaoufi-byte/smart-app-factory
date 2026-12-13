package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppCopy
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandOrangeSoft
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandPurpleDark
import com.example.ui.theme.BrandPurpleSoft
import com.example.viewmodel.GrowthToolUiState

enum class UsGrowthToolType {
    SEO_USA,
    ADS_TIKTOK_FB,
    BLOG_10_POSTS,
    EMAIL_MARKETING
}

@Composable
fun UsGrowthSuiteDialog(
    toolType: UsGrowthToolType,
    copy: AppCopy,
    language: AppLanguage,
    initialAppName: String,
    initialSummary: String,
    growthState: GrowthToolUiState,
    onRunSeo: (String, String) -> Unit,
    onRunAds: (String, String) -> Unit,
    onRunBlogs: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var targetAppName by remember(initialAppName) {
        mutableStateOf(initialAppName.ifBlank { "US Local Business App" })
    }
    var targetSummary by remember(initialSummary) {
        mutableStateOf(initialSummary.ifBlank { "Online booking, USD ($) pricing, Stripe/PayPal Apple Pay checkout, and 24/7 customer support" })
    }
    var copiedNotice by remember { mutableStateOf(false) }

    // Email marketing fields
    var recipientsInput by remember { mutableStateOf("") }
    var emailSubject by remember { mutableStateOf("Special Offer from $targetAppName") }
    var emailBody by remember {
        mutableStateOf("Hi there!\n\nCheck out our new app features and book in 1 click today.\n\nThank you!")
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Growth Output", text))
        copiedNotice = true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = when (toolType) {
                    UsGrowthToolType.SEO_USA -> Icons.Filled.Search
                    UsGrowthToolType.ADS_TIKTOK_FB -> Icons.Filled.Campaign
                    UsGrowthToolType.BLOG_10_POSTS -> Icons.Filled.Article
                    UsGrowthToolType.EMAIL_MARKETING -> Icons.Filled.Email
                },
                contentDescription = null,
                tint = BrandOrange,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = when (toolType) {
                    UsGrowthToolType.SEO_USA -> copy.aiSeoUsaBtn
                    UsGrowthToolType.ADS_TIKTOK_FB -> copy.aiAdsBtn
                    UsGrowthToolType.BLOG_10_POSTS -> copy.aiBlogBtn
                    UsGrowthToolType.EMAIL_MARKETING -> copy.emailMarketingBtn
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (toolType == UsGrowthToolType.EMAIL_MARKETING) {
                    OutlinedTextField(
                        value = recipientsInput,
                        onValueChange = { recipientsInput = it },
                        label = { Text("Customer Emails (comma separated)") },
                        placeholder = { Text("client1@example.com, client2@example.com") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = emailSubject,
                        onValueChange = { emailSubject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = emailBody,
                        onValueChange = { emailBody = it },
                        label = { Text("Campaign Message") },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val recipients = recipientsInput.split(",")
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .toTypedArray()
                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                                if (recipients.isNotEmpty()) {
                                    putExtra(Intent.EXTRA_BCC, recipients)
                                }
                                putExtra(Intent.EXTRA_SUBJECT, emailSubject)
                                putExtra(Intent.EXTRA_TEXT, emailBody)
                            }
                            try {
                                context.startActivity(Intent.createChooser(intent, copy.emailMarketingBtn))
                            } catch (_: Exception) {
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("growth_send_email_button")
                    ) {
                        Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(copy.emailMarketingBtn)
                    }
                } else {
                    OutlinedTextField(
                        value = targetAppName,
                        onValueChange = { targetAppName = it.take(80) },
                        label = { Text("App / Business Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = targetSummary,
                        onValueChange = { targetSummary = it.take(300) },
                        label = { Text("Description / Niche") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    val isLoading = growthState is GrowthToolUiState.Loading
                    Button(
                        onClick = {
                            copiedNotice = false
                            when (toolType) {
                                UsGrowthToolType.SEO_USA -> onRunSeo(targetAppName, targetSummary)
                                UsGrowthToolType.ADS_TIKTOK_FB -> onRunAds(targetAppName, targetSummary)
                                UsGrowthToolType.BLOG_10_POSTS -> onRunBlogs(targetAppName, targetSummary)
                                UsGrowthToolType.EMAIL_MARKETING -> Unit
                            }
                        },
                        enabled = !isLoading && targetAppName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPurple),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("growth_generate_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                when (language) {
                                    AppLanguage.AR -> "توليد بالذكاء الاصطناعي"
                                    AppLanguage.FR -> "Générer avec l'IA"
                                    AppLanguage.ES -> "Generar con IA"
                                    AppLanguage.DE -> "Mit KI generieren"
                                    AppLanguage.TR -> "Yapay Zeka ile Oluştur"
                                    AppLanguage.HI -> "AI से बनाएं"
                                    AppLanguage.EN -> "Generate with AI"
                                }
                            )
                        }
                    }

                    when (growthState) {
                        is GrowthToolUiState.SeoReady -> {
                            val seo = growthState.result
                            val formatted = "Title: ${seo.seoTitle}\nDescription: ${seo.metaDescription}\nKeywords: ${seo.keywords}"
                            ResultCard(text = formatted, copied = copiedNotice, copyLabel = copy.copyCodeLabel, copiedLabel = copy.copiedLabel) {
                                copyToClipboard(formatted)
                            }
                        }

                        is GrowthToolUiState.AdsReady -> {
                            val ads = growthState.result
                            val formatted = "TikTok Hook:\n${ads.tiktokHook}\n\nTikTok Ad Script:\n${ads.tiktokScript}\n\nFacebook Headline:\n${ads.facebookHeadline}\n\nFacebook Ad Copy:\n${ads.facebookAdCopy}"
                            ResultCard(text = formatted, copied = copiedNotice, copyLabel = copy.copyCodeLabel, copiedLabel = copy.copiedLabel) {
                                copyToClipboard(formatted)
                            }
                        }

                        is GrowthToolUiState.BlogsReady -> {
                            val formatted = growthState.posts.mapIndexed { idx, p ->
                                "${idx + 1}. ${p.title}\nKeyword: ${p.keyword}\n${p.summary}"
                            }.joinToString("\n\n")
                            ResultCard(text = formatted, copied = copiedNotice, copyLabel = copy.copyCodeLabel, copiedLabel = copy.copiedLabel) {
                                copyToClipboard(formatted)
                            }
                        }

                        is GrowthToolUiState.Error -> {
                            Surface(
                                color = BrandOrangeSoft,
                                border = BorderStroke(1.dp, BrandOrange.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = growthState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandPurpleDark,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        else -> Unit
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
private fun ResultCard(
    text: String,
    copied: Boolean,
    copyLabel: String,
    copiedLabel: String,
    onCopy: () -> Unit
) {
    Surface(
        color = BrandPurpleSoft.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, BrandPurple.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = BrandPurpleDark
            )
            OutlinedButton(
                onClick = onCopy,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (copied) copiedLabel else copyLabel)
            }
        }
    }
}
