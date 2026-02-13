package com.feridcetin.goon_game.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import com.feridcetin.goon_game.logic.HexCoord
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class HexagonRenderer(private val paint: Paint) {

    companion object {
        const val HEX_SIZE = 60f
        const val HEX_WIDTH = 103.92f  // sqrt(3) * 60
        const val HEX_HEIGHT = 120f    // 2 * 60
    }

    private val hexPath = Path()

    fun renderHexagon(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        color: Int,
        isHovered: Boolean = false,
        isSelected: Boolean = false,
        isValidMove: Boolean = false
    ) {
        // Path oluştur
        hexPath.reset()
        for (i in 0..6) {
            val angle = Math.toRadians(60.0 * i - 30.0)
            val x = centerX + HEX_SIZE * cos(angle).toFloat()
            val y = centerY + HEX_SIZE * sin(angle).toFloat()
            if (i == 0) hexPath.moveTo(x, y) else hexPath.lineTo(x, y)
        }
        hexPath.close()

        // Renk belirle
        val baseColor = when {
            isValidMove -> Color.parseColor("#3A5A3A")
            isSelected -> Color.parseColor("#5A5A3A")
            isHovered -> color.brighten()
            else -> color
        }

        // Dolgu
        paint.color = baseColor
        paint.style = Paint.Style.FILL
        canvas.drawPath(hexPath, paint)

        // Kenar
        paint.color = Color.parseColor("#4A4A6A")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        canvas.drawPath(hexPath, paint)

        // Glow efekti (valid move için)
        if (isValidMove) {
            paint.color = Color.argb(100, 100, 255, 100)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 4f
            canvas.drawPath(hexPath, paint)
        }
    }

    fun getHexCenter(coord: HexCoord, offsetX: Float, offsetY: Float): Pair<Float, Float> {
        val x = offsetX + coord.q * HEX_WIDTH + coord.r * HEX_WIDTH / 2
        val y = offsetY + coord.r * HEX_HEIGHT * 0.75f
        return Pair(x, y)
    }

    private fun Int.brighten(): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(this, hsv)
        hsv[2] = (hsv[2] * 1.2f).coerceAtMost(1f)
        return Color.HSVToColor(hsv)
    }
}