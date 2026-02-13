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
import android.view.animation.DecelerateInterpolator
import androidx.fragment.app.Fragment
import com.feridcetin.goon_game.MainActivity
import com.feridcetin.goon_game.R

class MainMenuFragment : Fragment() {

    private lateinit var surfaceView: SurfaceView
    private var animator: ValueAnimator? = null
    private var glowPhase = 0f

    // Buton alanları
    private val buttons = mutableListOf<Button>()

    data class Button(
        val text: String,
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val onClick: () -> Unit
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_main_menu, container, false)
        surfaceView = view.findViewById(R.id.menu_surface)

        setupSurface()
        setupButtons()
        return view
    }

    private fun setupButtons() {
        val activity = requireActivity() as MainActivity
        val width = surfaceView.width.toFloat()
        val height = surfaceView.height.toFloat()

        val centerX = width / 2
        val btnY = height / 2 + 100

        buttons.apply {
            clear()
            add(Button("🤖 AI ile Oyna", centerX, btnY, 500f, 100f) {
                activity.startGame(aiMode = true)
            })
            add(Button("👥 İki Kişi Oyna", centerX, btnY + 150, 500f, 100f) {
                activity.startGame(aiMode = false)
            })
            add(Button("❓ Nasıl Oynanır", centerX, btnY + 300, 500f, 100f) {
                // Yardım ekranı
            })
        }
    }

    private fun setupSurface() {
        surfaceView.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                startAnimation(holder)
            }
            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                setupButtons()
            }
            override fun surfaceDestroyed(holder: SurfaceHolder) {
                animator?.cancel()
            }
        })

        surfaceView.setOnTouchListener { _, event ->
            handleTouch(event)
            true
        }
    }

    private fun startAnimation(holder: SurfaceHolder) {
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 3000
            repeatCount = ValueAnimator.INFINITE
            interpolator = DecelerateInterpolator()

            addUpdateListener {
                glowPhase = it.animatedValue as Float

                val canvas = holder.lockCanvas() ?: return@addUpdateListener
                try {
                    drawMenu(canvas)
                } finally {
                    holder.unlockCanvasAndPost(canvas)
                }
            }
            start()
        }
    }

    private fun drawMenu(canvas: Canvas) {
        val width = canvas.width.toFloat()
        val height = canvas.height.toFloat()

        // Arka plan
        canvas.drawColor(Color.parseColor("#0B0B1E"))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // GOON başlığı - glow efekti
        val glowIntensity = (kotlin.math.sin(glowPhase * Math.PI * 2) + 1) / 2

        for (i in 3 downTo 0) {
            val alpha = (50 - i * 15) * glowIntensity
            paint.color = Color.argb(alpha.toInt(), 233, 69, 96)
            paint.textSize = 140f + i * 10
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.DEFAULT_BOLD

            canvas.drawText("GOON", width / 2, height / 3, paint)
        }

        // Ana başlık
        paint.color = Color.WHITE
        paint.textSize = 140f
        canvas.drawText("GOON", width / 2, height / 3, paint)

        // Alt başlık
        paint.color = Color.LTGRAY
        paint.textSize = 40f
        canvas.drawText("Zeka ve Akıl Oyunu", width / 2, height / 3 + 80, paint)

        // Butonlar
        buttons.forEach { button ->
            drawButton(canvas, button, paint)
        }

        // Alt bilgi
        paint.color = Color.DKGRAY
        paint.textSize = 24f
        canvas.drawText("© 2026 GOON Game", width / 2, height - 50, paint)
    }

    private fun drawButton(canvas: Canvas, button: Button, paint: Paint) {
        // Buton arka planı
        val rect = RectF(
            button.x - button.width / 2,
            button.y - button.height / 2,
            button.x + button.width / 2,
            button.y + button.height / 2
        )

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
        canvas.drawText(button.text, button.x, button.y + 15, paint)
    }

    private fun handleTouch(event: MotionEvent) {
        if (event.action == MotionEvent.ACTION_DOWN) {
            buttons.forEach { button ->
                if (event.x >= button.x - button.width / 2 &&
                    event.x <= button.x + button.width / 2 &&
                    event.y >= button.y - button.height / 2 &&
                    event.y <= button.y + button.height / 2
                ) {
                    button.onClick()
                }
            }
        }
    }

    override fun onDestroy() {
        animator?.cancel()
        super.onDestroy()
    }
}