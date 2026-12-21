package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccentPalette
import com.example.data.AppWallpaper
import com.example.data.ChannelArabizer
import com.example.data.ChannelCategory
import com.example.data.ChannelEntry
import com.example.data.FreeOnlineTranslator
import com.example.data.LoadedPackage
import com.example.data.SamsungZipRepository
import com.example.data.SelfTestCase
import com.example.data.SelfTestRunner
import com.example.data.SortMode
import com.example.data.TatweelLevel
import com.example.data.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"
private const val AI_BATCH_SIZE = 12

enum class AppTab { HOME, CHANNELS, GUIDE }

data class AppUiState(
    val activeTab: AppTab = AppTab.HOME,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPalette: AccentPalette = AccentPalette.EMERALD,
    val wallpaper: AppWallpaper = AppWallpaper.EMERALD_WAVE,
    val allowMachineFallback: Boolean = false,
    val isLoading: Boolean = false,
    val loadingMessage: String = "",
    val loadedPackage: LoadedPackage? = null,
    val channels: List<ChannelEntry> = emptyList(),
    val enableKnownArabization: Boolean = true,
    val enableAutoSpelling: Boolean = true,
    val allowPhoneticFallback: Boolean = false,
    val sortMode: SortMode = SortMode.SMART_N5300,
    val customOrderText: String = "",
    val tatweelLevel: TatweelLevel = TatweelLevel.NONE,
    val outputFileName: String = "",
    val userDictText: String = "",
    val remainingUnknownWords: Int = 0,
    val hasAppliedProcessing: Boolean = false,
    val lastArabizedCount: Int = 0,
    val lastKnownCount: Int = 0,
    val lastAutoCount: Int = 0,
    val unmatchedCustomLines: List<String> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: ChannelCategory? = null,
    val onlyModified: Boolean = false,
    val editingChannel: ChannelEntry? = null,
    val selectionMode: Boolean = false,
    val selectedChannelIds: Set<String> = emptySet(),
    val isAiTranslating: Boolean = false,
    val aiProgressText: String = "",
    val aiTranslatedCount: Int = 0,
    val selfTestResults: List<SelfTestCase> = emptyList(),
    val errorBanner: String? = null,
    val successBanner: String? = null,
    val isExporting: Boolean = false,
) {
    val totalChannels: Int get() = channels.size
    val renamedCount: Int get() = channels.count { it.isRenamed }
    val dbCount: Int get() = loadedPackage?.databases?.size ?: 0
    val isByteSwapped: Boolean get() = loadedPackage?.databases?.any { it.isByteSwapped } == true
    val totalFavRows: Int get() = loadedPackage?.totalFavRows ?: 0

    val categoryCounts: Map<ChannelCategory, Int>
        get() = channels.groupingBy { it.category }.eachCount()

    val remainingUntranslatedCount: Int
        get() = channels.count {
            !it.isManualName &&
                it.arabicName == it.englishName &&
                !ChannelArabizer.shouldSkipName(it.englishName)
        }

    val normalizedOutputFileName: String
        get() {
            val base = outputFileName.trim().ifEmpty {
                loadedPackage?.fileName ?: "Channel_list_Samsung.zip"
            }
            return if (base.lowercase().endsWith(".zip")) base else "$base.zip"
        }
}

sealed interface UiEvent {
    data class ShowMessage(val text: String, val isError: Boolean = false) : UiEvent
    data class LaunchSaveDocument(val suggestedFileName: String) : UiEvent
    data class ShareZipReady(val uri: Uri, val fileName: String) : UiEvent
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = SamsungZipRepository(application)
    private val onlineTranslator = FreeOnlineTranslator()

    // Pre-verified ZIP bytes held until SAF save completes (impossible to produce 0-byte files!)
    private var pendingExportBytes: ByteArray? = null

