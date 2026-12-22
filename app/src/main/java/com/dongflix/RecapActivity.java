package com.dongflix;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class RecapActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
	private static final int MIN_DONGHUA_REQUIRED = 10;
	private static final int TOTAL_SLIDES = 7;

	private FrameLayout rootFrame;
	private FrameLayout slideContainer;
	private LinearLayout progressRow;
	private LinearLayout navFooter;
	private TextView btnPrev, btnNext, tvCounter;
	private View bgLayer;

	private final Handler autoHandler = new Handler(Looper.getMainLooper());
	private final ArrayList<View> progressFills = new ArrayList<>();
	private int currentSlide = 0;
	private float touchStartX = 0f;

	private int recapYear;
	private String userKey = "";
	private String userName = "Penonton";
	private String userPhoto = "";
	private int favCount = 0;

	// Computed stats
	private final ArrayList<HashMap<String, Object>> yearlyItems = new ArrayList<>();
	private int totalDonghua = 0;
	private int totalEpisodes = 0;
	private int totalHours = 0;
	private int ongoingCount = 0;
	private int completedCount = 0;
	private String peakMonthName = "-";
	private int peakMonthCount = 0;
	private String personaTitle = "Penjelajah Donghua";
	private String personaDesc = "Kamu menikmati dunia donghua dengan ritme santai sepanjang tahun.";
	private final ArrayList<Map.Entry<String, Integer>> topGenres = new ArrayList<>();
	private String rankBadge = "Kultivator Baru";
	private int activeHourBucket = 1; // 0=pagi, 1=siang/sore, 2=malam

	private static final String[] MONTH_NAMES = {
		"Januari", "Februari", "Maret", "April", "Mei", "Juni",
		"Juli", "Agustus", "September", "Oktober", "November", "Desember"
	};

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		requestWindowFeature(Window.FEATURE_NO_TITLE);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().setStatusBarColor(Color.parseColor("#07090F"));
			getWindow().setNavigationBarColor(Color.parseColor("#07090F"));
		}
		getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

		recapYear = Calendar.getInstance().get(Calendar.YEAR);
		if (getIntent() != null) {
			String n = getIntent().getStringExtra("display_name");
			String p = getIntent().getStringExtra("photo_url");
			String k = getIntent().getStringExtra("user_key");
			if (n != null && !n.trim().isEmpty()) userName = n.trim();
			if (p != null) userPhoto = p.trim();
			if (k != null) userKey = k.trim();
		}
		FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
		if (userKey.isEmpty() && fu != null && fu.getEmail() != null) {
			userKey = fu.getEmail().trim().toLowerCase(Locale.US).replace(".", ",");
			if (userName.equals("Penonton")) {
				String em = fu.getEmail().trim();
				userName = em.contains("@") ? em.substring(0, em.indexOf("@")) : em;
			}
		}

		buildShell();
		if (userKey.isEmpty()) {
			showLockedScreen(0, "Masuk ke akun dulu untuk melihat rekap tahunan kamu.");
		} else {
			showLoadingState();
			loadRecapData();
		}
	}

	private void buildShell() {
		float d = getResources().getDisplayMetrics().density;
		rootFrame = new FrameLayout(this);
		rootFrame.setBackgroundColor(Color.parseColor("#07090F"));

		bgLayer = new View(this);
		rootFrame.addView(bgLayer, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		slideContainer = new FrameLayout(this);
		rootFrame.addView(slideContainer, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		// Swipe + tap-left/right navigation
		slideContainer.setOnTouchListener(new View.OnTouchListener() {
			@Override public boolean onTouch(View v, MotionEvent ev) {
				if (totalDonghua < MIN_DONGHUA_REQUIRED) return false;
				if (ev.getAction() == MotionEvent.ACTION_DOWN) {
					touchStartX = ev.getX();
					return true;
				} else if (ev.getAction() == MotionEvent.ACTION_UP) {
					float dx = ev.getX() - touchStartX;
					float w = v.getWidth();
					if (Math.abs(dx) > 55 * d) {
						if (dx < 0) goToSlide(currentSlide + 1);
						else goToSlide(currentSlide - 1);
					} else {
						if (ev.getX() > w * 0.45f) goToSlide(currentSlide + 1);
						else goToSlide(currentSlide - 1);
					}
					return true;
				}
				return false;
			}
		});

		// Top overlay: story progress bars + header
		LinearLayout topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.VERTICAL);
		topBar.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (8 * d));

		progressRow = new LinearLayout(this);
		progressRow.setOrientation(LinearLayout.HORIZONTAL);
		progressRow.setVisibility(View.GONE);
		for (int i = 0; i < TOTAL_SLIDES; i++) {
			FrameLayout seg = new FrameLayout(this);
			LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, (int) (3 * d), 1f);
			if (i < TOTAL_SLIDES - 1) slp.rightMargin = (int) (5 * d);
			seg.setLayoutParams(slp);
			GradientDrawable trackBg = new GradientDrawable();
			trackBg.setColor(Color.parseColor("#33FFFFFF"));
			trackBg.setCornerRadius(999f);
			seg.setBackground(trackBg);

			View fill = new View(this);
			GradientDrawable fillBg = new GradientDrawable();
			fillBg.setColor(Color.WHITE);
			fillBg.setCornerRadius(999f);
			fill.setBackground(fillBg);
			fill.setPivotX(0f);
			fill.setScaleX(0f);
			seg.addView(fill, new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			progressFills.add(fill);
			progressRow.addView(seg);
		}
		topBar.addView(progressRow, new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		LinearLayout hdrRow = new LinearLayout(this);
		hdrRow.setOrientation(LinearLayout.HORIZONTAL);
		hdrRow.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		hlp.topMargin = (int) (12 * d);
		hdrRow.setLayoutParams(hlp);

		TextView tvBadge = new TextView(this);
		tvBadge.setText("REKAP " + recapYear);
		tvBadge.setTextColor(Color.WHITE);
		tvBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvBadge.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) tvBadge.setLetterSpacing(0.12f);
		tvBadge.setPadding((int) (12 * d), (int) (5 * d), (int) (12 * d), (int) (5 * d));
		GradientDrawable bBg = new GradientDrawable();
		bBg.setColor(Color.parseColor("#24FFFFFF"));
		bBg.setCornerRadius(999f);
		bBg.setStroke(Math.max(1, (int) d), Color.parseColor("#30FFFFFF"));
		tvBadge.setBackground(bBg);
		hdrRow.addView(tvBadge);

		View sp = new View(this);
		sp.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
		hdrRow.addView(sp);

		TextView btnClose = new TextView(this);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.WHITE);
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		btnClose.setGravity(Gravity.CENTER);
		int cSz = (int) (36 * d);
		GradientDrawable cBg = new GradientDrawable();
		cBg.setShape(GradientDrawable.OVAL);
		cBg.setColor(Color.parseColor("#28FFFFFF"));
		btnClose.setBackground(cBg);
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finish(); }
		});
		hdrRow.addView(btnClose, new LinearLayout.LayoutParams(cSz, cSz));
		topBar.addView(hdrRow);

		rootFrame.addView(topBar, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

		// Bottom navigation pills
		navFooter = new LinearLayout(this);
		navFooter.setOrientation(LinearLayout.HORIZONTAL);
		navFooter.setGravity(Gravity.CENTER_VERTICAL);
		navFooter.setPadding((int) (20 * d), (int) (12 * d), (int) (20 * d), (int) (24 * d));
		navFooter.setVisibility(View.GONE);

		btnPrev = buildFooterPill("Kembali", false, d);
		btnPrev.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { goToSlide(currentSlide - 1); }
		});
		navFooter.addView(btnPrev);

		tvCounter = new TextView(this);
		tvCounter.setTextColor(Color.parseColor("#94A3B8"));
		tvCounter.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvCounter.setTypeface(FontHelper.getMedium(this));
		tvCounter.setGravity(Gravity.CENTER);
		tvCounter.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		navFooter.addView(tvCounter);

		btnNext = buildFooterPill("Lanjut", true, d);
		btnNext.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (currentSlide >= TOTAL_SLIDES - 1) shareRecapSummary();
				else goToSlide(currentSlide + 1);
			}
		});
		navFooter.addView(btnNext);

		rootFrame.addView(navFooter, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

		setContentView(rootFrame);
		applyBackdropGradient(new int[]{Color.parseColor("#0B1120"), Color.parseColor("#111D3B"), Color.parseColor("#07090F")});
	}

	private TextView buildFooterPill(String text, boolean primary, float d) {
		TextView tv = new TextView(this);
		tv.setText(text);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tv.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tv.setPadding((int) (20 * d), (int) (10 * d), (int) (20 * d), (int) (10 * d));
		tv.setGravity(Gravity.CENTER);
		GradientDrawable bg = new GradientDrawable();
		bg.setCornerRadius(999f);
		if (primary) {
			bg.setColor(Color.WHITE);
			tv.setTextColor(Color.parseColor("#0B1120"));
		} else {
			bg.setColor(Color.parseColor("#1E293B"));
			bg.setStroke(Math.max(1, (int) d), Color.parseColor("#33FFFFFF"));
			tv.setTextColor(Color.WHITE);
		}
		tv.setBackground(bg);
		return tv;
	}

	private void applyBackdropGradient(int[] colors) {
		GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
		bgLayer.setBackground(gd);
	}

	private void showLoadingState() {
		slideContainer.removeAllViews();
		LinearLayout box = new LinearLayout(this);
		box.setOrientation(LinearLayout.VERTICAL);
		box.setGravity(Gravity.CENTER);
		ProgressBar pb = new ProgressBar(this);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#60A5FA")));
		}
		box.addView(pb);
		TextView tv = new TextView(this);
		tv.setText("Menyusun rekap tahunanmu...");
		tv.setTextColor(Color.parseColor("#CBD5E1"));
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tv.setTypeface(FontHelper.getMedium(this));
		float d = getResources().getDisplayMetrics().density;
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.topMargin = (int) (14 * d);
		box.addView(tv, lp);
		slideContainer.addView(box, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
	}

	private void showLockedScreen(int count, String customMsg) {
		progressRow.setVisibility(View.GONE);
		navFooter.setVisibility(View.GONE);
		slideContainer.removeAllViews();
		applyBackdropGradient(new int[]{Color.parseColor("#0F172A"), Color.parseColor("#1E1B4B"), Color.parseColor("#07090F")});

		float d = getResources().getDisplayMetrics().density;
		LinearLayout box = new LinearLayout(this);
		box.setOrientation(LinearLayout.VERTICAL);
		box.setGravity(Gravity.CENTER);
		box.setPadding((int) (28 * d), (int) (40 * d), (int) (28 * d), (int) (40 * d));

		TextView tvCount = new TextView(this);
		tvCount.setText(count + " / " + MIN_DONGHUA_REQUIRED);
		tvCount.setTextColor(Color.WHITE);
		tvCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 44f);
		tvCount.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		box.addView(tvCount);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Rekap " + recapYear + " Belum Terbuka");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvTitle.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		tlp.topMargin = (int) (12 * d);
		box.addView(tvTitle, tlp);

		TextView tvSub = new TextView(this);
		int sisa = Math.max(0, MIN_DONGHUA_REQUIRED - count);
		tvSub.setText(customMsg != null ? customMsg
			: "Tonton minimal " + MIN_DONGHUA_REQUIRED + " donghua untuk membuka rekap tahunanmu. Kurang " + sisa + " donghua lagi!");
		tvSub.setTextColor(Color.parseColor("#94A3B8"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvSub.setLineSpacing(3 * d, 1.1f);
		tvSub.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		slp.topMargin = (int) (10 * d);
		box.addView(tvSub, slp);

		// Slim progress bar
		FrameLayout barTrack = new FrameLayout(this);
		LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams((int) (220 * d), (int) (8 * d));
		bLp.topMargin = (int) (24 * d);
		barTrack.setLayoutParams(bLp);
		GradientDrawable tb = new GradientDrawable();
		tb.setColor(Color.parseColor("#24FFFFFF"));
		tb.setCornerRadius(999f);
		barTrack.setBackground(tb);

		View barFill = new View(this);
		GradientDrawable fb = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
			new int[]{Color.parseColor("#3B82F6"), Color.parseColor("#8B5CF6")});
		fb.setCornerRadius(999f);
		barFill.setBackground(fb);
		float pct = Math.min(1f, Math.max(0f, count / (float) MIN_DONGHUA_REQUIRED));
		barTrack.addView(barFill, new FrameLayout.LayoutParams(
			Math.max((int) (8 * d), (int) (220 * d * pct)), ViewGroup.LayoutParams.MATCH_PARENT));
		box.addView(barTrack);

		TextView btnBack = buildFooterPill("Kembali Nonton", true, d);
		LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		btnLp.topMargin = (int) (28 * d);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finish(); }
		});
		box.addView(btnBack, btnLp);

		slideContainer.addView(box, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
	}

	private void loadRecapData() {
		FirebaseDatabase db = FirebaseDatabase.getInstance(FIREBASE_DB_URL);
		db.getReference("user_favorites").child(userKey).addListenerForSingleValueEvent(new ValueEventListener() {
			@Override public void onDataChange(@NonNull DataSnapshot snap) {
				favCount = snap.exists() ? (int) snap.getChildrenCount() : 0;
			}
			@Override public void onCancelled(@NonNull DatabaseError error) {}
		});

		db.getReference("user_history").child(userKey).addListenerForSingleValueEvent(new ValueEventListener() {
			@Override public void onDataChange(@NonNull DataSnapshot snap) {
				if (isFinishing() || isDestroyed()) return;
				yearlyItems.clear();
				HashMap<String, HashMap<String, Object>> bySlug = new HashMap<>();
				int[] monthBuckets = new int[12];
				int morning = 0, afternoon = 0, night = 0;
				HashMap<String, Integer> genreCounts = new HashMap<>();
				ongoingCount = 0;
				completedCount = 0;

				if (snap.exists()) {
					for (DataSnapshot child : snap.getChildren()) {
						HashMap<String, Object> m = new HashMap<>();
						for (DataSnapshot f : child.getChildren()) {
							if (f.getKey() != null) m.put(f.getKey(), f.getValue());
						}
						String slug = str(m, "slug", child.getKey() != null ? child.getKey() : "");
						if (slug.isEmpty()) continue;
						m.put("slug", slug);

						long ts = num(m.get("updatedAt") != null ? m.get("updatedAt") : m.get("timestamp"));
						if (ts > 0L) {
							Calendar cal = Calendar.getInstance();
							cal.setTimeInMillis(ts);
							if (cal.get(Calendar.YEAR) == recapYear) {
								monthBuckets[cal.get(Calendar.MONTH)]++;
								int hr = cal.get(Calendar.HOUR_OF_DAY);
								if (hr >= 5 && hr < 12) morning++;
								else if (hr >= 12 && hr < 19) afternoon++;
								else night++;
							}
						}
						bySlug.put(slug, m);

						String status = str(m, "status", "").toLowerCase(Locale.US);
						if (status.contains("tamat") || status.contains("completed") || status.contains("end")) completedCount++;
						else ongoingCount++;

						String gRaw = str(m, "genre", str(m, "genres", ""));
						if (!gRaw.isEmpty()) {
							for (String g : gRaw.split(",")) {
								String gt = g.trim();
								if (gt.isEmpty()) continue;
								Integer prev = genreCounts.get(gt);
								genreCounts.put(gt, (prev == null ? 0 : prev) + 1);
							}
						}
					}
				}

				yearlyItems.addAll(bySlug.values());
				Collections.sort(yearlyItems, new Comparator<HashMap<String, Object>>() {
					@Override public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
						long pA = extractEpisodeNum(a);
						long pB = extractEpisodeNum(b);
						if (pB != pA) return Long.compare(pB, pA);
						long tA = num(a.get("updatedAt"));
						long tB = num(b.get("updatedAt"));
						return Long.compare(tB, tA);
					}
				});

				totalDonghua = yearlyItems.size();
				if (totalDonghua < MIN_DONGHUA_REQUIRED) {
					showLockedScreen(totalDonghua, null);
					return;
				}

				totalEpisodes = 0;
				for (HashMap<String, Object> it : yearlyItems) {
					int ep = (int) Math.max(1L, extractEpisodeNum(it));
					totalEpisodes += ep;
				}
				totalHours = Math.max(1, Math.round(totalEpisodes * 20f / 60f));

				// Peak month
				int bestM = 0, bestVal = -1;
				for (int i = 0; i < 12; i++) {
					if (monthBuckets[i] > bestVal) {
						bestVal = monthBuckets[i];
						bestM = i;
					}
				}
				peakMonthName = bestVal > 0 ? MONTH_NAMES[bestM] : MONTH_NAMES[Calendar.getInstance().get(Calendar.MONTH)];
				peakMonthCount = Math.max(1, bestVal);

				// Time-of-day persona
				if (night >= morning && night >= afternoon) {
					activeHourBucket = 2;
					personaTitle = "Penjaga Malam";
					personaDesc = "Paling sering maraton donghua saat malam sudah sunyi. Dunia kultivasi terasa makin hidup lewat tengah malam.";
				} else if (morning >= afternoon) {
					activeHourBucket = 0;
					personaTitle = "Kultivator Pagi";
					personaDesc = "Memulai hari dengan episode terbaru sebelum beraktivitas. Disiplin dan selalu update lebih awal.";
				} else {
					activeHourBucket = 1;
					personaTitle = "Maraton Siang & Sore";
					personaDesc = "Santai namun konsisten. Siang dan sore adalah waktu terbaikmu menikmati petualangan favorit.";
				}

				if (totalDonghua >= 40) rankBadge = "Grandmaster Donghua";
				else if (totalDonghua >= 25) rankBadge = "Tetua Kultivasi";
				else if (totalDonghua >= 15) rankBadge = "Penonton Setia";
				else rankBadge = "Murid Berbakat";

				topGenres.clear();
				topGenres.addAll(genreCounts.entrySet());
				Collections.sort(topGenres, new Comparator<Map.Entry<String, Integer>>() {
					@Override public int compare(Map.Entry<String, Integer> a, Map.Entry<String, Integer> b) {
						return Integer.compare(b.getValue(), a.getValue());
					}
				});

				progressRow.setVisibility(View.VISIBLE);
				navFooter.setVisibility(View.VISIBLE);
				goToSlide(0);
			}

			@Override public void onCancelled(@NonNull DatabaseError error) {
				if (!isFinishing() && !isDestroyed()) {
					showLockedScreen(0, "Gagal memuat data rekap. Coba lagi nanti.");
				}
			}
		});
	}

	private void goToSlide(int idx) {
		if (totalDonghua < MIN_DONGHUA_REQUIRED) return;
		if (idx < 0) idx = 0;
		if (idx >= TOTAL_SLIDES) idx = TOTAL_SLIDES - 1;
		currentSlide = idx;

		for (int i = 0; i < progressFills.size(); i++) {
			View fill = progressFills.get(i);
			fill.animate().cancel();
			if (i < currentSlide) {
				fill.setScaleX(1f);
			} else if (i == currentSlide) {
				fill.setScaleX(0f);
				fill.animate().scaleX(1f).setDuration(600L).setInterpolator(new DecelerateInterpolator()).start();
			} else {
				fill.setScaleX(0f);
			}
		}

		btnPrev.setAlpha(currentSlide == 0 ? 0.35f : 1f);
		btnPrev.setEnabled(currentSlide > 0);
		tvCounter.setText((currentSlide + 1) + " / " + TOTAL_SLIDES);
		btnNext.setText(currentSlide == TOTAL_SLIDES - 1 ? "Bagikan" : "Lanjut");

		slideContainer.removeAllViews();
		View slideView;
		switch (currentSlide) {
			case 0:
				applyBackdropGradient(new int[]{Color.parseColor("#0B1120"), Color.parseColor("#172554"), Color.parseColor("#07090F")});
				slideView = buildIntroSlide();
				break;
			case 1:
				applyBackdropGradient(new int[]{Color.parseColor("#06202B"), Color.parseColor("#0C4A6E"), Color.parseColor("#07090F")});
				slideView = buildTotalsSlide();
				break;
			case 2:
				applyBackdropGradient(new int[]{Color.parseColor("#1E1136"), Color.parseColor("#3B0764"), Color.parseColor("#07090F")});
				slideView = buildTopOneSlide();
				break;
			case 3:
				applyBackdropGradient(new int[]{Color.parseColor("#1F1707"), Color.parseColor("#451A03"), Color.parseColor("#07090F")});
				slideView = buildTopFiveSlide();
				break;
			case 4:
				applyBackdropGradient(new int[]{Color.parseColor("#07221B"), Color.parseColor("#064E3B"), Color.parseColor("#07090F")});
				slideView = buildGenreStatusSlide();
				break;
			case 5:
				applyBackdropGradient(new int[]{Color.parseColor("#2A0C1B"), Color.parseColor("#4C0519"), Color.parseColor("#07090F")});
				slideView = buildPersonaSlide();
				break;
			default:
				applyBackdropGradient(new int[]{Color.parseColor("#0A1020"), Color.parseColor("#1E293B"), Color.parseColor("#07090F")});
				slideView = buildSummaryCardSlide();
				break;
		}
		slideContainer.addView(slideView, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		animateSlideEntrance(slideView);
	}

	private void animateSlideEntrance(View v) {
		v.setAlpha(0f);
		v.setTranslationY(28f);
		AnimatorSet set = new AnimatorSet();
		set.playTogether(
			ObjectAnimator.ofFloat(v, "alpha", 0f, 1f),
			ObjectAnimator.ofFloat(v, "translationY", 28f, 0f)
		);
		set.setDuration(420L);
		set.setInterpolator(new DecelerateInterpolator());
		set.start();
	}

	private LinearLayout newCenteredSlide(float d) {
		LinearLayout col = new LinearLayout(this);
		col.setOrientation(LinearLayout.VERTICAL);
		col.setGravity(Gravity.CENTER);
		col.setPadding((int) (26 * d), (int) (88 * d), (int) (26 * d), (int) (96 * d));
		return col;
	}

	private TextView makeEyebrow(String text, String colorHex, float d) {
		TextView tv = new TextView(this);
		tv.setText(text.toUpperCase(Locale.US));
		tv.setTextColor(Color.parseColor(colorHex));
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tv.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) tv.setLetterSpacing(0.16f);
		tv.setGravity(Gravity.CENTER);
		return tv;
	}

	private TextView makeTitle(String text, float sp, float d, int topMarginDp) {
		TextView tv = new TextView(this);
		tv.setText(text);
		tv.setTextColor(Color.WHITE);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
		tv.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tv.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.topMargin = (int) (topMarginDp * d);
		tv.setLayoutParams(lp);
		return tv;
	}

	private TextView makeSub(String text, float d, int topMarginDp) {
		TextView tv = new TextView(this);
		tv.setText(text);
		tv.setTextColor(Color.parseColor("#CBD5E1"));
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tv.setLineSpacing(3 * d, 1.12f);
		tv.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.topMargin = (int) (topMarginDp * d);
		tv.setLayoutParams(lp);
		return tv;
	}

	// SLIDE 1: INTRO
	private View buildIntroSlide() {
		float d = getResources().getDisplayMetrics().density;
		LinearLayout col = newCenteredSlide(d);

		if (!userPhoto.isEmpty()) {
			ImageView iv = new ImageView(this);
			int sz = (int) (78 * d);
			LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(sz, sz);
			ilp.bottomMargin = (int) (20 * d);
			iv.setLayoutParams(ilp);
			Glide.with(this).load(Uri.parse(userPhoto)).circleCrop().into(iv);
			col.addView(iv);
		}

		col.addView(makeEyebrow("DONGFLIX WRAPPED", "#60A5FA", d));
		TextView tvYear = new TextView(this);
		tvYear.setText(String.valueOf(recapYear));
		tvYear.setTextColor(Color.WHITE);
		tvYear.setTextSize(TypedValue.COMPLEX_UNIT_SP, 72f);
		tvYear.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvYear.setGravity(Gravity.CENTER);
		col.addView(tvYear);

		col.addView(makeTitle("Halo, " + userName + "!", 24f, d, 4));
		col.addView(makeSub("Setahun penuh pertarungan epik, kultivasi, dan episode yang tak terlupakan.\nIni rangkuman perjalananmu.", d, 12));

		TextView hint = new TextView(this);
		hint.setText("Geser atau ketuk kanan untuk mulai  →");
		hint.setTextColor(Color.parseColor("#64748B"));
		hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		hlp.topMargin = (int) (34 * d);
		col.addView(hint, hlp);
		return col;
	}

	// SLIDE 2: TOTALS
	private View buildTotalsSlide() {
		float d = getResources().getDisplayMetrics().density;
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow("STATISTIK UTAMA", "#38BDF8", d));
		col.addView(makeTitle("Kamu telah menyelami dunia donghua", 22f, d, 8));

		final TextView tvBig = new TextView(this);
		tvBig.setText("0");
		tvBig.setTextColor(Color.WHITE);
		tvBig.setTextSize(TypedValue.COMPLEX_UNIT_SP, 76f);
		tvBig.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvBig.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		blp.topMargin = (int) (18 * d);
		col.addView(tvBig, blp);

		ValueAnimator anim = ValueAnimator.ofInt(0, totalDonghua);
		anim.setDuration(750L);
		anim.setInterpolator(new DecelerateInterpolator());
		anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
			@Override public void onAnimationUpdate(ValueAnimator a) {
				tvBig.setText(String.valueOf(a.getAnimatedValue()));
			}
		});
		anim.start();

		col.addView(makeTitle("Judul Donghua Berbeda", 16f, d, 0));

		LinearLayout statsRow = new LinearLayout(this);
		statsRow.setOrientation(LinearLayout.HORIZONTAL);
		LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		srlp.topMargin = (int) (26 * d);
		statsRow.setLayoutParams(srlp);

		statsRow.addView(makeGlassStatCard(String.valueOf(totalEpisodes), "Episode", "#38BDF8", d));
		statsRow.addView(new View(this), new LinearLayout.LayoutParams((int) (10 * d), 1));
		statsRow.addView(makeGlassStatCard("~" + totalHours + " jam", "Durasi", "#A78BFA", d));
		statsRow.addView(new View(this), new LinearLayout.LayoutParams((int) (10 * d), 1));
		statsRow.addView(makeGlassStatCard(String.valueOf(favCount), "Tersimpan", "#34D399", d));
		col.addView(statsRow);

		TextView tvRank = new TextView(this);
		tvRank.setText("Gelar: " + rankBadge);
		tvRank.setTextColor(Color.parseColor("#E0F2FE"));
		tvRank.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tvRank.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvRank.setPadding((int) (18 * d), (int) (9 * d), (int) (18 * d), (int) (9 * d));
		GradientDrawable rBg = new GradientDrawable();
		rBg.setColor(Color.parseColor("#2838BDF8"));
		rBg.setCornerRadius(999f);
		rBg.setStroke(Math.max(1, (int) d), Color.parseColor("#5538BDF8"));
		tvRank.setBackground(rBg);
		LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		rlp.topMargin = (int) (22 * d);
		col.addView(tvRank, rlp);
		return col;
	}

	private LinearLayout makeGlassStatCard(String value, String label, String accentHex, float d) {
		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setGravity(Gravity.CENTER);
		card.setPadding((int) (10 * d), (int) (14 * d), (int) (10 * d), (int) (14 * d));
		card.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#1AFFFFFF"));
		bg.setCornerRadius(16 * d);
		bg.setStroke(Math.max(1, (int) d), Color.parseColor("#22FFFFFF"));
		card.setBackground(bg);

		TextView tvV = new TextView(this);
		tvV.setText(value);
		tvV.setTextColor(Color.parseColor(accentHex));
		tvV.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		tvV.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		card.addView(tvV);

		TextView tvL = new TextView(this);
		tvL.setText(label);
		tvL.setTextColor(Color.parseColor("#CBD5E1"));
		tvL.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		llp.topMargin = (int) (3 * d);
		card.addView(tvL, llp);
		return card;
	}

	// SLIDE 3: #1 SPOTLIGHT
	private View buildTopOneSlide() {
		float d = getResources().getDisplayMetrics().density;
		LinearLayout col = newCenteredSlide(d);
		HashMap<String, Object> top = yearlyItems.get(0);
		String title = str(top, "title", str(top, "slug", "Donghua #1"));
		String cover = pickBestImage(top);
		String epText = str(top, "episode", "Episode " + Math.max(1L, extractEpisodeNum(top)));

		col.addView(makeEyebrow("DONGHUA #1 TAHUN INI", "#C084FC", d));
		col.addView(makeTitle("Yang paling mencuri waktumu", 21f, d, 6));

		FrameLayout posterWrap = new FrameLayout(this);
		int pw = (int) (188 * d);
		int ph = (int) (256 * d);
		LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(pw, ph);
		pLp.topMargin = (int) (22 * d);
		posterWrap.setLayoutParams(pLp);
		GradientDrawable pBg = new GradientDrawable();
		pBg.setColor(Color.parseColor("#1E1B4B"));
		pBg.setCornerRadius(20 * d);
		pBg.setStroke((int) (2 * d), Color.parseColor("#66C084FC"));
		posterWrap.setBackground(pBg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) posterWrap.setClipToOutline(true);

		ImageView iv = new ImageView(this);
		iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
		if (!cover.isEmpty()) Glide.with(this).load(Uri.parse(cover)).into(iv);
		posterWrap.addView(iv, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		col.addView(posterWrap);

		TextView tvT = makeTitle(title, 22f, d, 18);
		tvT.setMaxLines(2);
		tvT.setEllipsize(TextUtils.TruncateAt.END);
		col.addView(tvT);

		col.addView(makeSub("Progres terakhir: " + epText, d, 6));
		return col;
	}

	// SLIDE 4: TOP 5
	private View buildTopFiveSlide() {
		float d = getResources().getDisplayMetrics().density;
		LinearLayout col = newCenteredSlide(d);
		col.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.CENTER_VERTICAL);
		col.addView(makeEyebrow("TOP 5 DONGHUA", "#FBBF24", d));
		col.addView(makeTitle("Daftar Paling Bersinar", 22f, d, 6));

		LinearLayout list = new LinearLayout(this);
		list.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lLp.topMargin = (int) (20 * d);
		list.setLayoutParams(lLp);

		int limit = Math.min(5, yearlyItems.size());
		String[] rankColors = {"#FBBF24", "#E2E8F0", "#F59E0B", "#94A3B8", "#94A3B8"};
		for (int i = 0; i < limit; i++) {
			HashMap<String, Object> it = yearlyItems.get(i);
			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			row.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
			LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			rlp.bottomMargin = (int) (9 * d);
			row.setLayoutParams(rlp);
			GradientDrawable rBg = new GradientDrawable();
			rBg.setColor(i == 0 ? Color.parseColor("#2DFBBF24") : Color.parseColor("#18FFFFFF"));
			rBg.setCornerRadius(14 * d);
			rBg.setStroke(Math.max(1, (int) d), i == 0 ? Color.parseColor("#66FBBF24") : Color.parseColor("#1AFFFFFF"));
			row.setBackground(rBg);

			TextView tvRank = new TextView(this);
			tvRank.setText("#" + (i + 1));
			tvRank.setTextColor(Color.parseColor(rankColors[i]));
			tvRank.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
			tvRank.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			tvRank.setWidth((int) (34 * d));
			row.addView(tvRank);

			ImageView iv = new ImageView(this);
			int iw = (int) (38 * d), ih = (int) (50 * d);
			LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(iw, ih);
			ilp.rightMargin = (int) (12 * d);
			iv.setLayoutParams(ilp);
			iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
			GradientDrawable iBg = new GradientDrawable();
			iBg.setColor(Color.parseColor("#1E293B"));
			iBg.setCornerRadius(8 * d);
			iv.setBackground(iBg);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) iv.setClipToOutline(true);
			String cov = pickBestImage(it);
			if (!cov.isEmpty()) Glide.with(this).load(Uri.parse(cov)).into(iv);
			row.addView(iv);

			LinearLayout meta = new LinearLayout(this);
			meta.setOrientation(LinearLayout.VERTICAL);
			meta.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			TextView tvN = new TextView(this);
			tvN.setText(str(it, "title", str(it, "slug", "-")));
			tvN.setTextColor(Color.WHITE);
			tvN.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			tvN.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			tvN.setMaxLines(1);
			tvN.setEllipsize(TextUtils.TruncateAt.END);
			meta.addView(tvN);

			TextView tvE = new TextView(this);
			tvE.setText("Episode " + Math.max(1L, extractEpisodeNum(it)));
			tvE.setTextColor(Color.parseColor("#CBD5E1"));
			tvE.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			meta.addView(tvE);

			row.addView(meta);
			list.addView(row);
		}
		col.addView(list);
		return col;
	}

	// SLIDE 5: GENRE & STATUS
	private View buildGenreStatusSlide() {
		float d = getResources().getDisplayMetrics().density;
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow("SELERA & PROGRES", "#34D399", d));
		col.addView(makeTitle("Genre & Status Tontonan", 22f, d, 6));

		LinearLayout barsBox = new LinearLayout(this);
		barsBox.setOrientation(LinearLayout.VERTICAL);
		barsBox.setPadding((int) (18 * d), (int) (18 * d), (int) (18 * d), (int) (18 * d));
		LinearLayout.LayoutParams bblp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		bblp.topMargin = (int) (22 * d);
		barsBox.setLayoutParams(bblp);
		GradientDrawable cardBg = new GradientDrawable();
		cardBg.setColor(Color.parseColor("#18FFFFFF"));
		cardBg.setCornerRadius(18 * d);
		cardBg.setStroke(Math.max(1, (int) d), Color.parseColor("#22FFFFFF"));
		barsBox.setBackground(cardBg);

		String[] barColors = {"#34D399", "#38BDF8", "#A78BFA", "#FBBF24"};
		if (!topGenres.isEmpty()) {
			int gLim = Math.min(4, topGenres.size());
			int maxG = Math.max(1, topGenres.get(0).getValue());
			for (int i = 0; i < gLim; i++) {
				Map.Entry<String, Integer> en = topGenres.get(i);
				barsBox.addView(buildProgressBarRow(en.getKey(), en.getValue() + " judul",
					en.getValue() / (float) maxG, barColors[i % barColors.length], d));
			}
		} else {
			float tot = Math.max(1, ongoingCount + completedCount);
			barsBox.addView(buildProgressBarRow("Sedang Tayang (Ongoing)", ongoingCount + " judul",
				ongoingCount / tot, "#38BDF8", d));
			barsBox.addView(buildProgressBarRow("Sudah Tamat", completedCount + " judul",
				completedCount / tot, "#34D399", d));
		}
		col.addView(barsBox);

		LinearLayout split = new LinearLayout(this);
		split.setOrientation(LinearLayout.HORIZONTAL);
		LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		slp.topMargin = (int) (14 * d);
		split.setLayoutParams(slp);
		split.addView(makeGlassStatCard(String.valueOf(ongoingCount), "Ongoing", "#38BDF8", d));
		split.addView(new View(this), new LinearLayout.LayoutParams((int) (10 * d), 1));
		split.addView(makeGlassStatCard(String.valueOf(completedCount), "Tamat", "#34D399", d));
		col.addView(split);
		return col;
	}

	private LinearLayout buildProgressBarRow(String label, String rightTxt, float pct, String colorHex, float d) {
		LinearLayout wrap = new LinearLayout(this);
		wrap.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		wlp.bottomMargin = (int) (14 * d);
		wrap.setLayoutParams(wlp);

		LinearLayout top = new LinearLayout(this);
		top.setOrientation(LinearLayout.HORIZONTAL);
		TextView tvL = new TextView(this);
		tvL.setText(label);
		tvL.setTextColor(Color.WHITE);
		tvL.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tvL.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvL.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView tvR = new TextView(this);
		tvR.setText(rightTxt);
		tvR.setTextColor(Color.parseColor("#94A3B8"));
		tvR.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		top.addView(tvL);
		top.addView(tvR);
		wrap.addView(top);

		FrameLayout track = new FrameLayout(this);
		LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (8 * d));
		tlp.topMargin = (int) (6 * d);
		track.setLayoutParams(tlp);
		GradientDrawable tb = new GradientDrawable();
		tb.setColor(Color.parseColor("#24FFFFFF"));
		tb.setCornerRadius(999f);
		track.setBackground(tb);

		final View fill = new View(this);
		GradientDrawable fb = new GradientDrawable();
		fb.setColor(Color.parseColor(colorHex));
		fb.setCornerRadius(999f);
		fill.setBackground(fb);
		fill.setPivotX(0f);
		fill.setScaleX(0f);
		track.addView(fill, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		final float target = Math.max(0.08f, Math.min(1f, pct));
		fill.animate().scaleX(target).setDuration(650L).setInterpolator(new DecelerateInterpolator()).start();
		wrap.addView(track);
		return wrap;
	}

	// SLIDE 6: PERSONA & PEAK MONTH
	private View buildPersonaSlide() {
		float d = getResources().getDisplayMetrics().density;
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow("PERSONA PENONTON", "#FB7185", d));
		col.addView(makeTitle(personaTitle, 34f, d, 10));
		col.addView(makeSub(personaDesc, d, 12));

		LinearLayout peakCard = new LinearLayout(this);
		peakCard.setOrientation(LinearLayout.VERTICAL);
		peakCard.setGravity(Gravity.CENTER);
		peakCard.setPadding((int) (22 * d), (int) (20 * d), (int) (22 * d), (int) (20 * d));
		LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		pLp.topMargin = (int) (28 * d);
		peakCard.setLayoutParams(pLp);
		GradientDrawable pBg = new GradientDrawable();
		pBg.setColor(Color.parseColor("#22FB7185"));
		pBg.setCornerRadius(18 * d);
		pBg.setStroke(Math.max(1, (int) d), Color.parseColor("#44FB7185"));
		peakCard.setBackground(pBg);

		TextView tvPL = new TextView(this);
		tvPL.setText("BULAN TERSIBUK");
		tvPL.setTextColor(Color.parseColor("#FDA4AF"));
		tvPL.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		tvPL.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) tvPL.setLetterSpacing(0.14f);
		peakCard.addView(tvPL);

		TextView tvPM = new TextView(this);
		tvPM.setText(peakMonthName);
		tvPM.setTextColor(Color.WHITE);
		tvPM.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f);
		tvPM.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		ml.topMargin = (int) (4 * d);
		peakCard.addView(tvPM, ml);

		TextView tvPC = new TextView(this);
		tvPC.setText(peakMonthCount + " donghua aktif ditonton di bulan ini");
		tvPC.setTextColor(Color.parseColor("#FFE4E6"));
		tvPC.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		cl.topMargin = (int) (4 * d);
		peakCard.addView(tvPC, cl);
		col.addView(peakCard);
		return col;
	}

	// SLIDE 7: SHAREABLE SUMMARY CARD
	private View buildSummaryCardSlide() {
		float d = getResources().getDisplayMetrics().density;
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow("RINGKASAN " + recapYear, "#60A5FA", d));

		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding((int) (20 * d), (int) (20 * d), (int) (20 * d), (int) (20 * d));
		LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		clp.topMargin = (int) (14 * d);
		card.setLayoutParams(clp);
		GradientDrawable cBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
			new int[]{Color.parseColor("#131D36"), Color.parseColor("#1E1B4B"), Color.parseColor("#0F172A")});
		cBg.setCornerRadius(24 * d);
		cBg.setStroke((int) (1.5f * d), Color.parseColor("#4460A5FA"));
		card.setBackground(cBg);

		LinearLayout topRow = new LinearLayout(this);
		topRow.setOrientation(LinearLayout.HORIZONTAL);
		topRow.setGravity(Gravity.CENTER_VERTICAL);

		if (!userPhoto.isEmpty()) {
			ImageView iv = new ImageView(this);
			int sz = (int) (44 * d);
			LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(sz, sz);
			ilp.rightMargin = (int) (12 * d);
			iv.setLayoutParams(ilp);
			Glide.with(this).load(Uri.parse(userPhoto)).circleCrop().into(iv);
			topRow.addView(iv);
		}
		LinearLayout uMeta = new LinearLayout(this);
		uMeta.setOrientation(LinearLayout.VERTICAL);
		uMeta.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView tvUN = new TextView(this);
		tvUN.setText(userName);
		tvUN.setTextColor(Color.WHITE);
		tvUN.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvUN.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		TextView tvUR = new TextView(this);
		tvUR.setText(rankBadge + " • " + personaTitle);
		tvUR.setTextColor(Color.parseColor("#93C5FD"));
		tvUR.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		uMeta.addView(tvUN);
		uMeta.addView(tvUR);
		topRow.addView(uMeta);
		card.addView(topRow);

		HashMap<String, Object> top = yearlyItems.get(0);
		LinearLayout heroRow = new LinearLayout(this);
		heroRow.setOrientation(LinearLayout.HORIZONTAL);
		heroRow.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		hlp.topMargin = (int) (18 * d);
		heroRow.setLayoutParams(hlp);

		ImageView ivTop = new ImageView(this);
		int tw = (int) (66 * d), th = (int) (90 * d);
		LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(tw, th);
		tlp.rightMargin = (int) (14 * d);
		ivTop.setLayoutParams(tlp);
		ivTop.setScaleType(ImageView.ScaleType.CENTER_CROP);
		GradientDrawable tb = new GradientDrawable();
		tb.setColor(Color.parseColor("#1E293B"));
		tb.setCornerRadius(12 * d);
		ivTop.setBackground(tb);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivTop.setClipToOutline(true);
		String cov = pickBestImage(top);
		if (!cov.isEmpty()) Glide.with(this).load(Uri.parse(cov)).into(ivTop);
		heroRow.addView(ivTop);

		LinearLayout tMeta = new LinearLayout(this);
		tMeta.setOrientation(LinearLayout.VERTICAL);
		tMeta.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView tvTL = new TextView(this);
		tvTL.setText("DONGHUA #1");
		tvTL.setTextColor(Color.parseColor("#FBBF24"));
		tvTL.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		tvTL.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		TextView tvTT = new TextView(this);
		tvTT.setText(str(top, "title", str(top, "slug", "-")));
		tvTT.setTextColor(Color.WHITE);
		tvTT.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvTT.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvTT.setMaxLines(2);
		tvTT.setEllipsize(TextUtils.TruncateAt.END);
		TextView tvTM = new TextView(this);
		tvTM.setText("Bulan tersibuk: " + peakMonthName);
		tvTM.setTextColor(Color.parseColor("#CBD5E1"));
		tvTM.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tMeta.addView(tvTL);
		tMeta.addView(tvTT);
		tMeta.addView(tvTM);
		heroRow.addView(tMeta);
		card.addView(heroRow);

		LinearLayout rowStats = new LinearLayout(this);
		rowStats.setOrientation(LinearLayout.HORIZONTAL);
		LinearLayout.LayoutParams rslp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		rslp.topMargin = (int) (18 * d);
		rowStats.setLayoutParams(rslp);
		rowStats.addView(makeGlassStatCard(String.valueOf(totalDonghua), "Donghua", "#60A5FA", d));
		rowStats.addView(new View(this), new LinearLayout.LayoutParams((int) (8 * d), 1));
		rowStats.addView(makeGlassStatCard(String.valueOf(totalEpisodes), "Episode", "#A78BFA", d));
		rowStats.addView(new View(this), new LinearLayout.LayoutParams((int) (8 * d), 1));
		rowStats.addView(makeGlassStatCard("~" + totalHours + "j", "Durasi", "#34D399", d));
		card.addView(rowStats);

		TextView tvWm = new TextView(this);
		tvWm.setText("DONGFLIX REKAP " + recapYear + " • dongflix.my.id");
		tvWm.setTextColor(Color.parseColor("#64748B"));
		tvWm.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		tvWm.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) tvWm.setLetterSpacing(0.12f);
		tvWm.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		wlp.topMargin = (int) (18 * d);
		card.addView(tvWm, wlp);

		col.addView(card);
		return col;
	}

	private void shareRecapSummary() {
		String topTitle = yearlyItems.isEmpty() ? "-" : str(yearlyItems.get(0), "title", str(yearlyItems.get(0), "slug", "-"));
		String msg = "Rekap Donghua " + recapYear + " — " + userName + "\n"
			+ "• Total: " + totalDonghua + " donghua (" + totalEpisodes + " episode, ~" + totalHours + " jam)\n"
			+ "• #1 Favorit: " + topTitle + "\n"
			+ "• Persona: " + personaTitle + " (" + rankBadge + ")\n"
			+ "• Bulan tersibuk: " + peakMonthName + "\n\n"
			+ "Nonton donghua gratis di https://dongflix.my.id";
		Intent send = new Intent(Intent.ACTION_SEND);
		send.setType("text/plain");
		send.putExtra(Intent.EXTRA_TEXT, msg);
		startActivity(Intent.createChooser(send, "Bagikan Rekap " + recapYear));
	}

	private String pickBestImage(HashMap<String, Object> m) {
		String[] keys = {"cover", "poster", "thumbnail", "banner"};
		for (String k : keys) {
			String v = str(m, k, "");
			if (!v.isEmpty()) {
				if (v.startsWith("http://")) v = v.replace("http://", "https://");
				return v;
			}
		}
		return "";
	}

	private long extractEpisodeNum(HashMap<String, Object> m) {
		String raw = str(m, "episode", "");
		String digits = raw.replaceAll("[^0-9]", "");
		if (!digits.isEmpty()) {
			try { return Long.parseLong(digits); } catch (Exception ignored) {}
		}
		return Math.max(1L, num(m.get("episodeNum")));
	}

	private String str(Map<String, Object> m, String key, String fallback) {
		if (m == null) return fallback;
		Object v = m.get(key);
		if (v == null) return fallback;
		String s = v.toString().trim();
		return s.isEmpty() ? fallback : s;
	}

	private long num(Object o) {
		if (o == null) return 0L;
		if (o instanceof Number) return ((Number) o).longValue();
		try { return Long.parseLong(o.toString().replaceAll("[^0-9]", "")); } catch (Exception e) { return 0L; }
	}

	@Override
	protected void onDestroy() {
		autoHandler.removeCallbacksAndMessages(null);
		super.onDestroy();
	}
}
