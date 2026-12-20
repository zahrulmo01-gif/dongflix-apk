package com.dongflix;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Cinema-grade animated Dongflix splash:
 * deep obsidian canvas, volumetric blue bloom, flowing silk light ribbons,
 * pixel-exact DF logo reveal with physical settle & specular glass sheen,
 * and smooth icon-to-wordmark lockup (no noisy particles or cheesy rings).
 */
public class DongflixLogoAnimView extends View {

	private static final float TOTAL_SEC = 3.25f;

	private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint bloomPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint ribbonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint logoPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
	private final Paint shinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Path ribbonPath = new Path();
	private final RectF dstRect = new RectF();
	private final RectF arcRect = new RectF();

	private Bitmap logoBitmap;
	private Bitmap logoLayerBmp;
	private Canvas logoLayerCanvas;
	private Paint xferPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

	private ValueAnimator anim;
	private long startMs = 0L;
	private float t = 0f;
	private float density = 1f;
	private int accentColor = Color.parseColor("#2563EB");
	private int cyanColor = Color.parseColor("#0EA5E9");
	private int lastW = -1;
	private int lastH = -1;
	private float wordmarkWidth = 0f;

	public DongflixLogoAnimView(Context context) {
		super(context);
		init(context);
	}

	public DongflixLogoAnimView(Context context, AttributeSet attrs) {
		super(context, attrs);
		init(context);
	}

	private void init(Context ctx) {
		density = ctx.getResources().getDisplayMetrics().density;
		accentColor = ThemeAccentHelper.getPrimaryColor(ctx);
		logoBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.img_splash_logo);

		ribbonPaint.setStyle(Paint.Style.STROKE);
		ribbonPaint.setStrokeCap(Paint.Cap.ROUND);

		arcPaint.setStyle(Paint.Style.STROKE);
		arcPaint.setStrokeCap(Paint.Cap.ROUND);

