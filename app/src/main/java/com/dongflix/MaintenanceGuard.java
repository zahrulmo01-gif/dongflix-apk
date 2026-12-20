package com.dongflix;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.lang.ref.WeakReference;

public final class MaintenanceGuard {

	private static final String FIREBASE_DB_URL =
		"https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";

	private static final String PREFS_NAME = "dongflix_maintenance";
	private static final String PREF_ENABLED = "enabled";

	private static boolean installed = false;
	private static boolean isMaintenance = false;
	private static boolean adminBypass = false;
	private static WeakReference<Activity> currentActivityRef = new WeakReference<>(null);
	private static WeakReference<Activity> blockedActivityRef = new WeakReference<>(null);
	private static WeakReference<Dialog> activeDialogRef = new WeakReference<>(null);

	private MaintenanceGuard() {}

	public static boolean isMaintenance() {
		return isMaintenance && !adminBypass;
	}

	public static void setAdminBypass(boolean bypass) {
		adminBypass = bypass;
		if (bypass) {
			dismissDialog();
		}
	}

	public static void markBlockedOnCreate(@NonNull Activity activity) {
		blockedActivityRef = new WeakReference<>(activity);
	}

	public static void install(@NonNull final Application app) {
		if (installed) return;
		installed = true;
		isMaintenance = app.getSharedPreferences(PREFS_NAME, Application.MODE_PRIVATE)
			.getBoolean(PREF_ENABLED, false);

		app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
			@Override public void onActivityCreated(@NonNull Activity a, @Nullable Bundle b) {}
			@Override public void onActivityStarted(@NonNull Activity a) {}

			@Override
			public void onActivityResumed(@NonNull Activity activity) {
				if (activity instanceof CrashLogActivity || activity instanceof SplashActivity) return;
				currentActivityRef = new WeakReference<>(activity);
				if (isMaintenance && !(adminBypass && activity instanceof SettingsActivity)) {
					showDialog(activity);
				} else {
					dismissDialog();
				}
			}

			@Override
			public void onActivityPaused(@NonNull Activity activity) {
				Activity cur = currentActivityRef.get();
				if (cur == activity) {
					dismissDialog();
					currentActivityRef.clear();
				}
			}

			@Override public void onActivityStopped(@NonNull Activity a) {}
			@Override public void onActivitySaveInstanceState(@NonNull Activity a, @NonNull Bundle b) {}

			@Override
			public void onActivityDestroyed(@NonNull Activity activity) {
				Activity cur = currentActivityRef.get();
				if (cur == activity) {
					dismissDialog();
					currentActivityRef.clear();
				}
			}
		});

		try {
			FirebaseDatabase.getInstance(FIREBASE_DB_URL)
				.getReference("settings")
				.child("maintenance")
				.addValueEventListener(new ValueEventListener() {
					@Override
					public void onDataChange(@NonNull DataSnapshot snapshot) {
						Object val = snapshot.getValue();
						boolean enabled = Boolean.TRUE.equals(val)
							|| (val instanceof String && "true".equalsIgnoreCase(((String) val).trim()));
						isMaintenance = enabled;
						app.getSharedPreferences(PREFS_NAME, Application.MODE_PRIVATE)
							.edit().putBoolean(PREF_ENABLED, enabled).apply();
						Activity act = currentActivityRef.get();
						if (enabled) {
							if (act != null && !act.isFinishing() && !act.isDestroyed()
								&& !(adminBypass && act instanceof SettingsActivity)) {
								showDialog(act);
							}
						} else {
							dismissDialog();
							Activity blocked = blockedActivityRef.get();
							blockedActivityRef.clear();
							if (blocked != null && !blocked.isFinishing() && !blocked.isDestroyed()) {
								blocked.recreate();
							}
						}
					}

					@Override public void onCancelled(@NonNull DatabaseError error) {}
				});
		} catch (Throwable ignored) {}
	}

	private static void showDialog(@NonNull final Activity activity) {
		if (activity.isFinishing() || activity.isDestroyed()) return;
		Dialog existing = activeDialogRef.get();
		if (existing != null && existing.isShowing()) return;

		float d = activity.getResources().getDisplayMetrics().density;
		Dialog dialog = new Dialog(activity);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
		dialog.setCancelable(false);
		dialog.setCanceledOnTouchOutside(false);

		LinearLayout card = new LinearLayout(activity);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setGravity(Gravity.CENTER_HORIZONTAL);
		card.setPadding((int) (22 * d), (int) (24 * d), (int) (22 * d), (int) (20 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#141821"));
		bg.setCornerRadius(18 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1FFFFFFF"));
		card.setBackground(bg);

		TextView tvTitle = new TextView(activity);
		tvTitle.setText("Sedang Maintenance");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		tvTitle.setTypeface(FontHelper.getBold(activity), Typeface.BOLD);
		tvTitle.setGravity(Gravity.CENTER);
		card.addView(tvTitle);

		TextView tvMsg = new TextView(activity);
		tvMsg.setText("Aplikasi sedang dalam perbaikan sementara. Silakan coba kembali beberapa saat lagi.");
		tvMsg.setTextColor(Color.parseColor("#94A3B8"));
		tvMsg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tvMsg.setTypeface(FontHelper.getRegular(activity), Typeface.NORMAL);
		tvMsg.setGravity(Gravity.CENTER);
		tvMsg.setLineSpacing(2 * d, 1f);
		LinearLayout.LayoutParams msgLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		msgLp.topMargin = (int) (10 * d);
		msgLp.bottomMargin = (int) (20 * d);
		tvMsg.setLayoutParams(msgLp);
		card.addView(tvMsg);

		TextView btnClose = new TextView(activity);
		btnClose.setText("Tutup Aplikasi");
		btnClose.setTextColor(Color.WHITE);
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnClose.setTypeface(FontHelper.getBold(activity), Typeface.BOLD);
		btnClose.setGravity(Gravity.CENTER);
		btnClose.setPadding((int) (16 * d), (int) (11 * d), (int) (16 * d), (int) (11 * d));
		GradientDrawable btnBg = new GradientDrawable();
		btnBg.setColor(Color.parseColor("#E50914"));
		btnBg.setCornerRadius(12 * d);
		btnClose.setBackground(btnBg);
		btnClose.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				activity.finishAffinity();
			}
		});
		card.addView(btnClose);

		dialog.setContentView(card);
		Window win = dialog.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			int screenW = activity.getResources().getDisplayMetrics().widthPixels;
			win.setLayout(Math.min((int) (340 * d), screenW - (int) (40 * d)), ViewGroup.LayoutParams.WRAP_CONTENT);
		}
		try {
			dialog.show();
			activeDialogRef = new WeakReference<>(dialog);
		} catch (Throwable ignored) {}
	}

	private static void dismissDialog() {
		Dialog d = activeDialogRef.get();
		activeDialogRef.clear();
		if (d != null) {
			try {
				if (d.isShowing()) d.dismiss();
			} catch (Throwable ignored) {}
		}
	}
}
