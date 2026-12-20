package com.dongflix;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.LinearLayout;
import java.util.ArrayList;

/**
 * Reusable shimmer skeleton placeholder builder for loading states across activities.
 */
public class SkeletonPlaceholderHelper {

	private ValueAnimator animator;
	private float phase = 0f;
	private final ArrayList<View> blocks = new ArrayList<>();

	public void start() {
		if (animator != null && animator.isRunning()) return;
		animator = ValueAnimator.ofFloat(0f, 1f);
		animator.setDuration(1150L);
		animator.setRepeatCount(ValueAnimator.INFINITE);
		animator.setInterpolator(new LinearInterpolator());
		animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
			@Override
			public void onAnimationUpdate(ValueAnimator animation) {
				phase = (float) animation.getAnimatedValue();
				for (int i = 0; i < blocks.size(); i++) {
					View v = blocks.get(i);
					if (v != null && v.getVisibility() == View.VISIBLE) {
						v.invalidate();
					}
				}
			}
		});
		animator.start();
	}

	public void stop() {
		if (animator != null) {
			animator.cancel();
			animator = null;
		}
	}

	public View block(Context ctx, int widthPx, int heightPx, float cornerDp) {
		float d = ctx.getResources().getDisplayMetrics().density;
		ShimmerBlock v = new ShimmerBlock(ctx, cornerDp * d);
		v.setLayoutParams(new LinearLayout.LayoutParams(widthPx, heightPx));
		blocks.add(v);
		return v;
	}

	public LinearLayout createListSkeleton(Context ctx, int count, boolean circleThumb) {
		float d = ctx.getResources().getDisplayMetrics().density;
		LinearLayout container = new LinearLayout(ctx);
		container.setOrientation(LinearLayout.VERTICAL);
		container.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		for (int i = 0; i < count; i++) {
			LinearLayout row = new LinearLayout(ctx);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rLp.bottomMargin = (int) (14 * d);
			row.setLayoutParams(rLp);

			int thumbW = circleThumb ? (int) (40 * d) : (int) (68 * d);
			int thumbH = circleThumb ? (int) (40 * d) : (int) (94 * d);
			float thumbRad = circleThumb ? 999f : 10f;
			View thumb = block(ctx, thumbW, thumbH, thumbRad);
			((LinearLayout.LayoutParams) thumb.getLayoutParams()).rightMargin = (int) (12 * d);

			LinearLayout col = new LinearLayout(ctx);
			col.setOrientation(LinearLayout.VERTICAL);
			col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			View line1 = block(ctx, ViewGroup.LayoutParams.MATCH_PARENT, (int) (15 * d), 6f);
			((LinearLayout.LayoutParams) line1.getLayoutParams()).bottomMargin = (int) (8 * d);

			View line2 = block(ctx, (int) (160 * d), (int) (12 * d), 5f);
			col.addView(line1);
			col.addView(line2);

			if (!circleThumb) {
				View box = block(ctx, ViewGroup.LayoutParams.MATCH_PARENT, (int) (36 * d), 10f);
				((LinearLayout.LayoutParams) box.getLayoutParams()).topMargin = (int) (10 * d);
				col.addView(box);
			}

			row.addView(thumb);
			row.addView(col);
			container.addView(row);
		}
		return container;
	}

	public LinearLayout createGridSkeleton(Context ctx, int rowsCount) {
		float d = ctx.getResources().getDisplayMetrics().density;
		LinearLayout container = new LinearLayout(ctx);
		container.setOrientation(LinearLayout.VERTICAL);
		container.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		for (int r = 0; r < rowsCount; r++) {
			LinearLayout row = new LinearLayout(ctx);
			row.setOrientation(LinearLayout.HORIZONTAL);
			LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rLp.bottomMargin = (int) (14 * d);
			row.setLayoutParams(rLp);

			for (int c = 0; c < 3; c++) {
				LinearLayout cell = new LinearLayout(ctx);
				cell.setOrientation(LinearLayout.VERTICAL);
				LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
				if (c < 2) cLp.rightMargin = (int) (8 * d);
				cell.setLayoutParams(cLp);

				View cover = block(ctx, ViewGroup.LayoutParams.MATCH_PARENT, (int) (146 * d), 10f);
				View title = block(ctx, ViewGroup.LayoutParams.MATCH_PARENT, (int) (13 * d), 5f);
				((LinearLayout.LayoutParams) title.getLayoutParams()).topMargin = (int) (7 * d);
				cell.addView(cover);
				cell.addView(title);
				row.addView(cell);
			}
			container.addView(row);
		}
		return container;
	}

	public LinearLayout createDetailSkeleton(Context ctx) {
		float d = ctx.getResources().getDisplayMetrics().density;
		LinearLayout container = new LinearLayout(ctx);
		container.setOrientation(LinearLayout.VERTICAL);
		container.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (24 * d));
		container.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		View hero = block(ctx, ViewGroup.LayoutParams.MATCH_PARENT, (int) (200 * d), 16f);
		((LinearLayout.LayoutParams) hero.getLayoutParams()).bottomMargin = (int) (16 * d);
		container.addView(hero);

		View t1 = block(ctx, (int) (220 * d), (int) (20 * d), 7f);
		((LinearLayout.LayoutParams) t1.getLayoutParams()).bottomMargin = (int) (10 * d);
		container.addView(t1);

		View t2 = block(ctx, (int) (140 * d), (int) (14 * d), 6f);
		((LinearLayout.LayoutParams) t2.getLayoutParams()).bottomMargin = (int) (18 * d);
		container.addView(t2);

		container.addView(createListSkeleton(ctx, 4, true));
		return container;
	}

	private class ShimmerBlock extends View {
		private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final Paint shimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final RectF rect = new RectF();
		private final Matrix mat = new Matrix();
		private final float radPx;
		private LinearGradient grad;
		private int lastW = -1;

		ShimmerBlock(Context ctx, float radPx) {
			super(ctx);
			this.radPx = radPx;
			basePaint.setColor(Color.parseColor("#161922"));
		}

		@Override
		protected void onDraw(Canvas canvas) {
			int w = getWidth();
			int h = getHeight();
			if (w <= 0 || h <= 0) return;
			rect.set(0f, 0f, w, h);
			canvas.drawRoundRect(rect, radPx, radPx, basePaint);
			if (grad == null || lastW != w) {
				lastW = w;
				grad = new LinearGradient(
					-w * 0.6f, 0f, w * 0.6f, h * 0.35f,
					new int[]{Color.TRANSPARENT, Color.parseColor("#2A3144"), Color.TRANSPARENT},
					new float[]{0f, 0.5f, 1f},
					Shader.TileMode.CLAMP
				);
				shimPaint.setShader(grad);
			}
			float tx = -w * 0.8f + (w * 2.6f * phase);
			mat.setTranslate(tx, 0f);
			grad.setLocalMatrix(mat);
			canvas.drawRoundRect(rect, radPx, radPx, shimPaint);
		}
	}
}
