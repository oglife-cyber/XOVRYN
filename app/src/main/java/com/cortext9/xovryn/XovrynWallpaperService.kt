package com.cortext9.xovryn

import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import kotlin.math.sin

class XovrynWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = MoonEngine()

    inner class MoonEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val bitmap by lazy { assets.open("xovryn_wallpaper.png").use { BitmapFactory.decodeStream(it) } }
        private var visible = false
        private val task = object : Runnable {
            override fun run() { if (visible) { drawFrame(); handler.postDelayed(this, 33L) } }
        }
        override fun onVisibilityChanged(isVisible: Boolean) {
            visible = isVisible; handler.removeCallbacks(task); if (visible) handler.post(task)
        }
        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height); drawFrame()
        }
        private fun drawFrame() {
            var canvas: Canvas? = null
            try {
                canvas = surfaceHolder.lockCanvas()
                if (canvas != null) {
                    val w = canvas.width.toFloat(); val h = canvas.height.toFloat()
                    val scale = maxOf(w / bitmap.width, h / bitmap.height)
                    val sw = bitmap.width * scale; val sh = bitmap.height * scale
                    val t = System.currentTimeMillis() / 1000.0
                    val dx = (sin(t / 18.0) * 9.0).toFloat(); val dy = (sin(t / 24.0) * 12.0).toFloat()
                    val matrix = Matrix().apply { setScale(scale, scale); postTranslate((w-sw)/2f + dx, (h-sh)/2f + dy) }
                    canvas.drawColor(0xFF08051C.toInt()); canvas.drawBitmap(bitmap, matrix, paint)
                }
            } catch (_: Exception) {
            } finally { if (canvas != null) surfaceHolder.unlockCanvasAndPost(canvas) }
        }
        override fun onDestroy() { visible = false; handler.removeCallbacks(task); super.onDestroy() }
    }
}
