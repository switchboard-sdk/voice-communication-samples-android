package com.synervoz.voicecommunicationapp.ui.room

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.synervoz.voicecommunicationapp.domain.AudioSystem
import com.synervoz.voicecommunicationapp.domain.CommunicationDelegate
import com.synervoz.voicecommunicationapp.domain.CommunicationSystem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RoomUiState(
    val isJoined: Boolean = false,
    val isLoading: Boolean = false,
    val roomName: String = "",
    val users: List<String> = emptyList(),
    val error: String? = null,
)

class RoomViewModel(
    private val audioSystem: AudioSystem,
    private val communicationSystem: CommunicationSystem,
) : ViewModel(), CommunicationDelegate {

    private val _uiState = MutableStateFlow(RoomUiState())
    val uiState = _uiState.asStateFlow()

    init {
        communicationSystem.delegate = this
    }

    fun start() {
        audioSystem.start()
    }

    fun toggleJoin(name: String, roomID: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, roomName = roomID) }
            if (communicationSystem.joined) {
                communicationSystem.leave()
            } else {
                communicationSystem.join(name, roomID)
            }
        }
    }

    fun errorShown() {
        _uiState.update { it.copy(error = null) }
    }

    override fun joined() {
        _uiState.update { it.copy(isJoined = true, isLoading = false, users = communicationSystem.users.toList()) }
    }

    override fun left() {
        _uiState.update { it.copy(isJoined = false, isLoading = false, users = communicationSystem.users.toList()) }
    }

    override fun updatedUsers() {
        _uiState.update { it.copy(users = communicationSystem.users.toList()) }
    }

    override fun receivedError(error: Error) {
        _uiState.update { it.copy(isLoading = false, isJoined = false, error = error.localizedMessage) }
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
                val communicationSystem = CommunicationSystem(application.applicationContext)
                val audioSystem = AudioSystem()
                RoomViewModel(audioSystem = audioSystem, communicationSystem = communicationSystem)
            }
        }
    }
}
