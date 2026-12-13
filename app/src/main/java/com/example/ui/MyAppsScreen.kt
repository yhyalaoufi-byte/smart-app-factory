package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GeneratedApp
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
import com.example.viewmodel.AppsUiState

private data class CategoryFilterOption(
    val key: String,
    val labelAr: String,
    val labelFr: String,
    val labelEn: String,
    val labelEs: String,
    val labelDe: String,
    val labelTr: String,
    val labelHi: String,
    val matchesValues: Set<String> = emptySet()
) {
    fun label(language: AppLanguage, copy: AppCopy): String = when (key) {
        "ALL" -> copy.categoryAll
        "FAVORITES" -> copy.categoryFavorites
        else -> when (language) {
            AppLanguage.AR -> labelAr
            AppLanguage.FR -> labelFr
            AppLanguage.EN -> labelEn
            AppLanguage.ES -> labelEs
            AppLanguage.DE -> labelDe
            AppLanguage.TR -> labelTr
            AppLanguage.HI -> labelHi
        }
    }
}

private val CATEGORY_FILTERS = listOf(
    CategoryFilterOption("ALL", "الكل", "Tout", "All", "Todo", "Alle", "Tümü", "सभी"),
    CategoryFilterOption("FAVORITES", "المفضلة", "Favoris", "Favorites", "Favoritos", "Favoriten", "Favoriler", "पसंदीदा"),
    CategoryFilterOption(
        "Productivity",
        "إنتاجية",
        "Productivité",
        "Productivity",
        "Productividad",
        "Produktivität",
        "Verimlilik",
        "उत्पादकता",
        setOf("productivity", "إنتاجية")
    ),
    CategoryFilterOption(
        "Tools",
        "أدوات",
        "Outils",
        "Tools",
        "Herramientas",
        "Werkzeuge",
        "Araçlar",
        "उपकरण",
        setOf("tools", "أدوات")
    ),
    CategoryFilterOption(
        "Games",
        "ألعاب",
        "Jeux",
        "Games",
        "Juegos",
        "Spiele",
        "Oyunlar",
        "गेम्स",
        setOf("games", "ألعاب")
    ),
    CategoryFilterOption(
        "Education",
        "تعليم",
        "Éducation",
        "Education",
        "Educación",
        "Bildung",
        "Eğitim",
        "शिक्षा",
        setOf("education", "تعليم")
    ),
    CategoryFilterOption(
        "Health",
        "صحة",
        "Santé",
        "Health",
        "Salud",
        "Gesundheit",
        "Sağlık",
        "स्वास्थ्य",
        setOf("health", "صحة")
    ),
    CategoryFilterOption(
        "Finance",
        "مالية",
        "Finance",
        "Finance",
        "Finanzas",
        "Finanzen",
        "Finans",
        "वित्त",
        setOf("finance", "مالية")
    )
)

