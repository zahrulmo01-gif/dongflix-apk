package com.dongflix;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

public class StoryUploadActivity extends AppCompatActivity {

	public static boolean needsStoryRefresh = false;

	private static final int REQ_STORY_IMAGE = 8301;
	private static final int REQ_STORY_VIDEO = 8302;

	private final String[] swatches = new String[]{
		"#4F18D8", "#2563EB", "#059669", "#DC2626", "#EA580C", "#C026D3", "#334155"
	};
	private int selectedBgIdx = 0;
	private final float[] textSizes = new float[]{24f, 30f, 19f};
	private int selectedSizeIdx = 0;

	private String mediaType = "text"; // "text" | "image" | "video"
	private Uri mediaUri = null;
	private String selectedSoundUrl = "";
	private String selectedSoundTitle = "";
	private String selectedSoundAvatar = "";

	private FrameLayout bgRoot;
	private FrameLayout mediaPreviewBox;
	private EditText etStoryText;
	private LinearLayout swatchRow;
	private TextView tvMusicPill;
	private TextView btnSend;

	private com.google.android.exoplayer2.ExoPlayer videoPreviewPlayer;
	private com.google.android.exoplayer2.ExoPlayer soundPreviewPlayer;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
		if (fu == null) {
			DongflixToast.show(this, "Silakan login terlebih dahulu untuk membuat story");
			finish();
			return;
		}
		getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().setStatusBarColor(Color.parseColor("#0B0C10"));
			getWindow().setNavigationBarColor(Color.parseColor("#0B0C10"));
		}
		buildUi();
	}

	@Override
	protected void onDestroy() {
		releasePlayers();
		super.onDestroy();
	}

	private void releasePlayers() {
		if (videoPreviewPlayer != null) {
			try { videoPreviewPlayer.stop(); videoPreviewPlayer.release(); } catch (Exception ignored) {}
			videoPreviewPlayer = null;
		}
		if (soundPreviewPlayer != null) {
			try { soundPreviewPlayer.stop(); soundPreviewPlayer.release(); } catch (Exception ignored) {}
			soundPreviewPlayer = null;
		}
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
		Uri picked = data.getData();
		if (requestCode == REQ_STORY_IMAGE) {
			mediaType = "image";
			mediaUri = picked;
			renderPreviewState();
		} else if (requestCode == REQ_STORY_VIDEO) {
			long dur = VideoCompressor.getDurationMs(this, picked);
			if (dur > 15999L) {
				DongflixToast.show(this, "Video story maksimal 15 detik!");
				return;
			}
			mediaType = "video";
			mediaUri = picked;
			renderPreviewState();
		}
	}

	private void buildUi() {
		final float d = getResources().getDisplayMetrics().density;
		bgRoot = new FrameLayout(this);
		bgRoot.setBackgroundColor(Color.parseColor(swatches[selectedBgIdx]));

		mediaPreviewBox = new FrameLayout(this);
		bgRoot.addView(mediaPreviewBox, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		etStoryText = new EditText(this);
		etStoryText.setHint("Tulis story untuk semua pengguna...");
		etStoryText.setHintTextColor(Color.parseColor("#B3FFFFFF"));
		etStoryText.setTextColor(Color.WHITE);
		etStoryText.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizes[selectedSizeIdx]);
		etStoryText.setTypeface(null, Typeface.BOLD);
		etStoryText.setGravity(Gravity.CENTER);
		etStoryText.setBackground(null);
		etStoryText.setPadding((int) (28 * d), (int) (90 * d), (int) (28 * d), (int) (130 * d));
		bgRoot.addView(etStoryText, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		// Top bar: [✕]   [♪ Musik] [Foto] [Video] [Aa] [Warna]
		LinearLayout topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.HORIZONTAL);
		topBar.setGravity(Gravity.CENTER_VERTICAL);
		topBar.setPadding((int) (12 * d), (int) (14 * d), (int) (12 * d), (int) (10 * d));

		TextView tvClose = new TextView(this);
		tvClose.setText("✕");
		tvClose.setTextColor(Color.WHITE);
		tvClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tvClose.setGravity(Gravity.CENTER);
		GradientDrawable cBg = new GradientDrawable();
		cBg.setShape(GradientDrawable.OVAL);
		cBg.setColor(Color.parseColor("#4D000000"));
		tvClose.setBackground(cBg);
		tvClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finish(); }
		});
		topBar.addView(tvClose, new LinearLayout.LayoutParams((int) (38 * d), (int) (38 * d)));

		View sp = new View(this);
		topBar.addView(sp, new LinearLayout.LayoutParams(0, 1, 1f));

		tvMusicPill = new TextView(this);
		tvMusicPill.setText("♪ Musik");
		tvMusicPill.setTextColor(Color.WHITE);
		tvMusicPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvMusicPill.setTypeface(null, Typeface.BOLD);
		tvMusicPill.setMaxLines(1);
		tvMusicPill.setEllipsize(TextUtils.TruncateAt.END);
		tvMusicPill.setPadding((int) (12 * d), (int) (7 * d), (int) (12 * d), (int) (7 * d));
		GradientDrawable mpBg = new GradientDrawable();
		mpBg.setColor(Color.parseColor("#66000000"));
		mpBg.setCornerRadius(100 * d);
		tvMusicPill.setBackground(mpBg);
		tvMusicPill.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { openMusicPickerSheet(); }
		});
		LinearLayout.LayoutParams mpLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		mpLp.rightMargin = (int) (6 * d);
		topBar.addView(tvMusicPill, mpLp);

		String[] tools = new String[]{"Foto", "Video", "Aa"};
		for (int i = 0; i < tools.length; i++) {
			final int idx = i;
			TextView btn = new TextView(this);
			btn.setText(tools[i]);
			btn.setTextColor(Color.WHITE);
			btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			btn.setPadding((int) (11 * d), (int) (7 * d), (int) (11 * d), (int) (7 * d));
			GradientDrawable tbBg = new GradientDrawable();
			tbBg.setColor(Color.parseColor("#66000000"));
			tbBg.setCornerRadius(100 * d);
			btn.setBackground(tbBg);
			LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			lp.rightMargin = (int) (6 * d);
			btn.setLayoutParams(lp);
			btn.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					if (idx == 0) {
						Intent p = new Intent(Intent.ACTION_GET_CONTENT);
						p.setType("image/*");
						startActivityForResult(Intent.createChooser(p, "Pilih Foto Story"), REQ_STORY_IMAGE);
					} else if (idx == 1) {
						Intent p = new Intent(Intent.ACTION_GET_CONTENT);
						p.setType("video/*");
						startActivityForResult(Intent.createChooser(p, "Pilih Video Story (Maks 15 dtk)"), REQ_STORY_VIDEO);
					} else {
						selectedSizeIdx = (selectedSizeIdx + 1) % textSizes.length;
						etStoryText.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizes[selectedSizeIdx]);
					}
				}
			});
			topBar.addView(btn);
		}
		bgRoot.addView(topBar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

		// Bottom bar: swatches + Send
		LinearLayout bottomWrap = new LinearLayout(this);
		bottomWrap.setOrientation(LinearLayout.VERTICAL);
		bottomWrap.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (18 * d));
		bottomWrap.setBackground(new GradientDrawable(
			GradientDrawable.Orientation.BOTTOM_TOP,
			new int[]{Color.parseColor("#80000000"), Color.TRANSPARENT}
		));

		swatchRow = new LinearLayout(this);
		swatchRow.setOrientation(LinearLayout.HORIZONTAL);
		swatchRow.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		srLp.bottomMargin = (int) (12 * d);
		swatchRow.setLayoutParams(srLp);
		for (int i = 0; i < swatches.length; i++) {
			final int idx = i;
			View dot = new View(this);
			int sz = (int) (26 * d);
			LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(sz, sz);
			dlp.leftMargin = (int) (6 * d);
			dlp.rightMargin = (int) (6 * d);
			dot.setLayoutParams(dlp);
			GradientDrawable dbg = new GradientDrawable();
			dbg.setShape(GradientDrawable.OVAL);
			dbg.setColor(Color.parseColor(swatches[i]));
			dbg.setStroke((int) (2 * d), Color.WHITE);
			dot.setBackground(dbg);
			dot.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					selectedBgIdx = idx;
					if ("text".equals(mediaType)) bgRoot.setBackgroundColor(Color.parseColor(swatches[idx]));
				}
			});
			swatchRow.addView(dot);
		}
		bottomWrap.addView(swatchRow);

		LinearLayout actionRow = new LinearLayout(this);
		actionRow.setOrientation(LinearLayout.HORIZONTAL);
		actionRow.setGravity(Gravity.CENTER_VERTICAL);

		TextView tvResetMedia = new TextView(this);
		tvResetMedia.setText("Mode Teks");
		tvResetMedia.setTextColor(Color.WHITE);
		tvResetMedia.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvResetMedia.setPadding((int) (12 * d), (int) (8 * d), (int) (12 * d), (int) (8 * d));
		GradientDrawable rmBg = new GradientDrawable();
		rmBg.setColor(Color.parseColor("#4D000000"));
		rmBg.setCornerRadius(100 * d);
		tvResetMedia.setBackground(rmBg);
		tvResetMedia.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				mediaType = "text";
				mediaUri = null;
				renderPreviewState();
			}
		});
		actionRow.addView(tvResetMedia);

		View sp2 = new View(this);
		actionRow.addView(sp2, new LinearLayout.LayoutParams(0, 1, 1f));

		btnSend = new TextView(this);
		btnSend.setText("Bagikan Story");
		btnSend.setTextColor(Color.WHITE);
		btnSend.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnSend.setTypeface(null, Typeface.BOLD);
		btnSend.setPadding((int) (18 * d), (int) (11 * d), (int) (18 * d), (int) (11 * d));
		GradientDrawable sBg = new GradientDrawable();
		sBg.setColor(Color.parseColor("#FE2C55"));
		sBg.setCornerRadius(100 * d);
		btnSend.setBackground(sBg);
		btnSend.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { uploadStory(); }
		});
		actionRow.addView(btnSend);
		bottomWrap.addView(actionRow);

		bgRoot.addView(bottomWrap, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
		setContentView(bgRoot);
	}

	private void renderPreviewState() {
		releasePlayers();
		mediaPreviewBox.removeAllViews();
		if ("text".equals(mediaType)) {
			bgRoot.setBackgroundColor(Color.parseColor(swatches[selectedBgIdx]));
			swatchRow.setVisibility(View.VISIBLE);
			etStoryText.setHint("Tulis story untuk semua pengguna...");
			etStoryText.setGravity(Gravity.CENTER);
		} else if ("image".equals(mediaType) && mediaUri != null) {
			bgRoot.setBackgroundColor(Color.BLACK);
			swatchRow.setVisibility(View.GONE);
			etStoryText.setHint("Tulis keterangan...");
			etStoryText.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
			ImageView iv = new ImageView(this);
			iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
			Glide.with(this).load(mediaUri).into(iv);
			mediaPreviewBox.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		} else if ("video".equals(mediaType) && mediaUri != null) {
			bgRoot.setBackgroundColor(Color.BLACK);
			swatchRow.setVisibility(View.GONE);
			etStoryText.setHint("Tulis keterangan...");
			etStoryText.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
			com.google.android.exoplayer2.ExoPlayer ep = new com.google.android.exoplayer2.ExoPlayer.Builder(this).build();
			ep.setRepeatMode(com.google.android.exoplayer2.Player.REPEAT_MODE_ONE);
			if (!selectedSoundUrl.isEmpty()) ep.setVolume(0f);
			ep.setMediaItem(com.google.android.exoplayer2.MediaItem.fromUri(mediaUri));
			ep.prepare();
			ep.play();
			videoPreviewPlayer = ep;

			final com.google.android.exoplayer2.ui.AspectRatioFrameLayout af =
				new com.google.android.exoplayer2.ui.AspectRatioFrameLayout(this);
			af.setResizeMode(com.google.android.exoplayer2.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT);
			android.view.TextureView tv = new android.view.TextureView(this);
			af.addView(tv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			ep.setVideoTextureView(tv);
			ep.addListener(new com.google.android.exoplayer2.Player.Listener() {
				@Override public void onVideoSizeChanged(com.google.android.exoplayer2.video.VideoSize vs) {
					if (vs.width > 0 && vs.height > 0) af.setAspectRatio((float) vs.width / (float) vs.height);
				}
			});
			mediaPreviewBox.addView(af, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
		}
		if (!selectedSoundUrl.isEmpty()) {
			com.google.android.exoplayer2.ExoPlayer sep = new com.google.android.exoplayer2.ExoPlayer.Builder(this)
				.setMediaSourceFactory(FeedVideoCache.getMediaSourceFactory(this))
				.build();
			sep.setRepeatMode(com.google.android.exoplayer2.Player.REPEAT_MODE_ONE);
			sep.setMediaItem(com.google.android.exoplayer2.MediaItem.fromUri(selectedSoundUrl));
			sep.prepare();
			sep.play();
			soundPreviewPlayer = sep;
		}
	}

	private void openMusicPickerSheet() {
		final float d = getResources().getDisplayMetrics().density;
		final com.google.android.material.bottomsheet.BottomSheetDialog dlg = new com.google.android.material.bottomsheet.BottomSheetDialog(this);
		dlg.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
			@Override public void onShow(android.content.DialogInterface dialog) {
				View s = dlg.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (s != null) s.setBackgroundColor(Color.TRANSPARENT);
			}
		});
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (20 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111622"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		TextView tvT = new TextView(this);
		tvT.setText("Pilih Musik dari Video Fliix");
		tvT.setTextColor(Color.WHITE);
		tvT.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvT.setTypeface(null, Typeface.BOLD);
		tvT.setPadding(0, 0, 0, (int) (10 * d));
		root.addView(tvT);

		if (!selectedSoundUrl.isEmpty()) {
			TextView tvClear = new TextView(this);
			tvClear.setText("✕ Hapus musik terpilih");
			tvClear.setTextColor(Color.parseColor("#FB7185"));
			tvClear.setPadding(0, (int) (4 * d), 0, (int) (10 * d));
			tvClear.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					selectedSoundUrl = "";
					selectedSoundTitle = "";
					selectedSoundAvatar = "";
					tvMusicPill.setText("♪ Musik");
					renderPreviewState();
					dlg.dismiss();
				}
			});
			root.addView(tvClear);
		}

		final RecyclerView rv = new RecyclerView(this);
		rv.setLayoutManager(new LinearLayoutManager(this));
		root.addView(rv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (320 * d)));

		FeedStorageConfig.fetchPostsFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
			@Override public void onSuccess(ArrayList<HashMap<String, Object>> posts) {
				final ArrayList<String[]> sounds = new ArrayList<>();
				if (posts != null) {
					for (HashMap<String, Object> p : posts) {
						if (!"video".equals(p.get("media_type"))) continue;
						String mUrl = p.get("media_url") != null ? p.get("media_url").toString() : "";
						String aName = p.get("author_name") != null ? p.get("author_name").toString() : "Pengguna";
						String aAv = p.get("author_avatar") != null ? p.get("author_avatar").toString() : "";
						String cap = p.get("caption") != null ? p.get("caption").toString() : "";
						String title = "Suara asli - " + aName;
						int si = cap.indexOf("[SOUND:");
						if (si >= 0) {
							int ei = cap.indexOf("]", si);
							if (ei > si) {
								String[] parts = cap.substring(si + 7, ei).split("\\|", -1);
								if (parts.length > 1 && !parts[1].trim().isEmpty()) title = parts[1].trim();
							}
						}
						if (!mUrl.isEmpty()) sounds.add(new String[]{mUrl, title, aAv});
					}
				}
				rv.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
					@NonNull @Override
					public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
						LinearLayout row = new LinearLayout(parent.getContext());
						row.setOrientation(LinearLayout.HORIZONTAL);
						row.setGravity(Gravity.CENTER_VERTICAL);
						row.setPadding(0, (int) (9 * d), 0, (int) (9 * d));
						ImageView iv = new ImageView(parent.getContext());
						iv.setId(android.R.id.icon);
						LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) (42 * d), (int) (42 * d));
						lp.rightMargin = (int) (12 * d);
						iv.setLayoutParams(lp);
						iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
						row.addView(iv);
						TextView tv = new TextView(parent.getContext());
						tv.setId(android.R.id.text1);
						tv.setTextColor(Color.WHITE);
						tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
						tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
						row.addView(tv);
						return new RecyclerView.ViewHolder(row) {};
					}
					@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
						final String[] s = sounds.get(pos);
						ImageView iv = h.itemView.findViewById(android.R.id.icon);
						TextView tv = h.itemView.findViewById(android.R.id.text1);
						tv.setText("♪  " + s[1]);
						if (!s[2].isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(StoryUploadActivity.this, s[2], iv, R.drawable.ic_profile);
						else iv.setImageResource(R.drawable.ic_profile);
						h.itemView.setOnClickListener(new View.OnClickListener() {
							@Override public void onClick(View v) {
								selectedSoundUrl = s[0];
								selectedSoundTitle = s[1];
								selectedSoundAvatar = s[2];
								tvMusicPill.setText("♪ " + selectedSoundTitle);
								renderPreviewState();
								dlg.dismiss();
							}
						});
					}
					@Override public int getItemCount() { return sounds.size(); }
				});
			}
			@Override public void onError(String message) {}
		});

		dlg.setContentView(root);
		dlg.show();
	}

	private void uploadStory() {
		FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
		if (fu == null || fu.getEmail() == null) return;
		final String email = fu.getEmail().trim().toLowerCase(Locale.US);
		final String name = fu.getDisplayName() != null && !fu.getDisplayName().isEmpty()
			? fu.getDisplayName() : (email.contains("@") ? email.substring(0, email.indexOf("@")) : email);
		final String avatar = fu.getPhotoUrl() != null ? fu.getPhotoUrl().toString() : "";

		String rawTxt = etStoryText.getText() != null ? etStoryText.getText().toString().trim() : "";
		if ("text".equals(mediaType) && rawTxt.isEmpty()) {
			DongflixToast.show(this, "Tulis teks story terlebih dahulu");
			return;
		}
		final String finalTxt = selectedSoundUrl.isEmpty() ? rawTxt
			: (rawTxt + "\n[SOUND:" + selectedSoundUrl + "|" + selectedSoundTitle.replace("|", " ").replace("]", "") + "|" + selectedSoundAvatar + "]").trim();

		btnSend.setEnabled(false);
		btnSend.setText("Mengunggah...");

		if ("text".equals(mediaType)) {
			FeedStorageConfig.createStoryInSupabase(email, name, avatar, "text", "", finalTxt, swatches[selectedBgIdx], "public",
				new FeedStorageConfig.SupabasePostCallback() {
					@Override public void onSuccess() {
						needsStoryRefresh = true;
						DongflixToast.show(StoryUploadActivity.this, "Story diterbitkan");
						finish();
					}
					@Override public void onError(String message) {
						btnSend.setEnabled(true);
						btnSend.setText("Bagikan Story");
						DongflixToast.show(StoryUploadActivity.this, message);
					}
				});
		} else {
			String mime = getContentResolver().getType(mediaUri);
			if (mime == null) mime = "video".equals(mediaType) ? "video/mp4" : "image/jpeg";
			String ext = "video".equals(mediaType) ? "mp4" : "jpg";
			FeedStorageConfig.uploadMediaToR2(this, mediaUri, "stories", mime, ext, new FeedStorageConfig.R2UploadCallback() {
				@Override public void onSuccess(String publicUrl) {
					FeedStorageConfig.createStoryInSupabase(email, name, avatar, mediaType, publicUrl, finalTxt, swatches[selectedBgIdx], "public",
						new FeedStorageConfig.SupabasePostCallback() {
							@Override public void onSuccess() {
								needsStoryRefresh = true;
								DongflixToast.show(StoryUploadActivity.this, "Story diterbitkan");
								finish();
							}
							@Override public void onError(String message) {
								btnSend.setEnabled(true);
								btnSend.setText("Bagikan Story");
								DongflixToast.show(StoryUploadActivity.this, message);
							}
						});
				}
				@Override public void onError(String message) {
					btnSend.setEnabled(true);
					btnSend.setText("Bagikan Story");
					DongflixToast.show(StoryUploadActivity.this, message);
				}
			});
		}
	}
}