    private val _uiState = MutableStateFlow(
        AppUiState(
            themeMode = repo.loadThemeMode(),
            accentPalette = repo.loadAccentPalette(),
            wallpaper = repo.loadWallpaper(),
            allowMachineFallback = repo.loadAllowMachineFallback(),
            userDictText = repo.loadUserDictText(),
        )
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun jumpToCategory(category: ChannelCategory?) {
        _uiState.update {
            it.copy(
                selectedCategory = category,
                activeTab = AppTab.CHANNELS,
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        repo.saveThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setAccentPalette(palette: AccentPalette) {
        repo.saveAccentPalette(palette)
        _uiState.update { it.copy(accentPalette = palette) }
    }

    fun setWallpaper(wallpaper: AppWallpaper) {
        repo.saveWallpaper(wallpaper)
        _uiState.update { it.copy(wallpaper = wallpaper) }
    }

    fun setAllowMachineFallback(enabled: Boolean) {
        repo.saveAllowMachineFallback(enabled)
        _uiState.update { it.copy(allowMachineFallback = enabled) }
    }

    fun setKnownArabization(enabled: Boolean) {
        _uiState.update { it.copy(enableKnownArabization = enabled) }
    }

    fun setAutoSpelling(enabled: Boolean) {
        _uiState.update { it.copy(enableAutoSpelling = enabled) }
    }

    fun setPhoneticFallback(enabled: Boolean) {
        _uiState.update { it.copy(allowPhoneticFallback = enabled) }
    }

    fun setSortMode(mode: SortMode) {
        _uiState.update { it.copy(sortMode = mode) }
    }

    fun setCustomOrderText(text: String) {
        _uiState.update { it.copy(customOrderText = text) }
    }

    fun setTatweelLevel(level: TatweelLevel) {
        pendingExportBytes = null
        _uiState.update { it.copy(tatweelLevel = level) }
    }

    fun setOutputFileName(name: String) {
        _uiState.update { it.copy(outputFileName = name) }
    }

    fun setUserDictText(text: String) {
        repo.saveUserDictText(text)
        _uiState.update { it.copy(userDictText = text) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setSelectedCategory(category: ChannelCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setOnlyModified(only: Boolean) {
        _uiState.update { it.copy(onlyModified = only) }
    }

    fun dismissBanners() {
        _uiState.update { it.copy(errorBanner = null, successBanner = null) }
    }

    fun runSelfTests() {
        _uiState.update { it.copy(selfTestResults = SelfTestRunner.runAll()) }
    }

    fun importZip(uri: Uri) {
        viewModelScope.launch {
            pendingExportBytes = null
            _uiState.update {
                it.copy(
                    isLoading = true,
                    loadingMessage = "جاري قراءة ملف قنوات سامسونج...",
                    errorBanner = null,
                    successBanner = null,
                    selectionMode = false,
                    selectedChannelIds = emptySet(),
                )
            }
            try {
                val pkg = repo.loadPackage(uri)
                val dbSummary = pkg.databases.joinToString(" + ") { "${it.entryPath.substringAfterLast('/')}: ${it.channelCount}" }
                val favNote = if (pkg.totalFavRows > 0) " • المفضلة: ${pkg.totalFavRows}" else ""
                val msg = "تمت قراءة ${pkg.channels.size} قناة ($dbSummary)$favNote."
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadingMessage = "",
                        loadedPackage = pkg,
                        channels = pkg.channels,
                        outputFileName = pkg.fileName,
                        hasAppliedProcessing = false,
                        lastArabizedCount = 0,
                        lastKnownCount = 0,
                        lastAutoCount = 0,
                        remainingUnknownWords = 0,
                        aiTranslatedCount = 0,
                        unmatchedCustomLines = emptyList(),
                        searchQuery = "",
                        selectedCategory = null,
                        onlyModified = false,
                        successBanner = msg,
                    )
                }
            } catch (e: Exception) {
                val msg = e.message ?: "تعذرت قراءة ملف القنوات."
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadingMessage = "",
                        errorBanner = msg,
                    )
                }
                _events.emit(UiEvent.ShowMessage(msg, isError = true))
            }
        }
    }

    fun applyProcessing(navigateToChannels: Boolean = true) {
        val state = _uiState.value
        if (state.channels.isEmpty()) return

        viewModelScope.launch {
            pendingExportBytes = null
            _uiState.update {
                it.copy(
                    isLoading = true,
                    loadingMessage = "جاري تعريب وترتيب ${state.channels.size} قناة...",
                    errorBanner = null,
                    selectionMode = false,
                    selectedChannelIds = emptySet(),
                )
            }
            val userDictMap = ChannelArabizer.parseUserDictionaryText(state.userDictText)
            val result = ChannelArabizer.processChannels(
                channels = state.channels,
                enableKnownArabization = state.enableKnownArabization,
                enableAutoSpelling = state.enableAutoSpelling,
                allowPhoneticFallback = state.allowPhoneticFallback,
                sortMode = state.sortMode,
                customOrderText = state.customOrderText,
                userDictMap = userDictMap,
            )

            // Append top 60 unknown words as `word=` lines so user can complete them accurately
            val updatedDictText = if (state.enableAutoSpelling && !state.allowPhoneticFallback) {
                ChannelArabizer.mergeUnknownWordsIntoDictText(
                    currentText = state.userDictText,
                    unknownCounts = result.unknownWordCounts,
                    limit = 60,
                )
            } else {
                state.userDictText
            }
            repo.saveUserDictText(updatedDictText)

            val totalRenamed = result.channels.count { it.isRenamed }
            val msg = buildString {
                append("اتعرّب ${result.newlyArabizedCount} قناة جديدة ")
                append("(مشهورة: ${result.knownMatchedCount}، إملاء تلقائي: ${result.autoMatchedCount}، إجمالي: $totalRenamed)")
                if (result.unknownWordCounts.isNotEmpty()) {
                    append(" • باقي ${result.unknownWordCounts.size} كلمة غير معروفة أضفناها في قاموس كلماتك.")
                } else {
                    append(".")
                }
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    loadingMessage = "",
                    channels = result.channels,
                    userDictText = updatedDictText,
                    remainingUnknownWords = result.unknownWordCounts.size,
                    hasAppliedProcessing = true,
                    lastArabizedCount = result.newlyArabizedCount,
                    lastKnownCount = result.knownMatchedCount,
                    lastAutoCount = result.autoMatchedCount,
                    unmatchedCustomLines = result.unmatchedCustomLines,
                    successBanner = msg,
                    activeTab = if (navigateToChannels) AppTab.CHANNELS else it.activeTab,
                )
            }
            _events.emit(UiEvent.ShowMessage(msg))
        }
    }

    /**
     * Optional AI batch translation sending ONLY plain-text remaining channel names (never files).
     * Never overwrites manual edits or dictionary-translated names.
     */
    fun translateRemainingWithAi() {
        val state = _uiState.value
        if (state.isAiTranslating || state.channels.isEmpty()) return

        val remainingUniqueNames = state.channels
            .filter {
                !it.isManualName &&
                    !it.matchedKnownDict &&
                    it.arabicName == it.englishName &&
                    !ChannelArabizer.shouldSkipName(it.englishName)
            }
            .map { it.englishName }
            .distinct()

        if (remainingUniqueNames.isEmpty()) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowMessage("كل القنوات القابلة للترجمة متعربة بالفعل."))
            }
            return
        }

