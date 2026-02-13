package com.feridcetin.goon_game.screens

import android.animation.ValueAnimator
import android.graphics.*
import android.os.Bundle
import android.view.LayoutInflater
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import androidx.fragment.app.Fragment
import com.feridcetin.goon_game.R

class LoadingScreenFragment : Fragment() {

    private lateinit var surfaceView: SurfaceView
    private var animator: ValueAnimator? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_loading, container, false)
        surfaceView = view.findViewById(R.id.loading_surface)

        setupSurface()
        return view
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
    }

    private fun startAnimation(holder: SurfaceHolder) {
        var progress = 0f

        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2000
            interpolator = LinearInterpolator()
            repeatCount = ValueAnimator.INFINITE

            addUpdateListener {
                progress = it.animatedValue as Float

                val canvas = holder.lockCanvas() ?: return@addUpdateListener
                try {
                    drawLoading(canvas, progress)
                } finally {
                    holder.unlockCanvasAndPost(canvas)
                }
            }
            start()
        }
    }

    private fun drawLoading(canvas: Canvas, progress: Float) {
        val width = canvas.width.toFloat()
        val height = canvas.height.toFloat()

        // Arka plan
        canvas.drawColor(Color.parseColor("#0B0B1E"))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // GOON yazısı
        paint.color = Color.parseColor("#E94560")
        paint.textSize = 120f
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.DEFAULT_BOLD

        val textY = height / 2 - 100
        canvas.drawText("GOON", width / 2, textY, paint)

        // Alt yazı
        paint.color = Color.WHITE
        paint.textSize = 40f
        canvas.drawText("Zeka ve Akıl Oyunu", width / 2, textY + 80, paint)

        // İlerleme çubuğu arka planı
        val barWidth = 600f
        val barHeight = 20f
        val barX = (width - barWidth) / 2
        val barY = textY + 200

        paint.color = Color.parseColor("#2A2A4A")
        paint.style = Paint.Style.FILL
        canvas.drawRect(barX, barY, barX + barWidth, barY + barHeight, paint)

        // İlerleme
        paint.color = Color.parseColor("#E94560")
        canvas.drawRect(barX, barY, barX + barWidth * progress, barY + barHeight, paint)

        // Yüzde
        paint.color = Color.WHITE
        paint.textSize = 30f
        canvas.drawText("${(progress * 100).toInt()}%", width / 2, barY + 50, paint)
    }

    override fun onDestroy() {
        animator?.cancel()
        super.onDestroy()
    }
}