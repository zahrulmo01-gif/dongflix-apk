package com.dongflix;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AdvancedSearchActivity extends AppCompatActivity {

	private static final String CATALOG_URL = "https://dongflix-api1.zahrulmo01.workers.dev/";

	private EditText inputSearch;
	private TextView btnClear;
	private TextView tvCount;
	private RecyclerView rvResults;
	private LinearLayout layoutEmpty;
	private LinearLayout skeletonView;
	private SkeletonPlaceholderHelper skeletonHelper;
	private ProgressBar pbLoadMore;
	private final Handler pagingHandler = new Handler(Looper.getMainLooper());
	private int visibleLimit = 15;
	private boolean isLoadingMore = false;
	private final ArrayList<HashMap<String, Object>> filteredList = new ArrayList<>();
	private final ArrayList<HashMap<String, Object>> displayedList = new ArrayList<>();
	private ResultAdapter resultAdapter;

	private String activeYear = "Semua";
	private String activeStatus = "Semua";
	private String activeGenre = "Semua";
	private String activeSort = "Terbaru";
	private int accentColor = Color.parseColor("#3B82F6");

	private final ArrayList<TextView> yearChips = new ArrayList<>();
	private final ArrayList<TextView> statusChips = new ArrayList<>();
	private final ArrayList<TextView> genreChips = new ArrayList<>();
	private final ArrayList<TextView> sortChips = new ArrayList<>();
	private ArrayList<HashMap<String, Object>> catalogList = new ArrayList<>();

	@Override
	protected void onCreate(@Nullable Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		accentColor = ThemeAccentHelper.getPrimaryColor(this);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
			);
			getWindow().setStatusBarColor(Color.TRANSPARENT);
			getWindow().setNavigationBarColor(Color.parseColor("#0B0C10"));
		}

		Intent intent = getIntent();
		if (intent != null) {
			String y = intent.getStringExtra("year");
			if (y != null && !y.trim().isEmpty()) activeYear = y.trim();
			String g = intent.getStringExtra("genre");
			if (g != null && !g.trim().isEmpty()) activeGenre = g.trim();
			String s = intent.getStringExtra("sort");
			if (s != null && !s.trim().isEmpty()) activeSort = s.trim();
		}

		buildUi();
		loadCatalog();
	}

	@Override
	protected void onDestroy() {
		pagingHandler.removeCallbacksAndMessages(null);
		if (skeletonHelper != null) skeletonHelper.stop();
		super.onDestroy();
	}

	private void buildUi() {
		float d = getResources().getDisplayMetrics().density;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#0B0C10"));
		root.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Header
		LinearLayout topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.HORIZONTAL);
		topBar.setGravity(Gravity.CENTER_VERTICAL);
		topBar.setPadding((int) (16 * d), statusH + (int) (12 * d), (int) (16 * d), (int) (10 * d));

		FrameLayout btnBack = new FrameLayout(this);
		int backSz = (int) (40 * d);
		LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(backSz, backSz);
		bLp.rightMargin = (int) (12 * d);
		btnBack.setLayoutParams(bLp);
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#141720"));
		backBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		btnBack.setBackground(backBg);
		ImageView ivBack = new ImageView(this);
		ivBack.setLayoutParams(new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.CENTER));
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnBack.addView(ivBack);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finish(); }
		});

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Pencarian Lanjutan");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView btnReset = new TextView(this);
		btnReset.setText("Reset");
		btnReset.setTextColor(accentColor);
		btnReset.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		btnReset.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		btnReset.setPadding((int) (12 * d), (int) (7 * d), (int) (12 * d), (int) (7 * d));
		GradientDrawable rstBg = new GradientDrawable();
		rstBg.setColor(Color.parseColor("#141720"));
		rstBg.setCornerRadius(999f);
		rstBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		btnReset.setBackground(rstBg);
		btnReset.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				activeYear = "Semua";
				activeStatus = "Semua";
				activeGenre = "Semua";
				activeSort = "Terbaru";
				if (inputSearch != null) inputSearch.setText("");
				refreshAllChipVisuals();
				applyFilters();
			}
		});

		topBar.addView(btnBack);
		topBar.addView(tvTitle);
		topBar.addView(btnReset);
		root.addView(topBar);

		// Search input bar
		LinearLayout searchBox = new LinearLayout(this);
		searchBox.setOrientation(LinearLayout.HORIZONTAL);
		searchBox.setGravity(Gravity.CENTER_VERTICAL);
		searchBox.setPadding((int) (14 * d), 0, (int) (10 * d), 0);
		LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (44 * d)
		);
		sbLp.setMargins((int) (16 * d), 0, (int) (16 * d), (int) (10 * d));
		searchBox.setLayoutParams(sbLp);
		GradientDrawable sbBg = new GradientDrawable();
		sbBg.setColor(Color.parseColor("#141720"));
		sbBg.setCornerRadius(999f);
		sbBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1AFFFFFF"));
		searchBox.setBackground(sbBg);

		ImageView ivFilter = new ImageView(this);
		LinearLayout.LayoutParams ifLp = new LinearLayout.LayoutParams((int) (17 * d), (int) (17 * d));
		ifLp.rightMargin = (int) (10 * d);
		ivFilter.setLayoutParams(ifLp);
		ivFilter.setImageResource(R.drawable.ic_filter);
		ivFilter.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);

		inputSearch = new EditText(this);
		inputSearch.setHint("Cari judul donghua...");
		inputSearch.setHintTextColor(Color.parseColor("#64748B"));
		inputSearch.setTextColor(Color.WHITE);
		inputSearch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		inputSearch.setBackgroundColor(Color.TRANSPARENT);
		inputSearch.setSingleLine(true);
		inputSearch.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
		inputSearch.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) {
				if (btnClear != null) btnClear.setVisibility(s != null && s.length() > 0 ? View.VISIBLE : View.GONE);
				applyFilters();
			}
			@Override public void afterTextChanged(Editable s) {}
		});

		btnClear = new TextView(this);
		btnClear.setText("✕");
		btnClear.setTextColor(Color.parseColor("#CBD5E1"));
		btnClear.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		btnClear.setGravity(Gravity.CENTER);
		btnClear.setVisibility(View.GONE);
		btnClear.setLayoutParams(new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d)));
		GradientDrawable clrBg = new GradientDrawable();
		clrBg.setShape(GradientDrawable.OVAL);
		clrBg.setColor(Color.parseColor("#1E2430"));
		btnClear.setBackground(clrBg);
		btnClear.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (inputSearch != null) inputSearch.setText("");
			}
		});

		searchBox.addView(ivFilter);
		searchBox.addView(inputSearch);
		searchBox.addView(btnClear);

		// Scrollable container: cari judul + tahun + genre + status + terbaru + grid hasil ikut ke-scroll bersama
		NestedScrollView scrollView = new NestedScrollView(this);
		scrollView.setFillViewport(true);
		scrollView.setVerticalScrollBarEnabled(false);
		scrollView.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
		));

		LinearLayout scrollContent = new LinearLayout(this);
		scrollContent.setOrientation(LinearLayout.VERTICAL);
		scrollContent.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		scrollContent.addView(searchBox);

		// Filter rows
		int nowYear = Calendar.getInstance().get(Calendar.YEAR);
		String[] years = new String[7];
		years[0] = "Semua";
		for (int i = 0; i <= 5; i++) {
			years[i + 1] = String.valueOf(nowYear - i);
		}
		scrollContent.addView(buildChipRow("Tahun", years, yearChips, 0, d));
		scrollContent.addView(buildChipRow("Genre", new String[]{
			"Semua", "Action", "Cultivation", "Fantasy", "Adventure", "Romance", "Comedy", "Mystery", "Martial Arts"
		}, genreChips, 1, d));
		scrollContent.addView(buildChipRow("Status & Urut", new String[]{
			"Semua", "Ongoing", "Tamat"
		}, statusChips, 2, d));
		scrollContent.addView(buildChipRow(null, new String[]{
			"Terbaru", "Populer", "Rating", "A-Z"
		}, sortChips, 3, d));

		tvCount = new TextView(this);
		tvCount.setText("Memuat...");
		tvCount.setTextColor(Color.parseColor("#94A3B8"));
		tvCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvCount.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
		tvCount.setPadding((int) (16 * d), (int) (6 * d), (int) (16 * d), (int) (8 * d));
		scrollContent.addView(tvCount);

		FrameLayout body = new FrameLayout(this);
		body.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		rvResults = new RecyclerView(this);
		rvResults.setLayoutManager(new GridLayoutManager(this, 3));
		rvResults.setNestedScrollingEnabled(false);
		rvResults.setClipToPadding(false);
		rvResults.setPadding((int) (12 * d), 0, (int) (12 * d), (int) (12 * d));
		body.addView(rvResults, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		skeletonHelper = new SkeletonPlaceholderHelper();
		skeletonView = skeletonHelper.createGridSkeleton(this, 3);
		skeletonView.setPadding((int) (16 * d), (int) (4 * d), (int) (16 * d), (int) (16 * d));
		body.addView(skeletonView, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		skeletonHelper.start();

		layoutEmpty = new LinearLayout(this);
		layoutEmpty.setOrientation(LinearLayout.VERTICAL);
		layoutEmpty.setGravity(Gravity.CENTER);
		layoutEmpty.setPadding(0, (int) (48 * d), 0, (int) (48 * d));
		layoutEmpty.setVisibility(View.GONE);
		TextView tvE = new TextView(this);
		tvE.setText("Tidak ada donghua yang cocok.");
		tvE.setTextColor(Color.parseColor("#94A3B8"));
		tvE.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		layoutEmpty.addView(tvE);
		body.addView(layoutEmpty, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		scrollContent.addView(body);

		pbLoadMore = new ProgressBar(this);
		LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams((int) (26 * d), (int) (26 * d));
		pbLp.gravity = Gravity.CENTER_HORIZONTAL;
		pbLp.topMargin = (int) (8 * d);
		pbLp.bottomMargin = (int) (24 * d);
		pbLoadMore.setLayoutParams(pbLp);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			pbLoadMore.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(accentColor));
		}
		pbLoadMore.setVisibility(View.GONE);
		scrollContent.addView(pbLoadMore);

		FrameLayout scrollWrap = new FrameLayout(this);
		scrollWrap.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
		));
		scrollView.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		final FrameLayout btnOnTop = new FrameLayout(this);
		int topSz = (int) (44 * d);
		FrameLayout.LayoutParams otLp = new FrameLayout.LayoutParams(topSz, topSz, Gravity.BOTTOM | Gravity.END);
		otLp.setMargins(0, 0, (int) (18 * d), (int) (22 * d));
		btnOnTop.setLayoutParams(otLp);
		GradientDrawable otBg = new GradientDrawable();
		otBg.setShape(GradientDrawable.OVAL);
		otBg.setColor(accentColor);
		otBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#33FFFFFF"));
		btnOnTop.setBackground(otBg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			btnOnTop.setElevation(8f * d);
		}
		ImageView ivUp = new ImageView(this);
		ivUp.setLayoutParams(new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.CENTER));
		ivUp.setImageResource(R.drawable.ic_back_arrow);
		ivUp.setRotation(90f);
		ivUp.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnOnTop.addView(ivUp);
		btnOnTop.setVisibility(View.GONE);
		btnOnTop.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				scrollView.smoothScrollTo(0, 0);
			}
		});

		scrollView.addView(scrollContent);
		scrollView.setOnScrollChangeListener(new NestedScrollView.OnScrollChangeListener() {
			@Override
			public void onScrollChange(NestedScrollView v, int scrollX, int scrollY, int oldScrollX, int oldScrollY) {
				btnOnTop.setVisibility(scrollY > (int) (260 * d) ? View.VISIBLE : View.GONE);
				if (scrollY <= oldScrollY || isLoadingMore) return;
				if (visibleLimit >= filteredList.size()) return;
				View child = v.getChildAt(0);
				if (child != null && scrollY >= (child.getMeasuredHeight() - v.getMeasuredHeight() - 250)) {
					loadMoreResults();
				}
			}
		});

		scrollWrap.addView(scrollView);
		scrollWrap.addView(btnOnTop);
		root.addView(scrollWrap);
		setContentView(root);
		refreshAllChipVisuals();
	}

	private HorizontalScrollView buildChipRow(String label, String[] options, final ArrayList<TextView> bucket, final int groupType, float d) {
		HorizontalScrollView hsv = new HorizontalScrollView(this);
		hsv.setHorizontalScrollBarEnabled(false);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		hLp.bottomMargin = (int) (8 * d);
		hsv.setLayoutParams(hLp);

		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (16 * d), 0, (int) (16 * d), 0);

		if (label != null && !label.isEmpty()) {
			TextView tvLbl = new TextView(this);
			tvLbl.setText(label + ":");
			tvLbl.setTextColor(Color.parseColor("#64748B"));
			tvLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			tvLbl.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
			LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			lLp.rightMargin = (int) (8 * d);
			tvLbl.setLayoutParams(lLp);
			row.addView(tvLbl);
		}

		for (final String opt : options) {
			TextView chip = new TextView(this);
			chip.setText(opt);
			chip.setTag(opt);
			chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			chip.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
			chip.setGravity(Gravity.CENTER);
			chip.setPadding((int) (12 * d), 0, (int) (12 * d), 0);
			LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, (int) (32 * d)
			);
			cLp.rightMargin = (int) (7 * d);
			chip.setLayoutParams(cLp);
			chip.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					if (groupType == 0) activeYear = opt;
					else if (groupType == 1) activeGenre = opt;
					else if (groupType == 2) activeStatus = opt;
					else activeSort = opt;
					refreshAllChipVisuals();
					applyFilters();
				}
			});
			bucket.add(chip);
			row.addView(chip);
		}
		hsv.addView(row);
		return hsv;
	}

	private void refreshAllChipVisuals() {
		styleChipGroup(yearChips, activeYear);
		styleChipGroup(genreChips, activeGenre);
		styleChipGroup(statusChips, activeStatus);
		styleChipGroup(sortChips, activeSort);
	}

	private void styleChipGroup(ArrayList<TextView> chips, String selectedVal) {
		float d = getResources().getDisplayMetrics().density;
		for (TextView chip : chips) {
			boolean sel = selectedVal.equalsIgnoreCase(String.valueOf(chip.getTag()));
			GradientDrawable bg = new GradientDrawable();
			bg.setCornerRadius(999f);
			if (sel) {
				bg.setColor(accentColor);
				chip.setTextColor(Color.WHITE);
			} else {
				bg.setColor(Color.parseColor("#141720"));
				bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
				chip.setTextColor(Color.parseColor("#94A3B8"));
			}
			chip.setBackground(bg);
		}
	}

	private void loadCatalog() {
		String cachedJson = DongflixPlayerManager.getInstance().cachedAllCatalogJson;
		if (cachedJson != null && !cachedJson.trim().isEmpty()) {
			parseCatalogJson(cachedJson);
			return;
		}
		Executors.newSingleThreadExecutor().execute(new Runnable() {
			@Override public void run() {
				try {
					HttpURLConnection conn = (HttpURLConnection) new URL(CATALOG_URL).openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(10000);
					conn.setReadTimeout(10000);
					BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
					final StringBuilder sb = new StringBuilder();
					String line;
					while ((line = br.readLine()) != null) sb.append(line);
					br.close();
					conn.disconnect();
					final String json = sb.toString();
					runOnUiThread(new Runnable() {
						@Override public void run() {
							if (isFinishing() || isDestroyed()) return;
							DongflixPlayerManager.getInstance().cachedAllCatalogJson = json;
							parseCatalogJson(json);
						}
					});
				} catch (Exception e) {
					runOnUiThread(new Runnable() {
						@Override public void run() {
							if (isFinishing() || isDestroyed()) return;
							if (skeletonView != null) skeletonView.setVisibility(View.GONE);
							if (skeletonHelper != null) skeletonHelper.stop();
						}
					});
				}
			}
		});
	}

	private void parseCatalogJson(String json) {
		if (skeletonView != null) skeletonView.setVisibility(View.GONE);
		if (skeletonHelper != null) skeletonHelper.stop();
		try {
			ArrayList<HashMap<String, Object>> parsed = new Gson().fromJson(
				json, new TypeToken<ArrayList<HashMap<String, Object>>>(){}.getType()
			);
			if (parsed != null) {
				parsed.removeAll(Collections.singleton(null));
				catalogList = parsed;
			}
		} catch (Exception ignored) {}
		applyFilters();
	}

	private void applyFilters() {
		if (rvResults == null) return;
		String q = inputSearch != null && inputSearch.getText() != null
			? inputSearch.getText().toString().trim().toLowerCase(Locale.US) : "";
		String gLow = activeGenre.toLowerCase(Locale.US);

		ArrayList<HashMap<String, Object>> out = new ArrayList<>();
		for (HashMap<String, Object> item : catalogList) {
			if (item == null) continue;
			String title = safeStr(item, "title", "");
			String genres = safeStr(item, "genres", "").toLowerCase(Locale.US);
			String status = safeStr(item, "status", "").toLowerCase(Locale.US);
			String synopsis = safeStr(item, "synopsis", "").toLowerCase(Locale.US);
			String year = extractYear(item);

			if (!q.isEmpty() && !title.toLowerCase(Locale.US).contains(q) && !genres.contains(q)) continue;
			if (!"Semua".equals(activeYear) && !activeYear.equals(year)) continue;
			if ("Ongoing".equals(activeStatus) && (status.contains("completed") || status.contains("tamat"))) continue;
			if ("Tamat".equals(activeStatus) && !status.contains("completed") && !status.contains("tamat")) continue;
			if (!"Semua".equals(activeGenre) && !genres.contains(gLow) && !synopsis.contains(gLow)) continue;
			out.add(item);
		}

		if ("Populer".equals(activeSort)) {
			Collections.sort(out, new Comparator<HashMap<String, Object>>() {
				@Override public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
					return Long.compare(parseNumber(b.get("views")), parseNumber(a.get("views")));
				}
			});
		} else if ("Rating".equals(activeSort)) {
			Collections.sort(out, new Comparator<HashMap<String, Object>>() {
				@Override public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
					return Double.compare(parseDoubleSafe(b.get("rating")), parseDoubleSafe(a.get("rating")));
				}
			});
		} else if ("A-Z".equals(activeSort)) {
			Collections.sort(out, new Comparator<HashMap<String, Object>>() {
				@Override public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
					return safeStr(a, "title", "").compareToIgnoreCase(safeStr(b, "title", ""));
				}
			});
		}

		filteredList.clear();
		filteredList.addAll(out);
		visibleLimit = 15;
		isLoadingMore = false;
		pagingHandler.removeCallbacksAndMessages(null);
		if (pbLoadMore != null) pbLoadMore.setVisibility(View.GONE);
		if (tvCount != null) tvCount.setText(filteredList.size() + " judul ditemukan");
		if (layoutEmpty != null) layoutEmpty.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
		rvResults.setVisibility(filteredList.isEmpty() ? View.GONE : View.VISIBLE);
		updateDisplayedResults();
	}

	private void updateDisplayedResults() {
		if (rvResults == null) return;
		int limit = Math.min(visibleLimit, filteredList.size());
		displayedList.clear();
		displayedList.addAll(filteredList.subList(0, limit));
		if (resultAdapter == null || rvResults.getAdapter() != resultAdapter) {
			resultAdapter = new ResultAdapter(displayedList);
			rvResults.setAdapter(resultAdapter);
		} else {
			resultAdapter.notifyDataSetChanged();
		}
	}

	private void loadMoreResults() {
		if (isLoadingMore || visibleLimit >= filteredList.size()) return;
		isLoadingMore = true;
		if (pbLoadMore != null) pbLoadMore.setVisibility(View.VISIBLE);
		pagingHandler.postDelayed(new Runnable() {
			@Override public void run() {
				if (isFinishing() || isDestroyed()) return;
				visibleLimit = Math.min(filteredList.size(), visibleLimit + 15);
				isLoadingMore = false;
				if (pbLoadMore != null) pbLoadMore.setVisibility(View.GONE);
				updateDisplayedResults();
			}
		}, 450L);
	}

	private String extractYear(HashMap<String, Object> item) {
		String[] keys = {"year", "releaseYear", "released", "release_date", "aired", "date"};
		Pattern p = Pattern.compile("(20[0-3][0-9]|199[0-9])");
		for (String k : keys) {
			String val = safeStr(item, k, "");
			if (!val.isEmpty()) {
				Matcher m = p.matcher(val);
				if (m.find()) return m.group(1);
			}
		}
		return "";
	}

	private class ResultAdapter extends RecyclerView.Adapter<ResultAdapter.VH> {
		private final ArrayList<HashMap<String, Object>> items;
		ResultAdapter(ArrayList<HashMap<String, Object>> items) { this.items = items; }

		@NonNull
		@Override
		public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
			float d = parent.getResources().getDisplayMetrics().density;
			LinearLayout box = new LinearLayout(parent.getContext());
			box.setOrientation(LinearLayout.VERTICAL);
			GridLayoutManager.LayoutParams lp = new GridLayoutManager.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			lp.setMargins((int) (4 * d), 0, (int) (4 * d), (int) (14 * d));
			box.setLayoutParams(lp);

			CardView card = new CardView(parent.getContext());
			card.setRadius(10 * d);
			card.setCardElevation(0f);
			card.setCardBackgroundColor(Color.parseColor("#161922"));
			card.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (148 * d)));

			ImageView iv = new ImageView(parent.getContext());
			iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
			iv.setTag("cover");
			card.addView(iv, new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
			));

			TextView tvEp = new TextView(parent.getContext());
			tvEp.setTextColor(Color.WHITE);
			tvEp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
			tvEp.setTypeface(FontHelper.getSemiBold(parent.getContext()), Typeface.NORMAL);
			tvEp.setPadding((int) (7 * d), (int) (3 * d), (int) (7 * d), (int) (3 * d));
			FrameLayout.LayoutParams eLp = new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START
			);
			eLp.setMargins((int) (6 * d), 0, 0, (int) (6 * d));
			tvEp.setLayoutParams(eLp);
			GradientDrawable eBg = new GradientDrawable();
			eBg.setColor(Color.parseColor("#B30B0C10"));
			eBg.setCornerRadius(6 * d);
			tvEp.setBackground(eBg);
			tvEp.setTag("ep");
			card.addView(tvEp);

			TextView tvTitle = new TextView(parent.getContext());
			tvTitle.setTextColor(Color.WHITE);
			tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			tvTitle.setTypeface(FontHelper.getMedium(parent.getContext()), Typeface.NORMAL);
			tvTitle.setMaxLines(2);
			tvTitle.setEllipsize(TextUtils.TruncateAt.END);
			LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			tLp.topMargin = (int) (6 * d);
			tvTitle.setLayoutParams(tLp);
			tvTitle.setTag("title");

			box.addView(card);
			box.addView(tvTitle);
			return new VH(box);
		}

		@Override
		public void onBindViewHolder(@NonNull VH holder, int position) {
			final HashMap<String, Object> item = items.get(position);
			ImageView iv = holder.itemView.findViewWithTag("cover");
			TextView tvEp = holder.itemView.findViewWithTag("ep");
			TextView tvTitle = holder.itemView.findViewWithTag("title");

			String title = safeStr(item, "title", "Donghua");
			String ep = safeStr(item, "episode", "");
			String cov = safeStr(item, "cover", "");
			if (cov.isEmpty()) cov = safeStr(item, "poster", "");
			final String slug = safeStr(item, "slug", "");

			String currentQuery = (inputSearch != null && inputSearch.getText() != null)
				? inputSearch.getText().toString().trim() : "";
			if (tvTitle != null) tvTitle.setText(highlightQueryInTitle(title, currentQuery));
			if (tvEp != null) {
				tvEp.setVisibility(ep.isEmpty() ? View.GONE : View.VISIBLE);
				tvEp.setText(ep);
			}
			if (iv != null) {
				if (!cov.isEmpty() && !isFinishing() && !isDestroyed()) {
					Glide.with(AdvancedSearchActivity.this).load(Uri.parse(cov))
						.placeholder(R.drawable.default_image).error(R.drawable.default_image).into(iv);
				} else {
					iv.setImageResource(R.drawable.default_image);
				}
			}
			holder.itemView.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					if (slug.isEmpty()) return;
					Intent i = new Intent(AdvancedSearchActivity.this, DetailActivity.class);
					i.putExtra("slug", slug);
					String t = safeStr(item, "title", "");
					String c = safeStr(item, "cover", "");
					String bn = safeStr(item, "banner", safeStr(item, "bannerUrl", safeStr(item, "banner_url", "")));
					String st = safeStr(item, "status", "");
					String rt = safeStr(item, "rating", safeStr(item, "score", ""));
					String ep = safeStr(item, "latest_episode", safeStr(item, "episode", ""));
					if (!t.isEmpty()) i.putExtra("title", t);
					if (!c.isEmpty()) i.putExtra("cover", c);
					if (!bn.isEmpty()) i.putExtra("banner", bn);
					if (!st.isEmpty()) i.putExtra("status", st);
					if (!rt.isEmpty()) i.putExtra("rating", rt);
					if (!ep.isEmpty()) i.putExtra("latest_episode", ep);
					startActivity(i);
					overridePendingTransition(R.anim.slide_up_enter, R.anim.no_anim);
				}
			});
		}

		@Override public int getItemCount() { return items.size(); }
		class VH extends RecyclerView.ViewHolder { VH(@NonNull View v) { super(v); } }
	}

	private String safeStr(HashMap<String, Object> m, String k, String def) {
		if (m == null || !m.containsKey(k) || m.get(k) == null) return def;
		return String.valueOf(m.get(k)).trim();
	}

	private CharSequence highlightQueryInTitle(String title, String query) {
		if (title == null || title.isEmpty() || query == null || query.isEmpty()) return title;
		String lowerTitle = title.toLowerCase(Locale.US);
		String lowerQuery = query.toLowerCase(Locale.US);
		int accent = ThemeAccentHelper.getPrimaryColor(this);
		int bgTint = (accent & 0x00FFFFFF) | 0x33000000;
		android.text.SpannableString span = new android.text.SpannableString(title);
		int start = 0;
		boolean matched = false;
		while (start < lowerTitle.length()) {
			int idx = lowerTitle.indexOf(lowerQuery, start);
			if (idx < 0) break;
			int end = idx + lowerQuery.length();
			span.setSpan(new android.text.style.ForegroundColorSpan(accent), idx, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
			span.setSpan(new android.text.style.BackgroundColorSpan(bgTint), idx, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
			span.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), idx, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
			matched = true;
			start = end;
		}
		return matched ? span : title;
	}

	private long parseNumber(Object o) {
		if (o == null) return 0L;
		try {
			String s = String.valueOf(o).replaceAll("[^0-9]", "");
			return s.isEmpty() ? 0L : Long.parseLong(s);
		} catch (Exception e) {
			return 0L;
		}
	}

	private double parseDoubleSafe(Object o) {
		if (o == null) return 0d;
		try {
			return Double.parseDouble(String.valueOf(o).trim().replace(",", "."));
		} catch (Exception e) {
			return 0d;
		}
	}
}
