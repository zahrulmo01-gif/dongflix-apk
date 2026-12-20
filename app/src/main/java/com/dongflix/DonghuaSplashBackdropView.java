package com.dongflix;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import java.util.Random;

/**
 * Multi-act cinematic Donghua/Xianxia splash animation backdrop:
 * starfield, drifting mist clouds, sword-qi shooting stars,
 * 3-layer rotating sacred formation array, orbiting qi orbs,
 * converging energy sparks, double shockwave + flash burst,
 * drifting spirit petals, and portal zoom-out finale.
 */
public class DonghuaSplashBackdropView extends View {

	private static final int STAR_COUNT = 65;
	private static final int EMBER_COUNT = 42;
	private static final int PETAL_COUNT = 16;
	private static final int VORTEX_COUNT = 18;
	private static final int METEOR_COUNT = 4;

	private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint auraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint flashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint mistPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint meteorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint ringOuterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint ringMidPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint ringInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint arrayLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint glyphPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint orbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint orbGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint emberPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint petalPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint vortexPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final RectF oval = new RectF();
	private final Path tempPath = new Path();

	private final float[] sX = new float[STAR_COUNT];
	private final float[] sY = new float[STAR_COUNT];
	private final float[] sR = new float[STAR_COUNT];
	private final float[] sP = new float[STAR_COUNT];

	private final float[] eX = new float[EMBER_COUNT];
	private final float[] eY = new float[EMBER_COUNT];
	private final float[] eSpd = new float[EMBER_COUNT];
	private final float[] eSz = new float[EMBER_COUNT];
	private final float[] eDrift = new float[EMBER_COUNT];
	private final float[] ePh = new float[EMBER_COUNT];

	private final float[] ptX = new float[PETAL_COUNT];
	private final float[] ptY = new float[PETAL_COUNT];
	private final float[] ptSpdX = new float[PETAL_COUNT];
	private final float[] ptSpdY = new float[PETAL_COUNT];
	private final float[] ptSz = new float[PETAL_COUNT];
	private final float[] ptRot = new float[PETAL_COUNT];
	private final float[] ptPh = new float[PETAL_COUNT];

	private final float[] vAng = new float[VORTEX_COUNT];
	private final float[] vRad = new float[VORTEX_COUNT];
	private final float[] vSpd = new float[VORTEX_COUNT];

	private final float[] mStartT = {0.25f, 1.35f, 2.55f, 3.35f};
	private final float[] mX0 = {0.88f, 0.14f, 0.94f, 0.22f};
	private final float[] mY0 = {0.10f, 0.22f, 0.34f, 0.12f};
	private final float[] mDx = {-0.75f, 0.72f, -0.78f, 0.68f};
	private final float[] mDy = {0.42f, 0.36f, 0.44f, 0.38f};

	private ValueAnimator loopAnim;
	private long startMs = 0L;
	private float t = 0f; // elapsed seconds
	private float density = 1f;
	private int accentColor = Color.parseColor("#3B82F6");
	private int cyanColor = Color.parseColor("#38BDF8");
	private int goldColor = Color.parseColor("#FDE68A");
	private int lastW = -1;
	private int lastH = -1;
	private boolean seeded = false;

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
		ringOuterPaint.setStrokeWidth(Math.max(1.2f, 1.4f * density));
		ringOuterPaint.setPathEffect(new DashPathEffect(new float[]{20f * density, 9f * density, 5f * density, 9f * density}, 0f));

		ringMidPaint.setStyle(Paint.Style.STROKE);
		ringMidPaint.setStrokeWidth(Math.max(1f, 1.15f * density));

		ringInnerPaint.setStyle(Paint.Style.STROKE);
		ringInnerPaint.setStrokeWidth(Math.max(1.2f, 1.8f * density));

		arrayLinePaint.setStyle(Paint.Style.STROKE);
		arrayLinePaint.setStrokeWidth(Math.max(0.8f, 0.95f * density));

