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
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import com.google.firebase.auth.FirebaseAuth;
import eightbitlab.com.blurview.BlurAlgorithm;
import eightbitlab.com.blurview.BlurView;
import eightbitlab.com.blurview.RenderEffectBlur;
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

	public DongflixExoPlayer sharedMediaPlayer;
	public boolean isMiniPlayerActive = false;
	public boolean userPausedMiniPlayer = false;
	public int anchorPlaybackPosMs = -1;
	public long anchorElapsedMs = 0L;
	public int lastBufferPercent = 0;
	private TextureView sharedMiniTexture;
	private Surface sharedMiniSurface;
	private android.support.v4.media.session.MediaSessionCompat mediaSession;
	private android.graphics.Bitmap cachedNotifCover;
	private String cachedNotifCoverUrl = "";

	public String activeSlug = "";
	public String activeTitle = "";
	public String activeEpisodeLabel = "";
	public String activeCoverUrl = "";
	public String activeStreamUrl = "";
	public int activeEpisodeIndex = 0;
	public ArrayList<HashMap<String, Object>> activeEpisodeList = new ArrayList<>();

	public String cachedAllCatalogJson = "";
	public String cachedDetailSlug = "";
	public String cachedDetailTitle = "";
	public String cachedDetailCover = "";
	public String cachedDetailSynopsis = "";
	public String cachedDetailGenres = "";
	public String cachedDetailStatus = "";
	public String cachedDetailYear = "";
	public ArrayList<HashMap<String, Object>> cachedEpisodeList = new ArrayList<>();
	public String cachedEpisodesJson = "";
	public String cachedCommentsSlug = "";
	public ArrayList<HashMap<String, Object>> cachedMainComments = new ArrayList<>();
	public HashMap<String, java.util.List<HashMap<String, Object>>> cachedRepliesByParent = new HashMap<>();
	public HashMap<String, java.util.Set<String>> cachedCommentLikes = new HashMap<>();
	public int cachedCommentsTotalCount = 0;
	public boolean hasCachedComments = false;
	public String cachedDetailDurationText = "";
	public String cachedStatsSlug = "";
	public long cachedLikeCount = 0L;
	public long cachedDislikeCount = 0L;
	public long cachedViewsCount = 0L;
	public String cachedUserReaction = "";
	public boolean cachedIsFavoriteSaved = false;
	public boolean hasCachedStats = false;
	public HashMap<String, HashMap<String, String>> cachedUserProfileMap = new HashMap<>();
	public ArrayList<String> cachedStickerList = new ArrayList<>();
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
	private WeakReference<Activity> previousNonWatchRef = new WeakReference<>(null);
	private WeakReference<Activity> minimizedWatchRef = new WeakReference<>(null);
	private WeakReference<Activity> miniPlayerHostRef = new WeakReference<>(null);
	private WeakReference<ImageView> miniPlayBtnRef = new WeakReference<>(null);
	private boolean keepPlayingAcrossSwitch = false;
	private final android.os.Handler lifecycleHandler = new android.os.Handler(android.os.Looper.getMainLooper());
	private Runnable pendingBackgroundPauseRunnable;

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
				if (pendingBackgroundPauseRunnable != null) {
					lifecycleHandler.removeCallbacks(pendingBackgroundPauseRunnable);
					pendingBackgroundPauseRunnable = null;
				}
			}

			@Override
			public void onActivityStopped(final Activity activity) {
				startedActivityCount = Math.max(0, startedActivityCount - 1);
			}

			@Override
			public void onActivityResumed(Activity activity) {
				currentActivityRef = new WeakReference<>(activity);
				if (!(activity instanceof WatchActivity) && !(activity instanceof SplashActivity) && !(activity instanceof LoginActivity)) {
					previousNonWatchRef = new WeakReference<>(activity);
				}
				if (FirebaseAuth.getInstance().getCurrentUser() == null) {
					if (isMiniPlayerActive || sharedMediaPlayer != null) {
						stopAndCloseEverything(activity);
					}
					return;
				}
				if (activity instanceof WatchActivity || activity instanceof ChatActivity || activity instanceof SplashActivity || activity instanceof LoginActivity) {
					removeMiniPlayerFromActivity(activity);
				} else if (isMiniPlayerActive && sharedMediaPlayer != null) {
					attachMiniPlayerToActivity(activity);
					ensureMiniPlayerPlaying(activity);
					lifecycleHandler.postDelayed(new Runnable() {
						@Override
						public void run() {
							Activity cur = currentActivityRef.get();
							if (cur != null && !(cur instanceof WatchActivity)) {
								ensureMiniPlayerPlaying(cur);
							}
						}
					}, 220L);
				}
			}

			@Override public void onActivityCreated(Activity activity, Bundle savedInstanceState) {}
			@Override
			public void onActivityPaused(Activity activity) {
				if (isMiniPlayerActive && sharedMediaPlayer != null && !(activity instanceof WatchActivity)) {
					try {
						keepPlayingAcrossSwitch = sharedMediaPlayer.isPlaying();
					} catch (Exception ignored) {}
				}
			}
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
								userPausedMiniPlayer = true;
								keepPlayingAcrossSwitch = false;
							} else {
								sharedMediaPlayer.start();
								userPausedMiniPlayer = false;
								keepPlayingAcrossSwitch = true;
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
			ctx.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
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

		ImageView miniBtn = miniPlayBtnRef.get();
		if (miniBtn != null) {
			try {
				miniBtn.setImageResource(isPlaying ? R.drawable.ic_pause : R.drawable.ic_play1);
				miniBtn.setColorFilter(Color.WHITE);
			} catch (Exception ignored) {}
		}

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
			&& ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
				!= android.content.pm.PackageManager.PERMISSION_GRANTED) {
			return;
		}

		Intent openWatchIntent = new Intent(ctx, WatchActivity.class);
		openWatchIntent.putExtra("slug", activeSlug);
		openWatchIntent.putExtra("resume_mini_player", true);
		openWatchIntent.putExtra("from_mini_player", true);
		openWatchIntent.putExtra("skip_reload", true);
		openWatchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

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

		String subText = activeEpisodeLabel.isEmpty() ? "Dongflix" : "Episode " + activeEpisodeLabel;

		// Ensure MediaSessionCompat for YouTube-style MediaStyle notification
		if (mediaSession == null) {
			try {
				mediaSession = new android.support.v4.media.session.MediaSessionCompat(ctx.getApplicationContext(), "DongflixMedia");
				mediaSession.setCallback(new android.support.v4.media.session.MediaSessionCompat.Callback() {
					@Override
					public void onPlay() {
						if (sharedMediaPlayer != null) {
							try {
								sharedMediaPlayer.start();
								userPausedMiniPlayer = false;
								updatePlaybackNotification(appContext != null ? appContext : ctx);
							} catch (Throwable ignored) {}
						}
					}
					@Override
					public void onPause() {
						if (sharedMediaPlayer != null) {
							try {
								if (sharedMediaPlayer.isPlaying()) sharedMediaPlayer.pause();
								userPausedMiniPlayer = true;
								updatePlaybackNotification(appContext != null ? appContext : ctx);
							} catch (Throwable ignored) {}
						}
					}
				});
				mediaSession.setActive(true);
			} catch (Throwable ignored) {}
		}

		long posMs = 0L;
		long durMs = 0L;
		try {
			posMs = sharedMediaPlayer.getCurrentPosition();
			durMs = sharedMediaPlayer.getDuration();
		} catch (Throwable ignored) {}

		if (mediaSession != null) {
			try {
				android.support.v4.media.MediaMetadataCompat.Builder meta = new android.support.v4.media.MediaMetadataCompat.Builder()
					.putString(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_TITLE, activeTitle.isEmpty() ? "Dongflix" : activeTitle)
					.putString(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_ARTIST, subText);
				if (durMs > 0L) {
					meta.putLong(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_DURATION, durMs);
				}
				if (cachedNotifCover != null && !cachedNotifCover.isRecycled()) {
					meta.putBitmap(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_ALBUM_ART, cachedNotifCover);
				}
				mediaSession.setMetadata(meta.build());
				mediaSession.setPlaybackState(
					new android.support.v4.media.session.PlaybackStateCompat.Builder()
						.setActions(android.support.v4.media.session.PlaybackStateCompat.ACTION_PLAY
							| android.support.v4.media.session.PlaybackStateCompat.ACTION_PAUSE
							| android.support.v4.media.session.PlaybackStateCompat.ACTION_PLAY_PAUSE)
						.setState(
							isPlaying
								? android.support.v4.media.session.PlaybackStateCompat.STATE_PLAYING
								: android.support.v4.media.session.PlaybackStateCompat.STATE_PAUSED,
							posMs,
							1.0f
						)
						.build()
				);
			} catch (Throwable ignored) {}
		}

		// Load cover artwork asynchronously for YouTube-style large icon
		if (activeCoverUrl != null && !activeCoverUrl.trim().isEmpty() && !activeCoverUrl.trim().equals(cachedNotifCoverUrl)) {
			final String targetCov = activeCoverUrl.trim();
			cachedNotifCoverUrl = targetCov;
			cachedNotifCover = null;
			try {
				com.bumptech.glide.Glide.with(ctx.getApplicationContext())
					.asBitmap()
					.load(android.net.Uri.parse(targetCov))
					.into(new com.bumptech.glide.request.target.CustomTarget<android.graphics.Bitmap>() {
						@Override
						public void onResourceReady(@NonNull android.graphics.Bitmap resource,
							com.bumptech.glide.request.transition.Transition<? super android.graphics.Bitmap> transition) {
							cachedNotifCover = resource;
							if (isMiniPlayerActive && sharedMediaPlayer != null) {
								updatePlaybackNotification(appContext != null ? appContext : ctx);
							}
						}
						@Override
						public void onLoadCleared(Drawable placeholder) {}
					});
			} catch (Throwable ignored) {}
		}

		NotificationCompat.Builder builder = new NotificationCompat.Builder(ctx, CHANNEL_ID)
			.setSmallIcon(R.drawable.ic_play1)
			.setColor(Color.parseColor("#0B0C10"))
			.setContentTitle(activeTitle.isEmpty() ? "Dongflix" : activeTitle)
			.setContentText(subText)
			.setSubText("Dongflix")
			.setContentIntent(contentPi)
			.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
			.setOngoing(isMiniPlayerActive)
			.setSilent(true)
			.setOnlyAlertOnce(true)
			.setPriority(NotificationCompat.PRIORITY_DEFAULT)
			.addAction(
				isPlaying ? R.drawable.ic_pause : R.drawable.ic_play1,
				isPlaying ? "Jeda" : "Putar",
				togglePi
			)
			.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Tutup", closePi);

		if (cachedNotifCover != null && !cachedNotifCover.isRecycled()) {
			builder.setLargeIcon(cachedNotifCover);
		}
		if (mediaSession != null) {
			builder.setStyle(
				new androidx.media.app.NotificationCompat.MediaStyle()
					.setMediaSession(mediaSession.getSessionToken())
					.setShowActionsInCompactView(0, 1)
			);
		}

		NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
		if (nm != null) {
			nm.notify(NOTIF_ID, builder.build());
		}
	}

	public void clearCache() {
		cachedAllCatalogJson = "";
		cachedDetailSlug = "";
		cachedDetailTitle = "";
		cachedDetailCover = "";
		cachedDetailSynopsis = "";
		cachedDetailGenres = "";
		cachedDetailStatus = "";
		cachedDetailYear = "";
		cachedEpisodeList.clear();
		cachedEpisodesJson = "";
		cachedCommentsSlug = "";
		cachedMainComments.clear();
		cachedRepliesByParent.clear();
		cachedCommentLikes.clear();
		cachedCommentsTotalCount = 0;
		hasCachedComments = false;
		cachedDetailDurationText = "";
		cachedStatsSlug = "";
		cachedLikeCount = 0L;
		cachedDislikeCount = 0L;
		cachedViewsCount = 0L;
		cachedUserReaction = "";
		cachedIsFavoriteSaved = false;
		hasCachedStats = false;
		cachedUserProfileMap.clear();
		cachedStickerList.clear();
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

	private void ensureMiniPlayerPlaying(Activity activity) {
		if (!isMiniPlayerActive || sharedMediaPlayer == null) return;
		if (!userPausedMiniPlayer) {
			try {
				if (!sharedMediaPlayer.isPlaying()) {
					sharedMediaPlayer.start();
				}
			} catch (Throwable ignored) {}
		}
		if (activity != null) {
			updatePlaybackNotification(activity);
		}
	}

	public void releasePersistentMiniSurface() {
		if (sharedMiniTexture != null) {
			try {
				if (sharedMiniTexture.getParent() instanceof ViewGroup) {
					((ViewGroup) sharedMiniTexture.getParent()).removeView(sharedMiniTexture);
				}
			} catch (Throwable ignored) {}
			sharedMiniTexture = null;
		}
		if (sharedMiniSurface != null) {
			try { sharedMiniSurface.release(); } catch (Throwable ignored) {}
			sharedMiniSurface = null;
		}
	}

	public void minimizeWatchActivity(Activity watchActivity) {
		if (watchActivity == null) return;
		minimizedWatchRef.clear();
		Activity prev = previousNonWatchRef.get();
		boolean hasPrev = prev != null && !prev.isFinishing() && !prev.isDestroyed() && !(prev instanceof WatchActivity);
		if (!hasPrev) {
			Intent i = new Intent(watchActivity, MainActivity.class);
			i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP);
			watchActivity.startActivity(i);
		}
		watchActivity.finish();
		watchActivity.overridePendingTransition(R.anim.no_anim, R.anim.slide_down_exit);
	}

	public void stopAndCloseEverything(Context ctx) {
		Activity minWatch = minimizedWatchRef.get();
		if (minWatch != null && minWatch != ctx && !minWatch.isFinishing() && !minWatch.isDestroyed()) {
			try {
				minWatch.finish();
			} catch (Throwable ignored) {}
		}
		minimizedWatchRef.clear();
		isMiniPlayerActive = false;
		isScrolledDownCompact = false;
		userPausedMiniPlayer = false;
		clearCache();
		if (sharedMediaPlayer != null) {
			try {
				sharedMediaPlayer.setSurface(null);
			} catch (Throwable ignored) {}
			try {
				if (sharedMediaPlayer.isPlaying()) sharedMediaPlayer.stop();
				sharedMediaPlayer.reset();
				sharedMediaPlayer.release();
			} catch (Exception ignored) {}
			sharedMediaPlayer = null;
		}
		releasePersistentMiniSurface();
		if (mediaSession != null) {
			try {
				mediaSession.setActive(false);
				mediaSession.release();
			} catch (Throwable ignored) {}
			mediaSession = null;
		}
		cachedNotifCover = null;
		cachedNotifCoverUrl = "";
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
		ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
		View existing = decor.findViewWithTag("DONGFLIX_MINI_PLAYER");
		if (existing != null) {
			float d = activity.getResources().getDisplayMetrics().density;
			if (existing.getLayoutParams() instanceof FrameLayout.LayoutParams) {
				FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) existing.getLayoutParams();
				View bottomNav = activity.findViewById(R.id.navbar_wrapper);
				int sideMarginPx = (activity instanceof MainActivity) && bottomNav != null && bottomNav.getPaddingLeft() > 0
					? bottomNav.getPaddingLeft()
					: ((activity instanceof MainActivity) ? (int) (26 * d) : (int) (18 * d));
				int targetRight = (compact && activity instanceof MainActivity)
					? (sideMarginPx + (int) (74 * d))
					: sideMarginPx;
				if (lp.rightMargin != targetRight) {
					lp.rightMargin = targetRight;
					existing.setLayoutParams(lp);
				}
			}
			float targetY = (compact && activity instanceof MainActivity) ? (82f * d) : 0f;
			existing.animate().cancel();
			existing.animate()
				.translationY(targetY)
				.setDuration(180L)
				.setInterpolator(new DecelerateInterpolator())
				.start();
		}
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

	public void openMiniPlayerImmediately(Activity activity) {
		if (activity == null || sharedMediaPlayer == null) return;
		if (!activity.getSharedPreferences("dongflix_prefs", Context.MODE_PRIVATE).getBoolean("mini_player_enabled", true)) {
			stopAndCloseEverything(activity);
			return;
		}
		isMiniPlayerActive = true;
		attachMiniPlayerToActivity(activity);
		updatePlaybackNotification(activity);
	}

	private void resumeWithoutReload(Activity activity) {
		resumeWithoutReload(activity, true);
	}

	private void resumeWithoutReload(Activity activity, boolean animate) {
		if (activity == null) return;
		isMiniPlayerActive = false;
		isScrolledDownCompact = false;
		keepPlayingAcrossSwitch = false;

		if (sharedMediaPlayer != null) {
			try {
				if (!sharedMediaPlayer.isPlaying()) {
					sharedMediaPlayer.start();
				}
				userPausedMiniPlayer = false;
				anchorPlaybackPosMs = sharedMediaPlayer.getCurrentPosition();
				anchorElapsedMs = android.os.SystemClock.elapsedRealtime();
			} catch (Exception ignored) {}
		}
		if (mediaSession != null) {
			try {
				mediaSession.setActive(false);
				mediaSession.release();
			} catch (Throwable ignored) {}
			mediaSession = null;
		}
		cachedNotifCover = null;
		cachedNotifCoverUrl = "";

		Intent intent = new Intent(activity, WatchActivity.class);
		intent.putExtra("slug", activeSlug);
		intent.putExtra("resume_mini_player", true);
		intent.putExtra("from_mini_player", true);
		intent.putExtra("skip_reload", true);
		intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP);
		activity.startActivity(intent);
		if (animate) {
			activity.overridePendingTransition(R.anim.slide_up_enter, R.anim.no_anim);
		} else {
			activity.overridePendingTransition(R.anim.no_anim, R.anim.no_anim);
		}

		removeMiniPlayerFromActivity(activity);
		NotificationManager nm = (NotificationManager) activity.getSystemService(Context.NOTIFICATION_SERVICE);
		if (nm != null) nm.cancel(NOTIF_ID);
	}

	public static void configureGlassBlur(Activity activity, BlurView blurView, float radius) {
		if (activity == null || blurView == null) return;
		blurView.setVisibility(View.VISIBLE);
		if (ThemeAccentHelper.isLiteModeEnabled(activity)) {
			blurView.setBlurEnabled(false);
			blurView.setBackgroundColor(Color.parseColor("#E610131A"));
			return;
		}
		try {
			ViewGroup root = activity.findViewById(R.id.root_main_container);
			if (root == null && activity.getWindow().getDecorView() instanceof ViewGroup) {
				root = (ViewGroup) activity.getWindow().getDecorView();
			}
			if (root != null) {
				Drawable winBg = activity.getWindow().getDecorView().getBackground();
				boolean useRenderEffect = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
				BlurAlgorithm algo = useRenderEffect ? new RenderEffectBlur() : new RenderScriptBlur(activity);
				float maxRadius = useRenderEffect ? 25f : 20f;
				blurView.setupWith(root, algo)
					.setFrameClearDrawable(winBg)
					.setBlurRadius(Math.max(4f, Math.min(maxRadius, radius)))
					.setBlurEnabled(true);
				blurView.setOverlayColor(Color.parseColor("#4D10131A"));
				return;
			}
		} catch (Throwable ignored) {}
		blurView.setBackgroundColor(Color.parseColor("#E610131A"));
	}

	private View buildMiniPlayerPillView(final Activity activity, final boolean isInlineCompact) {
		float d = activity.getResources().getDisplayMetrics().density;

		final FrameLayout glassRoot = new FrameLayout(activity);
		glassRoot.setTag("DONGFLIX_MINI_PLAYER");
		GradientDrawable pillStroke = new GradientDrawable();
		pillStroke.setColor(Color.TRANSPARENT);
		pillStroke.setCornerRadius(1000f);
		pillStroke.setStroke(1, Color.parseColor("#12FFFFFF"));
		glassRoot.setBackground(null);
		glassRoot.setForeground(pillStroke);
		glassRoot.setOutlineProvider(new ViewOutlineProvider() {
			@Override
			public void getOutline(View view, Outline outline) {
				outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), 1000f);
			}
		});
		glassRoot.setClipToOutline(true);

		BlurView miniBlur = new BlurView(activity);
		miniBlur.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		configureGlassBlur(activity, miniBlur, 24f);
		glassRoot.addView(miniBlur);

		LinearLayout row = new LinearLayout(activity);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		int hPad = isInlineCompact ? (int) (8 * d) : (int) (10 * d);
		int vPad = isInlineCompact ? (int) (6 * d) : (int) (8 * d);
		row.setPadding(hPad, vPad, hPad, vPad);
		glassRoot.addView(row);

		final androidx.cardview.widget.CardView thumbCard = new androidx.cardview.widget.CardView(activity);
		final int thumbW = isInlineCompact ? (int) (46 * d) : (int) (56 * d);
		final int thumbH = isInlineCompact ? (int) (46 * d) : (int) (46 * d);
		final float thumbRadiusPx = isInlineCompact ? 23f * d : 12f * d;
		thumbCard.setLayoutParams(new LinearLayout.LayoutParams(thumbW, thumbH));
		thumbCard.setRadius(thumbRadiusPx);
		thumbCard.setCardElevation(0f);
		thumbCard.setCardBackgroundColor(Color.parseColor("#0B0C10"));

		if (sharedMiniTexture == null) {
			Context texCtx = appContext != null ? appContext : activity.getApplicationContext();
			sharedMiniTexture = new TextureView(texCtx);
			sharedMiniTexture.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
				@Override
				public void onSurfaceTextureAvailable(SurfaceTexture surface, int width, int height) {
					applyCenterCropMatrix(sharedMiniTexture, width > 0 ? width : thumbW, height > 0 ? height : thumbH);
					if (sharedMiniSurface != null) {
						try { sharedMiniSurface.release(); } catch (Throwable ignored) {}
					}
					sharedMiniSurface = new Surface(surface);
					if (sharedMediaPlayer != null) {
						try {
							sharedMediaPlayer.setSurface(sharedMiniSurface);
							if (anchorPlaybackPosMs > 0 && anchorElapsedMs > 0L) {
								int expectedPos = anchorPlaybackPosMs + (int) Math.max(0L, android.os.SystemClock.elapsedRealtime() - anchorElapsedMs);
								int actualPos = sharedMediaPlayer.getCurrentPosition();
								if (actualPos < expectedPos - 800) {
									if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
										sharedMediaPlayer.seekTo((long) expectedPos, MediaPlayer.SEEK_CLOSEST);
									} else {
										sharedMediaPlayer.seekTo(expectedPos);
									}
								}
								anchorPlaybackPosMs = -1;
							}
							if (!userPausedMiniPlayer && !sharedMediaPlayer.isPlaying()) {
								sharedMediaPlayer.start();
							}
						} catch (Throwable ignored) {}
					}
					keepPlayingAcrossSwitch = false;
				}
				@Override
				public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int h) {
					applyCenterCropMatrix(sharedMiniTexture, w, h);
				}
				@Override
				public boolean onSurfaceTextureDestroyed(SurfaceTexture s) {
					// Preserve TextureView's SurfaceTexture across Activity switches
					return !(isMiniPlayerActive && sharedMediaPlayer != null);
				}
				@Override public void onSurfaceTextureUpdated(SurfaceTexture s) {}
			});
		} else if (sharedMiniTexture.getParent() instanceof ViewGroup) {
			((ViewGroup) sharedMiniTexture.getParent()).removeView(sharedMiniTexture);
		}
		sharedMiniTexture.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT,
			ViewGroup.LayoutParams.MATCH_PARENT
		));
		thumbCard.addView(sharedMiniTexture);
		sharedMiniTexture.post(new Runnable() {
			@Override
			public void run() {
				if (sharedMiniTexture != null) {
					applyCenterCropMatrix(sharedMiniTexture, thumbW, thumbH);
				}
			}
		});
		row.addView(thumbCard);

		LinearLayout infoCol = new LinearLayout(activity);
		infoCol.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		infoLp.setMargins((int) (10 * d), 0, (int) (6 * d), 0);
		infoCol.setLayoutParams(infoLp);

		TextView tvTitle = new TextView(activity);
		tvTitle.setText(activeTitle.isEmpty() ? "Dongflix" : activeTitle);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(isInlineCompact ? 12.5f : 14f);
		tvTitle.setTypeface(null, Typeface.NORMAL);
		tvTitle.setMaxLines(1);
		tvTitle.setEllipsize(TextUtils.TruncateAt.END);
		infoCol.addView(tvTitle);

		TextView tvSub = new TextView(activity);
		tvSub.setText(activeEpisodeLabel.isEmpty() ? "Dongflix" : "Episode " + activeEpisodeLabel);
		tvSub.setTextColor(Color.parseColor("#9CA3AF"));
		tvSub.setTextSize(isInlineCompact ? 10.5f : 12f);
		tvSub.setMaxLines(1);
		tvSub.setEllipsize(TextUtils.TruncateAt.END);
		infoCol.addView(tvSub);

		row.addView(infoCol);

		final ImageView btnMiniPlay = new ImageView(activity);
		miniPlayBtnRef = new WeakReference<>(btnMiniPlay);
		LinearLayout.LayoutParams playLp = new LinearLayout.LayoutParams((int) (34 * d), (int) (34 * d));
		btnMiniPlay.setLayoutParams(playLp);
		btnMiniPlay.setPadding((int) (7 * d), (int) (7 * d), (int) (7 * d), (int) (7 * d));
		btnMiniPlay.setColorFilter(Color.WHITE);
		boolean playingNow = !userPausedMiniPlayer;
		try {
			if (sharedMediaPlayer != null) {
				playingNow = sharedMediaPlayer.isPlaying() || !userPausedMiniPlayer;
			}
		} catch (Exception ignored) {}
		btnMiniPlay.setImageResource(playingNow ? R.drawable.ic_pause : R.drawable.ic_play1);

		btnMiniPlay.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (sharedMediaPlayer != null) {
					try {
						if (sharedMediaPlayer.isPlaying()) {
							sharedMediaPlayer.pause();
							userPausedMiniPlayer = true;
							btnMiniPlay.setImageResource(R.drawable.ic_play1);
						} else {
							sharedMediaPlayer.start();
							userPausedMiniPlayer = false;
							btnMiniPlay.setImageResource(R.drawable.ic_pause);
						}
						btnMiniPlay.setColorFilter(Color.WHITE);
						updatePlaybackNotification(activity);
					} catch (Exception ignored) {}
				}
			}
		});
		row.addView(btnMiniPlay);

		if (!isInlineCompact) {
			ImageView btnClose = new ImageView(activity);
			LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams((int) (30 * d), (int) (30 * d));
			closeLp.leftMargin = (int) (2 * d);
			btnClose.setLayoutParams(closeLp);
			btnClose.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
			btnClose.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);
			btnClose.setColorFilter(Color.parseColor("#CBD5E1"));
			btnClose.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					stopAndCloseEverything(activity);
				}
			});
			row.addView(btnClose);
		}

		final float touchSlopPx = 10f * d;
		final float openThresholdPx = 90f * d;
		final float[] downRawX = new float[]{0f};
		final float[] downRawY = new float[]{0f};
		final float[] lastRawY = new float[]{0f};
		final long[] lastTime = new long[]{0L};
		final float[] velY = new float[]{0f};
		final boolean[] dragging = new boolean[]{false};
		final boolean[] opening = new boolean[]{false};
		final FrameLayout[] expandOverlayRef = new FrameLayout[]{null};
		final GradientDrawable[] expandBgRef = new GradientDrawable[]{null};
		final androidx.cardview.widget.CardView[] expandVideoCardRef = new androidx.cardview.widget.CardView[]{null};
		final View[] expandTitleBlockRef = new View[]{null};
		final int[] screenHRef = new int[]{0};
		final int[] screenWRef = new int[]{0};
		final int[] baseHRef = new int[]{0};
		final int[] startThumbLeftRef = new int[]{0};
		final int[] startThumbTopInBaseRef = new int[]{0};
		final int[] statusBarHRef = new int[]{0};

		glassRoot.setOnTouchListener(new View.OnTouchListener() {
			private void ensureExpandOverlay() {
				if (expandOverlayRef[0] != null) return;
				ViewGroup content = activity.findViewById(android.R.id.content);
				if (content == null) return;
				screenHRef[0] = Math.max(content.getHeight(), activity.getResources().getDisplayMetrics().heightPixels);
				screenWRef[0] = Math.max(content.getWidth(), activity.getResources().getDisplayMetrics().widthPixels);
				baseHRef[0] = Math.max((int) (68f * d), glassRoot.getHeight());

				int sbRes = activity.getResources().getIdentifier("status_bar_height", "dimen", "android");
				statusBarHRef[0] = sbRes > 0 ? activity.getResources().getDimensionPixelSize(sbRes) : (int) (24f * d);

				int[] contentLoc = new int[2];
				int[] thumbLoc = new int[2];
				content.getLocationOnScreen(contentLoc);
				thumbCard.getLocationOnScreen(thumbLoc);
				startThumbLeftRef[0] = Math.max(0, thumbLoc[0] - contentLoc[0]);
				int thumbTopFromContentBottom = (contentLoc[1] + screenHRef[0]) - thumbLoc[1];
				startThumbTopInBaseRef[0] = Math.max(0, baseHRef[0] - thumbTopFromContentBottom);

				FrameLayout overlay = new FrameLayout(activity);
				GradientDrawable bg = new GradientDrawable();
				bg.setColor(Color.parseColor("#0B0C10"));
				float r = 24f * d;
				bg.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
				overlay.setBackground(bg);
				overlay.setClickable(true);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
					overlay.setElevation(28f * d);
				}

				androidx.cardview.widget.CardView liveVideoCard = new androidx.cardview.widget.CardView(activity);
				liveVideoCard.setRadius(thumbRadiusPx);
				liveVideoCard.setCardElevation(0f);
				liveVideoCard.setCardBackgroundColor(Color.BLACK);

				if (sharedMiniTexture != null) {
					if (sharedMiniTexture.getParent() instanceof ViewGroup) {
						((ViewGroup) sharedMiniTexture.getParent()).removeView(sharedMiniTexture);
					}
					liveVideoCard.addView(sharedMiniTexture, new FrameLayout.LayoutParams(
						ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
					));
				} else if (activeCoverUrl != null && !activeCoverUrl.isEmpty() && !activity.isFinishing() && !activity.isDestroyed()) {
					ImageView fallbackIv = new ImageView(activity);
					fallbackIv.setScaleType(ImageView.ScaleType.CENTER_CROP);
					liveVideoCard.addView(fallbackIv, new FrameLayout.LayoutParams(
						ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
					));
					try {
						com.bumptech.glide.Glide.with(activity).load(activeCoverUrl).centerCrop().into(fallbackIv);
					} catch (Throwable ignored) {}
				}

				FrameLayout.LayoutParams vcLp = new FrameLayout.LayoutParams(thumbW, thumbH, Gravity.TOP | Gravity.START);
				vcLp.leftMargin = startThumbLeftRef[0];
				vcLp.topMargin = startThumbTopInBaseRef[0];
				overlay.addView(liveVideoCard, vcLp);

				LinearLayout meta = new LinearLayout(activity);
				meta.setOrientation(LinearLayout.VERTICAL);
				meta.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), 0);
				meta.setAlpha(0f);
				TextView tTitle = new TextView(activity);
				tTitle.setText(activeTitle.isEmpty() ? "Dongflix" : activeTitle);
				tTitle.setTextColor(Color.WHITE);
				tTitle.setTextSize(17f);
				tTitle.setMaxLines(2);
				tTitle.setEllipsize(TextUtils.TruncateAt.END);
				meta.addView(tTitle);
				TextView tEp = new TextView(activity);
				tEp.setText(activeEpisodeLabel.isEmpty() ? "" : "Episode " + activeEpisodeLabel);
				tEp.setTextColor(Color.parseColor("#94A3B8"));
				tEp.setTextSize(13f);
				LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				eLp.topMargin = (int) (4 * d);
				meta.addView(tEp, eLp);

				int fullPlayerH = Math.round(screenWRef[0] * 9f / 16f);
				FrameLayout.LayoutParams metaLp = new FrameLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START
				);
				metaLp.topMargin = statusBarHRef[0] + fullPlayerH;
				overlay.addView(meta, metaLp);

				FrameLayout.LayoutParams oLp = new FrameLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, baseHRef[0], Gravity.BOTTOM
				);
				content.addView(overlay, oLp);
				expandOverlayRef[0] = overlay;
				expandBgRef[0] = bg;
				expandVideoCardRef[0] = liveVideoCard;
				expandTitleBlockRef[0] = meta;
			}

			private void applyExpandHeight(int hPx) {
				FrameLayout overlay = expandOverlayRef[0];
				if (overlay == null) return;
				int screenH = Math.max(baseHRef[0] + 1, screenHRef[0]);
				int clamped = Math.max(baseHRef[0], Math.min(screenH, hPx));
				ViewGroup.LayoutParams lp = overlay.getLayoutParams();
				lp.height = clamped;
				overlay.setLayoutParams(lp);
				float progress = Math.max(0f, Math.min(1f, (clamped - baseHRef[0]) / (float) (screenH - baseHRef[0])));
				float r = (1f - progress) * 24f * d;
				if (expandBgRef[0] != null) {
					expandBgRef[0].setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
				}
				androidx.cardview.widget.CardView vc = expandVideoCardRef[0];
				if (vc != null) {
					int targetW = screenWRef[0];
					int targetH = Math.round(targetW * 9f / 16f);
					int curW = Math.round(thumbW + (targetW - thumbW) * progress);
					int curH = Math.round(thumbH + (targetH - thumbH) * progress);
					int curLeft = Math.round(startThumbLeftRef[0] * (1f - progress));
					int curTop = Math.round(startThumbTopInBaseRef[0] + (statusBarHRef[0] - startThumbTopInBaseRef[0]) * progress);
					FrameLayout.LayoutParams vLp = (FrameLayout.LayoutParams) vc.getLayoutParams();
					vLp.width = curW;
					vLp.height = curH;
					vLp.leftMargin = curLeft;
					vLp.topMargin = curTop;
					vc.setLayoutParams(vLp);
					vc.setRadius(thumbRadiusPx * (1f - progress));
					if (sharedMiniTexture != null) {
						applyCenterCropMatrix(sharedMiniTexture, curW, curH);
					}
				}
				if (expandTitleBlockRef[0] != null) {
					expandTitleBlockRef[0].setAlpha(Math.max(0f, (progress - 0.35f) / 0.65f));
				}
				glassRoot.setAlpha(Math.max(0f, 1f - progress * 2.5f));
			}

			private void removeExpandOverlay() {
				if (sharedMiniTexture != null && thumbCard != null && isMiniPlayerActive) {
					if (sharedMiniTexture.getParent() instanceof ViewGroup) {
						((ViewGroup) sharedMiniTexture.getParent()).removeView(sharedMiniTexture);
					}
					thumbCard.addView(sharedMiniTexture, new FrameLayout.LayoutParams(
						ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
					));
					sharedMiniTexture.post(new Runnable() {
						@Override
						public void run() {
							if (sharedMiniTexture != null) {
								applyCenterCropMatrix(sharedMiniTexture, thumbW, thumbH);
							}
						}
					});
				}
				FrameLayout overlay = expandOverlayRef[0];
				if (overlay != null && overlay.getParent() instanceof ViewGroup) {
					((ViewGroup) overlay.getParent()).removeView(overlay);
				}
				expandOverlayRef[0] = null;
				expandBgRef[0] = null;
				expandVideoCardRef[0] = null;
				expandTitleBlockRef[0] = null;
				glassRoot.setAlpha(1f);
				glassRoot.setTranslationY(0f);
			}

			@Override
			public boolean onTouch(View v, android.view.MotionEvent event) {
				if (opening[0]) return true;
				int action = event.getActionMasked();
				if (action == android.view.MotionEvent.ACTION_DOWN) {
					downRawX[0] = event.getRawX();
					downRawY[0] = event.getRawY();
					lastRawY[0] = downRawY[0];
					lastTime[0] = android.os.SystemClock.uptimeMillis();
					velY[0] = 0f;
					dragging[0] = false;
					glassRoot.animate().cancel();
					return true;
				} else if (action == android.view.MotionEvent.ACTION_MOVE) {
					float rx = event.getRawX();
					float ry = event.getRawY();
					float dx = rx - downRawX[0];
					float dy = ry - downRawY[0];
					long now = android.os.SystemClock.uptimeMillis();
					long dt = now - lastTime[0];
					if (dt > 0L) {
						velY[0] = (ry - lastRawY[0]) / dt;
						lastRawY[0] = ry;
						lastTime[0] = now;
					}
					if (!dragging[0] && dy < -touchSlopPx && Math.abs(dy) > Math.abs(dx)) {
						dragging[0] = true;
						if (glassRoot.getParent() != null) {
							glassRoot.getParent().requestDisallowInterceptTouchEvent(true);
						}
						ensureExpandOverlay();
					}
					if (dragging[0] && expandOverlayRef[0] != null) {
						int targetH = baseHRef[0] + (int) Math.max(0f, -dy);
						applyExpandHeight(targetH);
						return true;
					}
					return true;
				} else if (action == android.view.MotionEvent.ACTION_UP || action == android.view.MotionEvent.ACTION_CANCEL) {
					float dx = event.getRawX() - downRawX[0];
					float dy = event.getRawY() - downRawY[0];
					if (dragging[0]) {
						dragging[0] = false;
						final FrameLayout overlay = expandOverlayRef[0];
						if (overlay == null) {
							glassRoot.setAlpha(1f);
							return true;
						}
						final int startH = overlay.getLayoutParams().height;
						if (action == android.view.MotionEvent.ACTION_UP && (dy <= -openThresholdPx || velY[0] < -0.55f)) {
							opening[0] = true;
							final int targetH = screenHRef[0];
							android.animation.ValueAnimator anim = android.animation.ValueAnimator.ofInt(startH, targetH);
							anim.setDuration(180L);
							anim.setInterpolator(new android.view.animation.DecelerateInterpolator());
							anim.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
								@Override
								public void onAnimationUpdate(android.animation.ValueAnimator animation) {
									applyExpandHeight((int) animation.getAnimatedValue());
								}
							});
							anim.addListener(new android.animation.AnimatorListenerAdapter() {
								@Override
								public void onAnimationEnd(android.animation.Animator animation) {
									resumeWithoutReload(activity, false);
									opening[0] = false;
									lifecycleHandler.postDelayed(new Runnable() {
										@Override
										public void run() {
											removeExpandOverlay();
										}
									}, 220L);
								}
							});
							anim.start();
						} else {
							android.animation.ValueAnimator anim = android.animation.ValueAnimator.ofInt(startH, baseHRef[0]);
							anim.setDuration(200L);
							anim.setInterpolator(new android.view.animation.DecelerateInterpolator());
							anim.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
								@Override
								public void onAnimationUpdate(android.animation.ValueAnimator animation) {
									applyExpandHeight((int) animation.getAnimatedValue());
								}
							});
							anim.addListener(new android.animation.AnimatorListenerAdapter() {
								@Override
								public void onAnimationEnd(android.animation.Animator animation) {
									removeExpandOverlay();
								}
							});
							anim.start();
						}
						return true;
					}
					if (action == android.view.MotionEvent.ACTION_UP && Math.abs(dx) < touchSlopPx * 1.2f && Math.abs(dy) < touchSlopPx * 1.2f) {
						resumeWithoutReload(activity, true);
						return true;
					}
				}
				return true;
			}
		});

		return glassRoot;
	}

	public void onBackgroundPlayerPrepared(DongflixExoPlayer mp, String streamUrl) {
		if (mp == null) return;
		sharedMediaPlayer = mp;
		if (streamUrl != null && !streamUrl.isEmpty()) {
			activeStreamUrl = streamUrl;
		}
		isMiniPlayerActive = true;
		userPausedMiniPlayer = false;
		if (sharedMiniSurface != null && sharedMiniSurface.isValid()) {
			try {
				mp.setSurface(sharedMiniSurface);
			} catch (Throwable ignored) {}
		}
		lifecycleHandler.post(new Runnable() {
			@Override
			public void run() {
				ImageView btn = miniPlayBtnRef.get();
				if (btn != null) {
					btn.setImageResource(R.drawable.ic_pause);
				}
				Activity cur = currentActivityRef.get();
				if (cur != null && !cur.isFinishing() && !cur.isDestroyed()) {
					attachMiniPlayerToActivity(cur);
					updatePlaybackNotification(cur);
				}
			}
		});
	}

	public void attachMiniPlayerToActivity(final Activity activity) {
		if (activity == null || activity instanceof WatchActivity || activity instanceof ChatActivity || activity instanceof PrivateChatActivity || activity instanceof SplashActivity || activity instanceof LoginActivity || activity instanceof FliixUploadActivity || activity instanceof FliixViewerActivity) return;
		if (!activity.getSharedPreferences("dongflix_prefs", Context.MODE_PRIVATE).getBoolean("mini_player_enabled", true)) {
			stopAndCloseEverything(activity);
			return;
		}
		if (!isMiniPlayerActive || (sharedMediaPlayer == null && activeSlug.isEmpty() && activeTitle.isEmpty())) return;
		if (FirebaseAuth.getInstance().getCurrentUser() == null) {
			stopAndCloseEverything(activity);
			return;
		}

		Activity prevHost = miniPlayerHostRef.get();
		if (prevHost != null && prevHost != activity && !prevHost.isFinishing() && !prevHost.isDestroyed()) {
			removeMiniPlayerFromActivity(prevHost);
		}
		miniPlayerHostRef = new WeakReference<>(activity);
		ViewGroup contentRoot = activity.findViewById(android.R.id.content);
		if (contentRoot == null) return;
		View alreadyAttached = contentRoot.findViewWithTag("DONGFLIX_MINI_PLAYER");
		if (alreadyAttached != null) {
			alreadyAttached.setVisibility(View.VISIBLE);
			if (activity instanceof MainActivity) {
				setCompactScrollMode(activity, isScrolledDownCompact);
			} else {
				alreadyAttached.setTranslationY(0f);
			}
			updatePlaybackNotification(activity);
			return;
		}
		removeMiniPlayerFromActivity(activity);
		float d = activity.getResources().getDisplayMetrics().density;

		View bottomNav = activity.findViewById(R.id.navbar_wrapper);
		View navCard = activity.findViewById(R.id.navbar);
		boolean navVisible = navCard != null && navCard.getVisibility() == View.VISIBLE;

		boolean isMainScreen = activity instanceof MainActivity;
		boolean useCompact = isMainScreen && isScrolledDownCompact;
		int sideMarginPx = isMainScreen && bottomNav != null && bottomNav.getPaddingLeft() > 0
			? bottomNav.getPaddingLeft()
			: (isMainScreen ? (int) (26 * d) : (int) (18 * d));
		int bottomMarginPx;

		if (isMainScreen) {
			int navPadBottom = bottomNav != null ? bottomNav.getPaddingBottom() : (int) (8 * d);
			bottomMarginPx = navPadBottom + (int) (82 * d);
		} else if (activity instanceof LeaderboardActivity) {
			bottomMarginPx = (int) (96 * d);
		} else {
			bottomMarginPx = (bottomNav != null && bottomNav.getVisibility() == View.VISIBLE)
				? (int) (102 * d)
				: (int) (24 * d);
		}

		View floatingPill = buildMiniPlayerPillView(activity, false);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			floatingPill.setElevation(24f);
		}

		FrameLayout.LayoutParams rootLp = new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT,
			(int) (64 * d)
		);
		rootLp.gravity = Gravity.BOTTOM;
		int rightMarginPx = (useCompact && !navVisible)
			? (sideMarginPx + (int) (74 * d))
			: sideMarginPx;
		rootLp.setMargins(sideMarginPx, 0, rightMarginPx, bottomMarginPx);
		if (useCompact && !navVisible) {
			floatingPill.setTranslationY(82f * d);
		}
		contentRoot.addView(floatingPill, rootLp);
	}

	public void setMiniPlayerTabHidden(Activity activity, boolean hidden) {
		if (activity == null) return;
		ViewGroup contentRoot = activity.findViewById(android.R.id.content);
		View miniView = contentRoot != null ? contentRoot.findViewWithTag("DONGFLIX_MINI_PLAYER") : null;
		if (hidden) {
			if (miniView != null) {
				miniView.setVisibility(View.GONE);
			}
			if (sharedMediaPlayer != null) {
				try {
					if (sharedMediaPlayer.isPlaying()) {
						sharedMediaPlayer.pause();
						userPausedMiniPlayer = true;
						ImageView playBtn = miniPlayBtnRef.get();
						if (playBtn != null) playBtn.setImageResource(R.drawable.ic_play);
						updatePlaybackNotification(activity);
					}
				} catch (Exception ignored) {}
			}
		} else {
			if (isMiniPlayerActive && sharedMediaPlayer != null) {
				if (miniView != null) {
					miniView.setVisibility(View.VISIBLE);
				} else {
					attachMiniPlayerToActivity(activity);
				}
			}
		}
	}
}
