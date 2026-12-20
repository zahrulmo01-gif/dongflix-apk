package com.dongflix;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import java.util.Random;

/**
 * Donghua-inspired animated celestial backdrop for SplashActivity:
 * pulsing radial qi aura, counter-rotating cultivation rings,
 * energy shockwave pulse, and rising spirit particles.
 */
public class DonghuaSplashBackdropView extends View {

	private static final int PARTICLE_COUNT = 28;

	private final Paint auraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint ringOuterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint ringInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint ringGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint accentMarkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final RectF oval = new RectF();

	private final float[] pX = new float[PARTICLE_COUNT];
	private final float[] pY = new float[PARTICLE_COUNT];
	private final float[] pSpeed = new float[PARTICLE_COUNT];
	private final float[] pSize = new float[PARTICLE_COUNT];
	private final float[] pDrift = new float[PARTICLE_COUNT];
	private final float[] pPhase = new float[PARTICLE_COUNT];

	private ValueAnimator loopAnim;
	private long startMs = 0L;
	private float elapsedSec = 0f;
	private int accentColor = Color.parseColor("#3B82F6");
	private int cyanColor = Color.parseColor("#38BDF8");
	private int lastW = -1;
	private int lastH = -1;
	private RadialGradient auraGrad;
	private float density = 1f;
	private boolean initializedParticles = false;

	public DonghuaSplashBackdropView(Context context) {
		super(context);
		init(context);
	}

	public DonghuaSplashBackdropView(Context context, AttributeSet attrs) {
		super(context, attrs);
		init(context);
	}

	private void init(Context ctx) {
		density = ctx.getResources().getDisplayMetrics().density;
		accentColor = ThemeAccentHelper.getPrimaryColor(ctx);

		ringOuterPaint.setStyle(Paint.Style.STROKE);
		ringOuterPaint.setStrokeWidth(Math.max(1f, 1.2f * density));
		ringOuterPaint.setColor(Color.argb(110, Color.red(cyanColor), Color.green(cyanColor), Color.blue(cyanColor)));
		ringOuterPaint.setPathEffect(new DashPathEffect(new float[]{18f * density, 10f * density, 4f * density, 10f * density}, 0f));

		ringInnerPaint.setStyle(Paint.Style.STROKE);
		ringInnerPaint.setStrokeWidth(Math.max(1f, 1.0f * density));
		ringInnerPaint.setColor(Color.argb(95, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));

		ringGlowPaint.setStyle(Paint.Style.STROKE);
		ringGlowPaint.setStrokeWidth(Math.max(2f, 2.5f * density));
		ringGlowPaint.setColor(Color.argb(42, Color.red(cyanColor), Color.green(cyanColor), Color.blue(cyanColor)));

		accentMarkPaint.setStyle(Paint.Style.FILL);
		accentMarkPaint.setColor(Color.argb(190, 224, 242, 254));

		wavePaint.setStyle(Paint.Style.STROKE);
		wavePaint.setStrokeWidth(Math.max(1.5f, 2.2f * density));

		particlePaint.setStyle(Paint.Style.FILL);
	}

	private void initParticles(int w, int h) {
		Random rnd = new Random(2026L);
		for (int i = 0; i < PARTICLE_COUNT; i++) {
			pX[i] = rnd.nextFloat() * w;
			pY[i] = rnd.nextFloat() * h;
			pSpeed[i] = (18f + rnd.nextFloat() * 44f) * density;
			pSize[i] = (1.3f + rnd.nextFloat() * 2.4f) * density;
			pDrift[i] = (8f + rnd.nextFloat() * 18f) * density;
			pPhase[i] = rnd.nextFloat() * (float) (Math.PI * 2.0);
		}
		initializedParticles = true;
	}

