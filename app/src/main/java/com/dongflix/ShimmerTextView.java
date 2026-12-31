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

	public static final String AUTO_COLOR_VALUE = "AUTO";
	private static final long AUTO_COLOR_INTERVAL_MS = 500L;
	private static final int[] AUTO_COLORS = new int[]{
		0xFF38BDF8, 0xFFFBBF24, 0xFFF472B6, 0xFF34D399, 0xFFA78BFA, 0xFFFB7185, 0xFF22D3EE
	};
	private boolean autoColorEnabled = false;
	private int autoColorIndex = 0;
	private boolean autoColorRunning = false;
	private final Runnable autoColorTick = new Runnable() {
		@Override
		public void run() {
			if (!autoColorEnabled || !isAttachedToWindow() || getVisibility() != VISIBLE) {
				autoColorRunning = false;
				return;
			}
			autoColorIndex = (autoColorIndex + 1) % AUTO_COLORS.length;
			setTextColor(AUTO_COLORS[autoColorIndex]);
			postDelayed(this, AUTO_COLOR_INTERVAL_MS);
		}
	};

	public ShimmerTextView(Context context) {
		super(context);
		shimmerPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
	}

	public void setDefaultTextColor(int color) {
		this.defaultTextColor = color;
		if (!shimmerEnabled && !autoColorEnabled) {
			setTextColor(color);
		}
	}

	private boolean marqueeAlwaysActive = false;

	public void enableAlwaysMarquee() {
		marqueeAlwaysActive = true;
		setSingleLine(true);
		setEllipsize(android.text.TextUtils.TruncateAt.MARQUEE);
		setMarqueeRepeatLimit(-1);
		setSelected(true);
		restartMarquee();
	}

	private void restartMarquee() {
		if (!marqueeAlwaysActive) return;
		post(new Runnable() {
			@Override
			public void run() {
				if (!marqueeAlwaysActive || !isAttachedToWindow()) return;
				setSelected(false);
				setSelected(true);
			}
		});
	}

	@Override
	protected void onTextChanged(CharSequence text, int start, int lengthBefore, int lengthAfter) {
		super.onTextChanged(text, start, lengthBefore, lengthAfter);
		if (marqueeAlwaysActive) {
			restartMarquee();
		}
	}

	@Override
	public boolean isFocused() {
		return marqueeAlwaysActive || super.isFocused();
	}

	public void setShimmerEnabled(boolean enabled) {
		this.shimmerEnabled = enabled;
		updateShimmerState();
		invalidate();
	}

	public void applyCustomNameColor(String colorHex, boolean canUseCustomColor) {
		if (canUseCustomColor && colorHex != null && !colorHex.trim().isEmpty()) {
			String trimmed = colorHex.trim();
			if (AUTO_COLOR_VALUE.equalsIgnoreCase(trimmed)) {
				if (ThemeAccentHelper.isLiteModeEnabled(getContext())) {
					autoColorEnabled = false;
					stopAutoColor();
					setTextColor(AUTO_COLORS[1]);
					setShimmerEnabled(false);
					return;
				}
				autoColorEnabled = true;
				setTextColor(AUTO_COLORS[autoColorIndex % AUTO_COLORS.length]);
				setShimmerEnabled(true);
				return;
			}
			autoColorEnabled = false;
			stopAutoColor();
			try {
				int parsed = Color.parseColor(trimmed);
				setTextColor(parsed);
				setShimmerEnabled(true);
				return;
			} catch (Exception ignored) {}
		}
		autoColorEnabled = false;
		stopAutoColor();
		setTextColor(defaultTextColor);
		setShimmerEnabled(false);
	}

	public void applyCustomNameFont(String fontKey, boolean canUseCustomFont, android.graphics.Typeface fallback) {
		if (canUseCustomFont && fontKey != null && !fontKey.trim().isEmpty()) {
			android.graphics.Typeface custom = FontHelper.getNameFont(getContext(), fontKey);
			if (custom != null) {
				setTypeface(custom, android.graphics.Typeface.NORMAL);
				return;
			}
		}
		android.graphics.Typeface base = fallback != null ? fallback : FontHelper.getBold(getContext());
		setTypeface(base, android.graphics.Typeface.BOLD);
	}

	private String primaryDisplayName = "";
	private String altDisplayName = "";
	private boolean showingAltName = false;
	private boolean altNameRunning = false;
	private static final long ALT_NAME_HOLD_MS = 2600L;
	private static final long ALT_NAME_ANIM_MS = 260L;
	private final Runnable altNameTick = new Runnable() {
		@Override
		public void run() {
			if (altDisplayName == null || altDisplayName.isEmpty() || !isAttachedToWindow() || getVisibility() != VISIBLE) {
				altNameRunning = false;
				return;
			}
			if (ThemeAccentHelper.isLiteModeEnabled(getContext())) {
				altNameRunning = false;
				showingAltName = false;
				setText(primaryDisplayName);
				return;
			}
			animate().cancel();
			animate()
				.alpha(0f)
				.translationY(-5f * getResources().getDisplayMetrics().density)
				.scaleX(0.95f)
				.scaleY(0.95f)
				.setDuration(ALT_NAME_ANIM_MS)
				.withEndAction(new Runnable() {
					@Override
					public void run() {
						if (!isAttachedToWindow() || altDisplayName == null || altDisplayName.isEmpty()) return;
						showingAltName = !showingAltName;
						setText(showingAltName ? altDisplayName : primaryDisplayName);
						setTranslationY(5f * getResources().getDisplayMetrics().density);
						setScaleX(0.95f);
						setScaleY(0.95f);
						animate()
							.alpha(1f)
							.translationY(0f)
							.scaleX(1f)
							.scaleY(1f)
							.setDuration(ALT_NAME_ANIM_MS + 60L)
							.setInterpolator(new android.view.animation.OvershootInterpolator(1.1f))
							.withEndAction(new Runnable() {
								@Override
								public void run() {
									if (isAttachedToWindow() && getVisibility() == VISIBLE && altDisplayName != null && !altDisplayName.isEmpty()) {
										postDelayed(altNameTick, ALT_NAME_HOLD_MS);
									} else {
										altNameRunning = false;
									}
								}
							})
							.start();
					}
				})
				.start();
		}
	};

	public void setAlternatingNames(String primaryName, String altName) {
		String cleanPrimary = primaryName != null ? primaryName : "";
		String cleanAlt = altName != null ? altName.trim() : "";
		if (cleanAlt.isEmpty() || cleanAlt.equalsIgnoreCase(cleanPrimary.trim())) {
			this.primaryDisplayName = cleanPrimary;
			this.altDisplayName = "";
			this.showingAltName = false;
			stopAltName();
			setAlpha(1f);
			setTranslationY(0f);
			setScaleX(1f);
			setScaleY(1f);
			if (!cleanPrimary.contentEquals(getText())) setText(cleanPrimary);
			return;
		}
		if (cleanPrimary.equals(this.primaryDisplayName) && cleanAlt.equals(this.altDisplayName)) {
			updateShimmerState();
			return;
		}
		this.primaryDisplayName = cleanPrimary;
		this.altDisplayName = cleanAlt;
		this.showingAltName = false;
		setText(cleanPrimary);
		updateShimmerState();
	}

	private void startAltName() {
		if (altNameRunning || altDisplayName == null || altDisplayName.isEmpty()) return;
		if (ThemeAccentHelper.isLiteModeEnabled(getContext())) return;
		altNameRunning = true;
		postDelayed(altNameTick, ALT_NAME_HOLD_MS);
	}

	private void stopAltName() {
		altNameRunning = false;
		removeCallbacks(altNameTick);
		animate().cancel();
		setAlpha(1f);
		setTranslationY(0f);
		setScaleX(1f);
		setScaleY(1f);
	}

	@Override
	protected void onAttachedToWindow() {
		super.onAttachedToWindow();
		updateShimmerState();
	}

	@Override
	protected void onDetachedFromWindow() {
		stopShimmer();
		stopAutoColor();
		stopAltName();
		super.onDetachedFromWindow();
	}

	@Override
	public void setVisibility(int visibility) {
		super.setVisibility(visibility);
		updateShimmerState();
	}

	private void updateShimmerState() {
		boolean active = isAttachedToWindow() && getVisibility() == VISIBLE;
		if (shimmerEnabled && active) {
			startShimmer();
		} else {
			stopShimmer();
		}
		if (autoColorEnabled && active) {
			startAutoColor();
		} else {
			stopAutoColor();
		}
		if (altDisplayName != null && !altDisplayName.isEmpty() && active) {
			startAltName();
		} else {
			stopAltName();
		}
	}

	private void startAutoColor() {
		if (autoColorRunning) return;
		autoColorRunning = true;
		postDelayed(autoColorTick, AUTO_COLOR_INTERVAL_MS);
	}

	private void stopAutoColor() {
		autoColorRunning = false;
		removeCallbacks(autoColorTick);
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
