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
 * Pill backdrop for the Home "Chat Global" ticker.
 * Uses a cool cyan/emerald live-signal theme so it stays distinct from the gold/purple RekapBannerView.
 */
public class ChatGlobalBannerDrawable extends Drawable {

	private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final RectF box = new RectF();
	private final Path clip = new Path();
	private final float d;
	private static final float T = 0.25f;
	private float lastW = -1f, lastH = -1f;
	private LinearGradient bgShader, borderShader;
	private RadialGradient glowShader;

	public ChatGlobalBannerDrawable(View host, float density) {
		this.d = density;
	}

	@Override
	public void draw(@NonNull Canvas c) {
		float w = getBounds().width();
		float h = getBounds().height();
		if (w <= 0f || h <= 0f) return;

		float r = h * 0.5f;
		float stroke = Math.max(1f, 1.15f * d);
		box.set(stroke, stroke, w - stroke, h - stroke);

		if (w != lastW || h != lastH) {
			lastW = w;
			lastH = h;
			bgShader = new LinearGradient(0f, 0f, w, h,
				new int[]{0xE60B1E33, 0xEB0F172A, 0xE60A2229}, null, Shader.TileMode.CLAMP);
			float pulse = 0.72f + 0.28f * (float) Math.sin(T * Math.PI * 2.0);
			glowShader = new RadialGradient(28f * d, h * 0.5f, (42f + 10f * pulse) * d,
				Color.argb((int) (68 * pulse), 34, 197, 94), 0x0022C55E, Shader.TileMode.CLAMP);
			float shift = (float) Math.sin(T * Math.PI * 2.0) * w * 0.25f;
			borderShader = new LinearGradient(shift, 0f, w + shift, h,
				new int[]{0x8838BDF8, 0x5522C55E, 0x26FFFFFF, 0x7738BDF8},
				new float[]{0f, 0.35f, 0.68f, 1f}, Shader.TileMode.CLAMP);
		}

		clip.reset();
		clip.addRoundRect(box, r, r, Path.Direction.CW);

		c.save();
		c.clipPath(clip);

		p.setStyle(Paint.Style.FILL);
		p.setShader(bgShader);
		c.drawRect(box, p);

		p.setShader(glowShader);
		c.drawRect(box, p);

		p.setShader(null);
		p.setStyle(Paint.Style.STROKE);
		p.setStrokeWidth(1.1f * d);
		for (int i = 0; i < 3; i++) {
			float k = (i * 0.33f + T) % 1f;
			p.setColor(Color.argb((int) (58 * (1f - k)), 56, 189, 248));
			float rad = (10f + k * 66f) * d;
			c.drawCircle(w - 18f * d, h * 0.5f, rad, p);
		}

		p.setStyle(Paint.Style.FILL);
		for (int i = 0; i < 10; i++) {
			float phase = (i * 0.31f + T) % 1f;
			float bx = w * (0.14f + ((i * 0.27f + phase * 0.12f) % 0.78f));
			float by = h * (0.95f - phase * 0.90f);
			float br = (1.1f + (i % 3) * 0.55f) * d;
			int alpha = (int) (110 * Math.sin(phase * Math.PI));
			p.setColor(i % 2 == 0
				? Color.argb(alpha, 56, 189, 248)
				: Color.argb(alpha, 52, 211, 153));
			c.drawCircle(bx, by, br, p);
		}

		c.restore();

		p.setStyle(Paint.Style.STROKE);
		p.setStrokeWidth(stroke);
		p.setShader(borderShader);
		c.drawRoundRect(box, r, r, p);
	}

	@Override public void setAlpha(int alpha) { p.setAlpha(alpha); }
	@Override public void setColorFilter(@Nullable ColorFilter colorFilter) { p.setColorFilter(colorFilter); }
	@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
