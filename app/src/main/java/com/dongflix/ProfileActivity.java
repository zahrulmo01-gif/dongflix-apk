package com.dongflix;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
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
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;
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
import java.util.Locale;

public class ProfileActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
	private static final String ADMIN_EMAIL = "zahrulms01@gmail.com";

	private String targetUserKey = "";
	private String myUserKey = "";
	private String myEmail = "";
	private String myUid = "";
	private boolean isOwnProfile = false;
	private boolean isFollowing = false;
	private boolean isFollowedByTarget = false;
	private int activeTab = 0; // 0 = Koleksi, 1 = Fliix, 2 = Disukai, 3 = Riwayat
	private final ArrayList<HashMap<String, Object>> cachedProfileFliixPosts = new ArrayList<>();
	private boolean fliixPostsLoadedOnce = false;
	private final ArrayList<HashMap<String, String>> cachedReactionLikes = new ArrayList<>();
	private boolean reactionLikesLoadedOnce = false;

	private String loadedName = "Pengguna";
	private String loadedUsername = "";
	private String loadedBio = "";
	private String loadedPhotoUrl = "";
	private String loadedBannerUrl = "";
	private String loadedFrameUrl = "";
	private long loadedFollowersCount = 0L;
	private long loadedFollowingCount = 0L;
	private DataSnapshot latestSnapshot;
	private DataSnapshot latestFavoritesSnapshot;
	private DataSnapshot latestHistorySnapshot;

	private int statusBarHeightPx = 0;
	private int bannerHeightPx = 0;
	private int avatarHalfPx = 0;

	private Typeface outfitFont;
	private TextView tvHeaderTitle, tvUsername, tvBio, tvFollowersCount, tvFollowingCount, btnMainAction;
	private FrameLayout btnProfileChat;
	private ShimmerTextView tvName;
	private boolean targetShowKoleksi = true;
	private boolean targetShowDisukai = true;
	private boolean targetShowRiwayat = false;
	private UserBadgeView userBadgeView;
	private AvatarDecorationView avatarDecor, headerMiniAvatar;
	private ImageView ivBannerBg;
	private View bannerFallbackGlow, bannerGradientOverlay;
	private FrameLayout btnHeaderEdit;
	private LinearLayout headerMiniProfile, topSection;
	private View tabLineKoleksi, tabLineFliix, tabLineRiwayat, headerStroke, tabIndicatorPill;
	private ImageView ivTabKoleksi, ivTabFliix, ivTabDisukai, ivTabRiwayat;
	private TextView tvTabKoleksi, tvTabFliix, tvTabDisukai, tvTabRiwayat;
	private FrameLayout tabBoxKoleksi, tabBoxFliix, tabBoxDisukai, tabBoxRiwayat;
	private LinearLayout tabsRow, actionRow;
	private LinearLayout contentContainer;
	private float tabDragDownX = 0f, tabDragDownY = 0f;
	private boolean isTabHorizontalDragging = false;
	private SkeletonPlaceholderHelper skeletonHelper;
	private DatabaseReference targetUserRef;
	private ValueEventListener targetUserListener;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			android.view.Window w = getWindow();
			w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
			w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			w.getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
			);
			w.setStatusBarColor(Color.TRANSPARENT);
			w.setNavigationBarColor(Color.parseColor("#0B0C10"));
		}

		FirebaseUser cur = FirebaseAuth.getInstance().getCurrentUser();
		if (cur != null) {
			myUid = cur.getUid();
			myEmail = cur.getEmail() != null ? cur.getEmail().trim() : "";
			myUserKey = !myEmail.isEmpty() ? myEmail.toLowerCase(Locale.US).replace(".", ",") : myUid;
		}

		targetUserKey = getIntent().getStringExtra("target_user_key");
		if (targetUserKey == null) targetUserKey = "";
		targetUserKey = targetUserKey.trim();
		if (targetUserKey.isEmpty()) {
			String emExtra = getIntent().getStringExtra("email");
			if (emExtra != null && !emExtra.trim().isEmpty()) {
				targetUserKey = emExtra.trim().toLowerCase(Locale.US).replace(".", ",");
			}
		}
		if (targetUserKey.isEmpty()) targetUserKey = myUserKey;

		isOwnProfile = !myUserKey.isEmpty() && myUserKey.equalsIgnoreCase(targetUserKey);

		String fallbackName = getIntent().getStringExtra("fallback_name");
		String fallbackPhoto = getIntent().getStringExtra("fallback_photo");
		if (fallbackName != null && !fallbackName.trim().isEmpty()) loadedName = fallbackName.trim();
		if (fallbackPhoto != null && !fallbackPhoto.trim().isEmpty()) loadedPhotoUrl = fallbackPhoto.trim();

		buildUi();
		attachUserListener();
	}

	private Typeface getOutfitTypeface() {
		if (outfitFont != null) return outfitFont;
		outfitFont = FontHelper.getRegular(this);
		return outfitFont;
	}

	private void buildUi() {
		float d = getResources().getDisplayMetrics().density;
		int screenW = getResources().getDisplayMetrics().widthPixels;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);
		statusBarHeightPx = statusH;

		FrameLayout root = new FrameLayout(this);
		root.setBackgroundColor(Color.parseColor("#0B0C10"));
		root.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		final ScrollView scroll = new ScrollView(this);
		scroll.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);

		LinearLayout body = new LinearLayout(this);
		body.setOrientation(LinearLayout.VERTICAL);

		final int avatarSizeDp = 88;
		avatarHalfPx = (int) ((avatarSizeDp * 0.5f) * d);
		int computedBannerH = Math.round(screenW * 0.42f);
		bannerHeightPx = Math.max(statusH + (int) (104 * d), Math.min(computedBannerH, (int) (185 * d)));

		FrameLayout topHeaderFrame = new FrameLayout(this);
		topHeaderFrame.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		bannerFallbackGlow = new View(this);
		bannerFallbackGlow.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, bannerHeightPx, Gravity.TOP
		));
		GradientDrawable topGlow = new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{Color.parseColor("#162B50"), Color.parseColor("#0F1A30"), Color.parseColor("#0B0C10")}
		);
		bannerFallbackGlow.setBackground(topGlow);
		bannerFallbackGlow.setVisibility(View.GONE);
		topHeaderFrame.addView(bannerFallbackGlow);

		ivBannerBg = new ImageView(this);
		ivBannerBg.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, bannerHeightPx, Gravity.TOP
		));
		ivBannerBg.setScaleType(ImageView.ScaleType.CENTER_CROP);
		ivBannerBg.setVisibility(View.GONE);
		topHeaderFrame.addView(ivBannerBg);

		bannerGradientOverlay = new View(this);
		bannerGradientOverlay.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, bannerHeightPx, Gravity.TOP
		));
		GradientDrawable bannerFade = new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{
				Color.parseColor("#140B0C10"),
				Color.parseColor("#3B0B0C10"),
				Color.parseColor("#B00B0C10"),
				Color.parseColor("#FF0B0C10")
			}
		);
		bannerGradientOverlay.setBackground(bannerFade);
		bannerGradientOverlay.setVisibility(View.GONE);
		topHeaderFrame.addView(bannerGradientOverlay);

		topSection = new LinearLayout(this);
		topSection.setOrientation(LinearLayout.VERTICAL);
		topSection.setBackgroundColor(Color.TRANSPARENT);
		applyTopPaddingForBannerState(false, d);

		LinearLayout headerWrap = new LinearLayout(this);
		headerWrap.setOrientation(LinearLayout.VERTICAL);
		headerWrap.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

		final LinearLayout header = new LinearLayout(this);
		header.setOrientation(LinearLayout.HORIZONTAL);
		header.setGravity(Gravity.CENTER_VERTICAL);
		header.setPadding((int) (14 * d), statusH + (int) (8 * d), (int) (14 * d), (int) (8 * d));
		header.setBackgroundColor(Color.TRANSPARENT);

		FrameLayout btnBack = new FrameLayout(this);
		LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams((int) (38 * d), (int) (38 * d));
		backLp.rightMargin = (int) (10 * d);
		btnBack.setLayoutParams(backLp);
		GradientDrawable circleBtnBg = new GradientDrawable();
		circleBtnBg.setShape(GradientDrawable.OVAL);
		circleBtnBg.setColor(Color.parseColor("#9912141A"));
		circleBtnBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		btnBack.setBackground(circleBtnBg);
		ImageView ivBack = new ImageView(this);
		ivBack.setLayoutParams(new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.CENTER));
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE);
		btnBack.addView(ivBack);
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				finish();
			}
		});
		header.addView(btnBack);

		headerMiniProfile = new LinearLayout(this);
		headerMiniProfile.setOrientation(LinearLayout.HORIZONTAL);
		headerMiniProfile.setGravity(Gravity.CENTER_VERTICAL);
		headerMiniProfile.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		headerMiniAvatar = new AvatarDecorationView(this, 28, false);
		LinearLayout.LayoutParams maLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		maLp.rightMargin = (int) (8 * d);
		headerMiniAvatar.setLayoutParams(maLp);
		headerMiniAvatar.setVisibility(View.GONE);
		headerMiniAvatar.setAlpha(0f);
		headerMiniAvatar.bind(loadedPhotoUrl, loadedName, loadedFrameUrl);
		headerMiniProfile.addView(headerMiniAvatar);

		tvHeaderTitle = new TextView(this);
		tvHeaderTitle.setText("");
		tvHeaderTitle.setAlpha(0f);
		tvHeaderTitle.setTextColor(Color.WHITE);
		tvHeaderTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
		tvHeaderTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvHeaderTitle.setMaxLines(1);
		tvHeaderTitle.setEllipsize(TextUtils.TruncateAt.END);
		tvHeaderTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		headerMiniProfile.addView(tvHeaderTitle);
		header.addView(headerMiniProfile);

		btnHeaderEdit = new FrameLayout(this);
		LinearLayout.LayoutParams editLp = new LinearLayout.LayoutParams((int) (38 * d), (int) (38 * d));
		editLp.leftMargin = (int) (8 * d);
		btnHeaderEdit.setLayoutParams(editLp);
		GradientDrawable editBg = new GradientDrawable();
		editBg.setShape(GradientDrawable.OVAL);
		editBg.setColor(Color.parseColor("#9912141A"));
		editBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		btnHeaderEdit.setBackground(editBg);
		ImageView ivEdit = new ImageView(this);
		ivEdit.setLayoutParams(new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.CENTER));
		ivEdit.setImageDrawable(createPencilDrawable(d));
		btnHeaderEdit.addView(ivEdit);
		btnHeaderEdit.setVisibility(isOwnProfile ? View.VISIBLE : View.GONE);
		btnHeaderEdit.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				openEditProfileActivity();
			}
		});
		header.addView(btnHeaderEdit);

		FrameLayout btnMore = new FrameLayout(this);
		LinearLayout.LayoutParams moreLp = new LinearLayout.LayoutParams((int) (38 * d), (int) (38 * d));
		moreLp.leftMargin = (int) (8 * d);
		btnMore.setLayoutParams(moreLp);
		GradientDrawable moreBg = new GradientDrawable();
		moreBg.setShape(GradientDrawable.OVAL);
		moreBg.setColor(Color.parseColor("#9912141A"));
		moreBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		btnMore.setBackground(moreBg);
		ImageView ivMore = new ImageView(this);
		ivMore.setLayoutParams(new FrameLayout.LayoutParams((int) (20 * d), (int) (20 * d), Gravity.CENTER));
		ivMore.setImageDrawable(createThreeDotsDrawable(d));
		btnMore.addView(ivMore);
		btnMore.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				showProfileOptionsSheet(v);
			}
		});
		header.addView(btnMore);
		headerWrap.addView(header);

		headerStroke = new View(this);
		headerStroke.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d))));
		headerStroke.setBackgroundColor(Color.parseColor("#1EFFFFFF"));
		headerStroke.setAlpha(0f);
		headerWrap.addView(headerStroke);

		LinearLayout identityRow = new LinearLayout(this);
		identityRow.setOrientation(LinearLayout.HORIZONTAL);
		identityRow.setGravity(Gravity.CENTER_VERTICAL);
		identityRow.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		final FrameLayout avatarStoryRing = new FrameLayout(this);
		LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		avLp.rightMargin = (int) (14 * d);
		avatarStoryRing.setLayoutParams(avLp);

		avatarDecor = new AvatarDecorationView(this, avatarSizeDp, false);
		avatarDecor.bind(loadedPhotoUrl, loadedName, loadedFrameUrl);
		final boolean[] hasProfileStory = new boolean[]{false};
		final String profileEmail = targetUserKey != null ? targetUserKey.replace(",", ".").trim().toLowerCase(Locale.US) : "";
		avatarDecor.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				showPhotoPreviewDialog();
			}
		});
		avatarStoryRing.addView(avatarDecor);
		identityRow.addView(avatarStoryRing);

		if (false && !profileEmail.isEmpty()) {
			final float dp = d;
			FeedStorageConfig.fetchStoriesFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
				@Override public void onSuccess(java.util.ArrayList<java.util.HashMap<String, Object>> stories) {
					if (isFinishing() || isDestroyed() || stories == null) return;
					for (java.util.HashMap<String, Object> s : stories) {
						Object em = s.get("author_email");
						if (em != null && profileEmail.equals(em.toString().trim().toLowerCase(Locale.US))) {
							hasProfileStory[0] = true;
							android.graphics.drawable.GradientDrawable ring = new android.graphics.drawable.GradientDrawable();
							ring.setShape(android.graphics.drawable.GradientDrawable.OVAL);
							ring.setColor(Color.TRANSPARENT);
							ring.setStroke((int) (2.5f * dp), Color.parseColor("#F97316"));
							avatarStoryRing.setPadding((int) (4 * dp), (int) (4 * dp), (int) (4 * dp), (int) (4 * dp));
							avatarStoryRing.setBackground(ring);
							break;
						}
					}
				}
				@Override public void onError(String message) {}
			});
		}

		LinearLayout rightIdentityCol = new LinearLayout(this);
		rightIdentityCol.setOrientation(LinearLayout.VERTICAL);
		rightIdentityCol.setGravity(Gravity.CENTER_VERTICAL);
		rightIdentityCol.setLayoutParams(new LinearLayout.LayoutParams(
			0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
		));

		final LinearLayout nameRow = new LinearLayout(this);
		nameRow.setOrientation(LinearLayout.HORIZONTAL);
		nameRow.setGravity(Gravity.CENTER_VERTICAL);
		nameRow.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		tvName = new ShimmerTextView(this);
		tvName.setText(loadedName);
		tvName.setDefaultTextColor(Color.WHITE);
		tvName.setTextColor(Color.WHITE);
		tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18.5f);
		tvName.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvName.setSingleLine(true);
		tvName.setIncludeFontPadding(false);
		tvName.setEllipsize(TextUtils.TruncateAt.MARQUEE);
		tvName.setMarqueeRepeatLimit(-1);
		tvName.setSelected(true);
		tvName.setHorizontalFadingEdgeEnabled(true);
		tvName.setFadingEdgeLength((int) (28 * d));
		int initMaxW = Math.max((int) (120 * d), getResources().getDisplayMetrics().widthPixels - (int) (190 * d));
		tvName.setMaxWidth(initMaxW);
		nameRow.addView(tvName);

		userBadgeView = new UserBadgeView(this);
		userBadgeView.setProfileBadgeStyle();
		LinearLayout.LayoutParams bvLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		bvLp.leftMargin = (int) (8 * d);
		bvLp.gravity = Gravity.CENTER_VERTICAL;
		userBadgeView.setLayoutParams(bvLp);
		userBadgeView.bindUserBadges(0L, false);
		userBadgeView.setBadgeClickListeners(
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					UserBadgeView.showLevelTiersDialog(ProfileActivity.this, userBadgeView.getCurrentLevel());
				}
			},
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					DongflixToast.show(ProfileActivity.this, "Badge Admin");
				}
			},
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					DongflixToast.show(ProfileActivity.this, "Badge Moderator");
				}
			},
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					DongflixToast.show(ProfileActivity.this, "Badge Donatur");
				}
			}
		);
		nameRow.addView(userBadgeView);
		nameRow.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
			@Override
			public void onLayoutChange(View v, int left, int top, int right, int bottom, int oldLeft, int oldTop, int oldRight, int oldBottom) {
				int rowW = right - left;
				int badgeW = userBadgeView != null ? userBadgeView.getMeasuredWidth() : 0;
				int avail = rowW - badgeW - (int) (10 * d);
				if (avail > (int) (60 * d) && tvName != null) {
					tvName.setMaxWidth(avail);
				}
			}
		});
		rightIdentityCol.addView(nameRow);

		tvUsername = new TextView(this);
		tvUsername.setTextColor(Color.parseColor("#94A3B8"));
		tvUsername.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvUsername.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
		tvUsername.setMaxLines(1);
		tvUsername.setEllipsize(TextUtils.TruncateAt.END);
		LinearLayout.LayoutParams unLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		unLp.topMargin = (int) (1 * d);
		tvUsername.setLayoutParams(unLp);
		tvUsername.setVisibility(View.GONE);
		rightIdentityCol.addView(tvUsername);

		LinearLayout statsRow = new LinearLayout(this);
		statsRow.setOrientation(LinearLayout.HORIZONTAL);
		statsRow.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		stLp.topMargin = (int) (8 * d);
		statsRow.setLayoutParams(stLp);

		tvFollowersCount = addInlineStat(statsRow, "Pengikut", "0", d, true, new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				showFollowListBottomSheet(true);
			}
		});
		tvFollowingCount = addInlineStat(statsRow, "Mengikuti", "0", d, false, new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				showFollowListBottomSheet(false);
			}
		});
		rightIdentityCol.addView(statsRow);

		identityRow.addView(rightIdentityCol);
		topSection.addView(identityRow);

		tvBio = new TextView(this);
		tvBio.setText("");
		tvBio.setVisibility(View.GONE);
		tvBio.setTextColor(Color.parseColor("#8E95A5"));
		tvBio.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvBio.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvBio.setLineSpacing(0f, 1.25f);
		LinearLayout.LayoutParams bioLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		bioLp.topMargin = (int) (12 * d);
		tvBio.setLayoutParams(bioLp);
		topSection.addView(tvBio);

		actionRow = new LinearLayout(this);
		actionRow.setOrientation(LinearLayout.HORIZONTAL);
		actionRow.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams actRowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		actRowLp.topMargin = (int) (16 * d);
		actionRow.setLayoutParams(actRowLp);

		btnMainAction = new TextView(this);
		btnMainAction.setGravity(Gravity.CENTER);
		btnMainAction.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnMainAction.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(0, (int) (40 * d), 1f);
		btnMainAction.setLayoutParams(actLp);
		btnMainAction.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				handleMainActionClick();
			}
		});
		actionRow.addView(btnMainAction);

		btnProfileChat = new FrameLayout(this);
		LinearLayout.LayoutParams chatBtnLp = new LinearLayout.LayoutParams(0, (int) (40 * d), 1f);
		chatBtnLp.leftMargin = (int) (8 * d);
		btnProfileChat.setLayoutParams(chatBtnLp);
		GradientDrawable chatBg = new GradientDrawable();
		chatBg.setCornerRadius(999f);
		chatBg.setColor(Color.parseColor("#20242E"));
		btnProfileChat.setBackground(chatBg);

		LinearLayout chatInner = new LinearLayout(this);
		chatInner.setOrientation(LinearLayout.HORIZONTAL);
		chatInner.setGravity(Gravity.CENTER);
		chatInner.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
		));
		ImageView ivProfileChat = new ImageView(this);
		LinearLayout.LayoutParams ipcLp = new LinearLayout.LayoutParams((int) (16 * d), (int) (16 * d));
		ipcLp.rightMargin = (int) (6 * d);
		ivProfileChat.setLayoutParams(ipcLp);
		ivProfileChat.setImageResource(R.drawable.ic_set_telegram);
		ivProfileChat.setColorFilter(Color.WHITE, android.graphics.PorterDuff.Mode.SRC_IN);
		chatInner.addView(ivProfileChat);

		TextView tvProfileChat = new TextView(this);
		tvProfileChat.setText("Pesan");
		tvProfileChat.setTextColor(Color.WHITE);
		tvProfileChat.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tvProfileChat.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		chatInner.addView(tvProfileChat);

		btnProfileChat.addView(chatInner);
		btnProfileChat.setVisibility(View.GONE);
		btnProfileChat.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				String peer = targetUserKey.replace(",", ".").trim().toLowerCase(Locale.US);
				if (peer.isEmpty()) return;
				Intent ci = new Intent(ProfileActivity.this, PrivateChatActivity.class);
				ci.putExtra("peer_email", peer);
				ci.putExtra("from_profile", true);
				startActivity(ci);
			}
		});
		actionRow.addView(btnProfileChat);

		updateMainActionButtonStyle();
		topSection.addView(actionRow);

		topHeaderFrame.addView(topSection);
		body.addView(topHeaderFrame);

		FrameLayout tabsWrap = new FrameLayout(this);
		tabsWrap.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (48 * d)));

		tabsRow = new LinearLayout(this);
		tabsRow.setOrientation(LinearLayout.HORIZONTAL);
		tabsRow.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		tabBoxKoleksi = buildTabButton(0, d);
		tabBoxFliix = buildTabButton(1, d);
		tabBoxDisukai = buildTabButton(2, d);
		tabBoxRiwayat = buildTabButton(3, d);
		tabsRow.addView(tabBoxKoleksi);
		tabsRow.addView(tabBoxFliix);
		tabsRow.addView(tabBoxDisukai);
		tabsRow.addView(tabBoxRiwayat);
		tabsWrap.addView(tabsRow);

		tabIndicatorPill = new View(this);
		FrameLayout.LayoutParams pillLp = new FrameLayout.LayoutParams((int) (28 * d), (int) (3 * d), Gravity.BOTTOM | Gravity.START);
		tabIndicatorPill.setLayoutParams(pillLp);
		GradientDrawable pillBg = new GradientDrawable();
		pillBg.setColor(Color.WHITE);
		pillBg.setCornerRadius(99f);
		tabIndicatorPill.setBackground(pillBg);
		tabsWrap.addView(tabIndicatorPill);
		body.addView(tabsWrap);

		View tabDivider = new View(this);
		tabDivider.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d))));
		tabDivider.setBackgroundColor(Color.parseColor("#14FFFFFF"));
		body.addView(tabDivider);

		contentContainer = new LinearLayout(this);
		contentContainer.setOrientation(LinearLayout.VERTICAL);
		contentContainer.setPadding((int) (16 * d), (int) (18 * d), (int) (16 * d), (int) (28 * d));
		body.addView(contentContainer);

		scroll.addView(body);
		root.addView(scroll);
		root.addView(headerWrap);
		setContentView(root);
		updateTabIndicators(false);
		tabsWrap.post(new Runnable() {
			@Override public void run() { moveTabIndicatorPill(activeTab, false); }
		});

		final float collapseStart = 45f * d;
		final float collapseEnd = 125f * d;
		scroll.getViewTreeObserver().addOnScrollChangedListener(new android.view.ViewTreeObserver.OnScrollChangedListener() {
			@Override
			public void onScrollChanged() {
				int sy = scroll.getScrollY();
				float t = Math.max(0f, Math.min(1f, (sy - collapseStart) / (collapseEnd - collapseStart)));
				header.setBackgroundColor(t <= 0.01f ? Color.TRANSPARENT : Color.argb(Math.round(238 * t), 16, 19, 26));
				if (headerStroke != null) {
					headerStroke.setAlpha(t);
				}
				if (headerMiniAvatar != null) {
					if (t > 0.05f) {
						if (headerMiniAvatar.getVisibility() != View.VISIBLE) {
							headerMiniAvatar.setVisibility(View.VISIBLE);
						}
						headerMiniAvatar.setAlpha(t);
						headerMiniAvatar.setScaleX(0.75f + 0.25f * t);
						headerMiniAvatar.setScaleY(0.75f + 0.25f * t);
					} else if (headerMiniAvatar.getVisibility() != View.GONE) {
						headerMiniAvatar.setVisibility(View.GONE);
						headerMiniAvatar.setAlpha(0f);
					}
				}
				if (tvHeaderTitle != null) {
					if (t > 0.05f) {
						tvHeaderTitle.setText(loadedName);
						tvHeaderTitle.setAlpha(t);
					} else {
						tvHeaderTitle.setText("");
						tvHeaderTitle.setAlpha(0f);
					}
				}
				if (avatarDecor != null) {
					avatarDecor.setAlpha(1f - 0.65f * t);
				}
			}
		});
	}

	private void showPhotoPreviewDialog() {
		if (isFinishing() || isDestroyed()) return;
		float d = getResources().getDisplayMetrics().density;
		final Dialog dialog = new Dialog(this);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		FrameLayout box = new FrameLayout(this);
		box.setBackgroundColor(Color.parseColor("#88000000"));
		box.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		int previewSize = (int) (280 * d);
		FrameLayout photoWrap = new FrameLayout(this);
		FrameLayout.LayoutParams pwLp = new FrameLayout.LayoutParams(previewSize, previewSize, Gravity.CENTER);
		photoWrap.setLayoutParams(pwLp);
		GradientDrawable wrapBg = new GradientDrawable();
		wrapBg.setShape(GradientDrawable.OVAL);
		wrapBg.setColor(Color.parseColor("#12151E"));
		wrapBg.setStroke(Math.max(2, (int) (2 * d)), Color.parseColor("#33FFFFFF"));
		photoWrap.setBackground(wrapBg);
		photoWrap.setClipToOutline(true);

		ImageView ivFull = new ImageView(this);
		ivFull.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		ivFull.setScaleType(ImageView.ScaleType.CENTER_CROP);
		photoWrap.addView(ivFull);

		TextView tvFallbackInitial = new TextView(this);
		String initial = !loadedName.isEmpty() ? loadedName.substring(0, 1).toUpperCase(Locale.US) : "U";
		tvFallbackInitial.setText(initial);
		tvFallbackInitial.setTextColor(Color.WHITE);
		tvFallbackInitial.setTextSize(TypedValue.COMPLEX_UNIT_SP, 64f);
		tvFallbackInitial.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvFallbackInitial.setGravity(Gravity.CENTER);
		tvFallbackInitial.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER
		));
		photoWrap.addView(tvFallbackInitial);

		if (loadedPhotoUrl != null && !loadedPhotoUrl.trim().isEmpty()) {
			tvFallbackInitial.setVisibility(View.GONE);
			Glide.with(this)
				.load(Uri.parse(loadedPhotoUrl.trim()))
				.into(ivFull);
		} else {
			ivFull.setVisibility(View.GONE);
		}

		TextView tvCaption = new TextView(this);
		tvCaption.setText(loadedName);
		tvCaption.setTextColor(Color.WHITE);
		tvCaption.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
		tvCaption.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		FrameLayout.LayoutParams capLp = new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
		);
		capLp.bottomMargin = (int) (54 * d);
		tvCaption.setLayoutParams(capLp);

		FrameLayout btnClose = new FrameLayout(this);
		int closeSz = (int) (38 * d);
		FrameLayout.LayoutParams clLp = new FrameLayout.LayoutParams(closeSz, closeSz, Gravity.TOP | Gravity.END);
		clLp.topMargin = statusBarHeightPx + (int) (14 * d);
		clLp.rightMargin = (int) (16 * d);
		btnClose.setLayoutParams(clLp);
		GradientDrawable clBg = new GradientDrawable();
		clBg.setShape(GradientDrawable.OVAL);
		clBg.setColor(Color.parseColor("#9912141A"));
		clBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		btnClose.setBackground(clBg);

		TextView tvX = new TextView(this);
		tvX.setText("×");
		tvX.setTextColor(Color.WHITE);
		tvX.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tvX.setGravity(Gravity.CENTER);
		tvX.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER
		));
		btnClose.addView(tvX);
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				dialog.dismiss();
			}
		});

		box.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				dialog.dismiss();
			}
		});

		box.addView(photoWrap);
		box.addView(tvCaption);
		box.addView(btnClose);

		dialog.setContentView(box);
		Window win = dialog.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
		}
		dialog.show();
	}

	private void applyTopPaddingForBannerState(boolean hasBanner, float d) {
		if (topSection == null) return;
		int sidePad = (int) (20 * d);
		int bottomPad = (int) (22 * d);
		int topPad = hasBanner
			? Math.max(statusBarHeightPx + (int) (58 * d), bannerHeightPx - avatarHalfPx)
			: (statusBarHeightPx + (int) (58 * d));
		topSection.setPadding(sidePad, topPad, sidePad, bottomPad);
	}

	private void bindBannerImage(String bannerUrl) {
		float d = getResources().getDisplayMetrics().density;
		boolean hasBanner = bannerUrl != null && !bannerUrl.trim().isEmpty();
		applyTopPaddingForBannerState(hasBanner, d);

		if (ivBannerBg == null || isFinishing() || isDestroyed()) return;
		if (!hasBanner) {
			ivBannerBg.setVisibility(View.GONE);
			if (bannerFallbackGlow != null) bannerFallbackGlow.setVisibility(View.GONE);
			if (bannerGradientOverlay != null) bannerGradientOverlay.setVisibility(View.GONE);
			return;
		}
		ivBannerBg.setVisibility(View.VISIBLE);
		if (bannerFallbackGlow != null) bannerFallbackGlow.setVisibility(View.VISIBLE);
		if (bannerGradientOverlay != null) bannerGradientOverlay.setVisibility(View.VISIBLE);
		String cleanBanner = bannerUrl.trim();
		String lowBanner = cleanBanner.toLowerCase(Locale.US);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && (lowBanner.contains(".webp") || lowBanner.contains(".gif"))) {
			DongflixStickerPanelHelper.loadAnimatedSticker(this, cleanBanner, ivBannerBg);
			return;
		}
		Glide.with(this)
			.load(Uri.parse(cleanBanner))
			.centerCrop()
			.into(ivBannerBg);
	}

	private Drawable createPencilDrawable(float d) {
		int size = Math.max(36, (int) (20 * d));
		Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
		Canvas c = new Canvas(bmp);

		Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		bodyPaint.setColor(Color.WHITE);
		bodyPaint.setStyle(Paint.Style.STROKE);
		bodyPaint.setStrokeWidth(Math.max(2.1f, size * 0.095f));
		bodyPaint.setStrokeCap(Paint.Cap.ROUND);
		bodyPaint.setStrokeJoin(Paint.Join.ROUND);

		Path pencilBody = new Path();
		pencilBody.moveTo(size * 0.24f, size * 0.56f);
		pencilBody.lineTo(size * 0.62f, size * 0.18f);
		pencilBody.lineTo(size * 0.82f, size * 0.38f);
		pencilBody.lineTo(size * 0.44f, size * 0.76f);
		pencilBody.close();
		c.drawPath(pencilBody, bodyPaint);

		Path pencilTip = new Path();
		pencilTip.moveTo(size * 0.24f, size * 0.56f);
		pencilTip.lineTo(size * 0.17f, size * 0.83f);
		pencilTip.lineTo(size * 0.44f, size * 0.76f);
		pencilTip.close();
		c.drawPath(pencilTip, bodyPaint);

		return new BitmapDrawable(getResources(), bmp);
	}

	private Drawable createThreeDotsDrawable(float d) {
		int size = Math.max(32, (int) (20 * d));
		Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
		Canvas c = new Canvas(bmp);
		Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
		p.setColor(Color.WHITE);
		float r = size * 0.085f;
		float cx = size / 2f;
		c.drawCircle(cx, size * 0.25f, r, p);
		c.drawCircle(cx, size * 0.50f, r, p);
		c.drawCircle(cx, size * 0.75f, r, p);
		return new BitmapDrawable(getResources(), bmp);
	}

	private Drawable createGridTabIcon(float d, int color) {
		int size = Math.max(36, (int) (22 * d));
		Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
		Canvas c = new Canvas(bmp);
		Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
		p.setColor(color);
		float gap = size * 0.12f;
		float cell = (size - (gap * 4f)) / 3f;
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 3; col++) {
				float left = gap + col * (cell + gap);
				float top = gap + row * (cell + gap);
				c.drawRoundRect(left, top, left + cell, top + cell, cell * 0.22f, cell * 0.22f, p);
			}
		}
		return new BitmapDrawable(getResources(), bmp);
	}

	private Drawable createHistoryTabIcon(float d, int color) {
		int size = Math.max(36, (int) (22 * d));
		Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
		Canvas c = new Canvas(bmp);
		Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
		p.setColor(color);
		p.setStyle(Paint.Style.STROKE);
		p.setStrokeWidth(Math.max(2f, size * 0.095f));
		p.setStrokeCap(Paint.Cap.ROUND);
		p.setStrokeJoin(Paint.Join.ROUND);
		float pad = size * 0.18f;
		android.graphics.RectF arc = new android.graphics.RectF(pad, pad, size - pad, size - pad);
		c.drawArc(arc, -40f, 305f, false, p);
		float cx = size * 0.5f;
		float cy = size * 0.5f;
		c.drawLine(cx, cy - size * 0.18f, cx, cy, p);
		c.drawLine(cx, cy, cx + size * 0.14f, cy + size * 0.08f, p);
		return new BitmapDrawable(getResources(), bmp);
	}

	@Override
	public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
		if (contentContainer != null && ev != null) {
			float d = getResources().getDisplayMetrics().density;
			switch (ev.getActionMasked()) {
				case android.view.MotionEvent.ACTION_DOWN:
					tabDragDownX = ev.getRawX();
					tabDragDownY = ev.getRawY();
					isTabHorizontalDragging = false;
					break;
				case android.view.MotionEvent.ACTION_MOVE: {
					float dx = ev.getRawX() - tabDragDownX;
					float dy = ev.getRawY() - tabDragDownY;
					if (!isTabHorizontalDragging && Math.abs(dx) > (18 * d) && Math.abs(dx) > Math.abs(dy) * 1.35f) {
						int[] cLoc = new int[2];
						contentContainer.getLocationOnScreen(cLoc);
						if (tabDragDownY >= cLoc[1] - (24 * d)) {
							isTabHorizontalDragging = true;
						}
					}
					if (isTabHorizontalDragging) {
						float maxDrag = getResources().getDisplayMetrics().widthPixels * 0.45f;
						float clamped = Math.max(-maxDrag, Math.min(maxDrag, dx));
						if ((activeTab == 0 && clamped > 0) || (activeTab == 3 && clamped < 0)) clamped *= 0.25f;
						contentContainer.setTranslationX(clamped);
						if (tabIndicatorPill != null && tabsRow != null) {
							float frac = -clamped / Math.max(1f, getResources().getDisplayMetrics().widthPixels);
							float baseTx = getTabCenterTx(activeTab);
							float stepW = tabsRow.getWidth() / 4f;
							tabIndicatorPill.setTranslationX(Math.max(0f, baseTx + frac * stepW));
						}
						return true;
					}
					break;
				}
				case android.view.MotionEvent.ACTION_UP:
				case android.view.MotionEvent.ACTION_CANCEL:
					if (isTabHorizontalDragging) {
						float dx = ev.getRawX() - tabDragDownX;
						isTabHorizontalDragging = false;
						float threshold = 64 * d;
						if (dx < -threshold && activeTab < 3) {
							switchToTab(activeTab + 1, true);
						} else if (dx > threshold && activeTab > 0) {
							switchToTab(activeTab - 1, true);
						} else {
							contentContainer.animate().translationX(0f).setDuration(110L).start();
							moveTabIndicatorPill(activeTab, true);
						}
						return true;
					}
					break;
			}
		}
		return super.dispatchTouchEvent(ev);
	}

	private float getTabCenterTx(int idx) {
		if (tabsRow == null || tabIndicatorPill == null) return 0f;
		float rowW = tabsRow.getWidth() > 0 ? tabsRow.getWidth() : getResources().getDisplayMetrics().widthPixels;
		float pillW = tabIndicatorPill.getWidth() > 0 ? tabIndicatorPill.getWidth() : (28 * getResources().getDisplayMetrics().density);
		final float activeW = 1.55f;
		final float inactiveW = 0.95f;
		final float totalW = activeW + (3f * inactiveW);
		float leftFrac = (idx * inactiveW) / totalW;
		float centerFrac = leftFrac + (activeW * 0.5f) / totalW;
		return (centerFrac * rowW) - (pillW * 0.5f);
	}

	private void moveTabIndicatorPill(final int idx, final boolean animate) {
		if (tabIndicatorPill == null || tabsRow == null) return;
		float tx = getTabCenterTx(idx);
		tabIndicatorPill.animate().cancel();
		if (animate) {
			tabIndicatorPill.animate().translationX(tx).setDuration(120L).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
		} else {
			tabIndicatorPill.setTranslationX(tx);
		}
	}

	private void switchToTab(int tabIndex, boolean animate) {
		if (tabIndex < 0 || tabIndex > 3 || tabIndex == activeTab) {
			if (contentContainer != null) contentContainer.animate().translationX(0f).setDuration(110L).start();
			moveTabIndicatorPill(activeTab, animate);
			return;
		}
		int prev = activeTab;
		activeTab = tabIndex;
		updateTabIndicators(animate);
		renderActiveTabContent();
		if (animate && contentContainer != null) {
			float startX = (tabIndex > prev ? 42f : -42f) * getResources().getDisplayMetrics().density;
			contentContainer.animate().cancel();
			contentContainer.setTranslationX(startX);
			contentContainer.setAlpha(0.55f);
			contentContainer.animate().translationX(0f).alpha(1f).setDuration(120L).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
		} else if (contentContainer != null) {
			contentContainer.setTranslationX(0f);
		}
	}

	private FrameLayout buildTabButton(final int tabIndex, float d) {
		FrameLayout box = new FrameLayout(this);
		box.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, tabIndex == 0 ? 1.45f : 1f));
		box.setClickable(true);
		box.setFocusable(true);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			box.setForeground(new android.graphics.drawable.RippleDrawable(
				android.content.res.ColorStateList.valueOf(0x28FFFFFF),
				null,
				new android.graphics.drawable.ColorDrawable(Color.WHITE)
			));
		}

		LinearLayout inner = new LinearLayout(this);
		inner.setOrientation(LinearLayout.HORIZONTAL);
		inner.setGravity(Gravity.CENTER);
		inner.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

		ImageView iv = new ImageView(this);
		int tabIconPx = (int) ((tabIndex == 0 ? 18 : (tabIndex == 1 ? 16 : 20)) * d);
		LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(tabIconPx, tabIconPx);
		iv.setLayoutParams(ivLp);
		iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
		iv.setAdjustViewBounds(true);
		TextView tv = new TextView(this);
		tv.setTextColor(Color.WHITE);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tv.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		tvLp.leftMargin = (int) (6 * d);
		tv.setLayoutParams(tvLp);
		tv.setSingleLine(true);

		if (tabIndex == 0) {
			iv.setImageResource(R.drawable.ic_tab_koleksi);
			iv.setColorFilter(Color.WHITE, android.graphics.PorterDuff.Mode.SRC_IN);
			tv.setText("Koleksi");
			tv.setVisibility(View.VISIBLE);
			ivTabKoleksi = iv;
			tvTabKoleksi = tv;
		} else if (tabIndex == 1) {
			iv.setImageResource(R.drawable.ic_tab_fliix);
			iv.setColorFilter(Color.parseColor("#64748B"), android.graphics.PorterDuff.Mode.SRC_IN);
			tv.setText("Fliix");
			tv.setVisibility(View.GONE);
			ivTabFliix = iv;
			tvTabFliix = tv;
		} else if (tabIndex == 2) {
			iv.setImageResource(R.drawable.ic_love_fill);
			iv.setColorFilter(Color.parseColor("#64748B"), android.graphics.PorterDuff.Mode.SRC_IN);
			tv.setText("Disukai");
			tv.setVisibility(View.GONE);
			ivTabDisukai = iv;
			tvTabDisukai = tv;
		} else {
			iv.setImageResource(R.drawable.ic_tab_riwayat);
			iv.setColorFilter(Color.parseColor("#64748B"), android.graphics.PorterDuff.Mode.SRC_IN);
			tv.setText("Riwayat");
			tv.setVisibility(View.GONE);
			ivTabRiwayat = iv;
			tvTabRiwayat = tv;
		}
		inner.addView(iv);
		inner.addView(tv);
		box.addView(inner);

		View line = new View(this);
		FrameLayout.LayoutParams lLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (2.5f * d), Gravity.BOTTOM);
		lLp.leftMargin = (int) (18 * d);
		lLp.rightMargin = (int) (18 * d);
		line.setLayoutParams(lLp);
		GradientDrawable lineBg = new GradientDrawable();
		lineBg.setColor(Color.WHITE);
		lineBg.setCornerRadius(99f);
		line.setBackground(lineBg);
		line.setVisibility(tabIndex == 0 ? View.VISIBLE : View.INVISIBLE);
		if (tabIndex == 0) tabLineKoleksi = line;
		else if (tabIndex == 1) tabLineFliix = line;
		else tabLineRiwayat = line;
		line.setVisibility(View.GONE);
		box.addView(line);

		box.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				switchToTab(tabIndex, true);
			}
		});
		return box;
	}

	private void updateTabIndicators(boolean animate) {
		if (animate && tabsRow != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
			android.transition.AutoTransition tr = new android.transition.AutoTransition();
			tr.setDuration(110L);
			android.transition.TransitionManager.beginDelayedTransition(tabsRow, tr);
		}
		FrameLayout[] boxes = {tabBoxKoleksi, tabBoxFliix, tabBoxDisukai, tabBoxRiwayat};
		TextView[] labels = {tvTabKoleksi, tvTabFliix, tvTabDisukai, tvTabRiwayat};
		ImageView[] icons = {ivTabKoleksi, ivTabFliix, ivTabDisukai, ivTabRiwayat};
		for (int i = 0; i < 4; i++) {
			boolean sel = (activeTab == i);
			if (boxes[i] != null) {
				LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) boxes[i].getLayoutParams();
				if (lp != null) {
					lp.weight = sel ? 1.55f : 0.95f;
					boxes[i].setLayoutParams(lp);
				}
			}
			if (labels[i] != null) {
				labels[i].setVisibility(sel ? View.VISIBLE : View.GONE);
				if (sel && animate) {
					labels[i].setScaleX(0.88f);
					labels[i].setScaleY(0.88f);
					labels[i].setAlpha(0f);
					labels[i].animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(105L).start();
				}
			}
			if (icons[i] != null) {
				icons[i].setColorFilter(sel ? Color.WHITE : Color.parseColor("#64748B"), android.graphics.PorterDuff.Mode.SRC_IN);
				icons[i].animate().scaleX(sel ? 1.08f : 1f).scaleY(sel ? 1.08f : 1f).setDuration(105L).start();
			}
		}
		moveTabIndicatorPill(activeTab, animate);
	}

	private TextView addInlineStat(LinearLayout parent, String label, String initialVal, float d, boolean addRightMargin, View.OnClickListener onClick) {
		LinearLayout item = new LinearLayout(this);
		item.setOrientation(LinearLayout.VERTICAL);
		item.setGravity(Gravity.START);
		item.setPadding(0, (int) (2 * d), 0, (int) (2 * d));
		if (addRightMargin) {
			LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			lp.rightMargin = (int) (28 * d);
			item.setLayoutParams(lp);
		}
		TextView tvNum = new TextView(this);
		tvNum.setText(initialVal);
		tvNum.setTextColor(Color.WHITE);
		tvNum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvNum.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		item.addView(tvNum);

		TextView tvLbl = new TextView(this);
		tvLbl.setText(label);
		tvLbl.setTextColor(Color.parseColor("#94A3B8"));
		tvLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvLbl.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
		LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lLp.topMargin = (int) (1 * d);
		tvLbl.setLayoutParams(lLp);
		item.addView(tvLbl);

		if (onClick != null) item.setOnClickListener(onClick);
		parent.addView(item);
		return tvNum;
	}

	private String formatCompactCount(long v) {
		if (v >= 1_000_000L) {
			long tenths = (v / 100_000L);
			return (tenths % 10L == 0L)
				? (tenths / 10L) + "jt"
				: (tenths / 10L) + "," + (tenths % 10L) + "jt";
		}
		if (v >= 1_000L) {
			long tenths = (v / 100L);
			return (tenths % 10L == 0L)
				? (tenths / 10L) + "k"
				: (tenths / 10L) + "," + (tenths % 10L) + "k";
		}
		return String.valueOf(Math.max(0L, v));
	}

	private void showFollowListBottomSheet(final boolean startOnFollowers) {
		boolean isViewerAdmin = ADMIN_EMAIL.equalsIgnoreCase(myEmail);
		if (!isOwnProfile && !isViewerAdmin) {
			DongflixToast.show(this, "Hanya pemilik yang bisa melihat");
			return;
		}
		if (isFinishing() || isDestroyed()) return;
		final BottomSheetDialog sheet = new BottomSheetDialog(this);
		final float d = getResources().getDisplayMetrics().density;
		final boolean[] showingFollowers = {startOnFollowers};

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (12 * d), (int) (18 * d), (int) (24 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111318"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		View handle = new View(this);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (4 * d));
		hLp.gravity = Gravity.CENTER_HORIZONTAL;
		hLp.bottomMargin = (int) (14 * d);
		handle.setLayoutParams(hLp);
		GradientDrawable hBg = new GradientDrawable();
		hBg.setColor(Color.parseColor("#2A3040"));
		hBg.setCornerRadius(99f);
		handle.setBackground(hBg);
		root.addView(handle);

		LinearLayout tabBar = new LinearLayout(this);
		tabBar.setOrientation(LinearLayout.HORIZONTAL);
		LinearLayout.LayoutParams tbLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (42 * d)
		);
		tbLp.bottomMargin = (int) (14 * d);
		tabBar.setLayoutParams(tbLp);

		final TextView tvTabF = new TextView(this);
		tvTabF.setText("Pengikut (" + formatCompactCount(loadedFollowersCount) + ")");
		tvTabF.setGravity(Gravity.CENTER);
		tvTabF.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tvTabF.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvTabF.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

		final TextView tvTabFg = new TextView(this);
		tvTabFg.setText("Mengikuti (" + formatCompactCount(loadedFollowingCount) + ")");
		tvTabFg.setGravity(Gravity.CENTER);
		tvTabFg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tvTabFg.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvTabFg.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

		tabBar.addView(tvTabF);
		tabBar.addView(tvTabFg);
		root.addView(tabBar);

		final LinearLayout listWrap = new LinearLayout(this);
		listWrap.setOrientation(LinearLayout.VERTICAL);
		ScrollView sv = new ScrollView(this);
		sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (360 * d)));
		sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
		sv.addView(listWrap);
		root.addView(sv);

		final Runnable renderTabList = new Runnable() {
			@Override
			public void run() {
				boolean isF = showingFollowers[0];
				GradientDrawable activeBg = new GradientDrawable();
				activeBg.setColor(Color.parseColor("#20242E"));
				activeBg.setCornerRadius(12 * d);
				tvTabF.setBackground(isF ? activeBg : null);
				tvTabF.setTextColor(isF ? Color.WHITE : Color.parseColor("#64748B"));
				tvTabFg.setBackground(!isF ? activeBg : null);
				tvTabFg.setTextColor(!isF ? Color.WHITE : Color.parseColor("#64748B"));

				listWrap.removeAllViews();
				ArrayList<String> keys = new ArrayList<>();
				String node = isF ? "followers" : "following";
				if (latestSnapshot != null && latestSnapshot.child(node).exists()) {
					for (DataSnapshot child : latestSnapshot.child(node).getChildren()) {
						if (child.getKey() != null && !child.getKey().trim().isEmpty()) {
							keys.add(child.getKey().trim());
						}
					}
				}
				if (keys.isEmpty()) {
					TextView tvEmpty = new TextView(ProfileActivity.this);
					tvEmpty.setText(isF ? "Belum ada pengikut." : "Belum mengikuti siapa pun.");
					tvEmpty.setTextColor(Color.parseColor("#8E95A5"));
					tvEmpty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
					tvEmpty.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
					tvEmpty.setGravity(Gravity.CENTER);
					tvEmpty.setPadding(0, (int) (32 * d), 0, (int) (32 * d));
					listWrap.addView(tvEmpty);
					return;
				}
				DatabaseReference usersRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users");
				for (final String uKey : keys) {
					LinearLayout row = new LinearLayout(ProfileActivity.this);
					row.setOrientation(LinearLayout.HORIZONTAL);
					row.setGravity(Gravity.CENTER_VERTICAL);
					row.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
					LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
					rLp.bottomMargin = (int) (8 * d);
					row.setLayoutParams(rLp);
					GradientDrawable rBg = new GradientDrawable();
					rBg.setColor(Color.parseColor("#181B22"));
					rBg.setCornerRadius(14 * d);
					row.setBackground(rBg);

					final AvatarDecorationView av = new AvatarDecorationView(ProfileActivity.this, 34, false);
					LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
					avLp.rightMargin = (int) (10 * d);
					av.setLayoutParams(avLp);
					av.bind("", uKey, "");
					row.addView(av);

					LinearLayout col = new LinearLayout(ProfileActivity.this);
					col.setOrientation(LinearLayout.VERTICAL);
					col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

					final TextView tvUName = new TextView(ProfileActivity.this);
					tvUName.setText(uKey);
					tvUName.setTextColor(Color.WHITE);
					tvUName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
					tvUName.setTypeface(FontHelper.getSemiBold(ProfileActivity.this), Typeface.NORMAL);
					tvUName.setMaxLines(1);
					tvUName.setEllipsize(TextUtils.TruncateAt.END);
					col.addView(tvUName);

					final TextView tvUHandle = new TextView(ProfileActivity.this);
					tvUHandle.setText("Memuat...");
					tvUHandle.setTextColor(Color.parseColor("#8E95A5"));
					tvUHandle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
					tvUHandle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
					col.addView(tvUHandle);
					row.addView(col);

					final String[] loadedMeta = new String[]{uKey, ""};
					usersRef.child(uKey).addListenerForSingleValueEvent(new ValueEventListener() {
						@Override
						public void onDataChange(@NonNull DataSnapshot snap) {
							if (isFinishing() || isDestroyed() || !snap.exists()) return;
							String n = strVal(snap, "name");
							String un = strVal(snap, "username");
							if (n.isEmpty()) n = un.isEmpty() ? uKey : un;
							String ph = strVal(snap, "photoURL");
							String fr = strVal(snap, "avatarFrame");
							loadedMeta[0] = n;
							loadedMeta[1] = ph;
							tvUName.setText(n);
							tvUHandle.setText(un.isEmpty() ? "Pengguna Dongflix" : ("@" + un));
							av.bind(ph, n, fr);
						}
						@Override public void onCancelled(@NonNull DatabaseError error) {}
					});

					row.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							sheet.dismiss();
							ProfileActivity.open(ProfileActivity.this, uKey, loadedMeta[0], loadedMeta[1], "");
						}
					});
					listWrap.addView(row);
				}
			}
		};

		tvTabF.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { showingFollowers[0] = true; renderTabList.run(); }
		});
		tvTabFg.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { showingFollowers[0] = false; renderTabList.run(); }
		});
		renderTabList.run();

		sheet.setContentView(root);
		if (sheet.getWindow() != null) {
			sheet.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
		}
		sheet.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override public void onShow(DialogInterface dialog) {
				View bs = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (bs != null) {
					bs.setBackground(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
						bs.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.TRANSPARENT));
						bs.setElevation(0f);
					}
					bs.setPadding(0, 0, 0, 0);
				}
			}
		});
		sheet.show();
	}

	private void openEditProfileActivity() {
		Intent i = new Intent(this, EditProfileActivity.class);
		i.putExtra("name", loadedName);
		i.putExtra("username", loadedUsername);
		i.putExtra("bio", loadedBio);
		i.putExtra("photoURL", loadedPhotoUrl);
		i.putExtra("bannerUrl", loadedBannerUrl);
		i.putExtra("avatarFrame", loadedFrameUrl);
		startActivity(i);
	}

	private void updateMainActionButtonStyle() {
		if (btnMainAction == null) return;
		if (isOwnProfile) {
			if (actionRow != null) actionRow.setVisibility(View.GONE);
			btnMainAction.setVisibility(View.GONE);
			if (btnProfileChat != null) btnProfileChat.setVisibility(View.GONE);
			return;
		}
		if (actionRow != null) actionRow.setVisibility(View.VISIBLE);
		btnMainAction.setVisibility(View.VISIBLE);
		if (btnProfileChat != null) {
			btnProfileChat.setVisibility(View.VISIBLE);
		}
		GradientDrawable bg = new GradientDrawable();
		bg.setCornerRadius(999f);
		if (isFollowing) {
			btnMainAction.setText("Mengikuti");
			btnMainAction.setTextColor(Color.WHITE);
			bg.setColor(Color.parseColor("#20242E"));
		} else {
			btnMainAction.setText(isFollowedByTarget ? "Ikuti balik" : "Ikuti");
			btnMainAction.setTextColor(Color.BLACK);
			bg.setColor(Color.WHITE);
		}
		btnMainAction.setBackground(bg);
	}

	private void handleMainActionClick() {
		if (isOwnProfile) {
			openEditProfileActivity();
			return;
		}
		if (myUserKey.isEmpty()) {
			DongflixToast.show(this, "Silakan login terlebih dahulu untuk mengikuti akun ini");
			return;
		}
		if (targetUserKey.isEmpty()) return;

		final DatabaseReference usersRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users");
		if (isFollowing) {
			usersRef.child(targetUserKey).child("followers").child(myUserKey).removeValue();
			long nextFollowers = Math.max(0L, loadedFollowersCount - 1L);
			loadedFollowersCount = nextFollowers;
			usersRef.child(targetUserKey).child("followersCount").setValue(nextFollowers);
			usersRef.child(myUserKey).child("following").child(targetUserKey).removeValue();
			usersRef.child(myUserKey).child("followingCount").addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot snap) {
					long cur = parseLongVal(snap.getValue());
					usersRef.child(myUserKey).child("followingCount").setValue(Math.max(0L, cur - 1L));
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
			isFollowing = false;
			DongflixToast.show(this, "Berhenti mengikuti");
		} else {
			HashMap<String, Object> fData = new HashMap<>();
			fData.put("uid", myUid);
			fData.put("email", myEmail);
			fData.put("timestamp", System.currentTimeMillis());
			usersRef.child(targetUserKey).child("followers").child(myUserKey).setValue(fData);
			long nextFollowers = loadedFollowersCount + 1L;
			loadedFollowersCount = nextFollowers;
			usersRef.child(targetUserKey).child("followersCount").setValue(nextFollowers);
			usersRef.child(myUserKey).child("following").child(targetUserKey).setValue(true);
			usersRef.child(myUserKey).child("followingCount").addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot snap) {
					long cur = parseLongVal(snap.getValue());
					usersRef.child(myUserKey).child("followingCount").setValue(cur + 1L);
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
			isFollowing = true;
			DongflixToast.show(this, "Berhasil mengikuti " + loadedName);
			// Notify the followed user (deterministic key prevents duplicate spam on toggle)
			final String fallbackActor = myEmail.contains("@") ? myEmail.substring(0, myEmail.indexOf("@")) : myEmail;
			usersRef.child(myUserKey).addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot meSnap) {
					Object nObj = meSnap.child("name").getValue();
					Object uObj = meSnap.child("username").getValue();
					Object pObj = meSnap.child("photoUrl").getValue();
					String aName = nObj != null && !nObj.toString().trim().isEmpty() ? nObj.toString().trim()
						: (uObj != null && !uObj.toString().trim().isEmpty() ? uObj.toString().trim() : fallbackActor);
					String aPhoto = pObj != null ? pObj.toString().trim() : "";
					HashMap<String, Object> notif = new HashMap<>();
					notif.put("type", "follow");
					notif.put("source", "follow");
					notif.put("actorKey", myUserKey);
					notif.put("actorName", aName);
					notif.put("actorPhoto", aPhoto);
					notif.put("snippet", "mulai mengikuti Anda");
					notif.put("timestamp", System.currentTimeMillis());
					notif.put("read", false);
					FirebaseDatabase.getInstance(FIREBASE_DB_URL)
						.getReference("notifications")
						.child(targetUserKey)
						.child("follow_" + myUserKey)
						.setValue(notif);
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
		}
		if (tvFollowersCount != null) tvFollowersCount.setText(formatCompactCount(loadedFollowersCount));
		updateMainActionButtonStyle();
	}

	private void showProfileOptionsSheet(View anchor) {
		final float d = getResources().getDisplayMetrics().density;
		LinearLayout menu = new LinearLayout(this);
		menu.setOrientation(LinearLayout.VERTICAL);
		menu.setPadding(0, (int) (4 * d), 0, (int) (4 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#2A2E37"));
		bg.setCornerRadius(16 * d);
		bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1FFFFFFF"));
		menu.setBackground(bg);

		final android.widget.PopupWindow popup = new android.widget.PopupWindow(
			menu,
			(int) (200 * d),
			ViewGroup.LayoutParams.WRAP_CONTENT,
			true
		);
		popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			popup.setElevation(24f);
		}

		final String handleSlug = !loadedUsername.isEmpty() ? loadedUsername : targetUserKey;

		menu.addView(buildPopupMenuItem("Salin username", Color.WHITE, d, new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				popup.dismiss();
				ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
				if (cm != null) {
					cm.setPrimaryClip(ClipData.newPlainText("Username Dongflix", handleSlug));
					DongflixToast.show(ProfileActivity.this, "Username disalin");
				}
			}
		}));
		menu.addView(buildPopupDivider(d));

		menu.addView(buildPopupMenuItem("Tentang akun", Color.WHITE, d, new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				popup.dismiss();
				showAboutAccountSheet();
			}
		}));

		if (!isOwnProfile) {
			menu.addView(buildPopupDivider(d));
			menu.addView(buildPopupMenuItem("Laporkan pengguna", Color.parseColor("#FF5A5F"), d, new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					popup.dismiss();
					String payload = "LAPORAN PROFIL PENGGUNA DONGFLIX\n\n"
						+ "Pelapor: " + (myEmail.isEmpty() ? "Anonim" : myEmail) + "\n"
						+ "Target User: " + loadedName + " (" + targetUserKey + ")\n"
						+ "Username: @" + (loadedUsername.isEmpty() ? "-" : loadedUsername);
					DongflixToast.show(ProfileActivity.this, "Mengirim laporan pengguna...");
					TelegramReportHelper.sendMessage(ProfileActivity.this, payload, new TelegramReportHelper.ReportCallback() {
						@Override
						public void onResult(boolean success) {
							if (isFinishing() || isDestroyed()) return;
							DongflixToast.show(ProfileActivity.this,
								success ? "Pengguna berhasil dilaporkan" : "Gagal mengirim laporan");
						}
					});
				}
			}));
		}

		popup.showAsDropDown(anchor, -(int) (156 * d), (int) (8 * d));
	}

	private TextView buildPopupMenuItem(String label, int textColor, float d, View.OnClickListener listener) {
		TextView tv = new TextView(this);
		tv.setText(label);
		tv.setTextColor(textColor);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tv.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		tv.setPadding((int) (18 * d), (int) (13 * d), (int) (18 * d), (int) (13 * d));
		tv.setOnClickListener(listener);
		return tv;
	}

	private View buildPopupDivider(float d) {
		View div = new View(this);
		div.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (0.7f * d))));
		div.setBackgroundColor(Color.parseColor("#1FFFFFFF"));
		return div;
	}

	private void showAboutAccountSheet() {
		if (isFinishing() || isDestroyed()) return;
		final BottomSheetDialog sheet = new BottomSheetDialog(this);
		final float d = getResources().getDisplayMetrics().density;

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (22 * d), (int) (12 * d), (int) (22 * d), (int) (28 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#1D2026"));
		bg.setCornerRadii(new float[]{24 * d, 24 * d, 24 * d, 24 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		View handle = new View(this);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (4 * d));
		hLp.gravity = Gravity.CENTER_HORIZONTAL;
		hLp.bottomMargin = (int) (18 * d);
		handle.setLayoutParams(hLp);
		GradientDrawable hBg = new GradientDrawable();
		hBg.setColor(Color.parseColor("#64748B"));
		hBg.setCornerRadius(99f);
		handle.setBackground(hBg);
		root.addView(handle);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Tentang akun");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		root.addView(tvTitle);

		TextView tvSubName = new TextView(this);
		tvSubName.setText(loadedName);
		tvSubName.setTextColor(Color.parseColor("#CBD5E1"));
		tvSubName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvSubName.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		LinearLayout.LayoutParams snLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		snLp.topMargin = (int) (4 * d);
		snLp.bottomMargin = (int) (18 * d);
		tvSubName.setLayoutParams(snLp);
		root.addView(tvSubName);

		long joinedMs = 0L;
		boolean isDonatur = false;
		boolean isAdminAcc = false;
		boolean isPrivate = false;
		if (latestSnapshot != null) {
			joinedMs = parseLongVal(latestSnapshot.child("createdAt").getValue());
			if (joinedMs <= 0L) joinedMs = parseLongVal(latestSnapshot.child("joinedAt").getValue());
			if (joinedMs <= 0L) joinedMs = parseLongVal(latestSnapshot.child("registeredAt").getValue());
			if (joinedMs <= 0L) joinedMs = parseLongVal(latestSnapshot.child("updatedAt").getValue());
			isDonatur = Boolean.TRUE.equals(latestSnapshot.child("isDonatur").getValue(Boolean.class));
			isPrivate = Boolean.TRUE.equals(latestSnapshot.child("isPrivate").getValue(Boolean.class));
			String st = strVal(latestSnapshot, "status");
			String em = strVal(latestSnapshot, "email");
			isAdminAcc = !st.isEmpty() ? "admin".equalsIgnoreCase(st) : ADMIN_EMAIL.equalsIgnoreCase(em);
		}
		String joinedStr = "-";
		if (joinedMs > 0L) {
			java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("MMM yyyy", new Locale("id", "ID"));
			sdf.setTimeZone(java.util.TimeZone.getTimeZone("Asia/Jakarta"));
			joinedStr = sdf.format(new java.util.Date(joinedMs));
		}
		String handleVal = !loadedUsername.isEmpty() ? loadedUsername : targetUserKey;
		String accountTypeStr = isPrivate ? "Privat" : "Publik";
		String membershipStr = isAdminAcc ? "Admin" : (isDonatur ? "Donatur" : "Pengguna");

		root.addView(buildAboutRow(R.drawable.ic_about_joined, "Bergabung", joinedStr, d));
		root.addView(buildAboutRow(R.drawable.ic_about_username, "Username", handleVal, d));
		root.addView(buildAboutRow(R.drawable.ic_lock, "Jenis akun", accountTypeStr, d));
		root.addView(buildAboutRow(R.drawable.ic_about_membership, "Keanggotaan", membershipStr, d));

		sheet.setContentView(root);
		if (sheet.getWindow() != null) {
			sheet.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
		}
		sheet.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override
			public void onShow(DialogInterface dialog) {
				View bs = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (bs != null) {
					bs.setBackground(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
						bs.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.TRANSPARENT));
						bs.setElevation(0f);
					}
					bs.setPadding(0, 0, 0, 0);
				}
			}
		});
		sheet.show();
	}

	private LinearLayout buildAboutRow(int iconRes, String label, String value, float d) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		rLp.bottomMargin = (int) (18 * d);
		row.setLayoutParams(rLp);

		ImageView iv = new ImageView(this);
		LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams((int) (22 * d), (int) (22 * d));
		iLp.rightMargin = (int) (16 * d);
		iv.setLayoutParams(iLp);
		iv.setImageResource(iconRes);
		iv.setColorFilter(Color.parseColor("#E2E8F0"), android.graphics.PorterDuff.Mode.SRC_IN);
		row.addView(iv);

		LinearLayout col = new LinearLayout(this);
		col.setOrientation(LinearLayout.VERTICAL);
		col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvLabel = new TextView(this);
		tvLabel.setText(label);
		tvLabel.setTextColor(Color.parseColor("#94A3B8"));
		tvLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvLabel.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
		tvLabel.setSingleLine(false);
		tvLabel.setEllipsize(null);

		TextView tvVal = new TextView(this);
		tvVal.setText(value);
		tvVal.setTextColor(Color.WHITE);
		tvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvVal.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvVal.setSingleLine(false);
		tvVal.setEllipsize(null);
		LinearLayout.LayoutParams vLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		vLp.topMargin = (int) (2 * d);
		tvVal.setLayoutParams(vLp);

		col.addView(tvLabel);
		col.addView(tvVal);
		row.addView(col);
		return row;
	}

	private android.graphics.drawable.Drawable createCopyIconDrawable(final float d, final int color) {
		return new android.graphics.drawable.Drawable() {
			private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
			{
				p.setColor(color);
				p.setStyle(android.graphics.Paint.Style.STROKE);
				p.setStrokeWidth(Math.max(1.5f, 1.6f * d));
				p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
				p.setStrokeJoin(android.graphics.Paint.Join.ROUND);
			}
			@Override public void draw(@NonNull android.graphics.Canvas canvas) {
				android.graphics.Rect b = getBounds();
				float w = b.width(), h = b.height(), l = b.left, t = b.top, r = w * 0.10f;
				canvas.drawRoundRect(new android.graphics.RectF(l + w * 0.18f, t + h * 0.16f, l + w * 0.64f, t + h * 0.64f), r, r, p);
				canvas.drawRoundRect(new android.graphics.RectF(l + w * 0.36f, t + h * 0.36f, l + w * 0.82f, t + h * 0.84f), r, r, p);
			}
			@Override public void setAlpha(int alpha) { p.setAlpha(alpha); }
			@Override public void setColorFilter(android.graphics.ColorFilter cf) { p.setColorFilter(cf); }
			@Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
		};
	}

	private void addOptionRow(LinearLayout parent, String label, int iconRes, int tint, float d, View.OnClickListener onClick) {
		addOptionRow(parent, label, androidx.core.content.ContextCompat.getDrawable(this, iconRes), tint, d, onClick);
	}

	private void addOptionRow(LinearLayout parent, String label, android.graphics.drawable.Drawable iconDrawable, int tint, float d, View.OnClickListener onClick) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (14 * d), (int) (13 * d), (int) (14 * d), (int) (13 * d));
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.bottomMargin = (int) (8 * d);
		row.setLayoutParams(lp);
		GradientDrawable rBg = new GradientDrawable();
		rBg.setColor(Color.parseColor("#181B22"));
		rBg.setCornerRadius(14 * d);
		rBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		row.setBackground(rBg);

		ImageView iv = new ImageView(this);
		LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams((int) (20 * d), (int) (20 * d));
		iLp.rightMargin = (int) (12 * d);
		iv.setLayoutParams(iLp);
		if (iconDrawable != null) {
			iv.setImageDrawable(iconDrawable);
			iv.setColorFilter(tint, android.graphics.PorterDuff.Mode.SRC_IN);
		}
		row.addView(iv);

		TextView tv = new TextView(this);
		tv.setText(label);
		tv.setTextColor(Color.WHITE);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tv.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		row.addView(tv);

		row.setOnClickListener(onClick);
		parent.addView(row);
	}

	private void attachUserListener() {
		if (targetUserKey.isEmpty()) return;
		FirebaseDatabase db = FirebaseDatabase.getInstance(FIREBASE_DB_URL);
		db.getReference("user_favorites").child(targetUserKey)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed()) return;
					latestFavoritesSnapshot = snap;
					if (activeTab == 0) renderActiveTabContent();
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
		db.getReference("user_history").child(targetUserKey)
			.orderByChild("updatedAt").limitToLast(40)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed()) return;
					latestHistorySnapshot = snap;
					if (activeTab == 3) renderActiveTabContent();
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
		targetUserRef = db.getReference("users").child(targetUserKey);
		targetUserListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snapshot) {
				if (isFinishing() || isDestroyed() || !snapshot.exists()) return;
				latestSnapshot = snapshot;

				String name = strVal(snapshot, "name");
				loadedUsername = strVal(snapshot, "username").replaceFirst("^@", "");
				if (name.isEmpty()) name = loadedUsername;
				if (name.isEmpty()) name = "Pengguna";
				loadedName = name;

				loadedBio = strVal(snapshot, "bio");
				loadedPhotoUrl = strVal(snapshot, "photoURL");
				loadedBannerUrl = strVal(snapshot, "bannerUrl");
				if (loadedBannerUrl.isEmpty()) {
					loadedBannerUrl = strVal(snapshot, "bannerURL");
				}
				loadedFrameUrl = strVal(snapshot, "avatarFrame");
				String email = strVal(snapshot, "email");
				String status = strVal(snapshot, "status");
				boolean isAdmin = !status.isEmpty() ? "admin".equalsIgnoreCase(status) : ADMIN_EMAIL.equalsIgnoreCase(email);

				if (btnHeaderEdit != null) {
					btnHeaderEdit.setVisibility(isOwnProfile ? View.VISIBLE : View.GONE);
				}
				if (tvHeaderTitle != null && headerMiniAvatar != null && headerMiniAvatar.getVisibility() == View.VISIBLE) {
					tvHeaderTitle.setText(loadedName);
				}
				if (tvName != null) tvName.setText(loadedName);
				if (tvUsername != null) {
					if (!loadedUsername.isEmpty()) {
						tvUsername.setText("@" + loadedUsername);
						tvUsername.setVisibility(View.VISIBLE);
					} else {
						tvUsername.setVisibility(View.GONE);
					}
				}
				if (tvBio != null) {
					if (!loadedBio.isEmpty()) {
						tvBio.setText(loadedBio);
						tvBio.setVisibility(View.VISIBLE);
					} else {
						tvBio.setText("");
						tvBio.setVisibility(View.GONE);
					}
				}
				if (avatarDecor != null) avatarDecor.bind(loadedPhotoUrl, loadedName, loadedFrameUrl);
				if (headerMiniAvatar != null) headerMiniAvatar.bind(loadedPhotoUrl, loadedName, loadedFrameUrl);
				bindBannerImage(loadedBannerUrl);

				long exp = parseLongVal(snapshot.child("exp").getValue());
				boolean isDonatur = Boolean.TRUE.equals(snapshot.child("isDonatur").getValue(Boolean.class));
				String nameColor = strVal(snapshot, "nameColor");
				String nameFont = strVal(snapshot, "nameFont");
				targetShowKoleksi = snapshot.child("showKoleksi").getValue() == null
					|| Boolean.TRUE.equals(snapshot.child("showKoleksi").getValue(Boolean.class));
				targetShowDisukai = snapshot.child("showDisukai").getValue() == null
					|| Boolean.TRUE.equals(snapshot.child("showDisukai").getValue(Boolean.class));
				targetShowRiwayat = Boolean.TRUE.equals(snapshot.child("showRiwayat").getValue(Boolean.class));
				boolean isModerator = "moderator".equalsIgnoreCase(status);
				if (tvName != null) {
					tvName.applyCustomNameColor(nameColor, isAdmin || isDonatur);
					tvName.applyCustomNameFont(nameFont, isAdmin || isDonatur, FontHelper.getBold(ProfileActivity.this));
					tvName.setAlternatingNames(loadedName, isAdmin ? "Sect Master" : null);
				}
				if (userBadgeView != null) {
					userBadgeView.bindUserBadges(exp, isAdmin, isDonatur, isModerator);
				}

				long fCount = parseLongVal(snapshot.child("followersCount").getValue());
				if (fCount == 0L && snapshot.child("followers").exists()) {
					fCount = snapshot.child("followers").getChildrenCount();
				}
				long fgCount = parseLongVal(snapshot.child("followingCount").getValue());
				if (fgCount == 0L && snapshot.child("following").exists()) {
					fgCount = snapshot.child("following").getChildrenCount();
				}
				loadedFollowersCount = fCount;
				loadedFollowingCount = fgCount;
				if (tvFollowersCount != null) tvFollowersCount.setText(formatCompactCount(loadedFollowersCount));
				if (tvFollowingCount != null) tvFollowingCount.setText(formatCompactCount(loadedFollowingCount));

				isFollowing = !myUserKey.isEmpty() && snapshot.child("followers").hasChild(myUserKey);
				isFollowedByTarget = !myUserKey.isEmpty() && snapshot.child("following").hasChild(myUserKey);
				updateMainActionButtonStyle();
				renderActiveTabContent();
			}

			@Override
			public void onCancelled(@NonNull DatabaseError error) {}
		};
		targetUserRef.addValueEventListener(targetUserListener);
	}

	private void renderActiveTabContent() {
		if (contentContainer == null) return;
		contentContainer.removeAllViews();
		float d = getResources().getDisplayMetrics().density;

		if (activeTab == 0) {
			renderKoleksiTab(d);
		} else if (activeTab == 1) {
			renderFliixTab(d);
		} else if (activeTab == 2) {
			renderDisukaiTab(d);
		} else {
			renderRiwayatTab(d);
		}
	}

	private void renderFliixTab(final float d) {
		if (!fliixPostsLoadedOnce) {
			if (skeletonHelper != null) skeletonHelper.stop();
			skeletonHelper = new SkeletonPlaceholderHelper();
			LinearLayout sk = skeletonHelper.createGridSkeleton(this, 2);
			contentContainer.addView(sk);
			skeletonHelper.start();

			final String targetEmailLower = targetUserKey.replace(",", ".").trim().toLowerCase(Locale.US);
			FeedStorageConfig.fetchPostsFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
				@Override public void onSuccess(ArrayList<HashMap<String, Object>> items) {
					if (isFinishing() || isDestroyed()) return;
					if (skeletonHelper != null) skeletonHelper.stop();
					cachedProfileFliixPosts.clear();
					for (HashMap<String, Object> item : items) {
						String ae = item.get("author_email") != null ? item.get("author_email").toString().trim().toLowerCase(Locale.US) : "";
						String mt = item.get("media_type") != null ? item.get("media_type").toString().trim() : "";
						if (ae.equals(targetEmailLower) && ("video".equals(mt) || "image".equals(mt))) {
							cachedProfileFliixPosts.add(item);
						}
					}
					fliixPostsLoadedOnce = true;
					if (activeTab == 1) {
						contentContainer.removeAllViews();
						renderFliixGrid(d);
					}
				}
				@Override public void onError(String message) {
					if (isFinishing() || isDestroyed()) return;
					if (skeletonHelper != null) skeletonHelper.stop();
					fliixPostsLoadedOnce = true;
					if (activeTab == 1) {
						contentContainer.removeAllViews();
						addEmptyState("Belum ada video atau foto Fliix.", d);
					}
				}
			});
			return;
		}
		renderFliixGrid(d);
	}

	private void renderFliixGrid(float d) {
		if (cachedProfileFliixPosts.isEmpty()) {
			addEmptyState("Belum ada Fliix yang diunggah.", d);
			return;
		}
		int screenW = getResources().getDisplayMetrics().widthPixels;
		int gap = (int) (6 * d);
		int cellW = (screenW - (int) (32 * d) - gap * 2) / 3;
		int cellH = Math.round(cellW * 1.38f);

		LinearLayout currentRow = null;
		for (int i = 0; i < cachedProfileFliixPosts.size(); i++) {
			if (i % 3 == 0) {
				currentRow = new LinearLayout(this);
				currentRow.setOrientation(LinearLayout.HORIZONTAL);
				LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				rLp.bottomMargin = gap;
				currentRow.setLayoutParams(rLp);
				contentContainer.addView(currentRow);
			}
			final HashMap<String, Object> post = cachedProfileFliixPosts.get(i);
			String mediaUrl = post.get("media_url") != null ? post.get("media_url").toString().trim() : "";
			String thumbUrl = mediaUrl;
			if (mediaUrl.startsWith("[")) {
				try {
					org.json.JSONArray arr = new org.json.JSONArray(mediaUrl);
					if (arr.length() > 0) thumbUrl = arr.optString(0, "");
				} catch (Exception ignored) {}
			}
			long views = 0L;
			try {
				Object vo = post.get("views_count");
				if (vo instanceof Number) views = ((Number) vo).longValue();
				else if (vo != null) views = Long.parseLong(vo.toString().trim());
			} catch (Exception ignored) {}

			FrameLayout card = new FrameLayout(this);
			LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(cellW, cellH);
			if (i % 3 < 2) cLp.rightMargin = gap;
			card.setLayoutParams(cLp);
			GradientDrawable cBg = new GradientDrawable();
			cBg.setColor(Color.parseColor("#141720"));
			cBg.setCornerRadius(10 * d);
			card.setBackground(cBg);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				card.setClipToOutline(true);
			}

			ImageView iv = new ImageView(this);
			iv.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
			if (!thumbUrl.isEmpty()) {
				Glide.with(this).load(thumbUrl).centerCrop().into(iv);
			}
			card.addView(iv);

			View bottomScrim = new View(this);
			bottomScrim.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (36 * d), Gravity.BOTTOM));
			bottomScrim.setBackground(new GradientDrawable(
				GradientDrawable.Orientation.TOP_BOTTOM,
				new int[]{Color.TRANSPARENT, Color.parseColor("#B3000000")}
			));
			card.addView(bottomScrim);

			LinearLayout viewsBadge = new LinearLayout(this);
			viewsBadge.setOrientation(LinearLayout.HORIZONTAL);
			viewsBadge.setGravity(Gravity.CENTER_VERTICAL);
			FrameLayout.LayoutParams vbLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START);
			vbLp.leftMargin = (int) (6 * d);
			vbLp.bottomMargin = (int) (5 * d);
			viewsBadge.setLayoutParams(vbLp);

			ImageView ivPlay = new ImageView(this);
			ivPlay.setLayoutParams(new LinearLayout.LayoutParams((int) (12 * d), (int) (12 * d)));
			ivPlay.setImageResource(R.drawable.ic_play);
			ivPlay.setColorFilter(Color.WHITE, android.graphics.PorterDuff.Mode.SRC_IN);
			viewsBadge.addView(ivPlay);

			TextView tvViews = new TextView(this);
			tvViews.setText(String.valueOf(views));
			tvViews.setTextColor(Color.WHITE);
			tvViews.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
			tvViews.setTypeface(FontHelper.getBold(this));
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				tvViews.setFontFeatureSettings("tnum");
			}
			LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			tvLp.leftMargin = (int) (4 * d);
			tvViews.setLayoutParams(tvLp);
			viewsBadge.addView(tvViews);

			card.addView(viewsBadge);
			card.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					Intent vi = new Intent(ProfileActivity.this, FliixViewerActivity.class);
					vi.putExtra("post_json", new org.json.JSONObject(post).toString());
					startActivity(vi);
				}
			});
			currentRow.addView(card);
		}
	}

	private void renderDisukaiTab(float d) {
		if (!isOwnProfile && !targetShowDisukai) {
			LinearLayout lockBox = new LinearLayout(this);
			lockBox.setOrientation(LinearLayout.VERTICAL);
			lockBox.setGravity(Gravity.CENTER);
			lockBox.setPadding((int) (16 * d), (int) (42 * d), (int) (16 * d), (int) (42 * d));

			FrameLayout iconWrap = new FrameLayout(this);
			iconWrap.setLayoutParams(new LinearLayout.LayoutParams((int) (50 * d), (int) (50 * d)));
			GradientDrawable iBg = new GradientDrawable();
			iBg.setShape(GradientDrawable.OVAL);
			iBg.setColor(Color.parseColor("#12151E"));
			iBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1AFFFFFF"));
			iconWrap.setBackground(iBg);
			ImageView ivLock = new ImageView(this);
			ivLock.setLayoutParams(new FrameLayout.LayoutParams((int) (22 * d), (int) (22 * d), Gravity.CENTER));
			ivLock.setImageResource(R.drawable.ic_lock);
			ivLock.setColorFilter(Color.parseColor("#8E95A5"));
			iconWrap.addView(ivLock);
			lockBox.addView(iconWrap);

			TextView tvMsg = new TextView(this);
			tvMsg.setText("Pengguna ini menyembunyikan donghua yang disukai.");
			tvMsg.setTextColor(Color.parseColor("#8E95A5"));
			tvMsg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
			tvMsg.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvMsg.setGravity(Gravity.CENTER);
			LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			mLp.topMargin = (int) (12 * d);
			tvMsg.setLayoutParams(mLp);
			lockBox.addView(tvMsg);
			contentContainer.addView(lockBox);
			return;
		}
		if (!reactionLikesLoadedOnce) {
			contentContainer.removeAllViews();
			if (skeletonHelper != null) skeletonHelper.stop();
			skeletonHelper = new SkeletonPlaceholderHelper();
			contentContainer.addView(skeletonHelper.createGridSkeleton(this, 6));
			skeletonHelper.start();
			final float fd = d;
			FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("media_stats")
				.addListenerForSingleValueEvent(new ValueEventListener() {
					@Override
					public void onDataChange(@NonNull DataSnapshot snap) {
						if (isFinishing() || isDestroyed()) return;
						if (skeletonHelper != null) skeletonHelper.stop();
						reactionLikesLoadedOnce = true;
						cachedReactionLikes.clear();
						HashMap<String, HashMap<String, String>> metaMap = new HashMap<>();
						if (latestSnapshot != null) {
							String[] metaNodes = {"liked", "favorites", "history"};
							for (String node : metaNodes) {
								DataSnapshot ns = latestSnapshot.child(node);
								if (!ns.exists()) continue;
								for (DataSnapshot c : ns.getChildren()) {
									String s = strVal(c, "slug");
									if (s.isEmpty() && c.getKey() != null) s = c.getKey();
									String k = s.replaceAll("[.#$\\[\\]/]", "_");
									if (k.isEmpty() || metaMap.containsKey(k)) continue;
									String cov = strVal(c, "cover");
									if (cov.isEmpty()) cov = strVal(c, "poster");
									String ttl = strVal(c, "title");
									if (!cov.isEmpty() || !ttl.isEmpty()) {
										HashMap<String, String> mm = new HashMap<>();
										mm.put("slug", s);
										mm.put("cover", cov);
										mm.put("title", ttl);
										metaMap.put(k, mm);
									}
								}
							}
						}
						if (snap.exists() && !targetUserKey.isEmpty()) {
							for (DataSnapshot mChild : snap.getChildren()) {
								String slugKey = mChild.getKey();
								if (slugKey == null || slugKey.isEmpty()) continue;
								Object rObj = mChild.child("reactions").child(targetUserKey).getValue();
								String rVal = rObj != null ? rObj.toString().trim() : "";
								if ("like".equalsIgnoreCase(rVal)) {
									HashMap<String, String> mm = metaMap.get(slugKey);
									String msCover = strVal(mChild, "cover");
									String msTitle = strVal(mChild, "title");
									String msSlug = strVal(mChild, "slug");
									if (msCover.isEmpty() && mm != null && mm.get("cover") != null) msCover = mm.get("cover");
									if (msTitle.isEmpty() && mm != null && mm.get("title") != null) msTitle = mm.get("title");
									if (msSlug.isEmpty() && mm != null && mm.get("slug") != null) msSlug = mm.get("slug");
									if (msSlug.isEmpty()) msSlug = slugKey;
									if (msTitle.isEmpty()) msTitle = slugKey;
									HashMap<String, String> item = new HashMap<>();
									item.put("slug", msSlug);
									item.put("poster", msCover);
									item.put("title", msTitle);
									cachedReactionLikes.add(item);
								}
							}
						}
						if (activeTab == 2) {
							contentContainer.removeAllViews();
							renderDisukaiGrid(fd);
						}
					}

					@Override
					public void onCancelled(@NonNull DatabaseError error) {
						if (isFinishing() || isDestroyed()) return;
						if (skeletonHelper != null) skeletonHelper.stop();
						reactionLikesLoadedOnce = true;
						if (activeTab == 2) {
							contentContainer.removeAllViews();
							addEmptyState("Belum ada donghua yang disukai.", fd);
						}
					}
				});
			return;
		}
		renderDisukaiGrid(d);
	}

	private void renderDisukaiGrid(float d) {
		ArrayList<HashMap<String, String>> list = cachedReactionLikes;
		if (list.isEmpty()) {
			addEmptyState("Belum ada donghua yang disukai.", d);
			return;
		}
		GridLayout grid = new GridLayout(this);
		grid.setColumnCount(3);
		grid.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		int gap = (int) (10 * d);
		int screenW = getResources().getDisplayMetrics().widthPixels;
		int cardSize = Math.max(80, (screenW - (int) (32 * d) - (gap * 2)) / 3);
		for (int i = 0; i < list.size(); i++) {
			final HashMap<String, String> item = list.get(i);
			FrameLayout card = new FrameLayout(this);
			GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
			glp.width = cardSize;
			glp.height = cardSize;
			glp.rightMargin = (i % 3 != 2) ? gap : 0;
			glp.bottomMargin = gap;
			card.setLayoutParams(glp);
			GradientDrawable cBg = new GradientDrawable();
			cBg.setColor(Color.parseColor("#12151E"));
			cBg.setCornerRadius(16 * d);
			cBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
			card.setBackground(cBg);
			card.setClipToOutline(true);

			ImageView iv = new ImageView(this);
			iv.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
			String cov = item.get("poster");
			if (cov != null && !cov.isEmpty() && !isFinishing() && !isDestroyed()) {
				Glide.with(this).load(Uri.parse(cov)).placeholder(R.drawable.default_image).error(R.drawable.default_image).into(iv);
			} else {
				iv.setImageResource(R.drawable.default_image);
			}
			card.addView(iv);
			card.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					String slug = item.get("slug");
					if (slug != null && !slug.isEmpty()) {
						StreamExtractorHelper.prefetchForSlug(slug);
						Intent intent = new Intent(ProfileActivity.this, DetailActivity.class);
						intent.putExtra("slug", slug);
						startActivity(intent);
					}
				}
			});
			grid.addView(card);
		}
		contentContainer.addView(grid);
	}

	private void renderKoleksiTab(float d) {
		if (!isOwnProfile && !targetShowKoleksi) {
			LinearLayout lockBox = new LinearLayout(this);
			lockBox.setOrientation(LinearLayout.VERTICAL);
			lockBox.setGravity(Gravity.CENTER);
			lockBox.setPadding((int) (16 * d), (int) (42 * d), (int) (16 * d), (int) (42 * d));

			FrameLayout iconWrap = new FrameLayout(this);
			iconWrap.setLayoutParams(new LinearLayout.LayoutParams((int) (50 * d), (int) (50 * d)));
			GradientDrawable iBg = new GradientDrawable();
			iBg.setShape(GradientDrawable.OVAL);
			iBg.setColor(Color.parseColor("#12151E"));
			iBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1AFFFFFF"));
			iconWrap.setBackground(iBg);
			ImageView ivLock = new ImageView(this);
			ivLock.setLayoutParams(new FrameLayout.LayoutParams((int) (22 * d), (int) (22 * d), Gravity.CENTER));
			ivLock.setImageResource(R.drawable.ic_lock);
			ivLock.setColorFilter(Color.parseColor("#8E95A5"));
			iconWrap.addView(ivLock);
			lockBox.addView(iconWrap);

			TextView tvMsg = new TextView(this);
			tvMsg.setText("Pengguna ini menyembunyikan koleksi favoritnya.");
			tvMsg.setTextColor(Color.parseColor("#8E95A5"));
			tvMsg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
			tvMsg.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvMsg.setGravity(Gravity.CENTER);
			LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			mLp.topMargin = (int) (12 * d);
			tvMsg.setLayoutParams(mLp);
			lockBox.addView(tvMsg);
			contentContainer.addView(lockBox);
			return;
		}
		ArrayList<HashMap<String, String>> list = new ArrayList<>();
		DataSnapshot favSource = (latestFavoritesSnapshot != null && latestFavoritesSnapshot.exists())
			? latestFavoritesSnapshot
			: (latestSnapshot != null ? latestSnapshot.child("favorites") : null);
		if (favSource != null && favSource.exists()) {
			for (DataSnapshot child : favSource.getChildren()) {
				String title = strVal(child, "title");
				String poster = strVal(child, "poster");
				if (poster.isEmpty()) poster = strVal(child, "cover");
				String slug = strVal(child, "slug");
				if (slug.isEmpty()) slug = strVal(child, "mainPath");
				if (slug.isEmpty() && child.getKey() != null) slug = child.getKey();
				HashMap<String, String> item = new HashMap<>();
				item.put("title", title);
				item.put("poster", poster);
				item.put("slug", slug);
				list.add(item);
			}
		}
		if (list.isEmpty()) {
			addEmptyState("Belum ada item dalam koleksi.", d);
			return;
		}
		GridLayout grid = new GridLayout(this);
		grid.setColumnCount(3);
		grid.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		int gap = (int) (10 * d);
		int screenW = getResources().getDisplayMetrics().widthPixels;
		int cardSize = Math.max(80, (screenW - (int) (32 * d) - (gap * 2)) / 3);

		for (int i = 0; i < list.size(); i++) {
			final HashMap<String, String> item = list.get(i);
			FrameLayout card = new FrameLayout(this);
			GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
			glp.width = cardSize;
			glp.height = cardSize;
			glp.rightMargin = (i % 3 != 2) ? gap : 0;
			glp.bottomMargin = gap;
			card.setLayoutParams(glp);
			GradientDrawable cBg = new GradientDrawable();
			cBg.setColor(Color.parseColor("#12151E"));
			cBg.setCornerRadius(16 * d);
			cBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
			card.setBackground(cBg);
			card.setClipToOutline(true);

			ImageView iv = new ImageView(this);
			iv.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
			String cov = item.get("poster");
			if (cov != null && !cov.isEmpty() && !isFinishing() && !isDestroyed()) {
				Glide.with(this).load(Uri.parse(cov)).placeholder(R.drawable.default_image).error(R.drawable.default_image).into(iv);
			} else {
				iv.setImageResource(R.drawable.default_image);
			}
			card.addView(iv);
			card.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					String slug = item.get("slug");
					if (slug != null && !slug.isEmpty()) {
						StreamExtractorHelper.prefetchForSlug(slug);
						Intent intent = new Intent(ProfileActivity.this, DetailActivity.class);
						intent.putExtra("slug", slug);
						startActivity(intent);
					}
				}
			});
			grid.addView(card);
		}
		contentContainer.addView(grid);
	}

	private void renderRiwayatTab(float d) {
		if (!isOwnProfile && !targetShowRiwayat) {
			LinearLayout lockBox = new LinearLayout(this);
			lockBox.setOrientation(LinearLayout.VERTICAL);
			lockBox.setGravity(Gravity.CENTER);
			lockBox.setPadding((int) (16 * d), (int) (42 * d), (int) (16 * d), (int) (42 * d));

			FrameLayout iconWrap = new FrameLayout(this);
			iconWrap.setLayoutParams(new LinearLayout.LayoutParams((int) (50 * d), (int) (50 * d)));
			GradientDrawable iBg = new GradientDrawable();
			iBg.setShape(GradientDrawable.OVAL);
			iBg.setColor(Color.parseColor("#12151E"));
			iBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1AFFFFFF"));
			iconWrap.setBackground(iBg);
			ImageView ivLock = new ImageView(this);
			ivLock.setLayoutParams(new FrameLayout.LayoutParams((int) (22 * d), (int) (22 * d), Gravity.CENTER));
			ivLock.setImageResource(R.drawable.ic_lock);
			ivLock.setColorFilter(Color.parseColor("#8E95A5"));
			iconWrap.addView(ivLock);
			lockBox.addView(iconWrap);

			TextView tvMsg = new TextView(this);
			tvMsg.setText("Hanya pengguna pemilik yang dapat mengakses riwayat tontonan ini.");
			tvMsg.setTextColor(Color.parseColor("#8E95A5"));
			tvMsg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
			tvMsg.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvMsg.setGravity(Gravity.CENTER);
			LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			mLp.topMargin = (int) (12 * d);
			tvMsg.setLayoutParams(mLp);
			lockBox.addView(tvMsg);

			contentContainer.addView(lockBox);
			return;
		}

		ArrayList<HashMap<String, Object>> historyList = new ArrayList<>();
		DataSnapshot histSource = (latestHistorySnapshot != null && latestHistorySnapshot.exists())
			? latestHistorySnapshot
			: (latestSnapshot != null ? latestSnapshot.child("history") : null);
		if (histSource != null && histSource.exists()) {
			for (DataSnapshot child : histSource.getChildren()) {
				HashMap<String, Object> item = new HashMap<>();
				item.put("title", strVal(child, "title"));
				String poster = strVal(child, "poster");
				if (poster.isEmpty()) poster = strVal(child, "cover");
				item.put("poster", poster);
				String ep = strVal(child, "episode");
				item.put("episode", ep.isEmpty() ? "Ep 1" : ep);
				String slug = strVal(child, "slug");
				if (slug.isEmpty()) slug = strVal(child, "mainPath");
				if (slug.isEmpty() && child.getKey() != null) slug = child.getKey();
				item.put("slug", slug);
				long ts = parseLongVal(child.child("timestamp").getValue());
				if (ts == 0L) ts = parseLongVal(child.child("updatedAt").getValue());
				item.put("ts", ts);
				historyList.add(item);
			}
		}
		Collections.sort(historyList, new Comparator<HashMap<String, Object>>() {
			@Override
			public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
				long ta = a.get("ts") instanceof Long ? (Long) a.get("ts") : 0L;
				long tb = b.get("ts") instanceof Long ? (Long) b.get("ts") : 0L;
				return Long.compare(tb, ta);
			}
		});
		if (historyList.isEmpty()) {
			addEmptyState("Belum ada riwayat tontonan.", d);
			return;
		}
		String lastDateHeader = "";
		int accent = ThemeAccentHelper.getPrimaryColor(this);
		java.text.SimpleDateFormat dayFmt = new java.text.SimpleDateFormat("dd MMM yyyy", new Locale("id", "ID"));
		dayFmt.setTimeZone(java.util.TimeZone.getTimeZone("Asia/Jakarta"));

		for (final HashMap<String, Object> item : historyList) {
			long ts = item.get("ts") instanceof Long ? (Long) item.get("ts") : 0L;
			String dateHeader = ts > 0L ? dayFmt.format(new java.util.Date(ts)).toUpperCase(Locale.US) : "RIWAYAT";
			if (!dateHeader.equals(lastDateHeader)) {
				lastDateHeader = dateHeader;
				LinearLayout hdr = new LinearLayout(this);
				hdr.setOrientation(LinearLayout.HORIZONTAL);
				hdr.setGravity(Gravity.CENTER_VERTICAL);
				LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				hLp.topMargin = historyList.indexOf(item) == 0 ? 0 : (int) (10 * d);
				hLp.bottomMargin = (int) (10 * d);
				hdr.setLayoutParams(hLp);

				View bar = new View(this);
				LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams((int) (3.5f * d), (int) (14 * d));
				bLp.rightMargin = (int) (8 * d);
				bar.setLayoutParams(bLp);
				GradientDrawable barBg = new GradientDrawable();
				barBg.setColor(accent);
				barBg.setCornerRadius(99f);
				bar.setBackground(barBg);
				hdr.addView(bar);

				TextView tvDate = new TextView(this);
				tvDate.setText(dateHeader);
				tvDate.setTextColor(Color.WHITE);
				tvDate.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
				tvDate.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
				hdr.addView(tvDate);
				contentContainer.addView(hdr);
			}

			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			row.setPadding((int) (8 * d), (int) (8 * d), (int) (12 * d), (int) (8 * d));
			LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			rLp.bottomMargin = (int) (10 * d);
			row.setLayoutParams(rLp);
			GradientDrawable rBg = new GradientDrawable();
			rBg.setColor(Color.parseColor("#13161F"));
			rBg.setCornerRadius(14 * d);
			rBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
			row.setBackground(rBg);

			FrameLayout thumbBox = new FrameLayout(this);
			LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams((int) (58 * d), (int) (78 * d));
			tLp.rightMargin = (int) (12 * d);
			thumbBox.setLayoutParams(tLp);
			GradientDrawable tBg = new GradientDrawable();
			tBg.setColor(Color.parseColor("#090D16"));
			tBg.setCornerRadius(10 * d);
			thumbBox.setBackground(tBg);
			thumbBox.setClipToOutline(true);

			ImageView ivThumb = new ImageView(this);
			ivThumb.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			ivThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
			String cov = String.valueOf(item.get("poster"));
			if (!cov.isEmpty() && !isFinishing() && !isDestroyed()) {
				Glide.with(this).load(Uri.parse(cov)).placeholder(R.drawable.default_image).error(R.drawable.default_image).into(ivThumb);
			} else {
				ivThumb.setImageResource(R.drawable.default_image);
			}
			thumbBox.addView(ivThumb);
			row.addView(thumbBox);

			LinearLayout col = new LinearLayout(this);
			col.setOrientation(LinearLayout.VERTICAL);
			col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			TextView tvT = new TextView(this);
			tvT.setText(String.valueOf(item.get("title")));
			tvT.setTextColor(Color.WHITE);
			tvT.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
			tvT.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			tvT.setMaxLines(2);
			tvT.setEllipsize(TextUtils.TruncateAt.END);
			col.addView(tvT);

			TextView tvTime = new TextView(this);
			tvTime.setText("Terakhir ditonton · " + formatTimeAgo(ts));
			tvTime.setTextColor(Color.parseColor("#94A3B8"));
			tvTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			tvTime.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
			LinearLayout.LayoutParams tmLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			tmLp.topMargin = (int) (3 * d);
			tvTime.setLayoutParams(tmLp);
			col.addView(tvTime);
			row.addView(col);

			row.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					String slug = String.valueOf(item.get("slug"));
					if (!slug.isEmpty()) {
						StreamExtractorHelper.prefetchForSlug(slug);
						Intent intent = new Intent(ProfileActivity.this, DetailActivity.class);
						intent.putExtra("slug", slug);
						startActivity(intent);
					}
				}
			});
			contentContainer.addView(row);
		}
	}

	private void addEmptyState(String msg, float d) {
		TextView tv = new TextView(this);
		tv.setText(msg);
		tv.setTextColor(Color.parseColor("#8E95A5"));
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tv.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tv.setGravity(Gravity.CENTER);
		tv.setPadding(0, (int) (36 * d), 0, (int) (36 * d));
		contentContainer.addView(tv);
	}

	private String formatTimeAgo(long ts) {
		if (ts <= 0L) return "Baru saja";
		long sec = Math.max(0L, (System.currentTimeMillis() - ts) / 1000L);
		if (sec < 60L) return "Baru saja";
		long min = sec / 60L;
		if (min < 60L) return min + "m lalu";
		long hrs = min / 60L;
		if (hrs < 24L) return hrs + "j lalu";
		long days = hrs / 24L;
		if (days < 30L) return days + "h lalu";
		return new SimpleDateFormat("dd MMM", new Locale("id", "ID")).format(new Date(ts));
	}

	private String strVal(DataSnapshot s, String key) {
		Object o = s.child(key).getValue();
		return o != null ? String.valueOf(o).trim() : "";
	}

	private long parseLongVal(Object o) {
		if (o instanceof Number) return ((Number) o).longValue();
		try {
			return o != null ? Long.parseLong(String.valueOf(o).trim()) : 0L;
		} catch (Exception ignored) {
			return 0L;
		}
	}

	public static void open(Context ctx, String targetUserKey, String fallbackName, String fallbackPhoto, String fallbackTag) {
		if (ctx == null || targetUserKey == null || targetUserKey.trim().isEmpty()) return;
		Intent i = new Intent(ctx, ProfileActivity.class);
		i.putExtra("target_user_key", targetUserKey.trim());
		if (fallbackName != null) i.putExtra("fallback_name", fallbackName);
		if (fallbackPhoto != null) i.putExtra("fallback_photo", fallbackPhoto);
		if (fallbackTag != null) i.putExtra("fallback_tag", fallbackTag);
		ctx.startActivity(i);
	}

	@Override
	protected void onDestroy() {
		if (skeletonHelper != null) skeletonHelper.stop();
		if (targetUserRef != null && targetUserListener != null) {
			targetUserRef.removeEventListener(targetUserListener);
		}
		super.onDestroy();
	}
}
