package com.dongflix;

import android.content.Context;
import com.google.android.exoplayer2.database.StandaloneDatabaseProvider;
import com.google.android.exoplayer2.source.DefaultMediaSourceFactory;
import com.google.android.exoplayer2.source.MediaSource;
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource;
import com.google.android.exoplayer2.upstream.cache.CacheDataSource;
import com.google.android.exoplayer2.upstream.cache.LeastRecentlyUsedCacheEvictor;
import com.google.android.exoplayer2.upstream.cache.SimpleCache;
import java.io.File;

/**
 * Shared 150 MB disk cache for Fliix ExoPlayer streams so videos load fast and don't stall.
 */
public class FeedVideoCache {

	private static SimpleCache simpleCache;
	private static CacheDataSource.Factory cacheDataSourceFactory;

	public static synchronized SimpleCache getSimpleCache(Context ctx) {
		if (simpleCache == null) {
			File cacheDir = new File(ctx.getApplicationContext().getCacheDir(), "fliix_video_cache");
			if (!cacheDir.exists()) cacheDir.mkdirs();
			LeastRecentlyUsedCacheEvictor evictor = new LeastRecentlyUsedCacheEvictor(150L * 1024L * 1024L);
			StandaloneDatabaseProvider dbProvider = new StandaloneDatabaseProvider(ctx.getApplicationContext());
			simpleCache = new SimpleCache(cacheDir, evictor, dbProvider);
		}
		return simpleCache;
	}

	public static synchronized CacheDataSource.Factory getCacheDataSourceFactory(Context ctx) {
		if (cacheDataSourceFactory == null) {
			DefaultHttpDataSource.Factory httpFactory = new DefaultHttpDataSource.Factory()
				.setConnectTimeoutMs(8000)
				.setReadTimeoutMs(8000)
				.setAllowCrossProtocolRedirects(true);
			cacheDataSourceFactory = new CacheDataSource.Factory()
				.setCache(getSimpleCache(ctx))
				.setUpstreamDataSourceFactory(httpFactory)
				.setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR);
		}
		return cacheDataSourceFactory;
	}

	public static MediaSource.Factory getMediaSourceFactory(Context ctx) {
		return new DefaultMediaSourceFactory(getCacheDataSourceFactory(ctx));
	}

	/**
	 * Low-latency LoadControl so cached or partially buffered videos start and resume right away.
	 */
	public static com.google.android.exoplayer2.LoadControl createFastLoadControl() {
		return new com.google.android.exoplayer2.DefaultLoadControl.Builder()
			.setBufferDurationsMs(1500, 20000, 150, 400)
			.setPrioritizeTimeOverSizeThresholds(true)
			.build();
	}

	/**
	 * Release SimpleCache and delete all cached Fliix video files from disk.
	 */
	public static synchronized void clearCache(Context ctx) {
		if (simpleCache != null) {
			try {
				simpleCache.release();
			} catch (Throwable ignored) {}
			simpleCache = null;
		}
		cacheDataSourceFactory = null;
		if (ctx == null) return;
		try {
			File cacheDir = new File(ctx.getApplicationContext().getCacheDir(), "fliix_video_cache");
			deleteRecursively(cacheDir);
		} catch (Throwable ignored) {}
	}

	private static void deleteRecursively(File file) {
		if (file == null || !file.exists()) return;
		if (file.isDirectory()) {
			File[] children = file.listFiles();
			if (children != null) {
				for (File child : children) {
					deleteRecursively(child);
				}
			}
		}
		try {
			file.delete();
		} catch (Throwable ignored) {}
	}
}
