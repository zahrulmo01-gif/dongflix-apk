package com.dongflix;

import android.content.Context;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Surface;
import com.google.android.exoplayer2.DefaultLoadControl;
import com.google.android.exoplayer2.ExoPlayer;
import com.google.android.exoplayer2.MediaItem;
import com.google.android.exoplayer2.PlaybackException;
import com.google.android.exoplayer2.PlaybackParameters;
import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.SeekParameters;
import com.google.android.exoplayer2.source.DefaultMediaSourceFactory;
import com.google.android.exoplayer2.source.MediaSource;
import com.google.android.exoplayer2.upstream.DefaultDataSource;
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource;
import com.google.android.exoplayer2.video.VideoSize;
import java.util.HashMap;
import java.util.Map;

/**
 * Drop-in ExoPlayer wrapper for WatchActivity & DongflixPlayerManager.
 * Uses low-latency DefaultLoadControl (500ms initial buffer) and reuses a single
 * ExoPlayer/codec instance across episode and resolution switches.
 */
public class DongflixExoPlayer {

	public interface OnPreparedListener {
		void onPrepared(DongflixExoPlayer mp);
	}

	public interface OnErrorListener {
		boolean onError(DongflixExoPlayer mp, int what, int extra);
	}

	public interface OnInfoListener {
		boolean onInfo(DongflixExoPlayer mp, int what, int extra);
	}

	public interface OnVideoSizeChangedListener {
		void onVideoSizeChanged(DongflixExoPlayer mp, int width, int height);
	}

	public interface OnBufferingUpdateListener {
		void onBufferingUpdate(DongflixExoPlayer mp, int percent);
	}

	public interface OnCompletionListener {
		void onCompletion(DongflixExoPlayer mp);
	}

	private final Context appContext;
	private final Handler mainHandler = new Handler(Looper.getMainLooper());
	private ExoPlayer exoPlayer;
	private Surface currentSurface;

	private Uri pendingUri;
	private Map<String, String> pendingHeaders;
	private long pendingStartPositionMs = 0L;

	private boolean preparedFired = false;
	private boolean completionFired = false;
	private boolean isReleased = false;
	private int videoWidth = 0;
	private int videoHeight = 0;
	private int lastReportedBufferPct = -1;

	private OnPreparedListener onPreparedListener;
	private OnErrorListener onErrorListener;
	private OnInfoListener onInfoListener;
	private OnVideoSizeChangedListener onVideoSizeChangedListener;
	private OnBufferingUpdateListener onBufferingUpdateListener;
	private OnCompletionListener onCompletionListener;

	private final Player.Listener playerListener = new Player.Listener() {
		@Override
		public void onPlaybackStateChanged(int playbackState) {
			if (isReleased) return;
			if (playbackState == Player.STATE_READY) {
				completionFired = false;
				if (!preparedFired) {
					preparedFired = true;
					if (onPreparedListener != null) {
						onPreparedListener.onPrepared(DongflixExoPlayer.this);
					}
				} else if (onInfoListener != null) {
					onInfoListener.onInfo(DongflixExoPlayer.this, MediaPlayer.MEDIA_INFO_BUFFERING_END, 0);
				}
				dispatchBufferUpdateIfChanged();
			} else if (playbackState == Player.STATE_BUFFERING) {
				if (preparedFired && exoPlayer != null && exoPlayer.getPlayWhenReady() && onInfoListener != null) {
					onInfoListener.onInfo(DongflixExoPlayer.this, MediaPlayer.MEDIA_INFO_BUFFERING_START, 0);
				}
				dispatchBufferUpdateIfChanged();
			} else if (playbackState == Player.STATE_ENDED) {
				if (onInfoListener != null) {
					onInfoListener.onInfo(DongflixExoPlayer.this, MediaPlayer.MEDIA_INFO_BUFFERING_END, 0);
				}
				if (!completionFired && onCompletionListener != null) {
					completionFired = true;
					onCompletionListener.onCompletion(DongflixExoPlayer.this);
				}
			}
		}

		@Override
		public void onRenderedFirstFrame() {
			if (isReleased) return;
			if (onInfoListener != null) {
				onInfoListener.onInfo(DongflixExoPlayer.this, MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START, 0);
			}
		}

		@Override
		public void onVideoSizeChanged(VideoSize videoSize) {
			if (isReleased || videoSize == null) return;
			if (videoSize.width > 0 && videoSize.height > 0) {
				videoWidth = videoSize.width;
				videoHeight = videoSize.height;
				if (onVideoSizeChangedListener != null) {
					onVideoSizeChangedListener.onVideoSizeChanged(DongflixExoPlayer.this, videoWidth, videoHeight);
				}
			}
		}

		@Override
		public void onIsLoadingChanged(boolean isLoading) {
			if (isReleased) return;
			dispatchBufferUpdateIfChanged();
		}

		@Override
		public void onPlayerError(PlaybackException error) {
			if (isReleased) return;
			int code = (error != null) ? error.errorCode : -1;
			if (onErrorListener != null) {
				onErrorListener.onError(DongflixExoPlayer.this, code, 0);
			}
		}
	};