@Composable
fun MyAppsScreen(
    language: AppLanguage,
    copy: AppCopy,
    currentUserId: String,
    appsState: AppsUiState,
    searchQuery: String,
    selectedCategory: String,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onOpenApp: (GeneratedApp) -> Unit,
    onExportApp: (GeneratedApp) -> Unit,
    onToggleFavorite: (GeneratedApp) -> Unit,
    onDeleteApp: (GeneratedApp) -> Unit,
    onGoToFactory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDeleteApp by remember { mutableStateOf<GeneratedApp?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = BrandPurpleSoft,
            border = BorderStroke(1.dp, BrandPurple.copy(alpha = 0.25f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("my_apps_private_space_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudDone,
                    contentDescription = null,
                    tint = BrandPurple,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = copy.privateSpaceBadge,
                        style = MaterialTheme.typography.labelLarge,
                        color = BrandPurpleDark
                    )
                    Text(
                        text = "/users/${currentUserId.take(10)}.../apps • ${copy.autoSavedLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = copy.searchAppsHint
                )
            },
            placeholder = { Text(copy.searchAppsHint) },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BrandPurple,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("my_apps_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CATEGORY_FILTERS.forEach { option ->
                val selected = option.key == selectedCategory
                FilterChip(
                    selected = selected,
                    onClick = { onCategorySelect(option.key) },
                    label = {
                        Text(
                            text = option.label(language, copy),
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandPurple,
                        selectedLabelColor = Color.White,
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        when (appsState) {
            is AppsUiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = BrandPurple)
                }
            }

            is AppsUiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = appsState.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            }

            is AppsUiState.Success -> {
                val filteredApps = remember(appsState.apps, searchQuery, selectedCategory) {
                    val q = searchQuery.trim().lowercase()
                    val selectedFilter = CATEGORY_FILTERS.firstOrNull { it.key == selectedCategory }
                    appsState.apps.filter { app ->
                        val matchesCategory = when (selectedCategory) {
                            "ALL" -> true
                            "FAVORITES" -> app.favorite
                            else -> {
                                val normalizedCat = app.category.trim().lowercase()
                                normalizedCat == selectedCategory.lowercase() ||
                                    (selectedFilter?.matchesValues?.contains(normalizedCat) == true)
                            }
                        }
                        val matchesSearch = q.isEmpty() ||
                            app.title.lowercase().contains(q) ||
                            app.tagline.lowercase().contains(q) ||
                            app.category.lowercase().contains(q)
                        matchesCategory && matchesSearch
                    }
                }

                if (appsState.apps.isEmpty()) {
                    EmptyMyAppsState(copy = copy, onGoToFactory = onGoToFactory)
                } else if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = when (language) {
                                    AppLanguage.AR -> "لا توجد تطبيقات مطابقة للبحث."
                                    AppLanguage.FR -> "Aucune application correspondante."
                                    AppLanguage.ES -> "No se encontraron apps coincidentes."
                                    AppLanguage.DE -> "Keine passenden Apps gefunden."
                                    AppLanguage.TR -> "Eşleşen uygulama bulunamadı."
                                    AppLanguage.HI -> "कोई मिलता-जुलता ऐप नहीं मिला।"
                                    AppLanguage.EN -> "No matching apps found."
                                },
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            TextButton(
                                onClick = {
                                    onSearchChange("")
                                    onCategorySelect("ALL")
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(copy.viewAllApps, color = BrandPurple)
                            }
                        }
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val columns = if (maxWidth >= 620.dp) 2 else 1
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredApps, key = { it.id }) { app ->
                                GeneratedAppCard(
                                    copy = copy,
                                    app = app,
                                    onRun = { onOpenApp(app) },
                                    onExport = { onExportApp(app) },
                                    onToggleFavorite = { onToggleFavorite(app) },
                                    onRequestDelete = { pendingDeleteApp = app }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteApp?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteApp = null },
            title = {
                Text(
                    text = "${copy.deleteApp}: \"${target.title}\"?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = when (language) {
                        AppLanguage.AR -> "سيتم حذف التطبيق وحالته المحفوظة نهائياً من حسابك."
                        AppLanguage.FR -> "Cette application et ses données seront supprimées définitivement."
                        AppLanguage.ES -> "Esto eliminará permanentemente la app y su estado guardado de tu biblioteca."
                        AppLanguage.DE -> "Dadurch werden die App und ihr gespeicherter Status dauerhaft aus deinem Bereich gelöscht."
                        AppLanguage.TR -> "Bu işlem uygulamayı ve kayıtlı verilerini alanınızdan kalıcı olarak silecektir."
                        AppLanguage.HI -> "यह आपके स्पेस से ऐप और उसके सहेजे गए डेटा को स्थायी रूप से हटा देगा।"
                        AppLanguage.EN -> "This will permanently delete the app and its saved state from your library."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteApp(target)
                        pendingDeleteApp = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(copy.deleteApp)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteApp = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(copy.cancelLabel)
                }
            }
        )
    }
}

@Composable
private fun GeneratedAppCard(
    copy: AppCopy,
    app: GeneratedApp,
    onRun: () -> Unit,
    onExport: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val accent = parseHexColor(app.accentHex)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_card_${app.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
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
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = BrandPurpleSoft,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = app.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandPurpleDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            color = BrandOrangeSoft,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${app.runCount}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandOrange,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (app.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = copy.categoryFavorites,
                        tint = if (app.favorite) BrandOrange else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = copy.deleteApp,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (app.tagline.isNotBlank()) {
                Text(
                    text = app.tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRun,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandPurple,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("run_app_${app.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = copy.openLiveApp,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onExport,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandOrangeSoft,
                        contentColor = BrandOrange
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("export_app_${app.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCode2,
                        contentDescription = copy.exportHubTitle,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyMyAppsState(
    copy: AppCopy,
    onGoToFactory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_apps_1796993852723),
            contentDescription = copy.emptyAppsTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(180.dp)
                .clip(RoundedCornerShape(24.dp))
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = copy.emptyAppsTitle,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = copy.emptyAppsSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        GradientActionButton(
            text = copy.goToFactory,
            icon = Icons.Filled.AddCircleOutline,
            onClick = onGoToFactory,
            modifier = Modifier.fillMaxWidth(0.75f),
            testTagName = "empty_go_factory_button"
        )
    }
}
