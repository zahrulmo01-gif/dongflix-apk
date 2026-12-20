package com.dongflix;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.TextUtils;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Set;

public class DownloadsActivity extends AppCompatActivity {

	private LinearLayout topBar;
	private FrameLayout btnBack;
	private TextView tvTitle;
	private TextView tvCountBadge;
	private LinearLayout selectionBar;
	private TextView tvSelectedCount;
	private LinearLayout offlineBanner;
	private RecyclerView recyclerDownloads;
	private LinearLayout layoutEmpty;

	private int accentColor = Color.parseColor("#3B82F6");
	private boolean isOfflineMode = false;
	private boolean isGroupSelectionMode = false;
	private final HashSet<String> selectedGroupKeys = new HashSet<>();
	private final ArrayList<HashMap<String, Object>> groupedDownloads = new ArrayList<>();

	@Override
	protected void onCreate(@Nullable Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		accentColor = ThemeAccentHelper.getPrimaryColor(this);
		isOfflineMode = getIntent() != null && getIntent().getBooleanExtra("offline_mode", false);
		setupTransparentStatusBar();
		buildUi();
		refreshDownloads();
	}

	@Override
	protected void onResume() {
		super.onResume();
		refreshDownloads();
	}

	@Override
	public void onBackPressed() {
		if (isGroupSelectionMode) {
			exitGroupSelectionMode();
			return;
		}
		super.onBackPressed();
	}

