package com.dongflix;

import android.content.Intent;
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
import android.widget.HorizontalScrollView;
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
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

public class DetailActivity extends AppCompatActivity {

	private static final String CATALOG_URL = "https://dongflix-api1.zahrulmo01.workers.dev/";
	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
	private static final ExecutorService CATALOG_EXECUTOR = Executors.newSingleThreadExecutor();
	private static volatile String cachedCatalogJson = "";
	private static volatile long cachedCatalogAtMs = 0L;

	private static final int BG_DARK = 0xFF0B0C10;
	private static final int CARD_BG = 0xFF12141A;
	private static final int CARD_STROKE = 0xFF2B303C;
	private static final int TEXT_PRIMARY = 0xFFF8FAFC;
	private static final int TEXT_SECONDARY = 0xFF94A3B8;

	private static final int EPISODES_PER_TAB = 50;

	private String currentSlug = "";
	private String currentTitle = "Donghua";
	private String currentCover = "";
	private String currentBanner = "";
	private String currentStatus = "";
	private String cachedEpisodesJson = "";
	private String historyEpisodeLabel = "";
	private int historyEpisodeIndex = -1;
	private int activeEpisodeTab = 0;
	private boolean historyTabAutoSelected = false;
	private boolean isFavoriteSaved = false;
	private boolean isSynopsisExpanded = false;
	private boolean isNewestFirst = false;
	private boolean isEpisodeGridMode = true;

