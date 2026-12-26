package com.dongflix;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;

public class UserBadgeView extends LinearLayout {

	public static final class LevelTier {
		public final int index;
		public final String name;
		public final int minLevel;
		public final int maxLevel; // -1 for open-ended (Absolute)
		public final int accentColor;
		public final int bgColor;
		public final int strokeColor;
		public final boolean shimmer;

		LevelTier(int index, String name, int minLevel, int maxLevel, String accentHex, String bgHex, String strokeHex, boolean shimmer) {
			this.index = index;
			this.name = name;
			this.minLevel = minLevel;
			this.maxLevel = maxLevel;
			this.accentColor = Color.parseColor(accentHex);
			this.bgColor = Color.parseColor(bgHex);
			this.strokeColor = Color.parseColor(strokeHex);
			this.shimmer = shimmer;
		}

		public String formatRange() {
			if (maxLevel > 0) return "Lv. " + minLevel + " - " + maxLevel;
			return minLevel == 301 ? "Lv. 300+" : ("Lv. " + minLevel + "+");
		}
	}

	public static final LevelTier[] LEVEL_TIERS = new LevelTier[]{
		new LevelTier(0,  "Common",       1,   10,  "#D4D4D8", "#20222A", "#52525B", false),
		new LevelTier(1,  "Uncommon",     11,  20,  "#4ADE80", "#10241A", "#22C55E", false),
		new LevelTier(2,  "Rare",         21,  30,  "#60A5FA", "#0F2138", "#3B82F6", true),
		new LevelTier(3,  "Epic",         31,  40,  "#C084FC", "#1F1435", "#9333EA", true),
		new LevelTier(4,  "Heroic",       41,  50,  "#2DD4BF", "#0D2526", "#14B8A6", true),
		new LevelTier(5,  "Legendary",    51,  60,  "#FBBF24", "#2A1A0E", "#F59E0B", true),
		new LevelTier(6,  "Mythic",       61,  70,  "#F87171", "#2B1215", "#EF4444", true),
		new LevelTier(7,  "Immortal",     71,  80,  "#F472B6", "#291224", "#EC4899", true),
		new LevelTier(8,  "Prisma",       81,  90,  "#A5B4FC", "#1C1A33", "#818CF8", true),
		new LevelTier(9,  "Transcendent", 91,  100, "#FDE68A", "#262015", "#D4AF37", true),
		new LevelTier(10, "Celestial",    101, 120, "#7DD3FC", "#10222E", "#38BDF8", true),
		new LevelTier(11, "Cosmic",       121, 150, "#A78BFA", "#1A1536", "#6366F1", true),
		new LevelTier(12, "Eternal",      151, 200, "#FDBA74", "#261912", "#C27849", true),
		new LevelTier(13, "Infinity",     201, 300, "#F9A8D4", "#1F1624", "#EC4899", true),
		new LevelTier(14, "Absolute",     301, -1,  "#FDE047", "#26210C", "#EAB308", true)
	};

	private final LinearLayout levelPill;
	private final ImageView ivLevelIcon;
	private final ShimmerTextView tvLevelBadge;
	private final ShimmerIconView ivAdminCrown;
	private final ShimmerIconView ivModerator;
	private final ShimmerIconView ivVerifiedBlue;
	private int currentLevel = 1;

	public UserBadgeView(Context context) {
		super(context);
		setOrientation(HORIZONTAL);
		setGravity(Gravity.CENTER_VERTICAL);
		setClipChildren(false);
		setClipToPadding(false);

		float d = context.getResources().getDisplayMetrics().density;

		levelPill = new LinearLayout(context);
		levelPill.setOrientation(HORIZONTAL);
		levelPill.setGravity(Gravity.CENTER_VERTICAL);
		levelPill.setPadding((int) (6f * d), (int) (1.8f * d), (int) (7f * d), (int) (1.8f * d));

		ivLevelIcon = new ImageView(context);
		int icPx = (int) (10.5f * d);
		LayoutParams icLp = new LayoutParams(icPx, icPx);
		icLp.rightMargin = (int) (3.5f * d);
		ivLevelIcon.setLayoutParams(icLp);
		ivLevelIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);

