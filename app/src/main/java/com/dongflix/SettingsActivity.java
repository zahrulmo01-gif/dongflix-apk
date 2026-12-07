package com.dongflix;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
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
import java.util.LinkedList;
import java.util.Queue;

public class SettingsActivity extends AppCompatActivity {

	private static final int REQ_EDIT_PROFILE = 405;
	private static final String RAW_UPDATE_JSON_URL =
		"https://raw.githubusercontent.com/zahrulmo01-gif/dongflixapk/main/update-apk.json";

	private String userEmail = "";
	private String displayName = "R Z";
	private String username = "rulsz";
	private String bio = "";
	private String photoUrl = "";
	private String avatarFrame = "";
	private Typeface outfitFont;

	private TextView tvProfileSummaryName;
	private TextView tvProfileSummarySub;

	@Override
	protected void onCreate(@Nullable Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setupTransparentStatusBar();
		readIntentExtras();
		buildUi();
		applyFontsWithoutBold();
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (requestCode == REQ_EDIT_PROFILE && resultCode == RESULT_OK) {
			if (data != null) {
				if (data.hasExtra("name")) displayName = safeExtra(data, "name", displayName);
				if (data.hasExtra("username")) username = safeExtra(data, "username", username);
				if (data.hasExtra("bio")) bio = safeExtra(data, "bio", bio);
				if (data.hasExtra("photoURL")) photoUrl = safeExtra(data, "photoURL", photoUrl);
				if (data.hasExtra("avatarFrame")) avatarFrame = safeExtra(data, "avatarFrame", avatarFrame);
			}
			refreshSummaryTexts();
			setResult(RESULT_OK);
		}
	}

	@Override
	protected void onDestroy() {
		UpdateCheckerDialog.dismissActiveDialog();
		super.onDestroy();
	}

