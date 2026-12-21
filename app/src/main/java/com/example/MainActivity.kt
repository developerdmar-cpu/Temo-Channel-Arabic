package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppWallpaper
import com.example.data.ThemeMode
import com.example.ui.ChannelsScreen
import com.example.ui.EditChannelBottomSheet
import com.example.ui.GuideScreen
import com.example.ui.HomeScreen
import com.example.ui.theme.SamsungN5300Theme
import com.example.viewmodel.AppTab
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiEvent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SamsungN5300App()
        }
    }
}

private data class NavItem(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

private val NAV_ITEMS = listOf(
    NavItem(AppTab.HOME, "الرئيسية", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavItem(AppTab.CHANNELS, "القنوات", Icons.Rounded.LiveTv, Icons.Outlined.LiveTv, "nav_channels"),
    NavItem(AppTab.GUIDE, "الإعدادات", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_guide"),
)

@Composable
private fun SamsungN5300App(
    viewModel: MainViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val useDarkTheme = when (state.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val openZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importZip(uri)
        }
    }

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.writePendingExportToUri(uri)
        } else {
            viewModel.clearPendingExport()
        }
    }

    val triggerImport = {
        openZipLauncher.launch(
            arrayOf(
                "application/zip",
                "application/x-zip-compressed",
                "application/octet-stream",
                "*/*",
            )
        )
    }

    // Generate & verify ZIP bytes FIRST before launching CreateDocument so a 0-byte file is NEVER created!
    val triggerExport = {
        viewModel.prepareExportForSave()
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.text)
                }

                is UiEvent.LaunchSaveDocument -> {
                    createZipLauncher.launch(event.suggestedFileName)
                }

                is UiEvent.ShareZipReady -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/zip"
                        putExtra(Intent.EXTRA_STREAM, event.uri)
                        putExtra(Intent.EXTRA_SUBJECT, event.fileName)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(shareIntent, "مشاركة ملف قنوات سامسونج")
                    context.startActivity(chooser)
                }
            }
        }
    }

    BackHandler(enabled = state.selectionMode || state.activeTab != AppTab.HOME) {
        if (state.selectionMode) {
            viewModel.exitSelectionMode()
        } else {
            viewModel.selectTab(AppTab.HOME)
        }
    }

    SamsungN5300Theme(
        darkTheme = useDarkTheme,
        accentPalette = state.accentPalette,
    ) {
        val wallpaperRes = when (state.wallpaper) {
            AppWallpaper.EMERALD_WAVE -> R.drawable.bg_emerald_wave_1797814328483
            AppWallpaper.AURORA_SAPPHIRE -> R.drawable.bg_aurora_sapphire_1797814328977
            AppWallpaper.COSMIC_VIOLET -> R.drawable.bg_cosmic_violet_1797814328799
            AppWallpaper.AMBER_SILK -> R.drawable.bg_amber_desert_1797814329610
            AppWallpaper.GLACIER_MINT -> R.drawable.bg_glacier_mint_1797814329374
            AppWallpaper.CLASSIC_TV -> R.drawable.img_hero_tv_banner_1797648833296
            AppWallpaper.NONE -> null
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp

            // Glass UI 2026 Background Layer + Calibrated Readability Scrim
            if (wallpaperRes != null) {
                Image(
                    painter = painterResource(id = wallpaperRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (useDarkTheme) {
                                Color(0xFF060B0D).copy(alpha = 0.58f)
                            } else {
                                Color(0xFFF3F5F4).copy(alpha = 0.80f)
                            }
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = if (useDarkTheme) {
                                    listOf(
                                        Color(0xFF080F12),
                                        Color(0xFF0C1718),
                                        Color(0xFF070C0E),
                                    )
                                } else {
                                    listOf(
                                        Color(0xFFF6F7F5),
                                        Color(0xFFECEFE9),
                                        Color(0xFFF2F4F2),
                                    )
                                }
                            )
                        )
                )
            }

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                            tonalElevation = 0.dp,
                        ) {
                            NAV_ITEMS.forEach { item ->
                                val selected = state.activeTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    modifier = Modifier.testTag(item.tag),
                                    icon = {
                                        NavTabIcon(
                                            item = item,
                                            selected = selected,
                                            channelCount = state.totalChannels,
                                        )
                                    },
                                    label = { Text(item.label) },
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (isWideScreen) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            NAV_ITEMS.forEach { item ->
                                val selected = state.activeTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    modifier = Modifier.testTag(item.tag),
                                    icon = {
                                        NavTabIcon(
                                            item = item,
                                            selected = selected,
                                            channelCount = state.totalChannels,
                                        )
                                    },
                                    label = { Text(item.label) },
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (state.activeTab) {
                            AppTab.HOME -> HomeScreen(
                                state = state,
                                onImportClick = triggerImport,
                                onKnownArabizationToggle = viewModel::setKnownArabization,
                                onAutoSpellingToggle = viewModel::setAutoSpelling,
                                onPhoneticFallbackToggle = viewModel::setPhoneticFallback,
                                onSortModeSelect = viewModel::setSortMode,
                                onCustomOrderChange = viewModel::setCustomOrderText,
                                onTatweelLevelSelect = viewModel::setTatweelLevel,
                                onUserDictChange = viewModel::setUserDictText,
                                onOutputFileNameChange = viewModel::setOutputFileName,
                                onTranslateWithAiClick = viewModel::translateRemainingWithAi,
                                onApplyClick = { viewModel.applyProcessing(navigateToChannels = true) },
                                onExportClick = triggerExport,
                                onShareClick = viewModel::shareExportedZip,
                                onCategoryClick = { cat -> viewModel.jumpToCategory(cat) },
                                onOpenAllChannels = { viewModel.jumpToCategory(null) },
                                onDismissBanners = viewModel::dismissBanners,
                            )

                            AppTab.CHANNELS -> ChannelsScreen(
                                state = state,
                                onSearchChange = viewModel::setSearchQuery,
                                onCategorySelect = viewModel::setSelectedCategory,
                                onOnlyModifiedToggle = viewModel::setOnlyModified,
                                onEditChannel = viewModel::startEditing,
                                onQuickMoveUp = { id -> viewModel.moveChannel(id, -1) },
                                onToggleSelectionMode = viewModel::toggleSelectionMode,
                                onExitSelectionMode = viewModel::exitSelectionMode,
                                onEnterSelectionWithChannel = viewModel::enterSelectionWithChannel,
                                onToggleChannelSelected = viewModel::toggleChannelSelected,
                                onSelectAllFiltered = viewModel::selectAllFiltered,
                                onMoveSelectedToPosition = viewModel::moveSelectedToPosition,
                                onShiftSelected = viewModel::shiftSelected,
                                onAssignCategoryToSelected = viewModel::assignCategoryToSelected,
                                onTranslateWithAiClick = viewModel::translateRemainingWithAi,
                                onImportClick = triggerImport,
                                onExportClick = triggerExport,
                                onShareClick = viewModel::shareExportedZip,
                            )

                            AppTab.GUIDE -> GuideScreen(
                                state = state,
                                onThemeModeSelect = viewModel::setThemeMode,
                                onAccentPaletteSelect = viewModel::setAccentPalette,
                                onWallpaperSelect = viewModel::setWallpaper,
                                onAllowMachineFallbackToggle = viewModel::setAllowMachineFallback,
                                onUserDictChange = viewModel::setUserDictText,
                                onRunSelfTests = viewModel::runSelfTests,
                            )
                        }
                    }
                }
            }

            // Channel Edit Modal Bottom Sheet
            state.editingChannel?.let { editing ->
                EditChannelBottomSheet(
                    channel = editing,
                    totalChannels = state.totalChannels,
                    onDismiss = viewModel::stopEditing,
                    onSave = { newName, newCat ->
                        viewModel.updateChannel(editing.id, newName, newCat)
                    },
                    onResetName = {
                        viewModel.resetChannelName(editing.id)
                    },
                    onMoveUp = {
                        viewModel.moveChannel(editing.id, -1)
                    },
                    onMoveDown = {
                        viewModel.moveChannel(editing.id, +1)
                    },
                    onMoveToPosition = { pos ->
                        viewModel.moveChannelToPosition(editing.id, pos)
                    },
                )
            }
        }
    }
}

@Composable
private fun NavTabIcon(
    item: NavItem,
    selected: Boolean,
    channelCount: Int,
) {
    if (item.tab == AppTab.CHANNELS && channelCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Text(
                        text = if (channelCount > 999) "${channelCount / 1000}k+" else channelCount.toString()
                    )
                }
            }
        ) {
            Icon(
                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                contentDescription = item.label,
            )
        }
    } else {
        Icon(
            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
            contentDescription = item.label,
        )
    }
}
