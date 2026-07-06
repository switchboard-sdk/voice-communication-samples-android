package com.synervoz.onlineradioapp.ui.listener

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.synervoz.onlineradioapp.domain.CommunicationDelegate
import com.synervoz.onlineradioapp.domain.CommunicationSystem
import com.synervoz.onlineradioapp.domain.ListenerAudioSystem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class ListenerUiState(
    val isListening: Boolean = false,
    val isLoading: Boolean = false,
    val channelName: String = "",
    val error: String? = null,
)

class ListenerViewModel(
    private val audioSystem: ListenerAudioSystem,
    private val communicationSystem: CommunicationSystem,
) : ViewModel(), CommunicationDelegate {

    private val _uiState = MutableStateFlow(ListenerUiState())
    val uiState = _uiState.asStateFlow()

    init {
        communicationSystem.delegate = this
    }

    fun start() {
        audioSystem.start()
    }

    fun toggleJoin(channelName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, channelName = channelName) }
            if (communicationSystem.joined) {
                communicationSystem.leave()
            } else {
                communicationSystem.join("listener-${Random.nextInt(0, 1000)}", channelName)
            }
        }
    }

    fun errorShown() {
        _uiState.update { it.copy(error = null) }
    }

    override fun joined() {
        _uiState.update { it.copy(isListening = true, isLoading = false) }
    }

    override fun left() {
        _uiState.update { it.copy(isListening = false, isLoading = false) }
    }

    override fun receivedError(error: Error) {
        _uiState.update { it.copy(isLoading = false, isListening = false, error = error.localizedMessage) }
    }

    override fun onCleared() {
        super.onCleared()
        communicationSystem.leave()
        audioSystem.stop()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as Application
                // CommunicationSystem creates the RoomManager (and instantiates the shared
                // AgoraEngine) that the AudioSystem's Agora graph nodes bind to, so it must
                // be constructed first.
                val communicationSystem = CommunicationSystem(application.applicationContext, isHost = false)
                val audioSystem = ListenerAudioSystem()
                ListenerViewModel(audioSystem = audioSystem, communicationSystem = communicationSystem)
            }
        }
    }
}
