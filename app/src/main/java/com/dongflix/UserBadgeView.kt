package com.dongflix

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.animation.LinearInterpolator
import android.widget.LinearLayout
import android.widget.TextView

class UserBadgeView(context: Context) : LinearLayout(context) {

    private val tvLevelBadge: TextView
    private val tvAdminBadge: TextView
    private val shimmerPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shimmerMatrix = Matrix()
    private val shimmerRect = RectF()
    private var shimmerGradient: LinearGradient? = null
    private var lastShimmerWidth = -1
    private var shimmerPhase = 0f
    private var shimmerAnimator: ValueAnimator? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        clipChildren = false
        clipToPadding = false

        val d = context.resources.displayMetrics.density

        tvLevelBadge = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            setTypeface(null, Typeface.BOLD)
            maxLines = 1
            setPadding((6.5f * d).toInt(), (1.5f * d).toInt(), (6.5f * d).toInt(), (1.5f * d).toInt())
        }

        tvAdminBadge = TextView(context).apply {
            text = "★ ADMIN"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            setTypeface(null, Typeface.BOLD)
            maxLines = 1
            setPadding((6.5f * d).toInt(), (1.5f * d).toInt(), (6.5f * d).toInt(), (1.5f * d).toInt())
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                leftMargin = (5 * d).toInt()
            }
            visibility = GONE
        }

        addView(tvLevelBadge, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        addView(tvAdminBadge)
    }

    companion object {
        @JvmStatic
        fun computeLevelFromExp(exp: Long): Int {
            if (exp <= 0L) return 1
            return ((exp - 1L) / 1000L).toInt() + 1
        }
    }

    fun bindUserBadges(exp: Long, isAdmin: Boolean) {
        val d = context.resources.displayMetrics.density

        if (isAdmin) {
            tvLevelBadge.text = "Lv999+"
            tvLevelBadge.setTextColor(Color.parseColor("#451A03"))
            tvLevelBadge.background = GradientDrawable().apply {
                cornerRadius = 100f
                setColor(Color.parseColor("#FBBF24"))
            }

            tvAdminBadge.background = GradientDrawable().apply {
                cornerRadius = 100f
                setColor(Color.parseColor("#EA580C"))
            }
            tvAdminBadge.visibility = VISIBLE
        } else {
            val level = computeLevelFromExp(exp)
            tvLevelBadge.text = "Lv$level"
            tvLevelBadge.setTextColor(Color.parseColor("#38BDF8"))
            tvLevelBadge.background = GradientDrawable().apply {
                cornerRadius = 100f
                setColor(Color.parseColor("#2638BDF8"))
                setStroke(maxOf(1, (0.8f * d).toInt()), Color.parseColor("#5538BDF8"))
            }
            tvAdminBadge.visibility = GONE
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startShimmer()
    }

    override fun onDetachedFromWindow() {
        stopShimmer()
        super.onDetachedFromWindow()
    }

    private fun startShimmer() {
        if (shimmerAnimator?.isRunning == true) return
        shimmerAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1500L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { animation ->
                shimmerPhase = animation.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun stopShimmer() {
        shimmerAnimator?.cancel()
        shimmerAnimator = null
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)

        val w = width
        val h = height
        if (w <= 0 || h <= 0) return

        if (shimmerGradient == null || lastShimmerWidth != w) {
            lastShimmerWidth = w
            shimmerGradient = LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.parseColor("#40FFFFFF"),
                    Color.parseColor("#99FFFFFF"),
                    Color.parseColor("#40FFFFFF"),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.35f, 0.5f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
            shimmerPaint.shader = shimmerGradient
        }

        val tx = -w + (2f * w * shimmerPhase)
        shimmerMatrix.setTranslate(tx, 0f)
        shimmerGradient?.setLocalMatrix(shimmerMatrix)

        drawShimmerOnChild(canvas, tvLevelBadge)
        if (tvAdminBadge.visibility == VISIBLE) {
            drawShimmerOnChild(canvas, tvAdminBadge)
        }
    }

    private fun drawShimmerOnChild(canvas: Canvas, child: TextView?) {
        if (child == null || child.visibility != VISIBLE || child.width <= 0 || child.height <= 0) {
            return
        }
        val left = child.left.toFloat()
        val top = child.top.toFloat()
        val right = child.right.toFloat()
        val bottom = child.bottom.toFloat()
        val radius = (bottom - top) / 2f

        shimmerRect.set(left, top, right, bottom)
        canvas.drawRoundRect(shimmerRect, radius, radius, shimmerPaint)
    }
}
