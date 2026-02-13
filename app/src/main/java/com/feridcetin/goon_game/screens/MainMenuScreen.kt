package com.feridcetin.goon_game.screens

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.math.sin

class MainMenuScreen(
    context: Context,
    private val onAIPlay: () -> Unit,
    private val onTwoPlayer: () -> Unit
) : SurfaceView(context), SurfaceHolder.Callback {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var thread: MenuThread? = null
    private var glowPhase = 0f

    private val buttons = mutableListOf<Button>()

    data class Button(
        val text: String,
        val x: Float, val y: Float,
        val width: Float, val height: Float,
        val onClick: () -> Unit
    )

    init {
        holder.addCallback(this)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        setupButtons()
        thread = MenuThread(holder).apply { start() }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        setupButtons()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        thread?.stopThread()
    }

    private fun setupButtons() {
        val w = width.toFloat()
        val h = height.toFloat()
        val centerX = w / 2
        val startY = h / 2 + 100

        buttons.apply {
            clear()
            add(Button("🤖 AI ile Oyna", centerX, startY, 500f, 100f, onAIPlay))
            add(Button("👥 İki Kişi Oyna", centerX, startY + 150, 500f, 100f, onTwoPlayer))
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            buttons.forEach { btn ->
                if (event.x in (btn.x - btn.width/2)..(btn.x + btn.width/2) &&
                    event.y in (btn.y - btn.height/2)..(btn.y + btn.height/2)) {
                    btn.onClick()
                    return true
                }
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

        // Glow efekti
        val glowIntensity = (sin(glowPhase * Math.PI * 2) + 1) / 2

        // GOON başlık - glow
        for (i in 3 downTo 0) {
            paint.color = Color.argb((50 - i * 15) * glowIntensity.toInt(), 233, 69, 96)
            paint.textSize = 140f + i * 10
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText("GOON", w / 2, h / 3, paint)
        }

        // Ana başlık
        paint.color = Color.WHITE
        paint.textSize = 140f
        canvas.drawText("GOON", w / 2, h / 3, paint)

        // Alt başlık
        paint.color = Color.LTGRAY
        paint.textSize = 40f
        canvas.drawText("Zeka ve Akıl Oyunu", w / 2, h / 3 + 80, paint)

        // Butonlar
        buttons.forEach { drawButton(canvas, it) }
    }

    private fun drawButton(canvas: Canvas, btn: Button) {
        val rect = RectF(
            btn.x - btn.width / 2, btn.y - btn.height / 2,
            btn.x + btn.width / 2, btn.y + btn.height / 2
        )

        // Arka plan
        paint.color = Color.parseColor("#1A1A3A")
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(rect, 20f, 20f, paint)

        // Kenar
        paint.color = Color.parseColor("#E94560")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawRoundRect(rect, 20f, 20f, paint)

        // Metin
        paint.color = Color.WHITE
        paint.style = Paint.Style.FILL
        paint.textSize = 40f
        canvas.drawText(btn.text, btn.x, btn.y + 15, paint)
    }

    inner class MenuThread(private val surfaceHolder: SurfaceHolder) : Thread() {
        private var running = true

        fun stopThread() {
            running = false
            try { join() } catch (e: InterruptedException) { }
        }

        override fun run() {
            while (running) {
                val canvas = surfaceHolder.lockCanvas() ?: continue
                try {
                    glowPhase += 0.005f
                    draw(canvas)
                } finally {
                    surfaceHolder.unlockCanvasAndPost(canvas)
                }
                sleep(16)
            }
        }
    }
}