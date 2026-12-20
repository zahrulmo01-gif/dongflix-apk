package com.dongflix;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SplashActivity extends AppCompatActivity {

	private final Handler handler = new Handler(Looper.getMainLooper());
	private DonghuaSplashBackdropView backdropView;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_splash);

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			Window w = getWindow();
			w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
			w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			w.getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
			);
			w.setStatusBarColor(Color.TRANSPARENT);
			w.setNavigationBarColor(Color.parseColor("#0B0C10"));
		}

		backdropView = findViewById(R.id.splash_backdrop);
		final View root = findViewById(R.id.splash_root);
		final ImageView imgLogo = findViewById(R.id.img_splash_logo);
		final TextView tvBrand = findViewById(R.id.text_splash_brand);
		final View accentLine = findViewById(R.id.splash_accent_line);
		final TextView tvTagline = findViewById(R.id.text_splash_tagline);
		final TextView tvStatus = findViewById(R.id.text_splash_status);
		final TextView tvVersion = findViewById(R.id.text_splash_version);

		int accent = ThemeAccentHelper.getPrimaryColor(this);
		if (imgLogo != null) {
			imgLogo.setImageResource(R.drawable.img_splash_logo);
			imgLogo.setAlpha(0f);
			imgLogo.setScaleX(0.55f);
			imgLogo.setScaleY(0.55f);
		}
		if (tvBrand != null) {
			tvBrand.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			tvBrand.setAlpha(0f);
			tvBrand.setTranslationY(24f);
		}
		if (accentLine != null) {
			GradientDrawable lineBg = new GradientDrawable(
				GradientDrawable.Orientation.LEFT_RIGHT,
				new int[]{Color.TRANSPARENT, accent, Color.parseColor("#38BDF8"), Color.TRANSPARENT}
			);
			lineBg.setCornerRadius(999f);
			accentLine.setBackground(lineBg);
			accentLine.setAlpha(0f);
			accentLine.setScaleX(0f);
		}
		if (tvTagline != null) {
			tvTagline.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
			tvTagline.setAlpha(0f);
			tvTagline.setTranslationY(14f);
		}
		if (tvVersion != null) {
			tvVersion.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
			tvVersion.setText(resolveAppVersionText());
			tvVersion.setAlpha(0f);
		}

		final boolean isOnline = isNetworkAvailable();
		if (!isOnline && tvStatus != null) {
			tvStatus.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
			tvStatus.setText("Mode offline - memuat unduhan...");
			tvStatus.setVisibility(View.VISIBLE);
			tvStatus.setAlpha(0f);
			tvStatus.animate().alpha(1f).setStartDelay(700L).setDuration(420L).start();
		}

		// Start Donghua celestial backdrop animation
		if (backdropView != null) {
			backdropView.start();
		}

		// Staggered entrance choreography
		if (imgLogo != null) {
			imgLogo.animate()
				.alpha(1f)
				.scaleX(1f)
				.scaleY(1f)
				.setStartDelay(160L)
				.setDuration(680L)
				.setInterpolator(new OvershootInterpolator(1.25f))
				.withEndAction(new Runnable() {
					@Override
					public void run() {
						if (isFinishing() || isDestroyed()) return;
						imgLogo.animate()
							.scaleX(1.045f)
							.scaleY(1.045f)
							.setDuration(900L)
							.setInterpolator(new DecelerateInterpolator())
							.start();
					}
				})
				.start();
		}
		if (tvBrand != null) {
			tvBrand.animate()
				.alpha(1f)
				.translationY(0f)
				.setStartDelay(460L)
				.setDuration(520L)
				.setInterpolator(new DecelerateInterpolator())
				.start();
		}
		if (accentLine != null) {
			accentLine.animate()
				.alpha(1f)
				.scaleX(1f)
				.setStartDelay(620L)
				.setDuration(480L)
				.setInterpolator(new DecelerateInterpolator())
				.start();
		}
		if (tvTagline != null) {
			tvTagline.animate()
				.alpha(1f)
				.translationY(0f)
				.setStartDelay(740L)
				.setDuration(480L)
				.setInterpolator(new DecelerateInterpolator())
				.start();
		}
		if (tvVersion != null) {
			tvVersion.animate()
				.alpha(1f)
				.setStartDelay(820L)
				.setDuration(450L)
				.start();
		}

		// Smooth auto-open directly after animation (no start button)
		handler.postDelayed(new Runnable() {
			@Override
			public void run() {
				if (isFinishing() || isDestroyed()) return;
				if (root != null) {
					root.animate().alpha(0f).scaleX(1.04f).scaleY(1.04f).setDuration(260L).start();
				}
				handler.postDelayed(new Runnable() {
					@Override
					public void run() {
						if (isFinishing() || isDestroyed()) return;
						if (!isOnline) {
							Intent offlineIntent = new Intent(SplashActivity.this, MainActivity.class);
							offlineIntent.putExtra("offline_mode", true);
							startActivity(offlineIntent);
							overridePendingTransition(android.R.anim.fade_in, 0);
							finish();
							return;
						}
						FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
						Intent next = new Intent(SplashActivity.this, user != null ? MainActivity.class : LoginActivity.class);
						startActivity(next);
						overridePendingTransition(android.R.anim.fade_in, 0);
						finish();
					}
				}, 220L);
			}
		}, 1950L);
	}

	private boolean isNetworkAvailable() {
		try {
			ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
			if (cm == null) return false;
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
				NetworkCapabilities caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
				return caps != null && (
					caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
					|| caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
					|| caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
				);
			} else {
				NetworkInfo info = cm.getActiveNetworkInfo();
				return info != null && info.isConnected();
			}
		} catch (Exception e) {
			return false;
		}
	}

	private String resolveAppVersionText() {
		try {
			PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
			String vName = info.versionName != null ? info.versionName : "6.0";
			int vCode = info.versionCode;
			return "V" + vName + " (" + vCode + ")";
		} catch (Exception e) {
			return "V6.0";
		}
	}

	@Override
	protected void onDestroy() {
		handler.removeCallbacksAndMessages(null);
		if (backdropView != null) {
			backdropView.stop();
		}
		super.onDestroy();
	}
}
