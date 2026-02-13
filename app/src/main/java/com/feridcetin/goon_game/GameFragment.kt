package com.feridcetin.goon_game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.feridcetin.goon_game.logic.GameLogic
import com.feridcetin.goon_game.logic.HexCoord
import com.feridcetin.goon_game.logic.Piece
import com.feridcetin.goon_game.logic.Player
import com.feridcetin.goon_game.logic.ValidMove
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

class GameFragment : Fragment() {

    private lateinit var gameView: GameSurfaceView
    private lateinit var gameLogic: GameLogic
    private var gameThread: GameThread? = null

    var onShowInterstitial: (() -> Unit)? = null
    var onGameStateChanged: ((GameState) -> Unit)? = null
    var onScoreUpdate: ((Int, Int) -> Unit)? = null

    enum class GameState {
        MENU, PLAYING, PAUSED, GAME_OVER
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        gameLogic = GameLogic().apply {
            onMoveMade = { updateUI() }
            onPieceCaptured = { player, count ->
                activity?.runOnUiThread {
                    updateScore()
                    // Titreşim efekti eklenebilir
                }
            }
            onGameOver = { winner ->
                activity?.runOnUiThread {
                    onGameStateChanged?.invoke(GameState.GAME_OVER)
                    onShowInterstitial?.invoke()
                }
            }
            onTurnChanged = { player ->
                activity?.runOnUiThread { updateUI() }
            }
        }
        gameLogic.initializeGame()

        gameView = GameSurfaceView(requireContext(), gameLogic).apply {
            onPieceSelected = { piece -> }
            onMoveRequested = { piece, direction ->
                val success = gameLogic.makeMove(piece, direction)
                if (success) {
                    invalidate()
                }
            }
        }

        return gameView
    }

    private fun updateUI() {
        val board = gameLogic.getBoard()
        onScoreUpdate?.invoke(
            board.getScore(Player.PURPLE),
            board.getScore(Player.TEAL)
        )
        gameView.invalidate()
    }

    private fun updateScore() {
        val board = gameLogic.getBoard()
        onScoreUpdate?.invoke(
            board.getScore(Player.PURPLE),
            board.getScore(Player.TEAL)
        )
    }

    fun pauseGame() {
        gameThread?.pauseGame()
        onGameStateChanged?.invoke(GameState.PAUSED)
    }

    fun resumeGame() {
        gameThread?.resumeGame()
        onGameStateChanged?.invoke(GameState.PLAYING)
    }

    fun restartGame() {
        gameLogic.initializeGame()
        gameThread?.start()
        onGameStateChanged?.invoke(GameState.PLAYING)
        gameView.invalidate()
    }

    fun returnToMenu() {
        gameThread?.stopGame()
        onGameStateChanged?.invoke(GameState.MENU)
    }

    fun toggleSound(): Boolean {
        // Ses yönetimi burada
        return true
    }

    override fun onResume() {
        super.onResume()
        gameThread = GameThread(gameView.holder, gameView).apply { start() }
    }

    override fun onPause() {
        super.onPause()
        gameThread?.stopGame()
    }

