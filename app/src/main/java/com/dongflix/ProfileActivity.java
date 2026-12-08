package com.dongflix;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.Locale;

public class ProfileActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";

	private String targetUserKey = "";
	private String myUserKey = "";
	private boolean isFollowing = false;

	private ImageView ivAvatar, ivBanner;
	private TextView tvName, tvTag, tvLevel, btnFollow, tvFollowersCount, tvFollowingCount, tvWatchCount, tvExpInfo, tvBio;
	private DatabaseReference targetUserRef;
	private ValueEventListener targetUserListener;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		getWindow().setStatusBarColor(Color.parseColor("#0B0C10"));
		getWindow().setNavigationBarColor(Color.parseColor("#0B0C10"));
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
			getWindow().getDecorView().setSystemUiVisibility(0);
		}

		FirebaseUser cur = FirebaseAuth.getInstance().getCurrentUser();
		if (cur != null && cur.getEmail() != null) {
			myUserKey = cur.getEmail().trim().toLowerCase(Locale.US).replace(".", ",");
		} else if (cur != null) {
			myUserKey = cur.getUid();
		}

		targetUserKey = getIntent().getStringExtra("target_user_key");
		if (targetUserKey == null) targetUserKey = "";
		targetUserKey = targetUserKey.trim();
		if (targetUserKey.isEmpty()) targetUserKey = myUserKey;

		String fallbackName = getIntent().getStringExtra("fallback_name");
		String fallbackPhoto = getIntent().getStringExtra("fallback_photo");
		String fallbackTag = getIntent().getStringExtra("fallback_tag");

		buildUi(fallbackName, fallbackPhoto, fallbackTag);
		attachUserListener();
	}

	private Typeface outfitFont;

	private Typeface getOutfitTypeface() {
		if (outfitFont != null) return outfitFont;
		String[] candidates = {
			"fonts/outfit_regular.ttf",
			"fonts/outfit_medium.ttf",
			"fonts/outfit.ttf",
			"fonts/Outfit-Regular.ttf",
			"fonts/productsans_reg.ttf"
		};
		for (String path : candidates) {
			try {
				outfitFont = Typeface.createFromAsset(getAssets(), path);
				if (outfitFont != null) return outfitFont;
			} catch (Exception ignored) {}
		}
		outfitFont = Typeface.DEFAULT;
		return outfitFont;
	}

	private void buildUi(String fallbackName, String fallbackPhoto, String fallbackTag) {
		float d = getResources().getDisplayMetrics().density;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#0B0C10"));
		root.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		// Header matching LeaderboardActivity
		LinearLayout header = new LinearLayout(this);
		header.setOrientation(LinearLayout.HORIZONTAL);
		header.setGravity(Gravity.CENTER_VERTICAL);
		header.setPadding((int) (16 * d), statusH + (int) (12 * d), (int) (16 * d), (int) (12 * d));
		header.setBackgroundColor(Color.parseColor("#0B0C10"));

		FrameLayout btnBack = new FrameLayout(this);
		LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams((int) (38 * d), (int) (38 * d));
		backLp.rightMargin = (int) (12 * d);
		btnBack.setLayoutParams(backLp);
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#12141A"));
		backBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1E2433"));
		btnBack.setBackground(backBg);
		ImageView ivBack = new ImageView(this);
		FrameLayout.LayoutParams ibLp = new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.CENTER);
		ivBack.setLayoutParams(ibLp);
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE);
		btnBack.addView(ivBack);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				finish();
			}
		});
		header.addView(btnBack);

		TextView tvHeaderTitle = new TextView(this);
		tvHeaderTitle.setText("Profil Pengguna");
		tvHeaderTitle.setTextColor(Color.WHITE);
		tvHeaderTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
		tvHeaderTitle.setTypeface(getOutfitTypeface(), Typeface.BOLD);
		header.addView(tvHeaderTitle);
		root.addView(header);

		ScrollView scroll = new ScrollView(this);
		scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
		scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);

		LinearLayout content = new LinearLayout(this);
		content.setOrientation(LinearLayout.VERTICAL);
		content.setPadding((int) (16 * d), (int) (8 * d), (int) (16 * d), (int) (28 * d));

		// Hero Profile Card
		FrameLayout heroCard = new FrameLayout(this);
		LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		heroLp.bottomMargin = (int) (14 * d);
		heroCard.setLayoutParams(heroLp);
		GradientDrawable heroBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{Color.parseColor("#141926"), Color.parseColor("#111318")});
		heroBg.setCornerRadius(20 * d);
		heroBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1EFFFFFF"));
		heroCard.setBackground(heroBg);
		heroCard.setClipToOutline(true);

		ivBanner = new ImageView(this);
		ivBanner.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (110 * d)));
		ivBanner.setScaleType(ImageView.ScaleType.CENTER_CROP);
		ivBanner.setAlpha(0.32f);
		ivBanner.setVisibility(View.GONE);
		heroCard.addView(ivBanner);

		LinearLayout heroInner = new LinearLayout(this);
		heroInner.setOrientation(LinearLayout.VERTICAL);
		heroInner.setGravity(Gravity.CENTER_HORIZONTAL);
		heroInner.setPadding((int) (18 * d), (int) (22 * d), (int) (18 * d), (int) (20 * d));

		ivAvatar = new ImageView(this);
		LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams((int) (78 * d), (int) (78 * d));
		avLp.bottomMargin = (int) (12 * d);
		ivAvatar.setLayoutParams(avLp);
		ivAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
		ivAvatar.setOutlineProvider(new ViewOutlineProvider() {
			@Override
			public void getOutline(View view, Outline outline) {
				outline.setOval(0, 0, view.getWidth(), view.getHeight());
			}
		});
		ivAvatar.setClipToOutline(true);
		String initName = (fallbackName != null && !fallbackName.trim().isEmpty()) ? fallbackName.trim() : "User";
		bindAvatar(fallbackPhoto, initName);
		heroInner.addView(ivAvatar);

		tvName = new TextView(this);
		tvName.setText(initName);
		tvName.setTextColor(Color.WHITE);
		tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
		tvName.setTypeface(getOutfitTypeface(), Typeface.BOLD);
		tvName.setGravity(Gravity.CENTER);
		tvName.setMaxLines(1);
		tvName.setEllipsize(TextUtils.TruncateAt.END);
		heroInner.addView(tvName);

		LinearLayout badgeRow = new LinearLayout(this);
		badgeRow.setOrientation(LinearLayout.HORIZONTAL);
		badgeRow.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		brLp.topMargin = (int) (8 * d);
		brLp.bottomMargin = (int) (14 * d);
		badgeRow.setLayoutParams(brLp);

		tvTag = new TextView(this);
		tvTag.setText((fallbackTag != null && !fallbackTag.trim().isEmpty()) ? fallbackTag.trim() : "Member");
		tvTag.setTextColor(Color.parseColor("#38BDF8"));
		tvTag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvTag.setTypeface(getOutfitTypeface(), Typeface.BOLD);
		tvTag.setPadding((int) (10 * d), (int) (4 * d), (int) (10 * d), (int) (4 * d));
		GradientDrawable tagBg = new GradientDrawable();
		tagBg.setColor(Color.parseColor("#162338"));
		tagBg.setCornerRadius(999f);
		tagBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#2563EB"));
		tvTag.setBackground(tagBg);
		badgeRow.addView(tvTag);

		tvLevel = new TextView(this);
		tvLevel.setText("Lv. 1");
		tvLevel.setTextColor(Color.parseColor("#CBD5E1"));
		tvLevel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvLevel.setTypeface(getOutfitTypeface(), Typeface.BOLD);
		tvLevel.setPadding((int) (10 * d), (int) (4 * d), (int) (10 * d), (int) (4 * d));
		LinearLayout.LayoutParams lvLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lvLp.leftMargin = (int) (8 * d);
		tvLevel.setLayoutParams(lvLp);
		GradientDrawable lvBg = new GradientDrawable();
		lvBg.setColor(Color.parseColor("#181B22"));
		lvBg.setCornerRadius(999f);
		lvBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1EFFFFFF"));
		tvLevel.setBackground(lvBg);
		badgeRow.addView(tvLevel);

		heroInner.addView(badgeRow);

		btnFollow = new TextView(this);
		btnFollow.setGravity(Gravity.CENTER);
		btnFollow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnFollow.setTypeface(getOutfitTypeface(), Typeface.BOLD);
		btnFollow.setPadding((int) (26 * d), (int) (10 * d), (int) (26 * d), (int) (10 * d));
		LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		btnFollow.setLayoutParams(fLp);
		updateFollowButtonStyle();
		btnFollow.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				toggleFollowUser();
			}
		});
		heroInner.addView(btnFollow);
		heroCard.addView(heroInner);
		content.addView(heroCard);

		// Stats Row
		LinearLayout statsRow = new LinearLayout(this);
		statsRow.setOrientation(LinearLayout.HORIZONTAL);
		LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		srLp.bottomMargin = (int) (14 * d);
		statsRow.setLayoutParams(srLp);

		tvFollowersCount = addStatCard(statsRow, "Pengikut", "0", d, true);
		tvFollowingCount = addStatCard(statsRow, "Mengikuti", "0", d, true);
		tvWatchCount = addStatCard(statsRow, "Menit Nonton", "0", d, false);
		content.addView(statsRow);

		// Info & Bio Card
		LinearLayout infoCard = new LinearLayout(this);
		infoCard.setOrientation(LinearLayout.VERTICAL);
		infoCard.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (16 * d));
		GradientDrawable infoBg = new GradientDrawable();
		infoBg.setColor(Color.parseColor("#111318"));
		infoBg.setCornerRadius(16 * d);
		infoBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1EFFFFFF"));
		infoCard.setBackground(infoBg);

		TextView tvBioLabel = new TextView(this);
		tvBioLabel.setText("Tentang Pengguna");
		tvBioLabel.setTextColor(Color.WHITE);
		tvBioLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
		tvBioLabel.setTypeface(getOutfitTypeface(), Typeface.BOLD);
		infoCard.addView(tvBioLabel);

		tvBio = new TextView(this);
		tvBio.setText("Penggemar Donghua di Dongflix");
		tvBio.setTextColor(Color.parseColor("#94A3B8"));
		tvBio.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
		tvBio.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams bioLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		bioLp.topMargin = (int) (6 * d);
		tvBio.setLayoutParams(bioLp);
		infoCard.addView(tvBio);

		tvExpInfo = new TextView(this);
		tvExpInfo.setText("Total EXP: 0");
		tvExpInfo.setTextColor(Color.parseColor("#38BDF8"));
		tvExpInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvExpInfo.setTypeface(getOutfitTypeface(), Typeface.BOLD);
		LinearLayout.LayoutParams expLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		expLp.topMargin = (int) (10 * d);
		tvExpInfo.setLayoutParams(expLp);
		infoCard.addView(tvExpInfo);

		content.addView(infoCard);
		scroll.addView(content);
		root.addView(scroll);
		setContentView(root);
	}

	private TextView addStatCard(LinearLayout parent, String label, String initialVal, float d, boolean addRightMargin) {
		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setGravity(Gravity.CENTER);
		card.setPadding((int) (10 * d), (int) (14 * d), (int) (10 * d), (int) (14 * d));
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		if (addRightMargin) lp.rightMargin = (int) (8 * d);
		card.setLayoutParams(lp);
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111318"));
		bg.setCornerRadius(14 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1EFFFFFF"));
		card.setBackground(bg);

		TextView tvVal = new TextView(this);
		tvVal.setText(initialVal);
		tvVal.setTextColor(Color.WHITE);
		tvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
		tvVal.setTypeface(getOutfitTypeface(), Typeface.BOLD);
		card.addView(tvVal);

		TextView tvLbl = new TextView(this);
		tvLbl.setText(label);
		tvLbl.setTextColor(Color.parseColor("#94A3B8"));
		tvLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvLbl.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lLp.topMargin = (int) (3 * d);
		tvLbl.setLayoutParams(lLp);
		card.addView(tvLbl);

		parent.addView(card);
		return tvVal;
	}

	private void updateFollowButtonStyle() {
		if (btnFollow == null) return;
		float d = getResources().getDisplayMetrics().density;
		GradientDrawable bg = new GradientDrawable();
		bg.setCornerRadius(999f);
		if (targetUserKey.isEmpty() || targetUserKey.equals(myUserKey)) {
			btnFollow.setText("Profil Saya");
			btnFollow.setTextColor(Color.parseColor("#94A3B8"));
			bg.setColor(Color.parseColor("#181B22"));
			bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1EFFFFFF"));
			btnFollow.setEnabled(false);
		} else if (isFollowing) {
			btnFollow.setText("Mengikuti");
			btnFollow.setTextColor(Color.WHITE);
			bg.setColor(Color.parseColor("#181B22"));
			bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#3B82F6"));
			btnFollow.setEnabled(true);
		} else {
			btnFollow.setText("Ikuti");
			btnFollow.setTextColor(Color.WHITE);
			bg.setColor(Color.parseColor("#2563EB"));
			btnFollow.setEnabled(true);
		}
		btnFollow.setBackground(bg);
	}

	private void toggleFollowUser() {
		if (myUserKey.isEmpty() || targetUserKey.isEmpty() || targetUserKey.equals(myUserKey)) {
			DongflixToast.show(this, "Silakan login terlebih dahulu");
			return;
		}
		DatabaseReference db = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users");
		if (isFollowing) {
			db.child(targetUserKey).child("followers").child(myUserKey).removeValue();
			db.child(myUserKey).child("following").child(targetUserKey).removeValue();
			isFollowing = false;
			DongflixToast.show(this, "Berhenti mengikuti");
		} else {
			db.child(targetUserKey).child("followers").child(myUserKey).setValue(true);
			db.child(myUserKey).child("following").child(targetUserKey).setValue(true);
			isFollowing = true;
			DongflixToast.show(this, "Mulai mengikuti");
		}
		updateFollowButtonStyle();
	}

	private void attachUserListener() {
		if (targetUserKey.isEmpty()) return;
		targetUserRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users").child(targetUserKey);
		targetUserListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snapshot) {
				if (isFinishing() || isDestroyed() || !snapshot.exists()) return;
				String name = strVal(snapshot, "name");
				if (name.isEmpty()) name = strVal(snapshot, "username");
				if (!name.isEmpty() && tvName != null) tvName.setText(name);

				String tag = strVal(snapshot, "tag");
				if (tag.isEmpty()) tag = strVal(snapshot, "role");
				if (tag.isEmpty()) tag = "Member";
				if (tvTag != null) tvTag.setText(tag);

				String photo = strVal(snapshot, "photoURL");
				bindAvatar(photo, name.isEmpty() ? "User" : name);

				String banner = strVal(snapshot, "bannerURL");
				if (ivBanner != null && !banner.isEmpty() && !isFinishing() && !isDestroyed()) {
					ivBanner.setVisibility(View.VISIBLE);
					Glide.with(ProfileActivity.this).load(Uri.parse(banner)).into(ivBanner);
				}

				long exp = longVal(snapshot, "exp");
				long lv = longVal(snapshot, "level");
				if (lv <= 0) lv = Math.max(1L, (exp / 100L) + 1L);
				if (tvLevel != null) tvLevel.setText("Lv. " + lv);
				if (tvExpInfo != null) tvExpInfo.setText("Total EXP: " + exp);

				long watchMs = longVal(snapshot, "watchTotalMs");
				if (tvWatchCount != null) tvWatchCount.setText(String.valueOf(Math.max(0L, watchMs / 60000L)));

				String bio = strVal(snapshot, "bio");
				if (tvBio != null) {
					tvBio.setText(bio.isEmpty() ? "Penggemar Donghua di Dongflix" : bio);
				}

				long followersCnt = snapshot.child("followers").getChildrenCount();
				long followingCnt = snapshot.child("following").getChildrenCount();
				if (tvFollowersCount != null) tvFollowersCount.setText(String.valueOf(followersCnt));
				if (tvFollowingCount != null) tvFollowingCount.setText(String.valueOf(followingCnt));

				isFollowing = !myUserKey.isEmpty() && snapshot.child("followers").hasChild(myUserKey);
				updateFollowButtonStyle();
			}

			@Override
			public void onCancelled(@NonNull DatabaseError error) {}
		};
		targetUserRef.addValueEventListener(targetUserListener);
	}

	private void bindAvatar(String photoUrl, String name) {
		if (ivAvatar == null || isFinishing() || isDestroyed()) return;
		Drawable fallback = createInitialAvatarDrawable(name);
		if (photoUrl != null && !photoUrl.trim().isEmpty()) {
			Glide.with(this).load(Uri.parse(photoUrl.trim())).circleCrop().placeholder(fallback).error(fallback).into(ivAvatar);
		} else {
			ivAvatar.setImageDrawable(fallback);
		}
	}

	private Drawable createInitialAvatarDrawable(String name) {
		float d = getResources().getDisplayMetrics().density;
		int size = Math.max(96, (int) (78 * d));
		Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
		Canvas canvas = new Canvas(bmp);
		int[] palette = new int[]{
			Color.parseColor("#2563EB"),
			Color.parseColor("#0284C7"),
			Color.parseColor("#7C3AED"),
			Color.parseColor("#059669"),
			Color.parseColor("#D97706")
		};
		String clean = name != null ? name.trim() : "";
		int idx = clean.isEmpty() ? 0 : Math.abs(clean.hashCode()) % palette.length;
		Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		bgPaint.setColor(palette[idx]);
		float r = size / 2f;
		canvas.drawCircle(r, r, r, bgPaint);
		String initial = clean.isEmpty() ? "?" : clean.substring(0, 1).toUpperCase(Locale.US);
		Paint txtPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		txtPaint.setColor(Color.WHITE);
		txtPaint.setTextSize(size * 0.44f);
		txtPaint.setTypeface(Typeface.create(getOutfitTypeface(), Typeface.BOLD));
		txtPaint.setTextAlign(Paint.Align.CENTER);
		Paint.FontMetrics fm = txtPaint.getFontMetrics();
		canvas.drawText(initial, r, r - (fm.ascent + fm.descent) / 2f, txtPaint);
		return new BitmapDrawable(getResources(), bmp);
	}

	private String strVal(DataSnapshot s, String key) {
		Object o = s.child(key).getValue();
		return o != null ? String.valueOf(o).trim() : "";
	}

	private long longVal(DataSnapshot s, String key) {
		Object o = s.child(key).getValue();
		if (o instanceof Number) return ((Number) o).longValue();
		try {
			return o != null ? Long.parseLong(String.valueOf(o).trim()) : 0L;
		} catch (Exception ignored) {
			return 0L;
		}
	}

	public static void open(android.content.Context ctx, String targetUserKey, String fallbackName, String fallbackPhoto, String fallbackTag) {
		if (ctx == null || targetUserKey == null || targetUserKey.trim().isEmpty()) return;
		Intent i = new Intent(ctx, ProfileActivity.class);
		i.putExtra("target_user_key", targetUserKey.trim());
		if (fallbackName != null) i.putExtra("fallback_name", fallbackName);
		if (fallbackPhoto != null) i.putExtra("fallback_photo", fallbackPhoto);
		if (fallbackTag != null) i.putExtra("fallback_tag", fallbackTag);
		ctx.startActivity(i);
	}

	@Override
	protected void onDestroy() {
		if (targetUserRef != null && targetUserListener != null) {
			targetUserRef.removeEventListener(targetUserListener);
		}
		super.onDestroy();
	}
}
