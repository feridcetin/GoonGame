package com.feridcetin.goon_game.game

import android.content.Context
import com.feridcetin.goon_game.logic.GameLogic
import com.feridcetin.goon_game.logic.Player
import com.feridcetin.goon_game.utils.SoundManager

class GoonGame(private val context: Context) {

    val soundManager = SoundManager(context)
    val gameLogic = GameLogic()

    var isAIEnabled = false
    var isTwoPlayerMode = false

    var onRequestInterstitial: (() -> Unit)? = null
    var onStateChange: ((GameState) -> Unit)? = null
    var onScoreUpdate: ((Int, Int) -> Unit)? = null

    enum class GameState {
        MENU, PLAYING, PAUSED, GAME_OVER
    }

    private var currentState = GameState.MENU

    fun startGame(aiMode: Boolean) {
        isAIEnabled = aiMode
        isTwoPlayerMode = !aiMode
        currentState = GameState.PLAYING
        gameLogic.initializeGame()
        onStateChange?.invoke(currentState)
    }

    fun pauseGame() {
        currentState = GameState.PAUSED
        onStateChange?.invoke(currentState)
        soundManager.pauseBackgroundMusic()
    }

    fun resumeGame() {
        currentState = GameState.PLAYING
        onStateChange?.invoke(currentState)
        soundManager.startBackgroundMusic()
    }

    fun restartGame() {
        startGame(isAIEnabled)
    }

    fun returnToMenu() {
        currentState = GameState.MENU
        onStateChange?.invoke(currentState)
    }

    fun gameOver(winner: Player, purpleScore: Int, tealScore: Int) {
        currentState = GameState.GAME_OVER
        onStateChange?.invoke(currentState)
        onRequestInterstitial?.invoke()
    }

    fun toggleSound(): Boolean {
        soundManager.isSoundEnabled = !soundManager.isSoundEnabled
        return soundManager.isSoundEnabled
    }

    fun updateScore(purple: Int, teal: Int) {
        onScoreUpdate?.invoke(purple, teal)
    }

    fun dispose() {
        soundManager.dispose()
    }
}