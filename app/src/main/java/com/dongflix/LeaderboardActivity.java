package com.dongflix;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class LeaderboardActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";

	private static class LeaderboardEntry {
		String key;
		String name;
		String photoUrl;
		String frameUrl;
		String role;
		long exp;
		long watchTodayMs;
		long watchWeekMs;
		long watchMonthMs;
		long watchTotalMs;
		int level;
	}

	private final ArrayList<LeaderboardEntry> allEntries = new ArrayList<>();
	private String activeMetric = "EXP";
	private int activePeriod = 0; // 0 = Today, 1 = Week, 2 = Month

	private Typeface outfitFont;
	private TextView btnMetricToggle;
	private TextView tabToday, tabWeek, tabMonth;
	private LinearLayout top3Container, rankingListContainer;
	private ProgressBar loadingBar;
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

		float d = getResources().getDisplayMetrics().density;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#0B0C10"));
		root.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT,
			ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Top Header
		LinearLayout header = new LinearLayout(this);
		header.setOrientation(LinearLayout.HORIZONTAL);
		header.setGravity(Gravity.CENTER_VERTICAL);
		header.setPadding((int) (16 * d), statusH + (int) (12 * d), (int) (16 * d), (int) (12 * d));

		TextView btnBack = new TextView(this);
		btnBack.setText("←");
		btnBack.setTextColor(Color.WHITE);
		btnBack.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		btnBack.setGravity(Gravity.CENTER);
		btnBack.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (40 * d));
		btnBack.setLayoutParams(backLp);
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#111318"));
		backBg.setStroke(1, Color.parseColor("#1EFFFFFF"));
		btnBack.setBackground(backBg);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				finish();
			}
		});
		header.addView(btnBack);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Leaderboard");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		titleLp.leftMargin = (int) (14 * d);
		tvTitle.setLayoutParams(titleLp);
		header.addView(tvTitle);

		btnMetricToggle = new TextView(this);
		btnMetricToggle.setText("EXP ▾");
		btnMetricToggle.setTextColor(Color.parseColor("#0B0C10"));
		btnMetricToggle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		btnMetricToggle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnMetricToggle.setGravity(Gravity.CENTER);
		btnMetricToggle.setPadding((int) (14 * d), (int) (8 * d), (int) (14 * d), (int) (8 * d));
		GradientDrawable metricBg = new GradientDrawable();
		metricBg.setColor(Color.WHITE);
		metricBg.setCornerRadius(1000f);
		btnMetricToggle.setBackground(metricBg);
		btnMetricToggle.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				activeMetric = "EXP".equals(activeMetric) ? "Watch" : "EXP";
				btnMetricToggle.setText("EXP".equals(activeMetric) ? "EXP ▾" : "Watch ▾");
				renderLeaderboard();
			}
		});
		header.addView(btnMetricToggle);
		root.addView(header);

		// Period Tabs (Today / Week / Month)
		LinearLayout tabsBar = new LinearLayout(this);
		tabsBar.setOrientation(LinearLayout.HORIZONTAL);
		tabsBar.setPadding((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
		LinearLayout.LayoutParams tabsBarLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (42 * d)
		);
		tabsBarLp.setMargins((int) (16 * d), (int) (2 * d), (int) (16 * d), (int) (14 * d));
		tabsBar.setLayoutParams(tabsBarLp);
		GradientDrawable tabsBarBg = new GradientDrawable();
		tabsBarBg.setColor(Color.parseColor("#111318"));
		tabsBarBg.setCornerRadius(1000f);
		tabsBarBg.setStroke(1, Color.parseColor("#18FFFFFF"));
		tabsBar.setBackground(tabsBarBg);

		tabToday = buildPeriodTab("Today", 0);
		tabWeek = buildPeriodTab("Week", 1);
		tabMonth = buildPeriodTab("Month", 2);
		tabsBar.addView(tabToday);
		tabsBar.addView(tabWeek);
		tabsBar.addView(tabMonth);
		root.addView(tabsBar);

		ScrollView scroll = new ScrollView(this);
		scroll.setFillViewport(true);
		scroll.setVerticalScrollBarEnabled(false);
		scroll.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
		));

		LinearLayout content = new LinearLayout(this);
		content.setOrientation(LinearLayout.VERTICAL);
		content.setPadding((int) (16 * d), 0, (int) (16 * d), (int) (32 * d));

		// Top 3 Card
		LinearLayout top3Card = new LinearLayout(this);
		top3Card.setOrientation(LinearLayout.VERTICAL);
		top3Card.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (16 * d));
		LinearLayout.LayoutParams top3CardLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		top3Card.setLayoutParams(top3CardLp);
		GradientDrawable top3Bg = new GradientDrawable(
			GradientDrawable.Orientation.TR_BL,
			new int[]{Color.parseColor("#1E1813"), Color.parseColor("#111318")}
		);
		top3Bg.setCornerRadius(20 * d);
		top3Bg.setStroke(1, Color.parseColor("#1CFFFFFF"));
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
		content.addView(top3Card);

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

		TextView btnRankHelp = new TextView(this);
		btnRankHelp.setText("?");
		btnRankHelp.setTextColor(Color.parseColor("#94A3B8"));
		btnRankHelp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		btnRankHelp.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams helpLp = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
		helpLp.leftMargin = (int) (8 * d);
		btnRankHelp.setLayoutParams(helpLp);
		GradientDrawable helpBg = new GradientDrawable();
		helpBg.setShape(GradientDrawable.OVAL);
		helpBg.setColor(Color.TRANSPARENT);
		helpBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#64748B"));
		btnRankHelp.setBackground(helpBg);
		btnRankHelp.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				DongflixToast.show(LeaderboardActivity.this, "Peringkat dihitung dari EXP dan waktu menonton donghua.");
			}
		});
		rankHeader.addView(btnRankHelp);
		content.addView(rankHeader);

		loadingBar = new ProgressBar(this);
		loadingBar.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#3B82F6")));
		LinearLayout.LayoutParams lbLp = new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d));
		lbLp.gravity = Gravity.CENTER_HORIZONTAL;
		lbLp.topMargin = (int) (24 * d);
		loadingBar.setLayoutParams(lbLp);
		content.addView(loadingBar);

		tvEmptyState = new TextView(this);
		tvEmptyState.setText("Belum ada data peringkat.");
		tvEmptyState.setTextColor(Color.parseColor("#94A3B8"));
		tvEmptyState.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvEmptyState.setGravity(Gravity.CENTER);
		tvEmptyState.setPadding(0, (int) (24 * d), 0, (int) (24 * d));
		tvEmptyState.setVisibility(View.GONE);
		content.addView(tvEmptyState);

		rankingListContainer = new LinearLayout(this);
		rankingListContainer.setOrientation(LinearLayout.VERTICAL);
		content.addView(rankingListContainer);

		scroll.addView(content);
		root.addView(scroll);
		setContentView(root);

		updatePeriodTabVisuals();
		fetchLeaderboardFromFirebase();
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
		TextView[] tabs = {tabToday, tabWeek, tabMonth};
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

	private void fetchLeaderboardFromFirebase() {
		DatabaseReference usersRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users");
		usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snapshot) {
				if (isFinishing() || isDestroyed()) return;
				if (loadingBar != null) loadingBar.setVisibility(View.GONE);
				allEntries.clear();

				long now = System.currentTimeMillis();
				long dayMs = 24L * 60L * 60L * 1000L;
				long weekMs = 7L * dayMs;
				long monthMs = 30L * dayMs;

				for (DataSnapshot userSnap : snapshot.getChildren()) {
					String name = safeSnapStr(userSnap.child("name").getValue());
					String username = safeSnapStr(userSnap.child("username").getValue());
					if (name.isEmpty()) name = !username.isEmpty() ? username : "Pengguna";
					String photo = safeSnapStr(userSnap.child("photoURL").getValue());
					String frame = safeSnapStr(userSnap.child("avatarFrame").getValue());
					String role = safeSnapStr(userSnap.child("role").getValue());
					if (role.isEmpty()) role = "Member";

					long exp = parseLongSafe(userSnap.child("exp").getValue());
					long totalWatch = 0L;
					long todayWatch = 0L;
					long weekWatch = 0L;
					long monthWatch = 0L;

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
							if (updatedAt > 0L) {
								long age = now - updatedAt;
								if (age <= dayMs) todayWatch += posMs;
								if (age <= weekMs) weekWatch += posMs;
								if (age <= monthMs) monthWatch += posMs;
							}
						}
					}

					LeaderboardEntry entry = new LeaderboardEntry();
					entry.key = userSnap.getKey() != null ? userSnap.getKey() : name;
					entry.name = name;
					entry.photoUrl = photo;
					entry.frameUrl = frame;
					entry.role = role;
					entry.exp = exp;
					entry.watchTotalMs = totalWatch;
					entry.watchTodayMs = todayWatch > 0L ? todayWatch : totalWatch;
					entry.watchWeekMs = weekWatch > 0L ? weekWatch : totalWatch;
					entry.watchMonthMs = monthWatch > 0L ? monthWatch : totalWatch;
					entry.level = exp <= 0L ? 1 : (int) ((exp - 1L) / 1000L) + 1;
					allEntries.add(entry);
				}

				renderLeaderboard();
			}

			@Override
			public void onCancelled(@NonNull DatabaseError error) {
				if (isFinishing() || isDestroyed()) return;
				if (loadingBar != null) loadingBar.setVisibility(View.GONE);
				if (tvEmptyState != null) {
					tvEmptyState.setText("Gagal memuat leaderboard.");
					tvEmptyState.setVisibility(View.VISIBLE);
				}
			}
		});
	}

	private long getEntryScore(LeaderboardEntry e) {
		if ("Watch".equals(activeMetric)) {
			if (activePeriod == 0) return e.watchTodayMs;
			if (activePeriod == 1) return e.watchWeekMs;
			return e.watchMonthMs;
		}
		return e.exp;
	}

	private String formatScoreLabel(LeaderboardEntry e) {
		if ("Watch".equals(activeMetric)) {
			long mins = Math.max(0L, getEntryScore(e) / 60000L);
			if (mins >= 60L) return (mins / 60L) + "j " + (mins % 60L) + "m";
			return mins + "m";
		}
		long exp = e.exp;
		if (exp >= 1000L) {
			double rb = exp / 1000.0;
			if (Math.abs(rb - Math.round(rb)) < 0.05) {
				return Math.round(rb) + "rb";
			}
			return String.format(new Locale("id", "ID"), "%.1frb", rb);
		}
		return String.valueOf(exp);
	}

	private void renderLeaderboard() {
		if (top3Container == null || rankingListContainer == null) return;
		top3Container.removeAllViews();
		rankingListContainer.removeAllViews();

		if (allEntries.isEmpty()) {
			if (tvEmptyState != null) tvEmptyState.setVisibility(View.VISIBLE);
			return;
		}
		if (tvEmptyState != null) tvEmptyState.setVisibility(View.GONE);

		ArrayList<LeaderboardEntry> sorted = new ArrayList<>(allEntries);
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
		podiumRow.addView(buildPodiumAvatar(sorted.get(0), 1, 74, d));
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

		TextView tvWinnerName = new TextView(this);
		tvWinnerName.setText(first.name);
		tvWinnerName.setTextColor(Color.WHITE);
		tvWinnerName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvWinnerName.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvWinnerName.setMaxLines(1);
		tvWinnerName.setEllipsize(TextUtils.TruncateAt.END);
		winnerLine.addView(tvWinnerName);

		TextView tvWinnerScore = new TextView(this);
		tvWinnerScore.setText("  •  " + formatScoreLabel(first));
		tvWinnerScore.setTextColor(Color.parseColor("#CBD5E1"));
		tvWinnerScore.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tvWinnerScore.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		winnerLine.addView(tvWinnerScore);
		top3Container.addView(winnerLine);

		int limit = Math.min(30, sorted.size());
		for (int i = 0; i < limit; i++) {
			rankingListContainer.addView(buildRankRow(sorted.get(i), i + 1, d));
		}
	}

	private FrameLayout buildPodiumAvatar(LeaderboardEntry entry, int rank, int avatarDp, float d) {
		FrameLayout box = new FrameLayout(this);
		int sideMargin = (int) (8 * d);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.setMargins(sideMargin, 0, sideMargin, 0);
		box.setLayoutParams(lp);

		AvatarDecorationView av = new AvatarDecorationView(this, avatarDp, false);
		FrameLayout.LayoutParams avLp = new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL
		);
		avLp.bottomMargin = (int) (8 * d);
		av.setLayoutParams(avLp);
		av.bind(entry.photoUrl, entry.name, entry.frameUrl);
		box.addView(av);

		TextView badge = new TextView(this);
		badge.setText("#" + rank);
		badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		badge.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		badge.setPadding((int) (8 * d), (int) (2 * d), (int) (8 * d), (int) (2 * d));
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
		return box;
	}

	private LinearLayout buildRankRow(LeaderboardEntry entry, int rank, float d) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (14 * d), (int) (11 * d), (int) (14 * d), (int) (11 * d));
		LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		rowLp.bottomMargin = (int) (9 * d);
		row.setLayoutParams(rowLp);

		GradientDrawable rowBg = new GradientDrawable();
		rowBg.setColor(Color.parseColor(rank == 1 ? "#171411" : "#111318"));
		rowBg.setCornerRadius(16 * d);
		rowBg.setStroke(1, Color.parseColor(rank == 1 ? "#33FBBF24" : "#16FFFFFF"));
		row.setBackground(rowBg);

		TextView tvRank = new TextView(this);
		tvRank.setText("#" + rank);
		tvRank.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvRank.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvRank.setGravity(Gravity.CENTER_VERTICAL);
		tvRank.setMinWidth((int) (32 * d));
		if (rank == 1) tvRank.setTextColor(Color.parseColor("#FBBF24"));
		else if (rank == 2) tvRank.setTextColor(Color.parseColor("#E2E8F0"));
		else if (rank == 3) tvRank.setTextColor(Color.parseColor("#FB923C"));
		else tvRank.setTextColor(Color.parseColor("#94A3B8"));
		row.addView(tvRank);

		AvatarDecorationView av = new AvatarDecorationView(this, 42, false);
		LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		avLp.rightMargin = (int) (10 * d);
		av.setLayoutParams(avLp);
		av.bind(entry.photoUrl, entry.name, entry.frameUrl);
		row.addView(av);

		LinearLayout mid = new LinearLayout(this);
		mid.setOrientation(LinearLayout.VERTICAL);
		mid.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvName = new TextView(this);
		tvName.setText(entry.name);
		tvName.setTextColor(Color.WHITE);
		tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvName.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvName.setMaxLines(1);
		tvName.setSingleLine(true);
		tvName.setEllipsize(TextUtils.TruncateAt.END);
		mid.addView(tvName);

		LinearLayout metaRow = new LinearLayout(this);
		metaRow.setOrientation(LinearLayout.HORIZONTAL);
		metaRow.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		metaLp.topMargin = (int) (4 * d);
		metaRow.setLayoutParams(metaLp);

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

		TextView tvLv = new TextView(this);
		tvLv.setText("Lv. " + entry.level);
		tvLv.setTextColor(Color.parseColor("#94A3B8"));
		tvLv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		tvLv.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams lvLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lvLp.leftMargin = (int) (8 * d);
		tvLv.setLayoutParams(lvLp);
		metaRow.addView(tvLv);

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

		return row;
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
}