	public DongflixExoPlayer(Context context) {
		this.appContext = context.getApplicationContext();
		DefaultLoadControl loadControl = new DefaultLoadControl.Builder()
			.setBufferDurationsMs(2500, 35000, 500, 1000)
			.setPrioritizeTimeOverSizeThresholds(true)
			.build();
		this.exoPlayer = new ExoPlayer.Builder(appContext)
			.setLoadControl(loadControl)
			.build();
		this.exoPlayer.setSeekParameters(SeekParameters.EXACT);
		this.exoPlayer.addListener(playerListener);
	}

	private void dispatchBufferUpdateIfChanged() {
		if (exoPlayer == null || isReleased || onBufferingUpdateListener == null) return;
		try {
			int pct = exoPlayer.getBufferedPercentage();
			if (pct != lastReportedBufferPct && pct >= 0 && pct <= 100) {
				lastReportedBufferPct = pct;
				onBufferingUpdateListener.onBufferingUpdate(this, pct);
			}
		} catch (Exception ignored) {}
	}

	public void setAudioStreamType(int streamType) {
		// Handled automatically by ExoPlayer audio attributes
	}

	public void setSurface(Surface surface) {
		currentSurface = surface;
		if (exoPlayer == null || isReleased) return;
		try {
			exoPlayer.setVideoSurface(surface);
		} catch (Exception ignored) {}
	}

	public void setDataSource(Context context, Uri uri) {
		setDataSource(context, uri, null);
	}

	public void setDataSource(Context context, Uri uri, Map<String, String> headers) {
		pendingUri = uri;
		pendingHeaders = (headers != null) ? new HashMap<>(headers) : null;
		pendingStartPositionMs = 0L;
	}

	public void setStartPositionMs(long startPositionMs) {
		pendingStartPositionMs = Math.max(0L, startPositionMs);
	}

	public void prepareAsync() {
		if (exoPlayer == null || isReleased || pendingUri == null) return;
		preparedFired = false;
		completionFired = false;
		lastReportedBufferPct = -1;
		try {
			NetworkClient.ensureInit(appContext);
			com.google.android.exoplayer2.ext.okhttp.OkHttpDataSource.Factory httpFactory =
				new com.google.android.exoplayer2.ext.okhttp.OkHttpDataSource.Factory(NetworkClient.getInstance());
			if (pendingHeaders != null && !pendingHeaders.isEmpty()) {
				String ua = pendingHeaders.get("User-Agent");
				if (ua != null && !ua.isEmpty()) {
					httpFactory.setUserAgent(ua);
				}
				httpFactory.setDefaultRequestProperties(pendingHeaders);
			}
			DefaultDataSource.Factory dataSourceFactory = new DefaultDataSource.Factory(appContext, httpFactory);
			MediaItem.Builder itemBuilder = new MediaItem.Builder().setUri(pendingUri);
			String uriLower = pendingUri.toString().toLowerCase(java.util.Locale.US);
			MediaSource mediaSource;
			if (uriLower.contains(".m3u8")) {
				itemBuilder.setMimeType(com.google.android.exoplayer2.util.MimeTypes.APPLICATION_M3U8);
				mediaSource = new com.google.android.exoplayer2.source.hls.HlsMediaSource.Factory(dataSourceFactory)
					.setAllowChunklessPreparation(true)
					.createMediaSource(itemBuilder.build());
			} else {
				mediaSource = new DefaultMediaSourceFactory(dataSourceFactory)
					.createMediaSource(itemBuilder.build());
			}

			if (currentSurface != null && currentSurface.isValid()) {
				exoPlayer.setVideoSurface(currentSurface);
			}
			exoPlayer.setPlayWhenReady(true);
			if (pendingStartPositionMs > 0L) {
				exoPlayer.setMediaSource(mediaSource, pendingStartPositionMs);
			} else {
				exoPlayer.setMediaSource(mediaSource, true);
			}
			exoPlayer.prepare();
		} catch (Exception e) {
			if (onErrorListener != null) {
				onErrorListener.onError(this, -1, 0);
			}
		}
	}

