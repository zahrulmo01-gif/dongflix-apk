package com.dongflix;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DonationActivity extends AppCompatActivity {

	private static final String TAG = "DonationActivity";

	private String userKey = "";
	private String displayName = "Pengguna";
	private String userEmail = "";
	private String baseQrisPayload = QrisDonationHelper.DEFAULT_QRIS_PAYLOAD;
	private long selectedNominal = 10000L;
	private Bitmap currentQrBitmap;

	private LinearLayout verifiedBanner;
	private TextView tvHeroTotal;
	private TextView tvHeroBadge;
	private LinearLayout adminPendingSection;
	private LinearLayout adminPendingList;
	private boolean isAdminAccount = false;
	private ImageView ivQr;
	private TextView tvQrNominal;
	private TextView tvUploadLabel;
	private ProgressBar uploadProgress;
	private LinearLayout historyContainer;
	private SkeletonPlaceholderHelper skeletonHelper;
	private ValueEventListener userDonationListener;
	private DatabaseReference userRef;

	public static void open(Activity activity, String userKey, String displayName, String email) {
		Intent intent = new Intent(activity, DonationActivity.class);
		intent.putExtra("userKey", userKey != null ? userKey : "");
		intent.putExtra("displayName", displayName != null ? displayName : "");
		intent.putExtra("email", email != null ? email : "");
		activity.startActivity(intent);
	}

	private Typeface outfitFont;

	private Typeface getOutfitTypeface() {
		if (outfitFont != null) return outfitFont;
		outfitFont = FontHelper.getRegular(this);
		return outfitFont;
	}

	@Override
	protected void onCreate(@Nullable Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().setStatusBarColor(Color.parseColor("#070A10"));
			getWindow().setNavigationBarColor(Color.parseColor("#070A10"));
		}

		userKey = getIntent().getStringExtra("userKey");
		displayName = getIntent().getStringExtra("displayName");
		userEmail = getIntent().getStringExtra("email");

		FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
		if (fu != null) {
			if (userEmail == null || userEmail.trim().isEmpty()) {
				userEmail = fu.getEmail() != null ? fu.getEmail() : "";
			}
			if (userKey == null || userKey.trim().isEmpty()) {
				userKey = !userEmail.isEmpty()
					? userEmail.toLowerCase(Locale.US).trim().replace(".", ",")
					: fu.getUid();
			}
			if (displayName == null || displayName.trim().isEmpty()) {
				displayName = fu.getDisplayName() != null && !fu.getDisplayName().isEmpty()
					? fu.getDisplayName()
					: "Pengguna";
			}
		}
		if (userKey == null) userKey = "";
		if (displayName == null || displayName.trim().isEmpty()) displayName = "Pengguna";
		if (userEmail == null) userEmail = "";

		buildUi();
		loadRemoteQrisIfAny();
		attachDonationListener();
	}

	private void buildUi() {
		float d = getResources().getDisplayMetrics().density;
		int accent = ThemeAccentHelper.getPrimaryColor(this);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#070A10"));
		root.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Top App Bar
		LinearLayout header = new LinearLayout(this);
		header.setOrientation(LinearLayout.HORIZONTAL);
		header.setGravity(Gravity.CENTER_VERTICAL);
		header.setPadding((int) (16 * d), (int) (12 * d), (int) (16 * d), (int) (12 * d));
		header.setBackgroundColor(Color.parseColor("#0B0F17"));

		FrameLayout btnBack = new FrameLayout(this);
		int backSz = (int) (38 * d);
		LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(backSz, backSz);
		backLp.rightMargin = (int) (12 * d);
		btnBack.setLayoutParams(backLp);
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#141B29"));
		backBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1CFFFFFF"));
		btnBack.setBackground(backBg);
		ImageView ivBack = new ImageView(this);
		FrameLayout.LayoutParams bIcLp = new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.CENTER);
		ivBack.setLayoutParams(bIcLp);
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnBack.addView(ivBack);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				finish();
			}
		});
		header.addView(btnBack);

		LinearLayout titleCol = new LinearLayout(this);
		titleCol.setOrientation(LinearLayout.VERTICAL);
		titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvHeaderTitle = new TextView(this);
		tvHeaderTitle.setText("Donasi Dongflix");
		tvHeaderTitle.setTextColor(Color.WHITE);
		tvHeaderTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		tvHeaderTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		titleCol.addView(tvHeaderTitle);

		TextView tvHeaderSub = new TextView(this);
		tvHeaderSub.setText("Dukung server & buka lencana donatur");
		tvHeaderSub.setTextColor(Color.parseColor("#94A3B8"));
		tvHeaderSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvHeaderSub.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		titleCol.addView(tvHeaderSub);
		header.addView(titleCol);
		root.addView(header);

		View headerDivider = new View(this);
		headerDivider.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d))));
		headerDivider.setBackgroundColor(Color.parseColor("#14FFFFFF"));
		root.addView(headerDivider);

		ScrollView scroll = new ScrollView(this);
		scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
		scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);

		LinearLayout body = new LinearLayout(this);
		body.setOrientation(LinearLayout.VERTICAL);
		body.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (32 * d));

		// Hero Summary Card
		LinearLayout heroCard = new LinearLayout(this);
		heroCard.setOrientation(LinearLayout.VERTICAL);
		heroCard.setPadding((int) (18 * d), (int) (16 * d), (int) (18 * d), (int) (16 * d));
		LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		heroLp.bottomMargin = (int) (14 * d);
		heroCard.setLayoutParams(heroLp);
		GradientDrawable heroBg = new GradientDrawable(
			GradientDrawable.Orientation.TL_BR,
			new int[]{Color.parseColor("#132238"), Color.parseColor("#0F1522")}
		);
		heroBg.setCornerRadius(18 * d);
		heroBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#2A38BDF8"));
		heroCard.setBackground(heroBg);

		LinearLayout heroTop = new LinearLayout(this);
		heroTop.setOrientation(LinearLayout.HORIZONTAL);
		heroTop.setGravity(Gravity.CENTER_VERTICAL);

		TextView tvHeroLbl = new TextView(this);
		tvHeroLbl.setText("Kontribusi Terverifikasi");
		tvHeroLbl.setTextColor(Color.parseColor("#94A3B8"));
		tvHeroLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvHeroLbl.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvHeroLbl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		heroTop.addView(tvHeroLbl);

		tvHeroBadge = new TextView(this);
		tvHeroBadge.setText("Standar");
		tvHeroBadge.setTextColor(Color.parseColor("#CBD5E1"));
		tvHeroBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		tvHeroBadge.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvHeroBadge.setPadding((int) (10 * d), (int) (3 * d), (int) (10 * d), (int) (3 * d));
		GradientDrawable hbBg = new GradientDrawable();
		hbBg.setColor(Color.parseColor("#1E293B"));
		hbBg.setCornerRadius(999f);
		tvHeroBadge.setBackground(hbBg);
		heroTop.addView(tvHeroBadge);
		heroCard.addView(heroTop);

		tvHeroTotal = new TextView(this);
		tvHeroTotal.setText("Rp 0");
		tvHeroTotal.setTextColor(Color.WHITE);
		tvHeroTotal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f);
		tvHeroTotal.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		LinearLayout.LayoutParams htValLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		htValLp.topMargin = (int) (4 * d);
		tvHeroTotal.setLayoutParams(htValLp);
		heroCard.addView(tvHeroTotal);

		verifiedBanner = new LinearLayout(this);
		verifiedBanner.setOrientation(LinearLayout.HORIZONTAL);
		verifiedBanner.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams vbLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		vbLp.topMargin = (int) (10 * d);
		verifiedBanner.setLayoutParams(vbLp);
		verifiedBanner.setVisibility(View.GONE);

		ShimmerIconView ivVer = new ShimmerIconView(this);
		LinearLayout.LayoutParams ivVerLp = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
		ivVerLp.rightMargin = (int) (8 * d);
		ivVer.setLayoutParams(ivVerLp);
		ivVer.setImageResource(R.drawable.ic_verified_blue);
		verifiedBanner.addView(ivVer);

		TextView tvVerInfo = new TextView(this);
		tvVerInfo.setText("Lencana centang biru, ikon eksklusif & shimmer nama aktif.");
		tvVerInfo.setTextColor(Color.parseColor("#BAE6FD"));
		tvVerInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvVerInfo.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		verifiedBanner.addView(tvVerInfo);
		heroCard.addView(verifiedBanner);

		body.addView(heroCard);

		// Admin Pending Donations Section
		adminPendingSection = createCard(d);
		adminPendingSection.setVisibility(View.GONE);
		LinearLayout.LayoutParams apLp = (LinearLayout.LayoutParams) adminPendingSection.getLayoutParams();
		apLp.bottomMargin = (int) (14 * d);
		adminPendingSection.setLayoutParams(apLp);

		TextView tvAdminTitle = new TextView(this);
		tvAdminTitle.setText("Antrean Konfirmasi Admin");
		tvAdminTitle.setTextColor(Color.parseColor("#FDE047"));
		tvAdminTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvAdminTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		adminPendingSection.addView(tvAdminTitle);

		adminPendingList = new LinearLayout(this);
		adminPendingList.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams aplLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		aplLp.topMargin = (int) (10 * d);
		adminPendingList.setLayoutParams(aplLp);
		adminPendingSection.addView(adminPendingList);
		body.addView(adminPendingSection);

		// Card Nominal (Horizontal Chips + Custom Input)
		LinearLayout nomCard = createCard(d);
		LinearLayout.LayoutParams ncLp = (LinearLayout.LayoutParams) nomCard.getLayoutParams();
		ncLp.bottomMargin = (int) (14 * d);
		nomCard.setLayoutParams(ncLp);

		TextView tvNomTitle = new TextView(this);
		tvNomTitle.setText("Nominal Donasi");
		tvNomTitle.setTextColor(Color.WHITE);
		tvNomTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tvNomTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		nomCard.addView(tvNomTitle);

		TextView tvNomSub = new TextView(this);
		tvNomSub.setText("Pilih nominal cepat atau masukkan angka sendiri (min. Rp 1.000).");
		tvNomSub.setTextColor(Color.parseColor("#94A3B8"));
		tvNomSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvNomSub.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams nsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		nsLp.topMargin = (int) (3 * d);
		nsLp.bottomMargin = (int) (12 * d);
		tvNomSub.setLayoutParams(nsLp);
		nomCard.addView(tvNomSub);

		final long[] presets = new long[]{5000L, 10000L, 25000L, 50000L, 100000L};
		final String[] presetLabels = new String[]{"Rp 5rb", "Rp 10rb", "Rp 25rb", "Rp 50rb", "Rp 100rb"};
		final List<TextView> chipViews = new ArrayList<>();

		HorizontalScrollView chipsScroll = new HorizontalScrollView(this);
		chipsScroll.setHorizontalScrollBarEnabled(false);
		chipsScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);

		LinearLayout chipsRow = new LinearLayout(this);
		chipsRow.setOrientation(LinearLayout.HORIZONTAL);

		final EditText etNominal = new EditText(this);
		etNominal.setText(String.valueOf(selectedNominal));
		etNominal.setHint("Nominal custom (min. 1000)");
		etNominal.setHintTextColor(Color.parseColor("#64748B"));
		etNominal.setTextColor(Color.WHITE);
		etNominal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		etNominal.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		etNominal.setInputType(InputType.TYPE_CLASS_NUMBER);
		etNominal.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
		GradientDrawable etBg = new GradientDrawable();
		etBg.setColor(Color.parseColor("#0A0E17"));
		etBg.setCornerRadius(12 * d);
		etBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1AFFFFFF"));
		etNominal.setBackground(etBg);
		LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		etLp.topMargin = (int) (12 * d);
		etNominal.setLayoutParams(etLp);

		final Runnable refreshChipStyles = new Runnable() {
			@Override
			public void run() {
				for (int i = 0; i < chipViews.size(); i++) {
					TextView tv = chipViews.get(i);
					boolean active = presets[i] == selectedNominal;
					GradientDrawable bg = new GradientDrawable();
					bg.setCornerRadius(999f);
					bg.setColor(active ? accent : Color.parseColor("#161C29"));
					bg.setStroke(Math.max(1, (int) (1 * d)), active ? accent : Color.parseColor("#1AFFFFFF"));
					tv.setBackground(bg);
					tv.setTextColor(active ? Color.WHITE : Color.parseColor("#CBD5E1"));
					tv.setTypeface(active ? FontHelper.getBold(DonationActivity.this) : getOutfitTypeface());
				}
			}
		};

		for (int i = 0; i < presets.length; i++) {
			final long val = presets[i];
			TextView chip = new TextView(this);
			chip.setText(presetLabels[i]);
			chip.setGravity(Gravity.CENTER);
			chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			chip.setPadding((int) (14 * d), (int) (8 * d), (int) (14 * d), (int) (8 * d));
			LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			if (i < presets.length - 1) cLp.rightMargin = (int) (8 * d);
			chip.setLayoutParams(cLp);
			chip.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					selectedNominal = val;
					etNominal.setText(String.valueOf(val));
					etNominal.setSelection(etNominal.getText().length());
					refreshChipStyles.run();
					updateQrCode();
				}
			});
			chipViews.add(chip);
			chipsRow.addView(chip);
		}
		chipsScroll.addView(chipsRow);
		nomCard.addView(chipsScroll);
		nomCard.addView(etNominal);
		body.addView(nomCard);

		etNominal.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
			@Override
			public void afterTextChanged(Editable s) {
				try {
					long v = Long.parseLong(s.toString().trim());
					if (v >= 1000L) {
						selectedNominal = v;
						refreshChipStyles.run();
						updateQrCode();
					}
				} catch (Exception ignored) {}
			}
		});
		refreshChipStyles.run();

		// Card QRIS
		LinearLayout qrisCard = createCard(d);
		qrisCard.setGravity(Gravity.CENTER_HORIZONTAL);
		LinearLayout.LayoutParams qcLp = (LinearLayout.LayoutParams) qrisCard.getLayoutParams();
		qcLp.bottomMargin = (int) (14 * d);
		qrisCard.setLayoutParams(qcLp);

		TextView tvMerchant = new TextView(this);
		tvMerchant.setText(QrisDonationHelper.MERCHANT_DISPLAY_NAME);
		tvMerchant.setTextColor(Color.WHITE);
		tvMerchant.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvMerchant.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvMerchant.setGravity(Gravity.CENTER);
		qrisCard.addView(tvMerchant);

		TextView tvNmid = new TextView(this);
		tvNmid.setText("QRIS • NMID " + QrisDonationHelper.MERCHANT_NMID);
		tvNmid.setTextColor(Color.parseColor("#94A3B8"));
		tvNmid.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvNmid.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvNmid.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams nmLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		nmLp.topMargin = (int) (2 * d);
		nmLp.bottomMargin = (int) (14 * d);
		tvNmid.setLayoutParams(nmLp);
		qrisCard.addView(tvNmid);

		FrameLayout qrBox = new FrameLayout(this);
		int qrWrapPx = (int) (216 * d);
		qrBox.setLayoutParams(new LinearLayout.LayoutParams(qrWrapPx, qrWrapPx));
		qrBox.setPadding((int) (12 * d), (int) (12 * d), (int) (12 * d), (int) (12 * d));
		GradientDrawable qrWrapBg = new GradientDrawable();
		qrWrapBg.setColor(Color.WHITE);
		qrWrapBg.setCornerRadius(16 * d);
		qrBox.setBackground(qrWrapBg);

		ivQr = new ImageView(this);
		ivQr.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		qrBox.addView(ivQr);
		qrisCard.addView(qrBox);

		tvQrNominal = new TextView(this);
		tvQrNominal.setTextColor(Color.parseColor("#38BDF8"));
		tvQrNominal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvQrNominal.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvQrNominal.setPadding((int) (14 * d), (int) (5 * d), (int) (14 * d), (int) (5 * d));
		GradientDrawable qnBg = new GradientDrawable();
		qnBg.setColor(Color.parseColor("#1438BDF8"));
		qnBg.setCornerRadius(999f);
		tvQrNominal.setBackground(qnBg);
		LinearLayout.LayoutParams qnLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		qnLp.topMargin = (int) (12 * d);
		tvQrNominal.setLayoutParams(qnLp);
		qrisCard.addView(tvQrNominal);

		TextView tvHintScan = new TextView(this);
		tvHintScan.setText("Scan dengan DANA, OVO, GoPay, ShopeePay, atau m-Banking lalu unggah bukti transfer.");
		tvHintScan.setTextColor(Color.parseColor("#94A3B8"));
		tvHintScan.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvHintScan.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvHintScan.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams hsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		hsLp.topMargin = (int) (10 * d);
		hsLp.bottomMargin = (int) (14 * d);
		tvHintScan.setLayoutParams(hsLp);
		qrisCard.addView(tvHintScan);

		LinearLayout btnRow = new LinearLayout(this);
		btnRow.setOrientation(LinearLayout.HORIZONTAL);
		btnRow.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		TextView btnSaveQr = new TextView(this);
		btnSaveQr.setText("Simpan QRIS");
		btnSaveQr.setTextColor(Color.WHITE);
		btnSaveQr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		btnSaveQr.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		btnSaveQr.setGravity(Gravity.CENTER);
		btnSaveQr.setPadding(0, (int) (12 * d), 0, (int) (12 * d));
		GradientDrawable saveBg = new GradientDrawable();
		saveBg.setColor(Color.parseColor("#182030"));
		saveBg.setCornerRadius(12 * d);
		saveBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1CFFFFFF"));
		btnSaveQr.setBackground(saveBg);
		LinearLayout.LayoutParams sqLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f);
		sqLp.rightMargin = (int) (8 * d);
		btnSaveQr.setLayoutParams(sqLp);
		btnSaveQr.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				boolean ok = QrisDonationHelper.saveQrisCardToGallery(DonationActivity.this, currentQrBitmap, selectedNominal);
				DongflixToast.show(DonationActivity.this, ok ? "QRIS disimpan ke Galeri (Pictures/Dongflix)" : "Gagal menyimpan QRIS");
			}
		});
		btnRow.addView(btnSaveQr);

		LinearLayout btnUpload = new LinearLayout(this);
		btnUpload.setOrientation(LinearLayout.HORIZONTAL);
		btnUpload.setGravity(Gravity.CENTER);
		btnUpload.setPadding((int) (12 * d), (int) (12 * d), (int) (12 * d), (int) (12 * d));
		GradientDrawable upBg = new GradientDrawable();
		upBg.setColor(Color.parseColor("#0095F6"));
		upBg.setCornerRadius(12 * d);
		btnUpload.setBackground(upBg);
		btnUpload.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.35f));

		uploadProgress = new ProgressBar(this);
		int pbSz = (int) (16 * d);
		LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(pbSz, pbSz);
		pbLp.rightMargin = (int) (6 * d);
		uploadProgress.setLayoutParams(pbLp);
		uploadProgress.setVisibility(View.GONE);
		btnUpload.addView(uploadProgress);

		tvUploadLabel = new TextView(this);
		tvUploadLabel.setText("Upload Bukti");
		tvUploadLabel.setTextColor(Color.WHITE);
		tvUploadLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvUploadLabel.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		btnUpload.addView(tvUploadLabel);

		btnUpload.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (uploadProgress.getVisibility() == View.VISIBLE) return;
				Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
				pick.setType("image/*");
				startActivityForResult(Intent.createChooser(pick, "Pilih Bukti Transfer"), QrisDonationHelper.REQ_PICK_DONATION_PROOF);
			}
		});
		btnRow.addView(btnUpload);
		qrisCard.addView(btnRow);
		body.addView(qrisCard);

		// Card Keunggulan Donatur
		LinearLayout perksCard = createCard(d);
		LinearLayout.LayoutParams pkLp = (LinearLayout.LayoutParams) perksCard.getLayoutParams();
		pkLp.bottomMargin = (int) (14 * d);
		perksCard.setLayoutParams(pkLp);

		TextView tvPerksTitle = new TextView(this);
		tvPerksTitle.setText("Keuntungan Donatur");
		tvPerksTitle.setTextColor(Color.WHITE);
		tvPerksTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tvPerksTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		perksCard.addView(tvPerksTitle);

		String[] perks = new String[]{
			"Lencana centang biru di profil, chat global, komentar & leaderboard",
			"Akses penuh ke semua 12 ikon aplikasi eksklusif di Pengaturan",
			"Warna nama dengan efek shimmer di Edit Profil",
			"Masuk daftar Leaderboard Donasi & bantu biaya server"
		};
		for (int i = 0; i < perks.length; i++) {
			LinearLayout pRow = new LinearLayout(this);
			pRow.setOrientation(LinearLayout.HORIZONTAL);
			pRow.setGravity(Gravity.CENTER_VERTICAL);
			LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			prLp.topMargin = (i == 0 ? (int) (10 * d) : (int) (8 * d));
			pRow.setLayoutParams(prLp);

			View dot = new View(this);
			int dotSz = (int) (6 * d);
			LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(dotSz, dotSz);
			dLp.rightMargin = (int) (10 * d);
			dot.setLayoutParams(dLp);
			GradientDrawable dotBg = new GradientDrawable();
			dotBg.setShape(GradientDrawable.OVAL);
			dotBg.setColor(accent);
			dot.setBackground(dotBg);
			pRow.addView(dot);

			TextView tvPerk = new TextView(this);
			tvPerk.setText(perks[i]);
			tvPerk.setTextColor(Color.parseColor("#E2E8F0"));
			tvPerk.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			tvPerk.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvPerk.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			pRow.addView(tvPerk);
			perksCard.addView(pRow);
		}
		body.addView(perksCard);

		// Riwayat Donasi
		TextView tvHistTitle = new TextView(this);
		tvHistTitle.setText("Riwayat Donasi");
		tvHistTitle.setTextColor(Color.WHITE);
		tvHistTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvHistTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		LinearLayout.LayoutParams htLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		htLp.bottomMargin = (int) (8 * d);
		tvHistTitle.setLayoutParams(htLp);
		body.addView(tvHistTitle);

		historyContainer = new LinearLayout(this);
		historyContainer.setOrientation(LinearLayout.VERTICAL);
		historyContainer.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		skeletonHelper = new SkeletonPlaceholderHelper();
		historyContainer.addView(skeletonHelper.createListSkeleton(this, 3, true));
		skeletonHelper.start();
		body.addView(historyContainer);

		scroll.addView(body);
		root.addView(scroll);
		setContentView(root);
		updateQrCode();
	}

	private LinearLayout createCard(float d) {
		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (16 * d));
		card.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#101520"));
		bg.setCornerRadius(16 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#18FFFFFF"));
		card.setBackground(bg);
		return card;
	}

	private void updateQrCode() {
		if (ivQr == null) return;
		String dynamicPayload = QrisDonationHelper.buildDynamicQris(baseQrisPayload, selectedNominal);
		currentQrBitmap = QrisDonationHelper.generateQrBitmap(dynamicPayload, 640);
		if (currentQrBitmap != null) {
			ivQr.setImageBitmap(currentQrBitmap);
		}
		if (tvQrNominal != null) {
			tvQrNominal.setText(QrisDonationHelper.formatRupiah(selectedNominal));
		}
	}

	private void loadRemoteQrisIfAny() {
		FirebaseDatabase.getInstance().getReference("settings")
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot snapshot) {
					if (isFinishing() || isDestroyed()) return;
					String p = snapshot.child("qris_payload").getValue() != null
						? snapshot.child("qris_payload").getValue().toString().trim()
						: (snapshot.child("qris_code").getValue() != null
							? snapshot.child("qris_code").getValue().toString().trim() : "");
					if (!p.isEmpty()) {
						baseQrisPayload = p;
						updateQrCode();
					}
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private void attachDonationListener() {
		if (userKey == null || userKey.trim().isEmpty()) {
			renderDonationHistory(new ArrayList<DataSnapshot>());
			return;
		}
		userRef = FirebaseDatabase.getInstance().getReference("users").child(userKey);
		userDonationListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snapshot) {
				if (isFinishing() || isDestroyed()) return;
				boolean isDonatur = Boolean.TRUE.equals(snapshot.child("isDonatur").getValue(Boolean.class));
				long totalDonatur = parseLongSafe(snapshot.child("donaturNominal").getValue());
				if (tvHeroTotal != null) {
					tvHeroTotal.setText(QrisDonationHelper.formatRupiah(totalDonatur));
				}
				if (tvHeroBadge != null) {
					tvHeroBadge.setText(isDonatur ? "Donatur Aktif" : "Standar");
					tvHeroBadge.setTextColor(isDonatur ? Color.parseColor("#38BDF8") : Color.parseColor("#CBD5E1"));
				}
				if (verifiedBanner != null) {
					verifiedBanner.setVisibility(isDonatur ? View.VISIBLE : View.GONE);
				}
				String stUser = snapshot.child("status").getValue() != null ? snapshot.child("status").getValue().toString().trim() : "";
				isAdminAccount = "zahrulms01@gmail.com".equalsIgnoreCase(userEmail.trim()) || "admin".equalsIgnoreCase(stUser);
				if (isAdminAccount) {
					loadAdminPendingDonations();
				} else if (adminPendingSection != null) {
					adminPendingSection.setVisibility(View.GONE);
				}
				long nowMs = System.currentTimeMillis();
				long maxPendingMs = 24L * 60L * 60L * 1000L;
				List<DataSnapshot> list = new ArrayList<>();
				for (DataSnapshot item : snapshot.child("donations").getChildren()) {
					long ts = parseLongSafe(item.child("timestamp").getValue());
					String st = item.child("status").getValue() != null ? item.child("status").getValue().toString() : "pending";
					if ("pending".equalsIgnoreCase(st) && ts > 0L && (nowMs - ts) > maxPendingMs && item.getKey() != null) {
						userRef.child("donations").child(item.getKey()).child("status").setValue("cancelled");
					}
					list.add(item);
				}
				Collections.sort(list, new Comparator<DataSnapshot>() {
					@Override
					public int compare(DataSnapshot a, DataSnapshot b) {
						long ta = parseLongSafe(a.child("timestamp").getValue());
						long tb = parseLongSafe(b.child("timestamp").getValue());
						return Long.compare(tb, ta);
					}
				});
				renderDonationHistory(list);
			}
			@Override public void onCancelled(@NonNull DatabaseError error) {}
		};
		userRef.addValueEventListener(userDonationListener);
	}

	private void loadAdminPendingDonations() {
		if (adminPendingSection == null || adminPendingList == null) return;
		final float d = getResources().getDisplayMetrics().density;
		FirebaseDatabase.getInstance().getReference("pending_donations")
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snapshot) {
					if (isFinishing() || isDestroyed()) return;
					adminPendingList.removeAllViews();
					int pendingCount = 0;
					SimpleDateFormat sdf = new SimpleDateFormat("dd MMM • HH:mm", new Locale("id", "ID"));
					for (DataSnapshot dSnap : snapshot.getChildren()) {
						final String pendingKey = dSnap.getKey();
						if (pendingKey == null) continue;
						String st = dSnap.child("status").getValue() != null ? dSnap.child("status").getValue().toString().trim() : "pending";
						if (!"pending".equalsIgnoreCase(st)) continue;
						final String uKey = dSnap.child("userKey").getValue() != null ? dSnap.child("userKey").getValue().toString().trim() : "";
						final String donId = dSnap.child("donId").getValue() != null ? dSnap.child("donId").getValue().toString().trim() : "";
						if (uKey.isEmpty() || donId.isEmpty()) continue;
						String uName = dSnap.child("name").getValue() != null ? dSnap.child("name").getValue().toString().trim() : uKey.replace(",", ".");
						String uEmail = dSnap.child("email").getValue() != null ? dSnap.child("email").getValue().toString().trim() : uKey.replace(",", ".");
						final long nominal = parseLongSafe(dSnap.child("nominal").getValue());
						long ts = parseLongSafe(dSnap.child("timestamp").getValue());
						final String proofUrl = dSnap.child("proofUrl").getValue() != null ? dSnap.child("proofUrl").getValue().toString().trim() : "";
						pendingCount++;

							LinearLayout row = new LinearLayout(DonationActivity.this);
							row.setOrientation(LinearLayout.VERTICAL);
							row.setPadding((int) (12 * d), (int) (11 * d), (int) (12 * d), (int) (11 * d));
							GradientDrawable rBg = new GradientDrawable();
							rBg.setColor(Color.parseColor("#161C29"));
							rBg.setCornerRadius(12 * d);
							rBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
							row.setBackground(rBg);
							LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
							rLp.bottomMargin = (int) (8 * d);
							row.setLayoutParams(rLp);

							TextView tvInfo = new TextView(DonationActivity.this);
							tvInfo.setText(uName + " • " + QrisDonationHelper.formatRupiah(nominal));
							tvInfo.setTextColor(Color.WHITE);
							tvInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
							tvInfo.setTypeface(FontHelper.getBold(DonationActivity.this), Typeface.BOLD);
							row.addView(tvInfo);

							TextView tvMeta = new TextView(DonationActivity.this);
							tvMeta.setText(uEmail + (ts > 0 ? (" • " + sdf.format(new Date(ts))) : ""));
							tvMeta.setTextColor(Color.parseColor("#94A3B8"));
							tvMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
							row.addView(tvMeta);

							LinearLayout btnRow = new LinearLayout(DonationActivity.this);
							btnRow.setOrientation(LinearLayout.HORIZONTAL);
							btnRow.setGravity(Gravity.CENTER_VERTICAL);
							LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
							brLp.topMargin = (int) (8 * d);
							btnRow.setLayoutParams(brLp);

							if (!proofUrl.isEmpty()) {
								TextView btnProof = new TextView(DonationActivity.this);
								btnProof.setText("Bukti");
								btnProof.setTextColor(Color.parseColor("#38BDF8"));
								btnProof.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
								btnProof.setPadding((int) (8 * d), (int) (5 * d), (int) (8 * d), (int) (5 * d));
								btnProof.setOnClickListener(new View.OnClickListener() {
									@Override public void onClick(View v) {
										try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(proofUrl))); } catch (Exception ignored) {}
									}
								});
								btnRow.addView(btnProof);
							}

							View sp = new View(DonationActivity.this);
							sp.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
							btnRow.addView(sp);

							TextView btnReject = new TextView(DonationActivity.this);
							btnReject.setText("Tolak");
							btnReject.setTextColor(Color.parseColor("#F87171"));
							btnReject.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
							btnReject.setTypeface(FontHelper.getBold(DonationActivity.this), Typeface.BOLD);
							btnReject.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
							btnReject.setOnClickListener(new View.OnClickListener() {
								@Override public void onClick(View v) {
									FirebaseDatabase.getInstance().getReference("users").child(uKey)
										.child("donations").child(donId).child("status").setValue("cancelled");
									FirebaseDatabase.getInstance().getReference("pending_donations").child(pendingKey).removeValue();
									DongflixToast.show(DonationActivity.this, "Donasi ditolak");
									loadAdminPendingDonations();
								}
							});
							btnRow.addView(btnReject);

							TextView btnApprove = new TextView(DonationActivity.this);
							btnApprove.setText("Konfirmasi");
							btnApprove.setTextColor(Color.WHITE);
							btnApprove.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
							btnApprove.setTypeface(FontHelper.getBold(DonationActivity.this), Typeface.BOLD);
							btnApprove.setPadding((int) (14 * d), (int) (6 * d), (int) (14 * d), (int) (6 * d));
							GradientDrawable apBg = new GradientDrawable();
							apBg.setColor(Color.parseColor("#16A34A"));
							apBg.setCornerRadius(999f);
							btnApprove.setBackground(apBg);
							btnApprove.setOnClickListener(new View.OnClickListener() {
								@Override public void onClick(View v) {
									final long nowMs = System.currentTimeMillis();
									final DatabaseReference targetRef = FirebaseDatabase.getInstance().getReference("users").child(uKey);
									targetRef.child("donations").child(donId).child("status").setValue("verified");
									FirebaseDatabase.getInstance().getReference("pending_donations").child(pendingKey).removeValue();

									Map<String, Object> updates = new HashMap<>();
									updates.put("isDonatur", true);
									updates.put("donaturAt", nowMs);
									targetRef.updateChildren(updates);

									targetRef.child("donaturNominal").runTransaction(new Transaction.Handler() {
										@NonNull
										@Override
										public Transaction.Result doTransaction(@NonNull MutableData currentData) {
											long current = 0L;
											Object raw = currentData.getValue();
											if (raw instanceof Number) {
												current = ((Number) raw).longValue();
											} else if (raw != null) {
												try {
													current = Long.parseLong(raw.toString().trim());
												} catch (Exception ignored) {}
											}
											currentData.setValue(current + Math.max(0L, nominal));
											return Transaction.success(currentData);
										}

										@Override
										public void onComplete(@Nullable DatabaseError error, boolean committed, @Nullable DataSnapshot currentData) {
											if (isFinishing() || isDestroyed()) return;
											DongflixToast.show(DonationActivity.this, "Donasi dikonfirmasi & masuk leaderboard!");
											loadAdminPendingDonations();
										}
									});
								}
							});
							btnRow.addView(btnApprove);
							row.addView(btnRow);
						adminPendingList.addView(row);
					}
					if (pendingCount == 0) {
						TextView tvNone = new TextView(DonationActivity.this);
						tvNone.setText("Tidak ada donasi pending saat ini.");
						tvNone.setTextColor(Color.parseColor("#94A3B8"));
						tvNone.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
						adminPendingList.addView(tvNone);
					}
					adminPendingSection.setVisibility(View.VISIBLE);
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private void renderDonationHistory(List<DataSnapshot> list) {
		if (skeletonHelper != null) skeletonHelper.stop();
		if (historyContainer == null) return;
		historyContainer.removeAllViews();
		float d = getResources().getDisplayMetrics().density;

		if (list.isEmpty()) {
			LinearLayout emptyCard = createCard(d);
			TextView tvEmpty = new TextView(this);
			tvEmpty.setText("Belum ada riwayat donasi.");
			tvEmpty.setTextColor(Color.parseColor("#64748B"));
			tvEmpty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			tvEmpty.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvEmpty.setGravity(Gravity.CENTER);
			emptyCard.addView(tvEmpty);
			historyContainer.addView(emptyCard);
			return;
		}

		SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy • HH:mm", new Locale("id", "ID"));
		for (int i = 0; i < list.size(); i++) {
			DataSnapshot snap = list.get(i);
			long nominal = parseLongSafe(snap.child("nominal").getValue());
			long ts = parseLongSafe(snap.child("timestamp").getValue());
			String status = snap.child("status").getValue() != null ? snap.child("status").getValue().toString() : "pending";
			String reason = snap.child("reason").getValue() != null ? snap.child("reason").getValue().toString().trim() : "";
			boolean isVerified = "verified".equalsIgnoreCase(status);
			boolean isCancelled = "cancelled".equalsIgnoreCase(status)
				|| (!isVerified && ts > 0L && (System.currentTimeMillis() - ts) > 24L * 60L * 60L * 1000L);

			LinearLayout itemCard = createCard(d);
			itemCard.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
			LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) itemCard.getLayoutParams();
			if (i > 0) lp.topMargin = (int) (8 * d);

			LinearLayout topRow = new LinearLayout(this);
			topRow.setOrientation(LinearLayout.HORIZONTAL);
			topRow.setGravity(Gravity.CENTER_VERTICAL);

			TextView tvNom = new TextView(this);
			tvNom.setText(QrisDonationHelper.formatRupiah(nominal));
			tvNom.setTextColor(Color.WHITE);
			tvNom.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
			tvNom.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			tvNom.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			topRow.addView(tvNom);

			String statusText = isVerified ? "Terverifikasi" : (isCancelled ? "Dibatalkan" : "Diproses");
			String statusHex = isVerified ? "#38BDF8" : (isCancelled ? "#F87171" : "#FBBF24");
			String pillBgHex = isVerified ? "#1838BDF8" : (isCancelled ? "#22EF4444" : "#24F59E0B");
			String pillStrokeHex = isVerified ? "#5538BDF8" : (isCancelled ? "#55EF4444" : "#55F59E0B");

			TextView tvStatus = new TextView(this);
			tvStatus.setText(statusText);
			tvStatus.setTextColor(Color.parseColor(statusHex));
			tvStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			tvStatus.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			tvStatus.setPadding((int) (10 * d), (int) (3 * d), (int) (10 * d), (int) (3 * d));
			GradientDrawable stBg = new GradientDrawable();
			stBg.setColor(Color.parseColor(pillBgHex));
			stBg.setCornerRadius(999f);
			stBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor(pillStrokeHex));
			tvStatus.setBackground(stBg);
			topRow.addView(tvStatus);
			itemCard.addView(topRow);

			TextView tvDate = new TextView(this);
			tvDate.setText(ts > 0 ? sdf.format(new Date(ts)) : "-");
			tvDate.setTextColor(Color.parseColor("#94A3B8"));
			tvDate.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			tvDate.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			LinearLayout.LayoutParams dtLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			dtLp.topMargin = (int) (3 * d);
			tvDate.setLayoutParams(dtLp);
			itemCard.addView(tvDate);

			if (!isVerified && !reason.isEmpty()) {
				TextView tvReason = new TextView(this);
				tvReason.setText(reason);
				tvReason.setTextColor(Color.parseColor("#64748B"));
				tvReason.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
				tvReason.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
				LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				rLp.topMargin = (int) (3 * d);
				tvReason.setLayoutParams(rLp);
				itemCard.addView(tvReason);
			}

			historyContainer.addView(itemCard);
		}
	}

	private long parseLongSafe(Object val) {
		if (val == null) return 0L;
		try {
			return Long.parseLong(val.toString().trim());
		} catch (Exception e) {
			return 0L;
		}
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (requestCode == QrisDonationHelper.REQ_PICK_DONATION_PROOF && resultCode == RESULT_OK && data != null && data.getData() != null) {
			final Uri imgUri = data.getData();
			if (userKey == null || userKey.trim().isEmpty()) {
				DongflixToast.show(this, "Silakan masuk akun terlebih dahulu");
				return;
			}
			uploadProgress.setVisibility(View.VISIBLE);
			tvUploadLabel.setText("Memverifikasi...");

			QrisDonationHelper.processDonationReceipt(
				this,
				imgUri,
				userKey,
				displayName,
				userEmail,
				selectedNominal,
				new QrisDonationHelper.VerificationCallback() {
					@Override
					public void onResult(final boolean autoVerified, final long nominal, final String status, final String reason) {
						Log.d(TAG, "Verify result: auto=" + autoVerified + " nom=" + nominal + " status=" + status + " reason=" + reason);
						runOnUiThread(new Runnable() {
							@Override
							public void run() {
								uploadProgress.setVisibility(View.GONE);
								tvUploadLabel.setText("Upload Bukti");
								if ("duplicate".equalsIgnoreCase(status)) {
									DongflixToast.show(DonationActivity.this, "Bukti transfer ini sudah pernah digunakan sebelumnya!");
								} else if (autoVerified) {
									DongflixToast.show(DonationActivity.this, "Donasi terverifikasi! Lencana centang biru aktif.");
								} else {
									DongflixToast.show(DonationActivity.this, "Bukti dikirim & masuk Diproses. " + (reason != null ? reason : ""));
								}
							}
						});
					}
				}
			);
		}
	}

	@Override
	protected void onDestroy() {
		if (skeletonHelper != null) skeletonHelper.stop();
		if (userRef != null && userDonationListener != null) {
			userRef.removeEventListener(userDonationListener);
		}
		super.onDestroy();
	}
}
