package com.dongflix;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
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
import android.view.animation.AccelerateDecelerateInterpolator;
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
	private static final String FIREBASE_DB_URL =
		"https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";

	private static final ExecutorService IO_EXECUTOR = Executors.newCachedThreadPool();
	private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
	private static Dialog activeDialog;
	private static Dialog activeChangelogDialog;
	private static AnimatorSet rocketAnimatorSet;
	private static File lastDownloadedApkFile;
	private static String lastDownloadedVersion = "";

	public static class UpdateInfo {
		public String version = "";
		public String updateRaw = "";
		public boolean closedl = false;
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
		checkForUpdate(activity, DEFAULT_RAW_UPDATE_URL, false, false);
	}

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
					String remoteApkUrl = fetchFirebaseApkUrlSync();
					String effectiveJsonUrl = finalUrl;
					if (!TextUtils.isEmpty(remoteApkUrl)
						&& remoteApkUrl.toLowerCase(Locale.US).contains(".json")
						&& TextUtils.isEmpty(rawUrl)) {
						effectiveJsonUrl = forceShowForTest ? appendCacheBuster(remoteApkUrl) : remoteApkUrl;
					}
					String rawJson = fetchTextFromUrl(effectiveJsonUrl);
					final UpdateInfo info = parseUpdateJson(rawJson);
					if (info != null && !TextUtils.isEmpty(remoteApkUrl)
						&& !remoteApkUrl.toLowerCase(Locale.US).contains(".json")) {
						info.linkup = remoteApkUrl;
					}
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
		String closeNorm = closedlStr != null ? closedlStr.trim().toLowerCase(Locale.US) : "false";
		info.closedl = "true".equals(closeNorm);
		String directNorm = directUpdateStr != null ? directUpdateStr.trim().toLowerCase(Locale.US) : "false";
		info.directUpdate = "true".equals(directNorm);
		info.linkup = linkupUrl != null ? linkupUrl.trim() : "";
		showDialog(activity, info, isTestMode);
	}

	private static String appendCacheBuster(String url) {
		String sep = url.contains("?") ? "&" : "?";
		return url + sep + "t=" + System.currentTimeMillis();
	}

	private static String fetchFirebaseApkUrlSync() {
		final String[] result = {""};
		final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
		try {
			com.google.firebase.database.FirebaseDatabase.getInstance(FIREBASE_DB_URL)
				.getReference("settings")
				.child("apk_url")
				.addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
					@Override
					public void onDataChange(com.google.firebase.database.DataSnapshot snapshot) {
						if (snapshot != null && snapshot.getValue() != null) {
							result[0] = snapshot.getValue().toString().trim();
						}
						latch.countDown();
					}

					@Override
					public void onCancelled(com.google.firebase.database.DatabaseError error) {
						latch.countDown();
					}
				});
			latch.await(2500L, java.util.concurrent.TimeUnit.MILLISECONDS);
		} catch (Throwable ignored) {}
		return result[0];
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
		String closeRaw = obj.optString("closedl", "false").trim().toLowerCase(Locale.US);
		info.closedl = "true".equals(closeRaw);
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

	private static boolean hasChangelogContent(UpdateInfo info) {
		if (info == null) return false;
		return !parseUpdateBullets(info.updateRaw).isEmpty();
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
		return FontHelper.getRegular(ctx);
	}

	private static Drawable createRocketDrawable() {
		return new Drawable() {
			private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Paint flamePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

			{
				bodyPaint.setStyle(Paint.Style.FILL);
				bodyPaint.setColor(Color.WHITE);

				accentPaint.setStyle(Paint.Style.FILL);
				accentPaint.setColor(Color.parseColor("#2563EB"));

				flamePaint.setStyle(Paint.Style.FILL);
				flamePaint.setColor(Color.parseColor("#38BDF8"));
			}

			@Override
			public void draw(Canvas canvas) {
				RectF b = new RectF(getBounds());
				float cx = b.centerX();
				float cy = b.centerY();
				float s = Math.min(b.width(), b.height()) / 64f;

				canvas.save();
				canvas.translate(cx, cy);
				canvas.scale(s, s);
				canvas.rotate(45f);

				Path hull = new Path();
				hull.moveTo(0f, -22f);
				hull.cubicTo(9f, -12f, 10f, 3f, 7f, 12f);
				hull.lineTo(-7f, 12f);
				hull.cubicTo(-10f, 3f, -9f, -12f, 0f, -22f);
				hull.close();
				canvas.drawPath(hull, bodyPaint);

				Path leftFin = new Path();
				leftFin.moveTo(-7f, 4f);
				leftFin.lineTo(-14f, 13f);
				leftFin.lineTo(-6f, 12f);
				leftFin.close();
				canvas.drawPath(leftFin, accentPaint);

				Path rightFin = new Path();
				rightFin.moveTo(7f, 4f);
				rightFin.lineTo(14f, 13f);
				rightFin.lineTo(6f, 12f);
				rightFin.close();
				canvas.drawPath(rightFin, accentPaint);

				canvas.drawCircle(0f, -5f, 3.8f, accentPaint);

				Path flame = new Path();
				flame.moveTo(-4f, 13f);
				flame.lineTo(0f, 23f);
				flame.lineTo(4f, 13f);
				flame.close();
				canvas.drawPath(flame, flamePaint);

				canvas.restore();
			}

			@Override
			public void setAlpha(int alpha) {
				bodyPaint.setAlpha(alpha);
				accentPaint.setAlpha(alpha);
				flamePaint.setAlpha(alpha);
			}

			@Override
			public void setColorFilter(android.graphics.ColorFilter colorFilter) {}

			@Override
			public int getOpacity() {
				return PixelFormat.TRANSLUCENT;
			}
		};
	}

	private static Drawable createDownloadArrowDrawable() {
		return new Drawable() {
			private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

			{
				paint.setColor(Color.WHITE);
				paint.setStyle(Paint.Style.STROKE);
				paint.setStrokeCap(Paint.Cap.ROUND);
				paint.setStrokeJoin(Paint.Join.ROUND);
			}

			@Override
			public void draw(Canvas canvas) {
				RectF b = new RectF(getBounds());
				float w = b.width();
				float h = b.height();
				paint.setStrokeWidth(Math.max(2f, w * 0.11f));

				float cx = b.centerX();
				float topY = b.top + h * 0.20f;
				float midBottomY = b.top + h * 0.62f;
				float headSpread = w * 0.22f;

				canvas.drawLine(cx, topY, cx, midBottomY, paint);
				canvas.drawLine(cx - headSpread, midBottomY - headSpread * 0.8f, cx, midBottomY, paint);
				canvas.drawLine(cx + headSpread, midBottomY - headSpread * 0.8f, cx, midBottomY, paint);
				float baseY = b.top + h * 0.82f;
				canvas.drawLine(b.left + w * 0.22f, baseY, b.right - w * 0.22f, baseY, paint);
			}

			@Override
			public void setAlpha(int alpha) {
				paint.setAlpha(alpha);
			}

			@Override
			public void setColorFilter(android.graphics.ColorFilter colorFilter) {}

			@Override
			public int getOpacity() {
				return PixelFormat.TRANSLUCENT;
			}
		};
	}

	private static void startRocketAnimation(View target, float d) {
		stopRocketAnimation();
		if (target == null) return;

		ObjectAnimator moveY = ObjectAnimator.ofFloat(target, View.TRANSLATION_Y, -6f * d, 6f * d);
		moveY.setDuration(1400);
		moveY.setRepeatCount(ValueAnimator.INFINITE);
		moveY.setRepeatMode(ValueAnimator.REVERSE);
		moveY.setInterpolator(new AccelerateDecelerateInterpolator());

		ObjectAnimator scaleX = ObjectAnimator.ofFloat(target, View.SCALE_X, 0.96f, 1.04f);
		scaleX.setDuration(1400);
		scaleX.setRepeatCount(ValueAnimator.INFINITE);
		scaleX.setRepeatMode(ValueAnimator.REVERSE);
		scaleX.setInterpolator(new AccelerateDecelerateInterpolator());

		ObjectAnimator scaleY = ObjectAnimator.ofFloat(target, View.SCALE_Y, 0.96f, 1.04f);
		scaleY.setDuration(1400);
		scaleY.setRepeatCount(ValueAnimator.INFINITE);
		scaleY.setRepeatMode(ValueAnimator.REVERSE);
		scaleY.setInterpolator(new AccelerateDecelerateInterpolator());

		rocketAnimatorSet = new AnimatorSet();
		rocketAnimatorSet.playTogether(moveY, scaleX, scaleY);
		rocketAnimatorSet.start();
	}

	private static void stopRocketAnimation() {
		if (rocketAnimatorSet != null) {
			try {
				rocketAnimatorSet.cancel();
			} catch (Exception ignored) {}
			rocketAnimatorSet = null;
		}
	}

	private static void showDialog(final Activity activity, final UpdateInfo info, final boolean isTestMode) {
		dismissActiveDialog();
		final float d = activity.getResources().getDisplayMetrics().density;
		final Typeface tf = resolveFont(activity);

		final boolean canClose = !info.closedl;
		final Dialog dialog = new Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		dialog.setCancelable(canClose);
		dialog.setCanceledOnTouchOutside(canClose);
		dialog.setOnDismissListener(dDialog -> stopRocketAnimation());

		FrameLayout screenRoot = new FrameLayout(activity);
		screenRoot.setBackgroundColor(Color.parseColor("#0B0C10"));
		screenRoot.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		LinearLayout contentCol = new LinearLayout(activity);
		contentCol.setOrientation(LinearLayout.VERTICAL);
		contentCol.setGravity(Gravity.CENTER_VERTICAL);
		contentCol.setPadding((int) (26 * d), (int) (36 * d), (int) (26 * d), (int) (36 * d));
		contentCol.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		FrameLayout rocketHolder = new FrameLayout(activity);
		int holderSz = (int) (112 * d);
		LinearLayout.LayoutParams rhLp = new LinearLayout.LayoutParams(holderSz, holderSz);
		rhLp.gravity = Gravity.CENTER_HORIZONTAL;
		rhLp.bottomMargin = (int) (32 * d);
		rocketHolder.setLayoutParams(rhLp);

		GradientDrawable circleBg = new GradientDrawable();
		circleBg.setShape(GradientDrawable.OVAL);
		circleBg.setColor(Color.parseColor("#111318"));
		circleBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#2638BDF8"));
		rocketHolder.setBackground(circleBg);

		ImageView ivRocket = new ImageView(activity);
		int rSz = (int) (68 * d);
		ivRocket.setLayoutParams(new FrameLayout.LayoutParams(rSz, rSz, Gravity.CENTER));
		ivRocket.setImageDrawable(createRocketDrawable());
		ivRocket.setScaleType(ImageView.ScaleType.FIT_CENTER);
		rocketHolder.addView(ivRocket);
		contentCol.addView(rocketHolder);
		startRocketAnimation(rocketHolder, d);

		TextView tvVersion = new TextView(activity);
		String verStr = TextUtils.isEmpty(info.version) ? "Terbaru" : "Versi " + info.version;
		tvVersion.setText((isTestMode ? "Uji Coba • " : "") + verStr);
		tvVersion.setTextColor(Color.parseColor("#38BDF8"));
		tvVersion.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvVersion.setTypeface(tf, Typeface.NORMAL);
		LinearLayout.LayoutParams verLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		verLp.bottomMargin = (int) (8 * d);
		tvVersion.setLayoutParams(verLp);
		contentCol.addView(tvVersion);

		TextView tvTitle = new TextView(activity);
		tvTitle.setText("Pembaruan\nAplikasi\nTersedia");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 32f);
		tvTitle.setTypeface(tf, Typeface.NORMAL);
		tvTitle.setLineSpacing(2 * d, 1.05f);
		contentCol.addView(tvTitle);

		TextView tvDesc = new TextView(activity);
		tvDesc.setText("Perbarui aplikasi untuk menikmati fitur terbaru, peningkatan performa, dan perbaikan bug.");
		tvDesc.setTextColor(Color.parseColor("#94A3B8"));
		tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvDesc.setTypeface(tf, Typeface.NORMAL);
		tvDesc.setLineSpacing(3 * d, 1.2f);
		LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		descLp.topMargin = (int) (14 * d);
		descLp.bottomMargin = (int) (24 * d);
		tvDesc.setLayoutParams(descLp);
		contentCol.addView(tvDesc);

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
		pBoxBg.setColor(Color.parseColor("#111318"));
		pBoxBg.setCornerRadius(14 * d);
		pBoxBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#111318"));
		progressBox.setBackground(pBoxBg);

		final TextView tvProgressStatus = new TextView(activity);
		tvProgressStatus.setText("Mengunduh... 0%");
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

		TextView tvChangelogLink = new TextView(activity);
		tvChangelogLink.setText("Lihat Perubahan");
		tvChangelogLink.setTextColor(Color.parseColor("#38BDF8"));
		tvChangelogLink.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvChangelogLink.setTypeface(tf, Typeface.NORMAL);
		tvChangelogLink.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams linkLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		linkLp.bottomMargin = (int) (14 * d);
		tvChangelogLink.setPadding(0, (int) (6 * d), 0, (int) (6 * d));
		tvChangelogLink.setLayoutParams(linkLp);
		tvChangelogLink.setVisibility(hasChangelogContent(info) ? View.VISIBLE : View.GONE);
		tvChangelogLink.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				showChangelogSheet(activity, info, tf, d);
			}
		});
		contentCol.addView(tvChangelogLink);

		final LinearLayout btnPrimary = new LinearLayout(activity);
		btnPrimary.setOrientation(LinearLayout.HORIZONTAL);
		btnPrimary.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams priLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (52 * d)
		);
		btnPrimary.setLayoutParams(priLp);
		GradientDrawable priBg = new GradientDrawable();
		priBg.setColor(Color.parseColor("#2563EB"));
		priBg.setCornerRadius(14 * d);
		btnPrimary.setBackground(priBg);

		final ImageView ivBtnIcon = new ImageView(activity);
		int bIcSz = (int) (18 * d);
		LinearLayout.LayoutParams bIcLp = new LinearLayout.LayoutParams(bIcSz, bIcSz);
		bIcLp.rightMargin = (int) (8 * d);
		ivBtnIcon.setLayoutParams(bIcLp);
		ivBtnIcon.setImageDrawable(createDownloadArrowDrawable());
		ivBtnIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);

		final TextView tvBtnLabel = new TextView(activity);
		tvBtnLabel.setText("Update Sekarang");
		tvBtnLabel.setTextColor(Color.WHITE);
		tvBtnLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tvBtnLabel.setTypeface(tf, Typeface.NORMAL);

		btnPrimary.addView(ivBtnIcon);
		btnPrimary.addView(tvBtnLabel);
		contentCol.addView(btnPrimary);

		final TextView btnLater = new TextView(activity);
		btnLater.setText("Nanti Saja");
		btnLater.setTextColor(Color.parseColor("#94A3B8"));
		btnLater.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnLater.setTypeface(tf, Typeface.NORMAL);
		btnLater.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams latLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (42 * d)
		);
		latLp.topMargin = (int) (8 * d);
		btnLater.setLayoutParams(latLp);
		btnLater.setVisibility(canClose ? View.VISIBLE : View.GONE);
		btnLater.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (canClose) dialog.dismiss();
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
					if (canClose) dialog.dismiss();
					return;
				}
				if (
					lastDownloadedApkFile != null
					&& lastDownloadedApkFile.exists()
					&& lastDownloadedApkFile.length() > 1024L
					&& TextUtils.equals(lastDownloadedVersion, info.version)
				) {
					progressBox.setVisibility(View.VISIBLE);
					progressBar.setProgress(100);
					tvProgressStatus.setText("Membuka pemasangan...");
					installApkInApp(activity, lastDownloadedApkFile);
					return;
				}
				startInAppApkDownload(
					activity, dialog, info, btnPrimary, tvBtnLabel, btnLater,
					progressBox, progressBar, tvProgressStatus, tf
				);
			}
		});

		screenRoot.addView(contentCol);
		dialog.setContentView(screenRoot);

		Window win = dialog.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.parseColor("#0B0C10")));
			win.setFormat(PixelFormat.TRANSLUCENT);
			win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				win.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
				win.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
				win.setStatusBarColor(Color.TRANSPARENT);
				win.setNavigationBarColor(Color.parseColor("#0B0C10"));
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
		bg.setColor(Color.parseColor("#111318"));
		bg.setCornerRadius(20 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#111318"));
		root.setBackground(bg);

		TextView tvTitle = new TextView(activity);
		tvTitle.setText("Perubahan v" + info.version);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvTitle.setTypeface(tf, Typeface.NORMAL);
		LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		tLp.bottomMargin = (int) (12 * d);
		tvTitle.setLayoutParams(tLp);
		root.addView(tvTitle);

		ScrollView scroll = new ScrollView(activity);
		int maxH = Math.min((int) (300 * d), activity.getResources().getDisplayMetrics().heightPixels / 2);
		scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, maxH));

		LinearLayout listBox = new LinearLayout(activity);
		listBox.setOrientation(LinearLayout.VERTICAL);
		List<String> bullets = parseUpdateBullets(info.updateRaw);
		for (String item : bullets) {
			TextView row = new TextView(activity);
			row.setText("• " + item);
			row.setTextColor(Color.parseColor("#E2E8F0"));
			row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			row.setTypeface(tf, Typeface.NORMAL);
			row.setLineSpacing(2 * d, 1.15f);
			LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rLp.bottomMargin = (int) (9 * d);
			row.setLayoutParams(rLp);
			listBox.addView(row);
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
		final View btnPrimary,
		final TextView tvBtnLabel,
		final TextView btnLater,
		final LinearLayout progressBox,
		final ProgressBar progressBar,
		final TextView tvProgressStatus,
		final Typeface tf
	) {
		btnPrimary.setEnabled(false);
		btnPrimary.setAlpha(0.6f);
		btnLater.setEnabled(false);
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

					if (!apkFile.exists() || apkFile.length() < 1024L) {
						throw new Exception("Berkas APK tidak valid");
					}
					lastDownloadedApkFile = apkFile;
					lastDownloadedVersion = info.version;

					MAIN_HANDLER.post(new Runnable() {
						@Override
						public void run() {
							progressBar.setProgress(100);
							tvProgressStatus.setText("Unduhan selesai. Membuka pemasangan...");
							installApkInApp(activity, apkFile);
							if (!info.closedl) {
								dialog.setCancelable(true);
								btnLater.setEnabled(true);
							}
							btnPrimary.setEnabled(true);
							btnPrimary.setAlpha(1f);
							tvBtnLabel.setText("Pasang Ulang");
							tvBtnLabel.setTypeface(tf, Typeface.NORMAL);
						}
					});
				} catch (final Exception ex) {
					MAIN_HANDLER.post(new Runnable() {
						@Override
						public void run() {
							tvProgressStatus.setText("Gagal: " + ex.getMessage());
							btnPrimary.setEnabled(true);
							btnPrimary.setAlpha(1f);
							tvBtnLabel.setText("Coba Lagi");
							tvBtnLabel.setTypeface(tf, Typeface.NORMAL);
							if (!info.closedl) {
								dialog.setCancelable(true);
								btnLater.setEnabled(true);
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
		if (activity == null || apkFile == null || !apkFile.exists()) {
			DongflixToast.show(activity, "Berkas APK tidak ditemukan");
			return;
		}
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			if (!activity.getPackageManager().canRequestPackageInstalls()) {
				DongflixToast.show(activity, "Aktifkan izin pasang lalu tekan Pasang Ulang");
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
				String authority = activity.getPackageName() + ".fileprovider";
				apkUri = FileProvider.getUriForFile(activity, authority, apkFile);
				intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
			} else {
				apkUri = Uri.fromFile(apkFile);
			}
			intent.setDataAndType(apkUri, "application/vnd.android.package-archive");
			intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
			activity.startActivity(intent);
		} catch (Exception e) {
			DongflixToast.show(activity, "Gagal membuka installer: " + e.getMessage());
		}
	}

	public static void dismissActiveDialog() {
		stopRocketAnimation();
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