		tvLevelBadge = new ShimmerTextView(context);
		tvLevelBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
		tvLevelBadge.setTypeface(null, Typeface.BOLD);
		tvLevelBadge.setMaxLines(1);
		tvLevelBadge.setIncludeFontPadding(false);
		tvLevelBadge.setShimmerEnabled(false);

		levelPill.addView(ivLevelIcon);
		levelPill.addView(tvLevelBadge, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

		ivAdminCrown = new ShimmerIconView(context);
		int crownPx = (int) (16 * d);
		LayoutParams crownLp = new LayoutParams(crownPx, crownPx);
		crownLp.leftMargin = (int) (5 * d);
		ivAdminCrown.setLayoutParams(crownLp);
		ivAdminCrown.setImageResource(R.drawable.ic_crown_admin);
		ivAdminCrown.setVisibility(GONE);

		ivModerator = new ShimmerIconView(context);
		int modPx = (int) (15.5f * d);
		LayoutParams modLp = new LayoutParams(modPx, modPx);
		modLp.leftMargin = (int) (4 * d);
		ivModerator.setLayoutParams(modLp);
		ivModerator.setImageResource(R.drawable.ic_moderator_badge);
		ivModerator.setVisibility(GONE);

		ivVerifiedBlue = new ShimmerIconView(context);
		int verPx = (int) (15 * d);
		LayoutParams verLp = new LayoutParams(verPx, verPx);
		verLp.leftMargin = (int) (4 * d);
		ivVerifiedBlue.setLayoutParams(verLp);
		ivVerifiedBlue.setImageResource(R.drawable.ic_verified_blue);
		ivVerifiedBlue.setVisibility(GONE);

		addView(levelPill, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
		addView(ivAdminCrown);
		addView(ivModerator);
		addView(ivVerifiedBlue);
	}

	public void setProfileBadgeStyle() {
		float d = getContext().getResources().getDisplayMetrics().density;
		levelPill.setPadding((int) (7.5f * d), (int) (2.6f * d), (int) (8.5f * d), (int) (2.6f * d));
		int icPx = (int) (12.5f * d);
		LayoutParams icLp = (LayoutParams) ivLevelIcon.getLayoutParams();
		icLp.width = icPx;
		icLp.height = icPx;
		icLp.rightMargin = (int) (4 * d);
		ivLevelIcon.setLayoutParams(icLp);
		tvLevelBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);

		int crownPx = (int) (19.5f * d);
		LayoutParams crownLp = (LayoutParams) ivAdminCrown.getLayoutParams();
		crownLp.width = crownPx;
		crownLp.height = crownPx;
		crownLp.leftMargin = (int) (6 * d);
		ivAdminCrown.setLayoutParams(crownLp);

		int modPx = (int) (19f * d);
		LayoutParams modLp = (LayoutParams) ivModerator.getLayoutParams();
		modLp.width = modPx;
		modLp.height = modPx;
		modLp.leftMargin = (int) (5 * d);
		ivModerator.setLayoutParams(modLp);

		int verPx = (int) (18.5f * d);
		LayoutParams verLp = (LayoutParams) ivVerifiedBlue.getLayoutParams();
		verLp.width = verPx;
		verLp.height = verPx;
		verLp.leftMargin = (int) (5 * d);
		ivVerifiedBlue.setLayoutParams(verLp);
	}

	public void setBadgeClickListeners(OnClickListener levelClick, OnClickListener adminClick,
									   OnClickListener moderatorClick, OnClickListener donaturClick) {
		levelPill.setOnClickListener(levelClick);
		ivAdminCrown.setOnClickListener(adminClick);
		ivModerator.setOnClickListener(moderatorClick);
		ivVerifiedBlue.setOnClickListener(donaturClick);
	}

