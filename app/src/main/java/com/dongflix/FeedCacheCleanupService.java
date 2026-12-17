package com.dongflix;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

import androidx.annotation.Nullable;

/**
 * Lightweight task-watcher service that clears Fliix video cache when the user swipes the app away from Recents.
 */
public class FeedCacheCleanupService extends Service {

	@Override
	public int onStartCommand(Intent intent, int flags, int startId) {
		return START_NOT_STICKY;
	}

	@Override
	public void onTaskRemoved(Intent rootIntent) {
		FeedVideoCache.clearCache(getApplicationContext());
		stopSelf();
		super.onTaskRemoved(rootIntent);
	}

	@Nullable
	@Override
	public IBinder onBind(Intent intent) {
		return null;
	}
}
