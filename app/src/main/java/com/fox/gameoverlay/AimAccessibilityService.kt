package com.fox.gameoverlay

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import kotlin.math.sqrt
import kotlin.random.Random

class AimAccessibilityService : AccessibilityService() {
    companion object { @Volatile var instance: AimAccessibilityService? = null }
    private var lastAim = 0L
    override fun onServiceConnected() { instance = this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    fun aim(detections: List<Detection>) {
        if (Config.triggerOnTouch && !Config.touchActive) return
        if (detections.isEmpty()) return
        val now = System.currentTimeMillis()
        if (now - lastAim < 16) return
        lastAim = now
        val cx = Config.screenW / 2f; val cy = Config.screenH / 2f
        val t = detections.filter { it.score >= 0.5f }
            .minByOrNull { (it.headX - cx) * (it.headX - cx) + (it.headY - cy) * (it.headY - cy) } ?: return
        val dx = t.headX - cx; val dy = t.headY - cy
        if (sqrt(dx * dx + dy * dy) > Config.fovRadius) return
        if (sqrt(dx * dx + dy * dy) < 12f) return
        val path = Path(); path.moveTo(cx, cy)
        for (i in 1..6) {
            val f = i / 6f
            val e = (1 - (1 - f) * (1 - f) * (1 - f)) * Config.aimSpeed
            val jx = if (Config.humanize) Random.nextFloat() * 1.8f - 0.9f else 0f
            val jy = if (Config.humanize) Random.nextFloat() * 1.8f - 0.9f else 0f
            path.lineTo(cx + dx * e + jx, cy + dy * e + jy)
        }
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, (60 + Random.nextInt(0, 25)).toLong()))
            .build()
        dispatchGesture(g, null, null)
    }
}
