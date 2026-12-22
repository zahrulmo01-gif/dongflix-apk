package com.dongflix;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import org.json.JSONArray;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

public class DongflixStickerPanelHelper {

	public static final int REQ_PICK_STICKER = 9412;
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

	public interface OnStickerCreatedListener {
		void onCreated(String url, String name);
	}

	public static class StickerItem {
		public final String url;
		public final String name;
		public StickerItem(String url, String name) {
			this.url = url != null ? url : "";
			this.name = name != null ? name : "";
		}
	}

	public static void launchImagePicker(Activity activity) {
		Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
		pick.setType("image/*");
		activity.startActivityForResult(Intent.createChooser(pick, "Pilih gambar stiker"), REQ_PICK_STICKER);
	}

	public static int getSavedKeyboardHeight(Context ctx) {
		float d = ctx.getResources().getDisplayMetrics().density;
		int fallback = (int) (290 * d);
		int saved = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_KB_HEIGHT, 0);
		return saved >= (int) (200 * d) ? saved : fallback;
	}

	public static void saveKeyboardHeight(Context ctx, int heightPx) {
		float d = ctx.getResources().getDisplayMetrics().density;
		if (heightPx >= (int) (200 * d)) {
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

	private static Bitmap activeEditorBase = null;
	private static StickerPanel activePendingPanel = null;

	public static StickerPanel showStickerPickerDialog(
		final Activity activity,
		final OnStickerSelectedListener onSelect
	) {
		final BottomSheetDialog dlg = new BottomSheetDialog(activity);
		final StickerPanel[] ref = new StickerPanel[1];
		ref[0] = new StickerPanel(
			activity,
			new OnStickerSelectedListener() {
				@Override public void onStickerSelected(String stickerUrl) {
					dlg.dismiss();
					if (onSelect != null) onSelect.onStickerSelected(stickerUrl);
				}
			},
			new OnAddStickerClickListener() {
				@Override public void onAddStickerClicked() {
					activePendingPanel = ref[0];
					launchImagePicker(activity);
				}
			}
		);
		ref[0].show();
		dlg.setContentView(ref[0].root);
		dlg.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override public void onShow(DialogInterface d1) {
				View s = dlg.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (s != null) s.setBackgroundColor(Color.TRANSPARENT);
			}
		});
		dlg.show();
		return ref[0];
	}

	public static boolean handlePendingActivityResult(Activity activity, int requestCode, int resultCode, Intent data) {
		if (requestCode == REQ_PICK_STICKER && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
			openStickerEditorDialog(activity, data.getData(), new OnStickerCreatedListener() {
				@Override public void onCreated(String url, String name) {
					if (activePendingPanel != null) {
						activePendingPanel.addCreatedSticker(url, name);
					}
				}
			});
			return true;
		}
		return false;
	}

	public static void openStickerEditorDialog(
		final Activity activity,
		final Uri imageUri,
		final OnStickerCreatedListener onCreated
	) {
		if (activity == null || imageUri == null || activity.isFinishing() || activity.isDestroyed()) return;
		final Bitmap original = decodeScaledBitmap(activity, imageUri, 512);
		if (original == null) {
			DongflixToast.show(activity, "Gagal membaca gambar");
			return;
		}
		activeEditorBase = original;

		final boolean[] cutoutOn = new boolean[]{false};
		final String[] overlayText = new String[]{""};
		final Bitmap[] composedRef = new Bitmap[]{original};

		final float d = activity.getResources().getDisplayMetrics().density;
		final Dialog dlg = new Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
		if (dlg.getWindow() != null) {
			dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.BLACK));
		}

		LinearLayout root = new LinearLayout(activity);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.BLACK);
		root.setPadding((int) (18 * d), (int) (14 * d), (int) (18 * d), (int) (22 * d));

		// Top bar close button
		FrameLayout topBar = new FrameLayout(activity);
		TextView btnClose = new TextView(activity);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.WHITE);
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
		btnClose.setGravity(Gravity.CENTER);
		btnClose.setLayoutParams(new FrameLayout.LayoutParams((int) (40 * d), (int) (40 * d), Gravity.START | Gravity.CENTER_VERTICAL));
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { dlg.dismiss(); }
		});
		topBar.addView(btnClose);
		root.addView(topBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (44 * d)));

		// Center rounded square preview
		FrameLayout previewWrap = new FrameLayout(activity);
		LinearLayout.LayoutParams pwLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
		previewWrap.setLayoutParams(pwLp);

		int boxSz = Math.min(activity.getResources().getDisplayMetrics().widthPixels - (int) (56 * d), (int) (310 * d));
		FrameLayout previewFrame = new FrameLayout(activity);
		FrameLayout.LayoutParams pfLp = new FrameLayout.LayoutParams(boxSz, boxSz, Gravity.CENTER);
		previewFrame.setLayoutParams(pfLp);
		GradientDrawable pfBg = new GradientDrawable();
		pfBg.setColor(Color.parseColor("#0B0C10"));
		pfBg.setCornerRadius(20 * d);
		pfBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#26FFFFFF"));
		previewFrame.setBackground(pfBg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) previewFrame.setClipToOutline(true);

		final ImageView ivPreview = new ImageView(activity);
		ivPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
		ivPreview.setPadding((int) (10 * d), (int) (10 * d), (int) (10 * d), (int) (10 * d));
		ivPreview.setImageBitmap(original);
		previewFrame.addView(ivPreview, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		previewWrap.addView(previewFrame);
		root.addView(previewWrap);

		final Runnable refreshPreview = new Runnable() {
			@Override public void run() {
				Bitmap base = cutoutOn[0] ? applySimpleCutout(activeEditorBase) : activeEditorBase;
				if (overlayText[0] != null && !overlayText[0].trim().isEmpty()) {
					composedRef[0] = drawOverlayText(base, overlayText[0].trim());
				} else {
					composedRef[0] = base;
				}
				ivPreview.setImageBitmap(composedRef[0]);
			}
		};

		// Two circular tool buttons: Cutout & Tambahkan teks
		LinearLayout toolsRow = new LinearLayout(activity);
		toolsRow.setOrientation(LinearLayout.HORIZONTAL);
		toolsRow.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		trLp.bottomMargin = (int) (18 * d);
		toolsRow.setLayoutParams(trLp);

		final TextView tvCutoutCircle = buildToolCircle(activity, "✂", d);
		LinearLayout colCutout = wrapToolColumn(activity, tvCutoutCircle, "Cutout", d);
		colCutout.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				cutoutOn[0] = !cutoutOn[0];
				GradientDrawable bg = new GradientDrawable();
				bg.setShape(GradientDrawable.OVAL);
				bg.setColor(cutoutOn[0] ? ThemeAccentHelper.getPrimaryColor(activity) : Color.parseColor("#1E222D"));
				tvCutoutCircle.setBackground(bg);
				refreshPreview.run();
			}
		});
		toolsRow.addView(colCutout);

		View spacer = new View(activity);
		toolsRow.addView(spacer, new LinearLayout.LayoutParams((int) (28 * d), 1));

		final TextView tvTextCircle = buildToolCircle(activity, "Aa", d);
		LinearLayout colText = wrapToolColumn(activity, tvTextCircle, "Tambahkan\nteks", d);
		colText.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				final EditText etT = new EditText(activity);
				etT.setHint("Tulis teks stiker...");
				etT.setText(overlayText[0]);
				etT.setSingleLine(true);
				int pad = (int) (16 * d);
				LinearLayout wrap = new LinearLayout(activity);
				wrap.setPadding(pad, pad / 2, pad, 0);
				wrap.addView(etT, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
				new AlertDialog.Builder(activity)
					.setTitle("Tambahkan teks")
					.setView(wrap)
					.setPositiveButton("Pasang", new DialogInterface.OnClickListener() {
						@Override public void onClick(DialogInterface d1, int w) {
							overlayText[0] = etT.getText() != null ? etT.getText().toString().trim() : "";
							refreshPreview.run();
						}
					})
					.setNegativeButton("Hapus teks", new DialogInterface.OnClickListener() {
						@Override public void onClick(DialogInterface d1, int w) {
							overlayText[0] = "";
							refreshPreview.run();
						}
					})
					.show();
			}
		});
		toolsRow.addView(colText);
		root.addView(toolsRow);

		// Required sticker name input
		final EditText etName = new EditText(activity);
		etName.setHint("Nama stiker (wajib agar bisa dicari)");
		etName.setHintTextColor(Color.parseColor("#64748B"));
		etName.setTextColor(Color.WHITE);
		etName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		etName.setSingleLine(true);
		etName.setPadding((int) (16 * d), (int) (12 * d), (int) (16 * d), (int) (12 * d));
		GradientDrawable nameBg = new GradientDrawable();
		nameBg.setColor(Color.parseColor("#161A24"));
		nameBg.setCornerRadius(14 * d);
		nameBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#24FFFFFF"));
		etName.setBackground(nameBg);
		LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		nLp.bottomMargin = (int) (14 * d);
		etName.setLayoutParams(nLp);
		root.addView(etName);

		// Primary button: Buat stiker
		final TextView btnCreate = new TextView(activity);
		btnCreate.setText("Buat stiker");
		btnCreate.setTextColor(Color.WHITE);
		btnCreate.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		btnCreate.setTypeface(FontHelper.getBold(activity), Typeface.BOLD);
		btnCreate.setGravity(Gravity.CENTER);
		btnCreate.setPadding(0, (int) (14 * d), 0, (int) (14 * d));
		GradientDrawable createBg = new GradientDrawable();
		createBg.setColor(ThemeAccentHelper.getPrimaryColor(activity));
		createBg.setCornerRadius(999f);
		btnCreate.setBackground(createBg);

		final boolean[] uploading = new boolean[]{false};
		btnCreate.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (uploading[0]) return;
				final String name = etName.getText() != null ? etName.getText().toString().trim() : "";
				if (name.isEmpty()) {
					DongflixToast.show(activity, "Nama stiker wajib diisi");
					etName.requestFocus();
					return;
				}
				uploading[0] = true;
				btnCreate.setText("Mengunggah...");
				btnCreate.setAlpha(0.7f);
				try {
					File tmp = new File(activity.getCacheDir(), "sticker_" + System.currentTimeMillis() + ".png");
					FileOutputStream fos = new FileOutputStream(tmp);
					composedRef[0].compress(Bitmap.CompressFormat.PNG, 95, fos);
					fos.flush();
					fos.close();

					FeedStorageConfig.uploadMediaToR2(activity, Uri.fromFile(tmp), "stickers", "image/png", "png", new FeedStorageConfig.R2UploadCallback() {
						@Override public void onSuccess(final String publicUrl) {
							HashMap<String, Object> data = new HashMap<>();
							data.put("url", publicUrl);
							data.put("name", name);
							data.put("nameLower", name.toLowerCase(Locale.US));
							data.put("createdAt", System.currentTimeMillis());
							FirebaseDatabase.getInstance(FIREBASE_DB_URL)
								.getReference("stickers")
								.push()
								.setValue(data)
								.addOnSuccessListener(new OnSuccessListener<Void>() {
									@Override public void onSuccess(Void unused) {
										dlg.dismiss();
										DongflixToast.show(activity, "Stiker berhasil dibuat");
										if (onCreated != null) onCreated.onCreated(publicUrl, name);
									}
								})
								.addOnFailureListener(new OnFailureListener() {
									@Override public void onFailure(@NonNull Exception e) {
										uploading[0] = false;
										btnCreate.setText("Buat stiker");
										btnCreate.setAlpha(1f);
										DongflixToast.show(activity, "Gagal menyimpan ke Firebase");
									}
								});
						}
						@Override public void onError(String message) {
							uploading[0] = false;
							btnCreate.setText("Buat stiker");
							btnCreate.setAlpha(1f);
							DongflixToast.show(activity, message != null ? message : "Gagal unggah stiker");
						}
					});
				} catch (Exception e) {
					uploading[0] = false;
					btnCreate.setText("Buat stiker");
					btnCreate.setAlpha(1f);
					DongflixToast.show(activity, "Gagal memproses stiker");
				}
			}
		});
		root.addView(btnCreate, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		dlg.setContentView(root);
		dlg.show();
	}

	private static TextView buildToolCircle(Activity act, String label, float d) {
		TextView tv = new TextView(act);
		tv.setText(label);
		tv.setTextColor(Color.WHITE);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tv.setTypeface(null, Typeface.BOLD);
		tv.setGravity(Gravity.CENTER);
		int sz = (int) (56 * d);
		tv.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
		GradientDrawable bg = new GradientDrawable();
		bg.setShape(GradientDrawable.OVAL);
		bg.setColor(Color.parseColor("#1E222D"));
		tv.setBackground(bg);
		return tv;
	}

	private static LinearLayout wrapToolColumn(Activity act, View circle, String caption, float d) {
		LinearLayout col = new LinearLayout(act);
		col.setOrientation(LinearLayout.VERTICAL);
		col.setGravity(Gravity.CENTER_HORIZONTAL);
		col.addView(circle);
		TextView tv = new TextView(act);
		tv.setText(caption);
		tv.setTextColor(Color.parseColor("#CBD5E1"));
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tv.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.topMargin = (int) (6 * d);
		tv.setLayoutParams(lp);
		col.addView(tv);
		return col;
	}

	private static Bitmap decodeScaledBitmap(Activity act, Uri uri, int maxDim) {
		try {
			InputStream is = act.getContentResolver().openInputStream(uri);
			Bitmap raw = BitmapFactory.decodeStream(is);
			if (is != null) is.close();
			if (raw == null) return null;
			int w = raw.getWidth();
			int h = raw.getHeight();
			if (w <= maxDim && h <= maxDim) return raw.copy(Bitmap.Config.ARGB_8888, true);
			float scale = Math.min((float) maxDim / w, (float) maxDim / h);
			int nw = Math.max(1, Math.round(w * scale));
			int nh = Math.max(1, Math.round(h * scale));
			return Bitmap.createScaledBitmap(raw, nw, nh, true).copy(Bitmap.Config.ARGB_8888, true);
		} catch (Exception e) {
			return null;
		}
	}

	private static Bitmap applySimpleCutout(Bitmap src) {
		int w = src.getWidth();
		int h = src.getHeight();
		Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
		int[] pixels = new int[w * h];
		out.getPixels(pixels, 0, w, 0, 0, w, h);
		int refColor = pixels[0];
		int rr = Color.red(refColor), rg = Color.green(refColor), rb = Color.blue(refColor);
		for (int i = 0; i < pixels.length; i++) {
			int c = pixels[i];
			int dr = Color.red(c) - rr;
			int dg = Color.green(c) - rg;
			int db = Color.blue(c) - rb;
			if (dr * dr + dg * dg + db * db < 2800) {
				pixels[i] = Color.TRANSPARENT;
			}
		}
		out.setPixels(pixels, 0, w, 0, 0, w, h);
		return out;
	}

	private static Bitmap drawOverlayText(Bitmap src, String text) {
		Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
		Canvas canvas = new Canvas(out);
		float textSize = Math.max(28f, out.getWidth() * 0.12f);
		Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
		stroke.setStyle(Paint.Style.STROKE);
		stroke.setStrokeWidth(textSize * 0.18f);
		stroke.setColor(Color.BLACK);
		stroke.setTextSize(textSize);
		stroke.setTextAlign(Paint.Align.CENTER);
		stroke.setTypeface(Typeface.DEFAULT_BOLD);

		Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
		fill.setStyle(Paint.Style.FILL);
		fill.setColor(Color.WHITE);
		fill.setTextSize(textSize);
		fill.setTextAlign(Paint.Align.CENTER);
		fill.setTypeface(Typeface.DEFAULT_BOLD);

		float x = out.getWidth() / 2f;
		float y = out.getHeight() - textSize * 0.45f;
		canvas.drawText(text, x, y, stroke);
		canvas.drawText(text, x, y, fill);
		return out;
	}

	public static class StickerPanel {
		public final LinearLayout root;
		private final Activity activity;
		private final OnStickerSelectedListener onSelect;
		private final OnAddStickerClickListener onAdd;
		private final EditText etSearch;
		private final TextView tvSearchClear;
		private final TextView tvRecentHeader;
		private final TextView tvSavedHeader;
		private final GridLayout recentGrid;
		private final GridLayout savedGrid;
		private final ProgressBar loadingBar;
		private final ArrayList<StickerItem> loadedItems = new ArrayList<>();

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

			// Search bar inside sticker panel
			LinearLayout searchPill = new LinearLayout(activity);
			searchPill.setOrientation(LinearLayout.HORIZONTAL);
			searchPill.setGravity(Gravity.CENTER_VERTICAL);
			GradientDrawable sBg = new GradientDrawable();
			sBg.setColor(Color.parseColor("#1D2230"));
			sBg.setCornerRadius(12 * d);
			searchPill.setBackground(sBg);
			searchPill.setPadding((int) (12 * d), 0, (int) (6 * d), 0);
			LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (36 * d));
			spLp.leftMargin = (int) (14 * d);
			spLp.rightMargin = (int) (14 * d);
			spLp.bottomMargin = (int) (8 * d);
			searchPill.setLayoutParams(spLp);

			ImageView ivSearch = new ImageView(activity);
			ivSearch.setImageResource(R.drawable.ic_search);
			ivSearch.setColorFilter(Color.parseColor("#64748B"), PorterDuff.Mode.SRC_IN);
			LinearLayout.LayoutParams siLp = new LinearLayout.LayoutParams((int) (16 * d), (int) (16 * d));
			siLp.rightMargin = (int) (8 * d);
			ivSearch.setLayoutParams(siLp);
			searchPill.addView(ivSearch);

			etSearch = new EditText(activity);
			etSearch.setHint("Cari stiker...");
			etSearch.setHintTextColor(Color.parseColor("#64748B"));
			etSearch.setTextColor(Color.WHITE);
			etSearch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			etSearch.setSingleLine(true);
			etSearch.setBackground(null);
			etSearch.setPadding(0, 0, 0, 0);
			etSearch.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			searchPill.addView(etSearch);

			tvSearchClear = new TextView(activity);
			tvSearchClear.setText("✕");
			tvSearchClear.setTextColor(Color.parseColor("#94A3B8"));
			tvSearchClear.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			tvSearchClear.setGravity(Gravity.CENTER);
			tvSearchClear.setVisibility(View.GONE);
			tvSearchClear.setLayoutParams(new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d)));
			tvSearchClear.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) { etSearch.setText(""); }
			});
			searchPill.addView(tvSearchClear);

			etSearch.addTextChangedListener(new TextWatcher() {
				@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
				@Override public void onTextChanged(CharSequence s, int start, int before, int count) {
					boolean has = s != null && s.length() > 0;
					tvSearchClear.setVisibility(has ? View.VISIBLE : View.GONE);
					renderRecents();
					renderSaved();
				}
				@Override public void afterTextChanged(Editable s) {}
			});
			root.addView(searchPill);

			loadingBar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
			loadingBar.setIndeterminate(true);
			loadingBar.setVisibility(View.GONE);
			root.addView(loadingBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (3 * d)));

			ScrollView sv = new ScrollView(activity);
			sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
			LinearLayout content = new LinearLayout(activity);
			content.setOrientation(LinearLayout.VERTICAL);
			content.setPadding((int) (12 * d), (int) (2 * d), (int) (12 * d), (int) (16 * d));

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

			tvSavedHeader = new TextView(activity);
			tvSavedHeader.setText("Disimpan");
			tvSavedHeader.setTextColor(Color.parseColor("#94A3B8"));
			tvSavedHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			tvSavedHeader.setTypeface(FontHelper.getSemiBold(activity), Typeface.NORMAL);
			LinearLayout.LayoutParams shLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			shLp.leftMargin = (int) (4 * d);
			shLp.topMargin = (int) (10 * d);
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
			if (loadedItems.isEmpty()) loadFromFirebase();
			else renderSaved();
		}

		public void hide() {
			root.setVisibility(View.GONE);
		}

		public void addCreatedSticker(String url, String name) {
			loadedItems.add(0, new StickerItem(url, name));
			renderSaved();
		}

		public void loadFromFirebase() {
			FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("stickers")
				.addListenerForSingleValueEvent(new ValueEventListener() {
					@Override
					public void onDataChange(@NonNull DataSnapshot snap) {
						if (activity.isFinishing() || activity.isDestroyed()) return;
						loadedItems.clear();
						for (DataSnapshot ch : snap.getChildren()) {
							String url = ch.child("url").getValue() != null ? ch.child("url").getValue().toString().trim()
								: (ch.getValue() != null ? ch.getValue().toString().trim() : "");
							String name = ch.child("name").getValue() != null ? ch.child("name").getValue().toString().trim() : "";
							if (url.startsWith("http")) loadedItems.add(0, new StickerItem(url, name));
						}
						renderRecents();
						renderSaved();
					}
					@Override public void onCancelled(@NonNull DatabaseError error) {}
				});
		}

		private String currentQuery() {
			return etSearch.getText() != null ? etSearch.getText().toString().trim().toLowerCase(Locale.US) : "";
		}

		private void renderRecents() {
			float d = activity.getResources().getDisplayMetrics().density;
			String q = currentQuery();
			ArrayList<String> recents = loadRecentStickers(activity);
			recentGrid.removeAllViews();
			if (!q.isEmpty() || recents.isEmpty()) {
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
			String q = currentQuery();
			tvSavedHeader.setText(q.isEmpty() ? "Disimpan" : "Hasil pencarian");
			savedGrid.removeAllViews();
			int cellSz = getCellSize(d);

			if (q.isEmpty()) {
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
						activePendingPanel = StickerPanel.this;
						if (onAdd != null) onAdd.onAddStickerClicked();
						else launchImagePicker(activity);
					}
				});
				savedGrid.addView(btnAdd);
			}

			for (StickerItem item : loadedItems) {
				if (!q.isEmpty() && !item.name.toLowerCase(Locale.US).contains(q)) continue;
				savedGrid.addView(createStickerTile(item.url, cellSz, d));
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
	}
}
