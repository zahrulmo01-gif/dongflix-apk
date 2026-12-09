package com.dongflix;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.os.Build;
import android.os.IBinder;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class DongflixDownloadService extends Service {

	public static final String CHANNEL_ID = "dongflix_downloads_channel";
	public static final int FOREGROUND_ID = 8899;
	public static final String ACTION_START = "com.dongflix.DL_SERVICE_START";
	public static final String ACTION_STOP = "com.dongflix.DL_SERVICE_STOP";

	@Override
	public void onCreate() {
		super.onCreate();
		ensureChannel();
	}

	@Override
	public int onStartCommand(Intent intent, int flags, int startId) {
		if (intent != null && ACTION_STOP.equals(intent.getAction())) {
			stopForeground(true);
			stopSelf();
			return START_NOT_STICKY;
		}
		String title = intent != null && intent.getStringExtra("title") != null
			? intent.getStringExtra("title") : "Mengunduh video Dongflix...";
		int pct = intent != null ? intent.getIntExtra("progress", 0) : 0;

		Notification notif = new NotificationCompat.Builder(this, CHANNEL_ID)
			.setSmallIcon(R.drawable.ic_download)
			.setColor(Color.parseColor("#3B82F6"))
			.setContentTitle(title)
			.setContentText(pct > 0 ? ("Progres: " + pct + "%") : "Mengunduh di latar belakang...")
			.setProgress(100, Math.max(0, Math.min(100, pct)), pct <= 0)
			.setOngoing(true)
			.setOnlyAlertOnce(true)
			.setSilent(true)
			.setPriority(NotificationCompat.PRIORITY_LOW)
			.build();

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
			startForeground(FOREGROUND_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
		} else {
			startForeground(FOREGROUND_ID, notif);
		}
		return START_STICKY;
	}

	private void ensureChannel() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			NotificationChannel ch = new NotificationChannel(
				CHANNEL_ID, "Unduhan Dongflix", NotificationManager.IMPORTANCE_LOW
			);
			ch.setDescription("Status unduhan episode offline");
			ch.setShowBadge(false);
			NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
			if (nm != null) nm.createNotificationChannel(ch);
		}
	}

	@Nullable
	@Override
	public IBinder onBind(Intent intent) {
		return null;
	}
}
