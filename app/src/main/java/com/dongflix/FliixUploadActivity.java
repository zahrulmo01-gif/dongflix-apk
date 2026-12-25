package com.dongflix;

import android.Manifest;
import android.content.ClipData;
import android.content.ContentUris;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.exoplayer2.ExoPlayer;
import com.google.android.exoplayer2.MediaItem;
import com.google.android.exoplayer2.Player;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

public class FliixUploadActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
	private static final int REQ_PERM_MEDIA = 9101;
	private static final int REQ_PICK_MULTI_IMAGES = 9102;

	private String authorName = "Pengguna";
	private String authorUsername = "";
	private String authorAvatar = "";

	private final ArrayList<Uri> pendingPostImageUris = new ArrayList<>();
	private Uri pendingPostMediaUri = null;
	private String pendingPostMediaType = "";

	private String pendingUploadSoundUrl = "";
	private String pendingUploadSoundTitle = "";
	private String pendingUploadSoundAvatar = "";

	private ExoPlayer previewPlayer;
	private ExoPlayer previewSoundPlayer;
	private ExoPlayer musicSheetPlayer;

	private LinearLayout stepGallery;
	private FrameLayout stepPreview;
	private LinearLayout stepCompose;
	private RecyclerView rvGallery;
	private TextView tvGalleryPermHint;
	private final ArrayList<GalleryItem> allMediaItems = new ArrayList<>();
	private final ArrayList<GalleryItem> filteredMediaItems = new ArrayList<>();
	private String currentGalleryFilter = "all";

	private FrameLayout previewMediaHolder;
	private FrameLayout overlayStage;
	private TextView btnPickPostMusic;
	private TextView btnClearMusic;
	private View btnToolTrim;
	private View btnToolCrop;
	private LinearLayout trimPanel;
	private TextView tvTrimInfo;
	private TextView tvTrimDurBadge;
	private LinearLayout trimThumbStrip;
	private SeekBar sbTrimStart;
	private SeekBar sbTrimEnd;
	private final long[] videoTotalDurMs = new long[]{0L};
	private final long[] trimStartMs = new long[]{0L};
	private final long[] trimEndMs = new long[]{0L};
	private final int[] currentImagePage = new int[]{0};
	private RecyclerView imagePreviewRv;
	private ImageView ivComposeThumb;
	private final String[] cachedVideoOverlayTag = new String[]{""};

	private static class GalleryItem {
		final Uri uri;
		final boolean isVideo;
		final long durationMs;
		GalleryItem(Uri uri, boolean isVideo, long durationMs) {
			this.uri = uri;
			this.isVideo = isVideo;
			this.durationMs = durationMs;
		}
	}

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().setStatusBarColor(Color.parseColor("#0B0C10"));
			getWindow().setNavigationBarColor(Color.parseColor("#0B0C10"));
		}

		String an = getIntent().getStringExtra("author_name");
		String au = getIntent().getStringExtra("author_username");
		String aa = getIntent().getStringExtra("author_avatar");
		if (an != null && !an.trim().isEmpty()) authorName = an.trim();
		if (au != null) authorUsername = au.trim();
		if (aa != null) authorAvatar = aa.trim();

		String su = getIntent().getStringExtra("sound_url");
		String st = getIntent().getStringExtra("sound_title");
		String sa = getIntent().getStringExtra("sound_avatar");
		if (su != null && !su.trim().isEmpty()) {
			pendingUploadSoundUrl = su.trim();
			pendingUploadSoundTitle = (st != null && !st.trim().isEmpty()) ? st.trim() : "Suara asli";
			pendingUploadSoundAvatar = sa != null ? sa.trim() : "";
		}

		buildUi();
		if (!pendingUploadSoundUrl.isEmpty() && btnPickPostMusic != null && btnClearMusic != null) {
			btnPickPostMusic.setText("♪  " + pendingUploadSoundTitle);
			btnClearMusic.setVisibility(View.VISIBLE);
		}
		ensureMediaPermissionAndLoad();
	}

	private void buildUi() {
		final float d = getResources().getDisplayMetrics().density;
		FrameLayout container = new FrameLayout(this);
		container.setBackgroundColor(Color.BLACK);

		// =========================================================================
		// STEP 1: GALLERY PICKER
		// =========================================================================
		stepGallery = new LinearLayout(this);
		stepGallery.setOrientation(LinearLayout.VERTICAL);
		stepGallery.setBackgroundColor(Color.parseColor("#0B0C10"));

		LinearLayout galTop = new LinearLayout(this);
		galTop.setOrientation(LinearLayout.HORIZONTAL);
		galTop.setGravity(Gravity.CENTER_VERTICAL);
		galTop.setPadding((int) (14 * d), (int) (14 * d), (int) (14 * d), (int) (10 * d));

		TextView tvGalClose = new TextView(this);
		tvGalClose.setText("✕");
		tvGalClose.setTextColor(Color.WHITE);
		tvGalClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tvGalClose.setPadding((int) (6 * d), (int) (4 * d), (int) (12 * d), (int) (4 * d));
		tvGalClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finish(); }
		});
		galTop.addView(tvGalClose);

		TextView tvGalTitle = new TextView(this);
		tvGalTitle.setText("Unggah ke Fliix");
		tvGalTitle.setTextColor(Color.WHITE);
		tvGalTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvGalTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvGalTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		galTop.addView(tvGalTitle);

		TextView btnMultiPhoto = new TextView(this);
		btnMultiPhoto.setText("+ Multi Foto");
		btnMultiPhoto.setTextColor(Color.WHITE);
		btnMultiPhoto.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		btnMultiPhoto.setTypeface(FontHelper.getBold(this));
		btnMultiPhoto.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
		GradientDrawable mpBg = new GradientDrawable();
		mpBg.setColor(Color.parseColor("#1E293B"));
		mpBg.setCornerRadius(100 * d);
		btnMultiPhoto.setBackground(mpBg);
		btnMultiPhoto.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
				pick.setType("image/*");
				pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
				startActivityForResult(Intent.createChooser(pick, "Pilih Foto (Maks 5)"), REQ_PICK_MULTI_IMAGES);
			}
		});
		galTop.addView(btnMultiPhoto);
		stepGallery.addView(galTop);

		LinearLayout filterRow = new LinearLayout(this);
		filterRow.setOrientation(LinearLayout.HORIZONTAL);
		filterRow.setPadding((int) (14 * d), (int) (4 * d), (int) (14 * d), (int) (10 * d));
		final String[] fKeys = {"all", "video", "image"};
		final String[] fLabels = {"Semua", "Video", "Foto"};
		final TextView[] fTabs = new TextView[3];
		for (int i = 0; i < 3; i++) {
			final int idx = i;
			TextView ft = new TextView(this);
			ft.setText(fLabels[i]);
			ft.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			ft.setTypeface(FontHelper.getBold(this));
			ft.setPadding((int) (14 * d), (int) (7 * d), (int) (14 * d), (int) (7 * d));
			LinearLayout.LayoutParams ftLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			ftLp.rightMargin = (int) (8 * d);
			ft.setLayoutParams(ftLp);
			fTabs[i] = ft;
			ft.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					currentGalleryFilter = fKeys[idx];
					for (int j = 0; j < 3; j++) {
						boolean sel = j == idx;
						fTabs[j].setTextColor(sel ? Color.BLACK : Color.parseColor("#CBD5E1"));
						GradientDrawable bg = new GradientDrawable();
						bg.setColor(sel ? Color.WHITE : Color.parseColor("#161922"));
						bg.setCornerRadius(100 * d);
						fTabs[j].setBackground(bg);
					}
					applyGalleryFilter();
				}
			});
			filterRow.addView(ft);
		}
		fTabs[0].performClick();
		stepGallery.addView(filterRow);

		tvGalleryPermHint = new TextView(this);
		tvGalleryPermHint.setText("Memuat galeri...");
		tvGalleryPermHint.setTextColor(Color.parseColor("#94A3B8"));
		tvGalleryPermHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tvGalleryPermHint.setGravity(Gravity.CENTER);
		tvGalleryPermHint.setPadding((int) (20 * d), (int) (40 * d), (int) (20 * d), (int) (40 * d));
		tvGalleryPermHint.setVisibility(View.GONE);
		stepGallery.addView(tvGalleryPermHint);

		rvGallery = new RecyclerView(this);
		rvGallery.setLayoutManager(new GridLayoutManager(this, 3));
		rvGallery.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
		rvGallery.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@NonNull @Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				int cellSz = getResources().getDisplayMetrics().widthPixels / 3;
				FrameLayout cell = new FrameLayout(parent.getContext());
				cell.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (cellSz * 1.25f)));
				cell.setPadding((int) (1.5f * d), (int) (1.5f * d), (int) (1.5f * d), (int) (1.5f * d));
				ImageView iv = new ImageView(parent.getContext());
				iv.setId(android.R.id.icon);
				iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
				cell.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

				TextView tvDur = new TextView(parent.getContext());
				tvDur.setId(android.R.id.text1);
				tvDur.setTextColor(Color.WHITE);
				tvDur.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
				tvDur.setTypeface(FontHelper.getBold(FliixUploadActivity.this));
				tvDur.setPadding((int) (6 * d), (int) (2 * d), (int) (6 * d), (int) (2 * d));
				GradientDrawable durBg = new GradientDrawable();
				durBg.setColor(Color.parseColor("#99000000"));
				durBg.setCornerRadius(6 * d);
				tvDur.setBackground(durBg);
				FrameLayout.LayoutParams dLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
				dLp.rightMargin = (int) (6 * d);
				dLp.bottomMargin = (int) (6 * d);
				cell.addView(tvDur, dLp);
				return new RecyclerView.ViewHolder(cell) {};
			}
			@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
				final GalleryItem item = filteredMediaItems.get(pos);
				ImageView iv = h.itemView.findViewById(android.R.id.icon);
				TextView tvDur = h.itemView.findViewById(android.R.id.text1);
				Glide.with(FliixUploadActivity.this).load(item.uri).centerCrop().into(iv);
				if (item.isVideo) {
					tvDur.setVisibility(View.VISIBLE);
					tvDur.setText(formatTrimTime(item.durationMs));
				} else {
					tvDur.setVisibility(View.GONE);
				}
				h.itemView.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						if (item.isVideo) {
							long durMs = item.durationMs > 0 ? item.durationMs : VideoCompressor.getDurationMs(FliixUploadActivity.this, item.uri);
							if (durMs > 180999L) {
								DongflixToast.show(FliixUploadActivity.this, "Video maksimal 3 menit!");
								return;
							}
							pendingPostMediaType = "video";
							pendingPostMediaUri = item.uri;
							pendingPostImageUris.clear();
						} else {
							pendingPostMediaType = "image";
							pendingPostImageUris.clear();
							pendingPostImageUris.add(item.uri);
							pendingPostMediaUri = item.uri;
						}
						openPreviewStep();
					}
				});
			}
			@Override public int getItemCount() { return filteredMediaItems.size(); }
		});
		stepGallery.addView(rvGallery);

		// =========================================================================
		// STEP 2: FULLSCREEN PREVIEW & EDIT
		// =========================================================================
		stepPreview = new FrameLayout(this);
		stepPreview.setBackgroundColor(Color.BLACK);
		stepPreview.setVisibility(View.GONE);

		previewMediaHolder = new FrameLayout(this);
		stepPreview.addView(previewMediaHolder, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		overlayStage = new FrameLayout(this);
		stepPreview.addView(overlayStage, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		FrameLayout previewTopBar = new FrameLayout(this);
		previewTopBar.setPadding((int) (12 * d), (int) (14 * d), (int) (12 * d), (int) (12 * d));
		previewTopBar.setBackground(new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{Color.parseColor("#99000000"), Color.TRANSPARENT}
		));

		ImageView ivPreviewBack = new ImageView(this);
		ivPreviewBack.setImageResource(R.drawable.ic_back_arrow);
		ivPreviewBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivPreviewBack.setPadding((int) (10 * d), (int) (10 * d), (int) (10 * d), (int) (10 * d));
		GradientDrawable backPillBg = new GradientDrawable();
		backPillBg.setShape(GradientDrawable.OVAL);
		backPillBg.setColor(Color.parseColor("#66000000"));
		ivPreviewBack.setBackground(backPillBg);
		ivPreviewBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				releasePlayers();
				overlayStage.removeAllViews();
				trimPanel.setVisibility(View.GONE);
				stepPreview.setVisibility(View.GONE);
				stepGallery.setVisibility(View.VISIBLE);
			}
		});
		previewTopBar.addView(ivPreviewBack, new FrameLayout.LayoutParams((int) (42 * d), (int) (42 * d), Gravity.START | Gravity.CENTER_VERTICAL));

		LinearLayout musicTopPill = new LinearLayout(this);
		musicTopPill.setOrientation(LinearLayout.HORIZONTAL);
		musicTopPill.setGravity(Gravity.CENTER_VERTICAL);
		musicTopPill.setPadding((int) (14 * d), (int) (8 * d), (int) (12 * d), (int) (8 * d));
		GradientDrawable pmBg = new GradientDrawable();
		pmBg.setColor(Color.parseColor("#9912151E"));
		pmBg.setCornerRadius(100 * d);
		pmBg.setStroke(1, Color.parseColor("#33FFFFFF"));
		musicTopPill.setBackground(pmBg);

		btnPickPostMusic = new TextView(this);
		btnPickPostMusic.setText("♪  Pilih Musik");
		btnPickPostMusic.setTextColor(Color.WHITE);
		btnPickPostMusic.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		btnPickPostMusic.setTypeface(null, Typeface.BOLD);
		btnPickPostMusic.setMaxLines(1);
		btnPickPostMusic.setEllipsize(TextUtils.TruncateAt.END);
		btnPickPostMusic.setMaxWidth((int) (190 * d));
		btnPickPostMusic.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { openMusicPickerSheet(); }
		});
		musicTopPill.addView(btnPickPostMusic);

		btnClearMusic = new TextView(this);
		btnClearMusic.setText("  |  ✕");
		btnClearMusic.setTextColor(Color.parseColor("#CBD5E1"));
		btnClearMusic.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		btnClearMusic.setTypeface(null, Typeface.BOLD);
		btnClearMusic.setVisibility(View.GONE);
		btnClearMusic.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				pendingUploadSoundUrl = "";
				pendingUploadSoundTitle = "";
				pendingUploadSoundAvatar = "";
				btnPickPostMusic.setText("♪  Pilih Musik");
				btnClearMusic.setVisibility(View.GONE);
				if (previewSoundPlayer != null) {
					try { previewSoundPlayer.setPlayWhenReady(false); previewSoundPlayer.stop(); previewSoundPlayer.release(); } catch (Exception ignored) {}
					previewSoundPlayer = null;
				}
				if (previewPlayer != null) {
					try { previewPlayer.setVolume(1f); } catch (Exception ignored) {}
				}
			}
		});
		musicTopPill.addView(btnClearMusic);
		previewTopBar.addView(musicTopPill, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
		stepPreview.addView(previewTopBar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

		// Right-side vertical edit tool rail
		LinearLayout editToolbar = new LinearLayout(this);
		editToolbar.setOrientation(LinearLayout.VERTICAL);
		editToolbar.setGravity(Gravity.CENTER_HORIZONTAL);
		editToolbar.setPadding(0, (int) (74 * d), (int) (10 * d), 0);

		View btnToolText = buildToolPill("Aa", "Teks", d);
		btnToolText.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { showAddOverlayTextDialog(null); }
		});
		View btnToolSticker = buildToolPill("☺", "Stiker", d);
		btnToolSticker.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { showAddOverlayStickerSheet(); }
		});
		btnToolCrop = buildToolPill("◫", "Crop", d);
		btnToolCrop.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (pendingPostImageUris.isEmpty()) return;
				final int idx = Math.max(0, Math.min(currentImagePage[0], pendingPostImageUris.size() - 1));
				final String[] ratioNames = new String[]{"1:1 (Persegi)", "4:5 (Portrait)", "9:16 (Penuh)", "16:9 (Landscape)"};
				final float[] ratioVals = new float[]{1f, 0.8f, 9f / 16f, 16f / 9f};
				new android.app.AlertDialog.Builder(FliixUploadActivity.this)
					.setTitle("Crop Foto")
					.setItems(ratioNames, new DialogInterface.OnClickListener() {
						@Override public void onClick(DialogInterface dialog, int which) {
							Uri cropped = MediaEditHelper.cropImageToAspect(FliixUploadActivity.this, pendingPostImageUris.get(idx), ratioVals[which]);
							pendingPostImageUris.set(idx, cropped);
							if (imagePreviewRv != null && imagePreviewRv.getAdapter() != null) {
								imagePreviewRv.getAdapter().notifyItemChanged(idx);
							}
							DongflixToast.show(FliixUploadActivity.this, "Foto berhasil di-crop");
						}
					}).show();
			}
		});
		btnToolTrim = buildToolPill("✂", "Potong", d);
		btnToolTrim.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (videoTotalDurMs[0] <= 0L && pendingPostMediaUri != null) {
					videoTotalDurMs[0] = MediaEditHelper.getVideoDurationMs(FliixUploadActivity.this, pendingPostMediaUri);
					trimEndMs[0] = videoTotalDurMs[0];
					tvTrimInfo.setText("Potong Durasi: 00:00 - " + formatTrimTime(videoTotalDurMs[0]));
				}
				trimPanel.setVisibility(trimPanel.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
			}
		});

		editToolbar.addView(btnToolText);
		editToolbar.addView(btnToolSticker);
		editToolbar.addView(btnToolCrop);
		editToolbar.addView(btnToolTrim);
		stepPreview.addView(editToolbar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END));

		// Bottom container for trim panel + Next button
		LinearLayout previewBottomBox = new LinearLayout(this);
		previewBottomBox.setOrientation(LinearLayout.VERTICAL);
		previewBottomBox.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (16 * d));
		previewBottomBox.setBackground(new GradientDrawable(
			GradientDrawable.Orientation.BOTTOM_TOP,
			new int[]{Color.parseColor("#CC000000"), Color.TRANSPARENT}
		));

		trimPanel = new LinearLayout(this);
		trimPanel.setOrientation(LinearLayout.VERTICAL);
		trimPanel.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
		GradientDrawable tpBg = new GradientDrawable();
		tpBg.setColor(Color.parseColor("#E610131C"));
		tpBg.setCornerRadius(16 * d);
		tpBg.setStroke(1, Color.parseColor("#2AFFFFFF"));
		trimPanel.setBackground(tpBg);
		trimPanel.setVisibility(View.GONE);
		LinearLayout.LayoutParams tpLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		tpLp.bottomMargin = (int) (10 * d);
		trimPanel.setLayoutParams(tpLp);

		LinearLayout trimHeaderRow = new LinearLayout(this);
		trimHeaderRow.setOrientation(LinearLayout.HORIZONTAL);
		trimHeaderRow.setGravity(Gravity.CENTER_VERTICAL);
		tvTrimInfo = new TextView(this);
		tvTrimInfo.setText("Potong Durasi: 00:00 - 00:00");
		tvTrimInfo.setTextColor(Color.WHITE);
		tvTrimInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvTrimInfo.setTypeface(FontHelper.getBold(this));
		tvTrimInfo.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		trimHeaderRow.addView(tvTrimInfo);

		tvTrimDurBadge = new TextView(this);
		tvTrimDurBadge.setText("0s");
		tvTrimDurBadge.setTextColor(Color.parseColor("#38BDF8"));
		tvTrimDurBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvTrimDurBadge.setTypeface(FontHelper.getBold(this));
		tvTrimDurBadge.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));
		GradientDrawable tdBg = new GradientDrawable();
		tdBg.setColor(Color.parseColor("#1E293B"));
		tdBg.setCornerRadius(99 * d);
		tvTrimDurBadge.setBackground(tdBg);
		trimHeaderRow.addView(tvTrimDurBadge);
		trimPanel.addView(trimHeaderRow);

		trimThumbStrip = new LinearLayout(this);
		trimThumbStrip.setOrientation(LinearLayout.HORIZONTAL);
		LinearLayout.LayoutParams tsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (40 * d));
		tsLp.topMargin = (int) (8 * d);
		tsLp.bottomMargin = (int) (8 * d);
		trimThumbStrip.setLayoutParams(tsLp);
		GradientDrawable tsBg = new GradientDrawable();
		tsBg.setColor(Color.parseColor("#181C26"));
		tsBg.setCornerRadius(8 * d);
		trimThumbStrip.setBackground(tsBg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) trimThumbStrip.setClipToOutline(true);
		trimPanel.addView(trimThumbStrip);

		sbTrimStart = new SeekBar(this);
		sbTrimStart.setMax(1000);
		sbTrimStart.setProgress(0);
		sbTrimStart.getProgressDrawable().setColorFilter(Color.parseColor("#38BDF8"), PorterDuff.Mode.SRC_IN);
		sbTrimEnd = new SeekBar(this);
		sbTrimEnd.setMax(1000);
		sbTrimEnd.setProgress(1000);
		sbTrimEnd.getProgressDrawable().setColorFilter(Color.parseColor("#FE2C55"), PorterDuff.Mode.SRC_IN);

		SeekBar.OnSeekBarChangeListener trimListener = new SeekBar.OnSeekBarChangeListener() {
			@Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
				if (videoTotalDurMs[0] <= 0L) return;
				long s = (sbTrimStart.getProgress() * videoTotalDurMs[0]) / 1000L;
				long e = (sbTrimEnd.getProgress() * videoTotalDurMs[0]) / 1000L;
				if (e < s + 1000L) {
					if (seekBar == sbTrimStart) {
						s = Math.max(0L, e - 1000L);
						sbTrimStart.setProgress((int) ((s * 1000L) / videoTotalDurMs[0]));
					} else {
						e = Math.min(videoTotalDurMs[0], s + 1000L);
						sbTrimEnd.setProgress((int) ((e * 1000L) / videoTotalDurMs[0]));
					}
				}
				trimStartMs[0] = s;
				trimEndMs[0] = e;
				tvTrimInfo.setText("Potong Durasi: " + formatTrimTime(s) + " - " + formatTrimTime(e));
				tvTrimDurBadge.setText(Math.max(1L, (e - s) / 1000L) + "s");
			}
			@Override public void onStartTrackingTouch(SeekBar seekBar) {}
			@Override public void onStopTrackingTouch(SeekBar seekBar) {}
		};
		sbTrimStart.setOnSeekBarChangeListener(trimListener);
		sbTrimEnd.setOnSeekBarChangeListener(trimListener);
		trimPanel.addView(sbTrimStart);
		trimPanel.addView(sbTrimEnd);
		previewBottomBox.addView(trimPanel);

		final TextView btnPreviewNext = new TextView(this);
		btnPreviewNext.setText("Berikutnya");
		btnPreviewNext.setTextColor(Color.WHITE);
		btnPreviewNext.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		btnPreviewNext.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		btnPreviewNext.setGravity(Gravity.CENTER);
		btnPreviewNext.setPadding(0, (int) (13 * d), 0, (int) (13 * d));
		GradientDrawable nextBg = new GradientDrawable();
		nextBg.setColor(Color.parseColor("#FE2C55"));
		nextBg.setCornerRadius(100 * d);
		btnPreviewNext.setBackground(nextBg);
		previewBottomBox.addView(btnPreviewNext);
		stepPreview.addView(previewBottomBox, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

		// =========================================================================
		// STEP 3: COMPOSE CAPTION & POST
		// =========================================================================
		stepCompose = new LinearLayout(this);
		stepCompose.setOrientation(LinearLayout.VERTICAL);
		stepCompose.setBackgroundColor(Color.parseColor("#0B0C10"));
		stepCompose.setVisibility(View.GONE);

		LinearLayout compTop = new LinearLayout(this);
		compTop.setOrientation(LinearLayout.HORIZONTAL);
		compTop.setGravity(Gravity.CENTER_VERTICAL);
		compTop.setPadding((int) (14 * d), (int) (14 * d), (int) (14 * d), (int) (12 * d));

		ImageView ivCompBack = new ImageView(this);
		ivCompBack.setLayoutParams(new LinearLayout.LayoutParams((int) (26 * d), (int) (26 * d)));
		ivCompBack.setImageResource(R.drawable.ic_back_arrow);
		ivCompBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivCompBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				stepCompose.setVisibility(View.GONE);
				stepPreview.setVisibility(View.VISIBLE);
				if (previewPlayer != null) { try { previewPlayer.play(); } catch (Exception ignored) {} }
				if (previewSoundPlayer != null && !pendingUploadSoundUrl.isEmpty()) { try { previewSoundPlayer.play(); } catch (Exception ignored) {} }
			}
		});
		compTop.addView(ivCompBack);

		TextView tvCompTitle = new TextView(this);
		tvCompTitle.setText("Posting");
		tvCompTitle.setTextColor(Color.WHITE);
		tvCompTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvCompTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		LinearLayout.LayoutParams ctLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		ctLp.leftMargin = (int) (12 * d);
		tvCompTitle.setLayoutParams(ctLp);
		compTop.addView(tvCompTitle);
		stepCompose.addView(compTop);

		LinearLayout compRow = new LinearLayout(this);
		compRow.setOrientation(LinearLayout.HORIZONTAL);
		compRow.setPadding((int) (14 * d), (int) (8 * d), (int) (14 * d), (int) (12 * d));

		final EditText etCaption = new EditText(this);
		etCaption.setHint("Tulis keterangan, #tagar, atau @sebut...");
		etCaption.setHintTextColor(Color.parseColor("#64748B"));
		etCaption.setTextColor(Color.WHITE);
		etCaption.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		etCaption.setGravity(Gravity.TOP | Gravity.START);
		etCaption.setMinLines(4);
		etCaption.setMaxLines(7);
		etCaption.setBackgroundColor(Color.TRANSPARENT);
		etCaption.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		compRow.addView(etCaption);

		ivComposeThumb = new ImageView(this);
		ivComposeThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
		LinearLayout.LayoutParams thLp = new LinearLayout.LayoutParams((int) (90 * d), (int) (120 * d));
		thLp.leftMargin = (int) (12 * d);
		ivComposeThumb.setLayoutParams(thLp);
		GradientDrawable thBg = new GradientDrawable();
		thBg.setColor(Color.parseColor("#161922"));
		thBg.setCornerRadius(10 * d);
		ivComposeThumb.setBackground(thBg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivComposeThumb.setClipToOutline(true);
		compRow.addView(ivComposeThumb);
		stepCompose.addView(compRow);

		final LinearLayout suggestionRow = new LinearLayout(this);
		suggestionRow.setOrientation(LinearLayout.VERTICAL);
		suggestionRow.setPadding((int) (14 * d), 0, (int) (14 * d), (int) (8 * d));
		suggestionRow.setVisibility(View.GONE);
		stepCompose.addView(suggestionRow);

		final ArrayList<String[]> cachedMentionUsers = new ArrayList<>();
		final ArrayList<String> cachedHashtags = new ArrayList<>();
		cachedHashtags.add("#donghua");
		cachedHashtags.add("#fyp");
		cachedHashtags.add("#dongflix");
		cachedHashtags.add("#anime");
		FeedStorageConfig.fetchPostsFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
			@Override public void onSuccess(ArrayList<HashMap<String, Object>> items) {
				if (isFinishing() || isDestroyed() || items == null) return;
				java.util.HashSet<String> seen = new java.util.HashSet<>(cachedHashtags);
				java.util.regex.Pattern hp = java.util.regex.Pattern.compile("#([A-Za-z0-9_]+)");
				for (HashMap<String, Object> p : items) {
					Object co = p.get("caption");
					if (co == null) continue;
					java.util.regex.Matcher m = hp.matcher(co.toString());
					while (m.find()) {
						String tag = "#" + m.group(1).toLowerCase(Locale.US);
						if (seen.add(tag)) cachedHashtags.add(tag);
					}
				}
			}
			@Override public void onError(String message) {}
		});
		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users").limitToLast(40)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed()) return;
					cachedMentionUsers.clear();
					for (DataSnapshot ch : snap.getChildren()) {
						String un = ch.child("username").getValue() != null ? ch.child("username").getValue().toString().trim().replaceFirst("^@", "") : "";
						String nm = ch.child("name").getValue() != null ? ch.child("name").getValue().toString().trim() : un;
						if (!un.isEmpty()) cachedMentionUsers.add(new String[]{un, nm});
					}
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});

		etCaption.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void afterTextChanged(Editable s) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) {
				suggestionRow.removeAllViews();
				int cur = Math.max(0, etCaption.getSelectionStart());
				String sub = s.subSequence(0, Math.min(cur, s.length())).toString();
				int lastSpace = Math.max(sub.lastIndexOf(' '), sub.lastIndexOf('\n'));
				final String tok = sub.substring(lastSpace + 1);
				if (tok.startsWith("#")) {
					String q = tok.toLowerCase(Locale.US);
					int added = 0;
					for (final String tag : cachedHashtags) {
						if (q.length() == 1 || tag.toLowerCase(Locale.US).contains(q)) {
							TextView tv = buildHelperChip(tag, d);
							LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
							lp.bottomMargin = (int) (4 * d);
							tv.setLayoutParams(lp);
							tv.setOnClickListener(new View.OnClickListener() {
								@Override public void onClick(View v) {
									int cPos = Math.max(0, etCaption.getSelectionStart());
									int tokStart = lastSpace + 1;
									etCaption.getText().replace(tokStart, cPos, tag + " ");
									suggestionRow.setVisibility(View.GONE);
								}
							});
							suggestionRow.addView(tv);
							added++;
							if (added >= 4) break;
						}
					}
					suggestionRow.setVisibility(added > 0 ? View.VISIBLE : View.GONE);
				} else if (tok.startsWith("@")) {
					String q = tok.substring(1).toLowerCase(Locale.US);
					int added = 0;
					for (final String[] u : cachedMentionUsers) {
						if (q.isEmpty() || u[0].toLowerCase(Locale.US).contains(q) || u[1].toLowerCase(Locale.US).contains(q)) {
							TextView tv = buildHelperChip("@" + u[0] + "  (" + u[1] + ")", d);
							LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
							lp.bottomMargin = (int) (4 * d);
							tv.setLayoutParams(lp);
							tv.setOnClickListener(new View.OnClickListener() {
								@Override public void onClick(View v) {
									int cPos = Math.max(0, etCaption.getSelectionStart());
									int tokStart = lastSpace + 1;
									etCaption.getText().replace(tokStart, cPos, "@" + u[0] + " ");
									suggestionRow.setVisibility(View.GONE);
								}
							});
							suggestionRow.addView(tv);
							added++;
							if (added >= 4) break;
						}
					}
					suggestionRow.setVisibility(added > 0 ? View.VISIBLE : View.GONE);
				} else {
					suggestionRow.setVisibility(View.GONE);
				}
			}
		});

		LinearLayout helperChips = new LinearLayout(this);
		helperChips.setOrientation(LinearLayout.HORIZONTAL);
		helperChips.setPadding((int) (14 * d), (int) (4 * d), (int) (14 * d), (int) (12 * d));
		TextView chipHash = buildHelperChip("# Tagar", d);
		chipHash.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				int s = Math.max(0, etCaption.getSelectionStart());
				etCaption.getText().insert(s, "#");
			}
		});
		TextView chipAt = buildHelperChip("@ Sebut", d);
		chipAt.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				int s = Math.max(0, etCaption.getSelectionStart());
				etCaption.getText().insert(s, "@");
			}
		});
		helperChips.addView(chipHash);
		helperChips.addView(chipAt);
		stepCompose.addView(helperChips);

		View compSpacer = new View(this);
		compSpacer.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
		stepCompose.addView(compSpacer);

		final TextView btnSubmit = new TextView(this);
		btnSubmit.setText("Posting");
		btnSubmit.setTextColor(Color.WHITE);
		btnSubmit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		btnSubmit.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		btnSubmit.setGravity(Gravity.CENTER);
		btnSubmit.setPadding(0, (int) (14 * d), 0, (int) (14 * d));
		LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		subLp.setMargins((int) (14 * d), (int) (8 * d), (int) (14 * d), (int) (18 * d));
		btnSubmit.setLayoutParams(subLp);
		GradientDrawable subBg = new GradientDrawable();
		subBg.setColor(Color.parseColor("#FE2C55"));
		subBg.setCornerRadius(100 * d);
		btnSubmit.setBackground(subBg);
		stepCompose.addView(btnSubmit);

		btnPreviewNext.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if ("video".equals(pendingPostMediaType)) {
					cachedVideoOverlayTag[0] = encodeOverlaysTag(overlayStage);
				}
				if (previewPlayer != null) { try { previewPlayer.setPlayWhenReady(false); previewPlayer.pause(); } catch (Exception ignored) {} }
				if (previewSoundPlayer != null) { try { previewSoundPlayer.setPlayWhenReady(false); previewSoundPlayer.pause(); } catch (Exception ignored) {} }

				final Runnable goToCompose = new Runnable() {
					@Override public void run() {
						stepPreview.setVisibility(View.GONE);
						stepCompose.setVisibility(View.VISIBLE);
						Uri thumbUri = pendingPostMediaUri != null ? pendingPostMediaUri
							: (!pendingPostImageUris.isEmpty() ? pendingPostImageUris.get(0) : null);
						if (thumbUri != null) Glide.with(FliixUploadActivity.this).load(thumbUri).centerCrop().into(ivComposeThumb);
					}
				};

				final boolean needsTrim = "video".equals(pendingPostMediaType) && pendingPostMediaUri != null
					&& videoTotalDurMs[0] > 0 && (trimStartMs[0] > 250L || trimEndMs[0] < videoTotalDurMs[0] - 400L);
				final boolean needsBakeVideo = "video".equals(pendingPostMediaType) && pendingPostMediaUri != null && overlayStage.getChildCount() > 0;
				final Runnable maybeBakeVideoThenGo = new Runnable() {
					@Override public void run() {
						if (!needsBakeVideo) {
							btnPreviewNext.setEnabled(true);
							btnPreviewNext.setText("Berikutnya");
							goToCompose.run();
							return;
						}
						btnPreviewNext.setEnabled(false);
						btnPreviewNext.setText("Memproses...");
						MediaEditHelper.burnOverlaysIntoVideo(FliixUploadActivity.this, pendingPostMediaUri, overlayStage, new MediaEditHelper.TrimCallback() {
							@Override public void onSuccess(Uri burnedUri) {
								btnPreviewNext.setEnabled(true);
								btnPreviewNext.setText("Berikutnya");
								pendingPostMediaUri = burnedUri;
								cachedVideoOverlayTag[0] = "";
								goToCompose.run();
							}
							@Override public void onError(String message) {
								btnPreviewNext.setEnabled(true);
								btnPreviewNext.setText("Berikutnya");
								goToCompose.run();
							}
						});
					}
				};

				if (needsTrim) {
					btnPreviewNext.setEnabled(false);
					btnPreviewNext.setText("Memotong...");
					MediaEditHelper.trimVideo(FliixUploadActivity.this, pendingPostMediaUri, trimStartMs[0], trimEndMs[0], new MediaEditHelper.TrimCallback() {
						@Override public void onSuccess(Uri trimmedUri) {
							pendingPostMediaUri = trimmedUri;
							maybeBakeVideoThenGo.run();
						}
						@Override public void onError(String message) { maybeBakeVideoThenGo.run(); }
					});
				} else if (needsBakeVideo) {
					maybeBakeVideoThenGo.run();
				} else if ("image".equals(pendingPostMediaType) && !pendingPostImageUris.isEmpty() && overlayStage.getChildCount() > 0) {
					int idx = Math.max(0, Math.min(currentImagePage[0], pendingPostImageUris.size() - 1));
					Uri edited = MediaEditHelper.compositeOverlaysOnImage(FliixUploadActivity.this, pendingPostImageUris.get(idx), overlayStage);
					pendingPostImageUris.set(idx, edited);
					goToCompose.run();
				} else {
					goToCompose.run();
				}
			}
		});

		btnSubmit.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				final String mode = pendingPostMediaType;
				final String rawCap = etCaption.getText() != null ? etCaption.getText().toString().trim() : "";
				final String overlayTag = "video".equals(mode)
					? (!cachedVideoOverlayTag[0].isEmpty() ? cachedVideoOverlayTag[0] : encodeOverlaysTag(overlayStage))
					: "";
				String capBuilder = rawCap;
				if (!pendingUploadSoundUrl.isEmpty()) {
					capBuilder = (capBuilder + "\n[SOUND:" + pendingUploadSoundUrl + "|" + pendingUploadSoundTitle.replace("|", " ").replace("]", "") + "|" + pendingUploadSoundAvatar + "]").trim();
				}
				if (!overlayTag.isEmpty()) {
					capBuilder = (capBuilder + "\n" + overlayTag).trim();
				}
				final String caption = capBuilder;
				if (!"image".equals(mode) && !"video".equals(mode)) {
					DongflixToast.show(FliixUploadActivity.this, "Pilih foto atau video terlebih dahulu");
					return;
				}
				final FirebaseUser curUser = FirebaseAuth.getInstance().getCurrentUser();
				final String email = curUser != null && curUser.getEmail() != null ? curUser.getEmail() : "";

				btnSubmit.setEnabled(false);
				btnSubmit.setText("Mengunggah...");

				if ("image".equals(mode)) {
					final ArrayList<Uri> toUpload = new ArrayList<>(pendingPostImageUris);
					final ArrayList<String> uploadedUrls = new ArrayList<>();
					uploadPostImagesSequentially(toUpload, 0, uploadedUrls, new Runnable() {
						@Override public void run() {
							String mediaPayload = uploadedUrls.size() == 1 ? uploadedUrls.get(0) : new JSONArray(uploadedUrls).toString();
							FeedStorageConfig.createPostInSupabase(email, authorName, authorUsername, authorAvatar, "image", mediaPayload, caption,
								new FeedStorageConfig.SupabasePostCallback() {
									@Override public void onSuccess() {
										DongflixToast.show(FliixUploadActivity.this, "Postingan diunggah");
										setResult(RESULT_OK);
										finish();
									}
									@Override public void onError(String message) {
										btnSubmit.setEnabled(true);
										btnSubmit.setText("Posting");
										DongflixToast.show(FliixUploadActivity.this, message);
									}
								});
						}
					}, new Runnable() {
						@Override public void run() {
							btnSubmit.setEnabled(true);
							btnSubmit.setText("Posting");
						}
					});
				} else {
					String mime = getContentResolver().getType(pendingPostMediaUri);
					if (mime == null) mime = "video/mp4";
					String ext = mime.contains("/") ? mime.substring(mime.indexOf('/') + 1) : "mp4";
					FeedStorageConfig.uploadMediaToR2(FliixUploadActivity.this, pendingPostMediaUri, "posts", mime, ext,
						new FeedStorageConfig.R2UploadCallback() {
							@Override public void onSuccess(String publicUrl) {
								FeedStorageConfig.createPostInSupabase(email, authorName, authorUsername, authorAvatar, "video", publicUrl, caption,
									new FeedStorageConfig.SupabasePostCallback() {
										@Override public void onSuccess() {
											DailyEventHelper.recordVideoUpload();
											DongflixToast.show(FliixUploadActivity.this, "Postingan diunggah");
											setResult(RESULT_OK);
											finish();
										}
										@Override public void onError(String message) {
											btnSubmit.setEnabled(true);
											btnSubmit.setText("Posting");
											DongflixToast.show(FliixUploadActivity.this, message);
										}
									});
							}
							@Override public void onError(String message) {
								btnSubmit.setEnabled(true);
								btnSubmit.setText("Posting");
								DongflixToast.show(FliixUploadActivity.this, message);
							}
						});
				}
			}
		});

		container.addView(stepGallery);
		container.addView(stepPreview);
		container.addView(stepCompose);
		setContentView(container);
	}

	private View buildToolPill(String iconTxt, String label, float d) {
		LinearLayout box = new LinearLayout(this);
		box.setOrientation(LinearLayout.VERTICAL);
		box.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.bottomMargin = (int) (14 * d);
		box.setLayoutParams(lp);

		TextView tvIc = new TextView(this);
		tvIc.setText(iconTxt);
		tvIc.setTextColor(Color.WHITE);
		tvIc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvIc.setTypeface(null, Typeface.BOLD);
		tvIc.setGravity(Gravity.CENTER);
		tvIc.setLayoutParams(new LinearLayout.LayoutParams((int) (40 * d), (int) (40 * d)));
		GradientDrawable bg = new GradientDrawable();
		bg.setShape(GradientDrawable.OVAL);
		bg.setColor(Color.parseColor("#8012151E"));
		tvIc.setBackground(bg);
		box.addView(tvIc);

		TextView tvLb = new TextView(this);
		tvLb.setText(label);
		tvLb.setTextColor(Color.WHITE);
		tvLb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		tvLb.setShadowLayer(3f, 0f, 1f, Color.BLACK);
		box.addView(tvLb);
		return box;
	}

	private TextView buildHelperChip(String txt, float d) {
		TextView tv = new TextView(this);
		tv.setText(txt);
		tv.setTextColor(Color.WHITE);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tv.setTypeface(FontHelper.getBold(this));
		tv.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.rightMargin = (int) (8 * d);
		tv.setLayoutParams(lp);
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#181C26"));
		bg.setCornerRadius(8 * d);
		tv.setBackground(bg);
		return tv;
	}

	private void openPreviewStep() {
		releasePlayers();
		previewMediaHolder.removeAllViews();
		overlayStage.removeAllViews();
		trimPanel.setVisibility(View.GONE);
		stepGallery.setVisibility(View.GONE);
		stepCompose.setVisibility(View.GONE);
		stepPreview.setVisibility(View.VISIBLE);

		if ("video".equals(pendingPostMediaType) && pendingPostMediaUri != null) {
			btnToolTrim.setVisibility(View.VISIBLE);
			btnToolCrop.setVisibility(View.GONE);
			final com.google.android.exoplayer2.ui.AspectRatioFrameLayout aspectFrame =
				new com.google.android.exoplayer2.ui.AspectRatioFrameLayout(this);
			aspectFrame.setResizeMode(com.google.android.exoplayer2.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT);
			TextureView tex = new TextureView(this);
			aspectFrame.addView(tex, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			previewMediaHolder.addView(aspectFrame, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
			previewPlayer = new ExoPlayer.Builder(this).build();
			previewPlayer.setRepeatMode(Player.REPEAT_MODE_ONE);
			previewPlayer.addListener(new Player.Listener() {
				@Override public void onVideoSizeChanged(com.google.android.exoplayer2.video.VideoSize vs) {
					if (vs.width > 0 && vs.height > 0) {
						aspectFrame.setAspectRatio((float) vs.width / (float) vs.height);
					}
				}
			});
			previewPlayer.setVideoTextureView(tex);
			previewPlayer.setMediaItem(MediaItem.fromUri(pendingPostMediaUri));
			previewPlayer.prepare();
			previewPlayer.setVolume(pendingUploadSoundUrl.isEmpty() ? 1f : 0f);
			previewPlayer.play();

			videoTotalDurMs[0] = MediaEditHelper.getVideoDurationMs(this, pendingPostMediaUri);
			trimStartMs[0] = 0L;
			trimEndMs[0] = videoTotalDurMs[0];
			tvTrimInfo.setText("Potong Durasi: 00:00 - " + formatTrimTime(videoTotalDurMs[0]));
			tvTrimDurBadge.setText(Math.max(1L, videoTotalDurMs[0] / 1000L) + "s");
			sbTrimStart.setProgress(0);
			sbTrimEnd.setProgress(1000);
			trimThumbStrip.removeAllViews();
			MediaEditHelper.extractVideoThumbnails(this, pendingPostMediaUri, 7, new MediaEditHelper.ThumbnailsCallback() {
				@Override public void onThumbnailsReady(ArrayList<Bitmap> frames) {
					if (isFinishing() || isDestroyed() || frames == null) return;
					trimThumbStrip.removeAllViews();
					for (Bitmap bmp : frames) {
						ImageView iv = new ImageView(FliixUploadActivity.this);
						iv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
						iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
						iv.setImageBitmap(bmp);
						trimThumbStrip.addView(iv);
					}
				}
			});
		} else if (!pendingPostImageUris.isEmpty()) {
			btnToolTrim.setVisibility(View.GONE);
			btnToolCrop.setVisibility(View.VISIBLE);
			imagePreviewRv = new RecyclerView(this);
			imagePreviewRv.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
			new PagerSnapHelper().attachToRecyclerView(imagePreviewRv);
			imagePreviewRv.addOnScrollListener(new RecyclerView.OnScrollListener() {
				@Override public void onScrollStateChanged(@NonNull RecyclerView rv, int newState) {
					if (newState == RecyclerView.SCROLL_STATE_IDLE && rv.getLayoutManager() instanceof LinearLayoutManager) {
						int p = ((LinearLayoutManager) rv.getLayoutManager()).findFirstCompletelyVisibleItemPosition();
						if (p >= 0) currentImagePage[0] = p;
					}
				}
			});
			imagePreviewRv.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
				@NonNull @Override
				public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
					ImageView iv = new ImageView(parent.getContext());
					iv.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
					iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
					return new RecyclerView.ViewHolder(iv) {};
				}
				@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
					Glide.with(FliixUploadActivity.this).load(pendingPostImageUris.get(pos)).into((ImageView) h.itemView);
				}
				@Override public int getItemCount() { return pendingPostImageUris.size(); }
			});
			previewMediaHolder.addView(imagePreviewRv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		}
	}

	private void ensureMediaPermissionAndLoad() {
		ArrayList<String> req = new ArrayList<>();
		if (Build.VERSION.SDK_INT >= 33) {
			if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) req.add(Manifest.permission.READ_MEDIA_IMAGES);
			if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED) req.add(Manifest.permission.READ_MEDIA_VIDEO);
		} else {
			if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) req.add(Manifest.permission.READ_EXTERNAL_STORAGE);
		}
		if (!req.isEmpty()) {
			ActivityCompat.requestPermissions(this, req.toArray(new String[0]), REQ_PERM_MEDIA);
		} else {
			loadDeviceGallery();
		}
	}

	@Override
	public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
		super.onRequestPermissionsResult(requestCode, permissions, grantResults);
		if (requestCode == REQ_PERM_MEDIA) {
			loadDeviceGallery();
		}
	}

	private void loadDeviceGallery() {
		allMediaItems.clear();
		new Thread(new Runnable() {
			@Override public void run() {
				final ArrayList<GalleryItem> temp = new ArrayList<>();
				try {
					String[] vidCols = {MediaStore.Video.Media._ID, MediaStore.Video.Media.DURATION, MediaStore.Video.Media.DATE_ADDED};
					Cursor vc = getContentResolver().query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, vidCols, null, null, MediaStore.Video.Media.DATE_ADDED + " DESC");
					if (vc != null) {
						int idCol = vc.getColumnIndexOrThrow(MediaStore.Video.Media._ID);
						int durCol = vc.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION);
						int cnt = 0;
						while (vc.moveToNext() && cnt < 80) {
							long id = vc.getLong(idCol);
							long dur = vc.getLong(durCol);
							temp.add(new GalleryItem(ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id), true, dur));
							cnt++;
						}
						vc.close();
					}
				} catch (Exception ignored) {}
				try {
					String[] imgCols = {MediaStore.Images.Media._ID, MediaStore.Images.Media.DATE_ADDED};
					Cursor ic = getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, imgCols, null, null, MediaStore.Images.Media.DATE_ADDED + " DESC");
					if (ic != null) {
						int idCol = ic.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
						int cnt = 0;
						while (ic.moveToNext() && cnt < 100) {
							long id = ic.getLong(idCol);
							temp.add(new GalleryItem(ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id), false, 0L));
							cnt++;
						}
						ic.close();
					}
				} catch (Exception ignored) {}

				runOnUiThread(new Runnable() {
					@Override public void run() {
						if (isFinishing() || isDestroyed()) return;
						allMediaItems.clear();
						allMediaItems.addAll(temp);
						applyGalleryFilter();
					}
				});
			}
		}).start();
	}

	private void applyGalleryFilter() {
		filteredMediaItems.clear();
		for (GalleryItem g : allMediaItems) {
			if ("video".equals(currentGalleryFilter) && !g.isVideo) continue;
			if ("image".equals(currentGalleryFilter) && g.isVideo) continue;
			filteredMediaItems.add(g);
		}
		if (tvGalleryPermHint != null) {
			tvGalleryPermHint.setVisibility(filteredMediaItems.isEmpty() ? View.VISIBLE : View.GONE);
			tvGalleryPermHint.setText("Tidak ada media ditemukan");
		}
		if (rvGallery != null && rvGallery.getAdapter() != null) {
			rvGallery.getAdapter().notifyDataSetChanged();
		}
	}

	private void openMusicPickerSheet() {
		final float d = getResources().getDisplayMetrics().density;
		final BottomSheetDialog mdlg = new BottomSheetDialog(this);
		mdlg.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override public void onShow(DialogInterface dialog) {
				View s = mdlg.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (s != null) s.setBackgroundColor(Color.TRANSPARENT);
			}
		});
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (20 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111318"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Pilih Musik");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvTitle.setPadding(0, 0, 0, (int) (10 * d));
		root.addView(tvTitle);

		final ArrayList<String[]> sounds = new ArrayList<>();
		final java.util.HashSet<String> seenUrls = new java.util.HashSet<>();
		final int[] playingIdx = new int[]{-1};
		final RecyclerView rv = new RecyclerView(this);
		rv.setLayoutManager(new LinearLayoutManager(this));
		rv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (320 * d)));
		rv.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@NonNull @Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				LinearLayout row = new LinearLayout(parent.getContext());
				row.setOrientation(LinearLayout.HORIZONTAL);
				row.setGravity(Gravity.CENTER_VERTICAL);
				row.setPadding(0, (int) (10 * d), 0, (int) (10 * d));
				ImageView iv = new ImageView(parent.getContext());
				iv.setId(android.R.id.icon);
				iv.setLayoutParams(new LinearLayout.LayoutParams((int) (44 * d), (int) (44 * d)));
				iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
				row.addView(iv);
				TextView tv = new TextView(parent.getContext());
				tv.setId(android.R.id.text1);
				tv.setTextColor(Color.WHITE);
				tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
				tv.setMaxLines(1);
				tv.setEllipsize(TextUtils.TruncateAt.END);
				LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
				tLp.leftMargin = (int) (12 * d);
				tv.setLayoutParams(tLp);
				row.addView(tv);
				TextView btnPrev = new TextView(parent.getContext());
				btnPrev.setId(android.R.id.button1);
				btnPrev.setTextColor(Color.parseColor("#38BDF8"));
				btnPrev.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
				btnPrev.setPadding((int) (12 * d), (int) (6 * d), (int) (10 * d), (int) (6 * d));
				row.addView(btnPrev);
				return new RecyclerView.ViewHolder(row) {};
			}
			@Override public void onBindViewHolder(@NonNull final RecyclerView.ViewHolder h, int pos) {
				final String[] item = sounds.get(pos);
				TextView tv = h.itemView.findViewById(android.R.id.text1);
				ImageView iv = h.itemView.findViewById(android.R.id.icon);
				TextView btnPrev = h.itemView.findViewById(android.R.id.button1);
				tv.setText(item[1]);
				btnPrev.setText(playingIdx[0] == pos ? "⏸" : "▶");
				if (!item[2].isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(FliixUploadActivity.this, item[2], iv, R.drawable.ic_profile);
				else iv.setImageResource(R.drawable.ic_play);
				btnPrev.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						int p = h.getAdapterPosition();
						if (p < 0 || p >= sounds.size()) return;
						if (musicSheetPlayer != null) {
							try { musicSheetPlayer.stop(); musicSheetPlayer.release(); } catch (Exception ignored) {}
							musicSheetPlayer = null;
						}
						if (playingIdx[0] == p) {
							playingIdx[0] = -1;
						} else {
							playingIdx[0] = p;
							musicSheetPlayer = new ExoPlayer.Builder(FliixUploadActivity.this).build();
							musicSheetPlayer.setMediaItem(MediaItem.fromUri(item[0]));
							musicSheetPlayer.prepare();
							musicSheetPlayer.play();
						}
						if (rv.getAdapter() != null) rv.getAdapter().notifyDataSetChanged();
					}
				});
				h.itemView.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						pendingUploadSoundUrl = item[0];
						pendingUploadSoundTitle = item[1];
						pendingUploadSoundAvatar = item[2];
						btnPickPostMusic.setText("♪  " + pendingUploadSoundTitle);
						btnClearMusic.setVisibility(View.VISIBLE);
						if (previewPlayer != null) { try { previewPlayer.setVolume(0f); } catch (Exception ignored) {} }
						if (previewSoundPlayer != null) { try { previewSoundPlayer.stop(); previewSoundPlayer.release(); } catch (Exception ignored) {} }
						previewSoundPlayer = new ExoPlayer.Builder(FliixUploadActivity.this).build();
						previewSoundPlayer.setRepeatMode(Player.REPEAT_MODE_ONE);
						previewSoundPlayer.setMediaItem(MediaItem.fromUri(pendingUploadSoundUrl));
						previewSoundPlayer.prepare();
						previewSoundPlayer.play();
						mdlg.dismiss();
					}
				});
			}
			@Override public int getItemCount() { return sounds.size(); }
		});
		mdlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
			@Override public void onDismiss(DialogInterface dialog) {
				if (musicSheetPlayer != null) {
					try { musicSheetPlayer.stop(); musicSheetPlayer.release(); } catch (Exception ignored) {}
					musicSheetPlayer = null;
				}
			}
		});
		root.addView(rv);
		mdlg.setContentView(root);
		mdlg.show();

		FeedStorageConfig.fetchPostsFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
			@Override public void onSuccess(ArrayList<HashMap<String, Object>> posts) {
				if (isFinishing() || isDestroyed() || posts == null) return;
				for (HashMap<String, Object> p : posts) {
					String mt = p.get("media_type") != null ? p.get("media_type").toString() : "";
					if (!"video".equals(mt)) continue;
					String mu = p.get("media_url") != null ? p.get("media_url").toString().trim() : "";
					String an = p.get("author_name") != null ? p.get("author_name").toString().trim() : "Pengguna";
					String aa = p.get("author_avatar") != null ? p.get("author_avatar").toString().trim() : "";
					String cap = p.get("caption") != null ? p.get("caption").toString() : "";
					String soundUrl = mu;
					String soundTitle = "Suara asli - " + an;
					int sIdx = cap.indexOf("[SOUND:");
					if (sIdx >= 0) {
						int eIdx = cap.indexOf("]", sIdx);
						if (eIdx > sIdx + 7) {
							String[] parts = cap.substring(sIdx + 7, eIdx).split("\\|", -1);
							if (parts.length > 0 && !parts[0].trim().isEmpty()) soundUrl = parts[0].trim();
							if (parts.length > 1 && !parts[1].trim().isEmpty()) soundTitle = parts[1].trim();
						}
					}
					if (!soundUrl.isEmpty() && seenUrls.add(soundUrl)) {
						sounds.add(new String[]{soundUrl, soundTitle, aa});
					}
				}
				if (rv.getAdapter() != null) rv.getAdapter().notifyDataSetChanged();
			}
			@Override public void onError(String message) {}
		});

		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("sounds").limitToFirst(50)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snapshot) {
					for (DataSnapshot ch : snapshot.getChildren()) {
						String url = ch.child("url").getValue() != null ? ch.child("url").getValue().toString().trim() : "";
						String title = ch.child("title").getValue() != null ? ch.child("title").getValue().toString().trim() : "Musik";
						String av = ch.child("avatar").getValue() != null ? ch.child("avatar").getValue().toString().trim() : "";
						if (!url.isEmpty() && seenUrls.add(url)) sounds.add(new String[]{url, title, av});
					}
					if (rv.getAdapter() != null) rv.getAdapter().notifyDataSetChanged();
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private void showAddOverlayTextDialog(final TextView existingView) {
		final float d = getResources().getDisplayMetrics().density;
		final int[] colors = new int[]{
			Color.WHITE, Color.BLACK, Color.parseColor("#FE2C55"),
			Color.parseColor("#38BDF8"), Color.parseColor("#FBBF24"), Color.parseColor("#22C55E")
		};
		final int[] selColor = new int[]{existingView != null ? existingView.getCurrentTextColor() : Color.WHITE};
		final boolean[] useBg = new boolean[]{existingView != null && existingView.getBackground() != null};

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (16 * d), (int) (18 * d), (int) (12 * d));
		root.setBackgroundColor(Color.parseColor("#111622"));

		final EditText et = new EditText(this);
		et.setHint("Tulis teks...");
		et.setHintTextColor(Color.parseColor("#64748B"));
		et.setTextColor(selColor[0]);
		et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		et.setTypeface(null, Typeface.BOLD);
		if (existingView != null) et.setText(existingView.getText());
		root.addView(et);

		LinearLayout colorRow = new LinearLayout(this);
		colorRow.setOrientation(LinearLayout.HORIZONTAL);
		colorRow.setPadding(0, (int) (12 * d), 0, (int) (8 * d));
		for (final int col : colors) {
			View dot = new View(this);
			LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d));
			dlp.rightMargin = (int) (10 * d);
			dot.setLayoutParams(dlp);
			GradientDrawable dbg = new GradientDrawable();
			dbg.setShape(GradientDrawable.OVAL);
			dbg.setColor(col);
			dbg.setStroke(2, Color.parseColor("#80FFFFFF"));
			dot.setBackground(dbg);
			dot.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) { selColor[0] = col; et.setTextColor(col); }
			});
			colorRow.addView(dot);
		}
		final TextView tvBgToggle = new TextView(this);
		tvBgToggle.setText(useBg[0] ? "Latar: ON" : "Latar: OFF");
		tvBgToggle.setTextColor(Color.WHITE);
		tvBgToggle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvBgToggle.setPadding((int) (10 * d), (int) (5 * d), (int) (10 * d), (int) (5 * d));
		GradientDrawable tbBg = new GradientDrawable();
		tbBg.setColor(Color.parseColor("#1F2937"));
		tbBg.setCornerRadius(100 * d);
		tvBgToggle.setBackground(tbBg);
		tvBgToggle.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				useBg[0] = !useBg[0];
				tvBgToggle.setText(useBg[0] ? "Latar: ON" : "Latar: OFF");
			}
		});
		colorRow.addView(tvBgToggle);
		root.addView(colorRow);

		android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this)
			.setTitle(existingView == null ? "Tambah Teks" : "Edit Teks")
			.setView(root)
			.setPositiveButton("Simpan", new DialogInterface.OnClickListener() {
				@Override public void onClick(DialogInterface dialog, int which) {
					String txt = et.getText() != null ? et.getText().toString().trim() : "";
					if (txt.isEmpty()) return;
					final TextView tv = existingView != null ? existingView : new TextView(FliixUploadActivity.this);
					tv.setText(txt);
					tv.setTextColor(selColor[0]);
					tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, existingView != null ? existingView.getTextSize() / d : 22f);
					tv.setTypeface(null, Typeface.BOLD);
					tv.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
					if (useBg[0]) {
						GradientDrawable bg = new GradientDrawable();
						bg.setColor(Color.parseColor("#AA000000"));
						bg.setCornerRadius(10 * d);
						tv.setBackground(bg);
					} else {
						tv.setBackground(null);
						tv.setShadowLayer(4f, 0f, 2f, Color.BLACK);
					}
					if (existingView == null) {
						FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
						overlayStage.addView(tv, lp);
						makeOverlayDraggable(tv, new Runnable() {
							@Override public void run() { showAddOverlayTextDialog(tv); }
						});
					}
				}
			})
			.setNegativeButton("Batal", null);
		if (existingView != null) {
			b.setNeutralButton("Hapus", new DialogInterface.OnClickListener() {
				@Override public void onClick(DialogInterface dialog, int which) { overlayStage.removeView(existingView); }
			});
		}
		b.show();
	}

	private void showAddOverlayStickerSheet() {
		final float d = getResources().getDisplayMetrics().density;
		final BottomSheetDialog sdlg = new BottomSheetDialog(this);
		sdlg.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override public void onShow(DialogInterface dialog) {
				View s = sdlg.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (s != null) s.setBackgroundColor(Color.TRANSPARENT);
			}
		});
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (22 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111318"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		TextView title = new TextView(this);
		title.setText("Pilih Stiker");
		title.setTextColor(Color.WHITE);
		title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		title.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		title.setPadding(0, 0, 0, (int) (12 * d));
		root.addView(title);

		final ArrayList<String> stickerUrls = new ArrayList<>();
		final RecyclerView rv = new RecyclerView(this);
		rv.setLayoutManager(new GridLayoutManager(this, 4));
		rv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (260 * d)));
		rv.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@NonNull @Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				ImageView iv = new ImageView(parent.getContext());
				iv.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (72 * d)));
				iv.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
				iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
				return new RecyclerView.ViewHolder(iv) {};
			}
			@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
				final String url = stickerUrls.get(pos);
				Glide.with(FliixUploadActivity.this).load(url).into((ImageView) h.itemView);
				h.itemView.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						sdlg.dismiss();
						final ImageView ivSt = new ImageView(FliixUploadActivity.this);
						ivSt.setTag("overlay_sticker:" + url);
						ivSt.setScaleType(ImageView.ScaleType.FIT_CENTER);
						int stSz = (int) (84 * d);
						overlayStage.addView(ivSt, new FrameLayout.LayoutParams(stSz, stSz, Gravity.CENTER));
						Glide.with(FliixUploadActivity.this).load(url).into(ivSt);
						makeOverlayDraggable(ivSt, new Runnable() {
							@Override public void run() {
								new android.app.AlertDialog.Builder(FliixUploadActivity.this)
									.setMessage("Hapus stiker ini?")
									.setPositiveButton("Hapus", new DialogInterface.OnClickListener() {
										@Override public void onClick(DialogInterface dialog, int which) { overlayStage.removeView(ivSt); }
									})
									.setNegativeButton("Batal", null)
									.show();
							}
						});
					}
				});
			}
			@Override public int getItemCount() { return stickerUrls.size(); }
		});
		root.addView(rv);
		sdlg.setContentView(root);
		sdlg.show();

		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("stickers").limitToFirst(80)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snapshot) {
					stickerUrls.clear();
					for (DataSnapshot ch : snapshot.getChildren()) {
						String url = "";
						if (ch.getValue() instanceof String) url = ch.getValue().toString().trim();
						else if (ch.child("url").getValue() != null) url = ch.child("url").getValue().toString().trim();
						else if (ch.child("imageUrl").getValue() != null) url = ch.child("imageUrl").getValue().toString().trim();
						else if (ch.child("stickerUrl").getValue() != null) url = ch.child("stickerUrl").getValue().toString().trim();
						if (!url.isEmpty()) stickerUrls.add(url);
					}
					if (rv.getAdapter() != null) rv.getAdapter().notifyDataSetChanged();
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private void makeOverlayDraggable(final View v, final Runnable onTap) {
		final float[] downRaw = new float[2];
		final float[] startPos = new float[2];
		final boolean[] moved = new boolean[]{false};
		final boolean[] scaling = new boolean[]{false};
		final ScaleGestureDetector scaleDetector = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
			@Override public boolean onScaleBegin(ScaleGestureDetector detector) {
				scaling[0] = true;
				moved[0] = true;
				return true;
			}
			@Override public boolean onScale(ScaleGestureDetector detector) {
				float next = Math.max(0.4f, Math.min(3.5f, v.getScaleX() * detector.getScaleFactor()));
				v.setScaleX(next);
				v.setScaleY(next);
				return true;
			}
		});
		v.setOnTouchListener(new View.OnTouchListener() {
			@Override public boolean onTouch(View view, MotionEvent event) {
				scaleDetector.onTouchEvent(event);
				switch (event.getActionMasked()) {
					case MotionEvent.ACTION_DOWN:
						downRaw[0] = event.getRawX();
						downRaw[1] = event.getRawY();
						startPos[0] = view.getX();
						startPos[1] = view.getY();
						moved[0] = false;
						scaling[0] = false;
						return true;
					case MotionEvent.ACTION_MOVE:
						if (event.getPointerCount() > 1 || scaling[0]) {
							moved[0] = true;
							return true;
						}
						float dx = event.getRawX() - downRaw[0];
						float dy = event.getRawY() - downRaw[1];
						if (Math.abs(dx) > 8f || Math.abs(dy) > 8f) moved[0] = true;
						view.setX(startPos[0] + dx);
						view.setY(startPos[1] + dy);
						return true;
					case MotionEvent.ACTION_UP:
						if (!moved[0] && !scaling[0] && onTap != null) onTap.run();
						scaling[0] = false;
						return true;
					case MotionEvent.ACTION_CANCEL:
						scaling[0] = false;
						return true;
				}
				return false;
			}
		});
	}

	private String encodeOverlaysTag(FrameLayout stage) {
		if (stage == null || stage.getChildCount() == 0) return "";
		int w = Math.max(1, stage.getWidth());
		int h = Math.max(1, stage.getHeight());
		float d = getResources().getDisplayMetrics().density;
		try {
			JSONArray arr = new JSONArray();
			for (int i = 0; i < stage.getChildCount(); i++) {
				View ch = stage.getChildAt(i);
				JSONObject o = new JSONObject();
				float xf = (ch.getX() + ch.getWidth() / 2f) / (float) w;
				float yf = (ch.getY() + ch.getHeight() / 2f) / (float) h;
				o.put("x", Math.round(xf * 1000f) / 1000.0);
				o.put("y", Math.round(yf * 1000f) / 1000.0);
				o.put("sc", Math.round(ch.getScaleX() * 100f) / 100.0);
				if (ch instanceof TextView) {
					TextView tv = (TextView) ch;
					o.put("type", "text");
					o.put("txt", tv.getText().toString());
					o.put("col", tv.getCurrentTextColor());
					o.put("bg", tv.getBackground() != null);
					o.put("sp", Math.round((tv.getTextSize() / d) * 10f) / 10.0);
					arr.put(o);
				} else if (ch instanceof ImageView && ch.getTag() != null && ch.getTag().toString().startsWith("overlay_sticker:")) {
					o.put("type", "sticker");
					o.put("url", ch.getTag().toString().substring("overlay_sticker:".length()));
					arr.put(o);
				}
			}
			if (arr.length() == 0) return "";
			return "[OVERLAYS:" + arr.toString() + "[/OVERLAYS]";
		} catch (Exception e) {
			return "";
		}
	}

	private void uploadPostImagesSequentially(final ArrayList<Uri> uris, final int idx, final ArrayList<String> outUrls, final Runnable onDone, final Runnable onFail) {
		if (idx >= uris.size()) {
			onDone.run();
			return;
		}
		Uri u = uris.get(idx);
		String mime = getContentResolver().getType(u);
		if (mime == null) mime = "image/jpeg";
		String ext = mime.contains("/") ? mime.substring(mime.indexOf('/') + 1) : "jpg";
		FeedStorageConfig.uploadMediaToR2(this, u, "posts", mime, ext, new FeedStorageConfig.R2UploadCallback() {
			@Override public void onSuccess(String publicUrl) {
				outUrls.add(publicUrl);
				uploadPostImagesSequentially(uris, idx + 1, outUrls, onDone, onFail);
			}
			@Override public void onError(String message) {
				DongflixToast.show(FliixUploadActivity.this, message);
				onFail.run();
			}
		});
	}

	private String formatTrimTime(long ms) {
		long totalSec = Math.max(0L, ms / 1000L);
		return String.format(Locale.US, "%02d:%02d", totalSec / 60L, totalSec % 60L);
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (requestCode == REQ_PICK_MULTI_IMAGES && resultCode == RESULT_OK && data != null) {
			pendingPostImageUris.clear();
			if (data.getClipData() != null) {
				ClipData clip = data.getClipData();
				int count = Math.min(5, clip.getItemCount());
				for (int i = 0; i < count; i++) {
					Uri u = clip.getItemAt(i).getUri();
					if (u != null) pendingPostImageUris.add(u);
				}
			} else if (data.getData() != null) {
				pendingPostImageUris.add(data.getData());
			}
			if (!pendingPostImageUris.isEmpty()) {
				pendingPostMediaType = "image";
				pendingPostMediaUri = pendingPostImageUris.get(0);
				openPreviewStep();
			}
		}
	}

	private void releasePlayers() {
		if (previewPlayer != null) {
			try { previewPlayer.setPlayWhenReady(false); previewPlayer.stop(); previewPlayer.release(); } catch (Exception ignored) {}
			previewPlayer = null;
		}
		if (previewSoundPlayer != null) {
			try { previewSoundPlayer.setPlayWhenReady(false); previewSoundPlayer.stop(); previewSoundPlayer.release(); } catch (Exception ignored) {}
			previewSoundPlayer = null;
		}
		if (musicSheetPlayer != null) {
			try { musicSheetPlayer.setPlayWhenReady(false); musicSheetPlayer.stop(); musicSheetPlayer.release(); } catch (Exception ignored) {}
			musicSheetPlayer = null;
		}
	}

	@Override
	protected void onResume() {
		super.onResume();
		DongflixPlayerManager.getInstance().setMiniPlayerTabHidden(this, true);
	}

	@Override
	protected void onPause() {
		super.onPause();
		if (previewPlayer != null) { try { previewPlayer.pause(); } catch (Exception ignored) {} }
		if (previewSoundPlayer != null) { try { previewSoundPlayer.pause(); } catch (Exception ignored) {} }
	}

	@Override
	protected void onDestroy() {
		super.onDestroy();
		releasePlayers();
	}
}
