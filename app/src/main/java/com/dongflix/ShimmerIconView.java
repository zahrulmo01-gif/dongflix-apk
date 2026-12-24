package com.dongflix;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;
import androidx.appcompat.widget.AppCompatImageView;

/**
 * ImageView with a diagonal shimmer highlight strictly masked to the icon's own shape
 * via PorterDuff.Mode.SRC_ATOP inside an offscreen layer.
 */
public class ShimmerIconView extends AppCompatImageView {

	private final Paint shimmerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Matrix shimmerMatrix = new Matrix();
	private LinearGradient shimmerGradient;
	private int lastWidth = -1;
	private int lastHeight = -1;
	private float shimmerPhase = 0f;
	private long lastFrameMs = 0L;
	private ValueAnimator shimmerAnimator;

	public ShimmerIconView(Context context) {
		super(context);
		setScaleType(ScaleType.FIT_CENTER);
		shimmerPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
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
		if (!ThemeAccentHelper.isLiteModeEnabled(getContext()) && isAttachedToWindow() && getVisibility() == VISIBLE) {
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
				long now = android.os.SystemClock.uptimeMillis();
				if (now - lastFrameMs < 33L) return;
				lastFrameMs = now;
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
		int w = getWidth();
		int h = getHeight();
		if (w <= 0 || h <= 0 || getDrawable() == null || ThemeAccentHelper.isLiteModeEnabled(getContext())) {
			super.onDraw(canvas);
			return;
		}

		int saveCount = canvas.saveLayer(0f, 0f, w, h, null);
		super.onDraw(canvas);

		if (shimmerGradient == null || lastWidth != w || lastHeight != h) {
			lastWidth = w;
			lastHeight = h;
			float bandW = Math.max(12f, w * 0.55f);
			shimmerGradient = new LinearGradient(
				-bandW, 0f, bandW, h * 0.65f,
				new int[]{0x00FFFFFF, 0xCCFFFFFF, 0x00FFFFFF},
				new float[]{0f, 0.5f, 1f},
				Shader.TileMode.CLAMP
			);
			shimmerPaint.setShader(shimmerGradient);
		}

		float travel = (w * 2.6f) * shimmerPhase - (w * 0.8f);
		shimmerMatrix.setTranslate(travel, 0f);
		shimmerGradient.setLocalMatrix(shimmerMatrix);
		canvas.drawRect(0f, 0f, w, h, shimmerPaint);
		canvas.restoreToCount(saveCount);
	}
}
