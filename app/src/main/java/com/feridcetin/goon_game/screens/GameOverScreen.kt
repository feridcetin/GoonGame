package com.feridcetin.goon_game.screens

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.feridcetin.goon_game.MainActivity
import com.feridcetin.goon_game.logic.Player
import kotlin.math.sin
import kotlin.random.Random

class GameOverScreen(
    context: Context,
    private val winner: Player,
    private val purpleScore: Int,
    private val tealScore: Int,
    private val onRestart: () -> Unit,
    private val onMenu: () -> Unit
) : SurfaceView(context), SurfaceHolder.Callback {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val particles = mutableListOf<Particle>()
    private var thread: GameOverThread? = null

    data class Particle(
        var x: Float, var y: Float,
        val vx: Float, val vy: Float,
        val color: Int, val size: Float,
        var alpha: Float = 1f
    )

    init {
        holder.addCallback(this)
        createParticles()
    }

    private fun createParticles() {
        repeat(100) {
            particles.add(Particle(
                x = Random.nextFloat() * width,
                y = Random.nextFloat() * height,
                vx = (Random.nextFloat() - 0.5f) * 4,
                vy = -Random.nextFloat() * 5 - 2,
                color = if (winner == Player.PURPLE)
                    Color.parseColor("#E94560")
                else
                    Color.parseColor("#0F3460"),
                size = Random.nextFloat() * 8 + 2
            ))
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        thread = GameOverThread(holder).apply { start() }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        thread?.stopThread()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            val height = height.toFloat()

            when {
                event.y > height * 0.65f && event.y < height * 0.75f -> onRestart()
                event.y > height * 0.75f -> onMenu()
            }
        }
        return true
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()

        // Arka plan
        canvas.drawColor(Color.parseColor("#0B0B1E"))

        // Partiküller
        particles.forEach { p ->
            p.x += p.vx
            p.y += p.vy
            p.alpha -= 0.01f

            if (p.y < 0 || p.alpha <= 0) {
                p.y = h + 10
                p.x = Random.nextFloat() * w
                p.alpha = 1f
            }

            paint.color = Color.argb((p.alpha * 255).toInt(), Color.red(p.color), Color.green(p.color), Color.blue(p.color))
            canvas.drawCircle(p.x, p.y, p.size, paint)
        }

        // Kazanan metni
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.DEFAULT_BOLD

        val winnerText = if (winner == Player.PURPLE) "MOR KAZANDI!" else "TEAL KAZANDI!"
        val pulse = (sin(System.currentTimeMillis() % 2000 / 2000.0 * Math.PI * 2) + 1) / 2

        // Glow
        for (i in 3 downTo 0) {
            paint.color = Color.argb((80 - i * 20) * pulse.toInt(), 233, 69, 96)
            paint.textSize = 90f + i * 10
            canvas.drawText(winnerText, w / 2, h / 3, paint)
        }

        // Ana metin
        paint.color = Color.WHITE
        paint.textSize = 90f
        canvas.drawText(winnerText, w / 2, h / 3, paint)

        // Skor
        paint.color = Color.LTGRAY
        paint.textSize = 50f
        canvas.drawText("MOR: $purpleScore - TEAL: $tealScore", w / 2, h / 2, paint)

        // Butonlar
        drawButton(canvas, "🔄 Yeniden Oyna", w / 2, h * 0.7f)
        drawButton(canvas, "🏠 Ana Menü", w / 2, h * 0.8f)
    }

    private fun drawButton(canvas: Canvas, text: String, x: Float, y: Float) {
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

    inner class GameOverThread(private val surfaceHolder: SurfaceHolder) : Thread() {
        private var running = true

        fun stopThread() {
            running = false
            try { join() } catch (e: InterruptedException) { }
        }

        override fun run() {
            while (running) {
                val canvas = surfaceHolder.lockCanvas() ?: continue
                try {
                    draw(canvas)
                } finally {
                    surfaceHolder.unlockCanvasAndPost(canvas)
                }
                sleep(16)
            }
        }
    }
}