package com.dongflix;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.TextUtils;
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
import androidx.core.content.FileProvider;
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

	private RecyclerView recyclerDownloads;
	private LinearLayout layoutEmpty;
	private TextView tvCountBadge;
	private final ArrayList<HashMap<String, Object>> groupedDownloads = new ArrayList<>();

	@Override
	protected void onCreate(@Nullable Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setupTransparentStatusBar();
		buildUi();
		refreshDownloads();
	}

	@Override
	protected void onResume() {
		super.onResume();
		refreshDownloads();
	}

	private void setupTransparentStatusBar() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
			);
			getWindow().setStatusBarColor(Color.TRANSPARENT);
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

		LinearLayout topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.HORIZONTAL);
		topBar.setGravity(Gravity.CENTER_VERTICAL);
		topBar.setPadding((int) (16 * d), statusH + (int) (12 * d), (int) (16 * d), (int) (12 * d));
		topBar.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		FrameLayout btnBack = new FrameLayout(this);
		int backSz = (int) (38 * d);
		LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(backSz, backSz);
		bLp.rightMargin = (int) (12 * d);
		btnBack.setLayoutParams(bLp);
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#12141A"));
		backBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		btnBack.setBackground(backBg);

		ImageView ivBack = new ImageView(this);
		int arSz = (int) (18 * d);
		ivBack.setLayoutParams(new FrameLayout.LayoutParams(arSz, arSz, Gravity.CENTER));
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnBack.addView(ivBack);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finish(); }
		});

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Unduhan");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		tvCountBadge = new TextView(this);
		tvCountBadge.setText("0 item");
		tvCountBadge.setTextColor(Color.parseColor("#94A3B8"));
		tvCountBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvCountBadge.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			tvCountBadge.setFontFeatureSettings("tnum");
		}
		tvCountBadge.setPadding((int) (10 * d), (int) (5 * d), (int) (10 * d), (int) (5 * d));
		GradientDrawable badgeBg = new GradientDrawable();
		badgeBg.setColor(Color.parseColor("#141720"));
		badgeBg.setCornerRadius(100f);
		badgeBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		tvCountBadge.setBackground(badgeBg);

		topBar.addView(btnBack);
		topBar.addView(tvTitle);
		topBar.addView(tvCountBadge);
		root.addView(topBar);

		layoutEmpty = new LinearLayout(this);
		layoutEmpty.setOrientation(LinearLayout.VERTICAL);
		layoutEmpty.setGravity(Gravity.CENTER);
		layoutEmpty.setPadding((int) (24 * d), (int) (48 * d), (int) (24 * d), (int) (80 * d));
		layoutEmpty.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		layoutEmpty.setVisibility(View.GONE);

		TextView tvEmptyTitle = new TextView(this);
		tvEmptyTitle.setText("Belum ada unduhan");
		tvEmptyTitle.setTextColor(Color.WHITE);
		tvEmptyTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvEmptyTitle.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		tvEmptyTitle.setGravity(Gravity.CENTER);

		TextView tvEmptyDesc = new TextView(this);
		tvEmptyDesc.setText("Video yang kamu unduh akan tersimpan di sini.");
		tvEmptyDesc.setTextColor(Color.parseColor("#64748B"));
		tvEmptyDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvEmptyDesc.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
		tvEmptyDesc.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams edLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		edLp.topMargin = (int) (6 * d);
		tvEmptyDesc.setLayoutParams(edLp);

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
			if ("completed".equals(status)) {
				long sz = tot > 0L ? tot : dl;
				row.put("size_mb", String.format(Locale.US, "%.1f MB", sz / (1024f * 1024f)));
			} else if ("failed".equals(status)) {
				row.put("size_mb", "Gagal");
			} else {
				row.put("size_mb", String.format(Locale.US, "%d%% • %.1f MB", pct, dl / (1024f * 1024f)));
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
		for (ArrayList<HashMap<String, Object>> eps : grouped.values()) {
			if (eps == null || eps.isEmpty()) continue;
			HashMap<String, Object> first = eps.get(0);
			String title = safeStr(first, "title", "Video Offline").trim();
			if (title.isEmpty()) title = "Video Offline";
			String cover = "";
			for (HashMap<String, Object> ep : eps) {
				String c = safeStr(ep, "cover", "");
				if (c.isEmpty()) c = safeStr(ep, "poster", "");
				if (!c.isEmpty()) { cover = c; break; }
			}
			HashMap<String, Object> summary = new HashMap<>();
			summary.put("title", title);
			summary.put("cover", cover);
			summary.put("episodes", eps);
			groupedDownloads.add(summary);
		}

		if (tvCountBadge != null) tvCountBadge.setText(groupedDownloads.size() + " item");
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
					item.put("size_mb", String.format(Locale.US, "%.1f MB", f.length() / (1024f * 1024f)));
					out.add(item);
				}
			}
		}
	}

	private void openDownloadedVideoSafely(String filePath, String title) {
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
		try {
			Intent intent = new Intent(Intent.ACTION_VIEW);
			Uri uri;
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
				uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", videoFile);
				intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
			} else {
				uri = Uri.fromFile(videoFile);
			}
			intent.setDataAndType(uri, "video/*");
			startActivity(Intent.createChooser(intent, "Putar " + title));
		} catch (Exception e) {
			DongflixToast.show(this, "Tidak ada pemutar video yang mendukung file ini");
		}
	}

	@SuppressWarnings("unchecked")
	private void showEpisodesSheet(final String title, final ArrayList<HashMap<String, Object>> episodes) {
		if (episodes == null || episodes.isEmpty() || isFinishing() || isDestroyed()) return;
		final BottomSheetDialog dialog = new BottomSheetDialog(this);
		float d = getResources().getDisplayMetrics().density;

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (14 * d), (int) (18 * d), (int) (22 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#11141C"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText(title);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvTitle.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		root.addView(tvTitle);

		TextView tvSub = new TextView(this);
		tvSub.setText(episodes.size() + " episode tersimpan");
		tvSub.setTextColor(Color.parseColor("#94A3B8"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		sLp.topMargin = (int) (4 * d);
		sLp.bottomMargin = (int) (14 * d);
		tvSub.setLayoutParams(sLp);
		root.addView(tvSub);

		for (final HashMap<String, Object> ep : episodes) {
			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			row.setPadding((int) (12 * d), (int) (12 * d), (int) (12 * d), (int) (12 * d));
			LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rLp.bottomMargin = (int) (8 * d);
			row.setLayoutParams(rLp);
			GradientDrawable rBg = new GradientDrawable();
			rBg.setColor(Color.parseColor("#181C26"));
			rBg.setCornerRadius(12 * d);
			row.setBackground(rBg);

			LinearLayout info = new LinearLayout(this);
			info.setOrientation(LinearLayout.VERTICAL);
			info.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			TextView tvEp = new TextView(this);
			String epLabel = safeStr(ep, "episode", "Offline");
			tvEp.setText(epLabel.toUpperCase(Locale.US).startsWith("EP") || "Offline".equalsIgnoreCase(epLabel) ? epLabel : "Episode " + epLabel);
			tvEp.setTextColor(Color.WHITE);
			tvEp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
			tvEp.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);

			TextView tvSize = new TextView(this);
			tvSize.setText(safeStr(ep, "size_mb", ""));
			tvSize.setTextColor(Color.parseColor("#94A3B8"));
			tvSize.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			info.addView(tvEp);
			info.addView(tvSize);

			TextView btnDelete = new TextView(this);
			btnDelete.setText("Hapus");
			btnDelete.setTextColor(Color.parseColor("#FCA5A5"));
			btnDelete.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			btnDelete.setPadding((int) (10 * d), (int) (6 * d), (int) (10 * d), (int) (6 * d));
			btnDelete.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					String taskId = safeStr(ep, "id", "");
					String path = safeStr(ep, "file_path", "");
					if (!taskId.isEmpty()) DongflixDownloadManager.getInstance().removeTask(DownloadsActivity.this, taskId);
					if (!path.isEmpty()) {
						try {
							File f = new File(path);
							if (f.exists()) f.delete();
						} catch (Exception ignored) {}
					}
					dialog.dismiss();
					refreshDownloads();
				}
			});

			row.addView(info);
			row.addView(btnDelete);
			row.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					dialog.dismiss();
					openDownloadedVideoSafely(safeStr(ep, "file_path", ""), title);
				}
			});
			root.addView(row);
		}

		dialog.setContentView(root);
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
			lp.bottomMargin = (int) (10 * d);
			card.setLayoutParams(lp);
			GradientDrawable bg = new GradientDrawable();
			bg.setColor(Color.parseColor("#13161F"));
			bg.setCornerRadius(14 * d);
			bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
			card.setBackground(bg);

			CardView thumbCard = new CardView(parent.getContext());
			LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams((int) (60 * d), (int) (82 * d));
			tLp.rightMargin = (int) (12 * d);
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
			tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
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
			sLp.topMargin = (int) (6 * d);
			tvSub.setLayoutParams(sLp);
			tvSub.setTag("sub");

			info.addView(tvTitle);
			info.addView(tvSub);

			ImageView chev = new ImageView(parent.getContext());
			chev.setLayoutParams(new LinearLayout.LayoutParams((int) (16 * d), (int) (16 * d)));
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
			HashMap<String, Object> item = items.get(position);
			if (item == null) return;
			final String title = safeStr(item, "title", "Video Offline");
			String cov = safeStr(item, "cover", "");
			final ArrayList<HashMap<String, Object>> eps = item.get("episodes") instanceof ArrayList
				? (ArrayList<HashMap<String, Object>>) item.get("episodes")
				: new ArrayList<HashMap<String, Object>>();

			ImageView thumb = holder.itemView.findViewWithTag("thumb");
			TextView tvTitle = holder.itemView.findViewWithTag("title");
			TextView tvSub = holder.itemView.findViewWithTag("sub");

			if (tvTitle != null) tvTitle.setText(title);
			if (tvSub != null) tvSub.setText(eps.size() + " episode tersimpan");
			if (thumb != null) {
				if (!cov.isEmpty() && !isFinishing() && !isDestroyed()) {
					Glide.with(DownloadsActivity.this).load(Uri.parse(cov))
						.placeholder(R.drawable.default_image).error(R.drawable.default_image).into(thumb);
				} else {
					thumb.setImageResource(R.drawable.default_image);
				}
			}
			holder.itemView.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showEpisodesSheet(title, eps);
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