	public void start() {
		if (exoPlayer == null || isReleased) return;
		try {
			exoPlayer.setPlayWhenReady(true);
			exoPlayer.play();
		} catch (Exception ignored) {}
	}

	public void pause() {
		if (exoPlayer == null || isReleased) return;
		try {
			exoPlayer.setPlayWhenReady(false);
			exoPlayer.pause();
		} catch (Exception ignored) {}
	}

	public void stop() {
		if (exoPlayer == null || isReleased) return;
		try {
			exoPlayer.stop();
		} catch (Exception ignored) {}
	}

	public void reset() {
		if (exoPlayer == null || isReleased) return;
		preparedFired = false;
		pendingUri = null;
		pendingHeaders = null;
		pendingStartPositionMs = 0L;
		try {
			exoPlayer.stop();
			exoPlayer.clearMediaItems();
		} catch (Exception ignored) {}
	}

	public void release() {
		if (isReleased) return;
		isReleased = true;
		final ExoPlayer target = exoPlayer;
		exoPlayer = null;
		onPreparedListener = null;
		onErrorListener = null;
		onInfoListener = null;
		onVideoSizeChangedListener = null;
		onBufferingUpdateListener = null;
		onCompletionListener = null;
		if (target == null) return;
		Runnable releaseTask = new Runnable() {
			@Override
			public void run() {
				try {
					target.removeListener(playerListener);
					target.setVideoSurface(null);
					target.release();
				} catch (Exception ignored) {}
			}
		};
		if (Looper.myLooper() == Looper.getMainLooper()) {
			releaseTask.run();
		} else {
			mainHandler.post(releaseTask);
		}
	}

	public boolean isEnded() {
		if (exoPlayer == null || isReleased) return false;
		try {
			return exoPlayer.getPlaybackState() == Player.STATE_ENDED;
		} catch (Exception e) {
			return false;
		}
	}

	public boolean isPlaying() {
		if (exoPlayer == null || isReleased) return false;
		try {
			int state = exoPlayer.getPlaybackState();
			return exoPlayer.getPlayWhenReady() && (state == Player.STATE_READY || state == Player.STATE_BUFFERING);
		} catch (Exception e) {
			return false;
		}
	}

	public int getCurrentPosition() {
		if (exoPlayer == null || isReleased) return 0;
		try {
			dispatchBufferUpdateIfChanged();
			long pos = exoPlayer.getCurrentPosition();
			return pos > 0L ? (int) Math.min(pos, Integer.MAX_VALUE) : 0;
		} catch (Exception e) {
			return 0;
		}
	}

	public int getDuration() {
		if (exoPlayer == null || isReleased) return 0;
		try {
			long dur = exoPlayer.getDuration();
			return dur > 0L ? (int) Math.min(dur, Integer.MAX_VALUE) : 0;
		} catch (Exception e) {
			return 0;
		}
	}

	public int getVideoWidth() {
		return videoWidth;
	}

	public int getVideoHeight() {
		return videoHeight;
	}

	public void seekTo(int msec) {
		seekTo((long) msec, MediaPlayer.SEEK_CLOSEST);
	}

	public void seekTo(long msec, int mode) {
		if (exoPlayer == null || isReleased) return;
		completionFired = false;
		try {
			exoPlayer.seekTo(Math.max(0L, msec));
		} catch (Exception ignored) {}
	}

	public void setPlaybackSpeed(float speed) {
		if (exoPlayer == null || isReleased) return;
		try {
			exoPlayer.setPlaybackParameters(new PlaybackParameters(Math.max(0.25f, speed)));
		} catch (Exception ignored) {}
	}

	public void setOnPreparedListener(OnPreparedListener listener) {
		this.onPreparedListener = listener;
	}

	public void setOnErrorListener(OnErrorListener listener) {
		this.onErrorListener = listener;
	}

	public void setOnInfoListener(OnInfoListener listener) {
		this.onInfoListener = listener;
	}

	public void setOnVideoSizeChangedListener(OnVideoSizeChangedListener listener) {
		this.onVideoSizeChangedListener = listener;
	}

	public void setOnBufferingUpdateListener(OnBufferingUpdateListener listener) {
		this.onBufferingUpdateListener = listener;
	}

	public void setOnCompletionListener(OnCompletionListener listener) {
		this.onCompletionListener = listener;
	}
}
