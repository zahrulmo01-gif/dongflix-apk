package com.dongflix;

import android.app.Activity;
import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.SurfaceTexture;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import com.google.firebase.auth.FirebaseAuth;
import eightbitlab.com.blurview.BlurView;
import eightbitlab.com.blurview.RenderScriptBlur;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;

public class DongflixPlayerManager {

	public static final String CHANNEL_ID = "dongflix_playback_channel";
	public static final int NOTIF_ID = 7788;
	public static final String ACTION_TOGGLE_PLAY = "com.dongflix.ACTION_TOGGLE_PLAY";
	public static final String ACTION_CLOSE_PLAYER = "com.dongflix.ACTION_CLOSE_PLAYER";

	private static DongflixPlayerManager instance;

	public MediaPlayer sharedMediaPlayer;
	public boolean isMiniPlayerActive = false;

	public String activeSlug = "";
	public String activeTitle = "";
	public String activeEpisodeLabel = "";
	public String activeCoverUrl = "";
	public String activeStreamUrl = "";
	public int activeEpisodeIndex = 0;
	public ArrayList<HashMap<String, Object>> activeEpisodeList = new ArrayList<>();

	public String cachedAllCatalogJson = "";
	public String cachedEpisodesJson = "";
	public String activeServerName = "";
	public int activeSelectedServerIndex = 0;
	public ArrayList<String> activeServerNames = new ArrayList<>();
	public ArrayList<String> activeServerUrls = new ArrayList<>();
	public ArrayList<String> activeQualityNames = new ArrayList<>();
	public ArrayList<String> activeQualityUrls = new ArrayList<>();
	public int activeSelectedQualityIndex = 0;
	public boolean activeIsAutoQuality = true;

	public boolean isScrolledDownCompact = false;

	private boolean isReceiverRegistered = false;
	private boolean isAuthListenerRegistered = false;
	private Application appContext;
	private int startedActivityCount = 0;
	private WeakReference<Activity> currentActivityRef = new WeakReference<>(null);

	public static synchronized DongflixPlayerManager getInstance() {
		if (instance == null) {
			instance = new DongflixPlayerManager();
		}
		return instance;
	}

