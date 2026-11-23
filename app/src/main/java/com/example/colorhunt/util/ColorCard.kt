package com.example.colorhunt.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.colorhunt.model.ColorItem
import com.example.colorhunt.model.FindRecord
import java.io.File
import java.util.UUID

/** A local, shareable PNG. It does not publish the record or upload the photo. */
object ColorCard {
    fun render(photoFile: File, record: FindRecord, target: ColorItem, overlay: Boolean, found: Boolean, caption: String): Bitmap {
        val photo = ColorPhoto.decode(photoFile, 1400)
        val bitmap = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val ink = Color.rgb(17, 17, 20)
        val muted = Color.rgb(110, 110, 120)
        val hex = if (found) record.foundHex else target.hex
        fun cover(destination: RectF) {
            val scale = maxOf(destination.width()/photo.width, destination.height()/photo.height)
            val width = photo.width*scale
            val height = photo.height*scale
            canvas.save()
            canvas.clipRect(destination)
            canvas.drawBitmap(photo, null, RectF(destination.centerX()-width/2, destination.centerY()-height/2,
                destination.centerX()+width/2, destination.centerY()+height/2), paint)
            canvas.restore()
        }
        fun text(value: String, x: Float, y: Float, size: Float, maxWidth: Float, bold: Boolean = false, color: Int = ink) {
            paint.color = color
            paint.typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            paint.textSize = size
            while (paint.measureText(value) > maxWidth && paint.textSize > 20f) paint.textSize -= 1f
            canvas.save()
            canvas.clipRect(x, y-size*1.3f, x+maxWidth, y+size*.3f)
            canvas.drawText(value, x, y, paint)
            canvas.restore()
        }
        fun brand(x: Float, y: Float) {
            text("ColorHunt", x, y, 30f, 165f, true)
        }
        try {
            canvas.drawColor(Color.WHITE)
            val label = (if (found) "발견한 색 " else "목표 색 ") + hex
            if (overlay) {
                cover(RectF(0f, 0f, 1080f, 1350f))
                canvas.save()
                canvas.rotate(-4f, 444f, 1118f)
                paint.color = Color.argb(185, 255, 255, 255)
                canvas.drawRect(332f, 944f, 532f, 992f, paint)
                paint.color = Color.WHITE
                canvas.drawRoundRect(RectF(64f, 966f, 824f, 1278f), 8f, 8f, paint)
                paint.color = Color.parseColor(hex)
                canvas.drawRect(103f, 1012f, 302f, 1232f, paint)
                text(target.name, 340f, 1088f, 68f, 450f, true)
                text("$label · ${record.similarityScore}점", 340f, 1148f, 30f, 452f, color = muted)
                text(caption, 340f, 1203f, 35f, 448f)
                brand(656f, 1250f)
                canvas.restore()
            } else {
                canvas.drawColor(Color.rgb(248, 247, 244))
                paint.color = Color.rgb(228, 228, 232)
                for (y in 196..1350 step 64) canvas.drawLine(0f, y.toFloat(), 1080f, y.toFloat(), paint)
                val day = java.time.Instant.ofEpochMilli(record.createdAt).atZone(java.time.ZoneId.systemDefault())
                text(day.format(java.time.format.DateTimeFormatter.ofPattern("yyyy. M. d")), 72f, 100f, 30f, 800f, true)
                canvas.save()
                canvas.rotate(2.5f, 540f, 640f)
                paint.color = Color.WHITE
                canvas.drawRect(138f, 238f, 942f, 1042f, paint)
                cover(RectF(160f, 260f, 920f, 1020f))
                paint.color = Color.argb(205, 243, 219, 152)
                canvas.drawRect(430f, 218f, 650f, 274f, paint)
                canvas.restore()
                paint.color = Color.WHITE
                canvas.drawRect(800f, 930f, 960f, 1090f, paint)
                paint.color = Color.parseColor(hex)
                canvas.drawRect(812f, 942f, 948f, 1078f, paint)
                text(target.name, 80f, 1150f, 80f, 800f, true)
                text(label, 84f, 1218f, 30f, 740f, color = muted)
                text("${record.similarityScore}점", 850f, 1218f, 44f, 160f, true)
                text(caption, 84f, 1284f, 42f, 900f)
                brand(840f, 1324f)
            }
            return bitmap
        } catch (e: Exception) {
            bitmap.recycle()
            throw e
        } finally { photo.recycle() }
    }

    fun writeShareFile(context: Context, bitmap: Bitmap): Uri {
        val directory = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        // Keep recent shares readable while the Android chooser or another app uses them.
        val cutoff = System.currentTimeMillis() - 7L*24*60*60*1000
        directory.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.delete() }
        val file = File(directory, "colorhunt-${UUID.randomUUID()}.png")
        try {
            file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it)) }
            return FileProvider.getUriForFile(context, context.packageName + ".colorcards", file)
        } catch (e: Exception) { file.delete(); throw e }
    }
}
