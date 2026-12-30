package com.dongflix;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

/**
 * Premium 30fps 2026 -> 2027 odometer transition view for the Home header.
 * Touch-transparent and automatically stops when paused, hidden, or in Lite Mode.
 */
public class NewYearYearSwitchView extends View {

	private static final long FRAME_MS = 33L; // 30fps cap
	private static final long PHASE_HOLD_2026_MS = 900L;
	private static final long PHASE_ROLL_MS = 850L;
	private static final long PHASE_SHIMMER_MS = 1050L;
	private static final long PHASE_HOLD_2027_MS = 2200L;
	private static final long PHASE_RESET_MS = 500L;
	private static final long CYCLE_MS = PHASE_HOLD_2026_MS + PHASE_ROLL_MS + PHASE_SHIMMER_MS + PHASE_HOLD_2027_MS + PHASE_RESET_MS;

	private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint silverTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint shimmerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint sparklePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Path starPath = new Path();
	private final Matrix shimmerMatrix = new Matrix();

	private final float density;
	private final float prefixWidth;
	private final float digitWidth;
	private final float digitHeight;
	private final float baselineOffset;
	private final float totalWidth;
	private final float totalHeight;
	private final float glowRadius;

	private LinearGradient goldGradient;
	private LinearGradient silverGradient;
	private LinearGradient shimmerGradient;
	private RadialGradient glowGradient;

	private boolean isRunning = false;
	private boolean liteMode = false;
	private long startMs = 0L;

	// Relative offsets around the final digit (in dp-scaled units during draw)
	private static final float[] SPARK_DX = new float[]{0.35f, 0.92f, 0.12f, 0.98f, 0.62f};
	private static final float[] SPARK_DY = new float[]{-0.52f, -0.38f, 0.36f, 0.24f, -0.64f};
	private static final float[] SPARK_SIZE = new float[]{1.0f, 0.72f, 0.60f, 0.82f, 0.56f};
	private static final float[] SPARK_DELAY = new float[]{0.0f, 0.12f, 0.22f, 0.08f, 0.30f};

	public NewYearYearSwitchView(Context context) {
		super(context);
		this.density = context.getResources().getDisplayMetrics().density;
		setClickable(false);
		setFocusable(false);
		setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);

		float textSizePx = TypedValue.applyDimension(
			TypedValue.COMPLEX_UNIT_SP, 16.5f, context.getResources().getDisplayMetrics()
		);
		Typeface tf = null;
		try {
			tf = FontHelper.getBold(context);
		} catch (Throwable ignored) {}
		if (tf == null) tf = Typeface.DEFAULT_BOLD;

		textPaint.setTypeface(tf);
		textPaint.setTextSize(textSizePx);
		textPaint.setLetterSpacing(0.06f);
		textPaint.setColor(0xFFFDE68A);

		silverTextPaint.setTypeface(tf);
		silverTextPaint.setTextSize(textSizePx);
		silverTextPaint.setLetterSpacing(0.06f);
		silverTextPaint.setColor(0xFFCBD5E1);

		shimmerPaint.setTypeface(tf);
		shimmerPaint.setTextSize(textSizePx);
		shimmerPaint.setLetterSpacing(0.06f);

		Paint.FontMetrics fm = textPaint.getFontMetrics();
		float capHeight = -(fm.ascent + fm.descent);
		this.prefixWidth = textPaint.measureText("202");
		float w6 = textPaint.measureText("6");
		float w7 = textPaint.measureText("7");
		this.digitWidth = Math.max(w6, w7) + 2f * density;
		this.digitHeight = capHeight + 4f * density;
		this.totalWidth = prefixWidth + digitWidth + 10f * density;
		this.totalHeight = digitHeight + 8f * density;
		this.baselineOffset = (totalHeight - (fm.ascent + fm.descent)) * 0.5f;
		this.glowRadius = 15f * density;

		goldGradient = new LinearGradient(
			0f, totalHeight * 0.15f, 0f, totalHeight * 0.88f,
			new int[]{0xFFFFFFFF, 0xFFFDE68A, 0xFFF59E0B},
			new float[]{0f, 0.52f, 1f},
			Shader.TileMode.CLAMP
		);
		textPaint.setShader(goldGradient);

		silverGradient = new LinearGradient(
			0f, totalHeight * 0.15f, 0f, totalHeight * 0.88f,
			new int[]{0xFFF8FAFC, 0xFFCBD5E1, 0xFF64748B},
			new float[]{0f, 0.55f, 1f},
			Shader.TileMode.CLAMP
		);
		silverTextPaint.setShader(silverGradient);

		float bandW = 28f * density;
		shimmerGradient = new LinearGradient(
			-bandW, 0f, bandW, 10f * density,
			new int[]{0x00FFFFFF, 0xCCFFFFFF, 0x99FEF08A, 0x00FFFFFF},
			new float[]{0f, 0.45f, 0.65f, 1f},
			Shader.TileMode.CLAMP
		);
		shimmerPaint.setShader(shimmerGradient);

