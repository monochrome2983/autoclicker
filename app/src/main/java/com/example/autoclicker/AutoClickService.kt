package com.example.autoclicker

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class AutoClickService : AccessibilityService() {

    companion object {
        var instance: AutoClickService? = null
        var targetCps: Int = 50
    }

    private lateinit var windowManager: WindowManager

    private var controlPanel: LinearLayout? = null
    private var controlParams: WindowManager.LayoutParams? = null
    private var playPauseBtn: Button? = null
    private var settingsContainer: LinearLayout? = null

    private var targetBall: View? = null
    private var ballParams: WindowManager.LayoutParams? = null

    private var isClicking = false
    private var isSettingsOpen = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    fun toggleOverlays() {
        if (controlPanel != null || targetBall != null) {
            removeAllOverlays()
        } else {
            createTargetBall()
            createControlPanel()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createTargetBall() {
        val ballSize = 96
        ballParams = WindowManager.LayoutParams(
            ballSize,
            ballSize,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 450
            y = 700
        }

        val shape = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.argb(110, 56, 189, 248))
            setStroke(6, Color.rgb(56, 189, 248))
        }

        targetBall = View(this).apply {
            background = shape
        }

        var initX = 0
        var initY = 0
        var touchX = 0f
        var touchY = 0f

        targetBall?.setOnTouchListener { _, event ->
            if (isClicking) return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = ballParams!!.x
                    initY = ballParams!!.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    ballParams!!.x = initX + (event.rawX - touchX).toInt()
                    ballParams!!.y = initY + (event.rawY - touchY).toInt()
                    windowManager.updateViewLayout(targetBall, ballParams)
                    true
                }
                else -> false
            }
        }

        windowManager.addView(targetBall, ballParams)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createControlPanel() {
        controlParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 80
            y = 250
        }

        val panelBg = GradientDrawable().apply {
            setColor(Color.argb(235, 24, 24, 34))
            cornerRadius = 28f
            setStroke(3, Color.rgb(79, 70, 229))
        }

        controlPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = panelBg
            setPadding(16, 16, 16, 16)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val dragHandle = TextView(this).apply {
            text = "⋮⋮"
            textSize = 20f
            setTextColor(Color.LTGRAY)
            setPadding(12, 8, 20, 8)
        }

        playPauseBtn = Button(this).apply {
            text = "▶"
            textSize = 16f
            setBackgroundColor(Color.rgb(34, 197, 94))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(120, 100).apply {
                rightMargin = 12
            }
            setOnClickListener {
                if (isClicking) stopClicking() else startClicking()
            }
        }

        val settingsBtn = Button(this).apply {
            text = "⚙"
            textSize = 18f
            setBackgroundColor(Color.rgb(79, 70, 229))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(120, 100)
            setOnClickListener {
                toggleSettingsBlock()
            }
        }

        topBar.addView(dragHandle)
        topBar.addView(playPauseBtn)
        topBar.addView(settingsBtn)

        settingsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(8, 20, 8, 8)
        }

        val cpsTitle = TextView(this).apply {
            text = "Скорость CPS: $targetCps"
            setTextColor(Color.WHITE)
            textSize = 14f
        }

        val cpsSeekBar = SeekBar(this).apply {
            max = 9990
            progress = targetCps - 10
            setPadding(0, 16, 0, 16)
        }

        val cpsEdit = EditText(this).apply {
            setText(targetCps.toString())
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            inputType = InputType.TYPE_CLASS_NUMBER
            setBackgroundColor(Color.rgb(38, 38, 52))
            setPadding(16, 12, 16, 12)
        }

        cpsSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val value = progress + 10
                targetCps = value
                cpsTitle.text = "Скорость CPS: $value"
                if (fromUser) cpsEdit.setText(value.toString())
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        val applyBtn = Button(this).apply {
            text = "Применить"
            setBackgroundColor(Color.rgb(59, 130, 246))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 12
            }
            setOnClickListener {
                val parsed = cpsEdit.text.toString().toIntOrNull()?.coerceIn(10, 10000) ?: 50
                targetCps = parsed
                cpsEdit.setText(parsed.toString())
                cpsSeekBar.progress = parsed - 10
                cpsTitle.text = "Скорость CPS: $parsed"
                controlParams!!.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                windowManager.updateViewLayout(controlPanel, controlParams)
                Toast.makeText(this@AutoClickService, "CPS: $parsed", Toast.LENGTH_SHORT).show()
            }
        }

        cpsEdit.setOnTouchListener { _, _ ->
            controlParams!!.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            windowManager.updateViewLayout(controlPanel, controlParams)
            false
        }

        settingsContainer?.addView(cpsTitle)
        settingsContainer?.addView(cpsSeekBar)
        settingsContainer?.addView(cpsEdit)
        settingsContainer?.addView(applyBtn)

        controlPanel?.addView(topBar)
        controlPanel?.addView(settingsContainer)

        var initX = 0
        var initY = 0
        var touchX = 0f
        var touchY = 0f

        val dragListener = View.OnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = controlParams!!.x
                    initY = controlParams!!.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    controlParams!!.x = initX + (event.rawX - touchX).toInt()
                    controlParams!!.y = initY + (event.rawY - touchY).toInt()
                    windowManager.updateViewLayout(controlPanel, controlParams)
                    true
                }
                else -> false
            }
        }

        dragHandle.setOnTouchListener(dragListener)
        controlPanel?.setOnTouchListener(dragListener)

        windowManager.addView(controlPanel, controlParams)
    }

    private fun toggleSettingsBlock() {
        isSettingsOpen = !isSettingsOpen
        settingsContainer?.visibility = if (isSettingsOpen) View.VISIBLE else View.GONE
        if (!isSettingsOpen) {
            controlParams?.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            windowManager.updateViewLayout(controlPanel, controlParams)
        }
    }

    private fun startClicking() {
        isClicking = true
        playPauseBtn?.text = "⏸"
        playPauseBtn?.setBackgroundColor(Color.rgb(239, 68, 68))

        ballParams?.let {
            it.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            windowManager.updateViewLayout(targetBall, it)
        }

        dispatchNextClick()
    }

    private fun stopClicking() {
        isClicking = false
        playPauseBtn?.text = "▶"
        playPauseBtn?.setBackgroundColor(Color.rgb(34, 197, 94))
        handler.removeCallbacksAndMessages(null)

        ballParams?.let {
            it.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            windowManager.updateViewLayout(targetBall, it)
        }
    }

    private fun dispatchNextClick() {
        if (!isClicking) return
        val ball = targetBall ?: return

        val location = IntArray(2)
        ball.getLocationOnScreen(location)
        val centerX = (location[0] + ball.width / 2f).coerceAtLeast(1f)
        val centerY = (location[1] + ball.height / 2f).coerceAtLeast(1f)

        val pressDuration = if (targetCps >= 100) 5L else 12L
        val intervalMs = (1000L / targetCps).coerceAtLeast(1L)

        val path = Path().apply {
            moveTo(centerX, centerY)
            lineTo(centerX + 0.5f, centerY + 0.5f)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, pressDuration))
            .build()

        val accepted = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                if (isClicking) {
                    handler.postDelayed({ dispatchNextClick() }, intervalMs)
                }
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                if (isClicking) {
                    handler.postDelayed({ dispatchNextClick() }, 10L)
                }
            }
        }, null)

        if (!accepted) {
            Toast.makeText(this, "Система отклонила жест! Перевключите Спец. возможности", Toast.LENGTH_LONG).show()
            stopClicking()
        }
    }

    private fun removeAllOverlays() {
        stopClicking()
        if (controlPanel != null) {
            windowManager.removeView(controlPanel)
            controlPanel = null
        }
        if (targetBall != null) {
            windowManager.removeView(targetBall)
            targetBall = null
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {
        stopClicking()
    }

    override fun onDestroy() {
        super.onDestroy()
        removeAllOverlays()
        instance = null
    }
}
