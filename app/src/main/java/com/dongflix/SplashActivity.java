package com.dongflix;

import android.animation.ValueAnimator;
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
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SplashActivity extends AppCompatActivity {

	private static final long TOTAL_DURATION_MS = 4100L;

	private final Handler handler = new Handler(Looper.getMainLooper());
	private DonghuaSplashBackdropView backdropView;
	private ValueAnimator letterAnim;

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
			w.setNavigationBarColor(Color.parseColor("#04060D"));
		}

		backdropView = findViewById(R.id.splash_backdrop);
		final View root = findViewById(R.id.splash_root);
		final View centerGroup = findViewById(R.id.splash_center_group);
		final ImageView imgLogo = findViewById(R.id.img_splash_logo);
		final View logoShine = findViewById(R.id.splash_logo_shine);
		final TextView tvBrand = findViewById(R.id.text_splash_brand);
		final View accentLine = findViewById(R.id.splash_accent_line);
		final TextView tvTagline = findViewById(R.id.text_splash_tagline);
		final View progFill = findViewById(R.id.splash_progress_fill);
		final TextView tvStatus = findViewById(R.id.text_splash_status);
		final TextView tvVersion = findViewById(R.id.text_splash_version);

		int accent = ThemeAccentHelper.getPrimaryColor(this);
		float d = getResources().getDisplayMetrics().density;

		if (imgLogo != null) {
			imgLogo.setImageResource(R.drawable.img_splash_logo);
			imgLogo.setAlpha(0f);
			imgLogo.setScaleX(0.22f);
			imgLogo.setScaleY(0.22f);
			imgLogo.setRotation(-12f);
		}
		if (logoShine != null) {
			logoShine.setBackground(new GradientDrawable(
				GradientDrawable.Orientation.LEFT_RIGHT,
				new int[]{Color.TRANSPARENT, Color.argb(145, 224, 242, 254), Color.TRANSPARENT}
			));
			logoShine.setAlpha(0f);
			logoShine.setTranslationX(-110f * d);
		}
		if (tvBrand != null) {
			tvBrand.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			tvBrand.setAlpha(0f);
			tvBrand.setTranslationY(28f * d);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				tvBrand.setLetterSpacing(0.42f);
			}
		}
		if (accentLine != null) {
			GradientDrawable lineBg = new GradientDrawable(
				GradientDrawable.Orientation.LEFT_RIGHT,
				new int[]{Color.TRANSPARENT, accent, Color.parseColor("#38BDF8"), Color.parseColor("#FDE68A"), Color.parseColor("#38BDF8"), accent, Color.TRANSPARENT}
			);
			lineBg.setCornerRadius(999f);
			accentLine.setBackground(lineBg);
			accentLine.setAlpha(0f);
			accentLine.setScaleX(0f);
		}
		if (tvTagline != null) {
			tvTagline.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
			tvTagline.setAlpha(0f);
			tvTagline.setTranslationY(14f * d);
		}
		if (progFill != null) {
			GradientDrawable pBg = new GradientDrawable(
				GradientDrawable.Orientation.LEFT_RIGHT,
				new int[]{accent, Color.parseColor("#38BDF8"), Color.parseColor("#E0F2FE")}
			);
			pBg.setCornerRadius(999f);
			progFill.setBackground(pBg);
			progFill.setPivotX(0f);
			progFill.setScaleX(0f);
			progFill.animate()
				.scaleX(1f)
				.setDuration(TOTAL_DURATION_MS)
				.setInterpolator(new LinearInterpolator())
				.start();
		}
		if (tvVersion != null) {
			tvVersion.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
			tvVersion.setText(resolveAppVersionText());
			tvVersion.setAlpha(0f);
			tvVersion.animate().alpha(1f).setStartDelay(900L).setDuration(600L).start();
		}

		final boolean isOnline = isNetworkAvailable();
		if (!isOnline && tvStatus != null) {
			tvStatus.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
			tvStatus.setText("Mode offline • membuka unduhan...");
			tvStatus.setVisibility(View.VISIBLE);
			tvStatus.setAlpha(0f);
			tvStatus.animate().alpha(1f).setStartDelay(1400L).setDuration(500L).start();
		}

		// Start multi-act Donghua celestial canvas animation
		if (backdropView != null) {
			backdropView.start();
		}

		// Act 3: Logo bursts out right as the energy vortex converges & shockwaves fire (~1.22s)
		if (imgLogo != null) {
			imgLogo.animate()
				.alpha(1f)
				.scaleX(1f)
				.scaleY(1f)
				.rotation(0f)
				.setStartDelay(1180L)
				.setDuration(720L)
				.setInterpolator(new OvershootInterpolator(1.55f))
				.withEndAction(new Runnable() {
					@Override
					public void run() {
						if (isFinishing() || isDestroyed()) return;
						// Gentle floating / breathing after landing
						imgLogo.animate()
							.scaleX(1.06f)
							.scaleY(1.06f)
							.translationY(-5f * d)
							.setDuration(1100L)
							.setInterpolator(new DecelerateInterpolator())
							.withEndAction(new Runnable() {
								@Override
								public void run() {
									if (isFinishing() || isDestroyed()) return;
									imgLogo.animate()
										.scaleX(1.02f)
										.scaleY(1.02f)
										.translationY(0f)
										.setDuration(900L)
										.setInterpolator(new DecelerateInterpolator())
										.start();
								}
							})
							.start();
					}
				})
				.start();
		}

		// Diagonal light gleam sweep across the DF logo (~1.95s)
		if (logoShine != null) {
			handler.postDelayed(new Runnable() {
				@Override
				public void run() {
					if (isFinishing() || isDestroyed()) return;
					logoShine.setAlpha(0.75f);
					logoShine.animate()
						.translationX(120f * d)
						.alpha(0f)
						.setDuration(680L)
						.setInterpolator(new DecelerateInterpolator())
						.start();
				}
			}, 1950L);
		}

		// Act 4: DONGFLIX title reveal with anime letter-spacing collapse (~1.85s)
		if (tvBrand != null) {
			tvBrand.animate()
				.alpha(1f)
				.translationY(0f)
				.setStartDelay(1820L)
				.setDuration(650L)
				.setInterpolator(new DecelerateInterpolator())
				.start();
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				handler.postDelayed(new Runnable() {
					@Override
					public void run() {
						if (isFinishing() || isDestroyed()) return;
						letterAnim = ValueAnimator.ofFloat(0.42f, 0.09f);
						letterAnim.setDuration(950L);
						letterAnim.setInterpolator(new DecelerateInterpolator(2.2f));
						letterAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
							@Override
							public void onAnimationUpdate(ValueAnimator animation) {
								tvBrand.setLetterSpacing((float) animation.getAnimatedValue());
							}
						});
						letterAnim.start();
					}
				}, 1820L);
			}
		}

		// Energy blade accent line expands outward under title (~2.35s)
		if (accentLine != null) {
			accentLine.animate()
				.alpha(1f)
				.scaleX(1f)
				.setStartDelay(2350L)
				.setDuration(620L)
				.setInterpolator(new DecelerateInterpolator(1.8f))
				.start();
		}

		// Tagline rises & fades in (~2.68s)
		if (tvTagline != null) {
			tvTagline.animate()
				.alpha(1f)
				.translationY(0f)
				.setStartDelay(2680L)
				.setDuration(580L)
				.setInterpolator(new DecelerateInterpolator())
				.start();
		}

		// Act 5: Portal zoom-through & auto-open directly into app (no start button)
		handler.postDelayed(new Runnable() {
			@Override
			public void run() {
				if (isFinishing() || isDestroyed()) return;
				if (centerGroup != null) {
					centerGroup.animate()
						.scaleX(1.18f)
						.scaleY(1.18f)
						.alpha(0f)
						.setDuration(420L)
						.setInterpolator(new DecelerateInterpolator())
						.start();
				}
				if (root != null) {
					root.animate()
						.alpha(0f)
						.setStartDelay(120L)
						.setDuration(340L)
						.start();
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
				}, 440L);
			}
		}, TOTAL_DURATION_MS);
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
		if (letterAnim != null) {
			letterAnim.cancel();
			letterAnim = null;
		}
		if (backdropView != null) {
			backdropView.stop();
		}
		super.onDestroy();
	}
}
