package com.dongflix;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.Random;

/**
 * Lightweight 30fps New Year fireworks overlay for the Home screen.
 * Touch-transparent and automatically pauses when hidden, paused, or in Lite Mode.
 */
public class NewYearFireworksView extends View {

	private static final int[] PALETTE = new int[]{
		0xFFFDE047, // gold
		0xFFFEF08A, // champagne
		0xFF38BDF8, // sky blue
		0xFFFB7185, // coral
		0xFF34D399, // mint
		0xFFC084FC  // soft violet
	};

	private static final class Rocket {
		float x, y, vx, vy, targetY;
		int color;
	}

	private static final class Spark {
		float x, y, vx, vy, life, maxLife, size;
		int color;
	}

	private final Random rng = new Random();
	private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final ArrayList<Rocket> rockets = new ArrayList<>();
	private final ArrayList<Spark> sparks = new ArrayList<>();
	private final float density;

	private boolean isRunning = false;
	private long lastFrameMs = 0L;
	private long nextLaunchMs = 0L;

	public static boolean isNewYearEventActive() {
		java.util.TimeZone wib = java.util.TimeZone.getTimeZone("Asia/Jakarta");
		java.util.Calendar start = java.util.Calendar.getInstance(wib);
		start.set(2027, java.util.Calendar.JANUARY, 1, 0, 0, 0);
		start.set(java.util.Calendar.MILLISECOND, 0);
		java.util.Calendar end = java.util.Calendar.getInstance(wib);
		end.set(2027, java.util.Calendar.JANUARY, 5, 0, 0, 0);
		end.set(java.util.Calendar.MILLISECOND, 0);
		long now = System.currentTimeMillis();
		return now >= start.getTimeInMillis() && now < end.getTimeInMillis();
	}

	public static boolean isRecapBannerHidden() {
		java.util.TimeZone wib = java.util.TimeZone.getTimeZone("Asia/Jakarta");
		java.util.Calendar cutoff = java.util.Calendar.getInstance(wib);
		cutoff.set(2027, java.util.Calendar.JANUARY, 1, 0, 0, 0);
		cutoff.set(java.util.Calendar.MILLISECOND, 0);
		return System.currentTimeMillis() >= cutoff.getTimeInMillis();
	}

	public NewYearFireworksView(Context context) {
		super(context);
		this.density = context.getResources().getDisplayMetrics().density;
		setClickable(false);
		setFocusable(false);
		setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
	}

	public void setRunning(boolean running) {
		running = running && isNewYearEventActive();
		if (this.isRunning == running) return;
		this.isRunning = running;
		if (running) {
			lastFrameMs = System.currentTimeMillis();
			nextLaunchMs = lastFrameMs + 350L;
			setVisibility(VISIBLE);
			invalidate();
		} else {
			rockets.clear();
			sparks.clear();
			setVisibility(GONE);
		}
	}

	@Override
	public boolean onTouchEvent(MotionEvent event) {
		return false;
	}

	@Override
	protected void onDetachedFromWindow() {
		isRunning = false;
		rockets.clear();
		sparks.clear();
		super.onDetachedFromWindow();
	}

	private void launchRocket(int w, int h) {
		if (w <= 0 || h <= 0 || rockets.size() >= 3) return;
		Rocket r = new Rocket();
		r.x = w * (0.12f + rng.nextFloat() * 0.76f);
		r.y = h * (0.48f + rng.nextFloat() * 0.14f);
		r.targetY = h * (0.10f + rng.nextFloat() * 0.24f);
		r.vx = (rng.nextFloat() - 0.5f) * 28f * density;
		r.vy = -(165f + rng.nextFloat() * 85f) * density;
		r.color = PALETTE[rng.nextInt(PALETTE.length)];
		rockets.add(r);
	}

	private void explode(Rocket r) {
		int count = 20 + rng.nextInt(10);
		int altColor = PALETTE[rng.nextInt(PALETTE.length)];
		for (int i = 0; i < count; i++) {
			float angle = (float) ((Math.PI * 2.0 * i) / count) + (rng.nextFloat() - 0.5f) * 0.22f;
			float speed = (48f + rng.nextFloat() * 92f) * density;
			Spark s = new Spark();
			s.x = r.x;
			s.y = r.y;
			s.vx = (float) Math.cos(angle) * speed;
			s.vy = (float) Math.sin(angle) * speed;
			s.maxLife = 0.85f + rng.nextFloat() * 0.65f;
			s.life = s.maxLife;
			s.size = (1.5f + rng.nextFloat() * 1.9f) * density;
			s.color = (i % 3 == 0) ? altColor : r.color;
			sparks.add(s);
		}
	}

	@Override
	protected void onDraw(Canvas canvas) {
		if (!isRunning || getVisibility() != VISIBLE) return;
		int w = getWidth();
		int h = getHeight();
		if (w <= 0 || h <= 0) {
			postInvalidateDelayed(66L);
			return;
		}

		long now = System.currentTimeMillis();
		float dt = Math.min(0.06f, Math.max(0.01f, (now - lastFrameMs) / 1000f));
		lastFrameMs = now;

		if (now >= nextLaunchMs) {
			launchRocket(w, h);
			if (rng.nextFloat() < 0.35f) {
				launchRocket(w, h);
			}
			nextLaunchMs = now + 900L + rng.nextInt(1100);
		}

		// Update & draw ascending rockets
		for (int i = rockets.size() - 1; i >= 0; i--) {
			Rocket r = rockets.get(i);
			float prevX = r.x;
			float prevY = r.y;
			r.x += r.vx * dt;
			r.y += r.vy * dt;
			r.vy += 40f * density * dt;

			paint.setStyle(Paint.Style.STROKE);
			paint.setStrokeWidth(2f * density);
			paint.setStrokeCap(Paint.Cap.ROUND);
			paint.setColor((r.color & 0x00FFFFFF) | 0xB8000000);
			canvas.drawLine(prevX, prevY, r.x, r.y, paint);

			paint.setStyle(Paint.Style.FILL);
			paint.setColor(0xE6FFFFFF);
			canvas.drawCircle(r.x, r.y, 1.8f * density, paint);

			if (r.y <= r.targetY || r.vy >= -20f * density) {
				explode(r);
				rockets.remove(i);
			}
		}

		// Update & draw explosion sparks
		paint.setStyle(Paint.Style.FILL);
		for (int i = sparks.size() - 1; i >= 0; i--) {
			Spark s = sparks.get(i);
			s.life -= dt;
			if (s.life <= 0f) {
				sparks.remove(i);
				continue;
			}
			s.vx *= 0.96f;
			s.vy = s.vy * 0.96f + 62f * density * dt;
			s.x += s.vx * dt;
			s.y += s.vy * dt;

			float ratio = s.life / s.maxLife;
			int alpha = Math.max(0, Math.min(220, Math.round(ratio * ratio * 220f)));
			paint.setColor((s.color & 0x00FFFFFF) | (alpha << 24));
			canvas.drawCircle(s.x, s.y, s.size * (0.45f + 0.55f * ratio), paint);
		}

		// 30fps cap to match app animation budget
		postInvalidateDelayed(33L);
	}
}
