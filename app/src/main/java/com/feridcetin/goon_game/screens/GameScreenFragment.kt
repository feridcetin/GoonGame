package com.feridcetin.goon_game.screens

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.feridcetin.goon_game.logic.GameLogic
import com.feridcetin.goon_game.logic.Player

class GameScreenFragment : Fragment() {

    private lateinit var gameScreen: GameScreen
    private lateinit var gameLogic: GameLogic
    private var gameThread: GameThread? = null

    var onScoreUpdate: ((Int, Int) -> Unit)? = null
    var onGameOver: (() -> Unit)? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        gameLogic = GameLogic()
        gameLogic.initializeGame()

        gameScreen = GameScreen(requireContext(), gameLogic).apply {
            this.onScoreUpdate = { p, t -> this@GameScreenFragment.onScoreUpdate?.invoke(p, t) }
        }

        gameLogic.onGameOver = { winner ->
            onGameOver?.invoke()
        }

        return gameScreen
    }

    override fun onResume() {
        super.onResume()
        gameThread = GameThread(gameScreen).apply { start() }
    }

    override fun onPause() {
        super.onPause()
        gameThread?.stopThread()
    }

    inner class GameThread(private val view: GameScreen) : Thread() {
        @Volatile private var running = false

        fun startThread() {
            running = true
            start()
        }

        fun stopThread() {
            running = false
            try { join(500) } catch (_: InterruptedException) {}
        }

        override fun run() {
            while (running) {
                val canvas = view.holder.lockCanvas()
                try {
                    synchronized(view.holder) {
                        view.render(canvas)
                    }
                } finally {
                    canvas?.let { view.holder.unlockCanvasAndPost(it) }
                }
                try { sleep(16) } catch (_: InterruptedException) { break }
            }
        }
    }
}