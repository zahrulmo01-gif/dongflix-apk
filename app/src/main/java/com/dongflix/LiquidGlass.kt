package com.dongflix

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.Window
import android.view.animation.DecelerateInterpolator
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import eightbitlab.com.blurview.BlurAlgorithm
import eightbitlab.com.blurview.BlurView
import eightbitlab.com.blurview.RenderEffectBlur
import eightbitlab.com.blurview.RenderScriptBlur

object LiquidGlass {

    @JvmStatic
    fun setupBlur(ctx: Context, target: View?, root: ViewGroup?, window: Window, radius: Float) {
        if (target !is BlurView || root == null) return

        val algo: BlurAlgorithm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            RenderEffectBlur()
        } else {
            RenderScriptBlur(ctx)
        }

        target.setupWith(root, algo)
            .setFrameClearDrawable(window.decorView.background)
            .setBlurRadius(radius)

        target.setOverlayColor(Color.parseColor("#14FFFFFF"))
        target.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, o: Outline) {
                o.setRoundRect(0, 0, v.width, v.height, v.height / 2f)
            }
        }
        target.clipToOutline = true

        try {
            val cm = ColorMatrix().apply { setSaturation(1.5f) }
            val p = Paint().apply { colorFilter = ColorMatrixColorFilter(cm) }
            target.setLayerType(View.LAYER_TYPE_HARDWARE, p)
        } catch (_: Exception) {
        }
    }

    @JvmStatic
    fun style(blurTarget: View?, container: View?, d: Float) {
        if (blurTarget != null && blurTarget !is BlurView) {
            blurTarget.background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#66202533"), Color.parseColor("#80101420"))
            ).apply {
                cornerRadius = 1000f
            }
        }
        if (container != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                container.foreground = LayerDrawable(arrayOf(tint(), rim(d)))
            }
            container.elevation = 0f
        }
    }

    private fun tint(): Drawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#26FFFFFF"), Color.parseColor("#0AFFFFFF"))
        ).apply {
            cornerRadius = 1000f
        }
    }

    @JvmStatic
    fun rim(d: Float): Drawable {
        return object : Drawable() {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.2f * d
            }

            override fun draw(c: Canvas) {
                val r = RectF(bounds)
                val half = p.strokeWidth / 2f
                r.inset(half, half)
                if (r.width() <= 0f || r.height() <= 0f) return
                p.shader = LinearGradient(
                    r.left, r.top, r.right, r.bottom,
                    intArrayOf(0xB3FFFFFF.toInt(), 0x00FFFFFF, 0x00FFFFFF, 0x80FFFFFF.toInt()),
                    floatArrayOf(0f, 0.32f, 0.68f, 1f),
                    Shader.TileMode.CLAMP
                )
                val rad = r.height() / 2f
                c.drawRoundRect(r, rad, rad, p)
            }

            override fun setAlpha(a: Int) {}
            override fun setColorFilter(f: ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
        }
    }

    @JvmStatic
    fun pill(d: Float): Drawable {
        val fill = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#47FFFFFF"), Color.parseColor("#1CFFFFFF"))
        ).apply {
            cornerRadius = 1000f
        }
        return LayerDrawable(arrayOf(fill, rim(d)))
    }

    @JvmStatic
    fun press(pill: View) {
        pill.animate().cancel()
        pill.animate().scaleX(1.14f).scaleY(1.10f)
            .setDuration(140)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    @JvmStatic
    fun stretch(pill: View, dxPx: Float, d: Float) {
        val extra = minOf(0.16f, kotlin.math.abs(dxPx) / (420f * d))
        pill.scaleX = 1.14f + extra
        pill.scaleY = 1.10f - extra * 0.35f
    }

    @JvmStatic
    fun release(pill: View) {
        pill.animate().cancel()
        spring(pill, DynamicAnimation.SCALE_X, 1f, 320f, 0.52f)
        spring(pill, DynamicAnimation.SCALE_Y, 1f, 320f, 0.52f)
    }

    @JvmStatic
    fun springX(pill: View, tx: Float) {
        pill.animate().cancel()
        spring(pill, DynamicAnimation.TRANSLATION_X, tx, 380f, 0.62f)
    }

    private fun spring(
        v: View,
        prop: DynamicAnimation.ViewProperty,
        target: Float,
        stiffness: Float,
        damping: Float
    ) {
        val anim = SpringAnimation(v, prop, target)
        val force = SpringForce(target).apply {
            this.stiffness = stiffness
            this.dampingRatio = damping
        }
        anim.spring = force
        anim.start()
    }
}
