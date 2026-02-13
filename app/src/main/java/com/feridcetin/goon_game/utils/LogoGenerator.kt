package com.feridcetin.goon_game.utils

// LogoGenerator.kt - Android'de çalıştırılacak
import android.graphics.*
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.LayerDrawable
import java.io.FileOutputStream

fun generateLogo() {
    val size = 512
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Arka plan - Derin uzay mavisi
    paint.color = Color.parseColor("#0B0B1E")
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)

    // Yıldızlar
    val random = java.util.Random()
    paint.color = Color.WHITE
    for (i in 0..50) {
        val x = random.nextFloat() * size
        val y = random.nextFloat() * size
        val radius = random.nextFloat() * 3f
        paint.alpha = (random.nextFloat() * 200 + 55).toInt()
        canvas.drawCircle(x, y, radius, paint)
    }
    paint.alpha = 255

    // Altıgen ana şekil
    val centerX = size / 2f
    val centerY = size / 2f
    val hexRadius = 180f

    val hexPath = Path().apply {
        for (i in 0..5) {
            val angle = Math.toRadians((60 * i - 30).toDouble())
            val x = centerX + hexRadius * kotlin.math.cos(angle).toFloat()
            val y = centerY + hexRadius * kotlin.math.sin(angle).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    // Altıgen gölge
    paint.color = Color.parseColor("#8B0000")
    paint.style = Paint.Style.FILL
    canvas.save()
    canvas.translate(8f, 8f)
    canvas.drawPath(hexPath, paint)
    canvas.restore()

    // Ana altıgen - Canlı kırmızı
    val gradient = LinearGradient(
        0f, 0f, size.toFloat(), size.toFloat(),
        Color.parseColor("#FF2E63"),
        Color.parseColor("#C70039"),
        Shader.TileMode.CLAMP
    )
    paint.shader = gradient
    canvas.drawPath(hexPath, paint)
    paint.shader = null

    // İç altıgen
    val innerHexPath = Path().apply {
        val innerRadius = 130f
        for (i in 0..5) {
            val angle = Math.toRadians((60 * i - 30).toDouble())
            val x = centerX + innerRadius * kotlin.math.cos(angle).toFloat()
            val y = centerY + innerRadius * kotlin.math.sin(angle).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    paint.color = Color.parseColor("#16213E")
    canvas.drawPath(innerHexPath, paint)

    // GOON yazısı
    paint.color = Color.WHITE
    paint.textSize = 80f
    paint.typeface = Typeface.create("sans-serif-bold", Typeface.BOLD)
    paint.textAlign = Paint.Align.CENTER

    val textY = centerY + 25f
    canvas.drawText("G", centerX - 45f, textY, paint)

    paint.color = Color.parseColor("#E94560")
    canvas.drawText("O", centerX, textY, paint)

    paint.color = Color.WHITE
    canvas.drawText("O", centerX + 45f, textY, paint)

    paint.color = Color.parseColor("#E94560")
    canvas.drawText("N", centerX + 90f, textY, paint)

    // Parlama efekti
    val glowPaint = Paint().apply {
        color = Color.parseColor("#FF6B9D")
        style = Paint.Style.STROKE
        strokeWidth = 6f
        maskFilter = BlurMaskFilter(20f, BlurMaskFilter.Blur.NORMAL)
    }
    canvas.drawPath(hexPath, glowPaint)

    // Kaydet
    FileOutputStream("ic_launcher.png").use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
}