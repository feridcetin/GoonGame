package com.feridcetin.goon_game.screens

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.Log
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.feridcetin.goon_game.logic.*
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAG = "GOON_SCREEN"

class GameScreen(
    context: Context,
    private val logic: GameLogic
) : SurfaceView(context), SurfaceHolder.Callback {

    var onScoreUpdate: ((Int, Int) -> Unit)? = null

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    private var selected: Piece? = null
    private var validMoves: List<ValidMove> = emptyList()

    // ✅ Ekran boyutuna göre dinamik hesaplama
    private var hexSize = 50f
    private var hexH = 100f
    private var hexW = 86.6f

    private var cx = 0f
    private var cy = 0f
    private var viewWidth = 0
    private var viewHeight = 0

    init {
        holder.addCallback(this)
        isFocusable = true

        logic.onMoveMade = {
            invalidate()
        }

        logic.onPieceCaptured = { player, count ->
            onScoreUpdate?.invoke(
                logic.getBoard().getScore(Player.PURPLE),
                logic.getBoard().getScore(Player.TEAL)
            )
        }
    }

    // ✅ Ekran boyutuna göre hex boyutunu hesapla
    private fun calculateHexSize() {
        val minDimension = min(viewWidth, viewHeight).toFloat()
        // 9 hex genişliği için yer bırak (5 + 4 yarım)
        hexSize = (minDimension / 10f).coerceIn(30f, 60f)
        hexH = hexSize * 2f
        hexW = sqrt(3f) * hexSize

        Log.d(TAG, "Screen: ${viewWidth}x${viewHeight}, hexSize: $hexSize")
    }

    override fun surfaceCreated(h: SurfaceHolder) {
        viewWidth = width
        viewHeight = height
        cx = width / 2f
        cy = height / 2f
        calculateHexSize()
        Log.d(TAG, "surfaceCreated: ${width}x${height}")
    }

    override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, hgt: Int) {
        viewWidth = w
        viewHeight = hgt
        cx = w / 2f
        cy = hgt / 2f
        calculateHexSize()
        Log.d(TAG, "surfaceChanged: ${w}x${hgt}")
    }

    override fun surfaceDestroyed(h: SurfaceHolder) {
        Log.d(TAG, "surfaceDestroyed")
    }

    fun render(c: Canvas) {
        // Arka plan
        c.drawColor(Color.parseColor("#1A1A2E"))

        // Hex grid
        drawGrid(c)

        // Taşlar
        drawPieces(c)

        // Hamleler
        drawMoves(c)
    }

    private fun drawGrid(c: Canvas) {
        val board = logic.getBoard()

        for (q in -4..4) {
            for (r in -4..4) {
                val coord = HexCoord(q, r)
                if (!board.isValidCoordinate(coord)) continue

                val (x, y) = hexToPixel(coord)
                drawHex(c, x, y, isValidMoveTarget(coord))
            }
        }
    }

    private fun drawHex(c: Canvas, x: Float, y: Float, highlight: Boolean) {
        path.reset()

        for (i in 0..5) {
            val angle = Math.toRadians(60.0 * i - 30.0)
            val px = x + hexSize * cos(angle).toFloat()
            val py = y + hexSize * sin(angle).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()

        paint.color = if (highlight) Color.parseColor("#4A4A6A") else Color.parseColor("#16213E")
        paint.style = Paint.Style.FILL
        c.drawPath(path, paint)

        paint.color = Color.parseColor("#0F3460")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        c.drawPath(path, paint)
    }

    private fun drawPieces(c: Canvas) {
        logic.getBoard().getAllPieces().forEach { piece ->
            val (x, y) = hexToPixel(piece.coord)

            val color = when (piece.player) {
                Player.PURPLE -> Color.parseColor("#E94560") // Kırmızı-mor
                Player.TEAL -> Color.parseColor("#00B4D8")   // Turkuaz
                else -> Color.GRAY
            }

            // Gölge
            paint.color = Color.BLACK
            paint.alpha = 100
            paint.style = Paint.Style.FILL
            c.drawCircle(x + 3f, y + 3f, hexSize * 0.65f, paint)
            paint.alpha = 255

            // Taş
            paint.color = color
            c.drawCircle(x, y, hexSize * 0.65f, paint)

            // Parlaklık
            paint.color = Color.WHITE
            paint.alpha = 80
            c.drawCircle(x - hexSize * 0.2f, y - hexSize * 0.2f, hexSize * 0.25f, paint)
            paint.alpha = 255

            // Kenar
            paint.color = Color.WHITE
            paint.alpha = 120
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            c.drawCircle(x, y, hexSize * 0.65f, paint)
            paint.alpha = 255

            // Seçili göstergesi
            if (piece == selected) {
                paint.color = Color.YELLOW
                paint.strokeWidth = 4f
                c.drawCircle(x, y, hexSize * 0.75f, paint)
            }
        }
    }

    private fun drawMoves(c: Canvas) {
        validMoves.forEach { move ->
            val (x, y) = hexToPixel(move.targetCoord)

            paint.color = when (move.type) {
                ValidMove.Type.PUSH -> Color.parseColor("#FF6B6B")
                ValidMove.Type.MOVE -> Color.parseColor("#4ECDC4")
            }
            paint.alpha = 150
            paint.style = Paint.Style.FILL
            c.drawCircle(x, y, hexSize * 0.3f, paint)
            paint.alpha = 255
        }
    }

    private fun hexToPixel(h: HexCoord): Pair<Float, Float> {
        val x = cx + hexW * (h.q + h.r / 2f)
        val y = cy + hexH * 0.75f * h.r
        return Pair(x, y)
    }

    private fun pixelToHex(px: Float, py: Float): HexCoord {
        val x = px - cx
        val y = py - cy

        val r = (y / (hexH * 0.75f)).toInt()
        val q = (x / hexW - r / 2f).toInt()

        return HexCoord(q, r)
    }

    private fun isValidMoveTarget(c: HexCoord): Boolean {
        return validMoves.any { it.targetCoord == c }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action != MotionEvent.ACTION_DOWN) return false

        val hex = pixelToHex(e.x, e.y)
        val board = logic.getBoard()

        if (!board.isValidCoordinate(hex)) {
            selected = null
            validMoves = emptyList()
            invalidate()
            return true
        }

        val piece = board.getPieceAt(hex)
        val current = logic.getCurrentPlayer()

        if (piece != null && piece.player == current) {
            selected = piece
            validMoves = logic.getValidMovesForPiece(piece)
            invalidate()
            return true
        }

        if (selected != null) {
            val dir = getDirection(selected!!.coord, hex)
            val move = validMoves.find { it.direction == dir }

            if (move != null && logic.makeMove(selected!!, dir)) {
                selected = null
                validMoves = emptyList()

                onScoreUpdate?.invoke(
                    board.getScore(Player.PURPLE),
                    board.getScore(Player.TEAL)
                )
            }
        }

        invalidate()
        return true
    }

    private fun getDirection(from: HexCoord, to: HexCoord): Int {
        return from.neighbors().indexOfFirst { it == to }
    }
}