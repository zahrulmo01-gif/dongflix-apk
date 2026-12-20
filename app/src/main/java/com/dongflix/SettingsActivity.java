package com.dongflix;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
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
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.LinkedList;
import java.util.Locale;
import java.util.Queue;

public class SettingsActivity extends AppCompatActivity {

	private static final int REQ_EDIT_PROFILE = 405;
	private static final int REQ_PICK_DONGHUA_BANNER = 406;
	private static final String ADMIN_EMAIL = "zahrulms01@gmail.com";
	private static final String CLOUDINARY_CLOUD_NAME = "pqyvpk17";
	private static final String CLOUDINARY_UPLOAD_PRESET = "dongflix";
	private static final String CLOUDINARY_UPLOAD_URL =
		"https://api.cloudinary.com/v1_1/" + CLOUDINARY_CLOUD_NAME + "/image/upload";
	private static final String FIREBASE_DB_URL =
		"https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
	private static final String RAW_UPDATE_JSON_URL =
		"https://raw.githubusercontent.com/zahrulmo01-gif/dongflixapk/main/update-apk.json";
	private static final String SUPPORT_EMAIL = "admin@dongflix.my.id";
	private static final String PREFS_NAME = "dongflix_prefs";
	private static final String KEY_THEME = "app_theme";
	private static final String KEY_DEFAULT_QUALITY = "default_quality";
	private static final String KEY_APP_ICON = "app_icon_alias";

	private static final String[] APP_ICON_KEYS = {
		"default", "minimalis", "monochrome", "ukiran", "gurun",
		"platinum", "copper", "city", "hero", "hua", "nime", "spiderman"
	};
	private static final String[] APP_ICON_LABELS = {
		"Dongflix", "Dongflix Minimalis", "Dongflix Monochrome", "Dongflix Ukiran", "Dongflix Gurun",
		"Dongflix Platinum", "Dongflix Copper", "Dongflix City", "Dongflix Hero", "Dongflix Hua", "Dongflix Nime", "Dongflix Spiderman"
	};
	private static final String[] APP_ICON_ALIASES = {
		".AppIconDefault", ".AppIconMinimalis", ".AppIconMonochrome", ".AppIconUkiran", ".AppIconGurun",
		".AppIconPlatinum", ".AppIconCopper", ".AppIconCity", ".AppIconHero", ".AppIconHua", ".AppIconNime", ".AppIconSpiderman"
	};
	private static final int[] APP_ICON_DRAWABLES = {
		R.drawable.ic_app_default, R.drawable.ic_app_minimalis, R.drawable.ic_app_monochrome, R.drawable.ic_app_ukiran, R.drawable.ic_app_gurun,
		R.drawable.ic_app_platinum, R.drawable.ic_app_copper, R.drawable.ic_app_city, R.drawable.ic_app_hero, R.drawable.ic_app_hua, R.drawable.ic_app_nime, R.drawable.ic_app_spiderman
	};
	private static final boolean[] APP_ICON_DONOR_ONLY = {
		false, false, false, false, false,
		true, true, true, true, true, true, true
	};

	private String userEmail = "";
	private String displayName = "R Z";
	private String username = "rulsz";
	private String bio = "";
	private String photoUrl = "";
	private String avatarFrame = "";
	private String frameName = "Tanpa bingkai";
	private boolean isDonaturUser = false;
	private boolean isAdminUser = false;
	private Typeface outfitFont;

	private TextView tvProfileSummaryName;
	private TextView tvProfileSummarySub;
	private TextView tvThemeValue;
	private TextView tvAppIconValue;
	private TextView tvQualityValue;
	private TextView tvCacheSizeValue;
	private LinearLayout settingsBody;
	private TextView adminSectionLabel;
	private LinearLayout adminSectionCard;
	private SwitchCompat swAdminMaintenance;
	private boolean suppressMaintenanceToggle = false;
	private TextView tvAdminApkUrlValue;
	private String currentAdminApkUrl = "";
	private EditText activeBannerUrlInput;
	private TextView activeUploadBannerBtn;

	@Override
	protected void onCreate(@Nullable Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setupTransparentStatusBar();
		readIntentExtras();
		buildUi();
		applyFontsWithoutBold();
		loadLatestProfileFromFirebase();
	}

	@Override
	protected void onResume() {
		super.onResume();
		updateBottomPaddingForMiniPlayer();
	}

