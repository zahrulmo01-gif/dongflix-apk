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
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.Locale;

public class DailyEventActivity extends AppCompatActivity {

	private Typeface outfitFont;
	private DatabaseReference userRef;
	private ValueEventListener userListener;

	private TextView tvTotalExpBadge;
	private TextView tvSummaryProgress;
	private ProgressBar pbSummary;
	private LinearLayout missionsContainer;
	private SkeletonPlaceholderHelper skeletonHelper;

	private boolean uploadDone = false;
	private boolean uploadClaimed = false;
	private boolean commentDone = false;
	private boolean commentClaimed = false;
	private int watchCount = 0;
	private boolean watchClaimed = false;
	private boolean shareDone = false;
	private boolean shareClaimed = false;
	private long currentUserExp = 0L;
	private boolean isClaiming = false;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			Window w = getWindow();
			w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
			w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			w.setStatusBarColor(Color.TRANSPARENT);
			w.setNavigationBarColor(Color.parseColor("#0B0C10"));
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
				w.getDecorView().setSystemUiVisibility(
					View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
				);
			}
		}

		outfitFont = FontHelper.getRegular(this);

		buildUi();
		attachUserListener();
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

		int accent = ThemeAccentHelper.getPrimaryColor(this);
		int accentSoft = Color.argb(38, Color.red(accent), Color.green(accent), Color.blue(accent));
		int accentStroke = Color.argb(95, Color.red(accent), Color.green(accent), Color.blue(accent));

		// Top bar
		LinearLayout topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.HORIZONTAL);
		topBar.setGravity(Gravity.CENTER_VERTICAL);
		topBar.setPadding((int) (16 * d), statusH + (int) (12 * d), (int) (16 * d), (int) (12 * d));
		topBar.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		FrameLayout btnBack = new FrameLayout(this);
		int backPx = (int) (38 * d);
		btnBack.setLayoutParams(new LinearLayout.LayoutParams(backPx, backPx));
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#161B26"));
		backBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1AFFFFFF"));
		btnBack.setBackground(backBg);
		ImageView ivBack = new ImageView(this);
		ivBack.setLayoutParams(new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.CENTER));
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnBack.addView(ivBack);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				finish();
			}
		});
		topBar.addView(btnBack);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Misi Harian");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		titleLp.leftMargin = (int) (12 * d);
		tvTitle.setLayoutParams(titleLp);
		topBar.addView(tvTitle);

		tvTotalExpBadge = new TextView(this);
		tvTotalExpBadge.setText("0 EXP");
		tvTotalExpBadge.setTextColor(Color.parseColor("#FBBF24"));
		tvTotalExpBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvTotalExpBadge.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvTotalExpBadge.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
		GradientDrawable expBg = new GradientDrawable();
		expBg.setColor(Color.parseColor("#241D0E"));
		expBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#44FBBF24"));
		expBg.setCornerRadius(999f);
		tvTotalExpBadge.setBackground(expBg);
		topBar.addView(tvTotalExpBadge);

		root.addView(topBar);

		ScrollView scroll = new ScrollView(this);
		scroll.setFillViewport(true);
		scroll.setVerticalScrollBarEnabled(false);
		scroll.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
		));

		LinearLayout content = new LinearLayout(this);
		content.setOrientation(LinearLayout.VERTICAL);
		content.setPadding((int) (16 * d), (int) (6 * d), (int) (16 * d), (int) (30 * d));
		content.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		// Summary Banner
		LinearLayout summaryCard = new LinearLayout(this);
		summaryCard.setOrientation(LinearLayout.VERTICAL);
		summaryCard.setPadding((int) (18 * d), (int) (18 * d), (int) (18 * d), (int) (18 * d));
		GradientDrawable sumBg = new GradientDrawable(
			GradientDrawable.Orientation.TL_BR,
			new int[]{accentSoft, Color.parseColor("#131826"), Color.parseColor("#0F131D")}
		);
		sumBg.setCornerRadius(20 * d);
		sumBg.setStroke(Math.max(1, (int) (1 * d)), accentStroke);
		summaryCard.setBackground(sumBg);

		TextView tvBannerTag = new TextView(this);
		tvBannerTag.setText("MISI HARIAN");
		tvBannerTag.setTextColor(accent);
		tvBannerTag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.8f);
		tvBannerTag.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvBannerTag.setLetterSpacing(0.08f);
		tvBannerTag.setPadding((int) (9 * d), (int) (4 * d), (int) (9 * d), (int) (4 * d));
		GradientDrawable tagBg = new GradientDrawable();
		tagBg.setColor(accentSoft);
		tagBg.setCornerRadius(999f);
		tvBannerTag.setBackground(tagBg);
		LinearLayout.LayoutParams tagLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		tvBannerTag.setLayoutParams(tagLp);
		summaryCard.addView(tvBannerTag);

		TextView tvBannerTitle = new TextView(this);
		tvBannerTitle.setText("Kumpulkan hingga 3.500 EXP\nsetiap hari");
		tvBannerTitle.setTextColor(Color.WHITE);
		tvBannerTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17.5f);
		tvBannerTitle.setLineSpacing(2 * d, 1f);
		tvBannerTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		LinearLayout.LayoutParams btLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		btLp.topMargin = (int) (10 * d);
		tvBannerTitle.setLayoutParams(btLp);
		summaryCard.addView(tvBannerTitle);

		tvSummaryProgress = new TextView(this);
		tvSummaryProgress.setText("0 / 4 misi diklaim hari ini • Reset pukul 00:00");
		tvSummaryProgress.setTextColor(Color.parseColor("#94A3B8"));
		tvSummaryProgress.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvSummaryProgress.setTypeface(outfitFont, Typeface.NORMAL);
		LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		spLp.topMargin = (int) (6 * d);
		tvSummaryProgress.setLayoutParams(spLp);
		summaryCard.addView(tvSummaryProgress);

		pbSummary = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
		pbSummary.setMax(4);
		pbSummary.setProgress(0);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			pbSummary.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
			pbSummary.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#24FFFFFF")));
		}
		LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (7 * d)
		);
		pbLp.topMargin = (int) (14 * d);
		pbSummary.setLayoutParams(pbLp);
		summaryCard.addView(pbSummary);

		content.addView(summaryCard);

		TextView tvSectionLabel = new TextView(this);
		tvSectionLabel.setText("Daftar Misi");
		tvSectionLabel.setTextColor(Color.WHITE);
		tvSectionLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvSectionLabel.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		LinearLayout.LayoutParams slLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		slLp.topMargin = (int) (18 * d);
		slLp.bottomMargin = (int) (10 * d);
		tvSectionLabel.setLayoutParams(slLp);
		content.addView(tvSectionLabel);

		missionsContainer = new LinearLayout(this);
		missionsContainer.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams mcLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		missionsContainer.setLayoutParams(mcLp);
		content.addView(missionsContainer);

		scroll.addView(content);
		root.addView(scroll);
		setContentView(root);

		skeletonHelper = new SkeletonPlaceholderHelper();
		missionsContainer.addView(skeletonHelper.createListSkeleton(this, 4, true));
		skeletonHelper.start();
	}

	private void attachUserListener() {
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		String uKey = DailyEventHelper.getCurrentUserKey();
		if (user == null || uKey.isEmpty()) {
			DongflixToast.show(this, "Silakan masuk akun terlebih dahulu");
			return;
		}
		userRef = FirebaseDatabase.getInstance(DailyEventHelper.FIREBASE_DB_URL)
			.getReference("users")
			.child(uKey);
		userListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snapshot) {
				if (isFinishing() || isDestroyed()) return;
				currentUserExp = DailyEventHelper.parseLongSafe(snapshot.child("exp").getValue());
				String today = DailyEventHelper.getTodayDate();
				DataSnapshot daySnap = snapshot.child("dailyEvents").child(today);

				uploadDone = Boolean.TRUE.equals(daySnap.child(DailyEventHelper.MISSION_UPLOAD_VIDEO).getValue(Boolean.class));
				uploadClaimed = Boolean.TRUE.equals(daySnap.child(DailyEventHelper.MISSION_UPLOAD_VIDEO + "Claimed").getValue(Boolean.class));

				commentDone = Boolean.TRUE.equals(daySnap.child(DailyEventHelper.MISSION_COMMENT_DONGHUA).getValue(Boolean.class));
				commentClaimed = Boolean.TRUE.equals(daySnap.child(DailyEventHelper.MISSION_COMMENT_DONGHUA + "Claimed").getValue(Boolean.class));

				watchCount = (int) daySnap.child("watchDonghuaSlugs").getChildrenCount();
				watchClaimed = Boolean.TRUE.equals(daySnap.child(DailyEventHelper.MISSION_WATCH_DONGHUA + "Claimed").getValue(Boolean.class));

				shareDone = Boolean.TRUE.equals(daySnap.child(DailyEventHelper.MISSION_SHARE_APP).getValue(Boolean.class));
				shareClaimed = Boolean.TRUE.equals(daySnap.child(DailyEventHelper.MISSION_SHARE_APP + "Claimed").getValue(Boolean.class));

				renderMissions();
			}

			@Override
			public void onCancelled(@NonNull DatabaseError error) {
			}
		};
		userRef.addValueEventListener(userListener);
	}

	private void renderMissions() {
		if (skeletonHelper != null) skeletonHelper.stop();
		if (missionsContainer == null) return;
		missionsContainer.removeAllViews();

		if (tvTotalExpBadge != null) {
			tvTotalExpBadge.setText(String.format(Locale.US, "%,d EXP", currentUserExp).replace(',', '.'));
		}

		int claimedTotal = (uploadClaimed ? 1 : 0)
			+ (commentClaimed ? 1 : 0)
			+ (watchClaimed ? 1 : 0)
			+ (shareClaimed ? 1 : 0);

		if (tvSummaryProgress != null) {
			tvSummaryProgress.setText(claimedTotal + " / 4 misi diklaim hari ini • Reset pukul 00:00");
		}
		if (pbSummary != null) {
			pbSummary.setProgress(claimedTotal);
		}

		// 1. Upload 1 video tiap hari -> 1000 EXP
		missionsContainer.addView(buildMissionCard(
			"Upload 1 Video di Fliix",
			"Upload 1 video tiap hari di Fliix untuk mendapatkan 1000 EXP",
			DailyEventHelper.REWARD_UPLOAD_VIDEO,
			uploadDone ? 1 : 0,
			1,
			uploadDone,
			uploadClaimed,
			R.drawable.ic_feed,
			"#38BDF8",
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (uploadClaimed) return;
					if (uploadDone) {
						claim(DailyEventHelper.MISSION_UPLOAD_VIDEO, DailyEventHelper.REWARD_UPLOAD_VIDEO);
					} else {
						DongflixToast.show(DailyEventActivity.this, "Upload 1 video di tab Fliix terlebih dahulu");
					}
				}
			},
			"Belum Selesai"
		));

		// 2. Komentar di donghua -> 500 EXP
		missionsContainer.addView(buildMissionCard(
			"Komentar di Donghua",
			"Tulis komentar pada donghua yang kamu tonton untuk mendapatkan 500 EXP",
			DailyEventHelper.REWARD_COMMENT_DONGHUA,
			commentDone ? 1 : 0,
			1,
			commentDone,
			commentClaimed,
			R.drawable.ic_chat,
			"#A855F7",
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (commentClaimed) return;
					if (commentDone) {
						claim(DailyEventHelper.MISSION_COMMENT_DONGHUA, DailyEventHelper.REWARD_COMMENT_DONGHUA);
					} else {
						DongflixToast.show(DailyEventActivity.this, "Tulis komentar di halaman nonton donghua terlebih dahulu");
					}
				}
			},
			"Belum Selesai"
		));

		// 3. Nonton 3 donghua -> 1000 EXP
		boolean watchDone = watchCount >= DailyEventHelper.TARGET_WATCH_DONGHUA;
		int clampedWatch = Math.min(watchCount, DailyEventHelper.TARGET_WATCH_DONGHUA);
		missionsContainer.addView(buildMissionCard(
			"Nonton 3 Donghua",
			"Tonton 3 judul donghua berbeda hari ini untuk mendapatkan 1000 EXP",
			DailyEventHelper.REWARD_WATCH_DONGHUA,
			clampedWatch,
			DailyEventHelper.TARGET_WATCH_DONGHUA,
			watchDone,
			watchClaimed,
			R.drawable.ic_play,
			"#22C55E",
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (watchClaimed) return;
					if (watchCount >= DailyEventHelper.TARGET_WATCH_DONGHUA) {
						claim(DailyEventHelper.MISSION_WATCH_DONGHUA, DailyEventHelper.REWARD_WATCH_DONGHUA);
					} else {
						DongflixToast.show(
							DailyEventActivity.this,
							"Tonton " + (DailyEventHelper.TARGET_WATCH_DONGHUA - clampedWatch) + " donghua lagi hari ini"
						);
					}
				}
			},
			"Belum Selesai"
		));

		// 4. Bagikan aplikasi -> 1000 EXP
		missionsContainer.addView(buildMissionCard(
			"Bagikan Aplikasi",
			"Bagikan aplikasi Dongflix ke temanmu untuk mendapatkan 1000 EXP",
			DailyEventHelper.REWARD_SHARE_APP,
			shareDone ? 1 : 0,
			1,
			shareDone,
			shareClaimed,
			R.drawable.ic_share,
			"#F59E0B",
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (shareClaimed) return;
					if (shareDone) {
						claim(DailyEventHelper.MISSION_SHARE_APP, DailyEventHelper.REWARD_SHARE_APP);
					} else {
						shareAppNow();
					}
				}
			},
			"Bagikan"
		));
	}

	private View buildMissionCard(
		String title,
		String desc,
		long rewardExp,
		int progress,
		int target,
		boolean completed,
		boolean claimed,
		int iconRes,
		String accentHex,
		View.OnClickListener actionListener,
		String incompleteLabel
	) {
		float d = getResources().getDisplayMetrics().density;
		int accentColor = Color.parseColor(accentHex);
		int themeAccent = ThemeAccentHelper.getPrimaryColor(this);

		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding((int) (15 * d), (int) (15 * d), (int) (15 * d), (int) (15 * d));
		LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		cardLp.bottomMargin = (int) (12 * d);
		card.setLayoutParams(cardLp);

		GradientDrawable cardBg = new GradientDrawable();
		cardBg.setColor(completed && !claimed ? Color.parseColor("#162033") : Color.parseColor("#121620"));
		cardBg.setCornerRadius(18 * d);
		cardBg.setStroke(
			Math.max(1, (int) (1 * d)),
			completed && !claimed
				? Color.argb(120, Color.red(themeAccent), Color.green(themeAccent), Color.blue(themeAccent))
				: Color.parseColor("#18FFFFFF")
		);
		card.setBackground(cardBg);

		LinearLayout topRow = new LinearLayout(this);
		topRow.setOrientation(LinearLayout.HORIZONTAL);
		topRow.setGravity(Gravity.CENTER_VERTICAL);

		FrameLayout iconWrap = new FrameLayout(this);
		int boxPx = (int) (44 * d);
		LinearLayout.LayoutParams iwLp = new LinearLayout.LayoutParams(boxPx, boxPx);
		iwLp.rightMargin = (int) (12 * d);
		iconWrap.setLayoutParams(iwLp);
		GradientDrawable iwBg = new GradientDrawable();
		iwBg.setCornerRadius(13 * d);
		iwBg.setColor(Color.argb(38, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
		iwBg.setStroke(Math.max(1, (int) (1 * d)), Color.argb(60, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
		iconWrap.setBackground(iwBg);

		ImageView iv = new ImageView(this);
		iv.setLayoutParams(new FrameLayout.LayoutParams((int) (20 * d), (int) (20 * d), Gravity.CENTER));
		iv.setImageResource(iconRes);
		iv.setColorFilter(accentColor, PorterDuff.Mode.SRC_IN);
		iconWrap.addView(iv);
		topRow.addView(iconWrap);

		LinearLayout textCol = new LinearLayout(this);
		textCol.setOrientation(LinearLayout.VERTICAL);
		textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvTitle = new TextView(this);
		tvTitle.setText(title);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		textCol.addView(tvTitle);

		TextView tvReward = new TextView(this);
		tvReward.setText("+" + rewardExp + " EXP  •  " + progress + "/" + target);
		tvReward.setTextColor(Color.parseColor("#FBBF24"));
		tvReward.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvReward.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		LinearLayout.LayoutParams rwLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		rwLp.topMargin = (int) (2 * d);
		tvReward.setLayoutParams(rwLp);
		textCol.addView(tvReward);

		topRow.addView(textCol);

		TextView btnAction = new TextView(this);
		btnAction.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		btnAction.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		btnAction.setPadding((int) (14 * d), (int) (7 * d), (int) (14 * d), (int) (7 * d));
		GradientDrawable btnBg = new GradientDrawable();
		btnBg.setCornerRadius(999f);

		if (claimed) {
			btnAction.setText("Diklaim");
			btnAction.setTextColor(Color.parseColor("#34D399"));
			btnBg.setColor(Color.parseColor("#1F10B981"));
		} else if (completed) {
			btnAction.setText("Klaim");
			btnAction.setTextColor(Color.WHITE);
			btnBg.setColor(themeAccent);
		} else if ("Bagikan".equals(incompleteLabel)) {
			btnAction.setText("Bagikan");
			btnAction.setTextColor(Color.WHITE);
			btnBg.setColor(themeAccent);
		} else {
			btnAction.setText(incompleteLabel);
			btnAction.setTextColor(Color.parseColor("#94A3B8"));
			btnBg.setColor(Color.parseColor("#1C2230"));
		}
		btnAction.setBackground(btnBg);
		btnAction.setOnClickListener(actionListener);
		topRow.addView(btnAction);

		card.addView(topRow);

		TextView tvDesc = new TextView(this);
		tvDesc.setText(desc);
		tvDesc.setTextColor(Color.parseColor("#94A3B8"));
		tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvDesc.setTypeface(outfitFont, Typeface.NORMAL);
		LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		descLp.topMargin = (int) (10 * d);
		tvDesc.setLayoutParams(descLp);
		card.addView(tvDesc);

		if (target > 1) {
			ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
			pb.setMax(target);
			pb.setProgress(progress);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				pb.setProgressTintList(android.content.res.ColorStateList.valueOf(accentColor));
				pb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#1FFFFFFF")));
			}
			LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, (int) (5 * d)
			);
			pbLp.topMargin = (int) (10 * d);
			pb.setLayoutParams(pbLp);
			card.addView(pb);
		}

		return card;
	}

	private void shareAppNow() {
		try {
			Intent shareIntent = new Intent(Intent.ACTION_SEND);
			shareIntent.setType("text/plain");
			shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Dongflix - Nonton Donghua Sub Indo");
			shareIntent.putExtra(
				Intent.EXTRA_TEXT,
				"Yuk nonton donghua sub Indo & video seru di Dongflix! Download sekarang di https://app.dongflix.com"
			);
			startActivity(Intent.createChooser(shareIntent, "Bagikan Dongflix"));
			DailyEventHelper.recordShareApp();
		} catch (Exception e) {
			DongflixToast.show(this, "Gagal membuka menu bagikan");
		}
	}

	private void claim(String missionKey, long reward) {
		if (isClaiming) return;
		isClaiming = true;
		DailyEventHelper.claimMission(this, missionKey, reward, new DailyEventHelper.ClaimCallback() {
			@Override
			public void onResult(boolean success, String message, long newTotalExp) {
				isClaiming = false;
				DongflixToast.show(DailyEventActivity.this, message);
			}
		});
	}

	@Override
	protected void onDestroy() {
		if (skeletonHelper != null) skeletonHelper.stop();
		if (userRef != null && userListener != null) {
			userRef.removeEventListener(userListener);
		}
		super.onDestroy();
	}
}
