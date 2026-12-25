package com.dongflix;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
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
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;

public class LeaderboardActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";

	private static class LeaderboardEntry {
		String key;
		String name;
		String photoUrl;
		String bannerUrl;
		String frameUrl;
		String role;
		long exp;
		long todayExp;
		long watchTodayMs;
		long watchTotalMs;
		int level;
		boolean isDonatur;
		long donaturNominal;
		long donaturTodayNominal;
		String nameColor;
		String nameFont;
		boolean isModerator;
	}

	private final ArrayList<LeaderboardEntry> allEntries = new ArrayList<>();
	private static final ArrayList<LeaderboardEntry> sCachedLeaderboard = new ArrayList<>();
	private static long sCachedLeaderboardAtMs = 0L;
	private static final long LEADERBOARD_CACHE_TTL_MS = 5L * 60L * 1000L;
	private String activeMetric = "EXP";
	private int activePeriod = 0; // 0 = Today, 1 = All Time
	private String currentUserKey = "";

	private Typeface outfitFont;
	private TextView tvMetricLabel;
	private TextView tabToday, tabAllTime;
	private LinearLayout top3Container, rankingListContainer, listContentLayout;
	private FrameLayout selfRankFloatingBar;
	private ProgressBar loadingBar;
	private LinearLayout skeletonView;
	private SkeletonPlaceholderHelper skeletonHelper;
	private TextView tvEmptyState;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			Window w = getWindow();
			w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
			w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			w.getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
			);
			w.setStatusBarColor(Color.TRANSPARENT);
			w.setNavigationBarColor(Color.parseColor("#0B0C10"));
		}

		FirebaseUser curUser = FirebaseAuth.getInstance().getCurrentUser();
		if (curUser != null && curUser.getEmail() != null) {
			currentUserKey = curUser.getEmail().trim().toLowerCase(Locale.US).replace(".", ",");
		}

		Intent in = getIntent();
		if (in != null) {
			String m = in.getStringExtra("metric");
			if ("EXP".equals(m) || "Watch".equals(m) || "Donasi".equals(m)) {
				activeMetric = m;
			}
			int p = in.getIntExtra("period", -1);
			if (p == 0 || p == 1) {
				activePeriod = p;
			}
		}

		float d = getResources().getDisplayMetrics().density;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);

		FrameLayout rootFrame = new FrameLayout(this);
		rootFrame.setBackgroundColor(Color.parseColor("#0B0C10"));
		rootFrame.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT,
			ViewGroup.LayoutParams.MATCH_PARENT
		));

		LinearLayout mainCol = new LinearLayout(this);
		mainCol.setOrientation(LinearLayout.VERTICAL);
		mainCol.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT,
			ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Top Bar selaras SettingsActivity
		FrameLayout topBar = new FrameLayout(this);
		topBar.setPadding((int) (14 * d), statusH + (int) (10 * d), (int) (14 * d), (int) (10 * d));
		topBar.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		FrameLayout btnBack = new FrameLayout(this);
		int backSize = (int) (38 * d);
		btnBack.setLayoutParams(new FrameLayout.LayoutParams(
			backSize, backSize, Gravity.START | Gravity.CENTER_VERTICAL
		));
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#13161F"));
		btnBack.setBackground(backBg);

		ImageView ivBack = new ImageView(this);
		int arrowSz = (int) (18 * d);
		ivBack.setLayoutParams(new FrameLayout.LayoutParams(arrowSz, arrowSz, Gravity.CENTER));
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnBack.addView(ivBack);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				finish();
			}
		});

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Leaderboard");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvTitle.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
		));

		LinearLayout btnMetricToggle = new LinearLayout(this);
		btnMetricToggle.setOrientation(LinearLayout.HORIZONTAL);
		btnMetricToggle.setGravity(Gravity.CENTER_VERTICAL);
		btnMetricToggle.setPadding((int) (12 * d), (int) (7 * d), (int) (10 * d), (int) (7 * d));
		btnMetricToggle.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END | Gravity.CENTER_VERTICAL
		));
		GradientDrawable metricBg = new GradientDrawable();
		metricBg.setColor(Color.WHITE);
		metricBg.setCornerRadius(1000f);
		btnMetricToggle.setBackground(metricBg);

		tvMetricLabel = new TextView(this);
		tvMetricLabel.setText(activeMetric);
		tvMetricLabel.setTextColor(Color.parseColor("#0B0C10"));
		tvMetricLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvMetricLabel.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnMetricToggle.addView(tvMetricLabel);

		ImageView ivMetricChevron = new ImageView(this);
		LinearLayout.LayoutParams chevLp = new LinearLayout.LayoutParams((int) (14 * d), (int) (14 * d));
		chevLp.leftMargin = (int) (4 * d);
		ivMetricChevron.setLayoutParams(chevLp);
		ivMetricChevron.setImageResource(R.drawable.ic_chevron_down);
		ivMetricChevron.setColorFilter(Color.parseColor("#0B0C10"), PorterDuff.Mode.SRC_IN);
		btnMetricToggle.addView(ivMetricChevron);

		btnMetricToggle.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				showMetricDropdownMenu(v);
			}
		});

		topBar.addView(btnBack);
		topBar.addView(tvTitle);
		topBar.addView(btnMetricToggle);
		mainCol.addView(topBar);

		// Period Tabs (Today / All Time)
		LinearLayout tabsBar = new LinearLayout(this);
		tabsBar.setOrientation(LinearLayout.HORIZONTAL);
		tabsBar.setPadding((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
		LinearLayout.LayoutParams tabsBarLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (42 * d)
		);
		tabsBarLp.setMargins((int) (16 * d), (int) (4 * d), (int) (16 * d), (int) (14 * d));
		tabsBar.setLayoutParams(tabsBarLp);
		GradientDrawable tabsBarBg = new GradientDrawable();
		tabsBarBg.setColor(Color.parseColor("#111318"));
		tabsBarBg.setCornerRadius(1000f);
		tabsBar.setBackground(tabsBarBg);

		tabToday = buildPeriodTab("Today", 0);
		tabAllTime = buildPeriodTab("All Time", 1);
		tabsBar.addView(tabToday);
		tabsBar.addView(tabAllTime);
		mainCol.addView(tabsBar);

		ScrollView scroll = new ScrollView(this);
		scroll.setFillViewport(true);
		scroll.setVerticalScrollBarEnabled(false);
		scroll.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
		));

		listContentLayout = new LinearLayout(this);
		listContentLayout.setOrientation(LinearLayout.VERTICAL);
		listContentLayout.setPadding((int) (16 * d), 0, (int) (16 * d), (int) (110 * d));

		// Top 3 Card
		LinearLayout top3Card = new LinearLayout(this);
		top3Card.setOrientation(LinearLayout.VERTICAL);
		top3Card.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (16 * d));
		top3Card.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		GradientDrawable top3Bg = new GradientDrawable(
			GradientDrawable.Orientation.TR_BL,
			new int[]{Color.parseColor("#1E1813"), Color.parseColor("#111318")}
		);
		top3Bg.setCornerRadius(20 * d);
		top3Card.setBackground(top3Bg);

		TextView tvTop3Label = new TextView(this);
		tvTop3Label.setText("Top 3");
		tvTop3Label.setTextColor(Color.WHITE);
		tvTop3Label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvTop3Label.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		top3Card.addView(tvTop3Label);

		top3Container = new LinearLayout(this);
		top3Container.setOrientation(LinearLayout.VERTICAL);
		top3Container.setGravity(Gravity.CENTER_HORIZONTAL);
		LinearLayout.LayoutParams t3Lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		t3Lp.topMargin = (int) (10 * d);
		top3Container.setLayoutParams(t3Lp);
		top3Card.addView(top3Container);
		listContentLayout.addView(top3Card);

		// Ranking Header
		LinearLayout rankHeader = new LinearLayout(this);
		rankHeader.setOrientation(LinearLayout.HORIZONTAL);
		rankHeader.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams rhLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		rhLp.topMargin = (int) (18 * d);
		rhLp.bottomMargin = (int) (10 * d);
		rankHeader.setLayoutParams(rhLp);

		TextView tvRankHeading = new TextView(this);
		tvRankHeading.setText("Ranking");
		tvRankHeading.setTextColor(Color.WHITE);
		tvRankHeading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvRankHeading.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		rankHeader.addView(tvRankHeading);

		ImageView btnRankHelp = new ImageView(this);
		LinearLayout.LayoutParams helpLp = new LinearLayout.LayoutParams((int) (17 * d), (int) (17 * d));
		helpLp.leftMargin = (int) (8 * d);
		btnRankHelp.setLayoutParams(helpLp);
		btnRankHelp.setImageResource(android.R.drawable.ic_menu_help);
		btnRankHelp.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);
		btnRankHelp.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				DongflixToast.show(LeaderboardActivity.this, "Peringkat dihitung dari EXP dan waktu menonton donghua.");
			}
		});
		rankHeader.addView(btnRankHelp);
		listContentLayout.addView(rankHeader);

		loadingBar = new ProgressBar(this);
		loadingBar.setVisibility(View.GONE);
		listContentLayout.addView(loadingBar);

		skeletonHelper = new SkeletonPlaceholderHelper();
		skeletonView = skeletonHelper.createListSkeleton(this, 6, true);
		skeletonView.setPadding(0, (int) (10 * d), 0, (int) (16 * d));
		listContentLayout.addView(skeletonView);
		skeletonHelper.start();

		tvEmptyState = new TextView(this);
		tvEmptyState.setText("Belum ada data peringkat.");
		tvEmptyState.setTextColor(Color.parseColor("#94A3B8"));
		tvEmptyState.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvEmptyState.setGravity(Gravity.CENTER);
		tvEmptyState.setPadding(0, (int) (24 * d), 0, (int) (24 * d));
		tvEmptyState.setVisibility(View.GONE);
		listContentLayout.addView(tvEmptyState);

		rankingListContainer = new LinearLayout(this);
		rankingListContainer.setOrientation(LinearLayout.VERTICAL);
		listContentLayout.addView(rankingListContainer);

		scroll.addView(listContentLayout);
		mainCol.addView(scroll);
		rootFrame.addView(mainCol);

		// Floating self-rank bar at bottom
		selfRankFloatingBar = new FrameLayout(this);
		FrameLayout.LayoutParams selfLp = new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
		);
		selfLp.setMargins((int) (16 * d), 0, (int) (16 * d), (int) (14 * d));
		selfRankFloatingBar.setLayoutParams(selfLp);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			selfRankFloatingBar.setElevation(16f);
		}
		selfRankFloatingBar.setVisibility(View.GONE);
		rootFrame.addView(selfRankFloatingBar);

		setContentView(rootFrame);

		updatePeriodTabVisuals();
		updateScrollPaddingForMiniPlayer();
		fetchLeaderboardFromFirebase();
	}

	@Override
	protected void onResume() {
		super.onResume();
		updateScrollPaddingForMiniPlayer();
	}

	private void updateScrollPaddingForMiniPlayer() {
		if (listContentLayout == null) return;
		float d = getResources().getDisplayMetrics().density;
		boolean miniActive = DongflixPlayerManager.getInstance().isMiniPlayerActive
			&& DongflixPlayerManager.getInstance().sharedMediaPlayer != null;
		int bottomPad = miniActive ? (int) (185 * d) : (int) (110 * d);
		listContentLayout.setPadding((int) (16 * d), 0, (int) (16 * d), bottomPad);
	}

	private TextView buildPeriodTab(String label, final int periodIndex) {
		TextView tv = new TextView(this);
		tv.setText(label);
		tv.setGravity(Gravity.CENTER);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tv.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
		tv.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				activePeriod = periodIndex;
				updatePeriodTabVisuals();
				renderLeaderboard();
			}
		});
		return tv;
	}

	private void updatePeriodTabVisuals() {
		TextView[] tabs = {tabToday, tabAllTime};
		for (int i = 0; i < tabs.length; i++) {
			if (tabs[i] == null) continue;
			boolean active = (i == activePeriod);
			GradientDrawable bg = new GradientDrawable();
			bg.setCornerRadius(1000f);
			if (active) {
				bg.setColor(Color.WHITE);
				tabs[i].setTextColor(Color.parseColor("#0B0C10"));
			} else {
				bg.setColor(Color.TRANSPARENT);
				tabs[i].setTextColor(Color.parseColor("#94A3B8"));
			}
			tabs[i].setBackground(bg);
		}
	}

	private static String sCachedLeaderboardDate = "";

	private void fetchLeaderboardFromFirebase() {
		final String todayDateCheck = DailyEventHelper.getTodayDate();
		if (!sCachedLeaderboard.isEmpty()
			&& todayDateCheck.equals(sCachedLeaderboardDate)
			&& (System.currentTimeMillis() - sCachedLeaderboardAtMs) < LEADERBOARD_CACHE_TTL_MS) {
			if (loadingBar != null) loadingBar.setVisibility(View.GONE);
			allEntries.clear();
			allEntries.addAll(sCachedLeaderboard);
			renderLeaderboard();
			return;
		}
		DatabaseReference usersRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users");
		usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snapshot) {
				if (isFinishing() || isDestroyed()) return;
				if (loadingBar != null) loadingBar.setVisibility(View.GONE);
				if (skeletonView != null) skeletonView.setVisibility(View.GONE);
				if (skeletonHelper != null) skeletonHelper.stop();
				allEntries.clear();

				long now = System.currentTimeMillis();
				long dayMs = 24L * 60L * 60L * 1000L;
				java.text.SimpleDateFormat sdfDay = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US);
				sdfDay.setTimeZone(java.util.TimeZone.getTimeZone("Asia/Jakarta"));
				String todayDate = DailyEventHelper.getTodayDate();

				for (DataSnapshot userSnap : snapshot.getChildren()) {
					String name = safeSnapStr(userSnap.child("name").getValue());
					String username = safeSnapStr(userSnap.child("username").getValue());
					if (name.isEmpty()) name = !username.isEmpty() ? username : "Pengguna";
					String photo = safeSnapStr(userSnap.child("photoURL").getValue());
					String banner = safeSnapStr(userSnap.child("bannerUrl").getValue());
					if (banner.isEmpty()) {
						banner = safeSnapStr(userSnap.child("bannerURL").getValue());
					}
					String frame = safeSnapStr(userSnap.child("avatarFrame").getValue());
					String status = safeSnapStr(userSnap.child("status").getValue());
					String role = safeSnapStr(userSnap.child("role").getValue());
					if ("admin".equalsIgnoreCase(status)) role = "Admin";
					else if (role.isEmpty()) role = "Member";

					long exp = parseLongSafe(userSnap.child("exp").getValue());
					long todayExp = 0L;
					String expDate = safeSnapStr(userSnap.child("expTodayDate").getValue());
					if (todayDate.equals(expDate)) {
						todayExp = parseLongSafe(userSnap.child("expToday").getValue());
					}

					long totalWatch = 0L;
					long todayWatch = 0L;
					DataSnapshot historySnap = userSnap.child("history");
					if (historySnap.exists()) {
						for (DataSnapshot h : historySnap.getChildren()) {
							long posMs = 0L;
							long updatedAt = 0L;
							Object val = h.getValue();
							if (val instanceof Map) {
								Map<?, ?> m = (Map<?, ?>) val;
								posMs = parseLongSafe(m.get("positionMs"));
								updatedAt = parseLongSafe(m.get("updatedAt") != null ? m.get("updatedAt") : m.get("timestamp"));
							}
							totalWatch += posMs;
							if (updatedAt > 0L && (now - updatedAt) <= dayMs) {
								todayWatch += posMs;
							}
						}
					}

					LeaderboardEntry entry = new LeaderboardEntry();
					entry.key = userSnap.getKey() != null ? userSnap.getKey() : name;
					entry.name = name;
					entry.photoUrl = photo;
					entry.bannerUrl = banner;
					entry.frameUrl = frame;
					entry.role = role;
					entry.isDonatur = Boolean.TRUE.equals(userSnap.child("isDonatur").getValue(Boolean.class));
					entry.nameColor = safeSnapStr(userSnap.child("nameColor").getValue());
					entry.nameFont = safeSnapStr(userSnap.child("nameFont").getValue());
					entry.isModerator = "moderator".equalsIgnoreCase(safeSnapStr(userSnap.child("status").getValue()));
					long donTotal = 0L;
					long donToday = 0L;
					for (DataSnapshot dSnap : userSnap.child("donations").getChildren()) {
						String st = safeSnapStr(dSnap.child("status").getValue());
						if ("verified".equalsIgnoreCase(st)) {
							long nom = parseLongSafe(dSnap.child("nominal").getValue());
							donTotal += nom;
							long dTs = parseLongSafe(dSnap.child("timestamp").getValue());
							if (dTs > 0L && todayDate.equals(sdfDay.format(new java.util.Date(dTs)))) {
								donToday += nom;
							}
						}
					}
					long fallbackDon = parseLongSafe(userSnap.child("donaturNominal").getValue());
					entry.donaturNominal = Math.max(donTotal, fallbackDon);
					entry.donaturTodayNominal = donToday;
					long accTotalWatch = parseLongSafe(userSnap.child("watchTotalMs").getValue());
					long accTodayWatch = 0L;
					String wDate = safeSnapStr(userSnap.child("watchTodayDate").getValue());
					if (todayDate.equals(wDate)) {
						accTodayWatch = parseLongSafe(userSnap.child("watchTodayMs").getValue());
					}
					totalWatch = Math.max(totalWatch, accTotalWatch);
					todayWatch = Math.max(todayWatch, accTodayWatch);
					entry.exp = exp;
					entry.todayExp = todayExp;
					entry.watchTotalMs = totalWatch;
					entry.watchTodayMs = todayWatch;
					entry.level = exp <= 0L ? 1 : (int) ((exp - 1L) / 1000L) + 1;
					allEntries.add(entry);
				}

				sCachedLeaderboard.clear();
				sCachedLeaderboard.addAll(allEntries);
				sCachedLeaderboardDate = todayDate;
				sCachedLeaderboardAtMs = System.currentTimeMillis();
				renderLeaderboard();
			}

			@Override
			public void onCancelled(@NonNull DatabaseError error) {
				if (isFinishing() || isDestroyed()) return;
				if (loadingBar != null) loadingBar.setVisibility(View.GONE);
				if (skeletonView != null) skeletonView.setVisibility(View.GONE);
				if (skeletonHelper != null) skeletonHelper.stop();
				if (tvEmptyState != null) {
					tvEmptyState.setText("Gagal memuat leaderboard: " + error.getMessage());
					tvEmptyState.setVisibility(View.VISIBLE);
				}
			}
		});
	}

	private void showMetricDropdownMenu(View anchor) {
		float d = getResources().getDisplayMetrics().density;
		LinearLayout menuLayout = new LinearLayout(this);
		menuLayout.setOrientation(LinearLayout.VERTICAL);
		menuLayout.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#141821"));
		bg.setCornerRadius(14 * d);
		menuLayout.setBackground(bg);

		final android.widget.PopupWindow popup = new android.widget.PopupWindow(
			menuLayout,
			(int) (140 * d),
			ViewGroup.LayoutParams.WRAP_CONTENT,
			true
		);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			popup.setElevation(18f);
		}
		popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));

		final String[] options = new String[]{"EXP", "Watch", "Donasi"};
		for (final String opt : options) {
			boolean selected = opt.equals(activeMetric);
			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			row.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
			if (selected) {
				GradientDrawable selBg = new GradientDrawable();
				selBg.setColor(Color.parseColor("#1A38BDF8"));
				selBg.setCornerRadius(10 * d);
				row.setBackground(selBg);
			}

			TextView tvOpt = new TextView(this);
			tvOpt.setText(opt);
			tvOpt.setTextColor(selected ? Color.parseColor("#38BDF8") : Color.WHITE);
			tvOpt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			tvOpt.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvOpt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			row.addView(tvOpt);

			if (selected) {
				ImageView ivCheck = new ImageView(this);
				ivCheck.setLayoutParams(new LinearLayout.LayoutParams((int) (16 * d), (int) (16 * d)));
				ivCheck.setImageResource(R.drawable.ic_check);
				ivCheck.setColorFilter(Color.parseColor("#38BDF8"), PorterDuff.Mode.SRC_IN);
				row.addView(ivCheck);
			}

			row.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					activeMetric = opt;
					if (tvMetricLabel != null) tvMetricLabel.setText(activeMetric);
					renderLeaderboard();
					popup.dismiss();
				}
			});
			menuLayout.addView(row);
		}
		popup.showAsDropDown(anchor, 0, (int) (6 * d));
	}

	private long getEntryScore(LeaderboardEntry e) {
		if ("Watch".equals(activeMetric)) {
			return activePeriod == 0 ? e.watchTodayMs : e.watchTotalMs;
		}
		if ("Donasi".equals(activeMetric)) {
			return activePeriod == 0 ? e.donaturTodayNominal : e.donaturNominal;
		}
		return activePeriod == 0 ? e.todayExp : e.exp;
	}

	private String formatScoreLabel(LeaderboardEntry e) {
		if ("Watch".equals(activeMetric)) {
			long mins = Math.max(0L, getEntryScore(e) / 60000L);
			if (mins >= 60L) return (mins / 60L) + "j " + (mins % 60L) + "m";
			return mins + "m";
		}
		long val = getEntryScore(e);
		String prefix = "Donasi".equals(activeMetric) ? "Rp " : "";
		if (val >= 1000L) {
			double rb = val / 1000.0;
			if (Math.abs(rb - Math.round(rb)) < 0.05) {
				return prefix + Math.round(rb) + "rb";
			}
			return prefix + String.format(new Locale("id", "ID"), "%.1frb", rb);
		}
		return prefix + val;
	}

	private void renderLeaderboard() {
		if (skeletonView != null) skeletonView.setVisibility(View.GONE);
		if (skeletonHelper != null) skeletonHelper.stop();
		if (top3Container == null || rankingListContainer == null) return;
		top3Container.removeAllViews();
		rankingListContainer.removeAllViews();

		if (allEntries.isEmpty()) {
			if (tvEmptyState != null) tvEmptyState.setVisibility(View.VISIBLE);
			if (selfRankFloatingBar != null) selfRankFloatingBar.setVisibility(View.GONE);
			return;
		}
		if (tvEmptyState != null) tvEmptyState.setVisibility(View.GONE);

		ArrayList<LeaderboardEntry> sorted = new ArrayList<>();
		for (LeaderboardEntry e : allEntries) {
			if ((activePeriod == 0 || "Donasi".equals(activeMetric)) && getEntryScore(e) <= 0L) continue;
			sorted.add(e);
		}
		if (sorted.isEmpty()) {
			if (tvEmptyState != null) {
				tvEmptyState.setText(activePeriod == 0 ? "Belum ada aktivitas hari ini." : "Belum ada data peringkat.");
				tvEmptyState.setVisibility(View.VISIBLE);
			}
			if (selfRankFloatingBar != null) selfRankFloatingBar.setVisibility(View.GONE);
			return;
		}
		Collections.sort(sorted, new Comparator<LeaderboardEntry>() {
			@Override
			public int compare(LeaderboardEntry a, LeaderboardEntry b) {
				int cmp = Long.compare(getEntryScore(b), getEntryScore(a));
				if (cmp != 0) return cmp;
				return Long.compare(b.exp, a.exp);
			}
		});

		float d = getResources().getDisplayMetrics().density;

		// Build Top 3 Podium (#2 left, #1 center, #3 right)
		LinearLayout podiumRow = new LinearLayout(this);
		podiumRow.setOrientation(LinearLayout.HORIZONTAL);
		podiumRow.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
		podiumRow.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		if (sorted.size() >= 2) podiumRow.addView(buildPodiumAvatar(sorted.get(1), 2, 54, d));
		podiumRow.addView(buildPodiumAvatar(sorted.get(0), 1, 72, d));
		if (sorted.size() >= 3) podiumRow.addView(buildPodiumAvatar(sorted.get(2), 3, 54, d));
		top3Container.addView(podiumRow);

		LeaderboardEntry first = sorted.get(0);
		LinearLayout winnerLine = new LinearLayout(this);
		winnerLine.setOrientation(LinearLayout.HORIZONTAL);
		winnerLine.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams wlLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		wlLp.topMargin = (int) (10 * d);
		winnerLine.setLayoutParams(wlLp);

		ShimmerTextView tvWinnerName = new ShimmerTextView(this);
		tvWinnerName.setText(first.name);
		tvWinnerName.setDefaultTextColor(Color.WHITE);
		boolean winnerCanStyle = "Admin".equalsIgnoreCase(first.role) || first.isDonatur;
		tvWinnerName.applyCustomNameColor(first.nameColor, winnerCanStyle);
		tvWinnerName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvWinnerName.applyCustomNameFont(first.nameFont, winnerCanStyle, getOutfitTypeface());
		tvWinnerName.setMaxLines(1);
		tvWinnerName.setEllipsize(TextUtils.TruncateAt.END);
		winnerLine.addView(tvWinnerName);

		if ("Admin".equalsIgnoreCase(first.role)) {
			ShimmerIconView ivWinnerCrown = new ShimmerIconView(this);
			LinearLayout.LayoutParams wcLp = new LinearLayout.LayoutParams((int) (16 * d), (int) (16 * d));
			wcLp.leftMargin = (int) (5 * d);
			ivWinnerCrown.setLayoutParams(wcLp);
			ivWinnerCrown.setImageResource(R.drawable.ic_crown_admin);
			winnerLine.addView(ivWinnerCrown);
		}
		if (first.isModerator) {
			ShimmerIconView ivWinnerMod = new ShimmerIconView(this);
			LinearLayout.LayoutParams wmLp = new LinearLayout.LayoutParams((int) (15.5f * d), (int) (15.5f * d));
			wmLp.leftMargin = (int) (4 * d);
			ivWinnerMod.setLayoutParams(wmLp);
			ivWinnerMod.setImageResource(R.drawable.ic_moderator_badge);
			winnerLine.addView(ivWinnerMod);
		}
		if (first.isDonatur) {
			ShimmerIconView ivWinnerVer = new ShimmerIconView(this);
			LinearLayout.LayoutParams wvLp = new LinearLayout.LayoutParams((int) (15 * d), (int) (15 * d));
			wvLp.leftMargin = (int) (4 * d);
			ivWinnerVer.setLayoutParams(wvLp);
			ivWinnerVer.setImageResource(R.drawable.ic_verified_blue);
			winnerLine.addView(ivWinnerVer);
		}

		TextView tvWinnerScore = new TextView(this);
		tvWinnerScore.setText(formatScoreLabel(first));
		tvWinnerScore.setTextColor(Color.parseColor("#FBBF24"));
		tvWinnerScore.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvWinnerScore.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvWinnerScore.setPadding((int) (8 * d), (int) (2 * d), (int) (8 * d), (int) (2 * d));
		LinearLayout.LayoutParams wsLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		wsLp.leftMargin = (int) (8 * d);
		tvWinnerScore.setLayoutParams(wsLp);
		GradientDrawable wsBg = new GradientDrawable();
		wsBg.setColor(Color.parseColor("#241E12"));
		wsBg.setCornerRadius(1000f);
		tvWinnerScore.setBackground(wsBg);
		winnerLine.addView(tvWinnerScore);
		top3Container.addView(winnerLine);

		int myRank = -1;
		LeaderboardEntry myEntry = null;
		for (int i = 0; i < sorted.size(); i++) {
			LeaderboardEntry item = sorted.get(i);
			if (!currentUserKey.isEmpty() && currentUserKey.equals(item.key)) {
				myRank = i + 1;
				myEntry = item;
			}
			if (i < 30) {
				rankingListContainer.addView(buildRankRow(item, i + 1, d, false));
			}
		}

		TextView tvTop30Note = new TextView(this);
		tvTop30Note.setText("Hanya menampilkan Top 30 peringkat teratas");
		tvTop30Note.setTextColor(Color.parseColor("#64748B"));
		tvTop30Note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvTop30Note.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvTop30Note.setGravity(Gravity.CENTER);
		tvTop30Note.setPadding(0, (int) (8 * d), 0, (int) (8 * d));
		rankingListContainer.addView(tvTop30Note);

		if (selfRankFloatingBar != null) {
			selfRankFloatingBar.removeAllViews();
			if (myEntry != null && myRank > 0) {
				selfRankFloatingBar.addView(buildRankRow(myEntry, myRank, d, true));
				selfRankFloatingBar.setVisibility(View.VISIBLE);
			} else {
				selfRankFloatingBar.setVisibility(View.GONE);
			}
		}
	}

	private FrameLayout buildPodiumAvatar(final LeaderboardEntry entry, int rank, int avatarDp, float d) {
		FrameLayout box = new FrameLayout(this);
		int colW = (int) ((rank == 1 ? 108 : 88) * d);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			colW, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		box.setLayoutParams(lp);

		AvatarDecorationView av = new AvatarDecorationView(this, avatarDp, false);
		int avFramePx = Math.round(Math.max(1, Math.round(avatarDp * d)) * 1.40f);
		FrameLayout.LayoutParams avLp = new FrameLayout.LayoutParams(
			avFramePx, avFramePx, Gravity.CENTER_HORIZONTAL | Gravity.TOP
		);
		avLp.bottomMargin = (int) (10 * d);
		av.setLayoutParams(avLp);
		av.bind(entry.photoUrl, entry.name, entry.frameUrl);
		box.addView(av);

		TextView badge = new TextView(this);
		badge.setText(String.valueOf(rank));
		badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		badge.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		badge.setPadding((int) (9 * d), (int) (2 * d), (int) (9 * d), (int) (2 * d));
		badge.setGravity(Gravity.CENTER);
		GradientDrawable bBg = new GradientDrawable();
		bBg.setCornerRadius(1000f);
		if (rank == 1) {
			bBg.setColor(Color.parseColor("#2A2210"));
			bBg.setStroke(1, Color.parseColor("#FBBF24"));
			badge.setTextColor(Color.parseColor("#FBBF24"));
		} else {
			bBg.setColor(Color.parseColor("#181B22"));
			bBg.setStroke(1, Color.parseColor("#26FFFFFF"));
			badge.setTextColor(Color.parseColor("#CBD5E1"));
		}
		badge.setBackground(bBg);
		FrameLayout.LayoutParams bLp = new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
			Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
		);
		badge.setLayoutParams(bLp);
		box.addView(badge);
		box.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				ProfileActivity.open(LeaderboardActivity.this, entry.key, entry.name, entry.photoUrl, "");
			}
		});
		return box;
	}

	private View buildRankRow(final LeaderboardEntry entry, int rank, float d, boolean isSelfFloating) {
		final boolean showRowBanner = !isSelfFloating
			&& !ThemeAccentHelper.isLiteModeEnabled(this)
			&& entry.bannerUrl != null
			&& !entry.bannerUrl.trim().isEmpty();

		int rowHeightPx = (int) (66 * d);
		FrameLayout cardWrapper = new FrameLayout(this);
		LinearLayout.LayoutParams wrapLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, rowHeightPx
		);
		if (!isSelfFloating) {
			wrapLp.bottomMargin = (int) (9 * d);
		}
		cardWrapper.setLayoutParams(wrapLp);

		GradientDrawable cardStrokeBg = new GradientDrawable();
		if (isSelfFloating) {
			cardStrokeBg.setColor(Color.parseColor("#151923"));
			cardStrokeBg.setCornerRadius(16 * d);
			cardStrokeBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#4D3B82F6"));
		} else {
			cardStrokeBg.setColor(Color.parseColor(rank == 1 ? "#171411" : "#111318"));
			cardStrokeBg.setCornerRadius(16 * d);
			cardStrokeBg.setStroke(1, Color.parseColor(rank == 1 ? "#33FBBF24" : "#16FFFFFF"));
		}
		cardWrapper.setBackground(cardStrokeBg);
		cardWrapper.setClipToOutline(true);

		final View dimOverlay = new View(this);
		if (showRowBanner) {
			ImageView ivBanner = new ImageView(this);
			ivBanner.setLayoutParams(new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, rowHeightPx
			));
			ivBanner.setScaleType(ImageView.ScaleType.CENTER_CROP);
			if (!isFinishing() && !isDestroyed()) {
				Glide.with(this)
					.load(Uri.parse(entry.bannerUrl.trim()))
					.centerCrop()
					.into(ivBanner);
			}
			cardWrapper.addView(ivBanner);

			dimOverlay.setLayoutParams(new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, rowHeightPx
			));
			dimOverlay.setBackgroundColor(Color.parseColor("#7A000000"));
			cardWrapper.addView(dimOverlay);
		}

		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (12 * d), (int) (8 * d), (int) (14 * d), (int) (8 * d));
		row.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		TextView tvRank = new TextView(this);
		tvRank.setText(String.valueOf(rank));
		tvRank.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvRank.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvRank.setGravity(Gravity.CENTER);
		tvRank.setLayoutParams(new LinearLayout.LayoutParams((int) (28 * d), ViewGroup.LayoutParams.WRAP_CONTENT));
		if (rank == 1) tvRank.setTextColor(Color.parseColor("#FBBF24"));
		else if (rank == 2) tvRank.setTextColor(Color.parseColor("#E2E8F0"));
		else if (rank == 3) tvRank.setTextColor(Color.parseColor("#FB923C"));
		else tvRank.setTextColor(Color.parseColor("#94A3B8"));
		row.addView(tvRank);

		// Fixed-size centered container so framed and unframed avatars align identically
		int avatarDp = 40;
		int frameBoxPx = Math.round(Math.max(1, Math.round(avatarDp * d)) * 1.40f);
		FrameLayout avatarSlot = new FrameLayout(this);
		LinearLayout.LayoutParams slotLp = new LinearLayout.LayoutParams(frameBoxPx, frameBoxPx);
		slotLp.leftMargin = (int) (4 * d);
		slotLp.rightMargin = (int) (8 * d);
		avatarSlot.setLayoutParams(slotLp);

		AvatarDecorationView av = new AvatarDecorationView(this, avatarDp, false);
		av.setLayoutParams(new FrameLayout.LayoutParams(frameBoxPx, frameBoxPx, Gravity.CENTER));
		av.bind(entry.photoUrl, entry.name, entry.frameUrl);
		avatarSlot.addView(av);
		row.addView(avatarSlot);

		LinearLayout mid = new LinearLayout(this);
		mid.setOrientation(LinearLayout.VERTICAL);
		mid.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		LinearLayout nameRow = new LinearLayout(this);
		nameRow.setOrientation(LinearLayout.HORIZONTAL);
		nameRow.setGravity(Gravity.CENTER_VERTICAL);
		nameRow.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		boolean isAdminRole = "Admin".equalsIgnoreCase(entry.role);
		ShimmerTextView tvName = new ShimmerTextView(this);
		tvName.setText(isSelfFloating ? entry.name + " (Kamu)" : entry.name);
		tvName.setDefaultTextColor(Color.WHITE);
		tvName.applyCustomNameColor(entry.nameColor, isAdminRole || entry.isDonatur);
		tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvName.applyCustomNameFont(entry.nameFont, isAdminRole || entry.isDonatur, getOutfitTypeface());
		tvName.setMaxLines(1);
		tvName.setSingleLine(true);
		tvName.setEllipsize(TextUtils.TruncateAt.END);
		nameRow.addView(tvName);

		if (entry.isModerator) {
			ShimmerIconView ivMod = new ShimmerIconView(this);
			LinearLayout.LayoutParams modLp = new LinearLayout.LayoutParams((int) (14.5f * d), (int) (14.5f * d));
			modLp.leftMargin = (int) (5 * d);
			ivMod.setLayoutParams(modLp);
			ivMod.setImageResource(R.drawable.ic_moderator_badge);
			nameRow.addView(ivMod);
		}
		if (entry.isDonatur) {
			ShimmerIconView ivVer = new ShimmerIconView(this);
			LinearLayout.LayoutParams verLp = new LinearLayout.LayoutParams((int) (14 * d), (int) (14 * d));
			verLp.leftMargin = (int) (5 * d);
			ivVer.setLayoutParams(verLp);
			ivVer.setImageResource(R.drawable.ic_verified_blue);
			nameRow.addView(ivVer);
		}
		mid.addView(nameRow);

		LinearLayout metaRow = new LinearLayout(this);
		metaRow.setOrientation(LinearLayout.HORIZONTAL);
		metaRow.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		metaLp.topMargin = (int) (4 * d);
		metaRow.setLayoutParams(metaLp);

		if (isAdminRole) {
			ShimmerIconView ivAdminCrown = new ShimmerIconView(this);
			LinearLayout.LayoutParams crLp = new LinearLayout.LayoutParams((int) (17 * d), (int) (17 * d));
			crLp.rightMargin = (int) (6 * d);
			ivAdminCrown.setLayoutParams(crLp);
			ivAdminCrown.setImageResource(R.drawable.ic_crown_admin);
			metaRow.addView(ivAdminCrown);
		} else {
			TextView tvRole = new TextView(this);
			tvRole.setText(entry.role);
			tvRole.setTextColor(Color.parseColor("#CBD5E1"));
			tvRole.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
			tvRole.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvRole.setPadding((int) (8 * d), (int) (2 * d), (int) (8 * d), (int) (2 * d));
			GradientDrawable roleBg = new GradientDrawable();
			roleBg.setColor(Color.parseColor("#181B22"));
			roleBg.setCornerRadius(6 * d);
			tvRole.setBackground(roleBg);
			metaRow.addView(tvRole);
		}

		UserBadgeView.LevelTier lvTier = isAdminRole
			? UserBadgeView.LEVEL_TIERS[UserBadgeView.LEVEL_TIERS.length - 1]
			: UserBadgeView.getTierForLevel(entry.level);
		LinearLayout lvPill = new LinearLayout(this);
		lvPill.setOrientation(LinearLayout.HORIZONTAL);
		lvPill.setGravity(Gravity.CENTER_VERTICAL);
		lvPill.setPadding((int) (6.5f * d), (int) (2 * d), (int) (8 * d), (int) (2 * d));
		lvPill.setBackground(UserBadgeView.createTierPillBackground(this, lvTier, d, lvTier.shimmer));

		ImageView ivLvIc = new ImageView(this);
		int lvIcSz = (int) (11 * d);
		LinearLayout.LayoutParams lviLp = new LinearLayout.LayoutParams(lvIcSz, lvIcSz);
		lviLp.rightMargin = (int) (3.5f * d);
		ivLvIc.setLayoutParams(lviLp);
		ivLvIc.setImageDrawable(UserBadgeView.createTierIconDrawable(lvTier.index, lvTier.accentColor));
		lvPill.addView(ivLvIc);

		ShimmerTextView tvLv = new ShimmerTextView(this);
		tvLv.setText("Lv. " + entry.level);
		tvLv.setTextColor(lvTier.accentColor);
		tvLv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		tvLv.setTypeface(getOutfitTypeface(), Typeface.BOLD);
		tvLv.setShimmerEnabled(false);
		lvPill.addView(tvLv);

		LinearLayout.LayoutParams lvLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lvLp.leftMargin = (int) (8 * d);
		lvPill.setLayoutParams(lvLp);
		metaRow.addView(lvPill);

		mid.addView(metaRow);
		row.addView(mid);

		TextView tvScore = new TextView(this);
		tvScore.setText(formatScoreLabel(entry));
		tvScore.setTextColor(Color.WHITE);
		tvScore.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tvScore.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		sLp.leftMargin = (int) (8 * d);
		tvScore.setLayoutParams(sLp);
		row.addView(tvScore);

		cardWrapper.addView(row);

		cardWrapper.setOnTouchListener(new View.OnTouchListener() {
			@Override
			public boolean onTouch(View v, MotionEvent event) {
				if (showRowBanner) {
					if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
						dimOverlay.setBackgroundColor(Color.parseColor("#B8000000"));
					} else if (event.getActionMasked() == MotionEvent.ACTION_UP
						|| event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
						dimOverlay.setBackgroundColor(Color.parseColor("#7A000000"));
					}
				}
				return false;
			}
		});

		cardWrapper.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				ProfileActivity.open(LeaderboardActivity.this, entry.key, entry.name, entry.photoUrl, "");
			}
		});

		return cardWrapper;
	}

	@Override
	protected void onDestroy() {
		if (skeletonHelper != null) skeletonHelper.stop();
		super.onDestroy();
	}

	private String safeSnapStr(Object o) {
		return o != null ? o.toString().trim() : "";
	}

	private long parseLongSafe(Object o) {
		if (o == null) return 0L;
		if (o instanceof Number) return ((Number) o).longValue();
		try {
			return Long.parseLong(o.toString().trim());
		} catch (Exception e) {
			return 0L;
		}
	}

	private Typeface getOutfitTypeface() {
		if (outfitFont != null) return outfitFont;
		outfitFont = FontHelper.getRegular(this);
		return outfitFont;
	}
}
