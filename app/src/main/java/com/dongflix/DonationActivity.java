package com.dongflix;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.RectF;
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
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;
import com.google.android.material.bottomsheet.BottomSheetDialog;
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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

public class DonationActivity extends AppCompatActivity {

	private static final String TAG = "DonationActivity";
	private static final String ADMIN_EMAIL = "zahrulms01@gmail.com";
	private static final long MIN_NOMINAL = 1000L;
	private static final long MAX_NOMINAL = 5000000L;
	private static final long[] PRESETS = {10000L, 50000L, 100000L, 250000L, 500000L, 1000000L};

	private String userKey = "";
	private String displayName = "Pengguna";
	private String userEmail = "";
	private String baseQrisPayload = QrisDonationHelper.DEFAULT_QRIS_PAYLOAD;
	private long selectedNominal = 10000L;
	private String currentOrderId = "";
	private long currentExpiresAt = 0L;
	private Bitmap currentQrBitmap;
	private int accentColor = Color.parseColor("#3B82F6");

	// Main flow
	private FrameLayout btnAdminHeader;
	private boolean isAdminUser = false;
	private LinearLayout mainFlowRoot;
	private LinearLayout detailFlowRoot;
	private TextView tabDonasi;
	private TextView tabRiwayat;
	private ViewPager viewPager;
	private LinearLayout bottomBar;
	private TextView btnProcess;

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
	private final ArrayList<TextView> historyFilterChips = new ArrayList<>();
	private String activeHistoryFilter = "Semua";
	private final List<DataSnapshot> cachedDonations = new ArrayList<>();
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
		updateTabVisuals(0);
		updateProcessButtonState();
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

		// 1. Main Flow (Donasi + Riwayat dengan ViewPager bisa swipe kiri-kanan)
		mainFlowRoot = new LinearLayout(this);
		mainFlowRoot.setOrientation(LinearLayout.VERTICAL);
		mainFlowRoot.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		LinearLayout header = new LinearLayout(this);
		header.setOrientation(LinearLayout.VERTICAL);
		header.setPadding((int) (16 * d), statusH + (int) (12 * d), (int) (16 * d), (int) (16 * d));
		header.setBackground(new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{Color.argb(145, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)), Color.parseColor("#0F172A")}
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
		titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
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

