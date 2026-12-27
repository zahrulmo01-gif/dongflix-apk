package com.dongflix;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.graphics.Typeface;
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
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SplashActivity extends AppCompatActivity {

	private static final long AUTO_OPEN_DELAY_MS = 3150L;

	private final Handler handler = new Handler(Looper.getMainLooper());
	private DongflixLogoAnimView animView;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);

		android.net.Uri incomingDeepLink = getIntent() != null ? getIntent().getData() : null;
		if (incomingDeepLink != null && "dongflix".equalsIgnoreCase(incomingDeepLink.getScheme())) {
			FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
			Intent next = new Intent(SplashActivity.this, user != null ? MainActivity.class : LoginActivity.class);
			next.putExtra("deep_link_uri", incomingDeepLink.toString());
			next.setData(incomingDeepLink);
			if (user != null) {
				next.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
			}
			startActivity(next);
			finish();
			return;
		}

		setContentView(R.layout.activity_splash);

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			Window w = getWindow();
			w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
			w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			w.getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
			);
			w.setStatusBarColor(Color.TRANSPARENT);
			w.setNavigationBarColor(Color.parseColor("#05060A"));
		}

		animView = findViewById(R.id.splash_anim_view);
		TextView tvStatus = findViewById(R.id.text_splash_status);
		TextView tvVersion = findViewById(R.id.text_splash_version);
		if (tvVersion != null) {
			tvVersion.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
			tvVersion.setText(resolveAppVersionText());
			tvVersion.setAlpha(0f);
			tvVersion.animate().alpha(1f).setStartDelay(950L).setDuration(550L).start();
		}

		final boolean isOnline = isNetworkAvailable();
		if (!isOnline && tvStatus != null) {
			tvStatus.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
			tvStatus.setText("Mode offline • membuka unduhan...");
			tvStatus.setVisibility(View.VISIBLE);
			tvStatus.setAlpha(0f);
			tvStatus.animate().alpha(1f).setStartDelay(1200L).setDuration(450L).start();
		}

		if (animView != null) {
			animView.start();
		}

		handler.postDelayed(new Runnable() {
			@Override
			public void run() {
				if (isFinishing() || isDestroyed()) return;
				if (!isOnline) {
					Intent offlineIntent = new Intent(SplashActivity.this, DownloadsActivity.class);
					offlineIntent.putExtra("offline_mode", true);
					startActivity(offlineIntent);
					overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
					finish();
					return;
				}
				FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
				Intent next = new Intent(SplashActivity.this, user != null ? MainActivity.class : LoginActivity.class);
				startActivity(next);
				overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
				finish();
			}
		}, AUTO_OPEN_DELAY_MS);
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
		if (animView != null) {
			animView.stop();
		}
		super.onDestroy();
	}
}
