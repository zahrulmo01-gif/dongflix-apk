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

	public static void checkForUpdate(Activity activity) {
		checkForUpdate(activity, DEFAULT_RAW_UPDATE_URL, false);
	}

	public static void checkForUpdate(Activity activity, boolean forceShowForTest) {
		checkForUpdate(activity, DEFAULT_RAW_UPDATE_URL, forceShowForTest);
	}

	public static void checkForUpdate(Activity activity, String rawUrl, boolean forceShowForTest) {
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
								if (forceShowForTest) {
									DongflixToast.show(activity, "Data JSON update kosong atau tidak valid");
								}
								return;
							}
							String currentVersion = getAppVersionName(activity);
							if (forceShowForTest || isRemoteVersionNewer(info.version, currentVersion)) {
								showDialog(activity, info, forceShowForTest);
							} else if (forceShowForTest) {
								showDialog(activity, info, true);
							} else {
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
							} else {
								DongflixToast.show(activity, "Gagal memeriksa pembaruan");
							}
						}
					});
				}
			}
		});
	}

	public static void showTestDialog(Activity activity, String rawUrl) {
		checkForUpdate(activity, rawUrl, true);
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

	private static void showDialog(final Activity activity, final UpdateInfo info, final boolean isTestMode) {
		dismissActiveDialog();
		final float d = activity.getResources().getDisplayMetrics().density;
		final Typeface tf = resolveFont(activity);

		final Dialog dialog = new Dialog(activity);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
		dialog.setCancelable(info.closedl);
		dialog.setCanceledOnTouchOutside(info.closedl);

		LinearLayout root = new LinearLayout(activity);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (18 * d), (int) (18 * d), (int) (16 * d));
		GradientDrawable cardBg = new GradientDrawable();
		cardBg.setColor(Color.parseColor("#0B0D11"));
		cardBg.setCornerRadius(20 * d);
		cardBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1E293B"));
		root.setBackground(cardBg);

		LinearLayout topRow = new LinearLayout(activity);
		topRow.setOrientation(LinearLayout.HORIZONTAL);
		topRow.setGravity(Gravity.CENTER_VERTICAL);

		TextView tvTitle = new TextView(activity);
		tvTitle.setText(isTestMode ? "Uji Coba Update v" + info.version : "Update Tersedia v" + info.version);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17.5f);
		tvTitle.setTypeface(tf, Typeface.NORMAL);
		tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvBadge = new TextView(activity);
		tvBadge.setText(info.directUpdate ? "Browser" : "Dalam Aplikasi");
		tvBadge.setTextColor(Color.parseColor("#38BDF8"));
		tvBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		tvBadge.setTypeface(tf, Typeface.NORMAL);
		tvBadge.setPadding((int) (9 * d), (int) (3 * d), (int) (9 * d), (int) (3 * d));
		GradientDrawable badgeBg = new GradientDrawable();
		badgeBg.setColor(Color.parseColor("#12151C"));
		badgeBg.setCornerRadius(100f);
		tvBadge.setBackground(badgeBg);

		topRow.addView(tvTitle);
		topRow.addView(tvBadge);
		root.addView(topRow);

		TextView tvSub = new TextView(activity);
		tvSub.setText("Versi terpasang: " + getAppVersionName(activity) + "  •  Terbaru: " + info.version);
		tvSub.setTextColor(Color.parseColor("#94A3B8"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvSub.setTypeface(tf, Typeface.NORMAL);
		LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		subLp.topMargin = (int) (4 * d);
		subLp.bottomMargin = (int) (12 * d);
		tvSub.setLayoutParams(subLp);
		root.addView(tvSub);

		ScrollView scroll = new ScrollView(activity);
		scroll.setVerticalScrollBarEnabled(false);
		int maxScrollH = Math.min((int) (260 * d), activity.getResources().getDisplayMetrics().heightPixels / 2);
		scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		scroll.getViewTreeObserver().addOnPreDrawListener(() -> {
			if (scroll.getHeight() > maxScrollH) {
				scroll.getLayoutParams().height = maxScrollH;
				scroll.requestLayout();
			}
			return true;
		});

		LinearLayout bulletsBox = new LinearLayout(activity);
		bulletsBox.setOrientation(LinearLayout.VERTICAL);
		List<String> bullets = parseUpdateBullets(info.updateRaw);
		if (bullets.isEmpty()) {
			TextView emptyTv = new TextView(activity);
			emptyTv.setText("Pembaruan stabilitas dan peningkatan performa aplikasi.");
			emptyTv.setTextColor(Color.parseColor("#CBD5E1"));
			emptyTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			emptyTv.setTypeface(tf, Typeface.NORMAL);
			bulletsBox.addView(emptyTv);
		} else {
			for (String b : bullets) {
				TextView bTv = new TextView(activity);
				bTv.setText("• " + b);
				bTv.setTextColor(Color.parseColor("#E2E8F0"));
				bTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
				bTv.setTypeface(tf, Typeface.NORMAL);
				bTv.setLineSpacing(2 * d, 1.1f);
				LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				bLp.bottomMargin = (int) (8 * d);
				bTv.setLayoutParams(bLp);
				bulletsBox.addView(bTv);
			}
		}
		scroll.addView(bulletsBox);
		root.addView(scroll);

		final LinearLayout progressBox = new LinearLayout(activity);
		progressBox.setOrientation(LinearLayout.VERTICAL);
		progressBox.setVisibility(View.GONE);
		LinearLayout.LayoutParams pBoxLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		pBoxLp.topMargin = (int) (10 * d);
		progressBox.setLayoutParams(pBoxLp);

		final TextView tvProgressStatus = new TextView(activity);
		tvProgressStatus.setText("Mengunduh APK di dalam aplikasi... 0%");
		tvProgressStatus.setTextColor(Color.parseColor("#38BDF8"));
		tvProgressStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvProgressStatus.setTypeface(tf, Typeface.NORMAL);
		progressBox.addView(tvProgressStatus);

		final ProgressBar progressBar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
		progressBar.setMax(100);
		progressBar.setProgress(0);
		LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (10 * d));
		pbLp.topMargin = (int) (6 * d);
		progressBar.setLayoutParams(pbLp);
		progressBox.addView(progressBar);
		root.addView(progressBox);

		LinearLayout actionRow = new LinearLayout(activity);
		actionRow.setOrientation(LinearLayout.HORIZONTAL);
		LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		actLp.topMargin = (int) (14 * d);
		actionRow.setLayoutParams(actLp);

		final TextView btnClose = new TextView(activity);
		btnClose.setText("Tutup");
		btnClose.setTextColor(Color.parseColor("#94A3B8"));
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnClose.setTypeface(tf, Typeface.NORMAL);
		btnClose.setGravity(Gravity.CENTER);
		btnClose.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (10 * d));
		LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		closeLp.rightMargin = (int) (8 * d);
		btnClose.setLayoutParams(closeLp);
		GradientDrawable closeBg = new GradientDrawable();
		closeBg.setColor(Color.parseColor("#12151C"));
		closeBg.setCornerRadius(100f);
		btnClose.setBackground(closeBg);
		btnClose.setVisibility(info.closedl ? View.VISIBLE : View.GONE);
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				dialog.dismiss();
			}
		});

		final TextView btnAction = new TextView(activity);
		btnAction.setText(info.directUpdate ? "Buka di Browser" : "Update Sekarang");
		btnAction.setTextColor(Color.WHITE);
		btnAction.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnAction.setTypeface(tf, Typeface.NORMAL);
		btnAction.setGravity(Gravity.CENTER);
		btnAction.setPadding((int) (16 * d), (int) (10 * d), (int) (16 * d), (int) (10 * d));
		LinearLayout.LayoutParams actBtnLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, info.closedl ? 1.4f : 1f);
		btnAction.setLayoutParams(actBtnLp);
		GradientDrawable actBg = new GradientDrawable();
		actBg.setColor(Color.parseColor("#2563EB"));
		actBg.setCornerRadius(100f);
		btnAction.setBackground(actBg);

		btnAction.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (TextUtils.isEmpty(info.linkup)) {
					DongflixToast.show(activity, "Tautan linkup kosong");
					return;
				}
				if (info.directUpdate) {
					openExternalLink(activity, info.linkup);
					if (info.closedl) dialog.dismiss();
				} else {
					startInAppApkDownload(activity, dialog, info, btnAction, btnClose, progressBox, progressBar, tvProgressStatus, tf);
				}
			}
		});

		if (info.closedl) actionRow.addView(btnClose);
		actionRow.addView(btnAction);
		root.addView(actionRow);

		dialog.setContentView(root);
		Window win = dialog.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			win.setFormat(PixelFormat.TRANSLUCENT);
			int screenW = activity.getResources().getDisplayMetrics().widthPixels;
			win.setLayout(Math.min((int) (370 * d), screenW - (int) (24 * d)), ViewGroup.LayoutParams.WRAP_CONTENT);
			win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
			win.setDimAmount(0.65f);
		}
		activeDialog = dialog;
		dialog.show();
	}

	private static void openExternalLink(Activity activity, String url) {
		try {
			Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
			activity.startActivity(intent);
		} catch (Exception e) {
			DongflixToast.show(activity, "Gagal membuka tautan di browser");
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
		tvProgressStatus.setText("Menyiapkan unduhan APK di dalam aplikasi...");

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
						throw new Exception("Gagal mengunduh (HTTP " + code + ")");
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
											"Mengunduh APK... %d%% (%.1f / %.1f MB)",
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
										"Mengunduh APK... %.1f MB",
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
							tvProgressStatus.setText("Unduhan selesai. Membuka installer...");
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
							DongflixToast.show(activity, "Unduhan dalam aplikasi gagal");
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
				DongflixToast.show(activity, "Izinkan instalasi aplikasi dari sumber ini");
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
			DongflixToast.show(activity, "Gagal menjalankan installer APK");
		}
	}

	public static void dismissActiveDialog() {
		if (activeDialog != null) {
			try {
				if (activeDialog.isShowing()) activeDialog.dismiss();
			} catch (Exception ignored) {}
			activeDialog = null;
		}
	}
}
