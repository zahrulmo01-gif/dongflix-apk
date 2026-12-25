package com.dongflix;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class EditProfileActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
	private static final String CLOUDINARY_CLOUD_NAME = "pqyvpk17";
	private static final String CLOUDINARY_UPLOAD_PRESET = "dongflix";
	private static final String CLOUDINARY_UPLOAD_URL =
		"https://api.cloudinary.com/v1_1/" + CLOUDINARY_CLOUD_NAME + "/image/upload";
	private static final int REQ_PICK_IMAGE = 401;
	private static final int REQ_PICK_BANNER = 402;
	private static final int MAX_GIF_BYTES = 8 * 1024 * 1024;

	private FirebaseUser currentUser;
	private DatabaseReference userNodeRef;
	private String currentUserKey = "";
	private String currentEmail = "";
	private String currentName = "";
	private String currentUsername = "";
	private String currentBio = "";
	private String currentPhotoUrl = "";
	private String currentBannerUrl = "";
	private String currentFrameUrl = "";
	private String currentFrameName = "Tanpa bingkai";
	private String currentNameColor = "";
	private String currentNameFont = "";
	private boolean isAdminUser = false;
	private boolean isDonaturUser = false;
	private boolean showKoleksiOnProfile = true;
	private boolean showDisukaiOnProfile = true;
	private boolean showRiwayatOnProfile = false;
	private boolean suppressPrivacySwitch = false;
	private boolean isUploadingPhoto = false;
	private boolean isUploadingBanner = false;

	private LinearLayout nameColorCard;
	private LinearLayout nameFontCard;
	private View nameColorDot;
	private TextView tvNameColorValue;
	private TextView tvNameFontValue;
	private androidx.appcompat.widget.SwitchCompat swShowKoleksi;
	private androidx.appcompat.widget.SwitchCompat swShowDisukai;
	private androidx.appcompat.widget.SwitchCompat swShowRiwayat;

	private AvatarDecorationView avatarDecorPreview;
	private BannerPreviewView bannerPreviewView;
	private ProgressBar avatarUploadSpinner;
	private ProgressBar bannerUploadSpinner;
	private TextView tvChangePhotoLabel;
	private TextView tvChangeBannerLabel;
	private ShimmerTextView tvProfileDisplayName;
	private TextView tvProfileHandle;
	private TextView tvFrameValue;
	private TextView tvNameValue;
	private TextView tvUsernameValue;
	private TextView tvEmailValue;
	private TextView tvBioValue;
	private Typeface outfitFont;

	private final ArrayList<HashMap<String, String>> availableFrames = new ArrayList<>();

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);

		currentUser = FirebaseAuth.getInstance().getCurrentUser();
		if (currentUser == null || currentUser.getEmail() == null) {
			startActivity(new Intent(this, LoginActivity.class));
			finish();
			return;
		}

		currentEmail = currentUser.getEmail().trim().toLowerCase(Locale.US);
		currentUserKey = currentEmail.replace(".", ",");
		String fallbackName = currentEmail.contains("@")
			? currentEmail.substring(0, currentEmail.indexOf("@")) : currentEmail;

		currentName = getIntent().getStringExtra("name") != null
			? getIntent().getStringExtra("name").trim() : fallbackName;
		currentUsername = getIntent().getStringExtra("username") != null
			? getIntent().getStringExtra("username").trim().replaceFirst("^@", "")
			: fallbackName.toLowerCase(Locale.US).replaceAll("[^a-z0-9_]", "");
		if (currentUsername.isEmpty()) currentUsername = "user";
		currentBio = getIntent().getStringExtra("bio") != null
			? getIntent().getStringExtra("bio").trim() : "";
		currentPhotoUrl = getIntent().getStringExtra("photoURL") != null
			? getIntent().getStringExtra("photoURL").trim() : "";
		currentBannerUrl = getIntent().getStringExtra("bannerUrl") != null
			? getIntent().getStringExtra("bannerUrl").trim()
			: (getIntent().getStringExtra("bannerURL") != null ? getIntent().getStringExtra("bannerURL").trim() : "");
		currentFrameUrl = getIntent().getStringExtra("avatarFrame") != null
			? getIntent().getStringExtra("avatarFrame").trim() : "";

		userNodeRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("users")
			.child(currentUserKey);

		buildLayout();
		bindAllProfileFields();
		loadLatestProfileFromFirebase();
		loadAvailableFramesFromFirebase();
	}

	private Typeface getOutfitFont() {
		if (outfitFont != null) return outfitFont;
		outfitFont = FontHelper.getRegular(this);
		return outfitFont;
	}

	private void styleText(TextView tv) {
		if (tv == null) return;
		tv.setTypeface(getOutfitFont(), Typeface.NORMAL);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			tv.setLetterSpacing(-0.01f);
		}
	}

	private void buildLayout() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			Window w = getWindow();
			w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
			w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			w.getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
			);
			w.setStatusBarColor(Color.TRANSPARENT);
		}

		final float d = getResources().getDisplayMetrics().density;
		int screenW = getResources().getDisplayMetrics().widthPixels;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);

		FrameLayout root = new FrameLayout(this);
		root.setBackgroundColor(Color.parseColor("#0B0C10"));
		root.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		ScrollView scroll = new ScrollView(this);
		scroll.setVerticalScrollBarEnabled(false);
		scroll.setFillViewport(true);
		scroll.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		FrameLayout scrollBody = new FrameLayout(this);
		scrollBody.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		final int avatarSizeDp = 88;
		final int avatarHalfPx = (int) ((avatarSizeDp * 0.5f) * d);
		int bannerHeightPx = Math.round(screenW * (9f / 16f));
		bannerHeightPx = Math.max(statusH + (int) (135 * d), Math.min(bannerHeightPx, (int) (250 * d)));

		FrameLayout bannerHolder = new FrameLayout(this);
		bannerHolder.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, bannerHeightPx, Gravity.TOP
		));

		bannerPreviewView = new BannerPreviewView(this);
		bannerPreviewView.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		bannerHolder.addView(bannerPreviewView);

		View bottomFade = new View(this);
		bottomFade.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (110 * d), Gravity.BOTTOM
		));
		GradientDrawable fadeGrad = new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{
				Color.parseColor("#000B0C10"),
				Color.parseColor("#660B0C10"),
				Color.parseColor("#FF0B0C10")
			}
		);
		bottomFade.setBackground(fadeGrad);
		bannerHolder.addView(bottomFade);

		bannerUploadSpinner = new ProgressBar(this);
		int bSpSz = (int) (32 * d);
		bannerUploadSpinner.setLayoutParams(new FrameLayout.LayoutParams(bSpSz, bSpSz, Gravity.CENTER));
		bannerUploadSpinner.setVisibility(View.GONE);
		bannerHolder.addView(bannerUploadSpinner);

		View.OnClickListener pickBannerClick = new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (isUploadingBanner) return;
				openGalleryPicker(REQ_PICK_BANNER, "Pilih Banner atau GIF Latar Belakang");
			}
		};
		bannerHolder.setOnClickListener(pickBannerClick);
		scrollBody.addView(bannerHolder);

		int topContentPad = Math.max(statusH + (int) (54 * d), bannerHeightPx - avatarHalfPx);
		LinearLayout content = new LinearLayout(this);
		content.setOrientation(LinearLayout.VERTICAL);
		content.setPadding(
			(int) (16 * d),
			topContentPad,
			(int) (16 * d),
			(int) (32 * d)
		);
		content.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		LinearLayout avatarSection = new LinearLayout(this);
		avatarSection.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams avSecLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		avSecLp.bottomMargin = (int) (22 * d);
		avatarSection.setLayoutParams(avSecLp);

		LinearLayout identityRow = new LinearLayout(this);
		identityRow.setOrientation(LinearLayout.HORIZONTAL);
		identityRow.setGravity(Gravity.CENTER_VERTICAL);
		identityRow.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		FrameLayout avatarHolder = new FrameLayout(this);
		LinearLayout.LayoutParams ahLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		ahLp.rightMargin = (int) (14 * d);
		avatarHolder.setLayoutParams(ahLp);

		avatarDecorPreview = new AvatarDecorationView(this, avatarSizeDp, false);
		avatarHolder.addView(avatarDecorPreview);

		avatarUploadSpinner = new ProgressBar(this);
		int spSz = (int) (34 * d);
		avatarUploadSpinner.setLayoutParams(new FrameLayout.LayoutParams(spSz, spSz, Gravity.CENTER));
		avatarUploadSpinner.setVisibility(View.GONE);
		avatarHolder.addView(avatarUploadSpinner);

		View.OnClickListener pickPhotoClick = new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (isUploadingPhoto) return;
				openGalleryPicker(REQ_PICK_IMAGE, "Pilih Foto atau GIF Profil");
			}
		};
		avatarHolder.setOnClickListener(pickPhotoClick);
		identityRow.addView(avatarHolder);

		LinearLayout rightCol = new LinearLayout(this);
		rightCol.setOrientation(LinearLayout.VERTICAL);
		rightCol.setGravity(Gravity.CENTER_VERTICAL);
		rightCol.setLayoutParams(new LinearLayout.LayoutParams(
			0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
		));

		tvProfileDisplayName = new ShimmerTextView(this);
		tvProfileDisplayName.setDefaultTextColor(Color.WHITE);
		tvProfileDisplayName.setTextColor(Color.WHITE);
		tvProfileDisplayName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tvProfileDisplayName.setMaxLines(1);
		tvProfileDisplayName.setEllipsize(TextUtils.TruncateAt.END);
		tvProfileDisplayName.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		rightCol.addView(tvProfileDisplayName);

		tvProfileHandle = new TextView(this);
		tvProfileHandle.setTextColor(Color.parseColor("#94A3B8"));
		tvProfileHandle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvProfileHandle.setMaxLines(1);
		tvProfileHandle.setEllipsize(TextUtils.TruncateAt.END);
		LinearLayout.LayoutParams hdLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		hdLp.topMargin = (int) (2 * d);
		tvProfileHandle.setLayoutParams(hdLp);
		styleText(tvProfileHandle);
		rightCol.addView(tvProfileHandle);

		LinearLayout actionLinksRow = new LinearLayout(this);
		actionLinksRow.setOrientation(LinearLayout.HORIZONTAL);
		actionLinksRow.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams alLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		alLp.topMargin = (int) (10 * d);
		actionLinksRow.setLayoutParams(alLp);

		tvChangePhotoLabel = buildActionPill("Ubah Foto", d, pickPhotoClick);
		tvChangeBannerLabel = buildActionPill("Ubah Banner", d, pickBannerClick);
		LinearLayout.LayoutParams blp = (LinearLayout.LayoutParams) tvChangeBannerLabel.getLayoutParams();
		blp.leftMargin = (int) (8 * d);
		tvChangeBannerLabel.setLayoutParams(blp);

		actionLinksRow.addView(tvChangePhotoLabel);
		actionLinksRow.addView(tvChangeBannerLabel);
		rightCol.addView(actionLinksRow);

		identityRow.addView(rightCol);
		avatarSection.addView(identityRow);
		content.addView(avatarSection);

		// Section 1: Identitas
		content.addView(buildSectionLabel("Identitas", false, d));
		LinearLayout identityCard = createSectionCard(d);

		tvNameValue = new TextView(this);
		identityCard.addView(buildProfileFieldRow(
			"Nama",
			tvNameValue,
			true,
			false,
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					openSingleFieldEditDialog("Nama", currentName, "Masukkan nama tampilan", 32, false, new FieldSaveCallback() {
						@Override
						public void onSave(String newValue) {
							saveProfileFieldToFirebase("name", newValue);
						}
					});
				}
			}
		));
		identityCard.addView(buildRowDivider(d));

		tvUsernameValue = new TextView(this);
		identityCard.addView(buildProfileFieldRow(
			"Username",
			tvUsernameValue,
			true,
			false,
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					openUsernameEditDialog();
				}
			}
		));
		identityCard.addView(buildRowDivider(d));

		tvBioValue = new TextView(this);
		identityCard.addView(buildProfileFieldRow(
			"Bio",
			tvBioValue,
			true,
			false,
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					openSingleFieldEditDialog(
						"Bio",
						currentBio,
						"Tulis deskripsi singkat tentang dirimu...",
						140,
						true,
						new FieldSaveCallback() {
							@Override
							public void onSave(String newValue) {
								saveProfileFieldToFirebase("bio", newValue);
							}
						}
					);
				}
			}
		));
		identityCard.addView(buildRowDivider(d));

		tvEmailValue = new TextView(this);
		identityCard.addView(buildProfileFieldRow(
			"Email",
			tvEmailValue,
			false,
			true,
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
					if (cm != null && !currentEmail.isEmpty()) {
						cm.setPrimaryClip(ClipData.newPlainText("Email Akun", currentEmail));
						DongflixToast.show(EditProfileActivity.this, "Email disalin (hanya dapat dilihat)");
					}
				}
			}
		));
		content.addView(identityCard);

		// Section 2: Kustomisasi (Warna Nama, Font Nama, Bingkai)
		content.addView(buildSectionLabel("Kustomisasi Profil", true, d));
		LinearLayout customCard = createSectionCard(d);

		nameColorCard = new LinearLayout(this);
		nameColorCard.setOrientation(LinearLayout.HORIZONTAL);
		nameColorCard.setGravity(Gravity.CENTER_VERTICAL);
		nameColorCard.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (14 * d));
		nameColorCard.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		LinearLayout ncCol = new LinearLayout(this);
		ncCol.setOrientation(LinearLayout.VERTICAL);
		ncCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView tvNcTitle = new TextView(this);
		tvNcTitle.setText("Warna Nama");
		tvNcTitle.setTextColor(Color.WHITE);
		tvNcTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvNcTitle.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		ncCol.addView(tvNcTitle);
		tvNameColorValue = new TextView(this);
		tvNameColorValue.setText("Default");
		tvNameColorValue.setTextColor(Color.parseColor("#94A3B8"));
		tvNameColorValue.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		styleText(tvNameColorValue);
		ncCol.addView(tvNameColorValue);
		nameColorCard.addView(ncCol);

		nameColorDot = new View(this);
		int dotPx = (int) (20 * d);
		LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dotPx, dotPx);
		dotLp.rightMargin = (int) (10 * d);
		nameColorDot.setLayoutParams(dotLp);
		nameColorCard.addView(nameColorDot);

		TextView ncChev = new TextView(this);
		ncChev.setText("›");
		ncChev.setTextColor(Color.parseColor("#64748B"));
		ncChev.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		nameColorCard.addView(ncChev);

		nameColorCard.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				openNameColorPickerDialog();
			}
		});
		customCard.addView(nameColorCard);
		customCard.addView(buildRowDivider(d));

		nameFontCard = new LinearLayout(this);
		nameFontCard.setOrientation(LinearLayout.HORIZONTAL);
		nameFontCard.setGravity(Gravity.CENTER_VERTICAL);
		nameFontCard.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (14 * d));
		nameFontCard.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		LinearLayout nfCol = new LinearLayout(this);
		nfCol.setOrientation(LinearLayout.VERTICAL);
		nfCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView tvNfTitle = new TextView(this);
		tvNfTitle.setText("Font Nama");
		tvNfTitle.setTextColor(Color.WHITE);
		tvNfTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvNfTitle.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		nfCol.addView(tvNfTitle);
		tvNameFontValue = new TextView(this);
		tvNameFontValue.setText("Default (Plus Jakarta Sans)");
		tvNameFontValue.setTextColor(Color.parseColor("#94A3B8"));
		tvNameFontValue.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		styleText(tvNameFontValue);
		nfCol.addView(tvNameFontValue);
		nameFontCard.addView(nfCol);

		TextView nfChev = new TextView(this);
		nfChev.setText("›");
		nfChev.setTextColor(Color.parseColor("#64748B"));
		nfChev.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		nameFontCard.addView(nfChev);

		nameFontCard.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				openNameFontPickerDialog();
			}
		});
		customCard.addView(nameFontCard);
		customCard.addView(buildRowDivider(d));

		tvFrameValue = new TextView(this);
		customCard.addView(buildProfileFieldRow(
			"Bingkai",
			tvFrameValue,
			true,
			false,
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					openFramePickerDialog();
				}
			}
		));
		content.addView(customCard);

		// Section 3: Privasi
		content.addView(buildSectionLabel("Privasi", true, d));
		LinearLayout privacyCard = createSectionCard(d);
		privacyCard.setPadding((int) (16 * d), (int) (12 * d), (int) (16 * d), (int) (12 * d));

		swShowKoleksi = buildPrivacySwitchRow(
			privacyCard,
			"Tampilkan Koleksi",
			"Pengunjung profil dapat melihat koleksi favoritmu",
			showKoleksiOnProfile,
			d,
			new CompoundButton.OnCheckedChangeListener() {
				@Override
				public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
					if (suppressPrivacySwitch) return;
					showKoleksiOnProfile = isChecked;
					if (userNodeRef != null) {
						userNodeRef.child("showKoleksi").setValue(isChecked);
						setResult(RESULT_OK);
						DongflixToast.show(EditProfileActivity.this, isChecked ? "Koleksi ditampilkan di profil" : "Koleksi disembunyikan dari profil");
					}
				}
			}
		);

		View pDiv = new View(this);
		LinearLayout.LayoutParams pDivLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d)));
		pDivLp.topMargin = (int) (10 * d);
		pDivLp.bottomMargin = (int) (10 * d);
		pDiv.setLayoutParams(pDivLp);
		pDiv.setBackgroundColor(Color.parseColor("#14FFFFFF"));
		privacyCard.addView(pDiv);

		swShowDisukai = buildPrivacySwitchRow(
			privacyCard,
			"Tampilkan Disukai",
			"Pengunjung profil dapat melihat donghua yang kamu sukai",
			showDisukaiOnProfile,
			d,
			new CompoundButton.OnCheckedChangeListener() {
				@Override
				public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
					if (suppressPrivacySwitch) return;
					showDisukaiOnProfile = isChecked;
					if (userNodeRef != null) {
						userNodeRef.child("showDisukai").setValue(isChecked);
						setResult(RESULT_OK);
						DongflixToast.show(EditProfileActivity.this, isChecked ? "Disukai ditampilkan di profil" : "Disukai disembunyikan dari profil");
					}
				}
			}
		);

		View pDiv2 = new View(this);
		LinearLayout.LayoutParams pDiv2Lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d)));
		pDiv2Lp.topMargin = (int) (10 * d);
		pDiv2Lp.bottomMargin = (int) (10 * d);
		pDiv2.setLayoutParams(pDiv2Lp);
		pDiv2.setBackgroundColor(Color.parseColor("#14FFFFFF"));
		privacyCard.addView(pDiv2);

		swShowRiwayat = buildPrivacySwitchRow(
			privacyCard,
			"Tampilkan Riwayat Tontonan",
			"Pengunjung profil dapat melihat riwayat tontonanmu",
			showRiwayatOnProfile,
			d,
			new CompoundButton.OnCheckedChangeListener() {
				@Override
				public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
					if (suppressPrivacySwitch) return;
					showRiwayatOnProfile = isChecked;
					if (userNodeRef != null) {
						userNodeRef.child("showRiwayat").setValue(isChecked);
						setResult(RESULT_OK);
						DongflixToast.show(EditProfileActivity.this, isChecked ? "Riwayat ditampilkan di profil" : "Riwayat disembunyikan dari profil");
					}
				}
			}
		);
		content.addView(privacyCard);

		scrollBody.addView(content);
		scroll.addView(scrollBody);
		root.addView(scroll);

		FrameLayout topBar = new FrameLayout(this);
		topBar.setPadding((int) (14 * d), statusH + (int) (10 * d), (int) (14 * d), (int) (10 * d));
		topBar.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP
		));

		FrameLayout btnBack = new FrameLayout(this);
		int backSize = (int) (38 * d);
		btnBack.setLayoutParams(new FrameLayout.LayoutParams(backSize, backSize, Gravity.START | Gravity.CENTER_VERTICAL));
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#8812141A"));
		backBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#33FFFFFF"));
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
		tvHeaderTitle.setText("Edit profil");
		tvHeaderTitle.setTextColor(Color.WHITE);
		tvHeaderTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvHeaderTitle.setShadowLayer(8f, 0f, 2f, Color.parseColor("#CC000000"));
		tvHeaderTitle.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
		));
		styleText(tvHeaderTitle);

		topBar.addView(btnBack);
		topBar.addView(tvHeaderTitle);
		root.addView(topBar);

		setContentView(root);
	}

	private TextView buildActionPill(String label, float d, View.OnClickListener listener) {
		TextView pill = new TextView(this);
		pill.setText(label);
		pill.setTextColor(Color.WHITE);
		pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		pill.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		pill.setPadding((int) (13 * d), (int) (7 * d), (int) (13 * d), (int) (7 * d));
		pill.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#1D2433"));
		bg.setCornerRadius(999f);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#26FFFFFF"));
		pill.setBackground(bg);
		pill.setOnClickListener(listener);
		return pill;
	}

	private TextView buildSectionLabel(String text, boolean withTopMargin, float d) {
		TextView tv = new TextView(this);
		tv.setText(text);
		tv.setTextColor(Color.parseColor("#94A3B8"));
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tv.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.topMargin = withTopMargin ? (int) (18 * d) : (int) (2 * d);
		lp.bottomMargin = (int) (8 * d);
		lp.leftMargin = (int) (4 * d);
		tv.setLayoutParams(lp);
		return tv;
	}

	private LinearLayout createSectionCard(float d) {
		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#12151C"));
		bg.setCornerRadius(18 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		card.setBackground(bg);
		return card;
	}

	private View buildRowDivider(float d) {
		View div = new View(this);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d))
		);
		lp.leftMargin = (int) (16 * d);
		lp.rightMargin = (int) (16 * d);
		div.setLayoutParams(lp);
		div.setBackgroundColor(Color.parseColor("#1AFFFFFF"));
		return div;
	}

	private LinearLayout buildProfileFieldRow(
		String label,
		TextView valueView,
		boolean editable,
		boolean readOnlyEmail,
		float d,
		View.OnClickListener listener
	) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (16 * d), (int) (15 * d), (int) (16 * d), (int) (15 * d));
		row.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		row.setOnClickListener(listener);

		TextView tvLabel = new TextView(this);
		tvLabel.setText(label);
		tvLabel.setTextColor(Color.WHITE);
		tvLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvLabel.setLayoutParams(new LinearLayout.LayoutParams((int) (96 * d), ViewGroup.LayoutParams.WRAP_CONTENT));
		styleText(tvLabel);

		valueView.setTextColor(readOnlyEmail ? Color.parseColor("#94A3B8") : Color.WHITE);
		valueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		valueView.setMaxLines(3);
		valueView.setEllipsize(TextUtils.TruncateAt.END);
		LinearLayout.LayoutParams vLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		vLp.rightMargin = (int) (8 * d);
		valueView.setLayoutParams(vLp);
		styleText(valueView);

		TextView trailing = new TextView(this);
		trailing.setTextSize(TypedValue.COMPLEX_UNIT_SP, readOnlyEmail ? 11f : 16f);
		styleText(trailing);
		if (editable) {
			trailing.setText("›");
			trailing.setTextColor(Color.parseColor("#64748B"));
		} else if (readOnlyEmail) {
			trailing.setText("Terkunci");
			trailing.setTextColor(Color.parseColor("#64748B"));
			trailing.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));
			GradientDrawable lockTag = new GradientDrawable();
			lockTag.setColor(Color.parseColor("#181C26"));
			lockTag.setCornerRadius(100f);
			trailing.setBackground(lockTag);
		}

		row.addView(tvLabel);
		row.addView(valueView);
		row.addView(trailing);
		return row;
	}

	private void bindAllProfileFields() {
		String displayName = currentName.isEmpty() ? "-" : currentName;
		String handleText = "@" + currentUsername;

		if (tvProfileDisplayName != null) {
			tvProfileDisplayName.setText(displayName);
		}
		if (tvProfileHandle != null) {
			tvProfileHandle.setText(handleText);
		}
		if (tvNameValue != null) {
			tvNameValue.setText(displayName);
		}
		if (tvUsernameValue != null) {
			tvUsernameValue.setText(handleText);
		}
		if (tvEmailValue != null) {
			tvEmailValue.setText(currentEmail.isEmpty() ? "-" : currentEmail);
		}
		if (tvBioValue != null) {
			if (currentBio.isEmpty()) {
				tvBioValue.setText("Tulis deskripsi singkat tentang dirimu");
				tvBioValue.setTextColor(Color.parseColor("#64748B"));
			} else {
				tvBioValue.setText(currentBio);
				tvBioValue.setTextColor(Color.WHITE);
			}
		}
		if (bannerPreviewView != null) {
			bannerPreviewView.loadBannerUrl(currentBannerUrl);
		}
		if (nameColorCard != null) {
			nameColorCard.setVisibility(View.VISIBLE);
		}
		boolean canChangeNameColor = isAdminUser || isDonaturUser;
		if (tvProfileDisplayName != null) {
			tvProfileDisplayName.setText(displayName);
			tvProfileDisplayName.applyCustomNameColor(currentNameColor, canChangeNameColor);
			tvProfileDisplayName.applyCustomNameFont(currentNameFont, canChangeNameColor, FontHelper.getBold(this));
		}
		if (tvNameFontValue != null) {
			if (!canChangeNameColor) {
				tvNameFontValue.setText("Terkunci • Khusus Donatur");
				tvNameFontValue.setTextColor(Color.parseColor("#FBBF24"));
				tvNameFontValue.setTypeface(getOutfitFont(), Typeface.NORMAL);
			} else {
				tvNameFontValue.setText(FontHelper.getNameFontLabel(currentNameFont));
				tvNameFontValue.setTextColor(Color.parseColor("#94A3B8"));
				Typeface previewTf = FontHelper.getNameFont(this, currentNameFont);
				tvNameFontValue.setTypeface(previewTf != null ? previewTf : getOutfitFont(), Typeface.NORMAL);
			}
		}
		boolean isAutoNameColor = ShimmerTextView.AUTO_COLOR_VALUE.equalsIgnoreCase(currentNameColor);
		if (tvNameColorValue != null) {
			if (!canChangeNameColor) {
				tvNameColorValue.setText("Terkunci • Khusus Donatur");
				tvNameColorValue.setTextColor(Color.parseColor("#FBBF24"));
			} else if (isAutoNameColor) {
				tvNameColorValue.setText("Otomatis (0,5 dtk)");
				tvNameColorValue.setTextColor(Color.parseColor("#38BDF8"));
			} else {
				tvNameColorValue.setText(currentNameColor.isEmpty() ? "Default" : currentNameColor.toUpperCase(Locale.US));
				tvNameColorValue.setTextColor(Color.parseColor("#94A3B8"));
			}
		}
		if (nameColorDot != null) {
			GradientDrawable dotBg;
			if (isAutoNameColor) {
				dotBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{
					0xFF38BDF8, 0xFFF472B6, 0xFFFBBF24, 0xFF34D399
				});
			} else {
				dotBg = new GradientDrawable();
				int c = Color.WHITE;
				if (!currentNameColor.isEmpty()) {
					try { c = Color.parseColor(currentNameColor); } catch (Exception ignored) {}
				}
				dotBg.setColor(c);
			}
			dotBg.setShape(GradientDrawable.OVAL);
			dotBg.setStroke(2, Color.parseColor("#44FFFFFF"));
			nameColorDot.setBackground(dotBg);
		}
		suppressPrivacySwitch = true;
		if (swShowKoleksi != null) swShowKoleksi.setChecked(showKoleksiOnProfile);
		if (swShowDisukai != null) swShowDisukai.setChecked(showDisukaiOnProfile);
		if (swShowRiwayat != null) swShowRiwayat.setChecked(showRiwayatOnProfile);
		suppressPrivacySwitch = false;
		syncSelectedFrameLabel();
	}

	private androidx.appcompat.widget.SwitchCompat buildPrivacySwitchRow(
		LinearLayout parent,
		String title,
		String subtitle,
		boolean checked,
		float d,
		CompoundButton.OnCheckedChangeListener listener
	) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		LinearLayout col = new LinearLayout(this);
		col.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		cLp.rightMargin = (int) (10 * d);
		col.setLayoutParams(cLp);

		TextView tvT = new TextView(this);
		tvT.setText(title);
		tvT.setTextColor(Color.WHITE);
		tvT.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		styleText(tvT);
		col.addView(tvT);

		TextView tvS = new TextView(this);
		tvS.setText(subtitle);
		tvS.setTextColor(Color.parseColor("#64748B"));
		tvS.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		styleText(tvS);
		col.addView(tvS);

		final androidx.appcompat.widget.SwitchCompat sw = new androidx.appcompat.widget.SwitchCompat(this);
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
		row.addView(col);
		row.addView(sw);
		parent.addView(row);
		return sw;
	}

	private void openNameColorPickerDialog() {
		float d = getResources().getDisplayMetrics().density;
		final Dialog dialog = new Dialog(this);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (18 * d), (int) (18 * d), (int) (18 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#121620"));
		bg.setCornerRadius(18 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		root.setBackground(bg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Pilih Warna Nama");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		styleText(tvTitle);
		root.addView(tvTitle);

		final boolean canChangeNameColor = isAdminUser || isDonaturUser;
		TextView tvSub = new TextView(this);
		tvSub.setText(canChangeNameColor
			? "Nama akan tampil dengan efek shimmer mengikuti bentuk huruf."
			: "Khusus Donatur. Kamu tetap bisa melihat semua pilihan warna di bawah ini.");
		tvSub.setTextColor(Color.parseColor("#94A3B8"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		styleText(tvSub);
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		sLp.topMargin = (int) (4 * d);
		sLp.bottomMargin = (int) (14 * d);
		tvSub.setLayoutParams(sLp);
		root.addView(tvSub);

		final String[][] palette = new String[][]{
			{"Default (Putih)", ""},
			{"Otomatis (0,5 dtk)", ShimmerTextView.AUTO_COLOR_VALUE},
			{"Biru Langit", "#38BDF8"},
			{"Emas", "#FBBF24"},
			{"Merah Muda", "#F472B6"},
			{"Hijau Mint", "#34D399"},
			{"Ungu Lavender", "#A78BFA"},
			{"Coral", "#FB7185"},
			{"Cyan", "#22D3EE"}
		};

		for (int i = 0; i < palette.length; i++) {
			final String label = palette[i][0];
			final String hex = palette[i][1];
			final boolean isAuto = ShimmerTextView.AUTO_COLOR_VALUE.equalsIgnoreCase(hex);
			LinearLayout item = new LinearLayout(this);
			item.setOrientation(LinearLayout.HORIZONTAL);
			item.setGravity(Gravity.CENTER_VERTICAL);
			item.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
			LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			iLp.bottomMargin = (int) (6 * d);
			item.setLayoutParams(iLp);
			boolean selected = canChangeNameColor && hex.equalsIgnoreCase(currentNameColor);
			GradientDrawable iBg = new GradientDrawable();
			iBg.setColor(Color.parseColor(selected ? "#1C2434" : "#0E1118"));
			iBg.setCornerRadius(12 * d);
			iBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor(selected ? "#38BDF8" : "#18FFFFFF"));
			item.setBackground(iBg);

			View dot = new View(this);
			LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
			dLp.rightMargin = (int) (10 * d);
			dot.setLayoutParams(dLp);
			GradientDrawable dBg;
			if (isAuto) {
				dBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{
					0xFF38BDF8, 0xFFF472B6, 0xFFFBBF24, 0xFF34D399
				});
			} else {
				dBg = new GradientDrawable();
				dBg.setColor(hex.isEmpty() ? Color.WHITE : Color.parseColor(hex));
			}
			dBg.setShape(GradientDrawable.OVAL);
			dot.setBackground(dBg);
			item.addView(dot);

			TextView tvL = new TextView(this);
			tvL.setText(label);
			tvL.setTextColor(hex.isEmpty() ? Color.WHITE : (isAuto ? Color.parseColor("#38BDF8") : Color.parseColor(hex)));
			tvL.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
			tvL.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			styleText(tvL);
			item.addView(tvL);

			if (!canChangeNameColor) {
				ImageView ivLock = new ImageView(this);
				ivLock.setImageResource(android.R.drawable.ic_lock_lock);
				ivLock.setColorFilter(Color.parseColor("#94A3B8"));
				ivLock.setLayoutParams(new LinearLayout.LayoutParams((int) (16 * d), (int) (16 * d)));
				item.addView(ivLock);
			}

			item.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (!canChangeNameColor) {
						DongflixToast.show(EditProfileActivity.this, "Fitur ubah warna nama khusus Donatur");
						return;
					}
					currentNameColor = hex;
					if (userNodeRef != null) {
						userNodeRef.child("nameColor").setValue(hex);
						setResult(RESULT_OK);
					}
					bindAllProfileFields();
					String msg = hex.isEmpty() ? "Warna nama dikembalikan ke default"
						: (isAuto ? "Warna nama otomatis aktif (0,5 dtk)" : "Warna nama diperbarui");
					DongflixToast.show(EditProfileActivity.this, msg);
					dialog.dismiss();
				}
			});
			root.addView(item);
		}

		dialog.setContentView(root);
		if (dialog.getWindow() != null) {
			dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			dialog.getWindow().setLayout((int) (320 * d), ViewGroup.LayoutParams.WRAP_CONTENT);
		}
		dialog.show();
	}

	private void openNameFontPickerDialog() {
		float d = getResources().getDisplayMetrics().density;
		final Dialog dialog = new Dialog(this);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (18 * d), (int) (18 * d), (int) (18 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#121620"));
		bg.setCornerRadius(18 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#18FFFFFF"));
		root.setBackground(bg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Pilih Font Nama");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		root.addView(tvTitle);

		final boolean canChangeFont = isAdminUser || isDonaturUser;
		TextView tvSub = new TextView(this);
		tvSub.setText(canChangeFont
			? "Pilih gaya font untuk namamu di profil, chat, komentar & leaderboard."
			: "Khusus Donatur. Kamu tetap bisa melihat semua pilihan font di bawah ini.");
		tvSub.setTextColor(Color.parseColor("#94A3B8"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		styleText(tvSub);
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		sLp.topMargin = (int) (4 * d);
		sLp.bottomMargin = (int) (14 * d);
		tvSub.setLayoutParams(sLp);
		root.addView(tvSub);

		String sampleName = currentName.isEmpty() ? "Dongflix" : currentName;
		for (int i = 0; i < FontHelper.NAME_FONT_KEYS.length; i++) {
			final String key = FontHelper.NAME_FONT_KEYS[i];
			final String label = FontHelper.NAME_FONT_LABELS[i];
			LinearLayout item = new LinearLayout(this);
			item.setOrientation(LinearLayout.HORIZONTAL);
			item.setGravity(Gravity.CENTER_VERTICAL);
			item.setPadding((int) (14 * d), (int) (11 * d), (int) (14 * d), (int) (11 * d));
			LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			iLp.bottomMargin = (int) (7 * d);
			item.setLayoutParams(iLp);
			boolean selected = canChangeFont && key.equalsIgnoreCase(currentNameFont);
			GradientDrawable iBg = new GradientDrawable();
			iBg.setColor(Color.parseColor(selected ? "#1C2434" : "#0E1118"));
			iBg.setCornerRadius(12 * d);
			iBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor(selected ? "#38BDF8" : "#18FFFFFF"));
			item.setBackground(iBg);

			LinearLayout col = new LinearLayout(this);
			col.setOrientation(LinearLayout.VERTICAL);
			col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			TextView tvPreview = new TextView(this);
			tvPreview.setText(sampleName);
			tvPreview.setTextColor(Color.WHITE);
			tvPreview.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
			tvPreview.setMaxLines(1);
			tvPreview.setEllipsize(TextUtils.TruncateAt.END);
			Typeface customTf = FontHelper.getNameFont(this, key);
			tvPreview.setTypeface(customTf != null ? customTf : FontHelper.getBold(this), customTf != null ? Typeface.NORMAL : Typeface.BOLD);
			col.addView(tvPreview);

			TextView tvMeta = new TextView(this);
			tvMeta.setText(label);
			tvMeta.setTextColor(selected ? Color.parseColor("#38BDF8") : Color.parseColor("#94A3B8"));
			tvMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			styleText(tvMeta);
			col.addView(tvMeta);

			item.addView(col);

			if (!canChangeFont) {
				ImageView ivLock = new ImageView(this);
				ivLock.setImageResource(android.R.drawable.ic_lock_lock);
				ivLock.setColorFilter(Color.parseColor("#94A3B8"));
				ivLock.setLayoutParams(new LinearLayout.LayoutParams((int) (16 * d), (int) (16 * d)));
				item.addView(ivLock);
			}

			item.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (!canChangeFont) {
						DongflixToast.show(EditProfileActivity.this, "Fitur ubah font nama khusus Donatur");
						return;
					}
					currentNameFont = key;
					if (userNodeRef != null) {
						userNodeRef.child("nameFont").setValue(key);
						setResult(RESULT_OK);
					}
					bindAllProfileFields();
					DongflixToast.show(EditProfileActivity.this, key.isEmpty() ? "Font nama dikembalikan ke default" : "Font nama diubah ke " + label);
					dialog.dismiss();
				}
			});
			root.addView(item);
		}

		dialog.setContentView(root);
		if (dialog.getWindow() != null) {
			dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			dialog.getWindow().setLayout((int) (320 * d), ViewGroup.LayoutParams.WRAP_CONTENT);
		}
		dialog.show();
	}

	private void syncSelectedFrameLabel() {
		if (currentFrameUrl == null || currentFrameUrl.trim().isEmpty()) {
			currentFrameName = "Tanpa bingkai";
		} else {
			boolean matched = false;
			for (HashMap<String, String> item : availableFrames) {
				if (currentFrameUrl.trim().equals(item.get("url"))) {
					currentFrameName = item.get("name");
					matched = true;
					break;
				}
			}
			if (!matched && (currentFrameName == null || currentFrameName.isEmpty())) {
				currentFrameName = "Bingkai aktif";
			}
		}
		if (tvFrameValue != null) {
			tvFrameValue.setText(currentFrameName);
		}
		if (avatarDecorPreview != null) {
			avatarDecorPreview.bind(currentPhotoUrl, currentName, currentFrameUrl);
		}
	}

	private void loadLatestProfileFromFirebase() {
		if (userNodeRef == null) return;
		userNodeRef.addListenerForSingleValueEvent(new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snap) {
				if (isFinishing() || isDestroyed() || !snap.exists()) return;
				if (snap.child("name").getValue() != null) {
					String n = snap.child("name").getValue().toString().trim();
					if (!n.isEmpty()) currentName = n;
				}
				if (snap.child("username").getValue() != null) {
					String u = snap.child("username").getValue().toString().trim().replaceFirst("^@", "");
					if (!u.isEmpty()) currentUsername = u;
				}
				if (snap.child("bio").getValue() != null) {
					currentBio = snap.child("bio").getValue().toString().trim();
				}
				if (snap.child("photoURL").getValue() != null) {
					currentPhotoUrl = snap.child("photoURL").getValue().toString().trim();
				}
				if (snap.child("bannerUrl").getValue() != null) {
					currentBannerUrl = snap.child("bannerUrl").getValue().toString().trim();
				} else if (snap.child("bannerURL").getValue() != null) {
					currentBannerUrl = snap.child("bannerURL").getValue().toString().trim();
				}
				if (snap.child("avatarFrame").getValue() != null) {
					currentFrameUrl = snap.child("avatarFrame").getValue().toString().trim();
				}
				if (snap.child("avatarFrameName").getValue() != null) {
					String fn = snap.child("avatarFrameName").getValue().toString().trim();
					if (!fn.isEmpty()) currentFrameName = fn;
				}
				String statusStr = snap.child("status").getValue() != null ? snap.child("status").getValue().toString().trim() : "";
				isAdminUser = "admin".equalsIgnoreCase(statusStr);
				isDonaturUser = Boolean.TRUE.equals(snap.child("isDonatur").getValue(Boolean.class));
				currentNameColor = snap.child("nameColor").getValue() != null ? snap.child("nameColor").getValue().toString().trim() : "";
				currentNameFont = snap.child("nameFont").getValue() != null ? snap.child("nameFont").getValue().toString().trim() : "";
				showKoleksiOnProfile = snap.child("showKoleksi").getValue() == null
					|| Boolean.TRUE.equals(snap.child("showKoleksi").getValue(Boolean.class));
				showDisukaiOnProfile = snap.child("showDisukai").getValue() == null
					|| Boolean.TRUE.equals(snap.child("showDisukai").getValue(Boolean.class));
				showRiwayatOnProfile = Boolean.TRUE.equals(snap.child("showRiwayat").getValue(Boolean.class));
				bindAllProfileFields();
			}

			@Override
			public void onCancelled(@NonNull DatabaseError error) {}
		});
	}

	private void loadAvailableFramesFromFirebase() {
		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("avatar_frames")
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed()) return;
					availableFrames.clear();

					HashMap<String, String> noneItem = new HashMap<>();
					noneItem.put("name", "Tanpa bingkai");
					noneItem.put("url", "");
					availableFrames.add(noneItem);

					if (snap.exists()) {
						int idx = 1;
						for (DataSnapshot child : snap.getChildren()) {
							Object val = child.getValue();
							String fName = "Bingkai " + idx;
							String fUrl = "";

							if (val instanceof String) {
								fUrl = val.toString().trim();
							} else if (val instanceof Map) {
								Map<?, ?> m = (Map<?, ?>) val;
								Object nObj = m.get("name") != null ? m.get("name") : m.get("title");
								Object uObj = m.get("url") != null ? m.get("url") : (m.get("frameUrl") != null ? m.get("frameUrl") : m.get("image"));
								if (nObj != null && !nObj.toString().trim().isEmpty()) {
									fName = nObj.toString().trim();
								}
								if (uObj != null) {
									fUrl = uObj.toString().trim();
								}
							}

							if (!fUrl.isEmpty()) {
								HashMap<String, String> item = new HashMap<>();
								item.put("name", fName);
								item.put("url", fUrl);
								availableFrames.add(item);
								idx++;
							}
						}
					}
					syncSelectedFrameLabel();
				}

				@Override
				public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private void saveProfileFieldToFirebase(final String fieldKey, final String value) {
		if (userNodeRef == null) return;
		final String safeValue = (value != null && ("photoURL".equals(fieldKey) || "bannerUrl".equals(fieldKey) || "bannerURL".equals(fieldKey)) && value.trim().startsWith("data:image"))
			? "" : value;
		Map<String, Object> updates = new HashMap<>();
		updates.put(fieldKey, safeValue);
		updates.put("email", currentEmail);

		userNodeRef.updateChildren(updates).addOnCompleteListener(new OnCompleteListener<Void>() {
			@Override
			public void onComplete(@NonNull Task<Void> task) {
				if (isFinishing() || isDestroyed()) return;
				if (task.isSuccessful()) {
					if ("name".equals(fieldKey)) currentName = safeValue;
					else if ("username".equals(fieldKey)) currentUsername = safeValue;
					else if ("bio".equals(fieldKey)) currentBio = safeValue;
					else if ("photoURL".equals(fieldKey)) currentPhotoUrl = safeValue;
					else if ("bannerUrl".equals(fieldKey)) currentBannerUrl = safeValue;
					else if ("avatarFrame".equals(fieldKey)) currentFrameUrl = safeValue;

					bindAllProfileFields();
					setResult(RESULT_OK);
					DongflixToast.show(EditProfileActivity.this, "Profil disimpan");
				} else {
					DongflixToast.show(EditProfileActivity.this, "Gagal menyimpan perubahan");
				}
			}
		});
	}

	private void openFramePickerDialog() {
		if (availableFrames.size() <= 1) {
			DongflixToast.show(this, "Daftar bingkai belum diatur di database (avatar_frames)");
			return;
		}

		float d = getResources().getDisplayMetrics().density;
		final Dialog dialog = new Dialog(this);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (20 * d), (int) (18 * d), (int) (20 * d), (int) (18 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#12141A"));
		bg.setCornerRadius(20 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		root.setBackground(bg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Pilih Bingkai Avatar");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		styleText(tvTitle);
		root.addView(tvTitle);

		ScrollView scroll = new ScrollView(this);
		scroll.setVerticalScrollBarEnabled(false);
		LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT,
			Math.min((int) (360 * d), getResources().getDisplayMetrics().heightPixels / 2)
		);
		scLp.topMargin = (int) (14 * d);
		scLp.bottomMargin = (int) (14 * d);
		scroll.setLayoutParams(scLp);

		LinearLayout listBox = new LinearLayout(this);
		listBox.setOrientation(LinearLayout.VERTICAL);
		scroll.addView(listBox);
		root.addView(scroll);

		for (final HashMap<String, String> item : availableFrames) {
			final String fName = item.get("name") != null ? item.get("name") : "Bingkai";
			final String fUrl = item.get("url") != null ? item.get("url") : "";
			boolean selected = (fUrl.isEmpty() && currentFrameUrl.isEmpty())
				|| (!fUrl.isEmpty() && fUrl.equals(currentFrameUrl));

			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			row.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
			LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rLp.bottomMargin = (int) (8 * d);
			row.setLayoutParams(rLp);

			GradientDrawable rBg = new GradientDrawable();
			rBg.setColor(selected ? Color.parseColor("#0C2438") : Color.parseColor("#181C26"));
			rBg.setCornerRadius(14 * d);
			rBg.setStroke(
				Math.max(1, (int) (1 * d)),
				selected ? Color.parseColor("#38BDF8") : Color.parseColor("#12FFFFFF")
			);
			row.setBackground(rBg);

			AvatarDecorationView rowPreview = new AvatarDecorationView(this, 42, false);
			LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			pLp.rightMargin = (int) (12 * d);
			rowPreview.setLayoutParams(pLp);
			rowPreview.bind(currentPhotoUrl, currentName, fUrl);

			TextView tvItemName = new TextView(this);
			tvItemName.setText(fName);
			tvItemName.setTextColor(Color.WHITE);
			tvItemName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			tvItemName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			styleText(tvItemName);

			TextView tvState = new TextView(this);
			tvState.setText(selected ? "Dipakai" : "Pilih");
			tvState.setTextColor(selected ? Color.parseColor("#38BDF8") : Color.parseColor("#94A3B8"));
			tvState.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			styleText(tvState);

			row.addView(rowPreview);
			row.addView(tvItemName);
			row.addView(tvState);

			row.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					dialog.dismiss();
					Map<String, Object> updates = new HashMap<>();
					updates.put("avatarFrame", fUrl);
					updates.put("avatarFrameName", fName);
					updates.put("email", currentEmail);
					userNodeRef.updateChildren(updates);

					currentFrameUrl = fUrl;
					currentFrameName = fName;
					syncSelectedFrameLabel();
					setResult(RESULT_OK);
					DongflixToast.show(EditProfileActivity.this, "Bingkai: " + fName);
				}
			});

			listBox.addView(row);
		}

		TextView btnClose = new TextView(this);
		btnClose.setText("Tutup");
		btnClose.setTextColor(Color.WHITE);
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnClose.setGravity(Gravity.CENTER);
		btnClose.setPadding((int) (18 * d), (int) (9 * d), (int) (18 * d), (int) (9 * d));
		GradientDrawable cBg = new GradientDrawable();
		cBg.setColor(Color.parseColor("#2563EB"));
		cBg.setCornerRadius(100f);
		btnClose.setBackground(cBg);
		styleText(btnClose);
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
			int screenW = getResources().getDisplayMetrics().widthPixels;
			win.setLayout(Math.min((int) (350 * d), screenW - (int) (32 * d)), ViewGroup.LayoutParams.WRAP_CONTENT);
		}
		dialog.show();
	}

	private interface FieldSaveCallback {
		void onSave(String newValue);
	}

	private void openSingleFieldEditDialog(
		String title,
		String initialValue,
		String hint,
		int maxLen,
		boolean multiline,
		final FieldSaveCallback callback
	) {
		float d = getResources().getDisplayMetrics().density;
		final Dialog dialog = new Dialog(this);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding((int) (20 * d), (int) (20 * d), (int) (20 * d), (int) (18 * d));
		GradientDrawable cardBg = new GradientDrawable();
		cardBg.setColor(Color.parseColor("#12141A"));
		cardBg.setCornerRadius(20 * d);
		cardBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		card.setBackground(cardBg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Ubah " + title);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		styleText(tvTitle);
		card.addView(tvTitle);

		final EditText etInput = new EditText(this);
		etInput.setText(initialValue);
		etInput.setSelection(initialValue.length());
		etInput.setHint(hint);
		etInput.setHintTextColor(Color.parseColor("#64748B"));
		etInput.setTextColor(Color.WHITE);
		etInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		etInput.setSingleLine(!multiline);
		if (multiline) {
			etInput.setMinLines(3);
			etInput.setMaxLines(5);
			etInput.setGravity(Gravity.TOP | Gravity.START);
		}
		etInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLen)});
		etInput.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
		LinearLayout.LayoutParams inLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		inLp.topMargin = (int) (14 * d);
		inLp.bottomMargin = (int) (16 * d);
		etInput.setLayoutParams(inLp);
		GradientDrawable inBg = new GradientDrawable();
		inBg.setColor(Color.parseColor("#181C26"));
		inBg.setCornerRadius(12 * d);
		inBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		etInput.setBackground(inBg);
		styleText(etInput);
		card.addView(etInput);

		LinearLayout btnRow = new LinearLayout(this);
		btnRow.setOrientation(LinearLayout.HORIZONTAL);
		btnRow.setGravity(Gravity.END);

		TextView btnCancel = new TextView(this);
		btnCancel.setText("Batal");
		btnCancel.setTextColor(Color.parseColor("#94A3B8"));
		btnCancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnCancel.setPadding((int) (16 * d), (int) (9 * d), (int) (16 * d), (int) (9 * d));
		styleText(btnCancel);
		btnCancel.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				dialog.dismiss();
			}
		});

		TextView btnSave = new TextView(this);
		btnSave.setText("Simpan");
		btnSave.setTextColor(Color.WHITE);
		btnSave.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnSave.setPadding((int) (18 * d), (int) (9 * d), (int) (18 * d), (int) (9 * d));
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		sLp.leftMargin = (int) (8 * d);
		btnSave.setLayoutParams(sLp);
		GradientDrawable saveBg = new GradientDrawable();
		saveBg.setColor(Color.parseColor("#2563EB"));
		saveBg.setCornerRadius(100f);
		btnSave.setBackground(saveBg);
		styleText(btnSave);
		btnSave.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				String val = etInput.getText().toString().trim();
				if (!multiline && val.isEmpty()) {
					DongflixToast.show(EditProfileActivity.this, title + " tidak boleh kosong");
					return;
				}
				dialog.dismiss();
				if (callback != null) callback.onSave(val);
			}
		});

		btnRow.addView(btnCancel);
		btnRow.addView(btnSave);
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

	private void openUsernameEditDialog() {
		float d = getResources().getDisplayMetrics().density;
		final Dialog dialog = new Dialog(this);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding((int) (20 * d), (int) (20 * d), (int) (20 * d), (int) (18 * d));
		GradientDrawable cardBg = new GradientDrawable();
		cardBg.setColor(Color.parseColor("#12141A"));
		cardBg.setCornerRadius(20 * d);
		cardBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		card.setBackground(cardBg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Ubah Username");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		styleText(tvTitle);
		card.addView(tvTitle);

		final EditText etUsername = new EditText(this);
		etUsername.setText(currentUsername);
		etUsername.setSelection(currentUsername.length());
		etUsername.setHint("username (tanpa @)");
		etUsername.setHintTextColor(Color.parseColor("#64748B"));
		etUsername.setTextColor(Color.WHITE);
		etUsername.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		etUsername.setSingleLine(true);
		etUsername.setFilters(new InputFilter[]{new InputFilter.LengthFilter(20)});
		etUsername.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
		LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		uLp.topMargin = (int) (14 * d);
		etUsername.setLayoutParams(uLp);
		GradientDrawable inBg = new GradientDrawable();
		inBg.setColor(Color.parseColor("#181C26"));
		inBg.setCornerRadius(12 * d);
		inBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		etUsername.setBackground(inBg);
		styleText(etUsername);
		card.addView(etUsername);

		final TextView tvStatus = new TextView(this);
		tvStatus.setText("Gunakan 3–20 karakter huruf kecil, angka, titik, atau _");
		tvStatus.setTextColor(Color.parseColor("#94A3B8"));
		tvStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		stLp.topMargin = (int) (8 * d);
		stLp.bottomMargin = (int) (16 * d);
		tvStatus.setLayoutParams(stLp);
		styleText(tvStatus);
		card.addView(tvStatus);

		final Handler handler = new Handler(Looper.getMainLooper());
		final Runnable[] pending = new Runnable[1];

		etUsername.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override
			public void onTextChanged(CharSequence s, int start, int before, int count) {
				if (pending[0] != null) handler.removeCallbacks(pending[0]);
				final String cand = s.toString().trim().replaceFirst("^@", "").toLowerCase(Locale.US);
				if (cand.length() < 3) {
					tvStatus.setText("Username minimal 3 karakter");
					tvStatus.setTextColor(Color.parseColor("#F87171"));
					return;
				}
				tvStatus.setText("Mengecek ketersediaan username...");
				tvStatus.setTextColor(Color.parseColor("#94A3B8"));
				pending[0] = new Runnable() {
					@Override
					public void run() {
						checkUsernameAvailability(cand, new UsernameCallback() {
							@Override
							public void onResult(boolean available, String msg) {
								if (dialog.isShowing()) {
									tvStatus.setText(msg);
									tvStatus.setTextColor(available ? Color.parseColor("#34D399") : Color.parseColor("#F87171"));
								}
							}
						});
					}
				};
				handler.postDelayed(pending[0], 320);
			}
			@Override public void afterTextChanged(Editable s) {}
		});

		LinearLayout btnRow = new LinearLayout(this);
		btnRow.setOrientation(LinearLayout.HORIZONTAL);
		btnRow.setGravity(Gravity.END);

		TextView btnCancel = new TextView(this);
		btnCancel.setText("Batal");
		btnCancel.setTextColor(Color.parseColor("#94A3B8"));
		btnCancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnCancel.setPadding((int) (16 * d), (int) (9 * d), (int) (16 * d), (int) (9 * d));
		styleText(btnCancel);
		btnCancel.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				dialog.dismiss();
			}
		});

		final TextView btnSave = new TextView(this);
		btnSave.setText("Simpan");
		btnSave.setTextColor(Color.WHITE);
		btnSave.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnSave.setPadding((int) (18 * d), (int) (9 * d), (int) (18 * d), (int) (9 * d));
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		sLp.leftMargin = (int) (8 * d);
		btnSave.setLayoutParams(sLp);
		GradientDrawable saveBg = new GradientDrawable();
		saveBg.setColor(Color.parseColor("#2563EB"));
		saveBg.setCornerRadius(100f);
		btnSave.setBackground(saveBg);
		styleText(btnSave);
		btnSave.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				final String cand = etUsername.getText().toString().trim().replaceFirst("^@", "").toLowerCase(Locale.US);
				btnSave.setEnabled(false);
				btnSave.setText("Mengecek...");
				checkUsernameAvailability(cand, new UsernameCallback() {
					@Override
					public void onResult(boolean available, String msg) {
						btnSave.setEnabled(true);
						btnSave.setText("Simpan");
						if (!available) {
							tvStatus.setText(msg);
							tvStatus.setTextColor(Color.parseColor("#F87171"));
							DongflixToast.show(EditProfileActivity.this, msg);
							return;
						}
						dialog.dismiss();
						saveProfileFieldToFirebase("username", cand);
					}
				});
			}
		});

		btnRow.addView(btnCancel);
		btnRow.addView(btnSave);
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

	private interface UsernameCallback {
		void onResult(boolean available, String msg);
	}

	private void checkUsernameAvailability(final String candidate, final UsernameCallback cb) {
		if (candidate.equalsIgnoreCase(currentUsername)) {
			cb.onResult(true, "Username tersedia (username kamu saat ini)");
			return;
		}
		if (!candidate.matches("^[a-z0-9_.]{3,20}$")) {
			cb.onResult(false, "Gunakan 3-20 huruf kecil, angka, titik, atau _");
			return;
		}
		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("users")
			.orderByChild("username")
			.equalTo(candidate.toLowerCase(Locale.US))
			.limitToFirst(1)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed()) return;
					boolean taken = false;
					if (snap.exists()) {
						for (DataSnapshot ch : snap.getChildren()) {
							if (ch.getKey() != null && ch.getKey().equalsIgnoreCase(currentUserKey)) continue;
							Object u = ch.child("username").getValue();
							if (u != null && u.toString().trim().replaceFirst("^@", "").equalsIgnoreCase(candidate)) {
								taken = true;
								break;
							}
						}
					}
					if (taken) cb.onResult(false, "Username @" + candidate + " sudah digunakan");
					else cb.onResult(true, "Username @" + candidate + " tersedia");
				}

				@Override
				public void onCancelled(@NonNull DatabaseError error) {
					cb.onResult(false, "Gagal mengecek username");
				}
			});
	}

	private void openGalleryPicker(int requestCode, String title) {
		try {
			Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
			intent.setType("image/*");
			intent.addCategory(Intent.CATEGORY_OPENABLE);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
				intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/jpeg", "image/png", "image/webp", "image/gif"});
			}
			startActivityForResult(Intent.createChooser(intent, title), requestCode);
		} catch (Exception e) {
			DongflixToast.show(this, "Tidak dapat membuka galeri");
		}
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (resultCode != RESULT_OK || data == null || data.getData() == null) return;

		Uri uri = data.getData();
		if (requestCode == REQ_PICK_IMAGE) {
			String animMime = DongflixStickerPanelHelper.detectAnimatedMime(this, uri);
			if (animMime == null && isGifUri(uri)) animMime = "image/gif";
			if (animMime != null) {
				byte[] animBytes = readBytesFromUri(uri, MAX_GIF_BYTES);
				if (animBytes == null || animBytes.length == 0) {
					DongflixToast.show(this, "Gagal memuat foto bergerak (terlalu besar atau tidak dapat dibaca)");
					return;
				}
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
					Drawable animDrawable = decodeAnimatedGifDrawable(animBytes);
					if (animDrawable != null) {
						openInteractiveGifCropDialog(animDrawable, animBytes, animMime);
						return;
					}
				}
				String ext = "image/webp".equals(animMime) ? "webp" : "gif";
				uploadRawBytesToCloudinary(animBytes, "avatar." + ext, animMime, null, "photoURL", false);
				return;
			}

			Bitmap loaded = decodeSampledBitmapFromUri(uri, 1280);
			if (loaded == null) {
				DongflixToast.show(this, "Gagal memuat gambar");
				return;
			}
			openInteractiveBitmapCropDialog(loaded);
		} else if (requestCode == REQ_PICK_BANNER) {
			String animMime = DongflixStickerPanelHelper.detectAnimatedMime(this, uri);
			if (animMime == null && isGifUri(uri)) animMime = "image/gif";
			if (animMime != null) {
				byte[] animBytes = readBytesFromUri(uri, MAX_GIF_BYTES);
				if (animBytes == null || animBytes.length == 0) {
					DongflixToast.show(this, "Gagal memuat banner bergerak (terlalu besar atau tidak dapat dibaca)");
					return;
				}
				String ext = "image/webp".equals(animMime) ? "webp" : "gif";
				uploadRawBytesToCloudinary(animBytes, "banner." + ext, animMime, null, "bannerUrl", true);
				return;
			}

			Bitmap loaded = decodeSampledBitmapFromUri(uri, 1600);
			if (loaded == null) {
				DongflixToast.show(this, "Gagal memuat banner");
				return;
			}
			openInteractiveBannerCropDialog(loaded);
		}
	}

	private boolean isGifUri(Uri uri) {
		try {
			String mime = getContentResolver().getType(uri);
			if (mime != null && "image/gif".equalsIgnoreCase(mime.trim())) {
				return true;
			}
		} catch (Exception ignored) {}

		try (InputStream is = getContentResolver().openInputStream(uri)) {
			if (is == null) return false;
			byte[] header = new byte[6];
			int read = is.read(header);
			if (read == 6) {
				String sig = new String(header, StandardCharsets.US_ASCII);
				return "GIF87a".equals(sig) || "GIF89a".equals(sig);
			}
		} catch (Exception ignored) {}
		return false;
	}

	private Drawable decodeAnimatedGifDrawable(byte[] gifBytes) {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || gifBytes == null || gifBytes.length == 0) {
			return null;
		}
		try {
			ImageDecoder.Source source = ImageDecoder.createSource(ByteBuffer.wrap(gifBytes));
			return ImageDecoder.decodeDrawable(source);
		} catch (Exception e) {
			return null;
		}
	}

	private byte[] readBytesFromUri(Uri uri, int maxBytes) {
		try (InputStream is = getContentResolver().openInputStream(uri)) {
			if (is == null) return null;
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buf = new byte[8192];
			int n;
			int total = 0;
			while ((n = is.read(buf)) != -1) {
				total += n;
				if (total > maxBytes) {
					return null;
				}
				out.write(buf, 0, n);
			}
			return out.toByteArray();
		} catch (Exception e) {
			return null;
		}
	}

	private Bitmap decodeSampledBitmapFromUri(Uri uri, int maxDim) {
		try {
			InputStream boundsStream = getContentResolver().openInputStream(uri);
			if (boundsStream == null) return null;
			BitmapFactory.Options opts = new BitmapFactory.Options();
			opts.inJustDecodeBounds = true;
			BitmapFactory.decodeStream(boundsStream, null, opts);
			boundsStream.close();

			int sample = 1;
			while ((opts.outWidth / sample) > maxDim || (opts.outHeight / sample) > maxDim) {
				sample *= 2;
			}

			InputStream imgStream = getContentResolver().openInputStream(uri);
			if (imgStream == null) return null;
			BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
			decodeOpts.inSampleSize = Math.max(1, sample);
			Bitmap bmp = BitmapFactory.decodeStream(imgStream, null, decodeOpts);
			imgStream.close();
			return bmp;
		} catch (Exception e) {
			return null;
		}
	}

	private void openInteractiveBitmapCropDialog(final Bitmap sourceBitmap) {
		final float d = getResources().getDisplayMetrics().density;
		final Dialog cropDialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		cropDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#050608"));
		root.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		FrameLayout header = new FrameLayout(this);
		header.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (12 * d));
		header.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		TextView btnCancelCrop = new TextView(this);
		btnCancelCrop.setText("Batal");
		btnCancelCrop.setTextColor(Color.parseColor("#CBD5E1"));
		btnCancelCrop.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnCancelCrop.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.START | Gravity.CENTER_VERTICAL
		));
		styleText(btnCancelCrop);
		btnCancelCrop.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				cropDialog.dismiss();
			}
		});

		TextView tvCropTitle = new TextView(this);
		tvCropTitle.setText("Potong Foto Profil");
		tvCropTitle.setTextColor(Color.WHITE);
		tvCropTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvCropTitle.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
		));
		styleText(tvCropTitle);

		TextView btnConfirmCrop = new TextView(this);
		btnConfirmCrop.setText("Gunakan");
		btnConfirmCrop.setTextColor(Color.WHITE);
		btnConfirmCrop.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnConfirmCrop.setPadding((int) (16 * d), (int) (7 * d), (int) (16 * d), (int) (7 * d));
		btnConfirmCrop.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END | Gravity.CENTER_VERTICAL
		));
		GradientDrawable okBg = new GradientDrawable();
		okBg.setColor(Color.parseColor("#2563EB"));
		okBg.setCornerRadius(100f);
		btnConfirmCrop.setBackground(okBg);
		styleText(btnConfirmCrop);

		header.addView(btnCancelCrop);
		header.addView(tvCropTitle);
		header.addView(btnConfirmCrop);
		root.addView(header);

		final CircleCropView cropView = new CircleCropView(this, sourceBitmap);
		cropView.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
		));
		root.addView(cropView);

		TextView tvHint = new TextView(this);
		tvHint.setText("Geser atau cubit untuk menyesuaikan posisi foto");
		tvHint.setTextColor(Color.parseColor("#94A3B8"));
		tvHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvHint.setGravity(Gravity.CENTER);
		tvHint.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (24 * d));
		styleText(tvHint);
		root.addView(tvHint);

		btnConfirmCrop.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				Bitmap cropped = cropView.extractCroppedSquareBitmap(512);
				cropDialog.dismiss();
				if (cropped != null) {
					uploadCroppedBitmapToCloudinary(cropped, "avatar.jpg", "photoURL", false);
				} else {
					DongflixToast.show(EditProfileActivity.this, "Gagal memotong gambar");
				}
			}
		});

		cropDialog.setContentView(root);
		cropDialog.show();
	}

	private void openInteractiveBannerCropDialog(final Bitmap sourceBitmap) {
		final float d = getResources().getDisplayMetrics().density;
		final Dialog cropDialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		cropDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#050608"));
		root.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		FrameLayout header = new FrameLayout(this);
		header.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (12 * d));
		header.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		TextView btnCancelCrop = new TextView(this);
		btnCancelCrop.setText("Batal");
		btnCancelCrop.setTextColor(Color.parseColor("#CBD5E1"));
		btnCancelCrop.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnCancelCrop.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.START | Gravity.CENTER_VERTICAL
		));
		styleText(btnCancelCrop);
		btnCancelCrop.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				cropDialog.dismiss();
			}
		});

		TextView tvCropTitle = new TextView(this);
		tvCropTitle.setText("Potong Banner Profil");
		tvCropTitle.setTextColor(Color.WHITE);
		tvCropTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvCropTitle.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
		));
		styleText(tvCropTitle);

		TextView btnConfirmCrop = new TextView(this);
		btnConfirmCrop.setText("Gunakan");
		btnConfirmCrop.setTextColor(Color.WHITE);
		btnConfirmCrop.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnConfirmCrop.setPadding((int) (16 * d), (int) (7 * d), (int) (16 * d), (int) (7 * d));
		btnConfirmCrop.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END | Gravity.CENTER_VERTICAL
		));
		GradientDrawable okBg = new GradientDrawable();
		okBg.setColor(Color.parseColor("#2563EB"));
		okBg.setCornerRadius(100f);
		btnConfirmCrop.setBackground(okBg);
		styleText(btnConfirmCrop);

		header.addView(btnCancelCrop);
		header.addView(tvCropTitle);
		header.addView(btnConfirmCrop);
		root.addView(header);

		final BannerCropView cropView = new BannerCropView(this, sourceBitmap, 16f / 9f);
		cropView.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
		));
		root.addView(cropView);

		TextView tvHint = new TextView(this);
		tvHint.setText("Geser atau cubit untuk menyesuaikan latar belakang banner");
		tvHint.setTextColor(Color.parseColor("#94A3B8"));
		tvHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvHint.setGravity(Gravity.CENTER);
		tvHint.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (24 * d));
		styleText(tvHint);
		root.addView(tvHint);

		btnConfirmCrop.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				Bitmap cropped = cropView.extractCroppedBitmap(1280, 720);
				cropDialog.dismiss();
				if (cropped != null) {
					uploadCroppedBitmapToCloudinary(cropped, "banner.jpg", "bannerUrl", true);
				} else {
					DongflixToast.show(EditProfileActivity.this, "Gagal memotong banner");
				}
			}
		});

		cropDialog.setContentView(root);
		cropDialog.show();
	}

	private void openInteractiveGifCropDialog(final Drawable gifDrawable, final byte[] gifBytes, final String mimeType) {
		final float d = getResources().getDisplayMetrics().density;
		final Dialog cropDialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		cropDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#050608"));
		root.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		FrameLayout header = new FrameLayout(this);
		header.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (12 * d));
		header.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		TextView btnCancelCrop = new TextView(this);
		btnCancelCrop.setText("Batal");
		btnCancelCrop.setTextColor(Color.parseColor("#CBD5E1"));
		btnCancelCrop.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnCancelCrop.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.START | Gravity.CENTER_VERTICAL
		));
		styleText(btnCancelCrop);

		TextView tvCropTitle = new TextView(this);
		tvCropTitle.setText("Potong Foto Bergerak");
		tvCropTitle.setTextColor(Color.WHITE);
		tvCropTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvCropTitle.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
		));
		styleText(tvCropTitle);

		TextView btnConfirmCrop = new TextView(this);
		btnConfirmCrop.setText("Gunakan");
		btnConfirmCrop.setTextColor(Color.WHITE);
		btnConfirmCrop.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnConfirmCrop.setPadding((int) (16 * d), (int) (7 * d), (int) (16 * d), (int) (7 * d));
		btnConfirmCrop.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END | Gravity.CENTER_VERTICAL
		));
		GradientDrawable okBg = new GradientDrawable();
		okBg.setColor(Color.parseColor("#2563EB"));
		okBg.setCornerRadius(100f);
		btnConfirmCrop.setBackground(okBg);
		styleText(btnConfirmCrop);

		header.addView(btnCancelCrop);
		header.addView(tvCropTitle);
		header.addView(btnConfirmCrop);
		root.addView(header);

		int[] gifDims = readGifDimensions(gifBytes);
		final CircleCropView cropView = new CircleCropView(this, gifDrawable, gifDims[0], gifDims[1]);
		cropView.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
		));
		root.addView(cropView);

		btnCancelCrop.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				cropView.stopGifAnimation();
				cropDialog.dismiss();
			}
		});

		cropDialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
			@Override
			public void onDismiss(DialogInterface dialog) {
				cropView.stopGifAnimation();
			}
		});

		TextView tvHint = new TextView(this);
		tvHint.setText("Geser atau cubit gambar untuk menyesuaikan posisi (animasi tetap terjaga)");
		tvHint.setTextColor(Color.parseColor("#94A3B8"));
		tvHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvHint.setGravity(Gravity.CENTER);
		tvHint.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (24 * d));
		styleText(tvHint);
		root.addView(tvHint);

		btnConfirmCrop.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				Rect cropRect = cropView.extractGifCropRect();
				cropView.stopGifAnimation();
				cropDialog.dismiss();
				String ext = "image/webp".equals(mimeType) ? "webp" : "gif";
				uploadRawBytesToCloudinary(gifBytes, "avatar." + ext, mimeType, cropRect, "photoURL", false);
			}
		});

		cropDialog.setContentView(root);
		cropDialog.show();
	}

	private void uploadCroppedBitmapToCloudinary(
		final Bitmap croppedBitmap,
		final String fileName,
		final String targetFieldKey,
		final boolean isBanner
	) {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		croppedBitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos);
		uploadRawBytesToCloudinary(baos.toByteArray(), fileName, "image/jpeg", null, targetFieldKey, isBanner);
	}

	private void uploadRawBytesToCloudinary(
		final byte[] fileBytes,
		final String fileName,
		final String mimeType,
		final Rect gifCropRect,
		final String targetFieldKey,
		final boolean isBanner
	) {
		boolean isAnim = "image/gif".equals(mimeType) || "image/webp".equals(mimeType);
		if (isBanner) {
			isUploadingBanner = true;
			if (bannerUploadSpinner != null) bannerUploadSpinner.setVisibility(View.VISIBLE);
			if (tvChangeBannerLabel != null) {
				tvChangeBannerLabel.setText(isAnim ? "Mengunggah banner bergerak..." : "Mengunggah banner...");
			}
		} else {
			isUploadingPhoto = true;
			if (avatarUploadSpinner != null) avatarUploadSpinner.setVisibility(View.VISIBLE);
			if (tvChangePhotoLabel != null) {
				tvChangePhotoLabel.setText(isAnim ? "Mengunggah foto bergerak..." : "Mengunggah foto...");
			}
		}

		new Thread(new Runnable() {
			@Override
			public void run() {
				HttpURLConnection conn = null;
				String boundary = "----DongflixUpload" + System.currentTimeMillis();
				String lineEnd = "\r\n";
				String twoHyphens = "--";

				try {
					URL url = new URL(CLOUDINARY_UPLOAD_URL);
					conn = (HttpURLConnection) url.openConnection();
					conn.setDoInput(true);
					conn.setDoOutput(true);
					conn.setUseCaches(false);
					conn.setRequestMethod("POST");
					conn.setConnectTimeout(15000);
					conn.setReadTimeout(25000);
					conn.setRequestProperty("Connection", "Keep-Alive");
					conn.setRequestProperty("Content-Type", "multipart/form-data;boundary=" + boundary);

					DataOutputStream dos = new DataOutputStream(conn.getOutputStream());
					dos.writeBytes(twoHyphens + boundary + lineEnd);
					dos.writeBytes("Content-Disposition: form-data; name=\"upload_preset\"" + lineEnd + lineEnd);
					dos.writeBytes(CLOUDINARY_UPLOAD_PRESET + lineEnd);

					dos.writeBytes(twoHyphens + boundary + lineEnd);
					dos.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"" + lineEnd);
					dos.writeBytes("Content-Type: " + mimeType + lineEnd + lineEnd);
					dos.write(fileBytes);
					dos.writeBytes(lineEnd);

					dos.writeBytes(twoHyphens + boundary + twoHyphens + lineEnd);
					dos.flush();
					dos.close();

					int status = conn.getResponseCode();
					InputStream is = (status >= 200 && status < 300)
						? conn.getInputStream() : conn.getErrorStream();

					StringBuilder sb = new StringBuilder();
					if (is != null) {
						BufferedReader br = new BufferedReader(new InputStreamReader(is));
						String line;
						while ((line = br.readLine()) != null) {
							sb.append(line);
						}
						br.close();
					}

					String resp = sb.toString();
					if (status < 200 || status >= 300) {
						String err = extractJsonField(resp, "message");
						throw new Exception(err.isEmpty() ? ("HTTP " + status) : err);
					}

					String secureUrl = extractJsonField(resp, "secure_url");
					if (secureUrl.isEmpty()) secureUrl = extractJsonField(resp, "url");
					if (secureUrl.isEmpty()) throw new Exception("URL hasil unggah kosong");

					String normalizedUrl = secureUrl.startsWith("http://")
						? secureUrl.replace("http://", "https://") : secureUrl;

					if (("image/gif".equals(mimeType) || "image/webp".equals(mimeType)) && gifCropRect != null && gifCropRect.width() > 0 && gifCropRect.height() > 0) {
						int cloudW = extractJsonInt(resp, "width");
						int cloudH = extractJsonInt(resp, "height");
						normalizedUrl = applyCloudinaryGifCrop(normalizedUrl, gifCropRect, cloudW, cloudH, 512);
					}

					final String finalUrl = normalizedUrl;

					runOnUiThread(new Runnable() {
						@Override
						public void run() {
							if (isFinishing() || isDestroyed()) return;
							resetUploadUi(isBanner);
							saveProfileFieldToFirebase(targetFieldKey, finalUrl);
						}
					});
				} catch (final Exception e) {
					runOnUiThread(new Runnable() {
						@Override
						public void run() {
							if (isFinishing() || isDestroyed()) return;
							resetUploadUi(isBanner);
							DongflixToast.show(
								EditProfileActivity.this,
								"Gagal unggah: " + (e.getMessage() != null ? e.getMessage() : "Kesalahan jaringan")
							);
						}
					});
				} finally {
					if (conn != null) conn.disconnect();
				}
			}
		}).start();
	}

	private void resetUploadUi(boolean isBanner) {
		if (isBanner) {
			isUploadingBanner = false;
			if (bannerUploadSpinner != null) bannerUploadSpinner.setVisibility(View.GONE);
			if (tvChangeBannerLabel != null) tvChangeBannerLabel.setText("Ubah banner");
		} else {
			isUploadingPhoto = false;
			if (avatarUploadSpinner != null) avatarUploadSpinner.setVisibility(View.GONE);
			if (tvChangePhotoLabel != null) tvChangePhotoLabel.setText("Ubah foto");
		}
	}

	private int[] readGifDimensions(byte[] gifBytes) {
		int w = 0;
		int h = 0;
		if (gifBytes != null && gifBytes.length >= 10 && gifBytes[0] == 'G' && gifBytes[1] == 'I' && gifBytes[2] == 'F' && gifBytes[3] == '8') {
			w = (gifBytes[6] & 0xFF) | ((gifBytes[7] & 0xFF) << 8);
			h = (gifBytes[8] & 0xFF) | ((gifBytes[9] & 0xFF) << 8);
		}
		if ((w <= 0 || h <= 0) && gifBytes != null) {
			try {
				BitmapFactory.Options opts = new BitmapFactory.Options();
				opts.inJustDecodeBounds = true;
				BitmapFactory.decodeByteArray(gifBytes, 0, gifBytes.length, opts);
				if (opts.outWidth > 0 && opts.outHeight > 0) {
					w = opts.outWidth;
					h = opts.outHeight;
				}
			} catch (Exception ignored) {}
		}
		return new int[]{Math.max(1, w), Math.max(1, h)};
	}

	private int extractJsonInt(String json, String key) {
		if (json == null || key == null) return 0;
		try {
			org.json.JSONObject obj = new org.json.JSONObject(json);
			return obj.optInt(key, 0);
		} catch (Exception ignored) {
			return 0;
		}
	}

	private String applyCloudinaryGifCrop(String cloudinaryUrl, Rect cropRect, int imgW, int imgH, int outputSize) {
		if (cloudinaryUrl == null || cropRect == null) return cloudinaryUrl;
		String marker = "/upload/";
		int idx = cloudinaryUrl.indexOf(marker);
		if (idx == -1) return cloudinaryUrl;

		int x = Math.max(0, cropRect.left);
		int y = Math.max(0, cropRect.top);
		int w = Math.max(1, cropRect.width());
		int h = Math.max(1, cropRect.height());

		if (imgW > 0) {
			if (x >= imgW) x = Math.max(0, imgW - 1);
			if (x + w > imgW) w = Math.max(1, imgW - x);
		}
		if (imgH > 0) {
			if (y >= imgH) y = Math.max(0, imgH - 1);
			if (y + h > imgH) h = Math.max(1, imgH - y);
		}

		String transform = "c_crop,x_" + x
			+ ",y_" + y
			+ ",w_" + w
			+ ",h_" + h
			+ "/c_fill,w_" + outputSize + ",h_" + outputSize + "/";

		return cloudinaryUrl.substring(0, idx + marker.length())
			+ transform
			+ cloudinaryUrl.substring(idx + marker.length());
	}

	private String extractJsonField(String json, String field) {
		if (json == null || json.isEmpty() || field == null) return "";
		try {
			Matcher m = Pattern
				.compile("\"" + Pattern.quote(field) + "\"\\s*:\\s*\"([^\"]*)\"")
				.matcher(json);
			if (m.find() && m.group(1) != null) {
				return m.group(1).replace("\\/", "/");
			}
		} catch (Exception ignored) {}
		return "";
	}

	private static class BannerPreviewView extends View {
		private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
		private final Matrix centerCropMatrix = new Matrix();

		private String loadedUrl = "";
		private Bitmap staticBitmap;
		private Drawable animatedDrawable;

		BannerPreviewView(Context context) {
			super(context);
		}

		void loadBannerUrl(final String url) {
			if (url == null || url.trim().isEmpty()) {
				loadedUrl = "";
				stopAnimation();
				staticBitmap = null;
				animatedDrawable = null;
				invalidate();
				return;
			}

			final String cleanUrl = url.trim();
			if (cleanUrl.equals(loadedUrl) && (staticBitmap != null || animatedDrawable != null)) {
				return;
			}
			loadedUrl = cleanUrl;

			new Thread(new Runnable() {
				@Override
				public void run() {
					HttpURLConnection conn = null;
					try {
						URL target = new URL(cleanUrl);
						conn = (HttpURLConnection) target.openConnection();
						conn.setConnectTimeout(10000);
						conn.setReadTimeout(15000);
						conn.setDoInput(true);
						conn.connect();

						try (InputStream is = conn.getInputStream()) {
							ByteArrayOutputStream out = new ByteArrayOutputStream();
							byte[] buf = new byte[8192];
							int n;
							while ((n = is.read(buf)) != -1) {
								out.write(buf, 0, n);
							}
							final byte[] bytes = out.toByteArray();

							if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && isGifBytes(bytes)) {
								final Drawable anim = ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(bytes)));
								post(new Runnable() {
									@Override
									public void run() {
										if (!cleanUrl.equals(loadedUrl)) return;
										stopAnimation();
										staticBitmap = null;
										animatedDrawable = anim;
										configureAnimatedDrawable(animatedDrawable);
										invalidate();
									}
								});
							} else {
								final Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
								post(new Runnable() {
									@Override
									public void run() {
										if (!cleanUrl.equals(loadedUrl)) return;
										stopAnimation();
										animatedDrawable = null;
										staticBitmap = bmp;
										invalidate();
									}
								});
							}
						}
					} catch (Exception ignored) {
					} finally {
						if (conn != null) conn.disconnect();
					}
				}
			}).start();
		}

		private boolean isGifBytes(byte[] bytes) {
			if (bytes == null || bytes.length < 6) return false;
			return DongflixStickerPanelHelper.detectAnimatedMime(bytes, bytes.length) != null;
		}

		private void configureAnimatedDrawable(Drawable d) {
			if (d == null) return;
			int w = d.getIntrinsicWidth() > 0 ? d.getIntrinsicWidth() : Math.max(1, getWidth());
			int h = d.getIntrinsicHeight() > 0 ? d.getIntrinsicHeight() : Math.max(1, getHeight());
			d.setBounds(0, 0, w, h);
			d.setCallback(new Drawable.Callback() {
				@Override
				public void invalidateDrawable(@NonNull Drawable who) {
					invalidate();
				}

				@Override
				public void scheduleDrawable(@NonNull Drawable who, @NonNull Runnable what, long when) {
					postDelayed(what, Math.max(0L, when - SystemClock.uptimeMillis()));
				}

				@Override
				public void unscheduleDrawable(@NonNull Drawable who, @NonNull Runnable what) {
					removeCallbacks(what);
				}
			});
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && d instanceof AnimatedImageDrawable) {
				((AnimatedImageDrawable) d).start();
			}
		}

		private void stopAnimation() {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && animatedDrawable instanceof AnimatedImageDrawable) {
				((AnimatedImageDrawable) animatedDrawable).stop();
			}
		}

		@Override
		protected void onDetachedFromWindow() {
			stopAnimation();
			super.onDetachedFromWindow();
		}

		@Override
		protected void onDraw(Canvas canvas) {
			super.onDraw(canvas);
			if (getWidth() <= 0 || getHeight() <= 0) return;

			if (staticBitmap != null && !staticBitmap.isRecycled()) {
				drawCenterCrop(canvas, staticBitmap.getWidth(), staticBitmap.getHeight(), null);
			} else if (animatedDrawable != null) {
				int iw = animatedDrawable.getIntrinsicWidth() > 0 ? animatedDrawable.getIntrinsicWidth() : getWidth();
				int ih = animatedDrawable.getIntrinsicHeight() > 0 ? animatedDrawable.getIntrinsicHeight() : getHeight();
				drawCenterCrop(canvas, iw, ih, animatedDrawable);
			}
		}

		private void drawCenterCrop(Canvas canvas, int srcW, int srcH, Drawable drawable) {
			float viewW = getWidth();
			float viewH = getHeight();
			float scale = Math.max(viewW / Math.max(1, srcW), viewH / Math.max(1, srcH));
			float dx = (viewW - srcW * scale) * 0.5f;
			float dy = (viewH - srcH * scale) * 0.5f;

			centerCropMatrix.reset();
			centerCropMatrix.postScale(scale, scale);
			centerCropMatrix.postTranslate(dx, dy);

			if (drawable != null) {
				canvas.save();
				canvas.concat(centerCropMatrix);
				drawable.draw(canvas);
				canvas.restore();
			} else if (staticBitmap != null) {
				canvas.drawBitmap(staticBitmap, centerCropMatrix, bitmapPaint);
			}
		}
	}

	private static class BannerCropView extends View {
		private final Bitmap bitmap;
		private final float targetAspectRatio;
		private final Matrix drawMatrix = new Matrix();
		private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
		private final Paint overlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final Path clipPath = new Path();
		private ScaleGestureDetector scaleDetector;

		private float currentScale = 1f;
		private float minScale = 1f;
		private float translateX = 0f;
		private float translateY = 0f;
		private float lastTouchX = 0f;
		private float lastTouchY = 0f;
		private boolean initialized = false;

		BannerCropView(Context context, Bitmap bitmap, float aspectRatio) {
			super(context);
			this.bitmap = bitmap;
			this.targetAspectRatio = aspectRatio;
			overlayPaint.setColor(Color.parseColor("#B3000000"));
			borderPaint.setColor(Color.parseColor("#38BDF8"));
			borderPaint.setStyle(Paint.Style.STROKE);
			borderPaint.setStrokeWidth(2f * context.getResources().getDisplayMetrics().density);

			scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
				@Override
				public boolean onScale(ScaleGestureDetector detector) {
					float nextScale = currentScale * detector.getScaleFactor();
					nextScale = Math.max(minScale, Math.min(minScale * 4f, nextScale));
					float factor = nextScale / currentScale;
					currentScale = nextScale;
					translateX = detector.getFocusX() - factor * (detector.getFocusX() - translateX);
					translateY = detector.getFocusY() - factor * (detector.getFocusY() - translateY);
					clampTranslation();
					invalidate();
					return true;
				}
			});
		}

		private RectF getCropBoxRect() {
			float vw = getWidth();
			float vh = getHeight();
			float boxW = vw * 0.90f;
			float boxH = boxW / targetAspectRatio;
			float maxH = vh * 0.65f;
			if (boxH > maxH) {
				boxH = maxH;
				boxW = boxH * targetAspectRatio;
			}
			float left = (vw - boxW) * 0.5f;
			float top = (vh - boxH) * 0.5f;
			return new RectF(left, top, left + boxW, top + boxH);
		}

		@Override
		protected void onSizeChanged(int w, int h, int oldw, int oldh) {
			super.onSizeChanged(w, h, oldw, oldh);
			if (!initialized && w > 0 && h > 0 && bitmap != null) {
				initialized = true;
				RectF box = getCropBoxRect();
				float sx = box.width() / bitmap.getWidth();
				float sy = box.height() / bitmap.getHeight();
				minScale = Math.max(sx, sy);
				currentScale = minScale;
				translateX = (w - bitmap.getWidth() * currentScale) * 0.5f;
				translateY = (h - bitmap.getHeight() * currentScale) * 0.5f;
				clampTranslation();
			}
		}

		private void clampTranslation() {
			if (bitmap == null) return;
			RectF box = getCropBoxRect();
			float imgW = bitmap.getWidth() * currentScale;
			float imgH = bitmap.getHeight() * currentScale;

			float maxTx = box.left;
			float minTx = box.right - imgW;
			float maxTy = box.top;
			float minTy = box.bottom - imgH;

			translateX = Math.max(minTx, Math.min(maxTx, translateX));
			translateY = Math.max(minTy, Math.min(maxTy, translateY));
		}

		@Override
		public boolean onTouchEvent(MotionEvent event) {
			if (scaleDetector != null) {
				scaleDetector.onTouchEvent(event);
			}
			switch (event.getActionMasked()) {
				case MotionEvent.ACTION_DOWN:
					lastTouchX = event.getX();
					lastTouchY = event.getY();
					break;
				case MotionEvent.ACTION_MOVE:
					if (scaleDetector == null || !scaleDetector.isInProgress()) {
						float dx = event.getX() - lastTouchX;
						float dy = event.getY() - lastTouchY;
						translateX += dx;
						translateY += dy;
						clampTranslation();
						invalidate();
					}
					lastTouchX = event.getX();
					lastTouchY = event.getY();
					break;
			}
			return true;
		}

		@Override
		protected void onDraw(Canvas canvas) {
			super.onDraw(canvas);
			if (bitmap == null) return;

			drawMatrix.reset();
			drawMatrix.postScale(currentScale, currentScale);
			drawMatrix.postTranslate(translateX, translateY);
			canvas.drawBitmap(bitmap, drawMatrix, bitmapPaint);

			RectF box = getCropBoxRect();
			canvas.save();
			clipPath.reset();
			clipPath.addRect(box, Path.Direction.CW);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				canvas.clipOutPath(clipPath);
			} else {
				canvas.clipPath(clipPath, android.graphics.Region.Op.DIFFERENCE);
			}
			canvas.drawRect(0, 0, getWidth(), getHeight(), overlayPaint);
			canvas.restore();

			canvas.drawRect(box, borderPaint);
		}

		Bitmap extractCroppedBitmap(int outW, int outH) {
			if (bitmap == null || getWidth() <= 0 || getHeight() <= 0) return null;
			RectF box = getCropBoxRect();

			float leftInBmp = (box.left - translateX) / currentScale;
			float topInBmp = (box.top - translateY) / currentScale;
			float wInBmp = box.width() / currentScale;
			float hInBmp = box.height() / currentScale;

			int x = Math.max(0, Math.round(leftInBmp));
			int y = Math.max(0, Math.round(topInBmp));
			int w = Math.min(Math.round(wInBmp), bitmap.getWidth() - x);
			int h = Math.min(Math.round(hInBmp), bitmap.getHeight() - y);
			if (w <= 0 || h <= 0) return null;

			Bitmap sub = Bitmap.createBitmap(bitmap, x, y, w, h);
			return Bitmap.createScaledBitmap(sub, outW, outH, true);
		}
	}

	private static class CircleCropView extends View {
		private final Bitmap bitmap;
		private final Drawable gifDrawable;
		private final int sourceWidth;
		private final int sourceHeight;
		private final Matrix drawMatrix = new Matrix();
		private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
		private final Paint overlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final Path clipPath = new Path();
		private ScaleGestureDetector scaleDetector;

		private float currentScale = 1f;
		private float minScale = 1f;
		private float translateX = 0f;
		private float translateY = 0f;
		private float lastTouchX = 0f;
		private float lastTouchY = 0f;
		private boolean initialized = false;

		CircleCropView(Context context, Bitmap bitmap) {
			super(context);
			this.bitmap = bitmap;
			this.gifDrawable = null;
			this.sourceWidth = bitmap != null ? bitmap.getWidth() : 0;
			this.sourceHeight = bitmap != null ? bitmap.getHeight() : 0;
			initCommon(context);
		}

		CircleCropView(Context context, Drawable gifDrawable, int actualW, int actualH) {
			super(context);
			this.bitmap = null;
			this.gifDrawable = gifDrawable;
			int w = actualW > 0 ? actualW : (gifDrawable != null ? gifDrawable.getIntrinsicWidth() : 0);
			int h = actualH > 0 ? actualH : (gifDrawable != null ? gifDrawable.getIntrinsicHeight() : 0);
			if (w <= 0) w = 512;
			if (h <= 0) h = 512;
			this.sourceWidth = w;
			this.sourceHeight = h;

			if (gifDrawable != null) {
				gifDrawable.setBounds(0, 0, this.sourceWidth, this.sourceHeight);
				gifDrawable.setCallback(new Drawable.Callback() {
					@Override
					public void invalidateDrawable(@NonNull Drawable who) {
						invalidate();
					}

					@Override
					public void scheduleDrawable(@NonNull Drawable who, @NonNull Runnable what, long when) {
						postDelayed(what, Math.max(0L, when - SystemClock.uptimeMillis()));
					}

					@Override
					public void unscheduleDrawable(@NonNull Drawable who, @NonNull Runnable what) {
						removeCallbacks(what);
					}
				});
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && gifDrawable instanceof AnimatedImageDrawable) {
					((AnimatedImageDrawable) gifDrawable).start();
				}
			}
			initCommon(context);
		}

		private void initCommon(Context context) {
			overlayPaint.setColor(Color.parseColor("#B3000000"));
			borderPaint.setColor(Color.parseColor("#38BDF8"));
			borderPaint.setStyle(Paint.Style.STROKE);
			borderPaint.setStrokeWidth(2f * context.getResources().getDisplayMetrics().density);

			scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
				@Override
				public boolean onScale(ScaleGestureDetector detector) {
					float nextScale = currentScale * detector.getScaleFactor();
					nextScale = Math.max(minScale, Math.min(minScale * 4f, nextScale));
					float factor = nextScale / currentScale;
					currentScale = nextScale;
					translateX = detector.getFocusX() - factor * (detector.getFocusX() - translateX);
					translateY = detector.getFocusY() - factor * (detector.getFocusY() - translateY);
					clampTranslation();
					invalidate();
					return true;
				}
			});
		}

		void stopGifAnimation() {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && gifDrawable instanceof AnimatedImageDrawable) {
				((AnimatedImageDrawable) gifDrawable).stop();
			}
		}

		private float getCropRadius() {
			return Math.min(getWidth(), getHeight()) * 0.40f;
		}

		@Override
		protected void onSizeChanged(int w, int h, int oldw, int oldh) {
			super.onSizeChanged(w, h, oldw, oldh);
			if (!initialized && w > 0 && h > 0 && sourceWidth > 0 && sourceHeight > 0) {
				initialized = true;
				float cropDiameter = getCropRadius() * 2f;
				float sx = cropDiameter / sourceWidth;
				float sy = cropDiameter / sourceHeight;
				minScale = Math.max(sx, sy);
				currentScale = minScale;
				translateX = (w - sourceWidth * currentScale) / 2f;
				translateY = (h - sourceHeight * currentScale) / 2f;
				clampTranslation();
			}
		}

		private void clampTranslation() {
			if (sourceWidth <= 0 || sourceHeight <= 0) return;
			float r = getCropRadius();
			float cx = getWidth() / 2f;
			float cy = getHeight() / 2f;
			float imgW = sourceWidth * currentScale;
			float imgH = sourceHeight * currentScale;

			float maxTx = cx - r;
			float minTx = (cx + r) - imgW;
			float maxTy = cy - r;
			float minTy = (cy + r) - imgH;

			translateX = Math.max(minTx, Math.min(maxTx, translateX));
			translateY = Math.max(minTy, Math.min(maxTy, translateY));
		}

		@Override
		public boolean onTouchEvent(MotionEvent event) {
			if (scaleDetector != null) {
				scaleDetector.onTouchEvent(event);
			}
			switch (event.getActionMasked()) {
				case MotionEvent.ACTION_DOWN:
					lastTouchX = event.getX();
					lastTouchY = event.getY();
					break;
				case MotionEvent.ACTION_MOVE:
					if (scaleDetector == null || !scaleDetector.isInProgress()) {
						float dx = event.getX() - lastTouchX;
						float dy = event.getY() - lastTouchY;
						translateX += dx;
						translateY += dy;
						clampTranslation();
						invalidate();
					}
					lastTouchX = event.getX();
					lastTouchY = event.getY();
					break;
			}
			return true;
		}

		@Override
		protected void onDraw(Canvas canvas) {
			super.onDraw(canvas);
			if (sourceWidth <= 0 || sourceHeight <= 0) return;

			drawMatrix.reset();
			drawMatrix.postScale(currentScale, currentScale);
			drawMatrix.postTranslate(translateX, translateY);

			if (bitmap != null) {
				canvas.drawBitmap(bitmap, drawMatrix, bitmapPaint);
			} else if (gifDrawable != null) {
				canvas.save();
				canvas.concat(drawMatrix);
				gifDrawable.draw(canvas);
				canvas.restore();
			}

			float cx = getWidth() / 2f;
			float cy = getHeight() / 2f;
			float r = getCropRadius();

			canvas.save();
			clipPath.reset();
			clipPath.addCircle(cx, cy, r, Path.Direction.CW);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				canvas.clipOutPath(clipPath);
			} else {
				canvas.clipPath(clipPath, android.graphics.Region.Op.DIFFERENCE);
			}
			canvas.drawRect(0, 0, getWidth(), getHeight(), overlayPaint);
			canvas.restore();

			canvas.drawCircle(cx, cy, r, borderPaint);
		}

		Rect extractGifCropRect() {
			if (sourceWidth <= 0 || sourceHeight <= 0 || getWidth() <= 0 || getHeight() <= 0) {
				return null;
			}
			float r = getCropRadius();
			float cx = getWidth() / 2f;
			float cy = getHeight() / 2f;

			float leftInSrc = (cx - r - translateX) / currentScale;
			float topInSrc = (cy - r - translateY) / currentScale;
			float sideInSrc = (2f * r) / currentScale;

			int x = Math.max(0, Math.round(leftInSrc));
			int y = Math.max(0, Math.round(topInSrc));
			int side = Math.min(Math.round(sideInSrc), Math.min(sourceWidth - x, sourceHeight - y));
			if (side <= 0) return null;

			return new Rect(x, y, x + side, y + side);
		}

		Bitmap extractCroppedSquareBitmap(int outputSize) {
			if (bitmap == null || getWidth() <= 0 || getHeight() <= 0) return null;
			float r = getCropRadius();
			float cx = getWidth() / 2f;
			float cy = getHeight() / 2f;

			float leftInBmp = (cx - r - translateX) / currentScale;
			float topInBmp = (cy - r - translateY) / currentScale;
			float sideInBmp = (2f * r) / currentScale;

			int x = Math.max(0, Math.round(leftInBmp));
			int y = Math.max(0, Math.round(topInBmp));
			int side = Math.min(Math.round(sideInBmp), Math.min(bitmap.getWidth() - x, bitmap.getHeight() - y));
			if (side <= 0) return null;

			Bitmap sub = Bitmap.createBitmap(bitmap, x, y, side, side);
			return Bitmap.createScaledBitmap(sub, outputSize, outputSize, true);
		}
	}

	@Override
	protected void onDestroy() {
		DongflixToast.dismissCurrent();
		super.onDestroy();
	}
}
