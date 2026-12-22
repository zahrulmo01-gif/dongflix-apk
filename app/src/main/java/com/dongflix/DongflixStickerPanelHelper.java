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
import android.graphics.Matrix;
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
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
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
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Locale;

public class DongflixStickerPanelHelper {

	public static final int REQ_PICK_STICKER = 9412;
	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
	private static final String PREFS = "dongflix_sticker_panel";
	private static final String KEY_KB_HEIGHT = "keyboard_height_px";
	private static final String KEY_RECENTS = "recent_sticker_urls";
	private static final int MAX_RECENTS = 4;
	private static final String[] DEFAULT_TAGS = {"Meme", "Donghua"};
	private static final String ADMIN_EMAIL = "zahrulms01@gmail.com";

	public interface OnStickerSelectedListener {
		void onStickerSelected(String stickerUrl);
	}

	public interface OnAddStickerClickListener {
		void onAddStickerClicked();
	}

	public interface OnStickerCreatedListener {
		void onCreated(String url, String name, String tag);
	}

	public static class StickerItem {
		public final String key;
		public final String url;
		public final String name;
		public final String tag;
		public final String createdBy;
		public final long createdAt;
		public StickerItem(String key, String url, String name, String tag, String createdBy, long createdAt) {
			this.key = key != null ? key : "";
			this.url = url != null ? url : "";
			this.name = name != null ? name : "";
			this.tag = tag != null ? tag : "";
			this.createdBy = createdBy != null ? createdBy : "";
			this.createdAt = createdAt;
		}
	}

	private static String getCurrentUserEmail() {
		com.google.firebase.auth.FirebaseUser fu = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
		return (fu != null && fu.getEmail() != null) ? fu.getEmail().trim().toLowerCase(Locale.US) : "";
	}

	private static boolean cachedIsAdmin = false;

