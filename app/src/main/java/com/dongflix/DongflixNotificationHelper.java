package com.dongflix;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class DongflixNotificationHelper {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
	private static final String CHANNEL_ID = "dongflix_chat_alerts";
	private static final String CHANNEL_NAME = "Notifikasi Dongflix";
	private static final String DOT_VIEW_TAG = "notif_unread_dot";

	private static DatabaseReference activeNotifRef;
	private static ValueEventListener activeNotifListener;
	private static final Set<String> shownSystemNotifIds = new HashSet<>();
	private static final java.util.HashMap<String, String> dmSenderNameCache = new java.util.HashMap<>();
	private static boolean initialSnapshotLoaded = false;

	public static void attachUnreadBadgeAndSystemPush(final Activity activity, final FrameLayout bellContainer) {
		if (activity == null || bellContainer == null) return;

		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user == null || user.getEmail() == null) return;

		final TextView badgeView = ensureBadgeView(activity, bellContainer);
		String userKey = user.getEmail().trim().toLowerCase(Locale.US).replace(".", ",");

		detachListener();
		initialSnapshotLoaded = false;

		activeNotifRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("notifications")
			.child(userKey);

		activeNotifListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snapshot) {
				if (activity.isFinishing() || activity.isDestroyed()) return;

				int unreadCount = 0;
				if (snapshot.exists()) {
					for (DataSnapshot child : snapshot.getChildren()) {
						String key = child.getKey() != null ? child.getKey() : "";
						Object readObj = child.child("read").getValue();
						boolean isRead = Boolean.TRUE.equals(readObj);

						if (!isRead) {
							unreadCount++;
							// Kirim notif ke HP untuk notifikasi baru yang masuk setelah listener aktif
							if (initialSnapshotLoaded && !key.isEmpty() && !shownSystemNotifIds.contains(key)) {
								shownSystemNotifIds.add(key);
								String actorName = child.child("actorName").getValue() != null
									? child.child("actorName").getValue().toString() : "Pengguna";
								String type = child.child("type").getValue() != null
									? child.child("type").getValue().toString() : "mention";
								String snippet = child.child("snippet").getValue() != null
									? child.child("snippet").getValue().toString() : "";

								String bodyText = "reply".equalsIgnoreCase(type)
									? actorName + " membalas di Live Chat: " + snippet
									: actorName + " menyebut di Live Chat: " + snippet;

								pushPhoneNotification(activity, "Notifikasi Dongflix", bodyText, key.hashCode());
							} else if (!initialSnapshotLoaded && !key.isEmpty()) {
								shownSystemNotifIds.add(key);
							}
						}
					}
				}
				initialSnapshotLoaded = true;
				if (unreadCount > 0) {
					badgeView.setText(unreadCount >= 10 ? "9+" : String.valueOf(unreadCount));
					badgeView.setVisibility(View.VISIBLE);
				} else {
					badgeView.setVisibility(View.GONE);
				}
			}

			@Override
			public void onCancelled(@NonNull DatabaseError error) {}
		};

		activeNotifRef.limitToLast(40).addValueEventListener(activeNotifListener);
	}

	public static void refreshPrivateChatUnreadBadge(final Activity activity, final FrameLayout chatContainer) {
		if (activity == null || chatContainer == null) return;
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user == null || user.getEmail() == null) return;
		final String myEmail = user.getEmail().trim().toLowerCase(Locale.US);
		final TextView badgeView = ensureBadgeView(activity, chatContainer);
		FeedStorageConfig.fetchPrivateMessagesForUser(myEmail, new FeedStorageConfig.SupabaseListCallback() {
			@Override
			public void onSuccess(java.util.ArrayList<java.util.HashMap<String, Object>> list) {
				if (activity.isFinishing() || activity.isDestroyed()) return;
				android.content.SharedPreferences dmSp = activity.getSharedPreferences("dongflix_dm_notif_prefs", Context.MODE_PRIVATE);
				String seedKey = "dm_seeded_" + myEmail;
				String idsKey = "dm_notified_ids_" + myEmail;
				boolean alreadySeeded = dmSp.getBoolean(seedKey, false);
				Set<String> notifiedIds = new HashSet<>(dmSp.getStringSet(idsKey, new HashSet<String>()));
				boolean prefsChanged = false;

				int unreadCount = 0;
				if (list != null) {
					for (java.util.HashMap<String, Object> m : list) {
						Object idObj = m.get("id");
						Object sObj = m.get("sender_email");
						Object rObj = m.get("receiver_email");
						Object irObj = m.get("is_read");
						Object msgObj = m.get("message");
						Object refObj = m.get("story_ref");
						String id = idObj != null ? idObj.toString().trim() : "";
						String s = sObj != null ? sObj.toString().trim().toLowerCase(Locale.US) : "";
						String r = rObj != null ? rObj.toString().trim().toLowerCase(Locale.US) : "";
						String isRead = irObj != null ? irObj.toString().trim() : "";
						if (r.equals(myEmail) && !s.isEmpty() && !s.equals(myEmail) && !"true".equalsIgnoreCase(isRead)) {
							unreadCount++;
							if (!id.isEmpty() && !notifiedIds.contains(id)) {
								notifiedIds.add(id);
								prefsChanged = true;
								if (alreadySeeded) {
									String body = msgObj != null ? msgObj.toString().trim() : "";
									String ref = refObj != null ? refObj.toString().trim() : "";
									if (body.isEmpty() && ref.startsWith("http")) body = "Mengirim stiker";
									else if (body.startsWith("[FLIIX_SHARE:")) body = "Membagikan video Fliix";
									else if (body.startsWith(TelegramReportHelper.REPORT_CARD_PREFIX)) body = TelegramReportHelper.getReportPreview(body);
									else if (body.isEmpty()) body = "Pesan baru";
									resolveSenderNameAndNotify(activity, s, body, id.hashCode());
								}
							}
						}
					}
				}
				if (!alreadySeeded || prefsChanged) {
					dmSp.edit()
						.putBoolean(seedKey, true)
						.putStringSet(idsKey, notifiedIds)
						.apply();
				}
				if (unreadCount > 0) {
					badgeView.setText(unreadCount >= 10 ? "9+" : String.valueOf(unreadCount));
					badgeView.setVisibility(View.VISIBLE);
				} else {
					badgeView.setVisibility(View.GONE);
				}
				refreshAnnouncementUnreadAndNotify(activity, badgeView, myEmail, unreadCount);
			}

			@Override
			public void onError(String message) {}
		});
	}

	private static void refreshAnnouncementUnreadAndNotify(
		final Activity activity,
		final TextView badgeView,
		final String myEmail,
		final int dmUnreadCount
	) {
		FeedStorageConfig.fetchAnnouncementsFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
			@Override
			public void onSuccess(final java.util.ArrayList<java.util.HashMap<String, Object>> anns) {
				if (activity.isFinishing() || activity.isDestroyed() || anns == null || anns.isEmpty()) return;
				FeedStorageConfig.fetchAnnouncementViewsFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
					@Override
					public void onSuccess(java.util.ArrayList<java.util.HashMap<String, Object>> views) {
						if (activity.isFinishing() || activity.isDestroyed()) return;
						Set<String> viewedByMe = new HashSet<>();
						if (views != null) {
							for (java.util.HashMap<String, Object> v : views) {
								Object aid = v.get("announcement_id");
								Object ve = v.get("viewer_email");
								if (aid != null && ve != null && myEmail.equals(ve.toString().trim().toLowerCase(Locale.US))) {
									viewedByMe.add(aid.toString().trim());
								}
							}
						}
						android.content.SharedPreferences annSp = activity.getSharedPreferences("dongflix_dm_notif_prefs", Context.MODE_PRIVATE);
						String seedKey = "ann_seeded_" + myEmail;
						String idsKey = "ann_notified_ids_" + myEmail;
						boolean alreadySeeded = annSp.getBoolean(seedKey, false);
						Set<String> notifiedIds = new HashSet<>(annSp.getStringSet(idsKey, new HashSet<String>()));
						boolean changed = false;

						int annUnread = 0;
						for (java.util.HashMap<String, Object> a : anns) {
							Object idObj = a.get("id");
							String id = idObj != null ? idObj.toString().trim() : "";
							if (id.isEmpty()) continue;
							if (!viewedByMe.contains(id)) {
								annUnread++;
								if (!notifiedIds.contains(id)) {
									notifiedIds.add(id);
									changed = true;
									if (alreadySeeded) {
										String t = a.get("msg_type") != null ? a.get("msg_type").toString() : "text";
										String body = a.get("message") != null ? a.get("message").toString().trim() : "";
										if ("poll".equals(t)) body = "Pol: " + body;
										else if ("sticker".equals(t) || body.isEmpty()) body = "Pengumuman baru";
										pushPrivateMessageNotification(activity, "Announcement", body, "__ANNOUNCEMENT__", ("ann_" + id).hashCode());
									}
								}
							}
						}
						if (!alreadySeeded || changed) {
							annSp.edit().putBoolean(seedKey, true).putStringSet(idsKey, notifiedIds).apply();
						}
						int totalUnread = dmUnreadCount + annUnread;
						if (totalUnread > 0) {
							badgeView.setText(totalUnread >= 10 ? "9+" : String.valueOf(totalUnread));
							badgeView.setVisibility(View.VISIBLE);
						} else {
							badgeView.setVisibility(View.GONE);
						}
					}
					@Override public void onError(String message) {}
				});
			}
			@Override public void onError(String message) {}
		});
	}

	private static void resolveSenderNameAndNotify(final Context context, final String senderEmail, final String body, final int notifId) {
		final String fallback = senderEmail.contains("@") ? senderEmail.substring(0, senderEmail.indexOf("@")) : senderEmail;
		String cached = dmSenderNameCache.get(senderEmail);
		if (cached != null && !cached.isEmpty()) {
			pushPrivateMessageNotification(context, cached, body, senderEmail, notifId);
			return;
		}
		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("users")
			.orderByChild("email")
			.equalTo(senderEmail)
			.limitToFirst(1)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot snapshot) {
					String displayName = fallback;
					for (DataSnapshot child : snapshot.getChildren()) {
						Object nObj = child.child("name").getValue();
						Object uObj = child.child("username").getValue();
						String n = nObj != null ? nObj.toString().trim() : "";
						String u = uObj != null ? uObj.toString().trim() : "";
						if (!n.isEmpty()) displayName = n;
						else if (!u.isEmpty()) displayName = u;
						break;
					}
					if (!displayName.equals(fallback)) dmSenderNameCache.put(senderEmail, displayName);
					pushPrivateMessageNotification(context, displayName, body, senderEmail, notifId);
				}

				@Override
				public void onCancelled(@NonNull DatabaseError error) {
					pushPrivateMessageNotification(context, fallback, body, senderEmail, notifId);
				}
			});
	}

	private static void pushPrivateMessageNotification(Context context, String title, String message, String senderEmail, int notifId) {
		if (context == null) return;
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
			&& context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
			return;
		}
		try {
			NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
			if (nm == null) return;
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				NotificationChannel ch = new NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
				nm.createNotificationChannel(ch);
			}
			Intent intent = new Intent(context, PrivateChatActivity.class);
			intent.putExtra("peer_email", senderEmail);
			intent.putExtra("from_profile", false);
			intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
			int flags = PendingIntent.FLAG_UPDATE_CURRENT;
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
			PendingIntent pi = PendingIntent.getActivity(context, notifId, intent, flags);

			int smallIcon = context.getResources().getIdentifier("ic_notifications", "drawable", context.getPackageName());
			if (smallIcon <= 0) smallIcon = R.drawable.ic_play1;

			NotificationCompat.Builder nb = new NotificationCompat.Builder(context, CHANNEL_ID)
				.setSmallIcon(smallIcon)
				.setColor(Color.parseColor("#3B82F6"))
				.setContentTitle(title)
				.setContentText(message)
				.setAutoCancel(true)
				.setPriority(NotificationCompat.PRIORITY_HIGH)
				.setContentIntent(pi);
			nm.notify(notifId, nb.build());
		} catch (Exception ignored) {}
	}

	public static void detachListener() {
		if (activeNotifRef != null && activeNotifListener != null) {
			activeNotifRef.removeEventListener(activeNotifListener);
			activeNotifListener = null;
			activeNotifRef = null;
		}
	}

	private static TextView ensureBadgeView(Context ctx, FrameLayout container) {
		View existing = container.findViewWithTag(DOT_VIEW_TAG);
		if (existing instanceof TextView) return (TextView) existing;
		if (existing != null) container.removeView(existing);

		float d = ctx.getResources().getDisplayMetrics().density;
		int minSize = (int) (16 * d);

		TextView badge = new TextView(ctx);
		badge.setTag(DOT_VIEW_TAG);
		FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
			android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
			minSize,
			Gravity.TOP | Gravity.END
		);
		lp.topMargin = (int) (4 * d);
		lp.rightMargin = (int) (4 * d);
		badge.setLayoutParams(lp);
		badge.setMinWidth(minSize);
		badge.setGravity(Gravity.CENTER);
		badge.setPadding((int) (4 * d), 0, (int) (4 * d), 0);
		badge.setTextColor(Color.WHITE);
		badge.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 9.5f);
		badge.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
		badge.setIncludeFontPadding(false);

		GradientDrawable pill = new GradientDrawable();
		pill.setShape(GradientDrawable.RECTANGLE);
		pill.setCornerRadius(999f);
		pill.setColor(Color.parseColor("#EF4444"));
		pill.setStroke(Math.max(1, (int) (1.2f * d)), Color.parseColor("#0B0C10"));
		badge.setBackground(pill);
		badge.setVisibility(View.GONE);

		container.addView(badge);
		return badge;
	}

	public static void pushPhoneNotification(Context context, String title, String message, int notifId) {
		if (context == null) return;
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
			&& context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
			return;
		}

		try {
			NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
			if (nm == null) return;

			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				NotificationChannel channel = new NotificationChannel(
					CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH
				);
				channel.setDescription("Notifikasi balasan dan mention Live Chat Dongflix");
				channel.enableLights(true);
				channel.setLightColor(Color.parseColor("#38BDF8"));
				channel.enableVibration(true);
				nm.createNotificationChannel(channel);
			}

			Intent intent = new Intent(context, NotificationActivity.class);
			intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
			int flags = PendingIntent.FLAG_UPDATE_CURRENT;
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
				flags |= PendingIntent.FLAG_IMMUTABLE;
			}
			PendingIntent pi = PendingIntent.getActivity(context, notifId, intent, flags);

			int smallIcon = context.getResources().getIdentifier("ic_notifications", "drawable", context.getPackageName());
			if (smallIcon <= 0) {
				smallIcon = R.drawable.ic_play1;
			}

			NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
				.setSmallIcon(smallIcon)
				.setColor(Color.parseColor("#3B82F6"))
				.setContentTitle(title)
				.setContentText(message)
				.setStyle(new NotificationCompat.BigTextStyle().bigText(message))
				.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
				.setPriority(NotificationCompat.PRIORITY_HIGH)
				.setAutoCancel(true)
				.setContentIntent(pi);

			nm.notify(notifId, builder.build());
		} catch (Throwable ignored) {}
	}
}
