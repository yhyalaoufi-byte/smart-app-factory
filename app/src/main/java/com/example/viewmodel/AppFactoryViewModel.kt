package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdsPackResult
import com.example.data.AppFactoryRepository
import com.example.data.AppGeneratorAiService
import com.example.data.AppStyleTheme
import com.example.data.AppStoreListingResult
import com.example.data.BlogPostIdea
import com.example.data.GeneratedApp
import com.example.data.GeneratedAppBlueprint
import com.example.data.GoogleSeoResult
import com.example.data.MoneyMakerSuggestion
import com.example.data.PlayStoreListingResult
import com.example.data.PrivacyVault
import com.example.data.PublishingAnalytics
import com.example.data.SeoTitlesResult
import com.example.data.UsGrowthAiService
import com.example.data.ViralSocialPostResult
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.GlobalCurrency
import com.example.ui.i18n.stringsFor
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppsUiState {
    data object Loading : AppsUiState
    data class Success(val apps: List<GeneratedApp>) : AppsUiState
    data class Error(val message: String) : AppsUiState
}

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class Generating(val progressPercent: Int) : GenerationUiState
    data class Success(val appId: String, val title: String) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
}

sealed interface RefineUiState {
    data object Idle : RefineUiState
    data class Refining(val progressPercent: Int) : RefineUiState
    data object Success : RefineUiState
    data class Error(val message: String) : RefineUiState
}

sealed interface MoneyMakerUiState {
    data object Idle : MoneyMakerUiState
    data object Loading : MoneyMakerUiState
    data class Ready(val suggestion: MoneyMakerSuggestion) : MoneyMakerUiState
    data class Error(val message: String) : MoneyMakerUiState
}

sealed interface GrowthToolUiState {
    data object Idle : GrowthToolUiState
    data object Loading : GrowthToolUiState
    data class SeoReady(val result: GoogleSeoResult) : GrowthToolUiState
    data class AdsReady(val result: AdsPackResult) : GrowthToolUiState
    data class BlogsReady(val posts: List<BlogPostIdea>) : GrowthToolUiState
    data class Error(val message: String) : GrowthToolUiState
}

sealed interface PublishingToolUiState {
    data object Idle : PublishingToolUiState
    data object Loading : PublishingToolUiState
    data class ViralPostReady(val result: ViralSocialPostResult) : PublishingToolUiState
    data class PlayStoreReady(val result: PlayStoreListingResult) : PublishingToolUiState
    data class AppStoreReady(val result: AppStoreListingResult) : PublishingToolUiState
    data class SeoReady(val result: SeoTitlesResult) : PublishingToolUiState
    data class Error(val message: String) : PublishingToolUiState
}

