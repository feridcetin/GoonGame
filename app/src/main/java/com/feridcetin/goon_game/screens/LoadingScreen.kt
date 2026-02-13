package com.feridcetin.goon_game.screens

import android.content.Context
import android.graphics.*
import android.view.SurfaceHolder
import android.view.SurfaceView

class LoadingScreen(
    context: Context,
    private val onComplete: () -> Unit
) : SurfaceView(context), SurfaceHolder.Callback {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var thread: LoadingThread? = null
    private var progress = 0f
    private var isComplete = false

    init {
        holder.addCallback(this)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        thread = LoadingThread(holder).apply { start() }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        thread?.stopThread()
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()

        // Arka plan
        canvas.drawColor(Color.parseColor("#0B0B1E"))

        // GOON yazısı
        paint.color = Color.parseColor("#E94560")
        paint.textSize = 120f
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.DEFAULT_BOLD

        val textY = h / 2 - 100
        canvas.drawText("GOON", w / 2, textY, paint)

        // Alt yazı
        paint.color = Color.WHITE
        paint.textSize = 40f
        canvas.drawText("Zeka ve Akıl Oyunu", w / 2, textY + 80, paint)

        // İlerleme çubuğu
        val barWidth = 600f
        val barHeight = 20f
        val barX = (w - barWidth) / 2
        val barY = textY + 200

        paint.color = Color.parseColor("#2A2A4A")
        paint.style = Paint.Style.FILL
        canvas.drawRect(barX, barY, barX + barWidth, barY + barHeight, paint)

        paint.color = Color.parseColor("#E94560")
        canvas.drawRect(barX, barY, barX + barWidth * progress, barY + barHeight, paint)

        // Yüzde
        paint.color = Color.WHITE
        paint.textSize = 30f
        canvas.drawText("${(progress * 100).toInt()}%", w / 2, barY + 50, paint)
    }

    inner class LoadingThread(private val surfaceHolder: SurfaceHolder) : Thread() {
        private var running = true

        fun stopThread() {
            running = false
            try { join() } catch (e: InterruptedException) { }
        }

        override fun run() {
            while (running && !isComplete) {
                val canvas = surfaceHolder.lockCanvas() ?: continue

                try {
                    draw(canvas)
                } finally {
                    surfaceHolder.unlockCanvasAndPost(canvas)
                }

                // İlerlemeyi artır
                progress += 0.02f
                if (progress >= 1f) {
                    progress = 1f
                    isComplete = true
                    post { onComplete() }
                }

                sleep(50) // 2 saniye toplam
            }
        }
    }
}