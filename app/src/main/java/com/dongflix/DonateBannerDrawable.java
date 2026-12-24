package com.dongflix;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.animation.LinearInterpolator;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.lang.ref.WeakReference;

/**
 * Animated rounded-card backdrop for the "Dukung Dongflix" banner in the Account tab.
 * Warm ruby/rose-gold supporter theme, distinct from RekapBannerView (purple/gold) and ChatGlobalBannerDrawable (cyan/emerald).
 */
public class DonateBannerDrawable extends Drawable {

	private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final RectF box = new RectF();
	private final Path clip = new Path();
	private final Path star = new Path();
	private final float d;
	private final WeakReference<View> hostRef;
	private float t = 0.25f;
	private long lastFrameMs = 0L;
	private ValueAnimator anim;

	public DonateBannerDrawable(View host, float density) {
		this.hostRef = new WeakReference<>(host);
		this.d = density;
		if (host == null || !ThemeAccentHelper.isLiteModeEnabled(host.getContext())) {
			startLoop();
		}
	}

	private void startLoop() {
		anim = ValueAnimator.ofFloat(0f, 1f);
		anim.setDuration(4600L);
		anim.setRepeatCount(ValueAnimator.INFINITE);
		anim.setInterpolator(new LinearInterpolator());
		anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
			@Override public void onAnimationUpdate(ValueAnimator v) {
				long now = android.os.SystemClock.uptimeMillis();
				if (now - lastFrameMs < 33L) return;
				lastFrameMs = now;
				t = (float) v.getAnimatedValue();
				View host = hostRef.get();
				if (host == null) {
					v.cancel();
					return;
				}
				if (host.isShown()) invalidateSelf();
			}
		});
		anim.start();
	}

	@Override
	public void draw(@NonNull Canvas c) {
		float w = getBounds().width();
		float h = getBounds().height();
		if (w <= 0f || h <= 0f) return;

		float r = 22f * d;
		float stroke = Math.max(1f, 1.2f * d);
		box.set(stroke, stroke, w - stroke, h - stroke);

		clip.reset();
		clip.addRoundRect(box, r, r, Path.Direction.CW);

		c.save();
		c.clipPath(clip);

		// Deep velvet ruby-rose gradient
		p.setStyle(Paint.Style.FILL);
		p.setShader(new LinearGradient(0f, 0f, w, h,
			new int[]{0xFF2B0F1F, 0xFF150E1B, 0xFF26121A}, null, Shader.TileMode.CLAMP));
		c.drawRect(box, p);

		// Breathing warm rose-coral glow behind the donate icon
		float pulse = 0.7f + 0.3f * (float) Math.sin(t * Math.PI * 2.0);
		p.setShader(new RadialGradient(36f * d, h * 0.5f, (62f + 12f * pulse) * d,
			Color.argb((int) (82 * pulse), 251, 113, 133), 0x00FB7185, Shader.TileMode.CLAMP));
		c.drawRect(box, p);

		// Soft amber-rose ambient accent on the right
		p.setShader(new RadialGradient(w - 26f * d, h * 0.5f, 74f * d,
			0x38FBBF24, 0x00FBBF24, Shader.TileMode.CLAMP));
		c.drawRect(box, p);

		// Floating four-point rose/gold glints drifting up
		p.setShader(null);
		for (int i = 0; i < 10; i++) {
			float u = (i * 0.43f + t) % 1f;
			float glow = (float) Math.sin(u * Math.PI);
			float sx = w * (0.12f + ((i * 0.29f) % 0.78f));
			float sy = h * (1f - u);
			float sr = (2.0f + (i % 3) * 1.1f) * d * (0.55f + 0.45f * glow);
			p.setColor(i % 2 == 0
				? Color.argb((int) (175 * glow), 253, 164, 175)
				: Color.argb((int) (165 * glow), 253, 224, 171));
			drawStar(c, sx, sy, sr);
		}

		// Satin diagonal sheen sweep
		if (t < 0.5f) {
			float sx = -90f * d + (t / 0.5f) * (w + 180f * d);
			p.setShader(new LinearGradient(sx, 0f, sx + 80f * d, h * 0.5f,
				new int[]{0x00FFFFFF, 0x22FFE4E6, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
			c.drawRect(box, p);
		}

		c.restore();

		// Animated gradient border (rose -> warm gold -> subtle ruby)
		p.setStyle(Paint.Style.STROKE);
		p.setStrokeWidth(stroke);
		float shift = (float) Math.cos(t * Math.PI * 2.0) * w * 0.2f;
		p.setShader(new LinearGradient(shift, 0f, w + shift, h,
			new int[]{0x99FB7185, 0x66FBBF24, 0x33FFFFFF, 0x88F43F5E},
			new float[]{0f, 0.38f, 0.72f, 1f}, Shader.TileMode.CLAMP));
		c.drawRoundRect(box, r, r, p);
	}

	private void drawStar(Canvas c, float x, float y, float r) {
		star.reset();
		star.moveTo(x, y - r);
		star.quadTo(x, y, x + r, y);
		star.quadTo(x, y, x, y + r);
		star.quadTo(x, y, x - r, y);
		star.quadTo(x, y, x, y - r);
		c.drawPath(star, p);
	}

	@Override public void setAlpha(int alpha) { p.setAlpha(alpha); }
	@Override public void setColorFilter(@Nullable ColorFilter colorFilter) { p.setColorFilter(colorFilter); }
	@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
