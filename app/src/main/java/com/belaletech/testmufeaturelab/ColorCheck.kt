package com.belaletech.testmufeaturelab

import android.graphics.Bitmap
import android.graphics.Color

/**
 * Names the main colour of a picture, so a screen can show WHAT the camera saw.
 * TestMu AI injection tests use solid-colour media (red image, green video), so
 * "Main colour: Red" on screen proves the injected picture reached the app.
 */
object ColorCheck {
    fun describe(bmp: Bitmap): String {
        val counts = mutableMapOf<String, Int>()
        val steps = 40
        for (i in 0 until steps) for (j in 0 until steps) {
            val x = (bmp.width * (i + 0.5f) / steps).toInt().coerceIn(0, bmp.width - 1)
            val y = (bmp.height * (j + 0.5f) / steps).toInt().coerceIn(0, bmp.height - 1)
            val name = nameOf(bmp.getPixel(x, y))
            counts[name] = (counts[name] ?: 0) + 1
        }
        val (name, n) = counts.maxByOrNull { it.value }!!
        return "$name (${n * 100 / (steps * steps)}% of the picture)"
    }

    fun nameOf(c: Int): String {
        val hsv = FloatArray(3)
        Color.colorToHSV(c, hsv)
        val (h, s, v) = Triple(hsv[0], hsv[1], hsv[2])
        return when {
            v < 0.2f -> "Black"
            s < 0.25f -> if (v > 0.8f) "White" else "Gray"
            h < 15 || h >= 345 -> "Red"
            h < 45 -> "Orange"
            h < 70 -> "Yellow"
            h < 165 -> "Green"
            h < 200 -> "Cyan"
            h < 260 -> "Blue"
            h < 300 -> "Purple"
            else -> "Pink"
        }
    }
}
