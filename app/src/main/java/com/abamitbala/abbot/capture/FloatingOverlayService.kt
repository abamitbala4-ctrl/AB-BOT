package com.abamitbala.abbot.capture

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class FloatingOverlayService : Service() {

    private lateinit var wm: WindowManager
    private var panel: LinearLayout? = null
    private lateinit var params: WindowManager.LayoutParams
    private lateinit var status: TextView

    private var expanded = true
    private var receiverRegistered = false

    private val resultReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            status.text = intent?.getStringExtra("result")
                ?: "Analysis result unavailable"
        }
    }

    override fun onCreate() {
        super.onCreate()

        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        registerResultReceiver()
        showOverlay()
    }

    private fun registerResultReceiver() {
        val filter = IntentFilter(ScreenCaptureService.ACTION_RESULT)

        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(
                resultReceiver,
                filter,
                RECEIVER_NOT_EXPORTED
            )
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(resultReceiver, filter)
        }

        receiverRegistered = true
    }

    private fun showOverlay() {
        if (panel != null) return

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 10)
            setBackgroundColor(Color.rgb(30, 34, 45))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "AB BOT"
            textSize = 17f
            setTextColor(Color.WHITE)
            setPadding(5, 8, 15, 8)
        }

        val minimize = Button(this).apply {
            text = "−"
            setOnClickListener {
                togglePanel()
            }
        }

        val close = Button(this).apply {
            text = "X"
            setOnClickListener {
                stopSelf()
            }
        }

        header.addView(title)
        header.addView(minimize)
        header.addView(close)

        root.addView(header)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        status = TextView(this).apply {
            text = "Screen Capture: Waiting for permission\nLive Signal: Not available"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(6, 12, 6, 12)
        }

        val analyze = Button(this).apply {
            text = "ANALYZE"

            setOnClickListener {
                status.text = "Requesting fresh screenshot..."

                val captureIntent = Intent(
                    this@FloatingOverlayService,
                    ScreenCaptureService::class.java
                ).apply {
                    action = ScreenCaptureService.ACTION_CAPTURE
                }

                try {
                    startService(captureIntent)
                } catch (e: Exception) {
                    status.text =
                        "Capture request failed: ${e.message}"
                }
            }
        }

        val openApp = Button(this).apply {
            text = "OPEN AB BOT"

            setOnClickListener {
                val launchIntent =
                    packageManager.getLaunchIntentForPackage(packageName)

                launchIntent?.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
                )

                if (launchIntent != null) {
                    startActivity(launchIntent)
                }
            }
        }

        content.addView(status)
        content.addView(analyze)
        content.addView(openApp)

        root.addView(content)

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

            override fun onTouch(
                view: View,
                event: MotionEvent
            ): Boolean {

                when (event.action) {

                    MotionEvent.ACTION_DOWN -> {
                        startX = params.x
                        startY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        return true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        params.x =
                            startX + (event.rawX - touchX).toInt()

                        params.y =
                            startY + (event.rawY - touchY).toInt()

                        wm.updateViewLayout(root, params)
                        return true
                    }
                }

                return false
            }
        })

        panel = root
        wm.addView(root, params)
    }

    private fun togglePanel() {
        val currentPanel = panel ?: return

        if (currentPanel.childCount < 2) return

        expanded = !expanded

        currentPanel.getChildAt(1).visibility =
            if (expanded) View.VISIBLE else View.GONE
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int = START_NOT_STICKY

    override fun onDestroy() {
        if (receiverRegistered) {
            unregisterReceiver(resultReceiver)
            receiverRegistered = false
        }

        panel?.let {
            if (it.isAttachedToWindow) {
                wm.removeView(it)
            }
        }

        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
