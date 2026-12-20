package com.dongflix.admin;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.util.List;

public class MainActivity extends AppCompatActivity {

	private static final int REQ_POST_NOTIF = 101;
	private static final int ACCENT = Color.parseColor("#3B82F6");

	private TextView tvStatusPill;
	private TextView tvBadgeNotifAccess;
	private TextView tvBadgePostNotif;
	private TextView tvBadgeBattery;
	private TextView tvBadgeService;
	private TextView btnToggleService;
	private LinearLayout pendingListContainer;
	private LinearLayout logListContainer;

	private final BroadcastReceiver logReceiver = new BroadcastReceiver() {
		@Override public void onReceive(Context context, Intent intent) {
			renderLogs();
			refreshPendingDonations();
		}
	};

	@Override
	protected void onCreate(@Nullable Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().setStatusBarColor(Color.parseColor("#0B0C10"));
			getWindow().setNavigationBarColor(Color.parseColor("#0B0C10"));
		}
		buildUi();
		registerLogReceiver();
		if (isNotificationAccessEnabled() && !AdminKeepAliveService.isRunning) {
			startKeepAlive();
		}
		refreshAllStatuses();
		refreshPendingDonations();
		renderLogs();
	}

	@Override
	protected void onResume() {
		super.onResume();
		refreshAllStatuses();
		renderLogs();
	}

	@Override
	protected void onDestroy() {
		try { unregisterReceiver(logReceiver); } catch (Exception ignored) {}
		super.onDestroy();
	}

	private void registerLogReceiver() {
		IntentFilter filter = new IntentFilter(AdminLogStore.ACTION_LOG_UPDATED);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
			registerReceiver(logReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
		} else {
			registerReceiver(logReceiver, filter);
		}
	}

	private void buildUi() {
		float d = getResources().getDisplayMetrics().density;
		ScrollView sv = new ScrollView(this);
		sv.setBackgroundColor(Color.parseColor("#0B0C10"));
		sv.setFillViewport(true);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (16 * d), (int) (20 * d), (int) (16 * d), (int) (32 * d));

		// Header
		LinearLayout header = new LinearLayout(this);
		header.setOrientation(LinearLayout.HORIZONTAL);
		header.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		hLp.bottomMargin = (int) (16 * d);
		header.setLayoutParams(hLp);

		LinearLayout titleCol = new LinearLayout(this);
		titleCol.setOrientation(LinearLayout.VERTICAL);
		titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView tvTitle = new TextView(this);
		tvTitle.setText("Dongflix Admin");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
		tvTitle.setTypeface(null, Typeface.BOLD);
		TextView tvSub = new TextView(this);
		tvSub.setText("Auto-verifikasi donasi ShopeePay realtime");
		tvSub.setTextColor(Color.parseColor("#94A3B8"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		titleCol.addView(tvTitle);
		titleCol.addView(tvSub);

		tvStatusPill = new TextView(this);
		tvStatusPill.setText("Perlu Izin");
		tvStatusPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvStatusPill.setTypeface(null, Typeface.BOLD);
		tvStatusPill.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));

		header.addView(titleCol);
		header.addView(tvStatusPill);
		root.addView(header);

		// Card 1: Tahap Pengaturan Latar Belakang
		LinearLayout setupCard = createCard(d);
		setupCard.addView(cardTitle("Tahap Berjalan di Latar Belakang", d));

		tvBadgeNotifAccess = new TextView(this);
		setupCard.addView(buildStepRow(
			"1. Akses Notifikasi (Wajib)",
			"Izinkan Dongflix Admin membaca notifikasi ShopeePay masuk.",
			tvBadgeNotifAccess,
			"Buka Pengaturan",
			new View.OnClickListener() {
				@Override public void onClick(View v) {
					try {
						startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
					} catch (Exception e) {
						toast("Buka Pengaturan > Akses Notifikasi");
					}
				}
			},
			d
		));

		tvBadgePostNotif = new TextView(this);
		setupCard.addView(buildStepRow(
			"2. Izin Notifikasi Layanan",
			"Agar notifikasi status layanan latar belakang & hasil verifikasi tampil.",
			tvBadgePostNotif,
			"Izinkan",
			new View.OnClickListener() {
				@Override public void onClick(View v) {
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
						ActivityCompat.requestPermissions(
							MainActivity.this,
							new String[]{Manifest.permission.POST_NOTIFICATIONS},
							REQ_POST_NOTIF
						);
					} else {
						toast("Sudah otomatis diizinkan di Android ini");
					}
				}
			},
			d
		));

		tvBadgeBattery = new TextView(this);
		setupCard.addView(buildStepRow(
			"3. Matikan Optimasi Baterai",
			"Cegah sistem mematikan aplikasi saat layar mati.",
			tvBadgeBattery,
			"Bebaskan",
			new View.OnClickListener() {
				@Override public void onClick(View v) {
					requestIgnoreBattery();
				}
			},
			d
		));

		tvBadgeService = new TextView(this);
		btnToggleService = new TextView(this);
		setupCard.addView(buildStepRow(
			"4. Layanan Realtime Latar Belakang",
			"Menjaga aplikasi tetap hidup agar notifikasi dicek instan.",
			tvBadgeService,
			"Aktifkan",
			new View.OnClickListener() {
				@Override public void onClick(View v) {
					if (AdminKeepAliveService.isRunning) {
						stopService(new Intent(MainActivity.this, AdminKeepAliveService.class));
						AdminKeepAliveService.isRunning = false;
						toast("Layanan dihentikan");
					} else {
						startKeepAlive();
						toast("Layanan latar belakang aktif");
					}
					refreshAllStatuses();
				}
			},
			btnToggleService,
			d
		));

		TextView tvTips = new TextView(this);
		tvTips.setText("5. Tips HP (Xiaomi/Oppo/Vivo/Realme/Samsung): aktifkan Autostart untuk Dongflix Admin, pilih baterai 'Tidak Dibatasi', dan kunci aplikasi di layar Recent Apps.");
		tvTips.setTextColor(Color.parseColor("#94A3B8"));
		tvTips.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvTips.setPadding(0, (int) (8 * d), 0, 0);
		setupCard.addView(tvTips);
		root.addView(setupCard);

		// Card 2: Simulasi / Uji Nominal
		LinearLayout testCard = createCard(d);
		testCard.addView(cardTitle("Uji Cek & Setujui Nominal", d));
		LinearLayout testRow = new LinearLayout(this);
		testRow.setOrientation(LinearLayout.HORIZONTAL);
		testRow.setGravity(Gravity.CENTER_VERTICAL);
		final EditText etTestNom = new EditText(this);
		etTestNom.setHint("Contoh: 10000");
		etTestNom.setHintTextColor(Color.parseColor("#64748B"));
		etTestNom.setTextColor(Color.WHITE);
		etTestNom.setInputType(InputType.TYPE_CLASS_NUMBER);
		etTestNom.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
		GradientDrawable etBg = new GradientDrawable();
		etBg.setColor(Color.parseColor("#0F131C"));
		etBg.setCornerRadius(10 * d);
		etBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#24FFFFFF"));
		etTestNom.setBackground(etBg);
		LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		etLp.rightMargin = (int) (8 * d);
		etTestNom.setLayoutParams(etLp);

		TextView btnTest = makePillBtn("Uji", ACCENT, d);
		btnTest.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				String raw = etTestNom.getText() != null ? etTestNom.getText().toString().replaceAll("[^0-9]", "") : "";
				if (raw.isEmpty()) {
					toast("Masukkan nominal dulu");
					return;
				}
				final long nom = Long.parseLong(raw);
				toast("Memeriksa Firebase...");
				FirebaseAdminClient.findAndApprovePendingDonation(nom, "Manual Test", new FirebaseAdminClient.MatchCallback() {
					@Override public void onResult(boolean approved, FirebaseAdminClient.PendingDonation matched, String message) {
						AdminLogStore.add(
							MainActivity.this,
							(approved ? "✅ Uji Disetujui: " : "Uji Tidak Cocok: ") + FirebaseAdminClient.formatRupiah(nom),
							message,
							approved ? "approved" : "nomatch"
						);
						toast(message);
						renderLogs();
						refreshPendingDonations();
					}
				});
			}
		});
		testRow.addView(etTestNom);
		testRow.addView(btnTest);
		testCard.addView(testRow);
		root.addView(testCard);

		// Card 3: Donasi Menunggu di Firebase
		LinearLayout pendCard = createCard(d);
		LinearLayout pendHead = new LinearLayout(this);
		pendHead.setOrientation(LinearLayout.HORIZONTAL);
		pendHead.setGravity(Gravity.CENTER_VERTICAL);
		TextView tvPT = cardTitle("Donasi Menunggu (Firebase)", d);
		tvPT.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView btnRef = makePillBtn("Refresh", Color.parseColor("#1E293B"), d);
		btnRef.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { refreshPendingDonations(); }
		});
		pendHead.addView(tvPT);
		pendHead.addView(btnRef);
		pendCard.addView(pendHead);

		pendingListContainer = new LinearLayout(this);
		pendingListContainer.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams plLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		plLp.topMargin = (int) (10 * d);
		pendingListContainer.setLayoutParams(plLp);
		pendCard.addView(pendingListContainer);
		root.addView(pendCard);

		// Card 4: Log Notifikasi Masuk Realtime
		LinearLayout logCard = createCard(d);
		LinearLayout logHead = new LinearLayout(this);
		logHead.setOrientation(LinearLayout.HORIZONTAL);
		logHead.setGravity(Gravity.CENTER_VERTICAL);
		TextView tvLT = cardTitle("Log Notifikasi ShopeePay", d);
		tvLT.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView btnClear = makePillBtn("Hapus Log", Color.parseColor("#29EF4444"), d);
		btnClear.setTextColor(Color.parseColor("#FCA5A5"));
		btnClear.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { AdminLogStore.clear(MainActivity.this); }
		});
		logHead.addView(tvLT);
		logHead.addView(btnClear);
		logCard.addView(logHead);

		logListContainer = new LinearLayout(this);
		logListContainer.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams llLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		llLp.topMargin = (int) (10 * d);
		logListContainer.setLayoutParams(llLp);
		logCard.addView(logListContainer);
		root.addView(logCard);

		sv.addView(root);
		setContentView(sv);
	}

	private LinearLayout buildStepRow(String title, String desc, TextView badge, String btnLabel, View.OnClickListener click, float d) {
		return buildStepRow(title, desc, badge, btnLabel, click, makePillBtn(btnLabel, ACCENT, d), d);
	}

	private LinearLayout buildStepRow(String title, String desc, TextView badge, String btnLabel, View.OnClickListener click, TextView btn, float d) {
		LinearLayout box = new LinearLayout(this);
		box.setOrientation(LinearLayout.VERTICAL);
		box.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.bottomMargin = (int) (8 * d);
		box.setLayoutParams(lp);
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#0F131C"));
		bg.setCornerRadius(12 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		box.setBackground(bg);

		LinearLayout top = new LinearLayout(this);
		top.setOrientation(LinearLayout.HORIZONTAL);
		top.setGravity(Gravity.CENTER_VERTICAL);
		TextView tvT = new TextView(this);
		tvT.setText(title);
		tvT.setTextColor(Color.WHITE);
		tvT.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tvT.setTypeface(null, Typeface.BOLD);
		tvT.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		badge.setTypeface(null, Typeface.BOLD);
		badge.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));
		top.addView(tvT);
		top.addView(badge);

		LinearLayout bot = new LinearLayout(this);
		bot.setOrientation(LinearLayout.HORIZONTAL);
		bot.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		bLp.topMargin = (int) (6 * d);
		bot.setLayoutParams(bLp);
		TextView tvD = new TextView(this);
		tvD.setText(desc);
		tvD.setTextColor(Color.parseColor("#94A3B8"));
		tvD.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		dLp.rightMargin = (int) (8 * d);
		tvD.setLayoutParams(dLp);

		btn.setText(btnLabel);
		btn.setTextColor(Color.WHITE);
		btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		btn.setTypeface(null, Typeface.BOLD);
		btn.setPadding((int) (12 * d), (int) (7 * d), (int) (12 * d), (int) (7 * d));
		GradientDrawable btnBg = new GradientDrawable();
		btnBg.setColor(ACCENT);
		btnBg.setCornerRadius(9 * d);
		btn.setBackground(btnBg);
		btn.setOnClickListener(click);

		bot.addView(tvD);
		bot.addView(btn);
		box.addView(top);
		box.addView(bot);
		return box;
	}

	private void refreshAllStatuses() {
		boolean notifAccess = isNotificationAccessEnabled();
		boolean postNotif = isPostNotifGranted();
		boolean batteryOk = isIgnoringBatteryOptimizations();
		boolean svcRunning = AdminKeepAliveService.isRunning;

		setBadge(tvBadgeNotifAccess, notifAccess, "Aktif", "Belum");
		setBadge(tvBadgePostNotif, postNotif, "Aktif", "Belum");
		setBadge(tvBadgeBattery, batteryOk, "Bebas", "Dibatasi");
		setBadge(tvBadgeService, svcRunning, "Berjalan", "Berhenti");

		if (btnToggleService != null) {
			btnToggleService.setText(svcRunning ? "Hentikan" : "Aktifkan");
		}
		boolean ready = notifAccess && batteryOk && svcRunning;
		setBadge(tvStatusPill, ready, "Aktif Realtime", "Perlu Izin");
	}

	private void setBadge(TextView tv, boolean ok, String okTxt, String warnTxt) {
		if (tv == null) return;
		tv.setText(ok ? okTxt : warnTxt);
		tv.setTextColor(Color.parseColor(ok ? "#34D399" : "#FBBF24"));
		GradientDrawable bg = new GradientDrawable();
		bg.setCornerRadius(999f);
		bg.setColor(Color.parseColor(ok ? "#2210B981" : "#24F59E0B"));
		tv.setBackground(bg);
	}

	private void refreshPendingDonations() {
		if (pendingListContainer == null) return;
		final float d = getResources().getDisplayMetrics().density;
		pendingListContainer.removeAllViews();
		TextView tvL = new TextView(this);
		tvL.setText("Memuat...");
		tvL.setTextColor(Color.parseColor("#94A3B8"));
		tvL.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		pendingListContainer.addView(tvL);

		FirebaseAdminClient.fetchPendingDonations(new FirebaseAdminClient.ListCallback() {
			@Override public void onResult(List<FirebaseAdminClient.PendingDonation> items, String error) {
				if (isFinishing() || isDestroyed()) return;
				pendingListContainer.removeAllViews();
				if (error != null) {
					TextView tvE = new TextView(MainActivity.this);
					tvE.setText("Gagal memuat: " + error);
					tvE.setTextColor(Color.parseColor("#FCA5A5"));
					tvE.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
					pendingListContainer.addView(tvE);
					return;
				}
				if (items.isEmpty()) {
					TextView tvNone = new TextView(MainActivity.this);
					tvNone.setText("Tidak ada donasi menunggu saat ini.");
					tvNone.setTextColor(Color.parseColor("#64748B"));
					tvNone.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
					pendingListContainer.addView(tvNone);
					return;
				}
				for (FirebaseAdminClient.PendingDonation p : items) {
					LinearLayout row = new LinearLayout(MainActivity.this);
					row.setOrientation(LinearLayout.VERTICAL);
					row.setPadding((int) (10 * d), (int) (9 * d), (int) (10 * d), (int) (9 * d));
					LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
						ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
					);
					lp.bottomMargin = (int) (6 * d);
					row.setLayoutParams(lp);
					GradientDrawable bg = new GradientDrawable();
					bg.setColor(Color.parseColor("#0F131C"));
					bg.setCornerRadius(10 * d);
					row.setBackground(bg);

					TextView tv1 = new TextView(MainActivity.this);
					tv1.setText(p.name + "  •  " + FirebaseAdminClient.formatRupiah(p.nominal));
					tv1.setTextColor(Color.WHITE);
					tv1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
					tv1.setTypeface(null, Typeface.BOLD);

					TextView tv2 = new TextView(MainActivity.this);
					tv2.setText("#" + p.orderId + "  •  " + p.email);
					tv2.setTextColor(Color.parseColor("#94A3B8"));
					tv2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
					row.addView(tv1);
					row.addView(tv2);
					pendingListContainer.addView(row);
				}
			}
		});
	}

	private void renderLogs() {
		if (logListContainer == null) return;
		float d = getResources().getDisplayMetrics().density;
		logListContainer.removeAllViews();
		List<AdminLogStore.LogEntry> logs = AdminLogStore.getAll(this);
		if (logs.isEmpty()) {
			TextView tv = new TextView(this);
			tv.setText("Belum ada notifikasi masuk.");
			tv.setTextColor(Color.parseColor("#64748B"));
			tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			logListContainer.addView(tv);
			return;
		}
		for (AdminLogStore.LogEntry e : logs) {
			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.VERTICAL);
			row.setPadding((int) (10 * d), (int) (8 * d), (int) (10 * d), (int) (8 * d));
			LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			lp.bottomMargin = (int) (6 * d);
			row.setLayoutParams(lp);
			GradientDrawable bg = new GradientDrawable();
			bg.setColor(Color.parseColor("#0F131C"));
			bg.setCornerRadius(10 * d);
			row.setBackground(bg);

			int col = "approved".equals(e.status) ? Color.parseColor("#34D399")
				: ("nomatch".equals(e.status) ? Color.parseColor("#FBBF24") : Color.parseColor("#E2E8F0"));
			TextView tv1 = new TextView(this);
			tv1.setText(e.title);
			tv1.setTextColor(col);
			tv1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			tv1.setTypeface(null, Typeface.BOLD);

			TextView tv2 = new TextView(this);
			tv2.setText(e.formatTime() + " • " + e.detail);
			tv2.setTextColor(Color.parseColor("#94A3B8"));
			tv2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
			row.addView(tv1);
			row.addView(tv2);
			logListContainer.addView(row);
		}
	}

	private void startKeepAlive() {
		try {
			Intent svc = new Intent(this, AdminKeepAliveService.class);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				startForegroundService(svc);
			} else {
				startService(svc);
			}
		} catch (Exception e) {
			toast("Gagal menjalankan layanan: " + e.getMessage());
		}
	}

	private void requestIgnoreBattery() {
		try {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
				Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
				i.setData(Uri.parse("package:" + getPackageName()));
				startActivity(i);
			}
		} catch (Exception e) {
			try {
				startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
			} catch (Exception ignored) {
				toast("Buka Pengaturan Baterai secara manual");
			}
		}
	}

	private boolean isNotificationAccessEnabled() {
		String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
		if (flat == null || flat.isEmpty()) return false;
		String myComp = new ComponentName(this, ShopeePayListenerService.class).flattenToString();
		return flat.contains(myComp) || flat.contains(getPackageName());
	}

	private boolean isPostNotifGranted() {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true;
		return ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
			== PackageManager.PERMISSION_GRANTED;
	}

	private boolean isIgnoringBatteryOptimizations() {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true;
		PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
		return pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
	}

	private LinearLayout createCard(float d) {
		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding((int) (14 * d), (int) (14 * d), (int) (14 * d), (int) (14 * d));
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.bottomMargin = (int) (12 * d);
		card.setLayoutParams(lp);
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#13161F"));
		bg.setCornerRadius(16 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		card.setBackground(bg);
		return card;
	}

	private TextView cardTitle(String text, float d) {
		TextView tv = new TextView(this);
		tv.setText(text);
		tv.setTextColor(Color.WHITE);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tv.setTypeface(null, Typeface.BOLD);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.bottomMargin = (int) (10 * d);
		tv.setLayoutParams(lp);
		return tv;
	}

	private TextView makePillBtn(String label, int color, float d) {
		TextView tv = new TextView(this);
		tv.setText(label);
		tv.setTextColor(Color.WHITE);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tv.setTypeface(null, Typeface.BOLD);
		tv.setGravity(Gravity.CENTER);
		tv.setPadding((int) (14 * d), (int) (8 * d), (int) (14 * d), (int) (8 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(color);
		bg.setCornerRadius(10 * d);
		tv.setBackground(bg);
		return tv;
	}

	private void toast(String msg) {
		Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
	}
}