	public static int computeLevelFromExp(long exp) {
		if (exp <= 0L) return 1;
		return (int) ((exp - 1L) / 1000L) + 1;
	}

	public static LevelTier getTierForLevel(int level) {
		if (level <= 1) return LEVEL_TIERS[0];
		int idx = (level - 1) / 10;
		if (idx < 0) idx = 0;
		if (idx >= LEVEL_TIERS.length) idx = LEVEL_TIERS.length - 1;
		return LEVEL_TIERS[idx];
	}

	public int getCurrentLevel() {
		return currentLevel;
	}

	public void bindUserBadges(long exp, boolean isAdmin) {
		bindUserBadges(exp, isAdmin, false, false);
	}

	public static int blendColor(int bg, int accent, float ratio) {
		float inv = 1f - ratio;
		int r = Math.round(Color.red(bg) * inv + Color.red(accent) * ratio);
		int g = Math.round(Color.green(bg) * inv + Color.green(accent) * ratio);
		int b = Math.round(Color.blue(bg) * inv + Color.blue(accent) * ratio);
		return Color.argb(255, Math.min(255, r), Math.min(255, g), Math.min(255, b));
	}

	public static Drawable createTierPillBackground(Context ctx, final LevelTier tier, final float d, boolean withShimmer) {
		final int startColor = blendColor(tier.bgColor, tier.accentColor, 0.24f);
		final int endColor = tier.bgColor;
		final boolean animate = withShimmer && tier.shimmer && !ThemeAccentHelper.isLiteModeEnabled(ctx);
		if (!animate) {
			GradientDrawable bg = new GradientDrawable(
				GradientDrawable.Orientation.LEFT_RIGHT,
				new int[]{startColor, endColor}
			);
			bg.setCornerRadius(999f);
			return bg;
		}
		return new Drawable() {
			private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final RectF box = new RectF();
			private final Path clip = new Path();
			private float lastW = -1f, lastH = -1f;
			private android.graphics.LinearGradient bgGrad;
			private float phase = 0f;
			private long lastMs = 0L;
			private final Runnable tick = new Runnable() {
				@Override public void run() {
					long now = android.os.SystemClock.uptimeMillis();
					if (now - lastMs >= 33L) {
						lastMs = now;
						phase = (phase + 0.022f) % 1f;
						invalidateSelf();
					}
					if (getCallback() instanceof View) {
						View v = (View) getCallback();
						if (v.isAttachedToWindow()) {
							v.postDelayed(this, 33L);
						}
					}
				}
			};
			private boolean started = false;

			@Override
			public void draw(@NonNull Canvas c) {
				Rect b = getBounds();
				float w = b.width();
				float h = b.height();
				if (w <= 0 || h <= 0) return;
				if (!started && getCallback() instanceof View) {
					started = true;
					((View) getCallback()).postDelayed(tick, 33L);
				}
				box.set(b.left, b.top, b.right, b.bottom);
				float r = box.height() / 2f;
				if (w != lastW || h != lastH) {
					lastW = w;
					lastH = h;
					bgGrad = new android.graphics.LinearGradient(
						box.left, box.top, box.right, box.bottom,
						new int[]{startColor, endColor}, null, android.graphics.Shader.TileMode.CLAMP
					);
				}
				clip.reset();
				clip.addRoundRect(box, r, r, Path.Direction.CW);
				c.save();
				c.clipPath(clip);
				fill.setShader(bgGrad);
				c.drawRect(box, fill);

				// Subtle diagonal shimmer sweeping across the pill background itself
				float sx = box.left - w * 0.6f + (w * 2.2f) * phase;
				sheen.setShader(new android.graphics.LinearGradient(
					sx, box.top, sx + w * 0.48f, box.bottom,
					new int[]{0x00FFFFFF, 0x38FFFFFF, 0x00FFFFFF},
					new float[]{0f, 0.5f, 1f},
					android.graphics.Shader.TileMode.CLAMP
				));
				c.drawRect(box, sheen);
				c.restore();
			}

			@Override public void setAlpha(int alpha) { fill.setAlpha(alpha); }
			@Override public void setColorFilter(ColorFilter cf) { fill.setColorFilter(cf); }
			@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
		};
	}