		btnAdminHeader = new FrameLayout(this);
		btnAdminHeader.setLayoutParams(new LinearLayout.LayoutParams(backSz, backSz));
		GradientDrawable admBg = new GradientDrawable();
		admBg.setShape(GradientDrawable.OVAL);
		admBg.setColor(Color.parseColor("#26FFFFFF"));
		btnAdminHeader.setBackground(admBg);
		ImageView ivAdm = new ImageView(this);
		ivAdm.setLayoutParams(new FrameLayout.LayoutParams((int) (20 * d), (int) (20 * d), Gravity.CENTER));
		ivAdm.setImageResource(R.drawable.ic_crown_admin);
		btnAdminHeader.addView(ivAdm);
		isAdminUser = (userEmail != null && ADMIN_EMAIL.equalsIgnoreCase(userEmail.trim()));
		btnAdminHeader.setVisibility(isAdminUser ? View.VISIBLE : View.GONE);
		btnAdminHeader.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { showAdminPendingDonationsSheet(); }
		});

		topRow.addView(btnBack);
		topRow.addView(titleCol);
		topRow.addView(btnAdminHeader);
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
		twBg.setColor(Color.parseColor("#2A000000"));
		twBg.setCornerRadius(12 * d);
		tabWrap.setBackground(twBg);

		tabDonasi = buildSegmentedTab("Donasi");
		tabDonasi.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { if (viewPager != null) viewPager.setCurrentItem(0, true); }
		});
		tabRiwayat = buildSegmentedTab("Riwayat");
		tabRiwayat.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { if (viewPager != null) viewPager.setCurrentItem(1, true); }
		});
		tabWrap.addView(tabDonasi);
		tabWrap.addView(tabRiwayat);
		header.addView(tabWrap);
		mainFlowRoot.addView(header);

		// Page 0: Donasi ScrollView
		final ScrollView pageDonasi = new ScrollView(this);
		pageDonasi.setFillViewport(true);
		pageDonasi.setVerticalScrollBarEnabled(false);
		LinearLayout donBody = new LinearLayout(this);
		donBody.setOrientation(LinearLayout.VERTICAL);
		donBody.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (24 * d));
		donBody.addView(buildDonasiForm(d));
		pageDonasi.addView(donBody);

		// Page 1: Riwayat ScrollView
		final ScrollView pageRiwayat = new ScrollView(this);
		pageRiwayat.setFillViewport(true);
		pageRiwayat.setVerticalScrollBarEnabled(false);
		LinearLayout riwBody = new LinearLayout(this);
		riwBody.setOrientation(LinearLayout.VERTICAL);
		riwBody.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (24 * d));
		riwBody.addView(buildRiwayatTab(d));
		pageRiwayat.addView(riwBody);

		final View[] pages = {pageDonasi, pageRiwayat};
		viewPager = new ViewPager(this);
		viewPager.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
		viewPager.setAdapter(new PagerAdapter() {
			@Override public int getCount() { return pages.length; }
			@Override public boolean isViewFromObject(@NonNull View view, @NonNull Object obj) { return view == obj; }
			@NonNull @Override public Object instantiateItem(@NonNull ViewGroup container, int position) {
				container.addView(pages[position]);
				return pages[position];
			}
			@Override public void destroyItem(@NonNull ViewGroup container, int position, @NonNull Object obj) {
				container.removeView((View) obj);
			}
		});
		viewPager.addOnPageChangeListener(new ViewPager.OnPageChangeListener() {
			@Override public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {}
			@Override public void onPageSelected(int position) { updateTabVisuals(position); }
			@Override public void onPageScrollStateChanged(int state) {}
		});
		mainFlowRoot.addView(viewPager);

		// Sticky Bottom Bar
		View topLine = new View(this);
		topLine.setBackgroundColor(Color.parseColor("#1AFFFFFF"));
		mainFlowRoot.addView(topLine, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d))));

		bottomBar = new LinearLayout(this);
		bottomBar.setOrientation(LinearLayout.HORIZONTAL);
		bottomBar.setGravity(Gravity.CENTER_VERTICAL);
		bottomBar.setPadding((int) (18 * d), (int) (12 * d), (int) (18 * d), (int) (18 * d));
		bottomBar.setBackgroundColor(Color.parseColor("#11141C"));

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

		btnProcess = new TextView(this);
		btnProcess.setText("Proses Donasi");
		btnProcess.setTextColor(Color.WHITE);
		btnProcess.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnProcess.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		btnProcess.setGravity(Gravity.CENTER);
		btnProcess.setPadding((int) (24 * d), (int) (12 * d), (int) (24 * d), (int) (12 * d));
		btnProcess.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (!isNominalValid()) return;
				createPendingDonationAndOpenReceipt();
			}
		});
		bottomBar.addView(botLeft);
		bottomBar.addView(btnProcess);
		mainFlowRoot.addView(bottomBar);

		// 2. Detail Donasi / Receipt Paper Flow
		detailFlowRoot = buildReceiptView(statusH, d);
		detailFlowRoot.setVisibility(View.GONE);

		screenRoot.addView(mainFlowRoot);
		screenRoot.addView(detailFlowRoot);
		setContentView(screenRoot);
		refreshPresetChips();
	}

	private boolean isNominalValid() {
		return selectedNominal >= MIN_NOMINAL && selectedNominal <= MAX_NOMINAL;
	}

	private void updateProcessButtonState() {
		if (btnProcess == null) return;
		float d = getResources().getDisplayMetrics().density;
		boolean valid = isNominalValid();
		btnProcess.setEnabled(valid);
		btnProcess.setClickable(valid);
		GradientDrawable bg = new GradientDrawable();
		bg.setCornerRadius(12 * d);
		bg.setColor(valid ? accentColor : Color.parseColor("#334155"));
		btnProcess.setBackground(bg);
		btnProcess.setTextColor(valid ? Color.WHITE : Color.parseColor("#94A3B8"));
	}

	private TextView buildSegmentedTab(String label) {
		TextView tv = new TextView(this);
		tv.setText(label);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tv.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		tv.setGravity(Gravity.CENTER);
		tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
		return tv;
	}

	private void updateTabVisuals(int idx) {
		float d = getResources().getDisplayMetrics().density;
		boolean isDonasi = (idx == 0);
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
				} catch (Exception ignored) {
					val = MAX_NOMINAL + 1L;
				}
				selectedNominal = val;
				String fmt = (!digits.isEmpty() && val <= 999999999L) ? formatDotNumber(val) : digits;
				inputNominal.setText(fmt);
				inputNominal.setSelection(fmt.length());
				if (tvBottomTotal != null) tvBottomTotal.setText(QrisDonationHelper.formatRupiah(selectedNominal));
				refreshPresetChips();
				updateProcessButtonState();
				isFormattingNominal = false;
			}
		});
		nomCard.addView(inputNominal);

		TextView tvHint = new TextView(this);
		tvHint.setText("Min. 1.000 • maks. 5.000.000 per donasi");
		tvHint.setTextColor(Color.parseColor("#94A3B8"));
		tvHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		hLp.topMargin = (int) (8 * d);
		hLp.bottomMargin = (int) (12 * d);
		tvHint.setLayoutParams(hLp);
		nomCard.addView(tvHint);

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
						updateProcessButtonState();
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

		// Card 3: 4 Keuntungan Donatur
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
		ptLp.bottomMargin = (int) (12 * d);
		tvPkTitle.setLayoutParams(ptLp);
		perksCard.addView(tvPkTitle);

		// 1. Centang biru badge ASLI (ic_verified_blue shimmer!)
		LinearLayout perk1 = new LinearLayout(this);
		perk1.setOrientation(LinearLayout.HORIZONTAL);
		perk1.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams p1Lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		p1Lp.bottomMargin = (int) (10 * d);
		perk1.setLayoutParams(p1Lp);

		ShimmerIconView ivVerifiedBadge = new ShimmerIconView(this);
		LinearLayout.LayoutParams vsLp = new LinearLayout.LayoutParams((int) (20 * d), (int) (20 * d));
		vsLp.rightMargin = (int) (10 * d);
		ivVerifiedBadge.setLayoutParams(vsLp);
		ivVerifiedBadge.setImageResource(R.drawable.ic_verified_blue);

		TextView tvP1 = new TextView(this);
		tvP1.setText("Lencana centang biru asli di profil & komentar");
		tvP1.setTextColor(Color.parseColor("#E2E8F0"));
		tvP1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		perk1.addView(ivVerifiedBadge);
		perk1.addView(tvP1);
		perksCard.addView(perk1);

		// 2. Warna nama berubah beberapa warna dalam 3 detik + shimmer
		LinearLayout perk2 = new LinearLayout(this);
		perk2.setOrientation(LinearLayout.HORIZONTAL);
		perk2.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams p2Lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		p2Lp.bottomMargin = (int) (10 * d);
		perk2.setLayoutParams(p2Lp);
		perk2.addView(buildPerkDot(accentColor, d));

		tvPerkNameColor = new ShimmerTextView(this);
		tvPerkNameColor.setText("Warna nama berkilau & mode otomatis (0,5 detik)");
		tvPerkNameColor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvPerkNameColor.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		tvPerkNameColor.setShimmerEnabled(true);
		startNameColorCycle();
		perk2.addView(tvPerkNameColor);
		perksCard.addView(perk2);

		// 3. Ganti font nama eksklusif
		perksCard.addView(buildSimplePerkRow("Ganti font nama eksklusif (5 pilihan font keren)", d, true));

		// 4. Foto profil & banner bergerak (GIF / WebP)
		perksCard.addView(buildSimplePerkRow("Foto profil & banner bergerak (GIF & WebP)", d, true));

		// 5. Buka akses lebih banyak pilihan ikon aplikasi
		perksCard.addView(buildSimplePerkRow("Buka akses lebih banyak pilihan ikon aplikasi", d, true));

		// 6. Bantu Dongflix tetap bertahan dan gratis selamanya
		perksCard.addView(buildSimplePerkRow("Bantu Dongflix tetap bertahan dan gratis selamanya", d, false));

		col.addView(perksCard);
		return col;
	}

	private View buildPerkDot(int color, float d) {
		View dot = new View(this);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) (7 * d), (int) (7 * d));
		lp.leftMargin = (int) (6 * d);
		lp.rightMargin = (int) (17 * d);
		dot.setLayoutParams(lp);
		GradientDrawable bg = new GradientDrawable();
		bg.setShape(GradientDrawable.OVAL);
		bg.setColor(color);
		dot.setBackground(bg);
		return dot;
	}

	private LinearLayout buildSimplePerkRow(String text, float d, boolean hasBottomMargin) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		if (hasBottomMargin) lp.bottomMargin = (int) (10 * d);
		row.setLayoutParams(lp);
		row.addView(buildPerkDot(accentColor, d));
		TextView tv = new TextView(this);
		tv.setText(text);
		tv.setTextColor(Color.parseColor("#E2E8F0"));
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		row.addView(tv);
		return row;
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

		// Filter chips: Semua, Berhasil, Menunggu, Kedaluwarsa (sesuai referensi gambar 1)
		HorizontalScrollView hsv = new HorizontalScrollView(this);
		hsv.setHorizontalScrollBarEnabled(false);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		hLp.bottomMargin = (int) (12 * d);
		hsv.setLayoutParams(hLp);
		LinearLayout chipRow = new LinearLayout(this);
		chipRow.setOrientation(LinearLayout.HORIZONTAL);
		historyFilterChips.clear();
		String[] filters = {"Semua", "Berhasil", "Menunggu", "Kedaluwarsa"};
		for (final String f : filters) {
			TextView chip = new TextView(this);
			chip.setText(f);
			chip.setTag(f);
			chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			chip.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
			chip.setPadding((int) (14 * d), (int) (7 * d), (int) (14 * d), (int) (7 * d));
			LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			cLp.rightMargin = (int) (8 * d);
			chip.setLayoutParams(cLp);
			chip.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					activeHistoryFilter = f;
					refreshHistoryFilterChips();
					renderDonationHistory(cachedDonations);
				}
			});
			historyFilterChips.add(chip);
			chipRow.addView(chip);
		}
		hsv.addView(chipRow);
		wrap.addView(hsv);
		refreshHistoryFilterChips();

		historyContainer = new LinearLayout(this);
		historyContainer.setOrientation(LinearLayout.VERTICAL);
		skeletonHelper = new SkeletonPlaceholderHelper();
		historyContainer.addView(skeletonHelper.createListSkeleton(this, 4, true));
		skeletonHelper.start();
		wrap.addView(historyContainer);
		return wrap;
	}

	private void refreshHistoryFilterChips() {
		float d = getResources().getDisplayMetrics().density;
		for (TextView chip : historyFilterChips) {
			boolean sel = activeHistoryFilter.equals(chip.getTag());
			GradientDrawable bg = new GradientDrawable();
			bg.setCornerRadius(999f);
			if (sel) {
				bg.setColor(accentColor);
				chip.setTextColor(Color.WHITE);
			} else {
				bg.setColor(Color.parseColor("#141720"));
				bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1AFFFFFF"));
				chip.setTextColor(Color.parseColor("#94A3B8"));
			}
			chip.setBackground(bg);
		}
	}

	private LinearLayout buildReceiptView(int statusH, float d) {
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#0B0C10"));
		root.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Header Detail Donasi + tombol Refresh & Kirim Laporan (Telegram)
		LinearLayout header = new LinearLayout(this);
		header.setOrientation(LinearLayout.HORIZONTAL);
		header.setGravity(Gravity.CENTER_VERTICAL);
		header.setPadding((int) (16 * d), statusH + (int) (12 * d), (int) (16 * d), (int) (34 * d));
		header.setBackground(new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{Color.argb(175, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)), accentColor}
		));

		FrameLayout btnBack = new FrameLayout(this);
		LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d));
		bLp.rightMargin = (int) (12 * d);
		btnBack.setLayoutParams(bLp);
		ImageView ivBack = new ImageView(this);
		ivBack.setLayoutParams(new FrameLayout.LayoutParams((int) (20 * d), (int) (20 * d), Gravity.CENTER));
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnBack.addView(ivBack);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { closeReceiptView(); }
		});

		TextView tvHTitle = new TextView(this);
		tvHTitle.setText("Detail Donasi");
		tvHTitle.setTextColor(Color.WHITE);
		tvHTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18.5f);
		tvHTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvHTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		// Tombol Kirim Laporan ke Telegram
		FrameLayout btnReport = new FrameLayout(this);
		LinearLayout.LayoutParams rpLp = new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d));
		rpLp.rightMargin = (int) (6 * d);
		btnReport.setLayoutParams(rpLp);
		ImageView ivReport = new ImageView(this);
		ivReport.setLayoutParams(new FrameLayout.LayoutParams((int) (20 * d), (int) (20 * d), Gravity.CENTER));
		ivReport.setImageResource(R.drawable.ic_report);
		ivReport.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnReport.addView(ivReport);
		btnReport.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { sendDonationReportToTelegram(); }
		});

		// Tombol Refresh (ikon ic_refresh baru)
		FrameLayout btnRefresh = new FrameLayout(this);
		btnRefresh.setLayoutParams(new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d)));
		ImageView ivRef = new ImageView(this);
		ivRef.setLayoutParams(new FrameLayout.LayoutParams((int) (20 * d), (int) (20 * d), Gravity.CENTER));
		ivRef.setImageResource(R.drawable.ic_refresh);
		ivRef.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnRefresh.addView(ivRef);
		btnRefresh.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				refreshCurrentDonationStatus();
			}
		});

		header.addView(btnBack);
		header.addView(tvHTitle);
		header.addView(btnReport);
		header.addView(btnRefresh);
		root.addView(header);

		ScrollView sv = new ScrollView(this);
		sv.setFillViewport(true);
		sv.setVerticalScrollBarEnabled(false);
		sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
		// Kertas catatan masuk ke header sedikit (-20dp overlap!)
		LinearLayout.LayoutParams svLp = (LinearLayout.LayoutParams) sv.getLayoutParams();
		svLp.topMargin = -(int) (20 * d);
		sv.setLayoutParams(svLp);

		LinearLayout body = new LinearLayout(this);
		body.setOrientation(LinearLayout.VERTICAL);
		body.setPadding((int) (16 * d), 0, (int) (16 * d), (int) (28 * d));

		// Kertas catatan dengan ujung bergerigi + watermark logo Dongflix pudar di seluruh kertas
		ReceiptPaperLayout paper = new ReceiptPaperLayout(this);
		paper.setOrientation(LinearLayout.VERTICAL);
		paper.setPadding((int) (18 * d), (int) (26 * d), (int) (18 * d), (int) (28 * d));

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
		cdBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#44FBBF24"));
		tvCountdown.setBackground(cdBg);

		stRow.addView(stLeft);
		stRow.addView(tvCountdown);
		paper.addView(stRow);

		View div1 = new View(this);
		LinearLayout.LayoutParams dvLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d)));
		dvLp.setMargins(0, (int) (14 * d), 0, (int) (14 * d));
		div1.setLayoutParams(dvLp);
		div1.setBackgroundColor(Color.parseColor("#18FFFFFF"));
		paper.addView(div1);

		// Total Bayar + tombol Salin TANPA background biru (ikon ic_copy + tulisan "Salin")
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

		LinearLayout btnCopy = new LinearLayout(this);
		btnCopy.setOrientation(LinearLayout.HORIZONTAL);
		btnCopy.setGravity(Gravity.CENTER_VERTICAL);
		btnCopy.setPadding((int) (6 * d), (int) (6 * d), (int) (2 * d), (int) (6 * d));
		ImageView ivCopy = new ImageView(this);
		LinearLayout.LayoutParams cpIcLp = new LinearLayout.LayoutParams((int) (16 * d), (int) (16 * d));
		cpIcLp.rightMargin = (int) (5 * d);
		ivCopy.setLayoutParams(cpIcLp);
		ivCopy.setImageResource(R.drawable.ic_copy);
		ivCopy.setColorFilter(Color.parseColor("#CBD5E1"), PorterDuff.Mode.SRC_IN);
		TextView tvCopy = new TextView(this);
		tvCopy.setText("Salin");
		tvCopy.setTextColor(Color.parseColor("#CBD5E1"));
		tvCopy.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvCopy.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		btnCopy.addView(ivCopy);
		btnCopy.addView(tvCopy);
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
		paper.addView(totRow);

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
		paper.addView(tvDetailOrderId);

		// QR Code diperbesar agar mudah di-scan
		FrameLayout qrBox = new FrameLayout(this);
		int qrSz = (int) (276 * d);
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
		paper.addView(qrBox);

		// Unduh QRIS button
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
		paper.addView(btnSaveQr);

		paper.addView(buildSummaryRow("Nama", QrisDonationHelper.MERCHANT_DISPLAY_NAME, false, d));
		LinearLayout amtRow = buildSummaryRow("Jumlah", QrisDonationHelper.formatRupiah(selectedNominal), true, d);
		tvDetailAmountRow = amtRow.findViewWithTag("val");
		paper.addView(amtRow);

		TextView tvNote = new TextView(this);
		tvNote.setText("Scan QRIS di atas dari aplikasi bank atau e-wallet mana saja. Jika ada kendala, gunakan tombol laporan di kanan atas.");
		tvNote.setTextColor(Color.parseColor("#94A3B8"));
		tvNote.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		LinearLayout.LayoutParams ntLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		ntLp.topMargin = (int) (12 * d);
		tvNote.setLayoutParams(ntLp);
		paper.addView(tvNote);

		body.addView(paper);

		// Tombol Upload Bukti Donasi tepat DI ATAS Batalkan Donasi (di luar kertas catatan)
		LinearLayout btnUploadProof = new LinearLayout(this);
		btnUploadProof.setOrientation(LinearLayout.HORIZONTAL);
		btnUploadProof.setGravity(Gravity.CENTER);
		btnUploadProof.setPadding(0, (int) (13 * d), 0, (int) (13 * d));
		LinearLayout.LayoutParams upLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		upLp.topMargin = (int) (14 * d);
		btnUploadProof.setLayoutParams(upLp);
		GradientDrawable upBg = new GradientDrawable();
		upBg.setColor(accentColor);
		upBg.setCornerRadius(12 * d);
		btnUploadProof.setBackground(upBg);

		uploadProgress = new ProgressBar(this);
		LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
		prLp.rightMargin = (int) (8 * d);
		uploadProgress.setLayoutParams(prLp);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			uploadProgress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
		}
		uploadProgress.setVisibility(View.GONE);

		tvUploadLabel = new TextView(this);
		tvUploadLabel.setText("Upload Bukti Donasi");
		tvUploadLabel.setTextColor(Color.WHITE);
		tvUploadLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvUploadLabel.setTypeface(FontHelper.getBold(this), Typeface.BOLD);

		btnUploadProof.addView(uploadProgress);
		btnUploadProof.addView(tvUploadLabel);
		btnUploadProof.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
				pick.setType("image/*");
				startActivityForResult(Intent.createChooser(pick, "Pilih Bukti Donasi"), QrisDonationHelper.REQ_PICK_DONATION_PROOF);
			}
		});
		body.addView(btnUploadProof);

		// Tombol Batalkan Donasi ditaruh DI LUAR kertas catatan!
		TextView btnCancel = new TextView(this);
		btnCancel.setText("Batalkan Donasi");
		btnCancel.setTextColor(Color.parseColor("#FF4D4F"));
		btnCancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnCancel.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		btnCancel.setGravity(Gravity.CENTER);
		btnCancel.setPadding(0, (int) (13 * d), 0, (int) (13 * d));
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
			@Override public void onClick(View v) { cancelCurrentDonation(); }
		});
		body.addView(btnCancel);

		sv.addView(body);
		root.addView(sv);
		return root;
	}

	/**
	 * Custom receipt paper layout with scalloped top/bottom edges
	 * and faint tiled Dongflix logo watermark across the entire card.
	 */
	private class ReceiptPaperLayout extends LinearLayout {
		private final Paint paperPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final Paint wmPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
		private final Path clipPath = new Path();
		private final Bitmap logoBmp;

		ReceiptPaperLayout(Context ctx) {
			super(ctx);
			setWillNotDraw(false);
			paperPaint.setColor(Color.parseColor("#141923"));
			wmPaint.setAlpha(18);
			logoBmp = BitmapFactory.decodeResource(getResources(), R.drawable.img_splash_logo);
		}

		@Override
		protected void onDraw(Canvas canvas) {
			int w = getWidth();
			int h = getHeight();
			if (w <= 0 || h <= 0) return;
			float d = getResources().getDisplayMetrics().density;
			float notchR = 7f * d;
			float notchStep = 24f * d;

			clipPath.reset();
			clipPath.moveTo(0, notchR);
			float x = notchStep * 0.5f;
			while (x < w - notchR) {
				clipPath.lineTo(x - notchR, 0);
				clipPath.arcTo(new RectF(x - notchR, -notchR, x + notchR, notchR), 180f, -180f, false);
				x += notchStep;
			}
			clipPath.lineTo(w, 0);
			clipPath.lineTo(w, h);
			x = w - notchStep * 0.5f;
			while (x > notchR) {
				clipPath.lineTo(x + notchR, h);
				clipPath.arcTo(new RectF(x - notchR, h - notchR, x + notchR, h + notchR), 0f, -180f, false);
				x -= notchStep;
			}
			clipPath.lineTo(0, h);
			clipPath.close();

			canvas.save();
			canvas.clipPath(clipPath);
			canvas.drawRect(0, 0, w, h, paperPaint);

			// Tiled faint Dongflix logo watermark across the entire receipt paper
			if (logoBmp != null) {
				float tileSz = 42f * d;
				float stepX = 96f * d;
				float stepY = 86f * d;
				canvas.save();
				canvas.rotate(-22f, w * 0.5f, h * 0.5f);
				for (float py = -h * 0.4f; py < h * 1.4f; py += stepY) {
					for (float px = -w * 0.4f; px < w * 1.4f; px += stepX) {
						canvas.drawBitmap(logoBmp, null, new RectF(px, py, px + tileSz, py + tileSz), wmPaint);
					}
				}
				canvas.restore();
			}
			canvas.restore();
			super.onDraw(canvas);
		}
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

	private void createPendingDonationAndOpenReceipt() {
		long now = System.currentTimeMillis();
		currentOrderId = String.valueOf(now % 1000000L);
		currentExpiresAt = now + (24L * 60L * 60L * 1000L);

		if (userKey != null && !userKey.trim().isEmpty()) {
			HashMap<String, Object> pending = new HashMap<>();
			pending.put("orderId", currentOrderId);
			pending.put("nominal", selectedNominal);
			pending.put("status", "pending");
			pending.put("timestamp", now);
			pending.put("expiresAt", currentExpiresAt);
			pending.put("name", displayName);
			pending.put("email", userEmail);
			FirebaseDatabase.getInstance().getReference("users")
				.child(userKey).child("donations").child(currentOrderId).setValue(pending);
		}
		openReceiptView(currentOrderId, selectedNominal, currentExpiresAt);
	}

	private void openReceiptView(String orderId, long nominal, long expiresAt) {
		currentOrderId = orderId;
		selectedNominal = nominal;
		currentExpiresAt = expiresAt > 0 ? expiresAt : (System.currentTimeMillis() + 24L * 60L * 60L * 1000L);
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

	private void cancelCurrentDonation() {
		if (userKey != null && !userKey.trim().isEmpty() && !currentOrderId.isEmpty()) {
			FirebaseDatabase.getInstance().getReference("users")
				.child(userKey).child("donations").child(currentOrderId).child("status").setValue("cancelled");
		}
		DongflixToast.show(this, "Donasi dibatalkan");
		closeReceiptView();
		if (viewPager != null) viewPager.setCurrentItem(1, true);
	}

	private void refreshCurrentDonationStatus() {
		if (userKey == null || userKey.trim().isEmpty() || currentOrderId.isEmpty()) {
			DongflixToast.show(this, "Status diperbarui");
			return;
		}
		FirebaseDatabase.getInstance().getReference("users")
			.child(userKey).child("donations").child(currentOrderId)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed()) return;
					String st = snap.child("status").getValue() != null ? snap.child("status").getValue().toString() : "pending";
					if ("verified".equalsIgnoreCase(st) || "approved".equalsIgnoreCase(st)) {
						DongflixToast.show(DonationActivity.this, "Donasi berhasil diverifikasi!");
						closeReceiptView();
						if (viewPager != null) viewPager.setCurrentItem(1, true);
					} else {
						DongflixToast.show(DonationActivity.this, "Status: " + ("cancelled".equalsIgnoreCase(st) ? "Dibatalkan" : "Menunggu pembayaran"));
					}
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {
					DongflixToast.show(DonationActivity.this, "Gagal memuat status");
				}
			});
	}

	private void sendDonationReportToTelegram() {
		String msg = "📩 *Laporan Donasi Dongflix*\n"
			+ "ID: `#" + currentOrderId + "`\n"
			+ "Nama: " + displayName + "\n"
			+ "Email: " + (userEmail != null ? userEmail : "-") + "\n"
			+ "Nominal: " + QrisDonationHelper.formatRupiah(selectedNominal) + "\n"
			+ "Status: Menunggu verifikasi";
		DongflixToast.show(this, "Mengirim laporan...");
		TelegramReportHelper.sendMessage(this, msg, new TelegramReportHelper.ReportCallback() {
			@Override public void onResult(boolean success) {
				DongflixToast.show(DonationActivity.this, success ? "Laporan terkirim ke admin!" : "Gagal mengirim laporan");
			}
		});
	}

	private void startCountdown() {
		if (countdownTimer != null) countdownTimer.cancel();
		long remain = Math.max(0L, currentExpiresAt - System.currentTimeMillis());
		countdownTimer = new CountDownTimer(remain, 1000L) {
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
				String roleSt = snapshot.child("status").getValue() != null ? snapshot.child("status").getValue().toString() : "";
				boolean admFlag = Boolean.TRUE.equals(snapshot.child("isAdmin").getValue(Boolean.class));
				if ("admin".equalsIgnoreCase(roleSt) || admFlag) {
					isAdminUser = true;
					if (btnAdminHeader != null) btnAdminHeader.setVisibility(View.VISIBLE);
				}
				List<DataSnapshot> list = new ArrayList<>();
				for (DataSnapshot ch : snapshot.child("donations").getChildren()) {
					list.add(ch);
				}
				Collections.sort(list, new Comparator<DataSnapshot>() {
					@Override public int compare(DataSnapshot a, DataSnapshot b) {
						return Long.compare(parseLongSafe(b.child("timestamp").getValue()), parseLongSafe(a.child("timestamp").getValue()));
					}
				});
				cachedDonations.clear();
				cachedDonations.addAll(list);
				renderDonationHistory(cachedDonations);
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

		long now = System.currentTimeMillis();
		SimpleDateFormat dateSdf = new SimpleDateFormat("dd MMM yyyy", new Locale("id", "ID"));
		SimpleDateFormat timeSdf = new SimpleDateFormat("HH:mm", new Locale("id", "ID"));
		LinkedHashMap<String, ArrayList<DataSnapshot>> byDate = new LinkedHashMap<>();

		for (DataSnapshot dSnap : list) {
			String rawSt = dSnap.child("status").getValue() != null ? dSnap.child("status").getValue().toString() : "pending";
			long expAt = parseLongSafe(dSnap.child("expiresAt").getValue());
			boolean isVerified = "verified".equalsIgnoreCase(rawSt) || "approved".equalsIgnoreCase(rawSt);
			boolean isExpired = "cancelled".equalsIgnoreCase(rawSt) || "rejected".equalsIgnoreCase(rawSt)
				|| ("pending".equalsIgnoreCase(rawSt) && expAt > 0 && now > expAt);
			boolean isPending = !isVerified && !isExpired;

			if ("Berhasil".equals(activeHistoryFilter) && !isVerified) continue;
			if ("Menunggu".equals(activeHistoryFilter) && !isPending) continue;
			if ("Kedaluwarsa".equals(activeHistoryFilter) && !isExpired) continue;

			long ts = parseLongSafe(dSnap.child("timestamp").getValue());
			String dKey = ts > 0 ? dateSdf.format(new Date(ts)) : "Riwayat";
			ArrayList<DataSnapshot> group = byDate.get(dKey);
			if (group == null) {
				group = new ArrayList<>();
				byDate.put(dKey, group);
			}
			group.add(dSnap);
		}

		if (byDate.isEmpty()) {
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

		for (HashMap.Entry<String, ArrayList<DataSnapshot>> entry : byDate.entrySet()) {
			TextView tvDateHdr = new TextView(this);
			tvDateHdr.setText(entry.getKey());
			tvDateHdr.setTextColor(Color.parseColor("#CBD5E1"));
			tvDateHdr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			tvDateHdr.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			tvDateHdr.setPadding((int) (2 * d), (int) (10 * d), 0, (int) (8 * d));
			historyContainer.addView(tvDateHdr);

			for (DataSnapshot dSnap : entry.getValue()) {
				final String ordId = dSnap.child("orderId").getValue() != null ? dSnap.child("orderId").getValue().toString() : dSnap.getKey();
				final long nominal = parseLongSafe(dSnap.child("nominal").getValue());
				final long ts = parseLongSafe(dSnap.child("timestamp").getValue());
				final long expAt = parseLongSafe(dSnap.child("expiresAt").getValue());
				String rawSt = dSnap.child("status").getValue() != null ? dSnap.child("status").getValue().toString() : "pending";
				boolean isVerified = "verified".equalsIgnoreCase(rawSt) || "approved".equalsIgnoreCase(rawSt);
				boolean isExpired = "cancelled".equalsIgnoreCase(rawSt) || "rejected".equalsIgnoreCase(rawSt)
					|| ("pending".equalsIgnoreCase(rawSt) && expAt > 0 && now > expAt);
				final boolean isPending = !isVerified && !isExpired;

				LinearLayout itemCard = createCard(d);
				itemCard.setOrientation(LinearLayout.HORIZONTAL);
				itemCard.setGravity(Gravity.CENTER_VERTICAL);
				LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				icLp.bottomMargin = (int) (8 * d);
				itemCard.setLayoutParams(icLp);

				FrameLayout icCircle = new FrameLayout(this);
				LinearLayout.LayoutParams ccLp = new LinearLayout.LayoutParams((int) (38 * d), (int) (38 * d));
				ccLp.rightMargin = (int) (12 * d);
				icCircle.setLayoutParams(ccLp);
				GradientDrawable ccBg = new GradientDrawable();
				ccBg.setShape(GradientDrawable.OVAL);
				ccBg.setColor(Color.parseColor(isVerified ? "#1F10B981" : (isExpired ? "#22EF4444" : "#24F59E0B")));
				icCircle.setBackground(ccBg);
				ImageView ivSt = new ImageView(this);
				ivSt.setLayoutParams(new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.CENTER));
				ivSt.setImageResource(isVerified ? R.drawable.ic_check : R.drawable.ic_history);
				ivSt.setColorFilter(Color.parseColor(isVerified ? "#34D399" : (isExpired ? "#F87171" : "#FBBF24")), PorterDuff.Mode.SRC_IN);
				icCircle.addView(ivSt);

				LinearLayout midCol = new LinearLayout(this);
				midCol.setOrientation(LinearLayout.VERTICAL);
				midCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
				TextView tvNom = new TextView(this);
				tvNom.setText(formatDotNumber(nominal));
				tvNom.setTextColor(Color.WHITE);
				tvNom.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
				tvNom.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
				TextView tvMeta = new TextView(this);
				tvMeta.setText("QRIS • " + (ts > 0 ? timeSdf.format(new Date(ts)) : "-"));
				tvMeta.setTextColor(Color.parseColor("#94A3B8"));
				tvMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
				midCol.addView(tvNom);
				midCol.addView(tvMeta);

				String stText = isVerified ? "Berhasil" : (isExpired ? "Kedaluwarsa" : "Menunggu");
				String stColor = isVerified ? "#34D399" : (isExpired ? "#F87171" : "#FBBF24");
				String stBgHex = isVerified ? "#1F10B981" : (isExpired ? "#22EF4444" : "#24F59E0B");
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

				itemCard.addView(icCircle);
				itemCard.addView(midCol);
				itemCard.addView(tvSt);

				if (isPending && ordId != null) {
					itemCard.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							openReceiptView(ordId, nominal, expAt);
						}
					});
				}
				historyContainer.addView(itemCard);
			}
		}
	}

	private void showAdminPendingDonationsSheet() {
		final float d = getResources().getDisplayMetrics().density;
		final BottomSheetDialog sheet = new BottomSheetDialog(this);
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (14 * d), (int) (18 * d), (int) (24 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#11141C"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		TextView tvHead = new TextView(this);
		tvHead.setText("Donasi Menunggu Persetujuan");
		tvHead.setTextColor(Color.WHITE);
		tvHead.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
		tvHead.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		root.addView(tvHead);

		final LinearLayout listBox = new LinearLayout(this);
		listBox.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams lbLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lbLp.topMargin = (int) (14 * d);
		listBox.setLayoutParams(lbLp);

		TextView tvLoading = new TextView(this);
		tvLoading.setText("Memuat daftar...");
		tvLoading.setTextColor(Color.parseColor("#94A3B8"));
		listBox.addView(tvLoading);

		ScrollView sv = new ScrollView(this);
		sv.addView(listBox);
		root.addView(sv);

		FirebaseDatabase.getInstance().getReference("users")
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot usersSnap) {
					if (isFinishing() || isDestroyed()) return;
					listBox.removeAllViews();
					int foundCount = 0;
					for (DataSnapshot uSnap : usersSnap.getChildren()) {
						final String uKey = uSnap.getKey();
						if (uKey == null) continue;
						for (DataSnapshot dSnap : uSnap.child("donations").getChildren()) {
							final String ordId = dSnap.getKey();
							if (ordId == null) continue;
							String st = dSnap.child("status").getValue() != null ? dSnap.child("status").getValue().toString() : "";
							if (!"pending".equalsIgnoreCase(st)) continue;
							foundCount++;
							final long nom = parseLongSafe(dSnap.child("nominal").getValue());
							String name = dSnap.child("name").getValue() != null ? dSnap.child("name").getValue().toString() : uKey.replace(",", ".");
							String email = dSnap.child("email").getValue() != null ? dSnap.child("email").getValue().toString() : uKey.replace(",", ".");

							final LinearLayout row = new LinearLayout(DonationActivity.this);
							row.setOrientation(LinearLayout.VERTICAL);
							row.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
							LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
								ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
							);
							rLp.bottomMargin = (int) (10 * d);
							row.setLayoutParams(rLp);
							GradientDrawable rBg = new GradientDrawable();
							rBg.setColor(Color.parseColor("#181C26"));
							rBg.setCornerRadius(12 * d);
							row.setBackground(rBg);

							TextView tvN = new TextView(DonationActivity.this);
							tvN.setText(name + " • " + QrisDonationHelper.formatRupiah(nom));
							tvN.setTextColor(Color.WHITE);
							tvN.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
							tvN.setTypeface(FontHelper.getBold(DonationActivity.this), Typeface.BOLD);

							TextView tvE = new TextView(DonationActivity.this);
							tvE.setText(email + "  (#" + ordId + ")");
							tvE.setTextColor(Color.parseColor("#94A3B8"));
							tvE.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);

							LinearLayout btns = new LinearLayout(DonationActivity.this);
							btns.setOrientation(LinearLayout.HORIZONTAL);
							LinearLayout.LayoutParams btLp = new LinearLayout.LayoutParams(
								ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
							);
							btLp.topMargin = (int) (10 * d);
							btns.setLayoutParams(btLp);

							TextView btnApprove = new TextView(DonationActivity.this);
							btnApprove.setText("Setujui");
							btnApprove.setTextColor(Color.WHITE);
							btnApprove.setGravity(Gravity.CENTER);
							btnApprove.setPadding(0, (int) (9 * d), 0, (int) (9 * d));
							LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
							aLp.rightMargin = (int) (8 * d);
							btnApprove.setLayoutParams(aLp);
							GradientDrawable aBg = new GradientDrawable();
							aBg.setColor(Color.parseColor("#10B981"));
							aBg.setCornerRadius(10 * d);
							btnApprove.setBackground(aBg);
							btnApprove.setOnClickListener(new View.OnClickListener() {
								@Override public void onClick(View v) {
									DatabaseReference uRef = FirebaseDatabase.getInstance().getReference("users").child(uKey);
									uRef.child("donations").child(ordId).child("status").setValue("verified");
									uRef.child("isDonatur").setValue(true);
									uRef.child("donaturNominal").runTransaction(new com.google.firebase.database.Transaction.Handler() {
										@NonNull @Override
										public com.google.firebase.database.Transaction.Result doTransaction(@NonNull com.google.firebase.database.MutableData cur) {
											long prev = parseLongSafe(cur.getValue());
											cur.setValue(prev + nom);
											return com.google.firebase.database.Transaction.success(cur);
										}
										@Override public void onComplete(@Nullable DatabaseError error, boolean committed, @Nullable DataSnapshot snap) {}
									});
									listBox.removeView(row);
									DongflixToast.show(DonationActivity.this, "Donasi disetujui!");
								}
							});

							TextView btnReject = new TextView(DonationActivity.this);
							btnReject.setText("Tolak");
							btnReject.setTextColor(Color.parseColor("#FCA5A5"));
							btnReject.setGravity(Gravity.CENTER);
							btnReject.setPadding(0, (int) (9 * d), 0, (int) (9 * d));
							btnReject.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
							GradientDrawable rjBg = new GradientDrawable();
							rjBg.setColor(Color.parseColor("#29EF4444"));
							rjBg.setCornerRadius(10 * d);
							btnReject.setBackground(rjBg);
							btnReject.setOnClickListener(new View.OnClickListener() {
								@Override public void onClick(View v) {
									FirebaseDatabase.getInstance().getReference("users").child(uKey)
										.child("donations").child(ordId).child("status").setValue("rejected");
									listBox.removeView(row);
									DongflixToast.show(DonationActivity.this, "Donasi ditolak");
								}
							});

							btns.addView(btnApprove);
							btns.addView(btnReject);
							row.addView(tvN);
							row.addView(tvE);
							row.addView(btns);
							listBox.addView(row);
						}
					}
					if (foundCount == 0) {
						TextView tvNone = new TextView(DonationActivity.this);
						tvNone.setText("Tidak ada donasi yang menunggu persetujuan.");
						tvNone.setTextColor(Color.parseColor("#94A3B8"));
						tvNone.setPadding(0, (int) (18 * d), 0, (int) (18 * d));
						listBox.addView(tvNone);
					}
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});

		sheet.setContentView(root);
		View bs = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
		if (bs != null) bs.setBackgroundColor(Color.TRANSPARENT);
		sheet.show();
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
			QrisDonationHelper.activeOrderId = currentOrderId;
			QrisDonationHelper.processDonationReceipt(
				this, imgUri, userKey, displayName, userEmail, selectedNominal,
				new QrisDonationHelper.VerificationCallback() {
					@Override
					public void onResult(final boolean autoVerified, final long nominal, final String status, final String reason) {
						runOnUiThread(new Runnable() {
							@Override public void run() {
								if (uploadProgress != null) uploadProgress.setVisibility(View.GONE);
								if (tvUploadLabel != null) tvUploadLabel.setText("Upload Bukti Donasi");
								if ("duplicate".equalsIgnoreCase(status)) {
									DongflixToast.show(DonationActivity.this, "Bukti transfer ini sudah pernah digunakan!");
								} else if (autoVerified) {
									DongflixToast.show(DonationActivity.this, "Donasi terverifikasi! Lencana centang biru aktif.");
									closeReceiptView();
									if (viewPager != null) viewPager.setCurrentItem(1, true);
								} else {
									DongflixToast.show(DonationActivity.this, "Bukti dikirim & menunggu persetujuan admin.");
								}
							}
						});
					}
				}
			);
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
