package com.dongflix;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import org.json.JSONArray;
import java.util.ArrayList;
import java.util.HashMap;

public class DongflixStickerPanelHelper {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
	private static final String PREFS = "dongflix_sticker_panel";
	private static final String KEY_KB_HEIGHT = "keyboard_height_px";
	private static final String KEY_RECENTS = "recent_sticker_urls";
	private static final int MAX_RECENTS = 8;

	public interface OnStickerSelectedListener {
		void onStickerSelected(String stickerUrl);
	}

	public interface OnAddStickerClickListener {
		void onAddStickerClicked();
	}

	public static int getSavedKeyboardHeight(Context ctx) {
		float d = ctx.getResources().getDisplayMetrics().density;
		int fallback = (int) (270 * d);
		int saved = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_KB_HEIGHT, 0);
		return saved >= (int) (180 * d) ? saved : fallback;
	}

	public static void saveKeyboardHeight(Context ctx, int heightPx) {
		float d = ctx.getResources().getDisplayMetrics().density;
		if (heightPx >= (int) (180 * d)) {
			ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_KB_HEIGHT, heightPx).apply();
		}
	}

	public static void recordRecentSticker(Context ctx, String url) {
		if (ctx == null || url == null || url.trim().isEmpty()) return;
		SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
		ArrayList<String> list = loadRecentStickers(ctx);
		list.remove(url);
		list.add(0, url);
		while (list.size() > MAX_RECENTS) list.remove(list.size() - 1);
		JSONArray arr = new JSONArray();
		for (String u : list) arr.put(u);
		sp.edit().putString(KEY_RECENTS, arr.toString()).apply();
	}

	private static ArrayList<String> loadRecentStickers(Context ctx) {
		ArrayList<String> out = new ArrayList<>();
		String raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_RECENTS, "");
		if (raw == null || raw.isEmpty()) return out;
		try {
			JSONArray arr = new JSONArray(raw);
			for (int i = 0; i < arr.length(); i++) {
				String u = arr.optString(i, "").trim();
				if (u.startsWith("http")) out.add(u);
			}
		} catch (Exception ignored) {}
		return out;
	}

	public static class StickerPanel {
		public final LinearLayout root;
		private final Activity activity;
		private final OnStickerSelectedListener onSelect;
		private final OnAddStickerClickListener onAdd;
		private final TextView tvRecentHeader;
		private final GridLayout recentGrid;
		private final GridLayout savedGrid;
		private final ProgressBar loadingBar;
		private final ArrayList<String> loadedUrls = new ArrayList<>();
		private boolean isUploading = false;

		public StickerPanel(Activity activity, OnStickerSelectedListener onSelect, OnAddStickerClickListener onAdd) {
			this.activity = activity;
			this.onSelect = onSelect;
			this.onAdd = onAdd;

			final float d = activity.getResources().getDisplayMetrics().density;
			root = new LinearLayout(activity);
			root.setOrientation(LinearLayout.VERTICAL);
			root.setVisibility(View.GONE);
			root.setLayoutParams(new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				getSavedKeyboardHeight(activity)
			));

			GradientDrawable bg = new GradientDrawable();
			bg.setColor(Color.parseColor("#131722"));
			bg.setCornerRadii(new float[]{20 * d, 20 * d, 20 * d, 20 * d, 0, 0, 0, 0});
			root.setBackground(bg);

			// Drag handle bar
			View handle = new View(activity);
			GradientDrawable hBg = new GradientDrawable();
			hBg.setColor(Color.parseColor("#33FFFFFF"));
			hBg.setCornerRadius(999f);
			handle.setBackground(hBg);
			LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (36 * d), (int) (4 * d));
			hLp.gravity = Gravity.CENTER_HORIZONTAL;
			hLp.topMargin = (int) (10 * d);
			hLp.bottomMargin = (int) (8 * d);
			handle.setLayoutParams(hLp);
			root.addView(handle);

			loadingBar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
			loadingBar.setIndeterminate(true);
			loadingBar.setVisibility(View.GONE);
			root.addView(loadingBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (3 * d)));

			ScrollView sv = new ScrollView(activity);
			sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
			LinearLayout content = new LinearLayout(activity);
			content.setOrientation(LinearLayout.VERTICAL);
			content.setPadding((int) (12 * d), (int) (4 * d), (int) (12 * d), (int) (16 * d));

			tvRecentHeader = new TextView(activity);
			tvRecentHeader.setText("Baru saja digunakan");
			tvRecentHeader.setTextColor(Color.parseColor("#94A3B8"));
			tvRecentHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			tvRecentHeader.setTypeface(FontHelper.getSemiBold(activity), Typeface.NORMAL);
			LinearLayout.LayoutParams rhLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			rhLp.leftMargin = (int) (4 * d);
			rhLp.bottomMargin = (int) (6 * d);
			tvRecentHeader.setLayoutParams(rhLp);
			content.addView(tvRecentHeader);

			recentGrid = new GridLayout(activity);
			recentGrid.setColumnCount(4);
			content.addView(recentGrid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

			TextView tvSavedHeader = new TextView(activity);
			tvSavedHeader.setText("Disimpan");
			tvSavedHeader.setTextColor(Color.parseColor("#94A3B8"));
			tvSavedHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			tvSavedHeader.setTypeface(FontHelper.getSemiBold(activity), Typeface.NORMAL);
			LinearLayout.LayoutParams shLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			shLp.leftMargin = (int) (4 * d);
			shLp.topMargin = (int) (12 * d);
			shLp.bottomMargin = (int) (6 * d);
			tvSavedHeader.setLayoutParams(shLp);
			content.addView(tvSavedHeader);

			savedGrid = new GridLayout(activity);
			savedGrid.setColumnCount(4);
			content.addView(savedGrid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

			sv.addView(content);
			root.addView(sv);
		}

		public void setHeight(int heightPx) {
			ViewGroup.LayoutParams lp = root.getLayoutParams();
			if (lp != null && lp.height != heightPx) {
				lp.height = heightPx;
				root.setLayoutParams(lp);
			}
		}

		public boolean isOpen() {
			return root.getVisibility() == View.VISIBLE;
		}

		public void show() {
			setHeight(getSavedKeyboardHeight(activity));
			root.setVisibility(View.VISIBLE);
			renderRecents();
			if (loadedUrls.isEmpty()) loadFromFirebase();
			else renderSaved();
		}

		public void hide() {
			root.setVisibility(View.GONE);
		}

		public void loadFromFirebase() {
			FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("stickers")
				.addListenerForSingleValueEvent(new ValueEventListener() {
					@Override
					public void onDataChange(@NonNull DataSnapshot snap) {
						if (activity.isFinishing() || activity.isDestroyed()) return;
						loadedUrls.clear();
						for (DataSnapshot ch : snap.getChildren()) {
							String url = ch.child("url").getValue() != null ? ch.child("url").getValue().toString().trim()
								: (ch.getValue() != null ? ch.getValue().toString().trim() : "");
							if (url.startsWith("http")) loadedUrls.add(0, url);
						}
						renderRecents();
						renderSaved();
					}
					@Override public void onCancelled(@NonNull DatabaseError error) {}
				});
		}

		private void renderRecents() {
			float d = activity.getResources().getDisplayMetrics().density;
			ArrayList<String> recents = loadRecentStickers(activity);
			recentGrid.removeAllViews();
			if (recents.isEmpty()) {
				tvRecentHeader.setVisibility(View.GONE);
				recentGrid.setVisibility(View.GONE);
				return;
			}
			tvRecentHeader.setVisibility(View.VISIBLE);
			recentGrid.setVisibility(View.VISIBLE);
			int cellSz = getCellSize(d);
			for (final String url : recents) {
				recentGrid.addView(createStickerTile(url, cellSz, d));
			}
		}

		private void renderSaved() {
			float d = activity.getResources().getDisplayMetrics().density;
			savedGrid.removeAllViews();
			int cellSz = getCellSize(d);

			// "+" button tile to create/upload new sticker
			TextView btnAdd = new TextView(activity);
			btnAdd.setText("+");
			btnAdd.setTextColor(Color.parseColor("#CBD5E1"));
			btnAdd.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f);
			btnAdd.setGravity(Gravity.CENTER);
			GradientDrawable addBg = new GradientDrawable();
			addBg.setColor(Color.parseColor("#242938"));
			addBg.setCornerRadius(14 * d);
			btnAdd.setBackground(addBg);
			GridLayout.LayoutParams alp = new GridLayout.LayoutParams();
			alp.width = cellSz;
			alp.height = cellSz;
			alp.setMargins((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
			btnAdd.setLayoutParams(alp);
			btnAdd.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					if (isUploading) {
						DongflixToast.show(activity, "Sedang mengunggah stiker...");
						return;
					}
					if (onAdd != null) onAdd.onAddStickerClicked();
				}
			});
			savedGrid.addView(btnAdd);

			for (String url : loadedUrls) {
				savedGrid.addView(createStickerTile(url, cellSz, d));
			}
		}

		private int getCellSize(float d) {
			return (activity.getResources().getDisplayMetrics().widthPixels - (int) (56 * d)) / 4;
		}

		private View createStickerTile(final String url, int cellSz, float d) {
			ImageView iv = new ImageView(activity);
			GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
			glp.width = cellSz;
			glp.height = cellSz;
			glp.setMargins((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
			iv.setLayoutParams(glp);
			iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				GradientDrawable roundBg = new GradientDrawable();
				roundBg.setColor(Color.parseColor("#1D2230"));
				roundBg.setCornerRadius(12 * d);
				iv.setBackground(roundBg);
				iv.setClipToOutline(true);
			}
			Glide.with(activity)
				.load(url)
				.transform(new RoundedCorners((int) (12 * d)))
				.into(iv);
			iv.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					recordRecentSticker(activity, url);
					renderRecents();
					if (onSelect != null) onSelect.onStickerSelected(url);
				}
			});
			return iv;
		}

		public void uploadStickerFromUri(Uri uri) {
			if (uri == null || isUploading) return;
			isUploading = true;
			loadingBar.setVisibility(View.VISIBLE);
			DongflixToast.show(activity, "Mengunggah stiker...");

			String mime = activity.getContentResolver().getType(uri);
			if (mime == null || mime.trim().isEmpty()) mime = "image/png";
			String ext = "png";
			if (mime.contains("gif")) ext = "gif";
			else if (mime.contains("webp")) ext = "webp";
			else if (mime.contains("jpeg") || mime.contains("jpg")) ext = "jpg";

			FeedStorageConfig.uploadMediaToR2(activity, uri, "stickers", mime, ext, new FeedStorageConfig.R2UploadCallback() {
				@Override
				public void onSuccess(final String publicUrl) {
					HashMap<String, Object> data = new HashMap<>();
					data.put("url", publicUrl);
					data.put("createdAt", System.currentTimeMillis());
					FirebaseDatabase.getInstance(FIREBASE_DB_URL)
						.getReference("stickers")
						.push()
						.setValue(data)
						.addOnSuccessListener(new com.google.android.gms.tasks.OnSuccessListener<Void>() {
							@Override public void onSuccess(Void unused) {
								isUploading = false;
								loadingBar.setVisibility(View.GONE);
								loadedUrls.add(0, publicUrl);
								renderSaved();
								DongflixToast.show(activity, "Stiker berhasil ditambahkan");
							}
						})
						.addOnFailureListener(new com.google.android.gms.tasks.OnFailureListener() {
							@Override public void onFailure(@NonNull Exception e) {
								isUploading = false;
								loadingBar.setVisibility(View.GONE);
								DongflixToast.show(activity, "Gagal menyimpan stiker ke Firebase");
							}
						});
				}

				@Override
				public void onError(String message) {
					isUploading = false;
					loadingBar.setVisibility(View.GONE);
					DongflixToast.show(activity, message != null ? message : "Gagal unggah stiker");
				}
			});
		}
	}
}
