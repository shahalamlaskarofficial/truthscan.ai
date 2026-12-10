package com.truthscan.ai.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.truthscan.ai.TruthScanApp
import com.truthscan.ai.data.model.EvidenceItem
import com.truthscan.ai.data.model.RegionScope
import com.truthscan.ai.data.model.SourceExecutionStatus
import com.truthscan.ai.data.model.UrlSecurityReport
import com.truthscan.ai.data.model.VerificationReport
import com.truthscan.ai.data.network.ExtractedWebArticle
import com.truthscan.ai.data.network.UrlSecurityValidator
import com.truthscan.ai.data.sources.AltNewsAdapter
import com.truthscan.ai.data.sources.BoomLiveAdapter
import com.truthscan.ai.data.sources.FactlyIndiaAdapter
import com.truthscan.ai.domain.OcrProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TruthScanUiState(
    val isDarkMode: Boolean = true,
    val selectedRegion: RegionScope = RegionScope.ALL,
    val isScanning: Boolean = false,
    val scanProgressMessage: String = "",
    val liveSourceProgress: List<SourceExecutionStatus> = emptyList(),
    val totalActiveSources: Int = 14,
    val currentReport: VerificationReport? = null,
    val errorBanner: String? = null,

    // Incoming shared text or pre-filled scanner input
    val pendingScanInput: String = "",

    // URL Verifier state
    val urlSecurityReport: UrlSecurityReport? = null,
    val extractedArticle: ExtractedWebArticle? = null,
    val isExtractingUrl: Boolean = false,

    // OCR state
    val ocrExtractedText: String = "",
    val ocrImageUri: Uri? = null,
    val isRunningOcr: Boolean = false,
    val ocrError: String? = null,

    // Live Web Search state
    val searchQuery: String = "",
    val searchResults: List<EvidenceItem> = emptyList(),
    val searchStatuses: List<SourceExecutionStatus> = emptyList(),
    val isSearching: Boolean = false,

    // Fact-Check Explorer state
    val factCheckFeed: List<EvidenceItem> = emptyList(),
    val isLoadingFactChecks: Boolean = false,

    // Local SQLite Archive
    val history: List<VerificationReport> = emptyList(),
    val bookmarks: List<VerificationReport> = emptyList(),

    // Settings & Telemetry
    val workerBaseUrl: String = "",
    val optionalGeminiKey: String = "",
    val useAiAnalysis: Boolean = true,
    val cacheTtlMinutes: Int = 15,
    val cacheEntryCount: Int = 0,
    val dailyGeminiCalls: Int = 0,
    val enabledSources: Map<String, Boolean> = emptyMap()
)

class TruthScanViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as TruthScanApp
    private val db = app.database
    private val prefs = app.preferences
    private val engine = app.verificationEngine
    private val urlExtractor = app.urlExtractor

    private val _uiState = MutableStateFlow(TruthScanUiState())
    val uiState: StateFlow<TruthScanUiState> = _uiState.asStateFlow()

    val allAdapters get() = engine.adapters

    init {
        loadInitialState()
    }

    private fun loadInitialState() {
        viewModelScope.launch(Dispatchers.IO) {
            val history = db.getAllReports()
            val bookmarks = db.getBookmarkedReports()
            val enabledMap = engine.adapters.associate { it.id to prefs.isSourceEnabled(it.id) }
            val cacheCount = db.getCacheEntryCount()

            _uiState.update {
                it.copy(
                    isDarkMode = prefs.isDarkMode,
                    selectedRegion = prefs.defaultRegion,
                    history = history,
                    bookmarks = bookmarks,
                    workerBaseUrl = prefs.workerBaseUrl,
                    optionalGeminiKey = prefs.optionalUserGeminiKey,
                    useAiAnalysis = prefs.useAiAnalysis,
                    cacheTtlMinutes = prefs.cacheTtlMinutes,
                    cacheEntryCount = cacheCount,
                    dailyGeminiCalls = prefs.getDailyGeminiCalls(),
                    enabledSources = enabledMap,
                    totalActiveSources = enabledMap.values.count { enabled -> enabled }
                )
            }
            refreshFactCheckExplorer()
        }
    }

    fun setSharedIncomingText(text: String) {
        _uiState.update { it.copy(pendingScanInput = text) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorBanner = null) }
    }

    fun setRegion(region: RegionScope) {
        prefs.defaultRegion = region
        _uiState.update { it.copy(selectedRegion = region) }
    }

    fun toggleDarkMode(dark: Boolean) {
        prefs.isDarkMode = dark
        _uiState.update { it.copy(isDarkMode = dark) }
    }

    fun updateWorkerUrl(url: String) {
        prefs.workerBaseUrl = url
        _uiState.update { it.copy(workerBaseUrl = prefs.workerBaseUrl) }
    }

    fun updateOptionalGeminiKey(key: String) {
        prefs.optionalUserGeminiKey = key
        _uiState.update { it.copy(optionalGeminiKey = prefs.optionalUserGeminiKey) }
    }

    fun setUseAiAnalysis(enabled: Boolean) {
        prefs.useAiAnalysis = enabled
        _uiState.update { it.copy(useAiAnalysis = enabled) }
    }

    fun setCacheTtlMinutes(minutes: Int) {
        prefs.cacheTtlMinutes = minutes
        _uiState.update { it.copy(cacheTtlMinutes = prefs.cacheTtlMinutes) }
    }

    fun toggleSourceAdapter(sourceId: String, enabled: Boolean) {
        prefs.setSourceEnabled(sourceId, enabled)
        _uiState.update { state ->
            val updated = state.enabledSources.toMutableMap().apply { put(sourceId, enabled) }
            state.copy(
                enabledSources = updated,
                totalActiveSources = updated.values.count { it }
            )
        }
    }

    fun clearApiCache() {
        viewModelScope.launch(Dispatchers.IO) {
            db.clearApiCache()
            _uiState.update { it.copy(cacheEntryCount = 0) }
        }
    }

    fun startVerification(
        input: String,
        inputType: String,
        region: RegionScope = _uiState.value.selectedRegion,
        sourceUrl: String = "",
        headlineOverride: String = "",
        onComplete: () -> Unit = {}
    ) {
        val trimmed = input.trim()
        if (trimmed.length < 4) {
            _uiState.update { it.copy(errorBanner = "Enter a claim, headline, article, or URL to verify.") }
            return
        }

        viewModelScope.launch {
            val activeCount = engine.adapters.count { prefs.isSourceEnabled(it.id) }.coerceAtLeast(1)
            _uiState.update {
                it.copy(
                    isScanning = true,
                    errorBanner = null,
                    scanProgressMessage = "Extracting claims & querying independent sources...",
                    liveSourceProgress = emptyList(),
                    totalActiveSources = activeCount
                )
            }

            var resolvedText = trimmed
            var resolvedUrl = sourceUrl
            var resolvedHeadline = headlineOverride
            var resolvedType = inputType

            // Auto-extract if the user pasted a URL into the unified scanner
            if (UrlSecurityValidator.looksLikeUrl(trimmed) && resolvedUrl.isBlank()) {
                val sec = UrlSecurityValidator.validate(trimmed)
                if (!sec.isValid) {
                    _uiState.update { it.copy(isScanning = false, errorBanner = sec.blockedReason ?: "Invalid URL") }
                    return@launch
                }
                resolvedUrl = sec.normalizedUrl
                resolvedType = "URL"
                _uiState.update { it.copy(scanProgressMessage = "Safely fetching HTTPS article metadata...") }
                val extracted = urlExtractor.extract(sec.normalizedUrl).getOrNull()
                if (extracted != null) {
                    resolvedHeadline = extracted.title
                    resolvedText = "${extracted.title}. ${extracted.description}"
                }
            }

            val report = withContext(Dispatchers.IO) {
                engine.verifyClaim(
                    rawInput = resolvedText,
                    inputType = resolvedType,
                    region = region,
                    sourceUrl = resolvedUrl,
                    headlineOverride = resolvedHeadline,
                    onSourceUpdate = { status ->
                        _uiState.update { cur ->
                            cur.copy(
                                liveSourceProgress = cur.liveSourceProgress + status,
                                scanProgressMessage = "Checked ${status.sourceName}..."
                            )
                        }
                    }
                )
            }

            withContext(Dispatchers.IO) {
                db.saveReport(report)
            }
            val updatedHistory = withContext(Dispatchers.IO) { db.getAllReports() }
            val cacheCount = withContext(Dispatchers.IO) { db.getCacheEntryCount() }

            _uiState.update {
                it.copy(
                    isScanning = false,
                    currentReport = report,
                    history = updatedHistory,
                    cacheEntryCount = cacheCount,
                    dailyGeminiCalls = prefs.getDailyGeminiCalls(),
                    pendingScanInput = ""
                )
            }
            onComplete()
        }
    }

    fun inspectUrl(rawUrl: String) {
        val security = UrlSecurityValidator.validate(rawUrl)
        _uiState.update { it.copy(urlSecurityReport = security, extractedArticle = null, errorBanner = null) }
        if (!security.isValid) return

        viewModelScope.launch {
            _uiState.update { it.copy(isExtractingUrl = true) }
            val result = withContext(Dispatchers.IO) { urlExtractor.extract(security.normalizedUrl) }
            _uiState.update { state ->
                result.fold(
                    onSuccess = { article -> state.copy(isExtractingUrl = false, extractedArticle = article) },
                    onFailure = { ex -> state.copy(isExtractingUrl = false, errorBanner = "Could not extract page: ${ex.message}") }
                )
            }
        }
    }

    fun runOcrOnImage(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(ocrImageUri = uri, isRunningOcr = true, ocrError = null) }
            val res = OcrProcessor.extractTextFromImage(app, uri)
            _uiState.update { state ->
                res.fold(
                    onSuccess = { text -> state.copy(isRunningOcr = false, ocrExtractedText = text) },
                    onFailure = { ex -> state.copy(isRunningOcr = false, ocrError = ex.message ?: "OCR failed") }
                )
            }
        }
    }

    fun updateOcrText(text: String) {
        _uiState.update { it.copy(ocrExtractedText = text) }
    }

    fun runLiveWebSearch(query: String, region: RegionScope = _uiState.value.selectedRegion) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        viewModelScope.launch {
            _uiState.update { it.copy(searchQuery = trimmed, isSearching = true, errorBanner = null) }
            val (items, statuses) = withContext(Dispatchers.IO) { engine.liveSearch(trimmed, region) }
            val cacheCount = withContext(Dispatchers.IO) { db.getCacheEntryCount() }
            _uiState.update {
                it.copy(
                    isSearching = false,
                    searchResults = items,
                    searchStatuses = statuses,
                    cacheEntryCount = cacheCount
                )
            }
        }
    }

    fun refreshFactCheckExplorer() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFactChecks = true) }
            val ttl = prefs.cacheTtlMinutes * 60_000L
            val items = withContext(Dispatchers.IO) {
                val alt = AltNewsAdapter(app.httpClient)
                val boom = BoomLiveAdapter(app.httpClient)
                val factly = FactlyIndiaAdapter(app.httpClient)
                listOf(
                    async { alt.fetchLatest(ttl) },
                    async { boom.fetchLatest(ttl) },
                    async { factly.fetchLatest(ttl) }
                ).awaitAll().flatten().distinctBy { it.url }
            }
            _uiState.update { it.copy(isLoadingFactChecks = false, factCheckFeed = items) }
        }
    }

    fun openReport(report: VerificationReport) {
        _uiState.update { it.copy(currentReport = report) }
    }

    fun toggleBookmark(reportId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = _uiState.value.currentReport
            val targetState = if (current?.id == reportId) {
                !current.isBookmarked
            } else {
                !(_uiState.value.history.firstOrNull { it.id == reportId }?.isBookmarked ?: false)
            }
            db.setBookmarked(reportId, targetState)
            val updatedHistory = db.getAllReports()
            val updatedBookmarks = db.getBookmarkedReports()
            _uiState.update { state ->
                state.copy(
                    currentReport = if (state.currentReport?.id == reportId) {
                        state.currentReport.copy(isBookmarked = targetState)
                    } else state.currentReport,
                    history = updatedHistory,
                    bookmarks = updatedBookmarks
                )
            }
        }
    }

    fun deleteReport(reportId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.deleteReport(reportId)
            val updatedHistory = db.getAllReports()
            val updatedBookmarks = db.getBookmarkedReports()
            _uiState.update { it.copy(history = updatedHistory, bookmarks = updatedBookmarks) }
        }
    }

    fun clearHistory(keepBookmarks: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            db.clearHistory(keepBookmarks)
            val updatedHistory = db.getAllReports()
            val updatedBookmarks = db.getBookmarkedReports()
            _uiState.update { it.copy(history = updatedHistory, bookmarks = updatedBookmarks) }
        }
    }
}