	public void start() {
		if (loopAnim != null && loopAnim.isRunning()) return;
		startMs = android.os.SystemClock.uptimeMillis();
		loopAnim = ValueAnimator.ofFloat(0f, 1f);
		loopAnim.setDuration(4000L);
		loopAnim.setRepeatCount(ValueAnimator.INFINITE);
		loopAnim.setInterpolator(new LinearInterpolator());
		loopAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
			@Override
			public void onAnimationUpdate(ValueAnimator animation) {
				elapsedSec = (android.os.SystemClock.uptimeMillis() - startMs) / 1000f;
				invalidate();
			}
		});
		loopAnim.start();
	}

	public void stop() {
		if (loopAnim != null) {
			loopAnim.cancel();
			loopAnim = null;
		}
	}

	@Override
	protected void onDetachedFromWindow() {
		stop();
		super.onDetachedFromWindow();
	}

	@Override
	protected void onDraw(Canvas canvas) {
		int w = getWidth();
		int h = getHeight();
		if (w <= 0 || h <= 0) return;
		if (!initializedParticles || w != lastW || h != lastH) {
			lastW = w;
			lastH = h;
			initParticles(w, h);
			float maxR = Math.min(w, h) * 0.72f;
			auraGrad = new RadialGradient(
				w * 0.5f, h * 0.46f, maxR,
				new int[]{
					Color.argb(90, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
					Color.argb(38, 14, 116, 144),
					Color.argb(0, 11, 12, 16)
				},
				new float[]{0f, 0.42f, 1f},
				Shader.TileMode.CLAMP
			);
			auraPaint.setShader(auraGrad);
		}

		float cx = w * 0.5f;
		float cy = h * 0.46f;

		// 1. Pulsing celestial aura
		float auraPulse = 0.88f + 0.14f * (float) Math.sin(elapsedSec * 2.2f);
		canvas.save();
		canvas.translate(cx, cy);
		canvas.scale(auraPulse, auraPulse);
		canvas.translate(-cx, -cy);
		canvas.drawCircle(cx, cy, Math.min(w, h) * 0.72f, auraPaint);
		canvas.restore();

		// Intro scale progress for cultivation rings (0..0.65s)
		float intro = Math.min(1f, elapsedSec / 0.65f);
		float easedIntro = 1f - (float) Math.pow(1f - intro, 3.0);
		float outerR = Math.min(w, h) * 0.30f * (0.55f + 0.45f * easedIntro);
		float innerR = Math.min(w, h) * 0.225f * (0.60f + 0.40f * easedIntro);

		// 2. Soft halo behind rings
		ringGlowPaint.setAlpha((int) (46 * easedIntro));
		canvas.drawCircle(cx, cy, outerR, ringGlowPaint);

		// 3. Outer rotating runic dashed ring (clockwise)
		canvas.save();
		canvas.rotate(elapsedSec * 24f, cx, cy);
		ringOuterPaint.setAlpha((int) (135 * easedIntro));
		canvas.drawCircle(cx, cy, outerR, ringOuterPaint);
		// 4 cardinal glowing diamonds on outer ring
		float dSz = 3.2f * density;
		accentMarkPaint.setAlpha((int) (210 * easedIntro));
		for (int i = 0; i < 4; i++) {
			float angle = (float) (i * Math.PI * 0.5);
			float mx = cx + (float) Math.cos(angle) * outerR;
			float my = cy + (float) Math.sin(angle) * outerR;
			canvas.save();
			canvas.rotate(45f, mx, my);
			canvas.drawRect(mx - dSz, my - dSz, mx + dSz, my + dSz, accentMarkPaint);
			canvas.restore();
		}
		canvas.restore();

		// 4. Inner counter-rotating arc ring (counter-clockwise)
		canvas.save();
		canvas.rotate(-elapsedSec * 36f, cx, cy);
		ringInnerPaint.setAlpha((int) (125 * easedIntro));
		oval.set(cx - innerR, cy - innerR, cx + innerR, cy + innerR);
		canvas.drawArc(oval, 0f, 110f, false, ringInnerPaint);
		canvas.drawArc(oval, 130f, 90f, false, ringInnerPaint);
		canvas.drawArc(oval, 240f, 100f, false, ringInnerPaint);
		canvas.restore();

		// 5. Energy shockwave pulse when logo lands (~0.22s..1.15s)
		float waveT = (elapsedSec - 0.22f) / 0.92f;
		if (waveT > 0f && waveT < 1f) {
			float waveR = outerR * (0.45f + 1.15f * waveT);
			int alpha = (int) (175 * (1f - waveT) * (1f - waveT));
			wavePaint.setColor(Color.argb(alpha, Color.red(cyanColor), Color.green(cyanColor), Color.blue(cyanColor)));
			canvas.drawCircle(cx, cy, waveR, wavePaint);
		}

		// 6. Rising qi / spirit particles
		for (int i = 0; i < PARTICLE_COUNT; i++) {
			float yPos = (pY[i] - elapsedSec * pSpeed[i]) % h;
			if (yPos < 0f) yPos += h;
			float xPos = pX[i] + (float) Math.sin(elapsedSec * 1.4f + pPhase[i]) * pDrift[i];
			float twinkle = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(elapsedSec * 3.1f + pPhase[i]));
			float edgeFade = Math.min(1f, Math.min(yPos / (h * 0.18f), (h - yPos) / (h * 0.18f)));
			int pAlpha = (int) (155 * twinkle * edgeFade * Math.min(1f, elapsedSec * 2.2f));
			if (pAlpha <= 2) continue;
			particlePaint.setColor((i % 3 == 0)
				? Color.argb(pAlpha, 224, 242, 254)
				: Color.argb(pAlpha, Color.red(cyanColor), Color.green(cyanColor), Color.blue(cyanColor)));
			canvas.drawCircle(xPos, yPos, pSize[i], particlePaint);
		}
	}
}
