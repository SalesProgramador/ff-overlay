package com.fox.gameoverlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

class OverlayView(context: Context) : View(context) {
    companion object {
        @Volatile private var current: List<Detection> = emptyList()
        fun updateDetections(d: List<Detection>) { current = d }
    }
    private val boxPaint = Paint().apply {
        color = Color.parseColor("#FF3B3B"); style = Paint.Style.STROKE
        strokeWidth = 3f; isAntiAlias = true
    }
    private val headPaint = Paint().apply {
        color = Color.parseColor("#FFD700"); style = Paint.Style.FILL; isAntiAlias = true
    }
    private val fovPaint = Paint().apply {
        color = Color.parseColor("#55FFAA"); style = Paint.Style.STROKE
        strokeWidth = 2f; isAntiAlias = true
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!Config.espEnabled) return
        canvas.drawCircle(Config.screenW / 2f, Config.screenH / 2f, Config.fovRadius, fovPaint)
        for (d in current) {
            canvas.drawRect(d.left, d.top, d.right, d.bottom, boxPaint)
            canvas.drawCircle(d.headX, d.headY, 8f, headPaint)
        }
        invalidate()
    }
}
