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
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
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
import com.google.firebase.database.ValueEventListener;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DonationActivity extends AppCompatActivity {

	private String userKey = "";
	private String displayName = "Pengguna";
	private String userEmail = "";
	private String baseQrisPayload = QrisDonationHelper.DEFAULT_QRIS_PAYLOAD;
	private long selectedNominal = 10000L;
	private Bitmap currentQrBitmap;

	private LinearLayout verifiedBanner;
	private LinearLayout adminPendingSection;
	private LinearLayout adminPendingList;
	private boolean isAdminAccount = false;
	private ImageView ivQr;
	private TextView tvQrNominal;
	private TextView tvUploadLabel;
	private ProgressBar uploadProgress;
	private LinearLayout historyContainer;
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
			getWindow().setStatusBarColor(Color.parseColor("#0A0D14"));
			getWindow().setNavigationBarColor(Color.parseColor("#0A0D14"));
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
		root.setBackgroundColor(Color.parseColor("#0A0D14"));
		root.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Header
		LinearLayout header = new LinearLayout(this);
		header.setOrientation(LinearLayout.HORIZONTAL);
		header.setGravity(Gravity.CENTER_VERTICAL);
		header.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (12 * d));
		header.setBackgroundColor(Color.parseColor("#0A0D14"));

		FrameLayout btnBack = new FrameLayout(this);
		int backSz = (int) (38 * d);
		LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(backSz, backSz);
		backLp.rightMargin = (int) (12 * d);
		btnBack.setLayoutParams(backLp);
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#141923"));
		backBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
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

		TextView tvHeaderTitle = new TextView(this);
		tvHeaderTitle.setText("Donasi Pengembangan");
		tvHeaderTitle.setTextColor(Color.WHITE);
		tvHeaderTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		tvHeaderTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		header.addView(tvHeaderTitle);
		root.addView(header);

		ScrollView scroll = new ScrollView(this);
		scroll.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
		));

		LinearLayout body = new LinearLayout(this);
		body.setOrientation(LinearLayout.VERTICAL);
		body.setPadding((int) (16 * d), (int) (6 * d), (int) (16 * d), (int) (28 * d));

		// Verified Banner (muncul jika sudah isDonatur)
		verifiedBanner = new LinearLayout(this);
		verifiedBanner.setOrientation(LinearLayout.HORIZONTAL);
		verifiedBanner.setGravity(Gravity.CENTER_VERTICAL);
		verifiedBanner.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
		LinearLayout.LayoutParams vbLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		vbLp.bottomMargin = (int) (12 * d);
		verifiedBanner.setLayoutParams(vbLp);
		GradientDrawable vbBg = new GradientDrawable();
		vbBg.setColor(Color.parseColor("#112136"));
		vbBg.setCornerRadius(14 * d);
		vbBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#440095F6"));
		verifiedBanner.setBackground(vbBg);
		verifiedBanner.setVisibility(View.GONE);

		ShimmerIconView ivVer = new ShimmerIconView(this);
		LinearLayout.LayoutParams ivVerLp = new LinearLayout.LayoutParams((int) (22 * d), (int) (22 * d));
		ivVerLp.rightMargin = (int) (10 * d);
		ivVer.setLayoutParams(ivVerLp);
		ivVer.setImageResource(R.drawable.ic_verified_blue);
		verifiedBanner.addView(ivVer);

		TextView tvVerInfo = new TextView(this);
		tvVerInfo.setText("Akun kamu sudah terverifikasi Donatur. Lencana centang biru aktif di seluruh aplikasi.");
		tvVerInfo.setTextColor(Color.parseColor("#E0F2FE"));
		tvVerInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvVerInfo.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		verifiedBanner.addView(tvVerInfo);
		body.addView(verifiedBanner);

		// Admin Pending Donations Section (hanya muncul untuk admin)
		adminPendingSection = createCard(d);
		adminPendingSection.setVisibility(View.GONE);
		LinearLayout.LayoutParams apLp = (LinearLayout.LayoutParams) adminPendingSection.getLayoutParams();
		apLp.bottomMargin = (int) (14 * d);
		adminPendingSection.setLayoutParams(apLp);
		TextView tvAdminTitle = new TextView(this);
		tvAdminTitle.setText("Admin: Konfirmasi Donasi Pending");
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

		// Card Keunggulan & Fitur Donatur
		LinearLayout perksCard = createCard(d);
		LinearLayout perksHeader = new LinearLayout(this);
		perksHeader.setOrientation(LinearLayout.HORIZONTAL);
		perksHeader.setGravity(Gravity.CENTER_VERTICAL);
		ShimmerIconView ivPerksBadge = new ShimmerIconView(this);
		LinearLayout.LayoutParams perksBadgeLp = new LinearLayout.LayoutParams((int) (20 * d), (int) (20 * d));
		perksBadgeLp.rightMargin = (int) (8 * d);
		ivPerksBadge.setLayoutParams(perksBadgeLp);
		ivPerksBadge.setImageResource(R.drawable.ic_verified_blue);
		perksHeader.addView(ivPerksBadge);

		TextView tvPerksTitle = new TextView(this);
		tvPerksTitle.setText("Keunggulan Donatur (Donasi Berapapun)");
		tvPerksTitle.setTextColor(Color.WHITE);
		tvPerksTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tvPerksTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		perksHeader.addView(tvPerksTitle);
		perksCard.addView(perksHeader);

		TextView tvPerksSub = new TextView(this);
		tvPerksSub.setText("Dengan berdonasi berapapun, akun kamu langsung mendapatkan fitur eksklusif berikut:");
		tvPerksSub.setTextColor(Color.parseColor("#94A3B8"));
		tvPerksSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvPerksSub.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams psLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		psLp.topMargin = (int) (4 * d);
		psLp.bottomMargin = (int) (10 * d);
		tvPerksSub.setLayoutParams(psLp);
		perksCard.addView(tvPerksSub);

		String[] perks = new String[]{
			"Lencana Centang Biru di profil, chat global, komentar & leaderboard",
			"Akses penuh ke semua 12 Ikon Aplikasi eksklusif di Pengaturan",
			"Ubah Warna Nama dengan efek shimmer mengikuti bentuk huruf di Edit Profil",
			"Masuk daftar Leaderboard Donasi & bantu pengembangan server Dongflix"
		};
		for (int i = 0; i < perks.length; i++) {
			LinearLayout pRow = new LinearLayout(this);
			pRow.setOrientation(LinearLayout.HORIZONTAL);
			pRow.setGravity(Gravity.CENTER_VERTICAL);
			LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			if (i < perks.length - 1) prLp.bottomMargin = (int) (7 * d);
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

		// Card Nominal
		LinearLayout nomCard = createCard(d);
		TextView tvNomTitle = new TextView(this);
		tvNomTitle.setText("Pilih Nominal Donasi");
		tvNomTitle.setTextColor(Color.WHITE);
		tvNomTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tvNomTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		nomCard.addView(tvNomTitle);

		TextView tvNomSub = new TextView(this);
		tvNomSub.setText("Bantu server & pengembangan Dongflix. Setiap donasi akan mendapatkan lencana centang biru.");
		tvNomSub.setTextColor(Color.parseColor("#94A3B8"));
		tvNomSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvNomSub.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams nsLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		nsLp.topMargin = (int) (4 * d);
		nsLp.bottomMargin = (int) (12 * d);
		tvNomSub.setLayoutParams(nsLp);
		nomCard.addView(tvNomSub);

		final long[] presets = new long[]{5000L, 10000L, 25000L, 50000L, 100000L};
		final String[] presetLabels = new String[]{"5rb", "10rb", "25rb", "50rb", "100rb"};
		final List<TextView> chipViews = new ArrayList<>();

		LinearLayout chipsRow = new LinearLayout(this);
		chipsRow.setOrientation(LinearLayout.HORIZONTAL);
		chipsRow.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		final EditText etNominal = new EditText(this);
		etNominal.setText(String.valueOf(selectedNominal));
		etNominal.setHint("Nominal custom (min. 1000)");
		etNominal.setHintTextColor(Color.parseColor("#64748B"));
		etNominal.setTextColor(Color.WHITE);
		etNominal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		etNominal.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		etNominal.setInputType(InputType.TYPE_CLASS_NUMBER);
		etNominal.setPadding((int) (14 * d), (int) (11 * d), (int) (14 * d), (int) (11 * d));
		GradientDrawable etBg = new GradientDrawable();
		etBg.setColor(Color.parseColor("#0A0D14"));
		etBg.setCornerRadius(12 * d);
		etBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		etNominal.setBackground(etBg);
		LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		etLp.topMargin = (int) (10 * d);
		etNominal.setLayoutParams(etLp);

		final Runnable refreshChipStyles = new Runnable() {
			@Override
			public void run() {
				for (int i = 0; i < chipViews.size(); i++) {
					TextView tv = chipViews.get(i);
					boolean active = presets[i] == selectedNominal;
					GradientDrawable bg = new GradientDrawable();
					bg.setCornerRadius(999f);
					bg.setColor(active ? accent : Color.parseColor("#181D29"));
					bg.setStroke(Math.max(1, (int) (1 * d)), active ? accent : Color.parseColor("#12FFFFFF"));
					tv.setBackground(bg);
					tv.setTextColor(active ? Color.WHITE : Color.parseColor("#CBD5E1"));
				}
			}
		};

		for (int i = 0; i < presets.length; i++) {
			final long val = presets[i];
			TextView chip = new TextView(this);
			chip.setText(presetLabels[i]);
			chip.setGravity(Gravity.CENTER);
			chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			chip.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			chip.setPadding(0, (int) (8 * d), 0, (int) (8 * d));
			LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
			if (i < presets.length - 1) cLp.rightMargin = (int) (6 * d);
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
		nomCard.addView(chipsRow);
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
		LinearLayout.LayoutParams qcLp = (LinearLayout.LayoutParams) qrisCard.getLayoutParams();
		qcLp.topMargin = (int) (12 * d);
		qrisCard.setGravity(Gravity.CENTER_HORIZONTAL);

		TextView tvMerchant = new TextView(this);
		tvMerchant.setText("QRIS • " + QrisDonationHelper.MERCHANT_DISPLAY_NAME);
		tvMerchant.setTextColor(Color.WHITE);
		tvMerchant.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvMerchant.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvMerchant.setGravity(Gravity.CENTER);
		qrisCard.addView(tvMerchant);

		TextView tvNmid = new TextView(this);
		tvNmid.setText("NMID : " + QrisDonationHelper.MERCHANT_NMID);
		tvNmid.setTextColor(Color.parseColor("#94A3B8"));
		tvNmid.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvNmid.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvNmid.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams nmLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		nmLp.topMargin = (int) (2 * d);
		nmLp.bottomMargin = (int) (12 * d);
		tvNmid.setLayoutParams(nmLp);
		qrisCard.addView(tvNmid);

		FrameLayout qrBox = new FrameLayout(this);
		int qrWrapPx = (int) (220 * d);
		qrBox.setLayoutParams(new LinearLayout.LayoutParams(qrWrapPx, qrWrapPx));
		qrBox.setPadding((int) (12 * d), (int) (12 * d), (int) (12 * d), (int) (12 * d));
		GradientDrawable qrWrapBg = new GradientDrawable();
		qrWrapBg.setColor(Color.WHITE);
		qrWrapBg.setCornerRadius(16 * d);
		qrBox.setBackground(qrWrapBg);

		ivQr = new ImageView(this);
		ivQr.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		qrBox.addView(ivQr);
		qrisCard.addView(qrBox);

		tvQrNominal = new TextView(this);
		tvQrNominal.setTextColor(Color.parseColor("#38BDF8"));
		tvQrNominal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvQrNominal.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams qnLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		qnLp.topMargin = (int) (12 * d);
		tvQrNominal.setLayoutParams(qnLp);
		qrisCard.addView(tvQrNominal);

		TextView tvHintScan = new TextView(this);
		tvHintScan.setText("Scan QRIS di atas dengan DANA, OVO, GoPay, ShopeePay, atau m-Banking lalu upload bukti transfernya di bawah.");
		tvHintScan.setTextColor(Color.parseColor("#94A3B8"));
		tvHintScan.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvHintScan.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvHintScan.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams hsLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		hsLp.topMargin = (int) (6 * d);
		hsLp.bottomMargin = (int) (14 * d);
		tvHintScan.setLayoutParams(hsLp);
		qrisCard.addView(tvHintScan);

		LinearLayout btnRow = new LinearLayout(this);
		btnRow.setOrientation(LinearLayout.HORIZONTAL);
		btnRow.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		TextView btnSaveQr = new TextView(this);
		btnSaveQr.setText("Simpan QRIS");
		btnSaveQr.setTextColor(Color.WHITE);
		btnSaveQr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		btnSaveQr.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnSaveQr.setGravity(Gravity.CENTER);
		btnSaveQr.setPadding(0, (int) (12 * d), 0, (int) (12 * d));
		GradientDrawable saveBg = new GradientDrawable();
		saveBg.setColor(Color.parseColor("#181E2B"));
		saveBg.setCornerRadius(12 * d);
		saveBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		btnSaveQr.setBackground(saveBg);
		LinearLayout.LayoutParams sqLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f);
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
		btnUpload.setPadding((int) (10 * d), (int) (12 * d), (int) (10 * d), (int) (12 * d));
		GradientDrawable upBg = new GradientDrawable();
		upBg.setColor(Color.parseColor("#0095F6"));
		upBg.setCornerRadius(12 * d);
		btnUpload.setBackground(upBg);
		btnUpload.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));

		uploadProgress = new ProgressBar(this);
		int pbSz = (int) (16 * d);
		LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(pbSz, pbSz);
		pbLp.rightMargin = (int) (6 * d);
		uploadProgress.setLayoutParams(pbLp);
		uploadProgress.setVisibility(View.GONE);
		btnUpload.addView(uploadProgress);

		tvUploadLabel = new TextView(this);
		tvUploadLabel.setText("Upload Bukti Transfer");
		tvUploadLabel.setTextColor(Color.WHITE);
		tvUploadLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvUploadLabel.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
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

		// Section Riwayat Donasi
		TextView tvHistTitle = new TextView(this);
		tvHistTitle.setText("Riwayat Donasi");
		tvHistTitle.setTextColor(Color.WHITE);
		tvHistTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvHistTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams htLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		htLp.topMargin = (int) (18 * d);
		htLp.bottomMargin = (int) (8 * d);
		tvHistTitle.setLayoutParams(htLp);
		body.addView(tvHistTitle);

		historyContainer = new LinearLayout(this);
		historyContainer.setOrientation(LinearLayout.VERTICAL);
		historyContainer.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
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
		card.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#121620"));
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
			tvQrNominal.setText("Nominal: " + QrisDonationHelper.formatRupiah(selectedNominal));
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
		FirebaseDatabase.getInstance().getReference("users")
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snapshot) {
					if (isFinishing() || isDestroyed()) return;
					adminPendingList.removeAllViews();
					int pendingCount = 0;
					SimpleDateFormat sdf = new SimpleDateFormat("dd MMM • HH:mm", new Locale("id", "ID"));
					for (DataSnapshot uSnap : snapshot.getChildren()) {
						final String uKey = uSnap.getKey();
						if (uKey == null) continue;
						String uName = uSnap.child("name").getValue() != null ? uSnap.child("name").getValue().toString().trim() : uKey.replace(",", ".");
						String uEmail = uSnap.child("email").getValue() != null ? uSnap.child("email").getValue().toString().trim() : uKey.replace(",", ".");
						for (DataSnapshot dSnap : uSnap.child("donations").getChildren()) {
							final String donId = dSnap.getKey();
							if (donId == null) continue;
							String st = dSnap.child("status").getValue() != null ? dSnap.child("status").getValue().toString().trim() : "pending";
							if (!"pending".equalsIgnoreCase(st)) continue;
							long nominal = parseLongSafe(dSnap.child("nominal").getValue());
							long ts = parseLongSafe(dSnap.child("timestamp").getValue());
							final String proofUrl = dSnap.child("proofUrl").getValue() != null ? dSnap.child("proofUrl").getValue().toString().trim() : "";
							pendingCount++;

							LinearLayout row = new LinearLayout(DonationActivity.this);
							row.setOrientation(LinearLayout.VERTICAL);
							row.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
							GradientDrawable rBg = new GradientDrawable();
							rBg.setColor(Color.parseColor("#181C26"));
							rBg.setCornerRadius(12 * d);
							row.setBackground(rBg);
							LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
							rLp.bottomMargin = (int) (8 * d);
							row.setLayoutParams(rLp);

							TextView tvInfo = new TextView(DonationActivity.this);
							tvInfo.setText(uName + " (" + uEmail + ")\n" + QrisDonationHelper.formatRupiah(nominal) + (ts > 0 ? (" • " + sdf.format(new Date(ts))) : ""));
							tvInfo.setTextColor(Color.WHITE);
							tvInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
							row.addView(tvInfo);

							LinearLayout btnRow = new LinearLayout(DonationActivity.this);
							btnRow.setOrientation(LinearLayout.HORIZONTAL);
							LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
							brLp.topMargin = (int) (8 * d);
							btnRow.setLayoutParams(brLp);

							if (!proofUrl.isEmpty()) {
								TextView btnProof = new TextView(DonationActivity.this);
								btnProof.setText("Bukti");
								btnProof.setTextColor(Color.parseColor("#38BDF8"));
								btnProof.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
								btnProof.setPadding((int) (10 * d), (int) (6 * d), (int) (10 * d), (int) (6 * d));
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
							btnReject.setTypeface(FontHelper.getBold(DonationActivity.this));
							btnReject.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
							btnReject.setOnClickListener(new View.OnClickListener() {
								@Override public void onClick(View v) {
									FirebaseDatabase.getInstance().getReference("users").child(uKey)
										.child("donations").child(donId).child("status").setValue("cancelled");
									DongflixToast.show(DonationActivity.this, "Donasi ditolak");
									loadAdminPendingDonations();
								}
							});
							btnRow.addView(btnReject);

							TextView btnApprove = new TextView(DonationActivity.this);
							btnApprove.setText("Konfirmasi");
							btnApprove.setTextColor(Color.WHITE);
							btnApprove.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
							btnApprove.setTypeface(FontHelper.getBold(DonationActivity.this));
							btnApprove.setPadding((int) (14 * d), (int) (6 * d), (int) (14 * d), (int) (6 * d));
							GradientDrawable apBg = new GradientDrawable();
							apBg.setColor(Color.parseColor("#22C55E"));
							apBg.setCornerRadius(99 * d);
							btnApprove.setBackground(apBg);
							btnApprove.setOnClickListener(new View.OnClickListener() {
								@Override public void onClick(View v) {
									DatabaseReference targetRef = FirebaseDatabase.getInstance().getReference("users").child(uKey);
									targetRef.child("donations").child(donId).child("status").setValue("verified");
									targetRef.child("isDonatur").setValue(true);
									DongflixToast.show(DonationActivity.this, "Donasi dikonfirmasi!");
									loadAdminPendingDonations();
								}
							});
							btnRow.addView(btnApprove);
							row.addView(btnRow);
							adminPendingList.addView(row);
						}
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
			tvNom.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvNom.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			topRow.addView(tvNom);

			String statusText = isVerified ? "Terverifikasi" : (isCancelled ? "Dibatalkan" : "Diproses");
			String statusHex = isVerified ? "#38BDF8" : (isCancelled ? "#EF4444" : "#FBBF24");
			String pillBgHex = isVerified ? "#1838BDF8" : (isCancelled ? "#22EF4444" : "#24F59E0B");
			String pillStrokeHex = isVerified ? "#5538BDF8" : (isCancelled ? "#55EF4444" : "#55F59E0B");

			TextView tvStatus = new TextView(this);
			tvStatus.setText(statusText);
			tvStatus.setTextColor(Color.parseColor(statusHex));
			tvStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			tvStatus.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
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
			LinearLayout.LayoutParams dtLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			dtLp.topMargin = (int) (3 * d);
			tvDate.setLayoutParams(dtLp);
			itemCard.addView(tvDate);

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
					public void onResult(boolean autoVerified, long nominal, String status, String reason) {
						runOnUiThread(new Runnable() {
							@Override
							public void run() {
								uploadProgress.setVisibility(View.GONE);
								tvUploadLabel.setText("Upload Bukti Transfer");
								if ("duplicate".equalsIgnoreCase(status)) {
									DongflixToast.show(DonationActivity.this, "Bukti transfer ini sudah pernah digunakan sebelumnya!");
								} else if (autoVerified) {
									DongflixToast.show(DonationActivity.this, "Donasi terverifikasi! Lencana centang biru aktif.");
								} else {
									DongflixToast.show(DonationActivity.this, "Bukti dikirim dan masuk daftar Diproses.");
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
		if (userRef != null && userDonationListener != null) {
			userRef.removeEventListener(userDonationListener);
		}
		super.onDestroy();
	}
}
