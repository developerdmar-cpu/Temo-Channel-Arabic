package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TvOff
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ChannelCategory
import com.example.data.ChannelEntry
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.AppUiState

@Composable
fun ChannelsScreen(
    state: AppUiState,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (ChannelCategory?) -> Unit,
    onOnlyModifiedToggle: (Boolean) -> Unit,
    onEditChannel: (ChannelEntry) -> Unit,
    onQuickMoveUp: (String) -> Unit,
    onToggleSelectionMode: () -> Unit,
    onExitSelectionMode: () -> Unit,
    onEnterSelectionWithChannel: (String) -> Unit,
    onToggleChannelSelected: (String) -> Unit,
    onSelectAllFiltered: (List<String>) -> Unit,
    onMoveSelectedToPosition: (Int) -> Unit,
    onShiftSelected: (Int) -> Unit,
    onAssignCategoryToSelected: (ChannelCategory) -> Unit,
    onTranslateWithAiClick: () -> Unit,
    onImportClick: () -> Unit,
    onExportClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMoveDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }

    if (state.loadedPackage == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.widthIn(max = 360.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(76.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.TvOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
                Text(
                    text = "لا توجد قنوات محمّلة بعد",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "استورد ملف القنوات (.zip) من هاتفك ليتم عرض القائمة الكاملة هنا مهما كان عدد القنوات.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onImportClick,
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("empty_import_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("استيراد ملف القنوات (.zip)")
                }
            }
        }
        return
    }

    val filteredChannels by remember(
        state.channels,
        state.searchQuery,
        state.selectedCategory,
        state.onlyModified,
    ) {
        derivedStateOf {
            val q = state.searchQuery.trim().lowercase()
            state.channels
                .filter { ch ->
                    val matchesCat = state.selectedCategory == null || ch.category == state.selectedCategory
                    val matchesMod = !state.onlyModified || ch.isRenamed
                    val matchesQuery = q.isEmpty() ||
                        ch.arabicName.lowercase().contains(q) ||
                        ch.englishName.lowercase().contains(q) ||
                        ch.oldMajor.toString().contains(q) ||
                        ch.newMajor.toString().contains(q)
                    matchesCat && matchesMod && matchesQuery
                }
                .sortedWith(compareBy<ChannelEntry>({ it.dbIndex }, { it.newMajor }, { it.srvIdText }))
        }
    }

    val categoryCounts = state.categoryCounts
    val showDbName = state.dbCount > 1
    val listState = rememberLazyListState()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
        ) {
            // Sticky Header Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "القائمة الكاملة للقنوات",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "معروض ${filteredChannels.size} من أصل ${state.totalChannels} قناة • اضغط مطولاً للتحديد بالجملة",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onToggleSelectionMode,
                            modifier = Modifier.testTag("toggle_selection_mode_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Checklist,
                                contentDescription = "تحديد ونقل قنوات متعددة",
                                tint = if (state.selectionMode) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        IconButton(
                            onClick = onShareClick,
                            enabled = !state.isExporting,
                            modifier = Modifier.testTag("channels_share_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "مشاركة الملف",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            IconButton(
                                onClick = onExportClick,
                                enabled = !state.isExporting,
                                modifier = Modifier.testTag("channels_export_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "حفظ الملف الجديد",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                }

                // Multi-Select Bulk Action Bar
                AnimatedVisibility(
                    visible = state.selectionMode,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "المحدد: ${state.selectedChannelIds.size} قناة",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { onSelectAllFiltered(filteredChannels.map { it.id }) },
                                        modifier = Modifier.testTag("select_all_filtered_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SelectAll,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("تحديد المعروض")
                                    }
                                    IconButton(
                                        onClick = onExitSelectionMode,
                                        modifier = Modifier.testTag("exit_selection_mode_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "إنهاء التحديد",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = { onMoveSelectedToPosition(1) },
                                    enabled = state.selectedChannelIds.isNotEmpty(),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("bulk_move_top_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Rounded.VerticalAlignTop, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("للأول")
                                }
                                FilledTonalButton(
                                    onClick = { showMoveDialog = true },
                                    enabled = state.selectedChannelIds.isNotEmpty(),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("bulk_move_dialog_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("لرقم...")
                                }
                                FilledTonalButton(
                                    onClick = { onShiftSelected(-1) },
                                    enabled = state.selectedChannelIds.isNotEmpty(),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("bulk_shift_up_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("تقديم")
                                }
                                FilledTonalButton(
                                    onClick = { onShiftSelected(+1) },
                                    enabled = state.selectedChannelIds.isNotEmpty(),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("bulk_shift_down_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("تأخير")
                                }
                                FilledTonalButton(
                                    onClick = { showCategoryDialog = true },
                                    enabled = state.selectedChannelIds.isNotEmpty(),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("bulk_category_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Rounded.Category, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("القسم")
                                }
                            }
                        }
                    }
                }

                // Search bar
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("ابحث بالاسم العربي أو الإنجليزي أو الرقم...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "مسح البحث",
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("channel_search_input"),
                )

                // Horizontal Category Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = state.selectedCategory == null,
                        onClick = { onCategorySelect(null) },
                        label = { Text("الكل (${state.totalChannels})") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier.testTag("filter_all_chip"),
                    )

                    FilterChip(
                        selected = state.onlyModified,
                        onClick = { onOnlyModifiedToggle(!state.onlyModified) },
                        label = { Text("المعرّبة (${state.renamedCount})") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        modifier = Modifier.testTag("filter_modified_chip"),
                    )

                    ChannelCategory.entries.forEach { cat ->
                        val count = categoryCounts[cat] ?: 0
                        if (count > 0) {
                            FilterChip(
                                selected = state.selectedCategory == cat,
                                onClick = {
                                    onCategorySelect(if (state.selectedCategory == cat) null else cat)
                                },
                                label = { Text("${cat.arabicLabel} ($count)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryIcon(cat),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = cat.accentColor.copy(alpha = 0.2f),
                                    selectedLabelColor = cat.accentColor,
                                    selectedLeadingIconColor = cat.accentColor,
                                ),
                            )
                        }
                    }
                }

                // Quick AI Translate Bar when untranslated channels remain
                AnimatedVisibility(
                    visible = state.isAiTranslating || state.remainingUntranslatedCount > 0,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (state.isAiTranslating) {
                                    state.aiProgressText.ifBlank { "جاري الترجمة المجانية من النت..." }
                                } else {
                                    "باقي ${state.remainingUntranslatedCount} قناة غير معرّبة"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onTranslateWithAiClick,
                                enabled = !state.isAiTranslating && !state.isLoading && !state.isExporting,
                                modifier = Modifier.testTag("channels_ai_translate_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (state.isAiTranslating) "جاري..." else "ترجم مجانًا")
                            }
                        }
                    }
                }
            }

            // Full Uncapped Channel List
            if (filteredChannels.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.padding(24.dp),
                    ) {
                        Text(
                            text = "لا توجد قنوات تطابق البحث أو التصفية الحالية.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("channels_lazy_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    items(
                        items = filteredChannels,
                        key = { it.id },
                    ) { channel ->
                        ChannelRowCard(
                            channel = channel,
                            showDbName = showDbName,
                            selectionMode = state.selectionMode,
                            isSelected = channel.id in state.selectedChannelIds,
                            onEditClick = { onEditChannel(channel) },
                            onToggleSelect = { onToggleChannelSelected(channel.id) },
                            onLongPress = { onEnterSelectionWithChannel(channel.id) },
                            onQuickMoveUp = { onQuickMoveUp(channel.id) },
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    if (showMoveDialog) {
        MoveToPositionDialog(
            selectedCount = state.selectedChannelIds.size,
            totalChannels = state.totalChannels,
            onDismiss = { showMoveDialog = false },
            onConfirm = { pos ->
                showMoveDialog = false
                onMoveSelectedToPosition(pos)
            },
        )
    }

    if (showCategoryDialog) {
        BulkCategoryDialog(
            selectedCount = state.selectedChannelIds.size,
            onDismiss = { showCategoryDialog = false },
            onSelectCategory = { cat ->
                showCategoryDialog = false
                onAssignCategoryToSelected(cat)
            },
        )
    }
}
