package com.dongflix;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class UserBadgeView extends LinearLayout {

	private final ShimmerTextView tvLevelBadge;
	private final ShimmerIconView ivAdminCrown;
	private final ShimmerIconView ivVerifiedBlue;

	public UserBadgeView(Context context) {
		super(context);
		setOrientation(HORIZONTAL);
		setGravity(Gravity.CENTER_VERTICAL);
		setClipChildren(false);
		setClipToPadding(false);

		float d = context.getResources().getDisplayMetrics().density;

		tvLevelBadge = new ShimmerTextView(context);
		tvLevelBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
		tvLevelBadge.setTypeface(null, Typeface.NORMAL);
		tvLevelBadge.setMaxLines(1);
		tvLevelBadge.setPadding((int) (7f * d), (int) (1.8f * d), (int) (7f * d), (int) (1.8f * d));
		tvLevelBadge.setShimmerEnabled(true);

		ivAdminCrown = new ShimmerIconView(context);
		int crownPx = (int) (16 * d);
		LayoutParams crownLp = new LayoutParams(crownPx, crownPx);
		crownLp.leftMargin = (int) (5 * d);
		ivAdminCrown.setLayoutParams(crownLp);
		ivAdminCrown.setImageResource(R.drawable.ic_crown_admin);
		ivAdminCrown.setVisibility(GONE);

		ivVerifiedBlue = new ShimmerIconView(context);
		int verPx = (int) (15 * d);
		LayoutParams verLp = new LayoutParams(verPx, verPx);
		verLp.leftMargin = (int) (4 * d);
		ivVerifiedBlue.setLayoutParams(verLp);
		ivVerifiedBlue.setImageResource(R.drawable.ic_verified_blue);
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
			GradientDrawable lvBg = new GradientDrawable(
				GradientDrawable.Orientation.LEFT_RIGHT,
				new int[]{Color.parseColor("#FDE047"), Color.parseColor("#F59E0B")}
			);
			lvBg.setCornerRadius(100f);
			lvBg.setStroke(Math.max(1, (int) (0.8f * d)), Color.parseColor("#88FEF08A"));
			tvLevelBadge.setBackground(lvBg);
			ivAdminCrown.setVisibility(VISIBLE);
		} else {
			int level = computeLevelFromExp(exp);
			tvLevelBadge.setText("Lv" + level);
			tvLevelBadge.setTextColor(Color.WHITE);
			GradientDrawable lvBg;
			if (isVerifiedDonatur) {
				lvBg = new GradientDrawable(
					GradientDrawable.Orientation.LEFT_RIGHT,
					new int[]{Color.parseColor("#A855F7"), Color.parseColor("#6366F1"), Color.parseColor("#38BDF8")}
				);
				lvBg.setStroke(Math.max(1, (int) (0.8f * d)), Color.parseColor("#99C084FC"));
			} else {
				lvBg = new GradientDrawable(
					GradientDrawable.Orientation.LEFT_RIGHT,
					new int[]{Color.parseColor("#0284C7"), Color.parseColor("#6366F1")}
				);
				lvBg.setStroke(Math.max(1, (int) (0.8f * d)), Color.parseColor("#6638BDF8"));
			}
			lvBg.setCornerRadius(100f);
			tvLevelBadge.setBackground(lvBg);
			ivAdminCrown.setVisibility(GONE);
		}
		tvLevelBadge.setShimmerEnabled(true);
		ivVerifiedBlue.setVisibility(isVerifiedDonatur ? VISIBLE : GONE);
	}
}
