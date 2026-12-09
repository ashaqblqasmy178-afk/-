package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GamePreferencesRepository
import com.example.game.audio.SoundEffectsPlayer
import com.example.game.gl.NeonDriftRenderer
import com.example.game.model.ControlMode
import com.example.game.model.GameHudState
import com.example.game.model.ShipStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val preferencesRepository = GamePreferencesRepository(application)
    private val soundPlayer = SoundEffectsPlayer()

    private val _hudState = MutableStateFlow(GameHudState())
    val hudState: StateFlow<GameHudState> = _hudState.asStateFlow()

    val renderer = NeonDriftRenderer(
        soundPlayer = soundPlayer,
        onHudUpdate = { updated ->
            _hudState.update { current ->
                updated.copy(
                    controlMode = current.controlMode,
                    soundEnabled = current.soundEnabled,
                    shipStyle = current.shipStyle
                )
            }
        }
    )

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                soundPlayer.enabled = prefs.soundEnabled
                renderer.updatePreferences(
                    controlMode = prefs.controlMode,
                    soundEnabled = prefs.soundEnabled,
                    shipStyle = prefs.shipStyle
                )
                _hudState.update {
                    it.copy(
                        controlMode = prefs.controlMode,
                        soundEnabled = prefs.soundEnabled,
                        shipStyle = prefs.shipStyle
                    )
                }
            }
        }
    }

    fun startGame() {
        renderer.startNewGame()
    }

    fun pauseGame() {
        renderer.pauseGame()
    }

    fun resumeGame() {
        renderer.resumeGame()
    }

    fun returnToMenu() {
        renderer.returnToMenu()
    }

    fun steerByDragDelta(normalizedDeltaX: Float) {
        renderer.steerByDragDelta(normalizedDeltaX)
    }

    fun setButtonSteer(direction: Int) {
        renderer.setButtonSteer(direction)
    }

    fun triggerJump() {
        renderer.triggerJump()
    }

    fun setControlMode(mode: ControlMode) {
        viewModelScope.launch {
            preferencesRepository.setControlMode(mode)
        }
    }

    fun toggleSound() {
        val next = !_hudState.value.soundEnabled
        viewModelScope.launch {
            preferencesRepository.setSoundEnabled(next)
        }
    }

    fun selectShipStyle(style: ShipStyle) {
        viewModelScope.launch {
            preferencesRepository.setShipStyle(style)
        }
    }
}
