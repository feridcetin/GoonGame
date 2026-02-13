package com.feridcetin.goon_game.screens

import android.animation.ValueAnimator
import android.graphics.*
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.feridcetin.goon_game.MainActivity
import com.feridcetin.goon_game.R
import com.feridcetin.goon_game.logic.Player
import kotlin.random.Random

class GameOverScreenFragment : Fragment() {

    private lateinit var surfaceView: SurfaceView
    private var animator: ValueAnimator? = null
    private val particles = mutableListOf<Particle>()

    data class Particle(
        var x: Float, var y: Float,
        val vx: Float, val vy: Float,
        val color: Int, val size: Float,
        var alpha: Float = 1f
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_game_over, container, false)
        surfaceView = view.findViewById(R.id.game_over_surface)

        createParticles()
        setupSurface()
        return view
    }

    private fun createParticles() {
        val width = surfaceView.width.toFloat()
        val height = surfaceView.height.toFloat()

        repeat(100) {
            particles.add(Particle(
                x = Random.nextFloat() * width,
                y = Random.nextFloat() * height,
                vx = (Random.nextFloat() - 0.5f) * 4,
                vy = -Random.nextFloat() * 5 - 2,
                color = if (Random.nextBoolean()) Color.parseColor("#E94560") else Color.parseColor("#0F3460"),
                size = Random.nextFloat() * 8 + 2
            ))
        }
    }

    private fun setupSurface() {
        surfaceView.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                startAnimation(holder)
            }
            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
            override fun surfaceDestroyed(holder: SurfaceHolder) {
                animator?.cancel()
            }
        })

        surfaceView.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                handleTouch(event.x, event.y)
            }
            true
        }
    }

    private fun startAnimation(holder: SurfaceHolder) {
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 3000
            repeatCount = ValueAnimator.INFINITE

            addUpdateListener {
                updateParticles()

                val canvas = holder.lockCanvas() ?: return@addUpdateListener
                try {
                    drawGameOver(canvas)
                } finally {
                    holder.unlockCanvasAndPost(canvas)
                }
            }
            start()
        }
    }

    private fun updateParticles() {
        val width = surfaceView.width.toFloat()
        val height = surfaceView.height.toFloat()

        particles.forEach { p ->
            p.x += p.vx
            p.y += p.vy
            p.alpha -= 0.01f

            if (p.y < 0 || p.alpha <= 0) {
                p.y = height + 10
                p.x = Random.nextFloat() * width
                p.alpha = 1f
            }
        }
    }

    private fun drawGameOver(canvas: Canvas) {
        val width = canvas.width.toFloat()
        val height = canvas.height.toFloat()

        // Arka plan
        canvas.drawColor(Color.parseColor("#0B0B1E"))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Partiküller
        particles.forEach { p ->
            paint.color = Color.argb((p.alpha * 255).toInt(), Color.red(p.color), Color.green(p.color), Color.blue(p.color))
            canvas.drawCircle(p.x, p.y, p.size, paint)
        }

        // Kazanan metni
        val activity = requireActivity() as MainActivity
        val winner = Player.PURPLE // Gerçek kazanan bilgisi alınmalı

        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.DEFAULT_BOLD

        val pulse = (kotlin.math.sin(System.currentTimeMillis() % 2000 / 2000.0 * Math.PI * 2) + 1) / 2

        // Glow efekti
        for (i in 3 downTo 0) {
            val alpha = (80 - i * 20) * pulse
            paint.color = Color.argb(alpha.toInt(), 233, 69, 96)
            paint.textSize = 100f + i * 15
            canvas.drawText("TEBRİKLER!", width / 2, height / 3, paint)
        }

        // Ana metin
        paint.color = Color.WHITE
        paint.textSize = 100f
        canvas.drawText("TEBRİKLER!", width / 2, height / 3, paint)

        // Skor
        paint.color = Color.LTGRAY
        paint.textSize = 50f
        canvas.drawText("MOR: 5 - TEAL: 3", width / 2, height / 2, paint)

        // Butonlar
        drawButton(canvas, "🔄 Yeniden Oyna", width / 2, height * 0.7f, paint)
        drawButton(canvas, "🏠 Ana Menü", width / 2, height * 0.8f, paint)
    }

    private fun drawButton(canvas: Canvas, text: String, x: Float, y: Float, paint: Paint) {
        val rect = RectF(x - 250f, y - 50f, x + 250f, y + 50f)

        paint.color = Color.parseColor("#1A1A3A")
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(rect, 25f, 25f, paint)

        paint.color = Color.parseColor("#E94560")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawRoundRect(rect, 25f, 25f, paint)

        paint.color = Color.WHITE
        paint.style = Paint.Style.FILL
        paint.textSize = 40f
        canvas.drawText(text, x, y + 15, paint)
    }

    private fun handleTouch(x: Float, y: Float) {
        val height = surfaceView.height.toFloat()
        val activity = requireActivity() as MainActivity

        when {
            y > height * 0.65f && y < height * 0.75f -> activity.restartGame()
            y > height * 0.75f && y < height * 0.85f -> activity.returnToMenu()
        }
    }

    override fun onDestroy() {
        animator?.cancel()
        super.onDestroy()
    }
}