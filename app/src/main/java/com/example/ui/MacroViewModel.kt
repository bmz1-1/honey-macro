package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.Gravity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AfkPreferencesStore
import com.example.data.MacroRepository
import com.example.engine.MacroEngine
import com.example.engine.MacroScriptParser
import com.example.engine.ScriptParseResult
import com.example.model.AfkPreferences
import com.example.model.MacroProfile
import com.example.model.MacroRuntimeState
import com.example.model.MacroScript
import com.example.model.MacroSession
import com.example.service.HoneyMacroAccessibilityService
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class FloatingCorner(val label: String, val gravity: Int) {
    TOP_LEFT("Top Left", Gravity.TOP or Gravity.START),
    TOP_RIGHT("Top Right", Gravity.TOP or Gravity.END),
    BOTTOM_LEFT("Bottom Left", Gravity.BOTTOM or Gravity.START),
    BOTTOM_RIGHT("Bottom Right", Gravity.BOTTOM or Gravity.END)
}

data class FloatingTabState(
    val visible: Boolean = true,
    val expanded: Boolean = false,
    val corner: FloatingCorner = FloatingCorner.TOP_RIGHT,
    val joinedBssOnce: Boolean = false
)

class MacroViewModel(
    private val repository: MacroRepository,
    private val preferencesStore: AfkPreferencesStore,
    private val currentUserId: String
) : ViewModel() {

    val runtimeState: StateFlow<MacroRuntimeState> = MacroEngine.state

    val profilesState: StateFlow<UiState<List<MacroProfile>>> = repository.observeProfiles(currentUserId)
        .map<List<MacroProfile>, UiState<List<MacroProfile>>> { list ->
            val active = list.firstOrNull { it.active } ?: list.firstOrNull()
            if (active != null) {
                MacroEngine.updateProfileConfig(active)
            }
            UiState.Success(list)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.message ?: "Failed to load profiles"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val scriptsState: StateFlow<UiState<List<MacroScript>>> = repository.observeScripts(currentUserId)
        .map<List<MacroScript>, UiState<List<MacroScript>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.message ?: "Failed to load scripts"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val sessionsState: StateFlow<UiState<List<MacroSession>>> = repository.observeSessions(currentUserId)
        .map<List<MacroSession>, UiState<List<MacroSession>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.message ?: "Failed to load sessions"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val afkPreferences: StateFlow<AfkPreferences> = preferencesStore.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AfkPreferences()
        )

    private val _floatingTab = MutableStateFlow(FloatingTabState())
    val floatingTab: StateFlow<FloatingTabState> = _floatingTab.asStateFlow()

    private val _selectedScriptId = MutableStateFlow<String?>(null)
    val selectedScriptId: StateFlow<String?> = _selectedScriptId.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedStarterDataIfEmpty(currentUserId)
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(msg: String) {
        _bannerMessage.value = msg
    }

    fun startMacro(context: Context, profile: MacroProfile, script: MacroScript? = null) {
        MacroEngine.start(context, profile, script) { completedSession ->
            if (afkPreferences.value.autoSaveSessionOnStop) {
                viewModelScope.launch {
                    repository.logSession(completedSession)
                }
            }
        }
        _floatingTab.update { it.copy(visible = true) }
    }

    fun togglePauseResume(context: Context) {
        MacroEngine.togglePauseResume(context)
    }

    fun stopMacro(context: Context) {
        MacroEngine.stop(context, saveSession = afkPreferences.value.autoSaveSessionOnStop)
    }

    fun joinBssAndDockFloatingTab(context: Context, activeProfile: MacroProfile, script: MacroScript? = null) {
        // 1. Start the macro if idle, or ensure running
        if (runtimeState.value.status == com.example.model.MacroStatus.IDLE) {
            startMacro(context, activeProfile, script)
        }
        // 2. Dock the floating tab in the selected corner
        _floatingTab.update {
            it.copy(
                visible = true,
                expanded = false,
                joinedBssOnce = true
            )
        }
        // 3. If Accessibility Service is connected, also display the system-level corner Floating Tab
        HoneyMacroAccessibilityService.instance?.showFloatingTab(_floatingTab.value.corner.gravity)

        // 4. Launch Bee Swarm Simulator (Place ID 1537690962) in Roblox if installed
        val deepLinkIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("roblox://experiences/start?placeId=1537690962")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val robloxLaunch = context.packageManager.getLaunchIntentForPackage("com.roblox.client")

        val launched = try {
            if (deepLinkIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(deepLinkIntent)
                true
            } else if (robloxLaunch != null) {
                context.startActivity(robloxLaunch)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }

        _bannerMessage.value = if (launched) {
            "Joined BSS — Floating Tab docked at ${_floatingTab.value.corner.label}"
        } else {
            "BSS Bridge armed & Floating Tab docked at ${_floatingTab.value.corner.label} (Roblox not installed on this device)"
        }
    }

    fun setFloatingTabVisible(visible: Boolean) {
        _floatingTab.update { it.copy(visible = visible) }
    }

    fun setFloatingTabExpanded(expanded: Boolean) {
        _floatingTab.update { it.copy(expanded = expanded) }
    }

    fun setFloatingCorner(corner: FloatingCorner) {
        _floatingTab.update { it.copy(corner = corner) }
        HoneyMacroAccessibilityService.instance?.let { service ->
            if (_floatingTab.value.joinedBssOnce) {
                service.showFloatingTab(corner.gravity)
            }
        }
    }

    fun selectScript(script: MacroScript?) {
        _selectedScriptId.value = script?.id
        MacroEngine.selectScript(script)
    }

    fun saveProfile(profile: MacroProfile) {
        viewModelScope.launch {
            val result = repository.saveProfile(profile.copy(userId = currentUserId))
            result.onSuccess {
                MacroEngine.updateProfileConfig(profile)
                _bannerMessage.value = "Saved profile '${profile.name}'"
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to save profile"
            }
        }
    }

    fun activateProfile(profile: MacroProfile, allProfiles: List<MacroProfile>) {
        viewModelScope.launch {
            MacroEngine.updateProfileConfig(profile)
            val result = repository.activateProfile(profile.id, allProfiles.map { it.id })
            result.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to switch profile"
            }
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            repository.deleteProfile(profileId).onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to delete profile"
            }
        }
    }

    fun validateScript(body: String): ScriptParseResult = MacroScriptParser.parse(body)

    fun saveScript(script: MacroScript) {
        viewModelScope.launch {
            val result = repository.saveScript(script.copy(userId = currentUserId))
            result.onSuccess {
                _bannerMessage.value = "Saved script '${script.title}'"
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to save script"
            }
        }
    }

    fun deleteScript(scriptId: String) {
        viewModelScope.launch {
            if (_selectedScriptId.value == scriptId) {
                selectScript(null)
            }
            repository.deleteScript(scriptId).onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to delete script"
            }
        }
    }

    fun logCurrentSnapshotNow() {
        val snap = runtimeState.value
        viewModelScope.launch {
            val session = MacroSession(
                userId = currentUserId,
                profileName = snap.activeProfileName,
                targetField = snap.activeField,
                durationSeconds = snap.elapsedSeconds.coerceAtLeast(1L),
                honeyEarned = snap.honeyEarned,
                honeyPerHour = snap.honeyPerHour,
                tokensCollected = snap.tokensCollected,
                questsCompleted = snap.questsCompleted,
                upgradesPerformed = snap.upgradesPerformed,
                driftCorrections = snap.driftCorrections,
                reconnectCount = snap.reconnectCount,
                antiBanScore = snap.antiBanSafetyScore.toLong()
            )
            repository.logSession(session)
                .onSuccess { _bannerMessage.value = "Session snapshot saved to Analytics" }
                .onFailure { err -> _bannerMessage.value = err.localizedMessage ?: "Failed to save session" }
        }
    }

    fun updatePreferences(transform: (AfkPreferences) -> AfkPreferences) {
        viewModelScope.launch {
            preferencesStore.update(transform)
        }
    }
}
