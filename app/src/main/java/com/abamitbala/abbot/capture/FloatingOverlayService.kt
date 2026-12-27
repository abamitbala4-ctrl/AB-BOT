package com.abamitbala.abbot.capture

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
import android.widget.TextView

class FloatingOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var floatingView: View? = null
    private lateinit var params: WindowManager.LayoutParams
    private var expanded = true

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showOverlay()
    }

    private fun showOverlay() {
        if (floatingView != null) return

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 10, 14, 12)
            setBackgroundColor(Color.rgb(35, 35, 45))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "AB BOT"
            textSize = 17f
            setTextColor(Color.WHITE)
            setPadding(4, 8, 18, 8)
        }

        val minimize = Button(this).apply {
            text = "−"
            setOnClickListener { togglePanel() }
        }

        val close = Button(this).apply {
            text = "X"
            setOnClickListener { stopSelf() }
        }

        header.addView(title)
        header.addView(minimize)
        header.addView(close)
        panel.addView(header)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val status = TextView(this).apply {
            text = "AB BOT Floating Panel\\nScreen analysis: Not connected\\nLive signal: Not available"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(5, 12, 5, 12)
        }

        val analyze = Button(this).apply {
            text = "Open AB BOT"
            setOnClickListener {
                val launchIntent = packageManager
                    .getLaunchIntentForPackage(packageName)
                launchIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (launchIntent != null) startActivity(launchIntent)
            }
        }

        content.addView(status)
        content.addView(analyze)
        panel.addView(content)

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 20
            y = 180
        }

        header.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var touchX = 0f
            private var touchY = 0f

            override fun onTouch(view: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = params.x
                        startY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = startX + (event.rawX - touchX).toInt()
                        params.y = startY + (event.rawY - touchY).toInt()
                        windowManager.updateViewLayout(panel, params)
                        return true
                    }
                }
                return false
            }
        })

        floatingView = panel
        windowManager.addView(panel, params)
    }

    private fun togglePanel() {
        val panel = floatingView as? LinearLayout ?: return
        if (panel.childCount < 2) return

        expanded = !expanded
        panel.getChildAt(1).visibility =
            if (expanded) View.VISIBLE else View.GONE
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int = START_NOT_STICKY

    override fun onDestroy() {
        floatingView?.let {
            if (it.isAttachedToWindow) {
                windowManager.removeView(it)
            }
        }
        floatingView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
