package com.dongflix;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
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
	private static final String SUPPORT_EMAIL = "admin@dongflix.my.id";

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
		DongflixToast.dismissCurrent();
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

	private String getFormattedAppVersion() {
		try {
			PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
			String verName = TextUtils.isEmpty(pi.versionName) ? "1.0.0" : pi.versionName;
			long verCode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
				? pi.getLongVersionCode()
				: pi.versionCode;
			return verName + " (" + verCode + ")";
		} catch (Exception e) {
			return "1.0.0";
		}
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

		// Top Bar ala EditProfileActivity
		FrameLayout topBar = new FrameLayout(this);
		topBar.setPadding((int) (14 * d), statusH + (int) (10 * d), (int) (14 * d), (int) (10 * d));
		topBar.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		FrameLayout btnBack = new FrameLayout(this);
		int backSize = (int) (38 * d);
		btnBack.setLayoutParams(new FrameLayout.LayoutParams(
			backSize, backSize, Gravity.START | Gravity.CENTER_VERTICAL
		));
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#12141A"));
		backBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1E2433"));
		btnBack.setBackground(backBg);

		ImageView ivBack = new ImageView(this);
		int arrowSz = (int) (18 * d);
		ivBack.setLayoutParams(new FrameLayout.LayoutParams(arrowSz, arrowSz, Gravity.CENTER));
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnBack.addView(ivBack);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				finish();
			}
		});

		TextView tvHeaderTitle = new TextView(this);
		tvHeaderTitle.setText("Pengaturan");
		tvHeaderTitle.setTextColor(Color.WHITE);
		tvHeaderTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvHeaderTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvHeaderTitle.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
		));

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

		// Kartu Akun & Ubah Profil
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

		// Kartu Pembaruan Aplikasi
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
					UpdateCheckerDialog.checkManualForUpdate(SettingsActivity.this);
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
					UpdateCheckerDialog.showTestDialog(SettingsActivity.this, RAW_UPDATE_JSON_URL);
				}
			}
		));
		body.addView(updateCard);

		// Kartu Keluar Akun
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

		// Bagian paling bawah: Tentang Aplikasi
		TextView tvAboutHeader = new TextView(this);
		tvAboutHeader.setText("Tentang Aplikasi");
		tvAboutHeader.setTextColor(Color.parseColor("#94A3B8"));
		tvAboutHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvAboutHeader.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		abLp.topMargin = (int) (16 * d);
		abLp.bottomMargin = (int) (8 * d);
		abLp.leftMargin = (int) (4 * d);
		tvAboutHeader.setLayoutParams(abLp);
		body.addView(tvAboutHeader);

		LinearLayout aboutCard = buildCardContainer(d, 0);
		int icInfo = resolveDrawableRes(new String[]{"ic_info", "ic_settings"}, R.drawable.ic_profile);

		aboutCard.addView(buildRowItem(
			icInfo,
			"Kebijakan Privasi",
			"Informasi pengelolaan dan perlindungan data pengguna",
			Color.WHITE,
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showInfoDialog(
						"Kebijakan Privasi",
						"Dongflix menghormati privasi pengguna. Data profil seperti nama, username, bio, dan foto profil digunakan untuk menampilkan identitas akun di dalam aplikasi serta menyinkronkan preferensi pengguna.\n\nKami tidak menjual data pribadi pengguna kepada pihak ketiga. Untuk permintaan terkait data akun, silakan hubungi " + SUPPORT_EMAIL + "."
					);
				}
			}
		));

		aboutCard.addView(buildDivider(d));

		aboutCard.addView(buildRowItem(
			icInfo,
			"Syarat & Ketentuan",
			"Ketentuan penggunaan layanan dan konten aplikasi",
			Color.WHITE,
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showInfoDialog(
						"Syarat & Ketentuan",
						"Dengan menggunakan aplikasi Dongflix, Anda setuju untuk menggunakan layanan secara wajar, tidak menyalahgunakan fitur aplikasi, serta mematuhi ketentuan yang berlaku.\n\nKetersediaan fitur dan pembaruan aplikasi dapat berubah sewaktu-waktu untuk menjaga kualitas dan stabilitas layanan."
					);
				}
			}
		));

		aboutCard.addView(buildDivider(d));

		aboutCard.addView(buildRowItem(
			icInfo,
			"Hubungi Kami",
			SUPPORT_EMAIL,
			Color.parseColor("#38BDF8"),
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					openSupportEmail();
				}
			}
		));

		aboutCard.addView(buildDivider(d));

		aboutCard.addView(buildStaticInfoRow(
			icInfo,
			"Versi Aplikasi",
			getFormattedAppVersion(),
			Color.WHITE,
			d
		));

		body.addView(aboutCard);

		scroll.addView(body);
		pageRoot.addView(scroll);
		setContentView(pageRoot);
		refreshSummaryTexts();
	}

	private void openSupportEmail() {
		try {
			ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
			if (cm != null) {
				cm.setPrimaryClip(ClipData.newPlainText("Email Dongflix", SUPPORT_EMAIL));
			}
		} catch (Exception ignored) {}

		try {
			Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
			emailIntent.setData(Uri.parse("mailto:" + SUPPORT_EMAIL));
			emailIntent.putExtra(Intent.EXTRA_EMAIL, new String[]{SUPPORT_EMAIL});
			emailIntent.putExtra(Intent.EXTRA_SUBJECT, "Dukungan Aplikasi Dongflix");
			startActivity(Intent.createChooser(emailIntent, "Hubungi Kami via Email"));
		} catch (Exception e) {
			DongflixToast.show(this, "Email disalin: " + SUPPORT_EMAIL);
		}
	}

	private void showInfoDialog(String title, String message) {
		float d = getResources().getDisplayMetrics().density;
		final Dialog dialog = new Dialog(this);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (18 * d), (int) (18 * d), (int) (16 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#12141A"));
		bg.setCornerRadius(20 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1E2433"));
		root.setBackground(bg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText(title);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		tLp.bottomMargin = (int) (10 * d);
		tvTitle.setLayoutParams(tLp);
		root.addView(tvTitle);

		ScrollView sv = new ScrollView(this);
		sv.setVerticalScrollBarEnabled(false);
		sv.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT,
			Math.min((int) (280 * d), getResources().getDisplayMetrics().heightPixels / 2)
		));

		TextView tvMsg = new TextView(this);
		tvMsg.setText(message);
		tvMsg.setTextColor(Color.parseColor("#CBD5E1"));
		tvMsg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvMsg.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvMsg.setLineSpacing(3 * d, 1.15f);
		sv.addView(tvMsg);
		root.addView(sv);

		TextView btnClose = new TextView(this);
		btnClose.setText("Tutup");
		btnClose.setTextColor(Color.WHITE);
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnClose.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnClose.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (42 * d)
		);
		cLp.topMargin = (int) (14 * d);
		btnClose.setLayoutParams(cLp);
		GradientDrawable cBg = new GradientDrawable();
		cBg.setColor(Color.parseColor("#2563EB"));
		cBg.setCornerRadius(100f);
		btnClose.setBackground(cBg);
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				dialog.dismiss();
			}
		});
		root.addView(btnClose);

		dialog.setContentView(root);
		Window win = dialog.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			win.setFormat(PixelFormat.TRANSLUCENT);
			int screenW = getResources().getDisplayMetrics().widthPixels;
			win.setLayout(Math.min((int) (355 * d), screenW - (int) (28 * d)), ViewGroup.LayoutParams.WRAP_CONTENT);
		}
		dialog.show();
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

	private LinearLayout buildStaticInfoRow(
		int iconRes,
		String title,
		String valueText,
		int accentColor,
		float d
	) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (4 * d), (int) (8 * d), (int) (4 * d), (int) (8 * d));
		row.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		ImageView icon = new ImageView(this);
		int icSz = (int) (20 * d);
		LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(icSz, icSz);
		icLp.rightMargin = (int) (12 * d);
		icon.setLayoutParams(icLp);
		icon.setImageResource(iconRes);
		icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
		icon.setColorFilter(accentColor, PorterDuff.Mode.SRC_IN);

		TextView tvTitle = new TextView(this);
		tvTitle.setText(title);
		tvTitle.setTextColor(accentColor);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvVal = new TextView(this);
		tvVal.setText(valueText);
		tvVal.setTextColor(Color.parseColor("#94A3B8"));
		tvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvVal.setTypeface(getOutfitTypeface(), Typeface.NORMAL);

		row.addView(icon);
		row.addView(tvTitle);
		row.addView(tvVal);
		return row;
	}

	private void refreshSummaryTexts() {
		if (tvProfileSummaryName != null) {
			String cleanName = TextUtils.isEmpty(displayName) ? "R Z" : displayName.trim();
			String cleanHandle = TextUtils.isEmpty(username) ? "rulsz" : username.trim().replaceFirst("^@", "");
			tvProfileSummaryName.setText(cleanName + " (@" + cleanHandle + ")");
		}
		if (tvProfileSummarySub != null) {
			String ver = UpdateCheckerDialog.getAppVersionName(this);
			String emailPart = TextUtils.isEmpty(userEmail) ? "" : userEmail + " • ";
			tvProfileSummarySub.setText(emailPart + "Versi " + ver);
		}
	}
}
