package com.dongflix;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.Executors;
import org.json.JSONArray;

public class DonghuaSearchActivity extends AppCompatActivity {

	private static final String CATALOG_URL = "https://dongflix-api1.zahrulmo01.workers.dev/";
	private static final String PREF_SEARCH = "donghua_search_prefs";
	private static final String KEY_RECENT = "recent_queries";

	private Typeface outfitFont;
	private EditText inputSearch;
	private TextView btnClearSearch;
	private ScrollView discoveryScroll;
	private LinearLayout resultsContainer;
	private RecyclerView rvResults;
	private TextView tvResultsHeader, tvResetFilter;

	private LinearLayout recentSection;
	private TextView tvRecentCount;
	private LinearLayout recentListContainer;
	private RecyclerView rvBaruTayang;
	private RecyclerView rvDonghuaPopuler;
	private ShimmerHelper shimmerHelper;

	private ArrayList<HashMap<String, Object>> catalogList = new ArrayList<>();
	private final ArrayList<String> recentQueries = new ArrayList<>();
	private String activeGenreFilter = "";
	private String activeStatusFilter = "";

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			Window w = getWindow();
			w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
			w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			w.setStatusBarColor(Color.TRANSPARENT);
			w.setNavigationBarColor(Color.parseColor("#0B0C10"));
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
				w.getDecorView().setSystemUiVisibility(
					View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
				);
			}
		}

		loadOutfitFont();
		loadRecentQueries();
		buildUi();
		loadCatalog();
	}

	@Override
	protected void onDestroy() {
		if (shimmerHelper != null) {
			shimmerHelper.stop();
			shimmerHelper = null;
		}
		super.onDestroy();
	}

	private void loadOutfitFont() {
		outfitFont = FontHelper.getRegular(this);
	}

	private void buildUi() {
		final float d = getResources().getDisplayMetrics().density;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#0B0C10"));
		root.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Top Bar: Back Button + User's exact Search Bar + Filter Button
		LinearLayout topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.HORIZONTAL);
		topBar.setGravity(Gravity.CENTER_VERTICAL);
		topBar.setPadding((int) (14 * d), statusH + (int) (12 * d), (int) (14 * d), (int) (12 * d));

		FrameLayout btnBack = new FrameLayout(this);
		LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams((int) (46 * d), (int) (48 * d));
		backLp.rightMargin = (int) (8 * d);
		btnBack.setLayoutParams(backLp);
		GradientDrawable backBg = new GradientDrawable();
		backBg.setColor(Color.parseColor("#13161F"));
		backBg.setCornerRadius(100f);
		btnBack.setBackground(backBg);
		ImageView ivBack = new ImageView(this);
		ivBack.setLayoutParams(new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.CENTER));
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnBack.addView(ivBack);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				setResult(RESULT_OK);
				finish();
			}
		});
		topBar.addView(btnBack);

		// User's exact search_bar_container style
		LinearLayout searchBarContainer = new LinearLayout(this);
		searchBarContainer.setOrientation(LinearLayout.HORIZONTAL);
		searchBarContainer.setGravity(Gravity.CENTER_VERTICAL);
		searchBarContainer.setPadding((int) (16 * d), 0, (int) (14 * d), 0);
		LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(0, (int) (48 * d), 1f);
		searchBarContainer.setLayoutParams(sbLp);
		GradientDrawable sbBg = new GradientDrawable();
		sbBg.setColor(Color.parseColor("#13161F"));
		sbBg.setCornerRadius(100f);
		searchBarContainer.setBackground(sbBg);

		ImageView ivSearchLeft = new ImageView(this);
		ivSearchLeft.setLayoutParams(new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d)));
		ivSearchLeft.setImageResource(R.drawable.ic_search);
		ivSearchLeft.setScaleType(ImageView.ScaleType.FIT_CENTER);
		ivSearchLeft.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);
		searchBarContainer.addView(ivSearchLeft);

		inputSearch = new EditText(this);
		LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
		etLp.leftMargin = (int) (12 * d);
		etLp.rightMargin = (int) (8 * d);
		inputSearch.setLayoutParams(etLp);
		inputSearch.setBackgroundColor(Color.TRANSPARENT);
		inputSearch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		inputSearch.setTextColor(Color.WHITE);
		inputSearch.setHint("Cari donghua...");
		inputSearch.setHintTextColor(Color.parseColor("#64748B"));
		inputSearch.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
		inputSearch.setSingleLine(true);
		inputSearch.setTypeface(outfitFont, Typeface.NORMAL);
		searchBarContainer.addView(inputSearch);

		btnClearSearch = new TextView(this);
		btnClearSearch.setLayoutParams(new LinearLayout.LayoutParams((int) (24 * d), (int) (24 * d)));
		btnClearSearch.setGravity(Gravity.CENTER);
		btnClearSearch.setText("✕");
		btnClearSearch.setTextColor(Color.parseColor("#CBD5E1"));
		btnClearSearch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		GradientDrawable clearBg = new GradientDrawable();
		clearBg.setShape(GradientDrawable.OVAL);
		clearBg.setColor(Color.parseColor("#1E2430"));
		btnClearSearch.setBackground(clearBg);
		btnClearSearch.setVisibility(View.GONE);
		btnClearSearch.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				inputSearch.setText("");
				refreshSearchState();
			}
		});
		searchBarContainer.addView(btnClearSearch);
		topBar.addView(searchBarContainer);
		root.addView(topBar);

		// Discovery ScrollView (shown when query & filters are empty)
		discoveryScroll = new ScrollView(this);
		discoveryScroll.setFillViewport(true);
		discoveryScroll.setVerticalScrollBarEnabled(false);
		discoveryScroll.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
		));

		LinearLayout discContent = new LinearLayout(this);
		discContent.setOrientation(LinearLayout.VERTICAL);
		discContent.setPadding((int) (14 * d), (int) (4 * d), (int) (14 * d), (int) (28 * d));

		// 1. "Bingung mau nonton apa?" Random Picker Card
		LinearLayout randomCard = new LinearLayout(this);
		randomCard.setOrientation(LinearLayout.HORIZONTAL);
		randomCard.setGravity(Gravity.CENTER_VERTICAL);
		randomCard.setPadding((int) (14 * d), (int) (14 * d), (int) (14 * d), (int) (14 * d));
		GradientDrawable rcBg = new GradientDrawable(
			GradientDrawable.Orientation.TL_BR,
			new int[]{Color.parseColor("#161B28"), Color.parseColor("#12151E")}
		);
		rcBg.setCornerRadius(16 * d);
		randomCard.setBackground(rcBg);

		ImageView ivMascot = new ImageView(this);
		LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams((int) (46 * d), (int) (46 * d));
		mLp.rightMargin = (int) (12 * d);
		ivMascot.setLayoutParams(mLp);
		ivMascot.setScaleType(ImageView.ScaleType.CENTER_CROP);
		GradientDrawable mClip = new GradientDrawable();
		mClip.setCornerRadius(12 * d);
		ivMascot.setBackground(mClip);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivMascot.setClipToOutline(true);
		ivMascot.setImageResource(R.drawable.logo_dongflix);
		randomCard.addView(ivMascot);

		LinearLayout rcCol = new LinearLayout(this);
		rcCol.setOrientation(LinearLayout.VERTICAL);
		rcCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView tvRcTitle = new TextView(this);
		tvRcTitle.setText("Bingung mau nonton apa?");
		tvRcTitle.setTextColor(Color.WHITE);
		tvRcTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvRcTitle.setTypeface(outfitFont, Typeface.BOLD);
		rcCol.addView(tvRcTitle);
		TextView tvRcSub = new TextView(this);
		tvRcSub.setText("Dongflix pilihkan satu judul buatmu.");
		tvRcSub.setTextColor(Color.parseColor("#94A3B8"));
		tvRcSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvRcSub.setTypeface(outfitFont, Typeface.NORMAL);
		rcCol.addView(tvRcSub);
		randomCard.addView(rcCol);

		TextView btnAcak = new TextView(this);
		btnAcak.setText("Acak");
		btnAcak.setTextColor(Color.parseColor("#0B0C10"));
		btnAcak.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		btnAcak.setTypeface(outfitFont, Typeface.BOLD);
		btnAcak.setPadding((int) (16 * d), (int) (9 * d), (int) (16 * d), (int) (9 * d));
		GradientDrawable acakBg = new GradientDrawable();
		acakBg.setColor(Color.parseColor("#67C5F7"));
		acakBg.setCornerRadius(100f);
		btnAcak.setBackground(acakBg);
		btnAcak.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (catalogList.isEmpty()) {
					DongflixToast.show(DonghuaSearchActivity.this, "Katalog belum siap");
					return;
				}
				HashMap<String, Object> pick = catalogList.get(new Random().nextInt(catalogList.size()));
				openWatchBySlug(safeStr(pick, "slug", ""));
			}
		});
		randomCard.addView(btnAcak);
		discContent.addView(randomCard);

		// 2. Pencarian Terakhir
		recentSection = new LinearLayout(this);
		recentSection.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams rsLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		rsLp.topMargin = (int) (18 * d);
		recentSection.setLayoutParams(rsLp);

		LinearLayout recentHead = new LinearLayout(this);
		recentHead.setOrientation(LinearLayout.HORIZONTAL);
		recentHead.setGravity(Gravity.CENTER_VERTICAL);

		TextView tvRecTitle = new TextView(this);
		tvRecTitle.setText("Pencarian Terakhir");
		tvRecTitle.setTextColor(Color.WHITE);
		tvRecTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvRecTitle.setTypeface(outfitFont, Typeface.BOLD);
		recentHead.addView(tvRecTitle);

		tvRecentCount = new TextView(this);
		tvRecentCount.setText("0");
		tvRecentCount.setTextColor(Color.parseColor("#94A3B8"));
		tvRecentCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvRecentCount.setTypeface(outfitFont, Typeface.NORMAL);
		LinearLayout.LayoutParams rcCntLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		rcCntLp.leftMargin = (int) (8 * d);
		tvRecentCount.setLayoutParams(rcCntLp);
		recentHead.addView(tvRecentCount);

		TextView tvClearAll = new TextView(this);
		tvClearAll.setText("Hapus Semua");
		tvClearAll.setTextColor(Color.parseColor("#38BDF8"));
		tvClearAll.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvClearAll.setTypeface(outfitFont, Typeface.BOLD);
		tvClearAll.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				recentQueries.clear();
				saveRecentQueries();
				renderRecentQueries();
			}
		});
		recentHead.addView(tvClearAll);
		recentSection.addView(recentHead);

		recentListContainer = new LinearLayout(this);
		recentListContainer.setOrientation(LinearLayout.VERTICAL);
		recentSection.addView(recentListContainer);
		discContent.addView(recentSection);

		// 3. Genre Populer
		TextView tvGenreTitle = new TextView(this);
		tvGenreTitle.setText("Genre Populer");
		tvGenreTitle.setTextColor(Color.WHITE);
		tvGenreTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvGenreTitle.setTypeface(outfitFont, Typeface.BOLD);
		LinearLayout.LayoutParams gtLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		gtLp.topMargin = (int) (20 * d);
		gtLp.bottomMargin = (int) (10 * d);
		tvGenreTitle.setLayoutParams(gtLp);
		discContent.addView(tvGenreTitle);

		HorizontalScrollView genreScroll = new HorizontalScrollView(this);
		genreScroll.setHorizontalScrollBarEnabled(false);
		LinearLayout genreRow = new LinearLayout(this);
		genreRow.setOrientation(LinearLayout.HORIZONTAL);
		String[] genres = new String[]{
			"Action", "Fantasy", "Cultivation", "Romance", "Adventure",
			"Martial Arts", "Comedy", "Mystery", "Sci-Fi"
		};
		for (final String g : genres) {
			TextView chip = new TextView(this);
			chip.setText(g);
			chip.setTextColor(Color.WHITE);
			chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			chip.setTypeface(outfitFont, Typeface.NORMAL);
			chip.setPadding((int) (16 * d), (int) (8 * d), (int) (16 * d), (int) (8 * d));
			GradientDrawable cBg = new GradientDrawable();
			cBg.setColor(Color.parseColor("#13161F"));
			cBg.setCornerRadius(100f);
			chip.setBackground(cBg);
			LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			cLp.rightMargin = (int) (8 * d);
			chip.setLayoutParams(cLp);
			chip.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					activeGenreFilter = g;
					refreshSearchState();
				}
			});
			genreRow.addView(chip);
		}
		genreScroll.addView(genreRow);
		discContent.addView(genreScroll);

		// 4. Baru Tayang (episode terbaru)
		LinearLayout btHead = new LinearLayout(this);
		btHead.setOrientation(LinearLayout.HORIZONTAL);
		btHead.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams bthLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		bthLp.topMargin = (int) (22 * d);
		bthLp.bottomMargin = (int) (10 * d);
		btHead.setLayoutParams(bthLp);

		TextView tvBtTitle = new TextView(this);
		tvBtTitle.setText("Baru Tayang");
		tvBtTitle.setTextColor(Color.WHITE);
		tvBtTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvBtTitle.setTypeface(outfitFont, Typeface.BOLD);
		btHead.addView(tvBtTitle);

		TextView tvBtSub = new TextView(this);
		tvBtSub.setText("  episode terbaru");
		tvBtSub.setTextColor(Color.parseColor("#64748B"));
		tvBtSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvBtSub.setTypeface(outfitFont, Typeface.NORMAL);
		btHead.addView(tvBtSub);
		discContent.addView(btHead);

		rvBaruTayang = new RecyclerView(this);
		rvBaruTayang.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
		rvBaruTayang.setNestedScrollingEnabled(false);
		discContent.addView(rvBaruTayang);

		// 5. Donghua Populer (di bawah Baru Tayang)
		LinearLayout popHead = new LinearLayout(this);
		popHead.setOrientation(LinearLayout.HORIZONTAL);
		popHead.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams phLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		phLp.topMargin = (int) (22 * d);
		phLp.bottomMargin = (int) (10 * d);
		popHead.setLayoutParams(phLp);

		TextView tvPopTitle = new TextView(this);
		tvPopTitle.setText("Donghua Populer");
		tvPopTitle.setTextColor(Color.WHITE);
		tvPopTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvPopTitle.setTypeface(outfitFont, Typeface.BOLD);
		popHead.addView(tvPopTitle);

		TextView tvPopSub = new TextView(this);
		tvPopSub.setText("  paling banyak ditonton");
		tvPopSub.setTextColor(Color.parseColor("#64748B"));
		tvPopSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvPopSub.setTypeface(outfitFont, Typeface.NORMAL);
		popHead.addView(tvPopSub);
		discContent.addView(popHead);

		rvDonghuaPopuler = new RecyclerView(this);
		rvDonghuaPopuler.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
		rvDonghuaPopuler.setNestedScrollingEnabled(false);
		discContent.addView(rvDonghuaPopuler);

		discoveryScroll.addView(discContent);
		root.addView(discoveryScroll);

		// Search Results Container (shown when query or filter is active)
		resultsContainer = new LinearLayout(this);
		resultsContainer.setOrientation(LinearLayout.VERTICAL);
		resultsContainer.setVisibility(View.GONE);
		resultsContainer.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
		));

		LinearLayout resHead = new LinearLayout(this);
		resHead.setOrientation(LinearLayout.HORIZONTAL);
		resHead.setGravity(Gravity.CENTER_VERTICAL);
		resHead.setPadding((int) (16 * d), (int) (2 * d), (int) (16 * d), (int) (10 * d));

		tvResultsHeader = new TextView(this);
		tvResultsHeader.setTextColor(Color.parseColor("#94A3B8"));
		tvResultsHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvResultsHeader.setTypeface(outfitFont, Typeface.NORMAL);
		tvResultsHeader.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		resHead.addView(tvResultsHeader);

		tvResetFilter = new TextView(this);
		tvResetFilter.setText("Reset Filter");
		tvResetFilter.setTextColor(Color.parseColor("#38BDF8"));
		tvResetFilter.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvResetFilter.setTypeface(outfitFont, Typeface.BOLD);
		tvResetFilter.setVisibility(View.GONE);
		tvResetFilter.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				activeGenreFilter = "";
				activeStatusFilter = "";
				refreshSearchState();
			}
		});
		resHead.addView(tvResetFilter);
		resultsContainer.addView(resHead);

		rvResults = new RecyclerView(this);
		rvResults.setLayoutManager(new GridLayoutManager(this, 3));
		rvResults.setPadding((int) (12 * d), 0, (int) (12 * d), (int) (20 * d));
		rvResults.setClipToPadding(false);
		resultsContainer.addView(rvResults, new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
		));
		root.addView(resultsContainer);

		setContentView(root);

		inputSearch.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) {
				refreshSearchState();
			}
			@Override public void afterTextChanged(Editable s) {}
		});
		inputSearch.setOnEditorActionListener(new TextView.OnEditorActionListener() {
			@Override public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
				if (actionId == EditorInfo.IME_ACTION_SEARCH) {
					String q = inputSearch.getText() != null ? inputSearch.getText().toString().trim() : "";
					if (!q.isEmpty()) addRecentQuery(q);
					hideKeyboard();
					return true;
				}
				return false;
			}
		});

		renderRecentQueries();
	}

	private void loadCatalog() {
		String cachedJson = DongflixPlayerManager.getInstance().cachedAllCatalogJson;
		if (cachedJson != null && !cachedJson.trim().isEmpty()) {
			parseCatalogJson(cachedJson);
			return;
		}
		if (rvBaruTayang != null) {
			shimmerHelper = new ShimmerHelper();
			rvBaruTayang.setAdapter(shimmerHelper.createHorizontalAdapter(5, 112, 160));
			shimmerHelper.start();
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
				} catch (Exception ignored) {}
			}
		});
	}

	private void parseCatalogJson(String json) {
		if (shimmerHelper != null) {
			shimmerHelper.stop();
			shimmerHelper = null;
		}
		try {
			ArrayList<HashMap<String, Object>> parsed = new Gson().fromJson(
				json, new TypeToken<ArrayList<HashMap<String, Object>>>(){}.getType()
			);
			if (parsed != null) {
				parsed.removeAll(Collections.singleton(null));
				catalogList = parsed;
			}
		} catch (Exception ignored) {}
		bindBaruTayang();
		bindDonghuaPopuler();
		refreshSearchState();
	}

	private void bindBaruTayang() {
		if (rvBaruTayang == null) return;
		final ArrayList<HashMap<String, Object>> slice = new ArrayList<>(
			catalogList.subList(0, Math.min(14, catalogList.size()))
		);
		rvBaruTayang.setAdapter(new DonghuaCardAdapter(slice, true, false));
	}

	private void bindDonghuaPopuler() {
		if (rvDonghuaPopuler == null) return;
		ArrayList<HashMap<String, Object>> cachedPop = null;
		try {
			String rawJson = getSharedPreferences("dongflix_popular_cache", MODE_PRIVATE)
				.getString("popular_dongflix_json", "");
			if (rawJson != null && !rawJson.trim().isEmpty()) {
				cachedPop = new Gson().fromJson(
					rawJson,
					new TypeToken<ArrayList<HashMap<String, Object>>>(){}.getType()
				);
			}
		} catch (Exception ignored) {}
		if (cachedPop != null && !cachedPop.isEmpty()) {
			rvDonghuaPopuler.setAdapter(new DonghuaCardAdapter(cachedPop, true, false));
			return;
		}
		ArrayList<HashMap<String, Object>> pop = new ArrayList<>(catalogList);
		Collections.sort(pop, new java.util.Comparator<HashMap<String, Object>>() {
			@Override public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
				long vA = parseSearchNum(a != null ? a.get("views") : null);
				long vB = parseSearchNum(b != null ? b.get("views") : null);
				return Long.compare(vB, vA);
			}
		});
		final ArrayList<HashMap<String, Object>> slice = new ArrayList<>(
			pop.subList(0, Math.min(14, pop.size()))
		);
		rvDonghuaPopuler.setAdapter(new DonghuaCardAdapter(slice, true, false));
	}

	private long parseSearchNum(Object o) {
		if (o == null) return 0L;
		try {
			String s = String.valueOf(o).replaceAll("[^0-9]", "");
			return s.isEmpty() ? 0L : Long.parseLong(s);
		} catch (Exception e) {
			return 0L;
		}
	}

	private void refreshSearchState() {
		String q = inputSearch.getText() != null ? inputSearch.getText().toString().trim() : "";
		btnClearSearch.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);

		boolean hasFilter = !activeGenreFilter.isEmpty() || !activeStatusFilter.isEmpty();
		if (q.isEmpty() && !hasFilter) {
			discoveryScroll.setVisibility(View.VISIBLE);
			resultsContainer.setVisibility(View.GONE);
			return;
		}

		discoveryScroll.setVisibility(View.GONE);
		resultsContainer.setVisibility(View.VISIBLE);
		tvResetFilter.setVisibility(hasFilter ? View.VISIBLE : View.GONE);

		String qLow = q.toLowerCase(Locale.US);
		String gLow = activeGenreFilter.toLowerCase(Locale.US);
		String sLow = activeStatusFilter.toLowerCase(Locale.US);
		ArrayList<HashMap<String, Object>> filtered = new ArrayList<>();
		for (HashMap<String, Object> item : catalogList) {
			String title = safeStr(item, "title", "").toLowerCase(Locale.US);
			String genres = safeStr(item, "genres", "").toLowerCase(Locale.US);
			String status = safeStr(item, "status", "").toLowerCase(Locale.US);
			if (!qLow.isEmpty() && !title.contains(qLow) && !genres.contains(qLow)) continue;
			if (!gLow.isEmpty() && !genres.contains(gLow)) continue;
			if (!sLow.isEmpty() && !status.contains(sLow)) continue;
			filtered.add(item);
		}

		StringBuilder headTxt = new StringBuilder();
		headTxt.append(filtered.size()).append(" hasil");
		if (!activeGenreFilter.isEmpty()) headTxt.append(" • ").append(activeGenreFilter);
		if (!activeStatusFilter.isEmpty()) headTxt.append(" • ").append(activeStatusFilter);
		tvResultsHeader.setText(headTxt.toString());
		rvResults.setAdapter(new DonghuaCardAdapter(filtered, false, !q.isEmpty()));
	}

	private void openFilterSheet() {
		final float d = getResources().getDisplayMetrics().density;
		final com.google.android.material.bottomsheet.BottomSheetDialog dlg =
			new com.google.android.material.bottomsheet.BottomSheetDialog(this);
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (16 * d), (int) (18 * d), (int) (24 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111622"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Filter Donghua");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
		tvTitle.setTypeface(outfitFont, Typeface.BOLD);
		root.addView(tvTitle);

		TextView tvStLbl = new TextView(this);
		tvStLbl.setText("Status");
		tvStLbl.setTextColor(Color.parseColor("#94A3B8"));
		tvStLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvStLbl.setPadding(0, (int) (14 * d), 0, (int) (8 * d));
		root.addView(tvStLbl);

		LinearLayout stRow = new LinearLayout(this);
		stRow.setOrientation(LinearLayout.HORIZONTAL);
		String[] statuses = new String[]{"", "Ongoing", "Completed"};
		String[] statusLabels = new String[]{"Semua", "Ongoing", "Completed"};
		for (int i = 0; i < statuses.length; i++) {
			final String stVal = statuses[i];
			boolean sel = stVal.equalsIgnoreCase(activeStatusFilter);
			TextView chip = buildFilterChip(statusLabels[i], sel, d);
			chip.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					activeStatusFilter = stVal;
					dlg.dismiss();
					refreshSearchState();
				}
			});
			stRow.addView(chip);
		}
		root.addView(stRow);

		TextView tvGnLbl = new TextView(this);
		tvGnLbl.setText("Genre");
		tvGnLbl.setTextColor(Color.parseColor("#94A3B8"));
		tvGnLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvGnLbl.setPadding(0, (int) (14 * d), 0, (int) (8 * d));
		root.addView(tvGnLbl);

		HorizontalScrollView gScroll = new HorizontalScrollView(this);
		gScroll.setHorizontalScrollBarEnabled(false);
		LinearLayout gRow = new LinearLayout(this);
		gRow.setOrientation(LinearLayout.HORIZONTAL);
		String[] genres = new String[]{"", "Action", "Fantasy", "Cultivation", "Romance", "Adventure", "Martial Arts", "Comedy"};
		for (final String gVal : genres) {
			boolean sel = gVal.equalsIgnoreCase(activeGenreFilter);
			TextView chip = buildFilterChip(gVal.isEmpty() ? "Semua" : gVal, sel, d);
			chip.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					activeGenreFilter = gVal;
					dlg.dismiss();
					refreshSearchState();
				}
			});
			gRow.addView(chip);
		}
		gScroll.addView(gRow);
		root.addView(gScroll);

		dlg.setContentView(root);
		dlg.show();
	}

	private TextView buildFilterChip(String label, boolean selected, float d) {
		TextView tv = new TextView(this);
		tv.setText(label);
		tv.setTextColor(selected ? Color.parseColor("#0B0C10") : Color.WHITE);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tv.setTypeface(outfitFont, selected ? Typeface.BOLD : Typeface.NORMAL);
		tv.setPadding((int) (14 * d), (int) (7 * d), (int) (14 * d), (int) (7 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(selected ? Color.parseColor("#38BDF8") : Color.parseColor("#181C26"));
		bg.setCornerRadius(100f);
		tv.setBackground(bg);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.rightMargin = (int) (8 * d);
		tv.setLayoutParams(lp);
		return tv;
	}

	private void loadRecentQueries() {
		recentQueries.clear();
		try {
			SharedPreferences sp = getSharedPreferences(PREF_SEARCH, Context.MODE_PRIVATE);
			JSONArray arr = new JSONArray(sp.getString(KEY_RECENT, "[]"));
			for (int i = 0; i < arr.length(); i++) {
				String s = arr.optString(i, "").trim();
				if (!s.isEmpty()) recentQueries.add(s);
			}
		} catch (Exception ignored) {}
	}

	private void saveRecentQueries() {
		try {
			JSONArray arr = new JSONArray();
			for (String s : recentQueries) arr.put(s);
			getSharedPreferences(PREF_SEARCH, Context.MODE_PRIVATE)
				.edit().putString(KEY_RECENT, arr.toString()).apply();
		} catch (Exception ignored) {}
	}

	@Override
	public void onBackPressed() {
		setResult(RESULT_OK);
		super.onBackPressed();
	}

	private void addRecentQuery(String q) {
		String clean = q.trim();
		if (clean.isEmpty()) return;
		recentQueries.remove(clean);
		recentQueries.add(0, clean);
		while (recentQueries.size() > 5) recentQueries.remove(recentQueries.size() - 1);
		saveRecentQueries();
		renderRecentQueries();
	}

	private void renderRecentQueries() {
		if (recentSection == null || recentListContainer == null) return;
		recentListContainer.removeAllViews();
		tvRecentCount.setText(String.valueOf(recentQueries.size()));
		if (recentQueries.isEmpty()) {
			recentSection.setVisibility(View.GONE);
			return;
		}
		recentSection.setVisibility(View.VISIBLE);
		float d = getResources().getDisplayMetrics().density;
		int maxShow = Math.min(5, recentQueries.size());
		for (int i = 0; i < maxShow; i++) {
			final String q = recentQueries.get(i);
			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			row.setPadding(0, (int) (10 * d), 0, (int) (10 * d));

			ImageView ivIcon = new ImageView(this);
			ivIcon.setImageResource(R.drawable.ic_history);
			ivIcon.setColorFilter(Color.parseColor("#64748B"), PorterDuff.Mode.SRC_IN);
			LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(
				(int) (16 * d), (int) (16 * d)
			);
			icLp.rightMargin = (int) (12 * d);
			ivIcon.setLayoutParams(icLp);
			row.addView(ivIcon);

			TextView tvQ = new TextView(this);
			tvQ.setText(q);
			tvQ.setTextColor(Color.WHITE);
			tvQ.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			tvQ.setTypeface(outfitFont, Typeface.NORMAL);
			tvQ.setMaxLines(1);
			tvQ.setEllipsize(TextUtils.TruncateAt.END);
			tvQ.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			row.addView(tvQ);

			TextView tvFill = new TextView(this);
			tvFill.setText("↖");
			tvFill.setTextColor(Color.parseColor("#CBD5E1"));
			tvFill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
			tvFill.setPadding((int) (10 * d), 0, (int) (10 * d), 0);
			tvFill.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					inputSearch.setText(q);
					inputSearch.setSelection(q.length());
				}
			});
			row.addView(tvFill);

			TextView tvDel = new TextView(this);
			tvDel.setText("✕");
			tvDel.setTextColor(Color.parseColor("#94A3B8"));
			tvDel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			tvDel.setPadding((int) (8 * d), 0, (int) (2 * d), 0);
			tvDel.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					recentQueries.remove(q);
					saveRecentQueries();
					renderRecentQueries();
				}
			});
			row.addView(tvDel);

			row.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					inputSearch.setText(q);
					inputSearch.setSelection(q.length());
					refreshSearchState();
				}
			});
			recentListContainer.addView(row);

			if (i < maxShow - 1) {
				View div = new View(this);
				div.setBackgroundColor(Color.parseColor("#14FFFFFF"));
				recentListContainer.addView(div, new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d))
				));
			}
		}
	}

	private void openWatchBySlug(String slug) {
		openDetail(slug, "", "", "", "", "", "");
	}

	private void openDetail(String slug, String title, String cover, String banner, String status, String rating, String latestEpisode) {
		if (slug == null || slug.trim().isEmpty()) return;
		hideKeyboard();
		StreamExtractorHelper.prefetchForSlug(slug.trim());
		Intent intent = new Intent(this, DetailActivity.class);
		intent.putExtra("slug", slug.trim());
		if (title != null && !title.isEmpty()) intent.putExtra("title", title);
		if (cover != null && !cover.isEmpty()) intent.putExtra("cover", cover);
		if (banner != null && !banner.isEmpty()) intent.putExtra("banner", banner);
		if (status != null && !status.isEmpty()) intent.putExtra("status", status);
		if (rating != null && !rating.isEmpty()) intent.putExtra("rating", rating);
		if (latestEpisode != null && !latestEpisode.isEmpty()) intent.putExtra("latest_episode", latestEpisode);
		startActivity(intent);
		overridePendingTransition(R.anim.slide_up_enter, R.anim.no_anim);
	}

	private void hideKeyboard() {
		if (inputSearch == null) return;
		InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
		if (imm != null) imm.hideSoftInputFromWindow(inputSearch.getWindowToken(), 0);
	}

	private String safeStr(HashMap<String, Object> m, String key, String fb) {
		if (m == null) return fb;
		Object v = m.get(key);
		return v != null ? v.toString().trim() : fb;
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

	private class DonghuaCardAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
		private final ArrayList<HashMap<String, Object>> items;
		private final boolean horizontal;
		private final boolean saveQueryOnClick;

		DonghuaCardAdapter(ArrayList<HashMap<String, Object>> items, boolean horizontal, boolean saveQueryOnClick) {
			this.items = items;
			this.horizontal = horizontal;
			this.saveQueryOnClick = saveQueryOnClick;
		}

		@NonNull @Override
		public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
			float d = parent.getResources().getDisplayMetrics().density;
			LinearLayout card = new LinearLayout(parent.getContext());
			card.setOrientation(LinearLayout.VERTICAL);
			if (horizontal) {
				RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams((int) (112 * d), ViewGroup.LayoutParams.WRAP_CONTENT);
				lp.rightMargin = (int) (10 * d);
				card.setLayoutParams(lp);
			} else {
				RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				lp.setMargins((int) (4 * d), 0, (int) (4 * d), (int) (14 * d));
				card.setLayoutParams(lp);
			}

			FrameLayout imgWrap = new FrameLayout(parent.getContext());
			imgWrap.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (152 * d)));
			GradientDrawable clipBg = new GradientDrawable();
			clipBg.setColor(Color.parseColor("#181C26"));
			clipBg.setCornerRadius(12 * d);
			imgWrap.setBackground(clipBg);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) imgWrap.setClipToOutline(true);

			ImageView iv = new ImageView(parent.getContext());
			iv.setId(android.R.id.icon);
			iv.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
			imgWrap.addView(iv);

			TextView tvBaru = new TextView(parent.getContext());
			tvBaru.setId(android.R.id.text2);
			tvBaru.setText("BARU");
			tvBaru.setTextColor(Color.WHITE);
			tvBaru.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
			tvBaru.setTypeface(outfitFont, Typeface.BOLD);
			tvBaru.setPadding((int) (7 * d), (int) (2 * d), (int) (7 * d), (int) (2 * d));
			GradientDrawable bBg = new GradientDrawable();
			bBg.setColor(Color.parseColor("#0095F6"));
			bBg.setCornerRadius(100f);
			tvBaru.setBackground(bBg);
			FrameLayout.LayoutParams bLp = new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START
			);
			bLp.setMargins((int) (6 * d), (int) (6 * d), 0, 0);
			tvBaru.setLayoutParams(bLp);
			tvBaru.setVisibility(horizontal ? View.VISIBLE : View.GONE);
			imgWrap.addView(tvBaru);

			TextView tvEps = new TextView(parent.getContext());
			tvEps.setId(android.R.id.summary);
			tvEps.setTextColor(Color.WHITE);
			tvEps.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
			tvEps.setTypeface(outfitFont, Typeface.BOLD);
			tvEps.setPadding((int) (7 * d), (int) (3 * d), (int) (7 * d), (int) (3 * d));
			GradientDrawable eBg = new GradientDrawable();
			eBg.setColor(Color.parseColor("#B30B0C10"));
			eBg.setCornerRadius(100f);
			tvEps.setBackground(eBg);
			FrameLayout.LayoutParams eLp = new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START
			);
			eLp.setMargins((int) (6 * d), 0, (int) (6 * d), (int) (6 * d));
			tvEps.setLayoutParams(eLp);
			imgWrap.addView(tvEps);

			card.addView(imgWrap);

			TextView tvTitle = new TextView(parent.getContext());
			tvTitle.setId(android.R.id.text1);
			tvTitle.setTextColor(Color.WHITE);
			tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			tvTitle.setTypeface(outfitFont, Typeface.BOLD);
			tvTitle.setMaxLines(2);
			tvTitle.setEllipsize(TextUtils.TruncateAt.END);
			LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			tLp.topMargin = (int) (6 * d);
			tvTitle.setLayoutParams(tLp);
			card.addView(tvTitle);

			return new RecyclerView.ViewHolder(card) {};
		}

		@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
			final HashMap<String, Object> item = items.get(position);
			ImageView iv = holder.itemView.findViewById(android.R.id.icon);
			TextView tvTitle = holder.itemView.findViewById(android.R.id.text1);
			TextView tvEps = holder.itemView.findViewById(android.R.id.summary);

			String title = safeStr(item, "title", "Donghua");
			String cover = safeStr(item, "cover", "");
			String ep = safeStr(item, "latest_episode", safeStr(item, "episode", ""));
			String currentQuery = (saveQueryOnClick && inputSearch != null && inputSearch.getText() != null)
				? inputSearch.getText().toString().trim() : "";
			tvTitle.setText(highlightQueryInTitle(title, currentQuery));
			if (!ep.isEmpty()) {
				tvEps.setVisibility(View.VISIBLE);
				tvEps.setText(ep.toLowerCase(Locale.US).startsWith("eps") ? ep : ("Eps " + ep));
			} else {
				tvEps.setVisibility(View.GONE);
			}
			if (!cover.isEmpty()) Glide.with(DonghuaSearchActivity.this).load(cover).into(iv);
			else iv.setImageResource(R.drawable.default_image);

			holder.itemView.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					if (saveQueryOnClick && inputSearch != null && inputSearch.getText() != null) {
						String q = inputSearch.getText().toString().trim();
						if (!q.isEmpty()) addRecentQuery(q);
					}
					openDetail(
						safeStr(item, "slug", ""),
						title,
						cover,
						safeStr(item, "banner", safeStr(item, "bannerUrl", safeStr(item, "banner_url", ""))),
						safeStr(item, "status", ""),
						safeStr(item, "rating", safeStr(item, "score", "")),
						ep
					);
				}
			});
		}

		@Override public int getItemCount() { return items.size(); }
	}
}
