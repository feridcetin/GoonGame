package com.feridcetin.goon_game.ui

import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.random.Random

class SpaceBackground(private val width: Float, private val height: Float) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stars = mutableListOf<Star>()
    private val nebulas = mutableListOf<Nebula>()
    private val shootingStars = mutableListOf<ShootingStar>()

    private var time = 0f
    private var animator: ValueAnimator? = null

    init {
        createStars()
        createNebulas()
        startAnimation()
    }

    private fun createStars() {
        repeat(150) {
            stars.add(Star(
                x = Random.nextFloat() * width,
                y = Random.nextFloat() * height,
                size = Random.nextFloat() * 3f + 0.5f,
                twinkleSpeed = Random.nextFloat() * 2f + 0.5f,
                brightness = Random.nextFloat()
            ))
        }
    }

    private fun createNebulas() {
        repeat(3) {
            nebulas.add(Nebula(
                x = Random.nextFloat() * width,
                y = Random.nextFloat() * height,
                radius = Random.nextFloat() * 300f + 200f,
                color = when (Random.nextInt(3)) {
                    0 -> Color.argb(40, 147, 69, 96)   // Mor
                    1 -> Color.argb(40, 15, 52, 96)    // Mavi
                    else -> Color.argb(40, 60, 20, 60) // Koyu
                }
            ))
        }
    }

    private fun startAnimation() {
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1000
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener {
                time += 0.016f
                updateShootingStars()
            }
            start()
        }
    }

    fun render(canvas: Canvas) {
        // Arka plan
        canvas.drawColor(Color.parseColor("#0B0B1E"))

        // Nebula bulutları
        nebulas.forEach { nebula ->
            paint.shader = RadialGradient(
                nebula.x, nebula.y, nebula.radius,
                nebula.color, Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
            paint.style = Paint.Style.FILL
            canvas.drawCircle(nebula.x, nebula.y, nebula.radius, paint)
            paint.shader = null
        }

        // Yıldızlar
        stars.forEach { star ->
            val twinkle = kotlin.math.sin(time * star.twinkleSpeed) * 0.3f + 0.7f
            val alpha = (star.brightness * twinkle * 255).toInt().coerceIn(0, 255)

            paint.color = Color.argb(alpha, 255, 255, 255)
            canvas.drawCircle(star.x, star.y, star.size, paint)
        }

        // Göktaşları
        shootingStars.forEach { shootingStar ->
            paint.color = Color.argb((shootingStar.alpha * 255).toInt(), 255, 255, 255)
            canvas.drawCircle(shootingStar.x, shootingStar.y, 3f, paint)

            // Trail
            paint.color = Color.argb((shootingStar.alpha * 100).toInt(), 200, 200, 255)
            canvas.drawLine(
                shootingStar.x, shootingStar.y,
                shootingStar.x - shootingStar.vx * 5,
                shootingStar.y - shootingStar.vy * 5,
                paint
            )
        }
    }

    private fun updateShootingStars() {
        // Yeni göktaşı ekle (rastgele)
        if (Random.nextFloat() < 0.02f && shootingStars.size < 3) {
            shootingStars.add(ShootingStar(
                x = Random.nextFloat() * width,
                y = 0f,
                vx = (Random.nextFloat() - 0.5f) * 10f,
                vy = Random.nextFloat() * 15f + 10f,
                alpha = 1f
            ))
        }

        // Mevcutları güncelle
        val iterator = shootingStars.iterator()
        while (iterator.hasNext()) {
            val star = iterator.next()
            star.x += star.vx
            star.y += star.vy
            star.alpha -= 0.02f

            if (star.y > height || star.alpha <= 0) {
                iterator.remove()
            }
        }
    }

    fun dispose() {
        animator?.cancel()
    }

    data class Star(
        var x: Float,
        var y: Float,
        val size: Float,
        val twinkleSpeed: Float,
        var brightness: Float
    )

    data class Nebula(
        var x: Float,
        var y: Float,
        val radius: Float,
        val color: Int
    )

    data class ShootingStar(
        var x: Float,
        var y: Float,
        val vx: Float,
        val vy: Float,
        var alpha: Float
    )
}