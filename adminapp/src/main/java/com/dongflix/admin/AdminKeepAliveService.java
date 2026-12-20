package com.dongflix.admin;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class AdminKeepAliveService extends Service {

	public static final String CHANNEL_ID = "dongflix_admin_keepalive";
	private static final int NOTIF_ID = 9001;
	public static volatile boolean isRunning = false;

	@Override
	public void onCreate() {
		super.onCreate();
		isRunning = true;
		ensureChannel();
	}

	@Override
	public int onStartCommand(Intent intent, int flags, int startId) {
		Intent open = new Intent(this, MainActivity.class);
		PendingIntent pi = PendingIntent.getActivity(
			this, 0, open,
			Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
				? PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
				: PendingIntent.FLAG_UPDATE_CURRENT
		);

		Notification notif = new NotificationCompat.Builder(this, CHANNEL_ID)
			.setSmallIcon(android.R.drawable.stat_notify_sync)
			.setContentTitle("Dongflix Admin Aktif")
			.setContentText("Memantau notifikasi ShopeePay secara realtime...")
			.setOngoing(true)
			.setPriority(NotificationCompat.PRIORITY_LOW)
			.setContentIntent(pi)
			.build();

		startForeground(NOTIF_ID, notif);
		return START_STICKY;
	}

	@Override
	public void onDestroy() {
		isRunning = false;
		super.onDestroy();
	}

	@Nullable
	@Override
	public IBinder onBind(Intent intent) {
		return null;
	}

	private void ensureChannel() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			NotificationChannel ch = new NotificationChannel(
				CHANNEL_ID,
				"Layanan Realtime ShopeePay",
				NotificationManager.IMPORTANCE_LOW
			);
			NotificationManager nm = getSystemService(NotificationManager.class);
			if (nm != null) nm.createNotificationChannel(ch);
		}
	}
}