	public void bindUserBadges(long exp, boolean isAdmin, boolean isVerifiedDonatur) {
		bindUserBadges(exp, isAdmin, isVerifiedDonatur, false);
	}

	public void bindUserBadges(long exp, boolean isAdmin, boolean isVerifiedDonatur, boolean isModerator) {
		float d = getContext().getResources().getDisplayMetrics().density;
		currentLevel = computeLevelFromExp(exp);
		LevelTier tier = isAdmin ? LEVEL_TIERS[LEVEL_TIERS.length - 1] : getTierForLevel(currentLevel);

		ivLevelIcon.setImageDrawable(createTierIconDrawable(tier.index, tier.accentColor));
		tvLevelBadge.setText("Lv." + currentLevel);
		tvLevelBadge.setTextColor(tier.accentColor);
		tvLevelBadge.setShimmerEnabled(false);
		levelPill.setBackground(createTierPillBackground(getContext(), tier, d, tier.shimmer));

		ivAdminCrown.setVisibility(isAdmin ? VISIBLE : GONE);
		ivModerator.setVisibility(isModerator ? VISIBLE : GONE);
		ivVerifiedBlue.setVisibility(isVerifiedDonatur ? VISIBLE : GONE);
	}

	public static Drawable createTierIconDrawable(final int tierIndex, final int color) {
		return new Drawable() {
			private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Path path = new Path();
			private final RectF oval = new RectF();

			{
				fill.setColor(color);
				fill.setStyle(Paint.Style.FILL);
				stroke.setColor(color);
				stroke.setStyle(Paint.Style.STROKE);
				stroke.setStrokeCap(Paint.Cap.ROUND);
				stroke.setStrokeJoin(Paint.Join.ROUND);
			}

			@Override
			public void draw(@NonNull Canvas c) {
				Rect b = getBounds();
				float w = b.width();
				float h = b.height();
				if (w <= 0 || h <= 0) return;
				float cx = b.exactCenterX();
				float cy = b.exactCenterY();
				float r = Math.min(w, h) * 0.42f;
				stroke.setStrokeWidth(Math.max(1.2f, Math.min(w, h) * 0.11f));
				path.reset();

				switch (tierIndex) {
					case 0: // Common: pebble
						oval.set(cx - r * 0.95f, cy - r * 0.62f, cx + r * 0.95f, cy + r * 0.68f);
						c.drawOval(oval, fill);
						break;
					case 1: // Uncommon: leaf
						path.moveTo(cx - r * 0.7f, cy + r * 0.75f);
						path.quadTo(cx - r * 0.85f, cy - r * 0.55f, cx + r * 0.78f, cy - r * 0.8f);
						path.quadTo(cx + r * 0.85f, cy + r * 0.55f, cx - r * 0.7f, cy + r * 0.75f);
						c.drawPath(path, fill);
						break;
					case 2: // Rare: droplet
						path.moveTo(cx, cy - r);
						path.quadTo(cx + r * 0.95f, cy + r * 0.1f, cx + r * 0.62f, cy + r * 0.62f);
						path.quadTo(cx, cy + r * 1.15f, cx - r * 0.62f, cy + r * 0.62f);
						path.quadTo(cx - r * 0.95f, cy + r * 0.1f, cx, cy - r);
						c.drawPath(path, fill);
						break;
					case 3: // Epic: crystal
						path.moveTo(cx, cy - r);
						path.lineTo(cx + r * 0.65f, cy - r * 0.25f);
						path.lineTo(cx + r * 0.5f, cy + r * 0.75f);
						path.lineTo(cx, cy + r);
						path.lineTo(cx - r * 0.5f, cy + r * 0.75f);
						path.lineTo(cx - r * 0.65f, cy - r * 0.25f);
						path.close();
						c.drawPath(path, fill);
						break;
					case 4: // Heroic: lightning bolt
						path.moveTo(cx + r * 0.15f, cy - r);
						path.lineTo(cx - r * 0.6f, cy + r * 0.12f);
						path.lineTo(cx - r * 0.02f, cy + r * 0.12f);
						path.lineTo(cx - r * 0.22f, cy + r);
						path.lineTo(cx + r * 0.6f, cy - r * 0.16f);
						path.lineTo(cx + r * 0.04f, cy - r * 0.16f);
						path.close();
						c.drawPath(path, fill);
						break;
					case 5: // Legendary: flame
						path.moveTo(cx, cy - r);
						path.quadTo(cx + r * 0.95f, cy - r * 0.1f, cx + r * 0.68f, cy + r * 0.55f);
						path.quadTo(cx, cy + r * 1.15f, cx - r * 0.68f, cy + r * 0.55f);
						path.quadTo(cx - r * 0.9f, cy + r * 0.02f, cx - r * 0.35f, cy - r * 0.4f);
						path.quadTo(cx - r * 0.25f, cy + r * 0.1f, cx, cy - r);
						c.drawPath(path, fill);
						break;
					case 6: // Mythic: eye
						path.moveTo(cx - r, cy);
						path.quadTo(cx, cy - r * 0.95f, cx + r, cy);
						path.quadTo(cx, cy + r * 0.95f, cx - r, cy);
						c.drawPath(path, stroke);
						c.drawCircle(cx, cy, r * 0.34f, fill);
						break;
					case 7: // Immortal: feather
						path.moveTo(cx - r * 0.72f, cy + r * 0.85f);
						path.quadTo(cx - r * 0.5f, cy - r * 0.65f, cx + r * 0.75f, cy - r * 0.82f);
						path.quadTo(cx + r * 0.45f, cy + r * 0.45f, cx - r * 0.72f, cy + r * 0.85f);
						c.drawPath(path, fill);
						break;
					case 8: // Prisma: triangle prism
						path.moveTo(cx, cy - r * 0.92f);
						path.lineTo(cx + r * 0.92f, cy + r * 0.72f);
						path.lineTo(cx - r * 0.92f, cy + r * 0.72f);
						path.close();
						c.drawPath(path, stroke);
						break;
					case 9: // Transcendent: 4-point star
						path.moveTo(cx, cy - r);
						path.quadTo(cx + r * 0.18f, cy - r * 0.18f, cx + r, cy);
						path.quadTo(cx + r * 0.18f, cy + r * 0.18f, cx, cy + r);
						path.quadTo(cx - r * 0.18f, cy + r * 0.18f, cx - r, cy);
						path.quadTo(cx - r * 0.18f, cy - r * 0.18f, cx, cy - r);
						c.drawPath(path, fill);
						break;
					case 10: // Celestial: crescent moon
						path.addCircle(cx, cy, r * 0.88f, Path.Direction.CW);
						Path cut = new Path();
						cut.addCircle(cx + r * 0.36f, cy - r * 0.18f, r * 0.72f, Path.Direction.CW);
						path.op(cut, Path.Op.DIFFERENCE);
						c.drawPath(path, fill);
						break;
					case 11: // Cosmic: planet with ring
						c.drawCircle(cx, cy, r * 0.52f, fill);
						oval.set(cx - r, cy - r * 0.3f, cx + r, cy + r * 0.3f);
						c.save();
						c.rotate(-22f, cx, cy);
						c.drawOval(oval, stroke);
						c.restore();
						break;
					case 12: // Eternal: hourglass
						path.moveTo(cx - r * 0.7f, cy - r * 0.82f);
						path.lineTo(cx + r * 0.7f, cy - r * 0.82f);
						path.lineTo(cx - r * 0.7f, cy + r * 0.82f);
						path.lineTo(cx + r * 0.7f, cy + r * 0.82f);
						path.close();
						c.drawPath(path, stroke);
						break;
					case 13: // Infinity
						oval.set(cx - r * 0.92f, cy - r * 0.44f, cx, cy + r * 0.44f);
						c.drawOval(oval, stroke);
						oval.set(cx, cy - r * 0.44f, cx + r * 0.92f, cy + r * 0.44f);
						c.drawOval(oval, stroke);
						break;
					default: // Absolute: sun
						c.drawCircle(cx, cy, r * 0.5f, fill);
						for (int i = 0; i < 8; i++) {
							double ang = i * Math.PI / 4.0;
							float x1 = cx + (float) Math.cos(ang) * r * 0.72f;
							float y1 = cy + (float) Math.sin(ang) * r * 0.72f;
							float x2 = cx + (float) Math.cos(ang) * r;
							float y2 = cy + (float) Math.sin(ang) * r;
							c.drawLine(x1, y1, x2, y2, stroke);
						}
						break;
				}
			}

			@Override public void setAlpha(int alpha) { fill.setAlpha(alpha); stroke.setAlpha(alpha); }
			@Override public void setColorFilter(ColorFilter cf) { fill.setColorFilter(cf); stroke.setColorFilter(cf); }
			@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
		};
	}

