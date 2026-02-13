package com.feridcetin.goon_game.ui

import android.graphics.Canvas
import android.graphics.Paint
import java.util.concurrent.CopyOnWriteArrayList

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val color: Int,
    val size: Float
)

data class SelectionEffect(
    var x: Float,
    var y: Float,
    var radius: Float,
    var alpha: Int,
    val color: Int,
    var expanding: Boolean = true
)

class EffectsManager {
    // Parçacıklar
    private val particles = CopyOnWriteArrayList<Particle>()
    // Seçim efektleri
    private val selectionEffects = CopyOnWriteArrayList<SelectionEffect>()

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // ✅ Seçim efekti ekle
    fun addSelectionEffect(x: Float, y: Float, color: Int) {
        selectionEffects.add(SelectionEffect(
            x = x,
            y = y,
            radius = 20f,
            alpha = 255,
            color = color,
            expanding = true
        ))
    }

    // ✅ Parçacık efekti ekle
    fun addParticle(x: Float, y: Float, color: Int, size: Float = 10f) {
        val angle = Math.random() * Math.PI * 2
        val speed = (Math.random() * 5 + 2).toFloat()
        particles.add(Particle(
            x = x,
            y = y,
            vx = kotlin.math.cos(angle).toFloat() * speed,
            vy = kotlin.math.sin(angle).toFloat() * speed,
            life = 1.0f,
            color = color,
            size = size
        ))
    }

    // ✅ Patlama efekti ekle
    fun addExplosion(x: Float, y: Float, color: Int, count: Int = 10) {
        repeat(count) {
            addParticle(x, y, color, (Math.random() * 15 + 5).toFloat())
        }
    }

    // ✅ Tüm efektleri güncelle ve çiz
    fun updateAndRender(canvas: Canvas, deltaTime: Float = 1f) {
        // Parçacıkları güncelle ve çiz
        val particleIterator = particles.iterator()
        while (particleIterator.hasNext()) {
            val particle = particleIterator.next()

            // Güncelle
            particle.x += particle.vx
            particle.y += particle.vy
            particle.vy += 0.3f // Yerçekimi
            particle.life -= 0.02f * deltaTime

            // Çiz
            if (particle.life > 0) {
                paint.color = particle.color
                paint.alpha = (particle.life * 255).toInt()
                paint.style = Paint.Style.FILL
                canvas.drawCircle(particle.x, particle.y, particle.size * particle.life, paint)
                paint.alpha = 255
            } else {
                particles.remove(particle)
            }
        }

        // Seçim efektlerini güncelle ve çiz
        val selectionIterator = selectionEffects.iterator()
        while (selectionIterator.hasNext()) {
            val effect = selectionIterator.next()

            // Animasyon
            if (effect.expanding) {
                effect.radius += 2f
                effect.alpha -= 5
                if (effect.radius > 60f) {
                    effect.expanding = false
                }
            } else {
                effect.radius -= 2f
                effect.alpha += 5
                if (effect.radius < 20f) {
                    effect.expanding = true
                }
            }

            // Çiz
            if (effect.alpha > 0) {
                paint.color = effect.color
                paint.alpha = effect.alpha
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                canvas.drawCircle(effect.x, effect.y, effect.radius, paint)
                paint.alpha = 255
            } else {
                selectionEffects.remove(effect)
            }
        }
    }

    // ✅ Belirli pozisyondaki seçim efektini kaldır
    fun removeSelectionEffect(x: Float, y: Float, tolerance: Float = 10f) {
        selectionEffects.removeAll {
            kotlin.math.abs(it.x - x) < tolerance && kotlin.math.abs(it.y - y) < tolerance
        }
    }

    fun clear() {
        particles.clear()
        selectionEffects.clear()
    }
}