		textPaint.setColor(Color.WHITE);
		textPaint.setTypeface(FontHelper.getBold(ctx));
		textPaint.setTextSize(34f * density);
		if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
			textPaint.setLetterSpacing(-0.025f);
		}
		wordmarkWidth = textPaint.measureText("Dongflix");

		subPaint.setColor(Color.argb(170, 148, 163, 184));
		subPaint.setTypeface(FontHelper.getMedium(ctx));
		subPaint.setTextSize(11.5f * density);
		if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
			subPaint.setLetterSpacing(0.06f);
		}

		xferPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
		dotPaint.setStyle(Paint.Style.FILL);
	}

	public void start() {
		if (anim != null && anim.isRunning()) return;
		startMs = SystemClock.uptimeMillis();
		anim = ValueAnimator.ofFloat(0f, 1f);
		anim.setDuration((long) (TOTAL_SEC * 1000f) + 500L);
		anim.setInterpolator(new LinearInterpolator());
		anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
			@Override
			public void onAnimationUpdate(ValueAnimator animation) {
				t = (SystemClock.uptimeMillis() - startMs) / 1000f;
				invalidate();
			}
		});
		anim.start();
	}

	public void stop() {
		if (anim != null) {
			anim.cancel();
			anim = null;
		}
	}

	@Override
	protected void onDetachedFromWindow() {
		stop();
		super.onDetachedFromWindow();
	}

	private static float clamp01(float v) {
		return v < 0f ? 0f : (v > 1f ? 1f : v);
	}

	// Smooth exponential ease-out (studio motion curve, never stiff)
	private static float easeOutExpo(float x) {
		float c = clamp01(x);
		return c == 1f ? 1f : 1f - (float) Math.pow(2.0, -10.0 * c);
	}

	private static float easeInOutCubic(float x) {
		float c = clamp01(x);
		return c < 0.5f ? 4f * c * c * c : 1f - (float) Math.pow(-2.0 * c + 2.0, 3.0) / 2f;
	}

	private static float easeOutBackSoft(float x) {
		float c = clamp01(x);
		float c1 = 1.15f;
		float c3 = c1 + 1f;
		return 1f + c3 * (float) Math.pow(c - 1.0, 3.0) + c1 * (float) Math.pow(c - 1.0, 2.0);
	}

	@Override
	protected void onDraw(Canvas canvas) {
		int w = getWidth();
		int h = getHeight();
		if (w <= 0 || h <= 0) return;

		if (w != lastW || h != lastH) {
			lastW = w;
			lastH = h;
			bgPaint.setShader(new LinearGradient(
				0, 0, 0, h,
				new int[]{Color.parseColor("#05060A"), Color.parseColor("#090D18"), Color.parseColor("#06070B")},
				new float[]{0f, 0.48f, 1f},
				Shader.TileMode.CLAMP
			));
		}

		// 1. Clean cinema obsidian canvas
		canvas.drawRect(0, 0, w, h, bgPaint);

		float cx = w * 0.5f;
		float cy = h * 0.48f;

		// Outro gentle camera pull & fade (2.85s..3.25s)
		float outroT = easeInOutCubic((t - 2.85f) / 0.40f);
		float sceneScale = 1f + outroT * 0.06f;

		// 2. Volumetric deep blue bloom behind center (breathes organically)
		float bloomIn = easeOutExpo(t / 0.90f);
		float breath = 0.94f + 0.08f * (float) Math.sin(t * 1.9f);
		float bloomR = Math.min(w, h) * 0.56f * breath;
		bloomPaint.setShader(new RadialGradient(
			cx, cy, bloomR,
			new int[]{
				Color.argb((int) (96 * bloomIn * (1f - outroT * 0.5f)), Color.red(cyanColor), Color.green(cyanColor), Color.blue(cyanColor)),
				Color.argb((int) (46 * bloomIn * (1f - outroT * 0.5f)), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
				Color.TRANSPARENT
			},
			new float[]{0f, 0.45f, 1f},
			Shader.TileMode.CLAMP
		));
		canvas.drawCircle(cx, cy, bloomR, bloomPaint);

		// 3. Two ultra-soft drifting silk light ribbons (xianxia ink-flow subtlety, zero noise)
		float ribIn = easeOutExpo(t / 1.1f) * (1f - outroT);
		if (ribIn > 0.01f) {
			float phase = t * 0.55f;
			ribbonPath.reset();
			ribbonPath.moveTo(-w * 0.1f, cy + h * 0.18f + (float) Math.sin(phase) * 18f * density);
			ribbonPath.cubicTo(
				w * 0.25f, cy - h * 0.06f + (float) Math.cos(phase * 0.9f) * 26f * density,
				w * 0.72f, cy + h * 0.22f - (float) Math.sin(phase * 0.8f) * 22f * density,
				w * 1.1f, cy - h * 0.04f + (float) Math.cos(phase) * 16f * density
			);
			ribbonPaint.setStrokeWidth(22f * density);
			ribbonPaint.setColor(Color.argb((int) (18 * ribIn), 14, 165, 233));
			canvas.drawPath(ribbonPath, ribbonPaint);

			ribbonPath.reset();
			ribbonPath.moveTo(-w * 0.1f, cy - h * 0.16f - (float) Math.cos(phase * 0.7f) * 18f * density);
			ribbonPath.cubicTo(
				w * 0.35f, cy + h * 0.04f + (float) Math.sin(phase * 1.1f) * 24f * density,
				w * 0.68f, cy - h * 0.20f + (float) Math.cos(phase * 0.8f) * 20f * density,
				w * 1.1f, cy + h * 0.06f - (float) Math.sin(phase) * 14f * density
			);
			ribbonPaint.setStrokeWidth(14f * density);
			ribbonPaint.setColor(Color.argb((int) (14 * ribIn), 59, 130, 246));
			canvas.drawPath(ribbonPath, ribbonPaint);
		}

		// Lockup layout: logo starts centered, then slides left to sit beside "Dongflix"
		float logoSize = 74f * density;
		float gap = 14f * density;
		float totalLockupW = logoSize + gap + wordmarkWidth;

		// 1.38s..2.08s: smooth slide into horizontal lockup
		float lockupT = easeInOutCubic((t - 1.38f) / 0.70f);
		float logoCenterStartX = cx;
		float logoCenterEndX = cx - totalLockupW * 0.5f + logoSize * 0.5f;
		float logoCurX = logoCenterStartX + (logoCenterEndX - logoCenterStartX) * lockupT;

		// During intro (0.18s..1.05s), logo rises subtly from +10dp and scales smoothly
		float logoIn = easeOutBackSoft((t - 0.18f) / 0.78f);
		float logoAlpha = clamp01((t - 0.18f) / 0.36f);
		float logoScale = (0.76f + 0.24f * logoIn) * (1f + 0.02f * (float) Math.sin(t * 2.2f)) * sceneScale;
		float logoOffsetY = (1f - easeOutExpo((t - 0.18f) / 0.68f)) * 16f * density;
		float logoCurY = cy + logoOffsetY;

		canvas.save();
		canvas.scale(sceneScale, sceneScale, cx, cy);

		// 4. Single razor-thin luminous orbital arc sweeping once around the DF logo (0.20s..1.50s)
		float arcT = (t - 0.20f) / 1.30f;
		if (arcT > 0f && arcT < 1f) {
			float arcEase = easeInOutCubic(arcT);
			float r = logoSize * 0.78f + (1f - arcEase) * 14f * density;
			arcRect.set(logoCurX - r, logoCurY - r, logoCurX + r, logoCurY + r);
			int aAlpha = (int) (185 * (float) Math.sin(arcT * Math.PI));
			float sweep = 135f * (float) Math.sin(arcT * Math.PI);
			float startDeg = -130f + arcEase * 320f;
			arcPaint.setStrokeWidth(2.0f * density);
			arcPaint.setColor(Color.argb(aAlpha, 56, 189, 248));
			canvas.drawArc(arcRect, startDeg, sweep, false, arcPaint);

			// Tiny glowing head dot at the tip of the arc
			double headRad = Math.toRadians(startDeg + sweep);
			float hx = logoCurX + (float) Math.cos(headRad) * r;
			float hy = logoCurY + (float) Math.sin(headRad) * r;
			dotPaint.setColor(Color.argb((int) (235 * (float) Math.sin(arcT * Math.PI)), 224, 242, 254));
			canvas.drawCircle(hx, hy, 2.6f * density, dotPaint);
		}

		// 5. Pixel-exact DF logo animated reveal + diagonal glass specular sheen
		if (logoBitmap != null && logoAlpha > 0.01f) {
			int szPx = Math.max(1, Math.round(logoSize));
			if (logoLayerBmp == null || logoLayerBmp.getWidth() != szPx) {
				logoLayerBmp = Bitmap.createBitmap(szPx, szPx, Bitmap.Config.ARGB_8888);
				logoLayerCanvas = new Canvas(logoLayerBmp);
			}
			logoLayerBmp.eraseColor(Color.TRANSPARENT);

			// Progressive smooth directional wipe-reveal across the emblem (0.18s..0.95s)
			float revealT = easeOutExpo((t - 0.18f) / 0.78f);
			dstRect.set(0, 0, szPx, szPx);
			logoLayerCanvas.save();
			logoLayerCanvas.clipRect(0, 0, szPx * revealT, szPx);
			logoPaint.setAlpha(255);
			logoLayerCanvas.drawBitmap(logoBitmap, null, dstRect, logoPaint);
			logoLayerCanvas.restore();

			// Specular brushed-glass light glint sweeping diagonally across DF logo (0.95s..1.75s)
			float sheenT = (t - 0.95f) / 0.80f;
			if (sheenT > 0f && sheenT < 1f) {
				float sx = -szPx * 0.6f + sheenT * szPx * 2.2f;
				xferPaint.setShader(new LinearGradient(
					sx - szPx * 0.25f, 0, sx + szPx * 0.25f, szPx * 0.55f,
					new int[]{Color.TRANSPARENT, Color.argb(190, 255, 255, 255), Color.TRANSPARENT},
					new float[]{0f, 0.5f, 1f},
					Shader.TileMode.CLAMP
				));
				logoLayerCanvas.drawRect(0, 0, szPx, szPx, xferPaint);
			}

			canvas.save();
			canvas.translate(logoCurX, logoCurY);
			canvas.scale(logoScale, logoScale);
			logoPaint.setAlpha((int) (255 * logoAlpha * (1f - outroT)));
			canvas.drawBitmap(logoLayerBmp, -szPx * 0.5f, -szPx * 0.5f, logoPaint);
			canvas.restore();
		}

		// 6. Clean studio wordmark "Dongflix" unfolding smoothly out of a mask right beside the DF icon
		float textX = logoCenterEndX + logoSize * 0.5f + gap;
		float textReveal = easeOutExpo((t - 1.56f) / 0.68f);
		if (textReveal > 0.01f) {
			canvas.save();
			// Clip mask right next to the icon so text emerges effortlessly from behind the DF mark
			canvas.clipRect(textX - 4f * density, cy - 42f * density, textX + wordmarkWidth * textReveal + 8f * density, cy + 44f * density);
			float textSlideX = (1f - textReveal) * -22f * density;
			Paint.FontMetrics fm = textPaint.getFontMetrics();
			float baseline = cy - (fm.ascent + fm.descent) * 0.5f - 4f * density;
			textPaint.setAlpha((int) (255 * clamp01(textReveal * 1.3f) * (1f - outroT)));
			canvas.drawText("Dongflix", textX + textSlideX, baseline, textPaint);

			// Subtle minimal subtitle directly under wordmark
			float subT = easeOutExpo((t - 1.88f) / 0.55f);
			if (subT > 0.01f) {
				subPaint.setAlpha((int) (165 * subT * (1f - outroT)));
				canvas.drawText("Donghua Sub Indo", textX + 2f * density, baseline + 20f * density, subPaint);
			}
			canvas.restore();
		}

		canvas.restore();
	}
}
