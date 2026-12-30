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
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import java.util.ArrayList;
import java.util.Collections;
import org.json.JSONArray;
import org.json.JSONObject;

public class DetailActivity extends AppCompatActivity {

	private static final int BG_DARK = 0xFF0B0F17;
	private static final int CARD_BG = 0xFF141B29;
	private static final int CARD_STROKE = 0xFF232E42;
	private static final int TEXT_PRIMARY = 0xFFF8FAFC;
	private static final int TEXT_SECONDARY = 0xFF94A3B8;

	private String currentSlug = "";
	private String currentTitle = "Donghua";
	private String currentCover = "";
	private String cachedEpisodesJson = "";
	private boolean isSynopsisExpanded = false;
	private boolean isNewestFirst = false;

	private float d;
	private int accentColor;
	private ImageView ivBackdrop;
	private ImageView ivPoster;
	private TextView tvTitle;
	private LinearLayout metaRow;
	private HorizontalScrollView genreScroll;
	private LinearLayout genreRow;
	private TextView tvSynopsis;
	private TextView btnToggleSynopsis;
	private TextView tvEpisodeCount;
	private TextView btnSortEpisodes;
	private ProgressBar episodeLoading;
	private LinearLayout episodeListContainer;
	private final ArrayList<JSONObject> episodes = new ArrayList<>();

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		d = getResources().getDisplayMetrics().density;
		accentColor = ThemeAccentHelper.getPrimaryColor(this);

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
		currentCover = safeExtra("cover", "");
		String previewStatus = safeExtra("status", "");
		String previewRating = safeExtra("rating", "");
		String previewEp = safeExtra("latest_episode", "");