		glyphPaint.setStyle(Paint.Style.FILL);
		wavePaint.setStyle(Paint.Style.STROKE);
		orbPaint.setStyle(Paint.Style.FILL);
		orbGlowPaint.setStyle(Paint.Style.FILL);
		emberPaint.setStyle(Paint.Style.FILL);
		petalPaint.setStyle(Paint.Style.FILL);
		vortexPaint.setStyle(Paint.Style.STROKE);
		vortexPaint.setStrokeCap(Paint.Cap.ROUND);
		meteorPaint.setStyle(Paint.Style.STROKE);
		meteorPaint.setStrokeCap(Paint.Cap.ROUND);
		mistPaint.setStyle(Paint.Style.FILL);
	}

	private void seed(int w, int h) {
		Random rnd = new Random(998877L);
		for (int i = 0; i < STAR_COUNT; i++) {
			sX[i] = rnd.nextFloat() * w;
			sY[i] = rnd.nextFloat() * h;
			sR[i] = (0.7f + rnd.nextFloat() * 1.6f) * density;
			sP[i] = rnd.nextFloat() * 6.283f;
		}
		for (int i = 0; i < EMBER_COUNT; i++) {
			eX[i] = rnd.nextFloat() * w;
			eY[i] = rnd.nextFloat() * h;
			eSpd[i] = (26f + rnd.nextFloat() * 64f) * density;
			eSz[i] = (1.3f + rnd.nextFloat() * 2.8f) * density;
			eDrift[i] = (12f + rnd.nextFloat() * 26f) * density;
			ePh[i] = rnd.nextFloat() * 6.283f;
		}
		for (int i = 0; i < PETAL_COUNT; i++) {
			ptX[i] = rnd.nextFloat() * w;
			ptY[i] = rnd.nextFloat() * h;
			ptSpdX[i] = (-18f - rnd.nextFloat() * 24f) * density;
			ptSpdY[i] = (22f + rnd.nextFloat() * 32f) * density;
			ptSz[i] = (4.5f + rnd.nextFloat() * 5.0f) * density;
			ptRot[i] = rnd.nextFloat() * 360f;
			ptPh[i] = rnd.nextFloat() * 6.283f;
		}
		for (int i = 0; i < VORTEX_COUNT; i++) {
			vAng[i] = (i / (float) VORTEX_COUNT) * 6.283f;
			vRad[i] = 0.55f + rnd.nextFloat() * 0.55f;
			vSpd[i] = 1.6f + rnd.nextFloat() * 1.4f;
		}
		bgPaint.setShader(new LinearGradient(
			0, 0, 0, h,
			new int[]{Color.parseColor("#04060D"), Color.parseColor("#0A1328"), Color.parseColor("#0B0C10"), Color.parseColor("#050811")},
			new float[]{0f, 0.42f, 0.72f, 1f},
			Shader.TileMode.CLAMP
		));
		auraPaint.setShader(new RadialGradient(
			w * 0.5f, h * 0.43f, Math.min(w, h) * 0.78f,
			new int[]{
				Color.argb(128, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
				Color.argb(60, 14, 116, 144),
				Color.argb(18, 30, 58, 138),
				Color.TRANSPARENT
			},
			new float[]{0f, 0.34f, 0.62f, 1f},
			Shader.TileMode.CLAMP
		));
		flashPaint.setShader(new RadialGradient(
			w * 0.5f, h * 0.43f, Math.min(w, h) * 0.55f,
			new int[]{Color.argb(220, 224, 242, 254), Color.argb(110, 56, 189, 248), Color.TRANSPARENT},
			new float[]{0f, 0.35f, 1f},
			Shader.TileMode.CLAMP
		));
		seeded = true;
	}

	public void start() {
		if (loopAnim != null && loopAnim.isRunning()) return;
		startMs = SystemClock.uptimeMillis();
		loopAnim = ValueAnimator.ofFloat(0f, 1f);
		loopAnim.setDuration(6000L);
		loopAnim.setRepeatCount(ValueAnimator.INFINITE);
		loopAnim.setInterpolator(new LinearInterpolator());
		loopAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
			@Override
			public void onAnimationUpdate(ValueAnimator animation) {
				t = (SystemClock.uptimeMillis() - startMs) / 1000f;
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

	private static float easeOutCubic(float x) {
		float c = Math.max(0f, Math.min(1f, x));
		return 1f - (float) Math.pow(1f - c, 3.0);
	}

	private static float clamp01(float x) {
		return Math.max(0f, Math.min(1f, x));
	}

	@Override
	protected void onDraw(Canvas canvas) {
		int w = getWidth();
		int h = getHeight();
		if (w <= 0 || h <= 0) return;
		if (!seeded || w != lastW || h != lastH) {
			lastW = w;
			lastH = h;
			seed(w, h);
		}

		float cx = w * 0.5f;
		float cy = h * 0.43f;
		float minDim = Math.min(w, h);

		// Act 5 portal zoom-out factor (4.05s..4.55s)
		float outroT = clamp01((t - 4.05f) / 0.50f);
		float portalScale = 1f + outroT * outroT * 1.45f;

		// 1. Deep cosmic night gradient
		canvas.drawRect(0, 0, w, h, bgPaint);

		// 2. Twinkling Starfield
		float starFade = easeOutCubic(t / 0.7f);
		for (int i = 0; i < STAR_COUNT; i++) {
			float tw = 0.25f + 0.75f * (0.5f + 0.5f * (float) Math.sin(t * 2.8f + sP[i]));
			int a = (int) (190 * tw * starFade);
			starPaint.setColor(i % 5 == 0 ? Color.argb(a, 253, 230, 138) : Color.argb(a, 224, 242, 254));
			canvas.drawCircle(sX[i], sY[i], sR[i], starPaint);
		}

		// 3. Drifting Xianxia Mist / Nebula bands
		float mistShift = t * 18f * density;
		mistPaint.setColor(Color.argb(26, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
		canvas.drawOval(
			-w * 0.35f + (float) Math.sin(t * 0.45f) * 35f * density,
			h * 0.62f,
			w * 1.15f + (float) Math.sin(t * 0.45f) * 35f * density,
			h * 1.12f,
			mistPaint
		);
		mistPaint.setColor(Color.argb(22, Color.red(cyanColor), Color.green(cyanColor), Color.blue(cyanColor)));
		canvas.drawOval(
			-w * 0.20f - mistShift * 0.25f,
			-h * 0.14f,
			w * 1.25f - mistShift * 0.25f,
			h * 0.30f,
			mistPaint
		);

		// 4. Sword-Qi Shooting Stars
		for (int i = 0; i < METEOR_COUNT; i++) {
			float mt = (t - mStartT[i]) / 0.58f;
			if (mt > 0f && mt < 1f) {
				float headX = (mX0[i] + mDx[i] * mt) * w;
				float headY = (mY0[i] + mDy[i] * mt) * h;
				float tailFrac = Math.max(0f, mt - 0.18f);
				float tailX = (mX0[i] + mDx[i] * tailFrac) * w;
				float tailY = (mY0[i] + mDy[i] * tailFrac) * h;
				int ma = (int) (220 * (float) Math.sin(mt * Math.PI));
				meteorPaint.setStrokeWidth((1.5f + 1.5f * (1f - mt)) * density);
				meteorPaint.setShader(new LinearGradient(
					tailX, tailY, headX, headY,
					Color.TRANSPARENT, Color.argb(ma, 224, 242, 254),
					Shader.TileMode.CLAMP
				));
				canvas.drawLine(tailX, tailY, headX, headY, meteorPaint);
			}
		}

		// 5. Pulsing Celestial Aura
		float auraIntro = easeOutCubic(t / 0.85f);
		float auraPulse = 0.86f + 0.16f * (float) Math.sin(t * 2.5f);
		canvas.save();
		canvas.translate(cx, cy);
		canvas.scale(auraPulse * (0.75f + 0.25f * auraIntro) * portalScale, auraPulse * (0.75f + 0.25f * auraIntro) * portalScale);
		canvas.translate(-cx, -cy);
		auraPaint.setAlpha((int) (255 * auraIntro));
		canvas.drawCircle(cx, cy, minDim * 0.78f, auraPaint);
		canvas.restore();

		// 6. Converging Spiral Qi Vortex (0.35s..1.45s)
		float vIntro = clamp01((t - 0.35f) / 1.15f);
		if (vIntro > 0f && vIntro < 1f) {
			float vAlpha = (float) Math.sin(vIntro * Math.PI);
			vortexPaint.setStrokeWidth(2.0f * density);
			for (int i = 0; i < VORTEX_COUNT; i++) {
				float ang = vAng[i] + t * vSpd[i];
				float rad = minDim * vRad[i] * (1f - vIntro * 0.82f);
				float x1 = cx + (float) Math.cos(ang) * rad;
				float y1 = cy + (float) Math.sin(ang) * rad;
				float ang2 = ang - 0.32f;
				float rad2 = rad * 1.18f;
				float x2 = cx + (float) Math.cos(ang2) * rad2;
				float y2 = cy + (float) Math.sin(ang2) * rad2;
				vortexPaint.setColor(Color.argb((int) (175 * vAlpha),
					i % 3 == 0 ? 253 : 56, i % 3 == 0 ? 230 : 189, i % 3 == 0 ? 138 : 248));
				canvas.drawLine(x2, y2, x1, y1, vortexPaint);
			}
		}

		// 7. Sacred 3-Layer Rotating Cultivation Formation Array
		float arrIntro = easeOutCubic((t - 0.38f) / 1.05f);
		if (arrIntro > 0f) {
			float outerR = minDim * 0.365f * (0.42f + 0.58f * arrIntro) * portalScale;
			float midR = minDim * 0.285f * (0.48f + 0.52f * arrIntro) * portalScale;
			float innerR = minDim * 0.205f * (0.52f + 0.48f * arrIntro) * portalScale;
			float spinBoost = 1f + outroT * 3.5f;

			// 8 radiating energy rays
			arrayLinePaint.setColor(Color.argb((int) (75 * arrIntro), 56, 189, 248));
			canvas.save();
			canvas.rotate(t * 14f * spinBoost, cx, cy);
			for (int i = 0; i < 8; i++) {
				double a = i * (Math.PI / 4.0);
				float rx1 = cx + (float) Math.cos(a) * (innerR * 0.9f);
				float ry1 = cy + (float) Math.sin(a) * (innerR * 0.9f);
				float rx2 = cx + (float) Math.cos(a) * (outerR * 1.12f);
				float ry2 = cy + (float) Math.sin(a) * (outerR * 1.12f);
				canvas.drawLine(rx1, ry1, rx2, ry2, arrayLinePaint);
			}
			canvas.restore();

			// Outer dashed rune ring + 12 luminous rune nodes (clockwise)
			canvas.save();
			canvas.rotate(t * 20f * spinBoost, cx, cy);
			ringOuterPaint.setColor(Color.argb((int) (165 * arrIntro), 56, 189, 248));
			canvas.drawCircle(cx, cy, outerR, ringOuterPaint);
			float nSz = 2.8f * density;
			glyphPaint.setColor(Color.argb((int) (225 * arrIntro), 224, 242, 254));
			for (int i = 0; i < 12; i++) {
				double a = i * (Math.PI * 2.0 / 12.0);
				float nx = cx + (float) Math.cos(a) * outerR;
				float ny = cy + (float) Math.sin(a) * outerR;
				if (i % 3 == 0) {
					glyphPaint.setColor(Color.argb((int) (240 * arrIntro), Color.red(goldColor), Color.green(goldColor), Color.blue(goldColor)));
					canvas.save();
					canvas.rotate(45f, nx, ny);
					canvas.drawRect(nx - nSz * 1.4f, ny - nSz * 1.4f, nx + nSz * 1.4f, ny + nSz * 1.4f, glyphPaint);
					canvas.restore();
				} else {
					glyphPaint.setColor(Color.argb((int) (190 * arrIntro), 224, 242, 254));
					canvas.drawCircle(nx, ny, nSz, glyphPaint);
				}
			}
			canvas.restore();

			// Middle ring with inscribed sacred octagon star (counter-clockwise)
			canvas.save();
			canvas.rotate(-t * 28f * spinBoost, cx, cy);
			ringMidPaint.setColor(Color.argb((int) (130 * arrIntro), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
			canvas.drawCircle(cx, cy, midR, ringMidPaint);

			arrayLinePaint.setColor(Color.argb((int) (95 * arrIntro), 56, 189, 248));
			drawPolygon(canvas, cx, cy, midR, 4, 0f);
			drawPolygon(canvas, cx, cy, midR, 4, 45f);
			canvas.restore();

			// Inner rapid energy arcs (clockwise)
			canvas.save();
			canvas.rotate(t * 52f * spinBoost, cx, cy);
			ringInnerPaint.setColor(Color.argb((int) (195 * arrIntro), 224, 242, 254));
			oval.set(cx - innerR, cy - innerR, cx + innerR, cy + innerR);
			canvas.drawArc(oval, 0f, 75f, false, ringInnerPaint);
			canvas.drawArc(oval, 120f, 75f, false, ringInnerPaint);
			canvas.drawArc(oval, 240f, 75f, false, ringInnerPaint);
			canvas.restore();

			// 3 Orbiting luminous Qi Orbs along tilted ellipses
			for (int i = 0; i < 3; i++) {
				canvas.save();
				canvas.rotate(i * 60f - 25f, cx, cy);
				float orbA = t * (1.8f + i * 0.35f) + i * 2.1f;
				float ox = cx + (float) Math.cos(orbA) * (outerR * 0.96f);
				float oy = cy + (float) Math.sin(orbA) * (outerR * 0.34f);
				int oCol = i == 1 ? goldColor : cyanColor;
				orbGlowPaint.setColor(Color.argb((int) (90 * arrIntro), Color.red(oCol), Color.green(oCol), Color.blue(oCol)));
				canvas.drawCircle(ox, oy, 9.5f * density, orbGlowPaint);
				orbPaint.setColor(Color.argb((int) (245 * arrIntro), 255, 255, 255));
				canvas.drawCircle(ox, oy, 3.0f * density, orbPaint);
				canvas.restore();
			}
		}

		// 8. Double Energy Shockwave + Central Flash Burst when logo manifests (~1.25s)
		float w1 = (t - 1.25f) / 1.05f;
		if (w1 > 0f && w1 < 1f) {
			float r1 = minDim * (0.14f + 0.56f * easeOutCubic(w1));
			wavePaint.setStrokeWidth((3.8f * (1f - w1) + 0.8f) * density);
			wavePaint.setColor(Color.argb((int) (215 * (1f - w1)), 56, 189, 248));
			canvas.drawCircle(cx, cy, r1, wavePaint);
		}
		float w2 = (t - 1.48f) / 1.15f;
		if (w2 > 0f && w2 < 1f) {
			float r2 = minDim * (0.12f + 0.62f * easeOutCubic(w2));
			wavePaint.setStrokeWidth((2.4f * (1f - w2) + 0.5f) * density);
			wavePaint.setColor(Color.argb((int) (165 * (1f - w2)), Color.red(goldColor), Color.green(goldColor), Color.blue(goldColor)));
			canvas.drawCircle(cx, cy, r2, wavePaint);
		}
		float flashT = (t - 1.22f) / 0.55f;
		if (flashT > 0f && flashT < 1f) {
			float fa = (float) Math.sin(flashT * Math.PI);
			flashPaint.setAlpha((int) (185 * fa * fa));
			canvas.drawCircle(cx, cy, minDim * (0.35f + 0.25f * flashT), flashPaint);
		}

		// 9. Rising Qi Embers
		float eFade = clamp01(t / 0.7f);
		for (int i = 0; i < EMBER_COUNT; i++) {
			float yy = (eY[i] - t * eSpd[i]) % h;
			if (yy < 0f) yy += h;
			float xx = eX[i] + (float) Math.sin(t * 1.9f + ePh[i]) * eDrift[i];
			float tw = 0.3f + 0.7f * (0.5f + 0.5f * (float) Math.sin(t * 3.8f + ePh[i]));
			float edge = Math.min(1f, Math.min(yy / (h * 0.14f), (h - yy) / (h * 0.14f)));
			int ea = (int) (200 * tw * edge * eFade);
			if (ea <= 3) continue;
			int col = i % 4 == 0 ? goldColor : (i % 2 == 0 ? cyanColor : Color.rgb(224, 242, 254));
			emberPaint.setColor(Color.argb(ea, Color.red(col), Color.green(col), Color.blue(col)));
			canvas.drawCircle(xx, yy, eSz[i], emberPaint);
		}

		// 10. Drifting Spiritual Petals
		float pFade = clamp01((t - 0.6f) / 0.9f);
		for (int i = 0; i < PETAL_COUNT; i++) {
			float px = (ptX[i] + t * ptSpdX[i]) % (w + 60f * density);
			if (px < -30f * density) px += w + 60f * density;
			float py = (ptY[i] + t * ptSpdY[i]) % (h + 60f * density);
			if (py < -30f * density) py += h + 60f * density;
			int pa = (int) (135 * pFade * (0.55f + 0.45f * (float) Math.sin(t * 2.1f + ptPh[i])));
			petalPaint.setColor(i % 3 == 0 ? Color.argb(pa, 253, 230, 138) : Color.argb(pa, 186, 230, 253));
			canvas.save();
			canvas.translate(px, py);
			canvas.rotate(ptRot[i] + t * (28f + (i % 5) * 9f));
			oval.set(-ptSz[i], -ptSz[i] * 0.42f, ptSz[i], ptSz[i] * 0.42f);
			canvas.drawOval(oval, petalPaint);
			canvas.restore();
		}
	}

	private void drawPolygon(Canvas canvas, float cx, float cy, float r, int sides, float rotDeg) {
		tempPath.reset();
		double rotRad = Math.toRadians(rotDeg);
		for (int i = 0; i < sides; i++) {
			double a = rotRad + i * (Math.PI * 2.0 / sides);
			float x = cx + (float) Math.cos(a) * r;
			float y = cy + (float) Math.sin(a) * r;
			if (i == 0) tempPath.moveTo(x, y);
			else tempPath.lineTo(x, y);
		}
		tempPath.close();
		canvas.drawPath(tempPath, arrayLinePaint);
	}
}
