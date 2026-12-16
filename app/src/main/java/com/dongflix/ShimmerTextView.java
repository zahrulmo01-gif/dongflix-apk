package com.dongflix;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.view.animation.LinearInterpolator;
import androidx.appcompat.widget.AppCompatTextView;

/**
 * TextView whose shimmer highlight strictly follows the rendered text glyphs
 * (via saveLayer + PorterDuff.Mode.SRC_ATOP), compatible with fading edges.
 */
public class ShimmerTextView extends AppCompatTextView {

	private final Paint shimmerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Matrix shimmerMatrix = new Matrix();
	private LinearGradient shimmerGradient;
	private int lastWidth = -1;
	private int lastHeight = -1;
	private float shimmerPhase = 0f;
	private ValueAnimator shimmerAnimator;
	private boolean shimmerEnabled = false;
	private int defaultTextColor = Color.WHITE;

	public ShimmerTextView(Context context) {
		super(context);
		shimmerPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
	}

	public void setDefaultTextColor(int color) {
		this.defaultTextColor = color;
		if (!shimmerEnabled) {
			setTextColor(color);
		}
	}

	public void setShimmerEnabled(boolean enabled) {
		this.shimmerEnabled = enabled;
		updateShimmerState();
		invalidate();
	}

	public void applyCustomNameColor(String colorHex, boolean canUseCustomColor) {
		if (canUseCustomColor && colorHex != null && !colorHex.trim().isEmpty()) {
			try {
				int parsed = Color.parseColor(colorHex.trim());
				setTextColor(parsed);
				setShimmerEnabled(true);
				return;
			} catch (Exception ignored) {}
		}
		setTextColor(defaultTextColor);
		setShimmerEnabled(false);
	}

	@Override
	protected void onAttachedToWindow() {
		super.onAttachedToWindow();
		updateShimmerState();
	}

	@Override
	protected void onDetachedFromWindow() {
		stopShimmer();
		super.onDetachedFromWindow();
	}

	@Override
	public void setVisibility(int visibility) {
		super.setVisibility(visibility);
		updateShimmerState();
	}

	private void updateShimmerState() {
		if (shimmerEnabled && isAttachedToWindow() && getVisibility() == VISIBLE) {
			startShimmer();
		} else {
			stopShimmer();
		}
	}

	private void startShimmer() {
		if (shimmerAnimator != null && shimmerAnimator.isRunning()) return;
		shimmerAnimator = ValueAnimator.ofFloat(0f, 1f);
		shimmerAnimator.setDuration(1800L);
		shimmerAnimator.setRepeatCount(ValueAnimator.INFINITE);
		shimmerAnimator.setInterpolator(new LinearInterpolator());
		shimmerAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
			@Override
			public void onAnimationUpdate(ValueAnimator animation) {
				shimmerPhase = (float) animation.getAnimatedValue();
				invalidate();
			}
		});
		shimmerAnimator.start();
	}

	private void stopShimmer() {
		if (shimmerAnimator != null) {
			shimmerAnimator.cancel();
			shimmerAnimator = null;
		}
	}

	@Override
	protected void onDraw(Canvas canvas) {
		if (!shimmerEnabled) {
			super.onDraw(canvas);
			return;
		}
		int w = getWidth();
		int h = getHeight();
		if (w <= 0 || h <= 0) {
			super.onDraw(canvas);
			return;
		}

		int saveCount = canvas.saveLayer(0f, 0f, w, h, null);
		super.onDraw(canvas);

		if (shimmerGradient == null || lastWidth != w || lastHeight != h) {
			lastWidth = w;
			lastHeight = h;
			float bandW = Math.max(24f, w * 0.35f);
			shimmerGradient = new LinearGradient(
				-bandW, 0f, bandW, h * 0.45f,
				new int[]{0x00FFFFFF, 0xCCFFFFFF, 0x00FFFFFF},
				new float[]{0f, 0.5f, 1f},
				Shader.TileMode.CLAMP
			);
			shimmerPaint.setShader(shimmerGradient);
		}

		float travel = (w * 2.4f) * shimmerPhase - (w * 0.7f);
		shimmerMatrix.setTranslate(travel, 0f);
		shimmerGradient.setLocalMatrix(shimmerMatrix);
		canvas.drawRect(0f, 0f, w, h, shimmerPaint);
		canvas.restoreToCount(saveCount);
	}
}
