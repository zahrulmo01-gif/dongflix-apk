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
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class UserBadgeView extends LinearLayout {

	private final TextView tvLevelBadge;
	private final ImageView ivAdminCrown;
	private final ImageView ivVerifiedBlue;
	private final Paint shimmerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Matrix shimmerMatrix = new Matrix();
	private final RectF shimmerRect = new RectF();
	private LinearGradient shimmerGradient;
	private int lastShimmerWidth = -1;
	private float shimmerPhase = 0f;
	private ValueAnimator shimmerAnimator;

	public UserBadgeView(Context context) {
		super(context);
		setOrientation(HORIZONTAL);
		setGravity(Gravity.CENTER_VERTICAL);
		setClipChildren(false);
		setClipToPadding(false);

		float d = context.getResources().getDisplayMetrics().density;

		tvLevelBadge = new TextView(context);
		tvLevelBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
		tvLevelBadge.setTypeface(null, Typeface.BOLD);
		tvLevelBadge.setMaxLines(1);
		tvLevelBadge.setPadding((int) (6.5f * d), (int) (1.5f * d), (int) (6.5f * d), (int) (1.5f * d));

		ivAdminCrown = new ImageView(context);
		int crownPx = (int) (16 * d);
		LayoutParams crownLp = new LayoutParams(crownPx, crownPx);
		crownLp.leftMargin = (int) (5 * d);
		ivAdminCrown.setLayoutParams(crownLp);
		ivAdminCrown.setImageResource(R.drawable.ic_crown_admin);
		ivAdminCrown.setScaleType(ImageView.ScaleType.FIT_CENTER);
		ivAdminCrown.setVisibility(GONE);

		ivVerifiedBlue = new ImageView(context);
		int verPx = (int) (15 * d);
		LayoutParams verLp = new LayoutParams(verPx, verPx);
		verLp.leftMargin = (int) (4 * d);
		ivVerifiedBlue.setLayoutParams(verLp);
		ivVerifiedBlue.setImageResource(R.drawable.ic_verified_blue);
		ivVerifiedBlue.setScaleType(ImageView.ScaleType.FIT_CENTER);
		ivVerifiedBlue.setVisibility(GONE);

		addView(tvLevelBadge, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
		addView(ivAdminCrown);
		addView(ivVerifiedBlue);
	}

	public static int computeLevelFromExp(long exp) {
		if (exp <= 0L) return 1;
		return (int) ((exp - 1L) / 1000L) + 1;
	}

	public void bindUserBadges(long exp, boolean isAdmin) {
		bindUserBadges(exp, isAdmin, false);
	}

	public void bindUserBadges(long exp, boolean isAdmin, boolean isVerifiedDonatur) {
		float d = getContext().getResources().getDisplayMetrics().density;

		if (isAdmin) {
			tvLevelBadge.setText("Lv999+");
			tvLevelBadge.setTextColor(Color.parseColor("#451A03"));
			GradientDrawable lvBg = new GradientDrawable();
			lvBg.setCornerRadius(100f);
			lvBg.setColor(Color.parseColor("#FBBF24"));
			tvLevelBadge.setBackground(lvBg);
			ivAdminCrown.setVisibility(VISIBLE);
		} else {
			int level = computeLevelFromExp(exp);
			tvLevelBadge.setText("Lv" + level);
			tvLevelBadge.setTextColor(Color.parseColor("#38BDF8"));
			GradientDrawable lvBg = new GradientDrawable();
			lvBg.setCornerRadius(100f);
			lvBg.setColor(Color.parseColor("#2638BDF8"));
			lvBg.setStroke(Math.max(1, (int) (0.8f * d)), Color.parseColor("#5538BDF8"));
			tvLevelBadge.setBackground(lvBg);
			ivAdminCrown.setVisibility(GONE);
		}
		ivVerifiedBlue.setVisibility(isVerifiedDonatur ? VISIBLE : GONE);
	}

	@Override
	protected void onAttachedToWindow() {
		super.onAttachedToWindow();
		startShimmer();
	}

	@Override
	protected void onDetachedFromWindow() {
		stopShimmer();
		super.onDetachedFromWindow();
	}

	private void startShimmer() {
		if (shimmerAnimator != null && shimmerAnimator.isRunning()) return;
		shimmerAnimator = ValueAnimator.ofFloat(0f, 1f);
		shimmerAnimator.setDuration(1500L);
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
	protected void dispatchDraw(Canvas canvas) {
		super.dispatchDraw(canvas);
		int w = getWidth();
		int h = getHeight();
		if (w <= 0 || h <= 0) return;

		if (shimmerGradient == null || lastShimmerWidth != w) {
			lastShimmerWidth = w;
			float bandW = Math.max(40f, w * 0.45f);
			shimmerGradient = new LinearGradient(
				-bandW, 0f, bandW, h * 0.5f,
				new int[]{0x00FFFFFF, 0x77FFFFFF, 0x00FFFFFF},
				new float[]{0f, 0.5f, 1f},
				Shader.TileMode.CLAMP
			);
			shimmerPaint.setShader(shimmerGradient);
		}

		float travel = (w * 2.2f) * shimmerPhase - (w * 0.6f);
		shimmerMatrix.setTranslate(travel, 0f);
		shimmerGradient.setLocalMatrix(shimmerMatrix);
		shimmerRect.set(0f, 0f, w, h);
		canvas.drawRoundRect(shimmerRect, h / 2f, h / 2f, shimmerPaint);
	}
}
