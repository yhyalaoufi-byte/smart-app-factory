package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppStyleTheme
import com.example.data.GeneratedApp
import com.example.data.PublishingAnalyticsSnapshot
import com.example.data.US_BUSINESS_TEMPLATES
import com.example.data.UsBusinessTemplate
import com.example.ui.components.GradientActionButton
import com.example.ui.components.parseHexColor
import com.example.ui.components.resolveAppIcon
import com.example.ui.i18n.AppCopy
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.GlobalCurrency
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandOrangeSoft
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandPurpleDark
import com.example.ui.theme.BrandPurpleSoft
import com.example.ui.theme.BrandPurpleVivid
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessSoft
import com.example.viewmodel.AppsUiState
import com.example.viewmodel.GenerationUiState
import com.example.viewmodel.MoneyMakerUiState
import java.text.NumberFormat
import java.util.Locale

@Composable
fun FactoryHomeScreen(
    language: AppLanguage,
    activeCurrency: GlobalCurrency,
    copy: AppCopy,
    promptInput: String,
    selectedStyle: AppStyleTheme,
    includePayments: Boolean,
    includeChatbot: Boolean,
    generationState: GenerationUiState,
    moneyMakerState: MoneyMakerUiState,
    appsState: AppsUiState,
    analytics: PublishingAnalyticsSnapshot,
    onPromptChange: (String) -> Unit,
    onStyleSelect: (AppStyleTheme) -> Unit,
    onTogglePayments: (Boolean) -> Unit,
    onToggleChatbot: (Boolean) -> Unit,
    onBuildApp: (String?) -> Unit,
    onSuggestMoneyMaker: () -> Unit,
    onDismissMoneyMaker: () -> Unit,
    onOpenWixStudio: () -> Unit,
    onOpenGrowthTool: (UsGrowthToolType) -> Unit,
    onOpenPublishingHub: (Int) -> Unit,
    onInstallAsApp: () -> Unit,
    onOpenApp: (GeneratedApp) -> Unit,
    onExportApp: (GeneratedApp) -> Unit,
    onViewAllApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGenerating = generationState is GenerationUiState.Generating

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Global & Private Server Status Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = BrandPurpleSoft,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "${language.shortCode} • ${activeCurrency.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandPurpleDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    color = SuccessSoft,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "${copy.privateSpaceBadge} • ${copy.autoSavedLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SuccessGreen,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Public Social Proof Counter visible to everyone
            val localSavedCount = (appsState as? AppsUiState.Success)?.apps?.size ?: 0
            val publicBuilderCount = maxOf(
                analytics.lifetimeAppsCreated,
                analytics.totalUsersCount,
                localSavedCount,
                1
            )
            val formattedPublicCount = NumberFormat.getIntegerInstance(Locale.getDefault())
                .format(publicBuilderCount)
            Surface(
                color = BrandOrangeSoft,
                border = BorderStroke(1.dp, BrandOrange.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("public_social_proof_counter")
            ) {
                Text(
                    text = String.format(Locale.getDefault(), copy.publicSocialProofFormat, formattedPublicCount),
                    style = MaterialTheme.typography.labelLarge,
                    color = BrandPurpleDark,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            // 1. GLOBAL & US BUSINESS TEMPLATES FIRST ON HOME SCREEN
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = copy.usTemplatesTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = copy.usTemplatesSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = BrandOrangeSoft,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${activeCurrency.code} • 8",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandOrange,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    US_BUSINESS_TEMPLATES.forEach { template ->
                        val promptText = template.localizedPrompt(activeCurrency)
                        UsTemplateCard(
                            template = template,
                            language = language,
                            enabled = !isGenerating,
                            onFillPrompt = { onPromptChange(promptText) },
                            onInstantBuild = { onBuildApp(promptText) }
                        )
                    }
                }
            }

            // 2. Original Purple & Orange Hero Banner + AI Money Maker Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_factory_hero_1796993850960),
                    contentDescription = copy.brandTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    BrandPurpleDark.copy(alpha = 0.90f),
                                    BrandPurple.copy(alpha = 0.75f),
                                    BrandOrange.copy(alpha = 0.35f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = BrandOrange,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = copy.heroBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }

                    Column {
                        Text(
                            text = copy.heroHeadline,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = copy.heroSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandPurpleSoft,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // AI Money Maker Card ($1,000/month USA)
            Card(
                colors = CardDefaults.cardColors(containerColor = BrandPurpleDark),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = BrandOrange,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AttachMoney,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = copy.moneyMakerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = copy.moneyMakerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandPurpleSoft
                            )
                        }
                    }

                    val isLoadingIdea = moneyMakerState is MoneyMakerUiState.Loading
                    Button(
                        onClick = onSuggestMoneyMaker,
                        enabled = !isLoadingIdea && !isGenerating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandOrange,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ai_money_maker_button")
                    ) {
                        if (isLoadingIdea) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(copy.moneyMakerBtn, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    if (moneyMakerState is MoneyMakerUiState.Ready) {
                        val s = moneyMakerState.suggestion
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${s.title} • ${s.niche}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BrandOrangeSoft
                                )
                                Text(
                                    text = s.revenuePlan,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = onDismissMoneyMaker) {
                                        Text(copy.closeLabel, color = BrandPurpleSoft)
                                    }
                                    Button(
                                        onClick = { onBuildApp(s.prompt) },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandPurple)
                                    ) {
                                        Text(copy.buildButtonCta)
                                    }
                                }
                            }
                        }
                    } else if (moneyMakerState is MoneyMakerUiState.Error) {
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = moneyMakerState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandOrangeSoft,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // 3. Idea Composer Card (with 1-Click Stripe/PayPal & 24/7 Chatbot Toggles)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = BrandPurpleSoft,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = BrandPurple,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = copy.promptCardTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "${promptInput.length}/2000",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = onPromptChange,
                        enabled = !isGenerating,
                        placeholder = {
                            Text(
                                text = copy.promptPlaceholder,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        trailingIcon = {
                            if (promptInput.isNotEmpty() && !isGenerating) {
                                IconButton(
                                    onClick = { onPromptChange("") },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = copy.cancelLabel
                                    )
                                }
                            }
                        },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandPurple,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("idea_prompt_input")
                    )

                    // 1-Click Feature Chips: Stripe + PayPal (Apple Pay/Visa/MC) & 24/7 AI Customer Chatbot
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = includePayments,
                            onClick = { if (!isGenerating) onTogglePayments(!includePayments) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.CreditCard,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(copy.includeStripePaypalLabel, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandOrange,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = includeChatbot,
                            onClick = { if (!isGenerating) onToggleChatbot(!includeChatbot) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.SmartToy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(copy.includeChatbotLabel, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandPurple,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }

                    // Style Theme Chips
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = null,
                                tint = BrandOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = copy.styleTitle,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppStyleTheme.entries.forEach { style ->
                                val selected = style == selectedStyle
                                FilterChip(
                                    selected = selected,
                                    onClick = { if (!isGenerating) onStyleSelect(style) },
                                    label = {
                                        Text(
                                            text = style.labelFor(language),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrandPurple,
                                        selectedLabelColor = Color.White,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    GradientActionButton(
                        text = if (isGenerating) copy.buildingCta else copy.buildButtonCta,
                        icon = Icons.Filled.RocketLaunch,
                        enabled = promptInput.isNotBlank() && !isGenerating,
                        isLoading = isGenerating,
                        onClick = { onBuildApp(null) },
                        testTagName = "build_app_button"
                    )
                }
            }

            // ONE FAST mode live progress bar ("Creating your app... 30%... 60%... 100%")
            AnimatedVisibility(
                visible = generationState is GenerationUiState.Generating,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val state = generationState as? GenerationUiState.Generating
                if (state != null) {
                    val pct = state.progressPercent.coerceIn(5, 100)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = BrandPurpleDark),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generation_progress_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${copy.creatingAppProgressPrefix} $pct%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = BrandOrange,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { pct / 100f },
                                color = BrandOrange,
                                trackColor = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = copy.buildingHelper,
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandPurpleSoft
                            )
                        }
                    }
                }
            }

            // Quiet status notice if all silent retries failed (no Continue/Retry buttons)
            AnimatedVisibility(visible = generationState is GenerationUiState.Error) {
                val errState = generationState as? GenerationUiState.Error
                if (errState != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = BrandOrangeSoft),
                        border = BorderStroke(1.5.dp, BrandOrange.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("friendly_status_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = BrandOrange,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = errState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = BrandPurpleDark
                            )
                        }
                    }
                }
            }

            // 4. Publishing Section: Publish Now + PWA Install + Share + Play Store + App Store + SEO & Analytics
            val savedAppsCount = (appsState as? AppsUiState.Success)?.apps?.size ?: 0
            val displayAppsCount = maxOf(analytics.lifetimeAppsCreated, savedAppsCount)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, BrandPurple.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_your_app_section")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(listOf(BrandPurple, BrandOrange))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Publish,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = copy.publishSectionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = BrandPurpleDark
                            )
                            Text(
                                text = copy.publishSectionSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Big Publish Now button -> Generates real shareable link + QR code
                    GradientActionButton(
                        text = copy.publishNowBtn,
                        icon = Icons.Filled.QrCode2,
                        enabled = true,
                        onClick = { onOpenPublishingHub(0) },
                        testTagName = "publish_now_button"
                    )

                    // Install as App (PWA / Home Screen)
                    OutlinedButton(
                        onClick = onInstallAsApp,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, BrandOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("home_install_pwa_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.InstallMobile,
                            contentDescription = null,
                            tint = BrandOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = copy.installAsAppBtn,
                            color = BrandOrange,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    // Quick Analytics Row (Visitors, Apps Created, Shares)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PublishStatPill(
                            label = copy.visitorsLabel,
                            value = analytics.visitsCount.toString(),
                            accent = BrandPurple,
                            modifier = Modifier.weight(1f)
                        )
                        PublishStatPill(
                            label = copy.appsCreatedLabel,
                            value = displayAppsCount.toString(),
                            accent = BrandOrange,
                            modifier = Modifier.weight(1f)
                        )
                        PublishStatPill(
                            label = copy.sharesCountLabel,
                            value = analytics.sharesCount.toString(),
                            accent = SuccessGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Quick Publishing Tool Chips: Share, Google Play, App Store, SEO & Analytics
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PublishQuickChip(
                            label = copy.shareToolsLabel,
                            icon = Icons.Filled.Share,
                            accent = BrandPurple,
                            onClick = { onOpenPublishingHub(1) },
                            testTagName = "publish_chip_share"
                        )
                        PublishQuickChip(
                            label = copy.playStoreToolsLabel,
                            icon = Icons.Filled.Shop,
                            accent = BrandOrange,
                            onClick = { onOpenPublishingHub(2) },
                            testTagName = "publish_chip_play_store"
                        )
                        PublishQuickChip(
                            label = copy.appStoreToolsLabel,
                            icon = Icons.Filled.PhoneIphone,
                            accent = BrandPurple,
                            onClick = { onOpenPublishingHub(3) },
                            testTagName = "publish_chip_app_store"
                        )
                        PublishQuickChip(
                            label = copy.seoAnalyticsLabel,
                            icon = Icons.Filled.Analytics,
                            accent = BrandOrange,
                            onClick = { onOpenPublishingHub(4) },
                            testTagName = "publish_chip_seo_analytics"
                        )
                    }
                }
            }

            // 5. Wix Studio Clone & USA Growth Suite
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = copy.wixToolsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Button(
                    onClick = onOpenWixStudio,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandPurple,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("open_wix_studio_button")
                ) {
                    Icon(Icons.Filled.ViewQuilt, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(copy.wixStudioBtn, style = MaterialTheme.typography.titleSmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GrowthToolTile(
                        title = copy.aiSeoUsaBtn,
                        icon = Icons.Filled.Search,
                        accent = BrandPurple,
                        onClick = { onOpenGrowthTool(UsGrowthToolType.SEO_USA) },
                        modifier = Modifier.weight(1f),
                        testTagName = "growth_seo_button"
                    )
                    GrowthToolTile(
                        title = copy.aiAdsBtn,
                        icon = Icons.Filled.Campaign,
                        accent = BrandOrange,
                        onClick = { onOpenGrowthTool(UsGrowthToolType.ADS_TIKTOK_FB) },
                        modifier = Modifier.weight(1f),
                        testTagName = "growth_ads_button"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GrowthToolTile(
                        title = copy.aiBlogBtn,
                        icon = Icons.Filled.Article,
                        accent = BrandOrange,
                        onClick = { onOpenGrowthTool(UsGrowthToolType.BLOG_10_POSTS) },
                        modifier = Modifier.weight(1f),
                        testTagName = "growth_blog_button"
                    )
                    GrowthToolTile(
                        title = copy.emailMarketingBtn,
                        icon = Icons.Filled.Email,
                        accent = BrandPurple,
                        onClick = { onOpenGrowthTool(UsGrowthToolType.EMAIL_MARKETING) },
                        modifier = Modifier.weight(1f),
                        testTagName = "growth_email_button"
                    )
                }
            }

            // 5. Recent Built Apps Strip
            if (appsState is AppsUiState.Success && appsState.apps.isNotEmpty()) {
                val recentApps = appsState.apps.take(3)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = copy.recentAppsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        TextButton(
                            onClick = onViewAllApps,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "${copy.viewAllApps} (${appsState.apps.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = BrandPurpleVivid
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = BrandPurpleVivid,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    recentApps.forEach { app ->
                        val accent = parseHexColor(app.accentHex)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenApp(app) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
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
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.tagline,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(
                                    onClick = { onExportApp(app) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.QrCode2,
                                        contentDescription = copy.exportHubTitle,
                                        tint = BrandPurple
                                    )
                                }
                                Surface(
                                    color = BrandOrangeSoft,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenApp(app) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = copy.openLiveApp,
                                            tint = BrandOrange,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun UsTemplateCard(
    template: UsBusinessTemplate,
    language: AppLanguage,
    enabled: Boolean,
    onFillPrompt: () -> Unit,
    onInstantBuild: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BrandPurple.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .width(214.dp)
            .testTag("us_template_${template.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = BrandPurpleSoft,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = template.icon,
                            contentDescription = null,
                            tint = BrandPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    color = BrandOrangeSoft,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = template.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandOrange,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = template.localizedTitle(language),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onFillPrompt,
                    enabled = enabled,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Prompt",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
                Button(
                    onClick = onInstantBuild,
                    enabled = enabled,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Build",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun GrowthToolTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PublishStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.10f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PublishQuickChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTagName: String
) {
    Surface(
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                maxLines = 1
            )
        }
    }
}
