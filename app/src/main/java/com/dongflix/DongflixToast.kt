package com.dongflix

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

object DongflixToast {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeDialog: Dialog? = null
    private var dismissRunnable: Runnable? = null

    @JvmStatic
    fun show(context: Context?, message: String?) {
        show(context, message, 2200L)
    }

    @JvmStatic
    fun show(context: Context?, message: String?, durationMs: Long) {
        if (context == null || message.isNullOrBlank()) return

        mainHandler.post {
            if (context is Activity) {
                if (context.isFinishing || context.isDestroyed) return@post
            }

            try {
                dismissCurrent()
                val d = context.resources.displayMetrics.density

                val dialog = Dialog(context)
                dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
                dialog.setCancelable(true)
                dialog.setCanceledOnTouchOutside(false)

                val pill = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding((16 * d).toInt(), (10 * d).toInt(), (12 * d).toInt(), (10 * d).toInt())
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        leftMargin = (16 * d).toInt()
                        rightMargin = (16 * d).toInt()
                    }
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#24262E"))
                        cornerRadius = 100f
                    }
                }

                val tv = TextView(context).apply {
                    text = message.trim()
                    setTextColor(Color.parseColor("#F1F5F9"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    maxLines = 3
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        rightMargin = (10 * d).toInt()
                    }
                }

                val btnPx = (24 * d).toInt()
                val closeBtn = FrameLayout(context).apply {
                    layoutParams = LinearLayout.LayoutParams(btnPx, btnPx)
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.parseColor("#343742"))
                    }
                }

                val iconSize = (14 * d).toInt()
                val closeIcon = ImageView(context).apply {
                    layoutParams = FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER)
                    setImageDrawable(createCloseCrossDrawable(Color.parseColor("#E2E8F0")))
                }
                closeBtn.addView(closeIcon)
                closeBtn.setOnClickListener { dismissCurrent() }

                pill.addView(tv)
                pill.addView(closeBtn)
                dialog.setContentView(pill)

                dialog.window?.let { win ->
                    win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                    win.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                    win.addFlags(
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    )
                    win.setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
                    val wlp = win.attributes
                    wlp.y = (84 * d).toInt()
                    wlp.width = ViewGroup.LayoutParams.WRAP_CONTENT
                    wlp.height = ViewGroup.LayoutParams.WRAP_CONTENT
                    win.attributes = wlp
                }

                activeDialog = dialog
                dialog.show()

                val delay = if (durationMs > 0L) durationMs else 2200L
                val r = Runnable {
                    if (activeDialog == dialog) {
                        dismissCurrent()
                    }
                }
                dismissRunnable = r
                mainHandler.postDelayed(r, delay)
            } catch (_: Throwable) {
            }
        }
    }

    @JvmStatic
    fun dismissCurrent() {
        dismissRunnable?.let { mainHandler.removeCallbacks(it) }
        dismissRunnable = null
        activeDialog?.let {
            try {
                if (it.isShowing) it.dismiss()
            } catch (_: Throwable) {
            }
        }
        activeDialog = null
    }

    private fun createCloseCrossDrawable(color: Int): Drawable {
        return object : Drawable() {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            }

            override fun draw(canvas: Canvas) {
                val b: Rect = bounds
                val w = b.width().toFloat()
                val h = b.height().toFloat()
                if (w <= 0f || h <= 0f) return
                paint.strokeWidth = maxOf(2f, w * 0.12f)
                val pad = w * 0.24f
                canvas.drawLine(pad, pad, w - pad, h - pad, paint)
                canvas.drawLine(w - pad, pad, pad, h - pad, paint)
            }

            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(colorFilter: ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
        }
    }
}
