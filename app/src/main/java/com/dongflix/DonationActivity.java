package com.dongflix;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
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
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DonationActivity extends AppCompatActivity {

	private static final String TAG = "DonationActivity";
	private static final long MIN_NOMINAL = 1000L;
	private static final long MAX_NOMINAL = 20000000L;
	private static final long[] PRESETS = {10000L, 50000L, 100000L, 250000L, 500000L, 1000000L};

	private String userKey = "";
	private String displayName = "Pengguna";
	private String userEmail = "";
	private String baseQrisPayload = QrisDonationHelper.DEFAULT_QRIS_PAYLOAD;
	private long selectedNominal = 10000L;
	private String currentOrderId = "";
	private Bitmap currentQrBitmap;
	private int accentColor = Color.parseColor("#3B82F6");

	// Containers (Form / History / Receipt)
	private LinearLayout mainFlowRoot;
	private LinearLayout detailFlowRoot;
	private TextView tabDonasi;
	private TextView tabRiwayat;
	private View donasiTabContent;
	private View riwayatTabContent;
	private LinearLayout bottomBar;

	// Form views
	private EditText inputNominal;
	private boolean isFormattingNominal = false;
	private TextView tvBottomTotal;
	private final ArrayList<TextView> presetChips = new ArrayList<>();
	private ValueAnimator nameColorAnim;
	private ShimmerTextView tvPerkNameColor;

	// History views
	private LinearLayout historyContainer;
	private SkeletonPlaceholderHelper skeletonHelper;
	private ValueEventListener userDonationListener;
	private DatabaseReference userRef;

	// Receipt / Detail Donasi views
	private TextView tvCountdown;
	private TextView tvDetailTotal;
	private TextView tvDetailOrderId;
	private TextView tvDetailAmountRow;
	private ImageView ivQr;
	private TextView tvUploadLabel;
	private ProgressBar uploadProgress;
	private CountDownTimer countdownTimer;

	public static void open(Activity activity, String userKey, String displayName, String email) {
		Intent intent = new Intent(activity, DonationActivity.class);
		intent.putExtra("userKey", userKey != null ? userKey : "");
		intent.putExtra("displayName", displayName != null ? displayName : "");
		intent.putExtra("email", email != null ? email : "");
		activity.startActivity(intent);
	}

	@Override
	protected void onCreate(@Nullable Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		accentColor = ThemeAccentHelper.getPrimaryColor(this);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
			);
			getWindow().setStatusBarColor(Color.TRANSPARENT);
			getWindow().setNavigationBarColor(Color.parseColor("#0B0C10"));
		}

		userKey = getIntent().getStringExtra("userKey");
		displayName = getIntent().getStringExtra("displayName");
		userEmail = getIntent().getStringExtra("email");
		if (displayName == null || displayName.trim().isEmpty()) displayName = "Pengguna";
		if (userKey == null || userKey.trim().isEmpty()) {
			FirebaseUser cur = FirebaseAuth.getInstance().getCurrentUser();
			if (cur != null && cur.getEmail() != null) {
				userEmail = cur.getEmail();
				userKey = cur.getEmail().trim().toLowerCase(Locale.US).replace(".", ",");
			}
		}

		buildUi();
		loadRemoteQrisIfAny();
		attachDonationListener();
		selectTab(0);
	}

	@Override
	public void onBackPressed() {
		if (detailFlowRoot != null && detailFlowRoot.getVisibility() == View.VISIBLE) {
			closeReceiptView();
			return;
		}
		super.onBackPressed();
	}

	private void buildUi() {
		float d = getResources().getDisplayMetrics().density;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);

		FrameLayout screenRoot = new FrameLayout(this);
		screenRoot.setBackgroundColor(Color.parseColor("#0B0C10"));

		// 1. Main Flow (Donasi Form + Riwayat)
		mainFlowRoot = new LinearLayout(this);
		mainFlowRoot.setOrientation(LinearLayout.VERTICAL);
		mainFlowRoot.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Header bergaya aplikasi referensi dengan tema gelap & aksen biru Dongflix
		LinearLayout header = new LinearLayout(this);
		header.setOrientation(LinearLayout.VERTICAL);
		header.setPadding((int) (16 * d), statusH + (int) (12 * d), (int) (16 * d), (int) (16 * d));
		header.setBackground(new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{Color.argb(120, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)), Color.parseColor("#0F172A")}
		));

		LinearLayout topRow = new LinearLayout(this);
		topRow.setOrientation(LinearLayout.HORIZONTAL);
		topRow.setGravity(Gravity.CENTER_VERTICAL);

		FrameLayout btnBack = new FrameLayout(this);
		int backSz = (int) (38 * d);
		LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(backSz, backSz);
		bLp.rightMargin = (int) (12 * d);
		btnBack.setLayoutParams(bLp);
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#26FFFFFF"));
		btnBack.setBackground(backBg);
		ImageView ivBack = new ImageView(this);
		ivBack.setLayoutParams(new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.CENTER));
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnBack.addView(ivBack);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finish(); }
		});

		LinearLayout titleCol = new LinearLayout(this);
		titleCol.setOrientation(LinearLayout.VERTICAL);
		TextView tvTitle = new TextView(this);
		tvTitle.setText("Donasi");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		TextView tvSub = new TextView(this);
		tvSub.setText("Dukung server Dongflix tetap hidup");
		tvSub.setTextColor(Color.parseColor("#CBD5E1"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		titleCol.addView(tvTitle);
		titleCol.addView(tvSub);

		topRow.addView(btnBack);
		topRow.addView(titleCol);
		header.addView(topRow);

		// Segmented Tab: Donasi | Riwayat
		LinearLayout tabWrap = new LinearLayout(this);
		tabWrap.setOrientation(LinearLayout.HORIZONTAL);
		tabWrap.setPadding((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
		LinearLayout.LayoutParams twLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (42 * d)
		);
		twLp.topMargin = (int) (14 * d);
		tabWrap.setLayoutParams(twLp);
		GradientDrawable twBg = new GradientDrawable();
		twBg.setColor(Color.parseColor("#24000000"));
		twBg.setCornerRadius(12 * d);
		tabWrap.setBackground(twBg);

		tabDonasi = buildSegmentedTab("Donasi", d);
		tabDonasi.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { selectTab(0); }
		});
		tabRiwayat = buildSegmentedTab("Riwayat", d);
		tabRiwayat.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { selectTab(1); }
		});
		tabWrap.addView(tabDonasi);
		tabWrap.addView(tabRiwayat);
		header.addView(tabWrap);
		mainFlowRoot.addView(header);

		// Body ScrollView
		ScrollView scroll = new ScrollView(this);
		scroll.setFillViewport(true);
		scroll.setVerticalScrollBarEnabled(false);
		scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

		LinearLayout scrollBody = new LinearLayout(this);
		scrollBody.setOrientation(LinearLayout.VERTICAL);
		scrollBody.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (24 * d));

		donasiTabContent = buildDonasiForm(d);
		riwayatTabContent = buildRiwayatTab(d);
		scrollBody.addView(donasiTabContent);
		scrollBody.addView(riwayatTabContent);
		scroll.addView(scrollBody);
		mainFlowRoot.addView(scroll);

		// Sticky Bottom Bar (Total + Proses Donasi)
		bottomBar = new LinearLayout(this);
		bottomBar.setOrientation(LinearLayout.HORIZONTAL);
		bottomBar.setGravity(Gravity.CENTER_VERTICAL);
		bottomBar.setPadding((int) (18 * d), (int) (12 * d), (int) (18 * d), (int) (18 * d));
		bottomBar.setBackgroundColor(Color.parseColor("#11141C"));
		View topLine = new View(this);
		topLine.setBackgroundColor(Color.parseColor("#1AFFFFFF"));
		mainFlowRoot.addView(topLine, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d))));

		LinearLayout botLeft = new LinearLayout(this);
		botLeft.setOrientation(LinearLayout.VERTICAL);
		botLeft.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView tvBotLbl = new TextView(this);
		tvBotLbl.setText("Total donasi");
		tvBotLbl.setTextColor(Color.parseColor("#94A3B8"));
		tvBotLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvBottomTotal = new TextView(this);
		tvBottomTotal.setText(QrisDonationHelper.formatRupiah(selectedNominal));
		tvBottomTotal.setTextColor(Color.WHITE);
		tvBottomTotal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvBottomTotal.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		botLeft.addView(tvBotLbl);
		botLeft.addView(tvBottomTotal);

		TextView btnProcess = new TextView(this);
		btnProcess.setText("Proses Donasi");
		btnProcess.setTextColor(Color.WHITE);
		btnProcess.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnProcess.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		btnProcess.setGravity(Gravity.CENTER);
		btnProcess.setPadding((int) (24 * d), (int) (12 * d), (int) (24 * d), (int) (12 * d));
		GradientDrawable prBg = new GradientDrawable();
		prBg.setColor(accentColor);
		prBg.setCornerRadius(12 * d);
		btnProcess.setBackground(prBg);
		btnProcess.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (selectedNominal < MIN_NOMINAL || selectedNominal > MAX_NOMINAL) {
					DongflixToast.show(DonationActivity.this, "Minimal donasi Rp 1.000");
					return;
				}
				openReceiptView();
			}
		});
		((LinearLayout) bottomBar).addView(botLeft);
		((LinearLayout) bottomBar).addView(btnProcess);
		mainFlowRoot.addView(bottomBar);

		// 2. Detail Donasi / QRIS Receipt Flow (matches Images 3 & 4)
		detailFlowRoot = buildReceiptView(statusH, d);
		detailFlowRoot.setVisibility(View.GONE);

		screenRoot.addView(mainFlowRoot);
		screenRoot.addView(detailFlowRoot);
		setContentView(screenRoot);
		refreshPresetChips();
	}

	private TextView buildSegmentedTab(String label, float d) {
		TextView tv = new TextView(this);
		tv.setText(label);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tv.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		tv.setGravity(Gravity.CENTER);
		tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
		return tv;
	}

	private void selectTab(int idx) {
		float d = getResources().getDisplayMetrics().density;
		boolean isDonasi = (idx == 0);
		if (donasiTabContent != null) donasiTabContent.setVisibility(isDonasi ? View.VISIBLE : View.GONE);
		if (riwayatTabContent != null) riwayatTabContent.setVisibility(isDonasi ? View.GONE : View.VISIBLE);
		if (bottomBar != null) bottomBar.setVisibility(isDonasi ? View.VISIBLE : View.GONE);

		GradientDrawable activeBg = new GradientDrawable();
		activeBg.setColor(Color.WHITE);
		activeBg.setCornerRadius(9 * d);
		if (isDonasi) {
			tabDonasi.setBackground(activeBg);
			tabDonasi.setTextColor(Color.parseColor("#0F172A"));
			tabRiwayat.setBackground(null);
			tabRiwayat.setTextColor(Color.parseColor("#E2E8F0"));
		} else {
			tabRiwayat.setBackground(activeBg);
			tabRiwayat.setTextColor(Color.parseColor("#0F172A"));
			tabDonasi.setBackground(null);
			tabDonasi.setTextColor(Color.parseColor("#E2E8F0"));
		}
	}

	private LinearLayout buildDonasiForm(float d) {
		LinearLayout col = new LinearLayout(this);
		col.setOrientation(LinearLayout.VERTICAL);

		// Card 1: Nominal Donasi
		LinearLayout nomCard = createCard(d);
		LinearLayout nomHead = new LinearLayout(this);
		nomHead.setOrientation(LinearLayout.HORIZONTAL);
		nomHead.setGravity(Gravity.CENTER_VERTICAL);
		FrameLayout icWrap = new FrameLayout(this);
		LinearLayout.LayoutParams iwLp = new LinearLayout.LayoutParams((int) (32 * d), (int) (32 * d));
		iwLp.rightMargin = (int) (10 * d);
		icWrap.setLayoutParams(iwLp);
		GradientDrawable iwBg = new GradientDrawable();
		iwBg.setShape(GradientDrawable.OVAL);
		iwBg.setColor(Color.argb(40, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
		icWrap.setBackground(iwBg);
		TextView tvRpIc = new TextView(this);
		tvRpIc.setText("Rp");
		tvRpIc.setTextColor(accentColor);
		tvRpIc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		tvRpIc.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvRpIc.setGravity(Gravity.CENTER);
		icWrap.addView(tvRpIc);

		TextView tvNomTitle = new TextView(this);
		tvNomTitle.setText("Nominal donasi");
		tvNomTitle.setTextColor(Color.WHITE);
		tvNomTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tvNomTitle.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		nomHead.addView(icWrap);
		nomHead.addView(tvNomTitle);
		nomCard.addView(nomHead);

		inputNominal = new EditText(this);
		inputNominal.setInputType(InputType.TYPE_CLASS_NUMBER);
		inputNominal.setText(formatDotNumber(selectedNominal));
		inputNominal.setTextColor(Color.WHITE);
		inputNominal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
		inputNominal.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		inputNominal.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
		LinearLayout.LayoutParams inLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		inLp.topMargin = (int) (12 * d);
		inputNominal.setLayoutParams(inLp);
		GradientDrawable inBg = new GradientDrawable();
		inBg.setColor(Color.parseColor("#0F131C"));
		inBg.setCornerRadius(12 * d);
		inBg.setStroke(Math.max(1, (int) (1.2f * d)), accentColor);
		inputNominal.setBackground(inBg);
		inputNominal.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
			@Override public void afterTextChanged(Editable s) {
				if (isFormattingNominal) return;
				isFormattingNominal = true;
				String digits = s != null ? s.toString().replaceAll("[^0-9]", "") : "";
				long val = 0L;
				try {
					if (!digits.isEmpty()) val = Long.parseLong(digits);
				} catch (Exception ignored) {}
				if (val > MAX_NOMINAL) val = MAX_NOMINAL;
				selectedNominal = val;
				String fmt = val > 0 ? formatDotNumber(val) : "";
				inputNominal.setText(fmt);
				inputNominal.setSelection(fmt.length());
				if (tvBottomTotal != null) tvBottomTotal.setText(QrisDonationHelper.formatRupiah(selectedNominal));
				refreshPresetChips();
				isFormattingNominal = false;
			}
		});
		nomCard.addView(inputNominal);

		TextView tvHint = new TextView(this);
		tvHint.setText("Min. 1.000 • maks. 20.000.000 per donasi");
		tvHint.setTextColor(Color.parseColor("#94A3B8"));
		tvHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		hLp.topMargin = (int) (8 * d);
		hLp.bottomMargin = (int) (12 * d);
		tvHint.setLayoutParams(hLp);
		nomCard.addView(tvHint);

		// 3x2 Preset Grid
		presetChips.clear();
		for (int r = 0; r < 2; r++) {
			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			if (r == 0) rLp.bottomMargin = (int) (8 * d);
			row.setLayoutParams(rLp);
			for (int c = 0; c < 3; c++) {
				final long amount = PRESETS[r * 3 + c];
				TextView chip = new TextView(this);
				chip.setText(formatDotNumber(amount));
				chip.setTag(amount);
				chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
				chip.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
				chip.setGravity(Gravity.CENTER);
				chip.setPadding(0, (int) (11 * d), 0, (int) (11 * d));
				LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
				if (c < 2) cLp.rightMargin = (int) (8 * d);
				chip.setLayoutParams(cLp);
				chip.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						selectedNominal = amount;
						isFormattingNominal = true;
						inputNominal.setText(formatDotNumber(amount));
						inputNominal.setSelection(inputNominal.getText().length());
						isFormattingNominal = false;
						if (tvBottomTotal != null) tvBottomTotal.setText(QrisDonationHelper.formatRupiah(selectedNominal));
						refreshPresetChips();
					}
				});
				presetChips.add(chip);
				row.addView(chip);
			}
			nomCard.addView(row);
		}
		col.addView(nomCard);

		// Card 2: Metode Pembayaran
		LinearLayout payCard = createCard(d);
		LinearLayout.LayoutParams pcLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		pcLp.topMargin = (int) (12 * d);
		payCard.setLayoutParams(pcLp);
		payCard.setOrientation(LinearLayout.HORIZONTAL);
		payCard.setGravity(Gravity.CENTER_VERTICAL);

		FrameLayout qrisBadge = new FrameLayout(this);
		LinearLayout.LayoutParams qbLp = new LinearLayout.LayoutParams((int) (42 * d), (int) (42 * d));
		qbLp.rightMargin = (int) (12 * d);
		qrisBadge.setLayoutParams(qbLp);
		GradientDrawable qbBg = new GradientDrawable();
		qbBg.setShape(GradientDrawable.OVAL);
		qbBg.setColor(Color.parseColor("#1E293B"));
		qrisBadge.setBackground(qbBg);
		TextView tvQris = new TextView(this);
		tvQris.setText("QRIS");
		tvQris.setTextColor(Color.WHITE);
		tvQris.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
		tvQris.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvQris.setGravity(Gravity.CENTER);
		qrisBadge.addView(tvQris);

		LinearLayout pCol = new LinearLayout(this);
		pCol.setOrientation(LinearLayout.VERTICAL);
		pCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView tvPM = new TextView(this);
		tvPM.setText("Metode pembayaran");
		tvPM.setTextColor(Color.parseColor("#94A3B8"));
		tvPM.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		TextView tvPV = new TextView(this);
		tvPV.setText("QRIS - Instan");
		tvPV.setTextColor(Color.WHITE);
		tvPV.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tvPV.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		TextView tvPD = new TextView(this);
		tvPD.setText("Bisa bayar dari mana saja!");
		tvPD.setTextColor(Color.parseColor("#94A3B8"));
		tvPD.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		pCol.addView(tvPM);
		pCol.addView(tvPV);
		pCol.addView(tvPD);

		payCard.addView(qrisBadge);
		payCard.addView(pCol);
		col.addView(payCard);

		// Card 3: Keuntungan Donatur (Lencana centang biru shimmer + Warna nama cycling 3s shimmer!)
		LinearLayout perksCard = createCard(d);
		LinearLayout.LayoutParams pkLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		pkLp.topMargin = (int) (12 * d);
		perksCard.setLayoutParams(pkLp);

		TextView tvPkTitle = new TextView(this);
		tvPkTitle.setText("Keuntungan Donatur");
		tvPkTitle.setTextColor(Color.WHITE);
		tvPkTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvPkTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		LinearLayout.LayoutParams ptLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		ptLp.bottomMargin = (int) (10 * d);
		tvPkTitle.setLayoutParams(ptLp);
		perksCard.addView(tvPkTitle);

		// Perk 1: Lencana centang biru shimmer animasi (menggantikan titik biru!)
		LinearLayout perk1 = new LinearLayout(this);
		perk1.setOrientation(LinearLayout.HORIZONTAL);
		perk1.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams p1Lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		p1Lp.bottomMargin = (int) (8 * d);
		perk1.setLayoutParams(p1Lp);

		ShimmerIconView ivVerifiedShimmer = new ShimmerIconView(this);
		LinearLayout.LayoutParams vsLp = new LinearLayout.LayoutParams((int) (20 * d), (int) (20 * d));
		vsLp.rightMargin = (int) (10 * d);
		ivVerifiedShimmer.setLayoutParams(vsLp);
		ivVerifiedShimmer.setImageResource(R.drawable.ic_check);
		ivVerifiedShimmer.setColorFilter(Color.parseColor("#38BDF8"), PorterDuff.Mode.SRC_IN);
		GradientDrawable vBg = new GradientDrawable();
		vBg.setShape(GradientDrawable.OVAL);
		vBg.setColor(Color.parseColor("#2438BDF8"));
		ivVerifiedShimmer.setPadding((int) (3 * d), (int) (3 * d), (int) (3 * d), (int) (3 * d));
		ivVerifiedShimmer.setBackground(vBg);

		TextView tvP1 = new TextView(this);
		tvP1.setText("Lencana centang biru berkilau di profil & komentar");
		tvP1.setTextColor(Color.parseColor("#E2E8F0"));
		tvP1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		perk1.addView(ivVerifiedShimmer);
		perk1.addView(tvP1);
		perksCard.addView(perk1);

		// Perk 2: Warna nama berubah beberapa warna dalam 3 detik dengan efek shimmer
		LinearLayout perk2 = new LinearLayout(this);
		perk2.setOrientation(LinearLayout.HORIZONTAL);
		perk2.setGravity(Gravity.CENTER_VERTICAL);

		View dot2 = new View(this);
		LinearLayout.LayoutParams d2Lp = new LinearLayout.LayoutParams((int) (7 * d), (int) (7 * d));
		d2Lp.leftMargin = (int) (6 * d);
		d2Lp.rightMargin = (int) (16 * d);
		dot2.setLayoutParams(d2Lp);
		GradientDrawable d2Bg = new GradientDrawable();
		d2Bg.setShape(GradientDrawable.OVAL);
		d2Bg.setColor(Color.parseColor("#38BDF8"));
		dot2.setBackground(d2Bg);

		tvPerkNameColor = new ShimmerTextView(this);
		tvPerkNameColor.setText("Warna nama eksklusif berkilau (ganti warna otomatis)");
		tvPerkNameColor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvPerkNameColor.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		tvPerkNameColor.setShimmerEnabled(true);
		startNameColorCycle();

		perk2.addView(dot2);
		perk2.addView(tvPerkNameColor);
		perksCard.addView(perk2);
		col.addView(perksCard);

		return col;
	}

	private void startNameColorCycle() {
		if (tvPerkNameColor == null) return;
		if (nameColorAnim != null) nameColorAnim.cancel();
		nameColorAnim = ValueAnimator.ofObject(
			new ArgbEvaluator(),
			Color.parseColor("#38BDF8"),
			Color.parseColor("#A855F7"),
			Color.parseColor("#F472B6"),
			Color.parseColor("#FBBF24"),
			Color.parseColor("#34D399"),
			Color.parseColor("#38BDF8")
		);
		nameColorAnim.setDuration(3000L);
		nameColorAnim.setRepeatCount(ValueAnimator.INFINITE);
		nameColorAnim.setInterpolator(new LinearInterpolator());
		nameColorAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
			@Override public void onAnimationUpdate(ValueAnimator animation) {
				if (tvPerkNameColor != null) {
					tvPerkNameColor.setTextColor((int) animation.getAnimatedValue());
				}
			}
		});
		nameColorAnim.start();
	}

	private LinearLayout buildRiwayatTab(float d) {
		LinearLayout wrap = new LinearLayout(this);
		wrap.setOrientation(LinearLayout.VERTICAL);
		historyContainer = new LinearLayout(this);
		historyContainer.setOrientation(LinearLayout.VERTICAL);
		skeletonHelper = new SkeletonPlaceholderHelper();
		historyContainer.addView(skeletonHelper.createListSkeleton(this, 4, true));
		skeletonHelper.start();
		wrap.addView(historyContainer);
		return wrap;
	}

	private LinearLayout buildReceiptView(int statusH, float d) {
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#0B0C10"));
		root.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Header Detail Donasi
		LinearLayout header = new LinearLayout(this);
		header.setOrientation(LinearLayout.HORIZONTAL);
		header.setGravity(Gravity.CENTER_VERTICAL);
		header.setPadding((int) (16 * d), statusH + (int) (12 * d), (int) (16 * d), (int) (14 * d));
		header.setBackgroundColor(Color.parseColor("#0F172A"));

		FrameLayout btnBack = new FrameLayout(this);
		LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams((int) (38 * d), (int) (38 * d));
		bLp.rightMargin = (int) (12 * d);
		btnBack.setLayoutParams(bLp);
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#26FFFFFF"));
		btnBack.setBackground(backBg);
		ImageView ivBack = new ImageView(this);
		ivBack.setLayoutParams(new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.CENTER));
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnBack.addView(ivBack);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { closeReceiptView(); }
		});

		TextView tvHTitle = new TextView(this);
		tvHTitle.setText("Detail Donasi");
		tvHTitle.setTextColor(Color.WHITE);
		tvHTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
		tvHTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);

		header.addView(btnBack);
		header.addView(tvHTitle);
		root.addView(header);

		ScrollView sv = new ScrollView(this);
		sv.setFillViewport(true);
		sv.setVerticalScrollBarEnabled(false);
		sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

		LinearLayout body = new LinearLayout(this);
		body.setOrientation(LinearLayout.VERTICAL);
		body.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (28 * d));

		LinearLayout card = createCard(d);

		// Status row + countdown pill
		LinearLayout stRow = new LinearLayout(this);
		stRow.setOrientation(LinearLayout.HORIZONTAL);
		stRow.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout stLeft = new LinearLayout(this);
		stLeft.setOrientation(LinearLayout.VERTICAL);
		stLeft.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView tvWait = new TextView(this);
		tvWait.setText("Menunggu Pembayaran");
		tvWait.setTextColor(Color.WHITE);
		tvWait.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvWait.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		TextView tvWaitSub = new TextView(this);
		tvWaitSub.setText("Scan QRIS sebelum waktu habis");
		tvWaitSub.setTextColor(Color.parseColor("#94A3B8"));
		tvWaitSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		stLeft.addView(tvWait);
		stLeft.addView(tvWaitSub);

		tvCountdown = new TextView(this);
		tvCountdown.setText("03:00:00");
		tvCountdown.setTextColor(Color.parseColor("#FBBF24"));
		tvCountdown.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvCountdown.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvCountdown.setPadding((int) (10 * d), (int) (5 * d), (int) (10 * d), (int) (5 * d));
		GradientDrawable cdBg = new GradientDrawable();
		cdBg.setColor(Color.parseColor("#24FBBF24"));
		cdBg.setCornerRadius(999f);
		tvCountdown.setBackground(cdBg);

		stRow.addView(stLeft);
		stRow.addView(tvCountdown);
		card.addView(stRow);

		// Divider
		View div1 = new View(this);
		LinearLayout.LayoutParams dvLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d)));
		dvLp.setMargins(0, (int) (14 * d), 0, (int) (14 * d));
		div1.setLayoutParams(dvLp);
		div1.setBackgroundColor(Color.parseColor("#18FFFFFF"));
		card.addView(div1);

		// Total Bayar + Salin
		LinearLayout totRow = new LinearLayout(this);
		totRow.setOrientation(LinearLayout.HORIZONTAL);
		totRow.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout totCol = new LinearLayout(this);
		totCol.setOrientation(LinearLayout.VERTICAL);
		totCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView tvTotLbl = new TextView(this);
		tvTotLbl.setText("Total Bayar");
		tvTotLbl.setTextColor(Color.parseColor("#94A3B8"));
		tvTotLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvDetailTotal = new TextView(this);
		tvDetailTotal.setText(QrisDonationHelper.formatRupiah(selectedNominal));
		tvDetailTotal.setTextColor(Color.WHITE);
		tvDetailTotal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
		tvDetailTotal.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		totCol.addView(tvTotLbl);
		totCol.addView(tvDetailTotal);

		TextView btnCopy = new TextView(this);
		btnCopy.setText("Salin");
		btnCopy.setTextColor(accentColor);
		btnCopy.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		btnCopy.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		btnCopy.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
		GradientDrawable cpBg = new GradientDrawable();
		cpBg.setColor(Color.argb(30, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
		cpBg.setCornerRadius(999f);
		btnCopy.setBackground(cpBg);
		btnCopy.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
				if (cm != null) {
					cm.setPrimaryClip(ClipData.newPlainText("nominal", String.valueOf(selectedNominal)));
					DongflixToast.show(DonationActivity.this, "Nominal disalin");
				}
			}
		});
		totRow.addView(totCol);
		totRow.addView(btnCopy);
		card.addView(totRow);

		// Order ID
		tvDetailOrderId = new TextView(this);
		tvDetailOrderId.setText("QRIS • Instan");
		tvDetailOrderId.setTextColor(Color.parseColor("#94A3B8"));
		tvDetailOrderId.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		LinearLayout.LayoutParams oiLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		oiLp.topMargin = (int) (10 * d);
		oiLp.bottomMargin = (int) (14 * d);
		tvDetailOrderId.setLayoutParams(oiLp);
		card.addView(tvDetailOrderId);

		// QR Code inside crisp white rounded card
		FrameLayout qrBox = new FrameLayout(this);
		int qrSz = (int) (224 * d);
		LinearLayout.LayoutParams qLp = new LinearLayout.LayoutParams(qrSz, qrSz);
		qLp.gravity = Gravity.CENTER_HORIZONTAL;
		qrBox.setLayoutParams(qLp);
		qrBox.setPadding((int) (10 * d), (int) (10 * d), (int) (10 * d), (int) (10 * d));
		GradientDrawable qBg = new GradientDrawable();
		qBg.setColor(Color.WHITE);
		qBg.setCornerRadius(14 * d);
		qrBox.setBackground(qBg);
		ivQr = new ImageView(this);
		ivQr.setScaleType(ImageView.ScaleType.FIT_CENTER);
		qrBox.addView(ivQr, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		card.addView(qrBox);

		// Outlined Unduh QRIS pill
		LinearLayout btnSaveQr = new LinearLayout(this);
		btnSaveQr.setOrientation(LinearLayout.HORIZONTAL);
		btnSaveQr.setGravity(Gravity.CENTER);
		btnSaveQr.setPadding((int) (18 * d), (int) (11 * d), (int) (18 * d), (int) (11 * d));
		LinearLayout.LayoutParams sqLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		sqLp.topMargin = (int) (14 * d);
		btnSaveQr.setLayoutParams(sqLp);
		GradientDrawable sqBg = new GradientDrawable();
		sqBg.setColor(Color.TRANSPARENT);
		sqBg.setCornerRadius(999f);
		sqBg.setStroke(Math.max(1, (int) (1.2f * d)), Color.parseColor("#33FFFFFF"));
		btnSaveQr.setBackground(sqBg);
		ImageView ivDlQr = new ImageView(this);
		LinearLayout.LayoutParams idlLp = new LinearLayout.LayoutParams((int) (16 * d), (int) (16 * d));
		idlLp.rightMargin = (int) (8 * d);
		ivDlQr.setLayoutParams(idlLp);
		ivDlQr.setImageResource(R.drawable.ic_download);
		ivDlQr.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		TextView tvSaveQr = new TextView(this);
		tvSaveQr.setText("Unduh QRIS");
		tvSaveQr.setTextColor(Color.WHITE);
		tvSaveQr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tvSaveQr.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		btnSaveQr.addView(ivDlQr);
		btnSaveQr.addView(tvSaveQr);
		btnSaveQr.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (currentQrBitmap == null) return;
				boolean ok = QrisDonationHelper.saveQrisCardToGallery(DonationActivity.this, currentQrBitmap, selectedNominal);
				DongflixToast.show(DonationActivity.this, ok ? "QRIS disimpan ke galeri" : "Gagal menyimpan QRIS");
			}
		});
		card.addView(btnSaveQr);

		// Summary Rows: Nama & Jumlah
		card.addView(buildSummaryRow("Nama", QrisDonationHelper.MERCHANT_DISPLAY_NAME, false, d));
		LinearLayout amtRow = buildSummaryRow("Jumlah", QrisDonationHelper.formatRupiah(selectedNominal), true, d);
		tvDetailAmountRow = amtRow.findViewWithTag("val");
		card.addView(amtRow);

		TextView tvNote = new TextView(this);
		tvNote.setText("Scan QRIS di atas dari aplikasi bank atau e-wallet mana saja. Setelah transfer, unggah bukti pembayaran agar donasi segera diverifikasi.");
		tvNote.setTextColor(Color.parseColor("#94A3B8"));
		tvNote.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		LinearLayout.LayoutParams ntLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		ntLp.topMargin = (int) (12 * d);
		tvNote.setLayoutParams(ntLp);
		card.addView(tvNote);

		// Upload Bukti button
		LinearLayout btnUpload = new LinearLayout(this);
		btnUpload.setOrientation(LinearLayout.HORIZONTAL);
		btnUpload.setGravity(Gravity.CENTER);
		btnUpload.setPadding(0, (int) (13 * d), 0, (int) (13 * d));
		LinearLayout.LayoutParams upLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		upLp.topMargin = (int) (16 * d);
		btnUpload.setLayoutParams(upLp);
		GradientDrawable upBg = new GradientDrawable();
		upBg.setColor(accentColor);
		upBg.setCornerRadius(12 * d);
		btnUpload.setBackground(upBg);

		uploadProgress = new ProgressBar(this);
		LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
		prLp.rightMargin = (int) (8 * d);
		uploadProgress.setLayoutParams(prLp);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			uploadProgress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
		}
		uploadProgress.setVisibility(View.GONE);

		tvUploadLabel = new TextView(this);
		tvUploadLabel.setText("Upload Bukti Transfer");
		tvUploadLabel.setTextColor(Color.WHITE);
		tvUploadLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvUploadLabel.setTypeface(FontHelper.getBold(this), Typeface.BOLD);

		btnUpload.addView(uploadProgress);
		btnUpload.addView(tvUploadLabel);
		btnUpload.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
				pick.setType("image/*");
				startActivityForResult(Intent.createChooser(pick, "Pilih Bukti Transfer"), QrisDonationHelper.REQ_PICK_DONATION_PROOF);
			}
		});
		card.addView(btnUpload);

		// Batalkan Donasi outlined red button
		TextView btnCancel = new TextView(this);
		btnCancel.setText("Batalkan Donasi");
		btnCancel.setTextColor(Color.parseColor("#FF4D4F"));
		btnCancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnCancel.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		btnCancel.setGravity(Gravity.CENTER);
		btnCancel.setPadding(0, (int) (12 * d), 0, (int) (12 * d));
		LinearLayout.LayoutParams cnLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		cnLp.topMargin = (int) (10 * d);
		btnCancel.setLayoutParams(cnLp);
		GradientDrawable cnBg = new GradientDrawable();
		cnBg.setColor(Color.parseColor("#18EF4444"));
		cnBg.setCornerRadius(12 * d);
		cnBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#55EF4444"));
		btnCancel.setBackground(cnBg);
		btnCancel.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { closeReceiptView(); }
		});
		card.addView(btnCancel);

		body.addView(card);
		sv.addView(body);
		root.addView(sv);
		return root;
	}

	private LinearLayout buildSummaryRow(String label, String val, boolean boldVal, float d) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.topMargin = (int) (12 * d);
		row.setLayoutParams(lp);
		TextView tvL = new TextView(this);
		tvL.setText(label);
		tvL.setTextColor(Color.parseColor("#94A3B8"));
		tvL.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvL.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView tvV = new TextView(this);
		tvV.setText(val);
		tvV.setTextColor(Color.WHITE);
		tvV.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvV.setTypeface(boldVal ? FontHelper.getBold(this) : FontHelper.getSemiBold(this), boldVal ? Typeface.BOLD : Typeface.NORMAL);
		tvV.setTag("val");
		row.addView(tvL);
		row.addView(tvV);
		return row;
	}

	private void openReceiptView() {
		currentOrderId = String.valueOf(System.currentTimeMillis() % 1000000L);
		updateQrCode();
		if (tvDetailTotal != null) tvDetailTotal.setText(QrisDonationHelper.formatRupiah(selectedNominal));
		if (tvDetailAmountRow != null) tvDetailAmountRow.setText(QrisDonationHelper.formatRupiah(selectedNominal));
		if (tvDetailOrderId != null) tvDetailOrderId.setText("QRIS • Instan  |  ID Donasi #" + currentOrderId);
		if (mainFlowRoot != null) mainFlowRoot.setVisibility(View.GONE);
		if (detailFlowRoot != null) detailFlowRoot.setVisibility(View.VISIBLE);
		startCountdown();
	}

	private void closeReceiptView() {
		if (countdownTimer != null) {
			countdownTimer.cancel();
			countdownTimer = null;
		}
		if (detailFlowRoot != null) detailFlowRoot.setVisibility(View.GONE);
		if (mainFlowRoot != null) mainFlowRoot.setVisibility(View.VISIBLE);
	}

	private void startCountdown() {
		if (countdownTimer != null) countdownTimer.cancel();
		countdownTimer = new CountDownTimer(3L * 60L * 60L * 1000L, 1000L) {
			@Override public void onTick(long ms) {
				long sec = ms / 1000L;
				long h = sec / 3600L;
				long m = (sec % 3600L) / 60L;
				long s = sec % 60L;
				if (tvCountdown != null) {
					tvCountdown.setText(String.format(Locale.US, "%02d:%02d:%02d", h, m, s));
				}
			}
			@Override public void onFinish() {
				if (tvCountdown != null) tvCountdown.setText("00:00:00");
			}
		}.start();
	}

	private void refreshPresetChips() {
		float d = getResources().getDisplayMetrics().density;
		for (TextView chip : presetChips) {
			long val = chip.getTag() instanceof Long ? (Long) chip.getTag() : 0L;
			boolean sel = (val == selectedNominal);
			GradientDrawable bg = new GradientDrawable();
			bg.setCornerRadius(10 * d);
			if (sel) {
				bg.setColor(Color.argb(42, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
				bg.setStroke(Math.max(1, (int) (1.4f * d)), accentColor);
				chip.setTextColor(Color.WHITE);
			} else {
				bg.setColor(Color.parseColor("#0F131C"));
				bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1AFFFFFF"));
				chip.setTextColor(Color.parseColor("#CBD5E1"));
			}
			chip.setBackground(bg);
		}
	}

	private LinearLayout createCard(float d) {
		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (16 * d));
		card.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#13161F"));
		bg.setCornerRadius(16 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		card.setBackground(bg);
		return card;
	}

	private void updateQrCode() {
		if (ivQr == null) return;
		String dynamicPayload = QrisDonationHelper.buildDynamicQris(baseQrisPayload, selectedNominal);
		currentQrBitmap = QrisDonationHelper.generateQrBitmap(dynamicPayload, 640);
		if (currentQrBitmap != null) ivQr.setImageBitmap(currentQrBitmap);
	}

	private void loadRemoteQrisIfAny() {
		FirebaseDatabase.getInstance().getReference("settings")
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snapshot) {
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
			@Override public void onDataChange(@NonNull DataSnapshot snapshot) {
				if (isFinishing() || isDestroyed()) return;
				List<DataSnapshot> list = new ArrayList<>();
				for (DataSnapshot ch : snapshot.child("donations").getChildren()) {
					list.add(ch);
				}
				Collections.sort(list, new Comparator<DataSnapshot>() {
					@Override public int compare(DataSnapshot a, DataSnapshot b) {
						return Long.compare(parseLongSafe(b.child("timestamp").getValue()), parseLongSafe(a.child("timestamp").getValue()));
					}
				});
				renderDonationHistory(list);
			}
			@Override public void onCancelled(@NonNull DatabaseError error) {
				renderDonationHistory(new ArrayList<DataSnapshot>());
			}
		};
		userRef.addValueEventListener(userDonationListener);
	}

	private void renderDonationHistory(List<DataSnapshot> list) {
		if (skeletonHelper != null) skeletonHelper.stop();
		if (historyContainer == null) return;
		historyContainer.removeAllViews();
		float d = getResources().getDisplayMetrics().density;

		if (list == null || list.isEmpty()) {
			LinearLayout emptyCard = createCard(d);
			TextView tvEmpty = new TextView(this);
			tvEmpty.setText("Belum ada riwayat donasi.");
			tvEmpty.setTextColor(Color.parseColor("#94A3B8"));
			tvEmpty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
			tvEmpty.setGravity(Gravity.CENTER);
			tvEmpty.setPadding(0, (int) (20 * d), 0, (int) (20 * d));
			emptyCard.addView(tvEmpty);
			historyContainer.addView(emptyCard);
			return;
		}

		SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy • HH:mm", new Locale("id", "ID"));
		for (DataSnapshot dSnap : list) {
			long nominal = parseLongSafe(dSnap.child("nominal").getValue());
			long ts = parseLongSafe(dSnap.child("timestamp").getValue());
			String status = dSnap.child("status").getValue() != null ? dSnap.child("status").getValue().toString() : "pending";
			boolean isVerified = "verified".equalsIgnoreCase(status) || "approved".equalsIgnoreCase(status);
			boolean isCancelled = "cancelled".equalsIgnoreCase(status) || "rejected".equalsIgnoreCase(status);

			LinearLayout itemCard = createCard(d);
			LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			icLp.bottomMargin = (int) (10 * d);
			itemCard.setLayoutParams(icLp);

			LinearLayout topRow = new LinearLayout(this);
			topRow.setOrientation(LinearLayout.HORIZONTAL);
			topRow.setGravity(Gravity.CENTER_VERTICAL);
			TextView tvNom = new TextView(this);
			tvNom.setText(QrisDonationHelper.formatRupiah(nominal));
			tvNom.setTextColor(Color.WHITE);
			tvNom.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
			tvNom.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			tvNom.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			String stText = isVerified ? "Terverifikasi" : (isCancelled ? "Dibatalkan" : "Diproses");
			String stColor = isVerified ? "#38BDF8" : (isCancelled ? "#F87171" : "#FBBF24");
			String stBgHex = isVerified ? "#1E38BDF8" : (isCancelled ? "#22EF4444" : "#24F59E0B");
			TextView tvSt = new TextView(this);
			tvSt.setText(stText);
			tvSt.setTextColor(Color.parseColor(stColor));
			tvSt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			tvSt.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			tvSt.setPadding((int) (10 * d), (int) (4 * d), (int) (10 * d), (int) (4 * d));
			GradientDrawable sBg = new GradientDrawable();
			sBg.setColor(Color.parseColor(stBgHex));
			sBg.setCornerRadius(999f);
			tvSt.setBackground(sBg);

			topRow.addView(tvNom);
			topRow.addView(tvSt);
			itemCard.addView(topRow);

			TextView tvDt = new TextView(this);
			tvDt.setText(ts > 0 ? sdf.format(new Date(ts)) : "-");
			tvDt.setTextColor(Color.parseColor("#94A3B8"));
			tvDt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			LinearLayout.LayoutParams dtLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			dtLp.topMargin = (int) (4 * d);
			tvDt.setLayoutParams(dtLp);
			itemCard.addView(tvDt);

			historyContainer.addView(itemCard);
		}
	}

	private String formatDotNumber(long v) {
		return NumberFormat.getNumberInstance(new Locale("id", "ID")).format(v);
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
			if (uploadProgress != null) uploadProgress.setVisibility(View.VISIBLE);
			if (tvUploadLabel != null) tvUploadLabel.setText("Memverifikasi...");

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
							@Override public void run() {
								if (uploadProgress != null) uploadProgress.setVisibility(View.GONE);
								if (tvUploadLabel != null) tvUploadLabel.setText("Upload Bukti Transfer");
								if ("duplicate".equalsIgnoreCase(status)) {
									DongflixToast.show(DonationActivity.this, "Bukti transfer ini sudah pernah digunakan sebelumnya!");
								} else if (autoVerified) {
									DongflixToast.show(DonationActivity.this, "Donasi terverifikasi! Lencana centang biru aktif.");
									closeReceiptView();
									selectTab(1);
								} else {
									DongflixToast.show(DonationActivity.this, "Bukti dikirim & masuk Diproses. " + (reason != null ? reason : ""));
									closeReceiptView();
									selectTab(1);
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
		if (nameColorAnim != null) {
			nameColorAnim.cancel();
			nameColorAnim = null;
		}
		if (countdownTimer != null) {
			countdownTimer.cancel();
			countdownTimer = null;
		}
		if (skeletonHelper != null) skeletonHelper.stop();
		if (userRef != null && userDonationListener != null) {
			userRef.removeEventListener(userDonationListener);
		}
		super.onDestroy();
	}
}
