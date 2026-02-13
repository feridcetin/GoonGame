package com.feridcetin.goon_game.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.feridcetin.goon_game.logic.Piece
import com.feridcetin.goon_game.logic.Player

class PieceRenderer(private val paint: Paint) {

    companion object {
        const val PIECE_RADIUS = 45f
    }

    fun renderPiece(
        canvas: Canvas,
        piece: Piece,
        x: Float,
        y: Float,
        isSelected: Boolean = false,
        scale: Float = 1f
    ) {
        val color = when (piece.player) {
            Player.PURPLE -> Color.parseColor("#E94560")
            Player.TEAL -> Color.parseColor("#0F3460")
            else -> Color.GRAY
        }

        val radius = PIECE_RADIUS * scale

        // Gölge
        paint.color = Color.argb(100, 0, 0, 0)
        canvas.drawCircle(x + 4f, y + 4f, radius, paint)

        // Gradient doku
        paint.shader = RadialGradient(
            x - radius * 0.3f, y - radius * 0.3f, radius * 1.2f,
            Color.WHITE, color, Shader.TileMode.CLAMP
        )

        // Ana taş
        paint.style = Paint.Style.FILL
        canvas.drawCircle(x, y, radius, paint)
        paint.shader = null

        // Kenar
        paint.color = color.darker()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawCircle(x, y, radius, paint)

        // Seçim halkası
        if (isSelected) {
            paint.color = Color.YELLOW
            paint.strokeWidth = 4f
            canvas.drawCircle(x, y, radius + 8f, paint)

            // Animasyonlu noktalar
            val time = System.currentTimeMillis() % 1000 / 1000f
            for (i in 0..2) {
                val angle = time * Math.PI * 2 + i * Math.PI * 2 / 3
                val dotX = x + kotlin.math.cos(angle).toFloat() * (radius + 15f)
                val dotY = y + kotlin.math.sin(angle).toFloat() * (radius + 15f)
                paint.color = Color.argb(200, 255, 215, 0)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(dotX, dotY, 5f, paint)
            }
        }

        // Parlaklık noktası
        paint.color = Color.argb(150, 255, 255, 255)
        canvas.drawCircle(x - radius * 0.3f, y - radius * 0.3f, radius * 0.25f, paint)
    }

    private fun Int.darker(): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(this, hsv)
        hsv[2] *= 0.7f
        return Color.HSVToColor(hsv)
    }
}