	private float d;
	private int accentColor;
	private ImageView ivBackdrop;
	private ImageView ivPoster;
	private TextView tvTitle;
	private TextView tvSubMeta;
	private LinearLayout metaRow;
	private HorizontalScrollView genreScroll;
	private LinearLayout genreRow;
	private LinearLayout synCard;
	private TextView tvSynopsis;
	private TextView btnToggleSynopsis;
	private TextView tvWatchLabel;
	private FrameLayout btnSave;
	private ImageView ivSaveIcon;
	private TextView tvHistoryHint;
	private TextView tvEpisodeCount;
	private TextView btnSortEpisodes;
	private ImageView btnEpGrid;
	private ImageView btnEpList;
	private HorizontalScrollView episodeTabScroll;
	private LinearLayout episodeTabRow;
	private ProgressBar episodeLoading;
	private LinearLayout episodeListContainer;
	private LinearLayout synSkeleton;
	private LinearLayout epSkeleton;
	private SkeletonPlaceholderHelper skeletonHelper;
	private boolean synLoaded = false;
	private boolean epLoaded = false;
	private FrameLayout collapsingToolbar;
	private TextView tvToolbarTitle;
	private View toolbarDivider;
	private final ArrayList<JSONObject> episodes = new ArrayList<>();

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		d = getResources().getDisplayMetrics().density;
		accentColor = ThemeAccentHelper.getPrimaryColor(this);
		isEpisodeGridMode = getSharedPreferences("dongflix_prefs", MODE_PRIVATE).getBoolean("detail_episode_grid", true);

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			Window w = getWindow();
			w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
			w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			w.setStatusBarColor(Color.TRANSPARENT);
			w.setNavigationBarColor(BG_DARK);
			w.getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
			);
		}

		currentSlug = safeExtra("slug", "");
		if (currentSlug.isEmpty()) {
			DongflixToast.show(this, "Donghua tidak ditemukan");
			finish();
			return;
		}
		currentTitle = safeExtra("title", "Donghua");
		currentCover = normalizeImgUrl(safeExtra("cover", ""));
		currentBanner = normalizeImgUrl(safeExtra("banner", ""));
		String previewStatus = safeExtra("status", "");
		currentStatus = previewStatus;
		String previewRating = safeExtra("rating", "");
		String previewEp = safeExtra("latest_episode", "");

		setContentView(buildUi());
		applyPreview(currentTitle, currentCover, currentBanner, previewStatus, previewRating, previewEp);
		StreamExtractorHelper.prefetchForSlug(currentSlug);
		loadCatalogMeta();
		loadEpisodes();
		loadWatchHistory();
		loadFavoriteState();
	}

	@Override
	protected void onResume() {
		super.onResume();
		if (!currentSlug.isEmpty()) {
			loadWatchHistory();
			loadFavoriteState();
		}
	}

	@Override
	protected void onDestroy() {
		if (skeletonHelper != null) skeletonHelper.stop();
		super.onDestroy();
	}

	private View buildUi() {
		FrameLayout root = new FrameLayout(this);
		root.setBackgroundColor(BG_DARK);

		ScrollView scroll = new ScrollView(this);
		scroll.setFillViewport(true);
		scroll.setVerticalScrollBarEnabled(false);

		LinearLayout content = new LinearLayout(this);
		content.setOrientation(LinearLayout.VERTICAL);
		content.setPadding(0, 0, 0, (int) (40 * d));

		// Full-bleed banner hero
		FrameLayout hero = new FrameLayout(this);
		hero.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (332 * d)
		));

		ivBackdrop = new ImageView(this);
		ivBackdrop.setScaleType(ImageView.ScaleType.CENTER_CROP);
		hero.addView(ivBackdrop, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Soft cinematic vertical gradient scrim
		View grad = new View(this);
		grad.setBackground(new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{0x440B0C10, 0x660B0C10, 0xD90B0C10, BG_DARK}
		));
		hero.addView(grad, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Subtle horizontal vignette for title readability
		View sideGrad = new View(this);
		sideGrad.setBackground(new GradientDrawable(
			GradientDrawable.Orientation.LEFT_RIGHT,
			new int[]{0x550B0C10, 0x000B0C10, 0x330B0C10}
		));
		hero.addView(sideGrad, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		LinearLayout heroInfo = new LinearLayout(this);
		heroInfo.setOrientation(LinearLayout.HORIZONTAL);
		heroInfo.setGravity(Gravity.BOTTOM);
		heroInfo.setPadding((int) (16 * d), 0, (int) (16 * d), (int) (18 * d));
		FrameLayout.LayoutParams heroInfoLp = new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
		);

		FrameLayout posterCard = new FrameLayout(this);
		GradientDrawable posterBg = new GradientDrawable();
		posterBg.setColor(CARD_BG);
		posterBg.setCornerRadius(14 * d);
		posterBg.setStroke(Math.max(1, (int) (1.2f * d)), 0x33FFFFFF);
		posterCard.setBackground(posterBg);
		posterCard.setClipToOutline(true);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			posterCard.setElevation(8 * d);
		}
		ivPoster = new ImageView(this);
		ivPoster.setScaleType(ImageView.ScaleType.CENTER_CROP);
		posterCard.addView(ivPoster, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		heroInfo.addView(posterCard, new LinearLayout.LayoutParams((int) (112 * d), (int) (158 * d)));

		LinearLayout titleCol = new LinearLayout(this);
		titleCol.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		tcLp.leftMargin = (int) (14 * d);
		titleCol.setLayoutParams(tcLp);

		metaRow = new LinearLayout(this);
		metaRow.setOrientation(LinearLayout.HORIZONTAL);
		LinearLayout.LayoutParams mrLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		mrLp.bottomMargin = (int) (8 * d);
		metaRow.setLayoutParams(mrLp);
		titleCol.addView(metaRow);

		tvTitle = new TextView(this);
		tvTitle.setTextColor(TEXT_PRIMARY);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
		tvTitle.setTypeface(fontBold());
		tvTitle.setMaxLines(3);
		tvTitle.setEllipsize(TextUtils.TruncateAt.END);
		tvTitle.setLineSpacing(2 * d, 1f);
		titleCol.addView(tvTitle);

		tvSubMeta = new TextView(this);
		tvSubMeta.setTextColor(0xFFCBD5E1);
		tvSubMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
		tvSubMeta.setTypeface(fontRegular());
		tvSubMeta.setVisibility(View.GONE);
		LinearLayout.LayoutParams smLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		smLp.topMargin = (int) (6 * d);
		titleCol.addView(tvSubMeta, smLp);

		heroInfo.addView(titleCol);
		hero.addView(heroInfo, heroInfoLp);
		content.addView(hero);

		// Primary CTA row (Watch Now / Lanjut Nonton Eps X + Save icon)
		LinearLayout ctaRow = new LinearLayout(this);
		ctaRow.setOrientation(LinearLayout.HORIZONTAL);
		ctaRow.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams ctaRowLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (48 * d)
		);
		ctaRowLp.leftMargin = (int) (16 * d);
		ctaRowLp.rightMargin = (int) (16 * d);
		ctaRowLp.topMargin = (int) (2 * d);

		LinearLayout btnWatch = new LinearLayout(this);
		btnWatch.setOrientation(LinearLayout.HORIZONTAL);
		btnWatch.setGravity(Gravity.CENTER);
		GradientDrawable ctaBg = new GradientDrawable(
			GradientDrawable.Orientation.LEFT_RIGHT,
			new int[]{accentColor, darkenColor(accentColor, 0.84f)}
		);
		ctaBg.setCornerRadius(14 * d);
		btnWatch.setBackground(ctaBg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			btnWatch.setElevation(4 * d);
		}
		ImageView ivPlay = new ImageView(this);
		ivPlay.setImageResource(R.drawable.ic_player_play);
		ivPlay.setColorFilter(Color.WHITE);
		LinearLayout.LayoutParams playLp = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
		playLp.rightMargin = (int) (8 * d);
		btnWatch.addView(ivPlay, playLp);

		tvWatchLabel = new TextView(this);
		tvWatchLabel.setText("Tonton Sekarang");
		tvWatchLabel.setTextColor(Color.WHITE);
		tvWatchLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvWatchLabel.setTypeface(fontBold());
		btnWatch.addView(tvWatchLabel);

		LinearLayout.LayoutParams ctaLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
		btnWatch.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				openWatch();
			}
		});
		ctaRow.addView(btnWatch, ctaLp);

		btnSave = new FrameLayout(this);
		ivSaveIcon = new ImageView(this);
		ivSaveIcon.setImageResource(R.drawable.ic_watch_save);
		ivSaveIcon.setColorFilter(TEXT_PRIMARY);
		FrameLayout.LayoutParams saveIconLp = new FrameLayout.LayoutParams(
			(int) (22 * d), (int) (22 * d), Gravity.CENTER
		);
		btnSave.addView(ivSaveIcon, saveIconLp);
		btnSave.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				toggleFavorite();
			}
		});
		LinearLayout.LayoutParams saveBtnLp = new LinearLayout.LayoutParams((int) (48 * d), ViewGroup.LayoutParams.MATCH_PARENT);
		saveBtnLp.leftMargin = (int) (10 * d);
		ctaRow.addView(btnSave, saveBtnLp);
		refreshSaveVisuals();

		content.addView(ctaRow, ctaRowLp);

		tvHistoryHint = new TextView(this);
		tvHistoryHint.setTextColor(TEXT_SECONDARY);
		tvHistoryHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvHistoryHint.setTypeface(fontRegular());
		tvHistoryHint.setGravity(Gravity.CENTER);
		tvHistoryHint.setVisibility(View.GONE);
		LinearLayout.LayoutParams hhLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		hhLp.topMargin = (int) (6 * d);
		content.addView(tvHistoryHint, hhLp);

		// Genres row
		genreScroll = new HorizontalScrollView(this);
		genreScroll.setHorizontalScrollBarEnabled(false);
		genreScroll.setVisibility(View.GONE);
		genreScroll.setPadding((int) (16 * d), 0, (int) (16 * d), 0);
		genreScroll.setClipToPadding(false);
		genreRow = new LinearLayout(this);
		genreRow.setOrientation(LinearLayout.HORIZONTAL);
		genreScroll.addView(genreRow);
		LinearLayout.LayoutParams gsLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		gsLp.topMargin = (int) (14 * d);
		content.addView(genreScroll, gsLp);

		// Synopsis card
		synCard = new LinearLayout(this);
		synCard.setOrientation(LinearLayout.VERTICAL);
		synCard.setPadding((int) (14 * d), (int) (14 * d), (int) (14 * d), (int) (12 * d));
		GradientDrawable synBg = new GradientDrawable();
		synBg.setColor(CARD_BG);
		synBg.setCornerRadius(14 * d);
		synBg.setStroke(Math.max(1, (int) d), CARD_STROKE);
		synCard.setBackground(synBg);
		LinearLayout.LayoutParams synCardLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		synCardLp.leftMargin = (int) (16 * d);
		synCardLp.rightMargin = (int) (16 * d);
		synCardLp.topMargin = (int) (16 * d);

		TextView synLabel = new TextView(this);
		synLabel.setText("Sinopsis");
		synLabel.setTextColor(TEXT_PRIMARY);
		synLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		synLabel.setTypeface(fontMedium());
		synCard.addView(synLabel);

		skeletonHelper = new SkeletonPlaceholderHelper();

		synSkeleton = new LinearLayout(this);
		synSkeleton.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams skLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		skLp.topMargin = (int) (8 * d);
		View sBar1 = skeletonHelper.block(this, ViewGroup.LayoutParams.MATCH_PARENT, (int) (13 * d), 6f);
		((LinearLayout.LayoutParams) sBar1.getLayoutParams()).bottomMargin = (int) (8 * d);
		View sBar2 = skeletonHelper.block(this, ViewGroup.LayoutParams.MATCH_PARENT, (int) (13 * d), 6f);
		((LinearLayout.LayoutParams) sBar2.getLayoutParams()).bottomMargin = (int) (8 * d);
		View sBar3 = skeletonHelper.block(this, (int) (180 * d), (int) (13 * d), 6f);
		synSkeleton.addView(sBar1);
		synSkeleton.addView(sBar2);
		synSkeleton.addView(sBar3);
		synCard.addView(synSkeleton, skLp);

		tvSynopsis = new TextView(this);
		tvSynopsis.setText("");
		tvSynopsis.setTextColor(0xFFCBD5E1);
		tvSynopsis.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvSynopsis.setTypeface(fontRegular());
		tvSynopsis.setLineSpacing(3.5f * d, 1.05f);
		tvSynopsis.setMaxLines(4);
		tvSynopsis.setEllipsize(TextUtils.TruncateAt.END);
		tvSynopsis.setVisibility(View.GONE);
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		sLp.topMargin = (int) (6 * d);
		synCard.addView(tvSynopsis, sLp);

		btnToggleSynopsis = new TextView(this);
		btnToggleSynopsis.setText("Selengkapnya");
		btnToggleSynopsis.setTextColor(accentColor);
		btnToggleSynopsis.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		btnToggleSynopsis.setTypeface(fontMedium());
		btnToggleSynopsis.setVisibility(View.GONE);
		btnToggleSynopsis.setPadding(0, (int) (6 * d), 0, 0);
		View.OnClickListener toggleSynClick = new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (btnToggleSynopsis.getVisibility() != View.VISIBLE) return;
				isSynopsisExpanded = !isSynopsisExpanded;
				tvSynopsis.setMaxLines(isSynopsisExpanded ? Integer.MAX_VALUE : 4);
				tvSynopsis.setEllipsize(isSynopsisExpanded ? null : TextUtils.TruncateAt.END);
				btnToggleSynopsis.setText(isSynopsisExpanded ? "Sembunyikan" : "Selengkapnya");
			}
		};
		btnToggleSynopsis.setOnClickListener(toggleSynClick);
		tvSynopsis.setOnClickListener(toggleSynClick);
		synCard.addView(btnToggleSynopsis);
		content.addView(synCard, synCardLp);

		// Episode list header
		LinearLayout epHeader = new LinearLayout(this);
		epHeader.setOrientation(LinearLayout.HORIZONTAL);
		epHeader.setGravity(Gravity.CENTER_VERTICAL);
		epHeader.setPadding((int) (16 * d), (int) (20 * d), (int) (16 * d), (int) (10 * d));

		TextView epLabel = new TextView(this);
		epLabel.setText("Daftar Episode");
		epLabel.setTextColor(TEXT_PRIMARY);
		epLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
		epLabel.setTypeface(fontMedium());
		epHeader.addView(epLabel);

		tvEpisodeCount = new TextView(this);
		tvEpisodeCount.setTextColor(TEXT_SECONDARY);
		tvEpisodeCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvEpisodeCount.setTypeface(fontRegular());
		LinearLayout.LayoutParams ecLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		ecLp.leftMargin = (int) (8 * d);
		epHeader.addView(tvEpisodeCount, ecLp);

		int pillHeight = (int) (34 * d);

		btnSortEpisodes = new TextView(this);
		btnSortEpisodes.setText("Terlama");
		btnSortEpisodes.setTextColor(TEXT_PRIMARY);
		btnSortEpisodes.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		btnSortEpisodes.setTypeface(fontMedium());
		btnSortEpisodes.setGravity(Gravity.CENTER);
		btnSortEpisodes.setPadding((int) (14 * d), 0, (int) (14 * d), 0);
		GradientDrawable sortBg = new GradientDrawable();
		sortBg.setColor(CARD_BG);
		sortBg.setCornerRadius(999f);
		sortBg.setStroke(Math.max(1, (int) d), CARD_STROKE);
		btnSortEpisodes.setBackground(sortBg);
		btnSortEpisodes.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				isNewestFirst = !isNewestFirst;
				activeEpisodeTab = 0;
				btnSortEpisodes.setText(isNewestFirst ? "Terbaru" : "Terlama");
				renderEpisodeTabs();
				renderEpisodes();
			}
		});
		epHeader.addView(btnSortEpisodes, new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, pillHeight
		));

		LinearLayout modeToggle = new LinearLayout(this);
		modeToggle.setOrientation(LinearLayout.HORIZONTAL);
		modeToggle.setGravity(Gravity.CENTER_VERTICAL);
		modeToggle.setPadding((int) (3 * d), (int) (3 * d), (int) (3 * d), (int) (3 * d));
		GradientDrawable mtBg = new GradientDrawable();
		mtBg.setColor(CARD_BG);
		mtBg.setCornerRadius(999f);
		mtBg.setStroke(Math.max(1, (int) d), CARD_STROKE);
		modeToggle.setBackground(mtBg);
		LinearLayout.LayoutParams mtLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, pillHeight
		);
		mtLp.leftMargin = (int) (8 * d);

		btnEpGrid = new ImageView(this);
		btnEpGrid.setImageResource(R.drawable.ic_ep_grid);
		btnEpGrid.setPadding((int) (7 * d), (int) (5 * d), (int) (7 * d), (int) (5 * d));
		btnEpGrid.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (isEpisodeGridMode) return;
				isEpisodeGridMode = true;
				getSharedPreferences("dongflix_prefs", MODE_PRIVATE).edit().putBoolean("detail_episode_grid", true).apply();
				refreshEpisodeModeToggle();
				renderEpisodes();
			}
		});
		modeToggle.addView(btnEpGrid, new LinearLayout.LayoutParams((int) (32 * d), ViewGroup.LayoutParams.MATCH_PARENT));

		btnEpList = new ImageView(this);
		btnEpList.setImageResource(R.drawable.ic_ep_list);
		btnEpList.setPadding((int) (7 * d), (int) (5 * d), (int) (7 * d), (int) (5 * d));
		btnEpList.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (!isEpisodeGridMode) return;
				isEpisodeGridMode = false;
				getSharedPreferences("dongflix_prefs", MODE_PRIVATE).edit().putBoolean("detail_episode_grid", false).apply();
				refreshEpisodeModeToggle();
				renderEpisodes();
			}
		});
		modeToggle.addView(btnEpList, new LinearLayout.LayoutParams((int) (32 * d), ViewGroup.LayoutParams.MATCH_PARENT));
		refreshEpisodeModeToggle();

		epHeader.addView(modeToggle, mtLp);
		content.addView(epHeader);

		// Episode range tabs (1-50, 51-100, ...)
		episodeTabScroll = new HorizontalScrollView(this);
		episodeTabScroll.setHorizontalScrollBarEnabled(false);
		episodeTabScroll.setVisibility(View.GONE);
		episodeTabScroll.setPadding((int) (16 * d), 0, (int) (16 * d), (int) (10 * d));
		episodeTabScroll.setClipToPadding(false);
		episodeTabRow = new LinearLayout(this);
		episodeTabRow.setOrientation(LinearLayout.HORIZONTAL);
		episodeTabScroll.addView(episodeTabRow);
		content.addView(episodeTabScroll, new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		episodeLoading = new ProgressBar(this);
		episodeLoading.setVisibility(View.GONE);
		content.addView(episodeLoading, new LinearLayout.LayoutParams(1, 1));

		epSkeleton = new LinearLayout(this);
		epSkeleton.setOrientation(LinearLayout.VERTICAL);
		epSkeleton.setPadding((int) (16 * d), (int) (4 * d), (int) (16 * d), 0);
		for (int r = 0; r < 3; r++) {
			LinearLayout skRow = new LinearLayout(this);
			skRow.setOrientation(LinearLayout.HORIZONTAL);
			LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			srLp.bottomMargin = (int) (8 * d);
			for (int c = 0; c < 4; c++) {
				View cellSk = skeletonHelper.block(this, 0, (int) (42 * d), 10f);
				LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, (int) (42 * d), 1f);
				if (c < 3) cLp.rightMargin = (int) (8 * d);
				skRow.addView(cellSk, cLp);
			}
			epSkeleton.addView(skRow, srLp);
		}
		content.addView(epSkeleton);
		skeletonHelper.start();

		episodeListContainer = new LinearLayout(this);
		episodeListContainer.setOrientation(LinearLayout.VERTICAL);
		episodeListContainer.setPadding((int) (16 * d), 0, (int) (16 * d), 0);
		content.addView(episodeListContainer);

		scroll.addView(content);
		root.addView(scroll, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Collapsing sticky toolbar
		int statusTop = getStatusBarHeight();
		int toolbarContentH = (int) (56 * d);
		collapsingToolbar = new FrameLayout(this);
		collapsingToolbar.setBackgroundColor(Color.TRANSPARENT);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			collapsingToolbar.setElevation(6 * d);
		}

		LinearLayout barRow = new LinearLayout(this);
		barRow.setOrientation(LinearLayout.HORIZONTAL);
		barRow.setGravity(Gravity.CENTER_VERTICAL);
		barRow.setPadding((int) (14 * d), statusTop, (int) (16 * d), 0);

		ImageView btnBack = new ImageView(this);
		btnBack.setImageResource(R.drawable.ic_back_arrow);
		btnBack.setColorFilter(Color.WHITE);
		btnBack.setPadding((int) (10 * d), (int) (10 * d), (int) (10 * d), (int) (10 * d));
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(0x990B0C10);
		backBg.setStroke(Math.max(1, (int) d), 0x33FFFFFF);
		btnBack.setBackground(backBg);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				finish();
			}
		});
		barRow.addView(btnBack, new LinearLayout.LayoutParams((int) (40 * d), (int) (40 * d)));

		tvToolbarTitle = new TextView(this);
		tvToolbarTitle.setText(currentTitle);
		tvToolbarTitle.setTextColor(TEXT_PRIMARY);
		tvToolbarTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
		tvToolbarTitle.setTypeface(fontBold());
		tvToolbarTitle.setSingleLine(true);
		tvToolbarTitle.setEllipsize(TextUtils.TruncateAt.END);
		tvToolbarTitle.setAlpha(0f);
		tvToolbarTitle.setTranslationY(8 * d);
		LinearLayout.LayoutParams ttLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		ttLp.leftMargin = (int) (12 * d);
		barRow.addView(tvToolbarTitle, ttLp);

		collapsingToolbar.addView(barRow, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		toolbarDivider = new View(this);
		toolbarDivider.setBackgroundColor(0xFF2B303C);
		toolbarDivider.setAlpha(0f);
		collapsingToolbar.addView(toolbarDivider, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) d), Gravity.BOTTOM
		));

		root.addView(collapsingToolbar, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, statusTop + toolbarContentH, Gravity.TOP
		));

		final float collapseStart = 140f * d;
		final float collapseEnd = 235f * d;
		final ScrollView finalScroll = scroll;
		finalScroll.getViewTreeObserver().addOnScrollChangedListener(new android.view.ViewTreeObserver.OnScrollChangedListener() {
			@Override public void onScrollChanged() {
				if (collapsingToolbar == null) return;
				int sy = finalScroll.getScrollY();
				float t = (sy - collapseStart) / (collapseEnd - collapseStart);
				if (t < 0f) t = 0f;
				else if (t > 1f) t = 1f;
				int bgAlpha = Math.round(t * 245f);
				collapsingToolbar.setBackgroundColor(Color.argb(bgAlpha, 0x0B, 0x0C, 0x10));
				toolbarDivider.setAlpha(t);
				tvToolbarTitle.setAlpha(t);
				tvToolbarTitle.setTranslationY((1f - t) * 8f * d);
			}
		});

		return root;
	}

	private void applyPreview(String title, String cover, String banner, String status, String rating, String ep) {
		if (!title.isEmpty()) {
			tvTitle.setText(title);
			if (tvToolbarTitle != null) tvToolbarTitle.setText(title);
		}
		String heroImg = !banner.isEmpty() ? banner : cover;
		if (!cover.isEmpty()) {
			Glide.with(this).load(cover).placeholder(R.drawable.default_image).error(R.drawable.default_image).into(ivPoster);
		} else {
			ivPoster.setImageResource(R.drawable.default_image);
		}
		if (!heroImg.isEmpty()) {
			Glide.with(this).load(heroImg).centerCrop().into(ivBackdrop);
		}
		metaRow.removeAllViews();
		if (!status.isEmpty()) addMetaChip(status, 0xCC1E3A5F, 0xFF93C5FD);
		if (!rating.isEmpty() && !"0".equals(rating)) addMetaChip("★ " + rating, 0xCC3A2E14, 0xFFFDE047);
		if (!ep.isEmpty()) addMetaChip(ep.toLowerCase(Locale.US).startsWith("eps") ? ep : ("Eps " + ep), 0xCC12141A, 0xFFCBD5E1);
	}

	private void loadCatalogMeta() {
		long now = System.currentTimeMillis();
		if (!cachedCatalogJson.isEmpty() && (now - cachedCatalogAtMs) < 5 * 60 * 1000L) {
			bindCatalogMeta(cachedCatalogJson);
			return;
		}
		CATALOG_EXECUTOR.execute(new Runnable() {
			@Override public void run() {
				HttpURLConnection conn = null;
				String json = "";
				try {
					conn = (HttpURLConnection) new URL(CATALOG_URL).openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(6000);
					conn.setReadTimeout(7000);
					conn.setRequestProperty("User-Agent", "Mozilla/5.0");
					if (conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
						BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
						StringBuilder sb = new StringBuilder();
						String line;
						while ((line = br.readLine()) != null) sb.append(line);
						br.close();
						json = sb.toString().trim();
						if (!json.isEmpty()) {
							cachedCatalogJson = json;
							cachedCatalogAtMs = System.currentTimeMillis();
						}
					}
				} catch (Throwable ignored) {
				} finally {
					if (conn != null) conn.disconnect();
				}
				final String finalJson = json;
				runOnUiThread(new Runnable() {
					@Override public void run() {
						if (isFinishing() || isDestroyed()) return;
						bindCatalogMeta(finalJson);
					}
				});
			}
		});
	}

	private void hideSynopsisSkeleton() {
		synLoaded = true;
		if (synSkeleton != null) synSkeleton.setVisibility(View.GONE);
		if (tvSynopsis != null) tvSynopsis.setVisibility(View.VISIBLE);
		if (synLoaded && epLoaded && skeletonHelper != null) skeletonHelper.stop();
	}

	private void hideEpisodeSkeleton() {
		epLoaded = true;
		if (epSkeleton != null) epSkeleton.setVisibility(View.GONE);
		if (episodeLoading != null) episodeLoading.setVisibility(View.GONE);
		if (synLoaded && epLoaded && skeletonHelper != null) skeletonHelper.stop();
	}

	private void bindCatalogMeta(String raw) {
		hideSynopsisSkeleton();
		try {
			if (raw == null || raw.isEmpty()) {
				tvSynopsis.setText("Sinopsis belum tersedia.");
				return;
			}
			JSONArray arr = new JSONArray(raw);
			JSONObject found = null;
			for (int i = 0; i < arr.length(); i++) {
				JSONObject o = arr.optJSONObject(i);
				if (o != null && currentSlug.equalsIgnoreCase(o.optString("slug", "").trim())) {
					found = o;
					break;
				}
			}
			if (found == null) {
				if ("Memuat sinopsis...".contentEquals(tvSynopsis.getText())) {
					tvSynopsis.setText("Sinopsis belum tersedia.");
				}
				return;
			}

			String title = firstNonEmpty(found, "title", "name");
			if (!title.isEmpty()) {
				currentTitle = title;
				tvTitle.setText(title);
				if (tvToolbarTitle != null) tvToolbarTitle.setText(title);
			}

			String cover = normalizeImgUrl(firstNonEmpty(found, "cover", "poster", "image"));
			if (!cover.isEmpty()) {
				currentCover = cover;
				Glide.with(this).load(cover).placeholder(R.drawable.default_image).error(R.drawable.default_image).into(ivPoster);
			}

			String banner = normalizeImgUrl(firstNonEmpty(found, "banner", "bannerUrl", "banner_url", "backdrop"));
			if (!banner.isEmpty()) {
				currentBanner = banner;
				Glide.with(this).load(banner).centerCrop().into(ivBackdrop);
			} else if (!currentCover.isEmpty() && currentBanner.isEmpty()) {
				Glide.with(this).load(currentCover).centerCrop().into(ivBackdrop);
			}

			String status = firstNonEmpty(found, "status");
			if (!status.isEmpty()) currentStatus = status;
			String rating = firstNonEmpty(found, "rating", "score");
			String type = firstNonEmpty(found, "type");
			String released = firstNonEmpty(found, "released", "release", "year");
			String duration = firstNonEmpty(found, "duration");

			metaRow.removeAllViews();
			if (!status.isEmpty()) addMetaChip(status, 0xCC1E3A5F, 0xFF93C5FD);
			if (!rating.isEmpty() && !"0".equals(rating)) addMetaChip("★ " + rating, 0xCC3A2E14, 0xFFFDE047);
			if (!type.isEmpty()) addMetaChip(type, 0xCC12141A, 0xFFCBD5E1);

			ArrayList<String> subParts = new ArrayList<>();
			if (!released.isEmpty()) subParts.add(released);
			if (!duration.isEmpty()) {
				String num = duration.replaceAll("[^0-9]", "");
				subParts.add(!num.isEmpty() ? (num + " menit/eps") : duration);
			}
			if (!subParts.isEmpty()) {
				tvSubMeta.setText(TextUtils.join("  •  ", subParts));
				tvSubMeta.setVisibility(View.VISIBLE);
			}

			final String synopsis = cleanSynopsisText(firstNonEmpty(found, "synopsis", "description", "summary"));
			if (!synopsis.isEmpty()) {
				isSynopsisExpanded = false;
				tvSynopsis.setMaxLines(4);
				tvSynopsis.setEllipsize(TextUtils.TruncateAt.END);
				tvSynopsis.setText(synopsis);
				btnToggleSynopsis.setText("Selengkapnya");
				tvSynopsis.post(new Runnable() {
					@Override public void run() {
						android.text.Layout layout = tvSynopsis.getLayout();
						boolean truncated;
						if (layout != null && layout.getLineCount() > 0) {
							truncated = layout.getLineCount() > 4
								|| layout.getEllipsisCount(layout.getLineCount() - 1) > 0;
						} else {
							truncated = synopsis.length() > 160;
						}
						btnToggleSynopsis.setVisibility(truncated ? View.VISIBLE : View.GONE);
					}
				});
			} else {
				btnToggleSynopsis.setVisibility(View.GONE);
				tvSynopsis.setText("Sinopsis belum tersedia.");
			}

			JSONArray genresArr = found.optJSONArray("genres");
			if (genresArr != null && genresArr.length() > 0) {
				genreRow.removeAllViews();
				for (int i = 0; i < genresArr.length(); i++) {
					Object g = genresArr.opt(i);
					String gName = g instanceof JSONObject ? ((JSONObject) g).optString("name", "") : String.valueOf(g);
					gName = gName.trim();
					if (!gName.isEmpty()) addGenreChip(gName);
				}
				if (genreRow.getChildCount() > 0) genreScroll.setVisibility(View.VISIBLE);
			}
		} catch (Throwable ignored) {
			if ("Memuat sinopsis...".contentEquals(tvSynopsis.getText())) {
				tvSynopsis.setText("Sinopsis belum tersedia.");
			}
		}
	}

	private void loadEpisodes() {
		StreamExtractorHelper.fetchDetailJson(currentSlug, new StreamExtractorHelper.DetailJsonCallback() {
			@Override public void onResult(final String json) {
				runOnUiThread(new Runnable() {
					@Override public void run() {
						if (isFinishing() || isDestroyed()) return;
						hideEpisodeSkeleton();
						if (json == null || json.trim().isEmpty()) {
							renderEpisodes();
							return;
						}
						cachedEpisodesJson = json;
						try {
							String trimmed = json.trim();
							JSONArray arr = null;
							if (trimmed.startsWith("[")) {
								arr = new JSONArray(trimmed);
							} else if (trimmed.startsWith("{")) {
								JSONObject obj = new JSONObject(trimmed);
								arr = obj.optJSONArray("episodes");
								if (arr == null) arr = obj.optJSONArray("data");
							}
							episodes.clear();
							if (arr != null) {
								for (int i = 0; i < arr.length(); i++) {
									JSONObject ep = arr.optJSONObject(i);
									if (ep != null) episodes.add(ep);
								}
							}
							sortEpisodesAscending();
						} catch (Throwable ignored) {}
						tvEpisodeCount.setText(episodes.isEmpty() ? "" : "(" + episodes.size() + ")");
						renderEpisodeTabs();
						renderEpisodes();
					}
				});
			}
		});
	}

	private void sortEpisodesAscending() {
		if (episodes.size() <= 1) return;
		final ArrayList<JSONObject> orig = new ArrayList<>(episodes);
		java.util.Collections.sort(episodes, new java.util.Comparator<JSONObject>() {
			@Override public int compare(JSONObject a, JSONObject b) {
				double ka = parseEpisodeSortKey(a, orig.indexOf(a) + 1);
				double kb = parseEpisodeSortKey(b, orig.indexOf(b) + 1);
				int cmp = Double.compare(ka, kb);
				if (cmp != 0) return cmp;
				return Integer.compare(orig.indexOf(a), orig.indexOf(b));
			}
		});
	}

	private double parseEpisodeSortKey(JSONObject ep, int fallbackNum) {
		String lbl = formatEpisodeLabel(ep, fallbackNum);
		try {
			return Double.parseDouble(lbl);
		} catch (Throwable ignored) {
			return fallbackNum;
		}
	}

	private String normalizeEpToken(String raw) {
		if (raw == null) return "";
		String s = raw.trim();
		if (s.isEmpty()) return "";
		java.util.regex.Matcher epMatcher = java.util.regex.Pattern
			.compile("(?i)\\b(?:episodes?|eps?|ep)\\s*\\.?\\s*(\\d+(?:\\.\\d+)?)")
			.matcher(s);
		String lastEp = "";
		while (epMatcher.find()) lastEp = epMatcher.group(1);
		if (lastEp != null && !lastEp.isEmpty()) s = lastEp;
		if (s.matches("^\\d+$")) {
			try { return String.valueOf(Integer.parseInt(s)); } catch (Throwable ignored) {}
		}
		if (s.matches("^\\d+\\.\\d+$")) {
			try {
				double v = Double.parseDouble(s);
				if (v == Math.floor(v)) return String.valueOf((int) v);
				return s;
			} catch (Throwable ignored) {}
		}
		return s;
	}

	private boolean isEpisodeWatched(int sortedIdx, String epLabel) {
		String normHistory = normalizeEpToken(historyEpisodeLabel);
		if (!normHistory.isEmpty()) {
			return normHistory.equals(normalizeEpToken(epLabel));
		}
		return historyEpisodeIndex >= 0 && sortedIdx == historyEpisodeIndex;
	}

	private void loadWatchHistory() {
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user == null) return;
		String email = user.getEmail();
		String userKey = (email != null && !email.trim().isEmpty())
			? email.trim().toLowerCase(Locale.US).replace(".", ",")
			: user.getUid();
		if (userKey == null || userKey.isEmpty() || currentSlug.isEmpty()) return;

		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("user_history")
			.child(userKey)
			.child(currentSlug)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed() || !snap.exists()) return;
					Object epObj = snap.child("episode").getValue();
					Object idxObj = snap.child("episodeIndex").getValue();
					String rawEp = epObj != null ? epObj.toString().trim() : "";
					String cleanEp = normalizeEpToken(rawEp.replaceAll("(?i)^(?:episodes?|eps?|ep)\\s*\\.?\\s*", "").trim());
					int idx = -1;
					if (idxObj != null) {
						try { idx = (int) Long.parseLong(idxObj.toString().trim()); } catch (Throwable ignored) {}
					}
					historyEpisodeIndex = idx;
					if (!cleanEp.isEmpty()) {
						historyEpisodeLabel = cleanEp;
					} else if (idx >= 0) {
						historyEpisodeLabel = String.valueOf(idx + 1);
					}
					historyTabAutoSelected = false;
					if (!historyEpisodeLabel.isEmpty()) {
						tvWatchLabel.setText("Lanjut Nonton Eps " + historyEpisodeLabel);
						tvHistoryHint.setText("Terakhir ditonton: Episode " + historyEpisodeLabel);
						tvHistoryHint.setVisibility(View.VISIBLE);
						if (!episodes.isEmpty()) {
							renderEpisodeTabs();
							renderEpisodes();
						}
					}
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private void loadFavoriteState() {
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user == null || currentSlug.isEmpty()) return;
		String email = user.getEmail();
		String userKey = (email != null && !email.trim().isEmpty())
			? email.trim().toLowerCase(Locale.US).replace(".", ",")
			: user.getUid();
		if (userKey == null || userKey.isEmpty()) return;

		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("user_favorites")
			.child(userKey)
			.child(currentSlug)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed()) return;
					isFavoriteSaved = snap.exists() && snap.getValue() != null;
					refreshSaveVisuals();
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private void toggleFavorite() {
		if (currentSlug.isEmpty()) return;
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user == null) {
			DongflixToast.show(this, "Silakan login untuk menyimpan ke favorit");
			return;
		}
		String email = user.getEmail();
		String userKey = (email != null && !email.trim().isEmpty())
			? email.trim().toLowerCase(Locale.US).replace(".", ",")
			: user.getUid();
		if (userKey == null || userKey.isEmpty()) return;

		com.google.firebase.database.DatabaseReference favRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("user_favorites")
			.child(userKey)
			.child(currentSlug);

		if (isFavoriteSaved) {
			favRef.removeValue();
			isFavoriteSaved = false;
			refreshSaveVisuals();
			DongflixToast.show(this, "Dihapus dari favorit");
		} else {
			java.util.HashMap<String, Object> favData = new java.util.HashMap<>();
			favData.put("slug", currentSlug);
			favData.put("title", !currentTitle.isEmpty() ? currentTitle : currentSlug);
			favData.put("cover", currentCover);
			favData.put("status", currentStatus);
			favData.put("savedAt", System.currentTimeMillis());
			favRef.setValue(favData);
			isFavoriteSaved = true;
			refreshSaveVisuals();
			DongflixToast.show(this, "Tersimpan ke favorit");
		}
	}

	private void refreshSaveVisuals() {
		if (btnSave == null || ivSaveIcon == null) return;
		GradientDrawable bg = new GradientDrawable();
		bg.setCornerRadius(14 * d);
		if (isFavoriteSaved) {
			bg.setColor(withAlpha(accentColor, 0x33));
			bg.setStroke(Math.max(2, (int) (1.2f * d)), accentColor);
			ivSaveIcon.setImageResource(R.drawable.ic_watch_saved);
			ivSaveIcon.setColorFilter(accentColor);
		} else {
			bg.setColor(CARD_BG);
			bg.setStroke(Math.max(1, (int) d), CARD_STROKE);
			ivSaveIcon.setImageResource(R.drawable.ic_watch_save);
			ivSaveIcon.setColorFilter(TEXT_PRIMARY);
		}
		btnSave.setBackground(bg);
	}

	private void renderEpisodeTabs() {
		if (episodeTabScroll == null || episodeTabRow == null) return;
		int total = episodes.size();
		if (total <= 0) {
			episodeTabScroll.setVisibility(View.GONE);
			return;
		}
		int tabCount = (int) Math.ceil(total / (double) EPISODES_PER_TAB);

		// Auto-select tab containing last-watched episode once
		if (!historyTabAutoSelected && (historyEpisodeIndex >= 0 || !historyEpisodeLabel.isEmpty())) {
			for (int i = 0; i < total; i++) {
				String lbl = formatEpisodeLabel(episodes.get(i), i + 1);
				if (isEpisodeWatched(i, lbl)) {
					int displayPos = isNewestFirst ? (total - 1 - i) : i;
					activeEpisodeTab = Math.max(0, Math.min(tabCount - 1, displayPos / EPISODES_PER_TAB));
					historyTabAutoSelected = true;
					break;
				}
			}
		}
		if (activeEpisodeTab >= tabCount) activeEpisodeTab = tabCount - 1;
		if (activeEpisodeTab < 0) activeEpisodeTab = 0;

		ArrayList<Integer> ordered = new ArrayList<>();
		for (int i = 0; i < total; i++) ordered.add(i);
		if (isNewestFirst) Collections.reverse(ordered);

		episodeTabRow.removeAllViews();
		for (int t = 0; t < tabCount; t++) {
			final int tabIdx = t;
			int sliceStart = t * EPISODES_PER_TAB;
			int sliceEnd = Math.min(total - 1, (t + 1) * EPISODES_PER_TAB - 1);
			int firstReal = ordered.get(sliceStart);
			int lastReal = ordered.get(sliceEnd);
			String firstLbl = formatEpisodeLabel(episodes.get(firstReal), firstReal + 1);
			String lastLbl = formatEpisodeLabel(episodes.get(lastReal), lastReal + 1);
			String tabLabel = firstLbl.equals(lastLbl) ? firstLbl : (firstLbl + "-" + lastLbl);
			boolean selected = (t == activeEpisodeTab);

			TextView tab = new TextView(this);
			tab.setText(tabLabel);
			tab.setTextColor(selected ? Color.WHITE : TEXT_SECONDARY);
			tab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			tab.setTypeface(selected ? fontBold() : fontMedium());
			tab.setPadding((int) (14 * d), (int) (7 * d), (int) (14 * d), (int) (7 * d));
			GradientDrawable tBg = new GradientDrawable();
			tBg.setCornerRadius(999f);
			if (selected) {
				tBg.setColor(withAlpha(accentColor, 0x38));
				tBg.setStroke(Math.max(1, (int) (1.2f * d)), accentColor);
			} else {
				tBg.setColor(CARD_BG);
				tBg.setStroke(Math.max(1, (int) d), CARD_STROKE);
			}
			tab.setBackground(tBg);
			LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			tLp.rightMargin = (int) (8 * d);
			tab.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					if (activeEpisodeTab == tabIdx) return;
					activeEpisodeTab = tabIdx;
					renderEpisodeTabs();
					renderEpisodes();
				}
			});
			episodeTabRow.addView(tab, tLp);
		}
		episodeTabScroll.setVisibility(View.VISIBLE);
	}

	private void refreshEpisodeModeToggle() {
		if (btnEpGrid == null || btnEpList == null) return;
		GradientDrawable activeBg = new GradientDrawable();
		activeBg.setCornerRadius(999f);
		activeBg.setColor(withAlpha(accentColor, 0x3D));

		if (isEpisodeGridMode) {
			btnEpGrid.setBackground(activeBg);
			btnEpGrid.setColorFilter(Color.WHITE);
			btnEpList.setBackground(null);
			btnEpList.setColorFilter(TEXT_SECONDARY);
		} else {
			btnEpList.setBackground(activeBg);
			btnEpList.setColorFilter(Color.WHITE);
			btnEpGrid.setBackground(null);
			btnEpGrid.setColorFilter(TEXT_SECONDARY);
		}
	}

	private void renderEpisodes() {
		episodeListContainer.removeAllViews();
		if (episodes.isEmpty()) {
			TextView empty = new TextView(this);
			empty.setText("Belum ada episode tersedia.");
			empty.setTextColor(TEXT_SECONDARY);
			empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
			empty.setPadding(0, (int) (12 * d), 0, (int) (12 * d));
			episodeListContainer.addView(empty);
			return;
		}
		ArrayList<Integer> indices = new ArrayList<>();
		for (int i = 0; i < episodes.size(); i++) indices.add(i);
		if (isNewestFirst) Collections.reverse(indices);

		int start = Math.max(0, activeEpisodeTab * EPISODES_PER_TAB);
		int end = Math.min(indices.size(), start + EPISODES_PER_TAB);
		int countInTab = Math.max(0, end - start);

		if (!isEpisodeGridMode) {
			for (int i = 0; i < countInTab; i++) {
				int realIdx = indices.get(start + i);
				JSONObject ep = episodes.get(realIdx);
				String numLabel = formatEpisodeLabel(ep, realIdx + 1);
				String rawTitle = firstNonEmpty(ep, "title", "name");
				String cleanSub = rawTitle
					.replaceAll("(?i)^.*?\\b(?:episode|eps?|ep)\\s*\\.?\\s*\\d+(?:\\.\\d+)?\\s*[:\\-–—]?\\s*", "")
					.trim();
				boolean isCurrentHistory = isEpisodeWatched(realIdx, numLabel);

				LinearLayout row = new LinearLayout(this);
				row.setOrientation(LinearLayout.HORIZONTAL);
				row.setGravity(Gravity.CENTER_VERTICAL);
				row.setPadding((int) (10 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
				GradientDrawable rBg = new GradientDrawable();
				if (isCurrentHistory) {
					rBg.setColor(withAlpha(accentColor, 0x20));
					rBg.setStroke(Math.max(1, (int) (1.2f * d)), accentColor);
				} else {
					rBg.setColor(CARD_BG);
					rBg.setStroke(Math.max(1, (int) d), CARD_STROKE);
				}
				rBg.setCornerRadius(14 * d);
				row.setBackground(rBg);

				// Left sleek stacked EP badge
				LinearLayout badgeCol = new LinearLayout(this);
				badgeCol.setOrientation(LinearLayout.VERTICAL);
				badgeCol.setGravity(Gravity.CENTER);
				GradientDrawable bBg = new GradientDrawable();
				bBg.setCornerRadius(10 * d);
				bBg.setColor(isCurrentHistory ? withAlpha(accentColor, 0x33) : 0xFF1A1D26);
				bBg.setStroke(Math.max(1, (int) (0.8f * d)), isCurrentHistory ? withAlpha(accentColor, 0x80) : 0xFF282D3A);
				badgeCol.setBackground(bBg);

				TextView tvEpTiny = new TextView(this);
				tvEpTiny.setText("EP");
				tvEpTiny.setTextColor(isCurrentHistory ? accentColor : 0xFF64748B);
				tvEpTiny.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f);
				tvEpTiny.setTypeface(fontBold());
				tvEpTiny.setGravity(Gravity.CENTER);
				tvEpTiny.setPadding(0, 0, 0, 0);
				tvEpTiny.setIncludeFontPadding(false);
				badgeCol.addView(tvEpTiny, new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
				));

				TextView tvEpNum = new TextView(this);
				tvEpNum.setText(numLabel);
				tvEpNum.setTextColor(isCurrentHistory ? Color.WHITE : TEXT_PRIMARY);
				tvEpNum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
				tvEpNum.setTypeface(fontBold());
				tvEpNum.setGravity(Gravity.CENTER);
				tvEpNum.setPadding(0, 0, 0, 0);
				tvEpNum.setIncludeFontPadding(false);
				tvEpNum.setSingleLine(true);
				badgeCol.addView(tvEpNum, new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
				));

				row.addView(badgeCol, new LinearLayout.LayoutParams((int) (44 * d), (int) (42 * d)));

				LinearLayout textCol = new LinearLayout(this);
				textCol.setOrientation(LinearLayout.VERTICAL);
				LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
				tLp.leftMargin = (int) (12 * d);
				tLp.rightMargin = (int) (10 * d);

				TextView tvEpTitle = new TextView(this);
				tvEpTitle.setText("Episode " + numLabel);
				tvEpTitle.setTextColor(isCurrentHistory ? Color.WHITE : TEXT_PRIMARY);
				tvEpTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
				tvEpTitle.setTypeface(isCurrentHistory ? fontBold() : fontMedium());
				tvEpTitle.setSingleLine(true);
				tvEpTitle.setEllipsize(TextUtils.TruncateAt.END);
				textCol.addView(tvEpTitle);

				String epDate = formatEpisodeDate(ep);
				String subLine = "";
				int subColor = TEXT_SECONDARY;
				if (isCurrentHistory) {
					subLine = !epDate.isEmpty() ? ("Terakhir ditonton  •  " + epDate) : "Terakhir ditonton";
					subColor = accentColor;
				} else if (!epDate.isEmpty()) {
					subLine = epDate;
				} else if (!cleanSub.isEmpty() && !cleanSub.equalsIgnoreCase(currentTitle) && !cleanSub.matches("(?i)^sub\\s*indo.*")) {
					subLine = cleanSub;
				} else if (!currentTitle.isEmpty()) {
					subLine = currentTitle;
				}
				if (!subLine.isEmpty()) {
					TextView tvSub = new TextView(this);
					tvSub.setText(subLine);
					tvSub.setTextColor(subColor);
					tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
					tvSub.setTypeface(isCurrentHistory ? fontMedium() : fontRegular());
					tvSub.setSingleLine(true);
					tvSub.setEllipsize(TextUtils.TruncateAt.END);
					LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
						ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
					);
					subLp.topMargin = (int) (2 * d);
					textCol.addView(tvSub, subLp);
				}
				row.addView(textCol, tLp);

				// Right circular play button
				FrameLayout playCircle = new FrameLayout(this);
				GradientDrawable pcBg = new GradientDrawable();
				pcBg.setShape(GradientDrawable.OVAL);
				pcBg.setColor(isCurrentHistory ? accentColor : 0xFF1D222E);
				if (!isCurrentHistory) pcBg.setStroke(Math.max(1, (int) (0.8f * d)), 0xFF2B303C);
				playCircle.setBackground(pcBg);
				ImageView ivPlay = new ImageView(this);
				ivPlay.setImageResource(R.drawable.ic_player_play);
				ivPlay.setColorFilter(isCurrentHistory ? Color.WHITE : 0xFFCBD5E1);
				FrameLayout.LayoutParams pLp = new FrameLayout.LayoutParams((int) (13 * d), (int) (13 * d), Gravity.CENTER);
				pLp.leftMargin = (int) (1.2f * d);
				playCircle.addView(ivPlay, pLp);
				row.addView(playCircle, new LinearLayout.LayoutParams((int) (32 * d), (int) (32 * d)));

				LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				rowLp.bottomMargin = (int) (8 * d);
				row.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						openWatch();
					}
				});
				episodeListContainer.addView(row, rowLp);
			}
			return;
		}

		int cols = 4;
		LinearLayout row = null;
		for (int i = 0; i < countInTab; i++) {
			if (i % cols == 0) {
				row = new LinearLayout(this);
				row.setOrientation(LinearLayout.HORIZONTAL);
				LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				rLp.bottomMargin = (int) (8 * d);
				episodeListContainer.addView(row, rLp);
			}
			int realIdx = indices.get(start + i);
			JSONObject ep = episodes.get(realIdx);
			String label = formatEpisodeLabel(ep, realIdx + 1);
			boolean isCurrentHistory = isEpisodeWatched(realIdx, label);

			TextView cell = new TextView(this);
			cell.setText(label);
			cell.setTextColor(isCurrentHistory ? Color.WHITE : TEXT_PRIMARY);
			cell.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
			cell.setTypeface(isCurrentHistory ? fontBold() : fontMedium());
			cell.setGravity(Gravity.CENTER);
			cell.setPadding(0, 0, 0, 0);
			cell.setIncludeFontPadding(false);
			cell.setSingleLine(true);
			cell.setEllipsize(TextUtils.TruncateAt.END);
			GradientDrawable bg = new GradientDrawable();
			if (isCurrentHistory) {
				bg.setColor(withAlpha(accentColor, 0x38));
				bg.setStroke(Math.max(2, (int) (1.4f * d)), accentColor);
			} else {
				bg.setColor(CARD_BG);
				bg.setStroke(Math.max(1, (int) d), CARD_STROKE);
			}
			bg.setCornerRadius(10 * d);
			cell.setBackground(bg);

			LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, (int) (42 * d), 1f);
			if (i % cols < cols - 1) cLp.rightMargin = (int) (8 * d);
			cell.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					openWatch();
				}
			});
			row.addView(cell, cLp);
		}
		int rem = countInTab % cols;
		if (rem != 0 && row != null) {
			for (int k = rem; k < cols; k++) {
				View spacer = new View(this);
				LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, 1, 1f);
				if (k < cols - 1) sLp.rightMargin = (int) (8 * d);
				row.addView(spacer, sLp);
			}
		}
	}

	private String formatEpisodeLabel(JSONObject ep, int fallbackNum) {
		String num = firstNonEmpty(ep, "number", "episode_number", "episode", "ep");
		if (!num.isEmpty()) {
			String cleaned = num.replaceAll("(?i)^(?:episodes?|eps?|ep)\\s*\\.?\\s*", "").trim();
			if (cleaned.matches("^\\d+(?:\\.\\d+)?$")) return cleaned;
		}
		String title = firstNonEmpty(ep, "title", "name");
		if (!title.isEmpty()) {
			java.util.regex.Matcher epMatcher = java.util.regex.Pattern
				.compile("(?i)\\b(?:episodes?|eps?|ep)\\s*\\.?\\s*(\\d+(?:\\.\\d+)?)")
				.matcher(title);
			String lastEpMatch = "";
			while (epMatcher.find()) {
				lastEpMatch = epMatcher.group(1);
			}
			if (lastEpMatch != null && !lastEpMatch.isEmpty()) return lastEpMatch;

			java.util.regex.Matcher numMatcher = java.util.regex.Pattern
				.compile("\\d+(?:\\.\\d+)?")
				.matcher(title);
			String lastNonYear = "";
			String lastAny = "";
			while (numMatcher.find()) {
				String token = numMatcher.group();
				lastAny = token;
				if (!token.matches("^(?:19|20)\\d{2}$")) {
					lastNonYear = token;
				}
			}
			if (!lastNonYear.isEmpty()) return lastNonYear;
			if (!lastAny.isEmpty()) return lastAny;
		}
		return String.valueOf(fallbackNum);
	}

	private String formatEpisodeDate(JSONObject ep) {
		String raw = firstNonEmpty(
			ep,
			"date", "release_date", "releaseDate", "released",
			"published_at", "publishedAt", "created_at", "createdAt",
			"uploaded_at", "updated_at", "time"
		);
		if (raw.isEmpty()) return "";
		String[] months = new String[]{"Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};
		// Epoch millis / seconds
		if (raw.matches("^\\d{10,13}$")) {
			try {
				long ts = Long.parseLong(raw);
				if (raw.length() == 10) ts *= 1000L;
				java.util.Calendar cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Jakarta"));
				cal.setTimeInMillis(ts);
				return cal.get(java.util.Calendar.DAY_OF_MONTH) + " " + months[cal.get(java.util.Calendar.MONTH)] + " " + cal.get(java.util.Calendar.YEAR);
			} catch (Throwable ignored) {}
		}
		// ISO yyyy-MM-dd or yyyy-MM-ddTHH:mm:ss...
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d{4})-(\\d{2})-(\\d{2})").matcher(raw);
		if (m.find()) {
			try {
				int y = Integer.parseInt(m.group(1));
				int mo = Integer.parseInt(m.group(2));
				int day = Integer.parseInt(m.group(3));
				if (mo >= 1 && mo <= 12) return day + " " + months[mo - 1] + " " + y;
			} catch (Throwable ignored) {}
		}
		return raw;
	}

	private void addMetaChip(String text, int bgColor, int textColor) {
		TextView chip = new TextView(this);
		chip.setText(text);
		chip.setTextColor(textColor);
		chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		chip.setTypeface(fontMedium());
		chip.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(bgColor);
		bg.setCornerRadius(999f);
		bg.setStroke(Math.max(1, (int) (0.7f * d)), 0x26FFFFFF);
		chip.setBackground(bg);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.rightMargin = (int) (6 * d);
		metaRow.addView(chip, lp);
	}

	private void addGenreChip(String text) {
		TextView chip = new TextView(this);
		chip.setText(text);
		chip.setTextColor(0xFFE2E8F0);
		chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		chip.setTypeface(fontRegular());
		chip.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(CARD_BG);
		bg.setCornerRadius(999f);
		bg.setStroke(Math.max(1, (int) d), CARD_STROKE);
		chip.setBackground(bg);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.rightMargin = (int) (7 * d);
		genreRow.addView(chip, lp);
	}

	private void openWatch() {
		if (!cachedEpisodesJson.isEmpty()) {
			DongflixPlayerManager.getInstance().cachedEpisodesJson = cachedEpisodesJson;
		}
		Intent intent = new Intent(this, WatchActivity.class);
		intent.putExtra("slug", currentSlug);
		startActivity(intent);
		overridePendingTransition(R.anim.slide_up_enter, R.anim.no_anim);
	}

	private String normalizeImgUrl(String url) {
		if (url == null) return "";
		String u = url.trim();
		if (u.contains("i.ibb.co.com")) u = u.replace("i.ibb.co.com", "i.ibb.co");
		if (u.startsWith("http://")) u = u.replace("http://", "https://");
		return u;
	}

	private String cleanSynopsisText(String raw) {
		if (raw == null) return "";
		return raw
			.replaceAll("(?is)Support\\s+Kami\\s+dengan\\s+cara\\s+Klik\\s+anichin\\.co\\s+lalu\\s+masuk\\s+lagi,?\\s*Terima\\s*kasih\\.?", "")
			.replaceAll("\\s{2,}", " ")
			.trim();
	}

	private int withAlpha(int color, int alpha) {
		return (color & 0x00FFFFFF) | (alpha << 24);
	}

	private int darkenColor(int color, float factor) {
		int r = Math.max(0, Math.round(Color.red(color) * factor));
		int g = Math.max(0, Math.round(Color.green(color) * factor));
		int b = Math.max(0, Math.round(Color.blue(color) * factor));
		return Color.argb(Color.alpha(color), r, g, b);
	}

	private String firstNonEmpty(JSONObject obj, String... keys) {
		if (obj == null) return "";
		for (String k : keys) {
			String v = obj.optString(k, "").trim();
			if (!v.isEmpty() && !"null".equalsIgnoreCase(v)) return v;
		}
		return "";
	}

	private String safeExtra(String key, String fallback) {
		String v = getIntent() != null ? getIntent().getStringExtra(key) : null;
		return v != null ? v.trim() : fallback;
	}

	private int getStatusBarHeight() {
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		return resId > 0 ? getResources().getDimensionPixelSize(resId) : (int) (24 * d);
	}

	private Typeface fontRegular() {
		try { Typeface tf = FontHelper.getRegular(this); if (tf != null) return tf; } catch (Throwable ignored) {}
		return Typeface.DEFAULT;
	}

	private Typeface fontMedium() {
		try { Typeface tf = FontHelper.getMedium(this); if (tf != null) return tf; } catch (Throwable ignored) {}
		return Typeface.DEFAULT;
	}

	private Typeface fontBold() {
		try { Typeface tf = FontHelper.getBold(this); if (tf != null) return tf; } catch (Throwable ignored) {}
		return Typeface.DEFAULT_BOLD;
	}
}
