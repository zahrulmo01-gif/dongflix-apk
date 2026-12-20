package com.dongflix;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;

public class HistoryActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL =
		"https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";

	private RecyclerView recyclerHistory;
	private LinearLayout layoutEmpty;
	private LinearLayout topBar;
	private FrameLayout btnBack;
	private TextView tvTitle;
	private LinearLayout pillSearch;
	private LinearLayout pillDelete;
	private LinearLayout inlineSearchPill;
	private LinearLayout selectionBar;
	private TextView tvSelectedCount;
	private LinearLayout skeletonContainer;
	private SkeletonPlaceholderHelper skeletonHelper;
	private EditText inputSearch;
	private String searchQuery = "";
	private boolean isLoading = true;
	private boolean isSelectionMode = false;
	private int accentColor = Color.parseColor("#3B82F6");
	private final HashSet<String> selectedSlugs = new HashSet<>();
	private final ArrayList<HashMap<String, Object>> historyItems = new ArrayList<>();
	private String currentUserKey = "";
	private DatabaseReference historyRef;
	private ValueEventListener historyListener;

	@Override
	protected void onCreate(@Nullable Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		accentColor = ThemeAccentHelper.getPrimaryColor(this);
		setupTransparentStatusBar();
		buildUi();
		attachHistoryListener();
	}

	@Override
	protected void onDestroy() {
		if (skeletonHelper != null) skeletonHelper.stop();
		if (historyRef != null && historyListener != null) {
			historyRef.removeEventListener(historyListener);
		}
		super.onDestroy();
	}

	@Override
	public void onBackPressed() {
		if (isSelectionMode) {
			exitSelectionMode();
			return;
		}
		if (inlineSearchPill != null && inlineSearchPill.getVisibility() == View.VISIBLE) {
			toggleHeaderSearch(false);
			return;
		}
		super.onBackPressed();
	}

	private void setupTransparentStatusBar() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
			);
			getWindow().setStatusBarColor(Color.TRANSPARENT);
		}
	}

	private void buildUi() {
		float d = getResources().getDisplayMetrics().density;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#0B0C10"));
		root.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.HORIZONTAL);
		topBar.setGravity(Gravity.CENTER_VERTICAL);
		topBar.setPadding((int) (16 * d), statusH + (int) (12 * d), (int) (16 * d), (int) (12 * d));
		topBar.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		btnBack = new FrameLayout(this);
		int backSz = (int) (40 * d);
		LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(backSz, backSz);
		bLp.rightMargin = (int) (12 * d);
		btnBack.setLayoutParams(bLp);
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#141720"));
		backBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		btnBack.setBackground(backBg);

		ImageView ivBack = new ImageView(this);
		int arSz = (int) (18 * d);
		ivBack.setLayoutParams(new FrameLayout.LayoutParams(arSz, arSz, Gravity.CENTER));
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnBack.addView(ivBack);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finish(); }
		});

		tvTitle = new TextView(this);
		tvTitle.setText("Riwayat");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		pillSearch = buildHeaderPill(R.drawable.ic_search, "Cari", d);
		pillSearch.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { toggleHeaderSearch(true); }
		});

		pillDelete = buildHeaderPill(R.drawable.ic_delete, null, d);
		applyRedDeletePillStyle(pillDelete, d);
		if (pillDelete.getLayoutParams() instanceof LinearLayout.LayoutParams) {
			((LinearLayout.LayoutParams) pillDelete.getLayoutParams()).rightMargin = 0;
		}
		pillDelete.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (historyItems.isEmpty()) {
					DongflixToast.show(HistoryActivity.this, "Riwayat masih kosong");
					return;
				}
				showClearAllConfirmDialog();
			}
		});

		inlineSearchPill = new LinearLayout(this);
		inlineSearchPill.setOrientation(LinearLayout.HORIZONTAL);
		inlineSearchPill.setGravity(Gravity.CENTER_VERTICAL);
		inlineSearchPill.setPadding((int) (14 * d), 0, (int) (10 * d), 0);
		inlineSearchPill.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (40 * d)
		));
		GradientDrawable spBg = new GradientDrawable();
		spBg.setColor(Color.parseColor("#141720"));
		spBg.setCornerRadius(999f);
		spBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1FFFFFFF"));
		inlineSearchPill.setBackground(spBg);
		inlineSearchPill.setVisibility(View.GONE);

		ImageView ivSb = new ImageView(this);
		LinearLayout.LayoutParams sbiLp = new LinearLayout.LayoutParams((int) (17 * d), (int) (17 * d));
		sbiLp.rightMargin = (int) (8 * d);
		ivSb.setLayoutParams(sbiLp);
		ivSb.setImageResource(R.drawable.ic_search);
		ivSb.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);

		inputSearch = new EditText(this);
		inputSearch.setHint("Cari riwayat...");
		inputSearch.setHintTextColor(Color.parseColor("#64748B"));
		inputSearch.setTextColor(Color.WHITE);
		inputSearch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		inputSearch.setBackgroundColor(Color.TRANSPARENT);
		inputSearch.setSingleLine(true);
		inputSearch.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
		inputSearch.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) {
				searchQuery = s != null ? s.toString().trim() : "";
				renderList();
			}
			@Override public void afterTextChanged(Editable s) {}
		});

		TextView btnCloseSearch = new TextView(this);
		btnCloseSearch.setText("✕");
		btnCloseSearch.setTextColor(Color.parseColor("#CBD5E1"));
		btnCloseSearch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		btnCloseSearch.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams csLp = new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d));
		csLp.leftMargin = (int) (6 * d);
		btnCloseSearch.setLayoutParams(csLp);
		GradientDrawable csBg = new GradientDrawable();
		csBg.setShape(GradientDrawable.OVAL);
		csBg.setColor(Color.parseColor("#1E2430"));
		btnCloseSearch.setBackground(csBg);
		btnCloseSearch.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { toggleHeaderSearch(false); }
		});

		inlineSearchPill.addView(ivSb);
		inlineSearchPill.addView(inputSearch);
		inlineSearchPill.addView(btnCloseSearch);

		selectionBar = new LinearLayout(this);
		selectionBar.setOrientation(LinearLayout.HORIZONTAL);
		selectionBar.setGravity(Gravity.CENTER_VERTICAL);
		selectionBar.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (40 * d)
		));
		selectionBar.setVisibility(View.GONE);

		TextView btnCloseSel = new TextView(this);
		btnCloseSel.setText("✕");
		btnCloseSel.setTextColor(Color.WHITE);
		btnCloseSel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnCloseSel.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams bcsLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (40 * d));
		bcsLp.rightMargin = (int) (12 * d);
		btnCloseSel.setLayoutParams(bcsLp);
		GradientDrawable bcsBg = new GradientDrawable();
		bcsBg.setShape(GradientDrawable.OVAL);
		bcsBg.setColor(Color.parseColor("#141720"));
		bcsBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		btnCloseSel.setBackground(bcsBg);
		btnCloseSel.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { exitSelectionMode(); }
		});

		tvSelectedCount = new TextView(this);
		tvSelectedCount.setText("0 dipilih");
		tvSelectedCount.setTextColor(Color.WHITE);
		tvSelectedCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		tvSelectedCount.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvSelectedCount.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		LinearLayout btnDeleteSel = buildHeaderPill(R.drawable.ic_delete, null, d);
		applyRedDeletePillStyle(btnDeleteSel, d);
		if (btnDeleteSel.getLayoutParams() instanceof LinearLayout.LayoutParams) {
			((LinearLayout.LayoutParams) btnDeleteSel.getLayoutParams()).rightMargin = 0;
		}
		btnDeleteSel.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { deleteSelectedItems(); }
		});

		selectionBar.addView(btnCloseSel);
		selectionBar.addView(tvSelectedCount);
		selectionBar.addView(btnDeleteSel);

		topBar.addView(btnBack);
		topBar.addView(tvTitle);
		topBar.addView(pillSearch);
		topBar.addView(pillDelete);
		topBar.addView(inlineSearchPill);
		topBar.addView(selectionBar);
		root.addView(topBar);

		skeletonHelper = new SkeletonPlaceholderHelper();
		skeletonContainer = skeletonHelper.createListSkeleton(this, 6, false);
		skeletonContainer.setPadding((int) (16 * d), (int) (4 * d), (int) (16 * d), (int) (24 * d));
		root.addView(skeletonContainer);
		skeletonHelper.start();

		layoutEmpty = new LinearLayout(this);
		layoutEmpty.setOrientation(LinearLayout.VERTICAL);
		layoutEmpty.setGravity(Gravity.CENTER);
		layoutEmpty.setPadding((int) (24 * d), (int) (48 * d), (int) (24 * d), (int) (80 * d));
		layoutEmpty.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		layoutEmpty.setVisibility(View.GONE);

		TextView tvEmptyTitle = new TextView(this);
		tvEmptyTitle.setText("Belum ada riwayat tontonan");
		tvEmptyTitle.setTextColor(Color.WHITE);
		tvEmptyTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvEmptyTitle.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		tvEmptyTitle.setGravity(Gravity.CENTER);

		TextView tvEmptyDesc = new TextView(this);
		tvEmptyDesc.setText("Episode yang kamu tonton akan muncul di sini.");
		tvEmptyDesc.setTextColor(Color.parseColor("#64748B"));
		tvEmptyDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvEmptyDesc.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
		tvEmptyDesc.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams edLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		edLp.topMargin = (int) (6 * d);
		tvEmptyDesc.setLayoutParams(edLp);

		layoutEmpty.addView(tvEmptyTitle);
		layoutEmpty.addView(tvEmptyDesc);
		root.addView(layoutEmpty);

		recyclerHistory = new RecyclerView(this);
		recyclerHistory.setLayoutManager(new LinearLayoutManager(this));
		recyclerHistory.setClipToPadding(false);
		recyclerHistory.setPadding((int) (16 * d), (int) (4 * d), (int) (16 * d), (int) (32 * d));
		recyclerHistory.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		root.addView(recyclerHistory);

		setContentView(root);
	}

	private LinearLayout buildHeaderPill(int iconRes, String label, float d) {
		LinearLayout pill = new LinearLayout(this);
		pill.setOrientation(LinearLayout.HORIZONTAL);
		pill.setGravity(Gravity.CENTER);
		boolean iconOnly = (label == null || label.isEmpty());
		int hPad = iconOnly ? (int) (12 * d) : (int) (14 * d);
		pill.setPadding(hPad, 0, hPad, 0);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, (int) (40 * d)
		);
		lp.rightMargin = (int) (8 * d);
		pill.setLayoutParams(lp);
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#141720"));
		bg.setCornerRadius(999f);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		pill.setBackground(bg);

		ImageView iv = new ImageView(this);
		int iconSz = (int) (17 * d);
		LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(iconSz, iconSz);
		if (!iconOnly) ivLp.rightMargin = (int) (6 * d);
		iv.setLayoutParams(ivLp);
		iv.setImageResource(iconRes);
		iv.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		pill.addView(iv);

		if (!iconOnly) {
			TextView tv = new TextView(this);
			tv.setText(label);
			tv.setTextColor(Color.WHITE);
			tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			tv.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
			pill.addView(tv);
		}
		return pill;
	}

	private void applyRedDeletePillStyle(LinearLayout pill, float d) {
		if (pill == null) return;
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#29EF4444"));
		bg.setCornerRadius(999f);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#4DEF4444"));
		pill.setBackground(bg);
		for (int i = 0; i < pill.getChildCount(); i++) {
			View ch = pill.getChildAt(i);
			if (ch instanceof ImageView) {
				((ImageView) ch).setColorFilter(Color.parseColor("#FF4D4F"), PorterDuff.Mode.SRC_IN);
			}
		}
	}

	private void enterSelectionMode(String firstSlug) {
		isSelectionMode = true;
		selectedSlugs.clear();
		if (firstSlug != null && !firstSlug.isEmpty()) {
			selectedSlugs.add(firstSlug);
		}
		if (topBar != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
			AutoTransition tr = new AutoTransition();
			tr.setDuration(180L);
			TransitionManager.beginDelayedTransition(topBar, tr);
		}
		if (btnBack != null) btnBack.setVisibility(View.GONE);
		if (tvTitle != null) tvTitle.setVisibility(View.GONE);
		if (pillSearch != null) pillSearch.setVisibility(View.GONE);
		if (pillDelete != null) pillDelete.setVisibility(View.GONE);
		if (inlineSearchPill != null) inlineSearchPill.setVisibility(View.GONE);
		if (selectionBar != null) selectionBar.setVisibility(View.VISIBLE);
		updateSelectionHeader();
		if (recyclerHistory != null && recyclerHistory.getAdapter() != null) {
			recyclerHistory.getAdapter().notifyDataSetChanged();
		}
	}

	private void exitSelectionMode() {
		isSelectionMode = false;
		selectedSlugs.clear();
		if (topBar != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
			AutoTransition tr = new AutoTransition();
			tr.setDuration(180L);
			TransitionManager.beginDelayedTransition(topBar, tr);
		}
		if (selectionBar != null) selectionBar.setVisibility(View.GONE);
		boolean searchOpen = !searchQuery.isEmpty();
		if (searchOpen) {
			if (inlineSearchPill != null) inlineSearchPill.setVisibility(View.VISIBLE);
		} else {
			if (btnBack != null) btnBack.setVisibility(View.VISIBLE);
			if (tvTitle != null) tvTitle.setVisibility(View.VISIBLE);
			if (pillSearch != null) pillSearch.setVisibility(View.VISIBLE);
			if (pillDelete != null) pillDelete.setVisibility(View.VISIBLE);
		}
		if (recyclerHistory != null && recyclerHistory.getAdapter() != null) {
			recyclerHistory.getAdapter().notifyDataSetChanged();
		}
	}

	private void toggleItemSelection(String slug) {
		if (slug == null || slug.isEmpty()) return;
		if (selectedSlugs.contains(slug)) {
			selectedSlugs.remove(slug);
		} else {
			selectedSlugs.add(slug);
		}
		if (selectedSlugs.isEmpty()) {
			exitSelectionMode();
			return;
		}
		updateSelectionHeader();
		if (recyclerHistory != null && recyclerHistory.getAdapter() != null) {
			recyclerHistory.getAdapter().notifyDataSetChanged();
		}
	}

	private void updateSelectionHeader() {
		if (tvSelectedCount != null) {
			tvSelectedCount.setText(selectedSlugs.size() + " dipilih");
		}
	}

	private void deleteSelectedItems() {
		if (selectedSlugs.isEmpty()) return;
		int count = selectedSlugs.size();
		if (!currentUserKey.isEmpty()) {
			DatabaseReference ref = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
				.getReference("user_history").child(currentUserKey);
			for (String slug : selectedSlugs) {
				if (slug != null && !slug.isEmpty()) {
					ref.child(slug).removeValue();
				}
			}
		}
		ArrayList<HashMap<String, Object>> remaining = new ArrayList<>();
		for (HashMap<String, Object> item : historyItems) {
			String s = safeStr(item, "slug", "");
			if (!selectedSlugs.contains(s)) remaining.add(item);
		}
		historyItems.clear();
		historyItems.addAll(remaining);
		exitSelectionMode();
		renderList();
		DongflixToast.show(this, count + " riwayat dihapus");
	}

	private void toggleHeaderSearch(boolean open) {
		if (topBar != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
			AutoTransition tr = new AutoTransition();
			tr.setDuration(220L);
			TransitionManager.beginDelayedTransition(topBar, tr);
		}
		if (open) {
			if (btnBack != null) btnBack.setVisibility(View.GONE);
			if (tvTitle != null) tvTitle.setVisibility(View.GONE);
			if (pillSearch != null) pillSearch.setVisibility(View.GONE);
			if (pillDelete != null) pillDelete.setVisibility(View.GONE);
			if (inlineSearchPill != null) inlineSearchPill.setVisibility(View.VISIBLE);
			if (inputSearch != null) {
				inputSearch.requestFocus();
				InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
				if (imm != null) imm.showSoftInput(inputSearch, InputMethodManager.SHOW_IMPLICIT);
			}
		} else {
			searchQuery = "";
			if (inputSearch != null) inputSearch.setText("");
			if (inlineSearchPill != null) inlineSearchPill.setVisibility(View.GONE);
			if (btnBack != null) btnBack.setVisibility(View.VISIBLE);
			if (tvTitle != null) tvTitle.setVisibility(View.VISIBLE);
			if (pillSearch != null) pillSearch.setVisibility(View.VISIBLE);
			if (pillDelete != null) pillDelete.setVisibility(View.VISIBLE);
			InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
			if (imm != null && inputSearch != null) imm.hideSoftInputFromWindow(inputSearch.getWindowToken(), 0);
			renderList();
		}
	}

	private void showClearAllConfirmDialog() {
		float d = getResources().getDisplayMetrics().density;
		final Dialog dialog = new Dialog(this);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (20 * d), (int) (20 * d), (int) (20 * d), (int) (18 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#12141A"));
		bg.setCornerRadius(16 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1AFFFFFF"));
		root.setBackground(bg);

		TextView tvT = new TextView(this);
		tvT.setText("Hapus Semua Riwayat?");
		tvT.setTextColor(Color.WHITE);
		tvT.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
		tvT.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		root.addView(tvT);

		TextView tvMsg = new TextView(this);
		tvMsg.setText("Apakah kamu yakin ingin menghapus seluruh riwayat tontonan?");
		tvMsg.setTextColor(Color.parseColor("#94A3B8"));
		tvMsg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		mLp.topMargin = (int) (8 * d);
		mLp.bottomMargin = (int) (18 * d);
		tvMsg.setLayoutParams(mLp);
		root.addView(tvMsg);

		LinearLayout btnRow = new LinearLayout(this);
		btnRow.setOrientation(LinearLayout.HORIZONTAL);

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

		TextView btnConfirm = new TextView(this);
		btnConfirm.setText("Hapus");
		btnConfirm.setTextColor(Color.WHITE);
		btnConfirm.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnConfirm.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		btnConfirm.setGravity(Gravity.CENTER);
		btnConfirm.setPadding(0, (int) (11 * d), 0, (int) (11 * d));
		btnConfirm.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		GradientDrawable dBg = new GradientDrawable();
		dBg.setColor(Color.parseColor("#EF4444"));
		dBg.setCornerRadius(10 * d);
		btnConfirm.setBackground(dBg);
		btnConfirm.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				dialog.dismiss();
				if (!currentUserKey.isEmpty()) {
					FirebaseDatabase.getInstance(FIREBASE_DB_URL)
						.getReference("user_history").child(currentUserKey).removeValue();
				}
				historyItems.clear();
				renderList();
				DongflixToast.show(HistoryActivity.this, "Semua riwayat dihapus");
			}
		});

		btnRow.addView(btnCancel);
		btnRow.addView(btnConfirm);
		root.addView(btnRow);

		dialog.setContentView(root);
		Window win = dialog.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			int screenW = getResources().getDisplayMetrics().widthPixels;
			win.setLayout(Math.min((int) (340 * d), screenW - (int) (40 * d)), ViewGroup.LayoutParams.WRAP_CONTENT);
		}
		dialog.show();
	}

	private void attachHistoryListener() {
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user == null || user.getEmail() == null) {
			isLoading = false;
			renderList();
			return;
		}
		currentUserKey = user.getEmail().trim().toLowerCase(Locale.US).replace(".", ",");
		historyRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("user_history").child(currentUserKey);
		historyListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snapshot) {
				if (isFinishing() || isDestroyed()) return;
				isLoading = false;
				historyItems.clear();
				for (DataSnapshot ch : snapshot.getChildren()) {
					if (ch.getValue() instanceof Map) {
						HashMap<String, Object> m = new HashMap<>();
						for (Map.Entry<?, ?> e : ((Map<?, ?>) ch.getValue()).entrySet()) {
							if (e.getKey() != null) m.put(e.getKey().toString(), e.getValue());
						}
						if (!m.containsKey("slug")) m.put("slug", ch.getKey());
						historyItems.add(m);
					}
				}
				Collections.sort(historyItems, new Comparator<HashMap<String, Object>>() {
					@Override
					public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
						return Long.compare(parseLongSafe(b.get("updatedAt")), parseLongSafe(a.get("updatedAt")));
					}
				});
				renderList();
			}

			@Override
			public void onCancelled(@NonNull DatabaseError error) {
				isLoading = false;
				renderList();
			}
		};
		historyRef.orderByChild("updatedAt").limitToLast(60).addValueEventListener(historyListener);
	}

	private void renderList() {
		if (isLoading) {
			if (skeletonContainer != null) skeletonContainer.setVisibility(View.VISIBLE);
			if (layoutEmpty != null) layoutEmpty.setVisibility(View.GONE);
			if (recyclerHistory != null) recyclerHistory.setVisibility(View.GONE);
			return;
		}
		if (skeletonContainer != null) skeletonContainer.setVisibility(View.GONE);
		if (skeletonHelper != null) skeletonHelper.stop();

		ArrayList<HashMap<String, Object>> filtered = new ArrayList<>();
		String q = searchQuery.toLowerCase(Locale.US);
		for (HashMap<String, Object> item : historyItems) {
			if (item == null) continue;
			if (!q.isEmpty() && !safeStr(item, "title", "").toLowerCase(Locale.US).contains(q)) continue;
			filtered.add(item);
		}

		// Kelompokkan per tanggal
		ArrayList<HashMap<String, Object>> rows = new ArrayList<>();
		SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", new Locale("id", "ID"));
		String lastDate = "";
		for (HashMap<String, Object> item : filtered) {
			long ts = parseLongSafe(item.get("updatedAt"));
			String dateLabel = ts > 0L ? sdf.format(new Date(ts)).toUpperCase(new Locale("id", "ID")) : "RIWAYAT";
			if (!dateLabel.equals(lastDate)) {
				lastDate = dateLabel;
				HashMap<String, Object> hdr = new HashMap<>();
				hdr.put("_is_date_header", true);
				hdr.put("_date_label", dateLabel);
				rows.add(hdr);
			}
			rows.add(item);
		}

		if (rows.isEmpty()) {
			if (layoutEmpty != null) layoutEmpty.setVisibility(View.VISIBLE);
			if (recyclerHistory != null) recyclerHistory.setVisibility(View.GONE);
		} else {
			if (layoutEmpty != null) layoutEmpty.setVisibility(View.GONE);
			if (recyclerHistory != null) {
				recyclerHistory.setVisibility(View.VISIBLE);
				recyclerHistory.setAdapter(new HistoryAdapter(rows));
			}
		}
	}

	private class HistoryAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
		private static final int TYPE_DATE = 0;
		private static final int TYPE_ITEM = 1;
		private final ArrayList<HashMap<String, Object>> rows;

		HistoryAdapter(ArrayList<HashMap<String, Object>> rows) {
			this.rows = rows;
		}

		@Override
		public int getItemViewType(int position) {
			HashMap<String, Object> r = rows.get(position);
			return (r != null && Boolean.TRUE.equals(r.get("_is_date_header"))) ? TYPE_DATE : TYPE_ITEM;
		}

		@NonNull
		@Override
		public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
			float d = parent.getResources().getDisplayMetrics().density;
			if (viewType == TYPE_DATE) {
				LinearLayout hdr = new LinearLayout(parent.getContext());
				hdr.setOrientation(LinearLayout.HORIZONTAL);
				hdr.setGravity(Gravity.CENTER_VERTICAL);
				RecyclerView.LayoutParams hLp = new RecyclerView.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				hLp.topMargin = (int) (14 * d);
				hLp.bottomMargin = (int) (10 * d);
				hdr.setLayoutParams(hLp);

				View bar = new View(parent.getContext());
				LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams((int) (3 * d), (int) (14 * d));
				barLp.rightMargin = (int) (8 * d);
				bar.setLayoutParams(barLp);
				GradientDrawable barBg = new GradientDrawable();
				barBg.setColor(accentColor);
				barBg.setCornerRadius(100f);
				bar.setBackground(barBg);

				TextView tvDate = new TextView(parent.getContext());
				tvDate.setTextColor(Color.WHITE);
				tvDate.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
				tvDate.setTypeface(FontHelper.getBold(parent.getContext()), Typeface.BOLD);
				tvDate.setTag("date_label");

				hdr.addView(bar);
				hdr.addView(tvDate);
				return new HeaderViewHolder(hdr);
			}

			LinearLayout row = new LinearLayout(parent.getContext());
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			lp.bottomMargin = (int) (14 * d);
			row.setLayoutParams(lp);

			CardView thumbCard = new CardView(parent.getContext());
			LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams((int) (68 * d), (int) (94 * d));
			tLp.rightMargin = (int) (14 * d);
			thumbCard.setLayoutParams(tLp);
			thumbCard.setRadius(10 * d);
			thumbCard.setCardElevation(0f);
			thumbCard.setCardBackgroundColor(Color.parseColor("#181C26"));

			ImageView thumb = new ImageView(parent.getContext());
			thumb.setLayoutParams(new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
			));
			thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
			thumb.setTag("thumb");
			thumbCard.addView(thumb);

			LinearLayout col = new LinearLayout(parent.getContext());
			col.setOrientation(LinearLayout.VERTICAL);
			col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			TextView tvTitle = new TextView(parent.getContext());
			tvTitle.setTextColor(Color.WHITE);
			tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
			tvTitle.setTypeface(FontHelper.getSemiBold(parent.getContext()), Typeface.NORMAL);
			tvTitle.setMaxLines(2);
			tvTitle.setEllipsize(TextUtils.TruncateAt.END);
			tvTitle.setTag("title");

			LinearLayout progressBox = new LinearLayout(parent.getContext());
			progressBox.setOrientation(LinearLayout.VERTICAL);
			progressBox.setPadding((int) (12 * d), (int) (9 * d), (int) (12 * d), (int) (9 * d));
			LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			pbLp.topMargin = (int) (10 * d);
			progressBox.setLayoutParams(pbLp);
			GradientDrawable pbBg = new GradientDrawable();
			pbBg.setColor(Color.parseColor("#1C1F2B"));
			pbBg.setCornerRadius(10 * d);
			progressBox.setBackground(pbBg);

			LinearLayout epRow = new LinearLayout(parent.getContext());
			epRow.setOrientation(LinearLayout.HORIZONTAL);
			epRow.setGravity(Gravity.CENTER_VERTICAL);

			TextView tvEp = new TextView(parent.getContext());
			tvEp.setTextColor(Color.WHITE);
			tvEp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			tvEp.setTypeface(FontHelper.getMedium(parent.getContext()), Typeface.NORMAL);
			tvEp.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			tvEp.setTag("ep");

			TextView tvMinutes = new TextView(parent.getContext());
			tvMinutes.setTextColor(Color.parseColor("#CBD5E1"));
			tvMinutes.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			tvMinutes.setTypeface(FontHelper.getMedium(parent.getContext()), Typeface.NORMAL);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				tvMinutes.setFontFeatureSettings("tnum");
			}
			tvMinutes.setTag("minutes");

			epRow.addView(tvEp);
			epRow.addView(tvMinutes);

			FrameLayout barTrack = new FrameLayout(parent.getContext());
			LinearLayout.LayoutParams btLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, Math.max(3, (int) (3.5f * d))
			);
			btLp.topMargin = (int) (7 * d);
			barTrack.setLayoutParams(btLp);
			GradientDrawable trackBg = new GradientDrawable();
			trackBg.setColor(Color.parseColor("#2A2F3D"));
			trackBg.setCornerRadius(100f);
			barTrack.setBackground(trackBg);

			View barFill = new View(parent.getContext());
			barFill.setLayoutParams(new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT));
			GradientDrawable fillBg = new GradientDrawable();
			fillBg.setColor(accentColor);
			fillBg.setCornerRadius(100f);
			barFill.setBackground(fillBg);
			barFill.setTag("bar_fill");
			barTrack.addView(barFill);

			progressBox.addView(epRow);
			progressBox.addView(barTrack);

			col.addView(tvTitle);
			col.addView(progressBox);

			row.addView(thumbCard);
			row.addView(col);
			return new ItemViewHolder(row);
		}

		@Override
		public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
			final HashMap<String, Object> item = rows.get(position);
			if (item == null) return;
			if (getItemViewType(position) == TYPE_DATE) {
				TextView tvDate = holder.itemView.findViewWithTag("date_label");
				if (tvDate != null) tvDate.setText(safeStr(item, "_date_label", ""));
				return;
			}

			final String slug = safeStr(item, "slug", "");
			String title = safeStr(item, "title", "Donghua");
			String epRaw = safeStr(item, "episode", "1").trim();
			String cov = safeStr(item, "cover", "");
			if (cov.isEmpty()) cov = safeStr(item, "poster", "");

			final long posMs = parseLongSafe(item.get("positionMs"));
			final long durMs = parseLongSafe(item.get("durationMs"));
			String minText = safeStr(item, "remainingText", "").trim();
			if (minText.isEmpty()) {
				long mins = Math.max(0L, posMs / 60000L);
				minText = mins + " menit";
			}

			ImageView thumb = holder.itemView.findViewWithTag("thumb");
			TextView tvTitle = holder.itemView.findViewWithTag("title");
			TextView tvEp = holder.itemView.findViewWithTag("ep");
			TextView tvMinutes = holder.itemView.findViewWithTag("minutes");
			final View barFill = holder.itemView.findViewWithTag("bar_fill");

			if (tvTitle != null) tvTitle.setText(title);
			if (tvEp != null) {
				tvEp.setText(epRaw.toLowerCase(Locale.US).startsWith("episode") ? epRaw : ("Episode " + epRaw.replaceAll("(?i)^ep\\s*", "")));
			}
			if (tvMinutes != null) tvMinutes.setText(minText);
			if (thumb != null) {
				if (!cov.isEmpty() && !isFinishing() && !isDestroyed()) {
					Glide.with(HistoryActivity.this).load(Uri.parse(cov))
						.placeholder(R.drawable.default_image).error(R.drawable.default_image).into(thumb);
				} else {
					thumb.setImageResource(R.drawable.default_image);
				}
			}

			if (barFill != null && barFill.getParent() instanceof View) {
				final View parentTrack = (View) barFill.getParent();
				parentTrack.post(new Runnable() {
					@Override
					public void run() {
						int totalW = parentTrack.getWidth();
						if (totalW <= 0) return;
						float d = barFill.getResources().getDisplayMetrics().density;
						int fillW = 0;
						if (durMs > 0L && posMs > 0L) {
							float ratio = Math.max(0f, Math.min(1f, (float) posMs / (float) durMs));
							fillW = Math.max(Math.round(6 * d), Math.round(totalW * ratio));
						}
						barFill.setLayoutParams(new FrameLayout.LayoutParams(fillW, ViewGroup.LayoutParams.MATCH_PARENT));
					}
				});
			}

			float d = holder.itemView.getResources().getDisplayMetrics().density;
			boolean isSelected = isSelectionMode && !slug.isEmpty() && selectedSlugs.contains(slug);
			if (isSelected) {
				GradientDrawable selBg = new GradientDrawable();
				selBg.setColor(Color.argb(38, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
				selBg.setCornerRadius(14 * d);
				selBg.setStroke(Math.max(1, (int) (1.5f * d)), accentColor);
				holder.itemView.setBackground(selBg);
				holder.itemView.setPadding((int) (8 * d), (int) (8 * d), (int) (8 * d), (int) (8 * d));
			} else {
				holder.itemView.setBackground(null);
				holder.itemView.setPadding(0, 0, 0, 0);
			}

			holder.itemView.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (slug.isEmpty()) return;
					if (isSelectionMode) {
						toggleItemSelection(slug);
						return;
					}
					Intent intent = new Intent(HistoryActivity.this, WatchActivity.class);
					intent.putExtra("slug", slug);
					startActivity(intent);
				}
			});
			holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
				@Override
				public boolean onLongClick(View v) {
					if (slug.isEmpty()) return false;
					if (!isSelectionMode) {
						enterSelectionMode(slug);
					} else {
						toggleItemSelection(slug);
					}
					return true;
				}
			});
		}

		@Override
		public int getItemCount() {
			return rows.size();
		}

		class HeaderViewHolder extends RecyclerView.ViewHolder {
			HeaderViewHolder(@NonNull View itemView) { super(itemView); }
		}

		class ItemViewHolder extends RecyclerView.ViewHolder {
			ItemViewHolder(@NonNull View itemView) { super(itemView); }
		}
	}

	private String safeStr(HashMap<String, Object> map, String key, String def) {
		if (map == null || !map.containsKey(key) || map.get(key) == null) return def;
		return String.valueOf(map.get(key));
	}

	private long parseLongSafe(Object val) {
		if (val == null) return 0L;
		try {
			return Long.parseLong(String.valueOf(val).trim());
		} catch (Exception e) {
			return 0L;
		}
	}
}
