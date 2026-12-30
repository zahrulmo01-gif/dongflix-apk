package com.dongflix;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.ContentValues;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.style.ClickableSpan;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.google.android.exoplayer2.ExoPlayer;
import com.google.android.exoplayer2.MediaItem;
import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.ui.AspectRatioFrameLayout;
import com.google.android.exoplayer2.video.VideoSize;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FliixViewerActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";

	private FrameLayout rootPage;
	private ExoPlayer videoPlayer;
	private ExoPlayer soundPlayer;
	private final Handler uiHandler = new Handler(Looper.getMainLooper());
	private Runnable progressUpdater;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().setStatusBarColor(Color.BLACK);
			getWindow().setNavigationBarColor(Color.BLACK);
		}

		rootPage = new FrameLayout(this);
		rootPage.setBackgroundColor(Color.BLACK);
		setContentView(rootPage);

		String postJson = getIntent().getStringExtra("post_json");
		String postId = getIntent().getStringExtra("post_id");
		if (postJson != null && !postJson.trim().isEmpty()) {
			try {
				JSONObject o = new JSONObject(postJson);
				HashMap<String, Object> map = new HashMap<>();
				Iterator<String> keys = o.keys();
				while (keys.hasNext()) {
					String k = keys.next();
					map.put(k, o.opt(k));
				}
				renderPost(map);
				return;
			} catch (Exception ignored) {}
		}

		if (postId != null && !postId.trim().isEmpty()) {
			final ProgressBar pb = new ProgressBar(this);
			rootPage.addView(pb, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
			final String targetId = postId.trim();
			FeedStorageConfig.fetchPostsFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
				@Override public void onSuccess(ArrayList<HashMap<String, Object>> items) {
					if (isFinishing() || isDestroyed()) return;
					rootPage.removeAllViews();
					for (HashMap<String, Object> p : items) {
						String id = p.get("id") != null ? p.get("id").toString().trim() : "";
						if (id.equals(targetId)) {
							renderPost(p);
							return;
						}
					}
					DongflixToast.show(FliixViewerActivity.this, "Postingan tidak ditemukan");
					finish();
				}
				@Override public void onError(String message) {
					if (isFinishing() || isDestroyed()) return;
					DongflixToast.show(FliixViewerActivity.this, message);
					finish();
				}
			});
		} else {
			finish();
		}
	}

	private void renderPost(final HashMap<String, Object> post) {
		rootPage.removeAllViews();
		final float d = getResources().getDisplayMetrics().density;

		final String postId = safeStr(post, "id", "");
		final String authorEmail = safeStr(post, "author_email", "").trim().toLowerCase(Locale.US);
		final String authorName = safeStr(post, "author_name", "Pengguna");
		final String authorAvatar = safeStr(post, "author_avatar", "");
		final String mediaType = safeStr(post, "media_type", "video");
		final String mediaUrl = safeStr(post, "media_url", "");
		final String rawCaption = safeStr(post, "caption", "");
		final String caption = stripTags(rawCaption);
		final String[] postSound = parsePostSound(rawCaption);
		final String effSoundUrl = (postSound != null && !postSound[0].isEmpty()) ? postSound[0] : ("video".equals(mediaType) ? mediaUrl : "");
		final String effSoundTitle = (postSound != null && !postSound[1].isEmpty()) ? postSound[1] : ("Suara asli - " + authorName);
		final String effSoundAvatar = (postSound != null && !postSound[2].isEmpty()) ? postSound[2] : authorAvatar;
		final int[] likes = new int[]{(int) parseLongSafe(post.get("likes_count"))};
		final int[] views = new int[]{(int) parseLongSafe(post.get("views_count"))};
		final int[] commentsCnt = new int[]{(int) parseLongSafe(post.get("comments_count"))};

		final TextView[] tvMetaRef = new TextView[]{null};
		if (!postId.isEmpty()) {
			views[0] = views[0] + 1;
			post.put("views_count", views[0]);
			FeedStorageConfig.updatePostViewsInSupabase(postId, views[0]);
		}

		final SeekBar videoSeekBar = new SeekBar(this);
		videoSeekBar.setVisibility(View.GONE);

		if (postSound != null && !postSound[0].isEmpty()) {
			soundPlayer = new ExoPlayer.Builder(this)
				.setMediaSourceFactory(FeedVideoCache.getMediaSourceFactory(this))
				.setLoadControl(FeedVideoCache.createFastLoadControl())
				.build();
			soundPlayer.setRepeatMode(Player.REPEAT_MODE_ONE);
			soundPlayer.setMediaItem(MediaItem.fromUri(postSound[0]));
			soundPlayer.prepare();
			soundPlayer.play();
		}

		final ImageView ivDoubleTapHeart = new ImageView(this);
		ivDoubleTapHeart.setImageResource(R.drawable.ic_love_fill);
		ivDoubleTapHeart.setColorFilter(Color.parseColor("#FE2C55"), PorterDuff.Mode.SRC_IN);
		ivDoubleTapHeart.setAlpha(0f);
		ivDoubleTapHeart.setScaleX(0.4f);
		ivDoubleTapHeart.setScaleY(0.4f);

		if ("video".equals(mediaType) && !mediaUrl.isEmpty()) {
			ImageView ivAmbient = new ImageView(this);
			ivAmbient.setScaleType(ImageView.ScaleType.CENTER_CROP);
			ivAmbient.setAlpha(0.55f);
			rootPage.addView(ivAmbient, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			Glide.with(this).load(mediaUrl).override(24, 24).centerCrop().into(ivAmbient);

			final AspectRatioFrameLayout aspectFrame = new AspectRatioFrameLayout(this);
			aspectFrame.setResizeMode(AspectRatioFrameLayout.RESIZE_MODE_FIT);
			final TextureView tex = new TextureView(this);
			aspectFrame.addView(tex, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			final FrameLayout.LayoutParams afLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER);
			rootPage.addView(aspectFrame, afLp);

			videoPlayer = new ExoPlayer.Builder(this)
				.setMediaSourceFactory(FeedVideoCache.getMediaSourceFactory(this))
				.setLoadControl(FeedVideoCache.createFastLoadControl())
				.build();
			videoPlayer.setRepeatMode(Player.REPEAT_MODE_ONE);
			videoPlayer.setVolume(soundPlayer != null ? 0f : 1f);
			videoPlayer.setVideoTextureView(tex);
			videoPlayer.setMediaItem(MediaItem.fromUri(mediaUrl));
			videoPlayer.prepare();
			videoPlayer.play();

			final ImageView ivPauseCenter = new ImageView(this);
			ivPauseCenter.setImageResource(R.drawable.ic_play);
			ivPauseCenter.setColorFilter(Color.parseColor("#CCFFFFFF"), PorterDuff.Mode.SRC_IN);
			ivPauseCenter.setVisibility(View.GONE);
			rootPage.addView(ivPauseCenter, new FrameLayout.LayoutParams((int) (54 * d), (int) (54 * d), Gravity.CENTER));

			final ObjectAnimator[] pulseAnim = new ObjectAnimator[]{null};
			videoPlayer.addListener(new Player.Listener() {
				@Override public void onPositionDiscontinuity(Player.PositionInfo oldPosition, Player.PositionInfo newPosition, int reason) {
					if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION && !postId.isEmpty()) {
						views[0] = views[0] + 1;
						post.put("views_count", views[0]);
						if (tvMetaRef[0] != null) tvMetaRef[0].setText(views[0] + " tayangan");
						FeedStorageConfig.updatePostViewsInSupabase(postId, views[0]);
					}
				}
				@Override public void onVideoSizeChanged(VideoSize vs) {
					if (vs.width > 0 && vs.height > 0) {
						aspectFrame.setAspectRatio((float) vs.width / (float) vs.height);
						afLp.gravity = vs.height > vs.width ? (Gravity.TOP | Gravity.CENTER_HORIZONTAL) : Gravity.CENTER;
						aspectFrame.setLayoutParams(afLp);
					}
				}
				@Override public void onIsPlayingChanged(boolean isPlaying) {
					tex.setKeepScreenOn(isPlaying);
					boolean showPause = !isPlaying && !videoPlayer.getPlayWhenReady() && videoPlayer.getPlaybackState() != Player.STATE_BUFFERING;
					ivPauseCenter.setVisibility(showPause ? View.VISIBLE : View.GONE);
				}
				@Override public void onPlaybackStateChanged(int state) {
					if (state == Player.STATE_BUFFERING) {
						ivPauseCenter.setVisibility(View.GONE);
						if (pulseAnim[0] == null) {
							pulseAnim[0] = ObjectAnimator.ofFloat(videoSeekBar, "alpha", 1f, 0.25f, 1f);
							pulseAnim[0].setDuration(550L);
							pulseAnim[0].setRepeatCount(ValueAnimator.INFINITE);
							pulseAnim[0].start();
						}
					} else {
						if (pulseAnim[0] != null) {
							pulseAnim[0].cancel();
							pulseAnim[0] = null;
						}
						videoSeekBar.setAlpha(1f);
						boolean showPause = !videoPlayer.isPlaying() && !videoPlayer.getPlayWhenReady();
						ivPauseCenter.setVisibility(showPause ? View.VISIBLE : View.GONE);
					}
				}
			});

			final GestureDetector gd = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
				@Override public boolean onDown(MotionEvent e) { return true; }
				@Override public boolean onSingleTapConfirmed(MotionEvent e) {
					if (videoPlayer.isPlaying()) {
						videoPlayer.pause();
						if (soundPlayer != null) soundPlayer.pause();
					} else {
						videoPlayer.play();
						if (soundPlayer != null) soundPlayer.play();
					}
					return true;
				}
			});
			aspectFrame.setOnTouchListener(new View.OnTouchListener() {
				@Override public boolean onTouch(View v, MotionEvent event) { return gd.onTouchEvent(event); }
			});

			videoSeekBar.setVisibility(View.VISIBLE);
			videoSeekBar.getProgressDrawable().setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) videoSeekBar.setSplitTrack(false);
			videoSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
				@Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
					if (fromUser && videoPlayer != null) videoPlayer.seekTo(progress);
				}
				@Override public void onStartTrackingTouch(SeekBar sb) {}
				@Override public void onStopTrackingTouch(SeekBar sb) {}
			});
			progressUpdater = new Runnable() {
				@Override public void run() {
					if (isFinishing() || isDestroyed() || videoPlayer == null) return;
					long dur = videoPlayer.getDuration();
					long cur = videoPlayer.getCurrentPosition();
					if (dur > 0) {
						videoSeekBar.setMax((int) dur);
						videoSeekBar.setProgress((int) cur);
					}
					uiHandler.postDelayed(this, 300L);
				}
			};
			uiHandler.post(progressUpdater);
		} else {
			final ArrayList<String> imgUrls = new ArrayList<>();
			if (mediaUrl.trim().startsWith("[")) {
				try {
					JSONArray arr = new JSONArray(mediaUrl.trim());
					for (int i = 0; i < arr.length(); i++) {
						String u = arr.optString(i, "").trim();
						if (!u.isEmpty()) imgUrls.add(u);
					}
				} catch (Exception ignored) {}
			} else if (!mediaUrl.isEmpty()) {
				imgUrls.add(mediaUrl);
			}
			ViewPager2 vp = new ViewPager2(this);
			vp.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
				@NonNull @Override
				public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
					ImageView iv = new ImageView(parent.getContext());
					iv.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
					iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
					return new RecyclerView.ViewHolder(iv) {};
				}
				@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
					Glide.with(FliixViewerActivity.this).load(imgUrls.get(pos)).into((ImageView) h.itemView);
				}
				@Override public int getItemCount() { return imgUrls.size(); }
			});
			rootPage.addView(vp, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		}

		// Top bar: Back arrow only, positioned cleanly below status bar
		int statusH = 0;
		int rId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (rId > 0) statusH = getResources().getDimensionPixelSize(rId);
		FrameLayout topBar = new FrameLayout(this);
		topBar.setPadding((int) (14 * d), statusH + (int) (10 * d), (int) (14 * d), (int) (14 * d));
		topBar.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Color.parseColor("#99000000"), Color.TRANSPARENT}));
		ImageView ivBack = new ImageView(this);
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivBack.setPadding((int) (8 * d), (int) (8 * d), (int) (8 * d), (int) (8 * d));
		GradientDrawable bkBg = new GradientDrawable();
		bkBg.setShape(GradientDrawable.OVAL);
		bkBg.setColor(Color.parseColor("#66000000"));
		ivBack.setBackground(bkBg);
		ivBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finish(); }
		});
		topBar.addView(ivBack, new FrameLayout.LayoutParams((int) (40 * d), (int) (40 * d), Gravity.START | Gravity.CENTER_VERTICAL));
		rootPage.addView(topBar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

		// Bottom scrim
		View bottomScrim = new View(this);
		bottomScrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, new int[]{Color.parseColor("#CC000000"), Color.TRANSPARENT}));
		rootPage.addView(bottomScrim, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (240 * d), Gravity.BOTTOM));

		// Bottom-left info + caption + sound pill + seekbar
		LinearLayout bottomLeft = new LinearLayout(this);
		bottomLeft.setOrientation(LinearLayout.VERTICAL);
		bottomLeft.setPadding((int) (14 * d), 0, (int) (78 * d), (int) (22 * d));

		LinearLayout authorRow = new LinearLayout(this);
		authorRow.setOrientation(LinearLayout.HORIZONTAL);
		authorRow.setGravity(Gravity.CENTER_VERTICAL);
		ImageView ivAv = new ImageView(this);
		LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams((int) (38 * d), (int) (38 * d));
		avLp.rightMargin = (int) (10 * d);
		ivAv.setLayoutParams(avLp);
		if (!authorAvatar.isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(this, authorAvatar, ivAv, R.drawable.ic_profile);
		else ivAv.setImageResource(R.drawable.ic_profile);
		authorRow.addView(ivAv);

		LinearLayout nameCol = new LinearLayout(this);
		nameCol.setOrientation(LinearLayout.VERTICAL);
		TextView tvAuthor = new TextView(this);
		tvAuthor.setText(authorName);
		tvAuthor.setTextColor(Color.WHITE);
		tvAuthor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tvAuthor.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		nameCol.addView(tvAuthor);
		TextView tvMeta = new TextView(this);
		tvMeta.setText(views[0] + " tayangan");
		tvMetaRef[0] = tvMeta;
		tvMeta.setTextColor(Color.parseColor("#CBD5E1"));
		tvMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		nameCol.addView(tvMeta);
		authorRow.addView(nameCol);

		View.OnClickListener openProfile = new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (authorEmail.isEmpty()) return;
				Intent pi = new Intent(FliixViewerActivity.this, ProfileActivity.class);
				pi.putExtra("email", authorEmail);
				startActivity(pi);
			}
		};
		ivAv.setOnClickListener(openProfile);
		nameCol.setOnClickListener(openProfile);
		bottomLeft.addView(authorRow);

		if (!caption.isEmpty()) {
			final TextView tvCap = new TextView(this);
			tvCap.setTextColor(Color.parseColor("#F1F5F9"));
			tvCap.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
			tvCap.setMovementMethod(null);
			tvCap.setVerticalScrollBarEnabled(false);
			tvCap.setHorizontalScrollBarEnabled(false);
			tvCap.setHighlightColor(Color.TRANSPARENT);
			LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			cLp.topMargin = (int) (8 * d);
			tvCap.setLayoutParams(cLp);
			final boolean needsToggle = caption.length() > 70 || caption.contains("\n");
			final boolean[] expanded = new boolean[]{false};
			final Runnable[] renderRef = new Runnable[]{null};
			final Runnable renderCap = new Runnable() {
				@Override public void run() {
					if (!needsToggle) {
						tvCap.setMaxLines(3);
						tvCap.setText(buildRichCaption(caption, null, ""));
						return;
					}
					String suffix = expanded[0] ? "... lebih sedikit" : "... lebih banyak";
					String txt = expanded[0] ? (caption + " " + suffix) : (caption.replace('\n', ' ').substring(0, Math.min(68, caption.length())).trim() + suffix);
					tvCap.setMaxLines(expanded[0] ? 12 : 2);
					tvCap.setText(buildRichCaption(txt, new Runnable() {
						@Override public void run() {
							expanded[0] = !expanded[0];
							if (renderRef[0] != null) renderRef[0].run();
						}
					}, suffix));
				}
			};
			renderRef[0] = renderCap;
			renderCap.run();
			tvCap.setOnTouchListener(new View.OnTouchListener() {
				@Override public boolean onTouch(View v, MotionEvent event) {
					if (event.getActionMasked() == MotionEvent.ACTION_UP) {
						CharSequence cs = tvCap.getText();
						if (cs instanceof Spanned && tvCap.getLayout() != null) {
							int x = (int) event.getX() - tvCap.getTotalPaddingLeft() + tvCap.getScrollX();
							int y = (int) event.getY() - tvCap.getTotalPaddingTop() + tvCap.getScrollY();
							int line = tvCap.getLayout().getLineForVertical(y);
							int off = tvCap.getLayout().getOffsetForHorizontal(line, x);
							ClickableSpan[] spans = ((Spanned) cs).getSpans(off, off, ClickableSpan.class);
							if (spans != null && spans.length > 0) {
								spans[0].onClick(tvCap);
								return true;
							}
						}
						if (needsToggle) {
							expanded[0] = !expanded[0];
							renderCap.run();
							return true;
						}
					}
					return event.getActionMasked() == MotionEvent.ACTION_DOWN;
				}
			});
			bottomLeft.addView(tvCap);
		}

		if (!effSoundUrl.isEmpty()) {
			LinearLayout soundRow = new LinearLayout(this);
			soundRow.setOrientation(LinearLayout.HORIZONTAL);
			soundRow.setGravity(Gravity.CENTER_VERTICAL);
			LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			srLp.topMargin = (int) (8 * d);
			soundRow.setLayoutParams(srLp);
			soundRow.setPadding((int) (10 * d), (int) (5 * d), (int) (12 * d), (int) (5 * d));
			GradientDrawable sBg = new GradientDrawable();
			sBg.setColor(Color.parseColor("#6612151E"));
			sBg.setCornerRadius(99 * d);
			soundRow.setBackground(sBg);

			TextView tvSound = new TextView(this);
			tvSound.setText("♪  " + effSoundTitle + "  •  Gunakan suara");
			tvSound.setTextColor(Color.WHITE);
			tvSound.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			tvSound.setMaxLines(1);
			tvSound.setEllipsize(TextUtils.TruncateAt.END);
			soundRow.addView(tvSound);
			soundRow.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					Intent ui = new Intent(FliixViewerActivity.this, FliixUploadActivity.class);
					ui.putExtra("sound_url", effSoundUrl);
					ui.putExtra("sound_title", effSoundTitle);
					ui.putExtra("sound_avatar", effSoundAvatar);
					startActivity(ui);
				}
			});
			bottomLeft.addView(soundRow);
		}

		if (videoSeekBar.getVisibility() == View.VISIBLE) {
			LinearLayout.LayoutParams vsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (26 * d));
			vsLp.topMargin = (int) (8 * d);
			videoSeekBar.setLayoutParams(vsLp);
			bottomLeft.addView(videoSeekBar);
		}
		rootPage.addView(bottomLeft, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START));
		rootPage.addView(ivDoubleTapHeart, new FrameLayout.LayoutParams((int) (88 * d), (int) (88 * d), Gravity.CENTER));

		// Right-side action rail matching Fliix tab 100% (Like, Comment, Share ic_feed_share + count, Simpan, Sound Disc)
		LinearLayout rightRail = new LinearLayout(this);
		rightRail.setOrientation(LinearLayout.VERTICAL);
		rightRail.setGravity(Gravity.CENTER_HORIZONTAL);
		rightRail.setPadding(0, 0, (int) (14 * d), (int) (34 * d));

		final ImageView ivLike = new ImageView(this);
		ivLike.setLayoutParams(new LinearLayout.LayoutParams((int) (34 * d), (int) (34 * d)));
		ivLike.setImageResource(R.drawable.ic_love_fill);
		ivLike.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		final TextView tvLikes = new TextView(this);
		tvLikes.setText(String.valueOf(likes[0]));
		tvLikes.setTextColor(Color.WHITE);
		tvLikes.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvLikes.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams tlLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		tlLp.topMargin = (int) (4 * d);
		tlLp.bottomMargin = (int) (18 * d);
		tvLikes.setLayoutParams(tlLp);
		final boolean[] liked = new boolean[]{isPostLikedLocally(postId)};
		ivLike.setColorFilter(liked[0] ? Color.parseColor("#FB7185") : Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivLike.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				liked[0] = !liked[0];
				setPostLikedLocally(postId, liked[0]);
				likes[0] = Math.max(0, likes[0] + (liked[0] ? 1 : -1));
				post.put("likes_count", likes[0]);
				ivLike.setColorFilter(liked[0] ? Color.parseColor("#FB7185") : Color.WHITE, PorterDuff.Mode.SRC_IN);
				tvLikes.setText(String.valueOf(likes[0]));
				if (!postId.isEmpty()) FeedStorageConfig.updatePostLikesInSupabase(postId, likes[0]);
			}
		});
		rightRail.addView(ivLike);
		rightRail.addView(tvLikes);

		ImageView ivCom = new ImageView(this);
		ivCom.setLayoutParams(new LinearLayout.LayoutParams((int) (33 * d), (int) (33 * d)));
		ivCom.setImageResource(R.drawable.ic_comment_fill);
		ivCom.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		final TextView tvCom = new TextView(this);
		tvCom.setText(String.valueOf(commentsCnt[0]));
		tvCom.setTextColor(Color.WHITE);
		tvCom.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvCom.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		tcLp.topMargin = (int) (4 * d);
		tcLp.bottomMargin = (int) (18 * d);
		tvCom.setLayoutParams(tcLp);
		View.OnClickListener openComClick = new View.OnClickListener() {
			@Override public void onClick(View v) { openCommentsSheet(postId, tvCom, commentsCnt); }
		};
		ivCom.setOnClickListener(openComClick);
		tvCom.setOnClickListener(openComClick);
		rightRail.addView(ivCom);
		rightRail.addView(tvCom);

		final int[] sharesCnt = new int[]{(int) parseLongSafe(post.get("shares_count"))};
		ImageView ivShare = new ImageView(this);
		ivShare.setLayoutParams(new LinearLayout.LayoutParams((int) (32 * d), (int) (32 * d)));
		ivShare.setImageResource(R.drawable.ic_feed_share);
		ivShare.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		final TextView tvShare = new TextView(this);
		tvShare.setText(String.valueOf(sharesCnt[0]));
		tvShare.setTextColor(Color.WHITE);
		tvShare.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvShare.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams tsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		tsLp.topMargin = (int) (4 * d);
		tsLp.bottomMargin = (int) (18 * d);
		tvShare.setLayoutParams(tsLp);
		View.OnClickListener shareClick = new View.OnClickListener() {
			@Override public void onClick(View v) {
				sharesCnt[0]++;
				tvShare.setText(String.valueOf(sharesCnt[0]));
				if (!postId.isEmpty()) FeedStorageConfig.updatePostSharesInSupabase(postId, sharesCnt[0]);
				Intent si = new Intent(Intent.ACTION_SEND);
				si.setType("text/plain");
				si.putExtra(Intent.EXTRA_TEXT, (!caption.isEmpty() ? caption + "\n" : "") + "Tonton di Dongflix Fliix!");
				startActivity(Intent.createChooser(si, "Bagikan Postingan"));
			}
		};
		ivShare.setOnClickListener(shareClick);
		tvShare.setOnClickListener(shareClick);
		rightRail.addView(ivShare);
		rightRail.addView(tvShare);

		ImageView ivSave = new ImageView(this);
		ivSave.setLayoutParams(new LinearLayout.LayoutParams((int) (30 * d), (int) (30 * d)));
		ivSave.setImageResource(R.drawable.ic_download);
		ivSave.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		TextView tvSave = new TextView(this);
		tvSave.setText("Simpan");
		tvSave.setTextColor(Color.WHITE);
		tvSave.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvSave.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams tsvLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		tsvLp.topMargin = (int) (4 * d);
		tsvLp.bottomMargin = (int) (18 * d);
		tvSave.setLayoutParams(tsvLp);
		ivSave.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (!mediaUrl.isEmpty()) saveMediaToGallery(mediaUrl, "video".equals(mediaType));
			}
		});
		rightRail.addView(ivSave);
		rightRail.addView(tvSave);

		if (!effSoundUrl.isEmpty()) {
			FrameLayout soundDisc = new FrameLayout(this);
			int sdSz = (int) (40 * d);
			soundDisc.setLayoutParams(new LinearLayout.LayoutParams(sdSz, sdSz));
			GradientDrawable sdBg = new GradientDrawable();
			sdBg.setShape(GradientDrawable.OVAL);
			sdBg.setColor(Color.parseColor("#181C26"));
			sdBg.setStroke(Math.max(2, (int) (2 * d)), Color.parseColor("#66FFFFFF"));
			soundDisc.setBackground(sdBg);
			ImageView ivSd = new ImageView(this);
			ivSd.setLayoutParams(new FrameLayout.LayoutParams((int) (28 * d), (int) (28 * d), Gravity.CENTER));
			if (!effSoundAvatar.isEmpty()) Glide.with(this).load(effSoundAvatar).circleCrop().into(ivSd);
			else ivSd.setImageResource(R.drawable.ic_play);
			soundDisc.addView(ivSd);
			soundDisc.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					Intent ui = new Intent(FliixViewerActivity.this, FliixUploadActivity.class);
					ui.putExtra("sound_url", effSoundUrl);
					ui.putExtra("sound_title", effSoundTitle);
					ui.putExtra("sound_avatar", effSoundAvatar);
					startActivity(ui);
				}
			});
			rightRail.addView(soundDisc);
		}

		rootPage.addView(rightRail, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END));
	}

	private void saveMediaToGallery(final String urlStr, final boolean isVideo) {
		DongflixToast.show(this, "Menyimpan ke galeri...");
		new Thread(new Runnable() {
			@Override public void run() {
				try {
					String targetUrl = urlStr;
					if (targetUrl.startsWith("[")) {
						JSONArray arr = new JSONArray(targetUrl);
						targetUrl = arr.optString(0, "");
					}
					HttpURLConnection conn = (HttpURLConnection) new URL(targetUrl).openConnection();
					conn.connect();
					InputStream is = conn.getInputStream();
					ContentValues cv = new ContentValues();
					String name = "Dongflix_" + System.currentTimeMillis() + (isVideo ? ".mp4" : ".jpg");
					cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
					cv.put(MediaStore.MediaColumns.MIME_TYPE, isVideo ? "video/mp4" : "image/jpeg");
					if (Build.VERSION.SDK_INT >= 29) {
						cv.put(MediaStore.MediaColumns.RELATIVE_PATH, isVideo ? Environment.DIRECTORY_MOVIES + "/Dongflix" : Environment.DIRECTORY_PICTURES + "/Dongflix");
					}
					Uri col = isVideo ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
					Uri outUri = getContentResolver().insert(col, cv);
					if (outUri != null) {
						OutputStream os = getContentResolver().openOutputStream(outUri);
						byte[] buf = new byte[16384];
						int len;
						while ((len = is.read(buf)) > 0) os.write(buf, 0, len);
						os.flush();
						os.close();
					}
					is.close();
					runOnUiThread(new Runnable() {
						@Override public void run() { DongflixToast.show(FliixViewerActivity.this, "Tersimpan di galeri"); }
					});
				} catch (final Exception e) {
					runOnUiThread(new Runnable() {
						@Override public void run() { DongflixToast.show(FliixViewerActivity.this, "Gagal menyimpan"); }
					});
				}
			}
		}).start();
	}

	private void openCommentsSheet(final String postId, final TextView tvComCounter, final int[] commentsCnt) {
		if (postId.isEmpty()) return;
		final float d = getResources().getDisplayMetrics().density;
		final BottomSheetDialog dlg = new BottomSheetDialog(this);
		dlg.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override public void onShow(DialogInterface dialog) {
				View s = dlg.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (s != null) s.setBackgroundColor(Color.TRANSPARENT);
			}
		});
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (16 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111318"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Komentar (" + commentsCnt[0] + ")");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvTitle.setPadding(0, 0, 0, (int) (10 * d));
		root.addView(tvTitle);

		final ArrayList<HashMap<String, Object>> list = new ArrayList<>();
		final RecyclerView rv = new RecyclerView(this);
		rv.setLayoutManager(new LinearLayoutManager(this));
		rv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (300 * d)));
		rv.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@NonNull @Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				LinearLayout row = new LinearLayout(parent.getContext());
				row.setOrientation(LinearLayout.VERTICAL);
				row.setPadding(0, (int) (8 * d), 0, (int) (8 * d));
				TextView tvA = new TextView(parent.getContext());
				tvA.setId(android.R.id.text1);
				tvA.setTextColor(Color.parseColor("#94A3B8"));
				tvA.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
				tvA.setTypeface(FontHelper.getBold(FliixViewerActivity.this));
				TextView tvM = new TextView(parent.getContext());
				tvM.setId(android.R.id.text2);
				tvM.setTextColor(Color.WHITE);
				tvM.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
				row.addView(tvA);
				row.addView(tvM);
				return new RecyclerView.ViewHolder(row) {};
			}
			@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
				final HashMap<String, Object> c = list.get(pos);
				final String cid = safeStr(c, "id", "");
				final String ae = safeStr(c, "author_email", "").trim().toLowerCase(Locale.US);
				final String cMsg = safeStr(c, "message", "");
				((TextView) h.itemView.findViewById(android.R.id.text1)).setText(safeStr(c, "author_name", "Pengguna"));
				((TextView) h.itemView.findViewById(android.R.id.text2)).setText(cMsg);
				h.itemView.setOnLongClickListener(new View.OnLongClickListener() {
					@Override public boolean onLongClick(View v) {
						FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
						String myEm = (fu != null && fu.getEmail() != null) ? fu.getEmail().trim().toLowerCase(Locale.US) : "";
						boolean canDel = "zahrulms01@gmail.com".equals(myEm) || (!myEm.isEmpty() && myEm.equals(ae));
						final BottomSheetDialog cSheet = new BottomSheetDialog(FliixViewerActivity.this);
						cSheet.setOnShowListener(new DialogInterface.OnShowListener() {
							@Override public void onShow(DialogInterface dialog) {
								View bs = cSheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
								if (bs != null) bs.setBackgroundColor(Color.TRANSPARENT);
							}
						});
						LinearLayout sRoot = new LinearLayout(FliixViewerActivity.this);
						sRoot.setOrientation(LinearLayout.VERTICAL);
						sRoot.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (18 * d));
						GradientDrawable sBg = new GradientDrawable();
						sBg.setColor(Color.parseColor("#111318"));
						sBg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0f, 0f, 0f, 0f});
						sRoot.setBackground(sBg);

						LinearLayout mainCard = new LinearLayout(FliixViewerActivity.this);
						mainCard.setOrientation(LinearLayout.VERTICAL);
						GradientDrawable mcBg = new GradientDrawable();
						mcBg.setColor(Color.parseColor("#12141A"));
						mcBg.setCornerRadius(16 * d);
						mainCard.setBackground(mcBg);

						TextView rowCopy = new TextView(FliixViewerActivity.this);
						rowCopy.setText("Salin komentar");
						rowCopy.setTextColor(Color.WHITE);
						rowCopy.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
						rowCopy.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (14 * d));
						rowCopy.setOnClickListener(new View.OnClickListener() {
							@Override public void onClick(View v2) {
								cSheet.dismiss();
								android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
								if (cm != null) cm.setPrimaryClip(android.content.ClipData.newPlainText("komentar", cMsg));
								DongflixToast.show(FliixViewerActivity.this, "Komentar disalin");
							}
						});
						mainCard.addView(rowCopy);
						sRoot.addView(mainCard);

						if (canDel && !cid.isEmpty()) {
							TextView delCard = new TextView(FliixViewerActivity.this);
							delCard.setText("Hapus");
							delCard.setTextColor(Color.parseColor("#F87171"));
							delCard.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
							delCard.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (14 * d));
							LinearLayout.LayoutParams dcLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
							dcLp.topMargin = (int) (10 * d);
							delCard.setLayoutParams(dcLp);
							GradientDrawable dcBg = new GradientDrawable();
							dcBg.setColor(Color.parseColor("#241216"));
							dcBg.setCornerRadius(16 * d);
							delCard.setBackground(dcBg);
							delCard.setOnClickListener(new View.OnClickListener() {
								@Override public void onClick(View v2) {
									cSheet.dismiss();
									FeedStorageConfig.deletePostCommentInSupabase(cid, new FeedStorageConfig.SupabasePostCallback() {
										@Override public void onSuccess() {
											commentsCnt[0] = Math.max(0, commentsCnt[0] - 1);
											tvComCounter.setText(String.valueOf(commentsCnt[0]));
											list.remove(c);
											if (rv.getAdapter() != null) rv.getAdapter().notifyDataSetChanged();
											DongflixToast.show(FliixViewerActivity.this, "Komentar dihapus");
										}
										@Override public void onError(String message) { DongflixToast.show(FliixViewerActivity.this, message); }
									});
								}
							});
							sRoot.addView(delCard);
						}
						cSheet.setContentView(sRoot);
						cSheet.show();
						return true;
					}
				});
			}
			@Override public int getItemCount() { return list.size(); }
		});
		root.addView(rv);

		LinearLayout inputRow = new LinearLayout(this);
		inputRow.setOrientation(LinearLayout.HORIZONTAL);
		inputRow.setGravity(Gravity.CENTER_VERTICAL);
		inputRow.setPadding(0, (int) (10 * d), 0, 0);
		final EditText et = new EditText(this);
		et.setHint("Tulis komentar...");
		et.setHintTextColor(Color.parseColor("#64748B"));
		et.setTextColor(Color.WHITE);
		et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		et.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView btnSend = new TextView(this);
		btnSend.setText("Kirim");
		btnSend.setTextColor(Color.parseColor("#38BDF8"));
		btnSend.setTypeface(FontHelper.getBold(this));
		btnSend.setPadding((int) (12 * d), (int) (8 * d), (int) (8 * d), (int) (8 * d));
		btnSend.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				String txt = et.getText() != null ? et.getText().toString().trim() : "";
				if (txt.isEmpty()) return;
				FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
				if (fu == null || fu.getEmail() == null) {
					DongflixToast.show(FliixViewerActivity.this, "Silakan login untuk berkomentar");
					return;
				}
				et.setText("");
				String name = fu.getDisplayName() != null && !fu.getDisplayName().isEmpty() ? fu.getDisplayName() : fu.getEmail();
				FeedStorageConfig.createPostCommentInSupabase(postId, fu.getEmail(), txt, new FeedStorageConfig.SupabasePostCallback() {
					@Override public void onSuccess() {
						commentsCnt[0]++;
						tvComCounter.setText(String.valueOf(commentsCnt[0]));
						FeedStorageConfig.updatePostCommentsCountInSupabase(postId, commentsCnt[0]);
						FeedStorageConfig.fetchPostCommentsFromSupabase(postId, new FeedStorageConfig.SupabaseListCallback() {
							@Override public void onSuccess(ArrayList<HashMap<String, Object>> items) {
								list.clear();
								if (items != null) list.addAll(items);
								if (rv.getAdapter() != null) rv.getAdapter().notifyDataSetChanged();
							}
							@Override public void onError(String message) {}
						});
					}
					@Override public void onError(String message) { DongflixToast.show(FliixViewerActivity.this, message); }
				});
			}
		});
		inputRow.addView(et);
		inputRow.addView(btnSend);
		root.addView(inputRow);
		dlg.setContentView(root);
		dlg.show();

		FeedStorageConfig.fetchPostCommentsFromSupabase(postId, new FeedStorageConfig.SupabaseListCallback() {
			@Override public void onSuccess(ArrayList<HashMap<String, Object>> items) {
				list.clear();
				if (items != null) list.addAll(items);
				if (rv.getAdapter() != null) rv.getAdapter().notifyDataSetChanged();
			}
			@Override public void onError(String message) {}
		});
	}

	private SpannableString buildRichCaption(String text, final Runnable onSuffixClick, String suffix) {
		SpannableString ss = new SpannableString(text);
		int limit = text.length();
		if (suffix != null && !suffix.isEmpty()) {
			int sIdx = text.lastIndexOf(suffix);
			if (sIdx >= 0) {
				limit = sIdx;
				ss.setSpan(new ClickableSpan() {
					@Override public void onClick(@NonNull View widget) { if (onSuffixClick != null) onSuffixClick.run(); }
					@Override public void updateDrawState(@NonNull TextPaint ds) {
						ds.setColor(Color.parseColor("#CBD5E1"));
						ds.setUnderlineText(false);
						ds.setFakeBoldText(true);
					}
				}, sIdx, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
			}
		}
		Matcher m = Pattern.compile("([#@][A-Za-z0-9_]+)").matcher(text.substring(0, limit));
		while (m.find()) {
			final String tok = m.group(1);
			if (tok == null || tok.length() < 2) continue;
			final boolean isHash = tok.startsWith("#");
			ss.setSpan(new ClickableSpan() {
				@Override public void onClick(@NonNull View widget) {
					if (isHash) {
						Intent i = new Intent(FliixViewerActivity.this, FliixSearchActivity.class);
						i.putExtra("query", tok);
						startActivity(i);
					} else {
						openUserByUsername(tok.substring(1));
					}
				}
				@Override public void updateDrawState(@NonNull TextPaint ds) {
					ds.setColor(Color.parseColor(isHash ? "#94A3B8" : "#FFFFFF"));
					ds.setUnderlineText(false);
					ds.setFakeBoldText(!isHash);
				}
			}, m.start(1), m.end(1), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
		}
		return ss;
	}

	private void openUserByUsername(String uname) {
		final String target = uname.trim().toLowerCase(Locale.US);
		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users")
			.orderByChild("username").equalTo(target).limitToFirst(1)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snapshot) {
					for (DataSnapshot ch : snapshot.getChildren()) {
						if (ch.getKey() != null) {
							Intent pi = new Intent(FliixViewerActivity.this, ProfileActivity.class);
							pi.putExtra("email", ch.getKey().replace(",", "."));
							startActivity(pi);
							return;
						}
					}
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private String[] parsePostSound(String rawCap) {
		if (rawCap == null) return null;
		int s = rawCap.indexOf("[SOUND:");
		if (s < 0) return null;
		int e = rawCap.indexOf("]", s);
		if (e <= s + 7) return null;
		String[] parts = rawCap.substring(s + 7, e).split("\\|", -1);
		String url = parts.length > 0 ? parts[0].trim() : "";
		if (url.isEmpty()) return null;
		return new String[]{url, parts.length > 1 ? parts[1].trim() : "Suara asli", parts.length > 2 ? parts[2].trim() : ""};
	}

	private String stripTags(String rawCap) {
		if (rawCap == null) return "";
		return rawCap
			.replaceAll("\\s*\\[SOUND:[^\\]]*\\]", "")
			.replaceAll("\\s*\\[OVERLAYS:[\\s\\S]*?\\[/OVERLAYS\\]", "")
			.replaceAll("\\s*\\[OVERLAYS:[^\\]]*\\]\\]?", "")
			.trim();
	}

	private String safeStr(HashMap<String, Object> m, String k, String def) {
		Object v = m.get(k);
		return v != null ? v.toString() : def;
	}

	private long parseLongSafe(Object o) {
		if (o instanceof Number) return ((Number) o).longValue();
		try { return o != null ? Long.parseLong(o.toString().trim()) : 0L; } catch (Exception e) { return 0L; }
	}

	private boolean isPostLikedLocally(String postId) {
		if (postId == null || postId.trim().isEmpty()) return false;
		String raw = getSharedPreferences("dongflix_prefs", MODE_PRIVATE).getString("liked_post_ids", "");
		if (raw == null || raw.isEmpty()) return false;
		for (String s : raw.split(",")) {
			if (postId.trim().equals(s.trim())) return true;
		}
		return false;
	}

	private void setPostLikedLocally(String postId, boolean liked) {
		if (postId == null || postId.trim().isEmpty()) return;
		String id = postId.trim();
		java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
		String raw = getSharedPreferences("dongflix_prefs", MODE_PRIVATE).getString("liked_post_ids", "");
		if (raw != null && !raw.isEmpty()) {
			for (String s : raw.split(",")) {
				if (!s.trim().isEmpty()) set.add(s.trim());
			}
		}
		if (liked) set.add(id);
		else set.remove(id);
		StringBuilder sb = new StringBuilder();
		for (String s : set) {
			if (sb.length() > 0) sb.append(",");
			sb.append(s);
		}
		getSharedPreferences("dongflix_prefs", MODE_PRIVATE).edit().putString("liked_post_ids", sb.toString()).apply();
	}

	@Override
	protected void onPause() {
		super.onPause();
		if (videoPlayer != null) { try { videoPlayer.pause(); } catch (Exception ignored) {} }
		if (soundPlayer != null) { try { soundPlayer.pause(); } catch (Exception ignored) {} }
	}

	@Override
	protected void onDestroy() {
		super.onDestroy();
		if (progressUpdater != null) uiHandler.removeCallbacks(progressUpdater);
		if (videoPlayer != null) { try { videoPlayer.stop(); videoPlayer.release(); } catch (Exception ignored) {} videoPlayer = null; }
		if (soundPlayer != null) { try { soundPlayer.stop(); soundPlayer.release(); } catch (Exception ignored) {} soundPlayer = null; }
	}
}