    inner class GameSurfaceView(
        context: Context,
        private val gameLogic: GameLogic
    ) : SurfaceView(context), SurfaceHolder.Callback {

        var onPieceSelected: ((Piece) -> Unit)? = null
        var onMoveRequested: ((Piece, Int) -> Unit)? = null

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val hexPath = Path()
        private var selectedPiece: Piece? = null
        private var validMovesForSelected: List<ValidMove> = emptyList()

        private val hexSize = 55f
        private val hexWidth = (sqrt(3.0) * hexSize).toFloat()
        private val hexHeight = (hexSize * 2).toFloat()
        private val verticalSpacing = (hexHeight * 0.75f).toFloat()

        private var offsetX = 0f
        private var offsetY = 0f

        init {
            holder.addCallback(this)
            isFocusable = true
        }

        override fun surfaceCreated(holder: SurfaceHolder) {
            offsetX = width / 2f
            offsetY = height / 2f - 100f
        }

        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
        override fun surfaceDestroyed(holder: SurfaceHolder) {}

        fun render(canvas: Canvas) {
            canvas.drawColor(Color.parseColor("#0B0B1E"))

            drawBoard(canvas)
            drawValidMoves(canvas)
            drawPieces(canvas)
            drawUI(canvas)
        }

        private fun drawBoard(canvas: Canvas) {
            val board = gameLogic.getBoard()

            for (q in -4..4) {
                for (r in -4..4) {
                    val coord = HexCoord(q, r)
                    if (!board.isValidCoordinate(coord)) continue

                    val (x, y) = hexToPixel(coord)
                    val isValidTarget = validMovesForSelected.any { it.targetCoord == coord }
                    drawHexagon(canvas, x, y, isValidTarget, coord)
                }
            }
        }

        private fun drawHexagon(
            canvas: Canvas,
            x: Float,
            y: Float,
            isValidTarget: Boolean,
            coord: HexCoord = HexCoord(0, 0)
        ) {
            hexPath.reset()

            for (i in 0..6) {
                val angle = Math.toRadians(60.0 * i - 30.0)
                val px = x + hexSize * cos(angle).toFloat()
                val py = y + hexSize * sin(angle).toFloat()
                if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
            }
            hexPath.close()

            // Hex rengi
            paint.color = when {
                isValidTarget -> Color.parseColor("#4A4A6A") // Geçerli hamle
                else -> Color.parseColor("#1A1A3A") // Normal
            }
            paint.style = Paint.Style.FILL
            canvas.drawPath(hexPath, paint)

            // Kenar
            paint.color = Color.parseColor("#3A3A5A")
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            canvas.drawPath(hexPath, paint)
        }

        private fun drawValidMoves(canvas: Canvas) {
            if (selectedPiece == null) return

            validMovesForSelected.forEach { move ->
                val (x, y) = hexToPixel(move.targetCoord)

                // Hamle tipine göre renk
                paint.color = when (move.type) {
                    ValidMove.Type.PUSH -> Color.parseColor("#FF6B6B") // Kırmızı - İtme
                    ValidMove.Type.MOVE -> Color.parseColor("#4ECDC4") // Turkuaz - Hareket
                }
                paint.style = Paint.Style.FILL
                paint.alpha = 100
                canvas.drawCircle(x, y, hexSize * 0.5f, paint)
                paint.alpha = 255
            }
        }

        private fun drawPieces(canvas: Canvas) {
            val board = gameLogic.getBoard()

            board.getAllPieces().forEach { piece ->
                val (x, y) = hexToPixel(piece.coord)
                val color = when (piece.player) {
                    Player.PURPLE -> Color.parseColor("#9D4EDD") // Mor
                    Player.TEAL -> Color.parseColor("#00B4D8")   // Turkuaz
                    else -> Color.GRAY
                }

                // Gölge
                paint.color = Color.BLACK
                paint.alpha = 80
                canvas.drawCircle(x + 4f, y + 4f, hexSize * 0.65f, paint)
                paint.alpha = 255

                // Taş
                paint.color = color
                paint.style = Paint.Style.FILL
                canvas.drawCircle(x, y, hexSize * 0.65f, paint)

                // Seçim halkası
                if (piece == selectedPiece) {
                    paint.color = Color.YELLOW
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 5f
                    canvas.drawCircle(x, y, hexSize * 0.75f, paint)
                }

                // Parlaklık efekti
                paint.color = Color.WHITE
                paint.alpha = 60
                canvas.drawCircle(x - 8f, y - 8f, hexSize * 0.25f, paint)
                paint.alpha = 255
            }
        }

        private fun drawUI(canvas: Canvas) {
            paint.color = Color.WHITE
            paint.textSize = 48f
            paint.style = Paint.Style.FILL
            paint.isFakeBoldText = true

            val current = gameLogic.getCurrentPlayer()
            val text = when (current) {
                Player.PURPLE -> "SIRA: MOR"
                Player.TEAL -> "SIRA: MAVİ"
                else -> ""
            }

            val textWidth = paint.measureText(text)
            canvas.drawText(text, (width - textWidth) / 2, 100f, paint)
        }

        private fun hexToPixel(coord: HexCoord): Pair<Float, Float> {
            val x = offsetX + coord.q * hexWidth + coord.r * hexWidth / 2
            val y = offsetY + coord.r * verticalSpacing
            return Pair(x, y)
        }

        private fun pixelToHex(x: Float, y: Float): HexCoord {
            val q = ((x - offsetX) * sqrt(3.0) / 3 - (y - offsetY) / 3) / hexSize
            val r = ((y - offsetY) * 2 / 3) / hexSize
            return HexCoord(q.roundToInt(), r.roundToInt())
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    val hex = pixelToHex(event.x, event.y)
                    val board = gameLogic.getBoard()

                    if (!board.isValidCoordinate(hex)) {
                        // Boş alana tıklayınca seçimi kaldır
                        selectedPiece = null
                        validMovesForSelected = emptyList()
                        invalidate()
                        return true
                    }

                    val piece = board.getPieceAt(hex)
                    val currentPlayer = gameLogic.getCurrentPlayer()

                    if (piece != null && piece.player == currentPlayer) {
                        // Kendi taşımızı seç
                        selectedPiece = piece
                        validMovesForSelected = gameLogic.getValidMovesForPiece(piece)
                        onPieceSelected?.invoke(piece)
                        invalidate()
                    } else if (selectedPiece != null) {
                        // Hamle yap
                        val direction = getDirection(selectedPiece!!.coord, hex)
                        if (direction != -1) {
                            val validMove = validMovesForSelected.find {
                                it.targetCoord == hex
                            }
                            if (validMove != null) {
                                onMoveRequested?.invoke(selectedPiece!!, direction)
                                selectedPiece = null
                                validMovesForSelected = emptyList()
                            }
                        }
                    }
                    return true
                }
            }
            return super.onTouchEvent(event)
        }

        private fun getDirection(from: HexCoord, to: HexCoord): Int {
            val neighbors = from.neighbors()
            return neighbors.indexOfFirst { it == to }
        }
    }

    inner class GameThread(
        private val surfaceHolder: SurfaceHolder,
        private val gameView: GameSurfaceView
    ) : Thread() {

        private var running = false
        @Volatile private var paused = false

        fun startGame() {
            running = true
            start()
        }

        fun stopGame() {
            running = false
            try {
                join(1000)
            } catch (e: InterruptedException) {
                e.printStackTrace()
            }
        }

        fun pauseGame() {
            paused = true
        }

        fun resumeGame() {
            paused = false
        }

        override fun run() {
            while (running) {
                if (!paused) {
                    val canvas = surfaceHolder.lockCanvas()
                    try {
                        synchronized(surfaceHolder) {
                            gameView.render(canvas)
                        }
                    } finally {
                        canvas?.let { surfaceHolder.unlockCanvasAndPost(it) }
                    }
                }
                try {
                    sleep(16) // ~60 FPS
                } catch (e: InterruptedException) {
                    break
                }
            }
        }
    }
}