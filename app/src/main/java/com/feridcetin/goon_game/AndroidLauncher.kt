package com.feridcetin.goon_game

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.ads.*
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.feridcetin.goon_game.logic.GameLogic
import com.feridcetin.goon_game.logic.Player
import com.feridcetin.goon_game.screens.*

class AndroidLauncher : AppCompatActivity() {

    private lateinit var adView: AdView
    private lateinit var gameContainer: FrameLayout
    private lateinit var scorePurple: android.widget.TextView
    private lateinit var scoreTeal: android.widget.TextView
    private lateinit var btnPause: View
    private lateinit var btnSound: View
    private lateinit var pauseMenu: View

    private var interstitialAd: InterstitialAd? = null
    private var isInterstitialLoading = false

    lateinit var soundManager: com.feridcetin.goon_game.utils.SoundManager
    lateinit var gameLogic: GameLogic

    private var isAIEnabled = false

    companion object {
        private const val INTERSTITIAL_DELAY = 3000L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initializeViews()
        setupFullscreen()
        initializeAds()
        initializeGame()
        showLoadingScreen()
    }

    private fun initializeViews() {
        gameContainer = findViewById(R.id.game_container)
        adView = findViewById(R.id.adView)
        scorePurple = findViewById(R.id.score_purple)
        scoreTeal = findViewById(R.id.score_teal)
        btnPause = findViewById(R.id.btn_pause)
        btnSound = findViewById(R.id.btn_sound)
        pauseMenu = findViewById(R.id.pause_menu)

        findViewById<View>(R.id.score_panel).visibility = View.GONE
        btnPause.visibility = View.GONE
        btnSound.visibility = View.GONE
        pauseMenu.visibility = View.GONE

        btnPause.setOnClickListener { showPauseMenu() }
        btnSound.setOnClickListener { toggleSound() }
        findViewById<View>(R.id.btn_resume).setOnClickListener { hidePauseMenu() }
        findViewById<View>(R.id.btn_restart).setOnClickListener { restartGame() }
        findViewById<View>(R.id.btn_menu).setOnClickListener { returnToMenu() }
    }

    private fun setupFullscreen() {
        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                )
    }

    private fun initializeGame() {
        soundManager = com.feridcetin.goon_game.utils.SoundManager(this)
        gameLogic = GameLogic().apply {
            onMoveMade = { runOnUiThread { updateScore() } }
            onPieceCaptured = { _, _ -> runOnUiThread { updateScore() } }
            onGameOver = { winner -> runOnUiThread { gameOver(winner) } }
        }
    }

    private fun initializeAds() {
        MobileAds.initialize(this) {}

        adView.loadAd(AdRequest.Builder().build())
        adView.adListener = object : AdListener() {
            override fun onAdLoaded() { adView.visibility = View.VISIBLE }
            override fun onAdFailedToLoad(error: LoadAdError) { adView.visibility = View.GONE }
        }

        loadInterstitialAd()
    }

    private fun loadInterstitialAd() {
        if (isInterstitialLoading) return
        isInterstitialLoading = true

        InterstitialAd.load(
            this,
            "ca-app-pub-2120666198065087/4802667167",
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    isInterstitialLoading = false
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    isInterstitialLoading = false
                }
            }
        )
    }

    fun showInterstitialAd() {
        interstitialAd?.let { ad ->
            Handler(Looper.getMainLooper()).postDelayed({
                if (!isFinishing && !isDestroyed) ad.show(this)
            }, INTERSTITIAL_DELAY)
        } ?: loadInterstitialAd()
    }

    // Ekran geçişleri
    fun showLoadingScreen() {
        gameContainer.removeAllViews()
        gameContainer.addView(LoadingScreen(this) { showMainMenu() })
    }

    fun showMainMenu() {
        gameContainer.removeAllViews()
        gameContainer.addView(MainMenuScreen(
            context = this,
            onAIPlay = { startGame(true) },
            onTwoPlayer = { startGame(false) }
        ))
        findViewById<View>(R.id.score_panel).visibility = View.GONE
        btnPause.visibility = View.GONE
        btnSound.visibility = View.GONE
    }

    fun startGame(aiMode: Boolean) {
        isAIEnabled = aiMode
        gameLogic.initializeGame()

        // GameFragment kullan
        val gameFragment = GameFragment().apply {
            onScoreUpdate = { purple, teal ->
                runOnUiThread {
                    scorePurple.text = purple.toString()
                    scoreTeal.text = teal.toString()
                }
            }
            onGameStateChanged = { state ->
                when (state) {
                    GameFragment.GameState.GAME_OVER -> {
                        // Oyun bitti işlemleri
                    }
                    else -> {}
                }
            }
            onShowInterstitial = { showInterstitialAd() }
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.game_container, gameFragment)
            .commit()

        findViewById<View>(R.id.score_panel).visibility = View.VISIBLE
        btnPause.visibility = View.VISIBLE
        btnSound.visibility = View.VISIBLE
        updateScore()
        soundManager.startBackgroundMusic()
    }

    private fun gameOver(winner: Player) {
        showInterstitialAd()

        val gameOverScreen = GameOverScreen(
            context = this,
            winner = winner,
            purpleScore = gameLogic.getBoard().getScore(Player.PURPLE),
            tealScore = gameLogic.getBoard().getScore(Player.TEAL),
            onRestart = { restartGame() },
            onMenu = { returnToMenu() }
        )

        gameContainer.removeAllViews()
        gameContainer.addView(gameOverScreen)
    }

    private fun showPauseMenu() {
        pauseMenu.visibility = View.VISIBLE
    }

    private fun hidePauseMenu() {
        pauseMenu.visibility = View.GONE
    }

    fun restartGame() {
        hidePauseMenu()
        startGame(isAIEnabled)
    }

    fun returnToMenu() {
        hidePauseMenu()
        soundManager.stopBackgroundMusic()
        showMainMenu()
    }

    private fun toggleSound() {
        val enabled = !soundManager.isSoundEnabled
        soundManager.isSoundEnabled = enabled
    }

    private fun updateScore() {
        scorePurple.text = gameLogic.getBoard().getScore(Player.PURPLE).toString()
        scoreTeal.text = gameLogic.getBoard().getScore(Player.TEAL).toString()
    }

    override fun onResume() {
        super.onResume()
        adView.resume()
        soundManager.startBackgroundMusic()
    }

    override fun onPause() {
        adView.pause()
        soundManager.pauseBackgroundMusic()
        super.onPause()
    }

    override fun onDestroy() {
        adView.destroy()
        soundManager.dispose()
        super.onDestroy()
    }
}