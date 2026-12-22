package com.dongflix;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.MediaPlayer;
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
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.GridLayout;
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
import java.util.Random;

public class RecapActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
	private static final int MIN_DONGHUA_REQUIRED = 30;
	private static final int MIN_EPISODES_REQUIRED = 100;
	private static final int TOTAL_SLIDES = 35;

	private FrameLayout rootFrame;
	private FrameLayout slideContainer;
	private View bgLayer;
	private AmbientEffectsView fxLayer;
	private LinearLayout progressRow;
	private LinearLayout navFooter;
	private TextView btnPrev, btnNext, tvCounter, btnSound;

	private final Handler uiHandler = new Handler(Looper.getMainLooper());
	private final ArrayList<View> progressFills = new ArrayList<>();
	private int currentSlide = 0;
	private float touchStartX = 0f;
	private boolean isUnlocked = false;
	private boolean isMuted = false;

	// Audio (Firebase sounds URL -> fallback pure ambient synth pad)
	private MediaPlayer bgPlayer;
	private volatile boolean synthRunning = false;
	private Thread synthThread;

	// User identity
	private int recapYear;
	private String userKey = "";
	private String userName = "Penonton";
	private String userPhoto = "";
	private int favCount = 0;

	// Aggregated stats
	private final ArrayList<HashMap<String, Object>> yearlyItems = new ArrayList<>();
	private final int[] monthBuckets = new int[12];
	private int totalDonghua = 0;
	private int totalEpisodes = 0;
	private int totalHours = 0;
	private float avgEpPerTitle = 0f;
	private int ongoingCount = 0;
	private int completedCount = 0;
	private int morningCount = 0, afternoonCount = 0, nightCount = 0;
	private int peakHour = 21;
	private int peakMonthIdx = 0;
	private int peakMonthCount = 0;
	private String peakMonthName = "-";
	private String latestActiveMonth = "-";
	private String personaTitle = "Penjaga Malam";
	private String personaDesc = "Dunia donghua terasa paling hidup saat kamu maraton di waktu favoritmu.";
	private String rankBadge = "Kultivator Sejati";
	private int loyalCount = 0;
	private HashMap<String, Object> firstWatchedItem;
	private HashMap<String, Object> lastWatchedItem;
	private HashMap<String, Object> surpriseItem;
	private final ArrayList<Map.Entry<String, Integer>> topGenres = new ArrayList<>();

	private static final String[] MONTH_NAMES = {
		"Januari", "Februari", "Maret", "April", "Mei", "Juni",
		"Juli", "Agustus", "September", "Oktober", "November", "Desember"
	};
	private static final String[] MONTH_SHORT = {
		"Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
	};

	private static final int[][] PALETTES = {
		{0xFF0A0F1F, 0xFF1E3A8A, 0xFF090D18}, // 0 deep sapphire
		{0xFF1A0B2E, 0xFF5B21B6, 0xFF090B14}, // 1 royal violet
		{0xFF04242B, 0xFF0E7490, 0xFF070C14}, // 2 cyber cyan
		{0xFF2B0A1A, 0xFF9D174D, 0xFF0B0710}, // 3 rose crimson
		{0xFF231606, 0xFF92400E, 0xFF0C0906}, // 4 molten gold
		{0xFF06261B, 0xFF047857, 0xFF06100C}, // 5 jade emerald
		{0xFF111827, 0xFF312E81, 0xFF030712}  // 6 midnight indigo
	};

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		requestWindowFeature(Window.FEATURE_NO_TITLE);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().setStatusBarColor(Color.parseColor("#05070D"));
			getWindow().setNavigationBarColor(Color.parseColor("#05070D"));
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
			showLockedScreen(0, 0, "Masuk ke akun dulu untuk membuka rekap tahunanmu.");
		} else {
			showLoadingState();
			loadRecapData();
		}
	}

	private void buildShell() {
		float d = getResources().getDisplayMetrics().density;
		rootFrame = new FrameLayout(this);
		rootFrame.setBackgroundColor(Color.parseColor("#05070D"));

		bgLayer = new View(this);
		rootFrame.addView(bgLayer, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		fxLayer = new AmbientEffectsView(this);
		rootFrame.addView(fxLayer, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		slideContainer = new FrameLayout(this);
		rootFrame.addView(slideContainer, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		slideContainer.setOnTouchListener(new View.OnTouchListener() {
			@Override public boolean onTouch(View v, MotionEvent ev) {
				if (!isUnlocked) return false;
				if (ev.getAction() == MotionEvent.ACTION_DOWN) {
					touchStartX = ev.getX();
					return true;
				} else if (ev.getAction() == MotionEvent.ACTION_UP) {
					float dx = ev.getX() - touchStartX;
					if (Math.abs(dx) > 50 * d) {
						goToSlide(dx < 0 ? currentSlide + 1 : currentSlide - 1);
					} else {
						goToSlide(ev.getX() > v.getWidth() * 0.42f ? currentSlide + 1 : currentSlide - 1);
					}
					return true;
				}
				return false;
			}
		});

		// Top story bar (35 ultra-sleek segments) + badges
		LinearLayout topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.VERTICAL);
		topBar.setPadding((int) (14 * d), (int) (14 * d), (int) (14 * d), (int) (8 * d));

		progressRow = new LinearLayout(this);
		progressRow.setOrientation(LinearLayout.HORIZONTAL);
		progressRow.setVisibility(View.GONE);
		for (int i = 0; i < TOTAL_SLIDES; i++) {
			FrameLayout seg = new FrameLayout(this);
			LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, (int) (2.5f * d), 1f);
			if (i < TOTAL_SLIDES - 1) slp.rightMargin = Math.max(1, (int) (1.8f * d));
			seg.setLayoutParams(slp);
			seg.setBackgroundColor(Color.parseColor("#33FFFFFF"));
			View fill = new View(this);
			fill.setBackgroundColor(Color.WHITE);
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
		tvBadge.setText("WRAPPED " + recapYear);
		tvBadge.setTextColor(Color.WHITE);
		tvBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		tvBadge.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) tvBadge.setLetterSpacing(0.14f);
		tvBadge.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
		GradientDrawable bBg = new GradientDrawable();
		bBg.setColor(Color.parseColor("#2AFFFFFF"));
		bBg.setCornerRadius(999f);
		bBg.setStroke(Math.max(1, (int) d), Color.parseColor("#38FFFFFF"));
		tvBadge.setBackground(bBg);
		hdrRow.addView(tvBadge);

		View sp = new View(this);
		sp.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
		hdrRow.addView(sp);

		btnSound = new TextView(this);
		btnSound.setText("♫");
		btnSound.setTextColor(Color.WHITE);
		btnSound.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		btnSound.setGravity(Gravity.CENTER);
		int bSz = (int) (36 * d);
		GradientDrawable sBg = new GradientDrawable();
		sBg.setShape(GradientDrawable.OVAL);
		sBg.setColor(Color.parseColor("#2EFFFFFF"));
		btnSound.setBackground(sBg);
		LinearLayout.LayoutParams sndLp = new LinearLayout.LayoutParams(bSz, bSz);
		sndLp.rightMargin = (int) (10 * d);
		btnSound.setLayoutParams(sndLp);
		btnSound.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { toggleAudioMute(); }
		});
		hdrRow.addView(btnSound);

		TextView btnClose = new TextView(this);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.WHITE);
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		btnClose.setGravity(Gravity.CENTER);
		GradientDrawable cBg = new GradientDrawable();
		cBg.setShape(GradientDrawable.OVAL);
		cBg.setColor(Color.parseColor("#2EFFFFFF"));
		btnClose.setBackground(cBg);
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finish(); }
		});
		hdrRow.addView(btnClose, new LinearLayout.LayoutParams(bSz, bSz));
		topBar.addView(hdrRow);

		rootFrame.addView(topBar, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

		// Bottom navigation pills
		navFooter = new LinearLayout(this);
		navFooter.setOrientation(LinearLayout.HORIZONTAL);
		navFooter.setGravity(Gravity.CENTER_VERTICAL);
		navFooter.setPadding((int) (20 * d), (int) (12 * d), (int) (20 * d), (int) (26 * d));
		navFooter.setVisibility(View.GONE);

		btnPrev = makePill("Kembali", false, d);
		btnPrev.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { goToSlide(currentSlide - 1); }
		});
		navFooter.addView(btnPrev);

		tvCounter = new TextView(this);
		tvCounter.setTextColor(Color.parseColor("#E2E8F0"));
		tvCounter.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvCounter.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvCounter.setGravity(Gravity.CENTER);
		tvCounter.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		navFooter.addView(tvCounter);

		btnNext = makePill("Lanjut", true, d);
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
		applyPalette(0);
	}

	private void applyPalette(int idx) {
		int[] pal = PALETTES[Math.abs(idx) % PALETTES.length];
		bgLayer.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, pal));
		if (fxLayer != null) fxLayer.setAccentColor(pal[1]);
	}

	private TextView makePill(String text, boolean primary, float d) {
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
			tv.setTextColor(Color.parseColor("#0A0F1F"));
		} else {
			bg.setColor(Color.parseColor("#2AFFFFFF"));
			bg.setStroke(Math.max(1, (int) d), Color.parseColor("#3DFFFFFF"));
			tv.setTextColor(Color.WHITE);
		}
		tv.setBackground(bg);
		return tv;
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
		tv.setText("Meracik 35 momen terbaikmu...");
		tv.setTextColor(Color.WHITE);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tv.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		float d = getResources().getDisplayMetrics().density;
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.topMargin = (int) (16 * d);
		box.addView(tv, lp);
		slideContainer.addView(box, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
	}

	private void showLockedScreen(int donghuaCount, int epCount, String customMsg) {
		isUnlocked = false;
		progressRow.setVisibility(View.GONE);
		navFooter.setVisibility(View.GONE);
		btnSound.setVisibility(View.GONE);
		slideContainer.removeAllViews();
		applyPalette(1);

		float d = getResources().getDisplayMetrics().density;
		LinearLayout box = new LinearLayout(this);
		box.setOrientation(LinearLayout.VERTICAL);
		box.setGravity(Gravity.CENTER);
		box.setPadding((int) (26 * d), (int) (40 * d), (int) (26 * d), (int) (40 * d));

		box.addView(makeEyebrow("DONGFLIX WRAPPED " + recapYear, "#A78BFA"));
		TextView tvTitle = makeTitle("Rekap Tahunan Terkunci", 26f, d, 10);
		box.addView(tvTitle);

		TextView tvSub = makeSub(customMsg != null ? customMsg
			: "Tonton minimal " + MIN_DONGHUA_REQUIRED + " donghua dan " + MIN_EPISODES_REQUIRED
				+ " episode untuk membuka 35 slide rekap mewahmu!", d, 8);
		box.addView(tvSub);

		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding((int) (18 * d), (int) (18 * d), (int) (18 * d), (int) (18 * d));
		LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		clp.topMargin = (int) (24 * d);
		card.setLayoutParams(clp);
		GradientDrawable cBg = new GradientDrawable();
		cBg.setColor(Color.parseColor("#22FFFFFF"));
		cBg.setCornerRadius(20 * d);
		cBg.setStroke(Math.max(1, (int) d), Color.parseColor("#33FFFFFF"));
		card.setBackground(cBg);

		card.addView(makeBarRow("Donghua Ditonton", donghuaCount + " / " + MIN_DONGHUA_REQUIRED,
			donghuaCount / (float) MIN_DONGHUA_REQUIRED, "#60A5FA", d));
		card.addView(makeBarRow("Total Episode", epCount + " / " + MIN_EPISODES_REQUIRED,
			epCount / (float) MIN_EPISODES_REQUIRED, "#C084FC", d));
		box.addView(card);

		TextView btnBack = makePill("Kembali Nonton", true, d);
		LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		blp.topMargin = (int) (26 * d);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finish(); }
		});
		box.addView(btnBack, blp);

		slideContainer.addView(box, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		animatePopIn(box);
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
				int[] hourBuckets = new int[24];
				HashMap<String, Integer> genreCounts = new HashMap<>();
				ongoingCount = 0;
				completedCount = 0;
				morningCount = 0;
				afternoonCount = 0;
				nightCount = 0;
				for (int i = 0; i < 12; i++) monthBuckets[i] = 0;

				long earliestTs = Long.MAX_VALUE;
				long latestTs = -1L;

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
							if (ts < earliestTs) { earliestTs = ts; firstWatchedItem = m; }
							if (ts > latestTs) { latestTs = ts; lastWatchedItem = m; }
							Calendar cal = Calendar.getInstance();
							cal.setTimeInMillis(ts);
							monthBuckets[cal.get(Calendar.MONTH)]++;
							int hr = cal.get(Calendar.HOUR_OF_DAY);
							hourBuckets[hr]++;
							if (hr >= 5 && hr < 12) morningCount++;
							else if (hr >= 12 && hr < 19) afternoonCount++;
							else nightCount++;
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
						long pA = extractEp(a);
						long pB = extractEp(b);
						if (pB != pA) return Long.compare(pB, pA);
						return Long.compare(num(b.get("updatedAt")), num(a.get("updatedAt")));
					}
				});

				totalDonghua = yearlyItems.size();
				totalEpisodes = 0;
				loyalCount = 0;
				for (HashMap<String, Object> it : yearlyItems) {
					int ep = (int) Math.max(1L, extractEp(it));
					totalEpisodes += ep;
					if (ep >= 10) loyalCount++;
				}

				if (totalDonghua < MIN_DONGHUA_REQUIRED || totalEpisodes < MIN_EPISODES_REQUIRED) {
					showLockedScreen(totalDonghua, totalEpisodes, null);
					return;
				}

				totalHours = Math.max(1, Math.round(totalEpisodes * 20f / 60f));
				avgEpPerTitle = totalEpisodes / (float) Math.max(1, totalDonghua);

				peakMonthIdx = 0;
				peakMonthCount = -1;
				for (int i = 0; i < 12; i++) {
					if (monthBuckets[i] > peakMonthCount) {
						peakMonthCount = monthBuckets[i];
						peakMonthIdx = i;
					}
				}
				peakMonthName = peakMonthCount > 0 ? MONTH_NAMES[peakMonthIdx] : MONTH_NAMES[Calendar.getInstance().get(Calendar.MONTH)];
				peakMonthCount = Math.max(1, peakMonthCount);

				int lastActiveIdx = Calendar.getInstance().get(Calendar.MONTH);
				for (int i = 11; i >= 0; i--) {
					if (monthBuckets[i] > 0) { lastActiveIdx = i; break; }
				}
				latestActiveMonth = MONTH_NAMES[lastActiveIdx];

				int bestHr = 21, bestHrCnt = -1;
				for (int h = 0; h < 24; h++) {
					if (hourBuckets[h] > bestHrCnt) { bestHrCnt = hourBuckets[h]; bestHr = h; }
				}
				peakHour = bestHr;

				if (nightCount >= morningCount && nightCount >= afternoonCount) {
					personaTitle = "Penjaga Malam";
					personaDesc = "Saat malam mulai sunyi, layar Dongflix justru menyala paling terang. Kamu sejatinya penjelajah kultivasi tengah malam.";
				} else if (morningCount >= afternoonCount) {
					personaTitle = "Kultivator Pagi";
					personaDesc = "Energi pagi + episode terbaru adalah kombo terbaikmu. Selalu update lebih awal dibanding yang lain.";
				} else {
					personaTitle = "Maraton Siang & Sore";
					personaDesc = "Santai namun konsisten. Siang hingga sore jadi panggung terbaikmu menyelesaikan episode demi episode.";
				}

				if (totalEpisodes >= 500) rankBadge = "Kaisar Langit Abadi";
				else if (totalEpisodes >= 300) rankBadge = "Grandmaster Donghua";
				else if (totalEpisodes >= 180) rankBadge = "Tetua Kultivasi";
				else rankBadge = "Penonton Elite";

				topGenres.clear();
				topGenres.addAll(genreCounts.entrySet());
				Collections.sort(topGenres, new Comparator<Map.Entry<String, Integer>>() {
					@Override public int compare(Map.Entry<String, Integer> a, Map.Entry<String, Integer> b) {
						return Integer.compare(b.getValue(), a.getValue());
					}
				});

				if (firstWatchedItem == null) firstWatchedItem = yearlyItems.get(yearlyItems.size() - 1);
				if (lastWatchedItem == null) lastWatchedItem = yearlyItems.get(0);
				int randIdx = Math.min(yearlyItems.size() - 1, 5 + new Random().nextInt(Math.max(1, Math.min(10, yearlyItems.size() - 5))));
				surpriseItem = yearlyItems.get(randIdx);

				isUnlocked = true;
				progressRow.setVisibility(View.VISIBLE);
				navFooter.setVisibility(View.VISIBLE);
				btnSound.setVisibility(View.VISIBLE);
				startBackgroundMusic();
				goToSlide(0);
			}

			@Override public void onCancelled(@NonNull DatabaseError error) {
				if (!isFinishing() && !isDestroyed()) {
					showLockedScreen(0, 0, "Gagal memuat data rekap. Coba lagi nanti.");
				}
			}
		});
	}

	// ---- AUDIO ENGINE (Firebase sounds URL -> fallback lush ambient synth pad) ----
	private void startBackgroundMusic() {
		if (isMuted) return;
		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("sounds").limitToFirst(1)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snap) {
					String url = "";
					for (DataSnapshot c : snap.getChildren()) {
						Object u = c.child("url").getValue();
						if (u != null && u.toString().startsWith("http")) { url = u.toString().trim(); break; }
					}
					if (!url.isEmpty() && !isFinishing() && !isDestroyed() && !isMuted) {
						try {
							bgPlayer = new MediaPlayer();
							bgPlayer.setAudioAttributes(new AudioAttributes.Builder()
								.setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
								.setUsage(AudioAttributes.USAGE_MEDIA).build());
							bgPlayer.setDataSource(url);
							bgPlayer.setLooping(true);
							bgPlayer.setVolume(0.45f, 0.45f);
							bgPlayer.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
								@Override public void onPrepared(MediaPlayer mp) {
									if (!isMuted && !isFinishing() && !isDestroyed()) mp.start();
								}
							});
							bgPlayer.setOnErrorListener(new MediaPlayer.OnErrorListener() {
								@Override public boolean onError(MediaPlayer mp, int what, int extra) {
									startAmbientSynth();
									return true;
								}
							});
							bgPlayer.prepareAsync();
							return;
						} catch (Exception ignored) {}
					}
					startAmbientSynth();
				}
				@Override public void onCancelled(@NonNull DatabaseError error) { startAmbientSynth(); }
			});
	}

	private void startAmbientSynth() {
		if (synthRunning || isMuted) return;
		synthRunning = true;
		synthThread = new Thread(new Runnable() {
			@Override public void run() {
				int sr = 22050;
				int bufSz = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
				AudioTrack track = null;
				try {
					track = new AudioTrack(AudioManager.STREAM_MUSIC, sr,
						AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
						Math.max(bufSz, 4096), AudioTrack.MODE_STREAM);
					track.play();
					short[] buf = new short[1024];
					// Cinematic pentatonic chord progression (Am9 -> Fmaj7 -> Cmaj9 -> Em7)
					double[][] chords = {
						{220.0, 261.63, 329.63, 392.0},
						{174.61, 220.0, 261.63, 329.63},
						{130.81, 196.0, 246.94, 293.66},
						{164.81, 196.0, 246.94, 293.66}
					};
					long sample = 0;
					while (synthRunning && !isFinishing() && !isDestroyed()) {
						int chordIdx = (int) ((sample / (sr * 4L)) % chords.length);
						double[] ch = chords[chordIdx];
						for (int i = 0; i < buf.length; i++) {
							double t = (sample + i) / (double) sr;
							double lfo = 0.65 + 0.35 * Math.sin(2.0 * Math.PI * 0.22 * t);
							double v = 0.0;
							for (double f : ch) v += Math.sin(2.0 * Math.PI * f * t) + 0.25 * Math.sin(2.0 * Math.PI * f * 0.5 * t);
							v = (v / (ch.length * 1.4)) * lfo * (isMuted ? 0.0 : 0.22);
							buf[i] = (short) Math.max(-32767, Math.min(32767, v * 32767));
						}
						track.write(buf, 0, buf.length);
						sample += buf.length;
					}
				} catch (Exception ignored) {
				} finally {
					synthRunning = false;
					if (track != null) { try { track.stop(); track.release(); } catch (Exception ignored) {} }
				}
			}
		});
		synthThread.start();
	}

	private void toggleAudioMute() {
		isMuted = !isMuted;
		btnSound.setText(isMuted ? "🔇" : "♫");
		btnSound.setAlpha(isMuted ? 0.6f : 1f);
		if (bgPlayer != null) {
			try { bgPlayer.setVolume(isMuted ? 0f : 0.45f, isMuted ? 0f : 0.45f); } catch (Exception ignored) {}
		} else if (!isMuted) {
			startAmbientSynth();
		}
	}

	private void releaseAudio() {
		synthRunning = false;
		if (bgPlayer != null) {
			try { bgPlayer.stop(); bgPlayer.release(); } catch (Exception ignored) {}
			bgPlayer = null;
		}
	}

	// ---- 35-SLIDE ROUTER ----
	private void goToSlide(int idx) {
		if (!isUnlocked) return;
		if (idx < 0) idx = 0;
		if (idx >= TOTAL_SLIDES) idx = TOTAL_SLIDES - 1;
		currentSlide = idx;

		for (int i = 0; i < progressFills.size(); i++) {
			View fill = progressFills.get(i);
			fill.animate().cancel();
			if (i < currentSlide) fill.setScaleX(1f);
			else if (i == currentSlide) {
				fill.setScaleX(0f);
				fill.animate().scaleX(1f).setDuration(4200L).setInterpolator(new LinearInterpolator()).start();
			} else fill.setScaleX(0f);
		}

		btnPrev.setAlpha(currentSlide == 0 ? 0.35f : 1f);
		btnPrev.setEnabled(currentSlide > 0);
		tvCounter.setText((currentSlide + 1) + " / " + TOTAL_SLIDES);
		btnNext.setText(currentSlide == TOTAL_SLIDES - 1 ? "Bagikan" : "Lanjut");
		applyPalette(currentSlide);

		View v = buildSlideView(currentSlide);
		slideContainer.removeAllViews();
		slideContainer.addView(v, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		animatePopIn(v);
	}

	private View buildSlideView(int s) {
		float d = getResources().getDisplayMetrics().density;
		switch (s) {
			case 0: return buildIntroSlide(d);
			case 1: return buildKineticQuoteSlide("PROLOG " + recapYear, "365 Hari.\nRibuan Momen.\nSatu Semesta.", "Semua kisah kultivasi, tawa, dan pertarungan yang kamu lalui tersimpan di sini.", "#93C5FD", d);
			case 2: return buildBigCounterSlide("KOLEKSI TONTONAN", totalDonghua, "", "Judul Donghua Berbeda", "Impresif! Kamu jauh melampaui penonton biasa.", "#60A5FA", d);
			case 3: return buildBigCounterSlide("MARATON SEJATI", totalEpisodes, "", "Episode Ditonton", "Lebih dari seratus perjalanan epik berhasil kamu selami.", "#C084FC", d);
			case 4: return buildBigCounterSlide("ESTIMASI DURASI", totalHours, " jam", "Waktu di Dunia Donghua", "Setara " + Math.max(1, totalHours / 24) + " hari penuh tanpa berhenti!", "#38BDF8", d);
			case 5: return buildBigStatSlide("RATA-RATA KONSISTENSI", String.format(Locale.US, "%.1f", avgEpPerTitle), "Episode per judul donghua yang kamu tonton tahun ini.", "#34D399", d);
			case 6: return buildRankBadgeSlide(d);
			case 7: return buildBigStatSlide("BULAN TERSIBUK", peakMonthName, peakMonthCount + " donghua aktif menghiasi layar kamu di bulan ini.", "#FBBF24", d);
			case 8: return buildMonthlyChartSlide(d);
			case 9: return buildBigStatSlide("AKHIR PERJALANAN", latestActiveMonth, "Bulan terakhir kamu masih setia membuka Dongflix tahun ini.", "#FB7185", d);
			case 10: return buildTimeBreakdownSlide(d);
			case 11: return buildBigStatSlide("JAM EMAS MENONTON", String.format(Locale.US, "%02d.00", peakHour), "Jam favoritmu ketika jari paling sering menekan tombol Play.", "#A78BFA", d);
			case 12: return buildKineticQuoteSlide("BABAK BERIKUTNYA", "Satu Judul\nTak Tergantikan", "Dari semua donghua yang kamu tonton, ada satu yang paling bersinar...", "#FBBF24", d);
			case 13: return buildSpotlightSlide(0, "DONGHUA #1 TAHUN INI", "#FBBF24", d);
			case 14: return buildSpotlightSlide(1, "DONGHUA #2", "#E2E8F0", d);
			case 15: return buildSpotlightSlide(2, "DONGHUA #3", "#F59E0B", d);
			case 16: return buildSpotlightSlide(3, "DONGHUA #4", "#34D399", d);
			case 17: return buildSpotlightSlide(4, "DONGHUA #5", "#60A5FA", d);
			case 18: return buildRankListSlide("PODIUM TOP 5", 0, 5, "#FBBF24", d);
			case 19: return buildRankListSlide("PERINGKAT 6 – 10", 5, 10, "#38BDF8", d);
			case 20: return buildRankListSlide("PERINGKAT 11 – 15", 10, 15, "#C084FC", d);
			case 21: return buildCollageSlide(d);
			case 22: return buildBigStatSlide("SELERA UTAMA", topGenres.isEmpty() ? "Aksi & Kultivasi" : topGenres.get(0).getKey(),
				"Nuansa yang paling sering menemani perjalanan menontonmu.", "#34D399", d);
			case 23: return buildGenreChartSlide(d);
			case 24: return buildOngoingVsCompletedSlide(d);
			case 25: return buildBigCounterSlide("TINGKAT LOYALITAS", loyalCount, "", "Judul 10+ Episode", "Kamu bukan tipe penonton yang gampang menyerah di tengah jalan.", "#FB7185", d);
			case 26: return buildBigCounterSlide("KOLEKSI PRIBADI", favCount, "", "Donghua Tersimpan", "Daftar khusus yang selalu siap kamu putar kembali kapan saja.", "#38BDF8", d);
			case 27: return buildCustomItemSpotlight(firstWatchedItem, "LANGKAH PERTAMA", "Judul yang membuka petualanganmu di tahun ini.", "#60A5FA", d);
			case 28: return buildCustomItemSpotlight(lastWatchedItem, "EPISODE TERAKHIR", "Donghua paling baru yang singgah di layar kamu.", "#F472B6", d);
			case 29: return buildCustomItemSpotlight(surpriseItem, "PERMATA TERSEMBUNYI", "Judul spesial dari koleksimu yang layak kamu kenang lagi.", "#FBBF24", d);
			case 30: return buildKineticQuoteSlide("PERSONA PENONTON", personaTitle, personaDesc, "#FB7185", d);
			case 31: return buildTraitsSlide(d);
			case 32: return buildMilestonesSlide(d);
			case 33: return buildKineticQuoteSlide("TERIMA KASIH", "Sampai Jumpa\ndi Tahun Berikutnya", "Terima kasih sudah menjadi bagian dari keluarga besar Dongflix, " + userName + ".", "#93C5FD", d);
			default: return buildSummaryCardSlide(d);
		}
	}

	private void animatePopIn(View v) {
		v.setAlpha(0f);
		v.setScaleX(0.94f);
		v.setScaleY(0.94f);
		v.setTranslationY(32f);
		AnimatorSet set = new AnimatorSet();
		set.playTogether(
			ObjectAnimator.ofFloat(v, "alpha", 0f, 1f),
			ObjectAnimator.ofFloat(v, "scaleX", 0.94f, 1f),
			ObjectAnimator.ofFloat(v, "scaleY", 0.94f, 1f),
			ObjectAnimator.ofFloat(v, "translationY", 32f, 0f)
		);
		set.setDuration(480L);
		set.setInterpolator(new OvershootInterpolator(0.8f));
		set.start();
	}

	private LinearLayout newCenteredSlide(float d) {
		LinearLayout col = new LinearLayout(this);
		col.setOrientation(LinearLayout.VERTICAL);
		col.setGravity(Gravity.CENTER);
		col.setPadding((int) (24 * d), (int) (82 * d), (int) (24 * d), (int) (96 * d));
		return col;
	}

	private TextView makeEyebrow(String text, String colorHex) {
		TextView tv = new TextView(this);
		tv.setText(text.toUpperCase(Locale.US));
		tv.setTextColor(Color.parseColor(colorHex));
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tv.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) tv.setLetterSpacing(0.18f);
		tv.setGravity(Gravity.CENTER);
		return tv;
	}

	private TextView makeTitle(String text, float sp, float d, int topDp) {
		TextView tv = new TextView(this);
		tv.setText(text);
		tv.setTextColor(Color.WHITE);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
		tv.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tv.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.topMargin = (int) (topDp * d);
		tv.setLayoutParams(lp);
		return tv;
	}

	private TextView makeSub(String text, float d, int topDp) {
		TextView tv = new TextView(this);
		tv.setText(text);
		tv.setTextColor(Color.parseColor("#E2E8F0"));
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tv.setLineSpacing(3 * d, 1.15f);
		tv.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.topMargin = (int) (topDp * d);
		tv.setLayoutParams(lp);
		return tv;
	}

	private LinearLayout makeBarRow(String label, String rightTxt, float pct, String colorHex, float d) {
		LinearLayout w = new LinearLayout(this);
		w.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		wlp.bottomMargin = (int) (14 * d);
		w.setLayoutParams(wlp);

		LinearLayout top = new LinearLayout(this);
		TextView l = new TextView(this);
		l.setText(label);
		l.setTextColor(Color.WHITE);
		l.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		l.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		l.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView r = new TextView(this);
		r.setText(rightTxt);
		r.setTextColor(Color.parseColor("#CBD5E1"));
		r.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		top.addView(l);
		top.addView(r);
		w.addView(top);

		FrameLayout track = new FrameLayout(this);
		LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (9 * d));
		tlp.topMargin = (int) (6 * d);
		track.setLayoutParams(tlp);
		GradientDrawable tb = new GradientDrawable();
		tb.setColor(Color.parseColor("#2AFFFFFF"));
		tb.setCornerRadius(999f);
		track.setBackground(tb);

		View fill = new View(this);
		GradientDrawable fb = new GradientDrawable();
		fb.setColor(Color.parseColor(colorHex));
		fb.setCornerRadius(999f);
		fill.setBackground(fb);
		fill.setPivotX(0f);
		fill.setScaleX(0f);
		track.addView(fill, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		fill.animate().scaleX(Math.max(0.05f, Math.min(1f, pct)))
			.setDuration(750L).setInterpolator(new DecelerateInterpolator()).start();
		w.addView(track);
		return w;
	}

	private LinearLayout makeGlassBox(String val, String label, String hex, float d) {
		LinearLayout c = new LinearLayout(this);
		c.setOrientation(LinearLayout.VERTICAL);
		c.setGravity(Gravity.CENTER);
		c.setPadding((int) (10 * d), (int) (14 * d), (int) (10 * d), (int) (14 * d));
		c.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#22FFFFFF"));
		bg.setCornerRadius(16 * d);
		bg.setStroke(Math.max(1, (int) d), Color.parseColor("#33FFFFFF"));
		c.setBackground(bg);

		TextView tvV = new TextView(this);
		tvV.setText(val);
		tvV.setTextColor(Color.parseColor(hex));
		tvV.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		tvV.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		c.addView(tvV);

		TextView tvL = new TextView(this);
		tvL.setText(label);
		tvL.setTextColor(Color.parseColor("#E2E8F0"));
		tvL.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.topMargin = (int) (3 * d);
		c.addView(tvL, lp);
		return c;
	}

	// ---- SLIDE BUILDERS ----
	private View buildIntroSlide(float d) {
		LinearLayout col = newCenteredSlide(d);
		if (!userPhoto.isEmpty()) {
			FrameLayout ring = new FrameLayout(this);
			int sz = (int) (96 * d);
			GradientDrawable rBg = new GradientDrawable();
			rBg.setShape(GradientDrawable.OVAL);
			rBg.setStroke((int) (3 * d), Color.parseColor("#60A5FA"));
			ring.setBackground(rBg);
			ring.setPadding((int) (5 * d), (int) (5 * d), (int) (5 * d), (int) (5 * d));
			ImageView iv = new ImageView(this);
			Glide.with(this).load(Uri.parse(userPhoto)).circleCrop().into(iv);
			ring.addView(iv, new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(sz, sz);
			rlp.bottomMargin = (int) (20 * d);
			col.addView(ring, rlp);
			ObjectAnimator.ofFloat(ring, "rotation", 0f, 360f).setDuration(14000L).start();
		}
		col.addView(makeEyebrow("DONGFLIX WRAPPED", "#93C5FD"));
		TextView yr = makeTitle(String.valueOf(recapYear), 76f, d, 0);
		yr.setTextColor(Color.WHITE);
		col.addView(yr);
		col.addView(makeTitle("Halo, " + userName, 24f, d, 4));
		col.addView(makeSub("35 momen eksklusif dari perjalanan donghua kamu siap diputar.\nPakai headset untuk nuansa musik terbaik.", d, 12));
		return col;
	}

	private View buildKineticQuoteSlide(String eye, String big, String sub, String hex, float d) {
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow(eye, hex));
		col.addView(makeTitle(big, 36f, d, 12));
		col.addView(makeSub(sub, d, 14));
		return col;
	}

	private View buildBigCounterSlide(String eye, int targetVal, final String suffix, String label, String sub, String hex, float d) {
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow(eye, hex));
		final TextView tvNum = makeTitle("0" + suffix, 72f, d, 14);
		tvNum.setTextColor(Color.parseColor(hex));
		col.addView(tvNum);
		ValueAnimator va = ValueAnimator.ofInt(0, targetVal);
		va.setDuration(900L);
		va.setInterpolator(new DecelerateInterpolator());
		va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
			@Override public void onAnimationUpdate(ValueAnimator a) {
				tvNum.setText(a.getAnimatedValue() + suffix);
			}
		});
		va.start();
		col.addView(makeTitle(label, 20f, d, 2));
		col.addView(makeSub(sub, d, 10));
		return col;
	}

	private View buildBigStatSlide(String eye, String big, String sub, String hex, float d) {
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow(eye, hex));
		TextView t = makeTitle(big, 48f, d, 14);
		t.setTextColor(Color.parseColor(hex));
		col.addView(t);
		col.addView(makeSub(sub, d, 14));
		return col;
	}

	private View buildRankBadgeSlide(float d) {
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow("GELAR KULTIVASI", "#FBBF24"));
		FrameLayout emblem = new FrameLayout(this);
		int sz = (int) (136 * d);
		LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(sz, sz);
		elp.topMargin = (int) (22 * d);
		emblem.setLayoutParams(elp);
		GradientDrawable eBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
			new int[]{Color.parseColor("#F59E0B"), Color.parseColor("#7C3AED")});
		eBg.setShape(GradientDrawable.OVAL);
		eBg.setStroke((int) (3 * d), Color.WHITE);
		emblem.setBackground(eBg);
		TextView tvLv = new TextView(this);
		tvLv.setText("★");
		tvLv.setTextColor(Color.WHITE);
		tvLv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 54f);
		tvLv.setGravity(Gravity.CENTER);
		emblem.addView(tvLv, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		col.addView(emblem);
		ObjectAnimator.ofFloat(emblem, "scaleX", 0.92f, 1.06f, 1f).setDuration(900L).start();
		ObjectAnimator.ofFloat(emblem, "scaleY", 0.92f, 1.06f, 1f).setDuration(900L).start();
		col.addView(makeTitle(rankBadge, 28f, d, 22));
		col.addView(makeSub(totalDonghua + " judul & " + totalEpisodes + " episode mengantarkanmu ke puncak peringkat ini.", d, 10));
		return col;
	}

	private View buildMonthlyChartSlide(float d) {
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow("RITME 12 BULAN", "#FBBF24"));
		col.addView(makeTitle("Jejak Nonton Sepanjang Tahun", 21f, d, 6));
		LinearLayout chart = new LinearLayout(this);
		chart.setOrientation(LinearLayout.HORIZONTAL);
		chart.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
		LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (180 * d));
		clp.topMargin = (int) (26 * d);
		chart.setLayoutParams(clp);
		int maxM = Math.max(1, peakMonthCount);
		for (int i = 0; i < 12; i++) {
			LinearLayout barCol = new LinearLayout(this);
			barCol.setOrientation(LinearLayout.VERTICAL);
			barCol.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
			barCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
			View bar = new View(this);
			int hPx = (int) ((130 * d) * Math.max(0.08f, monthBuckets[i] / (float) maxM));
			GradientDrawable bBg = new GradientDrawable();
			bBg.setCornerRadius(999f);
			bBg.setColor(i == peakMonthIdx ? Color.parseColor("#FBBF24") : Color.parseColor("#55FFFFFF"));
			bar.setBackground(bBg);
			bar.setPivotY(hPx);
			bar.setScaleY(0f);
			barCol.addView(bar, new LinearLayout.LayoutParams((int) (12 * d), hPx));
			bar.animate().scaleY(1f).setStartDelay(i * 40L).setDuration(550L)
				.setInterpolator(new DecelerateInterpolator()).start();

			TextView mLbl = new TextView(this);
			mLbl.setText(MONTH_SHORT[i].substring(0, 1));
			mLbl.setTextColor(i == peakMonthIdx ? Color.parseColor("#FBBF24") : Color.parseColor("#94A3B8"));
			mLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
			mLbl.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			ml.topMargin = (int) (6 * d);
			barCol.addView(mLbl, ml);
			chart.addView(barCol);
		}
		col.addView(chart);
		col.addView(makeSub("Puncak aktivitasmu terjadi pada bulan " + peakMonthName + ".", d, 16));
		return col;
	}

	private View buildTimeBreakdownSlide(float d) {
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow("WAKTU FAVORIT", "#A78BFA"));
		col.addView(makeTitle("Kapan Kamu Paling Aktif?", 22f, d, 6));
		float tot = Math.max(1f, morningCount + afternoonCount + nightCount);
		LinearLayout box = new LinearLayout(this);
		box.setOrientation(LinearLayout.VERTICAL);
		box.setPadding((int) (18 * d), (int) (18 * d), (int) (18 * d), (int) (18 * d));
		LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		blp.topMargin = (int) (22 * d);
		box.setLayoutParams(blp);
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#20FFFFFF"));
		bg.setCornerRadius(18 * d);
		box.setBackground(bg);
		box.addView(makeBarRow("Pagi (05–11)", Math.round(morningCount * 100f / tot) + "%", morningCount / tot, "#38BDF8", d));
		box.addView(makeBarRow("Siang / Sore (12–18)", Math.round(afternoonCount * 100f / tot) + "%", afternoonCount / tot, "#FBBF24", d));
		box.addView(makeBarRow("Malam (19–04)", Math.round(nightCount * 100f / tot) + "%", nightCount / tot, "#C084FC", d));
		col.addView(box);
		return col;
	}

	private View buildSpotlightSlide(int idx, String eye, String hex, float d) {
		HashMap<String, Object> item = yearlyItems.get(Math.min(idx, yearlyItems.size() - 1));
		return buildCustomItemSpotlight(item, eye, "Progres terakhir: Episode " + Math.max(1L, extractEp(item)), hex, d);
	}

	private View buildCustomItemSpotlight(HashMap<String, Object> item, String eye, String sub, String hex, float d) {
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow(eye, hex));
		FrameLayout wrap = new FrameLayout(this);
		int pw = (int) (198 * d), ph = (int) (270 * d);
		LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(pw, ph);
		pLp.topMargin = (int) (22 * d);
		wrap.setLayoutParams(pLp);
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#1E293B"));
		bg.setCornerRadius(22 * d);
		bg.setStroke((int) (2.5f * d), Color.parseColor(hex));
		wrap.setBackground(bg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) wrap.setClipToOutline(true);
		ImageView iv = new ImageView(this);
		iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
		String cov = pickImage(item);
		if (!cov.isEmpty()) Glide.with(this).load(Uri.parse(cov)).into(iv);
		wrap.addView(iv, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		col.addView(wrap);
		ObjectAnimator.ofFloat(wrap, "scaleX", 0.90f, 1.03f, 1f).setDuration(680L).start();
		ObjectAnimator.ofFloat(wrap, "scaleY", 0.90f, 1.03f, 1f).setDuration(680L).start();

		TextView tvT = makeTitle(str(item, "title", str(item, "slug", "-")), 22f, d, 18);
		tvT.setMaxLines(2);
		tvT.setEllipsize(TextUtils.TruncateAt.END);
		col.addView(tvT);
		col.addView(makeSub(sub, d, 6));
		return col;
	}

	private View buildRankListSlide(String eye, int from, int to, String hex, float d) {
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow(eye, hex));
		LinearLayout list = new LinearLayout(this);
		list.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lLp.topMargin = (int) (18 * d);
		list.setLayoutParams(lLp);
		int end = Math.min(to, yearlyItems.size());
		for (int i = from; i < end; i++) {
			HashMap<String, Object> it = yearlyItems.get(i);
			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			row.setPadding((int) (12 * d), (int) (9 * d), (int) (12 * d), (int) (9 * d));
			LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			rlp.bottomMargin = (int) (8 * d);
			row.setLayoutParams(rlp);
			GradientDrawable rBg = new GradientDrawable();
			rBg.setColor(Color.parseColor("#1FFFFFFF"));
			rBg.setCornerRadius(14 * d);
			row.setBackground(rBg);

			TextView rn = new TextView(this);
			rn.setText("#" + (i + 1));
			rn.setTextColor(Color.parseColor(hex));
			rn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
			rn.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			rn.setWidth((int) (36 * d));
			row.addView(rn);

			ImageView iv = new ImageView(this);
			LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams((int) (36 * d), (int) (48 * d));
			ilp.rightMargin = (int) (12 * d);
			iv.setLayoutParams(ilp);
			iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
			GradientDrawable ib = new GradientDrawable();
			ib.setCornerRadius(8 * d);
			ib.setColor(Color.parseColor("#1E293B"));
			iv.setBackground(ib);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) iv.setClipToOutline(true);
			String cov = pickImage(it);
			if (!cov.isEmpty()) Glide.with(this).load(Uri.parse(cov)).into(iv);
			row.addView(iv);

			LinearLayout m = new LinearLayout(this);
			m.setOrientation(LinearLayout.VERTICAL);
			m.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			TextView t = new TextView(this);
			t.setText(str(it, "title", str(it, "slug", "-")));
			t.setTextColor(Color.WHITE);
			t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
			t.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			t.setMaxLines(1);
			t.setEllipsize(TextUtils.TruncateAt.END);
			TextView e = new TextView(this);
			e.setText("Episode " + Math.max(1L, extractEp(it)));
			e.setTextColor(Color.parseColor("#CBD5E1"));
			e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			m.addView(t);
			m.addView(e);
			row.addView(m);
			list.addView(row);
		}
		col.addView(list);
		return col;
	}

	private View buildCollageSlide(float d) {
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow("KILAS POSTER", "#93C5FD"));
		col.addView(makeTitle("Galeri Donghua Favoritmu", 20f, d, 6));
		GridLayout grid = new GridLayout(this);
		grid.setColumnCount(3);
		LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		glp.topMargin = (int) (20 * d);
		grid.setLayoutParams(glp);
		int cellW = (int) (90 * d), cellH = (int) (118 * d);
		for (int i = 0; i < Math.min(9, yearlyItems.size()); i++) {
			ImageView iv = new ImageView(this);
			GridLayout.LayoutParams cp = new GridLayout.LayoutParams();
			cp.width = cellW; cp.height = cellH;
			cp.setMargins((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
			iv.setLayoutParams(cp);
			iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
			GradientDrawable ib = new GradientDrawable();
			ib.setCornerRadius(12 * d);
			ib.setColor(Color.parseColor("#1E293B"));
			iv.setBackground(ib);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) iv.setClipToOutline(true);
			String cov = pickImage(yearlyItems.get(i));
			if (!cov.isEmpty()) Glide.with(this).load(Uri.parse(cov)).into(iv);
			grid.addView(iv);
		}
		col.addView(grid);
		return col;
	}

	private View buildGenreChartSlide(float d) {
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow("GENRE FAVORIT", "#34D399"));
		col.addView(makeTitle("Komposisi Selera Kamu", 22f, d, 6));
		LinearLayout box = new LinearLayout(this);
		box.setOrientation(LinearLayout.VERTICAL);
		box.setPadding((int) (18 * d), (int) (18 * d), (int) (18 * d), (int) (18 * d));
		LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		blp.topMargin = (int) (22 * d);
		box.setLayoutParams(blp);
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#20FFFFFF"));
		bg.setCornerRadius(18 * d);
		box.setBackground(bg);
		String[] cols = {"#34D399", "#38BDF8", "#A78BFA", "#FBBF24", "#FB7185"};
		if (!topGenres.isEmpty()) {
			int maxG = Math.max(1, topGenres.get(0).getValue());
			for (int i = 0; i < Math.min(5, topGenres.size()); i++) {
				Map.Entry<String, Integer> en = topGenres.get(i);
				box.addView(makeBarRow(en.getKey(), en.getValue() + " judul",
					en.getValue() / (float) maxG, cols[i % cols.length], d));
			}
		} else {
			box.addView(makeBarRow("Aksi & Kultivasi", "Dominan", 0.88f, "#34D399", d));
			box.addView(makeBarRow("Fantasi", "Tinggi", 0.72f, "#38BDF8", d));
			box.addView(makeBarRow("Petualangan", "Stabil", 0.60f, "#A78BFA", d));
		}
		col.addView(box);
		return col;
	}

	private View buildOngoingVsCompletedSlide(float d) {
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow("STATUS TONTONAN", "#38BDF8"));
		col.addView(makeTitle("Ongoing vs Tamat", 24f, d, 8));
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		rlp.topMargin = (int) (24 * d);
		row.setLayoutParams(rlp);
		row.addView(makeGlassBox(String.valueOf(ongoingCount), "Ongoing", "#38BDF8", d));
		row.addView(new View(this), new LinearLayout.LayoutParams((int) (12 * d), 1));
		row.addView(makeGlassBox(String.valueOf(completedCount), "Tamat", "#34D399", d));
		col.addView(row);
		float tot = Math.max(1f, ongoingCount + completedCount);
		col.addView(makeSub(Math.round(ongoingCount * 100f / tot) + "% dari tontonanmu masih ongoing dan terus menemani tiap minggu.", d, 16));
		return col;
	}

	private View buildTraitsSlide(float d) {
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow("KARAKTERISTIKMU", "#F472B6"));
		col.addView(makeTitle("3 Ciri Khas Penonton", 22f, d, 8));
		String[] traits = {
			"Selalu Update — " + ongoingCount + " serial diikuti",
			"Tahan Maraton — " + totalEpisodes + " episode terlewati",
			"Waktu Andalan — Sekitar pukul " + String.format(Locale.US, "%02d.00", peakHour)
		};
		LinearLayout list = new LinearLayout(this);
		list.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.topMargin = (int) (22 * d);
		list.setLayoutParams(lp);
		for (String tr : traits) {
			TextView tv = new TextView(this);
			tv.setText(tr);
			tv.setTextColor(Color.WHITE);
			tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
			tv.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			tv.setGravity(Gravity.CENTER);
			tv.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (16 * d));
			LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			tlp.bottomMargin = (int) (12 * d);
			tv.setLayoutParams(tlp);
			GradientDrawable bg = new GradientDrawable();
			bg.setColor(Color.parseColor("#24FFFFFF"));
			bg.setCornerRadius(18 * d);
			bg.setStroke(Math.max(1, (int) d), Color.parseColor("#44F472B6"));
			tv.setBackground(bg);
			list.addView(tv);
		}
		col.addView(list);
		return col;
	}

	private View buildMilestonesSlide(float d) {
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow("PENCAPAIAN TERBUKA", "#FBBF24"));
		col.addView(makeTitle("Medali " + recapYear, 24f, d, 8));
		String[] medals = {"30+ Judul", "100+ Episode", rankBadge, personaTitle};
		LinearLayout list = new LinearLayout(this);
		list.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.topMargin = (int) (22 * d);
		list.setLayoutParams(lp);
		for (String m : medals) {
			TextView tv = new TextView(this);
			tv.setText("★  " + m);
			tv.setTextColor(Color.parseColor("#FEF3C7"));
			tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
			tv.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			tv.setGravity(Gravity.CENTER);
			tv.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (14 * d));
			LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			tlp.bottomMargin = (int) (10 * d);
			tv.setLayoutParams(tlp);
			GradientDrawable bg = new GradientDrawable();
			bg.setColor(Color.parseColor("#2CFBBF24"));
			bg.setCornerRadius(999f);
			bg.setStroke(Math.max(1, (int) d), Color.parseColor("#66FBBF24"));
			tv.setBackground(bg);
			list.addView(tv);
		}
		col.addView(list);
		return col;
	}

	private View buildSummaryCardSlide(float d) {
		LinearLayout col = newCenteredSlide(d);
		col.addView(makeEyebrow("KARTU WRAPPED " + recapYear, "#60A5FA"));
		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding((int) (20 * d), (int) (20 * d), (int) (20 * d), (int) (20 * d));
		LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		clp.topMargin = (int) (16 * d);
		card.setLayoutParams(clp);
		GradientDrawable cBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
			new int[]{Color.parseColor("#111C38"), Color.parseColor("#2E1065"), Color.parseColor("#0A0F1F")});
		cBg.setCornerRadius(24 * d);
		cBg.setStroke((int) (1.5f * d), Color.parseColor("#6693C5FD"));
		card.setBackground(cBg);

		LinearLayout topRow = new LinearLayout(this);
		topRow.setGravity(Gravity.CENTER_VERTICAL);
		if (!userPhoto.isEmpty()) {
			ImageView av = new ImageView(this);
			LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams((int) (46 * d), (int) (46 * d));
			alp.rightMargin = (int) (12 * d);
			av.setLayoutParams(alp);
			Glide.with(this).load(Uri.parse(userPhoto)).circleCrop().into(av);
			topRow.addView(av);
		}
		LinearLayout u = new LinearLayout(this);
		u.setOrientation(LinearLayout.VERTICAL);
		TextView uN = new TextView(this);
		uN.setText(userName);
		uN.setTextColor(Color.WHITE);
		uN.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
		uN.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		TextView uR = new TextView(this);
		uR.setText(rankBadge + " • " + personaTitle);
		uR.setTextColor(Color.parseColor("#93C5FD"));
		uR.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		u.addView(uN);
		u.addView(uR);
		topRow.addView(u);
		card.addView(topRow);

		HashMap<String, Object> top = yearlyItems.get(0);
		LinearLayout hero = new LinearLayout(this);
		hero.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		hlp.topMargin = (int) (18 * d);
		hero.setLayoutParams(hlp);
		ImageView iv = new ImageView(this);
		LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams((int) (68 * d), (int) (94 * d));
		ilp.rightMargin = (int) (14 * d);
		iv.setLayoutParams(ilp);
		iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
		GradientDrawable ib = new GradientDrawable();
		ib.setCornerRadius(12 * d);
		ib.setColor(Color.parseColor("#1E293B"));
		iv.setBackground(ib);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) iv.setClipToOutline(true);
		String cov = pickImage(top);
		if (!cov.isEmpty()) Glide.with(this).load(Uri.parse(cov)).into(iv);
		hero.addView(iv);

		LinearLayout hm = new LinearLayout(this);
		hm.setOrientation(LinearLayout.VERTICAL);
		hm.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView l1 = new TextView(this);
		l1.setText("DONGHUA #1 • " + recapYear);
		l1.setTextColor(Color.parseColor("#FBBF24"));
		l1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		l1.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		TextView l2 = new TextView(this);
		l2.setText(str(top, "title", str(top, "slug", "-")));
		l2.setTextColor(Color.WHITE);
		l2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
		l2.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		l2.setMaxLines(2);
		l2.setEllipsize(TextUtils.TruncateAt.END);
		TextView l3 = new TextView(this);
		l3.setText("Bulan tersibuk: " + peakMonthName);
		l3.setTextColor(Color.parseColor("#CBD5E1"));
		l3.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		hm.addView(l1); hm.addView(l2); hm.addView(l3);
		hero.addView(hm);
		card.addView(hero);

		LinearLayout stats = new LinearLayout(this);
		LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		slp.topMargin = (int) (18 * d);
		stats.setLayoutParams(slp);
		stats.addView(makeGlassBox(String.valueOf(totalDonghua), "Donghua", "#60A5FA", d));
		stats.addView(new View(this), new LinearLayout.LayoutParams((int) (8 * d), 1));
		stats.addView(makeGlassBox(String.valueOf(totalEpisodes), "Episode", "#C084FC", d));
		stats.addView(new View(this), new LinearLayout.LayoutParams((int) (8 * d), 1));
		stats.addView(makeGlassBox("~" + totalHours + "j", "Durasi", "#34D399", d));
		card.addView(stats);

		TextView wm = new TextView(this);
		wm.setText("DONGFLIX WRAPPED " + recapYear + " • dongflix.my.id");
		wm.setTextColor(Color.parseColor("#94A3B8"));
		wm.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		wm.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) wm.setLetterSpacing(0.12f);
		wm.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		wlp.topMargin = (int) (18 * d);
		card.addView(wm, wlp);
		col.addView(card);
		return col;
	}

	private void shareRecapSummary() {
		String topTitle = yearlyItems.isEmpty() ? "-" : str(yearlyItems.get(0), "title", str(yearlyItems.get(0), "slug", "-"));
		String msg = "Dongflix Wrapped " + recapYear + " — " + userName + "\n"
			+ "• " + totalDonghua + " Donghua • " + totalEpisodes + " Episode • ~" + totalHours + " Jam\n"
			+ "• #1 Favorit: " + topTitle + "\n"
			+ "• Gelar: " + rankBadge + " | Persona: " + personaTitle + "\n"
			+ "• Bulan tersibuk: " + peakMonthName + "\n\n"
			+ "Buka rekapmu di https://dongflix.my.id";
		Intent send = new Intent(Intent.ACTION_SEND);
		send.setType("text/plain");
		send.putExtra(Intent.EXTRA_TEXT, msg);
		startActivity(Intent.createChooser(send, "Bagikan Wrapped " + recapYear));
	}

	private String pickImage(HashMap<String, Object> m) {
		if (m == null) return "";
		String[] keys = {"cover", "poster", "thumbnail", "banner"};
		for (String k : keys) {
			String v = str(m, k, "");
			if (!v.isEmpty()) return v.startsWith("http://") ? v.replace("http://", "https://") : v;
		}
		return "";
	}

	private long extractEp(HashMap<String, Object> m) {
		String digits = str(m, "episode", "").replaceAll("[^0-9]", "");
		if (!digits.isEmpty()) {
			try { return Long.parseLong(digits); } catch (Exception ignored) {}
		}
		return Math.max(1L, num(m.get("episodeNum")));
	}

	private String str(Map<String, Object> m, String k, String fb) {
		if (m == null) return fb;
		Object v = m.get(k);
		if (v == null) return fb;
		String s = v.toString().trim();
		return s.isEmpty() ? fb : s;
	}

	private long num(Object o) {
		if (o == null) return 0L;
		if (o instanceof Number) return ((Number) o).longValue();
		try { return Long.parseLong(o.toString().replaceAll("[^0-9]", "")); } catch (Exception e) { return 0L; }
	}

	@Override protected void onPause() {
		super.onPause();
		if (bgPlayer != null) { try { if (bgPlayer.isPlaying()) bgPlayer.pause(); } catch (Exception ignored) {} }
	}

	@Override protected void onResume() {
		super.onResume();
		if (!isMuted && bgPlayer != null) { try { bgPlayer.start(); } catch (Exception ignored) {} }
	}

	@Override protected void onDestroy() {
		uiHandler.removeCallbacksAndMessages(null);
		releaseAudio();
		super.onDestroy();
	}

	// ---- AMBIENT EFFECTS CANVAS (drifting bokeh orbs + twinkling particles) ----
	private static class AmbientEffectsView extends View {
		private final Paint orbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final float[] sx = new float[28], sy = new float[28], sr = new float[28], ss = new float[28];
		private int accentColor = 0xFF3B82F6;
		private float t = 0f;

		public AmbientEffectsView(Context ctx) {
			super(ctx);
			Random r = new Random(42);
			for (int i = 0; i < sx.length; i++) {
				sx[i] = r.nextFloat();
				sy[i] = r.nextFloat();
				sr[i] = 1.5f + r.nextFloat() * 3.5f;
				ss[i] = 0.0005f + r.nextFloat() * 0.0014f;
			}
			starPaint.setColor(Color.WHITE);
		}

		public void setAccentColor(int c) {
			this.accentColor = c;
			invalidate();
		}

		@Override protected void onDraw(Canvas canvas) {
			super.onDraw(canvas);
			int w = getWidth(), h = getHeight();
			if (w <= 0 || h <= 0) return;
			t += 0.016f;

			// Two breathing bokeh glow orbs
			float x1 = w * (0.25f + 0.12f * (float) Math.sin(t * 0.55f));
			float y1 = h * (0.24f + 0.08f * (float) Math.cos(t * 0.42f));
			orbPaint.setColor((accentColor & 0x00FFFFFF) | 0x38000000);
			canvas.drawCircle(x1, y1, w * 0.46f, orbPaint);

			float x2 = w * (0.78f + 0.10f * (float) Math.cos(t * 0.48f));
			float y2 = h * (0.74f + 0.09f * (float) Math.sin(t * 0.38f));
			orbPaint.setColor((accentColor & 0x00FFFFFF) | 0x28000000);
			canvas.drawCircle(x2, y2, w * 0.42f, orbPaint);

			// Rising twinkling embers/stars
			for (int i = 0; i < sx.length; i++) {
				sy[i] -= ss[i];
				if (sy[i] < 0f) sy[i] = 1f;
				int alpha = (int) (75 + 140 * Math.abs(Math.sin(t * 1.4f + i)));
				starPaint.setAlpha(alpha);
				canvas.drawCircle(sx[i] * w, sy[i] * h, sr[i], starPaint);
			}
			postInvalidateDelayed(32L);
		}
	}
}
