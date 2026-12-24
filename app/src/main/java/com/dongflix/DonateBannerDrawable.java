package com.dongflix;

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
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Rounded-card backdrop for the "Dukung Dongflix" banner in the Account tab.
 * Warm ruby/rose-gold supporter theme, distinct from RekapBannerView (purple/gold) and ChatGlobalBannerDrawable (cyan/emerald).
 */
public class DonateBannerDrawable extends Drawable {

	private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final RectF box = new RectF();
	private final Path clip = new Path();
	private final Path star = new Path();
	private final float d;
	private static final float T = 0.25f;
	private float lastW = -1f, lastH = -1f;
	private LinearGradient bgShader, borderShader;
	private RadialGradient glowLeftShader, glowRightShader;

	public DonateBannerDrawable(View host, float density) {
		this.d = density;
	}

	@Override
	public void draw(@NonNull Canvas c) {
		float w = getBounds().width();
		float h = getBounds().height();
		if (w <= 0f || h <= 0f) return;

		float r = 22f * d;
		float stroke = Math.max(1f, 1.2f * d);
		box.set(stroke, stroke, w - stroke, h - stroke);

		if (w != lastW || h != lastH) {
			lastW = w;
			lastH = h;
			bgShader = new LinearGradient(0f, 0f, w, h,
				new int[]{0xFF2B0F1F, 0xFF150E1B, 0xFF26121A}, null, Shader.TileMode.CLAMP);
			float pulse = 0.7f + 0.3f * (float) Math.sin(T * Math.PI * 2.0);
			glowLeftShader = new RadialGradient(36f * d, h * 0.5f, (62f + 12f * pulse) * d,
				Color.argb((int) (82 * pulse), 251, 113, 133), 0x00FB7185, Shader.TileMode.CLAMP);
			glowRightShader = new RadialGradient(w - 26f * d, h * 0.5f, 74f * d,
				0x38FBBF24, 0x00FBBF24, Shader.TileMode.CLAMP);
			float shift = (float) Math.cos(T * Math.PI * 2.0) * w * 0.2f;
			borderShader = new LinearGradient(shift, 0f, w + shift, h,
				new int[]{0x99FB7185, 0x66FBBF24, 0x33FFFFFF, 0x88F43F5E},
				new float[]{0f, 0.38f, 0.72f, 1f}, Shader.TileMode.CLAMP);
		}

		clip.reset();
		clip.addRoundRect(box, r, r, Path.Direction.CW);

		c.save();
		c.clipPath(clip);

		p.setStyle(Paint.Style.FILL);
		p.setShader(bgShader);
		c.drawRect(box, p);

		p.setShader(glowLeftShader);
		c.drawRect(box, p);

		p.setShader(glowRightShader);
		c.drawRect(box, p);

		p.setShader(null);
		for (int i = 0; i < 10; i++) {
			float u = (i * 0.43f + T) % 1f;
			float glow = (float) Math.sin(u * Math.PI);
			float sx = w * (0.12f + ((i * 0.29f) % 0.78f));
			float sy = h * (1f - u);
			float sr = (2.0f + (i % 3) * 1.1f) * d * (0.55f + 0.45f * glow);
			p.setColor(i % 2 == 0
				? Color.argb((int) (175 * glow), 253, 164, 175)
				: Color.argb((int) (165 * glow), 253, 224, 171));
			drawStar(c, sx, sy, sr);
		}

		c.restore();

		p.setStyle(Paint.Style.STROKE);
		p.setStrokeWidth(stroke);
		p.setShader(borderShader);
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
