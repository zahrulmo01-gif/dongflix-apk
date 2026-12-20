package com.dongflix.admin;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import androidx.core.app.NotificationCompat;

public class ShopeePayListenerService extends NotificationListenerService {

	private static final String RESULT_CHANNEL = "dongflix_admin_results";

	@Override
	public void onListenerConnected() {
		super.onListenerConnected();
		AdminLogStore.add(this, "Listener Terhubung", "Siap menerima notifikasi ShopeePay realtime.", "info");
	}

	@Override
	public void onNotificationPosted(StatusBarNotification sbn) {
		if (sbn == null || sbn.getNotification() == null) return;
		String pkg = sbn.getPackageName();
		if (getPackageName().equals(pkg)) return;

		Bundle extras = sbn.getNotification().extras;
		if (extras == null) return;
		CharSequence titleCs = extras.getCharSequence(Notification.EXTRA_TITLE);
		CharSequence textCs = extras.getCharSequence(Notification.EXTRA_TEXT);
		CharSequence bigCs = extras.getCharSequence(Notification.EXTRA_BIG_TEXT);

		String title = titleCs != null ? titleCs.toString().trim() : "";
		String text = (bigCs != null && bigCs.length() > 0)
			? bigCs.toString().trim()
			: (textCs != null ? textCs.toString().trim() : "");

		if (!ShopeePayParser.isShopeePayNotification(pkg, title, text)) return;

		final long nominal = ShopeePayParser.extractNominal(title, text);
		if (nominal <= 0L) {
			AdminLogStore.add(this, "ShopeePay Terdeteksi", title + " • Nominal tidak terbaca: " + text, "info");
			return;
		}

		AdminLogStore.add(
			this,
			"Notif Masuk: " + FirebaseAdminClient.formatRupiah(nominal),
			title + " • " + text,
			"info"
		);

		FirebaseAdminClient.findAndApprovePendingDonation(nominal, "ShopeePay (" + pkg + ")", new FirebaseAdminClient.MatchCallback() {
			@Override
			public void onResult(boolean approved, FirebaseAdminClient.PendingDonation matched, String message) {
				if (approved && matched != null) {
					AdminLogStore.add(
						ShopeePayListenerService.this,
						"✅ Disetujui Otomatis: " + FirebaseAdminClient.formatRupiah(nominal),
						matched.name + " (#" + matched.orderId + ") • " + matched.email,
						"approved"
					);
					showLocalResultNotification(
						"Donasi Disetujui Otomatis!",
						matched.name + " • " + FirebaseAdminClient.formatRupiah(nominal)
					);
				} else {
					AdminLogStore.add(
						ShopeePayListenerService.this,
						"Tidak Ada Cocok: " + FirebaseAdminClient.formatRupiah(nominal),
						message,
						"nomatch"
					);
				}
			}
		});
	}

	private void showLocalResultNotification(String title, String text) {
		try {
			NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
			if (nm == null) return;
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				NotificationChannel ch = new NotificationChannel(
					RESULT_CHANNEL, "Hasil Verifikasi Donasi", NotificationManager.IMPORTANCE_HIGH
				);
				nm.createNotificationChannel(ch);
			}
			Notification n = new NotificationCompat.Builder(this, RESULT_CHANNEL)
				.setSmallIcon(android.R.drawable.stat_sys_download_done)
				.setContentTitle(title)
				.setContentText(text)
				.setAutoCancel(true)
				.setPriority(NotificationCompat.PRIORITY_HIGH)
				.build();
			nm.notify((int) (System.currentTimeMillis() % 100000), n);
		} catch (Exception ignored) {}
	}
}
