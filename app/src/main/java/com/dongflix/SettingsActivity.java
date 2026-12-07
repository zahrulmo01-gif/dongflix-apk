package com.dongflix;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {

	private static final String ADMIN_DEV_EMAIL = "zahrulms01@gmail.com";
	private static final int REQ_EDIT_PROFILE = 405;

	private String currentUserEmail = "";
	private String currentDisplayName = "R Z";
	private String currentUsername = "rulsz";
	private String currentBio = "";
	private String currentPhotoUrl = "";
	private String currentFrameUrl = "";
	private Typeface outfitFont;

	@Override
	protected void onCreate(@Nullable Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			Window w = getWindow();
			w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
			w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
			w.setStatusBarColor(Color.TRANSPARENT);
		}

		Intent src = getIntent();
		if (src != null) {
			currentUserEmail = safeStr(src.getStringExtra("email")).trim().toLowerCase(Locale.US);
			currentDisplayName = safeStr(src.getStringExtra("name")).trim();
			currentUsername = safeStr(src.getStringExtra("username")).trim();
			currentBio = safeStr(src.getStringExtra("bio")).trim();
			currentPhotoUrl = safeStr(src.getStringExtra("photoURL")).trim();
			currentFrameUrl = safeStr(src.getStringExtra("avatarFrame")).trim();
		}
		if (currentUserEmail.isEmpty()) {
			FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
			if (u != null && u.getEmail() != null) {
				currentUserEmail = u.getEmail().trim().toLowerCase(Locale.US);
			}
		}
		if (currentDisplayName.isEmpty()) {
			currentDisplayName = currentUserEmail.contains("@")
				? currentUserEmail.substring(0, currentUserEmail.indexOf("@"))
				: "Pengguna";
		}
		if (currentUsername.isEmpty()) {
			currentUsername = currentDisplayName.toLowerCase(Locale.US).replaceAll("[^a-z0-9_]", "");
			if (currentUsername.isEmpty()) currentUsername = "dongflix";
		}

		buildUi();
	}

	private String safeStr(String s) {
		return s == null ? "" : s;
	}

	private Typeface getOutfitTypeface() {
		if (outfitFont != null) return outfitFont;
		String[] candidates = {
			"fonts/outfit_regular.ttf",
			"fonts/outfit_medium.ttf",
			"fonts/outfit.ttf",
			"fonts/Outfit-Regular.ttf",
			"fonts/productsans_reg.ttf"
		};
		for (String path : candidates) {
			try {
				outfitFont = Typeface.createFromAsset(getAssets(), path);
				if (outfitFont != null) return outfitFont;
			} catch (Exception ignored) {}
		}
		outfitFont = Typeface.DEFAULT;
		return outfitFont;
	}

	private int resolveDrawableByName(String[] names, int fallback) {
		for (String name : names) {
			int id = getResources().getIdentifier(name, "drawable", getPackageName());
			if (id > 0) return id;
		}
		return fallback;
	}

	private void buildUi() {
		float d = getResources().getDisplayMetrics().density;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);

		LinearLayout pageRoot = new LinearLayout(this);
		pageRoot.setOrientation(LinearLayout.VERTICAL);
		pageRoot.setBackgroundColor(Color.parseColor("#000000"));
		pageRoot.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Top Bar
		LinearLayout topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.HORIZONTAL);
		topBar.setGravity(Gravity.CENTER_VERTICAL);
		topBar.setPadding((int) (14 * d), statusH + (int) (10 * d), (int) (14 * d), (int) (12 * d));
		topBar.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		TextView btnBack = new TextView(this);
		btnBack.setText("‹");
		btnBack.setTextColor(Color.WHITE);
		btnBack.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
		btnBack.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnBack.setGravity(Gravity.CENTER);
		int backSz = (int) (38 * d);
		LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(backSz, backSz);
		bLp.rightMargin = (int) (10 * d);
		btnBack.setLayoutParams(bLp);
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#0B0D11"));
		btnBack.setBackground(backBg);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				finish();
			}
		});

		TextView tvPageTitle = new TextView(this);
		tvPageTitle.setText("Pengaturan");
		tvPageTitle.setTextColor(Color.WHITE);
		tvPageTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tvPageTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);

		topBar.addView(btnBack);
		topBar.addView(tvPageTitle);
		pageRoot.addView(topBar);

		ScrollView scrollView = new ScrollView(this);
		scrollView.setFillViewport(true);
		scrollView.setVerticalScrollBarEnabled(false);
		scrollView.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		LinearLayout content = new LinearLayout(this);
		content.setOrientation(LinearLayout.VERTICAL);
		content.setPadding((int) (14 * d), (int) (4 * d), (int) (14 * d), (int) (32 * d));
		content.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		int icAccount = resolveDrawableByName(new String[]{"ic_profile"}, R.drawable.ic_profile);
		int icUpdate = resolveDrawableByName(new String[]{"ic_notifications", "ic_sync"}, android.R.drawable.ic_popup_sync);
		int icLogout = resolveDrawableByName(new String[]{"ic_logout", "ic_exit_to_app"}, android.R.drawable.ic_lock_power_off);
		int icDev = resolveDrawableByName(new String[]{"ic_settings", "ic_tune"}, android.R.drawable.ic_menu_manage);

		// Card Utama: Pengaturan Akun, Cek Pembaruan, Keluar Akun
		LinearLayout mainCard = createCardContainer(d, 0);
		mainCard.addView(buildMenuRow(
			icAccount,
			"Pengaturan Akun",
			currentUserEmail.isEmpty() ? "Kelola profil dan data akun" : currentUserEmail,
			Color.WHITE,
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					Intent intent = new Intent(SettingsActivity.this, EditProfileActivity.class);
					intent.putExtra("name", currentDisplayName);
					intent.putExtra("username", currentUsername);
					intent.putExtra("bio", currentBio);
					intent.putExtra("photoURL", currentPhotoUrl);
					intent.putExtra("avatarFrame", currentFrameUrl);
					startActivityForResult(intent, REQ_EDIT_PROFILE);
				}
			}
		));
		mainCard.addView(createDivider(d));
		mainCard.addView(buildMenuRow(
			icUpdate,
			"Cek Pembaruan Aplikasi",
			"Versi saat ini v" + UpdateCheckerDialog.getAppVersionName(this),
			Color.parseColor("#38BDF8"),
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					DongflixToast.show(SettingsActivity.this, "Memeriksa pembaruan...");
					UpdateCheckerDialog.checkForUpdate(SettingsActivity.this, true);
				}
			}
		));
		mainCard.addView(createDivider(d));
		mainCard.addView(buildMenuRow(
			icLogout,
			"Keluar Akun",
			"Logout dari sesi akun saat ini",
			Color.parseColor("#F87171"),
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					FirebaseAuth.getInstance().signOut();
					Intent i = new Intent(SettingsActivity.this, LoginActivity.class);
					i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
					startActivity(i);
					finishAffinity();
				}
			}
		));
		content.addView(mainCard);

		// Menu Developer: hanya muncul untuk admin zahrulms01@gmail.com
		if (ADMIN_DEV_EMAIL.equalsIgnoreCase(currentUserEmail)) {
			TextView tvDevLabel = new TextView(this);
			tvDevLabel.setText("Developer");
			tvDevLabel.setTextColor(Color.parseColor("#94A3B8"));
			tvDevLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			tvDevLabel.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			LinearLayout.LayoutParams dlLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			dlLp.topMargin = (int) (18 * d);
			dlLp.bottomMargin = (int) (8 * d);
			dlLp.leftMargin = (int) (4 * d);
			tvDevLabel.setLayoutParams(dlLp);
			content.addView(tvDevLabel);

			LinearLayout devCard = createCardContainer(d, 0);
			devCard.addView(buildMenuRow(
				icDev,
				"Uji Coba Dialog Update",
				"Tampilkan bottom sheet pembaruan untuk pengujian",
				Color.parseColor("#38BDF8"),
				d,
				new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						String curVer = UpdateCheckerDialog.getAppVersionName(SettingsActivity.this);
						UpdateCheckerDialog.showBottomSheet(
							SettingsActivity.this,
							curVer,
							"9.9.9-test",
							"Uji coba dialog update langsung. Perbaikan pemutar video. Peningkatan stabilitas.",
							"false",
							"https://github.com/zahrulmo01-gif/dongflixapk/releases/latest",
							false
						);
					}
				}
			));
			content.addView(devCard);
		}

		scrollView.addView(content);
		pageRoot.addView(scrollView);
		setContentView(pageRoot);
	}

	private LinearLayout createCardContainer(float d, int topMarginDp) {
		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		if (topMarginDp > 0) lp.topMargin = (int) (topMarginDp * d);
		card.setLayoutParams(lp);
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#0B0D11"));
		bg.setCornerRadius(18 * d);
		card.setBackground(bg);
		return card;
	}

	private View createDivider(float d) {
		View div = new View(this);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d))
		);
		lp.leftMargin = (int) (14 * d);
		lp.rightMargin = (int) (14 * d);
		div.setLayoutParams(lp);
		div.setBackgroundColor(Color.parseColor("#14FFFFFF"));
		return div;
	}

	private LinearLayout buildMenuRow(
		int iconRes,
		String title,
		String subtitle,
		int titleColor,
		float d,
		View.OnClickListener listener
	) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (14 * d), (int) (13 * d), (int) (14 * d), (int) (13 * d));
		row.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		row.setOnClickListener(listener);

		ImageView ivIcon = new ImageView(this);
		int icSz = (int) (20 * d);
		LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(icSz, icSz);
		icLp.rightMargin = (int) (12 * d);
		ivIcon.setLayoutParams(icLp);
		ivIcon.setImageResource(iconRes);
		ivIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
		ivIcon.setColorFilter(titleColor, PorterDuff.Mode.SRC_IN);

		LinearLayout txtCol = new LinearLayout(this);
		txtCol.setOrientation(LinearLayout.VERTICAL);
		txtCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvTitle = new TextView(this);
		tvTitle.setText(title);
		tvTitle.setTextColor(titleColor);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);

		TextView tvSub = new TextView(this);
		tvSub.setText(subtitle);
		tvSub.setTextColor(Color.parseColor("#64748B"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvSub.setTypeface(getOutfitTypeface(), Typeface.NORMAL);

		txtCol.addView(tvTitle);
		txtCol.addView(tvSub);

		TextView chev = new TextView(this);
		chev.setText("›");
		chev.setTextColor(Color.parseColor("#64748B"));
		chev.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		chev.setTypeface(getOutfitTypeface(), Typeface.NORMAL);

		row.addView(ivIcon);
		row.addView(txtCol);
		row.addView(chev);
		return row;
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (requestCode == REQ_EDIT_PROFILE && resultCode == RESULT_OK) {
			setResult(RESULT_OK);
		}
	}
}
