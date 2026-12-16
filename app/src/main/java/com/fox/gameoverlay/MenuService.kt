package com.fox.gameoverlay

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView

class MenuService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var panel: LinearLayout

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#CC0A1A0C"))
            setPadding(24, 24, 24, 24)
        }

        val title = TextView(this).apply {
            text = "FF-Overlay"; setTextColor(Color.parseColor("#4ADE80"))
            textSize = 12f
        }
        panel.addView(title)

        val swAim = Switch(this).apply {
            text = "AIMBOT"; setTextColor(Color.WHITE)
            isChecked = Config.aimbotEnabled
            setOnCheckedChangeListener { _, on -> Config.aimbotEnabled = on }
        }
        panel.addView(swAim)

        val swEsp = Switch(this).apply {
            text = "ESP"; setTextColor(Color.WHITE)
            isChecked = Config.espEnabled
            setOnCheckedChangeListener { _, on -> Config.espEnabled = on }
        }
        panel.addView(swEsp)

        val btnClose = Button(this).apply {
            text = "Fechar"; setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#B91C1C"))
            setOnClickListener { stopSelf() }
        }
        panel.addView(btnClose)

        val params = WindowManager.LayoutParams(
            280, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 20; y = 200
        }

        // arrastar o painel
        panel.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0; private var initialY = 0
            private var initialTouchX = 0f; private var initialTouchY = 0f
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x; initialY = params.y
                        initialTouchX = e.rawX; initialTouchY = e.rawY; return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initialX + (e.rawX - initialTouchX).toInt()
                        params.y = initialY + (e.rawY - initialTouchY).toInt()
                        wm.updateViewLayout(panel, params); return true
                    }
                }
                return false
            }
        })

        wm.addView(panel, params)

        // listener invisivel de toque para o triggerOnTouch
        val touchView = View(this)
        val tp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        // usa AccessibilityService para detectar toque real â€” ver AimAccessibilityService
        touchView.setOnTouchListener { _, e ->
            Config.touchActive = e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_MOVE
            false
        }
    }

    override fun onDestroy() {
        if (::panel.isInitialized) wm.removeView(panel)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