		setContentView(buildUi());
		applyPreview(currentTitle, currentCover, previewStatus, previewRating, previewEp);
		StreamExtractorHelper.prefetchForSlug(currentSlug);
		loadDetail();
	}

	private View buildUi() {
		FrameLayout root = new FrameLayout(this);
		root.setBackgroundColor(BG_DARK);

		ScrollView scroll = new ScrollView(this);
		scroll.setFillViewport(true);
		scroll.setVerticalScrollBarEnabled(false);

		LinearLayout content = new LinearLayout(this);
		content.setOrientation(LinearLayout.VERTICAL);
		content.setPadding(0, 0, 0, (int) (36 * d));

		// Hero backdrop + overlaid poster/title
		FrameLayout hero = new FrameLayout(this);
		hero.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (300 * d)
		));

		ivBackdrop = new ImageView(this);
		ivBackdrop.setScaleType(ImageView.ScaleType.CENTER_CROP);
		hero.addView(ivBackdrop, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		View grad = new View(this);
		grad.setBackground(new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{0x550B0F17, 0xCC0B0F17, BG_DARK}
		));
		hero.addView(grad, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		LinearLayout heroInfo = new LinearLayout(this);
		heroInfo.setOrientation(LinearLayout.HORIZONTAL);
		heroInfo.setGravity(Gravity.BOTTOM);
		heroInfo.setPadding((int) (16 * d), 0, (int) (16 * d), (int) (16 * d));
		FrameLayout.LayoutParams heroInfoLp = new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
		);

		FrameLayout posterCard = new FrameLayout(this);
		GradientDrawable posterBg = new GradientDrawable();
		posterBg.setColor(CARD_BG);
		posterBg.setCornerRadius(12 * d);
		posterBg.setStroke(Math.max(1, (int) d), CARD_STROKE);
		posterCard.setBackground(posterBg);
		posterCard.setClipToOutline(true);
		ivPoster = new ImageView(this);
		ivPoster.setScaleType(ImageView.ScaleType.CENTER_CROP);
		posterCard.addView(ivPoster, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		heroInfo.addView(posterCard, new LinearLayout.LayoutParams((int) (108 * d), (int) (152 * d)));

		LinearLayout titleCol = new LinearLayout(this);
		titleCol.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		tcLp.leftMargin = (int) (14 * d);
		titleCol.setLayoutParams(tcLp);

		tvTitle = new TextView(this);
		tvTitle.setTextColor(TEXT_PRIMARY);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
		tvTitle.setTypeface(fontBold());
		tvTitle.setMaxLines(3);
		tvTitle.setEllipsize(TextUtils.TruncateAt.END);
		tvTitle.setLineSpacing(2 * d, 1f);
		titleCol.addView(tvTitle);

		metaRow = new LinearLayout(this);
		metaRow.setOrientation(LinearLayout.HORIZONTAL);
		LinearLayout.LayoutParams mrLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		mrLp.topMargin = (int) (8 * d);
		metaRow.setLayoutParams(mrLp);
		titleCol.addView(metaRow);

		heroInfo.addView(titleCol);
		hero.addView(heroInfo, heroInfoLp);
		content.addView(hero);

		// Primary CTA button
		TextView btnWatch = new TextView(this);
		btnWatch.setText("Tonton Sekarang");
		btnWatch.setTextColor(Color.WHITE);
		btnWatch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		btnWatch.setTypeface(fontBold());
		btnWatch.setGravity(Gravity.CENTER);
		GradientDrawable ctaBg = new GradientDrawable();
		ctaBg.setColor(accentColor);
		ctaBg.setCornerRadius(14 * d);
		btnWatch.setBackground(ctaBg);
		LinearLayout.LayoutParams ctaLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (46 * d)
		);
		ctaLp.leftMargin = (int) (16 * d);
		ctaLp.rightMargin = (int) (16 * d);
		ctaLp.topMargin = (int) (4 * d);
		btnWatch.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				openWatch();
			}
		});
		content.addView(btnWatch, ctaLp);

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

		// Synopsis
		LinearLayout synBox = new LinearLayout(this);
		synBox.setOrientation(LinearLayout.VERTICAL);
		synBox.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), 0);

		TextView synLabel = new TextView(this);
		synLabel.setText("Sinopsis");
		synLabel.setTextColor(TEXT_PRIMARY);
		synLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
		synLabel.setTypeface(fontMedium());
		synBox.addView(synLabel);

		tvSynopsis = new TextView(this);
		tvSynopsis.setText("Memuat detail...");
		tvSynopsis.setTextColor(TEXT_SECONDARY);
		tvSynopsis.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tvSynopsis.setTypeface(fontRegular());
		tvSynopsis.setLineSpacing(3 * d, 1.05f);
		tvSynopsis.setMaxLines(4);
		tvSynopsis.setEllipsize(TextUtils.TruncateAt.END);
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		sLp.topMargin = (int) (6 * d);
		synBox.addView(tvSynopsis, sLp);

		btnToggleSynopsis = new TextView(this);
		btnToggleSynopsis.setText("Selengkapnya");
		btnToggleSynopsis.setTextColor(accentColor);
		btnToggleSynopsis.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		btnToggleSynopsis.setTypeface(fontMedium());
		btnToggleSynopsis.setVisibility(View.GONE);
		btnToggleSynopsis.setPadding(0, (int) (4 * d), 0, (int) (4 * d));
		btnToggleSynopsis.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				isSynopsisExpanded = !isSynopsisExpanded;
				tvSynopsis.setMaxLines(isSynopsisExpanded ? Integer.MAX_VALUE : 4);
				btnToggleSynopsis.setText(isSynopsisExpanded ? "Lebih sedikit" : "Selengkapnya");
			}
		});
		synBox.addView(btnToggleSynopsis);
		content.addView(synBox);

		// Episode list header
		LinearLayout epHeader = new LinearLayout(this);
		epHeader.setOrientation(LinearLayout.HORIZONTAL);
		epHeader.setGravity(Gravity.CENTER_VERTICAL);
		epHeader.setPadding((int) (16 * d), (int) (20 * d), (int) (16 * d), (int) (8 * d));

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

		btnSortEpisodes = new TextView(this);
		btnSortEpisodes.setText("Terlama");
		btnSortEpisodes.setTextColor(TEXT_PRIMARY);
		btnSortEpisodes.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		btnSortEpisodes.setTypeface(fontMedium());
		btnSortEpisodes.setPadding((int) (10 * d), (int) (5 * d), (int) (10 * d), (int) (5 * d));
		GradientDrawable sortBg = new GradientDrawable();
		sortBg.setColor(CARD_BG);
		sortBg.setCornerRadius(999f);
		sortBg.setStroke(Math.max(1, (int) d), CARD_STROKE);
		btnSortEpisodes.setBackground(sortBg);
		btnSortEpisodes.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				isNewestFirst = !isNewestFirst;
				btnSortEpisodes.setText(isNewestFirst ? "Terbaru" : "Terlama");
				renderEpisodes();
			}
		});
		epHeader.addView(btnSortEpisodes);
		content.addView(epHeader);

		episodeLoading = new ProgressBar(this);
		LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d));
		pbLp.gravity = Gravity.CENTER_HORIZONTAL;
		pbLp.topMargin = (int) (16 * d);
		pbLp.bottomMargin = (int) (16 * d);
		content.addView(episodeLoading, pbLp);

		episodeListContainer = new LinearLayout(this);
		episodeListContainer.setOrientation(LinearLayout.VERTICAL);
		episodeListContainer.setPadding((int) (16 * d), 0, (int) (16 * d), 0);
		content.addView(episodeListContainer);

		scroll.addView(content);
		root.addView(scroll, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Floating back button
		int statusTop = getStatusBarHeight();
		ImageView btnBack = new ImageView(this);
		btnBack.setImageResource(R.drawable.ic_back_arrow);
		btnBack.setColorFilter(Color.WHITE);
		btnBack.setPadding((int) (10 * d), (int) (10 * d), (int) (10 * d), (int) (10 * d));
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(0x880B0F17);
		backBg.setStroke(Math.max(1, (int) d), 0x33FFFFFF);
		btnBack.setBackground(backBg);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				finish();
			}
		});
		FrameLayout.LayoutParams backLp = new FrameLayout.LayoutParams((int) (40 * d), (int) (40 * d), Gravity.TOP | Gravity.START);
		backLp.leftMargin = (int) (14 * d);
		backLp.topMargin = statusTop + (int) (10 * d);
		root.addView(btnBack, backLp);

		return root;
	}

	private void applyPreview(String title, String cover, String status, String rating, String ep) {
		if (!title.isEmpty()) tvTitle.setText(title);
		if (!cover.isEmpty()) {
			Glide.with(this).load(cover).placeholder(R.drawable.default_image).error(R.drawable.default_image).into(ivPoster);
			Glide.with(this).load(cover).centerCrop().into(ivBackdrop);
		} else {
			ivPoster.setImageResource(R.drawable.default_image);
		}
		metaRow.removeAllViews();
		if (!status.isEmpty()) addMetaChip(status, 0xFF1E3A5F, 0xFF93C5FD);
		if (!rating.isEmpty() && !"0".equals(rating)) addMetaChip("★ " + rating, 0xFF3A2E14, 0xFFFDE047);
		if (!ep.isEmpty()) addMetaChip(ep.toLowerCase().startsWith("eps") ? ep : ("Eps " + ep), CARD_BG, TEXT_SECONDARY);
	}

	private void loadDetail() {
		StreamExtractorHelper.fetchDetailJson(currentSlug, new StreamExtractorHelper.DetailJsonCallback() {
			@Override public void onResult(final String json) {
				runOnUiThread(new Runnable() {
					@Override public void run() {
						if (isFinishing() || isDestroyed()) return;
						episodeLoading.setVisibility(View.GONE);
						if (json == null || json.trim().isEmpty()) {
							tvSynopsis.setText("Sinopsis belum tersedia.");
							return;
						}
						cachedEpisodesJson = json;
						bindDetailJson(json);
					}
				});
			}
		});
	}

	private void bindDetailJson(String raw) {
		try {
			String trimmed = raw.trim();
			JSONObject obj = trimmed.startsWith("{") ? new JSONObject(trimmed) : null;
			if (obj != null) {
				JSONObject dataObj = obj.optJSONObject("data");
				JSONObject meta = (dataObj != null && obj.optString("title", "").isEmpty()) ? dataObj : obj;

				String title = firstNonEmpty(meta, "title", "name");
				if (!title.isEmpty()) {
					currentTitle = title;
					tvTitle.setText(title);
				}
				String cover = firstNonEmpty(meta, "cover", "poster", "image", "thumbnail");
				if (!cover.isEmpty() && !cover.equals(currentCover)) {
					currentCover = cover;
					Glide.with(this).load(cover).placeholder(R.drawable.default_image).error(R.drawable.default_image).into(ivPoster);
					Glide.with(this).load(cover).centerCrop().into(ivBackdrop);
				}
				String status = firstNonEmpty(meta, "status");
				String rating = firstNonEmpty(meta, "rating", "score");
				String type = firstNonEmpty(meta, "type");
				String year = firstNonEmpty(meta, "release", "year", "released");

				metaRow.removeAllViews();
				if (!status.isEmpty()) addMetaChip(status, 0xFF1E3A5F, 0xFF93C5FD);
				if (!rating.isEmpty() && !"0".equals(rating)) addMetaChip("★ " + rating, 0xFF3A2E14, 0xFFFDE047);
				if (!type.isEmpty()) addMetaChip(type, CARD_BG, TEXT_SECONDARY);
				if (!year.isEmpty()) addMetaChip(year, CARD_BG, TEXT_SECONDARY);

				String synopsis = firstNonEmpty(meta, "synopsis", "description", "summary");
				if (!synopsis.isEmpty()) {
					tvSynopsis.setText(synopsis);
					tvSynopsis.post(new Runnable() {
						@Override public void run() {
							if (tvSynopsis.getLineCount() > 4) {
								btnToggleSynopsis.setVisibility(View.VISIBLE);
							}
						}
					});
				} else {
					tvSynopsis.setText("Sinopsis belum tersedia.");
				}

				JSONArray genresArr = meta.optJSONArray("genres");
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
			}

			episodes.clear();
			JSONArray arr = null;
			if (trimmed.startsWith("[")) {
				arr = new JSONArray(trimmed);
			} else if (obj != null) {
				arr = obj.optJSONArray("episodes");
				if (arr == null) arr = obj.optJSONArray("data");
			}
			if (arr != null) {
				for (int i = 0; i < arr.length(); i++) {
					JSONObject ep = arr.optJSONObject(i);
					if (ep != null) episodes.add(ep);
				}
			}
			tvEpisodeCount.setText(episodes.isEmpty() ? "" : "(" + episodes.size() + ")");
			renderEpisodes();
		} catch (Throwable ignored) {
			tvSynopsis.setText("Sinopsis belum tersedia.");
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
		ArrayList<JSONObject> display = new ArrayList<>(episodes);
		if (isNewestFirst) Collections.reverse(display);

		int cols = 4;
		LinearLayout row = null;
		int maxShow = Math.min(display.size(), 120);
		for (int i = 0; i < maxShow; i++) {
			if (i % cols == 0) {
				row = new LinearLayout(this);
				row.setOrientation(LinearLayout.HORIZONTAL);
				LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				rLp.bottomMargin = (int) (8 * d);
				episodeListContainer.addView(row, rLp);
			}
			JSONObject ep = display.get(i);
			String label = formatEpisodeLabel(ep, i + 1);
			TextView cell = new TextView(this);
			cell.setText(label);
			cell.setTextColor(TEXT_PRIMARY);
			cell.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
			cell.setTypeface(fontMedium());
			cell.setGravity(Gravity.CENTER);
			cell.setSingleLine(true);
			cell.setEllipsize(TextUtils.TruncateAt.END);
			GradientDrawable bg = new GradientDrawable();
			bg.setColor(CARD_BG);
			bg.setCornerRadius(10 * d);
			bg.setStroke(Math.max(1, (int) d), CARD_STROKE);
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
		// Fill remaining cells in last row so column widths stay uniform
		int rem = maxShow % cols;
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
		String num = firstNonEmpty(ep, "number", "episode_number", "ep");
		if (!num.isEmpty()) return num.replaceAll("(?i)^(eps?|episode)\\s*", "").trim();
		String title = firstNonEmpty(ep, "title", "name");
		if (!title.isEmpty()) {
			String digits = title.replaceAll(".*?(\\d+(?:\\.\\d+)?).*", "$1");
			if (!digits.isEmpty() && !digits.equals(title)) return digits;
			return title;
		}
		return String.valueOf(fallbackNum);
	}

	private void addMetaChip(String text, int bgColor, int textColor) {
		TextView chip = new TextView(this);
		chip.setText(text);
		chip.setTextColor(textColor);
		chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
		chip.setTypeface(fontMedium());
		chip.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(bgColor);
		bg.setCornerRadius(999f);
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
		chip.setTextColor(TEXT_PRIMARY);
		chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		chip.setTypeface(fontRegular());
		chip.setPadding((int) (11 * d), (int) (5 * d), (int) (11 * d), (int) (5 * d));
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
