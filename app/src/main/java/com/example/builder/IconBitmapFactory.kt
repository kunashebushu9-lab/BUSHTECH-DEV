package com.example.builder

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import java.io.ByteArrayOutputStream

object IconBitmapFactory {

  private val DENSITY_PATHS = listOf(
    "res/mipmap-mdpi-v4/ic_launcher.png" to 48,
    "res/mipmap-hdpi-v4/ic_launcher.png" to 72,
    "res/mipmap-xhdpi-v4/ic_launcher.png" to 96,
    "res/mipmap-xxhdpi-v4/ic_launcher.png" to 144,
    "res/mipmap-xxxhdpi-v4/ic_launcher.png" to 192
  )

  fun generateMipmapPngs(context: Context, spec: AppBuildSpec): Map<String, ByteArray> {
    val master = createMasterBitmap(context, spec, 512)
    return try {
      DENSITY_PATHS.associate { (zipPath, size) ->
        val scaled = Bitmap.createScaledBitmap(master, size, size, true)
        val bytes = ByteArrayOutputStream().use { out ->
          scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
          out.toByteArray()
        }
        if (scaled !== master) scaled.recycle()
        zipPath to bytes
      }
    } finally {
      master.recycle()
    }
  }

  fun createShortcutBitmap(context: Context, spec: AppBuildSpec): Bitmap {
    return createMasterBitmap(context, spec, 192)
  }

  private fun createMasterBitmap(context: Context, spec: AppBuildSpec, size: Int): Bitmap {
    val fromUri = spec.iconUriString?.let { uriStr ->
      runCatching {
        val uri = Uri.parse(uriStr)
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream)
        }
      }.getOrNull()
    }

    if (fromUri != null) {
      val cropped = centerCropSquare(fromUri, size)
      if (cropped !== fromUri) fromUri.recycle()
      return applyRoundedMask(cropped, size * 0.22f)
    }

    return renderMonogramIcon(spec, size)
  }

  private fun centerCropSquare(src: Bitmap, targetSize: Int): Bitmap {
    val minDim = minOf(src.width, src.height)
    val left = (src.width - minDim) / 2
    val top = (src.height - minDim) / 2
    val square = Bitmap.createBitmap(src, left, top, minDim, minDim)
    val scaled = Bitmap.createScaledBitmap(square, targetSize, targetSize, true)
    if (square !== src) square.recycle()
    return scaled
  }

  private fun applyRoundedMask(src: Bitmap, radius: Float): Bitmap {
    val output = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val rect = Rect(0, 0, src.width, src.height)
    val rectF = RectF(rect)
    canvas.drawRoundRect(rectF, radius, radius, paint)
    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
    canvas.drawBitmap(src, rect, rect, paint)
    src.recycle()
    return output
  }

  private fun renderMonogramIcon(spec: AppBuildSpec, size: Int): Bitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val bg = parseColorSafe(spec.splashColorHex, Color.parseColor("#0B1110"))
    val accent = parseColorSafe(spec.themeColorHex, Color.parseColor("#10E88A"))

    val pad = size * 0.04f
    val corner = size * 0.24f
    val rect = RectF(pad, pad, size - pad, size - pad)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        0f, 0f, size.toFloat(), size.toFloat(),
        bg,
        blendColor(bg, accent, 0.22f),
        Shader.TileMode.CLAMP
      )
    }
    canvas.drawRoundRect(rect, corner, corner, bgPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = size * 0.035f
      color = accent
    }
    canvas.drawRoundRect(rect, corner, corner, borderPaint)

    val initials = spec.appName
      .trim()
      .split(Regex("\\s+"))
      .filter { it.isNotEmpty() }
      .take(2)
      .joinToString("") { it.first().uppercaseChar().toString() }
      .ifEmpty { "BB" }

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accent
      textSize = size * 0.42f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    val fm = textPaint.fontMetrics
    val textY = size / 2f - (fm.ascent + fm.descent) / 2f
    canvas.drawText(initials, size / 2f, textY, textPaint)

    // Small tech badge dot in bottom-right
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#FFB547")
    }
    canvas.drawCircle(size * 0.77f, size * 0.77f, size * 0.07f, dotPaint)
    return bmp
  }

  private fun parseColorSafe(hex: String, fallback: Int): Int {
    return try {
      Color.parseColor(hex)
    } catch (_: Exception) {
      fallback
    }
  }

  private fun blendColor(base: Int, tint: Int, ratio: Float): Int {
    val inv = 1f - ratio
    val r = (Color.red(base) * inv + Color.red(tint) * ratio).toInt().coerceIn(0, 255)
    val g = (Color.green(base) * inv + Color.green(tint) * ratio).toInt().coerceIn(0, 255)
    val b = (Color.blue(base) * inv + Color.blue(tint) * ratio).toInt().coerceIn(0, 255)
    return Color.rgb(r, g, b)
  }
}