        viewModelScope.launch {
            pendingExportBytes = null
            val total = remainingUniqueNames.size
            val allowFallback = _uiState.value.allowMachineFallback
            var processed = 0
            var accepted = 0
            var trustedTotal = 0
            var fallbackTotal = 0
            var batchError: String? = null

            _uiState.update {
                it.copy(
                    isAiTranslating = true,
                    aiProgressText = "جاري البحث الموثوق 0 من $total...",
                    errorBanner = null,
                )
            }

            try {
                for (batch in remainingUniqueNames.chunked(AI_BATCH_SIZE)) {
                    val detailed = try {
                        onlineTranslator.translateBatchDetailed(batch, allowMachineFallback = allowFallback)
                    } catch (e: TimeoutCancellationException) {
                        batchError = "انتهت مهلة الاتصال بمصادر ويكيبيديا / ويكي بيانات — تم حفظ النتائج التي وصلت."
                        Log.e(TAG, "Trusted lookup batch timed out", e)
                        break
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        batchError = "توقف البحث الموثوق: ${e.localizedMessage ?: "خطأ في الاتصال"} — تم الاحتفاظ بما تم جلبه."
                        Log.e(TAG, "Trusted lookup batch failed", e)
                        break
                    }

                    processed += batch.size
                    val map = detailed.results
                    trustedTotal += detailed.trustedCount
                    fallbackTotal += detailed.fallbackCount

                    if (map.isNotEmpty()) {
                        _uiState.update { cur ->
                            val updated = cur.channels.map { ch ->
                                val tr = map[ch.englishName]
                                if (tr != null && !ch.isManualName && !ch.matchedKnownDict && ch.arabicName == ch.englishName) {
                                    accepted++
                                    val newCat = if (ch.isManualCategory) ch.category else ChannelArabizer.classify(ch.englishName, tr)
                                    ch.copy(
                                        arabicName = tr,
                                        isAiTranslated = true,
                                        category = newCat,
                                    )
                                } else ch
                            }
                            cur.copy(
                                channels = updated,
                                aiTranslatedCount = cur.aiTranslatedCount + map.size,
                                aiProgressText = "جاري البحث الموثوق $processed من $total...",
                            )
                        }
                    } else {
                        _uiState.update { it.copy(aiProgressText = "جاري البحث الموثوق $processed من $total...") }
                    }
                }
            } finally {
                val summary = when {
                    batchError != null -> batchError!!
                    accepted == 0 -> "لم يُعثر على أسماء عربية رسمية مطابقة في ويكيبيديا أو ويكي بيانات للقنوات المتبقية — تبقى كما هي بدون تخمين."
                    fallbackTotal > 0 -> "تم جلب $accepted قناة ($trustedTotal من ويكيبيديا/ويكي بيانات، $fallbackTotal ترجمة مساعدة). راجع الأسماء قبل الحفظ."
                    else -> "تم جلب $accepted قناة بالاسم العربي الرسمي من ويكيبيديا وويكي بيانات (بدون تخمين). راجع القائمة قبل الحفظ."
                }
                _uiState.update {
                    it.copy(
                        isAiTranslating = false,
                        aiProgressText = "",
                        errorBanner = batchError,
                        successBanner = if (batchError == null) summary else null,
                    )
                }
                _events.emit(UiEvent.ShowMessage(summary, isError = batchError != null && accepted == 0))
            }
        }
    }

    // --- Single Channel Edit & Reorder ---

    fun startEditing(channel: ChannelEntry) {
        _uiState.update { it.copy(editingChannel = channel) }
    }

    fun stopEditing() {
        _uiState.update { it.copy(editingChannel = null) }
    }

    fun updateChannel(
        channelId: String,
        newArabicName: String,
        newCategory: ChannelCategory,
    ) {
        val trimmed = newArabicName.trim()
        if (trimmed.isEmpty()) return
        pendingExportBytes = null
        _uiState.update { state ->
            val updated = state.channels.map { ch ->
                if (ch.id == channelId) {
                    val changedName = trimmed != ch.englishName
                    val changedCat = newCategory != ch.category
                    ch.copy(
                        arabicName = trimmed,
                        category = newCategory,
                        isManualName = changedName || ch.isManualName,
                        isManualCategory = changedCat || ch.isManualCategory,
                    )
                } else ch
            }
            state.copy(channels = updated, editingChannel = null)
        }
    }

    fun resetChannelName(channelId: String) {
        pendingExportBytes = null
        _uiState.update { state ->
            val updated = state.channels.map { ch ->
                if (ch.id == channelId) {
                    ch.copy(
                        arabicName = ch.englishName,
                        isManualName = false,
                        matchedKnownDict = false,
                        isAiTranslated = false,
                        category = if (ch.isManualCategory) ch.category else ChannelArabizer.classify(ch.englishName, ch.englishName),
                    )
                } else ch
            }
            val currentEditing = state.editingChannel?.let { ed ->
                if (ed.id == channelId) updated.firstOrNull { it.id == channelId } else ed
            }
            state.copy(channels = updated, editingChannel = currentEditing)
        }
    }

    fun moveChannel(channelId: String, direction: Int) {
        pendingExportBytes = null
        _uiState.update { state ->
            val target = state.channels.firstOrNull { it.id == channelId } ?: return@update state
            val sameDb = state.channels
                .filter { it.dbIndex == target.dbIndex }
                .sortedWith(compareBy<ChannelEntry>({ it.newMajor }, { it.srvIdText }))
                .toMutableList()
            val pos = sameDb.indexOfFirst { it.id == channelId }
            val swapPos = pos + direction
            if (pos < 0 || swapPos !in sameDb.indices) return@update state

            val tmp = sameDb[pos]
            sameDb[pos] = sameDb[swapPos]
            sameDb[swapPos] = tmp

            val renumbered = sameDb.mapIndexed { idx, ch -> ch.copy(newMajor = idx + 1) }
            val map = renumbered.associateBy { it.id }
            val merged = state.channels.map { map[it.id] ?: it }
                .sortedWith(compareBy<ChannelEntry>({ it.dbIndex }, { it.newMajor }, { it.srvIdText }))

            state.copy(
                channels = merged,
                editingChannel = state.editingChannel?.let { map[it.id] ?: it },
                hasAppliedProcessing = true,
            )
        }
    }

    fun moveChannelToPosition(channelId: String, targetPosition1Based: Int) {
        moveChannelsToPosition(setOf(channelId), targetPosition1Based)
    }

    // --- Multi-Select Bulk Reorder & Categorize ---

    fun toggleSelectionMode() {
        _uiState.update { state ->
            val next = !state.selectionMode
            state.copy(
                selectionMode = next,
                selectedChannelIds = if (next) state.selectedChannelIds else emptySet(),
            )
        }
    }

    fun exitSelectionMode() {
        _uiState.update { it.copy(selectionMode = false, selectedChannelIds = emptySet()) }
    }

    fun enterSelectionWithChannel(channelId: String) {
        _uiState.update { state ->
            state.copy(
                selectionMode = true,
                selectedChannelIds = state.selectedChannelIds + channelId,
            )
        }
    }

    fun toggleChannelSelected(channelId: String) {
        _uiState.update { state ->
            val updated = if (state.selectedChannelIds.contains(channelId)) {
                state.selectedChannelIds - channelId
            } else {
                state.selectedChannelIds + channelId
            }
            state.copy(selectionMode = true, selectedChannelIds = updated)
        }
    }

    fun selectAllFiltered(filteredIds: List<String>) {
        _uiState.update { state ->
            val allSelected = filteredIds.isNotEmpty() && filteredIds.all { it in state.selectedChannelIds }
            val updated = if (allSelected) {
                state.selectedChannelIds - filteredIds.toSet()
            } else {
                state.selectedChannelIds + filteredIds
            }
            state.copy(selectionMode = true, selectedChannelIds = updated)
        }
    }

    fun moveSelectedToPosition(targetPosition1Based: Int) {
        val ids = _uiState.value.selectedChannelIds
        if (ids.isEmpty()) return
        moveChannelsToPosition(ids, targetPosition1Based)
        viewModelScope.launch {
            _events.emit(UiEvent.ShowMessage("تم نقل ${ids.size} قناة إلى الموضع رقم $targetPosition1Based."))
        }
    }

    fun shiftSelected(direction: Int) {
        val ids = _uiState.value.selectedChannelIds
        if (ids.isEmpty()) return
        pendingExportBytes = null
        _uiState.update { state ->
            val byDb = state.channels.groupBy { it.dbIndex }
            val updatedMap = HashMap<String, ChannelEntry>()
            for ((_, dbListRaw) in byDb) {
                val list = dbListRaw
                    .sortedWith(compareBy<ChannelEntry>({ it.newMajor }, { it.srvIdText }))
                    .toMutableList()
                if (direction < 0) {
                    for (i in 1 until list.size) {
                        if (list[i].id in ids && list[i - 1].id !in ids) {
                            val tmp = list[i]
                            list[i] = list[i - 1]
                            list[i - 1] = tmp
                        }
                    }
                } else {
                    for (i in list.size - 2 downTo 0) {
                        if (list[i].id in ids && list[i + 1].id !in ids) {
                            val tmp = list[i]
                            list[i] = list[i + 1]
                            list[i + 1] = tmp
                        }
                    }
                }
                list.forEachIndexed { idx, ch ->
                    updatedMap[ch.id] = ch.copy(newMajor = idx + 1)
                }
            }
            val merged = state.channels.map { updatedMap[it.id] ?: it }
                .sortedWith(compareBy<ChannelEntry>({ it.dbIndex }, { it.newMajor }, { it.srvIdText }))
            state.copy(
                channels = merged,
                editingChannel = state.editingChannel?.let { updatedMap[it.id] ?: it },
                hasAppliedProcessing = true,
            )
        }
    }

    fun assignCategoryToSelected(category: ChannelCategory) {
        val ids = _uiState.value.selectedChannelIds
        if (ids.isEmpty()) return
        pendingExportBytes = null
        _uiState.update { state ->
            val updated = state.channels.map { ch ->
                if (ch.id in ids) ch.copy(category = category, isManualCategory = true) else ch
            }
            state.copy(channels = updated)
        }
        viewModelScope.launch {
            _events.emit(UiEvent.ShowMessage("تم نقل ${ids.size} قناة إلى قسم «${category.arabicLabel}»."))
        }
    }

    private fun moveChannelsToPosition(targetIds: Set<String>, targetPosition1Based: Int) {
        pendingExportBytes = null
        _uiState.update { state ->
            val byDb = state.channels.groupBy { it.dbIndex }
            val updatedMap = HashMap<String, ChannelEntry>()

            for ((_, dbListRaw) in byDb) {
                val sorted = dbListRaw.sortedWith(compareBy<ChannelEntry>({ it.newMajor }, { it.srvIdText }))
                val moving = sorted.filter { it.id in targetIds }
                if (moving.isEmpty()) {
                    sorted.forEachIndexed { idx, ch -> updatedMap[ch.id] = ch.copy(newMajor = idx + 1) }
                    continue
                }
                val staying = sorted.filter { it.id !in targetIds }.toMutableList()
                val insertIndex = (targetPosition1Based - 1).coerceIn(0, staying.size)
                staying.addAll(insertIndex, moving)
                staying.forEachIndexed { idx, ch ->
                    updatedMap[ch.id] = ch.copy(newMajor = idx + 1)
                }
            }

            val merged = state.channels.map { updatedMap[it.id] ?: it }
                .sortedWith(compareBy<ChannelEntry>({ it.dbIndex }, { it.newMajor }, { it.srvIdText }))

            state.copy(
                channels = merged,
                editingChannel = state.editingChannel?.let { updatedMap[it.id] ?: it },
                hasAppliedProcessing = true,
            )
        }
    }

    // --- Zero-Byte-Proof Export & Share ---

    fun prepareExportForSave() {
        val state = _uiState.value
        val pkg = state.loadedPackage ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, errorBanner = null) }
            try {
                val bytes = repo.exportZipBytes(
                    loaded = pkg,
                    editedChannels = state.channels,
                    tatweelLevel = state.tatweelLevel.level,
                )
                pendingExportBytes = bytes
                _uiState.update { it.copy(isExporting = false) }
                _events.emit(UiEvent.LaunchSaveDocument(state.normalizedOutputFileName))
            } catch (e: Exception) {
                pendingExportBytes = null
                val msg = e.message ?: "حدث خطأ أثناء فحص وتجهيز الملف الجديد."
                _uiState.update { it.copy(isExporting = false, errorBanner = msg) }
                _events.emit(UiEvent.ShowMessage(msg, isError = true))
            }
        }
    }

    fun writePendingExportToUri(uri: Uri) {
        val bytes = pendingExportBytes
        if (bytes == null || bytes.isEmpty()) {
            viewModelScope.launch {
                val msg = "لا توجد بيانات جاهزة للحفظ، اضغط حفظ الملف مرة أخرى."
                _uiState.update { it.copy(errorBanner = msg) }
                _events.emit(UiEvent.ShowMessage(msg, isError = true))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, errorBanner = null) }
            try {
                repo.saveZipToUri(uri, bytes)
                pendingExportBytes = null
                val sizeKb = (bytes.size / 1024).coerceAtLeast(1)
                val msg = "تم التحقق والحفظ بنجاح (${state.normalizedOutputFileName} • $sizeKb كيلوبايت). صدّر دائمًا من نفس التلفزيون واستورد له."
                _uiState.update { it.copy(isExporting = false, successBanner = msg) }
                _events.emit(UiEvent.ShowMessage(msg))
            } catch (e: Exception) {
                val msg = e.message ?: "حدث خطأ أثناء كتابة الملف على الهاتف."
                _uiState.update { it.copy(isExporting = false, errorBanner = msg) }
                _events.emit(UiEvent.ShowMessage(msg, isError = true))
            }
        }
    }

    private val state: AppUiState get() = _uiState.value

    fun clearPendingExport() {
        pendingExportBytes = null
    }

    fun shareExportedZip() {
        val cur = _uiState.value
        val pkg = cur.loadedPackage ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, errorBanner = null) }
            try {
                val bytes = repo.exportZipBytes(
                    loaded = pkg,
                    editedChannels = cur.channels,
                    tatweelLevel = cur.tatweelLevel.level,
                )
                val fileName = cur.normalizedOutputFileName
                val shareUri = repo.createShareableZipUri(fileName, bytes)
                _uiState.update { it.copy(isExporting = false) }
                _events.emit(UiEvent.ShareZipReady(shareUri, fileName))
            } catch (e: Exception) {
                val msg = e.message ?: "تعذر تجهيز الملف للمشاركة."
                _uiState.update { it.copy(isExporting = false, errorBanner = msg) }
                _events.emit(UiEvent.ShowMessage(msg, isError = true))
            }
        }
    }
}
