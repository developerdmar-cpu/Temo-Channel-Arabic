package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChannelCategory
import com.example.data.SortMode
import com.example.data.TatweelLevel
import com.example.data.TatweelStretcher
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.AppUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    state: AppUiState,
    onImportClick: () -> Unit,
    onKnownArabizationToggle: (Boolean) -> Unit,
    onAutoSpellingToggle: (Boolean) -> Unit,
    onPhoneticFallbackToggle: (Boolean) -> Unit,
    onSortModeSelect: (SortMode) -> Unit,
    onCustomOrderChange: (String) -> Unit,
    onTatweelLevelSelect: (TatweelLevel) -> Unit,
    onUserDictChange: (String) -> Unit,
    onOutputFileNameChange: (String) -> Unit,
    onTranslateWithAiClick: () -> Unit,
    onApplyClick: () -> Unit,
    onExportClick: () -> Unit,
    onShareClick: () -> Unit,
    onCategoryClick: (ChannelCategory) -> Unit,
    onOpenAllChannels: () -> Unit,
    onDismissBanners: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Atmospheric Hero Banner Card
            item {
                HeroImportCard(
                    state = state,
                    onImportClick = onImportClick,
                )
            }

            // Status / Error Banner
            if (state.errorBanner != null) {
                item {
                    StatusBanner(
                        text = state.errorBanner,
                        isError = true,
                        onDismiss = onDismissBanners,
                    )
                }
            } else if (state.successBanner != null) {
                item {
                    StatusBanner(
                        text = state.successBanner,
                        isError = false,
                        onDismiss = onDismissBanners,
                    )
                }
            }

            // When no file loaded yet: Show sleek N5300 Smart Order preview card
            if (state.loadedPackage == null) {
                item {
                    SmartOrderPreviewCard()
                }
                item {
                    BackupReminderCard()
                }
            } else {
                // Loaded File Summary Card
                item {
                    LoadedFileSummaryCard(
                        state = state,
                        onOpenAllChannels = onOpenAllChannels,
                    )
                }

                // Step 2: Arabization, User Dictionary, AI Translate & Sort Options
                item {
                    ProcessingOptionsCard(
                        state = state,
                        onKnownArabizationToggle = onKnownArabizationToggle,
                        onAutoSpellingToggle = onAutoSpellingToggle,
                        onPhoneticFallbackToggle = onPhoneticFallbackToggle,
                        onSortModeSelect = onSortModeSelect,
                        onCustomOrderChange = onCustomOrderChange,
                        onUserDictChange = onUserDictChange,
                        onTranslateWithAiClick = onTranslateWithAiClick,
                        onApplyClick = onApplyClick,
                    )
                }

                // Unmatched custom lines notice
                if (state.unmatchedCustomLines.isNotEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "أسماء لم يُعثر عليها في الترتيب المخصص:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Text(
                                    text = state.unmatchedCustomLines.joinToString("، "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                }

                // Category Distribution Breakdown (clickable to jump to full list)
                item {
                    CategoryBreakdownCard(
                        counts = state.categoryCounts,
                        total = state.totalChannels,
                        onCategoryClick = onCategoryClick,
                    )
                }

                // Tatweel Letter Stretching Preview Card (applied only at export)
                item {
                    TatweelCard(
                        selectedLevel = state.tatweelLevel,
                        onLevelSelect = onTatweelLevelSelect,
                    )
                }

                // Step 3: Export & Share Card with editable output filename
                item {
                    ExportActionCard(
                        state = state,
                        onOutputFileNameChange = onOutputFileNameChange,
                        onExportClick = onExportClick,
                        onShareClick = onShareClick,
                    )
                }

                item {
                    BackupReminderCard()
                }
            }

            // Bottom spacing for comfortable scrolling
            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun HeroImportCard(
    state: AppUiState,
    onImportClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = EmeraldDeep,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Generated Hero Art Background
            Image(
                painter = painterResource(id = R.drawable.img_hero_tv_banner_1797648833296),
                contentDescription = "خلفية تلفزيون سامسونج N5300",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize(),
            )
            // Subtle dark scrim on right side for crisp RTL Arabic readability
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                EmeraldDeep.copy(alpha = 0.25f),
                                EmeraldDeep.copy(alpha = 0.80f),
                                EmeraldDeep.copy(alpha = 0.94f),
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF39C6AA).copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color(0xFF39C6AA).copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tv,
                                contentDescription = null,
                                tint = Color(0xFF7CF0D6),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Samsung N5300",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color(0xFF9AF7E2),
                            )
                        }
                    }

                    DeveloperCreditBadge(onDarkSurface = true)
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "معرّب قنوات سامسونج",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(
                        text = "استورد ملف القنوات (.zip) من هاتفك لتعريب جميع الأسماء وترتيبها تلقائيًا بالقائمة الكاملة دون حد أقصى.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD6E6E2),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onImportClick,
                        enabled = !state.isLoading && !state.isExporting,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("import_zip_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF39C6AA),
                            contentColor = Color(0xFF03211B),
                        ),
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF03211B),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "جاري المعالجة...",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.loadedPackage == null) {
                                    "استيراد ملف القنوات (.zip)"
                                } else {
                                    "اختيار ملف آخر"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadedFileSummaryCard(
    state: AppUiState,
    onOpenAllChannels: () -> Unit,
) {
    val pkg = state.loadedPackage ?: return
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderZip,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pkg.fileName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "تمت قراءة القائمة الكاملة بنجاح",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(
                    onClick = onOpenAllChannels,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("open_full_list_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("عرض الكل")
                }
            }

            // Stats Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatPill(
                    label = "إجمالي القنوات",
                    value = state.totalChannels.toString(),
                    accent = MaterialTheme.colorScheme.primary,
                    icon = Icons.Rounded.FormatListNumbered,
                    modifier = Modifier.weight(1f),
                )
                StatPill(
                    label = "معرّبة",
                    value = state.renamedCount.toString(),
                    accent = MaterialTheme.colorScheme.secondary,
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.weight(1f),
                )
                StatPill(
                    label = if (state.isByteSwapped) "ترميز UTF-16" else "قواعد بيانات",
                    value = if (state.isByteSwapped) "مقلوب" else state.dbCount.toString(),
                    accent = MaterialTheme.colorScheme.tertiary,
                    icon = if (state.isByteSwapped) Icons.Rounded.SwapHoriz else Icons.Rounded.Storage,
                    modifier = Modifier.weight(1f),
                )
            }

            // Databases + SRV_FAV + metadata.xml (read-only) summary
            val hasDup = pkg.databases.any { it.hasDuplicateOriginalMajors }
            val hasMeta = !pkg.metadataInfo.isEmpty
            if (state.totalFavRows > 0 || hasMeta || hasDup) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (state.totalFavRows > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "قوائم المفضلة (SRV_FAV): ${state.totalFavRows} — محفوظة كما هي",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                        if (hasMeta) {
                            val m = pkg.metadataInfo
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = buildString {
                                        append("metadata.xml (للقراءة فقط): ")
                                        val parts = buildList {
                                            if (m.seiVersion.isNotBlank()) add("SEI=${m.seiVersion}")
                                            if (m.analogCountry.isNotBlank()) add("ANALOG=${m.analogCountry}")
                                            if (m.digitalCountry.isNotBlank()) add("DIGITAL=${m.digitalCountry}")
                                        }
                                        append(parts.joinToString(" • "))
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        if (hasDup) {
                            Text(
                                text = "ملاحظة: الملف يحتوي أرقام قنوات مكررة (مثل OTA) ويتم التعامل مع كل قناة بمعرّفها الفريد srvId بأمان.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(13.dp),
        color = accent.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = accent,
                    maxLines = 1,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProcessingOptionsCard(
    state: AppUiState,
    onKnownArabizationToggle: (Boolean) -> Unit,
    onAutoSpellingToggle: (Boolean) -> Unit,
    onPhoneticFallbackToggle: (Boolean) -> Unit,
    onSortModeSelect: (SortMode) -> Unit,
    onCustomOrderChange: (String) -> Unit,
    onUserDictChange: (String) -> Unit,
    onTranslateWithAiClick: () -> Unit,
    onApplyClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "إعدادات التعريب والترتيب",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            // Toggle 1: Known Channels Dictionary
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onKnownArabizationToggle(!state.enableKnownArabization) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "تعريب أسماء القنوات المشهورة تلقائيًا",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "قاموس الأسماء المعروفة بإملاء عربي صحيح",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = state.enableKnownArabization,
                        onCheckedChange = onKnownArabizationToggle,
                        modifier = Modifier.testTag("arabize_switch"),
                    )
                }
            }

            // Toggle 2: Strict Dictionary Auto Spelling (NO phonetic guessing by default)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onAutoSpellingToggle(!state.enableAutoSpelling) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "تعريب الكلمات من القاموس فقط (بدون تخمين)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "أي قناة فيها كلمة مش معروفة تفضل بالإنجليزي وتضاف في «قاموس كلماتك» لتكملها صح",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = state.enableAutoSpelling,
                        onCheckedChange = onAutoSpellingToggle,
                        modifier = Modifier.testTag("auto_spelling_switch"),
                    )
                }
            }

            // Toggle 3: Optional Phonetic Fallback (OFF by default with warning)
            AnimatedVisibility(visible = state.enableAutoSpelling) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPhoneticFallbackToggle(!state.allowPhoneticFallback) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (state.allowPhoneticFallback) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    },
                    border = if (state.allowPhoneticFallback) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                    } else null,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "نطق تقريبي للكلمات المجهولة (اختياري)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "مغلق افتراضيًا: قد ينتج إملاء غير دقيق للأسماء غير الموجودة في القاموس",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.allowPhoneticFallback) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = state.allowPhoneticFallback,
                            onCheckedChange = onPhoneticFallbackToggle,
                            modifier = Modifier.testTag("phonetic_fallback_switch"),
                        )
                    }
                }
            }

            // Sort Mode options
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "نظام الترتيب وإعادة الترقيم:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                SortMode.entries.forEach { mode ->
                    val selected = state.sortMode == mode
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSortModeSelect(mode) }
                            .testTag("sort_mode_${mode.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onSortModeSelect(mode) },
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = mode.titleAr,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = mode.subtitleAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (mode == SortMode.SMART_N5300 && selected) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    PrimaryOrderSequenceStrip()
                                }
                            }
                        }
                    }
                }
            }

            // Custom order textarea
            AnimatedVisibility(
                visible = state.sortMode == SortMode.CUSTOM,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                OutlinedTextField(
                    value = state.customOrderText,
                    onValueChange = onCustomOrderChange,
                    label = { Text("اكتب كل قناة في سطر (اسم عربي / إنجليزي / رقم)") },
                    placeholder = {
                        Text("المجد للقران\nالحياة دراما\nروتانا سينما\nMBC 2\nالجزيرة\n205")
                    },
                    minLines = 5,
                    maxLines = 9,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_order_input"),
                )
            }

            // User Dictionary ("قاموس كلماتك") textarea
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Book,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "قاموس كلماتك (كلمة=الإملاء الصح)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (state.remainingUnknownWords > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "${state.remainingUnknownWords} مجهولة",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = state.userDictText,
                    onValueChange = onUserDictChange,
                    placeholder = {
                        Text("مثال:\nmyword=كلمتي\nmy channel=قناتي المفضلة")
                    },
                    minLines = 3,
                    maxLines = 7,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_dict_textarea"),
                )
                Text(
                    text = "بعد الضغط على «طبّق»، بتنزل الكلمات غير المعروفة تلقائيًا كسطور word= علشان تكملها وتضغط «طبّق» تاني.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Button(
                onClick = onApplyClick,
                enabled = !state.isLoading && !state.isExporting && !state.isAiTranslating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("apply_processing_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "طبّق التعريب والترتيب",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }

            // Optional Gemini AI batch translation button
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = onTranslateWithAiClick,
                        enabled = !state.isAiTranslating && !state.isLoading && !state.isExporting && state.remainingUntranslatedCount > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_translate_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        if (state.isAiTranslating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(state.aiProgressText.ifBlank { "بتترجم مجانًا..." })
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ترجم الباقي مجانًا من النت (${state.remainingUntranslatedCount})")
                        }
                    }
                    Text(
                        text = "بدون API وبدون Firebase — يبعت أسماء القنوات فقط (نص عادي، مش ملف القنوات) لخدمة ترجمة مجانية. مش بيغيّر الأسماء اللي عدّلتها أو الموجودة في القاموس، ويفضّل مراجعة النتيجة قبل الحفظ.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartOrderPreviewCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "ترتيب القنوات المجهّز لسامسونج N5300",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "بمجرد استيراد الملف والضغط على تطبيق، تُرتّب القنوات تلقائيًا بهذا التسلسل ثم باقي القنوات والقنوات التجريبية في الآخر:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val primaryCats = ChannelCategory.entries.filter { it.isPrimarySequence }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                primaryCats.forEachIndexed { idx, cat ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cat.accentColor.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, cat.accentColor.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(cat.accentColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color.White,
                                )
                            }
                            Icon(
                                imageVector = categoryIcon(cat),
                                contentDescription = cat.arabicLabel,
                                tint = cat.accentColor,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = cat.arabicLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
            Text(
                text = "يليها تلقائيًا: عامة ← أطفال ← موسيقى ← أخرى ← تجريبية (في الآخر).",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PrimaryOrderSequenceStrip() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ChannelCategory.entries.filter { it.isPrimarySequence }.forEachIndexed { idx, cat ->
            Surface(
                shape = RoundedCornerShape(50),
                color = cat.accentColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, cat.accentColor.copy(alpha = 0.35f)),
            ) {
                Text(
                    text = "${idx + 1}. ${cat.shortLabel}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = cat.accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryBreakdownCard(
    counts: Map<ChannelCategory, Int>,
    total: Int,
    onCategoryClick: (ChannelCategory) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "توزيع القنوات حسب النوع",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "$total قناة",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = "اضغط على أي قسم لفتح قنواته مباشرة والتعديل عليها:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChannelCategory.entries.forEach { cat ->
                    val count = counts[cat] ?: 0
                    if (count > 0) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onCategoryClick(cat) }
                                .testTag("cat_chip_${cat.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = cat.accentColor.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, cat.accentColor.copy(alpha = 0.3f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = categoryIcon(cat),
                                    contentDescription = cat.arabicLabel,
                                    tint = cat.accentColor,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = cat.arabicLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = cat.accentColor,
                                ) {
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TatweelCard(
    selectedLevel: TatweelLevel,
    onLevelSelect: (TatweelLevel) -> Unit,
) {
    val preview = TatweelStretcher.stretch("الجزيرة مباشر", selectedLevel.level)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.TextFields,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Column {
                    Text(
                        text = "تكبير وتمديد عرض الخط (تطويل الحروف)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "يُطبّق عند التصدير فقط — لا يغيّر نوع أو حجم أو لون خط التلفزيون",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TatweelLevel.entries.forEachIndexed { idx, level ->
                    SegmentedButton(
                        selected = selectedLevel == level,
                        onClick = { onLevelSelect(level) },
                        shape = SegmentedButtonDefaults.itemShape(idx, TatweelLevel.entries.size),
                        modifier = Modifier.testTag("tatweel_level_${level.level}"),
                    ) {
                        Text(level.labelAr, maxLines = 1, fontSize = 11.sp)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "معاينة مباشرة:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            if (selectedLevel != TatweelLevel.NONE) {
                Text(
                    text = "تنبيه: مدّ الحروف (ـ) قد يؤثر على البحث الصوتي أو يقصّ الأسماء الطويلة على شاشة التلفزيون.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun ExportActionCard(
    state: AppUiState,
    onOutputFileNameChange: (String) -> Unit,
    onExportClick: () -> Unit,
    onShareClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Column {
                    Text(
                        text = "جاهز للتصدير إلى فلاشة USB",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "يتم التحقق من كل قناة وSRV_FAV قبل الحفظ لمنع أي ملف 0 بايت.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Editable output filename (forced .zip) + cross-firmware warning
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = state.outputFileName,
                        onValueChange = onOutputFileNameChange,
                        label = { Text("اسم ملف التصدير (.zip)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("output_filename_input"),
                    )
                }
                Text(
                    text = "سيُحفظ باسم: ${state.normalizedOutputFileName} — لو التلفزيون رفض الملف، صدّر القائمة من نفس التلفزيون وعدّلها ثم استوردها له (اختلاف رقم السوفتوير مثل 1290 و1400 يمنع القبول).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onExportClick,
                    enabled = !state.isExporting && !state.isLoading && !state.isAiTranslating,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("export_zip_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (state.isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حفظ الملف")
                }

                OutlinedButton(
                    onClick = onShareClick,
                    enabled = !state.isExporting && !state.isLoading && !state.isAiTranslating,
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("share_zip_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مشاركة")
                }
            }
        }
    }
}

@Composable
private fun BackupReminderCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = "تنبيه مهم: صدّر الملف دائمًا من نفس التلفزيون واستورده لنفس التلفزيون، واحتفظ بنسخة احتياطية من الملف الأصلي. لا نضمن قبول كل إصدارات سامسونج للملف المعدّل.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