	private void setupTransparentStatusBar() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			Window w = getWindow();
			w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
			w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			w.getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
			);
			w.setStatusBarColor(Color.TRANSPARENT);
		}
	}

	private void readIntentExtras() {
		Intent in = getIntent();
		if (in == null) return;
		userEmail = safeExtra(in, "email", "");
		displayName = safeExtra(in, "name", "R Z");
		username = safeExtra(in, "username", "rulsz");
		bio = safeExtra(in, "bio", "");
		photoUrl = safeExtra(in, "photoURL", "");
		avatarFrame = safeExtra(in, "avatarFrame", "");
	}

	private String safeExtra(Intent intent, String key, String fallback) {
		String val = intent.getStringExtra(key);
		return val != null ? val : fallback;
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

	private void applyFontsWithoutBold() {
		Typeface tf = getOutfitTypeface();
		View content = getWindow().getDecorView().findViewById(android.R.id.content);
		if (content == null) return;
		Queue<View> q = new LinkedList<>();
		q.add(content);
		while (!q.isEmpty()) {
			View v = q.poll();
			if (v instanceof TextView) {
				TextView tv = (TextView) v;
				tv.setTypeface(tf, Typeface.NORMAL);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
					tv.setLetterSpacing(-0.01f);
				}
			} else if (v instanceof ViewGroup) {
				ViewGroup vg = (ViewGroup) v;
				for (int i = 0; i < vg.getChildCount(); i++) q.add(vg.getChildAt(i));
			}
		}
	}

	private int resolveDrawableRes(String[] names, int fallback) {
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
		btnBack.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
		btnBack.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnBack.setGravity(Gravity.CENTER);
		int backSz = (int) (36 * d);
		LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(backSz, backSz);
		backLp.rightMargin = (int) (10 * d);
		btnBack.setLayoutParams(backLp);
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

		TextView tvHeaderTitle = new TextView(this);
		tvHeaderTitle.setText("Pengaturan");
		tvHeaderTitle.setTextColor(Color.WHITE);
		tvHeaderTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tvHeaderTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);

		topBar.addView(btnBack);
		topBar.addView(tvHeaderTitle);
		pageRoot.addView(topBar);

		ScrollView scroll = new ScrollView(this);
		scroll.setVerticalScrollBarEnabled(false);
		scroll.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		LinearLayout body = new LinearLayout(this);
		body.setOrientation(LinearLayout.VERTICAL);
		body.setPadding((int) (14 * d), (int) (4 * d), (int) (14 * d), (int) (28 * d));
		body.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		LinearLayout accountCard = buildCardContainer(d, 0);
		tvProfileSummaryName = new TextView(this);
		tvProfileSummaryName.setTextColor(Color.WHITE);
		tvProfileSummaryName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvProfileSummaryName.setTypeface(getOutfitTypeface(), Typeface.NORMAL);

		tvProfileSummarySub = new TextView(this);
		tvProfileSummarySub.setTextColor(Color.parseColor("#94A3B8"));
		tvProfileSummarySub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvProfileSummarySub.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams sumSubLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		sumSubLp.topMargin = (int) (2 * d);
		sumSubLp.bottomMargin = (int) (10 * d);
		tvProfileSummarySub.setLayoutParams(sumSubLp);

		accountCard.addView(tvProfileSummaryName);
		accountCard.addView(tvProfileSummarySub);

		int icProfile = resolveDrawableRes(new String[]{"ic_profile"}, R.drawable.ic_profile);
		accountCard.addView(buildRowItem(
			icProfile,
			"Ubah Profil",
			"Perbarui nama, username, bio, dan foto profil",
			Color.WHITE,
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					Intent intent = new Intent(SettingsActivity.this, EditProfileActivity.class);
					intent.putExtra("name", displayName);
					intent.putExtra("username", username);
					intent.putExtra("bio", bio);
					intent.putExtra("photoURL", photoUrl);
					intent.putExtra("avatarFrame", avatarFrame);
					startActivityForResult(intent, REQ_EDIT_PROFILE);
				}
			}
		));
		body.addView(accountCard);

		LinearLayout updateCard = buildCardContainer(d, (int) (12 * d));
		int icUpdate = resolveDrawableRes(new String[]{"ic_refresh", "ic_download", "ic_settings"}, R.drawable.ic_profile);

		updateCard.addView(buildRowItem(
			icUpdate,
			"Cek Pembaruan Aplikasi",
			"Periksa versi terbaru dari update-apk.json",
			Color.WHITE,
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					DongflixToast.show(SettingsActivity.this, "Memeriksa pembaruan...");
					UpdateCheckerDialog.checkForUpdate(SettingsActivity.this, RAW_UPDATE_JSON_URL, false);
				}
			}
		));

		updateCard.addView(buildDivider(d));

		updateCard.addView(buildRowItem(
			icUpdate,
			"Uji Coba Dialog Update",
			"Muat langsung raw GitHub & tampilkan dialog asli",
			Color.parseColor("#38BDF8"),
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					DongflixToast.show(SettingsActivity.this, "Memuat update-apk.json dari raw GitHub...");
					UpdateCheckerDialog.showTestDialog(SettingsActivity.this, RAW_UPDATE_JSON_URL);
				}
			}
		));
		body.addView(updateCard);

		LinearLayout sessionCard = buildCardContainer(d, (int) (12 * d));
		int icLogout = resolveDrawableRes(new String[]{"ic_logout", "ic_exit_to_app"}, android.R.drawable.ic_lock_power_off);
		sessionCard.addView(buildRowItem(
			icLogout,
			"Keluar Akun",
			"Keluar dari sesi akun saat ini",
			Color.parseColor("#F87171"),
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					FirebaseAuth.getInstance().signOut();
					Intent loginIntent = new Intent(SettingsActivity.this, LoginActivity.class);
					loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
					startActivity(loginIntent);
					finish();
				}
			}
		));
		body.addView(sessionCard);

		scroll.addView(body);
		pageRoot.addView(scroll);
		setContentView(pageRoot);
		refreshSummaryTexts();
	}

	private LinearLayout buildCardContainer(float d, int topMarginPx) {
		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding((int) (14 * d), (int) (14 * d), (int) (14 * d), (int) (14 * d));
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.topMargin = topMarginPx;
		card.setLayoutParams(lp);
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#0B0D11"));
		bg.setCornerRadius(18 * d);
		card.setBackground(bg);
		return card;
	}

	private View buildDivider(float d) {
		View div = new View(this);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d))
		);
		lp.topMargin = (int) (8 * d);
		lp.bottomMargin = (int) (8 * d);
		div.setLayoutParams(lp);
		div.setBackgroundColor(Color.parseColor("#14FFFFFF"));
		return div;
	}

	private LinearLayout buildRowItem(
		int iconRes,
		String title,
		String subtitle,
		int accentColor,
		float d,
		View.OnClickListener listener
	) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (4 * d), (int) (8 * d), (int) (4 * d), (int) (8 * d));
		row.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		row.setOnClickListener(listener);

		ImageView icon = new ImageView(this);
		int icSz = (int) (20 * d);
		LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(icSz, icSz);
		icLp.rightMargin = (int) (12 * d);
		icon.setLayoutParams(icLp);
		icon.setImageResource(iconRes);
		icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
		icon.setColorFilter(accentColor, PorterDuff.Mode.SRC_IN);

		LinearLayout col = new LinearLayout(this);
		col.setOrientation(LinearLayout.VERTICAL);
		col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvTitle = new TextView(this);
		tvTitle.setText(title);
		tvTitle.setTextColor(accentColor);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);

		TextView tvSub = new TextView(this);
		tvSub.setText(subtitle);
		tvSub.setTextColor(Color.parseColor("#64748B"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvSub.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		sLp.topMargin = (int) (2 * d);
		tvSub.setLayoutParams(sLp);

		col.addView(tvTitle);
		col.addView(tvSub);

		TextView chev = new TextView(this);
		chev.setText("›");
		chev.setTextColor(Color.parseColor("#64748B"));
		chev.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		chev.setTypeface(getOutfitTypeface(), Typeface.NORMAL);

		row.addView(icon);
		row.addView(col);
		row.addView(chev);
		return row;
	}

	private void refreshSummaryTexts() {
		if (tvProfileSummaryName != null) {
			String cleanName = TextUtils.isEmpty(displayName) ? "R Z" : displayName.trim();
			String cleanHandle = TextUtils.isEmpty(username) ? "rulsz" : username.trim().replaceFirst("^@", "");
			tvProfileSummaryName.setText(cleanName + " (@" + cleanHandle + ")");
		}
		if (tvProfileSummarySub != null) {
			String ver = "1.0.0";
			try {
				ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
			} catch (Exception ignored) {}
			String emailPart = TextUtils.isEmpty(userEmail) ? "" : userEmail + " • ";
			tvProfileSummarySub.setText(emailPart + "Versi " + ver);
		}
	}
}
