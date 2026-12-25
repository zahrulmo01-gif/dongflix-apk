package com.dongflix;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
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
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.TimeZone;

public class StoryViewerActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";

	private static ArrayList<ArrayList<HashMap<String, Object>>> pendingGroups = new ArrayList<>();
	private static int pendingStartGroupIdx = 0;
	private static boolean pendingFirstGroupIsOwn = false;
	private static Runnable pendingOnStoryChanged;
	private static Runnable pendingOnAddStory;

	public static void launch(
		Context ctx,
		ArrayList<ArrayList<HashMap<String, Object>>> allGroups,
		int startGroupIdx,
		boolean firstGroupIsOwn,
		Runnable onStoryChanged,
		Runnable onAddStory
	) {
		pendingGroups = allGroups != null ? new ArrayList<>(allGroups) : new ArrayList<ArrayList<HashMap<String, Object>>>();
		pendingStartGroupIdx = startGroupIdx;
		pendingFirstGroupIsOwn = firstGroupIsOwn;
		pendingOnStoryChanged = onStoryChanged;
		pendingOnAddStory = onAddStory;
		ctx.startActivity(new Intent(ctx, StoryViewerActivity.class));
	}

	private final ArrayList<ArrayList<HashMap<String, Object>>> groups = new ArrayList<>();
	private int gIdx = 0;
	private int sIdx = 0;
	private boolean firstIsOwn = false;
	private boolean isPaused = false;

	private FrameLayout mediaStage;
	private LinearLayout progressRow;
	private ImageView ivAv;
	private TextView tvName;
	private TextView tvTime;
	private TextView tvInfo;
	private LinearLayout replyRow;
	private LinearLayout ownActions;
	private EditText etReply;

	private final Handler storyTimer = new Handler(Looper.getMainLooper());
	private final Runnable[] tickRef = new Runnable[]{null};
	private final long[] storyElapsedMs = new long[]{0L};
	private final long[] storyTotalMs = new long[]{5000L};
	private com.google.android.exoplayer2.ExoPlayer activeVideoPlayer;
	private com.google.android.exoplayer2.ExoPlayer activeSoundPlayer;
	private String currentAuthorEmail = "";

	private final HashMap<String, String[]> userCache = new HashMap<>();
	private final HashSet<String> pendingUsers = new HashSet<>();

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (pendingGroups == null || pendingGroups.isEmpty()) {
			finish();
			return;
		}
		groups.addAll(pendingGroups);
		gIdx = Math.max(0, Math.min(pendingStartGroupIdx, groups.size() - 1));
		firstIsOwn = pendingFirstGroupIsOwn;

		getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().setStatusBarColor(Color.parseColor("#07090E"));
			getWindow().setNavigationBarColor(Color.parseColor("#07090E"));
		}

		buildUi();
		renderCurrentStory();
	}

	@Override
	protected void onPause() {
		super.onPause();
		isPaused = true;
		if (activeVideoPlayer != null) {
			try { activeVideoPlayer.pause(); } catch (Exception ignored) {}
		}
		if (activeSoundPlayer != null) {
			try { activeSoundPlayer.pause(); } catch (Exception ignored) {}
		}
	}

	@Override
	protected void onResume() {
		super.onResume();
		isPaused = false;
		if (activeVideoPlayer != null) {
			try { activeVideoPlayer.play(); } catch (Exception ignored) {}
		}
		if (activeSoundPlayer != null) {
			try { activeSoundPlayer.play(); } catch (Exception ignored) {}
		}
	}

	@Override
	protected void onDestroy() {
		storyTimer.removeCallbacksAndMessages(null);
		releaseVideo();
		super.onDestroy();
	}

	private void releaseVideo() {
		if (activeVideoPlayer != null) {
			try { activeVideoPlayer.stop(); activeVideoPlayer.release(); } catch (Exception ignored) {}
			activeVideoPlayer = null;
		}
		if (activeSoundPlayer != null) {
			try { activeSoundPlayer.stop(); activeSoundPlayer.release(); } catch (Exception ignored) {}
			activeSoundPlayer = null;
		}
	}

	private void buildUi() {
		final float d = getResources().getDisplayMetrics().density;
		FrameLayout root = new FrameLayout(this);
		root.setBackgroundColor(Color.parseColor("#07090E"));

		mediaStage = new FrameLayout(this);
		root.addView(mediaStage, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		// Touch overlay for tap left/right & swipe left/right (placed UNDER topWrap & bottomBar so header/profile clicks work!)
		View touchOverlay = new View(this);
		final float[] downX = new float[]{0f};
		final float[] downY = new float[]{0f};
		touchOverlay.setOnTouchListener(new View.OnTouchListener() {
			@Override public boolean onTouch(View v, MotionEvent ev) {
				if (ev.getAction() == MotionEvent.ACTION_DOWN) {
					downX[0] = ev.getX();
					downY[0] = ev.getY();
					isPaused = true;
					return true;
				} else if (ev.getAction() == MotionEvent.ACTION_UP || ev.getAction() == MotionEvent.ACTION_CANCEL) {
					isPaused = false;
					float dx = ev.getX() - downX[0];
					if (Math.abs(dx) > 90 * d) {
						if (dx < 0) goNextGroup();
						else goPrevGroup();
					} else {
						if (ev.getX() < v.getWidth() * 0.35f) goPrevStory();
						else goNextStory();
					}
					return true;
				}
				return false;
			}
		});
		root.addView(touchOverlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		// Top bar: Progress + Avatar + Name + Close
		LinearLayout topWrap = new LinearLayout(this);
		topWrap.setOrientation(LinearLayout.VERTICAL);
		topWrap.setPadding((int) (12 * d), (int) (14 * d), (int) (12 * d), (int) (14 * d));
		topWrap.setBackground(new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{Color.parseColor("#B3000000"), Color.TRANSPARENT}
		));

		progressRow = new LinearLayout(this);
		progressRow.setOrientation(LinearLayout.HORIZONTAL);
		LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (3 * d));
		prLp.bottomMargin = (int) (12 * d);
		progressRow.setLayoutParams(prLp);
		topWrap.addView(progressRow);

		LinearLayout header = new LinearLayout(this);
		header.setOrientation(LinearLayout.HORIZONTAL);
		header.setGravity(Gravity.CENTER_VERTICAL);

		ImageView ivBack = new ImageView(this);
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivBack.setPadding((int) (4 * d), (int) (4 * d), (int) (8 * d), (int) (4 * d));
		ivBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finish(); }
		});
		header.addView(ivBack, new LinearLayout.LayoutParams((int) (32 * d), (int) (32 * d)));

		ivAv = new ImageView(this);
		int avSz = (int) (38 * d);
		LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(avSz, avSz);
		avLp.rightMargin = (int) (10 * d);
		ivAv.setLayoutParams(avLp);
		ivAv.setScaleType(ImageView.ScaleType.CENTER_CROP);
		GradientDrawable avBg = new GradientDrawable();
		avBg.setShape(GradientDrawable.OVAL);
		avBg.setColor(Color.parseColor("#1E293B"));
		ivAv.setBackground(avBg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivAv.setClipToOutline(true);
		header.addView(ivAv);

		LinearLayout nameCol = new LinearLayout(this);
		nameCol.setOrientation(LinearLayout.VERTICAL);
		nameCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		tvName = new TextView(this);
		tvName.setTextColor(Color.WHITE);
		tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tvName.setTypeface(null, Typeface.BOLD);
		nameCol.addView(tvName);
		tvTime = new TextView(this);
		tvTime.setTextColor(Color.parseColor("#CBD5E1"));
		tvTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		nameCol.addView(tvTime);
		header.addView(nameCol);

		View.OnClickListener openAuthorProfile = new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (!currentAuthorEmail.isEmpty()) {
					Intent pi = new Intent(StoryViewerActivity.this, ProfileActivity.class);
					pi.putExtra("email", currentAuthorEmail);
					startActivity(pi);
				}
			}
		};
		ivAv.setOnClickListener(openAuthorProfile);
		nameCol.setOnClickListener(openAuthorProfile);

		topWrap.addView(header);
		root.addView(topWrap, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

		// Bottom area
		LinearLayout bottomBar = new LinearLayout(this);
		bottomBar.setOrientation(LinearLayout.VERTICAL);
		bottomBar.setPadding((int) (14 * d), (int) (16 * d), (int) (14 * d), (int) (20 * d));
		bottomBar.setBackground(new GradientDrawable(
			GradientDrawable.Orientation.BOTTOM_TOP,
			new int[]{Color.parseColor("#CC000000"), Color.TRANSPARENT}
		));

		tvInfo = new TextView(this);
		tvInfo.setTextColor(Color.WHITE);
		tvInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tvInfo.setPadding(0, 0, 0, (int) (8 * d));
		bottomBar.addView(tvInfo);

		ownActions = new LinearLayout(this);
		ownActions.setOrientation(LinearLayout.HORIZONTAL);
		ownActions.setGravity(Gravity.CENTER_VERTICAL);
		ownActions.setVisibility(View.GONE);

		TextView btnAddMore = new TextView(this);
		btnAddMore.setText("+ Story");
		btnAddMore.setTextColor(Color.BLACK);
		btnAddMore.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		btnAddMore.setTypeface(null, Typeface.BOLD);
		btnAddMore.setPadding((int) (14 * d), (int) (7 * d), (int) (14 * d), (int) (7 * d));
		GradientDrawable addBg = new GradientDrawable();
		addBg.setColor(Color.WHITE);
		addBg.setCornerRadius(100 * d);
		btnAddMore.setBackground(addBg);
		btnAddMore.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				finish();
				if (pendingOnAddStory != null) pendingOnAddStory.run();
			}
		});
		ownActions.addView(btnAddMore);

		View oaSpacer = new View(this);
		ownActions.addView(oaSpacer, new LinearLayout.LayoutParams(0, 1, 1f));

		TextView btnDel = new TextView(this);
		btnDel.setText("Hapus");
		btnDel.setTextColor(Color.parseColor("#FB7185"));
		btnDel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnDel.setPadding((int) (12 * d), (int) (7 * d), (int) (8 * d), (int) (7 * d));
		btnDel.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { deleteCurrentStory(); }
		});
		ownActions.addView(btnDel);
		bottomBar.addView(ownActions);

		replyRow = new LinearLayout(this);
		replyRow.setOrientation(LinearLayout.HORIZONTAL);
		replyRow.setGravity(Gravity.CENTER_VERTICAL);
		replyRow.setVisibility(View.GONE);

		etReply = new EditText(this);
		etReply.setHint("Balas story...");
		etReply.setHintTextColor(Color.parseColor("#94A3B8"));
		etReply.setTextColor(Color.WHITE);
		etReply.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		etReply.setPadding((int) (16 * d), (int) (10 * d), (int) (16 * d), (int) (10 * d));
		GradientDrawable rBg = new GradientDrawable();
		rBg.setColor(Color.parseColor("#33FFFFFF"));
		rBg.setCornerRadius(100 * d);
		rBg.setStroke((int) (1 * d), Color.parseColor("#4DFFFFFF"));
		etReply.setBackground(rBg);
		etReply.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		replyRow.addView(etReply);

		ImageView ivSend = new ImageView(this);
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (40 * d));
		sLp.leftMargin = (int) (10 * d);
		ivSend.setLayoutParams(sLp);
		ivSend.setPadding((int) (9 * d), (int) (9 * d), (int) (9 * d), (int) (9 * d));
		GradientDrawable sbBg = new GradientDrawable();
		sbBg.setShape(GradientDrawable.OVAL);
		sbBg.setColor(ThemeAccentHelper.getPrimaryColor(this));
		ivSend.setBackground(sbBg);
		ivSend.setImageResource(R.drawable.ic_send);
		ivSend.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivSend.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { sendStoryReply(); }
		});
		replyRow.addView(ivSend);
		bottomBar.addView(replyRow);

		root.addView(bottomBar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
		setContentView(root);
	}

	private void goNextStory() {
		ArrayList<HashMap<String, Object>> curG = groups.get(gIdx);
		if (sIdx + 1 < curG.size()) {
			sIdx++;
			renderCurrentStory();
		} else {
			goNextGroup();
		}
	}

	private void goPrevStory() {
		if (sIdx > 0) {
			sIdx--;
			renderCurrentStory();
		} else {
			goPrevGroup();
		}
	}

	private void goNextGroup() {
		if (gIdx + 1 < groups.size()) {
			gIdx++;
			sIdx = 0;
			renderCurrentStory();
		} else {
			finish();
		}
	}

	private void goPrevGroup() {
		if (gIdx > 0) {
			gIdx--;
			sIdx = 0;
			renderCurrentStory();
		} else {
			sIdx = 0;
			renderCurrentStory();
		}
	}

	private void renderCurrentStory() {
		if (gIdx < 0 || gIdx >= groups.size()) { finish(); return; }
		final ArrayList<HashMap<String, Object>> curGroup = groups.get(gIdx);
		if (curGroup == null || curGroup.isEmpty()) { finish(); return; }
		if (sIdx < 0 || sIdx >= curGroup.size()) sIdx = 0;

		final HashMap<String, Object> story = curGroup.get(sIdx);
		final String storyId = safeStr(story, "id", "");
		final String aEmail = safeStr(story, "author_email", "").trim().toLowerCase(Locale.US);
		currentAuthorEmail = aEmail;
		String mType = safeStr(story, "media_type", "text");
		String mUrl = safeStr(story, "media_url", "");
		String rawTxt = safeStr(story, "text_content", "");
		String storySoundUrl = "";
		int si = rawTxt.indexOf("[SOUND:");
		if (si >= 0) {
			int ei = rawTxt.indexOf("]", si);
			if (ei > si) {
				String[] pts = rawTxt.substring(si + 7, ei).split("\\|", -1);
				if (pts.length > 0) storySoundUrl = pts[0].trim();
			}
		}
		String txt = rawTxt.replaceAll("\\s*\\[SOUND:[^\\]]*\\]", "").trim();
		String bgHex = safeStr(story, "bg_color", "#4F18D8");
		String createdAt = safeStr(story, "created_at", "");

		FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
		String myEmail = (fu != null && fu.getEmail() != null) ? fu.getEmail().trim().toLowerCase(Locale.US) : "";
		boolean isOwn = (firstIsOwn && gIdx == 0) || (!myEmail.isEmpty() && myEmail.equals(aEmail));

		markStoryViewedLocally(storyId);
		if (!isOwn && !myEmail.isEmpty() && !storyId.isEmpty()) {
			FeedStorageConfig.recordStoryViewInSupabase(storyId, myEmail);
		}

		// Header
		String[] uInfo = getCachedUser(aEmail, safeStr(story, "author_name", "Pengguna"));
		tvName.setText(isOwn ? "Story kamu" : uInfo[0]);
		tvTime.setText(formatShortTime(createdAt));
		if (!uInfo[1].isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(this, uInfo[1], ivAv, R.drawable.ic_profile);
		else ivAv.setImageResource(R.drawable.ic_profile);
		resolveProfile(aEmail, new Runnable() {
			@Override public void run() {
				if (isFinishing() || isDestroyed()) return;
				String[] live = getCachedUser(aEmail, safeStr(story, "author_name", "Pengguna"));
				if (!isOwn) tvName.setText(live[0]);
				if (!live[1].isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(StoryViewerActivity.this, live[1], ivAv, R.drawable.ic_profile);
			}
		});

		// Progress bars
		final float d = getResources().getDisplayMetrics().density;
		progressRow.removeAllViews();
		final ArrayList<View> fills = new ArrayList<>();
		for (int i = 0; i < curGroup.size(); i++) {
			FrameLayout seg = new FrameLayout(this);
			LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
			if (i > 0) slp.leftMargin = (int) (4 * d);
			seg.setLayoutParams(slp);
			GradientDrawable segBg = new GradientDrawable();
			segBg.setColor(Color.parseColor("#4DFFFFFF"));
			segBg.setCornerRadius(10 * d);
			seg.setBackground(segBg);

			View fill = new View(this);
			GradientDrawable fBg = new GradientDrawable();
			fBg.setColor(Color.WHITE);
			fBg.setCornerRadius(10 * d);
			fill.setBackground(fBg);
			fill.setPivotX(0f);
			fill.setScaleX(i < sIdx ? 1f : 0f);
			seg.addView(fill, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			fills.add(fill);
			progressRow.addView(seg);
		}

		// Media stage
		storyTimer.removeCallbacksAndMessages(null);
		releaseVideo();
		mediaStage.removeAllViews();
		storyElapsedMs[0] = 0L;
		storyTotalMs[0] = 5000L;

		if ("video".equals(mType) && !mUrl.isEmpty()) {
			storyTotalMs[0] = 15000L;
			com.google.android.exoplayer2.ExoPlayer ep = new com.google.android.exoplayer2.ExoPlayer.Builder(this)
				.setMediaSourceFactory(FeedVideoCache.getMediaSourceFactory(this))
				.build();
			if (!storySoundUrl.isEmpty()) ep.setVolume(0f);
			ep.setMediaItem(com.google.android.exoplayer2.MediaItem.fromUri(mUrl));
			ep.prepare();
			ep.play();
			activeVideoPlayer = ep;

			final com.google.android.exoplayer2.ui.AspectRatioFrameLayout af =
				new com.google.android.exoplayer2.ui.AspectRatioFrameLayout(this);
			af.setResizeMode(com.google.android.exoplayer2.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT);
			android.view.TextureView tv = new android.view.TextureView(this);
			tv.setKeepScreenOn(true);
			af.addView(tv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			ep.setVideoTextureView(tv);
			ep.addListener(new com.google.android.exoplayer2.Player.Listener() {
				@Override public void onVideoSizeChanged(com.google.android.exoplayer2.video.VideoSize vs) {
					if (vs.width > 0 && vs.height > 0) af.setAspectRatio((float) vs.width / (float) vs.height);
				}
				@Override public void onPlaybackStateChanged(int state) {
					if (state == com.google.android.exoplayer2.Player.STATE_READY && activeVideoPlayer != null) {
						long dur = activeVideoPlayer.getDuration();
						if (dur > 0) storyTotalMs[0] = Math.min(16000L, dur);
					} else if (state == com.google.android.exoplayer2.Player.STATE_ENDED) {
						goNextStory();
					}
				}
			});
			mediaStage.addView(af, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
		} else if ("image".equals(mType) && !mUrl.isEmpty()) {
			ImageView ivImg = new ImageView(this);
			ivImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
			Glide.with(this).load(mUrl).into(ivImg);
			mediaStage.addView(ivImg, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		} else {
			LinearLayout txtBox = new LinearLayout(this);
			txtBox.setGravity(Gravity.CENTER);
			txtBox.setPadding((int) (28 * d), (int) (80 * d), (int) (28 * d), (int) (80 * d));
			try { txtBox.setBackgroundColor(Color.parseColor(bgHex)); } catch (Exception e) { txtBox.setBackgroundColor(Color.parseColor("#4F18D8")); }
			TextView tvBody = new TextView(this);
			tvBody.setText(txt);
			tvBody.setTextColor(Color.WHITE);
			tvBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
			tvBody.setGravity(Gravity.CENTER);
			txtBox.addView(tvBody);
			mediaStage.addView(txtBox, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		}

		if (!storySoundUrl.isEmpty()) {
			com.google.android.exoplayer2.ExoPlayer sep = new com.google.android.exoplayer2.ExoPlayer.Builder(this)
				.setMediaSourceFactory(FeedVideoCache.getMediaSourceFactory(this))
				.build();
			sep.setRepeatMode(com.google.android.exoplayer2.Player.REPEAT_MODE_ONE);
			sep.setMediaItem(com.google.android.exoplayer2.MediaItem.fromUri(storySoundUrl));
			sep.prepare();
			sep.play();
			activeSoundPlayer = sep;
		}

		// Bottom area: own vs viewer
		if (isOwn) {
			ownActions.setVisibility(View.VISIBLE);
			replyRow.setVisibility(View.GONE);
			tvInfo.setText("Memuat penonton...");
			tvInfo.setOnClickListener(null);
			FeedStorageConfig.fetchStoryViewersFromSupabase(storyId, new FeedStorageConfig.SupabaseListCallback() {
				@Override public void onSuccess(final ArrayList<HashMap<String, Object>> viewers) {
					if (isFinishing() || isDestroyed()) return;
					int cnt = viewers != null ? viewers.size() : 0;
					tvInfo.setText(cnt == 0 ? "Belum dilihat" : ("Dilihat " + cnt + " orang  ▲"));
					tvInfo.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) { openViewersSheet(viewers); }
					});
				}
				@Override public void onError(String message) { tvInfo.setText("Belum dilihat"); }
			});
		} else {
			ownActions.setVisibility(View.GONE);
			replyRow.setVisibility(View.VISIBLE);
			tvInfo.setText(!"text".equals(mType) && !txt.isEmpty() ? txt : "");
			tvInfo.setOnClickListener(null);
		}

		// Progress ticker
		final View curFill = fills.get(sIdx);
		tickRef[0] = new Runnable() {
			@Override public void run() {
				if (isFinishing() || isDestroyed()) return;
				if (!isPaused) {
					storyElapsedMs[0] += 50L;
					float frac = Math.min(1f, (float) storyElapsedMs[0] / (float) Math.max(1L, storyTotalMs[0]));
					curFill.setScaleX(frac);
					if (storyElapsedMs[0] >= storyTotalMs[0]) {
						goNextStory();
						return;
					}
				}
				storyTimer.postDelayed(this, 50L);
			}
		};
		storyTimer.postDelayed(tickRef[0], 50L);
	}

	private void openViewersSheet(final ArrayList<HashMap<String, Object>> viewers) {
		isPaused = true;
		final float d = getResources().getDisplayMetrics().density;
		final com.google.android.material.bottomsheet.BottomSheetDialog dlg = new com.google.android.material.bottomsheet.BottomSheetDialog(this);
		dlg.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override public void onShow(DialogInterface dialog) {
				View s = dlg.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (s != null) s.setBackgroundColor(Color.TRANSPARENT);
			}
		});
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (14 * d), (int) (18 * d), (int) (24 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111622"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Dilihat oleh (" + (viewers != null ? viewers.size() : 0) + ")");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvTitle.setTypeface(null, Typeface.BOLD);
		tvTitle.setPadding(0, 0, 0, (int) (12 * d));
		root.addView(tvTitle);

		if (viewers == null || viewers.isEmpty()) {
			TextView tvE = new TextView(this);
			tvE.setText("Belum ada yang melihat story ini.");
			tvE.setTextColor(Color.parseColor("#94A3B8"));
			tvE.setGravity(Gravity.CENTER);
			tvE.setPadding(0, (int) (24 * d), 0, (int) (24 * d));
			root.addView(tvE);
		} else {
			ScrollView sv = new ScrollView(this);
			LinearLayout col = new LinearLayout(this);
			col.setOrientation(LinearLayout.VERTICAL);
			sv.addView(col);
			root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (300 * d)));
			for (HashMap<String, Object> vMap : viewers) {
				final String vEmail = safeStr(vMap, "viewer_email", "").trim().toLowerCase(Locale.US);
				if (vEmail.isEmpty()) continue;
				LinearLayout row = new LinearLayout(this);
				row.setOrientation(LinearLayout.HORIZONTAL);
				row.setGravity(Gravity.CENTER_VERTICAL);
				row.setPadding(0, (int) (8 * d), 0, (int) (8 * d));
				final ImageView iv = new ImageView(this);
				LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (40 * d));
				avLp.rightMargin = (int) (12 * d);
				iv.setLayoutParams(avLp);
				iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
				final TextView tn = new TextView(this);
				tn.setTextColor(Color.WHITE);
				tn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
				String[] info = getCachedUser(vEmail, vEmail);
				tn.setText(info[0]);
				if (!info[1].isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(this, info[1], iv, R.drawable.ic_profile);
				else iv.setImageResource(R.drawable.ic_profile);
				resolveProfile(vEmail, new Runnable() {
					@Override public void run() {
						String[] live = getCachedUser(vEmail, vEmail);
						tn.setText(live[0]);
						if (!live[1].isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(StoryViewerActivity.this, live[1], iv, R.drawable.ic_profile);
					}
				});
				row.addView(iv);
				row.addView(tn);
				row.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						dlg.dismiss();
						Intent pi = new Intent(StoryViewerActivity.this, ProfileActivity.class);
						pi.putExtra("email", vEmail);
						startActivity(pi);
					}
				});
				col.addView(row);
			}
		}
		dlg.setContentView(root);
		dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
			@Override public void onDismiss(DialogInterface dialog) { isPaused = false; }
		});
		dlg.show();
	}

	private void deleteCurrentStory() {
		ArrayList<HashMap<String, Object>> curG = groups.get(gIdx);
		HashMap<String, Object> story = curG.get(sIdx);
		final String storyId = safeStr(story, "id", "");
		final String mediaUrl = safeStr(story, "media_url", "");
		if (storyId.isEmpty()) return;
		FeedStorageConfig.deleteStoryFromSupabase(storyId, mediaUrl, new FeedStorageConfig.SupabasePostCallback() {
			@Override public void onSuccess() {
				DongflixToast.show(StoryViewerActivity.this, "Story dihapus");
				if (pendingOnStoryChanged != null) pendingOnStoryChanged.run();
				finish();
			}
			@Override public void onError(String message) { DongflixToast.show(StoryViewerActivity.this, message); }
		});
	}

	private void sendStoryReply() {
		FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
		if (fu == null || fu.getEmail() == null) {
			DongflixToast.show(this, "Silakan login terlebih dahulu");
			return;
		}
		String txt = etReply.getText() != null ? etReply.getText().toString().trim() : "";
		if (txt.isEmpty()) return;
		ArrayList<HashMap<String, Object>> curG = groups.get(gIdx);
		HashMap<String, Object> story = curG.get(sIdx);
		final String peer = safeStr(story, "author_email", "").trim().toLowerCase(Locale.US);
		if (peer.isEmpty()) return;
		etReply.setText("");
		FeedStorageConfig.sendPrivateMessageToSupabase(fu.getEmail().trim().toLowerCase(Locale.US), peer, "Membalas story: " + txt, safeStr(story, "id", ""),
			new FeedStorageConfig.SupabasePostCallback() {
				@Override public void onSuccess() {
					DongflixToast.show(StoryViewerActivity.this, "Balasan terkirim");
					Intent pi = new Intent(StoryViewerActivity.this, PrivateChatActivity.class);
					pi.putExtra("peer_email", peer);
					startActivity(pi);
				}
				@Override public void onError(String message) { DongflixToast.show(StoryViewerActivity.this, message); }
			});
	}

	private void markStoryViewedLocally(String storyId) {
		if (storyId == null || storyId.isEmpty()) return;
		String raw = getSharedPreferences("dongflix_prefs", MODE_PRIVATE).getString("viewed_story_ids", "");
		HashSet<String> set = new HashSet<>();
		if (raw != null && !raw.isEmpty()) {
			for (String s : raw.split(",")) if (!s.trim().isEmpty()) set.add(s.trim());
		}
		if (set.add(storyId)) {
			StringBuilder sb = new StringBuilder();
			for (String s : set) {
				if (sb.length() > 0) sb.append(",");
				sb.append(s);
			}
			getSharedPreferences("dongflix_prefs", MODE_PRIVATE).edit().putString("viewed_story_ids", sb.toString()).apply();
		}
	}

	private void resolveProfile(final String email, final Runnable onDone) {
		if (email == null || email.isEmpty() || userCache.containsKey(email) || pendingUsers.contains(email)) return;
		pendingUsers.add(email);
		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users").child(email.replace(".", ","))
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snap) {
					pendingUsers.remove(email);
					if (snap.exists()) {
						String n = snap.child("name").getValue() != null ? snap.child("name").getValue().toString().trim() : "";
						String av = snap.child("photoURL").getValue() != null ? snap.child("photoURL").getValue().toString().trim() : "";
						userCache.put(email, new String[]{n.isEmpty() ? email : n, av});
						if (onDone != null) onDone.run();
					}
				}
				@Override public void onCancelled(@NonNull DatabaseError error) { pendingUsers.remove(email); }
			});
	}

	private String[] getCachedUser(String email, String fallbackName) {
		String[] info = userCache.get(email);
		if (info != null) return info;
		return new String[]{fallbackName != null && !fallbackName.isEmpty() ? fallbackName : email, ""};
	}

	private String formatShortTime(String isoUtc) {
		if (isoUtc == null || isoUtc.length() < 16) return "Baru saja";
		try {
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
			sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
			Date d = sdf.parse(isoUtc.substring(0, 19));
			if (d == null) return "Baru saja";
			return new SimpleDateFormat("HH:mm", Locale.US).format(d);
		} catch (Exception e) {
			return "Baru saja";
		}
	}

	private String safeStr(HashMap<String, Object> m, String key, String fb) {
		if (m == null) return fb;
		Object v = m.get(key);
		return v != null ? v.toString() : fb;
	}
}