		float glowCx = prefixWidth + digitWidth * 0.5f + 2f * density;
		float glowCy = totalHeight * 0.5f;
		glowGradient = new RadialGradient(
			glowCx, glowCy, glowRadius,
			new int[]{0x88FDE047, 0x33F59E0B, 0x00F59E0B},
			new float[]{0f, 0.5f, 1f},
			Shader.TileMode.CLAMP
		);
		glowPaint.setShader(glowGradient);
	}

	public void setLiteMode(boolean liteMode) {
		if (this.liteMode == liteMode) return;
		this.liteMode = liteMode;
		if (liteMode) {
			isRunning = false;
		}
		invalidate();
	}

	public void setRunning(boolean running) {
		if (liteMode) {
			this.isRunning = false;
			invalidate();
			return;
		}
		if (this.isRunning == running) return;
		this.isRunning = running;
		if (running) {
			startMs = SystemClock.uptimeMillis();
			invalidate();
		}
	}

	@Override
	public boolean onTouchEvent(MotionEvent event) {
		return false;
	}

	@Override
	protected void onDetachedFromWindow() {
		isRunning = false;
		super.onDetachedFromWindow();
	}

	@Override
	protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
		int w = (int) Math.ceil(totalWidth);
		int h = (int) Math.ceil(totalHeight);
		setMeasuredDimension(
			resolveSize(w, widthMeasureSpec),
			resolveSize(h, heightMeasureSpec)
		);
	}

	private static float easeOutCubic(float t) {
		float inv = 1f - t;
		return 1f - inv * inv * inv;
	}

	private static float easeOutBack(float t) {
		float c1 = 1.45f;
		float c3 = c1 + 1f;
		float p = t - 1f;
		return 1f + c3 * p * p * p + c1 * p * p;
	}

	private void drawFourPointStar(Canvas canvas, float cx, float cy, float r, int alpha) {
		if (alpha <= 2 || r <= 0.3f) return;
		sparklePaint.setColor((alpha << 24) | 0xFEF08A);
		float inner = r * 0.28f;
		starPath.reset();
		starPath.moveTo(cx, cy - r);
		starPath.lineTo(cx + inner, cy - inner);
		starPath.lineTo(cx + r, cy);
		starPath.lineTo(cx + inner, cy + inner);
		starPath.lineTo(cx, cy + r);
		starPath.lineTo(cx - inner, cy + inner);
		starPath.lineTo(cx - r, cy);
		starPath.lineTo(cx - inner, cy - inner);
		starPath.close();
		canvas.drawPath(starPath, sparklePaint);
	}

	@Override
	protected void onDraw(Canvas canvas) {
		super.onDraw(canvas);
		float xStart = 2f * density;
		float slotLeft = xStart + prefixWidth;
		float slotTop = 2f * density;
		float slotBottom = totalHeight - 2f * density;
		float slotTravel = digitHeight + 4f * density;

		if (liteMode) {
			textPaint.setAlpha(255);
			canvas.drawText("2027", xStart, baselineOffset, textPaint);
			return;
		}

		long elapsed = (SystemClock.uptimeMillis() - startMs) % CYCLE_MS;
		if (elapsed < 0L) elapsed = 0L;

		boolean isRolling = false;
		boolean isShimmer = false;
		boolean isReset = false;
		float rollProgress = 0f;
		float shimmerProgress = 0f;
		float resetProgress = 0f;

		long t1 = PHASE_HOLD_2026_MS;
		long t2 = t1 + PHASE_ROLL_MS;
		long t3 = t2 + PHASE_SHIMMER_MS;
		long t4 = t3 + PHASE_HOLD_2027_MS;

		if (elapsed < t1) {
			// Hold on 2026
			rollProgress = 0f;
		} else if (elapsed < t2) {
			isRolling = true;
			rollProgress = (elapsed - t1) / (float) PHASE_ROLL_MS;
		} else if (elapsed < t3) {
			isShimmer = true;
			rollProgress = 1f;
			shimmerProgress = (elapsed - t2) / (float) PHASE_SHIMMER_MS;
		} else if (elapsed < t4) {
			rollProgress = 1f;
		} else {
			isReset = true;
			resetProgress = (elapsed - t4) / (float) PHASE_RESET_MS;
		}

		// Soft radial glow behind the "7" as it arrives and during shimmer
		float glowStrength = 0f;
		if (isRolling) {
			glowStrength = Math.max(0f, (rollProgress - 0.35f) / 0.65f);
		} else if (isShimmer) {
			glowStrength = 1f - shimmerProgress * 0.55f;
		} else if (elapsed >= t3 && elapsed < t4) {
			float holdT = (elapsed - t3) / (float) PHASE_HOLD_2027_MS;
			glowStrength = 0.25f + 0.15f * (float) Math.sin(holdT * Math.PI * 2.0);
		}
		if (glowStrength > 0.01f) {
			glowPaint.setAlpha((int) (Math.min(1f, glowStrength) * 210f));
			canvas.drawCircle(slotLeft + digitWidth * 0.5f, totalHeight * 0.5f, glowRadius, glowPaint);
		}

		// Draw "202" prefix transitioning smoothly between cool silver (2026) and warm gold (2027)
		float goldMix;
		if (isReset) {
			goldMix = 1f - easeOutCubic(resetProgress);
		} else if (isRolling) {
			goldMix = easeOutCubic(rollProgress);
		} else {
			goldMix = rollProgress >= 0.5f ? 1f : 0f;
		}
		if (goldMix < 0.99f) {
			silverTextPaint.setAlpha((int) (255f * (1f - goldMix)));
			canvas.drawText("202", xStart, baselineOffset, silverTextPaint);
		}
		if (goldMix > 0.01f) {
			textPaint.setAlpha((int) (255f * goldMix));
			canvas.drawText("202", xStart, baselineOffset, textPaint);
		}

		// Draw clipped rolling final digit ("6" silver -> "7" gold)
		canvas.save();
		canvas.clipRect(slotLeft - 2f * density, slotTop, slotLeft + digitWidth + 4f * density, slotBottom);

		if (isReset) {
			float e = easeOutCubic(resetProgress);
			// Slide 7 (gold) back down out of view, 6 (silver) slides down into view
			int alpha7 = (int) (255f * (1f - e));
			int alpha6 = (int) (255f * e);
			textPaint.setAlpha(alpha7);
			canvas.drawText("7", slotLeft, baselineOffset + e * slotTravel, textPaint);
			silverTextPaint.setAlpha(alpha6);
			canvas.drawText("6", slotLeft, baselineOffset - (1f - e) * slotTravel, silverTextPaint);
		} else if (isRolling) {
			float easedOut = easeOutCubic(rollProgress);
			float easedIn = easeOutBack(rollProgress);

			int alpha6 = (int) (255f * Math.max(0f, 1f - rollProgress * 1.45f));
			int alpha7 = (int) (255f * Math.min(1f, rollProgress * 1.5f));

			float y6 = baselineOffset - easedOut * slotTravel;
			float y7 = baselineOffset + (1f - easedIn) * slotTravel;

			// Subtle scale pulse on arriving "7"
			float scale7 = 0.88f + 0.12f * easedOut;
			silverTextPaint.setAlpha(alpha6);
			canvas.drawText("6", slotLeft, y6, silverTextPaint);

			canvas.save();
			float pivotX = slotLeft + digitWidth * 0.45f;
			float pivotY = totalHeight * 0.5f;
			canvas.scale(scale7, scale7, pivotX, pivotY);
			textPaint.setAlpha(alpha7);
			canvas.drawText("7", slotLeft, y7, textPaint);
			canvas.restore();
		} else {
			if (rollProgress >= 0.5f) {
				textPaint.setAlpha(255);
				canvas.drawText("7", slotLeft, baselineOffset, textPaint);
			} else {
				silverTextPaint.setAlpha(255);
				canvas.drawText("6", slotLeft, baselineOffset, silverTextPaint);
			}
		}
		canvas.restore();

		// Delicate metallic shimmer sweep across "2027"
		if (isShimmer) {
			float sweepX = -32f * density + shimmerProgress * (totalWidth + 68f * density);
			shimmerMatrix.setTranslate(sweepX, 0f);
			shimmerGradient.setLocalMatrix(shimmerMatrix);
			canvas.drawText("2027", xStart, baselineOffset, shimmerPaint);
		}

		// Micro 4-point star glints right around the "7" on arrival/shimmer
		if (isShimmer) {
			float cxBase = slotLeft + digitWidth * 0.5f;
			float cyBase = totalHeight * 0.5f;
			for (int i = 0; i < SPARK_DX.length; i++) {
				float local = (shimmerProgress - SPARK_DELAY[i]) / 0.55f;
				if (local > 0f && local < 1f) {
					float pulse = (float) Math.sin(local * Math.PI);
					float sx = cxBase + SPARK_DX[i] * digitWidth * 1.15f;
					float sy = cyBase + SPARK_DY[i] * digitHeight * 1.05f;
					float r = (3.4f * density) * SPARK_SIZE[i] * (0.4f + 0.6f * pulse);
					int alpha = (int) (pulse * 235f);
					drawFourPointStar(canvas, sx, sy, r, alpha);
				}
			}
		}

		if (isRunning) {
			postInvalidateDelayed(FRAME_MS);
		}
	}
}
