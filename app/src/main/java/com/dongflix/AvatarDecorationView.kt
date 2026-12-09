package com.dongflix

import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.util.Base64
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import com.bumptech.glide.Glide
import java.util.Locale
import kotlin.math.roundToInt

class AvatarDecorationView(
    context: Context,
    avatarSizeDp: Int,
    showOnlineDot: Boolean
) : FrameLayout(context) {

    private val ivAvatar: ImageView
    private val tvInitial: TextView
    private val ivGifFrame: ImageView
    private val onlineDot: View
    private val avatarSizePx: Int
    private val frameSizePx: Int

    init {
        val d = context.resources.displayMetrics.density
        avatarSizePx = maxOf(1, (avatarSizeDp * d).roundToInt())
        frameSizePx = (avatarSizePx * 1.40f).roundToInt()

        clipChildren = false
        clipToPadding = false
        layoutParams = LayoutParams(frameSizePx, frameSizePx)

        ivAvatar = ImageView(context).apply {
            layoutParams = LayoutParams(avatarSizePx, avatarSizePx, Gravity.CENTER)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        addView(ivAvatar)

        tvInitial = TextView(context).apply {
            layoutParams = LayoutParams(avatarSizePx, avatarSizePx, Gravity.CENTER)
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, avatarSizePx * 0.36f)
            typeface = Typeface.DEFAULT_BOLD
        }
        addView(tvInitial)

        ivGifFrame = ImageView(context).apply {
            layoutParams = LayoutParams(frameSizePx, frameSizePx, Gravity.CENTER)
            scaleType = ImageView.ScaleType.FIT_CENTER
            visibility = View.GONE
        }
        addView(ivGifFrame)

        val dotPx = maxOf(8, (avatarSizePx * 0.17f).roundToInt())
        val offset = maxOf(2, ((frameSizePx - avatarSizePx) * 0.5f).roundToInt())
        onlineDot = View(context).apply {
            layoutParams = LayoutParams(dotPx, dotPx).apply {
                gravity = Gravity.BOTTOM or Gravity.END
                setMargins(0, 0, offset, offset)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#22C55E"))
                setStroke(maxOf(2, (2 * d).roundToInt()), Color.parseColor("#181C28"))
            }
            visibility = if (showOnlineDot) View.VISIBLE else View.GONE
        }
        addView(onlineDot)
    }

    @JvmOverloads
    fun bind(
        avatarSrc: String?,
        displayName: String?,
        gifFrameUrl: String?,
        frameScale: Float = 1.0f,
        offsetXDp: Float = 0f,
        offsetYDdp: Float = 0f
    ) {
        val trimmedName = displayName?.trim() ?: ""
        val initial = if (trimmedName.isNotEmpty()) trimmedName.substring(0, 1).uppercase(Locale.US) else "R"

        val cleanAvatar = avatarSrc?.trim() ?: ""
        if (cleanAvatar.isNotEmpty()) {
            ivAvatar.visibility = View.VISIBLE
            tvInitial.visibility = View.GONE

            if (cleanAvatar.startsWith("data:image")) {
                try {
                    val b64 = cleanAvatar.substring(cleanAvatar.indexOf(",") + 1)
                    val raw = Base64.decode(b64, Base64.DEFAULT)
                    val bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size)
                    if (bmp != null) {
                        ivAvatar.setImageBitmap(makeCircleBitmap(bmp, avatarSizePx))
                    }
                } catch (_: Exception) {
                }
            } else {
                Glide.with(context.applicationContext)
                    .load(Uri.parse(cleanAvatar))
                    .circleCrop()
                    .placeholder(R.drawable.ic_profile)
                    .error(R.drawable.ic_profile)
                    .into(ivAvatar)
            }
        } else {
            ivAvatar.visibility = View.GONE
            tvInitial.visibility = View.VISIBLE
            tvInitial.text = initial
            tvInitial.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#1D4ED8"))
            }
        }

        val d = resources.displayMetrics.density
        val safeScale = if (frameScale > 0f) frameScale else 1.0f
        ivGifFrame.scaleX = safeScale
        ivGifFrame.scaleY = safeScale
        ivGifFrame.translationX = offsetXDp * d
        ivGifFrame.translationY = offsetYDdp * d

        val cleanFrame = gifFrameUrl?.trim() ?: ""
        val hasFrame = cleanFrame.isNotEmpty()
        val targetAvSize = if (hasFrame) avatarSizePx else minOf(frameSizePx, (avatarSizePx * 1.18f).roundToInt())

        (ivAvatar.layoutParams as? LayoutParams)?.let { avLp ->
            if (avLp.width != targetAvSize || avLp.height != targetAvSize) {
                avLp.width = targetAvSize
                avLp.height = targetAvSize
                ivAvatar.layoutParams = avLp
            }
        }
        (tvInitial.layoutParams as? LayoutParams)?.let { initLp ->
            if (initLp.width != targetAvSize || initLp.height != targetAvSize) {
                initLp.width = targetAvSize
                initLp.height = targetAvSize
                tvInitial.layoutParams = initLp
            }
        }

        if (hasFrame) {
            ivGifFrame.visibility = View.VISIBLE
            Glide.with(context.applicationContext)
                .load(Uri.parse(cleanFrame))
                .into(ivGifFrame)
        } else {
            ivGifFrame.visibility = View.GONE
            ivGifFrame.setImageDrawable(null)
        }
    }

    private fun makeCircleBitmap(src: Bitmap, sizePx: Int): Bitmap {
        val edge = minOf(src.width, src.height)
        val sq = Bitmap.createBitmap(src, (src.width - edge) / 2, (src.height - edge) / 2, edge, edge)
        val scaled = Bitmap.createScaledBitmap(sq, sizePx, sizePx, true)
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val r = Rect(0, 0, sizePx, sizePx)
        c.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, p)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        c.drawBitmap(scaled, r, r, p)
        return out
    }
}