class AppFactoryViewModel(
    private val repository: AppFactoryRepository,
    private val aiService: AppGeneratorAiService,
    private val currentUserId: String,
    private val growthAiService: UsGrowthAiService = UsGrowthAiService()
) : ViewModel() {

    val appsState: StateFlow<AppsUiState> = repository.observeApps(currentUserId)
        .map<List<GeneratedApp>, AppsUiState> { AppsUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user apps", rootError)
            emit(AppsUiState.Error(rootError.localizedMessage ?: "Failed to load apps."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AppsUiState.Loading
        )

    private val _isOwnerUnlocked = MutableStateFlow(false)
    val isOwnerUnlocked: StateFlow<Boolean> = _isOwnerUnlocked.asStateFlow()

    private val _visitorId = MutableStateFlow(PrivacyVault.generateVisitorId())
    val visitorId: StateFlow<String> = _visitorId.asStateFlow()

    private val _ownerChatHistory = MutableStateFlow<List<String>>(emptyList())
    val ownerChatHistory: StateFlow<List<String>> = _ownerChatHistory.asStateFlow()

    private val _promptInput = MutableStateFlow("")
    val promptInput: StateFlow<String> = _promptInput.asStateFlow()

    private val _selectedStyle = MutableStateFlow(AppStyleTheme.PURPLE_ORANGE)
    val selectedStyle: StateFlow<AppStyleTheme> = _selectedStyle.asStateFlow()

    private val _includePayments = MutableStateFlow(true)
    val includePayments: StateFlow<Boolean> = _includePayments.asStateFlow()

    private val _includeChatbot = MutableStateFlow(true)
    val includeChatbot: StateFlow<Boolean> = _includeChatbot.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    private val _refineState = MutableStateFlow<RefineUiState>(RefineUiState.Idle)
    val refineState: StateFlow<RefineUiState> = _refineState.asStateFlow()

    private val _moneyMakerState = MutableStateFlow<MoneyMakerUiState>(MoneyMakerUiState.Idle)
    val moneyMakerState: StateFlow<MoneyMakerUiState> = _moneyMakerState.asStateFlow()

    private val _growthToolState = MutableStateFlow<GrowthToolUiState>(GrowthToolUiState.Idle)
    val growthToolState: StateFlow<GrowthToolUiState> = _growthToolState.asStateFlow()

    private val _publishingToolState = MutableStateFlow<PublishingToolUiState>(PublishingToolUiState.Idle)
    val publishingToolState: StateFlow<PublishingToolUiState> = _publishingToolState.asStateFlow()

    private val _activeAppId = MutableStateFlow<String?>(null)
    val activeAppId: StateFlow<String?> = _activeAppId.asStateFlow()

    private val _newlyCreatedAppId = MutableStateFlow<String?>(null)
    val newlyCreatedAppId: StateFlow<String?> = _newlyCreatedAppId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("ALL")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _actionErrorMessage = MutableStateFlow<String?>(null)
    val actionErrorMessage: StateFlow<String?> = _actionErrorMessage.asStateFlow()

    private var lastBuildIdea: String = ""

    fun unlockOwner(context: Context) {
        _isOwnerUnlocked.value = true
        _ownerChatHistory.value = PrivacyVault.getOwnerChatMessages(
            context = context,
            ownerId = currentUserId,
            isOwnerUnlocked = true
        )
    }

    fun lockToViewer() {
        _isOwnerUnlocked.value = false
        _ownerChatHistory.value = emptyList()
        _promptInput.value = ""
        _visitorId.value = PrivacyVault.generateVisitorId()
    }

    fun clearMyChat(context: Context) {
        PrivacyVault.clearVisitorChatMessages(context, _visitorId.value)
        _promptInput.value = ""
        _visitorId.value = PrivacyVault.generateVisitorId()
    }

    fun clearOwnerHistory(context: Context) {
        PrivacyVault.clearOwnerChatMessages(
            context = context,
            ownerId = currentUserId,
            isOwnerUnlocked = _isOwnerUnlocked.value
        )
        _ownerChatHistory.value = emptyList()
    }

    fun deleteAllMyData(context: Context) {
        PrivacyVault.clearAllLocalPrivacyData(context)
        _isOwnerUnlocked.value = false
        _ownerChatHistory.value = emptyList()
        _promptInput.value = ""
        _visitorId.value = PrivacyVault.generateVisitorId()
        _activeAppId.value = null
        _newlyCreatedAppId.value = null
        viewModelScope.launch {
            val res = repository.deleteAllApps(currentUserId)
            res.onFailure { err ->
                _actionErrorMessage.value = err.localizedMessage ?: "Failed to delete apps."
            }
        }
    }

    fun onPromptChanged(value: String) {
        _promptInput.value = value.take(2000)
    }

    fun onStyleSelected(style: AppStyleTheme) {
        _selectedStyle.value = style
    }

    fun onTogglePayments(enabled: Boolean) {
        _includePayments.value = enabled
    }

    fun onToggleChatbot(enabled: Boolean) {
        _includeChatbot.value = enabled
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelected(category: String) {
        _selectedCategory.value = category
    }

    fun dismissActionError() {
        _actionErrorMessage.value = null
    }

    fun resetGenerationState() {
        _generationState.value = GenerationUiState.Idle
    }

    fun resetRefineState() {
        _refineState.value = RefineUiState.Idle
    }

    fun resetGrowthToolState() {
        _growthToolState.value = GrowthToolUiState.Idle
    }

    fun resetPublishingToolState() {
        _publishingToolState.value = PublishingToolUiState.Idle
    }

    fun dismissMoneyMaker() {
        _moneyMakerState.value = MoneyMakerUiState.Idle
    }

    fun openApp(app: GeneratedApp) {
        _newlyCreatedAppId.value = null
        _activeAppId.value = app.id
        viewModelScope.launch {
            repository.incrementRunCount(currentUserId, app.id)
        }
    }

    fun openAppById(appId: String) {
        _newlyCreatedAppId.value = null
        _activeAppId.value = appId
    }

    fun dismissNewlyCreatedHub() {
        _newlyCreatedAppId.value = null
    }

    fun closeAppRunner() {
        _activeAppId.value = null
        _refineState.value = RefineUiState.Idle
    }

    fun suggestMoneyMakerApp(language: AppLanguage, currency: GlobalCurrency) {
        val copy = stringsFor(language)
        viewModelScope.launch {
            _moneyMakerState.value = MoneyMakerUiState.Loading
            try {
                val suggestion = growthAiService.suggestMoneyMakerIdea(language, currency)
                _promptInput.value = suggestion.prompt.take(2000)
                _moneyMakerState.value = MoneyMakerUiState.Ready(suggestion)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _moneyMakerState.value = MoneyMakerUiState.Error(
                    AppGeneratorAiService.toFriendlyErrorMessage(e, copy.errorFriendlyMsg)
                )
            }
        }
    }

    fun generateSeoForApp(appName: String, description: String, language: AppLanguage) {
        val copy = stringsFor(language)
        viewModelScope.launch {
            _growthToolState.value = GrowthToolUiState.Loading
            try {
                val res = growthAiService.generateGoogleUsaSeo(appName, description, language)
                _growthToolState.value = GrowthToolUiState.SeoReady(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _growthToolState.value = GrowthToolUiState.Error(
                    AppGeneratorAiService.toFriendlyErrorMessage(e, copy.errorFriendlyMsg)
                )
            }
        }
    }

    fun generateAdsForApp(appName: String, description: String, language: AppLanguage) {
        val copy = stringsFor(language)
        viewModelScope.launch {
            _growthToolState.value = GrowthToolUiState.Loading
            try {
                val res = growthAiService.generateAdsPack(appName, description, language)
                _growthToolState.value = GrowthToolUiState.AdsReady(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _growthToolState.value = GrowthToolUiState.Error(
                    AppGeneratorAiService.toFriendlyErrorMessage(e, copy.errorFriendlyMsg)
                )
            }
        }
    }

    fun generateBlogsForApp(appName: String, description: String, language: AppLanguage) {
        val copy = stringsFor(language)
        viewModelScope.launch {
            _growthToolState.value = GrowthToolUiState.Loading
            try {
                val res = growthAiService.generateTenBlogPosts(appName, description, language)
                _growthToolState.value = GrowthToolUiState.BlogsReady(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _growthToolState.value = GrowthToolUiState.Error(
                    AppGeneratorAiService.toFriendlyErrorMessage(e, copy.errorFriendlyMsg)
                )
            }
        }
    }

    fun buildAppFromPrompt(
        context: Context,
        language: AppLanguage,
        currency: GlobalCurrency = GlobalCurrency.USD,
        customPromptOverride: String? = null
    ) {
        val idea = (customPromptOverride ?: _promptInput.value).trim()
        if (idea.length < 4) {
            _generationState.value = GenerationUiState.Error(
                message = when (language) {
                    AppLanguage.AR -> "يرجى كتابة فكرة أوضح (٤ أحرف على الأقل)."
                    AppLanguage.FR -> "Veuillez saisir une idée plus claire (4 caractères min)."
                    AppLanguage.ES -> "Ingresa una idea más clara (al menos 4 caracteres)."
                    AppLanguage.DE -> "Bitte gib eine genauere App-Idee ein (min. 4 Zeichen)."
                    AppLanguage.TR -> "Lütfen daha net bir uygulama fikri yazın (en az 4 karakter)."
                    AppLanguage.HI -> "कृपया स्पष्ट ऐप आइडिया लिखें (कम से कम 4 अक्षर)।"
                    AppLanguage.EN -> "Please enter a clearer app idea (at least 4 characters)."
                }
            )
            return
        }

        if (_isOwnerUnlocked.value) {
            PrivacyVault.saveOwnerChatMessage(context, currentUserId, idea)
            _ownerChatHistory.value = PrivacyVault.getOwnerChatMessages(context, currentUserId, true)
        } else {
            PrivacyVault.saveVisitorChatMessage(context, _visitorId.value, idea)
        }

        val copy = stringsFor(language)
        val style = _selectedStyle.value
        val payments = _includePayments.value
        val chatbot = _includeChatbot.value

        viewModelScope.launch {
            _generationState.value = GenerationUiState.Generating(progressPercent = 15)
            try {
                val blueprint = aiService.generateAppFast(
                    ideaPrompt = idea,
                    styleTheme = style,
                    language = language,
                    currency = currency,
                    includePayments = payments,
                    includeChatbot = chatbot,
                    onProgress = { percent ->
                        _generationState.value = GenerationUiState.Generating(progressPercent = percent)
                    }
                )
                val createResult = repository.createApp(
                    userId = currentUserId,
                    prompt = idea,
                    blueprint = blueprint
                )
                createResult.onSuccess { newAppId ->
                    PublishingAnalytics.recordAppCreated(context)
                    _promptInput.value = ""
                    _generationState.value = GenerationUiState.Success(newAppId, blueprint.title)
                    _newlyCreatedAppId.value = newAppId
                }.onFailure { err ->
                    _generationState.value = GenerationUiState.Error(
                        message = AppGeneratorAiService.toFriendlyErrorMessage(err, copy.errorFriendlyMsg)
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Fast generation timed out after silent retries", e)
                _generationState.value = GenerationUiState.Error(copy.errorFriendlyMsg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Fast generation failed after silent retries", e)
                _generationState.value = GenerationUiState.Error(
                    AppGeneratorAiService.toFriendlyErrorMessage(e, copy.errorFriendlyMsg)
                )
            }
        }
    }

    fun generateViralSocialPost(appTitle: String, appUrl: String, language: AppLanguage) {
        val copy = stringsFor(language)
        viewModelScope.launch {
            _publishingToolState.value = PublishingToolUiState.Loading
            try {
                val res = growthAiService.generateViralSocialPost(appTitle, appUrl, language)
                _publishingToolState.value = PublishingToolUiState.ViralPostReady(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _publishingToolState.value = PublishingToolUiState.Error(
                    AppGeneratorAiService.toFriendlyErrorMessage(e, copy.errorFriendlyMsg)
                )
            }
        }
    }

    fun generatePlayStoreListing(appTitle: String, appSummary: String, language: AppLanguage) {
        val copy = stringsFor(language)
        viewModelScope.launch {
            _publishingToolState.value = PublishingToolUiState.Loading
            try {
                val res = growthAiService.generatePlayStoreListing(appTitle, appSummary, language)
                _publishingToolState.value = PublishingToolUiState.PlayStoreReady(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _publishingToolState.value = PublishingToolUiState.Error(
                    AppGeneratorAiService.toFriendlyErrorMessage(e, copy.errorFriendlyMsg)
                )
            }
        }
    }

    fun generateAppStoreListing(appTitle: String, appSummary: String, language: AppLanguage) {
        val copy = stringsFor(language)
        viewModelScope.launch {
            _publishingToolState.value = PublishingToolUiState.Loading
            try {
                val res = growthAiService.generateAppStoreListing(appTitle, appSummary, language)
                _publishingToolState.value = PublishingToolUiState.AppStoreReady(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _publishingToolState.value = PublishingToolUiState.Error(
                    AppGeneratorAiService.toFriendlyErrorMessage(e, copy.errorFriendlyMsg)
                )
            }
        }
    }

    fun generateSeoTitles(appTitle: String, appSummary: String, language: AppLanguage) {
        val copy = stringsFor(language)
        viewModelScope.launch {
            _publishingToolState.value = PublishingToolUiState.Loading
            try {
                val res = growthAiService.generateSeoTitlesPack(appTitle, appSummary, language)
                _publishingToolState.value = PublishingToolUiState.SeoReady(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _publishingToolState.value = PublishingToolUiState.Error(
                    AppGeneratorAiService.toFriendlyErrorMessage(e, copy.errorFriendlyMsg)
                )
            }
        }
    }

    fun saveWixStudioApp(
        context: Context,
        title: String,
        tagline: String,
        accentHex: String,
        features: List<String>,
        htmlCode: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val blueprint = GeneratedAppBlueprint(
                title = title.ifBlank { "Wix Studio App" },
                tagline = tagline.ifBlank { "Built with Wix Studio Drag & Drop + Velo Code" },
                category = "Tools",
                iconKey = "sparkles",
                accentHex = accentHex,
                features = features,
                htmlCode = htmlCode
            )
            val result = repository.createApp(
                userId = currentUserId,
                prompt = "Wix Studio Visual Builder: $title",
                blueprint = blueprint
            )
            result.onSuccess { newId ->
                PublishingAnalytics.recordAppCreated(context)
                _newlyCreatedAppId.value = newId
                onDone()
            }.onFailure { err ->
                _actionErrorMessage.value = err.localizedMessage ?: "Failed to publish Wix Studio app."
            }
        }
    }

    fun refineExistingApp(app: GeneratedApp, modificationRequest: String, language: AppLanguage) {
        val cleanReq = modificationRequest.trim()
        if (cleanReq.length < 3) {
            _refineState.value = RefineUiState.Error("Please describe the update you want.")
            return
        }
        val copy = stringsFor(language)
        viewModelScope.launch {
            _refineState.value = RefineUiState.Refining(20)
            try {
                val updatedBlueprint = aiService.refineAppFast(
                    existingApp = app,
                    modificationRequest = cleanReq,
                    language = language,
                    onProgress = { percent ->
                        _refineState.value = RefineUiState.Refining(percent)
                    }
                )
                val combinedPrompt = "${app.prompt}\n• Update: $cleanReq".take(2000)
                val result = repository.refineApp(
                    userId = currentUserId,
                    appId = app.id,
                    refinePrompt = combinedPrompt,
                    blueprint = updatedBlueprint
                )
                result.onSuccess {
                    _refineState.value = RefineUiState.Success
                }.onFailure { err ->
                    _refineState.value = RefineUiState.Error(
                        AppGeneratorAiService.toFriendlyErrorMessage(err, copy.errorFriendlyMsg)
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "App refinement timed out after silent retries", e)
                _refineState.value = RefineUiState.Error(copy.errorFriendlyMsg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "App refinement failed after silent retries", e)
                _refineState.value = RefineUiState.Error(
                    AppGeneratorAiService.toFriendlyErrorMessage(e, copy.errorFriendlyMsg)
                )
            }
        }
    }

    fun toggleFavorite(app: GeneratedApp) {
        viewModelScope.launch {
            val result = repository.toggleFavorite(currentUserId, app.id, !app.favorite)
            result.onFailure { err ->
                _actionErrorMessage.value = err.localizedMessage ?: "Failed to update favorite."
            }
        }
    }

    fun deleteApp(app: GeneratedApp) {
        viewModelScope.launch {
            val result = repository.deleteApp(currentUserId, app.id)
            result.onSuccess {
                if (_activeAppId.value == app.id) {
                    _activeAppId.value = null
                }
                if (_newlyCreatedAppId.value == app.id) {
                    _newlyCreatedAppId.value = null
                }
            }.onFailure { err ->
                _actionErrorMessage.value = err.localizedMessage ?: "Failed to delete app."
            }
        }
    }

    private companion object {
        const val TAG = "AppFactoryVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