	private void setupTransparentStatusBar() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
			);
			getWindow().setStatusBarColor(Color.TRANSPARENT);
			getWindow().setNavigationBarColor(Color.parseColor("#0B0C10"));
		}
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

		topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.HORIZONTAL);
		topBar.setGravity(Gravity.CENTER_VERTICAL);
		topBar.setPadding((int) (16 * d), statusH + (int) (12 * d), (int) (16 * d), (int) (10 * d));
		topBar.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		btnBack = new FrameLayout(this);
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

		tvTitle = new TextView(this);
		tvTitle.setText("Unduhan");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		tvCountBadge = new TextView(this);
		tvCountBadge.setText("0 donghua");
		tvCountBadge.setTextColor(Color.parseColor("#94A3B8"));
		tvCountBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvCountBadge.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			tvCountBadge.setFontFeatureSettings("tnum");
		}
		tvCountBadge.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
		GradientDrawable badgeBg = new GradientDrawable();
		badgeBg.setColor(Color.parseColor("#141720"));
		badgeBg.setCornerRadius(999f);
		badgeBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		tvCountBadge.setBackground(badgeBg);

		// Selection bar (muncul saat pendam lama di list donghua)
		selectionBar = new LinearLayout(this);
		selectionBar.setOrientation(LinearLayout.HORIZONTAL);
		selectionBar.setGravity(Gravity.CENTER_VERTICAL);
		selectionBar.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (40 * d)
		));
		selectionBar.setVisibility(View.GONE);

		TextView btnCloseSel = new TextView(this);
		btnCloseSel.setText("✕");
		btnCloseSel.setTextColor(Color.WHITE);
		btnCloseSel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnCloseSel.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams csLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (40 * d));
		csLp.rightMargin = (int) (12 * d);
		btnCloseSel.setLayoutParams(csLp);
		GradientDrawable csBg = new GradientDrawable();
		csBg.setShape(GradientDrawable.OVAL);
		csBg.setColor(Color.parseColor("#141720"));
		csBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		btnCloseSel.setBackground(csBg);
		btnCloseSel.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { exitGroupSelectionMode(); }
		});

		tvSelectedCount = new TextView(this);
		tvSelectedCount.setText("0 dipilih");
		tvSelectedCount.setTextColor(Color.WHITE);
		tvSelectedCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		tvSelectedCount.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvSelectedCount.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		LinearLayout btnDeleteSel = buildRedDeletePill(d);
		btnDeleteSel.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { deleteSelectedGroups(); }
		});

		selectionBar.addView(btnCloseSel);
		selectionBar.addView(tvSelectedCount);
		selectionBar.addView(btnDeleteSel);

		topBar.addView(btnBack);
		topBar.addView(tvTitle);
		topBar.addView(tvCountBadge);
		topBar.addView(selectionBar);
		root.addView(topBar);

		if (isOfflineMode) {
			offlineBanner = new LinearLayout(this);
			offlineBanner.setOrientation(LinearLayout.HORIZONTAL);
			offlineBanner.setGravity(Gravity.CENTER_VERTICAL);
			offlineBanner.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (10 * d));
			LinearLayout.LayoutParams obLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			obLp.setMargins((int) (16 * d), (int) (2 * d), (int) (16 * d), (int) (10 * d));
			offlineBanner.setLayoutParams(obLp);
			GradientDrawable obBg = new GradientDrawable();
			obBg.setColor(Color.argb(32, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
			obBg.setCornerRadius(12 * d);
			obBg.setStroke(Math.max(1, (int) (1 * d)), Color.argb(80, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
			offlineBanner.setBackground(obBg);

			TextView tvOff = new TextView(this);
			tvOff.setText("Mode Offline • Putar video yang sudah diunduh tanpa internet");
			tvOff.setTextColor(Color.parseColor("#E2E8F0"));
			tvOff.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			tvOff.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
			offlineBanner.addView(tvOff);
			root.addView(offlineBanner);
		}

		layoutEmpty = new LinearLayout(this);
		layoutEmpty.setOrientation(LinearLayout.VERTICAL);
		layoutEmpty.setGravity(Gravity.CENTER);
		layoutEmpty.setPadding((int) (24 * d), (int) (48 * d), (int) (24 * d), (int) (80 * d));
		layoutEmpty.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		layoutEmpty.setVisibility(View.GONE);

		FrameLayout emptyIconWrap = new FrameLayout(this);
		LinearLayout.LayoutParams eiLp = new LinearLayout.LayoutParams((int) (64 * d), (int) (64 * d));
		eiLp.bottomMargin = (int) (14 * d);
		emptyIconWrap.setLayoutParams(eiLp);
		GradientDrawable eiBg = new GradientDrawable();
		eiBg.setShape(GradientDrawable.OVAL);
		eiBg.setColor(Color.parseColor("#141720"));
		eiBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		emptyIconWrap.setBackground(eiBg);
		ImageView ivEmpty = new ImageView(this);
		ivEmpty.setLayoutParams(new FrameLayout.LayoutParams((int) (28 * d), (int) (28 * d), Gravity.CENTER));
		ivEmpty.setImageResource(R.drawable.ic_download);
		ivEmpty.setColorFilter(Color.parseColor("#64748B"), PorterDuff.Mode.SRC_IN);
		emptyIconWrap.addView(ivEmpty);

		TextView tvEmptyTitle = new TextView(this);
		tvEmptyTitle.setText("Belum ada unduhan");
		tvEmptyTitle.setTextColor(Color.WHITE);
		tvEmptyTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvEmptyTitle.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		tvEmptyTitle.setGravity(Gravity.CENTER);

		TextView tvEmptyDesc = new TextView(this);
		tvEmptyDesc.setText("Episode yang kamu unduh akan tersimpan di sini untuk ditonton offline.");
		tvEmptyDesc.setTextColor(Color.parseColor("#64748B"));
		tvEmptyDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvEmptyDesc.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
		tvEmptyDesc.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams edLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		edLp.topMargin = (int) (6 * d);
		tvEmptyDesc.setLayoutParams(edLp);

		layoutEmpty.addView(emptyIconWrap);
		layoutEmpty.addView(tvEmptyTitle);
		layoutEmpty.addView(tvEmptyDesc);
		root.addView(layoutEmpty);

		recyclerDownloads = new RecyclerView(this);
		recyclerDownloads.setLayoutManager(new LinearLayoutManager(this));
		recyclerDownloads.setClipToPadding(false);
		recyclerDownloads.setPadding((int) (16 * d), (int) (4 * d), (int) (16 * d), (int) (32 * d));
		recyclerDownloads.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		root.addView(recyclerDownloads);

		setContentView(root);
	}

	private LinearLayout buildRedDeletePill(float d) {
		LinearLayout pill = new LinearLayout(this);
		pill.setOrientation(LinearLayout.HORIZONTAL);
		pill.setGravity(Gravity.CENTER);
		pill.setPadding((int) (12 * d), 0, (int) (12 * d), 0);
		pill.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, (int) (40 * d)
		));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#29EF4444"));
		bg.setCornerRadius(999f);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#4DEF4444"));
		pill.setBackground(bg);

		ImageView iv = new ImageView(this);
		iv.setLayoutParams(new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d)));
		iv.setImageResource(R.drawable.ic_delete);
		iv.setColorFilter(Color.parseColor("#FF4D4F"), PorterDuff.Mode.SRC_IN);
		pill.addView(iv);
		return pill;
	}

	private void enterGroupSelectionMode(String key) {
		isGroupSelectionMode = true;
		selectedGroupKeys.clear();
		if (key != null && !key.isEmpty()) selectedGroupKeys.add(key);
		if (topBar != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
			AutoTransition tr = new AutoTransition();
			tr.setDuration(180L);
			TransitionManager.beginDelayedTransition(topBar, tr);
		}
		if (btnBack != null) btnBack.setVisibility(View.GONE);
		if (tvTitle != null) tvTitle.setVisibility(View.GONE);
		if (tvCountBadge != null) tvCountBadge.setVisibility(View.GONE);
		if (selectionBar != null) selectionBar.setVisibility(View.VISIBLE);
		updateGroupSelectionHeader();
		if (recyclerDownloads != null && recyclerDownloads.getAdapter() != null) {
			recyclerDownloads.getAdapter().notifyDataSetChanged();
		}
	}

	private void exitGroupSelectionMode() {
		isGroupSelectionMode = false;
		selectedGroupKeys.clear();
		if (topBar != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
			AutoTransition tr = new AutoTransition();
			tr.setDuration(180L);
			TransitionManager.beginDelayedTransition(topBar, tr);
		}
		if (selectionBar != null) selectionBar.setVisibility(View.GONE);
		if (btnBack != null) btnBack.setVisibility(View.VISIBLE);
		if (tvTitle != null) tvTitle.setVisibility(View.VISIBLE);
		if (tvCountBadge != null) tvCountBadge.setVisibility(View.VISIBLE);
		if (recyclerDownloads != null && recyclerDownloads.getAdapter() != null) {
			recyclerDownloads.getAdapter().notifyDataSetChanged();
		}
	}

	private void toggleGroupSelection(String key) {
		if (selectedGroupKeys.contains(key)) selectedGroupKeys.remove(key);
		else selectedGroupKeys.add(key);
		if (selectedGroupKeys.isEmpty()) {
			exitGroupSelectionMode();
			return;
		}
		updateGroupSelectionHeader();
		if (recyclerDownloads != null && recyclerDownloads.getAdapter() != null) {
			recyclerDownloads.getAdapter().notifyDataSetChanged();
		}
	}

	private void updateGroupSelectionHeader() {
		if (tvSelectedCount != null) {
			tvSelectedCount.setText(selectedGroupKeys.size() + " dipilih");
		}
	}

	@SuppressWarnings("unchecked")
	private void deleteSelectedGroups() {
		if (selectedGroupKeys.isEmpty()) return;
		int count = selectedGroupKeys.size();
		for (HashMap<String, Object> g : groupedDownloads) {
			String key = safeStr(g, "group_key", "");
			if (!selectedGroupKeys.contains(key)) continue;
			ArrayList<HashMap<String, Object>> eps = g.get("episodes") instanceof ArrayList
				? (ArrayList<HashMap<String, Object>>) g.get("episodes")
				: new ArrayList<HashMap<String, Object>>();
			for (HashMap<String, Object> ep : eps) {
				deleteSingleEpisodeFile(ep);
			}
		}
		exitGroupSelectionMode();
		refreshDownloads();
		DongflixToast.show(this, count + " donghua dihapus");
	}

	private void deleteSingleEpisodeFile(HashMap<String, Object> ep) {
		if (ep == null) return;
		String taskId = safeStr(ep, "id", "");
		String path = safeStr(ep, "file_path", "");
		if (!taskId.isEmpty()) DongflixDownloadManager.getInstance().removeTask(this, taskId);
		if (!path.isEmpty()) {
			try {
				File f = new File(path);
				if (f.exists()) f.delete();
			} catch (Exception ignored) {}
		}
	}

	private void refreshDownloads() {
		ArrayList<HashMap<String, Object>> found = new ArrayList<>();
		Set<String> seenPaths = new HashSet<>();
		for (HashMap<String, Object> t : DongflixDownloadManager.getInstance().getTasks(this)) {
			String path = safeStr(t, "file_path", "");
			String status = safeStr(t, "status", "downloading");
			int pct = (int) parseLongSafe(t.get("progress"));
			long dl = parseLongSafe(t.get("downloaded"));
			long tot = parseLongSafe(t.get("total"));
			HashMap<String, Object> row = new HashMap<>(t);
			row.put("is_active_download", !"completed".equals(status));
			long sz = tot > 0L ? tot : dl;
			row.put("size_bytes", sz);
			if ("completed".equals(status)) {
				row.put("size_mb", String.format(Locale.US, "%.1f MB", sz / (1024f * 1024f)));
			} else if ("failed".equals(status)) {
				row.put("size_mb", "Gagal");
			} else {
				row.put("size_mb", String.format(Locale.US, "%d%%", pct));
			}
			if (!path.isEmpty()) seenPaths.add(path);
			found.add(row);
		}
		try {
			File[] dirs = {
				getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
				getExternalFilesDir(Environment.DIRECTORY_MOVIES),
				getFilesDir()
			};
			for (File dir : dirs) {
				if (dir != null && dir.exists() && dir.isDirectory() && dir.canRead()) {
					collectDownloadFiles(dir, found, seenPaths, 0);
				}
			}
		} catch (Exception ignored) {}

		LinkedHashMap<String, ArrayList<HashMap<String, Object>>> grouped = new LinkedHashMap<>();
		for (HashMap<String, Object> item : found) {
			if (item == null) continue;
			String title = safeStr(item, "title", "Video Offline").trim();
			if (title.isEmpty()) title = "Video Offline";
			String key = title.toLowerCase(Locale.US);
			ArrayList<HashMap<String, Object>> eps = grouped.get(key);
			if (eps == null) {
				eps = new ArrayList<>();
				grouped.put(key, eps);
			}
			eps.add(item);
		}

		groupedDownloads.clear();
		for (HashMap.Entry<String, ArrayList<HashMap<String, Object>>> entry : grouped.entrySet()) {
			ArrayList<HashMap<String, Object>> eps = entry.getValue();
			if (eps == null || eps.isEmpty()) continue;
			HashMap<String, Object> first = eps.get(0);
			String title = safeStr(first, "title", "Video Offline").trim();
			if (title.isEmpty()) title = "Video Offline";
			String cover = "";
			long totalBytes = 0L;
			boolean hasDownloading = false;
			int avgPct = 0;
			for (HashMap<String, Object> ep : eps) {
				String c = safeStr(ep, "cover", "");
				if (c.isEmpty()) c = safeStr(ep, "poster", "");
				if (!c.isEmpty() && cover.isEmpty()) cover = c;
				totalBytes += parseLongSafe(ep.get("size_bytes"));
				if ("downloading".equals(safeStr(ep, "status", ""))) hasDownloading = true;
				avgPct += (int) parseLongSafe(ep.get("progress"));
			}
			avgPct = eps.isEmpty() ? 0 : (avgPct / eps.size());
			HashMap<String, Object> summary = new HashMap<>();
			summary.put("group_key", entry.getKey());
			summary.put("title", title);
			summary.put("cover", cover);
			summary.put("episodes", eps);
			summary.put("total_mb", String.format(Locale.US, "%.1f MB", totalBytes / (1024f * 1024f)));
			summary.put("has_downloading", hasDownloading);
			summary.put("avg_progress", avgPct);
			groupedDownloads.add(summary);
		}

		if (tvCountBadge != null) tvCountBadge.setText(groupedDownloads.size() + " donghua");
		if (groupedDownloads.isEmpty()) {
			if (layoutEmpty != null) layoutEmpty.setVisibility(View.VISIBLE);
			if (recyclerDownloads != null) recyclerDownloads.setVisibility(View.GONE);
		} else {
			if (layoutEmpty != null) layoutEmpty.setVisibility(View.GONE);
			if (recyclerDownloads != null) {
				recyclerDownloads.setVisibility(View.VISIBLE);
				recyclerDownloads.setAdapter(new DownloadsAdapter(groupedDownloads));
			}
		}
	}

	private void collectDownloadFiles(File dir, ArrayList<HashMap<String, Object>> out, Set<String> seenPaths, int depth) {
		if (dir == null || depth > 3) return;
		File[] children;
		try {
			children = dir.listFiles();
		} catch (Exception e) {
			return;
		}
		if (children == null) return;
		for (File f : children) {
			if (f == null || !f.exists() || !f.canRead()) continue;
			if (f.isDirectory()) {
				collectDownloadFiles(f, out, seenPaths, depth + 1);
			} else if (f.length() > 0L) {
				String lower = f.getName().toLowerCase(Locale.US);
				if (lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".webm")) {
					if (seenPaths.contains(f.getAbsolutePath())) continue;
					seenPaths.add(f.getAbsolutePath());
					HashMap<String, Object> item = new HashMap<>();
					item.put("title", f.getName().replaceAll("\\.[^.]+$", "").replace("_", " "));
					item.put("episode", "Offline");
					item.put("status", "completed");
					item.put("progress", 100);
					item.put("is_active_download", false);
					item.put("file_path", f.getAbsolutePath());
					item.put("size_bytes", f.length());
					item.put("size_mb", String.format(Locale.US, "%.1f MB", f.length() / (1024f * 1024f)));
					out.add(item);
				}
			}
		}
	}

	private void openDownloadedInWatchFullscreen(String filePath, String title, String episodeLabel) {
		if (filePath == null || filePath.trim().isEmpty()) {
			DongflixToast.show(this, "File video tidak ditemukan");
			return;
		}
		File videoFile = new File(filePath);
		if (!videoFile.exists() || !videoFile.canRead() || videoFile.length() <= 0L) {
			DongflixToast.show(this, "File video rusak atau sudah dihapus");
			refreshDownloads();
			return;
		}
		DongflixPlayerManager.getInstance().stopAndCloseEverything(this);
		Intent intent = new Intent(this, WatchActivity.class);
		intent.putExtra("local_file_path", filePath);
		intent.putExtra("local_title", title);
		intent.putExtra("local_episode", episodeLabel);
		intent.putExtra("fullscreen_only", true);
		startActivity(intent);
	}

	/**
	 * Bottom sheet bergaya sama persis seperti "Lihat Semua Episode" di WatchActivity,
	 * dengan header detail thumbnail + judul di atas, grid episode 4 kolom,
	 * dan dukungan pendam lama (multi-select "{N} dipilih") untuk hapus episode.
	 */
	private void showEpisodesSheet(final String title, final String coverUrl, final ArrayList<HashMap<String, Object>> episodes) {
		if (episodes == null || episodes.isEmpty() || isFinishing() || isDestroyed()) return;
		final BottomSheetDialog dialog = new BottomSheetDialog(this);
		final float d = getResources().getDisplayMetrics().density;
		final boolean[] epSelMode = {false};
		final HashSet<Integer> selectedEpIndices = new HashSet<>();

		final LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (12 * d), (int) (18 * d), (int) (24 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#11141C"));
		bg.setCornerRadii(new float[]{24 * d, 24 * d, 24 * d, 24 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		// Drag handle
		View handle = new View(this);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (4 * d));
		hLp.gravity = Gravity.CENTER_HORIZONTAL;
		hLp.bottomMargin = (int) (14 * d);
		handle.setLayoutParams(hLp);
		GradientDrawable hBg = new GradientDrawable();
		hBg.setColor(Color.parseColor("#334155"));
		hBg.setCornerRadius(999f);
		handle.setBackground(hBg);
		root.addView(handle);

		// Header Normal: thumbnail + judul + jumlah episode
		final LinearLayout detailHeader = new LinearLayout(this);
		detailHeader.setOrientation(LinearLayout.HORIZONTAL);
		detailHeader.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams dhLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		dhLp.bottomMargin = (int) (16 * d);
		detailHeader.setLayoutParams(dhLp);

		CardView thumbCard = new CardView(this);
		LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams((int) (54 * d), (int) (74 * d));
		tcLp.rightMargin = (int) (12 * d);
		thumbCard.setLayoutParams(tcLp);
		thumbCard.setRadius(10 * d);
		thumbCard.setCardElevation(0f);
		thumbCard.setCardBackgroundColor(Color.parseColor("#181C26"));
		ImageView ivThumb = new ImageView(this);
		ivThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
		thumbCard.addView(ivThumb, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		if (coverUrl != null && !coverUrl.isEmpty() && !isFinishing() && !isDestroyed()) {
			Glide.with(this).load(Uri.parse(coverUrl))
				.placeholder(R.drawable.default_image).error(R.drawable.default_image).into(ivThumb);
		} else {
			ivThumb.setImageResource(R.drawable.default_image);
		}

		LinearLayout dhCol = new LinearLayout(this);
		dhCol.setOrientation(LinearLayout.VERTICAL);
		dhCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView tvTitle = new TextView(this);
		tvTitle.setText(title);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvTitle.setMaxLines(2);
		tvTitle.setEllipsize(TextUtils.TruncateAt.END);

		TextView tvSub = new TextView(this);
		tvSub.setText(episodes.size() + " episode tersimpan • Tahan untuk pilih");
		tvSub.setTextColor(Color.parseColor("#94A3B8"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		sLp.topMargin = (int) (4 * d);
		tvSub.setLayoutParams(sLp);
		dhCol.addView(tvTitle);
		dhCol.addView(tvSub);

		detailHeader.addView(thumbCard);
		detailHeader.addView(dhCol);
		root.addView(detailHeader);

		// Header Seleksi Episode (muncul saat pendam lama episode)
		final LinearLayout epSelHeader = new LinearLayout(this);
		epSelHeader.setOrientation(LinearLayout.HORIZONTAL);
		epSelHeader.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams eshLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (44 * d)
		);
		eshLp.bottomMargin = (int) (14 * d);
		epSelHeader.setLayoutParams(eshLp);
		epSelHeader.setVisibility(View.GONE);

		TextView btnCloseEpSel = new TextView(this);
		btnCloseEpSel.setText("✕");
		btnCloseEpSel.setTextColor(Color.WHITE);
		btnCloseEpSel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnCloseEpSel.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams cesLp = new LinearLayout.LayoutParams((int) (38 * d), (int) (38 * d));
		cesLp.rightMargin = (int) (12 * d);
		btnCloseEpSel.setLayoutParams(cesLp);
		GradientDrawable cesBg = new GradientDrawable();
		cesBg.setShape(GradientDrawable.OVAL);
		cesBg.setColor(Color.parseColor("#181C26"));
		btnCloseEpSel.setBackground(cesBg);

		final TextView tvEpSelCount = new TextView(this);
		tvEpSelCount.setText("0 dipilih");
		tvEpSelCount.setTextColor(Color.WHITE);
		tvEpSelCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvEpSelCount.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvEpSelCount.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		LinearLayout btnDeleteEpSel = buildRedDeletePill(d);

		epSelHeader.addView(btnCloseEpSel);
		epSelHeader.addView(tvEpSelCount);
		epSelHeader.addView(btnDeleteEpSel);
		root.addView(epSelHeader);

		TextView tvSectionLabel = new TextView(this);
		tvSectionLabel.setText("Daftar Episode");
		tvSectionLabel.setTextColor(Color.parseColor("#CBD5E1"));
		tvSectionLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvSectionLabel.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		LinearLayout.LayoutParams slLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		slLp.bottomMargin = (int) (10 * d);
		tvSectionLabel.setLayoutParams(slLp);
		root.addView(tvSectionLabel);

		// Grid 4 kolom seperti dialog lihat semua episode di Watch
		final RecyclerView rvEps = new RecyclerView(this);
		rvEps.setLayoutManager(new GridLayoutManager(this, 4));
		rvEps.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		final RecyclerView.Adapter<?>[] adapterRef = new RecyclerView.Adapter<?>[1];
		final Runnable updateSelUi = new Runnable() {
			@Override public void run() {
				if (epSelMode[0]) {
					detailHeader.setVisibility(View.GONE);
					epSelHeader.setVisibility(View.VISIBLE);
					tvEpSelCount.setText(selectedEpIndices.size() + " dipilih");
				} else {
					epSelHeader.setVisibility(View.GONE);
					detailHeader.setVisibility(View.VISIBLE);
				}
				if (adapterRef[0] != null) adapterRef[0].notifyDataSetChanged();
			}
		};

		btnCloseEpSel.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				epSelMode[0] = false;
				selectedEpIndices.clear();
				updateSelUi.run();
			}
		});

		btnDeleteEpSel.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (selectedEpIndices.isEmpty()) return;
				int delCount = selectedEpIndices.size();
				for (int idx : selectedEpIndices) {
					if (idx >= 0 && idx < episodes.size()) {
						deleteSingleEpisodeFile(episodes.get(idx));
					}
				}
				dialog.dismiss();
				refreshDownloads();
				DongflixToast.show(DownloadsActivity.this, delCount + " episode dihapus");
			}
		});

		adapterRef[0] = new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@NonNull @Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				LinearLayout tile = new LinearLayout(parent.getContext());
				tile.setOrientation(LinearLayout.VERTICAL);
				tile.setGravity(Gravity.CENTER);
				tile.setPadding((int) (6 * d), (int) (12 * d), (int) (6 * d), (int) (12 * d));
				GridLayoutManager.LayoutParams lp = new GridLayoutManager.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				lp.setMargins((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
				tile.setLayoutParams(lp);

				TextView tvEpNum = new TextView(parent.getContext());
				tvEpNum.setTextColor(Color.WHITE);
				tvEpNum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
				tvEpNum.setTypeface(FontHelper.getSemiBold(parent.getContext()), Typeface.NORMAL);
				tvEpNum.setGravity(Gravity.CENTER);
				tvEpNum.setTag("ep_num");

				TextView tvSz = new TextView(parent.getContext());
				tvSz.setTextColor(Color.parseColor("#94A3B8"));
				tvSz.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
				tvSz.setGravity(Gravity.CENTER);
				LinearLayout.LayoutParams szLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				szLp.topMargin = (int) (2 * d);
				tvSz.setLayoutParams(szLp);
				tvSz.setTag("ep_sz");

				tile.addView(tvEpNum);
				tile.addView(tvSz);
				return new RecyclerView.ViewHolder(tile) {};
			}

			@Override
			public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, final int pos) {
				final HashMap<String, Object> ep = episodes.get(pos);
				String rawEp = safeStr(ep, "episode", "Offline").replaceAll("(?i)^episode\\s*", "").replaceAll("(?i)^ep\\s*", "").trim();
				if (rawEp.isEmpty()) rawEp = "Offline";
				final String epLabel = "Offline".equalsIgnoreCase(rawEp) ? "Offline" : ("Ep " + rawEp);

				TextView tvEpNum = holder.itemView.findViewWithTag("ep_num");
				TextView tvSz = holder.itemView.findViewWithTag("ep_sz");
				if (tvEpNum != null) tvEpNum.setText(epLabel);
				String pathForProg = safeStr(ep, "file_path", "");
				int savedPos = !pathForProg.isEmpty()
					? getSharedPreferences("dongflix_offline_progress", MODE_PRIVATE).getInt("pos_" + pathForProg, 0) : 0;
				String subTxt = safeStr(ep, "size_mb", "");
				if (savedPos >= 60000) {
					subTxt = (savedPos / 60000) + " mnt • " + subTxt;
				}
				if (tvSz != null) tvSz.setText(subTxt);

				boolean isSel = epSelMode[0] && selectedEpIndices.contains(pos);
				GradientDrawable tBg = new GradientDrawable();
				tBg.setCornerRadius(12 * d);
				if (isSel) {
					tBg.setColor(Color.argb(46, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
					tBg.setStroke(Math.max(1, (int) (1.5f * d)), accentColor);
				} else {
					tBg.setColor(Color.parseColor("#181C26"));
					tBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
				}
				holder.itemView.setBackground(tBg);

				holder.itemView.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						if (epSelMode[0]) {
							if (selectedEpIndices.contains(pos)) selectedEpIndices.remove(pos);
							else selectedEpIndices.add(pos);
							if (selectedEpIndices.isEmpty()) epSelMode[0] = false;
							updateSelUi.run();
							return;
						}
						dialog.dismiss();
						openDownloadedInWatchFullscreen(safeStr(ep, "file_path", ""), title, epLabel);
					}
				});

				holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
					@Override public boolean onLongClick(View v) {
						if (!epSelMode[0]) {
							epSelMode[0] = true;
							selectedEpIndices.clear();
							selectedEpIndices.add(pos);
						} else {
							if (selectedEpIndices.contains(pos)) selectedEpIndices.remove(pos);
							else selectedEpIndices.add(pos);
							if (selectedEpIndices.isEmpty()) epSelMode[0] = false;
						}
						updateSelUi.run();
						return true;
					}
				});
			}

			@Override public int getItemCount() { return episodes.size(); }
		};
		rvEps.setAdapter(adapterRef[0]);
		root.addView(rvEps);

		dialog.setContentView(root);
		if (dialog.getWindow() != null) {
			dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
		}
		final Runnable clearSheetBg = new Runnable() {
			@Override public void run() {
				View bs = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (bs != null) {
					bs.setBackground(new ColorDrawable(Color.TRANSPARENT));
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
						bs.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
						bs.setElevation(0f);
					}
					bs.setPadding(0, 0, 0, 0);
				}
			}
		};
		clearSheetBg.run();
		dialog.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override public void onShow(DialogInterface d) {
				clearSheetBg.run();
			}
		});
		dialog.show();
	}

	private class DownloadsAdapter extends RecyclerView.Adapter<DownloadsAdapter.ViewHolder> {
		private final ArrayList<HashMap<String, Object>> items;

		DownloadsAdapter(ArrayList<HashMap<String, Object>> items) {
			this.items = items;
		}

		@NonNull
		@Override
		public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
			float d = parent.getResources().getDisplayMetrics().density;
			LinearLayout card = new LinearLayout(parent.getContext());
			card.setOrientation(LinearLayout.HORIZONTAL);
			card.setGravity(Gravity.CENTER_VERTICAL);
			card.setPadding((int) (12 * d), (int) (12 * d), (int) (12 * d), (int) (12 * d));
			RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			lp.bottomMargin = (int) (12 * d);
			card.setLayoutParams(lp);

			CardView thumbCard = new CardView(parent.getContext());
			LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams((int) (66 * d), (int) (90 * d));
			tLp.rightMargin = (int) (14 * d);
			thumbCard.setLayoutParams(tLp);
			thumbCard.setRadius(10 * d);
			thumbCard.setCardElevation(0f);
			thumbCard.setCardBackgroundColor(Color.parseColor("#181C26"));

			ImageView thumb = new ImageView(parent.getContext());
			thumb.setLayoutParams(new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
			));
			thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
			thumb.setTag("thumb");
			thumbCard.addView(thumb);

			LinearLayout info = new LinearLayout(parent.getContext());
			info.setOrientation(LinearLayout.VERTICAL);
			info.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			TextView tvTitle = new TextView(parent.getContext());
			tvTitle.setTextColor(Color.WHITE);
			tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
			tvTitle.setTypeface(FontHelper.getSemiBold(parent.getContext()), Typeface.NORMAL);
			tvTitle.setMaxLines(2);
			tvTitle.setEllipsize(TextUtils.TruncateAt.END);
			tvTitle.setTag("title");

			TextView tvSub = new TextView(parent.getContext());
			tvSub.setTextColor(Color.parseColor("#94A3B8"));
			tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			tvSub.setTypeface(FontHelper.getRegular(parent.getContext()), Typeface.NORMAL);
			LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			sLp.topMargin = (int) (5 * d);
			tvSub.setLayoutParams(sLp);
			tvSub.setTag("sub");

			FrameLayout progTrack = new FrameLayout(parent.getContext());
			LinearLayout.LayoutParams ptLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, Math.max(3, (int) (3.5f * d))
			);
			ptLp.topMargin = (int) (8 * d);
			progTrack.setLayoutParams(ptLp);
			GradientDrawable trBg = new GradientDrawable();
			trBg.setColor(Color.parseColor("#2A2F3D"));
			trBg.setCornerRadius(999f);
			progTrack.setBackground(trBg);
			progTrack.setTag("prog_track");
			View progFill = new View(parent.getContext());
			progFill.setLayoutParams(new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT));
			GradientDrawable flBg = new GradientDrawable();
			flBg.setColor(accentColor);
			flBg.setCornerRadius(999f);
			progFill.setBackground(flBg);
			progFill.setTag("prog_fill");
			progTrack.addView(progFill);

			info.addView(tvTitle);
			info.addView(tvSub);
			info.addView(progTrack);

			ImageView chev = new ImageView(parent.getContext());
			LinearLayout.LayoutParams chLp = new LinearLayout.LayoutParams((int) (16 * d), (int) (16 * d));
			chLp.leftMargin = (int) (8 * d);
			chev.setLayoutParams(chLp);
			chev.setImageResource(R.drawable.ic_chevron_right);
			chev.setColorFilter(Color.parseColor("#64748B"), PorterDuff.Mode.SRC_IN);

			card.addView(thumbCard);
			card.addView(info);
			card.addView(chev);
			return new ViewHolder(card);
		}

		@Override
		@SuppressWarnings("unchecked")
		public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
			final HashMap<String, Object> item = items.get(position);
			if (item == null) return;
			float d = holder.itemView.getResources().getDisplayMetrics().density;
			final String groupKey = safeStr(item, "group_key", "");
			final String title = safeStr(item, "title", "Video Offline");
			final String cov = safeStr(item, "cover", "");
			String totalMb = safeStr(item, "total_mb", "0.0 MB");
			boolean hasDl = Boolean.TRUE.equals(item.get("has_downloading"));
			final int avgPct = (int) parseLongSafe(item.get("avg_progress"));
			final ArrayList<HashMap<String, Object>> eps = item.get("episodes") instanceof ArrayList
				? (ArrayList<HashMap<String, Object>>) item.get("episodes")
				: new ArrayList<HashMap<String, Object>>();

			ImageView thumb = holder.itemView.findViewWithTag("thumb");
			TextView tvTitle = holder.itemView.findViewWithTag("title");
			TextView tvSub = holder.itemView.findViewWithTag("sub");
			final FrameLayout progTrack = holder.itemView.findViewWithTag("prog_track");
			final View progFill = holder.itemView.findViewWithTag("prog_fill");

			if (tvTitle != null) tvTitle.setText(title);
			if (tvSub != null) {
				tvSub.setText(eps.size() + " episode • " + (hasDl ? ("Mengunduh " + avgPct + "%") : totalMb));
			}
			if (progTrack != null && progFill != null) {
				progTrack.setVisibility(hasDl ? View.VISIBLE : View.GONE);
				if (hasDl) {
					progTrack.post(new Runnable() {
						@Override public void run() {
							int tw = progTrack.getWidth();
							if (tw <= 0) return;
							int fw = Math.round(tw * (Math.max(0, Math.min(100, avgPct)) / 100f));
							progFill.setLayoutParams(new FrameLayout.LayoutParams(fw, ViewGroup.LayoutParams.MATCH_PARENT));
						}
					});
				}
			}

			if (thumb != null) {
				if (!cov.isEmpty() && !isFinishing() && !isDestroyed()) {
					Glide.with(DownloadsActivity.this).load(Uri.parse(cov))
						.placeholder(R.drawable.default_image).error(R.drawable.default_image).into(thumb);
				} else {
					thumb.setImageResource(R.drawable.default_image);
				}
			}

			boolean isSel = isGroupSelectionMode && selectedGroupKeys.contains(groupKey);
			GradientDrawable bg = new GradientDrawable();
			bg.setCornerRadius(14 * d);
			if (isSel) {
				bg.setColor(Color.argb(40, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
				bg.setStroke(Math.max(1, (int) (1.5f * d)), accentColor);
			} else {
				bg.setColor(Color.parseColor("#13161F"));
				bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
			}
			holder.itemView.setBackground(bg);

			holder.itemView.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (isGroupSelectionMode) {
						toggleGroupSelection(groupKey);
						return;
					}
					showEpisodesSheet(title, cov, eps);
				}
			});
			holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
				@Override
				public boolean onLongClick(View v) {
					if (!isGroupSelectionMode) {
						enterGroupSelectionMode(groupKey);
					} else {
						toggleGroupSelection(groupKey);
					}
					return true;
				}
			});
		}

		@Override
		public int getItemCount() {
			return items.size();
		}

		class ViewHolder extends RecyclerView.ViewHolder {
			ViewHolder(@NonNull View itemView) { super(itemView); }
		}
	}

	private String safeStr(HashMap<String, Object> map, String key, String def) {
		if (map == null || !map.containsKey(key) || map.get(key) == null) return def;
		return String.valueOf(map.get(key));
	}

	private long parseLongSafe(Object val) {
		if (val == null) return 0L;
		try {
			return Long.parseLong(String.valueOf(val).trim());
		} catch (Exception e) {
			return 0L;
		}
	}
}