	public void initWithApplication(Application app) {
		if (appContext != null) return;
		appContext = app;
		createNotificationChannel(app);
		registerNotificationReceiver(app);
		registerAuthLogoutListener(app);

		app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
			@Override
			public void onActivityStarted(Activity activity) {
				startedActivityCount++;
			}

			@Override
			public void onActivityStopped(Activity activity) {
				startedActivityCount = Math.max(0, startedActivityCount - 1);
				if (startedActivityCount == 0 && sharedMediaPlayer != null) {
					try {
						if (sharedMediaPlayer.isPlaying()) {
							sharedMediaPlayer.pause();
							if (isMiniPlayerActive) {
								updatePlaybackNotification(activity);
							}
						}
					} catch (Exception ignored) {}
				}
			}

			@Override
			public void onActivityResumed(Activity activity) {
				currentActivityRef = new WeakReference<>(activity);
				if (FirebaseAuth.getInstance().getCurrentUser() == null) {
					if (isMiniPlayerActive || sharedMediaPlayer != null) {
						stopAndCloseEverything(activity);
					}
					return;
				}
				if (activity instanceof WatchActivity) {
					removeMiniPlayerFromActivity(activity);
				} else if (isMiniPlayerActive && sharedMediaPlayer != null) {
					attachMiniPlayerToActivity(activity);
					updatePlaybackNotification(activity);
				}
			}

			@Override public void onActivityCreated(Activity activity, Bundle savedInstanceState) {}
			@Override public void onActivityPaused(Activity activity) {}
			@Override public void onActivitySaveInstanceState(Activity activity, Bundle outState) {}
			@Override
			public void onActivityDestroyed(Activity activity) {
				if (currentActivityRef.get() == activity) {
					currentActivityRef.clear();
				}
			}
		});
	}

	private void registerAuthLogoutListener(final Application app) {
		if (isAuthListenerRegistered) return;
		try {
			FirebaseAuth.getInstance().addAuthStateListener(new FirebaseAuth.AuthStateListener() {
				@Override
				public void onAuthStateChanged(@NonNull FirebaseAuth firebaseAuth) {
					if (firebaseAuth.getCurrentUser() == null) {
						Activity activeAct = currentActivityRef.get();
						if (activeAct != null && !activeAct.isFinishing() && !activeAct.isDestroyed()) {
							stopAndCloseEverything(activeAct);
						} else {
							stopAndCloseEverything(app);
						}
					}
				}
			});
			isAuthListenerRegistered = true;
		} catch (Exception ignored) {}
	}

	private void createNotificationChannel(Context ctx) {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			NotificationChannel channel = new NotificationChannel(
				CHANNEL_ID,
				"Pemutar Video Dongflix",
				NotificationManager.IMPORTANCE_LOW
			);
			channel.setDescription("Kontrol pemutaran Dongflix");
			channel.setShowBadge(false);
			NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
			if (nm != null) nm.createNotificationChannel(channel);
		}
	}

	private void registerNotificationReceiver(Context ctx) {
		if (isReceiverRegistered) return;
		IntentFilter filter = new IntentFilter();
		filter.addAction(ACTION_TOGGLE_PLAY);
		filter.addAction(ACTION_CLOSE_PLAYER);

		BroadcastReceiver receiver = new BroadcastReceiver() {
			@Override
			public void onReceive(Context context, Intent intent) {
				String action = intent.getAction();
				if (ACTION_TOGGLE_PLAY.equals(action)) {
					if (sharedMediaPlayer != null) {
						try {
							if (sharedMediaPlayer.isPlaying()) {
								sharedMediaPlayer.pause();
							} else {
								sharedMediaPlayer.start();
							}
							updatePlaybackNotification(context);
						} catch (Exception ignored) {}
					}
				} else if (ACTION_CLOSE_PLAYER.equals(action)) {
					stopAndCloseEverything(context);
				}
			}
		};

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
			ctx.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
		} else {
			ctx.registerReceiver(receiver, filter);
		}
		isReceiverRegistered = true;
	}

	public void updatePlaybackNotification(Context ctx) {
		if (!isMiniPlayerActive || sharedMediaPlayer == null || ctx == null) return;

		boolean isPlaying = false;
		try {
			isPlaying = sharedMediaPlayer.isPlaying();
		} catch (Exception ignored) {}

		Intent openWatchIntent = new Intent(ctx, WatchActivity.class);
		openWatchIntent.putExtra("slug", activeSlug);
		openWatchIntent.putExtra("resume_mini_player", true);
		openWatchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

		int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
			? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
			: PendingIntent.FLAG_UPDATE_CURRENT;

		PendingIntent contentPi = PendingIntent.getActivity(ctx, 100, openWatchIntent, flags);

		PendingIntent togglePi = PendingIntent.getBroadcast(
			ctx, 101, new Intent(ACTION_TOGGLE_PLAY).setPackage(ctx.getPackageName()), flags
		);
		PendingIntent closePi = PendingIntent.getBroadcast(
			ctx, 102, new Intent(ACTION_CLOSE_PLAYER).setPackage(ctx.getPackageName()), flags
		);

		String subText = activeEpisodeLabel.isEmpty() ? "Sedang memutar" : "Episode " + activeEpisodeLabel;

		NotificationCompat.Builder builder = new NotificationCompat.Builder(ctx, CHANNEL_ID)
			.setSmallIcon(R.drawable.ic_play1)
			.setContentTitle(activeTitle.isEmpty() ? "Dongflix" : activeTitle)
			.setContentText(subText)
			.setContentIntent(contentPi)
			.setOngoing(isPlaying)
			.setOnlyAlertOnce(true)
			.setPriority(NotificationCompat.PRIORITY_LOW)
			.addAction(
				isPlaying ? R.drawable.ic_pause : R.drawable.ic_play1,
				isPlaying ? "Jeda" : "Putar",
				togglePi
			)
			.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Tutup", closePi);

		NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
		if (nm != null) {
			nm.notify(NOTIF_ID, builder.build());
		}
	}

	public void clearCache() {
		cachedAllCatalogJson = "";
		cachedEpisodesJson = "";
		activeSlug = "";
		activeTitle = "";
		activeEpisodeLabel = "";
		activeCoverUrl = "";
		activeStreamUrl = "";
		activeEpisodeIndex = 0;
		activeEpisodeList.clear();
		activeServerName = "";
		activeSelectedServerIndex = 0;
		activeServerNames.clear();
		activeServerUrls.clear();
		activeQualityNames.clear();
		activeQualityUrls.clear();
		activeSelectedQualityIndex = 0;
		activeIsAutoQuality = true;
	}

	public void stopAndCloseEverything(Context ctx) {
		isMiniPlayerActive = false;
		isScrolledDownCompact = false;
		clearCache();
		if (sharedMediaPlayer != null) {
			try {
				if (sharedMediaPlayer.isPlaying()) sharedMediaPlayer.stop();
				sharedMediaPlayer.reset();
				sharedMediaPlayer.release();
			} catch (Exception ignored) {}
			sharedMediaPlayer = null;
		}
		if (ctx != null) {
			NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
			if (nm != null) nm.cancel(NOTIF_ID);
		}

		Activity targetAct = (ctx instanceof Activity) ? (Activity) ctx : currentActivityRef.get();
		if (targetAct != null && !targetAct.isFinishing() && !targetAct.isDestroyed()) {
			removeMiniPlayerFromActivity(targetAct);
			if (targetAct instanceof MainActivity) {
				((MainActivity) targetAct).resetNavbarToExpanded();
			}
		}
	}

	public void removeMiniPlayerFromActivity(Activity activity) {
		if (activity == null) return;
		ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
		View existing = decor.findViewWithTag("DONGFLIX_MINI_PLAYER");
		if (existing != null && existing.getParent() instanceof ViewGroup) {
			((ViewGroup) existing.getParent()).removeView(existing);
		}
		FrameLayout inlineSlot = activity.findViewById(R.id.mini_player_inline_slot);
		if (inlineSlot != null) {
			inlineSlot.removeAllViews();
			inlineSlot.setVisibility(View.GONE);
		}
	}

	public void setCompactScrollMode(Activity activity, boolean compact) {
		if (activity == null) return;
		if (!isMiniPlayerActive || sharedMediaPlayer == null) {
			isScrolledDownCompact = false;
			return;
		}
		isScrolledDownCompact = compact;
		attachMiniPlayerToActivity(activity);
	}

	private void applyCenterCropMatrix(TextureView tv, int viewW, int viewH) {
		if (tv == null || viewW <= 0 || viewH <= 0) return;
		int vidW = 16;
		int vidH = 9;
		if (sharedMediaPlayer != null) {
			try {
				int mw = sharedMediaPlayer.getVideoWidth();
				int mh = sharedMediaPlayer.getVideoHeight();
				if (mw > 0 && mh > 0) {
					vidW = mw;
					vidH = mh;
				}
			} catch (Exception ignored) {}
		}

		float scaleX = 1f;
		float scaleY = 1f;
		float vidRatio = (float) vidW / (float) vidH;
		float viewRatio = (float) viewW / (float) viewH;

		if (vidRatio > viewRatio) {
			scaleX = vidRatio / viewRatio;
		} else if (viewRatio > vidRatio) {
			scaleY = viewRatio / vidRatio;
		}

		Matrix matrix = new Matrix();
		matrix.setScale(scaleX, scaleY, viewW / 2f, viewH / 2f);
		tv.setTransform(matrix);
	}

	private View buildFloatingMiniPlayerBox(final Activity activity) {
		final float d = activity.getResources().getDisplayMetrics().density;
		final int boxW = (int) (198 * d);
		final int boxH = (int) (116 * d);

		final FrameLayout outer = new FrameLayout(activity);
		outer.setTag("DONGFLIX_MINI_PLAYER");

		final FrameLayout videoCard = new FrameLayout(activity);
		FrameLayout.LayoutParams vcLp = new FrameLayout.LayoutParams(boxW, boxH);
		videoCard.setLayoutParams(vcLp);
		videoCard.setBackgroundColor(Color.BLACK);
		videoCard.setOutlineProvider(new ViewOutlineProvider() {
			@Override
			public void getOutline(View view, Outline outline) {
				outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), 14 * d);
			}
		});
		videoCard.setClipToOutline(true);

		final TextureView miniTexture = new TextureView(activity);
		miniTexture.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		miniTexture.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
			@Override
			public void onSurfaceTextureAvailable(SurfaceTexture surface, int width, int height) {
				applyCenterCropMatrix(miniTexture, width > 0 ? width : boxW, height > 0 ? height : boxH);
				if (sharedMediaPlayer != null) {
					try {
						sharedMediaPlayer.setSurface(new Surface(surface));
					} catch (Exception ignored) {}
				}
			}
			@Override
			public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int h) {
				applyCenterCropMatrix(miniTexture, w, h);
			}
			@Override public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { return true; }
			@Override public void onSurfaceTextureUpdated(SurfaceTexture s) {
				applyCenterCropMatrix(miniTexture, miniTexture.getWidth(), miniTexture.getHeight());
			}
		});
		videoCard.addView(miniTexture);

		// Overlay kontrol di dalam kartu (expand + close + play/pause + judul)
		View scrim = new View(activity);
		scrim.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		scrim.setBackgroundColor(Color.parseColor("#44000000"));
		videoCard.addView(scrim);

		// Tombol Expand & Close di kanan atas kartu
		LinearLayout topControls = new LinearLayout(activity);
		topControls.setOrientation(LinearLayout.HORIZONTAL);
		topControls.setGravity(Gravity.CENTER_VERTICAL);
		FrameLayout.LayoutParams tcLp = new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END
		);
		tcLp.setMargins(0, (int) (6 * d), (int) (6 * d), 0);
		topControls.setLayoutParams(tcLp);

		ImageView btnExpand = new ImageView(activity);
		int ctrlPx = (int) (24 * d);
		LinearLayout.LayoutParams expLp = new LinearLayout.LayoutParams(ctrlPx, ctrlPx);
		expLp.rightMargin = (int) (4 * d);
		btnExpand.setLayoutParams(expLp);
		btnExpand.setPadding((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
		btnExpand.setImageResource(android.R.drawable.ic_menu_crop);
		btnExpand.setColorFilter(Color.WHITE);
		btnExpand.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				openFullWatchActivity(activity);
			}
		});

		TextView btnClose = new TextView(activity);
		btnClose.setLayoutParams(new LinearLayout.LayoutParams(ctrlPx, ctrlPx));
		btnClose.setGravity(Gravity.CENTER);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.WHITE);
		btnClose.setTextSize(12.5f);
		btnClose.setTypeface(null, Typeface.BOLD);
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				stopAndCloseEverything(activity);
			}
		});

		topControls.addView(btnExpand);
		topControls.addView(btnClose);
		videoCard.addView(topControls);

		// Tombol Play/Pause di tengah kartu
		final ImageView btnPlayCenter = new ImageView(activity);
		int playSz = (int) (34 * d);
		FrameLayout.LayoutParams pcLp = new FrameLayout.LayoutParams(playSz, playSz, Gravity.CENTER);
		btnPlayCenter.setLayoutParams(pcLp);
		btnPlayCenter.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
		btnPlayCenter.setColorFilter(Color.WHITE);
		boolean playingNow = false;
		try { playingNow = sharedMediaPlayer != null && sharedMediaPlayer.isPlaying(); } catch (Exception ignored) {}
		btnPlayCenter.setImageResource(playingNow ? R.drawable.ic_pause : R.drawable.ic_play1);
		btnPlayCenter.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (sharedMediaPlayer != null) {
					try {
						if (sharedMediaPlayer.isPlaying()) {
							sharedMediaPlayer.pause();
							btnPlayCenter.setImageResource(R.drawable.ic_play1);
						} else {
							sharedMediaPlayer.start();
							btnPlayCenter.setImageResource(R.drawable.ic_pause);
						}
						btnPlayCenter.setColorFilter(Color.WHITE);
						updatePlaybackNotification(activity);
					} catch (Exception ignored) {}
				}
			}
		});
		videoCard.addView(btnPlayCenter);

		// Label judul di bagian bawah kartu
		TextView tvTitle = new TextView(activity);
		FrameLayout.LayoutParams ttLp = new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
		);
		tvTitle.setLayoutParams(ttLp);
		tvTitle.setPadding((int) (8 * d), (int) (4 * d), (int) (8 * d), (int) (6 * d));
		tvTitle.setText(activeTitle.isEmpty() ? "Dongflix" : activeTitle);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(11f);
		tvTitle.setTypeface(null, Typeface.BOLD);
		tvTitle.setMaxLines(1);
		tvTitle.setEllipsize(TextUtils.TruncateAt.END);
		videoCard.addView(tvTitle);

		// Geser kartu mengambang secara bebas
		final float[] dragState = new float[4]; // [downRawX, downRawY, initTx, initTy]
		videoCard.setOnTouchListener(new View.OnTouchListener() {
			@Override
			public boolean onTouch(View v, MotionEvent ev) {
				switch (ev.getActionMasked()) {
					case MotionEvent.ACTION_DOWN:
						dragState[0] = ev.getRawX();
						dragState[1] = ev.getRawY();
						dragState[2] = outer.getTranslationX();
						dragState[3] = outer.getTranslationY();
						return false;
					case MotionEvent.ACTION_MOVE:
						float dx = ev.getRawX() - dragState[0];
						float dy = ev.getRawY() - dragState[1];
						if (Math.abs(dx) > (8 * d) || Math.abs(dy) > (8 * d)) {
							outer.setTranslationX(dragState[2] + dx);
							outer.setTranslationY(dragState[3] + dy);
							return true;
						}
						break;
				}
				return false;
			}
		});

		outer.addView(videoCard);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			outer.setElevation(26f);
		}
		return outer;
	}

	private void openFullWatchActivity(Activity activity) {
		Intent intent = new Intent(activity, WatchActivity.class);
		intent.putExtra("slug", activeSlug);
		intent.putExtra("resume_mini_player", true);
		activity.startActivity(intent);
		activity.overridePendingTransition(R.anim.slide_up_enter, R.anim.no_anim);
	}

	public void attachMiniPlayerToActivity(final Activity activity) {
		if (activity == null) return;
		if (!isMiniPlayerActive || sharedMediaPlayer == null) return;
		if (FirebaseAuth.getInstance().getCurrentUser() == null) {
			stopAndCloseEverything(activity);
			return;
		}

		removeMiniPlayerFromActivity(activity);
		float d = activity.getResources().getDisplayMetrics().density;

		ViewGroup contentRoot = activity.findViewById(android.R.id.content);
		if (contentRoot == null) return;

		View floatingBox = buildFloatingMiniPlayerBox(activity);
		FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT,
			ViewGroup.LayoutParams.WRAP_CONTENT,
			Gravity.BOTTOM | Gravity.END
		);
		lp.setMargins(0, 0, (int) (14 * d), (int) (102 * d));
		contentRoot.addView(floatingBox, lp);
	}

	public static void setupDarkBlurView(Context ctx, BlurView blurView, ViewGroup rootContainer, float radius) {
		if (ctx == null || blurView == null || rootContainer == null) return;
		try {
			Drawable winBg = ctx instanceof Activity
				? ((Activity) ctx).getWindow().getDecorView().getBackground() : null;
			blurView.setupWith(rootContainer, new RenderScriptBlur(ctx))
				.setFrameClearDrawable(winBg)
				.setBlurRadius(Math.max(4f, Math.min(25f, radius)))
				.setBlurEnabled(true);
			blurView.setOverlayColor(Color.parseColor("#D9080A0F"));
		} catch (Throwable ignored) {
			blurView.setBackgroundColor(Color.parseColor("#E6080A0F"));
		}
	}
}