	private void updateBottomPaddingForMiniPlayer() {
		if (settingsBody == null) return;
		float d = getResources().getDisplayMetrics().density;
		boolean miniActive = DongflixPlayerManager.getInstance().isMiniPlayerActive
			&& DongflixPlayerManager.getInstance().sharedMediaPlayer != null;
		int bottomPad = miniActive ? (int) (104 * d) : (int) (32 * d);
		settingsBody.setPadding((int) (16 * d), (int) (6 * d), (int) (16 * d), bottomPad);
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (requestCode == REQ_EDIT_PROFILE && resultCode == RESULT_OK) {
			loadLatestProfileFromFirebase();
			refreshSummaryTexts();
			setResult(RESULT_OK);
		} else if (requestCode == REQ_PICK_DONGHUA_BANNER && resultCode == RESULT_OK && data != null && data.getData() != null) {
			uploadBannerUriToCloudinary(data.getData());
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
		if (userEmail.isEmpty() && FirebaseAuth.getInstance().getCurrentUser() != null) {
			String em = FirebaseAuth.getInstance().getCurrentUser().getEmail();
			if (em != null) userEmail = em;
		}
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

	private SharedPreferences getPrefs() {
		return getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
	}

	private String getSavedTheme() {
		return ThemeAccentHelper.getThemeName(this);
	}

	private String getSavedDefaultQuality() {
		return getPrefs().getString(KEY_DEFAULT_QUALITY, "Otomatis");
	}

	private Typeface getOutfitTypeface() {
		if (outfitFont != null) return outfitFont;
		outfitFont = FontHelper.getRegular(this);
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

	private void loadLatestProfileFromFirebase() {
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user == null || TextUtils.isEmpty(user.getEmail())) return;
		String em = user.getEmail().trim().toLowerCase(Locale.US);
		userEmail = em;
		String key = em.replace(".", ",");
		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("users")
			.child(key)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed() || !snap.exists()) return;
					if (snap.child("name").getValue() != null) {
						String n = snap.child("name").getValue().toString().trim();
						if (!n.isEmpty()) displayName = n;
					}
					if (snap.child("username").getValue() != null) {
						String u = snap.child("username").getValue().toString().trim().replaceFirst("^@", "");
						if (!u.isEmpty()) username = u;
					}
					if (snap.child("bio").getValue() != null) {
						bio = snap.child("bio").getValue().toString().trim();
					}
					if (snap.child("photoURL").getValue() != null) {
						photoUrl = snap.child("photoURL").getValue().toString().trim();
					}
					if (snap.child("avatarFrame").getValue() != null) {
						avatarFrame = snap.child("avatarFrame").getValue().toString().trim();
					}
					if (snap.child("avatarFrameName").getValue() != null) {
						String fn = snap.child("avatarFrameName").getValue().toString().trim();
						if (!fn.isEmpty()) frameName = fn;
					}
					isDonaturUser = Boolean.TRUE.equals(snap.child("isDonatur").getValue(Boolean.class));
					Object statusObj = snap.child("status").getValue();
					isAdminUser = (statusObj != null && "admin".equalsIgnoreCase(statusObj.toString().trim()))
						|| ADMIN_EMAIL.equalsIgnoreCase(email);
					MaintenanceGuard.setAdminBypass(isAdminUser);
					refreshSummaryTexts();
					refreshAdminSectionVisibility();
					if (isAdminUser) {
						loadAdminSettingsFromFirebase();
					}
				}

				@Override
				public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private void buildUi() {
		float d = getResources().getDisplayMetrics().density;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);

		LinearLayout pageRoot = new LinearLayout(this);
		pageRoot.setOrientation(LinearLayout.VERTICAL);
		pageRoot.setBackgroundColor(Color.parseColor("#0B0C10"));
		pageRoot.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Top Bar selaras EditProfileActivity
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
		backBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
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
		settingsBody = body;
		body.setOrientation(LinearLayout.VERTICAL);
		body.setPadding((int) (16 * d), (int) (6 * d), (int) (16 * d), (int) (32 * d));
		body.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		// 1. Menu pertama: Akun -> Detail Akun (BottomSheet Dialog)
		body.addView(buildSectionLabel("Akun", d, 8));
		LinearLayout accountCard = createSectionCard(d);

		int icProfile = resolveDrawableRes(new String[]{"ic_profile"}, R.drawable.ic_profile);
		accountCard.addView(buildRowItem(
			icProfile,
			"Detail Akun",
			"Email, nama, username, dan hapus akun",
			null,
			Color.WHITE,
			Color.parseColor("#38BDF8"),
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showAccountDetailBottomSheet();
				}
			}
		));
		body.addView(accountCard);

		// 2. Di bawahnya: Pengaturan Aplikasi -> Tema, Kualitas Default
		body.addView(buildSectionLabel("Pengaturan aplikasi", d, 18));
		LinearLayout appPrefsCard = createSectionCard(d);
		int icTheme = R.drawable.ic_set_theme;
		int icQuality = R.drawable.ic_set_quality;

		tvThemeValue = new TextView(this);
		appPrefsCard.addView(buildValueRowItem(
			icTheme,
			"Tema",
			"Ubah warna utama aplikasi",
			tvThemeValue,
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showThemePickerSheet();
				}
			}
		));

		appPrefsCard.addView(buildRowDivider(d));

		int icAppIcon = R.drawable.ic_set_app_icon;
		tvAppIconValue = new TextView(this);
		appPrefsCard.addView(buildValueRowItem(
			icAppIcon,
			"Ikon Aplikasi",
			"Ubah ikon aplikasi di layar utama",
			tvAppIconValue,
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showAppIconPickerSheet();
				}
			}
		));

		appPrefsCard.addView(buildRowDivider(d));

		tvQualityValue = new TextView(this);
		appPrefsCard.addView(buildValueRowItem(
			icQuality,
			"Kualitas Default",
			"Resolusi bawaan untuk DF Server",
			tvQualityValue,
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showDefaultQualityPickerSheet();
				}
			}
		));

		appPrefsCard.addView(buildRowDivider(d));

		int icBannerHide = R.drawable.ic_set_banner_hide;
		boolean hideBanner = getPrefs().getBoolean(ThemeAccentHelper.KEY_HIDE_CHAT_BANNER, false);
		appPrefsCard.addView(buildSwitchRowItem(
			icBannerHide,
			"Sembunyikan Banner di Chat",
			"Tampilkan pesan chat lebih ringkas tanpa banner",
			hideBanner,
			d,
			new CompoundButton.OnCheckedChangeListener() {
				@Override
				public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
					getPrefs().edit().putBoolean(ThemeAccentHelper.KEY_HIDE_CHAT_BANNER, isChecked).apply();
					DongflixToast.show(SettingsActivity.this, isChecked ? "Banner di chat disembunyikan" : "Banner di chat ditampilkan");
				}
			}
		));

		appPrefsCard.addView(buildRowDivider(d));

		int icPip = R.drawable.ic_set_pip;
		boolean pipEnabled = getPrefs().getBoolean("pip_enabled", false);
		appPrefsCard.addView(buildSwitchRowItem(
			icPip,
			"Picture-in-Picture (PiP)",
			"Putar video dalam jendela mengambang",
			pipEnabled,
			d,
			new CompoundButton.OnCheckedChangeListener() {
				@Override
				public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
					getPrefs().edit().putBoolean("pip_enabled", isChecked).apply();
					DongflixToast.show(SettingsActivity.this, isChecked ? "PiP diaktifkan" : "PiP dinonaktifkan");
				}
			}
		));

		appPrefsCard.addView(buildRowDivider(d));

		int icMiniPlayer = R.drawable.ic_set_mini_player;
		boolean miniPlayerEnabled = getPrefs().getBoolean("mini_player_enabled", true);
		appPrefsCard.addView(buildSwitchRowItem(
			icMiniPlayer,
			"Mini Player",
			"Kecilkan pemutar saat kembali ke beranda",
			miniPlayerEnabled,
			d,
			new CompoundButton.OnCheckedChangeListener() {
				@Override
				public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
					getPrefs().edit().putBoolean("mini_player_enabled", isChecked).apply();
					if (!isChecked) {
						DongflixPlayerManager.getInstance().stopAndCloseEverything(SettingsActivity.this);
					}
					DongflixToast.show(SettingsActivity.this, isChecked ? "Mini Player diaktifkan" : "Mini Player dinonaktifkan");
				}
			}
		));
		body.addView(appPrefsCard);

		// Cache & Seluler
		body.addView(buildSectionLabel("Cache & Seluler", d, 18));
		LinearLayout cacheCard = createSectionCard(d);

		tvCacheSizeValue = new TextView(this);
		tvCacheSizeValue.setText(formatTotalCacheSize());
		cacheCard.addView(buildValueRowItem(
			R.drawable.ic_set_cache,
			"Hapus Cache",
			"Bersihkan cache gambar & pemutar video",
			tvCacheSizeValue,
			d,
			new View.OnClickListener() {
				@Override public void onClick(View v) {
					clearAppCache();
					if (tvCacheSizeValue != null) tvCacheSizeValue.setText(formatTotalCacheSize());
					DongflixToast.show(SettingsActivity.this, "Cache berhasil dibersihkan");
				}
			}
		));

		cacheCard.addView(buildRowDivider(d));

		int icDataSaver = R.drawable.ic_set_data_saver;
		boolean dataSaverEnabled = getPrefs().getBoolean("data_saver_enabled", false);
		cacheCard.addView(buildSwitchRowItem(
			icDataSaver,
			"Penghemat Data",
			"Kurangi pemakaian kuota data seluler saat memuat konten",
			dataSaverEnabled,
			d,
			new CompoundButton.OnCheckedChangeListener() {
				@Override
				public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
					getPrefs().edit().putBoolean("data_saver_enabled", isChecked).apply();
					DongflixToast.show(SettingsActivity.this, isChecked ? "Penghemat data diaktifkan" : "Penghemat data dinonaktifkan");
				}
			}
		));
		body.addView(cacheCard);

		// Pembaruan Aplikasi
		body.addView(buildSectionLabel("Pembaruan aplikasi", d, 18));
		LinearLayout updateCard = createSectionCard(d);
		int icUpdate = resolveDrawableRes(new String[]{"ic_download", "ic_refresh"}, R.drawable.ic_download);

		updateCard.addView(buildRowItem(
			icUpdate,
			"Cek Pembaruan Aplikasi",
			"Periksa versi terbaru dari update-apk.json",
			"Cek",
			Color.WHITE,
			Color.parseColor("#94A3B8"),
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					UpdateCheckerDialog.checkManualForUpdate(SettingsActivity.this);
				}
			}
		));
		body.addView(updateCard);

		// Panel Admin (khusus akun Admin)
		adminSectionLabel = buildSectionLabel("Admin", d, 18);
		adminSectionLabel.setVisibility(View.GONE);
		body.addView(adminSectionLabel);

		adminSectionCard = createSectionCard(d);
		adminSectionCard.setVisibility(View.GONE);
		int icAdminLock = resolveDrawableRes(new String[]{"ic_lock"}, R.drawable.ic_lock);
		int icAdminLink = resolveDrawableRes(new String[]{"ic_download"}, R.drawable.ic_download);
		int icAdminEdit = resolveDrawableRes(new String[]{"ic_edit_profile_pen", "ic_palette"}, R.drawable.ic_palette);

		LinearLayout maintenanceRow = buildSwitchRowItem(
			icAdminLock,
			"Mode Maintenance",
			"Tutup akses aplikasi sementara untuk semua pengguna",
			MaintenanceGuard.isMaintenance(),
			d,
			new CompoundButton.OnCheckedChangeListener() {
				@Override
				public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
					if (suppressMaintenanceToggle) return;
					saveAdminMaintenanceToFirebase(isChecked);
				}
			}
		);
		for (int i = 0; i < maintenanceRow.getChildCount(); i++) {
			if (maintenanceRow.getChildAt(i) instanceof SwitchCompat) {
				swAdminMaintenance = (SwitchCompat) maintenanceRow.getChildAt(i);
				break;
			}
		}
		adminSectionCard.addView(maintenanceRow);
		adminSectionCard.addView(buildRowDivider(d));

		tvAdminApkUrlValue = new TextView(this);
		tvAdminApkUrlValue.setText("Belum diatur");
		tvAdminApkUrlValue.setMaxLines(1);
		tvAdminApkUrlValue.setEllipsize(TextUtils.TruncateAt.END);
		tvAdminApkUrlValue.setMaxWidth((int) (130 * d));
		adminSectionCard.addView(buildValueRowItem(
			icAdminLink,
			"Link APK / Update",
			"Atur tautan unduhan APK terbaru atau JSON update",
			tvAdminApkUrlValue,
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showEditApkLinkDialog();
				}
			}
		));
		adminSectionCard.addView(buildRowDivider(d));

		adminSectionCard.addView(buildRowItem(
			icAdminEdit,
			"Edit Detail Donghua Manual",
			"Ubah judul, sinopsis, cover & banner (Cloudinary)",
			"Buka",
			Color.WHITE,
			Color.parseColor("#94A3B8"),
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showEditDonghuaManualDialog();
				}
			}
		));
		body.addView(adminSectionCard);

		body.addView(buildSectionLabel("Komunitas Telegram", d, 18));
		LinearLayout telegramCard = createSectionCard(d);
		int icTeleChannel = R.drawable.ic_set_telegram;
		int icTeleGroup = R.drawable.ic_set_telegram;

		telegramCard.addView(buildRowItem(
			icTeleChannel,
			"Channel Telegram",
			"https://t.me/dongflix",
			null,
			Color.WHITE,
			Color.parseColor("#38BDF8"),
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					openExternalUrl("https://t.me/dongflix");
				}
			}
		));

		telegramCard.addView(buildRowDivider(d));

		telegramCard.addView(buildRowItem(
			icTeleGroup,
			"Grup Telegram",
			"https://t.me/dongflixgrup",
			null,
			Color.WHITE,
			Color.parseColor("#38BDF8"),
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					openExternalUrl("https://t.me/dongflixgrup");
				}
			}
		));
		body.addView(telegramCard);

		// Bagian paling bawah: Tentang Aplikasi
		body.addView(buildSectionLabel("Tentang aplikasi", d, 18));
		LinearLayout aboutCard = createSectionCard(d);
		int icPrivacy = R.drawable.ic_set_privacy;
		int icTerms = R.drawable.ic_set_terms;
		int icContact = resolveDrawableRes(new String[]{"ic_chat"}, R.drawable.ic_chat);
		int icVersion = R.drawable.ic_set_version;

		aboutCard.addView(buildRowItem(
			icPrivacy,
			"Kebijakan Privasi",
			"Informasi pengelolaan dan perlindungan data pengguna",
			null,
			Color.WHITE,
			Color.parseColor("#64748B"),
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showInfoDialog(
						"Kebijakan Privasi",
						"1. Data yang Kami Kumpulkan\n"
							+ "Dongflix mengumpulkan data dasar akun yang Anda berikan saat mendaftar atau masuk, termasuk alamat email, nama tampilan, username, dan foto profil (jika ada). Kami juga menyimpan preferensi aplikasi seperti tema, kualitas video bawaan, serta riwayat tontonan dan daftar favorit untuk kenyamanan Anda lintas perangkat.\n\n"
							+ "2. Penggunaan Informasi\n"
							+ "Informasi tersebut digunakan semata-mata untuk mengoperasikan fitur akun, menampilkan identitas Anda pada komentar atau ruang obrolan komunitas, menjaga keamanan layanan, menyinkronkan progres tontonan, dan memberikan pembaruan penting terkait aplikasi.\n\n"
							+ "3. Penyimpanan & Keamanan Data\n"
							+ "Data akun disimpan pada layanan cloud yang terlindungi autentikasi. Kami menerapkan pembatasan akses serta berupaya meminimalkan penyimpanan data yang tidak diperlukan. Meski demikian, Anda tetap disarankan menjaga kerahasiaan kata sandi dan perangkat Anda.\n\n"
							+ "4. Berbagi Data ke Pihak Ketiga\n"
							+ "Dongflix tidak menjual, menyewakan, atau memperdagangkan data pribadi pengguna kepada pihak ketiga. Data hanya diproses melalui layanan infrastruktur pendukung aplikasi (seperti autentikasi dan penyimpanan basis data) sebatas kebutuhan teknis.\n\n"
							+ "5. Hak & Penghapusan Data\n"
							+ "Anda dapat meminta penghapusan akun langsung melalui menu Pengaturan > Akun > Detail Akun > Hapus Akun. Untuk pertanyaan atau permintaan terkait privasi lainnya, silakan hubungi kami di " + SUPPORT_EMAIL + ".\n\n"
							+ "6. Perubahan Kebijakan\n"
							+ "Kebijakan Privasi ini dapat diperbarui sewaktu-waktu seiring pengembangan fitur aplikasi. Versi terbaru akan selalu tersedia di dalam halaman ini."
					);
				}
			}
		));

		aboutCard.addView(buildRowDivider(d));

		aboutCard.addView(buildRowItem(
			icTerms,
			"Syarat & Ketentuan",
			"Ketentuan penggunaan layanan dan konten aplikasi",
			null,
			Color.WHITE,
			Color.parseColor("#64748B"),
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showInfoDialog(
						"Syarat & Ketentuan",
						"1. Penerimaan Ketentuan\n"
							+ "Dengan mengunduh, mengakses, atau menggunakan aplikasi Dongflix, Anda menyatakan telah membaca, memahami, dan menyetujui seluruh Syarat & Ketentuan ini.\n\n"
							+ "2. Akun Pengguna\n"
							+ "Anda bertanggung jawab penuh atas keamanan akun dan seluruh aktivitas yang terjadi melalui akun Anda. Dilarang menggunakan identitas palsu yang menyesatkan, mencoba mengakses akun pengguna lain, atau menyalahgunakan fitur aplikasi.\n\n"
							+ "3. Aturan Komunitas & Konten\n"
							+ "Saat berinteraksi di fitur komentar, obrolan langsung, atau unggahan komunitas, Anda dilarang mengirim konten yang mengandung ujaran kebencian, pelecehan, spam, tautan berbahaya, atau materi yang melanggar hukum yang berlaku. Kami berhak menghapus konten atau membatasi akun yang melanggar.\n\n"
							+ "4. Ketersediaan Layanan\n"
							+ "Dongflix berupaya menjaga kestabilan dan ketersediaan layanan, namun kami tidak menjamin layanan selalu bebas dari gangguan teknis, pemeliharaan terjadwal, atau perubahan ketersediaan konten sewaktu-waktu.\n\n"
							+ "5. Pembatasan Tanggung Jawab\n"
							+ "Aplikasi disediakan sebagaimana adanya. Dongflix tidak bertanggung jawab atas kerugian tidak langsung akibat gangguan jaringan, perangkat pengguna, atau tautan eksternal yang diakses melalui aplikasi.\n\n"
							+ "6. Pembaruan Ketentuan\n"
							+ "Syarat & Ketentuan dapat diperbarui sewaktu-waktu tanpa pemberitahuan terpisah. Dengan terus menggunakan aplikasi setelah perubahan diberlakukan, Anda dianggap menyetujui ketentuan terbaru. Hubungi " + SUPPORT_EMAIL + " jika membutuhkan bantuan."
					);
				}
			}
		));

		aboutCard.addView(buildRowDivider(d));

		aboutCard.addView(buildRowItem(
			icContact,
			"Hubungi Kami",
			SUPPORT_EMAIL,
			"Email",
			Color.parseColor("#38BDF8"),
			Color.parseColor("#38BDF8"),
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					openSupportEmail();
				}
			}
		));

		aboutCard.addView(buildRowDivider(d));

		aboutCard.addView(buildStaticInfoRow(
			icVersion,
			"Versi Aplikasi",
			getFormattedAppVersion(),
			Color.WHITE,
			d
		));

		body.addView(aboutCard);

		// Tombol Keluar terpisah di paling bawah tanpa label sesi akun
		int icLogout = R.drawable.ic_set_logout;
		LinearLayout logoutBtn = new LinearLayout(this);
		logoutBtn.setOrientation(LinearLayout.HORIZONTAL);
		logoutBtn.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams outLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (48 * d)
		);
		outLp.topMargin = (int) (20 * d);
		logoutBtn.setLayoutParams(outLp);
		GradientDrawable outBg = new GradientDrawable();
		outBg.setColor(Color.parseColor("#26EF4444"));
		outBg.setCornerRadius(14 * d);
		logoutBtn.setBackground(outBg);

		ImageView ivLogout = new ImageView(this);
		LinearLayout.LayoutParams ivOutLp = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
		ivOutLp.rightMargin = (int) (8 * d);
		ivLogout.setLayoutParams(ivOutLp);
		ivLogout.setImageResource(icLogout);
		ivLogout.setColorFilter(Color.parseColor("#FF4D4D"), PorterDuff.Mode.SRC_IN);
		logoutBtn.addView(ivLogout);

		TextView tvLogout = new TextView(this);
		tvLogout.setText("Keluar");
		tvLogout.setTextColor(Color.parseColor("#FF4D4D"));
		tvLogout.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvLogout.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		logoutBtn.addView(tvLogout);

		logoutBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				FirebaseAuth.getInstance().signOut();
				Intent loginIntent = new Intent(SettingsActivity.this, LoginActivity.class);
				loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
				startActivity(loginIntent);
				finish();
			}
		});
		body.addView(logoutBtn);

		scroll.addView(body);
		pageRoot.addView(scroll);
		setContentView(pageRoot);
		updateBottomPaddingForMiniPlayer();
		refreshSummaryTexts();
		refreshPreferencesTexts();
	}

	private void showAccountDetailBottomSheet() {
		float d = getResources().getDisplayMetrics().density;
		final Dialog sheet = new Dialog(this);
		sheet.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (20 * d), (int) (12 * d), (int) (20 * d), (int) (22 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#12141A"));
		float r = 24 * d;
		bg.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		root.setBackground(bg);

		// Handle bar bottom sheet
		View handle = new View(this);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (4 * d));
		hLp.gravity = Gravity.CENTER_HORIZONTAL;
		hLp.bottomMargin = (int) (14 * d);
		handle.setLayoutParams(hLp);
		GradientDrawable hBg = new GradientDrawable();
		hBg.setColor(Color.parseColor("#334155"));
		hBg.setCornerRadius(100f);
		handle.setBackground(hBg);
		root.addView(handle);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Detail Akun");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		tLp.bottomMargin = (int) (14 * d);
		tvTitle.setLayoutParams(tLp);
		root.addView(tvTitle);

		// Avatar + ringkasan
		LinearLayout topInfo = new LinearLayout(this);
		topInfo.setOrientation(LinearLayout.HORIZONTAL);
		topInfo.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams tiLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		tiLp.bottomMargin = (int) (14 * d);
		topInfo.setLayoutParams(tiLp);

		AvatarDecorationView avView = new AvatarDecorationView(this, 56, false);
		LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		avLp.rightMargin = (int) (12 * d);
		avView.setLayoutParams(avLp);
		avView.bind(photoUrl, displayName, avatarFrame);

		LinearLayout nameCol = new LinearLayout(this);
		nameCol.setOrientation(LinearLayout.VERTICAL);
		nameCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvNameBig = new TextView(this);
		tvNameBig.setText(TextUtils.isEmpty(displayName) ? "R Z" : displayName);
		tvNameBig.setTextColor(Color.WHITE);
		tvNameBig.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvNameBig.setTypeface(getOutfitTypeface(), Typeface.NORMAL);

		TextView tvUserSub = new TextView(this);
		tvUserSub.setText("@" + (TextUtils.isEmpty(username) ? "rulsz" : username));
		tvUserSub.setTextColor(Color.parseColor("#38BDF8"));
		tvUserSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvUserSub.setTypeface(getOutfitTypeface(), Typeface.NORMAL);

		nameCol.addView(tvNameBig);
		nameCol.addView(tvUserSub);

		topInfo.addView(avView);
		topInfo.addView(nameCol);
		root.addView(topInfo);

		// Kartu rincian field akun
		LinearLayout detailCard = new LinearLayout(this);
		detailCard.setOrientation(LinearLayout.VERTICAL);
		GradientDrawable dcBg = new GradientDrawable();
		dcBg.setColor(Color.parseColor("#111318"));
		dcBg.setCornerRadius(16 * d);
		dcBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		detailCard.setBackground(dcBg);

		detailCard.addView(buildSheetInfoRow("Email", TextUtils.isEmpty(userEmail) ? "-" : userEmail, "Salin", d, new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (!TextUtils.isEmpty(userEmail)) {
					ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
					if (cm != null) {
						cm.setPrimaryClip(ClipData.newPlainText("Email", userEmail));
						DongflixToast.show(SettingsActivity.this, "Email disalin");
					}
				}
			}
		}));
		detailCard.addView(buildRowDivider(d));
		detailCard.addView(buildSheetInfoRow("Username", "@" + (TextUtils.isEmpty(username) ? "rulsz" : username), null, d, null));
		detailCard.addView(buildRowDivider(d));
		detailCard.addView(buildSheetInfoRow("Nama Tampilan", TextUtils.isEmpty(displayName) ? "-" : displayName, null, d, null));

		root.addView(detailCard);

		// Tombol Hapus Akun
		TextView btnDelete = new TextView(this);
		btnDelete.setText("Hapus Akun");
		btnDelete.setTextColor(Color.parseColor("#F87171"));
		btnDelete.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnDelete.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnDelete.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (46 * d)
		);
		delLp.topMargin = (int) (10 * d);
		btnDelete.setLayoutParams(delLp);
		GradientDrawable delBg = new GradientDrawable();
		delBg.setColor(Color.parseColor("#111318"));
		delBg.setCornerRadius(14 * d);
		delBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#44F87171"));
		btnDelete.setBackground(delBg);
		btnDelete.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				sheet.dismiss();
				showDeleteAccountConfirmation();
			}
		});
		root.addView(btnDelete);

		sheet.setContentView(root);
		Window win = sheet.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			win.setFormat(PixelFormat.TRANSLUCENT);
			win.setGravity(Gravity.BOTTOM);
			win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
			win.setDimAmount(0.7f);
		}
		sheet.show();
	}

	private LinearLayout buildSheetInfoRow(
		String label,
		String val,
		@Nullable String pill,
		float d,
		@Nullable View.OnClickListener listener
	) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
		row.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		if (listener != null) row.setOnClickListener(listener);

		TextView tvL = new TextView(this);
		tvL.setText(label);
		tvL.setTextColor(Color.parseColor("#94A3B8"));
		tvL.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvL.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvL.setLayoutParams(new LinearLayout.LayoutParams((int) (102 * d), ViewGroup.LayoutParams.WRAP_CONTENT));

		TextView tvV = new TextView(this);
		tvV.setText(val);
		tvV.setTextColor(Color.WHITE);
		tvV.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvV.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvV.setMaxLines(3);
		tvV.setEllipsize(TextUtils.TruncateAt.END);
		LinearLayout.LayoutParams vLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		vLp.rightMargin = (int) (8 * d);
		tvV.setLayoutParams(vLp);

		row.addView(tvL);
		row.addView(tvV);

		if (!TextUtils.isEmpty(pill)) {
			TextView p = new TextView(this);
			p.setText(pill);
			p.setTextColor(Color.parseColor("#38BDF8"));
			p.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
			p.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			p.setPadding((int) (10 * d), (int) (3 * d), (int) (10 * d), (int) (3 * d));
			GradientDrawable pBg = new GradientDrawable();
			pBg.setColor(Color.parseColor("#181C26"));
			pBg.setCornerRadius(100f);
			pBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
			p.setBackground(pBg);
			row.addView(p);
		}
		return row;
	}

	private void showDeleteAccountConfirmation() {
		float d = getResources().getDisplayMetrics().density;
		final Dialog dialog = new Dialog(this);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding((int) (20 * d), (int) (20 * d), (int) (20 * d), (int) (18 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#12141A"));
		bg.setCornerRadius(20 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		card.setBackground(bg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Hapus Akun?");
		tvTitle.setTextColor(Color.parseColor("#F87171"));
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		card.addView(tvTitle);

		TextView tvMsg = new TextView(this);
		tvMsg.setText("Tindakan ini akan menghapus data profil dan akun Anda secara permanen dan tidak dapat dibatalkan.");
		tvMsg.setTextColor(Color.parseColor("#CBD5E1"));
		tvMsg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvMsg.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvMsg.setLineSpacing(3 * d, 1.15f);
		LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		mLp.topMargin = (int) (10 * d);
		mLp.bottomMargin = (int) (18 * d);
		tvMsg.setLayoutParams(mLp);
		card.addView(tvMsg);

		LinearLayout btnRow = new LinearLayout(this);
		btnRow.setOrientation(LinearLayout.HORIZONTAL);
		btnRow.setGravity(Gravity.END);

		TextView btnCancel = new TextView(this);
		btnCancel.setText("Batal");
		btnCancel.setTextColor(Color.parseColor("#94A3B8"));
		btnCancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnCancel.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnCancel.setPadding((int) (16 * d), (int) (9 * d), (int) (16 * d), (int) (9 * d));
		btnCancel.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				dialog.dismiss();
			}
		});

		TextView btnConfirm = new TextView(this);
		btnConfirm.setText("Hapus");
		btnConfirm.setTextColor(Color.WHITE);
		btnConfirm.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnConfirm.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnConfirm.setPadding((int) (18 * d), (int) (9 * d), (int) (18 * d), (int) (9 * d));
		LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		cLp.leftMargin = (int) (8 * d);
		btnConfirm.setLayoutParams(cLp);
		GradientDrawable cBg = new GradientDrawable();
		cBg.setColor(Color.parseColor("#DC2626"));
		cBg.setCornerRadius(100f);
		btnConfirm.setBackground(cBg);
		btnConfirm.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				dialog.dismiss();
				executeDeleteAccount();
			}
		});

		btnRow.addView(btnCancel);
		btnRow.addView(btnConfirm);
		card.addView(btnRow);

		dialog.setContentView(card);
		Window win = dialog.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			int screenW = getResources().getDisplayMetrics().widthPixels;
			win.setLayout(Math.min((int) (345 * d), screenW - (int) (32 * d)), ViewGroup.LayoutParams.WRAP_CONTENT);
		}
		dialog.show();
	}

	private void executeDeleteAccount() {
		DongflixToast.show(this, "Menghapus akun...");
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user != null && !TextUtils.isEmpty(user.getEmail())) {
			String key = user.getEmail().trim().toLowerCase(Locale.US).replace(".", ",");
			FirebaseDatabase.getInstance(FIREBASE_DB_URL)
				.getReference("users")
				.child(key)
				.removeValue();
		}
		if (user != null) {
			user.delete().addOnCompleteListener(new OnCompleteListener<Void>() {
				@Override
				public void onComplete(@NonNull Task<Void> task) {
					if (isFinishing() || isDestroyed()) return;
					FirebaseAuth.getInstance().signOut();
					if (task.isSuccessful()) {
						DongflixToast.show(SettingsActivity.this, "Akun berhasil dihapus");
					} else {
						DongflixToast.show(SettingsActivity.this, "Data dihapus. Silakan masuk ulang jika perlu re-auth.");
					}
					Intent loginIntent = new Intent(SettingsActivity.this, LoginActivity.class);
					loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
					startActivity(loginIntent);
					finish();
				}
			});
		} else {
			Intent loginIntent = new Intent(this, LoginActivity.class);
			loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
			startActivity(loginIntent);
			finish();
		}
	}

	private interface OptionSelectedCallback {
		void onSelected(String chosen);
	}

	private void openOptionPickerDialog(
		String title,
		final String[] options,
		String currentSelected,
		final OptionSelectedCallback callback
	) {
		float d = getResources().getDisplayMetrics().density;
		final Dialog dialog = new Dialog(this);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (20 * d), (int) (20 * d), (int) (20 * d), (int) (18 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#12141A"));
		bg.setCornerRadius(20 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		root.setBackground(bg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText(title);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		tLp.bottomMargin = (int) (14 * d);
		tvTitle.setLayoutParams(tLp);
		root.addView(tvTitle);

		for (final String opt : options) {
			boolean isSelected = opt.equalsIgnoreCase(currentSelected);
			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			row.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
			LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rLp.bottomMargin = (int) (8 * d);
			row.setLayoutParams(rLp);

			GradientDrawable rBg = new GradientDrawable();
			rBg.setColor(isSelected ? Color.parseColor("#0C2438") : Color.parseColor("#181C26"));
			rBg.setCornerRadius(12 * d);
			rBg.setStroke(
				Math.max(1, (int) (1 * d)),
				isSelected ? Color.parseColor("#38BDF8") : Color.parseColor("#12FFFFFF")
			);
			row.setBackground(rBg);

			TextView tvOpt = new TextView(this);
			tvOpt.setText(opt);
			tvOpt.setTextColor(Color.WHITE);
			tvOpt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			tvOpt.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvOpt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			TextView tvBadge = new TextView(this);
			tvBadge.setText(isSelected ? "Aktif" : "Pilih");
			tvBadge.setTextColor(isSelected ? Color.parseColor("#38BDF8") : Color.parseColor("#94A3B8"));
			tvBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			tvBadge.setTypeface(getOutfitTypeface(), Typeface.NORMAL);

			row.addView(tvOpt);
			row.addView(tvBadge);
			row.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					dialog.dismiss();
					if (callback != null) callback.onSelected(opt);
				}
			});
			root.addView(row);
		}

		LinearLayout btnRow = new LinearLayout(this);
		btnRow.setOrientation(LinearLayout.HORIZONTAL);
		btnRow.setGravity(Gravity.END);
		LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		bLp.topMargin = (int) (8 * d);
		btnRow.setLayoutParams(bLp);

		TextView btnClose = new TextView(this);
		btnClose.setText("Tutup");
		btnClose.setTextColor(Color.WHITE);
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnClose.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnClose.setGravity(Gravity.CENTER);
		btnClose.setPadding((int) (18 * d), (int) (9 * d), (int) (18 * d), (int) (9 * d));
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
		btnRow.addView(btnClose);
		root.addView(btnRow);

		dialog.setContentView(root);
		Window win = dialog.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			win.setFormat(PixelFormat.TRANSLUCENT);
			int screenW = getResources().getDisplayMetrics().widthPixels;
			win.setLayout(Math.min((int) (345 * d), screenW - (int) (32 * d)), ViewGroup.LayoutParams.WRAP_CONTENT);
		}
		dialog.show();
	}

	private TextView buildSectionLabel(String title, float d, int topMarginDp) {
		TextView tv = new TextView(this);
		tv.setText(title);
		tv.setTextColor(Color.parseColor("#94A3B8"));
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tv.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.topMargin = (int) (topMarginDp * d);
		lp.bottomMargin = (int) (8 * d);
		lp.leftMargin = (int) (4 * d);
		tv.setLayoutParams(lp);
		return tv;
	}

	private FrameLayout buildIconBadge(int iconRes, int tintColor, float d) {
		FrameLayout badge = new FrameLayout(this);
		int sz = (int) (36 * d);
		LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(sz, sz);
		bLp.rightMargin = (int) (14 * d);
		badge.setLayoutParams(bLp);
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#1D2230"));
		bg.setCornerRadius(11 * d);
		badge.setBackground(bg);
		ImageView icon = new ImageView(this);
		int icSz = (int) (18 * d);
		icon.setLayoutParams(new FrameLayout.LayoutParams(icSz, icSz, Gravity.CENTER));
		icon.setImageResource(iconRes);
		icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
		icon.setColorFilter(tintColor, PorterDuff.Mode.SRC_IN);
		badge.addView(icon);
		return badge;
	}

	private void applyRowRipple(View row) {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			ColorStateList ripple = ColorStateList.valueOf(Color.parseColor("#1EFFFFFF"));
			GradientDrawable mask = new GradientDrawable();
			mask.setColor(Color.WHITE);
			mask.setCornerRadius(14f * getResources().getDisplayMetrics().density);
			row.setBackground(new android.graphics.drawable.RippleDrawable(ripple, null, mask));
		}
	}

	private LinearLayout createSectionCard(float d) {
		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#141720"));
		bg.setCornerRadius(20 * d);
		card.setBackground(bg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			card.setClipToOutline(true);
		}
		return card;
	}

	private View buildRowDivider(float d) {
		View div = new View(this);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d))
		);
		lp.leftMargin = (int) (66 * d);
		lp.rightMargin = (int) (16 * d);
		div.setLayoutParams(lp);
		div.setBackgroundColor(Color.parseColor("#0DFFFFFF"));
		return div;
	}

	private void openExternalUrl(String url) {
		try {
			Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
			startActivity(intent);
		} catch (Exception e) {
			DongflixToast.show(this, "Tidak dapat membuka tautan");
		}
	}

	private LinearLayout buildSwitchRowItem(
		int iconRes,
		String title,
		String subtitle,
		boolean checked,
		float d,
		final CompoundButton.OnCheckedChangeListener listener
	) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (16 * d), (int) (13 * d), (int) (16 * d), (int) (13 * d));
		row.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		applyRowRipple(row);

		FrameLayout iconBadge = buildIconBadge(iconRes, Color.WHITE, d);

		LinearLayout col = new LinearLayout(this);
		col.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		colLp.rightMargin = (int) (8 * d);
		col.setLayoutParams(colLp);

		TextView tvTitle = new TextView(this);
		tvTitle.setText(title);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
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

		final SwitchCompat sw = new SwitchCompat(this);
		sw.setChecked(checked);
		int accent = ThemeAccentHelper.getPrimaryColor(this);
		int[][] states = new int[][]{
			new int[]{android.R.attr.state_checked},
			new int[]{}
		};
		sw.setThumbTintList(new ColorStateList(states, new int[]{Color.WHITE, Color.parseColor("#94A3B8")}));
		sw.setTrackTintList(new ColorStateList(states, new int[]{accent, Color.parseColor("#2A303E")}));
		sw.setOnCheckedChangeListener(listener);

		row.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				sw.toggle();
			}
		});

		row.addView(iconBadge);
		row.addView(col);
		row.addView(sw);
		return row;
	}

	private LinearLayout buildValueRowItem(
		int iconRes,
		String title,
		String subtitle,
		TextView valueView,
		float d,
		View.OnClickListener listener
	) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (16 * d), (int) (13 * d), (int) (16 * d), (int) (13 * d));
		row.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		applyRowRipple(row);
		row.setOnClickListener(listener);

		FrameLayout iconBadge = buildIconBadge(iconRes, Color.WHITE, d);

		LinearLayout col = new LinearLayout(this);
		col.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		colLp.rightMargin = (int) (8 * d);
		col.setLayoutParams(colLp);

		TextView tvTitle = new TextView(this);
		tvTitle.setText(title);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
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

		valueView.setTextColor(Color.parseColor("#94A3B8"));
		valueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		valueView.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		valueView.setPadding(0, 0, 0, 0);
		valueView.setBackground(null);
		LinearLayout.LayoutParams vLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		vLp.rightMargin = (int) (8 * d);
		valueView.setLayoutParams(vLp);

		ImageView chev = new ImageView(this);
		chev.setLayoutParams(new LinearLayout.LayoutParams((int) (15 * d), (int) (15 * d)));
		chev.setImageResource(R.drawable.ic_chevron_right);
		chev.setColorFilter(Color.parseColor("#64748B"), PorterDuff.Mode.SRC_IN);

		row.addView(iconBadge);
		row.addView(col);
		row.addView(valueView);
		row.addView(chev);
		return row;
	}

	private LinearLayout buildRowItem(
		int iconRes,
		String title,
		String subtitle,
		String pillLabel,
		int accentColor,
		int pillTextColor,
		float d,
		View.OnClickListener listener
	) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (16 * d), (int) (13 * d), (int) (16 * d), (int) (13 * d));
		row.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		applyRowRipple(row);
		row.setOnClickListener(listener);

		FrameLayout iconBadge = buildIconBadge(iconRes, accentColor, d);

		LinearLayout col = new LinearLayout(this);
		col.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		colLp.rightMargin = (int) (8 * d);
		col.setLayoutParams(colLp);

		TextView tvTitle = new TextView(this);
		tvTitle.setText(title);
		tvTitle.setTextColor(accentColor);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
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

		row.addView(iconBadge);
		row.addView(col);

		if (!TextUtils.isEmpty(pillLabel)) {
			TextView pill = new TextView(this);
			pill.setText(pillLabel);
			pill.setTextColor(pillTextColor);
			pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			pill.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			pill.setPadding((int) (11 * d), (int) (5 * d), (int) (11 * d), (int) (5 * d));
			GradientDrawable pillBg = new GradientDrawable();
			pillBg.setColor(Color.parseColor("#1D2332"));
			pillBg.setCornerRadius(100f);
			pill.setBackground(pillBg);
			row.addView(pill);
		} else {
			ImageView chev = new ImageView(this);
			chev.setLayoutParams(new LinearLayout.LayoutParams((int) (15 * d), (int) (15 * d)));
			chev.setImageResource(R.drawable.ic_chevron_right);
			chev.setColorFilter(Color.parseColor("#64748B"), PorterDuff.Mode.SRC_IN);
			row.addView(chev);
		}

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
		row.setPadding((int) (16 * d), (int) (13 * d), (int) (16 * d), (int) (13 * d));
		row.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		FrameLayout iconBadge = buildIconBadge(iconRes, accentColor, d);

		TextView tvTitle = new TextView(this);
		tvTitle.setText(title);
		tvTitle.setTextColor(accentColor);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvVal = new TextView(this);
		tvVal.setText(valueText);
		tvVal.setTextColor(Color.parseColor("#94A3B8"));
		tvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvVal.setTypeface(getOutfitTypeface(), Typeface.NORMAL);

		row.addView(iconBadge);
		row.addView(tvTitle);
		row.addView(tvVal);
		return row;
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
		root.setPadding((int) (20 * d), (int) (20 * d), (int) (20 * d), (int) (18 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#12141A"));
		bg.setCornerRadius(20 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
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

		LinearLayout btnRow = new LinearLayout(this);
		btnRow.setOrientation(LinearLayout.HORIZONTAL);
		btnRow.setGravity(Gravity.END);
		LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		rowLp.topMargin = (int) (16 * d);
		btnRow.setLayoutParams(rowLp);

		TextView btnClose = new TextView(this);
		btnClose.setText("Tutup");
		btnClose.setTextColor(Color.WHITE);
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnClose.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnClose.setGravity(Gravity.CENTER);
		btnClose.setPadding((int) (18 * d), (int) (9 * d), (int) (18 * d), (int) (9 * d));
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
		btnRow.addView(btnClose);
		root.addView(btnRow);

		dialog.setContentView(root);
		Window win = dialog.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			win.setFormat(PixelFormat.TRANSLUCENT);
			int screenW = getResources().getDisplayMetrics().widthPixels;
			win.setLayout(Math.min((int) (350 * d), screenW - (int) (32 * d)), ViewGroup.LayoutParams.WRAP_CONTENT);
		}
		dialog.show();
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

	private void showThemePickerSheet() {
		final String[] options = {"Biru", "Ungu", "Hijau", "Merah", "Emas", "Pink"};
		final String cur = getSavedTheme();
		showSettingsPickerSheet("Pilih Warna Utama", options, cur, new OnOptionPickListener() {
			@Override
			public void onPick(String selected) {
				getPrefs().edit().putString(KEY_THEME, selected).apply();
				refreshPreferencesTexts();
				DongflixToast.show(SettingsActivity.this, "Tema diubah ke " + selected);
			}
		});
	}

	private void showDefaultQualityPickerSheet() {
		final String[] options = {"Otomatis", "1080p", "720p", "480p", "360p"};
		final String cur = getSavedDefaultQuality();
		showSettingsPickerSheet("Kualitas Default (DF Server)", options, cur, new OnOptionPickListener() {
			@Override
			public void onPick(String selected) {
				getPrefs().edit().putString(KEY_DEFAULT_QUALITY, selected).apply();
				refreshPreferencesTexts();
				DongflixToast.show(SettingsActivity.this, "Kualitas default DF Server: " + selected);
			}
		});
	}

	private interface OnOptionPickListener {
		void onPick(String selected);
	}

	private void showSettingsPickerSheet(String title, final String[] options, String activeOption, final OnOptionPickListener listener) {
		float d = getResources().getDisplayMetrics().density;
		final Dialog sheet = new Dialog(this);
		sheet.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (20 * d), (int) (16 * d), (int) (20 * d), (int) (22 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#12141A"));
		float r = 24 * d;
		bg.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
		root.setBackground(bg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText(title);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvTitle.setPadding(0, 0, 0, (int) (12 * d));
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		root.addView(tvTitle);

		int accent = ThemeAccentHelper.getPrimaryColor(this);
		for (final String opt : options) {
			boolean isSel = opt.equalsIgnoreCase(activeOption);
			TextView tvOpt = new TextView(this);
			tvOpt.setText(isSel ? (opt + "  ✓") : opt);
			tvOpt.setTextColor(isSel ? Color.WHITE : Color.parseColor("#CBD5E1"));
			tvOpt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			tvOpt.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvOpt.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
			GradientDrawable optBg = new GradientDrawable();
			optBg.setCornerRadius(14 * d);
			optBg.setColor(isSel ? Color.argb(45, Color.red(accent), Color.green(accent), Color.blue(accent)) : Color.parseColor("#181C26"));
			if (isSel) optBg.setStroke(Math.max(1, (int) (1 * d)), accent);
			tvOpt.setBackground(optBg);
			LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			lp.bottomMargin = (int) (8 * d);
			tvOpt.setLayoutParams(lp);
			tvOpt.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					sheet.dismiss();
					listener.onPick(opt);
				}
			});
			root.addView(tvOpt);
		}

		sheet.setContentView(root);
		Window win = sheet.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			win.setGravity(Gravity.BOTTOM);
		}
		sheet.show();
	}

	private String getSavedAppIconKey() {
		return getPrefs().getString(KEY_APP_ICON, "default");
	}

	private String getSavedAppIconLabel() {
		String key = getSavedAppIconKey();
		for (int i = 0; i < APP_ICON_KEYS.length; i++) {
			if (APP_ICON_KEYS[i].equals(key)) return APP_ICON_LABELS[i];
		}
		return APP_ICON_LABELS[0];
	}

	private void applyAppIconAlias(String targetKey) {
		PackageManager pm = getPackageManager();
		String pkg = getPackageName();
		for (int i = 0; i < APP_ICON_KEYS.length; i++) {
			boolean enable = APP_ICON_KEYS[i].equals(targetKey);
			ComponentName cn = new ComponentName(pkg, pkg + APP_ICON_ALIASES[i]);
			int newState = enable
				? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
				: PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
			pm.setComponentEnabledSetting(cn, newState, PackageManager.DONT_KILL_APP);
		}
		getPrefs().edit().putString(KEY_APP_ICON, targetKey).apply();
	}

	private void showAppIconPickerSheet() {
		float d = getResources().getDisplayMetrics().density;
		final Dialog sheet = new Dialog(this);
		sheet.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (20 * d), (int) (16 * d), (int) (20 * d), (int) (22 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#12141A"));
		float r = 24 * d;
		bg.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
		root.setBackground(bg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Pilih Ikon Aplikasi");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		root.addView(tvTitle);

		final boolean hasFullAccess = isDonaturUser || isAdminUser;

		TextView tvSub = new TextView(this);
		tvSub.setText(hasFullAccess
			? "Pilih ikon yang ingin ditampilkan di layar utama."
			: "Beberapa ikon gratis tersedia. Ikon bertanda gembok khusus Donatur.");
		tvSub.setTextColor(Color.parseColor("#94A3B8"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvSub.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvSub.setPadding(0, (int) (4 * d), 0, (int) (12 * d));
		root.addView(tvSub);

		ScrollView scroll = new ScrollView(this);
		scroll.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (380 * d)
		));
		scroll.setVerticalScrollBarEnabled(false);

		LinearLayout list = new LinearLayout(this);
		list.setOrientation(LinearLayout.VERTICAL);
		scroll.addView(list);
		root.addView(scroll);

		final String curKey = getSavedAppIconKey();
		int accent = ThemeAccentHelper.getPrimaryColor(this);

		for (int i = 0; i < APP_ICON_KEYS.length; i++) {
			final String key = APP_ICON_KEYS[i];
			final String label = APP_ICON_LABELS[i];
			final int drawableRes = APP_ICON_DRAWABLES[i];
			final boolean donorOnly = APP_ICON_DONOR_ONLY[i];
			final boolean isLocked = donorOnly && !hasFullAccess;
			final boolean isSel = key.equals(curKey);

			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			row.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
			GradientDrawable rowBg = new GradientDrawable();
			rowBg.setCornerRadius(14 * d);
			rowBg.setColor(isSel ? Color.argb(45, Color.red(accent), Color.green(accent), Color.blue(accent)) : Color.parseColor("#181C26"));
			if (isSel) rowBg.setStroke(Math.max(1, (int) (1 * d)), accent);
			row.setBackground(rowBg);
			LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rowLp.bottomMargin = (int) (8 * d);
			row.setLayoutParams(rowLp);

			ImageView ivIcon = new ImageView(this);
			int iconSize = (int) (42 * d);
			LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(iconSize, iconSize);
			ivLp.rightMargin = (int) (12 * d);
			ivIcon.setLayoutParams(ivLp);
			ivIcon.setScaleType(ImageView.ScaleType.CENTER_CROP);
			GradientDrawable clipBg = new GradientDrawable();
			clipBg.setCornerRadius(10 * d);
			clipBg.setColor(Color.parseColor("#0B0C10"));
			ivIcon.setBackground(clipBg);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				ivIcon.setClipToOutline(true);
			}
			ivIcon.setImageResource(drawableRes);
			row.addView(ivIcon);

			TextView tvName = new TextView(this);
			tvName.setText(label);
			tvName.setTextColor(isSel ? Color.WHITE : Color.parseColor("#CBD5E1"));
			tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			tvName.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			row.addView(tvName);

			if (isSel) {
				TextView tvActive = new TextView(this);
				tvActive.setText("✓");
				tvActive.setTextColor(accent);
				tvActive.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
				row.addView(tvActive);
			} else if (isLocked) {
				ImageView ivLock = new ImageView(this);
				ivLock.setImageResource(android.R.drawable.ic_lock_lock);
				ivLock.setColorFilter(Color.parseColor("#94A3B8"));
				ivLock.setLayoutParams(new LinearLayout.LayoutParams((int) (16 * d), (int) (16 * d)));
				row.addView(ivLock);
			}

			row.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (isLocked) {
						DongflixToast.show(SettingsActivity.this, "Ikon ini khusus Donatur");
						return;
					}
					if (!key.equals(getSavedAppIconKey())) {
						applyAppIconAlias(key);
						refreshPreferencesTexts();
						DongflixToast.show(SettingsActivity.this, "Ikon aplikasi diubah ke " + label);
					}
					sheet.dismiss();
				}
			});
			list.addView(row);
		}

		sheet.setContentView(root);
		Window win = sheet.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			win.setGravity(Gravity.BOTTOM);
		}
		sheet.show();
	}

	private long dirSize(java.io.File dir) {
		if (dir == null || !dir.exists()) return 0L;
		if (!dir.isDirectory()) return dir.length();
		long sum = 0L;
		java.io.File[] files = dir.listFiles();
		if (files != null) {
			for (java.io.File f : files) sum += dirSize(f);
		}
		return sum;
	}

	private void deleteDirContents(java.io.File dir) {
		if (dir == null || !dir.exists() || !dir.isDirectory()) return;
		java.io.File[] files = dir.listFiles();
		if (files != null) {
			for (java.io.File f : files) {
				if (f.isDirectory()) deleteDirContents(f);
				try { f.delete(); } catch (Exception ignored) {}
			}
		}
	}

	private String formatTotalCacheSize() {
		long bytes = dirSize(getCacheDir()) + dirSize(getExternalCacheDir());
		if (bytes < 1024L) return bytes + " B";
		if (bytes < 1024L * 1024L) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
		return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
	}

	private void clearAppCache() {
		deleteDirContents(getCacheDir());
		deleteDirContents(getExternalCacheDir());
	}

	private void refreshPreferencesTexts() {
		if (tvThemeValue != null) {
			tvThemeValue.setText(getSavedTheme());
		}
		if (tvAppIconValue != null) {
			tvAppIconValue.setText(getSavedAppIconLabel());
		}
		if (tvQualityValue != null) {
			tvQualityValue.setText(getSavedDefaultQuality());
		}
	}

	private void refreshAdminSectionVisibility() {
		int vis = isAdminUser ? View.VISIBLE : View.GONE;
		if (adminSectionLabel != null) adminSectionLabel.setVisibility(vis);
		if (adminSectionCard != null) adminSectionCard.setVisibility(vis);
	}

	private void loadAdminSettingsFromFirebase() {
		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("settings")
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot snapshot) {
					if (isFinishing() || isDestroyed()) return;
					Object mVal = snapshot.child("maintenance").getValue();
					boolean enabled = Boolean.TRUE.equals(mVal)
						|| (mVal instanceof String && "true".equalsIgnoreCase(((String) mVal).trim()));
					if (swAdminMaintenance != null) {
						suppressMaintenanceToggle = true;
						swAdminMaintenance.setChecked(enabled);
						suppressMaintenanceToggle = false;
					}
					Object apkObj = snapshot.child("apk_url").getValue();
					currentAdminApkUrl = apkObj != null ? apkObj.toString().trim() : "";
					if (tvAdminApkUrlValue != null) {
						tvAdminApkUrlValue.setText(currentAdminApkUrl.isEmpty() ? "Belum diatur" : currentAdminApkUrl);
					}
				}

				@Override
				public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private void saveAdminMaintenanceToFirebase(final boolean enabled) {
		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("settings")
			.child("maintenance")
			.setValue(enabled)
			.addOnCompleteListener(new OnCompleteListener<Void>() {
				@Override
				public void onComplete(@NonNull Task<Void> task) {
					if (isFinishing() || isDestroyed()) return;
					if (task.isSuccessful()) {
						DongflixToast.show(SettingsActivity.this,
							enabled ? "Mode maintenance diaktifkan" : "Mode maintenance dinonaktifkan");
					} else {
						DongflixToast.show(SettingsActivity.this, "Gagal menyimpan status maintenance");
					}
				}
			});
	}

	private EditText buildAdminInputField(String hint, String initialText, int maxLines, float d) {
		EditText et = new EditText(this);
		et.setHint(hint);
		et.setHintTextColor(Color.parseColor("#64748B"));
		et.setTextColor(Color.WHITE);
		et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		et.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		et.setText(initialText != null ? initialText : "");
		et.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
		if (maxLines <= 1) {
			et.setSingleLine(true);
		} else {
			et.setSingleLine(false);
			et.setMinLines(2);
			et.setMaxLines(maxLines);
			et.setGravity(Gravity.TOP | Gravity.START);
		}
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#181B22"));
		bg.setCornerRadius(10 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1FFFFFFF"));
		et.setBackground(bg);
		return et;
	}

	private TextView buildAdminLabel(String text, float d) {
		TextView tv = new TextView(this);
		tv.setText(text);
		tv.setTextColor(Color.parseColor("#CBD5E1"));
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tv.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.topMargin = (int) (12 * d);
		lp.bottomMargin = (int) (6 * d);
		tv.setLayoutParams(lp);
		return tv;
	}

	private void showEditApkLinkDialog() {
		float d = getResources().getDisplayMetrics().density;
		final Dialog dialog = new Dialog(this);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (20 * d), (int) (20 * d), (int) (20 * d), (int) (18 * d));
		GradientDrawable rootBg = new GradientDrawable();
		rootBg.setColor(Color.parseColor("#12141A"));
		rootBg.setCornerRadius(16 * d);
		rootBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1AFFFFFF"));
		root.setBackground(rootBg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Link APK / Update");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
		tvTitle.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		root.addView(tvTitle);

		TextView tvHint = new TextView(this);
		tvHint.setText("Isi tautan langsung APK (.apk) atau URL update JSON. Kosongkan untuk kembali ke bawaan.");
		tvHint.setTextColor(Color.parseColor("#94A3B8"));
		tvHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		hLp.topMargin = (int) (6 * d);
		hLp.bottomMargin = (int) (12 * d);
		tvHint.setLayoutParams(hLp);
		root.addView(tvHint);

		final EditText etUrl = buildAdminInputField("https://.../Dongflix.apk", currentAdminApkUrl, 2, d);
		root.addView(etUrl);

		LinearLayout btnRow = new LinearLayout(this);
		btnRow.setOrientation(LinearLayout.HORIZONTAL);
		LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		brLp.topMargin = (int) (16 * d);
		btnRow.setLayoutParams(brLp);

		TextView btnCancel = new TextView(this);
		btnCancel.setText("Batal");
		btnCancel.setTextColor(Color.parseColor("#CBD5E1"));
		btnCancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnCancel.setGravity(Gravity.CENTER);
		btnCancel.setPadding(0, (int) (11 * d), 0, (int) (11 * d));
		LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		cLp.rightMargin = (int) (8 * d);
		btnCancel.setLayoutParams(cLp);
		GradientDrawable cBg = new GradientDrawable();
		cBg.setColor(Color.parseColor("#1D222D"));
		cBg.setCornerRadius(10 * d);
		btnCancel.setBackground(cBg);
		btnCancel.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { dialog.dismiss(); }
		});

		TextView btnSave = new TextView(this);
		btnSave.setText("Simpan");
		btnSave.setTextColor(Color.WHITE);
		btnSave.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnSave.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		btnSave.setGravity(Gravity.CENTER);
		btnSave.setPadding(0, (int) (11 * d), 0, (int) (11 * d));
		btnSave.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		GradientDrawable sBg = new GradientDrawable();
		sBg.setColor(ThemeAccentHelper.getPrimaryColor(this));
		sBg.setCornerRadius(10 * d);
		btnSave.setBackground(sBg);
		btnSave.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				final String val = etUrl.getText() != null ? etUrl.getText().toString().trim() : "";
				FirebaseDatabase.getInstance(FIREBASE_DB_URL)
					.getReference("settings")
					.child("apk_url")
					.setValue(val)
					.addOnCompleteListener(new OnCompleteListener<Void>() {
						@Override
						public void onComplete(@NonNull Task<Void> task) {
							if (isFinishing() || isDestroyed()) return;
							if (task.isSuccessful()) {
								currentAdminApkUrl = val;
								if (tvAdminApkUrlValue != null) {
									tvAdminApkUrlValue.setText(val.isEmpty() ? "Belum diatur" : val);
								}
								DongflixToast.show(SettingsActivity.this, "Link APK disimpan");
								dialog.dismiss();
							} else {
								DongflixToast.show(SettingsActivity.this, "Gagal menyimpan link APK");
							}
						}
					});
			}
		});

		btnRow.addView(btnCancel);
		btnRow.addView(btnSave);
		root.addView(btnRow);

		dialog.setContentView(root);
		Window win = dialog.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			int screenW = getResources().getDisplayMetrics().widthPixels;
			win.setLayout(Math.min((int) (360 * d), screenW - (int) (32 * d)), ViewGroup.LayoutParams.WRAP_CONTENT);
		}
		dialog.show();
	}

	private void showEditDonghuaManualDialog() {
		final float d = getResources().getDisplayMetrics().density;
		final Dialog dialog = new Dialog(this);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		ScrollView scroll = new ScrollView(this);
		scroll.setVerticalScrollBarEnabled(false);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (20 * d), (int) (20 * d), (int) (20 * d), (int) (18 * d));
		GradientDrawable rootBg = new GradientDrawable();
		rootBg.setColor(Color.parseColor("#12141A"));
		rootBg.setCornerRadius(16 * d);
		rootBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1AFFFFFF"));
		root.setBackground(rootBg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Edit Detail Donghua Manual");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
		tvTitle.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		root.addView(tvTitle);

		root.addView(buildAdminLabel("Slug Donghua", d));
		LinearLayout slugRow = new LinearLayout(this);
		slugRow.setOrientation(LinearLayout.HORIZONTAL);
		slugRow.setGravity(Gravity.CENTER_VERTICAL);

		String initialSlug = DongflixPlayerManager.getInstance().activeSlug;
		final EditText etSlug = buildAdminInputField("contoh: battle-through-the-heavens-season-5", initialSlug, 1, d);
		LinearLayout.LayoutParams slLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		slLp.rightMargin = (int) (8 * d);
		etSlug.setLayoutParams(slLp);

		TextView btnLoadSlug = new TextView(this);
		btnLoadSlug.setText("Muat");
		btnLoadSlug.setTextColor(Color.WHITE);
		btnLoadSlug.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		btnLoadSlug.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
		btnLoadSlug.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (10 * d));
		GradientDrawable loadBg = new GradientDrawable();
		loadBg.setColor(Color.parseColor("#1D222D"));
		loadBg.setCornerRadius(10 * d);
		btnLoadSlug.setBackground(loadBg);
		slugRow.addView(etSlug);
		slugRow.addView(btnLoadSlug);
		root.addView(slugRow);

		root.addView(buildAdminLabel("Judul", d));
		final EditText etJudul = buildAdminInputField("Judul donghua", "", 1, d);
		root.addView(etJudul);

		root.addView(buildAdminLabel("Status", d));
		final EditText etStatus = buildAdminInputField("Ongoing / Completed", "", 1, d);
		root.addView(etStatus);

		root.addView(buildAdminLabel("Sinopsis", d));
		final EditText etSinopsis = buildAdminInputField("Sinopsis donghua", "", 4, d);
		root.addView(etSinopsis);

		root.addView(buildAdminLabel("URL Cover", d));
		final EditText etCover = buildAdminInputField("https://...", "", 1, d);
		root.addView(etCover);

		root.addView(buildAdminLabel("URL Banner", d));
		LinearLayout bannerRow = new LinearLayout(this);
		bannerRow.setOrientation(LinearLayout.HORIZONTAL);
		bannerRow.setGravity(Gravity.CENTER_VERTICAL);

		final EditText etBanner = buildAdminInputField("https://res.cloudinary.com/...", "", 1, d);
		LinearLayout.LayoutParams bnLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		bnLp.rightMargin = (int) (8 * d);
		etBanner.setLayoutParams(bnLp);
		activeBannerUrlInput = etBanner;

		TextView btnUploadBanner = new TextView(this);
		btnUploadBanner.setText("Upload");
		btnUploadBanner.setTextColor(Color.WHITE);
		btnUploadBanner.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		btnUploadBanner.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		btnUploadBanner.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (10 * d));
		GradientDrawable upBg = new GradientDrawable();
		upBg.setColor(ThemeAccentHelper.getPrimaryColor(this));
		upBg.setCornerRadius(10 * d);
		btnUploadBanner.setBackground(upBg);
		activeUploadBannerBtn = btnUploadBanner;

		btnUploadBanner.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
				pick.setType("image/*");
				startActivityForResult(Intent.createChooser(pick, "Pilih gambar banner"), REQ_PICK_DONGHUA_BANNER);
			}
		});
		bannerRow.addView(etBanner);
		bannerRow.addView(btnUploadBanner);
		root.addView(bannerRow);

		final Runnable loadSlugAction = new Runnable() {
			@Override
			public void run() {
				final String rawSlug = etSlug.getText() != null ? etSlug.getText().toString().trim() : "";
				if (rawSlug.isEmpty()) {
					DongflixToast.show(SettingsActivity.this, "Masukkan slug donghua terlebih dahulu");
					return;
				}
				// Isi default dari cache katalog lokal jika tersedia
				String cachedJson = DongflixPlayerManager.getInstance().cachedAllCatalogJson;
				if (cachedJson != null && !cachedJson.isEmpty()) {
					try {
						org.json.JSONArray arr = new org.json.JSONArray(cachedJson);
						for (int i = 0; i < arr.length(); i++) {
							org.json.JSONObject obj = arr.optJSONObject(i);
							if (obj != null && rawSlug.equalsIgnoreCase(obj.optString("slug", ""))) {
								etJudul.setText(obj.optString("title", ""));
								etStatus.setText(obj.optString("status", ""));
								etSinopsis.setText(obj.optString("synopsis", ""));
								etCover.setText(obj.optString("cover", ""));
								break;
							}
						}
					} catch (Throwable ignored) {}
				}
				FirebaseDatabase.getInstance(FIREBASE_DB_URL)
					.getReference("donghua_overrides")
					.child(sanitizeDonghuaSlugKey(rawSlug))
					.addListenerForSingleValueEvent(new ValueEventListener() {
						@Override
						public void onDataChange(@NonNull DataSnapshot snapshot) {
							if (isFinishing() || isDestroyed() || !snapshot.exists()) return;
							String t = safeSnapString(snapshot.child("title").getValue());
							String st = safeSnapString(snapshot.child("status").getValue());
							String sy = safeSnapString(snapshot.child("synopsis").getValue());
							String cov = safeSnapString(snapshot.child("cover").getValue());
							String ban = safeSnapString(snapshot.child("banner").getValue());
							if (!t.isEmpty()) etJudul.setText(t);
							if (!st.isEmpty()) etStatus.setText(st);
							if (!sy.isEmpty()) etSinopsis.setText(sy);
							if (!cov.isEmpty()) etCover.setText(cov);
							if (!ban.isEmpty()) etBanner.setText(ban);
						}

						@Override
						public void onCancelled(@NonNull DatabaseError error) {}
					});
			}
		};

		btnLoadSlug.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { loadSlugAction.run(); }
		});
		if (!TextUtils.isEmpty(initialSlug)) {
			loadSlugAction.run();
		}

		LinearLayout btnRow = new LinearLayout(this);
		btnRow.setOrientation(LinearLayout.HORIZONTAL);
		LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		brLp.topMargin = (int) (18 * d);
		btnRow.setLayoutParams(brLp);

		TextView btnReset = new TextView(this);
		btnReset.setText("Reset");
		btnReset.setTextColor(Color.parseColor("#FCA5A5"));
		btnReset.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		btnReset.setGravity(Gravity.CENTER);
		btnReset.setPadding(0, (int) (11 * d), 0, (int) (11 * d));
		LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		rLp.rightMargin = (int) (8 * d);
		btnReset.setLayoutParams(rLp);
		GradientDrawable rBg = new GradientDrawable();
		rBg.setColor(Color.parseColor("#2A181B"));
		rBg.setCornerRadius(10 * d);
		btnReset.setBackground(rBg);
		btnReset.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				String rawSlug = etSlug.getText() != null ? etSlug.getText().toString().trim() : "";
				if (rawSlug.isEmpty()) {
					dialog.dismiss();
					return;
				}
				FirebaseDatabase.getInstance(FIREBASE_DB_URL)
					.getReference("donghua_overrides")
					.child(sanitizeDonghuaSlugKey(rawSlug))
					.removeValue()
					.addOnCompleteListener(new OnCompleteListener<Void>() {
						@Override
						public void onComplete(@NonNull Task<Void> task) {
							if (isFinishing() || isDestroyed()) return;
							DongflixToast.show(SettingsActivity.this,
								task.isSuccessful() ? "Override donghua dihapus" : "Gagal menghapus override");
							if (task.isSuccessful()) dialog.dismiss();
						}
					});
			}
		});

		TextView btnSave = new TextView(this);
		btnSave.setText("Simpan");
		btnSave.setTextColor(Color.WHITE);
		btnSave.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnSave.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		btnSave.setGravity(Gravity.CENTER);
		btnSave.setPadding(0, (int) (11 * d), 0, (int) (11 * d));
		btnSave.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
		GradientDrawable sBg = new GradientDrawable();
		sBg.setColor(ThemeAccentHelper.getPrimaryColor(this));
		sBg.setCornerRadius(10 * d);
		btnSave.setBackground(sBg);
		btnSave.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				String rawSlug = etSlug.getText() != null ? etSlug.getText().toString().trim() : "";
				if (rawSlug.isEmpty()) {
					DongflixToast.show(SettingsActivity.this, "Slug donghua wajib diisi");
					return;
				}
				java.util.HashMap<String, Object> payload = new java.util.HashMap<>();
				payload.put("slug", rawSlug);
				payload.put("title", etJudul.getText() != null ? etJudul.getText().toString().trim() : "");
				payload.put("status", etStatus.getText() != null ? etStatus.getText().toString().trim() : "");
				payload.put("synopsis", etSinopsis.getText() != null ? etSinopsis.getText().toString().trim() : "");
				payload.put("cover", etCover.getText() != null ? etCover.getText().toString().trim() : "");
				payload.put("banner", etBanner.getText() != null ? etBanner.getText().toString().trim() : "");
				payload.put("updatedAt", System.currentTimeMillis());

				FirebaseDatabase.getInstance(FIREBASE_DB_URL)
					.getReference("donghua_overrides")
					.child(sanitizeDonghuaSlugKey(rawSlug))
					.setValue(payload)
					.addOnCompleteListener(new OnCompleteListener<Void>() {
						@Override
						public void onComplete(@NonNull Task<Void> task) {
							if (isFinishing() || isDestroyed()) return;
							if (task.isSuccessful()) {
								DongflixToast.show(SettingsActivity.this, "Detail donghua disimpan");
								dialog.dismiss();
							} else {
								DongflixToast.show(SettingsActivity.this, "Gagal menyimpan detail donghua");
							}
						}
					});
			}
		});

		btnRow.addView(btnReset);
		btnRow.addView(btnSave);
		root.addView(btnRow);

		scroll.addView(root);
		dialog.setContentView(scroll);
		dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
			@Override
			public void onDismiss(android.content.DialogInterface dIf) {
				activeBannerUrlInput = null;
				activeUploadBannerBtn = null;
			}
		});
		Window win = dialog.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			int screenW = getResources().getDisplayMetrics().widthPixels;
			win.setLayout(Math.min((int) (380 * d), screenW - (int) (24 * d)), ViewGroup.LayoutParams.WRAP_CONTENT);
		}
		dialog.show();
	}

	private String sanitizeDonghuaSlugKey(String slug) {
		if (slug == null) return "";
		return slug.trim().replace(".", "_").replace("#", "_").replace("$", "_")
			.replace("[", "_").replace("]", "_").replace("/", "_");
	}

	private String safeSnapString(Object val) {
		return val != null ? val.toString().trim() : "";
	}

	private void uploadBannerUriToCloudinary(final Uri uri) {
		if (uri == null) return;
		if (activeUploadBannerBtn != null) {
			activeUploadBannerBtn.setEnabled(false);
			activeUploadBannerBtn.setText("...");
		}
		new Thread(new Runnable() {
			@Override
			public void run() {
				java.net.HttpURLConnection conn = null;
				String boundary = "----DongflixBanner" + System.currentTimeMillis();
				String lineEnd = "\r\n";
				String twoHyphens = "--";
				try {
					java.io.InputStream in = getContentResolver().openInputStream(uri);
					if (in == null) throw new Exception("Gagal membaca gambar");
					java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
					byte[] buf = new byte[8192];
					int n;
					while ((n = in.read(buf)) != -1) baos.write(buf, 0, n);
					in.close();
					byte[] fileBytes = baos.toByteArray();

					String mime = getContentResolver().getType(uri);
					if (mime == null || mime.trim().isEmpty()) mime = "image/jpeg";
					String ext = mime.contains("png") ? "png" : (mime.contains("gif") ? "gif" : "jpg");

					java.net.URL url = new java.net.URL(CLOUDINARY_UPLOAD_URL);
					conn = (java.net.HttpURLConnection) url.openConnection();
					conn.setDoInput(true);
					conn.setDoOutput(true);
					conn.setUseCaches(false);
					conn.setRequestMethod("POST");
					conn.setConnectTimeout(15000);
					conn.setReadTimeout(25000);
					conn.setRequestProperty("Connection", "Keep-Alive");
					conn.setRequestProperty("Content-Type", "multipart/form-data;boundary=" + boundary);

					java.io.DataOutputStream dos = new java.io.DataOutputStream(conn.getOutputStream());
					dos.writeBytes(twoHyphens + boundary + lineEnd);
					dos.writeBytes("Content-Disposition: form-data; name=\"upload_preset\"" + lineEnd + lineEnd);
					dos.writeBytes(CLOUDINARY_UPLOAD_PRESET + lineEnd);

					dos.writeBytes(twoHyphens + boundary + lineEnd);
					dos.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"banner." + ext + "\"" + lineEnd);
					dos.writeBytes("Content-Type: " + mime + lineEnd + lineEnd);
					dos.write(fileBytes);
					dos.writeBytes(lineEnd);

					dos.writeBytes(twoHyphens + boundary + twoHyphens + lineEnd);
					dos.flush();
					dos.close();

					int status = conn.getResponseCode();
					java.io.InputStream respIs = (status >= 200 && status < 300)
						? conn.getInputStream() : conn.getErrorStream();
					StringBuilder sb = new StringBuilder();
					if (respIs != null) {
						java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(respIs));
						String line;
						while ((line = br.readLine()) != null) sb.append(line);
						br.close();
					}
					if (status < 200 || status >= 300) {
						throw new Exception("HTTP " + status);
					}
					org.json.JSONObject json = new org.json.JSONObject(sb.toString());
					String secureUrl = json.optString("secure_url", json.optString("url", "")).trim();
					if (secureUrl.startsWith("http://")) {
						secureUrl = secureUrl.replace("http://", "https://");
					}
					if (secureUrl.isEmpty()) throw new Exception("URL kosong");

					final String finalUrl = secureUrl;
					runOnUiThread(new Runnable() {
						@Override
						public void run() {
							if (isFinishing() || isDestroyed()) return;
							if (activeUploadBannerBtn != null) {
								activeUploadBannerBtn.setEnabled(true);
								activeUploadBannerBtn.setText("Upload");
							}
							if (activeBannerUrlInput != null) {
								activeBannerUrlInput.setText(finalUrl);
							}
							DongflixToast.show(SettingsActivity.this, "Banner berhasil diunggah ke Cloudinary");
						}
					});
				} catch (final Exception e) {
					runOnUiThread(new Runnable() {
						@Override
						public void run() {
							if (isFinishing() || isDestroyed()) return;
							if (activeUploadBannerBtn != null) {
								activeUploadBannerBtn.setEnabled(true);
								activeUploadBannerBtn.setText("Upload");
							}
							DongflixToast.show(SettingsActivity.this, "Gagal upload banner: " + e.getMessage());
						}
					});
				} finally {
					if (conn != null) conn.disconnect();
				}
			}
		}).start();
	}
}
