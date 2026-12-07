package com.dongflix;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.core.content.FileProvider;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class UpdateCheckerDialog {

	public static final String DEFAULT_RAW_UPDATE_URL =
		"https://raw.githubusercontent.com/zahrulmo01-gif/dongflixapk/main/update-apk.json";

	private static final ExecutorService IO_EXECUTOR = Executors.newCachedThreadPool();
	private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
	private static Dialog activeDialog;
	private static Dialog activeChangelogDialog;

	public static class UpdateInfo {
		public String version = "";
		public String updateRaw = "";
		public boolean closedl = true;
		public boolean directUpdate = false;
		public String linkup = "";
	}

	public static String getAppVersionName(Context ctx) {
		if (ctx == null) return "1.0.0";
		try {
			String v = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0).versionName;
			return TextUtils.isEmpty(v) ? "1.0.0" : v;
		} catch (Exception e) {
			return "1.0.0";
		}
	}

	// Cek otomatis saat aplikasi dibuka: senyap jika sudah versi terbaru atau gagal jaringan
	public static void checkForUpdate(Activity activity) {
		checkForUpdate(activity, DEFAULT_RAW_UPDATE_URL, false, false);
	}

	// Cek manual dari tombol di Pengaturan: beri tahu jika sudah versi terbaru
	public static void checkManualForUpdate(Activity activity) {
		checkForUpdate(activity, DEFAULT_RAW_UPDATE_URL, false, true);
	}

	public static void checkForUpdate(Activity activity, String rawUrl, boolean forceShowForTest) {
		checkForUpdate(activity, rawUrl, forceShowForTest, false);
	}

	public static void checkForUpdate(
		Activity activity,
		String rawUrl,
		boolean forceShowForTest,
		boolean showStatusToast
	) {
		if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
		String targetUrl = (rawUrl == null || rawUrl.trim().isEmpty()) ? DEFAULT_RAW_UPDATE_URL : rawUrl.trim();
		if (forceShowForTest) {
			targetUrl = appendCacheBuster(targetUrl);
		}
		final String finalUrl = targetUrl;
		IO_EXECUTOR.execute(new Runnable() {
			@Override
			public void run() {
				try {
					String rawJson = fetchTextFromUrl(finalUrl);
					final UpdateInfo info = parseUpdateJson(rawJson);
					MAIN_HANDLER.post(new Runnable() {
						@Override
						public void run() {
							if (activity.isFinishing() || activity.isDestroyed()) return;
							if (info == null) {
								if (forceShowForTest || showStatusToast) {
									DongflixToast.show(activity, "Data update tidak valid");
								}
								return;
							}
							String currentVersion = getAppVersionName(activity);
							if (forceShowForTest || isRemoteVersionNewer(info.version, currentVersion)) {
								showDialog(activity, info, forceShowForTest);
							} else if (showStatusToast) {
								DongflixToast.show(activity, "Aplikasi sudah versi terbaru (" + currentVersion + ")");
							}
						}
					});
				} catch (final Exception e) {
					MAIN_HANDLER.post(new Runnable() {
						@Override
						public void run() {
							if (activity.isFinishing() || activity.isDestroyed()) return;
							if (forceShowForTest) {
								DongflixToast.show(activity, "Gagal mengambil raw GitHub: " + e.getMessage());
							} else if (showStatusToast) {
								DongflixToast.show(activity, "Gagal memeriksa pembaruan");
							}
						}
					});
				}
			}
		});
	}

	public static void showTestDialog(Activity activity, String rawUrl) {
		checkForUpdate(activity, rawUrl, true, false);
	}

	public static void showBottomSheet(
		Activity activity,
		String version,
		String updateText,
		String closedlStr,
		String directUpdateStr,
		String linkupUrl,
		boolean isTestMode
	) {
		if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
		UpdateInfo info = new UpdateInfo();
		info.version = version != null ? version.trim() : "";
		info.updateRaw = updateText != null ? updateText : "";
		String closeNorm = closedlStr != null ? closedlStr.trim().toLowerCase(Locale.US) : "true";
		info.closedl = !"false".equals(closeNorm);
		String directNorm = directUpdateStr != null ? directUpdateStr.trim().toLowerCase(Locale.US) : "false";
		info.directUpdate = "true".equals(directNorm);
		info.linkup = linkupUrl != null ? linkupUrl.trim() : "";
		showDialog(activity, info, isTestMode);
	}

	private static String appendCacheBuster(String url) {
		String sep = url.contains("?") ? "&" : "?";
		return url + sep + "t=" + System.currentTimeMillis();
	}

	private static String fetchTextFromUrl(String rawUrl) throws Exception {
		HttpURLConnection conn = null;
		BufferedReader reader = null;
		try {
			URL url = new URL(rawUrl);
			conn = (HttpURLConnection) url.openConnection();
			conn.setRequestMethod("GET");
			conn.setConnectTimeout(15000);
			conn.setReadTimeout(15000);
			conn.setUseCaches(false);
			conn.setRequestProperty("Cache-Control", "no-cache");
			conn.setRequestProperty("User-Agent", "Dongflix-Updater");
			int code = conn.getResponseCode();
			InputStream stream = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
			if (stream == null) throw new Exception("HTTP " + code);
			reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"));
			StringBuilder sb = new StringBuilder();
			String line;
			while ((line = reader.readLine()) != null) {
				sb.append(line).append('\n');
			}
			if (code < 200 || code >= 300) {
				throw new Exception("HTTP " + code);
			}
			return sb.toString();
		} finally {
			if (reader != null) {
				try { reader.close(); } catch (Exception ignored) {}
			}
			if (conn != null) {
				try { conn.disconnect(); } catch (Exception ignored) {}
			}
		}
	}

	private static UpdateInfo parseUpdateJson(String rawText) throws Exception {
		if (rawText == null) return null;
		String trimmed = rawText.trim();
		if (trimmed.isEmpty()) return null;
		JSONObject obj;
		if (trimmed.startsWith("[")) {
			JSONArray arr = new JSONArray(trimmed);
			if (arr.length() == 0) return null;
			obj = arr.getJSONObject(0);
		} else {
			obj = new JSONObject(trimmed);
		}
		UpdateInfo info = new UpdateInfo();
		info.version = obj.optString("version", "").trim();
		info.updateRaw = obj.optString("update", "");
		String closeRaw = obj.optString("closedl", "true").trim().toLowerCase(Locale.US);
		info.closedl = !"false".equals(closeRaw);
		String directRaw = obj.optString("direct_update", obj.optString("directUpdate", "false")).trim().toLowerCase(Locale.US);
		info.directUpdate = "true".equals(directRaw);
		info.linkup = obj.optString("linkup", obj.optString("url", "")).trim();
		return info;
	}

	private static boolean isRemoteVersionNewer(String remoteVer, String currentVer) {
		if (TextUtils.isEmpty(remoteVer)) return false;
		if (TextUtils.isEmpty(currentVer)) return true;
		String[] rParts = remoteVer.replaceAll("[^0-9.]", "").split("\\.");
		String[] cParts = currentVer.replaceAll("[^0-9.]", "").split("\\.");
		int len = Math.max(rParts.length, cParts.length);
		for (int i = 0; i < len; i++) {
			int r = 0;
			int c = 0;
			try { if (i < rParts.length && !rParts[i].isEmpty()) r = Integer.parseInt(rParts[i]); } catch (Exception ignored) {}
			try { if (i < cParts.length && !cParts[i].isEmpty()) c = Integer.parseInt(cParts[i]); } catch (Exception ignored) {}
			if (r > c) return true;
			if (r < c) return false;
		}
		return false;
	}

	private static List<String> parseUpdateBullets(String raw) {
		List<String> list = new ArrayList<>();
		if (raw == null || raw.trim().isEmpty()) return list;
		String normalized = raw.replace("\r\n", "\n");
		String[] parts = normalized.split(",\\s*Butir\\s+");
		for (String part : parts) {
			String cleaned = part.trim();
			if (cleaned.endsWith(",")) {
				cleaned = cleaned.substring(0, cleaned.length() - 1).trim();
			}
			if (cleaned.startsWith("Butir ")) {
				cleaned = cleaned.substring(6).trim();
			}
			if (!cleaned.isEmpty()) {
				list.add(cleaned);
			}
		}
		return list;
	}

	private static Typeface resolveFont(Context ctx) {
		String[] candidates = {
			"fonts/outfit_regular.ttf",
			"fonts/outfit_medium.ttf",
			"fonts/outfit.ttf",
			"fonts/Outfit-Regular.ttf",
			"fonts/productsans_reg.ttf"
		};
		for (String path : candidates) {
			try {
				Typeface tf = Typeface.createFromAsset(ctx.getAssets(), path);
				if (tf != null) return tf;
			} catch (Exception ignored) {}
		}
		return Typeface.DEFAULT;
	}

	private static int resolveVisualIconRes(Context ctx) {
		String[] names = {"ic_download", "ic_refresh", "ic_play1", "ic_profile"};
		for (String n : names) {
			int id = ctx.getResources().getIdentifier(n, "drawable", ctx.getPackageName());
			if (id > 0) return id;
		}
		return R.drawable.ic_profile;
	}

	private static void showDialog(final Activity activity, final UpdateInfo info, final boolean isTestMode) {
		dismissActiveDialog();
		final float d = activity.getResources().getDisplayMetrics().density;
		final Typeface tf = resolveFont(activity);

		final Dialog dialog = new Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		dialog.setCancelable(info.closedl);
		dialog.setCanceledOnTouchOutside(info.closedl);

		FrameLayout screenRoot = new FrameLayout(activity);
		screenRoot.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		GradientDrawable screenBg = new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{
				Color.parseColor("#091933"),
				Color.parseColor("#040914"),
				Color.parseColor("#000000")
			}
		);
		screenRoot.setBackground(screenBg);

		LinearLayout contentCol = new LinearLayout(activity);
		contentCol.setOrientation(LinearLayout.VERTICAL);
		contentCol.setGravity(Gravity.CENTER_VERTICAL);
		contentCol.setPadding((int) (26 * d), (int) (40 * d), (int) (26 * d), (int) (40 * d));
		contentCol.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Emblem lingkaran berlapis elegan di bagian atas
		FrameLayout emblemWrap = new FrameLayout(activity);
		int outerSz = (int) (164 * d);
		LinearLayout.LayoutParams emLp = new LinearLayout.LayoutParams(outerSz, outerSz);
		emLp.gravity = Gravity.CENTER_HORIZONTAL;
		emLp.bottomMargin = (int) (40 * d);
		emblemWrap.setLayoutParams(emLp);

		View ringOuter = new View(activity);
		ringOuter.setLayoutParams(new FrameLayout.LayoutParams(outerSz, outerSz, Gravity.CENTER));
		GradientDrawable outerGrad = new GradientDrawable();
		outerGrad.setShape(GradientDrawable.OVAL);
		outerGrad.setColor(Color.parseColor("#142563EB"));
		outerGrad.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#2E38BDF8"));
		ringOuter.setBackground(outerGrad);

		View ringMid = new View(activity);
		int midSz = (int) (118 * d);
		ringMid.setLayoutParams(new FrameLayout.LayoutParams(midSz, midSz, Gravity.CENTER));
		GradientDrawable midGrad = new GradientDrawable();
		midGrad.setShape(GradientDrawable.OVAL);
		midGrad.setColor(Color.parseColor("#241D4ED8"));
		midGrad.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#4D38BDF8"));
		ringMid.setBackground(midGrad);

		FrameLayout centerCore = new FrameLayout(activity);
		int coreSz = (int) (76 * d);
		centerCore.setLayoutParams(new FrameLayout.LayoutParams(coreSz, coreSz, Gravity.CENTER));
		GradientDrawable coreGrad = new GradientDrawable(
			GradientDrawable.Orientation.TL_BR,
			new int[]{Color.parseColor("#38BDF8"), Color.parseColor("#2563EB")}
		);
		coreGrad.setShape(GradientDrawable.OVAL);
		centerCore.setBackground(coreGrad);

		ImageView ivBadge = new ImageView(activity);
		int icSz = (int) (32 * d);
		ivBadge.setLayoutParams(new FrameLayout.LayoutParams(icSz, icSz, Gravity.CENTER));
		ivBadge.setImageResource(resolveVisualIconRes(activity));
		ivBadge.setColorFilter(Color.WHITE);
		ivBadge.setScaleType(ImageView.ScaleType.FIT_CENTER);
		centerCore.addView(ivBadge);

		emblemWrap.addView(ringOuter);
		emblemWrap.addView(ringMid);
		emblemWrap.addView(centerCore);
		contentCol.addView(emblemWrap);

		// Pill versi & mode ringkas di atas judul
		TextView tvPill = new TextView(activity);
		String verText = TextUtils.isEmpty(info.version) ? "TERBARU" : "VERSI " + info.version;
		String modeText = info.directUpdate ? "BROWSER" : "DALAM APLIKASI";
		tvPill.setText((isTestMode ? "UJI COBA  •  " : "") + verText + "  •  " + modeText);
		tvPill.setTextColor(Color.parseColor("#38BDF8"));
		tvPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		tvPill.setTypeface(tf, Typeface.NORMAL);
		tvPill.setPadding((int) (12 * d), (int) (5 * d), (int) (12 * d), (int) (5 * d));
		LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		pillLp.bottomMargin = (int) (12 * d);
		tvPill.setLayoutParams(pillLp);
		GradientDrawable pillBg = new GradientDrawable();
		pillBg.setColor(Color.parseColor("#0B0D11"));
		pillBg.setCornerRadius(100f);
		pillBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#2638BDF8"));
		tvPill.setBackground(pillBg);
		contentCol.addView(tvPill);

		// Judul utama rata kiri
		TextView tvTitle = new TextView(activity);
		tvTitle.setText("Pembaruan\nAplikasi\nTersedia");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 32f);
		tvTitle.setTypeface(tf, Typeface.NORMAL);
		tvTitle.setLineSpacing(2 * d, 1.05f);
		contentCol.addView(tvTitle);

		// Deskripsi singkat
		TextView tvDesc = new TextView(activity);
		String actionHint = info.directUpdate
			? "Tautan pembaruan akan dibuka di browser untuk mengunduh berkas."
			: "Berkas pembaruan akan diunduh dan dipasang langsung tanpa keluar ke browser.";
		tvDesc.setText("Versi terpasang " + getAppVersionName(activity) + ". " + actionHint);
		tvDesc.setTextColor(Color.parseColor("#94A3B8"));
		tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvDesc.setTypeface(tf, Typeface.NORMAL);
		tvDesc.setLineSpacing(3 * d, 1.2f);
		LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		descLp.topMargin = (int) (14 * d);
		descLp.bottomMargin = (int) (20 * d);
		tvDesc.setLayoutParams(descLp);
		contentCol.addView(tvDesc);

		// Progress unduhan in-app
		final LinearLayout progressBox = new LinearLayout(activity);
		progressBox.setOrientation(LinearLayout.VERTICAL);
		progressBox.setVisibility(View.GONE);
		progressBox.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
		LinearLayout.LayoutParams pBoxLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		pBoxLp.bottomMargin = (int) (16 * d);
		progressBox.setLayoutParams(pBoxLp);
		GradientDrawable pBoxBg = new GradientDrawable();
		pBoxBg.setColor(Color.parseColor("#0B0D11"));
		pBoxBg.setCornerRadius(14 * d);
		pBoxBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1E293B"));
		progressBox.setBackground(pBoxBg);

		final TextView tvProgressStatus = new TextView(activity);
		tvProgressStatus.setText("Mengunduh pembaruan... 0%");
		tvProgressStatus.setTextColor(Color.parseColor("#38BDF8"));
		tvProgressStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvProgressStatus.setTypeface(tf, Typeface.NORMAL);
		progressBox.addView(tvProgressStatus);

		final ProgressBar progressBar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
		progressBar.setMax(100);
		progressBar.setProgress(0);
		LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (7 * d)
		);
		pbLp.topMargin = (int) (8 * d);
		progressBar.setLayoutParams(pbLp);
		progressBox.addView(progressBar);
		contentCol.addView(progressBox);

		// Tombol utama
		final TextView btnPrimary = new TextView(activity);
		btnPrimary.setText(info.directUpdate ? "Buka di Browser" : "Update Sekarang");
		btnPrimary.setTextColor(Color.parseColor("#040914"));
		btnPrimary.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		btnPrimary.setTypeface(tf, Typeface.NORMAL);
		btnPrimary.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams priLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (52 * d)
		);
		btnPrimary.setLayoutParams(priLp);
		GradientDrawable priBg = new GradientDrawable();
		priBg.setColor(Color.WHITE);
		priBg.setCornerRadius(15 * d);
		btnPrimary.setBackground(priBg);
		contentCol.addView(btnPrimary);

		// Tombol Lihat Perubahan
		TextView btnChangelog = new TextView(activity);
		btnChangelog.setText("Lihat Perubahan");
		btnChangelog.setTextColor(Color.WHITE);
		btnChangelog.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		btnChangelog.setTypeface(tf, Typeface.NORMAL);
		btnChangelog.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams chgLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (48 * d)
		);
		chgLp.topMargin = (int) (10 * d);
		btnChangelog.setLayoutParams(chgLp);
		GradientDrawable chgBg = new GradientDrawable();
		chgBg.setColor(Color.parseColor("#0B0D11"));
		chgBg.setCornerRadius(15 * d);
		chgBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#24FFFFFF"));
		btnChangelog.setBackground(chgBg);
		btnChangelog.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				showChangelogSheet(activity, info, tf, d);
			}
		});
		contentCol.addView(btnChangelog);

		// Tombol tutup (Nanti Saja) sesuai closedl
		final TextView btnLater = new TextView(activity);
		btnLater.setText("Nanti Saja");
		btnLater.setTextColor(Color.parseColor("#94A3B8"));
		btnLater.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnLater.setTypeface(tf, Typeface.NORMAL);
		btnLater.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams latLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (42 * d)
		);
		latLp.topMargin = (int) (6 * d);
		btnLater.setLayoutParams(latLp);
		btnLater.setVisibility(info.closedl ? View.VISIBLE : View.GONE);
		btnLater.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				dialog.dismiss();
			}
		});
		contentCol.addView(btnLater);

		btnPrimary.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (TextUtils.isEmpty(info.linkup)) {
					DongflixToast.show(activity, "Tautan pembaruan belum tersedia");
					return;
				}
				if (info.directUpdate) {
					openExternalLink(activity, info.linkup);
					if (info.closedl) dialog.dismiss();
				} else {
					startInAppApkDownload(activity, dialog, info, btnPrimary, btnLater, progressBox, progressBar, tvProgressStatus, tf);
				}
			}
		});

		screenRoot.addView(contentCol);
		dialog.setContentView(screenRoot);

		Window win = dialog.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.parseColor("#000000")));
			win.setFormat(PixelFormat.TRANSLUCENT);
			win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				win.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
				win.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
				win.setStatusBarColor(Color.TRANSPARENT);
				win.setNavigationBarColor(Color.parseColor("#000000"));
			}
		}
		activeDialog = dialog;
		dialog.show();
	}

	private static void showChangelogSheet(final Activity activity, final UpdateInfo info, final Typeface tf, final float d) {
		if (activeChangelogDialog != null) {
			try {
				if (activeChangelogDialog.isShowing()) activeChangelogDialog.dismiss();
			} catch (Exception ignored) {}
			activeChangelogDialog = null;
		}
		final Dialog sheet = new Dialog(activity);
		sheet.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(activity);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (18 * d), (int) (18 * d), (int) (16 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#0B0D11"));
		bg.setCornerRadius(20 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1E293B"));
		root.setBackground(bg);

		TextView tvTitle = new TextView(activity);
		tvTitle.setText("Catatan Perubahan v" + info.version);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvTitle.setTypeface(tf, Typeface.NORMAL);
		root.addView(tvTitle);

		TextView tvMeta = new TextView(activity);
		tvMeta.setText(info.directUpdate ? "Mode: Buka di Browser" : "Mode: Pasang Langsung di Aplikasi");
		tvMeta.setTextColor(Color.parseColor("#38BDF8"));
		tvMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvMeta.setTypeface(tf, Typeface.NORMAL);
		LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		mLp.topMargin = (int) (3 * d);
		mLp.bottomMargin = (int) (12 * d);
		tvMeta.setLayoutParams(mLp);
		root.addView(tvMeta);

		ScrollView scroll = new ScrollView(activity);
		int maxH = Math.min((int) (300 * d), activity.getResources().getDisplayMetrics().heightPixels / 2);
		scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, maxH));

		LinearLayout listBox = new LinearLayout(activity);
		listBox.setOrientation(LinearLayout.VERTICAL);
		List<String> bullets = parseUpdateBullets(info.updateRaw);
		if (bullets.isEmpty()) {
			TextView empty = new TextView(activity);
			empty.setText("Peningkatan performa dan stabilitas aplikasi.");
			empty.setTextColor(Color.parseColor("#CBD5E1"));
			empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			empty.setTypeface(tf, Typeface.NORMAL);
			listBox.addView(empty);
		} else {
			for (String item : bullets) {
				TextView row = new TextView(activity);
				row.setText("• " + item);
				row.setTextColor(Color.parseColor("#E2E8F0"));
				row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
				row.setTypeface(tf, Typeface.NORMAL);
				row.setLineSpacing(2 * d, 1.15f);
				LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				rLp.bottomMargin = (int) (9 * d);
				row.setLayoutParams(rLp);
				listBox.addView(row);
			}
		}
		scroll.addView(listBox);
		root.addView(scroll);

		TextView btnDone = new TextView(activity);
		btnDone.setText("Tutup");
		btnDone.setTextColor(Color.WHITE);
		btnDone.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnDone.setTypeface(tf, Typeface.NORMAL);
		btnDone.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (42 * d)
		);
		dLp.topMargin = (int) (14 * d);
		btnDone.setLayoutParams(dLp);
		GradientDrawable dBg = new GradientDrawable();
		dBg.setColor(Color.parseColor("#2563EB"));
		dBg.setCornerRadius(100f);
		btnDone.setBackground(dBg);
		btnDone.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				sheet.dismiss();
			}
		});
		root.addView(btnDone);

		sheet.setContentView(root);
		Window win = sheet.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			win.setFormat(PixelFormat.TRANSLUCENT);
			int screenW = activity.getResources().getDisplayMetrics().widthPixels;
			win.setLayout(Math.min((int) (365 * d), screenW - (int) (24 * d)), ViewGroup.LayoutParams.WRAP_CONTENT);
			win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
			win.setDimAmount(0.7f);
		}
		activeChangelogDialog = sheet;
		sheet.show();
	}

	private static void openExternalLink(Activity activity, String url) {
		try {
			Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
			activity.startActivity(intent);
		} catch (Exception e) {
			DongflixToast.show(activity, "Gagal membuka browser");
		}
	}

	private static void startInAppApkDownload(
		final Activity activity,
		final Dialog dialog,
		final UpdateInfo info,
		final TextView btnAction,
		final TextView btnClose,
		final LinearLayout progressBox,
		final ProgressBar progressBar,
		final TextView tvProgressStatus,
		final Typeface tf
	) {
		btnAction.setEnabled(false);
		btnAction.setAlpha(0.6f);
		btnClose.setEnabled(false);
		dialog.setCancelable(false);
		dialog.setCanceledOnTouchOutside(false);
		progressBox.setVisibility(View.VISIBLE);
		tvProgressStatus.setText("Menyiapkan unduhan... 0%");

		IO_EXECUTOR.execute(new Runnable() {
			@Override
			public void run() {
				HttpURLConnection conn = null;
				InputStream in = null;
				FileOutputStream out = null;
				try {
					File dir = activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
					if (dir == null) dir = activity.getCacheDir();
					if (!dir.exists()) dir.mkdirs();
					String safeVer = TextUtils.isEmpty(info.version) ? "update" : info.version.replaceAll("[^a-zA-Z0-9._-]", "_");
					final File apkFile = new File(dir, "dongflix_" + safeVer + ".apk");
					if (apkFile.exists()) apkFile.delete();

					URL url = new URL(info.linkup);
					conn = (HttpURLConnection) url.openConnection();
					conn.setRequestMethod("GET");
					conn.setConnectTimeout(20000);
					conn.setReadTimeout(30000);
					conn.setInstanceFollowRedirects(true);
					conn.setRequestProperty("User-Agent", "Dongflix-InApp-Updater");

					int code = conn.getResponseCode();
					if (code < 200 || code >= 300) {
						throw new Exception("HTTP " + code);
					}

					long totalBytes = conn.getContentLengthLong();
					in = conn.getInputStream();
					out = new FileOutputStream(apkFile);
					byte[] buf = new byte[8192];
					long downloaded = 0L;
					int lastPct = -1;
					int read;
					while ((read = in.read(buf)) != -1) {
						out.write(buf, 0, read);
						downloaded += read;
						if (totalBytes > 0L) {
							final int pct = (int) Math.min(100L, (downloaded * 100L) / totalBytes);
							if (pct != lastPct) {
								lastPct = pct;
								final long dlNow = downloaded;
								final long totNow = totalBytes;
								MAIN_HANDLER.post(new Runnable() {
									@Override
									public void run() {
										progressBar.setProgress(pct);
										tvProgressStatus.setText(String.format(
											Locale.US,
											"Mengunduh... %d%% (%.1f / %.1f MB)",
											pct,
											dlNow / (1024f * 1024f),
											totNow / (1024f * 1024f)
										));
									}
								});
							}
						} else {
							final long dlNow = downloaded;
							MAIN_HANDLER.post(new Runnable() {
								@Override
								public void run() {
									tvProgressStatus.setText(String.format(
										Locale.US,
										"Mengunduh... %.1f MB",
										dlNow / (1024f * 1024f)
									));
								}
							});
						}
					}
					out.flush();

					MAIN_HANDLER.post(new Runnable() {
						@Override
						public void run() {
							progressBar.setProgress(100);
							tvProgressStatus.setText("Unduhan selesai. Membuka pemasangan...");
							installApkInApp(activity, apkFile);
							if (info.closedl) {
								dialog.setCancelable(true);
								btnClose.setEnabled(true);
							}
							btnAction.setEnabled(true);
							btnAction.setAlpha(1f);
							btnAction.setText("Pasang Ulang");
							btnAction.setTypeface(tf, Typeface.NORMAL);
						}
					});
				} catch (final Exception ex) {
					MAIN_HANDLER.post(new Runnable() {
						@Override
						public void run() {
							tvProgressStatus.setText("Gagal: " + ex.getMessage());
							btnAction.setEnabled(true);
							btnAction.setAlpha(1f);
							btnAction.setText("Coba Lagi");
							btnAction.setTypeface(tf, Typeface.NORMAL);
							if (info.closedl) {
								dialog.setCancelable(true);
								btnClose.setEnabled(true);
							}
							DongflixToast.show(activity, "Unduhan gagal");
						}
					});
				} finally {
					if (out != null) {
						try { out.close(); } catch (Exception ignored) {}
					}
					if (in != null) {
						try { in.close(); } catch (Exception ignored) {}
					}
					if (conn != null) {
						try { conn.disconnect(); } catch (Exception ignored) {}
					}
				}
			}
		});
	}

	private static void installApkInApp(Activity activity, File apkFile) {
		if (activity == null || apkFile == null || !apkFile.exists()) return;
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			if (!activity.getPackageManager().canRequestPackageInstalls()) {
				DongflixToast.show(activity, "Izinkan instalasi dari sumber ini");
				try {
					Intent permIntent = new Intent(
						android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
						Uri.parse("package:" + activity.getPackageName())
					);
					activity.startActivity(permIntent);
				} catch (Exception ignored) {}
				return;
			}
		}
		try {
			Intent intent = new Intent(Intent.ACTION_VIEW);
			Uri apkUri;
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
				apkUri = FileProvider.getUriForFile(
					activity,
					activity.getPackageName() + ".fileprovider",
					apkFile
				);
				intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
			} else {
				apkUri = Uri.fromFile(apkFile);
			}
			intent.setDataAndType(apkUri, "application/vnd.android.package-archive");
			intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
			activity.startActivity(intent);
		} catch (Exception e) {
			DongflixToast.show(activity, "Gagal membuka installer");
		}
	}

	public static void dismissActiveDialog() {
		if (activeChangelogDialog != null) {
			try {
				if (activeChangelogDialog.isShowing()) activeChangelogDialog.dismiss();
			} catch (Exception ignored) {}
			activeChangelogDialog = null;
		}
		if (activeDialog != null) {
			try {
				if (activeDialog.isShowing()) activeDialog.dismiss();
			} catch (Exception ignored) {}
			activeDialog = null;
		}
	}
}