	private static void checkCurrentUserAdminStatus() {
		String me = getCurrentUserEmail();
		if (me.isEmpty()) return;
		if (ADMIN_EMAIL.equalsIgnoreCase(me)) {
			cachedIsAdmin = true;
			return;
		}
		String key = me.replace(".", ",");
		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users").child(key)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snap) {
					if (!snap.exists()) return;
					String st = snap.child("status").getValue() != null ? snap.child("status").getValue().toString().trim() : "";
					String rl = snap.child("role").getValue() != null ? snap.child("role").getValue().toString().trim() : "";
					cachedIsAdmin = "admin".equalsIgnoreCase(st) || "admin".equalsIgnoreCase(rl);
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private static boolean canDeleteSticker(StickerItem item) {
		if (item == null || item.key.isEmpty()) return false;
		String me = getCurrentUserEmail();
		if (me.isEmpty()) return false;
		if (ADMIN_EMAIL.equalsIgnoreCase(me) || cachedIsAdmin) return true;
		return !item.createdBy.isEmpty() && me.equalsIgnoreCase(item.createdBy);
	}

	public static void launchImagePicker(Activity activity) {
		Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
		pick.setType("*/*");
		pick.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "video/*"});
		activity.startActivityForResult(Intent.createChooser(pick, "Pilih gambar, GIF, atau foto live"), REQ_PICK_STICKER);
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
				@Override public void onCreated(String url, String name, String tag) {
					if (activePendingPanel != null) {
						activePendingPanel.addCreatedSticker(url, name, tag);
					}
				}
			});
			return true;
		}
		return false;
	}

	public static void showStickerSearchDialog(
		final Activity activity,
		final ArrayList<StickerItem> allItems,
		final ArrayList<String> availableTags,
		final OnStickerSelectedListener onSelect
	) {
		final float d = activity.getResources().getDisplayMetrics().density;
		final BottomSheetDialog dlg = new BottomSheetDialog(activity);

		LinearLayout root = new LinearLayout(activity);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (16 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#131722"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		View handle = new View(activity);
		GradientDrawable hBg = new GradientDrawable();
		hBg.setColor(Color.parseColor("#33FFFFFF"));
		hBg.setCornerRadius(999f);
		handle.setBackground(hBg);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (36 * d), (int) (4 * d));
		hLp.gravity = Gravity.CENTER_HORIZONTAL;
		hLp.bottomMargin = (int) (12 * d);
		handle.setLayoutParams(hLp);
		root.addView(handle);

		LinearLayout searchPill = new LinearLayout(activity);
		searchPill.setOrientation(LinearLayout.HORIZONTAL);
		searchPill.setGravity(Gravity.CENTER_VERTICAL);
		GradientDrawable spBg = new GradientDrawable();
		spBg.setColor(Color.parseColor("#1E2331"));
		spBg.setCornerRadius(12 * d);
		searchPill.setBackground(spBg);
		searchPill.setPadding((int) (12 * d), 0, (int) (6 * d), 0);
		LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (40 * d));
		spLp.bottomMargin = (int) (10 * d);
		searchPill.setLayoutParams(spLp);

		ImageView ivS = new ImageView(activity);
		ivS.setImageResource(R.drawable.ic_search);
		ivS.setColorFilter(Color.parseColor("#64748B"), PorterDuff.Mode.SRC_IN);
		LinearLayout.LayoutParams isLp = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
		isLp.rightMargin = (int) (8 * d);
		ivS.setLayoutParams(isLp);
		searchPill.addView(ivS);

		final EditText etQ = new EditText(activity);
		etQ.setHint("Cari stiker...");
		etQ.setHintTextColor(Color.parseColor("#64748B"));
		etQ.setTextColor(Color.WHITE);
		etQ.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		etQ.setSingleLine(true);
		etQ.setBackground(null);
		etQ.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		searchPill.addView(etQ);

		final TextView tvClr = new TextView(activity);
		tvClr.setText("✕");
		tvClr.setTextColor(Color.parseColor("#94A3B8"));
		tvClr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvClr.setGravity(Gravity.CENTER);
		tvClr.setVisibility(View.GONE);
		tvClr.setLayoutParams(new LinearLayout.LayoutParams((int) (30 * d), (int) (30 * d)));
		tvClr.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { etQ.setText(""); }
		});
		searchPill.addView(tvClr);
		root.addView(searchPill);

		final String[] activeTag = new String[]{"Semua"};
		final LinearLayout tagRow = new LinearLayout(activity);
		tagRow.setOrientation(LinearLayout.HORIZONTAL);
		HorizontalScrollView tagScroll = new HorizontalScrollView(activity);
		tagScroll.setHorizontalScrollBarEnabled(false);
		LinearLayout.LayoutParams tsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		tsLp.bottomMargin = (int) (10 * d);
		tagScroll.setLayoutParams(tsLp);
		tagScroll.addView(tagRow);
		root.addView(tagScroll);

		final GridLayout grid = new GridLayout(activity);
		grid.setColumnCount(4);
		ScrollView sv = new ScrollView(activity);
		sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (360 * d)));
		sv.addView(grid);
		root.addView(sv);

		final Runnable[] renderHolder = new Runnable[1];
		final Runnable render = new Runnable() {
			@Override public void run() {
				tagRow.removeAllViews();
				for (final String t : availableTags) {
					boolean sel = t.equalsIgnoreCase(activeTag[0]);
					TextView chip = buildTagChip(activity, t, sel, d);
					chip.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							activeTag[0] = t;
							if (renderHolder[0] != null) renderHolder[0].run();
						}
					});
					tagRow.addView(chip);
				}

				String q = etQ.getText() != null ? etQ.getText().toString().trim().toLowerCase(Locale.US) : "";
				grid.removeAllViews();
				int cellSz = (activity.getResources().getDisplayMetrics().widthPixels - (int) (60 * d)) / 4;
				for (final StickerItem item : allItems) {
					if (!"Semua".equalsIgnoreCase(activeTag[0]) && !item.tag.equalsIgnoreCase(activeTag[0])) continue;
					if (!q.isEmpty() && !item.name.toLowerCase(Locale.US).contains(q) && !item.tag.toLowerCase(Locale.US).contains(q)) continue;
					grid.addView(createStaticTile(activity, item.url, cellSz, d, new View.OnClickListener() {
						@Override public void onClick(View v) {
							recordRecentSticker(activity, item.url);
							dlg.dismiss();
							if (onSelect != null) onSelect.onStickerSelected(item.url);
						}
					}));
				}
			}
		};
		renderHolder[0] = render;

		etQ.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) {
				tvClr.setVisibility(s != null && s.length() > 0 ? View.VISIBLE : View.GONE);
				render.run();
			}
			@Override public void afterTextChanged(Editable s) {}
		});
		render.run();

		dlg.setContentView(root);
		dlg.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override public void onShow(DialogInterface d1) {
				View s = dlg.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (s != null) s.setBackgroundColor(Color.TRANSPARENT);
			}
		});
		dlg.show();
	}

	private static TextView buildTagChip(Context ctx, String label, boolean selected, float d) {
		TextView tv = new TextView(ctx);
		tv.setText(label);
		tv.setTextColor(selected ? Color.WHITE : Color.parseColor("#CBD5E1"));
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tv.setTypeface(selected ? FontHelper.getSemiBold(ctx) : FontHelper.getRegular(ctx));
		tv.setPadding((int) (13 * d), (int) (6 * d), (int) (13 * d), (int) (6 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(selected ? ThemeAccentHelper.getPrimaryColor(ctx) : Color.parseColor("#1E2331"));
		bg.setCornerRadius(10 * d);
		tv.setBackground(bg);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.rightMargin = (int) (6 * d);
		tv.setLayoutParams(lp);
		return tv;
	}

	// Shared animated sticker loader: uses Glide cache + ImageDecoder on API 28+ so both GIF and animated WebP play
	public static void loadAnimatedSticker(final Context ctx, final String url, final ImageView iv) {
		if (ctx == null || iv == null || url == null || url.trim().isEmpty()) return;
		if (ctx instanceof Activity) {
			Activity a = (Activity) ctx;
			if (a.isFinishing() || a.isDestroyed()) return;
		}
		final String lower = url.toLowerCase(Locale.US);
		final boolean maybeAnim = lower.contains(".webp") || lower.contains(".gif") || lower.contains("stickers/");
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && maybeAnim) {
			iv.setTag(url);
			Glide.with(ctx.getApplicationContext())
				.asFile()
				.load(url)
				.diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.DATA)
				.into(new com.bumptech.glide.request.target.CustomTarget<File>() {
					@Override
					public void onResourceReady(@NonNull final File file, com.bumptech.glide.request.transition.Transition<? super File> transition) {
						if (!url.equals(iv.getTag())) return;
						try {
							android.graphics.ImageDecoder.Source src = android.graphics.ImageDecoder.createSource(file);
							android.graphics.drawable.Drawable dr = android.graphics.ImageDecoder.decodeDrawable(src);
							iv.setImageDrawable(dr);
							if (dr instanceof android.graphics.drawable.Animatable) {
								((android.graphics.drawable.Animatable) dr).start();
							}
						} catch (Throwable t) {
							try {
								Glide.with(ctx.getApplicationContext())
									.load(file)
									.diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.DATA)
									.dontTransform()
									.into(iv);
							} catch (Throwable ignored) {}
						}
					}
					@Override public void onLoadCleared(android.graphics.drawable.Drawable placeholder) {}
				});
			return;
		}
		Glide.with(ctx.getApplicationContext())
			.load(url)
			.diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.DATA)
			.dontTransform()
			.into(iv);
	}

	private static View createStaticTile(Context ctx, String url, int cellSz, float d, View.OnClickListener onClick) {
		ImageView iv = new ImageView(ctx);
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
		loadAnimatedSticker(ctx, url, iv);
		iv.setOnClickListener(onClick);
		return iv;
	}

	public static void openStickerEditorDialog(
		final Activity activity,
		final Uri imageUri,
		final OnStickerCreatedListener onCreated
	) {
		if (activity == null || imageUri == null || activity.isFinishing() || activity.isDestroyed()) return;
		final String detectedAnimMime = detectAnimatedMime(activity, imageUri);
		final File motionGifFile = !"image/gif".equals(detectedAnimMime) ? tryConvertMotionPhotoToGif(activity, imageUri) : null;
		final Uri effectiveUri = motionGifFile != null ? Uri.fromFile(motionGifFile) : imageUri;
		final String rawMime = motionGifFile != null ? "image/gif"
			: (detectedAnimMime != null ? detectedAnimMime : activity.getContentResolver().getType(imageUri));
		final boolean isAnimatedUpload = motionGifFile != null || detectedAnimMime != null
			|| (rawMime != null && (rawMime.toLowerCase(Locale.US).contains("gif") || rawMime.toLowerCase(Locale.US).contains("webp")));
		final Bitmap original = decodeScaledBitmap(activity, effectiveUri, 512);
		if (original == null && !isAnimatedUpload) {
			DongflixToast.show(activity, "Gagal membaca gambar");
			return;
		}
		activeEditorBase = original;

		final boolean[] cutoutOn = new boolean[]{false};
		final String[] selectedTag = new String[]{""};
		final ArrayList<String> tagOptions = new ArrayList<>(Arrays.asList(DEFAULT_TAGS));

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

		// Center rounded square preview (supports pinch zoom/pan to crop + draggable/scalable text)
		FrameLayout previewWrap = new FrameLayout(activity);
		previewWrap.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

		final int boxSz = Math.min(activity.getResources().getDisplayMetrics().widthPixels - (int) (56 * d), (int) (310 * d));
		final FrameLayout previewFrame = new FrameLayout(activity);
		previewFrame.setLayoutParams(new FrameLayout.LayoutParams(boxSz, boxSz, Gravity.CENTER));
		GradientDrawable pfBg = new GradientDrawable();
		pfBg.setColor(Color.parseColor("#0B0C10"));
		pfBg.setCornerRadius(20 * d);
		pfBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#26FFFFFF"));
		previewFrame.setBackground(pfBg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) previewFrame.setClipToOutline(true);

		final ImageView ivPreview = new ImageView(activity);
		ivPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
		if (isAnimatedUpload) {
			Glide.with(activity).load(effectiveUri).diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.DATA).dontTransform().into(ivPreview);
		} else {
			ivPreview.setImageBitmap(original);
		}
		previewFrame.addView(ivPreview, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		// Pinch-zoom & pan on image for cropping
		final float[] imgScale = new float[]{1f};
		final float[] imgTx = new float[]{0f};
		final float[] imgTy = new float[]{0f};
		final ScaleGestureDetector imgScaleDetector = new ScaleGestureDetector(activity, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
			@Override public boolean onScale(ScaleGestureDetector detector) {
				imgScale[0] = Math.max(0.6f, Math.min(4.0f, imgScale[0] * detector.getScaleFactor()));
				ivPreview.setScaleX(imgScale[0]);
				ivPreview.setScaleY(imgScale[0]);
				return true;
			}
		});
		final float[] imgLast = new float[2];
		ivPreview.setOnTouchListener(new View.OnTouchListener() {
			@Override public boolean onTouch(View v, MotionEvent ev) {
				imgScaleDetector.onTouchEvent(ev);
				switch (ev.getActionMasked()) {
					case MotionEvent.ACTION_DOWN:
						imgLast[0] = ev.getRawX();
						imgLast[1] = ev.getRawY();
						break;
					case MotionEvent.ACTION_MOVE:
						if (!imgScaleDetector.isInProgress() && ev.getPointerCount() == 1) {
							imgTx[0] += ev.getRawX() - imgLast[0];
							imgTy[0] += ev.getRawY() - imgLast[1];
							ivPreview.setTranslationX(imgTx[0]);
							ivPreview.setTranslationY(imgTy[0]);
						}
						imgLast[0] = ev.getRawX();
						imgLast[1] = ev.getRawY();
						break;
				}
				return true;
			}
		});

		// Draggable & pinch-to-resize overlay text view
		final TextView tvOverlay = new TextView(activity);
		tvOverlay.setTextColor(Color.WHITE);
		tvOverlay.setTypeface(Typeface.DEFAULT_BOLD);
		tvOverlay.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
		tvOverlay.setShadowLayer(6f, 0f, 0f, Color.BLACK);
		tvOverlay.setGravity(Gravity.CENTER);
		tvOverlay.setVisibility(View.GONE);
		FrameLayout.LayoutParams ovLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER | Gravity.BOTTOM);
		ovLp.bottomMargin = (int) (20 * d);
		tvOverlay.setLayoutParams(ovLp);
		final float[] txtScale = new float[]{1f};
		final ScaleGestureDetector txtScaleDetector = new ScaleGestureDetector(activity, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
			@Override public boolean onScale(ScaleGestureDetector detector) {
				txtScale[0] = Math.max(0.5f, Math.min(3.5f, txtScale[0] * detector.getScaleFactor()));
				tvOverlay.setScaleX(txtScale[0]);
				tvOverlay.setScaleY(txtScale[0]);
				return true;
			}
		});
		final float[] txtLast = new float[2];
		tvOverlay.setOnTouchListener(new View.OnTouchListener() {
			@Override public boolean onTouch(View v, MotionEvent ev) {
				txtScaleDetector.onTouchEvent(ev);
				switch (ev.getActionMasked()) {
					case MotionEvent.ACTION_DOWN:
						txtLast[0] = ev.getRawX();
						txtLast[1] = ev.getRawY();
						break;
					case MotionEvent.ACTION_MOVE:
						if (!txtScaleDetector.isInProgress() && ev.getPointerCount() == 1) {
							tvOverlay.setTranslationX(tvOverlay.getTranslationX() + (ev.getRawX() - txtLast[0]));
							tvOverlay.setTranslationY(tvOverlay.getTranslationY() + (ev.getRawY() - txtLast[1]));
						}
						txtLast[0] = ev.getRawX();
						txtLast[1] = ev.getRawY();
						break;
				}
				return true;
			}
		});
		previewFrame.addView(tvOverlay);

		previewWrap.addView(previewFrame);
		root.addView(previewWrap);

		// Two vertically aligned circular tool buttons: Cutout & Tambahkan teks
		LinearLayout toolsRow = new LinearLayout(activity);
		toolsRow.setOrientation(LinearLayout.HORIZONTAL);
		toolsRow.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
		LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		trLp.bottomMargin = (int) (14 * d);
		toolsRow.setLayoutParams(trLp);

		final ImageView ivCutoutCircle = new ImageView(activity);
		int cSz = (int) (56 * d);
		ivCutoutCircle.setLayoutParams(new LinearLayout.LayoutParams(cSz, cSz));
		ivCutoutCircle.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (16 * d));
		ivCutoutCircle.setImageResource(R.drawable.ic_cutout);
		ivCutoutCircle.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		GradientDrawable cutBg = new GradientDrawable();
		cutBg.setShape(GradientDrawable.OVAL);
		cutBg.setColor(Color.parseColor("#1E222D"));
		ivCutoutCircle.setBackground(cutBg);
		LinearLayout colCutout = wrapToolColumn(activity, ivCutoutCircle, "Cutout", d);
		colCutout.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				cutoutOn[0] = !cutoutOn[0];
				GradientDrawable bg = new GradientDrawable();
				bg.setShape(GradientDrawable.OVAL);
				bg.setColor(cutoutOn[0] ? ThemeAccentHelper.getPrimaryColor(activity) : Color.parseColor("#1E222D"));
				ivCutoutCircle.setBackground(bg);
				ivPreview.setImageBitmap(cutoutOn[0] ? applySimpleCutout(activeEditorBase) : activeEditorBase);
			}
		});
		toolsRow.addView(colCutout);

		toolsRow.addView(new View(activity), new LinearLayout.LayoutParams((int) (32 * d), 1));

		final TextView tvTextCircle = new TextView(activity);
		tvTextCircle.setText("Aa");
		tvTextCircle.setTextColor(Color.WHITE);
		tvTextCircle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tvTextCircle.setTypeface(null, Typeface.BOLD);
		tvTextCircle.setGravity(Gravity.CENTER);
		tvTextCircle.setLayoutParams(new LinearLayout.LayoutParams(cSz, cSz));
		GradientDrawable tBg = new GradientDrawable();
		tBg.setShape(GradientDrawable.OVAL);
		tBg.setColor(Color.parseColor("#1E222D"));
		tvTextCircle.setBackground(tBg);
		LinearLayout colText = wrapToolColumn(activity, tvTextCircle, "Tambahkan\nteks", d);
		colText.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				final EditText etT = new EditText(activity);
				etT.setHint("Tulis teks stiker...");
				etT.setText(tvOverlay.getText() != null ? tvOverlay.getText().toString() : "");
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
							String txt = etT.getText() != null ? etT.getText().toString().trim() : "";
							tvOverlay.setText(txt);
							tvOverlay.setVisibility(txt.isEmpty() ? View.GONE : View.VISIBLE);
						}
					})
					.setNegativeButton("Hapus teks", new DialogInterface.OnClickListener() {
						@Override public void onClick(DialogInterface d1, int w) {
							tvOverlay.setText("");
							tvOverlay.setVisibility(View.GONE);
						}
					})
					.show();
			}
		});
		toolsRow.addView(colText);
		root.addView(toolsRow);

		// Required tag selector chips
		final LinearLayout editorTagRow = new LinearLayout(activity);
		editorTagRow.setOrientation(LinearLayout.HORIZONTAL);
		HorizontalScrollView editorTagScroll = new HorizontalScrollView(activity);
		editorTagScroll.setHorizontalScrollBarEnabled(false);
		LinearLayout.LayoutParams etsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		etsLp.bottomMargin = (int) (10 * d);
		editorTagScroll.setLayoutParams(etsLp);
		editorTagScroll.addView(editorTagRow);
		root.addView(editorTagScroll);

		final Runnable[] refreshTagsHolder = new Runnable[1];
		final Runnable refreshTags = new Runnable() {
			@Override public void run() {
				editorTagRow.removeAllViews();
				for (final String t : tagOptions) {
					boolean sel = t.equalsIgnoreCase(selectedTag[0]);
					TextView chip = buildTagChip(activity, t, sel, d);
					chip.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							selectedTag[0] = t;
							if (refreshTagsHolder[0] != null) refreshTagsHolder[0].run();
						}
					});
					editorTagRow.addView(chip);
				}
				TextView addTag = buildTagChip(activity, "+ Tag", false, d);
				addTag.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						final EditText etTag = new EditText(activity);
						etTag.setHint("Contoh: Reaksi, Kucing...");
						etTag.setSingleLine(true);
						int pad = (int) (16 * d);
						LinearLayout w = new LinearLayout(activity);
						w.setPadding(pad, pad / 2, pad, 0);
						w.addView(etTag, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
						new AlertDialog.Builder(activity)
							.setTitle("Tambah Tag Baru")
							.setView(w)
							.setPositiveButton("Pilih", new DialogInterface.OnClickListener() {
								@Override public void onClick(DialogInterface d1, int which) {
									String nt = etTag.getText() != null ? etTag.getText().toString().trim() : "";
									if (!nt.isEmpty()) {
										if (!tagOptions.contains(nt)) tagOptions.add(nt);
										selectedTag[0] = nt;
										if (refreshTagsHolder[0] != null) refreshTagsHolder[0].run();
									}
								}
							})
							.setNegativeButton("Batal", null)
							.show();
					}
				});
				editorTagRow.addView(addTag);
			}
		};
		refreshTagsHolder[0] = refreshTags;
		refreshTags.run();

		// Required sticker name input
		final EditText etName = new EditText(activity);
		etName.setHint("Nama stiker (wajib)");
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
				final String tag = selectedTag[0] != null ? selectedTag[0].trim() : "";
				if (tag.isEmpty()) {
					DongflixToast.show(activity, "Pilih atau tambah tag stiker terlebih dahulu");
					return;
				}
				if (name.isEmpty()) {
					DongflixToast.show(activity, "Nama stiker wajib diisi");
					etName.requestFocus();
					return;
				}
				uploading[0] = true;
				btnCreate.setText("Mengunggah...");
				btnCreate.setAlpha(0.7f);
				try {
					boolean hasTextOverlay = tvOverlay.getVisibility() == View.VISIBLE && tvOverlay.getText() != null && tvOverlay.getText().length() > 0;
					boolean alreadyGif = "image/gif".equalsIgnoreCase(rawMime);
					final android.graphics.drawable.Drawable curDr = ivPreview.getDrawable();
					boolean isLiveAnimatable = (curDr instanceof android.graphics.drawable.Animatable) && !alreadyGif;

					if (isLiveAnimatable) {
						// Capture 10 live frames directly from the animating preview and encode as looping GIF89a
						btnCreate.setText("Mengonversi ke GIF...");
						final ArrayList<Bitmap> captured = new ArrayList<>();
						final android.os.Handler capHandler = new android.os.Handler(android.os.Looper.getMainLooper());
						final Runnable capTask = new Runnable() {
							@Override public void run() {
								if (activity.isFinishing() || activity.isDestroyed()) return;
								try {
									previewFrame.setBackground(null);
									Bitmap raw = Bitmap.createBitmap(previewFrame.getWidth(), previewFrame.getHeight(), Bitmap.Config.ARGB_8888);
									Canvas c = new Canvas(raw);
									previewFrame.draw(c);
									previewFrame.setBackground(pfBg);
									float sc = Math.min(200f / raw.getWidth(), 200f / raw.getHeight());
									int nw = Math.max(1, Math.round(raw.getWidth() * sc));
									int nh = Math.max(1, Math.round(raw.getHeight() * sc));
									captured.add(Bitmap.createScaledBitmap(raw, nw, nh, true));
								} catch (Exception ignored) {}
								if (captured.size() < 10) {
									capHandler.postDelayed(this, 110L);
								} else {
									btnCreate.setText("Mengunggah...");
									new Thread(new Runnable() {
										@Override public void run() {
											try {
												final File gifTmp = new File(activity.getCacheDir(), "sticker_cap_" + System.currentTimeMillis() + ".gif");
												writeLoopingGif(captured, 11, gifTmp);
												activity.runOnUiThread(new Runnable() {
													@Override public void run() {
														uploadStickerFile(activity, Uri.fromFile(gifTmp), "image/gif", "gif", name, tag, dlg, uploading, btnCreate, onCreated);
													}
												});
											} catch (Exception e) {
												activity.runOnUiThread(new Runnable() {
													@Override public void run() {
														uploading[0] = false;
														btnCreate.setText("Buat stiker");
														btnCreate.setAlpha(1f);
														DongflixToast.show(activity, "Gagal konversi GIF");
													}
												});
											}
										}
									}).start();
								}
							}
						};
						capHandler.post(capTask);
						return;
					}

					boolean keepAnimatedOriginal = alreadyGif && !cutoutOn[0] && !hasTextOverlay;
					final Uri uploadUri;
					final String uploadMime;
					final String uploadExt;
					if (keepAnimatedOriginal) {
						uploadUri = effectiveUri;
						uploadMime = "image/gif";
						uploadExt = "gif";
					} else {
						// Capture exact preview frame (crop/zoom/pan + cutout + dragged/scaled text)
						previewFrame.setBackground(null);
						Bitmap outBmp = Bitmap.createBitmap(previewFrame.getWidth(), previewFrame.getHeight(), Bitmap.Config.ARGB_8888);
						Canvas canvas = new Canvas(outBmp);
						previewFrame.draw(canvas);
						previewFrame.setBackground(pfBg);

						File tmp = new File(activity.getCacheDir(), "sticker_" + System.currentTimeMillis() + ".png");
						FileOutputStream fos = new FileOutputStream(tmp);
						outBmp.compress(Bitmap.CompressFormat.PNG, 95, fos);
						fos.flush();
						fos.close();
						uploadUri = Uri.fromFile(tmp);
						uploadMime = "image/png";
						uploadExt = "png";
					}
					uploadStickerFile(activity, uploadUri, uploadMime, uploadExt, name, tag, dlg, uploading, btnCreate, onCreated);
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

	private static void uploadStickerFile(
		final Activity activity,
		final Uri uploadUri,
		final String uploadMime,
		final String uploadExt,
		final String name,
		final String tag,
		final Dialog dlg,
		final boolean[] uploading,
		final TextView btnCreate,
		final OnStickerCreatedListener onCreated
	) {
		FeedStorageConfig.uploadMediaToR2(activity, uploadUri, "stickers", uploadMime, uploadExt, new FeedStorageConfig.R2UploadCallback() {
			@Override public void onSuccess(final String publicUrl) {
				HashMap<String, Object> data = new HashMap<>();
				final String uploader = getCurrentUserEmail();
				final long nowTs = System.currentTimeMillis();
				data.put("url", publicUrl);
				data.put("name", name);
				data.put("nameLower", name.toLowerCase(Locale.US));
				data.put("tag", tag);
				data.put("tagLower", tag.toLowerCase(Locale.US));
				data.put("createdBy", uploader);
				data.put("createdAt", nowTs);
				com.google.firebase.database.DatabaseReference newRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
					.getReference("stickers")
					.push();
				final String newKey = newRef.getKey() != null ? newRef.getKey() : "";
				newRef.setValue(data)
					.addOnSuccessListener(new OnSuccessListener<Void>() {
						@Override public void onSuccess(Void unused) {
							dlg.dismiss();
							DongflixToast.show(activity, "Stiker berhasil dibuat");
							if (activePendingPanel != null) {
								activePendingPanel.addCreatedSticker(new StickerItem(newKey, publicUrl, name, tag, uploader, nowTs));
							} else if (onCreated != null) {
								onCreated.onCreated(publicUrl, name, tag);
							}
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
	}

	private static LinearLayout wrapToolColumn(Activity act, View circle, String caption, float d) {
		LinearLayout col = new LinearLayout(act);
		col.setOrientation(LinearLayout.VERTICAL);
		col.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
		col.setLayoutParams(new LinearLayout.LayoutParams((int) (88 * d), ViewGroup.LayoutParams.WRAP_CONTENT));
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

	// Convert Android Motion Photo (JPEG+MP4) or short video clip directly to a looping GIF89a
	private static File tryConvertMotionPhotoToGif(final Activity act, Uri uri) {
		InputStream is = null;
		File mp4Tmp = null;
		android.media.MediaMetadataRetriever mmr = null;
		try {
			String mime = act.getContentResolver().getType(uri);
			boolean isVideoUri = mime != null && mime.toLowerCase(Locale.US).startsWith("video/");
			mmr = new android.media.MediaMetadataRetriever();
			if (isVideoUri) {
				mmr.setDataSource(act, uri);
			} else {
				is = act.getContentResolver().openInputStream(uri);
				if (is == null) return null;
				java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
				byte[] buf = new byte[16384];
				int n, total = 0;
				while ((n = is.read(buf)) != -1) {
					total += n;
					if (total > 28 * 1024 * 1024) return null;
					baos.write(buf, 0, n);
				}
				byte[] all = baos.toByteArray();
				// Search from near the end for an embedded MP4/MOV ftyp box (isom, mp41, mp42, qt, M4V)
				int mp4Start = -1;
				for (int i = all.length - 12; i >= 4; i--) {
					if (all[i] == 'f' && all[i + 1] == 't' && all[i + 2] == 'y' && all[i + 3] == 'p') {
						String brand = new String(all, i + 4, 4, "US-ASCII");
						if (brand.startsWith("isom") || brand.startsWith("mp4") || brand.startsWith("qt") || brand.startsWith("M4V")) {
							mp4Start = i - 4;
							break;
						}
					}
				}
				if (mp4Start <= 0 || mp4Start >= all.length - 1024) return null;

				mp4Tmp = new File(act.getCacheDir(), "motion_" + System.currentTimeMillis() + ".mp4");
				FileOutputStream fos = new FileOutputStream(mp4Tmp);
				fos.write(all, mp4Start, all.length - mp4Start);
				fos.flush();
				fos.close();
				mmr.setDataSource(mp4Tmp.getAbsolutePath());
			}

			String durStr = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION);
			long durMs = durStr != null ? Math.min(3500L, Long.parseLong(durStr)) : 1500L;
			int frameCount = Math.max(5, Math.min(12, (int) (durMs / 150L)));
			ArrayList<Bitmap> frames = new ArrayList<>();
			for (int i = 0; i < frameCount; i++) {
				long tUs = (durMs * 1000L * i) / Math.max(1, frameCount);
				Bitmap raw = mmr.getFrameAtTime(tUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST);
				if (raw == null) continue;
				float scale = Math.min(200f / raw.getWidth(), 200f / raw.getHeight());
				int nw = Math.max(1, Math.round(raw.getWidth() * scale));
				int nh = Math.max(1, Math.round(raw.getHeight() * scale));
				frames.add(Bitmap.createScaledBitmap(raw, nw, nh, true));
			}
			if (frames.size() < 2) return null;
			File gifOut = new File(act.getCacheDir(), "sticker_live_" + System.currentTimeMillis() + ".gif");
			writeLoopingGif(frames, 12, gifOut);
			final int fc = frames.size();
			act.runOnUiThread(new Runnable() {
				@Override public void run() {
					DongflixToast.show(act, "Foto Live diubah ke GIF (" + fc + " frame)");
				}
			});
			return gifOut;
		} catch (Exception ignored) {
			return null;
		} finally {
			if (is != null) { try { is.close(); } catch (Exception ignored) {} }
			if (mmr != null) { try { mmr.release(); } catch (Exception ignored) {} }
			if (mp4Tmp != null && mp4Tmp.exists()) mp4Tmp.delete();
		}
	}

	// Minimal valid looping GIF89a encoder using RGB332 palette and clear-code LZW blocks
	private static void writeLoopingGif(ArrayList<Bitmap> frames, int delayCs, File outFile) throws Exception {
		int w = frames.get(0).getWidth();
		int h = frames.get(0).getHeight();
		FileOutputStream os = new FileOutputStream(outFile);
		os.write("GIF89a".getBytes("US-ASCII"));
		os.write(w & 0xFF); os.write((w >> 8) & 0xFF);
		os.write(h & 0xFF); os.write((h >> 8) & 0xFF);
		os.write(0xF7); os.write(0); os.write(0); // GCT flag, 256 colors
		for (int i = 0; i < 256; i++) {
			int r = ((i >> 5) & 7) * 36;
			int g = ((i >> 2) & 7) * 36;
			int b = (i & 3) * 85;
			os.write(r); os.write(g); os.write(b);
		}
		// Netscape 2.0 infinite loop extension (with required 0x00 block terminator!)
		os.write(new byte[]{0x21, (byte) 0xFF, 0x0B});
		os.write("NETSCAPE2.0".getBytes("US-ASCII"));
		os.write(new byte[]{0x03, 0x01, 0x00, 0x00, 0x00, 0x00});

		int[] px = new int[w * h];
		for (Bitmap bmp : frames) {
			Bitmap fit = (bmp.getWidth() == w && bmp.getHeight() == h) ? bmp : Bitmap.createScaledBitmap(bmp, w, h, true);
			fit.getPixels(px, 0, w, 0, 0, w, h);
			// Graphic Control Extension
			os.write(new byte[]{0x21, (byte) 0xF9, 0x04, 0x04, (byte) (delayCs & 0xFF), (byte) ((delayCs >> 8) & 0xFF), 0x00, 0x00});
			// Image Descriptor
			os.write(0x2C);
			os.write(0); os.write(0); os.write(0); os.write(0);
			os.write(w & 0xFF); os.write((w >> 8) & 0xFF);
			os.write(h & 0xFF); os.write((h >> 8) & 0xFF);
			os.write(0);
			// Uncompressed 9-bit LZW stream with periodic Clear Code (256)
			os.write(8);
			java.io.ByteArrayOutputStream sub = new java.io.ByteArrayOutputStream();
			int bitBuf = 0, bitCnt = 0;
			int codeSize = 9;
			// Write initial Clear Code
			bitBuf |= (256 << bitCnt); bitCnt += codeSize;
			int emitted = 0;
			for (int p : px) {
				int idx = (((p >> 16) & 0xE0)) | (((p >> 11) & 0x1C)) | (((p >> 6) & 0x03));
				bitBuf |= (idx << bitCnt); bitCnt += codeSize;
				emitted++;
				if (emitted >= 200) {
					bitBuf |= (256 << bitCnt); bitCnt += codeSize;
					emitted = 0;
				}
				while (bitCnt >= 8) {
					sub.write(bitBuf & 0xFF);
					bitBuf >>>= 8;
					bitCnt -= 8;
				}
			}
			// End of Information Code (257)
			bitBuf |= (257 << bitCnt); bitCnt += codeSize;
			while (bitCnt > 0) {
				sub.write(bitBuf & 0xFF);
				bitBuf >>>= 8;
				bitCnt -= 8;
			}
			byte[] data = sub.toByteArray();
			for (int pos = 0; pos < data.length; pos += 255) {
				int len = Math.min(255, data.length - pos);
				os.write(len);
				os.write(data, pos, len);
			}
			os.write(0);
		}
		os.write(0x3B);
		os.flush();
		os.close();
	}

	private static String detectAnimatedMime(Activity act, Uri uri) {
		InputStream is = null;
		try {
			is = act.getContentResolver().openInputStream(uri);
			if (is == null) return null;
			byte[] h = new byte[12];
			int read = is.read(h);
			if (read >= 6 && h[0] == 'G' && h[1] == 'I' && h[2] == 'F' && h[3] == '8' && (h[4] == '7' || h[4] == '9') && h[5] == 'a') {
				return "image/gif";
			}
			if (read >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
				&& h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') {
				return "image/webp";
			}
		} catch (Exception ignored) {
		} finally {
			if (is != null) {
				try { is.close(); } catch (Exception ignored) {}
			}
		}
		return null;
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

	public static class StickerPanel {
		public final LinearLayout root;
		private final Activity activity;
		private final OnStickerSelectedListener onSelect;
		private final OnAddStickerClickListener onAdd;
		private final LinearLayout tagRow;
		private final TextView tvRecentHeader;
		private final TextView tvSavedHeader;
		private final GridLayout recentGrid;
		private final GridLayout savedGrid;
		private final ArrayList<StickerItem> loadedItems = new ArrayList<>();
		private final ArrayList<String> availableTags = new ArrayList<>();
		private String activeTag = "Semua";
		private String pendingDeleteKey = "";

		public StickerPanel(Activity activity, OnStickerSelectedListener onSelect, OnAddStickerClickListener onAdd) {
			this.activity = activity;
			this.onSelect = onSelect;
			this.onAdd = onAdd;

			availableTags.add("Semua");
			availableTags.addAll(Arrays.asList(DEFAULT_TAGS));
			checkCurrentUserAdminStatus();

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
			hLp.bottomMargin = (int) (10 * d);
			handle.setLayoutParams(hLp);
			root.addView(handle);

			// Search icon button + scrollable tag pills right next to it
			LinearLayout topToolsRow = new LinearLayout(activity);
			topToolsRow.setOrientation(LinearLayout.HORIZONTAL);
			topToolsRow.setGravity(Gravity.CENTER_VERTICAL);
			topToolsRow.setPadding((int) (12 * d), 0, (int) (12 * d), (int) (8 * d));

			FrameLayout btnSearchIcon = new FrameLayout(activity);
			int sbSz = (int) (34 * d);
			LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(sbSz, sbSz);
			sbLp.rightMargin = (int) (8 * d);
			btnSearchIcon.setLayoutParams(sbLp);
			GradientDrawable sbBg = new GradientDrawable();
			sbBg.setColor(Color.parseColor("#1E2331"));
			sbBg.setCornerRadius(10 * d);
			btnSearchIcon.setBackground(sbBg);
			ImageView ivSearch = new ImageView(activity);
			ivSearch.setImageResource(R.drawable.ic_search);
			ivSearch.setColorFilter(Color.parseColor("#CBD5E1"), PorterDuff.Mode.SRC_IN);
			ivSearch.setLayoutParams(new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.CENTER));
			btnSearchIcon.addView(ivSearch);
			btnSearchIcon.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					showStickerSearchDialog(StickerPanel.this.activity, loadedItems, availableTags, new OnStickerSelectedListener() {
						@Override public void onStickerSelected(String stickerUrl) {
							renderRecents();
							if (StickerPanel.this.onSelect != null) StickerPanel.this.onSelect.onStickerSelected(stickerUrl);
						}
					});
				}
			});
			topToolsRow.addView(btnSearchIcon);

			HorizontalScrollView tagScroll = new HorizontalScrollView(activity);
			tagScroll.setHorizontalScrollBarEnabled(false);
			tagScroll.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			tagRow = new LinearLayout(activity);
			tagRow.setOrientation(LinearLayout.HORIZONTAL);
			tagScroll.addView(tagRow);
			topToolsRow.addView(tagScroll);
			root.addView(topToolsRow);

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
			tvSavedHeader.setText("Semua");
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
			renderTagBar();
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
			renderTagBar();
			renderRecents();
			if (loadedItems.isEmpty()) loadFromFirebase();
			else renderSaved();
		}

		public void hide() {
			root.setVisibility(View.GONE);
		}

		public void addCreatedSticker(String url, String name, String tag) {
			addCreatedSticker(new StickerItem("", url, name, tag, getCurrentUserEmail(), System.currentTimeMillis()));
		}

		public void addCreatedSticker(StickerItem item) {
			loadedItems.add(0, item);
			if (item.tag != null && !item.tag.isEmpty() && !availableTags.contains(item.tag)) {
				availableTags.add(item.tag);
				renderTagBar();
			}
			renderSaved();
		}

		public void loadFromFirebase() {
			FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("stickers")
				.addListenerForSingleValueEvent(new ValueEventListener() {
					@Override
					public void onDataChange(@NonNull DataSnapshot snap) {
						if (activity.isFinishing() || activity.isDestroyed()) return;
						loadedItems.clear();
						LinkedHashSet<String> tagSet = new LinkedHashSet<>();
						tagSet.add("Semua");
						tagSet.addAll(Arrays.asList(DEFAULT_TAGS));
						for (DataSnapshot ch : snap.getChildren()) {
							String key = ch.getKey() != null ? ch.getKey() : "";
							String url = ch.child("url").getValue() != null ? ch.child("url").getValue().toString().trim()
								: (ch.getValue() != null ? ch.getValue().toString().trim() : "");
							String name = ch.child("name").getValue() != null ? ch.child("name").getValue().toString().trim() : "";
							String tag = ch.child("tag").getValue() != null ? ch.child("tag").getValue().toString().trim() : "";
							String createdBy = ch.child("createdBy").getValue() != null ? ch.child("createdBy").getValue().toString().trim() : "";
							long createdAt = 0L;
							Object tsObj = ch.child("createdAt").getValue();
							if (tsObj instanceof Number) createdAt = ((Number) tsObj).longValue();
							else if (tsObj != null) {
								try { createdAt = Long.parseLong(tsObj.toString()); } catch (Exception ignored) {}
							}
							if (url.startsWith("http")) {
								loadedItems.add(0, new StickerItem(key, url, name, tag, createdBy, createdAt));
								if (!tag.isEmpty()) tagSet.add(tag);
							}
						}
						// Newest stickers always first
						java.util.Collections.sort(loadedItems, new java.util.Comparator<StickerItem>() {
							@Override public int compare(StickerItem a, StickerItem b) {
								return Long.compare(b.createdAt, a.createdAt);
							}
						});
						availableTags.clear();
						availableTags.addAll(tagSet);
						renderTagBar();
						renderRecents();
						renderSaved();
					}
					@Override public void onCancelled(@NonNull DatabaseError error) {}
				});
		}

		private void renderTagBar() {
			float d = activity.getResources().getDisplayMetrics().density;
			tagRow.removeAllViews();
			for (final String t : availableTags) {
				boolean sel = t.equalsIgnoreCase(activeTag);
				TextView chip = buildTagChip(activity, t, sel, d);
				chip.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						activeTag = t;
						renderTagBar();
						renderRecents();
						renderSaved();
					}
				});
				tagRow.addView(chip);
			}
		}

		private void renderRecents() {
			float d = activity.getResources().getDisplayMetrics().density;
			ArrayList<String> recents = loadRecentStickers(activity);
			recentGrid.removeAllViews();
			if (!"Semua".equalsIgnoreCase(activeTag) || recents.isEmpty()) {
				tvRecentHeader.setVisibility(View.GONE);
				recentGrid.setVisibility(View.GONE);
				return;
			}
			tvRecentHeader.setVisibility(View.VISIBLE);
			recentGrid.setVisibility(View.VISIBLE);
			int cellSz = (activity.getResources().getDisplayMetrics().widthPixels - (int) (56 * d)) / 4;
			int maxShow = Math.min(recents.size(), 4);
			for (int ri = 0; ri < maxShow; ri++) {
				final String url = recents.get(ri);
				StickerItem matched = null;
				for (StickerItem si : loadedItems) {
					if (url.equals(si.url)) { matched = si; break; }
				}
				if (matched == null) matched = new StickerItem("", url, "", "", "", 0L);
				recentGrid.addView(buildDeletableStickerTile(matched, cellSz, d));
			}
		}

		private void renderSaved() {
			float d = activity.getResources().getDisplayMetrics().density;
			tvSavedHeader.setText("Semua".equalsIgnoreCase(activeTag) ? "Semua" : activeTag);
			savedGrid.removeAllViews();
			int cellSz = (activity.getResources().getDisplayMetrics().widthPixels - (int) (56 * d)) / 4;

			if ("Semua".equalsIgnoreCase(activeTag)) {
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

			ArrayList<StickerItem> displayList = new ArrayList<>();
			for (StickerItem item : loadedItems) {
				if (!"Semua".equalsIgnoreCase(activeTag) && !item.tag.equalsIgnoreCase(activeTag)) continue;
				displayList.add(item);
			}
			if ("Semua".equalsIgnoreCase(activeTag) && pendingDeleteKey.isEmpty()) {
				java.util.Collections.shuffle(displayList);
			}
			for (final StickerItem item : displayList) {
				savedGrid.addView(buildDeletableStickerTile(item, cellSz, d));
			}
		}

		private View buildDeletableStickerTile(final StickerItem item, int cellSz, float d) {
			FrameLayout cell = new FrameLayout(activity);
			GridLayout.LayoutParams clp = new GridLayout.LayoutParams();
			clp.width = cellSz;
			clp.height = cellSz;
			clp.setMargins((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
			cell.setLayoutParams(clp);
			cell.setClickable(true);
			cell.setLongClickable(true);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				GradientDrawable roundBg = new GradientDrawable();
				roundBg.setColor(Color.parseColor("#1D2230"));
				roundBg.setCornerRadius(12 * d);
				cell.setBackground(roundBg);
				cell.setClipToOutline(true);
			}
			ImageView iv = new ImageView(activity);
			iv.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
			loadAnimatedSticker(activity, item.url, iv);
			cell.addView(iv);

			final boolean showDel = !pendingDeleteKey.isEmpty() && !item.key.isEmpty() && pendingDeleteKey.equals(item.key);
			if (showDel) {
				FrameLayout delOverlay = new FrameLayout(activity);
				delOverlay.setBackgroundColor(Color.parseColor("#B3000000"));
				delOverlay.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
				ImageView ivDel = new ImageView(activity);
				ivDel.setImageResource(R.drawable.ic_delete);
				ivDel.setColorFilter(Color.parseColor("#FB7185"), PorterDuff.Mode.SRC_IN);
				ivDel.setLayoutParams(new FrameLayout.LayoutParams((int) (28 * d), (int) (28 * d), Gravity.CENTER));
				delOverlay.addView(ivDel);
				delOverlay.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						deleteStickerFromFirebase(item);
					}
				});
				cell.addView(delOverlay);
			}

			cell.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					if (!pendingDeleteKey.isEmpty()) {
						pendingDeleteKey = "";
						renderRecents();
						renderSaved();
						return;
					}
					recordRecentSticker(activity, item.url);
					renderRecents();
					if (onSelect != null) onSelect.onStickerSelected(item.url);
				}
			});
			cell.setOnLongClickListener(new View.OnLongClickListener() {
				@Override public boolean onLongClick(View v) {
					if (canDeleteSticker(item)) {
						v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
						pendingDeleteKey = pendingDeleteKey.equals(item.key) ? "" : item.key;
						renderRecents();
						renderSaved();
						return true;
					}
					return false;
				}
			});
			return cell;
		}

		private void deleteStickerFromFirebase(final StickerItem item) {
			if (item == null || item.key.isEmpty()) return;
			pendingDeleteKey = "";
			FirebaseDatabase.getInstance(FIREBASE_DB_URL)
				.getReference("stickers")
				.child(item.key)
				.removeValue()
				.addOnSuccessListener(new OnSuccessListener<Void>() {
					@Override public void onSuccess(Void unused) {
						loadedItems.remove(item);
						ArrayList<String> rec = loadRecentStickers(activity);
						if (rec.remove(item.url)) {
							JSONArray arr = new JSONArray();
							for (String u : rec) arr.put(u);
							activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_RECENTS, arr.toString()).apply();
						}
						renderRecents();
						renderSaved();
						DongflixToast.show(activity, "Stiker dihapus");
					}
				})
				.addOnFailureListener(new OnFailureListener() {
					@Override public void onFailure(@NonNull Exception e) {
						DongflixToast.show(activity, "Gagal menghapus stiker");
					}
				});
		}
	}
}