	public static void showLevelTiersDialog(Context ctx, int currentLevel) {
		if (ctx == null) return;
		float d = ctx.getResources().getDisplayMetrics().density;
		final Dialog dialog = new Dialog(ctx);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(ctx);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (18 * d), (int) (18 * d), (int) (16 * d));
		GradientDrawable rootBg = new GradientDrawable();
		rootBg.setColor(Color.parseColor("#0F1117"));
		rootBg.setCornerRadius(24 * d);
		rootBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#24FFFFFF"));
		root.setBackground(rootBg);

		Typeface fontBold = FontHelper.getBold(ctx);
		Typeface fontReg = FontHelper.getRegular(ctx);

		LinearLayout header = new LinearLayout(ctx);
		header.setOrientation(LinearLayout.HORIZONTAL);
		header.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		hLp.bottomMargin = (int) (12 * d);
		header.setLayoutParams(hLp);

		TextView tvTitle = new TextView(ctx);
		tvTitle.setText("Tingkat Level");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
		tvTitle.setTypeface(fontBold);
		tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		header.addView(tvTitle);

		TextView btnClose = new TextView(ctx);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.parseColor("#94A3B8"));
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		btnClose.setPadding((int) (8 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { dialog.dismiss(); }
		});
		header.addView(btnClose);
		root.addView(header);

		ScrollView sv = new ScrollView(ctx);
		sv.setVerticalScrollBarEnabled(false);
		int maxScrollH = (int) (ctx.getResources().getDisplayMetrics().heightPixels * 0.68f);
		sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, maxScrollH));

		LinearLayout list = new LinearLayout(ctx);
		list.setOrientation(LinearLayout.VERTICAL);

		LevelTier currentTier = getTierForLevel(currentLevel);

		for (LevelTier tier : LEVEL_TIERS) {
			boolean isCurrent = (tier.index == currentTier.index);
			LinearLayout row = new LinearLayout(ctx);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			row.setPadding((int) (10 * d), (int) (9 * d), (int) (12 * d), (int) (9 * d));
			LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rLp.bottomMargin = (int) (6 * d);
			row.setLayoutParams(rLp);
			if (isCurrent) {
				GradientDrawable rBg = new GradientDrawable();
				rBg.setColor(tier.bgColor);
				rBg.setCornerRadius(16 * d);
				rBg.setStroke(Math.max(1, (int) (1 * d)), tier.strokeColor);
				row.setBackground(rBg);
			}

			FrameLayout iconCircle = new FrameLayout(ctx);
			int cSz = (int) (38 * d);
			LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(cSz, cSz);
			cLp.rightMargin = (int) (12 * d);
			iconCircle.setLayoutParams(cLp);
			GradientDrawable cBg = new GradientDrawable();
			cBg.setShape(GradientDrawable.OVAL);
			cBg.setColor(tier.bgColor);
			cBg.setStroke(Math.max(1, (int) (1.2f * d)), tier.strokeColor);
			iconCircle.setBackground(cBg);

			ImageView iv = new ImageView(ctx);
			int iSz = (int) (18 * d);
			iv.setLayoutParams(new FrameLayout.LayoutParams(iSz, iSz, Gravity.CENTER));
			iv.setImageDrawable(createTierIconDrawable(tier.index, tier.accentColor));
			iconCircle.addView(iv);
			row.addView(iconCircle);

			LinearLayout infoCol = new LinearLayout(ctx);
			infoCol.setOrientation(LinearLayout.VERTICAL);
			infoCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			TextView tvName = new TextView(ctx);
			tvName.setText(tier.name);
			tvName.setTextColor(tier.accentColor);
			tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
			tvName.setTypeface(fontBold);
			infoCol.addView(tvName);

			LinearLayout rangePill = new LinearLayout(ctx);
			rangePill.setOrientation(LinearLayout.HORIZONTAL);
			rangePill.setGravity(Gravity.CENTER_VERTICAL);
			rangePill.setPadding((int) (7 * d), (int) (2 * d), (int) (8 * d), (int) (2 * d));
			LinearLayout.LayoutParams rpLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rpLp.topMargin = (int) (3 * d);
			rangePill.setLayoutParams(rpLp);
			GradientDrawable rpBg = new GradientDrawable();
			rpBg.setColor(tier.bgColor);
			rpBg.setCornerRadius(100f);
			rpBg.setStroke(Math.max(1, (int) (0.7f * d)), tier.strokeColor);
			rangePill.setBackground(rpBg);

			ImageView rpIc = new ImageView(ctx);
			int rpIcSz = (int) (10 * d);
			LinearLayout.LayoutParams rpiLp = new LinearLayout.LayoutParams(rpIcSz, rpIcSz);
			rpiLp.rightMargin = (int) (4 * d);
			rpIc.setLayoutParams(rpiLp);
			rpIc.setImageDrawable(createTierIconDrawable(tier.index, tier.accentColor));
			rangePill.addView(rpIc);

			TextView tvRange = new TextView(ctx);
			tvRange.setText(tier.formatRange());
			tvRange.setTextColor(Color.WHITE);
			tvRange.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
			tvRange.setTypeface(fontReg);
			rangePill.addView(tvRange);

			infoCol.addView(rangePill);
			row.addView(infoCol);

			TextView tvStatus = new TextView(ctx);
			tvStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			tvStatus.setTypeface(isCurrent ? fontBold : fontReg);
			if (isCurrent) {
				tvStatus.setText("Sekarang");
				tvStatus.setTextColor(Color.WHITE);
			} else if (tier.index < currentTier.index) {
				tvStatus.setText("Tercapai");
				tvStatus.setTextColor(Color.parseColor("#64748B"));
			} else {
				int need = Math.max(1, tier.minLevel - currentLevel);
				tvStatus.setText(need + " lagi");
				tvStatus.setTextColor(Color.parseColor("#94A3B8"));
			}
			row.addView(tvStatus);
			list.addView(row);
		}

		sv.addView(list);
		root.addView(sv);

		dialog.setContentView(root);
		Window dw = dialog.getWindow();
		if (dw != null) {
			dw.setBackgroundDrawableResource(android.R.color.transparent);
			int wPx = (int) (ctx.getResources().getDisplayMetrics().widthPixels * 0.92f);
			dw.setLayout(wPx, ViewGroup.LayoutParams.WRAP_CONTENT);
		}
		dialog.show();
	}
}
