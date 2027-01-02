package com.dongflix;

import android.Manifest;
import android.animation.*;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.*;
import android.os.*;
import android.text.*;
import android.text.style.ForegroundColorSpan;
import android.util.*;
import android.view.*;
import android.view.animation.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import androidx.annotation.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.*;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import eightbitlab.com.blurview.BlurView;
import java.io.*;
import java.util.*;

public class MainActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
	private static final String CATALOG_URL = "https://dongflix-api1.zahrulmo01.workers.dev/";
	private static final int REQ_EDIT_PROFILE = 405;
	private static final int REQ_DONGHUA_SEARCH = 406;
	private String currentUserKey = "";
	private String currentUserEmail = "";
	private String currentDisplayName = "R Z";
	private String currentUsername = "rulsz";
	private String currentBio = "";
	private String currentPhotoUrl = "";
	private String currentFrameUrl = "";
	private String currentUserRole = "Member";
	private boolean currentUserIsDonatur = false;
	private String currentUserNameColor = "";
	private String currentUserNameFont = "";
	private boolean currentUserIsModerator = false;
	private long currentUserExp = 0L;
	private long currentTodayExp = 0L;
	private String currentTodayExpDate = "";
	private final Set<String> checkedInDates = new HashSet<>();
	private int currentWeekStreakCount = 0;
	private TextView tvCheckinReward;
	private FireProgressBarView levelFireProgressBar;
	private boolean isClaimingCheckin = false;
	private ArrayList<HashMap<String, Object>> listMap = new ArrayList<>();
	private ArrayList<HashMap<String, Object>> fullCatalogList = new ArrayList<>();
	private ArrayList<HashMap<String, Object>> historyList = new ArrayList<>();
	private ArrayList<HashMap<String, Object>> favoritesList = new ArrayList<>();
	private ArrayList<HashMap<String, Object>> downloadsList = new ArrayList<>();
	private final Map<String, Long> viewsTotalMap = new HashMap<>();
	private final Map<String, Long> viewsDailyMap = new HashMap<>();
	private final Map<String, Long> likesTotalMap = new HashMap<>();
	private static final Map<String, Long> sCachedViewsTotal = new HashMap<>();
	private static final Map<String, Long> sCachedViewsDaily = new HashMap<>();
	private static final Map<String, Long> sCachedLikes = new HashMap<>();
	private static boolean sPopularityCacheLoaded = false;
	private static String sPopularityCacheDate = "";
	private DatabaseReference viewsTotalRef;
	private DatabaseReference viewsDailyTodayRef;
	private DatabaseReference mediaStatsRef;
	private DatabaseReference userProfileRef;
	private ValueEventListener viewsTotalListener;
	private ValueEventListener viewsDailyListener;
	private ValueEventListener mediaStatsListener;
	private ValueEventListener userProfileListener;
	private RequestNetwork dongflix_req;
	private RequestNetwork.RequestListener _dongflix_req_request_listener;
	private GridView gridview1;
	private RecyclerView recyclerPopular, recyclerPopularDongflix, recyclerRomanceDonghua, recyclerSearchList;
	private RecyclerView recyclerCultivationDonghua, recyclerCompletedDonghua, recyclerComedyDonghua, recyclerMysteryDonghua, recyclerMovieDonghua;
	private TextView textHeroTitle, textHeroDesc, textHeroEpsBadge, textHeroStatusBadge, textSeeAll, btnClearSearch, textSearchSectionLabel;
	private TextView textPopularDongflixSeeAll, textRomanceSeeAll;
	private TextView textCultivationSeeAll, textCompletedSeeAll, textComedySeeAll, textMysterySeeAll, textMovieSeeAll;
	private ImageView imgHeroBanner, imgHeroBgBlur, imgPlayIcon, imgHeroFavorite, imgTopNotif, imgTopChat, imgHeaderSearch, imgUserAvatar;
	private LinearLayout btnHeroPlay, indicatorCapsule, searchBarContainer;
	private FrameLayout btnHeroFavorite, btnTopNotif, btnTopChat, btnHeaderSearch, topActionPill, heroCardStage;
	private static final boolean STORY_FEATURE_ENABLED = false;
	private Runnable activePreviewReleaseCallback;
	private static final int REQ_FEED_STORY_IMAGE = 8201;
	private static final int REQ_FEED_STORY_VIDEO = 8202;
	private static final int REQ_FEED_POST_IMAGE = 8203;
	private static final int REQ_FLIIX_UPLOAD = 8210;
	private static final int REQ_FEED_POST_VIDEO = 8204;
	private LinearLayout layoutFeed;
	private RecyclerView recyclerFeedList;
	private RecyclerView recyclerFeedStories;
	private final ArrayList<HashMap<String, Object>> feedStoriesList = new ArrayList<>();
	private final ArrayList<HashMap<String, Object>> feedPostsList = new ArrayList<>();
	private final ArrayList<ArrayList<HashMap<String, Object>>> latestAllStoryGroups = new ArrayList<>();
	private boolean latestHasMyStories = false;
	private boolean isFeedVideoMuted = true;
	private final ArrayList<android.media.MediaPlayer> activeFeedVideoPlayers = new ArrayList<>();
	private final ArrayList<com.google.android.exoplayer2.ExoPlayer> activeFeedExoPlayers = new ArrayList<>();
	private final HashMap<Integer, com.google.android.exoplayer2.ExoPlayer> feedPlayersByPos = new HashMap<>();
	private final java.util.LinkedHashMap<String, com.google.android.exoplayer2.ExoPlayer> feedExoCache =
		new java.util.LinkedHashMap<String, com.google.android.exoplayer2.ExoPlayer>(16, 0.75f, true) {
			@Override
			protected boolean removeEldestEntry(Map.Entry<String, com.google.android.exoplayer2.ExoPlayer> eldest) {
				if (size() > 10) {
					com.google.android.exoplayer2.ExoPlayer old = eldest.getValue();
					if (old != null) {
						activeFeedExoPlayers.remove(old);
						feedPlayerListeners.remove(old);
						try { old.release(); } catch (Exception ignored) {}
					}
					return true;
				}
				return false;
			}
		};
	private final HashMap<com.google.android.exoplayer2.ExoPlayer, com.google.android.exoplayer2.Player.Listener> feedPlayerListeners = new HashMap<>();
	private final java.util.HashSet<String> countedViewPostIds = new java.util.HashSet<>();
	private int currentFeedSnapPos = 0;
	private int lastPlayedFeedPos = -1;
	private final HashMap<Integer, com.google.android.exoplayer2.ExoPlayer> feedSoundPlayersByPos = new HashMap<>();
	private final ArrayList<com.google.android.exoplayer2.ExoPlayer> activeSoundExoPlayers = new ArrayList<>();
	private String pendingUploadSoundUrl = "";
	private String pendingUploadSoundTitle = "";
	private String pendingUploadSoundAvatar = "";
	private boolean isFeedPostsLoading = false;
	private final ArrayList<ImageView> activeFeedSpeakerIcons = new ArrayList<>();
	private ImageView ivFeedLogoHeader;
	private FrameLayout feedLogoRingWrap;
	private boolean isFeedStoriesExpanded = true;
	private final Handler feedSeekHandler = new Handler(Looper.getMainLooper());
	private final ArrayList<Uri> pendingPostImageUris = new ArrayList<>();
	private final HashMap<String, String[]> firebaseUserProfileCache = new HashMap<>();
	private final java.util.HashSet<String> firebaseUserProfilePending = new java.util.HashSet<>();
	private Uri pendingStoryMediaUri;
	private String pendingStoryMediaType = "";
	private TextView tvPendingStoryMediaStatus;
	private Runnable onStoryMediaPickedCallback;
	private Uri pendingPostMediaUri;
	private String pendingPostMediaType = "";
	private Runnable onPostMediaPickedCallback;
	private long pendingStoryMediaDurationMs = 0L;
	private long pendingStoryMediaSizeBytes = 0L;
	private String activeFeedFilter = "Semua";
	private View topActionPillBlurBg, heroContainer, heroSliderCard, heroCardScrim;
	private View dot0, dot1, dot2, dot3, dot4;
	private EditText inputSearch;
	private final Handler heroSliderHandler = new Handler(Looper.getMainLooper());
	private Runnable heroSliderRunnable;
	private int heroCurrentIndex = 0;
	private int heroAdapterPosition = -1;
	private float heroSwipeStartX = 0f;
	private LinearLayout heroLeaderboardCard;
	private NewYearFireworksView fireworksView;
	private NewYearYearSwitchView newYearYearView;
	private RecyclerView heroLbRecyclerView;
	private LiveLeaderboardDotsView heroLbDotsView;
	private LiveLeaderboardDotsView heroDotsView;
	private int lastZoomedHeroAdapterPos = -1;
	private final Handler heroLbAutoHandler = new Handler(Looper.getMainLooper());
	private Runnable heroLbAutoRunnable;
	private int heroLbSlideIndex = 0;
	private RecyclerView recyclerHeroSlider;
	private PagerSnapHelper heroSnapHelper;
	private HeroSliderAdapter heroSliderAdapter;
	private String heroLbMetric = "EXP";
	private final ArrayList<HeroLeaderEntry> heroLbEntries = new ArrayList<>();
	private static class HeroLeaderEntry {
		String key, name, photoUrl, frameUrl, nameColor;
		long exp, watchMs, donaturNominal;
		boolean isAdmin, isDonatur;
	}
	private float heroSwipeStartY = 0f;
	private boolean isSwipingHero = false;
	private boolean heroDidScroll = false;
	private boolean isHeroAnimating = false;
	private FrameLayout pullRefreshIndicator;
	private ProgressBar pullRefreshSpinner;
	private ImageView imgPullRefreshIcon;
	private boolean isRefreshingCatalog = false;
	private float pullStartX = 0f;
	private float pullStartY = 0f;
	private boolean isPullingFromTop = false;
	private LinearLayout layoutSectionContinue;
	private TextView textTitleContinue, textContinueSeeAll;
	private RecyclerView recyclerContinue;
	// Jelajahi UI
	private NestedScrollView jelajahiScrollView;
	private LinearLayout jelajahiContentContainer;
	private LinearLayout jelajahiGenreRowWrap;
	private RecyclerView recyclerJelajahiHero;
	private LinearLayout jelajahiHeroDots;
	private LinearLayout jelajahiLikedContainer;
	private RecyclerView rvJelajahiMaraton, rvJelajahiFilm, rvJelajahiSaved, rvJelajahiWatched;
	private LinearLayout jelajahiSkeletonView;
	private SkeletonPlaceholderHelper jelajahiSkeletonHelper;
	private final ArrayList<TextView> jelajahiModePills = new ArrayList<>();
	private final ArrayList<TextView> jelajahiChipViews = new ArrayList<>();
	private String activeJelajahiMode = "for_you";
	private String activeJelajahiFilter = "all";
	private final Handler jelajahiPagingHandler = new Handler(Looper.getMainLooper());
	// Chat Global Ticker
	private LinearLayout layoutChatTicker, chatTickerSlot;
	private ImageView imgChatTickerIcon, imgChatTickerAvatar, imgChatTickerArrow;
	private FrameLayout chatTickerAvatarWrap;
	private AvatarDecorationView chatTickerAvatarDecor;
	private View viewChatOnlineDot;
	private TextView tvChatTickerAuthor, tvChatTickerMsg;
	private final ArrayList<HashMap<String, String>> chatTickerMessages = new ArrayList<>();
	private final Handler chatTickerHandler = new Handler(Looper.getMainLooper());
	private Runnable chatTickerRunnable;
	private int chatTickerIndex = 0;
	private boolean isOfflineMode = false;
	// Pustaka UI
	private TextView tabPustakaRiwayat, tabPustakaDaftarku, tabPustakaUnduhan;
	private TextView tvPustakaTitle;
	private TextView textPustakaCountBadge;
	private LinearLayout pustakaHeaderRow;
	private LinearLayout pustakaPillsRow;
	private LinearLayout pustakaSearchBar;
	private EditText inputPustakaSearch;
	private TextView tvPustakaSortLabel;
	private LinearLayout pustakaSelectionBar;
	private TextView tvPustakaSelectedCount;
	private boolean isPustakaSearchOpen = false;
	private boolean isPustakaSelectionMode = false;
	private final Set<String> selectedPustakaSlugs = new HashSet<>();
	private final ArrayList<HashMap<String, Object>> currentPustakaDisplayItems = new ArrayList<>();
	private String pustakaSearchQuery = "";
	private int pustakaSortMode = 0;
	private LinearLayout layoutPustakaEmptyState;
	private TextView textPustakaEmptyTitle, textPustakaEmptyDesc;
	private RecyclerView recyclerPustakaList;
	private int activePustakaTab = 1;
	// Akun UI
	private AvatarDecorationView accountPageDecorView;
	private ScrollView accountScrollView;
	private ShimmerTextView tvAccountName;
	private TextView tvAccountHandle, tvAccountBio;
	private TextView tvStatWatchTime, tvStatSavedCount, tvStatExpCount;
	private TextView tvAccountLevelTitle, tvAccountExpProgressLabel, tvAccountExpPercent;
	private TextView tvAccountLevelNum, tvAccountRoleBadge, tvCheckinStreak, tvCheckinStatus, tvCheckinClaimLabel;
	private ShimmerIconView ivAccountVerified, ivAccountModerator, ivAccountCrown, ivAccountLevelCrown;
	private LinearLayout btnCheckinClaim;
	private ImageView ivCheckinClaimIcon;
	private CircularRingView levelRingView, checkinRingView;
	private final ImageView[] checkinDayIcons = new ImageView[7];
	private final FrameLayout[] checkinDayCircles = new FrameLayout[7];
	private View viewAccountExpTrack, viewAccountExpFill;
	// Navbar & Search terintegrasi
	private FrameLayout navbarExpanded, btnCompactHome, miniPlayerInlineSlot, btnCircleSearch;
	private LinearLayout tabBeranda, tabJelajahi, tabPustaka, tabSearchInline, tabAkun;
	private ImageView imgHome, imgJelajahi, imgFavorite, imgProfile, imgSearch;
	private TextView txtHome, txtJelajahi, txtFavorite, txtProfile, txtSearch;
	private View liquidDragPill;
	private int activeNavTabIndex = 0;
	private boolean isNavbarCompact = false;
	private boolean isDraggingNavbarPill = false;
	private float navDownRawX = 0f;
	private float navInitialPillTx = 0f;
	private ValueAnimator mainShimmerAnimator;
	private float mainShimmerPhase = 0f;
	private boolean isMainLoading = true;
	private boolean isDownloadReceiverRegistered = false;
	private SharedPreferences favPrefs;
	private HashMap<String, Object> currentHeroItem;
	private Typeface outfitFont;
	private final BroadcastReceiver downloadProgressReceiver = new BroadcastReceiver() {
		@Override
		public void onReceive(Context context, Intent intent) {
			loadLocalDownloads();
			if (activeNavTabIndex == 2 && activePustakaTab == 2) {
				renderActivePustakaTab();
			}
		}
	};

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		isOfflineMode = getIntent().getBooleanExtra("offline_mode", false);
		FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
		if (currentUser == null && !isOfflineMode) {
			Intent loginIntent = new Intent(this, LoginActivity.class);
			loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
			startActivity(loginIntent);
			finish();
			return;
		}
		setContentView(R.layout.activity_main);
		try {
			startService(new Intent(this, FeedCacheCleanupService.class));
		} catch (Throwable ignored) {}
		DongflixPlayerManager.getInstance().initWithApplication(getApplication());
		favPrefs = getSharedPreferences("dongflix_favorites", Context.MODE_PRIVATE);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
			&& checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
			requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 201);
		}
		registerDownloadReceiverSafely();
		initialize();
		setupChatGlobalTicker();
		setupContinueWatchingSection();
		setupPullToRefresh();
		setupJelajahiSection();
		setupPustakaSection();
		setupAccountSection();
		initializeLogic();
		loadLocalDownloads();
		if (isOfflineMode) {
			applyOfflineOnlyMode();
		} else if (!MaintenanceGuard.isMaintenance()) {
			loadLoggedInUserProfile(currentUser);
			loadUserHistoryAndFavoritesFromFirebase(currentUser);
			attachFirebasePopularityListeners();
			attachGlobalChatTickerListener();
			loadHeroLeaderboardData();
			if (STORY_FEATURE_ENABLED) loadFeedStories();
			loadFeedPosts();
			DongflixNotificationHelper.attachUnreadBadgeAndSystemPush(this, btnTopNotif);
			DongflixNotificationHelper.refreshPrivateChatUnreadBadge(this, btnTopChat);
			UpdateCheckerDialog.checkForUpdate(this);
		} else {
			MaintenanceGuard.markBlockedOnCreate(this);
		}
		handleExternalFeedIntent(getIntent());
	}

	private boolean hasShownNotifPermDialog = false;

	private void scheduleNotifPermissionDialog() {
		if (hasShownNotifPermDialog || isOfflineMode) return;
		boolean enabled = androidx.core.app.NotificationManagerCompat.from(this).areNotificationsEnabled();
		if (enabled) return;
		hasShownNotifPermDialog = true;

		new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
			@Override public void run() {
				if (isFinishing() || isDestroyed()) return;
				showNotifPermissionBottomSheet();
			}
		}, 900L);
	}

	private void showNotifPermissionBottomSheet() {
		final float d = getResources().getDisplayMetrics().density;
		final int accent = ThemeAccentHelper.getPrimaryColor(this);
		final com.google.android.material.bottomsheet.BottomSheetDialog dlg = new com.google.android.material.bottomsheet.BottomSheetDialog(this);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (20 * d), (int) (12 * d), (int) (20 * d), (int) (24 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#131722"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		View handle = new View(this);
		GradientDrawable hBg = new GradientDrawable();
		hBg.setColor(Color.parseColor("#33FFFFFF"));
		hBg.setCornerRadius(999f);
		handle.setBackground(hBg);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (36 * d), (int) (4 * d));
		hLp.gravity = Gravity.CENTER_HORIZONTAL;
		hLp.bottomMargin = (int) (16 * d);
		handle.setLayoutParams(hLp);
		root.addView(handle);

		LinearLayout titleRow = new LinearLayout(this);
		titleRow.setOrientation(LinearLayout.HORIZONTAL);
		titleRow.setGravity(Gravity.CENTER_VERTICAL);

		ImageView ivBell = new ImageView(this);
		int bRes = resolveNotificationDrawableRes();
		ivBell.setImageResource(bRes);
		ivBell.setColorFilter(Color.parseColor("#FACC15"), PorterDuff.Mode.SRC_IN);
		LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams((int) (24 * d), (int) (24 * d));
		bLp.rightMargin = (int) (10 * d);
		ivBell.setLayoutParams(bLp);
		titleRow.addView(ivBell);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Aktifkan notifikasi?");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		titleRow.addView(tvTitle);
		root.addView(titleRow);

		TextView tvSub = new TextView(this);
		tvSub.setText("Kamu belum mengizinkan notifikasi. Aktifkan biar nggak ketinggalan update episode & balasan.");
		tvSub.setTextColor(Color.parseColor("#CBD5E1"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tvSub.setLineSpacing(2 * d, 1f);
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		sLp.topMargin = (int) (8 * d);
		sLp.bottomMargin = (int) (16 * d);
		tvSub.setLayoutParams(sLp);
		root.addView(tvSub);

		LinearLayout rowCard = new LinearLayout(this);
		rowCard.setOrientation(LinearLayout.HORIZONTAL);
		rowCard.setGravity(Gravity.CENTER_VERTICAL);
		rowCard.setPadding((int) (16 * d), (int) (14 * d), (int) (14 * d), (int) (14 * d));
		GradientDrawable rcBg = new GradientDrawable();
		rcBg.setColor(Color.parseColor("#1B2130"));
		rcBg.setCornerRadius(14 * d);
		rcBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1FFFFFFF"));
		rowCard.setBackground(rcBg);

		TextView tvRowLabel = new TextView(this);
		tvRowLabel.setText("Notifikasi push");
		tvRowLabel.setTextColor(Color.WHITE);
		tvRowLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvRowLabel.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		tvRowLabel.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		rowCard.addView(tvRowLabel);

		android.widget.Switch sw = new android.widget.Switch(this);
		sw.setChecked(false);
		sw.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				dlg.dismiss();
				openAppNotificationSettings();
			}
		});
		rowCard.addView(sw);
		LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		rLp.bottomMargin = (int) (16 * d);
		rowCard.setLayoutParams(rLp);
		root.addView(rowCard);

		TextView btnSettings = new TextView(this);
		btnSettings.setText("Buka Pengaturan");
		btnSettings.setTextColor(Color.WHITE);
		btnSettings.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		btnSettings.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		btnSettings.setGravity(Gravity.CENTER);
		btnSettings.setPadding(0, (int) (14 * d), 0, (int) (14 * d));
		GradientDrawable btnBg = new GradientDrawable();
		btnBg.setColor(accent);
		btnBg.setCornerRadius(14 * d);
		btnSettings.setBackground(btnBg);
		btnSettings.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				dlg.dismiss();
				openAppNotificationSettings();
			}
		});
		root.addView(btnSettings, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		dlg.setContentView(root);
		if (dlg.getWindow() != null) {
			dlg.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
		}
		dlg.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override public void onShow(DialogInterface d1) {
				View s = dlg.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (s != null) {
					s.setBackgroundColor(Color.TRANSPARENT);
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
						s.setBackgroundTintList(null);
						s.setElevation(0f);
					}
					if (s.getParent() instanceof View) {
						((View) s.getParent()).setBackgroundColor(Color.TRANSPARENT);
					}
				}
			}
		});
		dlg.show();
	}

	private void openAppNotificationSettings() {
		try {
			Intent i = new Intent();
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				i.setAction(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
				i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName());
			} else {
				i.setAction(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
				i.setData(Uri.fromParts("package", getPackageName(), null));
			}
			startActivity(i);
		} catch (Exception ignored) {}
	}

	private void bindPopularDongflixLandscape(RecyclerView rv, final ArrayList<HashMap<String, Object>> list) {
		if (rv == null || list == null) return;
		rv.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
		final float d = getResources().getDisplayMetrics().density;
		rv.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@NonNull @Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				FrameLayout card = new FrameLayout(parent.getContext());
				RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams((int) (228 * d), (int) (136 * d));
				lp.rightMargin = (int) (12 * d);
				card.setLayoutParams(lp);
				GradientDrawable bg = new GradientDrawable();
				bg.setColor(Color.parseColor("#161A24"));
				bg.setCornerRadius(16 * d);
				card.setBackground(bg);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) card.setClipToOutline(true);

				ImageView iv = new ImageView(parent.getContext());
				iv.setTag("img");
				iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
				card.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

				View scrim = new View(parent.getContext());
				scrim.setBackground(new GradientDrawable(
					GradientDrawable.Orientation.BOTTOM_TOP,
					new int[]{Color.parseColor("#E6000000"), Color.parseColor("#66000000"), Color.TRANSPARENT}
				));
				card.addView(scrim, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (88 * d), Gravity.BOTTOM));

				LinearLayout topRow = new LinearLayout(parent.getContext());
				topRow.setOrientation(LinearLayout.HORIZONTAL);
				topRow.setGravity(Gravity.CENTER_VERTICAL);
				FrameLayout.LayoutParams trLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START);
				trLp.leftMargin = (int) (10 * d);
				trLp.topMargin = (int) (10 * d);
				topRow.setLayoutParams(trLp);

				TextView tvBadge = new TextView(parent.getContext());
				tvBadge.setTag("badge");
				tvBadge.setText("Ongoing");
				tvBadge.setTextColor(Color.WHITE);
				tvBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
				tvBadge.setTypeface(FontHelper.getBold(parent.getContext()), Typeface.BOLD);
				tvBadge.setPadding((int) (10 * d), (int) (4 * d), (int) (10 * d), (int) (4 * d));
				GradientDrawable bBg = new GradientDrawable();
				bBg.setColor(Color.parseColor("#732563EB"));
				bBg.setCornerRadius(999f);
				tvBadge.setBackground(bBg);
				topRow.addView(tvBadge);

				TextView tvRank = new TextView(parent.getContext());
				tvRank.setTag("rank_badge");
				tvRank.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
				tvRank.setPadding((int) (8 * d), (int) (4 * d), (int) (8 * d), (int) (4 * d));
				LinearLayout.LayoutParams rkLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				rkLp.leftMargin = (int) (6 * d);
				tvRank.setLayoutParams(rkLp);
				tvRank.setMaxLines(1);
				topRow.addView(tvRank);

				card.addView(topRow);

				LinearLayout info = new LinearLayout(parent.getContext());
				info.setOrientation(LinearLayout.VERTICAL);
				info.setPadding((int) (12 * d), 0, (int) (12 * d), (int) (10 * d));
				FrameLayout.LayoutParams iLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
				info.setLayoutParams(iLp);

				TextView tvTitle = new TextView(parent.getContext());
				tvTitle.setTag("title");
				tvTitle.setTextColor(Color.WHITE);
				tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
				tvTitle.setTypeface(FontHelper.getBold(parent.getContext()), Typeface.BOLD);
				tvTitle.setMaxLines(1);
				tvTitle.setEllipsize(TextUtils.TruncateAt.END);
				info.addView(tvTitle);

				TextView tvMeta = new TextView(parent.getContext());
				tvMeta.setTag("meta");
				tvMeta.setTextColor(Color.parseColor("#CBD5E1"));
				tvMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
				tvMeta.setMaxLines(1);
				tvMeta.setEllipsize(TextUtils.TruncateAt.END);
				LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				mLp.topMargin = (int) (2 * d);
				info.addView(tvMeta, mLp);

				card.addView(info);
				return new RecyclerView.ViewHolder(card) {};
			}

			@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
				final HashMap<String, Object> item = list.get(pos);
				ImageView iv = holder.itemView.findViewWithTag("img");
				TextView tvTitle = holder.itemView.findViewWithTag("title");
				TextView tvMeta = holder.itemView.findViewWithTag("meta");
				TextView tvBadge = holder.itemView.findViewWithTag("badge");
				TextView tvRank = holder.itemView.findViewWithTag("rank_badge");

				String title = safeStr(item, "title", "");
				if (title.isEmpty()) title = safeStr(item, "name", "Donghua");
				tvTitle.setText(title);

				String status = safeStr(item, "status", "").trim();
				if (status.isEmpty() || "donghua".equalsIgnoreCase(status)) status = "Ongoing";
				tvBadge.setText(status);
				styleRankBadge(tvRank, pos + 1, d);

				String imgUrl = safeStr(item, "banner", "");
				if (imgUrl.isEmpty()) imgUrl = safeStr(item, "poster", "");
				if (imgUrl.isEmpty()) imgUrl = safeStr(item, "cover", "");
				if (imgUrl.isEmpty()) imgUrl = safeStr(item, "thumbnail", "");
				if (!imgUrl.isEmpty()) Glide.with(MainActivity.this).load(imgUrl).centerCrop().into(iv);

				String ep = safeStr(item, "episode", "");
				if (ep.isEmpty()) ep = safeStr(item, "latest_episode", "");
				String slug = safeStr(item, "slug", "");
				long views = 0L;
				if (!slug.isEmpty()) {
					String sk = slug.replaceAll("[.#$\\[\\]/]", "_");
					Long vObj = viewsTotalMap.get(sk);
					if (vObj != null) views = vObj;
				}
				String viewsTxt = views >= 1000000L
					? String.format(Locale.US, "%.1fjt", views / 1000000.0).replace(".", ",")
					: (views >= 1000L ? String.format(Locale.US, "%.1frb", views / 1000.0).replace(".", ",") : String.valueOf(views));
				String meta = (!ep.isEmpty() ? ("Eps " + ep.replaceAll("[^0-9]", "") + " • ") : "") + viewsTxt + " ditonton";
				tvMeta.setText(meta);

				final String fSlug = slug;
				holder.itemView.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						if (!fSlug.isEmpty()) openDetailBySlug(fSlug, item);
					}
				});
			}

			@Override public int getItemCount() { return list.size(); }
		});
	}

	private String pendingOpenFliixPostId = "";
	private String pendingOpenStoryEmail = "";
	private boolean hasShownDonatePromoDialog = false;

	private void scheduleDonatePosterPopup() {
		if (hasShownDonatePromoDialog || isOfflineMode) return;
		if (currentUserIsDonatur) {
			SharedPreferences sp = getSharedPreferences("dongflix_prefs", MODE_PRIVATE);
			if (sp.getBoolean("donate_poster_shown_donatur", false)) {
				hasShownDonatePromoDialog = true;
				scheduleNotifPermissionDialog();
				return;
			}
			sp.edit().putBoolean("donate_poster_shown_donatur", true).apply();
		}
		hasShownDonatePromoDialog = true;
		new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
			@Override
			public void run() {
				if (isFinishing() || isDestroyed() || isOfflineMode || MaintenanceGuard.isMaintenance()) {
					return;
				}
				showDonatePosterPopup();
			}
		}, 250L);
	}

	private void showDonatePosterPopup() {
		final float d = getResources().getDisplayMetrics().density;
		final android.app.Dialog dialog = new android.app.Dialog(this);
		dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
		dialog.setCancelable(true);
		dialog.setCanceledOnTouchOutside(true);

		androidx.cardview.widget.CardView card = new androidx.cardview.widget.CardView(this);
		card.setRadius(18 * d);
		card.setCardElevation(0f);
		card.setCardBackgroundColor(Color.TRANSPARENT);
		card.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		FrameLayout box = new FrameLayout(this);
		box.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		ImageView ivPoster = new ImageView(this);
		ivPoster.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		ivPoster.setAdjustViewBounds(true);
		ivPoster.setScaleType(ImageView.ScaleType.FIT_CENTER);
		ivPoster.setImageResource(R.drawable.poster_donasi_popup);
		ivPoster.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				dialog.dismiss();
				FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
				if (fu == null) {
					DongflixToast.show(MainActivity.this, "Silakan masuk akun terlebih dahulu untuk berdonasi");
					return;
				}
				String email = fu.getEmail() != null ? fu.getEmail() : currentUserEmail;
				String uKey = (currentUserKey != null && !currentUserKey.isEmpty())
					? currentUserKey
					: (!email.isEmpty() ? email.toLowerCase(Locale.US).trim().replace(".", ",") : fu.getUid());
				DonationActivity.open(MainActivity.this, uKey, currentDisplayName, email);
			}
		});
		box.addView(ivPoster);

		TextView btnClose = new TextView(this);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.WHITE);
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		btnClose.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		btnClose.setGravity(Gravity.CENTER);
		int closeSz = (int) (40 * d);
		FrameLayout.LayoutParams closeLp = new FrameLayout.LayoutParams(closeSz, closeSz, Gravity.TOP | Gravity.END);
		closeLp.topMargin = (int) (12 * d);
		closeLp.rightMargin = (int) (12 * d);
		btnClose.setLayoutParams(closeLp);
		GradientDrawable closeBg = new GradientDrawable();
		closeBg.setShape(GradientDrawable.OVAL);
		closeBg.setColor(Color.parseColor("#A60F172A"));
		btnClose.setBackground(closeBg);
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				dialog.dismiss();
			}
		});
		box.addView(btnClose);

		card.addView(box);
		dialog.setContentView(card);
		android.view.Window win = dialog.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
			win.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
			win.setDimAmount(0.65f);
			int screenW = getResources().getDisplayMetrics().widthPixels;
			win.setLayout(Math.min((int) (320 * d), screenW - (int) (48 * d)), ViewGroup.LayoutParams.WRAP_CONTENT);
		}
		card.setAlpha(0f);
		card.setScaleX(0.94f);
		card.setScaleY(0.94f);
		try {
			dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
				@Override public void onDismiss(DialogInterface d1) {
					scheduleNotifPermissionDialog();
				}
			});
			dialog.show();
			card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(200L)
				.setInterpolator(new DecelerateInterpolator()).start();
		} catch (Throwable ignored) {}
	}

	@Override
	protected void onNewIntent(Intent intent) {
		super.onNewIntent(intent);
		setIntent(intent);
		handleExternalFeedIntent(intent);
	}

	private void handleExternalFeedIntent(Intent intent) {
		if (intent == null) return;
		String deepLinkStr = intent.getStringExtra("deep_link_uri");
		if ((deepLinkStr == null || deepLinkStr.trim().isEmpty())
			&& intent.getData() != null
			&& "dongflix".equalsIgnoreCase(intent.getData().getScheme())) {
			deepLinkStr = intent.getData().toString();
		}
		if (deepLinkStr != null && !deepLinkStr.trim().isEmpty()) {
			intent.removeExtra("deep_link_uri");
			intent.setData(null);
			handleDongflixDeepLink(Uri.parse(deepLinkStr.trim()));
			return;
		}
		String fPostId = intent.getStringExtra("open_fliix_post_id");
		String sEmail = intent.getStringExtra("open_story_email");
		if (fPostId != null && !fPostId.trim().isEmpty()) {
			pendingOpenFliixPostId = fPostId.trim();
			intent.removeExtra("open_fliix_post_id");
			selectNavTabByIndex(4, false);
			tryJumpToPendingFliixPost();
		} else if (sEmail != null && !sEmail.trim().isEmpty()) {
			pendingOpenStoryEmail = sEmail.trim().toLowerCase(Locale.US);
			intent.removeExtra("open_story_email");
			selectNavTabByIndex(4, false);
			tryOpenPendingStoryEmail();
		}
	}

	private void handleDongflixDeepLink(Uri uri) {
		if (uri == null) return;
		String host = uri.getHost() != null ? uri.getHost().trim().toLowerCase(Locale.US) : "";
		java.util.List<String> segs = uri.getPathSegments();
		String route = host;
		String firstArg = (segs != null && !segs.isEmpty()) ? segs.get(0) : "";

		if (route.isEmpty() || "open".equals(route) || "app".equals(route)) {
			route = firstArg != null ? firstArg.trim().toLowerCase(Locale.US) : "";
			firstArg = (segs != null && segs.size() > 1) ? segs.get(1) : "";
		}

		if (route.isEmpty() || "home".equals(route) || "beranda".equals(route)) {
			selectNavTabByIndex(0, false);
		} else if ("jelajahi".equals(route) || "explore".equals(route)) {
			selectNavTabByIndex(1, false);
		} else if ("pustaka".equals(route) || "favorit".equals(route) || "favorite".equals(route)) {
			selectNavTabByIndex(2, false);
		} else if ("profil".equals(route) || "profile".equals(route) || "akun".equals(route)) {
			if (firstArg != null && !firstArg.trim().isEmpty()) {
				ProfileActivity.open(MainActivity.this, firstArg.trim(), "", "", "");
			} else {
				selectNavTabByIndex(3, false);
			}
		} else if ("fliix".equals(route) || "feed".equals(route)) {
			selectNavTabByIndex(4, false);
		} else if ("search".equals(route) || "cari".equals(route)) {
			selectNavTabByIndex(5, false);
		} else if ("watch".equals(route) || "share".equals(route) || "donghua".equals(route)) {
			String slug = uri.getQueryParameter("slug");
			if (slug == null || slug.trim().isEmpty()) slug = firstArg;
			if (slug != null && !slug.trim().isEmpty()) {
				String cleanSlug = slug.trim();
				StreamExtractorHelper.prefetchForSlug(cleanSlug);
				Intent watchIntent = new Intent(MainActivity.this, WatchActivity.class);
				watchIntent.putExtra("slug", cleanSlug);
				watchIntent.setData(uri);
				startActivity(watchIntent);
			} else {
				selectNavTabByIndex(0, false);
			}
		} else if ("katalog".equals(route) || "catalog".equals(route)) {
			String filter = uri.getQueryParameter("filter");
			if (filter == null || filter.trim().isEmpty()) filter = firstArg;
			Intent catIntent = new Intent(MainActivity.this, CatalogActivity.class);
			catIntent.putExtra("section_title", "Katalog Donghua");
			catIntent.putExtra("filter_type", (filter != null && !filter.trim().isEmpty()) ? filter.trim() : "all");
			startActivity(catIntent);
		} else if ("chat".equals(route) || "livechat".equals(route)) {
			startActivity(new Intent(MainActivity.this, ChatActivity.class));
		} else if ("donasi".equals(route) || "donation".equals(route)) {
			FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
			if (fu == null) {
				DongflixToast.show(MainActivity.this, "Silakan masuk akun terlebih dahulu untuk berdonasi");
				return;
			}
			String email = fu.getEmail() != null ? fu.getEmail() : currentUserEmail;
			String uKey = (currentUserKey != null && !currentUserKey.isEmpty())
				? currentUserKey
				: (!email.isEmpty() ? email.toLowerCase(Locale.US).trim().replace(".", ",") : fu.getUid());
			DonationActivity.open(MainActivity.this, uKey, currentDisplayName, email);
		} else {
			selectNavTabByIndex(0, false);
		}
	}

	private void tryJumpToPendingFliixPost() {
		if (pendingOpenFliixPostId.isEmpty() || feedPostsList.isEmpty()) return;
		for (int i = 0; i < feedPostsList.size(); i++) {
			if (pendingOpenFliixPostId.equals(safeStr(feedPostsList.get(i), "id", ""))) {
				pendingOpenFliixPostId = "";
				currentFeedSnapPos = i;
				if (recyclerFeedList != null) recyclerFeedList.scrollToPosition(i);
				playOnlyFeedReelAt(i);
				incrementPostViewOnce(i);
				return;
			}
		}
	}

	private void tryOpenPendingStoryEmail() {
		if (!STORY_FEATURE_ENABLED) return;
		if (pendingOpenStoryEmail.isEmpty() || latestAllStoryGroups.isEmpty()) return;
		int idx = findStoryGroupIndexForEmail(pendingOpenStoryEmail);
		if (idx >= 0) {
			pendingOpenStoryEmail = "";
			openConnectedStoryViewer(latestAllStoryGroups, idx, latestHasMyStories);
		}
	}

	private void applyOfflineOnlyMode() {
		activeNavTabIndex = 2;
		activePustakaTab = 2;
		View navWrap = findViewById(R.id.navbar_wrapper);
		if (navWrap != null) navWrap.setVisibility(View.GONE);
		if (tabPustakaRiwayat != null) tabPustakaRiwayat.setVisibility(View.GONE);
		if (tabPustakaDaftarku != null) tabPustakaDaftarku.setVisibility(View.GONE);
		updatePustakaTabVisual(2);
		selectNavTabByIndex(2, false);
		renderActivePustakaTab();
		DongflixToast.show(this, "Mode Offline: hanya menampilkan unduhan");
	}

	@Override
	protected void onPause() {
		super.onPause();
		pauseAllFeedReelsVideos();
		heroSliderHandler.removeCallbacksAndMessages(null);
		heroLbAutoHandler.removeCallbacksAndMessages(null);
		chatTickerHandler.removeCallbacksAndMessages(null);
		if (fireworksView != null) fireworksView.setRunning(false);
		if (newYearYearView != null) newYearYearView.setRunning(false);
	}

	@Override
	protected void onStop() {
		super.onStop();
		pauseAllFeedReelsVideos();
		heroSliderHandler.removeCallbacksAndMessages(null);
		heroLbAutoHandler.removeCallbacksAndMessages(null);
		chatTickerHandler.removeCallbacksAndMessages(null);
		if (fireworksView != null) fireworksView.setRunning(false);
		if (newYearYearView != null) newYearYearView.setRunning(false);
		if (activePreviewReleaseCallback != null) {
			try { activePreviewReleaseCallback.run(); } catch (Exception ignored) {}
		}
	}

	private void updateGreetingText() {
		TextView tv = findViewById(R.id.textview62);
		TextView tvName = findViewById(R.id.text_username);
		if (tv == null) return;
		if (NewYearFireworksView.isNewYearEventActive()) {
			tv.setText("Selamat Tahun Baru");
			tv.setTextColor(0xFFFDE68A);
			if (tvName != null) tvName.setVisibility(View.GONE);
			LinearLayout headerTextCol = findViewById(R.id.linear40);
			if (headerTextCol != null && newYearYearView == null) {
				newYearYearView = new NewYearYearSwitchView(this);
				LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT,
					ViewGroup.LayoutParams.WRAP_CONTENT
				);
				lp.topMargin = (int) (0.5f * getResources().getDisplayMetrics().density);
				int insertIdx = tvName != null ? headerTextCol.indexOfChild(tvName) + 1 : headerTextCol.getChildCount();
				if (insertIdx < 0 || insertIdx > headerTextCol.getChildCount()) insertIdx = headerTextCol.getChildCount();
				headerTextCol.addView(newYearYearView, insertIdx, lp);
			}
			if (newYearYearView != null) {
				boolean lite = ThemeAccentHelper.isLiteModeEnabled(this);
				newYearYearView.setLiteMode(lite);
				newYearYearView.setVisibility(View.VISIBLE);
				boolean shouldRun = !isFinishing()
					&& !isDestroyed()
					&& !isOfflineMode
					&& activeNavTabIndex == 0
					&& !lite;
				newYearYearView.setRunning(shouldRun);
			}
			return;
		}
		int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
		String greeting;
		if (hour >= 4 && hour < 11) greeting = "Selamat Pagi";
		else if (hour >= 11 && hour < 15) greeting = "Selamat Siang";
		else if (hour >= 15 && hour < 18) greeting = "Selamat Sore";
		else greeting = "Selamat Malam";
		tv.setText(greeting);
		tv.setTextColor(0xFF94A3B8);
		if (newYearYearView != null) {
			newYearYearView.setRunning(false);
			newYearYearView.setVisibility(View.GONE);
		}
		if (tvName != null) {
			tvName.setVisibility(View.VISIBLE);
		}
	}

	@Override
	protected void onResume() {
		super.onResume();
		updateGreetingText();
		updateFireworksState();
		View recapCardResume = findViewById(R.id.layout_yearly_recap_card);
		if (recapCardResume != null) {
			recapCardResume.setVisibility(NewYearFireworksView.isRecapBannerHidden() ? View.GONE : View.VISIBLE);
		}
		if (!isOfflineMode && activeNavTabIndex == 0) {
			if (heroSliderRunnable != null) {
				heroSliderHandler.removeCallbacks(heroSliderRunnable);
				heroSliderHandler.postDelayed(heroSliderRunnable, 4000);
			}
			if (heroLbAutoRunnable != null) {
				heroLbAutoHandler.removeCallbacks(heroLbAutoRunnable);
				heroLbAutoHandler.postDelayed(heroLbAutoRunnable, 4000L);
			}
			if (chatTickerRunnable != null) {
				chatTickerHandler.removeCallbacks(chatTickerRunnable);
				chatTickerHandler.postDelayed(chatTickerRunnable, 3500L);
			}
		}
		registerDownloadReceiverSafely();
		loadLocalDownloads();
		refreshAccountUi();
		if (!isOfflineMode && !MaintenanceGuard.isMaintenance()) {
			DongflixNotificationHelper.refreshPrivateChatUnreadBadge(this, btnTopChat);
		}
		setNavbarShrunkState(false);
		if (DongflixPlayerManager.getInstance().isMiniPlayerActive && DongflixPlayerManager.getInstance().sharedMediaPlayer != null) {
			if (activeNavTabIndex == 4) {
				resetNavbarToExpanded();
				DongflixPlayerManager.getInstance().setMiniPlayerTabHidden(this, true);
			} else {
				DongflixPlayerManager.getInstance().openMiniPlayerImmediately(this);
				if (isNavbarCompact) {
					if (navbarExpanded != null) navbarExpanded.setVisibility(View.GONE);
					if (miniPlayerInlineSlot != null) miniPlayerInlineSlot.setVisibility(View.INVISIBLE);
					if (btnCircleSearch != null) {
						btnCircleSearch.setAlpha(1f);
						btnCircleSearch.setTranslationY(0f);
						btnCircleSearch.setVisibility(View.VISIBLE);
					}
				} else {
					if (btnCircleSearch != null) btnCircleSearch.setVisibility(View.GONE);
					if (miniPlayerInlineSlot != null) miniPlayerInlineSlot.setVisibility(View.GONE);
					if (navbarExpanded != null) {
						navbarExpanded.animate().cancel();
						navbarExpanded.setScaleX(1f);
						navbarExpanded.setScaleY(1f);
						navbarExpanded.setAlpha(1f);
						navbarExpanded.setVisibility(View.VISIBLE);
					}
				}
				DongflixPlayerManager.getInstance().setCompactScrollMode(this, isNavbarCompact);
			}
		} else {
			resetNavbarToExpanded();
		}
		if (activeNavTabIndex == 2 && activePustakaTab == 2) {
			renderActivePustakaTab();
		}
		if (STORY_FEATURE_ENABLED && StoryUploadActivity.needsStoryRefresh) {
			StoryUploadActivity.needsStoryRefresh = false;
			loadFeedStories();
		}
		if (activeNavTabIndex == 4) {
			playOnlyFeedReelAt(currentFeedSnapPos);
		}
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (requestCode == REQ_FLIIX_UPLOAD && resultCode == RESULT_OK) {
			loadFeedPosts();
			return;
		}
		if (requestCode == REQ_DONGHUA_SEARCH && resultCode == RESULT_OK) {
			selectNavTabByIndex(0, false);
			return;
		}
		if (requestCode == REQ_EDIT_PROFILE && resultCode == RESULT_OK) {
			FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
			if (user != null) {
				loadLoggedInUserProfile(user);
			}
			refreshAccountUi();
		} else if ((requestCode == REQ_FEED_STORY_IMAGE || requestCode == REQ_FEED_STORY_VIDEO)
			&& resultCode == RESULT_OK && data != null && data.getData() != null) {
			Uri pickedUri = data.getData();
			long sizeBytes = 0L;
			try {
				android.content.res.AssetFileDescriptor afd = getContentResolver().openAssetFileDescriptor(pickedUri, "r");
				if (afd != null) {
					sizeBytes = afd.getLength();
					afd.close();
				}
			} catch (Exception ignored) {}

			if (requestCode == REQ_FEED_STORY_VIDEO) {
				long durMs = 0L;
				android.media.MediaMetadataRetriever mmr = new android.media.MediaMetadataRetriever();
				try {
					mmr.setDataSource(this, pickedUri);
					String dStr = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION);
					if (dStr != null) durMs = Long.parseLong(dStr);
				} catch (Exception ignored) {} finally {
					try { mmr.release(); } catch (Exception ignored) {}
				}
				if (durMs > 15999L) {
					DongflixToast.show(this, "Video story maksimal 15 detik!");
					return;
				}
				pendingStoryMediaDurationMs = durMs;
			} else {
				pendingStoryMediaDurationMs = 0L;
			}

			pendingStoryMediaUri = pickedUri;
			pendingStoryMediaSizeBytes = sizeBytes;
			pendingStoryMediaType = (requestCode == REQ_FEED_STORY_IMAGE) ? "image" : "video";
			if (onStoryMediaPickedCallback != null) {
				onStoryMediaPickedCallback.run();
			}
		} else if (requestCode == REQ_FEED_POST_IMAGE && resultCode == RESULT_OK && data != null) {
			pendingPostImageUris.clear();
			if (data.getClipData() != null) {
				android.content.ClipData clip = data.getClipData();
				int count = Math.min(5, clip.getItemCount());
				for (int i = 0; i < count; i++) {
					Uri u = clip.getItemAt(i).getUri();
					if (u != null) pendingPostImageUris.add(u);
				}
				if (clip.getItemCount() > 5) {
					DongflixToast.show(this, "Maksimal 5 foto yang dipilih");
				}
			} else if (data.getData() != null) {
				pendingPostImageUris.add(data.getData());
			}
			pendingPostMediaUri = pendingPostImageUris.isEmpty() ? null : pendingPostImageUris.get(0);
			pendingPostMediaType = "image";
			if (onPostMediaPickedCallback != null) {
				onPostMediaPickedCallback.run();
			}
		} else if (requestCode == REQ_FEED_POST_VIDEO
			&& resultCode == RESULT_OK && data != null && data.getData() != null) {
			Uri vidUri = data.getData();
			long durMs = VideoCompressor.getDurationMs(this, vidUri);
			if (durMs > 180999L) {
				DongflixToast.show(this, "Video maksimal 3 menit!");
				return;
			}
			pendingPostMediaUri = vidUri;
			pendingPostMediaType = "video";
			if (onPostMediaPickedCallback != null) {
				onPostMediaPickedCallback.run();
			}
		}
	}

	private void registerDownloadReceiverSafely() {
		if (isDownloadReceiverRegistered) return;
		try {
			ContextCompat.registerReceiver(
				this,
				downloadProgressReceiver,
				new IntentFilter(DongflixDownloadManager.ACTION_DOWNLOAD_PROGRESS),
				ContextCompat.RECEIVER_NOT_EXPORTED
			);
			isDownloadReceiverRegistered = true;
		} catch (Exception ignored) {}
	}

	private String safeStr(Map<String, Object> map, String key, String fallback) {
		if (map == null || key == null) return fallback;
		Object val = map.get(key);
		return val != null ? val.toString() : fallback;
	}

	private String normalizeCoverUrl(String raw) {
		if (raw == null) return "";
		String url = raw.trim().replace("i.ibb.co.com", "i.ibb.co");
		return url.startsWith("http://") ? url.replace("http://", "https://") : url;
	}

	private String cleanText(String input) {
		if (input == null) return "";
		return input
			.replace("â€™", "'")
			.replace("â€œ", "\"")
			.replace("â€", "\"")
			.replace("â€“", "-")
			.replaceAll("\\[[^\\x20-\\x7E]+\\]", "")
			.replaceAll("[^\\x20-\\x7E\\n]", "")
			.replaceAll("(?is)Anichin\\s+Situs\\s+Streaming\\s+Donghua\\s+dan\\s+Anime\\s+Subtitle\\s+Indonesia", "")
			.replaceAll("(?is)Anichin\\s+adalah\\s+salah\\s+satu\\s+situs\\s+streaming\\s+terbaik\\s+yang\\s+menyediakan\\s+berbagai\\s+serial\\s+donghua\\s*\\(animasi\\s+China\\)\\s*dengan\\s+subtitle\\s+Indonesia\\.?", "")
			.replaceAll("(?is)Support\\s+Kami\\s+dengan\\s+cara\\s+Klik\\s+anichin\\.co\\s+lalu\\s+masuk\\s+lagi,?\\s*Terima\\s*kasih\\.?", "")
			.replaceAll("\\n{3,}", "\n\n")
			.trim();
	}

	private Typeface getOutfitTypeface() {
		if (outfitFont != null) return outfitFont;
		outfitFont = FontHelper.getRegular(this);
		return outfitFont;
	}

	private boolean isCustomFontWeight(Typeface cur) {
		if (cur == null) return false;
		return cur.equals(FontHelper.getMedium(this))
			|| cur.equals(FontHelper.getSemiBold(this))
			|| cur.equals(FontHelper.getBold(this))
			|| cur.equals(FontHelper.getExtraBold(this));
	}

	private void applyOutfitFontsWithoutBold() {
		Typeface tf = getOutfitTypeface();
		View contentView = getWindow().getDecorView().findViewById(android.R.id.content);
		if (contentView == null) return;
		Queue<View> queue = new LinkedList<>();
		queue.add(contentView);
		while (!queue.isEmpty()) {
			View v = queue.poll();
			if (v instanceof TextView) {
				TextView tv = (TextView) v;
				if (tv == tvPustakaSelectedCount || "text_rank".equals(tv.getTag()) || "rank_badge".equals(tv.getTag())) {
					tv.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
					continue;
				}
				if (tv.getId() == R.id.tv_chat_ticker_author) {
					tv.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
					continue;
				}
				if (isSectionTitleId(tv.getId())) {
					tv.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
					continue;
				}
				if (tv == tvPustakaTitle) {
					tv.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
					continue;
				}
				// Permanently preserve any explicit Medium/SemiBold/Bold/ExtraBold font set elsewhere
				if (isCustomFontWeight(tv.getTypeface())) {
					continue;
				}
				tv.setTypeface(tf, Typeface.NORMAL);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
					tv.setLetterSpacing(-0.01f);
				}
			} else if (v instanceof ViewGroup) {
				ViewGroup vg = (ViewGroup) v;
				for (int i = 0; i < vg.getChildCount(); i++) queue.add(vg.getChildAt(i));
			}
		}
	}

	private boolean isSectionTitleId(int id) {
		return id == R.id.text_title_continue
			|| id == R.id.text_title_popular
			|| id == R.id.textview77
			|| id == R.id.text_title_popular_dongflix
			|| id == R.id.text_title_romance
			|| id == R.id.text_title_cultivation
			|| id == R.id.text_title_completed
			|| id == R.id.text_title_comedy
			|| id == R.id.text_title_mystery
			|| id == R.id.text_title_movie
			|| id == R.id.text_search_section_label
			|| id == R.id.tv_chat_ticker_label;
	}

	private void styleRankBadge(TextView tvRank, int rank, float d) {
		if (tvRank == null) return;
		tvRank.setVisibility(View.VISIBLE);
		tvRank.setText("#" + rank);
		tvRank.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			tvRank.setFontFeatureSettings("tnum");
		}
		GradientDrawable rkBg;
		if (rank == 1) {
			rkBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
				new int[]{Color.parseColor("#FDE047"), Color.parseColor("#F59E0B")});
			tvRank.setTextColor(Color.parseColor("#0B0C10"));
		} else if (rank == 2) {
			rkBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
				new int[]{Color.parseColor("#F8FAFC"), Color.parseColor("#94A3B8")});
			tvRank.setTextColor(Color.parseColor("#0B0C10"));
		} else if (rank == 3) {
			rkBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
				new int[]{Color.parseColor("#FDBA74"), Color.parseColor("#EA580C")});
			tvRank.setTextColor(Color.WHITE);
		} else {
			rkBg = new GradientDrawable();
			rkBg.setColor(Color.parseColor("#B30B0C10"));
			rkBg.setStroke(Math.max(1, Math.round(0.8f * d)), Color.parseColor("#33FFFFFF"));
			tvRank.setTextColor(Color.WHITE);
		}
		rkBg.setCornerRadius(100f);
		tvRank.setBackground(rkBg);
	}

	private int resolveNotificationDrawableRes() {
		int notifId = getResources().getIdentifier("ic_notifications", "drawable", getPackageName());
		if (notifId > 0) return notifId;
		int bellId = getResources().getIdentifier("ic_notification", "drawable", getPackageName());
		return bellId > 0 ? bellId : R.drawable.ic_search;
	}

	private int resolveMessageDrawableRes(int notifRes) {
		String[] candidates = {"ic_chat", "ic_message", "ic_forum", "ic_comment", "ic_mail", "ic_send"};
		for (String name : candidates) {
			int id = getResources().getIdentifier(name, "drawable", getPackageName());
			if (id > 0 && id != notifRes) return id;
		}
		return android.R.drawable.sym_action_chat;
	}

	private int resolveActionArrowDrawableRes() {
		String[] candidates = {"ic_chevron_right", "ic_arrow_forward", "ic_arrow_right", "ic_play1"};
		for (String name : candidates) {
			int id = getResources().getIdentifier(name, "drawable", getPackageName());
			if (id > 0) return id;
		}
		return 0;
	}

	private void attachRightIconToActionText(TextView tv) {
		if (tv == null) return;
		float d = getResources().getDisplayMetrics().density;
		tv.setTextColor(Color.parseColor("#94A3B8"));
		tv.setGravity(Gravity.CENTER_VERTICAL);
		tv.setCompoundDrawablePadding((int) (4 * d));
		int arrowRes = resolveActionArrowDrawableRes();
		if (arrowRes > 0) {
			Drawable icon = getResources().getDrawable(arrowRes);
			if (icon != null) {
				icon = icon.mutate();
				icon.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);
				int sz = (int) (13 * d);
				icon.setBounds(0, 0, sz, sz);
				tv.setCompoundDrawables(null, null, icon, null);
				return;
			}
		}
		String cur = tv.getText() != null ? tv.getText().toString().trim() : "";
		if (!cur.endsWith("›")) {
			tv.setText(cur + " ›");
		}
	}

	private void applyTwoToneSectionTitle(TextView tv) {
		if (tv == null || tv.getText() == null) return;
		applyTwoToneSectionTitle(tv, tv.getText().toString());
	}

	private void applyTwoToneSectionTitle(TextView tv, String rawTitle) {
		if (tv == null || rawTitle == null) return;
		tv.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
		String trimmed = rawTitle.trim();
		if (trimmed.isEmpty()) return;
		int firstSpace = trimmed.indexOf(' ');
		if (firstSpace <= 0 || firstSpace >= trimmed.length() - 1) {
			tv.setTextColor(Color.WHITE);
			tv.setText(trimmed);
			return;
		}
		SpannableString span = new SpannableString(trimmed);
		span.setSpan(new ForegroundColorSpan(Color.WHITE), 0, firstSpace, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
		span.setSpan(new ForegroundColorSpan(Color.parseColor("#94A3B8")), firstSpace, trimmed.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
		tv.setText(span);
	}

	private void applySectionTitleColors() {
		int[] sectionTitleIds = {
			R.id.text_title_continue,
			R.id.text_title_popular,
			R.id.textview77,
			R.id.text_title_popular_dongflix,
			R.id.text_title_romance,
			R.id.text_title_cultivation,
			R.id.text_title_completed,
			R.id.text_title_comedy,
			R.id.text_title_mystery,
			R.id.text_title_movie,
			R.id.text_search_section_label
		};
		for (int titleId : sectionTitleIds) {
			View v = findViewById(titleId);
			if (v instanceof TextView) {
				applyTwoToneSectionTitle((TextView) v);
			}
		}
	}

	private void applyHeaderActionIcons() {
		int notifRes = resolveNotificationDrawableRes();
		int chatRes = resolveMessageDrawableRes(notifRes);
		if (imgTopNotif != null) {
			imgTopNotif.setImageResource(notifRes);
			imgTopNotif.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		}
		if (imgTopChat != null) {
			imgTopChat.setImageResource(R.drawable.ic_home_dm);
			imgTopChat.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		}
		if (imgHeaderSearch != null) {
			imgHeaderSearch.setImageResource(R.drawable.ic_search);
			imgHeaderSearch.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		}
	}

	private String formatRemainingMinutesText(Map<String, Object> item) {
		long posMs = parseLongSafe(item.get("positionMs"));
		long durMs = parseLongSafe(item.get("durationMs"));
		if (durMs > 0L && posMs >= 0L) {
			long remMs = Math.max(0L, durMs - posMs);
			long remMin = Math.max(1L, (long) Math.ceil(remMs / 60000.0));
			if (remMs == 0L) return "Selesai";
			if (remMin >= 60L) {
				return (remMin / 60L) + "j " + (remMin % 60L) + "m lagi";
			}
			return remMin + " mnt lagi";
		}
		String remRaw = safeStr(item, "remainingText", "").trim();
		if (!remRaw.isEmpty()) return remRaw;
		return "Lanjutkan";
	}

	private int mapSlotToNavTab(int slot) {
		if (slot == 0) return 0; // Beranda
		if (slot == 1) return 1; // Jelajahi
		if (slot == 2) return 4; // Fliix
		if (slot == 3) return 2; // Pustaka (di sebelah kiri Akun)
		return 3; // Akun
	}

	private int mapNavTabToSlot(int tabIdx) {
		if (tabIdx == 0) return 0;
		if (tabIdx == 1) return 1;
		if (tabIdx == 4) return 2;
		if (tabIdx == 2) return 3;
		return 4;
	}

	@Override
	public boolean dispatchTouchEvent(MotionEvent ev) {
		if (navbarExpanded != null && navbarExpanded.getVisibility() == View.VISIBLE && liquidDragPill != null) {
			int[] loc = new int[2];
			navbarExpanded.getLocationOnScreen(loc);
			float rawX = ev.getRawX();
			float rawY = ev.getRawY();
			boolean insideNav = rawX >= loc[0] && rawX <= (loc[0] + navbarExpanded.getWidth())
				&& rawY >= loc[1] && rawY <= (loc[1] + navbarExpanded.getHeight());
			float d = getResources().getDisplayMetrics().density;
			int trackW = navbarExpanded.getWidth();
			float minTx = 0f;
			float maxTx = Math.max(0f, trackW - liquidDragPill.getWidth() - (12 * d));
			switch (ev.getActionMasked()) {
				case MotionEvent.ACTION_DOWN:
					if (insideNav) {
						navDownRawX = rawX;
						navInitialPillTx = liquidDragPill.getTranslationX();
						isDraggingNavbarPill = false;
						liquidDragPill.animate().scaleX(1.08f).scaleY(1.08f)
							.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
							.setDuration(140).start();
						return true;
					}
					break;
				case MotionEvent.ACTION_MOVE:
					if (navDownRawX > 0f) {
						float dx = rawX - navDownRawX;
						if (Math.abs(dx) > (6 * d)) {
							if (!isDraggingNavbarPill) {
								isDraggingNavbarPill = true;
								liquidDragPill.animate().scaleX(1.16f).scaleY(1.14f)
									.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
									.setDuration(180).start();
							}
						}
						if (isDraggingNavbarPill) {
							liquidDragPill.setTranslationX(Math.max(minTx, Math.min(maxTx, navInitialPillTx + dx)));
							return true;
						}
					}
					break;
				case MotionEvent.ACTION_UP:
				case MotionEvent.ACTION_CANCEL:
					if (navDownRawX > 0f) {
						liquidDragPill.animate().scaleX(1f).scaleY(1f)
							.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
							.setDuration(260).start();
						float slotW = Math.max(1f, (trackW - (10 * d)) / 5f);
						int targetSlot = isDraggingNavbarPill
							? Math.max(0, Math.min(4, Math.round(liquidDragPill.getTranslationX() / slotW)))
							: Math.max(0, Math.min(4, (int) ((rawX - loc[0]) / Math.max(1f, trackW / 5f))));
						navDownRawX = 0f;
						isDraggingNavbarPill = false;
						int mappedIdx = mapSlotToNavTab(targetSlot);
						if (mappedIdx == 4 && activeNavTabIndex == 4 && !isDraggingNavbarPill) {
							currentFeedSnapPos = 0;
							if (recyclerFeedList != null) recyclerFeedList.scrollToPosition(0);
							DongflixToast.show(this, "Memuat ulang Fliix...");
							loadFeedStories();
							loadFeedPosts();
							return true;
						}
						selectNavTabByIndex(mappedIdx, true);
						return true;
					}
					break;
			}
		}
		handlePullToRefreshTouch(ev);
		return super.dispatchTouchEvent(ev);
	}

	private View getActiveHeroCardView() {
		return heroSliderCard;
	}

	private void handleHeroSwipeTouch(MotionEvent event) {
		if (activeNavTabIndex != 0 || heroContainer == null || listMap == null || listMap.size() < 2 || isDraggingNavbarPill || navDownRawX > 0f) {
			isSwipingHero = false;
			return;
		}
		float d = getResources().getDisplayMetrics().density;
		float rawX = event.getRawX();
		float rawY = event.getRawY();
		final View activeCard = getActiveHeroCardView();
		switch (event.getActionMasked()) {
			case MotionEvent.ACTION_DOWN:
				heroDidScroll = false;
				int[] loc = new int[2];
				heroContainer.getLocationOnScreen(loc);
				boolean insideHero = rawX >= loc[0] && rawX <= (loc[0] + heroContainer.getWidth())
					&& rawY >= loc[1] && rawY <= (loc[1] + heroContainer.getHeight());
				if (insideHero && !isHeroAnimating) {
					heroSwipeStartX = rawX;
					heroSwipeStartY = rawY;
					isSwipingHero = true;
				} else {
					isSwipingHero = false;
				}
				break;
			case MotionEvent.ACTION_MOVE:
				if (isSwipingHero) {
					float deltaX = rawX - heroSwipeStartX;
					float dx = Math.abs(deltaX);
					float dy = Math.abs(rawY - heroSwipeStartY);
					if (!heroDidScroll && dx > (8 * d) && dx > (dy * 1.05f)) {
						heroDidScroll = true;
						if (heroSliderRunnable != null) {
							heroSliderHandler.removeCallbacks(heroSliderRunnable);
						}
						if (heroContainer.getParent() != null) {
							heroContainer.getParent().requestDisallowInterceptTouchEvent(true);
						}
						isPullingFromTop = false;
						if (pullRefreshIndicator != null && !isRefreshingCatalog) {
							pullRefreshIndicator.setTranslationY(0f);
							pullRefreshIndicator.setVisibility(View.GONE);
						}
					}
					if (heroDidScroll && activeCard != null) {
						activeCard.animate().cancel();
						activeCard.setTranslationX(deltaX);
						float screenW = Math.max(1f, getResources().getDisplayMetrics().widthPixels);
						float alphaVal = Math.max(0.65f, Math.min(1f, 1f - (Math.abs(deltaX) / screenW) * 0.35f));
						activeCard.setAlpha(alphaVal);
					}
				}
				break;
			case MotionEvent.ACTION_UP:
			case MotionEvent.ACTION_CANCEL:
				if (heroContainer.getParent() != null) {
					heroContainer.getParent().requestDisallowInterceptTouchEvent(false);
				}
				if (isSwipingHero && activeCard != null) {
					float deltaX = rawX - heroSwipeStartX;
					float dy = Math.abs(rawY - heroSwipeStartY);
					final int screenW = getResources().getDisplayMetrics().widthPixels;
					if (event.getActionMasked() == MotionEvent.ACTION_UP && heroDidScroll && Math.abs(deltaX) >= (44 * d) && Math.abs(deltaX) > dy) {
						final int step = deltaX < 0 ? 1 : -1;
						isHeroAnimating = true;
						float exitX = deltaX < 0 ? -screenW : screenW;
						activeCard.animate().translationX(exitX).alpha(0.5f).setDuration(150)
							.setInterpolator(new DecelerateInterpolator())
							.withEndAction(new Runnable() {
								@Override
								public void run() {
									activeCard.setTranslationX(0f);
									activeCard.setAlpha(1f);
									isHeroAnimating = false;
									showHeroSlide(heroCurrentIndex + step, true, step);
									if (heroSliderRunnable != null) {
										heroSliderHandler.removeCallbacks(heroSliderRunnable);
										heroSliderHandler.postDelayed(heroSliderRunnable, 4000);
									}
								}
							}).start();
					} else {
						activeCard.animate().translationX(0f).alpha(1f).setDuration(180)
							.setInterpolator(new DecelerateInterpolator()).start();
						if (heroSliderRunnable != null) {
							heroSliderHandler.removeCallbacks(heroSliderRunnable);
							heroSliderHandler.postDelayed(heroSliderRunnable, 4000);
						}
					}
				}
				isSwipingHero = false;
				break;
		}
	}

	private android.graphics.drawable.Drawable createInitialsAvatarDrawable(String displayName, int sizePx) {
		int s = Math.max(48, sizePx);
		android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(s, s, android.graphics.Bitmap.Config.ARGB_8888);
		android.graphics.Canvas c = new android.graphics.Canvas(bmp);
		android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
		p.setColor(Color.parseColor("#1D4ED8"));
		c.drawCircle(s / 2f, s / 2f, s / 2f, p);
		String src = (displayName != null && !displayName.trim().isEmpty())
			? displayName.trim()
			: ((currentUserEmail != null && !currentUserEmail.trim().isEmpty()) ? currentUserEmail.trim() : "D");
		String letter = src.substring(0, 1).toUpperCase(Locale.US);
		p.setColor(Color.WHITE);
		p.setTypeface(Typeface.DEFAULT_BOLD);
		p.setTextAlign(android.graphics.Paint.Align.CENTER);
		p.setTextSize(s * 0.46f);
		android.graphics.Paint.FontMetrics fm = p.getFontMetrics();
		float y = s / 2f - (fm.ascent + fm.descent) / 2f;
		c.drawText(letter, s / 2f, y, p);
		return new android.graphics.drawable.BitmapDrawable(getResources(), bmp);
	}

	private void applyCircularAvatar(ImageView target, String photoUrl) {
		if (target == null) return;
		float d = getResources().getDisplayMetrics().density;
		int sizePx = Math.max((int) (46 * d), target.getWidth() > 0 ? target.getWidth() : (int) (46 * d));
		if (photoUrl != null && !photoUrl.trim().isEmpty()) {
			String cleanUrl = photoUrl.trim();
			target.setPadding(0, 0, 0, 0);
			target.clearColorFilter();
			target.setBackground(null);
			target.setScaleType(ImageView.ScaleType.CENTER_CROP);
			if (cleanUrl.startsWith("data:image")) {
				try {
					String base64Part = cleanUrl.substring(cleanUrl.indexOf(",") + 1);
					byte[] decoded = android.util.Base64.decode(base64Part, android.util.Base64.DEFAULT);
					if (decoded != null && decoded.length > 0 && !isFinishing() && !isDestroyed()) {
						Glide.with(this).load(decoded).circleCrop()
							.placeholder(R.drawable.ic_profile).error(R.drawable.ic_profile).into(target);
						return;
					}
				} catch (Exception ignored) {}
			} else if (!isFinishing() && !isDestroyed()) {
				DongflixStickerPanelHelper.loadCircularAvatar(this, cleanUrl, target, R.drawable.ic_profile);
				return;
			}
		}
		target.setPadding(0, 0, 0, 0);
		target.clearColorFilter();
		target.setBackground(null);
		target.setScaleType(ImageView.ScaleType.CENTER_CROP);
		target.setAlpha(1f);
		target.setImageAlpha(255);
		target.setImageDrawable(createInitialsAvatarDrawable(currentDisplayName, sizePx));
	}

	private void syncNavbarProfileIcon() {
		if (imgProfile == null) return;
		imgProfile.setVisibility(View.VISIBLE);
		imgProfile.setAlpha(1f);
		imgProfile.setImageAlpha(255);
		float d = getResources().getDisplayMetrics().density;
		int iconPx = (int) (32 * d);
		ViewGroup.LayoutParams lp = imgProfile.getLayoutParams();
		if (lp != null && (lp.width != iconPx || lp.height != iconPx)) {
			lp.width = iconPx;
			lp.height = iconPx;
			imgProfile.setLayoutParams(lp);
		}
		if (currentPhotoUrl != null && !currentPhotoUrl.trim().isEmpty()) {
			applyCircularAvatar(imgProfile, currentPhotoUrl.trim());
		} else {
			imgProfile.setPadding(0, 0, 0, 0);
			imgProfile.clearColorFilter();
			imgProfile.setBackground(null);
			imgProfile.setScaleType(ImageView.ScaleType.CENTER_CROP);
			imgProfile.setImageDrawable(createInitialsAvatarDrawable(currentDisplayName, iconPx));
		}
	}

	private void syncNavbarTabIcons(int activeIdx) {
		int inactiveColor = Color.WHITE;

		if (imgHome != null) {
			boolean sel = (activeIdx == 0);
			imgHome.setVisibility(View.VISIBLE);
			imgHome.setAlpha(1f);
			imgHome.setImageAlpha(255);
			imgHome.setImageResource(sel ? R.drawable.ic_home_bold : R.drawable.ic_home);
			imgHome.setScaleX(sel ? 1.22f : 1f);
			imgHome.setScaleY(sel ? 1.22f : 1f);
			if (sel) imgHome.clearColorFilter();
			else imgHome.setColorFilter(inactiveColor, PorterDuff.Mode.SRC_IN);
		}
		if (imgJelajahi != null) {
			boolean sel = (activeIdx == 1);
			imgJelajahi.setVisibility(View.VISIBLE);
			imgJelajahi.setAlpha(1f);
			imgJelajahi.setImageAlpha(255);
			imgJelajahi.setImageResource(sel ? R.drawable.ic_jelajahi_bold : R.drawable.ic_jelajahi);
			imgJelajahi.setScaleX(sel ? 1.28f : 1.06f);
			imgJelajahi.setScaleY(sel ? 1.28f : 1.06f);
			if (sel) imgJelajahi.clearColorFilter();
			else imgJelajahi.setColorFilter(inactiveColor, PorterDuff.Mode.SRC_IN);
		}
		if (imgFavorite != null) {
			boolean sel = (activeIdx == 2);
			imgFavorite.setVisibility(View.VISIBLE);
			imgFavorite.setAlpha(1f);
			imgFavorite.setImageAlpha(255);
			imgFavorite.setImageResource(sel ? R.drawable.ic_pustaka_bold : R.drawable.ic_pustaka);
			imgFavorite.setScaleX(sel ? 1.22f : 1f);
			imgFavorite.setScaleY(sel ? 1.22f : 1f);
			if (sel) imgFavorite.clearColorFilter();
			else imgFavorite.setColorFilter(inactiveColor, PorterDuff.Mode.SRC_IN);
		}
		if (imgSearch != null) {
			boolean sel = (activeIdx == 4);
			imgSearch.setVisibility(View.VISIBLE);
			imgSearch.setAlpha(1f);
			imgSearch.setImageAlpha(255);
			imgSearch.setImageResource(sel ? R.drawable.ic_feed_filled : R.drawable.ic_feed);
			imgSearch.setScaleX(sel ? 1.22f : 1f);
			imgSearch.setScaleY(sel ? 1.22f : 1f);
			if (sel) imgSearch.clearColorFilter();
			else imgSearch.setColorFilter(inactiveColor, PorterDuff.Mode.SRC_IN);
		}
		syncNavbarProfileIcon();
	}

	private void loadLoggedInUserProfile(FirebaseUser user) {
		if (user == null || user.getEmail() == null) return;
		currentUserEmail = user.getEmail().trim().toLowerCase(Locale.US);
		final String fallbackName = currentUserEmail.contains("@")
			? currentUserEmail.substring(0, currentUserEmail.indexOf("@")) : currentUserEmail;
		currentDisplayName = fallbackName;
		currentUsername = fallbackName.toLowerCase(Locale.US).replaceAll("[^a-z0-9_]", "");
		if (currentUsername.isEmpty()) currentUsername = "rulsz";
		currentPhotoUrl = "";
		TextView tvUserHeader = findViewById(R.id.text_username);
		if (tvUserHeader != null) tvUserHeader.setText(currentDisplayName);
		applyCircularAvatar(imgUserAvatar, currentPhotoUrl);
		syncNavbarProfileIcon();
		refreshAccountUi();
		currentUserKey = currentUserEmail.replace(".", ",");
		if (userProfileRef != null && userProfileListener != null) {
			userProfileRef.removeEventListener(userProfileListener);
		}
		userProfileRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users").child(currentUserKey);
		userProfileListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snap) {
				if (isFinishing() || isDestroyed()) return;
				if (!snap.exists()) {
					syncNavbarProfileIcon();
					refreshAccountUi();
					return;
				}
				Object nameObj = snap.child("name").getValue();
				currentDisplayName = (nameObj != null && !nameObj.toString().trim().isEmpty())
					? nameObj.toString().trim() : fallbackName;
				Object userObj = snap.child("username").getValue();
				if (userObj != null && !userObj.toString().trim().isEmpty()) {
					currentUsername = userObj.toString().trim().replaceFirst("^@", "");
				} else {
					currentUsername = currentDisplayName.toLowerCase(Locale.US).replaceAll("[^a-z0-9_]", "");
					if (currentUsername.isEmpty()) currentUsername = fallbackName;
				}
				Object bioObj = snap.child("bio").getValue();
				currentBio = bioObj != null ? bioObj.toString().trim() : "";
				Object photoObj = snap.child("photoURL").getValue();
				currentPhotoUrl = photoObj != null ? photoObj.toString().trim() : "";
				Object frameObj = snap.child("avatarFrame").getValue();
				currentFrameUrl = frameObj != null ? frameObj.toString().trim() : "";
				Object statusObj = snap.child("status").getValue();
				String statusStr = statusObj != null ? statusObj.toString().trim() : "";
				Object roleObj = snap.child("role").getValue();
				if ("admin".equalsIgnoreCase(statusStr)) {
					currentUserRole = "Admin";
				} else if (roleObj != null && !roleObj.toString().trim().isEmpty()) {
					currentUserRole = roleObj.toString().trim();
				} else {
					currentUserRole = "Member";
				}
				currentUserExp = parseLongSafe(snap.child("exp").getValue());
				currentUserIsDonatur = Boolean.TRUE.equals(snap.child("isDonatur").getValue(Boolean.class));
				currentUserIsModerator = "moderator".equalsIgnoreCase(statusStr);
				currentUserNameColor = snap.child("nameColor").getValue() != null ? snap.child("nameColor").getValue().toString().trim() : "";
				currentUserNameFont = snap.child("nameFont").getValue() != null ? snap.child("nameFont").getValue().toString().trim() : "";
				Object expDateObj = snap.child("expTodayDate").getValue();
				currentTodayExpDate = expDateObj != null ? expDateObj.toString().trim() : "";
				currentTodayExp = parseLongSafe(snap.child("expToday").getValue());
				checkedInDates.clear();
				DataSnapshot daysSnap = snap.child("checkin").child("days");
				if (daysSnap.exists()) {
					for (DataSnapshot dSnap : daysSnap.getChildren()) {
						if (dSnap.getKey() != null && Boolean.TRUE.equals(dSnap.getValue(Boolean.class))) {
							checkedInDates.add(dSnap.getKey());
						}
					}
				}
				TextView tvHeader = findViewById(R.id.text_username);
				if (tvHeader != null) tvHeader.setText(currentDisplayName);
				applyCircularAvatar(imgUserAvatar, currentPhotoUrl);
				syncNavbarProfileIcon();
				refreshAccountUi();
				scheduleDonatePosterPopup();
			}
			@Override
			public void onCancelled(@NonNull DatabaseError error) {
				if (!isFinishing() && !isDestroyed()) {
					syncNavbarProfileIcon();
					refreshAccountUi();
				}
			}
		};
		userProfileRef.addValueEventListener(userProfileListener);
	}

	private boolean isActivePageAtTop() {
		if (activeNavTabIndex == 0) {
			NestedScrollView mainScroll = findViewById(R.id.main_scroll_view);
			return mainScroll != null && mainScroll.getScrollY() <= 0 && !mainScroll.canScrollVertically(-1);
		}
		if (activeNavTabIndex == 1) {
			return jelajahiScrollView == null || jelajahiScrollView.getScrollY() <= 0;
		}
		if (activeNavTabIndex == 2) {
			if (recyclerPustakaList != null && recyclerPustakaList.getVisibility() == View.VISIBLE) {
				return !recyclerPustakaList.canScrollVertically(-1);
			}
			return true;
		}
		return false;
	}

	private void handlePullToRefreshTouch(MotionEvent event) {
		if (isRefreshingCatalog || isDraggingNavbarPill || navDownRawX > 0f) return;
		if (activeNavTabIndex != 0 && activeNavTabIndex != 1 && activeNavTabIndex != 2) {
			isPullingFromTop = false;
			return;
		}
		float d = getResources().getDisplayMetrics().density;
		float thresholdPx = 76 * d;
		switch (event.getActionMasked()) {
			case MotionEvent.ACTION_DOWN:
				pullStartX = event.getRawX();
				pullStartY = event.getRawY();
				isPullingFromTop = isActivePageAtTop();
				break;
			case MotionEvent.ACTION_MOVE:
				if (!isPullingFromTop) break;
				if (!isActivePageAtTop()) {
					isPullingFromTop = false;
					animateHidePullIndicator();
					break;
				}
				float deltaX = event.getRawX() - pullStartX;
				float deltaY = event.getRawY() - pullStartY;
				if (deltaY > (14 * d) && deltaY > (Math.abs(deltaX) * 1.25f) && pullRefreshIndicator != null) {
					float pullDist = deltaY - (14 * d);
					float ratio = Math.max(0f, Math.min(1f, pullDist / Math.max(1f, thresholdPx - (14 * d))));
					float eased = 1f - (float) Math.pow(1f - ratio, 2.0);
					pullRefreshIndicator.animate().cancel();
					pullRefreshIndicator.setVisibility(View.VISIBLE);
					pullRefreshIndicator.setAlpha(Math.max(0.25f, eased));
					float sc = 0.72f + (0.28f * eased);
					pullRefreshIndicator.setScaleX(sc);
					pullRefreshIndicator.setScaleY(sc);
					pullRefreshIndicator.setTranslationY(Math.min(54 * d, pullDist * 0.44f));
					if (imgPullRefreshIcon != null) {
						imgPullRefreshIcon.setVisibility(View.VISIBLE);
						imgPullRefreshIcon.setRotation(ratio * 240f);
					}
					if (pullRefreshSpinner != null) pullRefreshSpinner.setVisibility(View.GONE);
				}
				break;
			case MotionEvent.ACTION_UP:
			case MotionEvent.ACTION_CANCEL:
				if (isPullingFromTop && isActivePageAtTop()) {
					float upDeltaX = event.getRawX() - pullStartX;
					float upDeltaY = event.getRawY() - pullStartY;
					if (upDeltaY >= thresholdPx && upDeltaY > (Math.abs(upDeltaX) * 1.25f)) {
						triggerActiveTabRefresh();
					} else {
						animateHidePullIndicator();
					}
				} else {
					animateHidePullIndicator();
				}
				isPullingFromTop = false;
				break;
		}
	}

	private void animateHidePullIndicator() {
		if (pullRefreshIndicator == null) return;
		pullRefreshIndicator.animate().cancel();
		if (pullRefreshIndicator.getVisibility() != View.VISIBLE) return;
		pullRefreshIndicator.animate()
			.translationY(0f)
			.alpha(0f)
			.scaleX(0.7f)
			.scaleY(0.7f)
			.setDuration(200L)
			.setInterpolator(new android.view.animation.DecelerateInterpolator())
			.withEndAction(new Runnable() {
				@Override public void run() {
					if (pullRefreshIndicator != null && !isRefreshingCatalog) {
						pullRefreshIndicator.setVisibility(View.GONE);
						pullRefreshIndicator.setAlpha(1f);
						pullRefreshIndicator.setScaleX(1f);
						pullRefreshIndicator.setScaleY(1f);
					}
				}
			})
			.start();
	}

	private void setupPullToRefresh() {
		float d = getResources().getDisplayMetrics().density;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);
		int accent = ThemeAccentHelper.getPrimaryColor(this);
		if (pullRefreshIndicator != null) {
			GradientDrawable pillBg = new GradientDrawable();
			pillBg.setShape(GradientDrawable.OVAL);
			pillBg.setColor(Color.parseColor("#141824"));
			pillBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#2AFFFFFF"));
			pullRefreshIndicator.setBackground(pillBg);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) pullRefreshIndicator.setElevation(24f);
			if (pullRefreshIndicator.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
				ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) pullRefreshIndicator.getLayoutParams();
				lp.topMargin = statusH + (int) (12 * d);
				pullRefreshIndicator.setLayoutParams(lp);
			}
			pullRefreshIndicator.bringToFront();
		}
		if (pullRefreshSpinner != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			pullRefreshSpinner.setIndeterminateTintList(ColorStateList.valueOf(accent));
		}
		if (imgPullRefreshIcon != null) imgPullRefreshIcon.setColorFilter(accent, PorterDuff.Mode.SRC_IN);
	}

	private void triggerActiveTabRefresh() {
		if (activeNavTabIndex == 2) {
			triggerPustakaRefresh();
		} else {
			triggerCatalogRefresh();
		}
	}

	private void showRefreshingPill() {
		float d = getResources().getDisplayMetrics().density;
		if (pullRefreshIndicator != null) {
			pullRefreshIndicator.animate().cancel();
			pullRefreshIndicator.setVisibility(View.VISIBLE);
			pullRefreshIndicator.bringToFront();
			pullRefreshIndicator.animate()
				.translationY(38f * d)
				.alpha(1f)
				.scaleX(1f)
				.scaleY(1f)
				.setDuration(220L)
				.setInterpolator(new android.view.animation.DecelerateInterpolator())
				.start();
		}
		if (imgPullRefreshIcon != null) imgPullRefreshIcon.setVisibility(View.GONE);
		if (pullRefreshSpinner != null) pullRefreshSpinner.setVisibility(View.VISIBLE);
	}

	private void triggerPustakaRefresh() {
		if (isRefreshingCatalog) return;
		isRefreshingCatalog = true;
		showRefreshingPill();
		loadLocalDownloads();
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user != null) {
			loadUserHistoryAndFavoritesFromFirebase(user);
		}
		renderContinueWatchingCards();
		renderActivePustakaTab();
		if (pullRefreshIndicator != null) {
			pullRefreshIndicator.postDelayed(new Runnable() {
				@Override
				public void run() {
					if (!isFinishing() && !isDestroyed()) {
						hideRefreshIndicator();
					}
				}
			}, 700L);
		} else {
			hideRefreshIndicator();
		}
	}

	private void triggerCatalogRefresh() {
		if (isRefreshingCatalog) return;
		isRefreshingCatalog = true;
		showRefreshingPill();
		attachFirebasePopularityListeners(true);
		if (dongflix_req != null && _dongflix_req_request_listener != null) {
			dongflix_req.startRequestNetwork("GET", CATALOG_URL, "", _dongflix_req_request_listener);
			if (pullRefreshIndicator != null) {
				pullRefreshIndicator.postDelayed(new Runnable() {
					@Override public void run() {
						if (!isFinishing() && !isDestroyed() && isRefreshingCatalog) {
							hideRefreshIndicator();
						}
					}
				}, 8000L);
			}
		} else {
			hideRefreshIndicator();
		}
	}

	private void hideRefreshIndicator() {
		isRefreshingCatalog = false;
		if (pullRefreshIndicator != null) {
			pullRefreshIndicator.animate().cancel();
			pullRefreshIndicator.animate()
				.translationY(0f)
				.alpha(0f)
				.scaleX(0.65f)
				.scaleY(0.65f)
				.setDuration(240L)
				.setInterpolator(new android.view.animation.DecelerateInterpolator())
				.withEndAction(new Runnable() {
					@Override public void run() {
						if (pullRefreshIndicator != null) {
							pullRefreshIndicator.setVisibility(View.GONE);
							pullRefreshIndicator.setAlpha(1f);
							pullRefreshIndicator.setScaleX(1f);
							pullRefreshIndicator.setScaleY(1f);
						}
						if (pullRefreshSpinner != null) pullRefreshSpinner.setVisibility(View.GONE);
						if (imgPullRefreshIcon != null) imgPullRefreshIcon.setVisibility(View.VISIBLE);
					}
				})
				.start();
		} else {
			if (pullRefreshSpinner != null) pullRefreshSpinner.setVisibility(View.GONE);
			if (imgPullRefreshIcon != null) imgPullRefreshIcon.setVisibility(View.VISIBLE);
		}
	}

	private static final ArrayList<HeroLeaderEntry> sHeroLbCache = new ArrayList<>();
	private static long sHeroLbCachedAtMs = 0L;
	private static final ArrayList<String[]> sMentionUsersCache = new ArrayList<>();
	private static long sMentionUsersCachedAtMs = 0L;
	private static final long FIREBASE_LIST_CACHE_TTL_MS = 5L * 60L * 1000L;

	private void loadHeroLeaderboardData() {
		if (!sHeroLbCache.isEmpty() && (System.currentTimeMillis() - sHeroLbCachedAtMs) < FIREBASE_LIST_CACHE_TTL_MS) {
			heroLbEntries.clear();
			heroLbEntries.addAll(sHeroLbCache);
			if (heroLeaderboardCard != null) {
				renderHeroLeaderboardCard();
			}
			return;
		}
		try {
			FirebaseDatabase.getInstance(FIREBASE_DB_URL)
				.getReference("users")
				.orderByChild("exp")
				.limitToLast(30)
				.addListenerForSingleValueEvent(new ValueEventListener() {
					@Override
					public void onDataChange(@NonNull DataSnapshot snapshot) {
						if (isFinishing() || isDestroyed() || !snapshot.exists()) return;
						heroLbEntries.clear();
						for (DataSnapshot userSnap : snapshot.getChildren()) {
							HeroLeaderEntry e = new HeroLeaderEntry();
							e.key = userSnap.getKey() != null ? userSnap.getKey() : "";
							String n = userSnap.child("name").getValue() != null ? userSnap.child("name").getValue().toString().trim() : "";
							String un = userSnap.child("username").getValue() != null ? userSnap.child("username").getValue().toString().trim() : "";
							e.name = !n.isEmpty() ? n : (!un.isEmpty() ? un : "Pengguna");
							e.photoUrl = userSnap.child("photoURL").getValue() != null ? userSnap.child("photoURL").getValue().toString().trim() : "";
							e.frameUrl = userSnap.child("avatarFrame").getValue() != null ? userSnap.child("avatarFrame").getValue().toString().trim() : "";
							Object stObj = userSnap.child("status").getValue();
							String stStr = stObj != null ? stObj.toString().trim() : "";
							e.isAdmin = "admin".equalsIgnoreCase(stStr);
							e.isDonatur = Boolean.TRUE.equals(userSnap.child("isDonatur").getValue(Boolean.class));
							e.nameColor = userSnap.child("nameColor").getValue() != null ? userSnap.child("nameColor").getValue().toString().trim() : "";
							e.exp = parseLongSafe(userSnap.child("exp").getValue());
							e.watchMs = parseLongSafe(userSnap.child("watchTotalMs").getValue());
							e.donaturNominal = parseLongSafe(userSnap.child("donaturNominal").getValue());
							heroLbEntries.add(e);
						}
						sHeroLbCache.clear();
						sHeroLbCache.addAll(heroLbEntries);
						sHeroLbCachedAtMs = System.currentTimeMillis();
						if (heroLeaderboardCard != null) {
							renderHeroLeaderboardCard();
						}
					}
					@Override public void onCancelled(@NonNull DatabaseError error) {}
				});
		} catch (Exception ignored) {}
	}

	private void loadBlurredHeroCover(final String coverUrl) {
		final ImageView targetView = imgHeroBgBlur != null ? imgHeroBgBlur : imgHeroBanner;
		if (targetView == null || coverUrl == null || coverUrl.isEmpty() || isFinishing() || isDestroyed()) return;
		Glide.with(MainActivity.this)
			.asBitmap()
			.load(Uri.parse(coverUrl))
			.into(new com.bumptech.glide.request.target.CustomTarget<Bitmap>() {
				@Override
				public void onResourceReady(@NonNull Bitmap resource,
					com.bumptech.glide.request.transition.Transition<? super Bitmap> transition) {
					if (isFinishing() || isDestroyed()) return;
					try {
						int w = Math.max(24, resource.getWidth() / 10);
						int h = Math.max(24, resource.getHeight() / 10);
						Bitmap small = Bitmap.createScaledBitmap(resource, w, h, true);
						Bitmap blurred = fastBoxBlur(small, 6);
						targetView.setImageBitmap(blurred);
					} catch (Throwable e) {
						targetView.setImageBitmap(resource);
					}
				}
				@Override
				public void onLoadCleared(Drawable placeholder) {}
			});
	}

	private Bitmap fastBoxBlur(Bitmap sentBitmap, int radius) {
		Bitmap bitmap = sentBitmap.copy(Bitmap.Config.ARGB_8888, true);
		int w = bitmap.getWidth();
		int h = bitmap.getHeight();
		int[] pix = new int[w * h];
		bitmap.getPixels(pix, 0, w, 0, 0, w, h);
		int wm = w - 1;
		int hm = h - 1;
		int wh = w * h;
		int div = radius + radius + 1;
		int[] r = new int[wh];
		int[] g = new int[wh];
		int[] b = new int[wh];
		int rsum, gsum, bsum, x, y, i, p, yp, yi, yw;
		int[] vmin = new int[Math.max(w, h)];
		int divsum = (div + 1) >> 1;
		divsum *= divsum;
		int[] dv = new int[256 * divsum];
		for (i = 0; i < 256 * divsum; i++) dv[i] = (i / divsum);
		yw = yi = 0;
		int[][] stack = new int[div][3];
		int stackpointer, stackstart, rbs, routsum, goutsum, boutsum, rinsum, ginsum, binsum;
		int r1 = radius + 1;
		for (y = 0; y < h; y++) {
			rinsum = ginsum = binsum = routsum = goutsum = boutsum = rsum = gsum = bsum = 0;
			for (i = -radius; i <= radius; i++) {
				p = pix[yi + Math.min(wm, Math.max(i, 0))];
				int[] sir = stack[i + radius];
				sir[0] = (p & 0xff0000) >> 16;
				sir[1] = (p & 0x00ff00) >> 8;
				sir[2] = (p & 0x0000ff);
				rbs = r1 - Math.abs(i);
				rsum += sir[0] * rbs; gsum += sir[1] * rbs; bsum += sir[2] * rbs;
				if (i > 0) { rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]; }
				else { routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]; }
			}
			stackpointer = radius;
			for (x = 0; x < w; x++) {
				r[yi] = dv[rsum]; g[yi] = dv[gsum]; b[yi] = dv[bsum];
				rsum -= routsum; gsum -= goutsum; bsum -= boutsum;
				stackstart = stackpointer - radius + div;
				int[] sir = stack[stackstart % div];
				routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2];
				if (y == 0) vmin[x] = Math.min(x + radius + 1, wm);
				p = pix[yw + vmin[x]];
				sir[0] = (p & 0xff0000) >> 16;
				sir[1] = (p & 0x00ff00) >> 8;
				sir[2] = (p & 0x0000ff);
				rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2];
				rsum += rinsum; gsum += ginsum; bsum += binsum;
				stackpointer = (stackpointer + 1) % div;
				sir = stack[(stackpointer) % div];
				routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2];
				rinsum -= sir[0]; ginsum -= sir[1]; binsum -= sir[2];
				yi++;
			}
			yw += w;
		}
		for (x = 0; x < w; x++) {
			rinsum = ginsum = binsum = routsum = goutsum = boutsum = rsum = gsum = bsum = 0;
			yp = -radius * w;
			for (i = -radius; i <= radius; i++) {
				yi = Math.max(0, yp) + x;
				int[] sir = stack[i + radius];
				sir[0] = r[yi]; sir[1] = g[yi]; sir[2] = b[yi];
				rbs = r1 - Math.abs(i);
				rsum += r[yi] * rbs; gsum += g[yi] * rbs; bsum += b[yi] * rbs;
				if (i > 0) { rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]; }
				else { routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]; }
				if (i < hm) yp += w;
			}
			yi = x;
			stackpointer = radius;
			for (y = 0; y < h; y++) {
				pix[yi] = (0xff000000 & pix[yi]) | (dv[rsum] << 16) | (dv[gsum] << 8) | dv[bsum];
				rsum -= routsum; gsum -= goutsum; bsum -= boutsum;
				stackstart = stackpointer - radius + div;
				int[] sir = stack[stackstart % div];
				routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2];
				if (x == 0) vmin[y] = Math.min(y + r1, hm) * w;
				p = x + vmin[y];
				sir[0] = r[p]; sir[1] = g[p]; sir[2] = b[p];
				rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2];
				rsum += rinsum; gsum += ginsum; bsum += binsum;
				stackpointer = (stackpointer + 1) % div;
				sir = stack[stackpointer];
				routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2];
				rinsum -= sir[0]; ginsum -= sir[1]; binsum -= sir[2];
				yi += w;
			}
		}
		bitmap.setPixels(pix, 0, w, 0, 0, w, h);
		return bitmap;
	}

	private static class LiveLeaderboardDotsView extends View {
		private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final RectF rect = new RectF();
		private float pagePos = 0f;
		private int count = 3;

		LiveLeaderboardDotsView(Context ctx) {
			this(ctx, 3);
		}

		LiveLeaderboardDotsView(Context ctx, int count) {
			super(ctx);
			this.count = Math.max(1, count);
		}

		void setCount(int newCount) {
			int safe = Math.max(1, newCount);
			if (this.count != safe) {
				this.count = safe;
				this.pagePos = Math.max(0f, Math.min(safe - 1f, this.pagePos));
				requestLayout();
			}
			invalidate();
		}

		void setPagePosition(float pos) {
			if (count <= 1) {
				this.pagePos = 0f;
			} else {
				float wrapped = pos % count;
				if (wrapped < 0f) wrapped += count;
				this.pagePos = wrapped;
			}
			invalidate();
		}

		@Override
		protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
			float d = getResources().getDisplayMetrics().density;
			int w = (int) ((18f + 5f * Math.max(0, count - 1) + 4f * Math.max(0, count - 1)) * d);
			int h = (int) (8f * d);
			setMeasuredDimension(resolveSize(w, widthMeasureSpec), resolveSize(h, heightMeasureSpec));
		}

		@Override
		protected void onDraw(Canvas canvas) {
			super.onDraw(canvas);
			float d = getResources().getDisplayMetrics().density;
			float dotH = 5f * d;
			float minW = 5f * d;
			float maxW = 18f * d;
			float gap = 4f * d;
			float cy = getHeight() / 2f;
			float x = 0f;
			for (int i = 0; i < count; i++) {
				float rawDist = Math.abs(pagePos - i);
				if (count > 2) {
					rawDist = Math.min(rawDist, count - rawDist);
				}
				float dist = Math.min(1f, rawDist);
				float active = 1f - dist;
				float w = minW + (maxW - minW) * active;
				int r = (int) (0x47 + (0xF8 - 0x47) * active);
				int g = (int) (0x55 + (0xFA - 0x55) * active);
				int b = (int) (0x69 + (0xFC - 0x69) * active);
				paint.setColor(Color.rgb(r, g, b));
				rect.set(x, cy - dotH / 2f, x + w, cy + dotH / 2f);
				canvas.drawRoundRect(rect, dotH / 2f, dotH / 2f, paint);
				x += w + gap;
			}
		}
	}

	private void ensureHeroLeaderboardCard() {
		if (heroLeaderboardCard != null) return;
		float d = getResources().getDisplayMetrics().density;

		heroLeaderboardCard = new LinearLayout(this);
		heroLeaderboardCard.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.leftMargin = (int) (16 * d);
		lp.rightMargin = (int) (16 * d);
		lp.topMargin = (int) (10 * d);
		heroLeaderboardCard.setLayoutParams(lp);
		GradientDrawable cardBg = new GradientDrawable();
		cardBg.setColor(Color.parseColor("#111318"));
		cardBg.setCornerRadius(20 * d);
		cardBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		heroLeaderboardCard.setBackground(cardBg);
		heroLeaderboardCard.setClipToOutline(true);

		FrameLayout stack = new FrameLayout(this);
		stack.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		heroLbRecyclerView = new RecyclerView(this);
		heroLbRecyclerView.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		heroLbRecyclerView.setMinimumHeight((int) (118 * d));
		heroLbRecyclerView.setClipToPadding(false);
		heroLbRecyclerView.setClipChildren(false);
		stack.setClipChildren(false);
		stack.setClipToPadding(false);
		heroLbRecyclerView.setOverScrollMode(View.OVER_SCROLL_NEVER);
		final LinearLayoutManager lm = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
		heroLbRecyclerView.setLayoutManager(lm);
		new PagerSnapHelper().attachToRecyclerView(heroLbRecyclerView);
		heroLbRecyclerView.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@Override public int getItemCount() { return 3; }

			@NonNull
			@Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				LinearLayout slide = new LinearLayout(parent.getContext());
				slide.setOrientation(LinearLayout.HORIZONTAL);
				slide.setGravity(Gravity.CENTER_VERTICAL);
				slide.setClipChildren(false);
				slide.setClipToPadding(false);
				slide.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (18 * d));
				slide.setLayoutParams(new RecyclerView.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
				));
				return new RecyclerView.ViewHolder(slide) {};
			}

			@Override
			public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
				bindCompactLeaderboardSlide((LinearLayout) holder.itemView, position, d);
			}
		});

		heroLbRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
			@Override
			public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
				int w = rv.getWidth();
				if (w > 0 && heroLbDotsView != null) {
					float pos = rv.computeHorizontalScrollOffset() / (float) w;
					heroLbDotsView.setPagePosition(pos);
				}
			}

			@Override
			public void onScrollStateChanged(@NonNull RecyclerView rv, int newState) {
				if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
					if (heroLbAutoRunnable != null) heroLbAutoHandler.removeCallbacks(heroLbAutoRunnable);
				} else if (newState == RecyclerView.SCROLL_STATE_IDLE) {
					int w = rv.getWidth();
					if (w > 0) {
						heroLbSlideIndex = Math.max(0, Math.min(2, Math.round(rv.computeHorizontalScrollOffset() / (float) w)));
						if (heroLbDotsView != null) heroLbDotsView.setPagePosition(heroLbSlideIndex);
						final int targetPos = heroLbSlideIndex;
						rv.post(new Runnable() {
							@Override public void run() {
								for (int i = 0; i < 3; i++) {
									View s = lm.findViewByPosition(i);
									if (s == null) continue;
									if (i == targetPos) {
										animateLeaderboardPodium(s, d);
									} else {
										resetLeaderboardPodium(s);
									}
								}
							}
						});
					}
					startLeaderboardAutoScroll();
				}
			}
		});
		stack.addView(heroLbRecyclerView);

		heroLbDotsView = new LiveLeaderboardDotsView(this);
		FrameLayout.LayoutParams dotLp = new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END
		);
		dotLp.topMargin = (int) (12 * d);
		dotLp.rightMargin = (int) (14 * d);
		heroLbDotsView.setLayoutParams(dotLp);
		heroLbDotsView.setOnTouchListener(new View.OnTouchListener() {
			@Override
			public boolean onTouch(View v, MotionEvent event) {
				if (event.getAction() == MotionEvent.ACTION_UP && v.getWidth() > 0) {
					int target = Math.max(0, Math.min(2, (int) ((event.getX() / v.getWidth()) * 3f)));
					heroLbSlideIndex = target;
					if (heroLbRecyclerView != null) heroLbRecyclerView.smoothScrollToPosition(target);
					startLeaderboardAutoScroll();
				}
				return true;
			}
		});
		stack.addView(heroLbDotsView);

		heroLeaderboardCard.addView(stack);
	}

	private void startLeaderboardAutoScroll() {
		if (heroLbAutoRunnable != null) {
			heroLbAutoHandler.removeCallbacks(heroLbAutoRunnable);
		}
		heroLbAutoRunnable = new Runnable() {
			@Override
			public void run() {
				if (isFinishing() || isDestroyed()) return;
				if (heroLbRecyclerView != null) {
					heroLbSlideIndex = (heroLbSlideIndex + 1) % 3;
					heroLbRecyclerView.smoothScrollToPosition(heroLbSlideIndex);
				}
				heroLbAutoHandler.postDelayed(this, 4000L);
			}
		};
		heroLbAutoHandler.postDelayed(heroLbAutoRunnable, 4000L);
	}

	private String formatCompactHeroScore(HeroLeaderEntry e, int slideIdx) {
		if (slideIdx == 1) {
			long mins = Math.max(0L, e.watchMs / 60000L);
			if (mins >= 60L) return (mins / 60L) + "j " + (mins % 60L) + "m";
			return mins + " mnt";
		}
		if (slideIdx == 2) {
			long nom = Math.max(0L, e.donaturNominal);
			if (nom >= 1_000_000L) {
				String s = String.format(Locale.US, "%.1f", nom / 1_000_000.0).replace(".0", "");
				return "Rp" + s + "jt";
			}
			if (nom >= 10_000L) {
				String s = String.format(Locale.US, "%.0f", nom / 1_000.0);
				return "Rp" + s + "rb";
			}
			return "Rp" + String.format(new Locale("id", "ID"), "%,d", nom);
		}
		long exp = Math.max(0L, e.exp);
		if (exp >= 1_000_000L) {
			String s = String.format(Locale.US, "%.1f", exp / 1_000_000.0).replace(".0", "");
			return s + "M EXP";
		}
		if (exp >= 10_000L) {
			String s = String.format(Locale.US, "%.1f", exp / 1_000.0).replace(".0", "");
			return s + "K EXP";
		}
		return String.format(new Locale("id", "ID"), "%,d", exp) + " EXP";
	}

	private void renderHeroLeaderboardCard() {
		ensureHeroLeaderboardCard();
		if (heroLbRecyclerView != null && heroLbRecyclerView.getAdapter() != null) {
			heroLbRecyclerView.getAdapter().notifyDataSetChanged();
			heroLbRecyclerView.requestLayout();
		}
		if (heroLeaderboardCard != null) {
			heroLeaderboardCard.requestLayout();
		}
	}

	private void bindCompactLeaderboardSlide(LinearLayout slide, final int slideIdx, float d) {
		slide.removeAllViews();
		final String[] slideTitles = {"Top EXP", "Top Nonton", "Top Donasi"};

		LinearLayout leftCol = new LinearLayout(this);
		leftCol.setOrientation(LinearLayout.VERTICAL);
		leftCol.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams lcLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.37f);
		lcLp.rightMargin = (int) (8 * d);
		leftCol.setLayoutParams(lcLp);

		TextView tvScope = new TextView(this);
		tvScope.setText("ALL TIME");
		tvScope.setTextColor(Color.parseColor("#94A3B8"));
		tvScope.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
		tvScope.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		leftCol.addView(tvScope);

		TextView tvTitle = new TextView(this);
		tvTitle.setText(slideTitles[slideIdx % 3]);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		LinearLayout.LayoutParams ttLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		ttLp.topMargin = (int) (1 * d);
		tvTitle.setLayoutParams(ttLp);
		leftCol.addView(tvTitle);

		LinearLayout btnSeeAll = new LinearLayout(this);
		btnSeeAll.setOrientation(LinearLayout.HORIZONTAL);
		btnSeeAll.setGravity(Gravity.CENTER_VERTICAL);
		btnSeeAll.setPadding((int) (11 * d), (int) (6 * d), (int) (9 * d), (int) (6 * d));
		LinearLayout.LayoutParams saLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		saLp.topMargin = (int) (10 * d);
		btnSeeAll.setLayoutParams(saLp);
		GradientDrawable saBg = new GradientDrawable();
		saBg.setColor(Color.parseColor("#1E2430"));
		saBg.setCornerRadius(999f);
		btnSeeAll.setBackground(saBg);

		TextView tvSa = new TextView(this);
		tvSa.setText("Lihat semua");
		tvSa.setTextColor(Color.parseColor("#F8FAFC"));
		tvSa.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		tvSa.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnSeeAll.addView(tvSa);

		ImageView ivArrow = new ImageView(this);
		LinearLayout.LayoutParams arLp = new LinearLayout.LayoutParams((int) (12 * d), (int) (12 * d));
		arLp.leftMargin = (int) (2 * d);
		ivArrow.setLayoutParams(arLp);
		ivArrow.setImageResource(R.drawable.ic_chevron_right);
		ivArrow.setColorFilter(Color.parseColor("#CBD5E1"), PorterDuff.Mode.SRC_IN);
		btnSeeAll.addView(ivArrow);

		btnSeeAll.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				Intent i = new Intent(MainActivity.this, LeaderboardActivity.class);
				int mIdx = slideIdx % 3;
				String metric = mIdx == 1 ? "Watch" : (mIdx == 2 ? "Donasi" : "EXP");
				i.putExtra("metric", metric);
				i.putExtra("period", 1); // All Time
				startActivity(i);
			}
		});
		leftCol.addView(btnSeeAll);
		slide.addView(leftCol);

		LinearLayout rightCol = new LinearLayout(this);
		rightCol.setOrientation(LinearLayout.VERTICAL);
		rightCol.setClipChildren(false);
		rightCol.setClipToPadding(false);
		LinearLayout.LayoutParams rcLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.63f);
		rcLp.topMargin = (int) (8 * d);
		rcLp.bottomMargin = (int) (4 * d);
		rightCol.setLayoutParams(rcLp);

		ArrayList<HeroLeaderEntry> sorted = new ArrayList<>(heroLbEntries);
		Collections.sort(sorted, new Comparator<HeroLeaderEntry>() {
			@Override
			public int compare(HeroLeaderEntry a, HeroLeaderEntry b) {
				long sa = slideIdx == 1 ? a.watchMs : (slideIdx == 2 ? a.donaturNominal : a.exp);
				long sb = slideIdx == 1 ? b.watchMs : (slideIdx == 2 ? b.donaturNominal : b.exp);
				return Long.compare(sb, sa);
			}
		});

		if (sorted.isEmpty()) {
			slide.setBackground(null);
			TextView tvWait = new TextView(this);
			tvWait.setText("Memuat...");
			tvWait.setTextColor(Color.parseColor("#94A3B8"));
			tvWait.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			tvWait.setGravity(Gravity.CENTER);
			tvWait.setPadding(0, (int) (20 * d), 0, (int) (20 * d));
			rightCol.addView(tvWait);
			slide.addView(rightCol);
			return;
		}

		// Wide ambient glow spreading behind Top 1 across the card (matching reference)
		int topGlowRgb = resolveHeroTopGlowColor(sorted.get(0)) & 0x00FFFFFF;
		GradientDrawable slideGlow = new GradientDrawable();
		slideGlow.setShape(GradientDrawable.RECTANGLE);
		slideGlow.setGradientType(GradientDrawable.RADIAL_GRADIENT);
		slideGlow.setGradientCenter(0.68f, 0.48f);
		slideGlow.setGradientRadius(155f * d);
		slideGlow.setColors(new int[]{
			(0x47 << 24) | topGlowRgb,
			(0x22 << 24) | topGlowRgb,
			(0x0A << 24) | topGlowRgb,
			(0x00 << 24) | topGlowRgb
		});
		slide.setBackground(slideGlow);

		LinearLayout podiumRow = new LinearLayout(this);
		podiumRow.setOrientation(LinearLayout.HORIZONTAL);
		podiumRow.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
		podiumRow.setClipChildren(false);
		podiumRow.setClipToPadding(false);
		podiumRow.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		if (sorted.size() >= 2) podiumRow.addView(buildCompactTop3Cell(sorted.get(1), 2, slideIdx, d));
		podiumRow.addView(buildCompactTop3Cell(sorted.get(0), 1, slideIdx, d));
		if (sorted.size() >= 3) podiumRow.addView(buildCompactTop3Cell(sorted.get(2), 3, slideIdx, d));
		rightCol.addView(podiumRow);
		slide.addView(rightCol);
		animateLeaderboardPodium(slide, d);
	}

	private int resolveHeroTopGlowColor(HeroLeaderEntry entry) {
		int topGlowColor = Color.parseColor("#F59E0B");
		if (entry != null && (entry.isAdmin || entry.isDonatur) && entry.nameColor != null && !entry.nameColor.trim().isEmpty()) {
			String nc = entry.nameColor.trim();
			if ("AUTO".equalsIgnoreCase(nc)) {
				topGlowColor = Color.parseColor("#38BDF8");
			} else {
				try {
					topGlowColor = Color.parseColor(nc);
				} catch (Exception ignored) {}
			}
		}
		return topGlowColor;
	}

	private void animateLeaderboardPodium(View slideView, float d) {
		if (slideView == null) return;
		View c1 = slideView.findViewWithTag("lb_rank_1");
		View c2 = slideView.findViewWithTag("lb_rank_2");
		View c3 = slideView.findViewWithTag("lb_rank_3");
		if (c1 != null) {
			c1.animate().cancel();
			c1.setTranslationY(12f * d);
			c1.setScaleX(0.92f);
			c1.setScaleY(0.92f);
			c1.setAlpha(0.75f);
			c1.animate()
				.translationY(-4f * d)
				.scaleX(1f)
				.scaleY(1f)
				.alpha(1f)
				.setDuration(420L)
				.setInterpolator(new DecelerateInterpolator())
				.start();
		}
		View[] runners = new View[]{c2, c3};
		for (View r : runners) {
			if (r == null) continue;
			r.animate().cancel();
			r.setTranslationY(-8f * d);
			r.setAlpha(0.75f);
			r.animate()
				.translationY(6f * d)
				.alpha(1f)
				.setDuration(420L)
				.setInterpolator(new DecelerateInterpolator())
				.start();
		}
	}

	private void resetLeaderboardPodium(View slideView) {
		if (slideView == null) return;
		for (int i = 1; i <= 3; i++) {
			View c = slideView.findViewWithTag("lb_rank_" + i);
			if (c == null) continue;
			c.animate().cancel();
			c.setTranslationY(0f);
			c.setScaleX(1f);
			c.setScaleY(1f);
			c.setAlpha(1f);
		}
	}

	private LinearLayout buildCompactTop3Cell(final HeroLeaderEntry entry, int rank, int slideIdx, float d) {
		LinearLayout cell = new LinearLayout(this);
		cell.setTag("lb_rank_" + rank);
		cell.setOrientation(LinearLayout.VERTICAL);
		cell.setGravity(Gravity.CENTER_HORIZONTAL);
		cell.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		cell.setPadding((int) (2 * d), 0, (int) (2 * d), (int) (4 * d));
		cell.setClipChildren(false);
		cell.setClipToPadding(false);

		final int resolvedGlow = resolveHeroTopGlowColor(entry);

		int avDp = rank == 1 ? 46 : 30;
		AvatarDecorationView av = new AvatarDecorationView(this, avDp, false);
		av.bind(entry.photoUrl, entry.name, entry.frameUrl);

		FrameLayout avWrap = new FrameLayout(this);
		avWrap.setClipChildren(false);
		avWrap.setClipToPadding(false);
		avWrap.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		FrameLayout.LayoutParams avLp = new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
		);
		avWrap.addView(av, avLp);

		TextView tvRank = new TextView(this);
		tvRank.setText(String.valueOf(rank));
		tvRank.setTextSize(TypedValue.COMPLEX_UNIT_SP, rank == 1 ? 9f : 8f);
		tvRank.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvRank.setGravity(Gravity.CENTER);
		int bSz = rank == 1 ? (int) (15 * d) : (int) (12 * d);
		FrameLayout.LayoutParams rLp = new FrameLayout.LayoutParams(bSz, bSz, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
		tvRank.setLayoutParams(rLp);
		GradientDrawable rBg = new GradientDrawable();
		rBg.setShape(GradientDrawable.OVAL);
		if (rank == 1) {
			rBg.setColor(resolvedGlow);
			tvRank.setTextColor(Color.parseColor("#0B0C10"));
		} else if (rank == 2) {
			rBg.setColor(Color.parseColor("#CBD5E1"));
			tvRank.setTextColor(Color.parseColor("#0B0C10"));
		} else {
			rBg.setColor(Color.parseColor("#B45309"));
			tvRank.setTextColor(Color.WHITE);
		}
		tvRank.setBackground(rBg);
		avWrap.addView(tvRank);
		cell.addView(avWrap);

		TextView tvName = new TextView(this);
		tvName.setText(entry.name);
		tvName.setTextColor(Color.WHITE);
		tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
		tvName.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvName.setMaxLines(1);
		tvName.setEllipsize(TextUtils.TruncateAt.END);
		LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		nLp.topMargin = (int) (3 * d);
		tvName.setLayoutParams(nLp);
		cell.addView(tvName);

		TextView tvScore = new TextView(this);
		tvScore.setText(formatCompactHeroScore(entry, slideIdx));
		tvScore.setTextColor(rank == 1 ? resolvedGlow : Color.parseColor("#CBD5E1"));
		tvScore.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f);
		tvScore.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvScore.setIncludeFontPadding(false);
		tvScore.setSingleLine(true);
		tvScore.setMaxLines(1);
		tvScore.setEllipsize(TextUtils.TruncateAt.END);
		tvScore.setGravity(Gravity.CENTER);
		tvScore.setPadding((int) (6 * d), (int) (3 * d), (int) (6 * d), (int) (3 * d));
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		sLp.topMargin = (int) (2 * d);
		tvScore.setLayoutParams(sLp);
		GradientDrawable sBg = new GradientDrawable();
		sBg.setColor(rank == 1 ? ((0x2E << 24) | (resolvedGlow & 0x00FFFFFF)) : Color.parseColor("#1E2430"));
		sBg.setCornerRadius(999f);
		tvScore.setBackground(sBg);
		cell.addView(tvScore);

		cell.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				ProfileActivity.open(MainActivity.this, entry.key, entry.name, entry.photoUrl, "");
			}
		});
		return cell;
	}

	private FrameLayout buildHeroPodiumCell(final HeroLeaderEntry entry, int rank, int avDp, float d) {
		FrameLayout box = new FrameLayout(this);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) ((rank == 1 ? 94 : 76) * d), ViewGroup.LayoutParams.WRAP_CONTENT);
		box.setLayoutParams(lp);

		AvatarDecorationView av = new AvatarDecorationView(this, avDp, false);
		FrameLayout.LayoutParams avLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL | Gravity.TOP);
		avLp.bottomMargin = (int) (8 * d);
		av.setLayoutParams(avLp);
		av.bind(entry.photoUrl, entry.name, entry.frameUrl);
		box.addView(av);

		TextView badge = new TextView(this);
		badge.setText("#" + rank);
		badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
		badge.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		badge.setPadding((int) (8 * d), (int) (1.5f * d), (int) (8 * d), (int) (1.5f * d));
		GradientDrawable bBg = new GradientDrawable();
		bBg.setCornerRadius(999f);
		if (rank == 1) {
			bBg.setColor(Color.parseColor("#2A2210"));
			bBg.setStroke(1, Color.parseColor("#FBBF24"));
			badge.setTextColor(Color.parseColor("#FBBF24"));
		} else {
			bBg.setColor(Color.parseColor("#181B22"));
			bBg.setStroke(1, Color.parseColor("#33FFFFFF"));
			badge.setTextColor(Color.parseColor("#CBD5E1"));
		}
		badge.setBackground(bBg);
		badge.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
		box.addView(badge);

		box.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				ProfileActivity.open(MainActivity.this, entry.key, entry.name, entry.photoUrl, "");
			}
		});
		return box;
	}

	private String resolveHeroBannerUrl(HashMap<String, Object> item) {
		if (item == null) return "";
		String banner = normalizeCoverUrl(safeStr(item, "banner", ""));
		if (banner.isEmpty()) banner = normalizeCoverUrl(safeStr(item, "bannerUrl", ""));
		if (banner.isEmpty()) banner = normalizeCoverUrl(safeStr(item, "banner_url", ""));
		if (!banner.isEmpty()) return banner;
		return normalizeCoverUrl(safeStr(item, "cover", ""));
	}

	private void ensureHeroDotsView(int count) {
		if (indicatorCapsule == null) return;
		indicatorCapsule.setGravity(Gravity.CENTER);
		if (heroDotsView == null) {
			indicatorCapsule.removeAllViews();
			heroDotsView = new LiveLeaderboardDotsView(this, Math.max(1, count));
			indicatorCapsule.addView(heroDotsView, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			));
		} else {
			heroDotsView.setCount(Math.max(1, count));
		}
	}

	private void updateHeroIndicatorsAndBackdrop(int pos) {
		if (isFinishing() || isDestroyed() || listMap == null || listMap.isEmpty()) return;
		int count = getHeroRealCount();
		if (count <= 0) return;
		pos = ((pos % count) + count) % count;
		heroCurrentIndex = pos;

		HashMap<String, Object> item = listMap.get(pos);
		currentHeroItem = item;
		loadBlurredHeroCover(resolveHeroBannerUrl(item));

		ensureHeroDotsView(count);
		if (heroDotsView != null) {
			heroDotsView.setPagePosition(pos);
		}
	}

	private int getHeroRealCount() {
		if (listMap == null || listMap.isEmpty()) return 0;
		return Math.min(5, listMap.size());
	}

	private void applyHeroCarouselScale(RecyclerView rv) {
		if (rv == null || rv.getWidth() <= 0) return;
		float rvCenter = rv.getWidth() / 2f;
		for (int i = 0; i < rv.getChildCount(); i++) {
			View child = rv.getChildAt(i);
			if (child == null) continue;
			float childCenter = (child.getLeft() + child.getRight()) / 2f;
			float denom = Math.max(1f, child.getWidth());
			float dist = Math.min(1f, Math.abs(rvCenter - childCenter) / denom);
			child.setScaleY(1f - (0.12f * dist));
			child.setScaleX(1f);
			child.setAlpha(1f - (0.25f * dist));
		}
	}

	private LinearLayout homeSkeletonView;
	private android.animation.ValueAnimator homeSkeletonPulse;
	private float homeShimmerPhase = 0f;
	private final ArrayList<View> homeShimmerBlocks = new ArrayList<>();

	private class ShimmerSkeletonBlock extends View {
		private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final Paint shimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final RectF rect = new RectF();
		private final Matrix mat = new Matrix();
		private final float radPx;
		private android.graphics.LinearGradient grad;
		private int lastW = -1;

		ShimmerSkeletonBlock(Context ctx, float radPx) {
			super(ctx);
			this.radPx = radPx;
			basePaint.setColor(Color.parseColor("#161922"));
		}

		@Override protected void onDraw(Canvas canvas) {
			int w = getWidth();
			int h = getHeight();
			if (w <= 0 || h <= 0) return;
			rect.set(0f, 0f, w, h);
			canvas.drawRoundRect(rect, radPx, radPx, basePaint);
			if (grad == null || lastW != w) {
				lastW = w;
				grad = new android.graphics.LinearGradient(
					-w * 0.6f, 0f, w * 0.6f, h * 0.35f,
					new int[]{Color.TRANSPARENT, Color.parseColor("#2A3144"), Color.TRANSPARENT},
					new float[]{0f, 0.5f, 1f},
					android.graphics.Shader.TileMode.CLAMP
				);
				shimPaint.setShader(grad);
			}
			float tx = -w * 0.8f + (w * 2.6f * homeShimmerPhase);
			mat.setTranslate(tx, 0f);
			grad.setLocalMatrix(mat);
			canvas.drawRoundRect(rect, radPx, radPx, shimPaint);
		}
	}

	private void showHomeSkeletonIfEmpty() {
		if (listMap != null && !listMap.isEmpty()) {
			hideHomeSkeleton();
			return;
		}
		ViewGroup rootMain = findViewById(R.id.root_main_container);
		if (rootMain == null || activeNavTabIndex != 0) return;
		if (homeSkeletonView == null) {
			float d = getResources().getDisplayMetrics().density;
			int statusH = 0;
			int rId = getResources().getIdentifier("status_bar_height", "dimen", "android");
			if (rId > 0) statusH = getResources().getDimensionPixelSize(rId);

			homeSkeletonView = new LinearLayout(this);
			homeSkeletonView.setOrientation(LinearLayout.VERTICAL);
			homeSkeletonView.setBackgroundColor(Color.parseColor("#0B0C10"));
			homeSkeletonView.setPadding((int) (16 * d), statusH + (int) (14 * d), (int) (16 * d), (int) (100 * d));
			homeSkeletonView.setClickable(true);
			homeSkeletonView.setFocusable(true);
			homeShimmerBlocks.clear();

			// Header skeleton
			LinearLayout hRow = new LinearLayout(this);
			hRow.setOrientation(LinearLayout.HORIZONTAL);
			hRow.setGravity(Gravity.CENTER_VERTICAL);
			View hLeft = makeSkeletonBlock((int) (140 * d), (int) (26 * d), 13 * d);
			View hSpacer = new View(this);
			hSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
			View hRight = makeSkeletonBlock((int) (88 * d), (int) (34 * d), 17 * d);
			hRow.addView(hLeft);
			hRow.addView(hSpacer);
			hRow.addView(hRight);
			LinearLayout.LayoutParams hrLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			hrLp.bottomMargin = (int) (16 * d);
			homeSkeletonView.addView(hRow, hrLp);

			// Hero card skeleton
			View heroSk = makeSkeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, (int) (228 * d), 20 * d);
			LinearLayout.LayoutParams hsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (228 * d));
			hsLp.bottomMargin = (int) (16 * d);
			homeSkeletonView.addView(heroSk, hsLp);

			// Chat global pill skeleton
			View chatSk = makeSkeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, (int) (46 * d), 14 * d);
			LinearLayout.LayoutParams csLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (46 * d));
			csLp.bottomMargin = (int) (22 * d);
			homeSkeletonView.addView(chatSk, csLp);

			// Lanjutkan Menonton horizontal skeleton
			View secContTitle = makeSkeletonBlock((int) (154 * d), (int) (18 * d), 9 * d);
			LinearLayout.LayoutParams sctLp = new LinearLayout.LayoutParams((int) (154 * d), (int) (18 * d));
			sctLp.bottomMargin = (int) (12 * d);
			homeSkeletonView.addView(secContTitle, sctLp);

			LinearLayout contRow = new LinearLayout(this);
			contRow.setOrientation(LinearLayout.HORIZONTAL);
			LinearLayout.LayoutParams crLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			crLp.bottomMargin = (int) (22 * d);
			contRow.setLayoutParams(crLp);
			for (int c = 0; c < 3; c++) {
				View cc = makeSkeletonBlock((int) (140 * d), (int) (86 * d), 12 * d);
				LinearLayout.LayoutParams ccLp = new LinearLayout.LayoutParams(0, (int) (86 * d), 1f);
				if (c < 2) ccLp.rightMargin = (int) (10 * d);
				contRow.addView(cc, ccLp);
			}
			homeSkeletonView.addView(contRow);

			// Populer & Terbaru 3-column poster grid skeletons
			for (int sec = 0; sec < 2; sec++) {
				View secTitle = makeSkeletonBlock((int) (136 * d), (int) (18 * d), 9 * d);
				LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams((int) (136 * d), (int) (18 * d));
				stLp.bottomMargin = (int) (12 * d);
				homeSkeletonView.addView(secTitle, stLp);

				LinearLayout row = new LinearLayout(this);
				row.setOrientation(LinearLayout.HORIZONTAL);
				LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				rLp.bottomMargin = (int) (20 * d);
				row.setLayoutParams(rLp);
				for (int col = 0; col < 3; col++) {
					LinearLayout card = new LinearLayout(this);
					card.setOrientation(LinearLayout.VERTICAL);
					LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
					if (col < 2) cLp.rightMargin = (int) (10 * d);
					card.setLayoutParams(cLp);
					View poster = makeSkeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, (int) (145 * d), 12 * d);
					card.addView(poster);
					View titleLine = makeSkeletonBlock(ViewGroup.LayoutParams.MATCH_PARENT, (int) (12 * d), 6 * d);
					LinearLayout.LayoutParams tlLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (12 * d));
					tlLp.topMargin = (int) (8 * d);
					tlLp.rightMargin = (int) (18 * d);
					card.addView(titleLine, tlLp);
					row.addView(card);
				}
				homeSkeletonView.addView(row);
			}

			int navIdx = -1;
			View navWrap = findViewById(R.id.navbar_wrapper);
			if (navWrap != null) navIdx = rootMain.indexOfChild(navWrap);
			if (navIdx >= 0) {
				rootMain.addView(homeSkeletonView, navIdx, new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			} else {
				rootMain.addView(homeSkeletonView, new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			}
		}
		homeSkeletonView.setVisibility(View.VISIBLE);
		homeSkeletonView.setAlpha(1f);
		if (homeSkeletonPulse == null) {
			homeSkeletonPulse = android.animation.ValueAnimator.ofFloat(0f, 1f);
			homeSkeletonPulse.setDuration(1400L);
			homeSkeletonPulse.setRepeatCount(android.animation.ValueAnimator.INFINITE);
			homeSkeletonPulse.setInterpolator(new android.view.animation.LinearInterpolator());
			homeSkeletonPulse.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
				@Override public void onAnimationUpdate(android.animation.ValueAnimator animation) {
					homeShimmerPhase = (float) animation.getAnimatedValue();
					for (View b : homeShimmerBlocks) b.invalidate();
				}
			});
			homeSkeletonPulse.start();
		}
	}

	private View makeSkeletonBlock(int w, int h, float radiusPx) {
		ShimmerSkeletonBlock v = new ShimmerSkeletonBlock(this, radiusPx);
		v.setLayoutParams(new LinearLayout.LayoutParams(w, h));
		homeShimmerBlocks.add(v);
		return v;
	}

	private void hideHomeSkeleton() {
		if (homeSkeletonPulse != null) {
			homeSkeletonPulse.cancel();
			homeSkeletonPulse = null;
		}
		if (homeSkeletonView != null && homeSkeletonView.getVisibility() == View.VISIBLE) {
			homeSkeletonView.animate().alpha(0f).setDuration(220L).withEndAction(new Runnable() {
				@Override public void run() {
					if (homeSkeletonView != null) homeSkeletonView.setVisibility(View.GONE);
				}
			}).start();
		}
	}

	private void showHeroSlide(int targetIndex, boolean animate, int slideDirection) {
		if (isFinishing() || isDestroyed() || listMap == null || listMap.isEmpty()) return;
		hideHomeSkeleton();
		int count = getHeroRealCount();
		if (count <= 0) return;
		int realPos = ((targetIndex % count) + count) % count;

		if (heroSliderAdapter == null && recyclerHeroSlider != null) {
			setupHeroSliderRecycler();
		}
		if (heroSliderAdapter != null && !animate) {
			heroSliderAdapter.notifyDataSetChanged();
		}
		int adapterPos;
		if (!animate || heroAdapterPosition < 0) {
			if (count > 1) {
				int mid = Integer.MAX_VALUE / 2;
				adapterPos = (mid - (mid % count)) + realPos;
			} else {
				adapterPos = 0;
			}
		} else {
			adapterPos = heroAdapterPosition + 1;
		}
		heroAdapterPosition = adapterPos;
		if (recyclerHeroSlider != null) {
			if (animate) {
				recyclerHeroSlider.smoothScrollToPosition(adapterPos);
			} else {
				recyclerHeroSlider.scrollToPosition(adapterPos);
				final int targetAdapterPos = adapterPos;
				recyclerHeroSlider.post(new Runnable() {
					@Override public void run() {
						applyHeroCarouselScale(recyclerHeroSlider);
						triggerHeroZoomOutForAdapterPos(targetAdapterPos);
					}
				});
			}
		}
		updateHeroIndicatorsAndBackdrop(count > 0 ? (adapterPos % count) : 0);
	}

	private void triggerHeroZoomOutForAdapterPos(int adapterPos) {
		if (recyclerHeroSlider == null || adapterPos < 0 || adapterPos == lastZoomedHeroAdapterPos) return;
		RecyclerView.ViewHolder vh = recyclerHeroSlider.findViewHolderForAdapterPosition(adapterPos);
		if (vh == null || vh.itemView == null) return;
		ImageView img = vh.itemView.findViewById(R.id.img_hero_item_banner);
		if (img == null) return;
		lastZoomedHeroAdapterPos = adapterPos;
		img.animate().cancel();
		img.setScaleX(1.06f);
		img.setScaleY(1.06f);
		img.animate().scaleX(1f).scaleY(1f).setDuration(7500L)
			.setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
	}

	private void setupHeroSliderRecycler() {
		if (recyclerHeroSlider == null) return;
		final float d = getResources().getDisplayMetrics().density;
		LinearLayoutManager lm = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
		recyclerHeroSlider.setLayoutManager(lm);
		recyclerHeroSlider.setClipToPadding(false);
		recyclerHeroSlider.setClipChildren(false);
		int peekPad = (int) (12 * d);
		recyclerHeroSlider.setPadding(peekPad, 0, peekPad, 0);
		if (heroSnapHelper == null) {
			heroSnapHelper = new PagerSnapHelper();
			heroSnapHelper.attachToRecyclerView(recyclerHeroSlider);
		}
		if (heroSliderAdapter == null) {
			heroSliderAdapter = new HeroSliderAdapter();
			recyclerHeroSlider.setAdapter(heroSliderAdapter);
		}
		recyclerHeroSlider.clearOnScrollListeners();
		recyclerHeroSlider.addOnScrollListener(new RecyclerView.OnScrollListener() {
			@Override
			public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
				applyHeroCarouselScale(rv);
				int realCount = getHeroRealCount();
				if (realCount > 1 && heroDotsView != null && rv.getChildCount() > 0 && rv.getWidth() > 0) {
					float rvCenter = rv.getWidth() / 2f;
					View bestChild = null;
					float bestDist = Float.MAX_VALUE;
					for (int i = 0; i < rv.getChildCount(); i++) {
						View c = rv.getChildAt(i);
						if (c == null) continue;
						float cCenter = (c.getLeft() + c.getRight()) / 2f;
						float dCenter = Math.abs(rvCenter - cCenter);
						if (dCenter < bestDist) {
							bestDist = dCenter;
							bestChild = c;
						}
					}
					if (bestChild != null) {
						int childAdapterPos = rv.getChildAdapterPosition(bestChild);
						if (childAdapterPos != RecyclerView.NO_POSITION) {
							float cCenter = (bestChild.getLeft() + bestChild.getRight()) / 2f;
							float fracOffset = (rvCenter - cCenter) / Math.max(1f, bestChild.getWidth());
							int baseIdx = childAdapterPos % realCount;
							heroDotsView.setPagePosition(baseIdx + fracOffset);
						}
					}
				}
			}

			@Override
			public void onScrollStateChanged(@NonNull RecyclerView rv, int newState) {
				if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
					if (heroSliderRunnable != null) {
						heroSliderHandler.removeCallbacks(heroSliderRunnable);
					}
				} else if (newState == RecyclerView.SCROLL_STATE_IDLE) {
					RecyclerView.LayoutManager mgr = rv.getLayoutManager();
					if (mgr != null && heroSnapHelper != null) {
						View snapView = heroSnapHelper.findSnapView(mgr);
						if (snapView != null) {
							int snapPos = mgr.getPosition(snapView);
							int realCount = getHeroRealCount();
							if (snapPos >= 0 && realCount > 0) {
								heroAdapterPosition = snapPos;
								updateHeroIndicatorsAndBackdrop(snapPos % realCount);
								triggerHeroZoomOutForAdapterPos(snapPos);
							}
						}
					}
					applyHeroCarouselScale(rv);
					if (heroSliderRunnable != null) {
						heroSliderHandler.removeCallbacks(heroSliderRunnable);
						heroSliderHandler.postDelayed(heroSliderRunnable, 4000);
					}
				}
			}
		});
	}

	public class HeroSliderAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
		@Override
		public int getItemViewType(int position) {
			return 1;
		}

		@Override
		public int getItemCount() {
			int realCount = getHeroRealCount();
			if (realCount <= 0) return 0;
			return realCount > 1 ? Integer.MAX_VALUE : 1;
		}

		@NonNull
		@Override
		public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
			float d = parent.getResources().getDisplayMetrics().density;
			View v = getLayoutInflater().inflate(R.layout.item_hero_slider, parent, false);
			v.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (228 * d)));
			return new RecyclerView.ViewHolder(v) {};
		}

		@Override
		public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
			int realCount = getHeroRealCount();
			int realPos = realCount > 0 ? (position % realCount) : 0;
			if (listMap == null || realPos >= listMap.size()) return;
			View v = holder.itemView;
			applyGoogleSansRegularRecursive(v);
			float d = v.getResources().getDisplayMetrics().density;
			HashMap<String, Object> item = listMap.get(realPos);
			final String heroSlug = safeStr(item, "slug", "");
			String heroCover = resolveHeroBannerUrl(item);

			final ImageView img = v.findViewById(R.id.img_hero_item_banner);
			ViewGroup heroCard = v.findViewById(R.id.hero_item_card);
			View scrim = v.findViewById(R.id.hero_item_scrim);
			TextView tvTitle = v.findViewById(R.id.text_hero_item_title);
			TextView tvEps = v.findViewById(R.id.text_hero_item_eps_badge);
			TextView tvSt = v.findViewById(R.id.text_hero_item_status_badge);
			TextView tvDesc = v.findViewById(R.id.text_hero_item_desc);

			if (heroCard != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
				GradientDrawable heroStroke = new GradientDrawable();
				heroStroke.setColor(Color.TRANSPARENT);
				heroStroke.setCornerRadius(24 * d);
				heroStroke.setStroke(Math.max(1, Math.round(0.75f * d)), 0x24FFFFFF);
				GradientDrawable rippleMask = new GradientDrawable();
				rippleMask.setColor(Color.WHITE);
				rippleMask.setCornerRadius(24 * d);
				android.graphics.drawable.RippleDrawable heroRipple = new android.graphics.drawable.RippleDrawable(
					android.content.res.ColorStateList.valueOf(0x33FFFFFF),
					heroStroke,
					rippleMask
				);
				heroCard.setForeground(heroRipple);
			}
			if (scrim != null) {
				scrim.setBackground(new GradientDrawable(
					GradientDrawable.Orientation.TOP_BOTTOM,
					new int[]{Color.TRANSPARENT, Color.parseColor("#8C0B0C10"), Color.parseColor("#F20B0C10")}
				));
			}
			if (tvTitle != null) {
				tvTitle.setTypeface(FontHelper.getBold(MainActivity.this), Typeface.BOLD);
				tvTitle.setText(cleanText(safeStr(item, "title", "")));
			}
			if (tvDesc != null) {
				tvDesc.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
				tvDesc.setText(cleanText(safeStr(item, "synopsis", "")));
			}
			if (tvEps != null) {
				GradientDrawable epsBg = new GradientDrawable();
				epsBg.setColor(Color.parseColor("#8A111318"));
				epsBg.setCornerRadius(999f);
				tvEps.setBackground(epsBg);
				tvEps.setTypeface(FontHelper.getSemiBold(MainActivity.this), Typeface.NORMAL);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) tvEps.setFontFeatureSettings("tnum");
				String epRaw = cleanText(safeStr(item, "episode", "")).trim();
				if (epRaw.isEmpty()) tvEps.setText("Donghua");
				else if (epRaw.toLowerCase(Locale.US).startsWith("ep")) tvEps.setText(epRaw);
				else tvEps.setText("Ep " + epRaw);
			}
			if (tvSt != null) {
				GradientDrawable stBg = new GradientDrawable();
				stBg.setColor(ThemeAccentHelper.getPrimaryColorAlpha(MainActivity.this, 0xCC));
				stBg.setCornerRadius(100f);
				tvSt.setBackground(stBg);
				tvSt.setTextColor(Color.WHITE);
				tvSt.setTypeface(FontHelper.getSemiBold(MainActivity.this), Typeface.NORMAL);
				String stRaw = cleanText(safeStr(item, "status", "")).trim();
				if (stRaw.isEmpty()) stRaw = "Ongoing";
				tvSt.setText(stRaw);
			}
			final CoverGradientBorderView finalBorderOverlay = null;

			if (img != null && !heroCover.isEmpty() && !isFinishing() && !isDestroyed()) {
				Glide.with(MainActivity.this).asBitmap().load(Uri.parse(heroCover))
					.placeholder(R.drawable.default_image).error(R.drawable.default_image)
					.into(new com.bumptech.glide.request.target.CustomTarget<Bitmap>() {
						@Override
						public void onResourceReady(@NonNull Bitmap resource,
							com.bumptech.glide.request.transition.Transition<? super Bitmap> transition) {
							if (isFinishing() || isDestroyed()) return;
							img.animate().cancel();
							img.setScaleX(1f);
							img.setScaleY(1f);
							img.setImageBitmap(resource);
							if (finalBorderOverlay != null) {
								finalBorderOverlay.setColorsFromBitmap(resource);
							}
						}
						@Override
						public void onLoadCleared(@Nullable android.graphics.drawable.Drawable placeholder) {
							if (placeholder != null) img.setImageDrawable(placeholder);
						}
					});
			}
			View heroClickTarget = heroCard != null ? heroCard : v;
			if (heroCard != null) {
				v.setOnClickListener(null);
				heroCard.setClickable(true);
				heroCard.setFocusable(true);
			}
			heroClickTarget.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View view) {
					if (recyclerHeroSlider != null && recyclerHeroSlider.getScrollState() != RecyclerView.SCROLL_STATE_IDLE) {
						return;
					}
					openDetailBySlug(heroSlug);
				}
			});
		}
	}

	private static class CoverGradientBorderView extends View {
		private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final RectF rect = new RectF();
		private final float cornerRadiusPx;
		private final float strokeWidthPx;
		private int cTop = Color.parseColor("#CC38BDF8");
		private int cRight = Color.parseColor("#CC6366F1");
		private int cBottom = Color.parseColor("#CC1E293B");
		private int cLeft = Color.parseColor("#CC0EA5E9");
		private android.graphics.SweepGradient sweepShader;
		private int lastW = -1;
		private int lastH = -1;

		CoverGradientBorderView(Context ctx, float cornerRadiusPx, float strokeWidthPx) {
			super(ctx);
			this.cornerRadiusPx = cornerRadiusPx;
			this.strokeWidthPx = strokeWidthPx;
			paint.setStyle(Paint.Style.STROKE);
			paint.setStrokeWidth(strokeWidthPx);
		}

		void setColorsFromBitmap(Bitmap bmp) {
			if (bmp == null || bmp.isRecycled()) return;
			int w = bmp.getWidth();
			int h = bmp.getHeight();
			if (w <= 2 || h <= 2) return;
			cTop = boostEdgeColor(sampleRegionAvg(bmp, (int) (w * 0.35f), 0, (int) (w * 0.65f), Math.max(1, (int) (h * 0.18f))));
			cRight = boostEdgeColor(sampleRegionAvg(bmp, Math.max(0, (int) (w * 0.82f)), (int) (h * 0.3f), w, (int) (h * 0.7f)));
			cBottom = boostEdgeColor(sampleRegionAvg(bmp, (int) (w * 0.35f), Math.max(0, (int) (h * 0.82f)), (int) (w * 0.65f), h));
			cLeft = boostEdgeColor(sampleRegionAvg(bmp, 0, (int) (h * 0.3f), Math.max(1, (int) (w * 0.18f)), (int) (h * 0.7f)));
			sweepShader = null;
			invalidate();
		}

		private int sampleRegionAvg(Bitmap bmp, int x0, int y0, int x1, int y1) {
			long r = 0, g = 0, b = 0, n = 0;
			int stepX = Math.max(1, (x1 - x0) / 8);
			int stepY = Math.max(1, (y1 - y0) / 8);
			for (int y = Math.max(0, y0); y < Math.min(bmp.getHeight(), y1); y += stepY) {
				for (int x = Math.max(0, x0); x < Math.min(bmp.getWidth(), x1); x += stepX) {
					int p = bmp.getPixel(x, y);
					r += Color.red(p);
					g += Color.green(p);
					b += Color.blue(p);
					n++;
				}
			}
			if (n == 0) return Color.parseColor("#38BDF8");
			return Color.rgb((int) (r / n), (int) (g / n), (int) (b / n));
		}

		private int boostEdgeColor(int rgb) {
			float[] hsv = new float[3];
			Color.colorToHSV(rgb, hsv);
			hsv[1] = Math.min(1f, Math.max(0.35f, hsv[1] * 1.25f));
			hsv[2] = Math.min(0.95f, Math.max(0.42f, hsv[2] * 1.2f));
			int boosted = Color.HSVToColor(hsv);
			return Color.argb(215, Color.red(boosted), Color.green(boosted), Color.blue(boosted));
		}

		@Override
		protected void onDraw(Canvas canvas) {
			int w = getWidth();
			int h = getHeight();
			if (w <= 0 || h <= 0) return;
			if (sweepShader == null || lastW != w || lastH != h) {
				lastW = w;
				lastH = h;
				sweepShader = new android.graphics.SweepGradient(
					w / 2f, h / 2f,
					new int[]{cRight, cBottom, cLeft, cTop, cRight},
					new float[]{0f, 0.25f, 0.5f, 0.75f, 1f}
				);
				paint.setShader(sweepShader);
			}
			float half = strokeWidthPx / 2f;
			rect.set(half, half, w - half, h - half);
			canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, paint);
		}
	}

	private void applyGoogleSansRegularRecursive(View root) {
		if (root instanceof TextView) {
			TextView tv = (TextView) root;
			if (!isCustomFontWeight(tv.getTypeface())) {
				tv.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			}
		} else if (root instanceof ViewGroup) {
			ViewGroup vg = (ViewGroup) root;
			for (int i = 0; i < vg.getChildCount(); i++) {
				applyGoogleSansRegularRecursive(vg.getChildAt(i));
			}
		}
	}

	private void startHeroAutoSlider() {
		stopHeroAutoSlider();
		if (listMap == null || listMap.isEmpty()) return;
		showHeroSlide(0, false, 1);
		if (listMap.size() < 2) return;
		heroSliderRunnable = new Runnable() {
			@Override
			public void run() {
				if (isFinishing() || isDestroyed() || listMap == null || listMap.size() < 2) return;
				showHeroSlide(heroCurrentIndex + 1, true, 1);
				heroSliderHandler.postDelayed(this, 4000);
			}
		};
		heroSliderHandler.postDelayed(heroSliderRunnable, 4000);
	}

	private void stopHeroAutoSlider() {
		if (heroSliderRunnable != null) {
			heroSliderHandler.removeCallbacks(heroSliderRunnable);
			heroSliderRunnable = null;
		}
		heroSliderHandler.removeCallbacksAndMessages(null);
	}

	private void bindSectionLikePopularToday(RecyclerView rv, ArrayList<HashMap<String, Object>> items) {
		if (rv == null) return;
		float d = getResources().getDisplayMetrics().density;
		rv.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
		rv.setNestedScrollingEnabled(false);
		rv.setOnFlingListener(null);
		rv.setClipToPadding(false);
		rv.setPadding((int) (16 * d), 0, (int) (16 * d), 0);
		rv.setAdapter(new HorizontalPosterAdapter(items, 114, 162, rv == recyclerPopular));
	}

	private ArrayList<HashMap<String, Object>> buildEmptyDummyList(int count) {
		ArrayList<HashMap<String, Object>> list = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			HashMap<String, Object> m = new HashMap<>();
			m.put("is_loading", true);
			list.add(m);
		}
		return list;
	}

	private void populateCategorizedSections() {
		if (fullCatalogList == null || fullCatalogList.isEmpty()) return;
		ArrayList<HashMap<String, Object>> cultivation = new ArrayList<>();
		ArrayList<HashMap<String, Object>> completed = new ArrayList<>();
		ArrayList<HashMap<String, Object>> comedy = new ArrayList<>();
		ArrayList<HashMap<String, Object>> mystery = new ArrayList<>();
		ArrayList<HashMap<String, Object>> movie = new ArrayList<>();
		ArrayList<HashMap<String, Object>> romance = new ArrayList<>();
		for (HashMap<String, Object> item : fullCatalogList) {
			String status = safeStr(item, "status", "").toLowerCase(Locale.US);
			String genres = safeStr(item, "genres", "").toLowerCase(Locale.US);
			String meta = (genres + " " + safeStr(item, "title", "") + " "
				+ safeStr(item, "synopsis", "") + " " + safeStr(item, "type", "") + " " + safeStr(item, "episode", ""))
				.toLowerCase(Locale.US);
			if (meta.contains("kultivasi") || meta.contains("cultivation") || meta.contains("abadi") || meta.contains("immortal")) {
				cultivation.add(item);
			}
			if (status.contains("completed") || status.contains("tamat")) completed.add(item);
			if (meta.contains("comedy") || meta.contains("komedi") || meta.contains("slice of life")) comedy.add(item);
			if (meta.contains("mystery") || meta.contains("misteri") || meta.contains("teki")
				|| meta.contains("thriller") || meta.contains("suspense") || meta.contains("detective")) {
				mystery.add(item);
			}
			if (meta.contains("movie") || meta.contains("film")) movie.add(item);
			if (genres.contains("romance") || genres.contains("romantis") || genres.contains("romansa")
				|| meta.contains("romance") || meta.contains("romantis")) {
				romance.add(item);
			}
		}
		ArrayList<HashMap<String, Object>> fallback = new ArrayList<>(fullCatalogList.subList(0, Math.min(8, fullCatalogList.size())));
		if (cultivation.isEmpty()) cultivation.addAll(fallback);
		if (completed.isEmpty()) completed.addAll(fallback);
		if (comedy.isEmpty()) comedy.addAll(fallback);
		if (mystery.isEmpty()) mystery.addAll(fallback);
		if (movie.isEmpty()) movie.addAll(fallback);
		if (romance.isEmpty()) romance.addAll(fallback);
		bindSectionLikePopularToday(recyclerCultivationDonghua, new ArrayList<>(cultivation.subList(0, Math.min(10, cultivation.size()))));
		bindSectionLikePopularToday(recyclerCompletedDonghua, new ArrayList<>(completed.subList(0, Math.min(10, completed.size()))));
		bindSectionLikePopularToday(recyclerComedyDonghua, new ArrayList<>(comedy.subList(0, Math.min(10, comedy.size()))));
		bindSectionLikePopularToday(recyclerMysteryDonghua, new ArrayList<>(mystery.subList(0, Math.min(10, mystery.size()))));
		bindSectionLikePopularToday(recyclerMovieDonghua, new ArrayList<>(movie.subList(0, Math.min(10, movie.size()))));
		bindSectionLikePopularToday(recyclerRomanceDonghua, new ArrayList<>(romance.subList(0, Math.min(10, romance.size()))));
	}

	private void setupContinueWatchingSection() {
		layoutSectionContinue = findViewById(R.id.layout_section_continue);
		textTitleContinue = findViewById(R.id.text_title_continue);
		textContinueSeeAll = findViewById(R.id.text_continue_see_all);
		recyclerContinue = findViewById(R.id.recyclerContinue);
		if (recyclerContinue != null) {
			float d = getResources().getDisplayMetrics().density;
			recyclerContinue.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
			recyclerContinue.setNestedScrollingEnabled(false);
			recyclerContinue.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (112 * d)));
		}
		if (textContinueSeeAll != null) {
			textContinueSeeAll.setText("Lihat riwayat");
			attachRightIconToActionText(textContinueSeeAll);
			textContinueSeeAll.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					startActivity(new Intent(MainActivity.this, HistoryActivity.class));
				}
			});
		}
	}

	private void attachRecyclerScrollListener(RecyclerView rv) {
		if (rv == null) return;
		rv.addOnScrollListener(new RecyclerView.OnScrollListener() {
			@Override
			public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
				if (!DongflixPlayerManager.getInstance().isMiniPlayerActive) {
					resetNavbarToExpanded();
					return;
				}
				int totalScroll = recyclerView.computeVerticalScrollOffset();
				if (totalScroll <= 20 || dy < -12) {
					setNavbarCompactState(false);
				} else if (dy > 14 && totalScroll > 80) {
					setNavbarCompactState(true);
				}
			}
		});
	}

	private void setupJelajahiSection() {
		View pageJelajahi = findViewById(R.id.layout_jelajahi);
		if (!(pageJelajahi instanceof ViewGroup)) return;
		ViewGroup jelajahiGroup = (ViewGroup) pageJelajahi;
		jelajahiGroup.removeAllViews();
		jelajahiGroup.setBackgroundColor(Color.parseColor("#0B0C10"));
		jelajahiGroup.setPadding(0, 0, 0, 0);
		float d = getResources().getDisplayMetrics().density;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		root.setPadding(0, statusH + (int) (12 * d), 0, 0);

		// Header: hanya Jelajahi (22sp bold sama seperti Pustaka) + pill Filter
		LinearLayout headerRow = new LinearLayout(this);
		headerRow.setOrientation(LinearLayout.HORIZONTAL);
		headerRow.setGravity(Gravity.CENTER_VERTICAL);
		headerRow.setPadding((int) (16 * d), 0, (int) (16 * d), 0);
		LinearLayout.LayoutParams hrLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (44 * d)
		);
		hrLp.bottomMargin = (int) (10 * d);
		headerRow.setLayoutParams(hrLp);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Jelajahi");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		LinearLayout pillFilter = buildPustakaHeaderPill(R.drawable.ic_filter, "Filter", d);
		if (pillFilter.getLayoutParams() instanceof LinearLayout.LayoutParams) {
			((LinearLayout.LayoutParams) pillFilter.getLayoutParams()).rightMargin = 0;
		}
		pillFilter.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				startActivity(new Intent(MainActivity.this, AdvancedSearchActivity.class));
			}
		});

		headerRow.addView(tvTitle);
		headerRow.addView(pillFilter);
		root.addView(headerRow);

		// Scrollable body
		jelajahiScrollView = new NestedScrollView(this);
		jelajahiScrollView.setFillViewport(true);
		jelajahiScrollView.setVerticalScrollBarEnabled(false);
		jelajahiScrollView.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
		));

		jelajahiContentContainer = new LinearLayout(this);
		jelajahiContentContainer.setOrientation(LinearLayout.VERTICAL);
		jelajahiContentContainer.setPadding(0, 0, 0, (int) (140 * d));

		// 3 Pilihan: For You, Genres, Populer
		LinearLayout modeRow = new LinearLayout(this);
		modeRow.setOrientation(LinearLayout.HORIZONTAL);
		modeRow.setPadding((int) (16 * d), 0, (int) (16 * d), (int) (12 * d));
		jelajahiModePills.clear();
		String[][] modes = {
			{"For You", "for_you"},
			{"Genres", "genres"},
			{"Populer", "populer"}
		};
		for (int i = 0; i < modes.length; i++) {
			final String mLabel = modes[i][0];
			final String mKey = modes[i][1];
			TextView pill = new TextView(this);
			pill.setText(mLabel);
			pill.setTag(mKey);
			pill.setGravity(Gravity.CENTER);
			pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			pill.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
			pill.setPadding((int) (16 * d), 0, (int) (16 * d), 0);
			LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, (int) (36 * d)
			);
			if (i < modes.length - 1) pLp.rightMargin = (int) (8 * d);
			pill.setLayoutParams(pLp);
			pill.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					activeJelajahiMode = mKey;
					if (!"genres".equals(mKey)) activeJelajahiFilter = "all";
					updateJelajahiChipVisuals();
					renderJelajahiGrid();
				}
			});
			jelajahiModePills.add(pill);
			modeRow.addView(pill);
		}
		jelajahiContentContainer.addView(modeRow);

		// Sub-chip genre saat mode Genres dipilih
		jelajahiGenreRowWrap = new LinearLayout(this);
		jelajahiGenreRowWrap.setOrientation(LinearLayout.VERTICAL);
		jelajahiGenreRowWrap.setVisibility(View.GONE);
		HorizontalScrollView chipScroll = new HorizontalScrollView(this);
		chipScroll.setHorizontalScrollBarEnabled(false);
		LinearLayout.LayoutParams csLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		csLp.bottomMargin = (int) (12 * d);
		chipScroll.setLayoutParams(csLp);
		LinearLayout chipRow = new LinearLayout(this);
		chipRow.setOrientation(LinearLayout.HORIZONTAL);
		chipRow.setPadding((int) (16 * d), 0, (int) (16 * d), 0);
		jelajahiChipViews.clear();
		String[][] genreFilters = {
			{"Semua", "all"}, {"Kultivasi", "cultivation"}, {"Action", "action"},
			{"Fantasy", "fantasy"}, {"Romantis", "romance"}, {"Komedi", "comedy"}, {"Misteri", "mystery"}
		};
		for (String[] gf : genreFilters) {
			final String gKey = gf[1];
			TextView chip = new TextView(this);
			chip.setText(gf[0]);
			chip.setTag(gKey);
			chip.setGravity(Gravity.CENTER);
			chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			chip.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
			chip.setPadding((int) (14 * d), 0, (int) (14 * d), 0);
			LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, (int) (32 * d)
			);
			cLp.rightMargin = (int) (8 * d);
			chip.setLayoutParams(cLp);
			chip.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					activeJelajahiFilter = gKey;
					updateJelajahiChipVisuals();
					renderJelajahiGrid();
				}
			});
			jelajahiChipViews.add(chip);
			chipRow.addView(chip);
		}
		chipScroll.addView(chipRow);
		jelajahiGenreRowWrap.addView(chipScroll);
		jelajahiContentContainer.addView(jelajahiGenreRowWrap);

		// Skeleton loading placeholder
		jelajahiSkeletonHelper = new SkeletonPlaceholderHelper();
		jelajahiSkeletonView = jelajahiSkeletonHelper.createDetailSkeleton(this);
		jelajahiSkeletonView.setVisibility(View.GONE);
		jelajahiContentContainer.addView(jelajahiSkeletonView);

		// Slider sama seperti Home tanpa blur di belakangnya
		recyclerJelajahiHero = new RecyclerView(this);
		recyclerJelajahiHero.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
		recyclerJelajahiHero.setNestedScrollingEnabled(false);
		LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (228 * d)
		);
		heroLp.leftMargin = (int) (16 * d);
		heroLp.rightMargin = (int) (16 * d);
		recyclerJelajahiHero.setLayoutParams(heroLp);
		new androidx.recyclerview.widget.PagerSnapHelper().attachToRecyclerView(recyclerJelajahiHero);
		recyclerJelajahiHero.addOnScrollListener(new RecyclerView.OnScrollListener() {
			@Override public void onScrollStateChanged(@NonNull RecyclerView rv, int newState) {
				if (newState == RecyclerView.SCROLL_STATE_IDLE) syncJelajahiHeroDots();
			}
			@Override public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
				syncJelajahiHeroDots();
			}
		});
		jelajahiContentContainer.addView(recyclerJelajahiHero);

		jelajahiHeroDots = new LinearLayout(this);
		jelajahiHeroDots.setOrientation(LinearLayout.HORIZONTAL);
		jelajahiHeroDots.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		dotLp.topMargin = (int) (10 * d);
		dotLp.bottomMargin = (int) (18 * d);
		jelajahiHeroDots.setLayoutParams(dotLp);
		jelajahiContentContainer.addView(jelajahiHeroDots);

		// Kolom pencarian di bawah slider Jelajahi -> buka DonghuaSearchActivity
		LinearLayout jelajahiSearchBar = new LinearLayout(this);
		jelajahiSearchBar.setOrientation(LinearLayout.HORIZONTAL);
		jelajahiSearchBar.setGravity(Gravity.CENTER_VERTICAL);
		jelajahiSearchBar.setPadding((int) (14 * d), 0, (int) (14 * d), 0);
		LinearLayout.LayoutParams jsbLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (44 * d)
		);
		jsbLp.setMargins((int) (16 * d), 0, (int) (16 * d), (int) (14 * d));
		jelajahiSearchBar.setLayoutParams(jsbLp);
		GradientDrawable jsbBg = new GradientDrawable();
		jsbBg.setColor(Color.parseColor("#141720"));
		jsbBg.setCornerRadius(999f);
		jsbBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1AFFFFFF"));
		jelajahiSearchBar.setBackground(jsbBg);

		ImageView ivJSearch = new ImageView(this);
		LinearLayout.LayoutParams ijsLp = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
		ijsLp.rightMargin = (int) (10 * d);
		ivJSearch.setLayoutParams(ijsLp);
		ivJSearch.setImageResource(R.drawable.ic_search);
		ivJSearch.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);

		TextView tvJSearch = new TextView(this);
		tvJSearch.setText("Cari donghua...");
		tvJSearch.setTextColor(Color.parseColor("#64748B"));
		tvJSearch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tvJSearch.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);

		jelajahiSearchBar.addView(ivJSearch);
		jelajahiSearchBar.addView(tvJSearch);
		jelajahiSearchBar.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				startActivity(new Intent(MainActivity.this, DonghuaSearchActivity.class));
			}
		});
		jelajahiContentContainer.addView(jelajahiSearchBar);

		// Section: Paling Banyak Disukai (1 horizontal + 10 vertical)
		jelajahiContentContainer.addView(buildJelajahiSectionTitle("Paling Banyak Disukai", d));
		jelajahiLikedContainer = new LinearLayout(this);
		jelajahiLikedContainer.setOrientation(LinearLayout.VERTICAL);
		jelajahiLikedContainer.setPadding((int) (16 * d), 0, (int) (16 * d), (int) (12 * d));
		jelajahiContentContainer.addView(jelajahiLikedContainer);

		// Section: Siap Maraton
		jelajahiContentContainer.addView(buildJelajahiSectionTitle("Siap Maraton", d));
		rvJelajahiMaraton = buildJelajahiHorizontalRecycler(d);
		jelajahiContentContainer.addView(rvJelajahiMaraton);

		// Section: Film Populer
		jelajahiContentContainer.addView(buildJelajahiSectionTitle("Film Populer", d));
		rvJelajahiFilm = buildJelajahiHorizontalRecycler(d);
		jelajahiContentContainer.addView(rvJelajahiFilm);

		// Section: Jelajah Tahun Rilis (terbaru sampai 5 tahun kebelakang)
		jelajahiContentContainer.addView(buildJelajahiSectionTitle("Jelajah Tahun Rilis", d));
		jelajahiContentContainer.addView(buildJelajahiYearGrid(d));

		// Section: Paling Banyak Disimpan
		jelajahiContentContainer.addView(buildJelajahiSectionTitle("Paling Banyak Disimpan", d));
		rvJelajahiSaved = buildJelajahiHorizontalRecycler(d);
		jelajahiContentContainer.addView(rvJelajahiSaved);

		// Section: Paling Banyak Ditonton
		jelajahiContentContainer.addView(buildJelajahiSectionTitle("Paling Banyak Ditonton", d));
		rvJelajahiWatched = buildJelajahiHorizontalRecycler(d);
		jelajahiContentContainer.addView(rvJelajahiWatched);

		jelajahiScrollView.addView(jelajahiContentContainer);
		root.addView(jelajahiScrollView);
		jelajahiGroup.addView(root);
		updateJelajahiChipVisuals();
	}

	private TextView buildJelajahiSectionTitle(String title, float d) {
		TextView tv = new TextView(this);
		tv.setText(title);
		tv.setTextColor(Color.WHITE);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
		tv.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tv.setPadding((int) (16 * d), (int) (10 * d), (int) (16 * d), (int) (10 * d));
		return tv;
	}

	private RecyclerView buildJelajahiHorizontalRecycler(float d) {
		RecyclerView rv = new RecyclerView(this);
		rv.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
		rv.setNestedScrollingEnabled(false);
		rv.setClipToPadding(false);
		rv.setPadding((int) (16 * d), 0, (int) (16 * d), (int) (14 * d));
		rv.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		return rv;
	}

	private LinearLayout buildJelajahiYearGrid(float d) {
		LinearLayout grid = new LinearLayout(this);
		grid.setOrientation(LinearLayout.VERTICAL);
		grid.setPadding((int) (16 * d), (int) (2 * d), (int) (16 * d), (int) (16 * d));
		int nowYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);
		int accent = ThemeAccentHelper.getPrimaryColor(this);
		int accentSoftBg = Color.argb(46, Color.red(accent), Color.green(accent), Color.blue(accent));
		int accentStroke = Color.argb(110, Color.red(accent), Color.green(accent), Color.blue(accent));
		for (int r = 0; r < 2; r++) {
			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			if (r == 0) rLp.bottomMargin = (int) (10 * d);
			row.setLayoutParams(rLp);
			for (int c = 0; c < 3; c++) {
				int idx = r * 3 + c;
				final String yStr = String.valueOf(nowYear - idx);
				final boolean isLatest = (idx == 0);

				LinearLayout card = new LinearLayout(this);
				card.setOrientation(LinearLayout.VERTICAL);
				card.setGravity(Gravity.CENTER_VERTICAL);
				card.setPadding((int) (13 * d), (int) (12 * d), (int) (12 * d), (int) (12 * d));
				LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, (int) (78 * d), 1f);
				if (c < 2) cLp.rightMargin = (int) (10 * d);
				card.setLayoutParams(cLp);

				GradientDrawable bg = new GradientDrawable(
					GradientDrawable.Orientation.TL_BR,
					isLatest
						? new int[]{accentSoftBg, Color.parseColor("#121724")}
						: new int[]{Color.parseColor("#1B2130"), Color.parseColor("#11151F")}
				);
				bg.setCornerRadius(16 * d);
				bg.setStroke(Math.max(1, (int) (1 * d)), isLatest ? accentStroke : Color.parseColor("#1FFFFFFF"));
				card.setBackground(bg);

				LinearLayout topRow = new LinearLayout(this);
				topRow.setOrientation(LinearLayout.HORIZONTAL);
				topRow.setGravity(Gravity.CENTER_VERTICAL);

				View dot = new View(this);
				LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams((int) (6 * d), (int) (6 * d));
				dotLp.rightMargin = (int) (6 * d);
				dot.setLayoutParams(dotLp);
				GradientDrawable dotBg = new GradientDrawable();
				dotBg.setShape(GradientDrawable.OVAL);
				dotBg.setColor(isLatest ? accent : Color.parseColor("#64748B"));
				dot.setBackground(dotBg);

				TextView tvTag = new TextView(this);
				tvTag.setText(isLatest ? "TERBARU" : (idx == 1 ? "POPULER" : "ARSIP"));
				tvTag.setTextColor(isLatest ? accent : Color.parseColor("#94A3B8"));
				tvTag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.2f);
				tvTag.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
				tvTag.setLetterSpacing(0.08f);

				topRow.addView(dot);
				topRow.addView(tvTag);

				TextView tvYear = new TextView(this);
				tvYear.setText(yStr);
				tvYear.setTextColor(Color.WHITE);
				tvYear.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
				tvYear.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
				LinearLayout.LayoutParams yLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				yLp.topMargin = (int) (3 * d);
				tvYear.setLayoutParams(yLp);

				TextView tvSub = new TextView(this);
				tvSub.setText("Lihat koleksi  ›");
				tvSub.setTextColor(isLatest ? Color.parseColor("#CBD5E1") : Color.parseColor("#64748B"));
				tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
				tvSub.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
				LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				sLp.topMargin = (int) (1 * d);
				tvSub.setLayoutParams(sLp);

				card.addView(topRow);
				card.addView(tvYear);
				card.addView(tvSub);
				card.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						Intent i = new Intent(MainActivity.this, AdvancedSearchActivity.class);
						i.putExtra("year", yStr);
						startActivity(i);
					}
				});
				row.addView(card);
			}
			grid.addView(row);
		}
		return grid;
	}

	private void syncJelajahiHeroDots() {
		if (recyclerJelajahiHero == null || jelajahiHeroDots == null) return;
		int realCount = getHeroRealCount();
		if (realCount <= 0) {
			jelajahiHeroDots.removeAllViews();
			return;
		}
		LinearLayoutManager lm = (LinearLayoutManager) recyclerJelajahiHero.getLayoutManager();
		int pos = lm != null ? lm.findFirstCompletelyVisibleItemPosition() : 0;
		if (pos < 0 && lm != null) pos = lm.findFirstVisibleItemPosition();
		int activeIdx = pos >= 0 ? (pos % realCount) : 0;

		float d = getResources().getDisplayMetrics().density;
		int accent = ThemeAccentHelper.getPrimaryColor(this);
		if (jelajahiHeroDots.getChildCount() != realCount) {
			jelajahiHeroDots.removeAllViews();
			for (int i = 0; i < realCount; i++) {
				View dot = new View(this);
				LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) (6 * d), (int) (6 * d));
				lp.setMargins((int) (3 * d), 0, (int) (3 * d), 0);
				dot.setLayoutParams(lp);
				jelajahiHeroDots.addView(dot);
			}
		}
		for (int i = 0; i < realCount; i++) {
			View dot = jelajahiHeroDots.getChildAt(i);
			boolean active = (i == activeIdx);
			LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) dot.getLayoutParams();
			lp.width = active ? (int) (18 * d) : (int) (6 * d);
			lp.height = (int) (6 * d);
			dot.setLayoutParams(lp);
			GradientDrawable dg = new GradientDrawable();
			dg.setCornerRadius(999f);
			dg.setColor(active ? accent : Color.parseColor("#44FFFFFF"));
			dot.setBackground(dg);
		}
	}

	private void updateJelajahiChipVisuals() {
		float d = getResources().getDisplayMetrics().density;
		int accent = ThemeAccentHelper.getPrimaryColor(this);
		for (TextView pill : jelajahiModePills) {
			if (pill == null) continue;
			boolean sel = activeJelajahiMode.equals(pill.getTag());
			GradientDrawable bg = new GradientDrawable();
			bg.setCornerRadius(999f);
			if (sel) {
				bg.setColor(accent);
				pill.setTextColor(Color.WHITE);
			} else {
				bg.setColor(Color.parseColor("#141720"));
				bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
				pill.setTextColor(Color.parseColor("#94A3B8"));
			}
			pill.setBackground(bg);
		}
		if (jelajahiGenreRowWrap != null) {
			jelajahiGenreRowWrap.setVisibility("genres".equals(activeJelajahiMode) ? View.VISIBLE : View.GONE);
		}
		for (TextView chip : jelajahiChipViews) {
			if (chip == null) continue;
			boolean selected = activeJelajahiFilter.equals(chip.getTag());
			GradientDrawable bg = new GradientDrawable();
			bg.setCornerRadius(999f);
			if (selected) {
				bg.setColor(accent);
				chip.setTextColor(Color.WHITE);
			} else {
				bg.setColor(Color.parseColor("#141720"));
				chip.setTextColor(Color.parseColor("#94A3B8"));
			}
			chip.setBackground(bg);
		}
	}

	private void renderJelajahiGrid() {
		if (jelajahiContentContainer == null) return;
		ArrayList<HashMap<String, Object>> source = (fullCatalogList != null && !fullCatalogList.isEmpty())
			? fullCatalogList : listMap;
		if (source == null || source.isEmpty()) {
			if (jelajahiSkeletonView != null) {
				jelajahiSkeletonView.setVisibility(View.VISIBLE);
				if (jelajahiSkeletonHelper != null) jelajahiSkeletonHelper.start();
			}
			return;
		}
		if (jelajahiSkeletonView != null) jelajahiSkeletonView.setVisibility(View.GONE);
		if (jelajahiSkeletonHelper != null) jelajahiSkeletonHelper.stop();

		// Slider (reuse HeroSliderAdapter without blur)
		if (recyclerJelajahiHero != null && getHeroRealCount() > 0) {
			if (recyclerJelajahiHero.getAdapter() == null) {
				recyclerJelajahiHero.setAdapter(new HeroSliderAdapter());
				int rc = getHeroRealCount();
				if (rc > 1) {
					int mid = (Integer.MAX_VALUE / 2) - ((Integer.MAX_VALUE / 2) % rc);
					recyclerJelajahiHero.scrollToPosition(mid);
				}
			} else {
				recyclerJelajahiHero.getAdapter().notifyDataSetChanged();
			}
			syncJelajahiHeroDots();
		}

		// Filter base sesuai pilihan For You / Genres / Populer
		ArrayList<HashMap<String, Object>> base = new ArrayList<>();
		for (HashMap<String, Object> item : source) {
			if (item == null) continue;
			if ("genres".equals(activeJelajahiMode) && !"all".equals(activeJelajahiFilter)) {
				String meta = (safeStr(item, "genres", "") + " " + safeStr(item, "title", "") + " " + safeStr(item, "synopsis", "")).toLowerCase(Locale.US);
				if ("cultivation".equals(activeJelajahiFilter) && !(meta.contains("kultivasi") || meta.contains("cultivation") || meta.contains("immortal"))) continue;
				else if ("romance".equals(activeJelajahiFilter) && !(meta.contains("romance") || meta.contains("romantis"))) continue;
				else if ("comedy".equals(activeJelajahiFilter) && !(meta.contains("comedy") || meta.contains("komedi"))) continue;
				else if ("mystery".equals(activeJelajahiFilter) && !(meta.contains("mystery") || meta.contains("misteri"))) continue;
				else if (!"cultivation".equals(activeJelajahiFilter) && !"romance".equals(activeJelajahiFilter)
					&& !"comedy".equals(activeJelajahiFilter) && !"mystery".equals(activeJelajahiFilter)
					&& !meta.contains(activeJelajahiFilter)) continue;
			}
			base.add(item);
		}
		if (base.isEmpty()) base.addAll(source);

		if ("populer".equals(activeJelajahiMode)) {
			java.util.Collections.sort(base, new java.util.Comparator<HashMap<String, Object>>() {
				@Override public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
					return Long.compare(parseJelajahiNum(b.get("views")), parseJelajahiNum(a.get("views")));
				}
			});
		}

		// Paling Banyak Disukai: 1 horizontal + 10 vertical (dari jumlah like likes_total)
		ArrayList<HashMap<String, Object>> liked = new ArrayList<>(base);
		java.util.Collections.sort(liked, new java.util.Comparator<HashMap<String, Object>>() {
			@Override public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
				long lDiff = Long.compare(getLikeCountForItem(b), getLikeCountForItem(a));
				if (lDiff != 0) return (int) lDiff;
				return Double.compare(parseJelajahiDouble(b.get("rating")), parseJelajahiDouble(a.get("rating")));
			}
		});
		renderJelajahiLikedSection(liked);

		// Siap Maraton
		ArrayList<HashMap<String, Object>> maraton = new ArrayList<>();
		for (HashMap<String, Object> it : base) {
			String st = safeStr(it, "status", "").toLowerCase(Locale.US);
			long epN = parseJelajahiNum(it.get("episode"));
			if (st.contains("completed") || st.contains("tamat") || epN >= 24) maraton.add(it);
		}
		if (maraton.isEmpty()) maraton.addAll(base);
		bindSectionLikePopularToday(rvJelajahiMaraton, new ArrayList<>(maraton.subList(0, Math.min(12, maraton.size()))));

		// Film Populer
		ArrayList<HashMap<String, Object>> films = new ArrayList<>();
		for (HashMap<String, Object> it : base) {
			String m = (safeStr(it, "type", "") + " " + safeStr(it, "title", "") + " " + safeStr(it, "genres", "")).toLowerCase(Locale.US);
			if (m.contains("movie") || m.contains("film")) films.add(it);
		}
		if (films.isEmpty()) films.addAll(base);
		bindSectionLikePopularToday(rvJelajahiFilm, new ArrayList<>(films.subList(0, Math.min(12, films.size()))));

		// Paling Banyak Disimpan
		ArrayList<HashMap<String, Object>> saved = new ArrayList<>(base);
		java.util.Collections.sort(saved, new java.util.Comparator<HashMap<String, Object>>() {
			@Override public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
				long sDiff = Long.compare(parseJelajahiNum(b.get("favorites")), parseJelajahiNum(a.get("favorites")));
				if (sDiff != 0) return (int) sDiff;
				return Double.compare(parseJelajahiDouble(b.get("rating")), parseJelajahiDouble(a.get("rating")));
			}
		});
		bindSectionLikePopularToday(rvJelajahiSaved, new ArrayList<>(saved.subList(0, Math.min(12, saved.size()))));

		// Paling Banyak Ditonton (ambil dari Populer di Dongflix)
		ArrayList<HashMap<String, Object>> watched = sortCatalogByViews(base, viewsTotalMap, viewsDailyMap);
		bindSectionLikePopularToday(rvJelajahiWatched, new ArrayList<>(watched.subList(0, Math.min(12, watched.size()))));
	}

	private void renderJelajahiLikedSection(ArrayList<HashMap<String, Object>> liked) {
		if (jelajahiLikedContainer == null) return;
		jelajahiLikedContainer.removeAllViews();
		if (liked == null || liked.isEmpty()) return;
		float d = getResources().getDisplayMetrics().density;
		int accent = ThemeAccentHelper.getPrimaryColor(this);

		// 1 Horizontal featured card
		final HashMap<String, Object> top = liked.get(0);
		final String topSlug = safeStr(top, "slug", "");
		LinearLayout feat = new LinearLayout(this);
		feat.setOrientation(LinearLayout.HORIZONTAL);
		feat.setGravity(Gravity.CENTER_VERTICAL);
		feat.setPadding((int) (10 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
		LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		fLp.bottomMargin = (int) (12 * d);
		feat.setLayoutParams(fLp);
		GradientDrawable fBg = new GradientDrawable();
		fBg.setColor(Color.parseColor("#141720"));
		fBg.setCornerRadius(14 * d);
		fBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		feat.setBackground(fBg);

		CardView fCard = new CardView(this);
		fCard.setRadius(10 * d);
		fCard.setCardElevation(0f);
		LinearLayout.LayoutParams fcLp = new LinearLayout.LayoutParams((int) (88 * d), (int) (122 * d));
		fcLp.rightMargin = (int) (12 * d);
		fCard.setLayoutParams(fcLp);
		ImageView fImg = new ImageView(this);
		fImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
		fCard.addView(fImg, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		String covTop = safeStr(top, "cover", "");
		if (covTop.isEmpty()) covTop = safeStr(top, "poster", "");
		if (!covTop.isEmpty() && !isFinishing() && !isDestroyed()) {
			Glide.with(this).load(Uri.parse(covTop)).placeholder(R.drawable.default_image).error(R.drawable.default_image).into(fImg);
		} else {
			fImg.setImageResource(R.drawable.default_image);
		}

		LinearLayout fCol = new LinearLayout(this);
		fCol.setOrientation(LinearLayout.VERTICAL);
		fCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvRank1 = new TextView(this);
		tvRank1.setText("#1 Paling Disukai");
		tvRank1.setTextColor(accent);
		tvRank1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvRank1.setTypeface(FontHelper.getBold(this), Typeface.BOLD);

		TextView tvTopTitle = new TextView(this);
		tvTopTitle.setText(cleanText(safeStr(top, "title", "Donghua")));
		tvTopTitle.setTextColor(Color.WHITE);
		tvTopTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvTopTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvTopTitle.setMaxLines(2);
		tvTopTitle.setEllipsize(TextUtils.TruncateAt.END);
		LinearLayout.LayoutParams ttLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		ttLp.topMargin = (int) (4 * d);
		tvTopTitle.setLayoutParams(ttLp);

		TextView tvTopMeta = new TextView(this);
		String epTop = safeStr(top, "episode", "");
		long topLikes = getLikeCountForItem(top);
		String rtTop = safeStr(top, "rating", "");
		String topMetaText = topLikes > 0
			? ("♥ " + topLikes + " suka" + (epTop.isEmpty() ? "" : " • " + epTop))
			: ((epTop.isEmpty() ? "" : epTop + " • ") + (rtTop.isEmpty() ? "Donghua" : "★ " + rtTop));
		tvTopMeta.setText(topMetaText);
		tvTopMeta.setTextColor(Color.parseColor("#94A3B8"));
		tvTopMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		LinearLayout.LayoutParams tmLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		tmLp.topMargin = (int) (6 * d);
		tvTopMeta.setLayoutParams(tmLp);

		fCol.addView(tvRank1);
		fCol.addView(tvTopTitle);
		fCol.addView(tvTopMeta);
		feat.addView(fCard);
		feat.addView(fCol);
		feat.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (topSlug.isEmpty()) return;
				openDetailBySlug(topSlug);
			}
		});
		jelajahiLikedContainer.addView(feat);

		// 10 Vertical items
		int verticalMax = Math.min(liked.size(), 11);
		for (int idx = 1; idx < verticalMax; idx++) {
			final HashMap<String, Object> item = liked.get(idx);
			final String slug = safeStr(item, "slug", "");
			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rLp.bottomMargin = (int) (10 * d);
			row.setLayoutParams(rLp);

			TextView tvNum = new TextView(this);
			tvNum.setText(String.valueOf(idx + 1));
			tvNum.setTextColor(Color.parseColor("#94A3B8"));
			tvNum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
			tvNum.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
			tvNum.setGravity(Gravity.CENTER);
			tvNum.setLayoutParams(new LinearLayout.LayoutParams((int) (26 * d), ViewGroup.LayoutParams.WRAP_CONTENT));

			CardView thumbCard = new CardView(this);
			thumbCard.setRadius(8 * d);
			thumbCard.setCardElevation(0f);
			LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams((int) (52 * d), (int) (70 * d));
			tcLp.leftMargin = (int) (6 * d);
			tcLp.rightMargin = (int) (12 * d);
			thumbCard.setLayoutParams(tcLp);
			ImageView iv = new ImageView(this);
			iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
			thumbCard.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			String cov = safeStr(item, "cover", "");
			if (cov.isEmpty()) cov = safeStr(item, "poster", "");
			if (!cov.isEmpty() && !isFinishing() && !isDestroyed()) {
				Glide.with(this).load(Uri.parse(cov)).placeholder(R.drawable.default_image).error(R.drawable.default_image).into(iv);
			} else {
				iv.setImageResource(R.drawable.default_image);
			}

			LinearLayout col = new LinearLayout(this);
			col.setOrientation(LinearLayout.VERTICAL);
			col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			TextView tvT = new TextView(this);
			tvT.setText(cleanText(safeStr(item, "title", "Donghua")));
			tvT.setTextColor(Color.WHITE);
			tvT.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			tvT.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
			tvT.setMaxLines(2);
			tvT.setEllipsize(TextUtils.TruncateAt.END);

			TextView tvSub = new TextView(this);
			String ep = safeStr(item, "episode", "");
			long itemLikes = getLikeCountForItem(item);
			String rt = safeStr(item, "rating", "");
			String subText = itemLikes > 0
				? ("♥ " + itemLikes + " suka" + (ep.isEmpty() ? "" : " • " + ep))
				: ((ep.isEmpty() ? "" : ep + " • ") + (rt.isEmpty() ? safeStr(item, "status", "Donghua") : "★ " + rt));
			tvSub.setText(subText);
			tvSub.setTextColor(Color.parseColor("#64748B"));
			tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			sLp.topMargin = (int) (3 * d);
			tvSub.setLayoutParams(sLp);

			col.addView(tvT);
			col.addView(tvSub);
			row.addView(tvNum);
			row.addView(thumbCard);
			row.addView(col);
			row.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					if (slug.isEmpty()) return;
					openDetailBySlug(slug);
				}
			});
			jelajahiLikedContainer.addView(row);
		}
	}

	private long parseJelajahiNum(Object o) {
		if (o == null) return 0L;
		try {
			String s = String.valueOf(o).replaceAll("[^0-9]", "");
			return s.isEmpty() ? 0L : Long.parseLong(s);
		} catch (Exception e) {
			return 0L;
		}
	}

	private double parseJelajahiDouble(Object o) {
		if (o == null) return 0d;
		try {
			return Double.parseDouble(String.valueOf(o).trim().replace(",", "."));
		} catch (Exception e) {
			return 0d;
		}
	}

	private void setupPustakaSection() {
		View pageFavorite = findViewById(R.id.layout_favorite);
		if (!(pageFavorite instanceof ViewGroup)) return;
		ViewGroup favGroup = (ViewGroup) pageFavorite;
		favGroup.removeAllViews();
		favGroup.setBackgroundColor(Color.parseColor("#0B0C10"));
		favGroup.setPadding(0, 0, 0, 0);
		if (favGroup.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
			ViewGroup.MarginLayoutParams pLp = (ViewGroup.MarginLayoutParams) favGroup.getLayoutParams();
			pLp.leftMargin = 0;
			pLp.rightMargin = 0;
			favGroup.setLayoutParams(pLp);
		}
		float d = getResources().getDisplayMetrics().density;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		root.setPadding(0, statusH + (int) (12 * d), 0, 0);

		pustakaHeaderRow = new LinearLayout(this);
		pustakaHeaderRow.setOrientation(LinearLayout.HORIZONTAL);
		pustakaHeaderRow.setGravity(Gravity.CENTER_VERTICAL);
		pustakaHeaderRow.setPadding((int) (16 * d), 0, (int) (16 * d), 0);
		LinearLayout.LayoutParams hrLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (44 * d)
		);
		hrLp.bottomMargin = (int) (10 * d);
		pustakaHeaderRow.setLayoutParams(hrLp);

		tvPustakaTitle = new TextView(this);
		tvPustakaTitle.setText("Pustaka");
		tvPustakaTitle.setTextColor(Color.WHITE);
		tvPustakaTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
		tvPustakaTitle.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
		tvPustakaTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		pustakaHeaderRow.addView(tvPustakaTitle);

		pustakaPillsRow = new LinearLayout(this);
		pustakaPillsRow.setOrientation(LinearLayout.HORIZONTAL);
		pustakaPillsRow.setGravity(Gravity.CENTER_VERTICAL);

		LinearLayout pillSearch = buildPustakaHeaderPill(R.drawable.ic_search, "Cari", d);
		pillSearch.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				setPustakaSearchOpen(true);
			}
		});

		LinearLayout pillDownload = buildPustakaHeaderPill(R.drawable.ic_download, "Unduhan", d);
		if (pillDownload.getLayoutParams() instanceof LinearLayout.LayoutParams) {
			((LinearLayout.LayoutParams) pillDownload.getLayoutParams()).rightMargin = 0;
		}
		pillDownload.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				startActivity(new Intent(MainActivity.this, DownloadsActivity.class));
			}
		});

		pustakaPillsRow.addView(pillSearch);
		pustakaPillsRow.addView(pillDownload);
		pustakaHeaderRow.addView(pustakaPillsRow);

		pustakaSearchBar = new LinearLayout(this);
		pustakaSearchBar.setOrientation(LinearLayout.HORIZONTAL);
		pustakaSearchBar.setGravity(Gravity.CENTER_VERTICAL);
		pustakaSearchBar.setPadding((int) (14 * d), 0, (int) (10 * d), 0);
		pustakaSearchBar.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (40 * d)
		));
		GradientDrawable sbBg = new GradientDrawable();
		sbBg.setColor(Color.parseColor("#141720"));
		sbBg.setCornerRadius(999f);
		sbBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1FFFFFFF"));
		pustakaSearchBar.setBackground(sbBg);
		pustakaSearchBar.setVisibility(View.GONE);

		ImageView ivSbIcon = new ImageView(this);
		LinearLayout.LayoutParams sbiLp = new LinearLayout.LayoutParams((int) (17 * d), (int) (17 * d));
		sbiLp.rightMargin = (int) (8 * d);
		ivSbIcon.setLayoutParams(sbiLp);
		ivSbIcon.setImageResource(R.drawable.ic_search);
		ivSbIcon.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);

		inputPustakaSearch = new EditText(this);
		inputPustakaSearch.setHint("Cari di pustaka...");
		inputPustakaSearch.setHintTextColor(Color.parseColor("#64748B"));
		inputPustakaSearch.setTextColor(Color.WHITE);
		inputPustakaSearch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		inputPustakaSearch.setBackgroundColor(Color.TRANSPARENT);
		inputPustakaSearch.setSingleLine(true);
		inputPustakaSearch.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
		inputPustakaSearch.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) {
				pustakaSearchQuery = s != null ? s.toString().trim() : "";
				renderActivePustakaTab();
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
			@Override
			public void onClick(View v) {
				setPustakaSearchOpen(false);
			}
		});

		pustakaSearchBar.addView(ivSbIcon);
		pustakaSearchBar.addView(inputPustakaSearch);
		pustakaSearchBar.addView(btnCloseSearch);
		pustakaHeaderRow.addView(pustakaSearchBar);

		pustakaSelectionBar = new LinearLayout(this);
		pustakaSelectionBar.setOrientation(LinearLayout.HORIZONTAL);
		pustakaSelectionBar.setGravity(Gravity.CENTER_VERTICAL);
		pustakaSelectionBar.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (40 * d)
		));
		pustakaSelectionBar.setVisibility(View.GONE);

		TextView btnCloseSelection = new TextView(this);
		btnCloseSelection.setText("✕");
		btnCloseSelection.setTextColor(Color.WHITE);
		btnCloseSelection.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnCloseSelection.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams cselLp = new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d));
		cselLp.rightMargin = (int) (10 * d);
		btnCloseSelection.setLayoutParams(cselLp);
		GradientDrawable cselBg = new GradientDrawable();
		cselBg.setShape(GradientDrawable.OVAL);
		cselBg.setColor(Color.parseColor("#141720"));
		btnCloseSelection.setBackground(cselBg);
		btnCloseSelection.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { exitPustakaSelectionMode(); }
		});

		tvPustakaSelectedCount = new TextView(this);
		tvPustakaSelectedCount.setText("0 dipilih");
		tvPustakaSelectedCount.setTextColor(Color.WHITE);
		tvPustakaSelectedCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvPustakaSelectedCount.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvPustakaSelectedCount.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		FrameLayout btnDeleteSelected = new FrameLayout(this);
		LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (40 * d));
		btnDeleteSelected.setLayoutParams(delLp);
		GradientDrawable delBg = new GradientDrawable();
		delBg.setShape(GradientDrawable.OVAL);
		delBg.setColor(Color.parseColor("#2A181B"));
		btnDeleteSelected.setBackground(delBg);
		ImageView ivDel = new ImageView(this);
		ivDel.setLayoutParams(new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.CENTER));
		ivDel.setImageResource(R.drawable.ic_delete);
		ivDel.setColorFilter(Color.parseColor("#FCA5A5"), PorterDuff.Mode.SRC_IN);
		btnDeleteSelected.addView(ivDel);
		btnDeleteSelected.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { deleteSelectedPustakaItems(); }
		});

		pustakaSelectionBar.addView(btnCloseSelection);
		pustakaSelectionBar.addView(tvPustakaSelectedCount);
		pustakaSelectionBar.addView(btnDeleteSelected);
		pustakaHeaderRow.addView(pustakaSelectionBar);

		root.addView(pustakaHeaderRow);
		tabPustakaRiwayat = null;
		tabPustakaDaftarku = null;
		tabPustakaUnduhan = null;
		textPustakaCountBadge = null;
		layoutPustakaEmptyState = new LinearLayout(this);
		layoutPustakaEmptyState.setOrientation(LinearLayout.VERTICAL);
		layoutPustakaEmptyState.setGravity(Gravity.CENTER);
		layoutPustakaEmptyState.setPadding((int) (24 * d), (int) (48 * d), (int) (24 * d), (int) (120 * d));
		layoutPustakaEmptyState.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		layoutPustakaEmptyState.setVisibility(View.GONE);
		textPustakaEmptyTitle = new TextView(this);
		textPustakaEmptyTitle.setTextColor(Color.WHITE);
		textPustakaEmptyTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
		textPustakaEmptyTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		textPustakaEmptyTitle.setGravity(Gravity.CENTER);
		textPustakaEmptyDesc = new TextView(this);
		textPustakaEmptyDesc.setTextColor(Color.parseColor("#64748B"));
		textPustakaEmptyDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
		textPustakaEmptyDesc.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		textPustakaEmptyDesc.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams eDescLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		eDescLp.topMargin = (int) (6 * d);
		textPustakaEmptyDesc.setLayoutParams(eDescLp);
		layoutPustakaEmptyState.addView(textPustakaEmptyTitle);
		layoutPustakaEmptyState.addView(textPustakaEmptyDesc);
		root.addView(layoutPustakaEmptyState);
		recyclerPustakaList = new RecyclerView(this);
		recyclerPustakaList.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(this, 3));
		recyclerPustakaList.setClipToPadding(false);
		recyclerPustakaList.setPadding((int) (12 * d), (int) (2 * d), (int) (12 * d), (int) (156 * d));
		recyclerPustakaList.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		attachRecyclerScrollListener(recyclerPustakaList);
		root.addView(recyclerPustakaList);
		favGroup.addView(root);
	}

	private LinearLayout buildPustakaHeaderPill(int iconRes, String label, float d) {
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
			tv.setTag("pill_label");
			pill.addView(tv);
		}
		return pill;
	}

	private void setPustakaSearchOpen(boolean open) {
		isPustakaSearchOpen = open;
		if (pustakaHeaderRow != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
			android.transition.AutoTransition tr = new android.transition.AutoTransition();
			tr.setDuration(220L);
			android.transition.TransitionManager.beginDelayedTransition(pustakaHeaderRow, tr);
		}
		if (open) {
			if (tvPustakaTitle != null) tvPustakaTitle.setVisibility(View.GONE);
			if (pustakaPillsRow != null) pustakaPillsRow.setVisibility(View.GONE);
			if (pustakaSelectionBar != null) pustakaSelectionBar.setVisibility(View.GONE);
			if (pustakaSearchBar != null) pustakaSearchBar.setVisibility(View.VISIBLE);
			if (inputPustakaSearch != null) {
				inputPustakaSearch.requestFocus();
				android.view.inputmethod.InputMethodManager imm =
					(android.view.inputmethod.InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
				if (imm != null) imm.showSoftInput(inputPustakaSearch, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
			}
		} else {
			pustakaSearchQuery = "";
			if (inputPustakaSearch != null) inputPustakaSearch.setText("");
			if (pustakaSearchBar != null) pustakaSearchBar.setVisibility(View.GONE);
			if (!isPustakaSelectionMode) {
				if (tvPustakaTitle != null) tvPustakaTitle.setVisibility(View.VISIBLE);
				if (pustakaPillsRow != null) pustakaPillsRow.setVisibility(View.VISIBLE);
			}
			hideKeyboard();
			renderActivePustakaTab();
		}
	}

	private void enterPustakaSelectionMode(String firstSlug) {
		isPustakaSelectionMode = true;
		if (isPustakaSearchOpen) setPustakaSearchOpen(false);
		selectedPustakaSlugs.clear();
		if (firstSlug != null && !firstSlug.isEmpty()) selectedPustakaSlugs.add(firstSlug);
		updatePustakaSelectionHeader();
		if (recyclerPustakaList != null && recyclerPustakaList.getAdapter() != null) {
			recyclerPustakaList.getAdapter().notifyDataSetChanged();
		}
	}

	private void exitPustakaSelectionMode() {
		isPustakaSelectionMode = false;
		selectedPustakaSlugs.clear();
		updatePustakaSelectionHeader();
		if (recyclerPustakaList != null && recyclerPustakaList.getAdapter() != null) {
			recyclerPustakaList.getAdapter().notifyDataSetChanged();
		}
	}

	private void updatePustakaSelectionHeader() {
		if (pustakaHeaderRow != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
			android.transition.AutoTransition tr = new android.transition.AutoTransition();
			tr.setDuration(180L);
			android.transition.TransitionManager.beginDelayedTransition(pustakaHeaderRow, tr);
		}
		if (isPustakaSelectionMode) {
			if (tvPustakaTitle != null) tvPustakaTitle.setVisibility(View.GONE);
			if (pustakaPillsRow != null) pustakaPillsRow.setVisibility(View.GONE);
			if (pustakaSearchBar != null) pustakaSearchBar.setVisibility(View.GONE);
			if (pustakaSelectionBar != null) pustakaSelectionBar.setVisibility(View.VISIBLE);
			if (tvPustakaSelectedCount != null) {
				tvPustakaSelectedCount.setText(selectedPustakaSlugs.size() + " dipilih");
			}
		} else {
			if (pustakaSelectionBar != null) pustakaSelectionBar.setVisibility(View.GONE);
			if (!isPustakaSearchOpen) {
				if (tvPustakaTitle != null) tvPustakaTitle.setVisibility(View.VISIBLE);
				if (pustakaPillsRow != null) pustakaPillsRow.setVisibility(View.VISIBLE);
			}
		}
	}

	private void deleteSelectedPustakaItems() {
		if (selectedPustakaSlugs.isEmpty()) {
			exitPustakaSelectionMode();
			return;
		}
		ArrayList<HashMap<String, Object>> toRemove = new ArrayList<>();
		for (HashMap<String, Object> item : currentPustakaDisplayItems) {
			if (item == null) continue;
			String slug = safeStr(item, "slug", "");
			if (!slug.isEmpty() && selectedPustakaSlugs.contains(slug)) {
				toRemove.add(item);
			}
		}
		for (HashMap<String, Object> item : toRemove) {
			removePustakaItem(activePustakaTab, item);
		}
		int deletedCount = toRemove.size();
		isPustakaSelectionMode = false;
		selectedPustakaSlugs.clear();
		updatePustakaSelectionHeader();
		renderActivePustakaTab();
		if (deletedCount > 0) {
			DongflixToast.show(this, deletedCount + " item dihapus dari Pustaka");
		}
	}

	private TextView buildPustakaPillTab(String label, final int tabIndex) {
		TextView tv = new TextView(this);
		tv.setText(label);
		tv.setGravity(Gravity.CENTER);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tv.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
		tv.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				activePustakaTab = tabIndex;
				updatePustakaTabVisual(tabIndex);
				if (tabIndex == 2) loadLocalDownloads();
				renderActivePustakaTab();
			}
		});
		return tv;
	}

	private void updatePustakaTabVisual(int idx) {
		TextView[] tabs = {tabPustakaRiwayat, tabPustakaDaftarku, tabPustakaUnduhan};
		for (int i = 0; i < tabs.length; i++) {
			TextView tv = tabs[i];
			if (tv == null) continue;
			boolean selected = (i == idx);
			if (selected) {
				GradientDrawable activeBg = new GradientDrawable();
				activeBg.setColor(Color.parseColor("#2563EB"));
				activeBg.setCornerRadius(100f);
				tv.setBackground(activeBg);
				tv.setTextColor(Color.WHITE);
				tv.setTypeface(FontHelper.getSemiBold(this), Typeface.BOLD);
				tv.setAlpha(0.75f);
				tv.animate().alpha(1f).setDuration(160).start();
			} else {
				tv.setBackgroundColor(Color.TRANSPARENT);
				tv.setTextColor(Color.parseColor("#94A3B8"));
				tv.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
			}
		}
	}

	private int resolveDrawableByName(String[] names, int fallback) {
		for (String name : names) {
			int id = getResources().getIdentifier(name, "drawable", getPackageName());
			if (id > 0) return id;
		}
		return fallback;
	}

	private void setupAccountSection() {
		View pageProfile = findViewById(R.id.layout_profile);
		if (!(pageProfile instanceof ViewGroup)) return;
		ViewGroup profGroup = (ViewGroup) pageProfile;
		profGroup.removeAllViews();
		profGroup.setBackgroundColor(Color.parseColor("#0B0C10"));
		profGroup.setPadding(0, 0, 0, 0);
		if (profGroup.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
			ViewGroup.MarginLayoutParams pLp = (ViewGroup.MarginLayoutParams) profGroup.getLayoutParams();
			pLp.leftMargin = 0;
			pLp.rightMargin = 0;
			profGroup.setLayoutParams(pLp);
		}
		float d = getResources().getDisplayMetrics().density;
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);

		accountScrollView = new ScrollView(this);
		accountScrollView.setFillViewport(true);
		accountScrollView.setClipToPadding(false);
		accountScrollView.setVerticalScrollBarEnabled(false);
		accountScrollView.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
			accountScrollView.setOnScrollChangeListener(new View.OnScrollChangeListener() {
				@Override
				public void onScrollChange(View v, int scrollX, int scrollY, int oldX, int oldY) {
					if (!DongflixPlayerManager.getInstance().isMiniPlayerActive) {
						resetNavbarToExpanded();
						return;
					}
					int dy = scrollY - oldY;
					if (scrollY <= 20 || dy < -12) {
						setNavbarCompactState(false);
					} else if (dy > 14 && scrollY > 80) {
						setNavbarCompactState(true);
					}
				}
			});
		}

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (16 * d), statusH + (int) (12 * d), (int) (16 * d), (int) (156 * d));
		root.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		LinearLayout topActionBar = new LinearLayout(this);
		topActionBar.setOrientation(LinearLayout.HORIZONTAL);
		topActionBar.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams tabBarLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		tabBarLp.bottomMargin = (int) (12 * d);
		topActionBar.setLayoutParams(tabBarLp);

		LinearLayout premPill = new LinearLayout(this);
		premPill.setOrientation(LinearLayout.HORIZONTAL);
		premPill.setGravity(Gravity.CENTER_VERTICAL);
		premPill.setPadding((int) (12 * d), 0, (int) (14 * d), 0);
		premPill.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, (int) (40 * d)));
		GradientDrawable premPillBg = new GradientDrawable();
		premPillBg.setColor(Color.parseColor("#111318"));
		premPillBg.setCornerRadius(1000f);
		premPill.setBackground(premPillBg);

		ImageView ivPremCrown = new ImageView(this);
		LinearLayout.LayoutParams crownLp = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
		crownLp.rightMargin = (int) (7 * d);
		ivPremCrown.setLayoutParams(crownLp);
		ivPremCrown.setImageResource(R.drawable.ic_premium_crown);
		premPill.addView(ivPremCrown);

		TextView tvPremPill = new TextView(this);
		tvPremPill.setText("Premium Aktif");
		tvPremPill.setTextColor(Color.parseColor("#FFAB01"));
		tvPremPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvPremPill.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		premPill.addView(tvPremPill);

		premPill.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				DongflixToast.show(MainActivity.this, "Premium seumur hidup aktif");
			}
		});
		topActionBar.addView(premPill);

		View topBarSpacer = new View(this);
		topBarSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
		topActionBar.addView(topBarSpacer);

		int[] actionIcons = {
			R.drawable.ic_watch_views,
			R.drawable.ic_edit_profile_pen,
			R.drawable.ic_settings
		};
		View.OnClickListener[] actionListeners = {
			new View.OnClickListener() {
				@Override public void onClick(View v) {
					ProfileActivity.open(MainActivity.this, currentUserKey, currentDisplayName, currentPhotoUrl, "");
				}
			},
			new View.OnClickListener() {
				@Override public void onClick(View v) {
					openEditProfileDialog();
				}
			},
			new View.OnClickListener() {
				@Override public void onClick(View v) {
					Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
					intent.putExtra("email", currentUserEmail);
					intent.putExtra("name", currentDisplayName);
					intent.putExtra("username", currentUsername);
					intent.putExtra("bio", currentBio);
					intent.putExtra("photoURL", currentPhotoUrl);
					intent.putExtra("avatarFrame", currentFrameUrl);
					startActivityForResult(intent, REQ_EDIT_PROFILE);
				}
			}
		};
		for (int i = 0; i < actionIcons.length; i++) {
			FrameLayout pill = new FrameLayout(this);
			int pillSz = (int) (40 * d);
			LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(pillSz, pillSz);
			if (i < actionIcons.length - 1) pLp.rightMargin = (int) (8 * d);
			pill.setLayoutParams(pLp);
			GradientDrawable pillBg = new GradientDrawable();
			pillBg.setShape(GradientDrawable.OVAL);
			pillBg.setColor(Color.parseColor("#111318"));
			pill.setBackground(pillBg);
			ImageView iv = new ImageView(this);
			int icSz = (int) (20 * d);
			iv.setLayoutParams(new FrameLayout.LayoutParams(icSz, icSz, Gravity.CENTER));
			iv.setImageResource(actionIcons[i]);
			iv.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
			pill.addView(iv);
			pill.setOnClickListener(actionListeners[i]);
			topActionBar.addView(pill);
		}
		root.addView(topActionBar);

		LinearLayout profileCard = new LinearLayout(this);
		profileCard.setOrientation(LinearLayout.VERTICAL);
		profileCard.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (16 * d));
		GradientDrawable profCardBg = new GradientDrawable();
		profCardBg.setColor(Color.parseColor("#111318"));
		profCardBg.setCornerRadius(22 * d);
		profileCard.setBackground(profCardBg);

		LinearLayout topRow = new LinearLayout(this);
		topRow.setOrientation(LinearLayout.HORIZONTAL);
		topRow.setGravity(Gravity.CENTER_VERTICAL);

		accountPageDecorView = new AvatarDecorationView(this, 62, false);
		LinearLayout.LayoutParams avBoxLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		avBoxLp.rightMargin = (int) (12 * d);
		accountPageDecorView.setLayoutParams(avBoxLp);

		LinearLayout identityCol = new LinearLayout(this);
		identityCol.setOrientation(LinearLayout.VERTICAL);
		identityCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		LinearLayout accountNameRow = new LinearLayout(this);
		accountNameRow.setOrientation(LinearLayout.HORIZONTAL);
		accountNameRow.setGravity(Gravity.CENTER_VERTICAL);
		accountNameRow.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		tvAccountName = new ShimmerTextView(this);
		tvAccountName.setText("R Z");
		tvAccountName.setDefaultTextColor(Color.WHITE);
		tvAccountName.setTextColor(Color.WHITE);
		tvAccountName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18.5f);
		tvAccountName.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvAccountName.enableAlwaysMarquee();
		tvAccountName.setHorizontalFadingEdgeEnabled(true);
		tvAccountName.setFadingEdgeLength((int) (20 * d));
		int accMaxW = Math.max((int) (120 * d), getResources().getDisplayMetrics().widthPixels - (int) (210 * d));
		tvAccountName.setMaxWidth(accMaxW);
		accountNameRow.addView(tvAccountName);

		ivAccountCrown = new ShimmerIconView(this);
		LinearLayout.LayoutParams accCrownLp = new LinearLayout.LayoutParams((int) (17 * d), (int) (17 * d));
		accCrownLp.leftMargin = (int) (6 * d);
		ivAccountCrown.setLayoutParams(accCrownLp);
		ivAccountCrown.setImageResource(R.drawable.ic_crown_admin);
		ivAccountCrown.setVisibility("Admin".equalsIgnoreCase(currentUserRole) ? View.VISIBLE : View.GONE);
		accountNameRow.addView(ivAccountCrown);

		ivAccountModerator = new ShimmerIconView(this);
		LinearLayout.LayoutParams accModLp = new LinearLayout.LayoutParams((int) (16.5f * d), (int) (16.5f * d));
		accModLp.leftMargin = (int) (5 * d);
		ivAccountModerator.setLayoutParams(accModLp);
		ivAccountModerator.setImageResource(R.drawable.ic_moderator_badge);
		ivAccountModerator.setVisibility(currentUserIsModerator ? View.VISIBLE : View.GONE);
		accountNameRow.addView(ivAccountModerator);

		ivAccountVerified = new ShimmerIconView(this);
		LinearLayout.LayoutParams accVerLp = new LinearLayout.LayoutParams((int) (16 * d), (int) (16 * d));
		accVerLp.leftMargin = (int) (5 * d);
		ivAccountVerified.setLayoutParams(accVerLp);
		ivAccountVerified.setImageResource(R.drawable.ic_verified_blue);
		ivAccountVerified.setVisibility(currentUserIsDonatur ? View.VISIBLE : View.GONE);
		accountNameRow.addView(ivAccountVerified);

		tvAccountHandle = new TextView(this);
		tvAccountHandle.setText("@rulsz");
		tvAccountHandle.setTextColor(Color.parseColor("#94A3B8"));
		tvAccountHandle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
		tvAccountHandle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		hLp.topMargin = (int) (2 * d);
		tvAccountHandle.setLayoutParams(hLp);
		tvAccountBio = new TextView(this);
		tvAccountBio.setTextColor(Color.parseColor("#CBD5E1"));
		tvAccountBio.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvAccountBio.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvAccountBio.setMaxLines(2);
		tvAccountBio.setEllipsize(TextUtils.TruncateAt.END);
		tvAccountBio.setVisibility(View.GONE);
		LinearLayout.LayoutParams bioLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		bioLp.topMargin = (int) (4 * d);
		tvAccountBio.setLayoutParams(bioLp);
		identityCol.addView(accountNameRow);
		identityCol.addView(tvAccountHandle);
		identityCol.addView(tvAccountBio);

		topRow.addView(accountPageDecorView);
		topRow.addView(identityCol);
		profileCard.addView(topRow);

		View innerDiv = new View(this);
		LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d)));
		divLp.topMargin = (int) (14 * d);
		divLp.bottomMargin = (int) (12 * d);
		innerDiv.setLayoutParams(divLp);
		innerDiv.setBackgroundColor(Color.parseColor("#14FFFFFF"));
		profileCard.addView(innerDiv);

		LinearLayout statsRow = new LinearLayout(this);
		statsRow.setOrientation(LinearLayout.HORIZONTAL);
		statsRow.setGravity(Gravity.CENTER_VERTICAL);
		statsRow.setBaselineAligned(false);
		statsRow.setPadding(0, (int) (4 * d), 0, (int) (2 * d));
		statsRow.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		tvStatWatchTime = new TextView(this);
		tvStatSavedCount = new TextView(this);
		tvStatExpCount = new TextView(this);
		statsRow.addView(buildStatColumn(tvStatWatchTime, "0m", "Waktu Tonton", d));
		statsRow.addView(buildStatDivider(d));
		statsRow.addView(buildStatColumn(tvStatSavedCount, "0", "Tersimpan", d));
		statsRow.addView(buildStatDivider(d));
		statsRow.addView(buildStatColumn(tvStatExpCount, "0", "Total EXP", d));
		profileCard.addView(statsRow);
		root.addView(profileCard);

		// Card Donasi Pengembangan (quiet dark neutral surface, off-white primary button)
		LinearLayout donateBanner = new LinearLayout(this);
		donateBanner.setOrientation(LinearLayout.HORIZONTAL);
		donateBanner.setGravity(Gravity.CENTER_VERTICAL);
		donateBanner.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (16 * d));
		LinearLayout.LayoutParams donLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		donLp.topMargin = (int) (12 * d);
		donateBanner.setLayoutParams(donLp);
		GradientDrawable donBg = new GradientDrawable();
		donBg.setColor(Color.parseColor("#111318"));
		donateBanner.setBackground(new DonateBannerDrawable(donateBanner, d));

		FrameLayout donIconBox = new FrameLayout(this);
		int donBoxSz = (int) (36 * d);
		LinearLayout.LayoutParams donBoxLp = new LinearLayout.LayoutParams(donBoxSz, donBoxSz);
		donBoxLp.rightMargin = (int) (12 * d);
		donIconBox.setLayoutParams(donBoxLp);
		GradientDrawable donBoxBg = new GradientDrawable();
		donBoxBg.setColor(Color.parseColor("#12FFFFFF"));
		donBoxBg.setCornerRadius(10 * d);
		donIconBox.setBackground(donBoxBg);

		ImageView donIcon = new ImageView(this);
		donIcon.setLayoutParams(new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.CENTER));
		donIcon.setImageResource(R.drawable.ic_donate);
		donIcon.setColorFilter(Color.parseColor("#E2E8F0"), PorterDuff.Mode.SRC_IN);
		donIconBox.addView(donIcon);
		donateBanner.addView(donIconBox);

		LinearLayout donCol = new LinearLayout(this);
		donCol.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams donColLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		donColLp.rightMargin = (int) (12 * d);
		donCol.setLayoutParams(donColLp);
		TextView tvDonTitle = new TextView(this);
		tvDonTitle.setText("Dukung Dongflix");
		tvDonTitle.setTextColor(Color.parseColor("#F8FAFC"));
		tvDonTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvDonTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		donCol.addView(tvDonTitle);
		TextView tvDonSub = new TextView(this);
		tvDonSub.setText("Bantu operasional & dapat lencana donatur");
		tvDonSub.setTextColor(Color.parseColor("#94A3B8"));
		tvDonSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvDonSub.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams donSubLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		donSubLp.topMargin = (int) (2 * d);
		tvDonSub.setLayoutParams(donSubLp);
		donCol.addView(tvDonSub);
		donateBanner.addView(donCol);

		TextView tvDonBtn = new TextView(this);
		tvDonBtn.setText("Donasi");
		tvDonBtn.setTextColor(Color.parseColor("#0B0C10"));
		tvDonBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvDonBtn.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvDonBtn.setPadding((int) (14 * d), (int) (8 * d), (int) (14 * d), (int) (8 * d));
		GradientDrawable donPillBg = new GradientDrawable();
		donPillBg.setColor(Color.parseColor("#F8FAFC"));
		donPillBg.setCornerRadius(10 * d);
		tvDonBtn.setBackground(donPillBg);
		donateBanner.addView(tvDonBtn);

		donateBanner.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
				if (fu == null) {
					DongflixToast.show(MainActivity.this, "Silakan masuk akun terlebih dahulu untuk berdonasi");
					return;
				}
				String email = fu.getEmail() != null ? fu.getEmail() : currentUserEmail;
				String uKey = (currentUserKey != null && !currentUserKey.isEmpty())
					? currentUserKey
					: (!email.isEmpty() ? email.toLowerCase(Locale.US).trim().replace(".", ",") : fu.getUid());
				DonationActivity.open(MainActivity.this, uKey, currentDisplayName, email);
			}
		});
		root.addView(donateBanner);

		FrameLayout levelCard = new FrameLayout(this);
		LinearLayout.LayoutParams lvlCardLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lvlCardLp.topMargin = (int) (12 * d);
		levelCard.setLayoutParams(lvlCardLp);
		GradientDrawable lvlCardBg = new GradientDrawable(
			GradientDrawable.Orientation.TL_BR,
			new int[]{Color.parseColor("#6B2414"), Color.parseColor("#2A1B1E"), Color.parseColor("#181C26")}
		);
		lvlCardBg.setCornerRadius(22 * d);
		levelCard.setBackground(lvlCardBg);
		levelCard.setClipToOutline(true);

		LinearLayout levelInner = new LinearLayout(this);
		levelInner.setOrientation(LinearLayout.VERTICAL);
		levelInner.setPadding((int) (18 * d), (int) (16 * d), (int) (18 * d), (int) (16 * d));
		levelInner.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		LinearLayout lvlTopRow = new LinearLayout(this);
		lvlTopRow.setOrientation(LinearLayout.HORIZONTAL);
		lvlTopRow.setGravity(Gravity.CENTER_VERTICAL);

		TextView tvLvlHeading = new TextView(this);
		tvLvlHeading.setText("Level Kamu");
		tvLvlHeading.setTextColor(Color.parseColor("#FF5722"));
		tvLvlHeading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tvLvlHeading.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		lvlTopRow.addView(tvLvlHeading);

		View lvlSpacer = new View(this);
		lvlSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
		lvlTopRow.addView(lvlSpacer);

		LinearLayout btnOpenLeaderboard = new LinearLayout(this);
		btnOpenLeaderboard.setOrientation(LinearLayout.HORIZONTAL);
		btnOpenLeaderboard.setGravity(Gravity.CENTER_VERTICAL);
		btnOpenLeaderboard.setPadding((int) (10 * d), (int) (5 * d), (int) (8 * d), (int) (5 * d));
		LinearLayout.LayoutParams lbBtnLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lbBtnLp.rightMargin = (int) (8 * d);
		btnOpenLeaderboard.setLayoutParams(lbBtnLp);
		GradientDrawable lbPillBg = new GradientDrawable();
		lbPillBg.setColor(Color.parseColor("#26FFFFFF"));
		lbPillBg.setCornerRadius(1000f);
		btnOpenLeaderboard.setBackground(lbPillBg);

		TextView tvLbBtn = new TextView(this);
		tvLbBtn.setText("Leaderboard");
		tvLbBtn.setTextColor(Color.WHITE);
		tvLbBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvLbBtn.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnOpenLeaderboard.addView(tvLbBtn);

		ImageView ivLbChev = new ImageView(this);
		LinearLayout.LayoutParams lbChevLp = new LinearLayout.LayoutParams((int) (12 * d), (int) (12 * d));
		lbChevLp.leftMargin = (int) (2 * d);
		ivLbChev.setLayoutParams(lbChevLp);
		ivLbChev.setImageResource(R.drawable.ic_chevron_right);
		ivLbChev.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnOpenLeaderboard.addView(ivLbChev);
		btnOpenLeaderboard.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				startActivity(new Intent(MainActivity.this, LeaderboardActivity.class));
			}
		});
		lvlTopRow.addView(btnOpenLeaderboard);

		tvAccountLevelNum = new TextView(this);
		tvAccountLevelNum.setText("LV 1");
		tvAccountLevelNum.setTextColor(Color.WHITE);
		tvAccountLevelNum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvAccountLevelNum.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvAccountLevelNum.setPadding((int) (12 * d), (int) (5 * d), (int) (12 * d), (int) (5 * d));
		GradientDrawable lvPillBg = new GradientDrawable();
		lvPillBg.setColor(Color.parseColor("#33FFFFFF"));
		lvPillBg.setCornerRadius(1000f);
		tvAccountLevelNum.setBackground(lvPillBg);
		lvlTopRow.addView(tvAccountLevelNum);

		levelInner.addView(lvlTopRow);

		LinearLayout expBigRow = new LinearLayout(this);
		expBigRow.setOrientation(LinearLayout.HORIZONTAL);
		expBigRow.setGravity(Gravity.BOTTOM);
		LinearLayout.LayoutParams ebLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		ebLp.topMargin = (int) (10 * d);
		expBigRow.setLayoutParams(ebLp);

		tvAccountLevelTitle = new TextView(this);
		tvAccountLevelTitle.setText("0");
		tvAccountLevelTitle.setTextColor(Color.WHITE);
		tvAccountLevelTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f);
		tvAccountLevelTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		expBigRow.addView(tvAccountLevelTitle);

		TextView tvExpMax = new TextView(this);
		tvExpMax.setText(" / 1.000 EXP");
		tvExpMax.setTextColor(Color.parseColor("#CBD5E1"));
		tvExpMax.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tvExpMax.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams emLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		emLp.bottomMargin = (int) (4 * d);
		tvExpMax.setLayoutParams(emLp);
		expBigRow.addView(tvExpMax);
		levelInner.addView(expBigRow);

		levelFireProgressBar = new FireProgressBarView(this);
		LinearLayout.LayoutParams fpLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (28 * d));
		fpLp.topMargin = (int) (2 * d);
		levelFireProgressBar.setLayoutParams(fpLp);
		levelInner.addView(levelFireProgressBar);

		tvAccountExpProgressLabel = new TextView(this);
		tvAccountExpProgressLabel.setText("1.000 EXP lagi ke Level 2");
		tvAccountExpProgressLabel.setTextColor(Color.parseColor("#CBD5E1"));
		tvAccountExpProgressLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvAccountExpProgressLabel.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams pLblLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		pLblLp.topMargin = (int) (4 * d);
		tvAccountExpProgressLabel.setLayoutParams(pLblLp);
		levelInner.addView(tvAccountExpProgressLabel);

		levelCard.addView(levelInner);
		root.addView(levelCard);

		// Check-in Harian Card
		FrameLayout checkinCard = new FrameLayout(this);
		LinearLayout.LayoutParams chkCardLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		chkCardLp.topMargin = (int) (12 * d);
		checkinCard.setLayoutParams(chkCardLp);
		GradientDrawable chkBg = new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{Color.parseColor("#161B26"), Color.parseColor("#111318")}
		);
		chkBg.setCornerRadius(22 * d);
		chkBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
		checkinCard.setBackground(chkBg);
		checkinCard.setClipToOutline(true);

		LinearLayout checkinInner = new LinearLayout(this);
		checkinInner.setOrientation(LinearLayout.VERTICAL);
		checkinInner.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (12 * d));
		checkinInner.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		LinearLayout chkMainRow = new LinearLayout(this);
		chkMainRow.setOrientation(LinearLayout.HORIZONTAL);
		chkMainRow.setGravity(Gravity.CENTER_VERTICAL);

		FrameLayout chkRingBox = new FrameLayout(this);
		int chkRingPx = (int) (52 * d);
		chkRingBox.setLayoutParams(new LinearLayout.LayoutParams(chkRingPx, chkRingPx));
		checkinRingView = new CircularRingView(this, Color.parseColor("#232A38"), Color.parseColor("#38BDF8"), 4f * d);
		checkinRingView.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		chkRingBox.addView(checkinRingView);

		tvCheckinStreak = new TextView(this);
		tvCheckinStreak.setText("0/7");
		tvCheckinStreak.setTextColor(Color.parseColor("#F8FAFC"));
		tvCheckinStreak.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvCheckinStreak.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvCheckinStreak.setGravity(Gravity.CENTER);
		tvCheckinStreak.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
		chkRingBox.addView(tvCheckinStreak);
		chkMainRow.addView(chkRingBox);

		LinearLayout chkTextCol = new LinearLayout(this);
		chkTextCol.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams ctcLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		ctcLp.leftMargin = (int) (12 * d);
		ctcLp.rightMargin = (int) (12 * d);
		chkTextCol.setLayoutParams(ctcLp);

		TextView tvChkTitle = new TextView(this);
		tvChkTitle.setText("Cek-in Harian");
		tvChkTitle.setTextColor(Color.parseColor("#F8FAFC"));
		tvChkTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvChkTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		chkTextCol.addView(tvChkTitle);

		tvCheckinStatus = new TextView(this);
		tvCheckinStatus.setText("Cek-in hari ini siap diklaim");
		tvCheckinStatus.setTextColor(Color.parseColor("#94A3B8"));
		tvCheckinStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvCheckinStatus.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		stLp.topMargin = (int) (2 * d);
		tvCheckinStatus.setLayoutParams(stLp);
		chkTextCol.addView(tvCheckinStatus);

		tvCheckinReward = new TextView(this);
		tvCheckinReward.setText("+100 EXP");
		tvCheckinReward.setTextColor(Color.parseColor("#E2E8F0"));
		tvCheckinReward.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvCheckinReward.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams rwLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		rwLp.topMargin = (int) (2 * d);
		tvCheckinReward.setLayoutParams(rwLp);
		chkTextCol.addView(tvCheckinReward);

		chkMainRow.addView(chkTextCol);

		btnCheckinClaim = new LinearLayout(this);
		btnCheckinClaim.setOrientation(LinearLayout.HORIZONTAL);
		btnCheckinClaim.setGravity(Gravity.CENTER_VERTICAL);
		btnCheckinClaim.setPadding((int) (12 * d), (int) (8 * d), (int) (13 * d), (int) (8 * d));
		ivCheckinClaimIcon = new ImageView(this);
		LinearLayout.LayoutParams ciLp = new LinearLayout.LayoutParams((int) (14 * d), (int) (14 * d));
		ciLp.rightMargin = (int) (5 * d);
		ivCheckinClaimIcon.setLayoutParams(ciLp);
		tvCheckinClaimLabel = new TextView(this);
		tvCheckinClaimLabel.setText("KLAIM");
		tvCheckinClaimLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvCheckinClaimLabel.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnCheckinClaim.addView(ivCheckinClaimIcon);
		btnCheckinClaim.addView(tvCheckinClaimLabel);
		btnCheckinClaim.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				claimDailyCheckin();
			}
		});
		chkMainRow.addView(btnCheckinClaim);
		checkinInner.addView(chkMainRow);

		// 7-day timeline
		FrameLayout timelineWrap = new FrameLayout(this);
		LinearLayout.LayoutParams tlWrapLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		tlWrapLp.topMargin = (int) (14 * d);
		timelineWrap.setLayoutParams(tlWrapLp);

		View timelineLine = new View(this);
		FrameLayout.LayoutParams lineLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1.5f * d)));
		lineLp.topMargin = (int) (11 * d);
		lineLp.leftMargin = (int) (18 * d);
		lineLp.rightMargin = (int) (18 * d);
		timelineLine.setLayoutParams(lineLp);
		timelineLine.setBackgroundColor(Color.parseColor("#3DFFFFFF"));
		timelineWrap.addView(timelineLine);

		LinearLayout daysRow = new LinearLayout(this);
		daysRow.setOrientation(LinearLayout.HORIZONTAL);
		daysRow.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		String[] dayLabels = {"S", "S", "R", "K", "J", "S", "M"};
		for (int i = 0; i < 7; i++) {
			LinearLayout dayCol = new LinearLayout(this);
			dayCol.setOrientation(LinearLayout.VERTICAL);
			dayCol.setGravity(Gravity.CENTER_HORIZONTAL);
			dayCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			FrameLayout circle = new FrameLayout(this);
			int cPx = (int) (23 * d);
			circle.setLayoutParams(new LinearLayout.LayoutParams(cPx, cPx));
			ImageView icon = new ImageView(this);
			int icPx = (int) (12 * d);
			icon.setLayoutParams(new FrameLayout.LayoutParams(icPx, icPx, Gravity.CENTER));
			circle.addView(icon);
			checkinDayCircles[i] = circle;
			checkinDayIcons[i] = icon;

			TextView tvDay = new TextView(this);
			tvDay.setText(dayLabels[i]);
			tvDay.setTextColor(Color.parseColor("#CBD5E1"));
			tvDay.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
			tvDay.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			LinearLayout.LayoutParams dlLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			dlLp.topMargin = (int) (4 * d);
			tvDay.setLayoutParams(dlLp);

			dayCol.addView(circle);
			dayCol.addView(tvDay);
			daysRow.addView(dayCol);
		}
		timelineWrap.addView(daysRow);
		checkinInner.addView(timelineWrap);

		// Hairline divider + "Buka event lainnya" footer link
		View chkFooterDiv = new View(this);
		LinearLayout.LayoutParams cfdLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d)));
		cfdLp.topMargin = (int) (14 * d);
		cfdLp.bottomMargin = (int) (8 * d);
		chkFooterDiv.setLayoutParams(cfdLp);
		chkFooterDiv.setBackgroundColor(Color.parseColor("#12FFFFFF"));
		checkinInner.addView(chkFooterDiv);

		LinearLayout moreEventsRow = new LinearLayout(this);
		moreEventsRow.setOrientation(LinearLayout.HORIZONTAL);
		moreEventsRow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
		moreEventsRow.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		LinearLayout btnMoreEvents = new LinearLayout(this);
		btnMoreEvents.setOrientation(LinearLayout.HORIZONTAL);
		btnMoreEvents.setGravity(Gravity.CENTER_VERTICAL);
		btnMoreEvents.setPadding((int) (4 * d), (int) (2 * d), 0, (int) (2 * d));
		TextView tvMoreEv = new TextView(this);
		tvMoreEv.setText("Buka event lainnya");
		tvMoreEv.setTextColor(Color.parseColor("#CBD5E1"));
		tvMoreEv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvMoreEv.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnMoreEvents.addView(tvMoreEv);
		ImageView ivMoreEv = new ImageView(this);
		LinearLayout.LayoutParams imLp = new LinearLayout.LayoutParams((int) (14 * d), (int) (14 * d));
		imLp.leftMargin = (int) (4 * d);
		ivMoreEv.setLayoutParams(imLp);
		ivMoreEv.setImageResource(R.drawable.ic_chevron_right);
		ivMoreEv.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);
		btnMoreEvents.addView(ivMoreEv);
		btnMoreEvents.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				startActivity(new Intent(MainActivity.this, DailyEventActivity.class));
			}
		});
		moreEventsRow.addView(btnMoreEvents);
		checkinInner.addView(moreEventsRow);

		checkinCard.addView(checkinInner);
		root.addView(checkinCard);
		accountScrollView.addView(root);
		profGroup.addView(accountScrollView);
		refreshAccountUi();
	}

	private void openEditProfileDialog() {
		Intent intent = new Intent(MainActivity.this, EditProfileActivity.class);
		intent.putExtra("name", currentDisplayName);
		intent.putExtra("username", currentUsername);
		intent.putExtra("bio", currentBio);
		intent.putExtra("photoURL", currentPhotoUrl);
		intent.putExtra("avatarFrame", currentFrameUrl);
		startActivityForResult(intent, REQ_EDIT_PROFILE);
	}

	private void openMyCommentsDialog() {
		float d = getResources().getDisplayMetrics().density;
		final Dialog dialog = new Dialog(this);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (18 * d), (int) (18 * d), (int) (16 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111318"));
		bg.setCornerRadius(20 * d);
		root.setBackground(bg);
		TextView tvTitle = new TextView(this);
		tvTitle.setText("Komentar Saya");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		root.addView(tvTitle);
		final TextView tvStatus = new TextView(this);
		tvStatus.setText("Memuat komentar...");
		tvStatus.setTextColor(Color.parseColor("#94A3B8"));
		tvStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvStatus.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		stLp.topMargin = (int) (10 * d);
		tvStatus.setLayoutParams(stLp);
		root.addView(tvStatus);
		ScrollView scroll = new ScrollView(this);
		LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, Math.min((int) (360 * d), getResources().getDisplayMetrics().heightPixels / 2)
		);
		scLp.topMargin = (int) (10 * d);
		scLp.bottomMargin = (int) (14 * d);
		scroll.setLayoutParams(scLp);
		final LinearLayout listBox = new LinearLayout(this);
		listBox.setOrientation(LinearLayout.VERTICAL);
		scroll.addView(listBox);
		root.addView(scroll);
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
			@Override public void onClick(View v) { dialog.dismiss(); }
		});
		root.addView(btnClose);
		dialog.setContentView(root);
		Window win = dialog.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			int screenW = getResources().getDisplayMetrics().widthPixels;
			win.setLayout(Math.min((int) (360 * d), screenW - (int) (28 * d)), ViewGroup.LayoutParams.WRAP_CONTENT);
		}
		dialog.show();
		String myKey = !currentUserKey.isEmpty() ? currentUserKey : currentUserEmail.trim().toLowerCase(Locale.US).replace(".", ",");
		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("user_comments").child(myKey)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed()) return;
					ArrayList<HashMap<String, String>> mine = new ArrayList<>();
					if (snap.exists()) {
						for (DataSnapshot itemSnap : snap.getChildren()) {
							Object v = itemSnap.getValue();
							if (v instanceof Map) {
								Map<?, ?> m = (Map<?, ?>) v;
								HashMap<String, String> entry = new HashMap<>();
								entry.put("slug", m.get("slug") != null ? m.get("slug").toString().trim() : "");
								entry.put("text", m.get("text") != null ? m.get("text").toString().trim() : "");
								entry.put("stickerUrl", m.get("stickerUrl") != null ? m.get("stickerUrl").toString().trim() : "");
								entry.put("ts", String.valueOf(parseLongSafe(m.get("timestamp"))));
								mine.add(entry);
							}
						}
					}
					Collections.sort(mine, new Comparator<HashMap<String, String>>() {
						@Override
						public int compare(HashMap<String, String> a, HashMap<String, String> b) {
							return Long.compare(parseLongSafe(b.get("ts")), parseLongSafe(a.get("ts")));
						}
					});
					tvStatus.setText(mine.isEmpty()
						? "Kamu belum menulis komentar apa pun."
						: "Total " + mine.size() + " komentar");
					float density = getResources().getDisplayMetrics().density;
					listBox.removeAllViews();
					for (final HashMap<String, String> item : mine) {
						LinearLayout row = new LinearLayout(MainActivity.this);
						row.setOrientation(LinearLayout.VERTICAL);
						row.setPadding((int) (12 * density), (int) (10 * density), (int) (12 * density), (int) (10 * density));
						LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
							ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
						);
						rLp.bottomMargin = (int) (8 * density);
						row.setLayoutParams(rLp);
						GradientDrawable rBg = new GradientDrawable();
						rBg.setColor(Color.parseColor("#12151C"));
						rBg.setCornerRadius(12 * density);
						row.setBackground(rBg);
						TextView tvSlug = new TextView(MainActivity.this);
						tvSlug.setText(item.get("slug").replace("_", "-"));
						tvSlug.setTextColor(Color.parseColor("#38BDF8"));
						tvSlug.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
						tvSlug.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
						String bodyStr = item.get("text");
						if (bodyStr == null || bodyStr.isEmpty()) {
							bodyStr = !(item.get("stickerUrl") == null || item.get("stickerUrl").isEmpty())
								? "[Stiker]" : "";
						}
						TextView tvBody = new TextView(MainActivity.this);
						tvBody.setText(bodyStr);
						tvBody.setTextColor(Color.WHITE);
						tvBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
						tvBody.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
						LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
							ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
						);
						bLp.topMargin = (int) (3 * density);
						tvBody.setLayoutParams(bLp);
						row.addView(tvSlug);
						row.addView(tvBody);
						row.setOnClickListener(new View.OnClickListener() {
							@Override
							public void onClick(View v) {
								String target = item.get("slug");
								if (target != null && !target.isEmpty()) {
									dialog.dismiss();
									openDetailBySlug(target);
								}
							}
						});
						listBox.addView(row);
					}
				}
				@Override
				public void onCancelled(@NonNull DatabaseError error) {
					if (!isFinishing() && !isDestroyed()) {
						tvStatus.setText("Gagal memuat komentar.");
					}
				}
			});
	}

	private View buildStatDivider(float d) {
		View div = new View(this);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.max(1, (int) (1 * d)), (int) (28 * d));
		div.setLayoutParams(lp);
		div.setBackgroundColor(Color.parseColor("#18FFFFFF"));
		return div;
	}

	private LinearLayout buildStatColumn(TextView valueView, String initVal, String label, float d) {
		LinearLayout col = new LinearLayout(this);
		col.setOrientation(LinearLayout.VERTICAL);
		col.setGravity(Gravity.CENTER);
		col.setPadding((int) (6 * d), 0, (int) (6 * d), 0);
		col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		valueView.setText(initVal);
		valueView.setTextColor(Color.WHITE);
		valueView.setGravity(Gravity.CENTER);
		valueView.setMaxLines(1);
		valueView.setSingleLine(true);
		valueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		valueView.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		TextView tvLbl = new TextView(this);
		tvLbl.setText(label);
		tvLbl.setTextColor(Color.parseColor("#94A3B8"));
		tvLbl.setGravity(Gravity.CENTER);
		tvLbl.setMaxLines(1);
		tvLbl.setSingleLine(true);
		tvLbl.setEllipsize(TextUtils.TruncateAt.END);
		tvLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvLbl.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lLp.topMargin = (int) (3 * d);
		tvLbl.setLayoutParams(lLp);
		col.addView(valueView);
		col.addView(tvLbl);
		return col;
	}

	private LinearLayout buildAccountMenuItem(int iconRes, String title, String sub, int titleColor, float d, View.OnClickListener listener) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (14 * d), (int) (13 * d), (int) (14 * d), (int) (13 * d));
		row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		row.setOnClickListener(listener);

		ImageView ivIcon = new ImageView(this);
		int icSz = (int) (20 * d);
		LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(icSz, icSz);
		icLp.rightMargin = (int) (12 * d);
		ivIcon.setLayoutParams(icLp);
		ivIcon.setImageResource(iconRes);
		ivIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
		ivIcon.setColorFilter(titleColor, PorterDuff.Mode.SRC_IN);

		LinearLayout txtCol = new LinearLayout(this);
		txtCol.setOrientation(LinearLayout.VERTICAL);
		txtCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView tvTitle = new TextView(this);
		tvTitle.setText(title);
		tvTitle.setTextColor(titleColor);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		TextView tvSub = new TextView(this);
		tvSub.setText(sub);
		tvSub.setTextColor(Color.parseColor("#64748B"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvSub.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		txtCol.addView(tvTitle);
		txtCol.addView(tvSub);

		ImageView chev = new ImageView(this);
		chev.setLayoutParams(new LinearLayout.LayoutParams((int) (14 * d), (int) (14 * d)));
		chev.setImageResource(R.drawable.ic_chevron_right);
		chev.setColorFilter(Color.parseColor("#64748B"), PorterDuff.Mode.SRC_IN);

		row.addView(ivIcon);
		row.addView(txtCol);
		row.addView(chev);
		return row;
	}

	private long getCheckinRewardForDay(int dayNumber) {
		if (dayNumber == 3) return 300L;
		if (dayNumber == 5) return 600L;
		if (dayNumber == 7) return 1000L;
		return 100L;
	}

	private void claimDailyCheckin() {
		if (isClaimingCheckin) return;
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user == null || currentUserKey.isEmpty()) return;
		String todayStr = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
		if (checkedInDates.contains(todayStr)) {
			DongflixToast.show(this, "Cek-in hari ini sudah diklaim");
			return;
		}
		isClaimingCheckin = true;
		int dayNum = Math.min(7, currentWeekStreakCount + 1);
		long rewardExp = getCheckinRewardForDay(dayNum);
		checkedInDates.add(todayStr);
		long newExp = currentUserExp + rewardExp;
		String expTodayKey = DailyEventHelper.getTodayDate();
		long newTodayExp = expTodayKey.equals(currentTodayExpDate) ? (currentTodayExp + rewardExp) : rewardExp;
		currentUserExp = newExp;
		currentTodayExp = newTodayExp;
		currentTodayExpDate = expTodayKey;
		refreshAccountUi();

		DatabaseReference userNode = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users").child(currentUserKey);
		Map<String, Object> updates = new HashMap<>();
		updates.put("exp", newExp);
		updates.put("expToday", newTodayExp);
		updates.put("expTodayDate", expTodayKey);
		updates.put("checkin/lastDate", todayStr);
		updates.put("checkin/days/" + todayStr, true);
		userNode.updateChildren(updates);

		isClaimingCheckin = false;
		DongflixToast.show(this, "Cek-in hari ke-" + dayNum + " berhasil! +" + rewardExp + " EXP");
	}

	private static class FireProgressBarView extends View {
		private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final Paint sparkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final RectF barRect = new RectF();
		private final float[] sparkX = new float[10];
		private final float[] sparkY = new float[10];
		private final float[] sparkVy = new float[10];
		private final float[] sparkLife = new float[10];
		private final float[] sparkSize = new float[10];
		private final java.util.Random rng = new java.util.Random();
		private float progress = 0f;
		private int lastW = 0;
		private boolean animating = false;
		private float flickerPhase = 0f;

		FireProgressBarView(Context ctx) {
			super(ctx);
			trackPaint.setStyle(Paint.Style.FILL);
			trackPaint.setColor(Color.parseColor("#40FFFFFF"));
			fillPaint.setStyle(Paint.Style.FILL);
			glowPaint.setStyle(Paint.Style.FILL);
			sparkPaint.setStyle(Paint.Style.FILL);
			for (int i = 0; i < sparkLife.length; i++) {
				sparkLife[i] = rng.nextFloat();
				resetSpark(i, 0f, 14f);
			}
		}

		void setProgress(float ratio) {
			this.progress = Math.max(0f, Math.min(1f, ratio));
			invalidate();
		}

		private void resetSpark(int i, float tipX, float centerY) {
			float d = getResources().getDisplayMetrics().density;
			sparkX[i] = tipX + (rng.nextFloat() - 0.5f) * 14f * d;
			sparkY[i] = centerY + (rng.nextFloat() - 0.5f) * 6f * d;
			sparkVy[i] = (0.35f + rng.nextFloat() * 0.7f) * d;
			sparkSize[i] = (1.3f + rng.nextFloat() * 2.2f) * d;
			sparkLife[i] = 0.5f + rng.nextFloat() * 0.5f;
		}

		@Override
		protected void onAttachedToWindow() {
			super.onAttachedToWindow();
			animating = true;
			postInvalidateOnAnimation();
		}

		@Override
		protected void onDetachedFromWindow() {
			animating = false;
			super.onDetachedFromWindow();
		}

		@Override
		protected void onDraw(Canvas canvas) {
			super.onDraw(canvas);
			int w = getWidth();
			int h = getHeight();
			if (w <= 0 || h <= 0) return;
			float d = getResources().getDisplayMetrics().density;
			float barH = 8f * d;
			float cy = h * 0.55f;
			float r = barH / 2f;

			barRect.set(0f, cy - r, w, cy + r);
			canvas.drawRoundRect(barRect, r, r, trackPaint);

			float minOrb = 8f * d;
			float fillW = Math.max(minOrb, w * progress);
			if (w != lastW) {
				lastW = w;
				fillPaint.setShader(new android.graphics.LinearGradient(
					0f, 0f, w, 0f,
					new int[]{Color.parseColor("#FF3D00"), Color.parseColor("#FF8A00"), Color.parseColor("#FFD600")},
					null, android.graphics.Shader.TileMode.CLAMP
				));
			}
			barRect.set(0f, cy - r, Math.min(w, fillW), cy + r);
			canvas.drawRoundRect(barRect, r, r, fillPaint);

			// Fiery glowing orb at the tip
			float tipX = Math.max(r, Math.min(w - r, fillW - r * 0.5f));
			flickerPhase += 0.18f;
			float pulse = 1f + 0.14f * (float) Math.sin(flickerPhase);
			glowPaint.setColor(Color.argb(95, 255, 69, 0));
			canvas.drawCircle(tipX, cy, 10f * d * pulse, glowPaint);
			glowPaint.setColor(Color.argb(180, 255, 110, 0));
			canvas.drawCircle(tipX, cy, 6f * d * pulse, glowPaint);
			glowPaint.setColor(Color.argb(245, 255, 224, 102));
			canvas.drawCircle(tipX, cy, 3.2f * d, glowPaint);

			// Rising animated fire sparks
			for (int i = 0; i < sparkLife.length; i++) {
				sparkY[i] -= sparkVy[i];
				sparkX[i] += (float) Math.sin(flickerPhase + i) * 0.35f * d;
				sparkLife[i] -= 0.025f;
				if (sparkLife[i] <= 0f || sparkY[i] < 0f) {
					resetSpark(i, tipX, cy);
				}
				int alpha = (int) Math.max(0f, Math.min(255f, sparkLife[i] * 255f));
				sparkPaint.setColor(i % 2 == 0
					? Color.argb(alpha, 255, 145, 0)
					: Color.argb(alpha, 255, 87, 34));
				canvas.drawCircle(sparkX[i], sparkY[i], sparkSize[i] * sparkLife[i], sparkPaint);
			}

			if (animating) {
				postInvalidateOnAnimation();
			}
		}
	}

	private static class CircularRingView extends View {
		private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final RectF arcBounds = new RectF();
		private final float strokePx;
		private float progress = 0f;

		CircularRingView(Context ctx, int trackColor, int progressColor, float strokePx) {
			super(ctx);
			this.strokePx = strokePx;
			trackPaint.setStyle(Paint.Style.STROKE);
			trackPaint.setStrokeWidth(strokePx);
			trackPaint.setColor(trackColor);
			progressPaint.setStyle(Paint.Style.STROKE);
			progressPaint.setStrokeWidth(strokePx);
			progressPaint.setStrokeCap(Paint.Cap.ROUND);
			progressPaint.setColor(progressColor);
		}

		void setProgress(float ratio) {
			this.progress = Math.max(0f, Math.min(1f, ratio));
			invalidate();
		}

		@Override
		protected void onDraw(Canvas canvas) {
			super.onDraw(canvas);
			float half = strokePx / 2f;
			arcBounds.set(half, half, getWidth() - half, getHeight() - half);
			canvas.drawOval(arcBounds, trackPaint);
			if (progress > 0f) {
				canvas.drawArc(arcBounds, -90f, 360f * progress, false, progressPaint);
			}
		}
	}

	private static class SparkleOverlayView extends View {
		private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
		private final Path starPath = new Path();
		private final float[][] points = {
			{0.18f, 0.22f, 6.5f},
			{0.84f, 0.16f, 5.0f},
			{0.93f, 0.54f, 7.5f},
			{0.26f, 0.86f, 5.5f},
			{0.08f, 0.58f, 6.0f}
		};
		private float animPhase = 0f;
		private ValueAnimator animator;

		SparkleOverlayView(Context ctx, int color) {
			super(ctx);
			paint.setStyle(Paint.Style.FILL);
			paint.setColor(color);
		}

		@Override
		protected void onAttachedToWindow() {
			super.onAttachedToWindow();
			if (animator == null) {
				animator = ValueAnimator.ofFloat(0f, 1f);
				animator.setDuration(2400);
				animator.setRepeatCount(ValueAnimator.INFINITE);
				animator.setRepeatMode(ValueAnimator.REVERSE);
				animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
					@Override
					public void onAnimationUpdate(ValueAnimator animation) {
						animPhase = (float) animation.getAnimatedValue();
						invalidate();
					}
				});
				animator.start();
			}
		}

		@Override
		protected void onDetachedFromWindow() {
			if (animator != null) {
				animator.cancel();
				animator = null;
			}
			super.onDetachedFromWindow();
		}

		@Override
		protected void onDraw(Canvas canvas) {
			super.onDraw(canvas);
			int w = getWidth(), h = getHeight();
			if (w <= 0 || h <= 0) return;
			float d = getResources().getDisplayMetrics().density;
			for (int i = 0; i < points.length; i++) {
				float cx = w * points[i][0];
				float cy = h * points[i][1];
				float wave = (float) (0.5f + 0.5f * Math.sin((animPhase * Math.PI * 2.0) + (i * 1.3)));
				float r = points[i][2] * d * (0.55f + 0.45f * wave);
				paint.setAlpha((int) (60 + 180 * wave));
				starPath.reset();
				starPath.moveTo(cx, cy - r);
				starPath.quadTo(cx, cy, cx + r, cy);
				starPath.quadTo(cx, cy, cx, cy + r);
				starPath.quadTo(cx, cy, cx - r, cy);
				starPath.quadTo(cx, cy, cx, cy - r);
				starPath.close();
				canvas.drawPath(starPath, paint);
			}
		}
	}

	private Drawable createSparkleIconDrawable(final int color) {
		return new Drawable() {
			private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Path path = new Path();
			@Override
			public void draw(@NonNull Canvas canvas) {
				Rect b = getBounds();
				float cx = b.exactCenterX(), cy = b.exactCenterY();
				float r = Math.min(b.width(), b.height()) * 0.46f;
				p.setColor(color);
				p.setStyle(Paint.Style.FILL);
				path.reset();
				path.moveTo(cx, cy - r);
				path.quadTo(cx, cy, cx + r, cy);
				path.quadTo(cx, cy, cx, cy + r);
				path.quadTo(cx, cy, cx - r, cy);
				path.quadTo(cx, cy, cx, cy - r);
				path.close();
				canvas.drawPath(path, p);
			}
			@Override public void setAlpha(int alpha) {}
			@Override public void setColorFilter(ColorFilter colorFilter) {}
			@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
		};
	}

	private Drawable createCheckIconDrawable(final int color) {
		return new Drawable() {
			private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
			@Override
			public void draw(@NonNull Canvas canvas) {
				Rect b = getBounds();
				p.setColor(color);
				p.setStyle(Paint.Style.STROKE);
				p.setStrokeCap(Paint.Cap.ROUND);
				p.setStrokeJoin(Paint.Join.ROUND);
				p.setStrokeWidth(Math.max(2f, b.width() * 0.16f));
				canvas.drawLine(b.left + b.width() * 0.22f, b.top + b.height() * 0.52f, b.left + b.width() * 0.44f, b.top + b.height() * 0.74f, p);
				canvas.drawLine(b.left + b.width() * 0.44f, b.top + b.height() * 0.74f, b.left + b.width() * 0.78f, b.top + b.height() * 0.30f, p);
			}
			@Override public void setAlpha(int alpha) {}
			@Override public void setColorFilter(ColorFilter colorFilter) {}
			@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
		};
	}

	private Drawable createCrossIconDrawable(final int color) {
		return new Drawable() {
			private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
			@Override
			public void draw(@NonNull Canvas canvas) {
				Rect b = getBounds();
				p.setColor(color);
				p.setStyle(Paint.Style.STROKE);
				p.setStrokeCap(Paint.Cap.ROUND);
				p.setStrokeWidth(Math.max(2f, b.width() * 0.14f));
				float pad = b.width() * 0.28f;
				canvas.drawLine(b.left + pad, b.top + pad, b.right - pad, b.bottom - pad, p);
				canvas.drawLine(b.right - pad, b.top + pad, b.left + pad, b.bottom - pad, p);
			}
			@Override public void setAlpha(int alpha) {}
			@Override public void setColorFilter(ColorFilter colorFilter) {}
			@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
		};
	}

	private Drawable createGiftIconDrawable(final int color) {
		return new Drawable() {
			private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
			@Override
			public void draw(@NonNull Canvas canvas) {
				Rect b = getBounds();
				p.setColor(color);
				p.setStyle(Paint.Style.STROKE);
				p.setStrokeWidth(Math.max(1.5f, b.width() * 0.11f));
				float w = b.width(), h = b.height();
				canvas.drawRect(b.left + w * 0.22f, b.top + h * 0.40f, b.right - w * 0.22f, b.bottom - h * 0.16f, p);
				canvas.drawLine(b.left + w * 0.16f, b.top + h * 0.40f, b.right - w * 0.16f, b.top + h * 0.40f, p);
				canvas.drawLine(b.centerX(), b.top + h * 0.26f, b.centerX(), b.bottom - h * 0.16f, p);
				canvas.drawCircle(b.centerX() - w * 0.11f, b.top + h * 0.28f, w * 0.10f, p);
				canvas.drawCircle(b.centerX() + w * 0.11f, b.top + h * 0.28f, w * 0.10f, p);
			}
			@Override public void setAlpha(int alpha) {}
			@Override public void setColorFilter(ColorFilter colorFilter) {}
			@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
		};
	}

	private void refreshAccountUi() {
		if (tvAccountName != null) tvAccountName.setText(currentDisplayName);
		if (tvAccountHandle != null) tvAccountHandle.setText("@" + currentUsername);
		if (tvAccountBio != null) {
			if (currentBio != null && !currentBio.trim().isEmpty()) {
				tvAccountBio.setText(currentBio.trim());
				tvAccountBio.setVisibility(View.VISIBLE);
			} else {
				tvAccountBio.setText("");
				tvAccountBio.setVisibility(View.GONE);
			}
		}
		if (accountPageDecorView != null) {
			accountPageDecorView.bind(currentPhotoUrl, currentDisplayName, currentFrameUrl);
		}
		syncNavbarProfileIcon();
		long totalWatchedMs = 0L;
		for (HashMap<String, Object> h : historyList) {
			totalWatchedMs += parseLongSafe(h.get("positionMs"));
		}
		long totalMinutes = Math.max(0L, totalWatchedMs / 60000L);
		String watchLabel = totalMinutes >= 60L
			? String.format(Locale.US, "%dj %dm", totalMinutes / 60L, totalMinutes % 60L)
			: totalMinutes + "m";
		if (tvStatWatchTime != null) tvStatWatchTime.setText(watchLabel);
		if (tvStatSavedCount != null) tvStatSavedCount.setText(String.valueOf(getMergedFavoritesList().size()));
		if (tvStatExpCount != null) tvStatExpCount.setText(String.format(new Locale("id", "ID"), "%,d", currentUserExp));
		int level = currentUserExp <= 0L ? 1 : (int) ((currentUserExp - 1L) / 1000L) + 1;
		long expInLevel = currentUserExp <= 0L ? 0L : ((currentUserExp - 1L) % 1000L) + 1L;
		long expRemaining = Math.max(0L, 1000L - expInLevel);
		int percent = (int) Math.max(0L, Math.min(100L, (expInLevel * 100L) / 1000L));
		boolean isAdminRole = "Admin".equalsIgnoreCase(currentUserRole);
		if (tvAccountName != null) {
			tvAccountName.applyCustomNameColor(currentUserNameColor, isAdminRole || currentUserIsDonatur);
			tvAccountName.applyCustomNameFont(currentUserNameFont, isAdminRole || currentUserIsDonatur, FontHelper.getBold(this));
			tvAccountName.setAlternatingNames(currentDisplayName, isAdminRole ? "Sect Master" : null);
		}
		if (tvAccountRoleBadge != null) {
			tvAccountRoleBadge.setText(currentUserRole);
			tvAccountRoleBadge.setVisibility(isAdminRole ? View.GONE : View.VISIBLE);
		}
		if (ivAccountLevelCrown != null) {
			ivAccountLevelCrown.setVisibility(isAdminRole ? View.VISIBLE : View.GONE);
		}
		if (ivAccountCrown != null) {
			ivAccountCrown.setVisibility(isAdminRole ? View.VISIBLE : View.GONE);
		}
		if (ivAccountModerator != null) {
			ivAccountModerator.setVisibility(currentUserIsModerator ? View.VISIBLE : View.GONE);
		}
		if (ivAccountVerified != null) {
			ivAccountVerified.setVisibility(currentUserIsDonatur ? View.VISIBLE : View.GONE);
		}
		if (tvAccountLevelNum != null) tvAccountLevelNum.setText("LV " + level);
		if (levelFireProgressBar != null) levelFireProgressBar.setProgress(expInLevel / 1000f);
		if (tvAccountLevelTitle != null) {
			tvAccountLevelTitle.setText(String.format(new Locale("id", "ID"), "%,d", expInLevel));
		}
		if (tvAccountExpProgressLabel != null) {
			tvAccountExpProgressLabel.setText(
				String.format(new Locale("id", "ID"), "%,d EXP lagi ke Level %d", expRemaining, level + 1)
			);
		}
		if (tvAccountExpPercent != null) tvAccountExpPercent.setText(percent + "%");

		// Update Cek-in Harian UI (Senin..Minggu minggu ini)
		java.text.SimpleDateFormat df = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US);
		String todayStr = df.format(new Date());
		Calendar cal = Calendar.getInstance();
		cal.setFirstDayOfWeek(Calendar.MONDAY);
		int dow = cal.get(Calendar.DAY_OF_WEEK);
		int todayIdx = (dow == Calendar.SUNDAY) ? 6 : (dow - Calendar.MONDAY);
		Calendar weekStart = (Calendar) cal.clone();
		weekStart.add(Calendar.DAY_OF_MONTH, -todayIdx);

		int weekStreakCount = 0;
		float d = getResources().getDisplayMetrics().density;
		for (int i = 0; i < 7; i++) {
			Calendar dayCal = (Calendar) weekStart.clone();
			dayCal.add(Calendar.DAY_OF_MONTH, i);
			String dayKey = df.format(dayCal.getTime());
			boolean isClaimed = checkedInDates.contains(dayKey);
			if (isClaimed) weekStreakCount++;

			FrameLayout circle = checkinDayCircles[i];
			ImageView icon = checkinDayIcons[i];
			if (circle != null && icon != null) {
				GradientDrawable cBg = new GradientDrawable();
				cBg.setShape(GradientDrawable.OVAL);
				if (isClaimed) {
					cBg.setColor(Color.parseColor("#38BDF8"));
					icon.setVisibility(View.VISIBLE);
					icon.setImageDrawable(createCheckIconDrawable(Color.parseColor("#0B0C10")));
				} else if (i == todayIdx) {
					cBg.setColor(Color.parseColor("#1E2430"));
					cBg.setStroke(Math.max(2, (int) (1.5f * d)), Color.parseColor("#F8FAFC"));
					icon.setVisibility(View.GONE);
				} else if (i < todayIdx) {
					cBg.setColor(Color.parseColor("#1A1F2A"));
					icon.setVisibility(View.VISIBLE);
					icon.setImageDrawable(createCrossIconDrawable(Color.parseColor("#64748B")));
				} else if (i == 6) {
					cBg.setColor(Color.parseColor("#1A1F2A"));
					cBg.setStroke(1, Color.parseColor("#2A3242"));
					icon.setVisibility(View.VISIBLE);
					icon.setImageDrawable(createGiftIconDrawable(Color.parseColor("#94A3B8")));
				} else {
					cBg.setColor(Color.parseColor("#1A1F2A"));
					cBg.setStroke(1, Color.parseColor("#222836"));
					icon.setVisibility(View.GONE);
				}
				circle.setBackground(cBg);
			}
		}
		currentWeekStreakCount = weekStreakCount;
		boolean claimedToday = checkedInDates.contains(todayStr);
		if (tvCheckinStreak != null) tvCheckinStreak.setText(weekStreakCount + "/7");
		if (checkinRingView != null) checkinRingView.setProgress(weekStreakCount / 7f);
		if (tvCheckinStatus != null) {
			tvCheckinStatus.setText(claimedToday ? "Cek-in hari ini sudah diklaim" : "Cek-in hari ini siap diklaim");
		}
		if (tvCheckinReward != null) {
			int displayDay = claimedToday ? Math.max(1, weekStreakCount) : Math.min(7, weekStreakCount + 1);
			tvCheckinReward.setText("+" + getCheckinRewardForDay(displayDay) + " EXP");
		}
		if (btnCheckinClaim != null && tvCheckinClaimLabel != null && ivCheckinClaimIcon != null) {
			GradientDrawable cBtnBg = new GradientDrawable();
			cBtnBg.setCornerRadius(10 * d);
			if (claimedToday) {
				cBtnBg.setColor(Color.parseColor("#14FFFFFF"));
				tvCheckinClaimLabel.setText("Diklaim");
				tvCheckinClaimLabel.setTextColor(Color.parseColor("#94A3B8"));
				ivCheckinClaimIcon.setImageDrawable(createCheckIconDrawable(Color.parseColor("#94A3B8")));
				btnCheckinClaim.setEnabled(false);
			} else {
				cBtnBg.setColor(Color.parseColor("#F8FAFC"));
				tvCheckinClaimLabel.setText("Klaim");
				tvCheckinClaimLabel.setTextColor(Color.parseColor("#0B0C10"));
				ivCheckinClaimIcon.setImageDrawable(createCheckIconDrawable(Color.parseColor("#0B0C10")));
				btnCheckinClaim.setEnabled(true);
			}
			btnCheckinClaim.setBackground(cBtnBg);
		}
	}

	private void updateAccountExpBarWidth(int totalBarWidth) {
		if (viewAccountExpFill == null || totalBarWidth <= 0) return;
		long expInLevel = currentUserExp <= 0L ? 0L : ((currentUserExp - 1L) % 1000L) + 1L;
		float ratio = Math.max(0f, Math.min(1f, expInLevel / 1000f));
		int targetW = Math.round(totalBarWidth * ratio);
		if (ratio > 0f && targetW < 8) targetW = 8;
		ViewGroup.LayoutParams lp = viewAccountExpFill.getLayoutParams();
		if (lp != null && lp.width != targetW) {
			lp.width = targetW;
			viewAccountExpFill.setLayoutParams(lp);
		}
	}

	private void loadUserHistoryAndFavoritesFromFirebase(FirebaseUser user) {
		if (user == null || user.getEmail() == null) return;
		currentUserKey = user.getEmail().trim().toLowerCase().replace(".", ",");
		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("user_history").child(currentUserKey)
			.orderByChild("updatedAt").limitToLast(40).addValueEventListener(new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snap) {
				if (isFinishing() || isDestroyed()) return;
				ArrayList<HashMap<String, Object>> parsed = new ArrayList<>();
				if (snap.exists()) {
					for (DataSnapshot child : snap.getChildren()) {
						HashMap<String, Object> item = extractMapFromSnapshot(child);
						if (!item.isEmpty()) {
							if (!item.containsKey("slug") && child.getKey() != null) item.put("slug", child.getKey());
							parsed.add(item);
						}
					}
					Collections.sort(parsed, new Comparator<HashMap<String, Object>>() {
						@Override
						public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
							long tsA = parseLongSafe(a.get("updatedAt") != null ? a.get("updatedAt") : a.get("timestamp"));
							long tsB = parseLongSafe(b.get("updatedAt") != null ? b.get("updatedAt") : b.get("timestamp"));
							return Long.compare(tsB, tsA);
						}
					});
				}
				historyList = parsed;
				renderContinueWatchingCards();
				refreshAccountUi();
				if (activePustakaTab == 0) renderActivePustakaTab();
			}
			@Override public void onCancelled(@NonNull DatabaseError error) {}
		});
		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("user_favorites").child(currentUserKey)
			.addValueEventListener(new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snap) {
				if (isFinishing() || isDestroyed()) return;
				ArrayList<HashMap<String, Object>> parsedFavs = new ArrayList<>();
				if (snap.exists()) {
					for (DataSnapshot child : snap.getChildren()) {
						HashMap<String, Object> item = extractMapFromSnapshot(child);
						if (!item.isEmpty()) {
							if (!item.containsKey("slug") && child.getKey() != null) item.put("slug", child.getKey());
							parsedFavs.add(item);
						}
					}
				}
				favoritesList = parsedFavs;
				refreshAccountUi();
				if (activePustakaTab == 1) renderActivePustakaTab();
			}
			@Override public void onCancelled(@NonNull DatabaseError error) {}
		});
	}

	private HashMap<String, Object> extractMapFromSnapshot(DataSnapshot snap) {
		HashMap<String, Object> map = new HashMap<>();
		if (snap == null || !snap.exists()) return map;
		Object val = snap.getValue();
		if (val instanceof Map) {
			for (Map.Entry<?, ?> entry : ((Map<?, ?>) val).entrySet()) {
				if (entry.getKey() != null) map.put(entry.getKey().toString(), entry.getValue());
			}
		} else if (val instanceof String) {
			String s = val.toString().trim();
			if (s.startsWith("{")) {
				try {
					HashMap<String, Object> jsonMap = new Gson().fromJson(s, new TypeToken<HashMap<String, Object>>(){}.getType());
					if (jsonMap != null) map.putAll(jsonMap);
				} catch (Exception ignored) {}
			} else if (!s.isEmpty()) {
				map.put("title", s);
				map.put("slug", snap.getKey() != null ? snap.getKey() : s);
			}
		}
		return map;
	}

	private long parseLongSafe(Object o) {
		if (o == null) return 0L;
		if (o instanceof Number) return ((Number) o).longValue();
		try { return Long.parseLong(o.toString().trim()); } catch (Exception e) { return 0L; }
	}

	private void renderContinueWatchingCards() {
		if (layoutSectionContinue == null || recyclerContinue == null) return;
		if (historyList == null || historyList.isEmpty()) {
			layoutSectionContinue.setVisibility(View.GONE);
			return;
		}
		layoutSectionContinue.setVisibility(View.VISIBLE);
		ArrayList<HashMap<String, Object>> limited = new ArrayList<>(
			historyList.subList(0, Math.min(8, historyList.size()))
		);
		recyclerContinue.setAdapter(new ContinueWatchingAdapter(limited));
	}

	private void loadLocalDownloads() {
		ArrayList<HashMap<String, Object>> found = new ArrayList<>();
		Set<String> seenPaths = new HashSet<>();
		for (HashMap<String, Object> t : DongflixDownloadManager.getInstance().getTasks(this)) {
			String path = safeStr(t, "file_path", "");
			String status = safeStr(t, "status", "downloading");
			int pct = (int) parseLongSafe(t.get("progress"));
			long dl = parseLongSafe(t.get("downloaded"));
			long tot = parseLongSafe(t.get("total"));
			HashMap<String, Object> row = new HashMap<>(t);
			row.put("is_active_download", !"completed".equals(status));
			if ("completed".equals(status)) {
				long sz = tot > 0L ? tot : dl;
				row.put("size_mb", String.format(Locale.US, "%.1f MB", sz / (1024f * 1024f)));
			} else if ("failed".equals(status)) {
				row.put("size_mb", "Gagal");
			} else {
				row.put("size_mb", String.format(Locale.US, "%d%% • %.1f MB", pct, dl / (1024f * 1024f)));
			}
			if (!path.isEmpty()) seenPaths.add(path);
			found.add(row);
		}
		try {
			File[] dirs = {
				getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
				getExternalFilesDir(Environment.DIRECTORY_MOVIES),
				getFilesDir()
			};
			for (File dir : dirs) {
				if (dir != null && dir.exists() && dir.isDirectory() && dir.canRead()) {
					collectDownloadFiles(dir, found, seenPaths, 0);
				}
			}
		} catch (Exception ignored) {}
		downloadsList = found;
	}

	private void collectDownloadFiles(File dir, ArrayList<HashMap<String, Object>> out, Set<String> seenPaths, int depth) {
		if (dir == null || depth > 3) return;
		File[] children;
		try {
			children = dir.listFiles();
		} catch (Exception e) {
			return;
		}
		if (children == null) return;
		for (File f : children) {
			if (f == null || !f.exists() || !f.canRead()) continue;
			if (f.isDirectory()) {
				collectDownloadFiles(f, out, seenPaths, depth + 1);
			} else if (f.length() > 0L) {
				String lower = f.getName().toLowerCase(Locale.US);
				if (lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".webm")) {
					if (seenPaths.contains(f.getAbsolutePath())) continue;
					seenPaths.add(f.getAbsolutePath());
					HashMap<String, Object> item = new HashMap<>();
					item.put("title", f.getName().replaceAll("\\.[^.]+$", "").replace("_", " "));
					item.put("episode", "Offline");
					item.put("status", "completed");
					item.put("progress", 100);
					item.put("is_active_download", false);
					item.put("file_path", f.getAbsolutePath());
					item.put("size_mb", String.format(Locale.US, "%.1f MB", f.length() / (1024f * 1024f)));
					out.add(item);
				}
			}
		}
	}

	private void renderActivePustakaTab() {
		if (recyclerPustakaList == null) return;
		ArrayList<HashMap<String, Object>> activeData;
		String sectionLabel;
		String emptyTitle;
		String emptyDesc;
		if (activePustakaTab == 0) {
			activeData = historyList != null ? new ArrayList<>(historyList) : new ArrayList<HashMap<String, Object>>();
			sectionLabel = "Terakhir Ditonton";
			emptyTitle = "Belum ada riwayat tontonan";
			emptyDesc = "Episode yang kamu tonton akan muncul di sini.";
		} else if (activePustakaTab == 1) {
			activeData = getMergedFavoritesList();
			sectionLabel = "Daftar Tersimpan";
			emptyTitle = "Pustaka masih kosong";
			emptyDesc = "Simpan donghua favoritmu untuk ditonton nanti.";
		} else {
			loadLocalDownloads();
			activeData = buildGroupedDownloads();
			sectionLabel = "Unduhan & Video Offline";
			emptyTitle = "Belum ada unduhan";
			emptyDesc = "Video yang kamu unduh akan tersimpan di sini.";
		}
		if (!pustakaSearchQuery.isEmpty()) {
			String q = pustakaSearchQuery.toLowerCase(Locale.US);
			ArrayList<HashMap<String, Object>> filtered = new ArrayList<>();
			for (HashMap<String, Object> item : activeData) {
				if (item != null && cleanText(safeStr(item, "title", "")).toLowerCase(Locale.US).contains(q)) {
					filtered.add(item);
				}
			}
			activeData = filtered;
		}
		if (pustakaSortMode == 1 || pustakaSortMode == 2) {
			final boolean asc = (pustakaSortMode == 1);
			Collections.sort(activeData, new Comparator<HashMap<String, Object>>() {
				@Override
				public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
					String ta = cleanText(safeStr(a, "title", "")).toLowerCase(Locale.US);
					String tb = cleanText(safeStr(b, "title", "")).toLowerCase(Locale.US);
					return asc ? ta.compareTo(tb) : tb.compareTo(ta);
				}
			});
		}
		if (textPustakaCountBadge != null) textPustakaCountBadge.setText(activeData.size() + " item");
		if (activeData.isEmpty()) {
			currentPustakaDisplayItems.clear();
			if (layoutPustakaEmptyState != null) {
				layoutPustakaEmptyState.setVisibility(View.VISIBLE);
				if (textPustakaEmptyTitle != null) textPustakaEmptyTitle.setText(emptyTitle);
				if (textPustakaEmptyDesc != null) textPustakaEmptyDesc.setText(emptyDesc);
			}
			recyclerPustakaList.setVisibility(View.GONE);
		} else {
			currentPustakaDisplayItems.clear();
			currentPustakaDisplayItems.addAll(activeData);
			if (layoutPustakaEmptyState != null) layoutPustakaEmptyState.setVisibility(View.GONE);
			recyclerPustakaList.setVisibility(View.VISIBLE);
			recyclerPustakaList.setAdapter(new PustakaListAdapter(activeData, activePustakaTab, sectionLabel));
		}
	}

	private void openDownloadedVideoSafely(String filePath, String title) {
		if (filePath == null || filePath.trim().isEmpty()) {
			DongflixToast.show(this, "File video tidak ditemukan");
			return;
		}
		File videoFile = new File(filePath);
		if (!videoFile.exists() || !videoFile.canRead() || videoFile.length() <= 0L) {
			DongflixToast.show(this, "File video rusak atau sudah dihapus");
			renderActivePustakaTab();
			return;
		}
		try {
			Intent intent = new Intent(Intent.ACTION_VIEW);
			Uri uri;
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
				uri = androidx.core.content.FileProvider.getUriForFile(
					this,
					getPackageName() + ".fileprovider",
					videoFile
				);
				intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
			} else {
				uri = Uri.fromFile(videoFile);
			}
			intent.setDataAndType(uri, "video/*");
			startActivity(Intent.createChooser(intent, "Putar " + title));
		} catch (Exception e) {
			DongflixToast.show(this, "Tidak ada pemutar video yang mendukung file ini");
		}
	}

	private void removePustakaItem(int mode, HashMap<String, Object> item) {
		if (item == null) return;
		if (mode == 0) {
			String slug = safeStr(item, "slug", "");
			if (!slug.isEmpty() && !currentUserKey.isEmpty()) {
				FirebaseDatabase.getInstance(FIREBASE_DB_URL)
					.getReference("user_history").child(currentUserKey).child(slug)
					.removeValue();
			}
			historyList.remove(item);
			renderContinueWatchingCards();
			renderActivePustakaTab();
		} else if (mode == 1) {
			String slug = safeStr(item, "slug", "");
			if (!slug.isEmpty()) {
				if (favPrefs != null) favPrefs.edit().remove("fav_" + slug).apply();
				if (!currentUserKey.isEmpty()) {
					FirebaseDatabase.getInstance(FIREBASE_DB_URL)
						.getReference("user_favorites").child(currentUserKey).child(slug)
						.removeValue();
				}
			}
			favoritesList.remove(item);
			renderActivePustakaTab();
		} else {
			String path = safeStr(item, "file_path", "");
			String taskId = safeStr(item, "id", "");
			if (!taskId.isEmpty()) {
				DongflixDownloadManager.getInstance().removeTask(this, taskId);
			}
			if (!path.isEmpty()) {
				try {
					File f = new File(path);
					if (f.exists()) f.delete();
				} catch (Exception ignored) {}
			}
			loadLocalDownloads();
			renderActivePustakaTab();
		}
	}

	private ArrayList<HashMap<String, Object>> buildGroupedDownloads() {
		LinkedHashMap<String, ArrayList<HashMap<String, Object>>> grouped = new LinkedHashMap<>();
		for (HashMap<String, Object> item : downloadsList) {
			if (item == null) continue;
			String title = cleanText(safeStr(item, "title", "Video Offline")).trim();
			if (title.isEmpty()) title = "Video Offline";
			String key = title.toLowerCase(Locale.US);
			ArrayList<HashMap<String, Object>> eps = grouped.get(key);
			if (eps == null) {
				eps = new ArrayList<>();
				grouped.put(key, eps);
			}
			eps.add(item);
		}
		ArrayList<HashMap<String, Object>> result = new ArrayList<>();
		for (ArrayList<HashMap<String, Object>> eps : grouped.values()) {
			if (eps == null || eps.isEmpty()) continue;
			HashMap<String, Object> first = eps.get(0);
			String title = cleanText(safeStr(first, "title", "Video Offline")).trim();
			if (title.isEmpty()) title = "Video Offline";
			String cover = "";
			for (HashMap<String, Object> ep : eps) {
				String c = safeStr(ep, "cover", "");
				if (c.isEmpty()) c = safeStr(ep, "poster", "");
				if (!c.isEmpty()) { cover = c; break; }
			}
			if (cover.isEmpty()) {
				String lowerTitle = title.toLowerCase(Locale.US);
				for (HashMap<String, Object> h : historyList) {
					if (cleanText(safeStr(h, "title", "")).trim().toLowerCase(Locale.US).equals(lowerTitle)) {
						cover = safeStr(h, "cover", "");
						if (!cover.isEmpty()) break;
					}
				}
			}
			if (cover.isEmpty()) {
				String lowerTitle = title.toLowerCase(Locale.US);
				for (HashMap<String, Object> f : favoritesList) {
					if (cleanText(safeStr(f, "title", "")).trim().toLowerCase(Locale.US).equals(lowerTitle)) {
						cover = safeStr(f, "cover", "");
						if (!cover.isEmpty()) break;
					}
				}
			}
			HashMap<String, Object> summary = new HashMap<>();
			summary.put("title", title);
			summary.put("cover", cover);
			summary.put("episodes", eps);
			result.add(summary);
		}
		return result;
	}

	@SuppressWarnings("unchecked")
	private void showDownloadedEpisodesBottomSheet(final String title, final String cover, final ArrayList<HashMap<String, Object>> episodes) {
		if (episodes == null || episodes.isEmpty() || isFinishing() || isDestroyed()) {
			DongflixToast.show(this, "Belum ada episode yang diunduh");
			return;
		}
		final com.google.android.material.bottomsheet.BottomSheetDialog dialog =
			new com.google.android.material.bottomsheet.BottomSheetDialog(this);
		float d = getResources().getDisplayMetrics().density;
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (14 * d), (int) (18 * d), (int) (22 * d));
		GradientDrawable sheetBg = new GradientDrawable();
		sheetBg.setColor(Color.parseColor("#111318"));
		sheetBg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(sheetBg);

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

		TextView tvHead = new TextView(this);
		tvHead.setText(title);
		tvHead.setTextColor(Color.WHITE);
		tvHead.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
		tvHead.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvHead.setMaxLines(2);
		tvHead.setEllipsize(TextUtils.TruncateAt.END);
		root.addView(tvHead);

		TextView tvCount = new TextView(this);
		tvCount.setText(episodes.size() + " Episode Tersedia Offline");
		tvCount.setTextColor(Color.parseColor("#94A3B8"));
		tvCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
		tvCount.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		cLp.topMargin = (int) (4 * d);
		cLp.bottomMargin = (int) (14 * d);
		tvCount.setLayoutParams(cLp);
		root.addView(tvCount);

		ScrollView sv = new ScrollView(this);
		sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
		LinearLayout list = new LinearLayout(this);
		list.setOrientation(LinearLayout.VERTICAL);

		for (final HashMap<String, Object> epItem : episodes) {
			if (epItem == null) continue;
			final String epLabel = safeStr(epItem, "episode", "Episode");
			final String path = safeStr(epItem, "file_path", "");
			final String url = safeStr(epItem, "url", "");
			final String st = safeStr(epItem, "status", "completed");
			final boolean isActive = Boolean.TRUE.equals(epItem.get("is_active_download"));
			final int pct = (int) Math.max(0L, Math.min(100L, parseLongSafe(epItem.get("progress"))));
			String sizeMb = safeStr(epItem, "size_mb", "");

			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			row.setPadding((int) (14 * d), (int) (12 * d), (int) (12 * d), (int) (12 * d));
			LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			rLp.bottomMargin = (int) (8 * d);
			row.setLayoutParams(rLp);
			GradientDrawable rBg = new GradientDrawable();
			rBg.setColor(Color.parseColor("#181B22"));
			rBg.setCornerRadius(14 * d);
			rBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#1EFFFFFF"));
			row.setBackground(rBg);

			LinearLayout col = new LinearLayout(this);
			col.setOrientation(LinearLayout.VERTICAL);
			col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			TextView tvEpTitle = new TextView(this);
			tvEpTitle.setText(epLabel);
			tvEpTitle.setTextColor(Color.WHITE);
			tvEpTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
			tvEpTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			col.addView(tvEpTitle);

			TextView tvEpSub = new TextView(this);
			if ("failed".equals(st)) {
				tvEpSub.setText("Unduhan gagal - Ketuk untuk coba lagi");
				tvEpSub.setTextColor(Color.parseColor("#F87171"));
			} else if (isActive) {
				tvEpSub.setText("Mengunduh " + pct + "%");
				tvEpSub.setTextColor(Color.parseColor("#38BDF8"));
			} else {
				tvEpSub.setText("Offline" + (sizeMb.isEmpty() ? "" : " - " + sizeMb));
				tvEpSub.setTextColor(Color.parseColor("#94A3B8"));
			}
			tvEpSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			tvEpSub.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			subLp.topMargin = (int) (2 * d);
			tvEpSub.setLayoutParams(subLp);
			col.addView(tvEpSub);
			row.addView(col);

			ImageView ivPlay = new ImageView(this);
			LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d));
			pLp.rightMargin = (int) (8 * d);
			ivPlay.setLayoutParams(pLp);
			ivPlay.setPadding((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
			ivPlay.setImageResource(R.drawable.ic_play);
			ivPlay.setColorFilter(Color.parseColor("#3B82F6"));
			row.addView(ivPlay);

			ImageView ivDel = new ImageView(this);
			LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d));
			ivDel.setLayoutParams(delLp);
			ivDel.setPadding((int) (5 * d), (int) (5 * d), (int) (5 * d), (int) (5 * d));
			ivDel.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);
			ivDel.setColorFilter(Color.parseColor("#94A3B8"));
			ivDel.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					dialog.dismiss();
					removePustakaItem(2, epItem);
					DongflixToast.show(MainActivity.this, "Episode offline dihapus");
				}
			});
			row.addView(ivDel);

			row.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if ("failed".equals(st) && !url.isEmpty()) {
						dialog.dismiss();
						DongflixToast.show(MainActivity.this, "Mengulang unduhan di latar belakang...");
						DongflixDownloadManager.getInstance().startDownload(MainActivity.this, title, epLabel, url);
						return;
					}
					if (isActive) {
						DongflixToast.show(MainActivity.this, "Unduhan masih berjalan (" + pct + "%)");
						return;
					}
					File videoFile = new File(path);
					if (path.isEmpty() || !videoFile.exists() || videoFile.length() <= 0L) {
						DongflixToast.show(MainActivity.this, "File video tidak ditemukan atau rusak");
						return;
					}
					dialog.dismiss();
					Intent intent = new Intent(MainActivity.this, WatchActivity.class);
					intent.putExtra("local_file_path", path);
					intent.putExtra("local_title", title);
					intent.putExtra("local_episode", epLabel);
					intent.putExtra("fullscreen_only", true);
					startActivity(intent);
				}
			});
			list.addView(row);
		}

		sv.addView(list);
		root.addView(sv);
		dialog.setContentView(root);
		dialog.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
			@Override
			public void onShow(android.content.DialogInterface dIfc) {
				View bs = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (bs != null) {
					bs.setBackgroundColor(Color.TRANSPARENT);
				}
			}
		});
		dialog.show();
	}

	private ArrayList<HashMap<String, Object>> getMergedFavoritesList() {
		LinkedHashMap<String, HashMap<String, Object>> dedup = new LinkedHashMap<>();
		for (HashMap<String, Object> item : favoritesList) {
			String s = safeStr(item, "slug", "");
			if (!s.isEmpty()) dedup.put(s, item);
		}
		if (favPrefs != null) {
			for (Map.Entry<String, ?> e : favPrefs.getAll().entrySet()) {
				if (e.getKey().startsWith("fav_") && e.getValue() instanceof String) {
					try {
						HashMap<String, Object> localMap = new Gson().fromJson(
							e.getValue().toString(), new TypeToken<HashMap<String, Object>>(){}.getType()
						);
						if (localMap != null) {
							String s = safeStr(localMap, "slug", e.getKey().substring(4));
							if (!dedup.containsKey(s)) dedup.put(s, localMap);
						}
					} catch (Exception ignored) {}
				}
			}
		}
		return new ArrayList<>(dedup.values());
	}

	private ArrayList<HashMap<String, Object>> sortCatalogByViews(
		List<HashMap<String, Object>> src, final Map<String, Long> primary, final Map<String, Long> secondary
	) {
		ArrayList<HashMap<String, Object>> sorted = new ArrayList<>(src);
		Collections.sort(sorted, new Comparator<HashMap<String, Object>>() {
			@Override
			public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
				String sA = safeStr(a, "slug", "");
				String sB = safeStr(b, "slug", "");
				long pA = primary.containsKey(sA) ? primary.get(sA) : 0L;
				long pB = primary.containsKey(sB) ? primary.get(sB) : 0L;
				if (pB != pA) return Long.compare(pB, pA);
				if (secondary == null) return 0;
				long secA = secondary.containsKey(sA) ? secondary.get(sA) : 0L;
				long secB = secondary.containsKey(sB) ? secondary.get(sB) : 0L;
				return Long.compare(secB, secA);
			}
		});
		return sorted;
	}

	private void sortAndRenderPopularSections() {
		if (fullCatalogList == null || fullCatalogList.isEmpty()) return;
		ArrayList<HashMap<String, Object>> todaySorted = sortCatalogByViews(fullCatalogList, viewsDailyMap, viewsTotalMap);
		ArrayList<HashMap<String, Object>> dongflixSorted = sortCatalogByViews(fullCatalogList, viewsTotalMap, viewsDailyMap);
		ArrayList<HashMap<String, Object>> todaySlice = new ArrayList<>(todaySorted.subList(0, Math.min(8, todaySorted.size())));
		ArrayList<HashMap<String, Object>> dongflixPopularSlice = new ArrayList<>(dongflixSorted.subList(0, Math.min(10, dongflixSorted.size())));
		try {
			getSharedPreferences("dongflix_popular_cache", MODE_PRIVATE)
				.edit()
				.putString("popular_dongflix_json", new Gson().toJson(dongflixPopularSlice))
				.apply();
		} catch (Exception ignored) {}
		bindSectionLikePopularToday(recyclerPopular, todaySlice);
		bindPopularDongflixLandscape(recyclerPopularDongflix, dongflixPopularSlice);
		if (recyclerSearchList != null && (inputSearch == null || inputSearch.getText().toString().trim().isEmpty())) {
			recyclerSearchList.setAdapter(new ListPopularAdapter(dongflixPopularSlice));
		}
		populateCategorizedSections();
		if (activeNavTabIndex == 1) renderJelajahiGrid();
	}

	private long getLikeCountForItem(HashMap<String, Object> item) {
		if (item == null) return 0L;
		String rawSlug = safeStr(item, "slug", "");
		if (!rawSlug.isEmpty()) {
			String key = rawSlug.replaceAll("[.#$\\[\\]/]", "_");
			Long c = likesTotalMap.get(key);
			if (c != null) return c;
		}
		return parseJelajahiNum(item.get("likes"));
	}

	private void attachFirebasePopularityListeners() {
		attachFirebasePopularityListeners(false);
	}

	private void attachFirebasePopularityListeners(boolean forceRefresh) {
		Calendar cal = Calendar.getInstance();
		final String todayStr = String.format(Locale.US, "%04d-%02d-%02d",
			cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));

		// Cache sekali per buka aplikasi; hanya request ulang saat refresh manual atau ganti hari
		if (!forceRefresh && sPopularityCacheLoaded && todayStr.equals(sPopularityCacheDate)) {
			viewsTotalMap.clear();
			viewsTotalMap.putAll(sCachedViewsTotal);
			viewsDailyMap.clear();
			viewsDailyMap.putAll(sCachedViewsDaily);
			likesTotalMap.clear();
			likesTotalMap.putAll(sCachedLikes);
			sortAndRenderPopularSections();
			return;
		}

		detachFirebasePopularityListeners();
		DatabaseReference rootDb = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference();
		viewsTotalRef = rootDb.child("views_total");
		viewsDailyTodayRef = rootDb.child("views_daily").child(todayStr);
		mediaStatsRef = rootDb.child("likes_total");
		viewsTotalListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snap) {
				if (isFinishing() || isDestroyed()) return;
				viewsTotalMap.clear();
				if (snap.exists()) {
					for (DataSnapshot child : snap.getChildren()) {
						if (child.getKey() != null) {
							viewsTotalMap.put(child.getKey(), parseLongSafe(child.getValue()));
						}
					}
				}
				sCachedViewsTotal.clear();
				sCachedViewsTotal.putAll(viewsTotalMap);
				sPopularityCacheLoaded = true;
				sPopularityCacheDate = todayStr;
				sortAndRenderPopularSections();
			}
			@Override public void onCancelled(@NonNull DatabaseError error) {}
		};
		viewsDailyListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snap) {
				if (isFinishing() || isDestroyed()) return;
				viewsDailyMap.clear();
				if (snap.exists()) {
					for (DataSnapshot child : snap.getChildren()) {
						if (child.getKey() != null) {
							viewsDailyMap.put(child.getKey(), parseLongSafe(child.getValue()));
						}
					}
				}
				sCachedViewsDaily.clear();
				sCachedViewsDaily.putAll(viewsDailyMap);
				sPopularityCacheLoaded = true;
				sPopularityCacheDate = todayStr;
				sortAndRenderPopularSections();
			}
			@Override public void onCancelled(@NonNull DatabaseError error) {}
		};
		mediaStatsListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snap) {
				if (isFinishing() || isDestroyed()) return;
				likesTotalMap.clear();
				if (snap.exists()) {
					for (DataSnapshot child : snap.getChildren()) {
						if (child.getKey() != null) {
							long lc = parseLongSafe(child.getValue());
							if (lc > 0L) likesTotalMap.put(child.getKey(), lc);
						}
					}
				}
				sCachedLikes.clear();
				sCachedLikes.putAll(likesTotalMap);
				sPopularityCacheLoaded = true;
				sPopularityCacheDate = todayStr;
				sortAndRenderPopularSections();
			}
			@Override public void onCancelled(@NonNull DatabaseError error) {}
		};
		viewsTotalRef.addListenerForSingleValueEvent(viewsTotalListener);
		viewsDailyTodayRef.addListenerForSingleValueEvent(viewsDailyListener);
		mediaStatsRef.addListenerForSingleValueEvent(mediaStatsListener);
	}

	private void detachFirebasePopularityListeners() {
		if (viewsTotalRef != null && viewsTotalListener != null) {
			viewsTotalRef.removeEventListener(viewsTotalListener);
		}
		if (viewsDailyTodayRef != null && viewsDailyListener != null) {
			viewsDailyTodayRef.removeEventListener(viewsDailyListener);
		}
		if (mediaStatsRef != null && mediaStatsListener != null) {
			mediaStatsRef.removeEventListener(mediaStatsListener);
		}
	}

	private boolean isFavoriteSlug(String slug) {
		return favPrefs != null && slug != null && !slug.isEmpty() && favPrefs.contains("fav_" + slug);
	}

	private void toggleFavoriteItem(HashMap<String, Object> item) {
		if (favPrefs == null || item == null) return;
		String slug = safeStr(item, "slug", "");
		String title = safeStr(item, "title", "Donghua");
		if (slug.isEmpty()) return;
		DatabaseReference favNode = !currentUserKey.isEmpty()
			? FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("user_favorites").child(currentUserKey).child(slug)
			: null;
		if (isFavoriteSlug(slug)) {
			favPrefs.edit().remove("fav_" + slug).apply();
			if (favNode != null) favNode.removeValue();
			DongflixToast.show(this, "Dihapus dari Daftarku");
		} else {
			favPrefs.edit().putString("fav_" + slug, new Gson().toJson(item)).apply();
			if (favNode != null) favNode.setValue(item);
			DongflixToast.show(this, "Disimpan ke Daftarku: " + title);
		}
		updateHeroFavoriteIcon(slug);
		if (activePustakaTab == 1) renderActivePustakaTab();
	}

	private void updateHeroFavoriteIcon(String slug) {
		if (imgHeroFavorite == null) return;
		if (isFavoriteSlug(slug)) {
			imgHeroFavorite.setImageResource(R.drawable.ic_bookmark_filled);
			imgHeroFavorite.setColorFilter(Color.parseColor("#3B82F6"));
		} else {
			imgHeroFavorite.setImageResource(R.drawable.ic_bookmark);
			imgHeroFavorite.setColorFilter(Color.WHITE);
		}
	}

	private void openWatchBySlug(String slug) {
		if (slug == null || slug.trim().isEmpty()) return;
		hideKeyboard();
		StreamExtractorHelper.prefetchForSlug(slug.trim());
		Intent intent = new Intent(this, WatchActivity.class);
		intent.putExtra("slug", slug.trim());
		startActivity(intent);
		overridePendingTransition(R.anim.slide_up_enter, R.anim.no_anim);
	}

	private void openDetailBySlug(String slug) {
		openDetailBySlug(slug, null);
	}

	private void openDetailBySlug(String slug, HashMap<String, Object> item) {
		if (slug == null || slug.trim().isEmpty()) return;
		hideKeyboard();
		StreamExtractorHelper.prefetchForSlug(slug.trim());
		Intent intent = new Intent(this, DetailActivity.class);
		intent.putExtra("slug", slug.trim());
		if (item != null) {
			String t = safeStr(item, "title", "");
			String c = safeStr(item, "cover", "");
			String bn = safeStr(item, "banner", safeStr(item, "bannerUrl", safeStr(item, "banner_url", "")));
			String st = safeStr(item, "status", "");
			String rt = safeStr(item, "rating", safeStr(item, "score", ""));
			String ep = safeStr(item, "latest_episode", safeStr(item, "episode", ""));
			if (!t.isEmpty()) intent.putExtra("title", t);
			if (!c.isEmpty()) intent.putExtra("cover", c);
			if (!bn.isEmpty()) intent.putExtra("banner", bn);
			if (!st.isEmpty()) intent.putExtra("status", st);
			if (!rt.isEmpty()) intent.putExtra("rating", rt);
			if (!ep.isEmpty()) intent.putExtra("latest_episode", ep);
		}
		startActivity(intent);
		overridePendingTransition(R.anim.slide_up_enter, R.anim.no_anim);
	}

	private void openNotificationsSheet() {
		startActivity(new Intent(this, NotificationActivity.class));
	}

	private void showKeyboardOnSearch() {
		if (inputSearch == null) return;
		inputSearch.requestFocus();
		inputSearch.postDelayed(new Runnable() {
			@Override
			public void run() {
				InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
				if (imm != null) imm.showSoftInput(inputSearch, InputMethodManager.SHOW_IMPLICIT);
			}
		}, 120);
	}

	private void hideKeyboard() {
		if (inputSearch == null) return;
		InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
		if (imm != null) imm.hideSoftInputFromWindow(inputSearch.getWindowToken(), 0);
	}

	private Drawable createMainShimmerDrawable(final float cornerRadiusPx) {
		GradientDrawable placeholder = new GradientDrawable();
		placeholder.setShape(GradientDrawable.RECTANGLE);
		placeholder.setColor(Color.parseColor("#111318"));
		placeholder.setCornerRadius(cornerRadiusPx);
		return placeholder;
	}

	private void startMainShimmer() {
		isMainLoading = true;
	}

	private void stopMainShimmer() {
		isMainLoading = false;
		if (mainShimmerAnimator != null) {
			mainShimmerAnimator.cancel();
			mainShimmerAnimator = null;
		}
	}

	@Override
	protected void onDestroy() {
		if (isDownloadReceiverRegistered) {
			try {
				unregisterReceiver(downloadProgressReceiver);
			} catch (Exception ignored) {}
			isDownloadReceiverRegistered = false;
		}
		stopMainShimmer();
		stopHeroAutoSlider();
		DongflixToast.dismissCurrent();
		detachFirebasePopularityListeners();
		DongflixNotificationHelper.detachListener();
		if (userProfileRef != null && userProfileListener != null) {
			userProfileRef.removeEventListener(userProfileListener);
		}
		chatTickerHandler.removeCallbacksAndMessages(null);
		jelajahiPagingHandler.removeCallbacksAndMessages(null);
		if (jelajahiSkeletonHelper != null) jelajahiSkeletonHelper.stop();
		feedSeekHandler.removeCallbacksAndMessages(null);
		for (com.google.android.exoplayer2.ExoPlayer ep : feedExoCache.values()) {
			try { if (ep != null) ep.release(); } catch (Exception ignored) {}
		}
		feedExoCache.clear();
		feedPlayerListeners.clear();
		for (com.google.android.exoplayer2.ExoPlayer ep : activeFeedExoPlayers) {
			try { if (ep != null) ep.release(); } catch (Exception ignored) {}
		}
		activeFeedExoPlayers.clear();
		for (com.google.android.exoplayer2.ExoPlayer sp : activeSoundExoPlayers) {
			try { if (sp != null) sp.release(); } catch (Exception ignored) {}
		}
		activeSoundExoPlayers.clear();
		feedSoundPlayersByPos.clear();
		if (!isChangingConfigurations()) {
			FeedVideoCache.clearCache(this);
			if (isFinishing()) {
				DongflixPlayerManager.getInstance().stopAndCloseEverything(this);
			}
		}
		super.onDestroy();
	}

	private void setupChatGlobalTicker() {
		layoutChatTicker = findViewById(R.id.layout_chat_global_ticker);
		View recapCard = findViewById(R.id.layout_yearly_recap_card);
		if (recapCard != null) {
			if (NewYearFireworksView.isRecapBannerHidden()) {
				recapCard.setVisibility(View.GONE);
			} else {
				recapCard.setVisibility(View.VISIBLE);
				if (recapCard instanceof RekapBannerView) {
					((RekapBannerView) recapCard).setFont(FontHelper.getRegular(this));
				}
				recapCard.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						Intent i = new Intent(MainActivity.this, RecapActivity.class);
						i.putExtra("display_name", currentDisplayName);
						i.putExtra("photo_url", currentPhotoUrl);
						i.putExtra("user_key", currentUserKey);
						startActivity(i);
					}
				});
			}
		}
		chatTickerSlot = findViewById(R.id.chat_ticker_slot);
		imgChatTickerIcon = findViewById(R.id.img_chat_ticker_icon);
		imgChatTickerAvatar = findViewById(R.id.img_chat_ticker_avatar);
		chatTickerAvatarWrap = findViewById(R.id.chat_ticker_avatar_wrap);
		imgChatTickerArrow = findViewById(R.id.img_chat_ticker_arrow);
		viewChatOnlineDot = findViewById(R.id.view_chat_online_dot);
		tvChatTickerAuthor = findViewById(R.id.tv_chat_ticker_author);
		tvChatTickerMsg = findViewById(R.id.tv_chat_ticker_msg);
		TextView tvLabel = findViewById(R.id.tv_chat_ticker_label);
		if (layoutChatTicker == null) return;
		float d = getResources().getDisplayMetrics().density;
		layoutChatTicker.setBackground(new ChatGlobalBannerDrawable(layoutChatTicker, d));
		if (viewChatOnlineDot != null) {
			GradientDrawable dotBg = new GradientDrawable();
			dotBg.setShape(GradientDrawable.OVAL);
			dotBg.setColor(Color.parseColor("#22C55E"));
			dotBg.setStroke(Math.max(1, (int) (1.5f * d)), Color.parseColor("#111318"));
			viewChatOnlineDot.setBackground(dotBg);
			if (!ThemeAccentHelper.isLiteModeEnabled(this)) {
				ObjectAnimator dotBlink = ObjectAnimator.ofFloat(viewChatOnlineDot, "alpha", 1f, 0.2f);
				dotBlink.setDuration(750L);
				dotBlink.setRepeatMode(ValueAnimator.REVERSE);
				dotBlink.setRepeatCount(ValueAnimator.INFINITE);
				dotBlink.start();
			}
		}
		if (chatTickerAvatarWrap != null) {
			if (imgChatTickerAvatar != null) imgChatTickerAvatar.setVisibility(View.GONE);
			chatTickerAvatarDecor = new AvatarDecorationView(this, 20, false);
			FrameLayout.LayoutParams decorLp = new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
			);
			chatTickerAvatarDecor.setLayoutParams(decorLp);
			chatTickerAvatarWrap.addView(chatTickerAvatarDecor);
		} else if (imgChatTickerAvatar != null) {
			imgChatTickerAvatar.setOutlineProvider(new ViewOutlineProvider() {
				@Override
				public void getOutline(View view, Outline outline) {
					outline.setOval(0, 0, view.getWidth(), view.getHeight());
				}
			});
			imgChatTickerAvatar.setClipToOutline(true);
		}
		if (tvLabel != null) {
			tvLabel.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
			tvLabel.setBackground(null);
		}
		if (tvChatTickerAuthor != null) tvChatTickerAuthor.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		if (tvChatTickerMsg != null) tvChatTickerMsg.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		if (chatTickerSlot != null && tvChatTickerAuthor != null && chatTickerSlot.findViewWithTag("chat_ticker_role_badge") == null) {
			ImageView ivBadge = new ImageView(this);
			ivBadge.setTag("chat_ticker_role_badge");
			ivBadge.setScaleType(ImageView.ScaleType.FIT_CENTER);
			ivBadge.setVisibility(View.GONE);
			LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams((int) (13 * d), (int) (13 * d));
			bLp.leftMargin = (int) (3 * d);
			bLp.rightMargin = (int) (2 * d);
			int aIdx = chatTickerSlot.indexOfChild(tvChatTickerAuthor);
			chatTickerSlot.addView(ivBadge, aIdx + 1, bLp);
		}
		layoutChatTicker.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				startActivity(new Intent(MainActivity.this, ChatActivity.class));
			}
		});
		// Mount leaderboard card right below Chat Global ticker and auto-scroll it
		if (layoutChatTicker.getParent() instanceof ViewGroup) {
			ViewGroup parent = (ViewGroup) layoutChatTicker.getParent();
			int idx = parent.indexOfChild(layoutChatTicker);
			ensureHeroLeaderboardCard();
			if (heroLeaderboardCard.getParent() instanceof ViewGroup) {
				((ViewGroup) heroLeaderboardCard.getParent()).removeView(heroLeaderboardCard);
			}
			parent.addView(heroLeaderboardCard, idx + 1);
			renderHeroLeaderboardCard();
			startLeaderboardAutoScroll();
		}
	}

	private final HashMap<String, String> chatTickerRoleCache = new HashMap<>();

	private String resolveRoleBadgeType(String email, String status, String role, boolean isDonatur) {
		if ("admin".equalsIgnoreCase(status) || "admin".equalsIgnoreCase(role) || "zahrulms01@gmail.com".equalsIgnoreCase(email)) {
			return "admin";
		}
		if ("moderator".equalsIgnoreCase(status) || "moderator".equalsIgnoreCase(role)) {
			return "moderator";
		}
		if (isDonatur) {
			return "donatur";
		}
		return "";
	}

	private void applyChatTickerRoleBadge(String badgeType) {
		if (chatTickerSlot == null) return;
		ImageView ivBadge = chatTickerSlot.findViewWithTag("chat_ticker_role_badge");
		if (ivBadge == null) return;
		if ("admin".equals(badgeType)) {
			ivBadge.setImageResource(R.drawable.ic_crown_admin);
			ivBadge.setVisibility(View.VISIBLE);
		} else if ("moderator".equals(badgeType)) {
			ivBadge.setImageResource(R.drawable.ic_moderator_badge);
			ivBadge.setVisibility(View.VISIBLE);
		} else if ("donatur".equals(badgeType)) {
			ivBadge.setImageResource(R.drawable.ic_verified_blue);
			ivBadge.setVisibility(View.VISIBLE);
		} else {
			ivBadge.setVisibility(View.GONE);
		}
	}

	private void fetchChatTickerRoleIfNeeded(final String email, final HashMap<String, String> msg) {
		if (email == null || email.trim().isEmpty()) return;
		final String cleanEmail = email.trim().toLowerCase(Locale.US);
		String cached = chatTickerRoleCache.get(cleanEmail);
		if (cached != null) {
			msg.put("badgeType", cached);
			return;
		}
		final String userKey = cleanEmail.replace(".", ",");
		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("users")
			.child(userKey)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed() || !snap.exists()) return;
					String st = snap.child("status").getValue() != null ? String.valueOf(snap.child("status").getValue()).trim() : "";
					String rl = snap.child("role").getValue() != null ? String.valueOf(snap.child("role").getValue()).trim() : "";
					boolean don = Boolean.TRUE.equals(snap.child("isDonatur").getValue(Boolean.class));
					String badge = resolveRoleBadgeType(cleanEmail, st, rl, don);
					chatTickerRoleCache.put(cleanEmail, badge);
					msg.put("badgeType", badge);
					if (!chatTickerMessages.isEmpty() && chatTickerIndex >= 0 && chatTickerIndex < chatTickerMessages.size()
						&& chatTickerMessages.get(chatTickerIndex) == msg) {
						applyChatTickerRoleBadge(badge);
					}
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private void attachGlobalChatTickerListener() {
		if (layoutChatTicker == null) return;
		if (isOfflineMode) {
			layoutChatTicker.setVisibility(View.GONE);
			return;
		}
		try {
			FirebaseDatabase.getInstance(FIREBASE_DB_URL)
				.getReference("live_chat")
				.limitToLast(5)
				.addListenerForSingleValueEvent(new ValueEventListener() {
					@Override
					public void onDataChange(@NonNull DataSnapshot snapshot) {
						chatTickerMessages.clear();
						for (DataSnapshot child : snapshot.getChildren()) {
							String author = "";
							Object aObj = child.child("author").getValue();
							if (aObj != null) author = String.valueOf(aObj).trim();
							if (author.isEmpty()) {
								Object uObj = child.child("username").getValue();
								if (uObj != null) author = String.valueOf(uObj).trim();
							}
							if (author.isEmpty()) author = "Anonim";
							String text = "";
							Object tObj = child.child("text").getValue();
							if (tObj != null) text = String.valueOf(tObj).trim();
							String stickerUrl = "";
							Object sObj = child.child("stickerUrl").getValue();
							if (sObj != null) stickerUrl = String.valueOf(sObj).trim();
							text = formatChatPreviewText(text, stickerUrl);
							if (text.isEmpty()) continue;
							String photo = "";
							Object pObj = child.child("photoURL").getValue();
							if (pObj != null) photo = String.valueOf(pObj).trim();
							String frame = "";
							Object fObj = child.child("avatarFrame").getValue();
							if (fObj != null) frame = String.valueOf(fObj).trim();
							String email = child.child("email").getValue() != null ? String.valueOf(child.child("email").getValue()).trim().toLowerCase(Locale.US) : "";
							String status = child.child("status").getValue() != null ? String.valueOf(child.child("status").getValue()).trim() : "";
							String role = child.child("role").getValue() != null ? String.valueOf(child.child("role").getValue()).trim() : "";
							boolean isDon = Boolean.TRUE.equals(child.child("isDonatur").getValue(Boolean.class));
							String badgeType = resolveRoleBadgeType(email, status, role, isDon);
							HashMap<String, String> msg = new HashMap<>();
							msg.put("author", author);
							msg.put("text", text);
							msg.put("photoURL", photo);
							msg.put("avatarFrame", frame);
							msg.put("email", email);
							msg.put("badgeType", badgeType);
							if (badgeType.isEmpty() && !email.isEmpty()) {
								fetchChatTickerRoleIfNeeded(email, msg);
							}
							chatTickerMessages.add(msg);
						}
						chatTickerHandler.removeCallbacksAndMessages(null);
						if (chatTickerMessages.isEmpty()) {
							if (tvChatTickerAuthor != null) tvChatTickerAuthor.setText("");
							if (tvChatTickerMsg != null) tvChatTickerMsg.setText("Belum ada pesan. Mulai ngobrol yuk");
							if (chatTickerAvatarWrap != null) chatTickerAvatarWrap.setVisibility(View.GONE);
							if (imgChatTickerAvatar != null) imgChatTickerAvatar.setVisibility(View.GONE);
							return;
						}
						chatTickerIndex = 0;
						showNextChatTickerMessage(false);
						if (chatTickerMessages.size() > 1) {
							chatTickerRunnable = new Runnable() {
								@Override
								public void run() {
									if (isFinishing() || isDestroyed() || chatTickerMessages.isEmpty()) return;
									chatTickerIndex = (chatTickerIndex + 1) % chatTickerMessages.size();
									showNextChatTickerMessage(true);
									chatTickerHandler.postDelayed(this, 3500L);
								}
							};
							chatTickerHandler.postDelayed(chatTickerRunnable, 3500L);
						}
					}
					@Override
					public void onCancelled(@NonNull DatabaseError error) {}
				});
		} catch (Exception ignored) {}
	}

	private String formatChatPreviewText(String rawText, String stickerUrl) {
		String t = rawText != null ? rawText.trim() : "";
		if (t.isEmpty()) {
			return (stickerUrl != null && !stickerUrl.trim().isEmpty()) ? "Stiker" : "";
		}
		boolean hasImage = false;
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\[([^\\]]+)\\]").matcher(t);
		StringBuffer sb = new StringBuffer();
		while (m.find()) {
			String inner = m.group(1) != null ? m.group(1).trim() : "";
			String low = inner.toLowerCase(Locale.US);
			boolean isImg = (low.startsWith("http://") || low.startsWith("https://"))
				&& (low.contains("res.cloudinary.com") || low.contains("/image/upload/")
					|| low.endsWith(".jpg") || low.endsWith(".jpeg") || low.endsWith(".png")
					|| low.endsWith(".gif") || low.endsWith(".webp"));
			if (isImg) {
				hasImage = true;
				m.appendReplacement(sb, "");
			} else {
				m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(m.group(0)));
			}
		}
		m.appendTail(sb);
		String cleaned = sb.toString().trim();
		String lowClean = cleaned.toLowerCase(Locale.US);
		if ((lowClean.startsWith("http://") || lowClean.startsWith("https://"))
			&& (lowClean.contains("res.cloudinary.com") || lowClean.contains("/image/upload/")
				|| lowClean.endsWith(".jpg") || lowClean.endsWith(".jpeg") || lowClean.endsWith(".png")
				|| lowClean.endsWith(".gif") || lowClean.endsWith(".webp"))) {
			return "Gambar";
		}
		if (hasImage) {
			return cleaned.isEmpty() ? "Gambar" : ("Gambar • " + cleaned);
		}
		return cleaned;
	}

	private android.graphics.drawable.Drawable createInitialAvatarDrawable(String name) {
		float d = getResources().getDisplayMetrics().density;
		int size = Math.max(48, (int) (24 * d));
		Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
		Canvas canvas = new Canvas(bmp);
		int[] palette = new int[]{
			Color.parseColor("#2563EB"),
			Color.parseColor("#0284C7"),
			Color.parseColor("#7C3AED"),
			Color.parseColor("#059669"),
			Color.parseColor("#D97706"),
			Color.parseColor("#DB2777")
		};
		String clean = name != null ? name.trim() : "";
		int idx = clean.isEmpty() ? 0 : Math.abs(clean.hashCode()) % palette.length;
		Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		bgPaint.setColor(palette[idx]);
		float r = size / 2f;
		canvas.drawCircle(r, r, r, bgPaint);
		String initial = clean.isEmpty() ? "?" : clean.substring(0, 1).toUpperCase(Locale.US);
		Paint txtPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		txtPaint.setColor(Color.WHITE);
		txtPaint.setTextSize(size * 0.48f);
		txtPaint.setTypeface(Typeface.create(getOutfitTypeface(), Typeface.NORMAL));
		txtPaint.setTextAlign(Paint.Align.CENTER);
		Paint.FontMetrics fm = txtPaint.getFontMetrics();
		float textY = r - (fm.ascent + fm.descent) / 2f;
		canvas.drawText(initial, r, textY, txtPaint);
		return new android.graphics.drawable.BitmapDrawable(getResources(), bmp);
	}

	private void showNextChatTickerMessage(boolean animate) {
		if (chatTickerMessages.isEmpty() || isFinishing() || isDestroyed()) return;
		if (chatTickerIndex < 0 || chatTickerIndex >= chatTickerMessages.size()) chatTickerIndex = 0;
		final HashMap<String, String> msg = chatTickerMessages.get(chatTickerIndex);
		final String author = msg.get("author") != null ? msg.get("author") : "Anonim";
		final String text = msg.get("text") != null ? msg.get("text") : "";
		final String photo = msg.get("photoURL") != null ? msg.get("photoURL") : "";
		final String frame = msg.get("avatarFrame") != null ? msg.get("avatarFrame") : "";
		final String badgeType = msg.get("badgeType") != null ? msg.get("badgeType") : "";
		Runnable applyMsg = new Runnable() {
			@Override
			public void run() {
				if (tvChatTickerAuthor != null) {
					tvChatTickerAuthor.setTypeface(FontHelper.getSemiBold(MainActivity.this), Typeface.NORMAL);
					tvChatTickerAuthor.setText(author);
				}
				applyChatTickerRoleBadge(badgeType);
				if (tvChatTickerMsg != null) tvChatTickerMsg.setText(": " + text);
				if (chatTickerAvatarDecor != null && chatTickerAvatarWrap != null) {
					chatTickerAvatarWrap.setVisibility(View.VISIBLE);
					chatTickerAvatarDecor.bind(photo, author, frame);
				} else if (imgChatTickerAvatar != null) {
					imgChatTickerAvatar.setVisibility(View.VISIBLE);
					android.graphics.drawable.Drawable fallback = createInitialAvatarDrawable(author);
					if (!photo.isEmpty() && !isFinishing() && !isDestroyed()) {
						Glide.with(MainActivity.this)
							.load(Uri.parse(photo))
							.circleCrop()
							.placeholder(fallback)
							.error(fallback)
							.into(imgChatTickerAvatar);
					} else {
						imgChatTickerAvatar.setImageDrawable(fallback);
					}
				}
			}
		};
		if (!animate || chatTickerSlot == null) {
			applyMsg.run();
			return;
		}
		float d = getResources().getDisplayMetrics().density;
		chatTickerSlot.animate().cancel();
		chatTickerSlot.animate()
			.alpha(0f)
			.translationY(-8f * d)
			.setDuration(180L)
			.withEndAction(new Runnable() {
				@Override
				public void run() {
					applyMsg.run();
					chatTickerSlot.setTranslationY(8f * d);
					chatTickerSlot.animate()
						.alpha(1f)
						.translationY(0f)
						.setDuration(220L)
						.start();
				}
			})
			.start();
	}

	private void initialize() {
		dongflix_req = new RequestNetwork(this);
		pullRefreshIndicator = findViewById(R.id.pull_refresh_indicator);
		pullRefreshSpinner = findViewById(R.id.pull_refresh_spinner);
		imgPullRefreshIcon = findViewById(R.id.img_pull_refresh_icon);
		gridview1 = findViewById(R.id.gridview1);
		recyclerPopular = findViewById(R.id.recyclerPopular);
		recyclerPopularDongflix = findViewById(R.id.recyclerPopularDongflix);
		recyclerRomanceDonghua = findViewById(R.id.recyclerRomanceDonghua);
		recyclerCultivationDonghua = findViewById(R.id.recyclerCultivationDonghua);
		recyclerCompletedDonghua = findViewById(R.id.recyclerCompletedDonghua);
		recyclerComedyDonghua = findViewById(R.id.recyclerComedyDonghua);
		recyclerMysteryDonghua = findViewById(R.id.recyclerMysteryDonghua);
		recyclerMovieDonghua = findViewById(R.id.recyclerMovieDonghua);
		recyclerSearchList = findViewById(R.id.recycler_search_list);
		searchBarContainer = findViewById(R.id.search_bar_container);
		inputSearch = findViewById(R.id.input_search);
		btnClearSearch = findViewById(R.id.btn_clear_search);
		textSearchSectionLabel = findViewById(R.id.text_search_section_label);
		textHeroTitle = findViewById(R.id.text_hero_title);
		textHeroDesc = findViewById(R.id.text_hero_desc);
		textHeroEpsBadge = findViewById(R.id.text_hero_eps_badge);
		textHeroStatusBadge = findViewById(R.id.text_hero_status_badge);
		textSeeAll = findViewById(R.id.text_see_all);
		textPopularDongflixSeeAll = findViewById(R.id.text_popular_dongflix_see_all);
		textRomanceSeeAll = findViewById(R.id.text_romance_see_all);
		textCultivationSeeAll = findViewById(R.id.text_cultivation_see_all);
		textCompletedSeeAll = findViewById(R.id.text_completed_see_all);
		textComedySeeAll = findViewById(R.id.text_comedy_see_all);
		textMysterySeeAll = findViewById(R.id.text_mystery_see_all);
		textMovieSeeAll = findViewById(R.id.text_movie_see_all);
		imgHeroBanner = findViewById(R.id.img_hero_banner);
		imgHeroBgBlur = findViewById(R.id.img_hero_bg_blur);
		heroCardStage = findViewById(R.id.hero_card_stage);
		recyclerHeroSlider = findViewById(R.id.recycler_hero_slider);
		setupHeroSliderRecycler();
		showHomeSkeletonIfEmpty();
		heroSliderCard = findViewById(R.id.hero_slider_card);
		heroCardScrim = findViewById(R.id.hero_card_scrim);
		if (heroCardScrim != null) {
			heroCardScrim.setBackground(new GradientDrawable(
				GradientDrawable.Orientation.TOP_BOTTOM,
				new int[]{Color.TRANSPARENT, Color.parseColor("#8C0B0C10"), Color.parseColor("#EC0B0C10")}
			));
		}
		float heroD = getResources().getDisplayMetrics().density;
		if (textHeroEpsBadge != null) {
			GradientDrawable epsBg = new GradientDrawable();
			epsBg.setColor(Color.parseColor("#80111318"));
			epsBg.setCornerRadius(999f);
			epsBg.setStroke(Math.max(1, (int) (1 * heroD)), Color.parseColor("#33FFFFFF"));
			textHeroEpsBadge.setBackground(epsBg);
			textHeroEpsBadge.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		}
		if (textHeroStatusBadge != null) {
			GradientDrawable stBg = new GradientDrawable();
			stBg.setColor(0xB33B82F6);
			stBg.setCornerRadius(100f);
			textHeroStatusBadge.setBackground(stBg);
			textHeroStatusBadge.setTextColor(Color.WHITE);
			textHeroStatusBadge.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		}
		imgUserAvatar = findViewById(R.id.img_user_avatar);
		btnHeroPlay = null;
		btnHeroFavorite = null;
		imgHeroFavorite = null;
		imgPlayIcon = null;
		indicatorCapsule = findViewById(R.id.indicator_capsule);
		heroContainer = findViewById(R.id.hero_container);
		dot0 = findViewById(R.id.dot_0);
		dot1 = findViewById(R.id.dot_1);
		dot2 = findViewById(R.id.dot_2);
		dot3 = findViewById(R.id.dot_3);
		dot4 = findViewById(R.id.dot_4);
		topActionPill = findViewById(R.id.top_action_pill);
		topActionPillBlurBg = findViewById(R.id.top_action_pill_blur_bg);
		btnTopNotif = findViewById(R.id.btn_top_search);
		btnTopChat = findViewById(R.id.btn_top_chat);
		btnHeaderSearch = findViewById(R.id.btn_header_search);
		imgTopNotif = findViewById(R.id.img_top_search);
		imgTopChat = findViewById(R.id.img_top_chat);
		imgHeaderSearch = findViewById(R.id.img_header_search);
		layoutFeed = findViewById(R.id.layout_feed);
		navbarExpanded = findViewById(R.id.navbar);
		btnCompactHome = findViewById(R.id.btn_compact_home);
		miniPlayerInlineSlot = findViewById(R.id.mini_player_inline_slot);
		btnCircleSearch = findViewById(R.id.btn_circle_search);
		tabBeranda = findViewById(R.id.tab_beranda);
		tabJelajahi = findViewById(R.id.tab_jelajahi);
		tabPustaka = findViewById(R.id.tab_pustaka);
		tabSearchInline = findViewById(R.id.tab_search_inline);
		tabAkun = findViewById(R.id.tab_akun);
		imgHome = findViewById(R.id.img_home);
		imgJelajahi = findViewById(R.id.img_jelajahi);
		imgFavorite = findViewById(R.id.img_favorite);
		imgProfile = findViewById(R.id.img_profile);
		imgSearch = findViewById(R.id.img_search);
		txtHome = findViewById(R.id.txt_home);
		txtJelajahi = findViewById(R.id.txt_jelajahi);
		txtFavorite = findViewById(R.id.txt_favorite);
		txtProfile = findViewById(R.id.txt_profile);
		txtSearch = findViewById(R.id.txt_search);

		TextView[] navLabels = {txtHome, txtJelajahi, txtFavorite, txtProfile, txtSearch};
		for (TextView lbl : navLabels) {
			if (lbl != null) lbl.setVisibility(View.GONE);
		}

		final Map<TextView, String[]> seeAllConfig = new LinkedHashMap<>();
		seeAllConfig.put(textSeeAll, new String[]{"Baru Diupdate", "all"});
		seeAllConfig.put(textPopularDongflixSeeAll, new String[]{"Populer di Dongflix", "popular_dongflix"});
		seeAllConfig.put(textRomanceSeeAll, new String[]{"Romantis Tipis-Tipis", "romance"});
		seeAllConfig.put(textCultivationSeeAll, new String[]{"Kultivasi & Keabadian", "cultivation"});
		seeAllConfig.put(textCompletedSeeAll, new String[]{"Donghua Tamat", "completed"});
		seeAllConfig.put(textComedySeeAll, new String[]{"Komedi Ringan", "comedy"});
		seeAllConfig.put(textMysterySeeAll, new String[]{"Misteri & Teka-Teki", "mystery"});
		seeAllConfig.put(textMovieSeeAll, new String[]{"Donghua Movie", "movie"});
		for (Map.Entry<TextView, String[]> entry : seeAllConfig.entrySet()) {
			TextView tv = entry.getKey();
			final String sectionTitle = entry.getValue()[0];
			final String filterKey = entry.getValue()[1];
			if (tv != null) {
				attachRightIconToActionText(tv);
				tv.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						Intent intent = new Intent(MainActivity.this, CatalogActivity.class);
						intent.putExtra("section_title", sectionTitle);
						intent.putExtra("filter_type", filterKey);
						startActivity(intent);
					}
				});
			}
		}
		attachRightIconToActionText(textContinueSeeAll);
		applyHeaderActionIcons();
		if (btnTopNotif != null) {
			btnTopNotif.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) { openNotificationsSheet(); }
			});
		}
		if (btnHeroFavorite != null) {
			btnHeroFavorite.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) { if (currentHeroItem != null) toggleFavoriteItem(currentHeroItem); }
			});
		}
		if (btnTopChat != null) {
			btnTopChat.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) { startActivity(new Intent(MainActivity.this, PrivateChatActivity.class)); }
			});
		}
		if (btnHeaderSearch != null) {
			btnHeaderSearch.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					startActivityForResult(new Intent(MainActivity.this, DonghuaSearchActivity.class), REQ_DONGHUA_SEARCH);
				}
			});
		}
		if (gridview1 != null) {
			gridview1.setOnItemClickListener(new AdapterView.OnItemClickListener() {
				@Override
				public void onItemClick(AdapterView<?> p1, View p2, int pos, long p4) {
					if (listMap != null && pos < listMap.size()) {
						HashMap<String, Object> item = listMap.get(pos);
						if (item != null && !item.containsKey("is_loading")) openWatchBySlug(safeStr(item, "slug", ""));
					}
				}
			});
		}
		if (btnClearSearch != null) {
			btnClearSearch.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (inputSearch != null) {
						inputSearch.setText("");
						showKeyboardOnSearch();
					}
				}
			});
		}
		if (inputSearch != null) {
			inputSearch.addTextChangedListener(new TextWatcher() {
				@Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
				@Override public void onTextChanged(CharSequence s, int st, int b, int c) {
					String q = s.toString().trim().toLowerCase();
					if (btnClearSearch != null) btnClearSearch.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);
					if (q.isEmpty()) {
						if (textSearchSectionLabel != null) {
							textSearchSectionLabel.setVisibility(View.VISIBLE);
							applyTwoToneSectionTitle(textSearchSectionLabel, "Populer di Dongflix");
						}
						if (recyclerSearchList != null) recyclerSearchList.setAdapter(new ListPopularAdapter(listMap));
					} else {
						if (textSearchSectionLabel != null) textSearchSectionLabel.setVisibility(View.GONE);
						ArrayList<HashMap<String, Object>> filtered = new ArrayList<>();
						for (HashMap<String, Object> item : fullCatalogList) {
							if (safeStr(item, "title", "").toLowerCase().contains(q)
								|| safeStr(item, "genres", "").toLowerCase().contains(q)) {
								filtered.add(item);
							}
						}
						if (recyclerSearchList != null) recyclerSearchList.setAdapter(new ListPopularAdapter(filtered));
					}
				}
				@Override public void afterTextChanged(Editable s) {}
			});
		}
		_dongflix_req_request_listener = new RequestNetwork.RequestListener() {
			@Override
			public void onResponse(String p1, String response, HashMap<String, Object> p3) {
				if (isFinishing() || isDestroyed()) return;
				stopMainShimmer();
				hideRefreshIndicator();
				DongflixPlayerManager.getInstance().cachedAllCatalogJson = response;
				try {
					fullCatalogList = new Gson().fromJson(response, new TypeToken<ArrayList<HashMap<String, Object>>>(){}.getType());
				} catch (Throwable e) {
					fullCatalogList = new ArrayList<>();
				}
				if (fullCatalogList == null) fullCatalogList = new ArrayList<>();
				fullCatalogList.removeAll(Collections.singleton(null));
				listMap = new ArrayList<>(fullCatalogList.subList(0, Math.min(12, fullCatalogList.size())));
				if (gridview1 != null) {
					gridview1.setAdapter(new Gridview1Adapter(listMap));
					setGridViewHeightBasedOnChildren(gridview1, 3);
				}
				if (recyclerSearchList != null) recyclerSearchList.setAdapter(new ListPopularAdapter(listMap));
				if (listMap.size() >= 3) {
					if (textHeroTitle != null) textHeroTitle.setBackgroundColor(Color.TRANSPARENT);
					if (textHeroDesc != null) textHeroDesc.setBackgroundColor(Color.TRANSPARENT);
					if (imgHeroBanner != null) imgHeroBanner.setBackgroundColor(Color.TRANSPARENT);
					GradientDrawable playBg = new GradientDrawable();
					playBg.setShape(GradientDrawable.RECTANGLE);
					playBg.setColor(Color.WHITE);
					playBg.setCornerRadius(100f);
					if (btnHeroPlay != null) {
						btnHeroPlay.setBackground(playBg);
						btnHeroPlay.setVisibility(View.VISIBLE);
						btnHeroPlay.setEnabled(true);
					}
					if (btnHeroFavorite != null) {
						btnHeroFavorite.setVisibility(View.VISIBLE);
						btnHeroFavorite.setEnabled(true);
						applyGlassCapsuleStyle(btnHeroFavorite, 1000f);
					}
					if (imgPlayIcon != null) imgPlayIcon.setVisibility(View.VISIBLE);
					if (indicatorCapsule != null) indicatorCapsule.setVisibility(View.VISIBLE);
					startHeroAutoSlider();
				}
				bindSectionLikePopularToday(recyclerPopular, listMap);
				bindPopularDongflixLandscape(recyclerPopularDongflix, listMap);
				populateCategorizedSections();
				sortAndRenderPopularSections();
				renderJelajahiGrid();
				renderContinueWatchingCards();
				applyOutfitFontsWithoutBold();
			}
			@Override
			public void onErrorResponse(String p1, String p2) {
				if (isFinishing() || isDestroyed()) return;
				stopMainShimmer();
				hideRefreshIndicator();
			}
		};
	}

	private void initializeLogic() {
		_UI();
		setupIos26DraggableNavbar();
		_Nav();
		setupScrollResponsiveNavbar();
		applyOutfitFontsWithoutBold();
		float d = getResources().getDisplayMetrics().density;
		ArrayList<HashMap<String, Object>> dummy = buildEmptyDummyList(12);
		if (gridview1 != null) {
			gridview1.setAdapter(new Gridview1Adapter(dummy));
			gridview1.setOnTouchListener(new View.OnTouchListener() {
				@Override public boolean onTouch(View v, MotionEvent event) { return event.getAction() == MotionEvent.ACTION_MOVE; }
			});
			setGridViewHeightBasedOnChildren(gridview1, 3);
		}
		if (textHeroTitle != null) {
			textHeroTitle.setText("");
			textHeroTitle.setBackground(createMainShimmerDrawable(8 * d));
		}
		if (textHeroDesc != null) {
			textHeroDesc.setText("");
			textHeroDesc.setBackground(createMainShimmerDrawable(6 * d));
		}
		if (imgHeroBanner != null) {
			imgHeroBanner.setImageResource(android.R.color.transparent);
			imgHeroBanner.setBackground(createMainShimmerDrawable(0f));
		}
		if (btnHeroPlay != null) { btnHeroPlay.setVisibility(View.GONE); btnHeroPlay.setEnabled(false); }
		if (btnHeroFavorite != null) { btnHeroFavorite.setVisibility(View.GONE); btnHeroFavorite.setEnabled(false); }
		if (indicatorCapsule != null) indicatorCapsule.setVisibility(View.INVISIBLE);
		if (imgPlayIcon != null) imgPlayIcon.setVisibility(View.GONE);
		RecyclerView[] standardList = {
			recyclerPopular, recyclerPopularDongflix, recyclerRomanceDonghua,
			recyclerCultivationDonghua, recyclerCompletedDonghua,
			recyclerComedyDonghua, recyclerMysteryDonghua, recyclerMovieDonghua
		};
		for (RecyclerView rv : standardList) bindSectionLikePopularToday(rv, dummy);
		renderJelajahiGrid();
		if (recyclerSearchList != null) {
			recyclerSearchList.setLayoutManager(new LinearLayoutManager(this));
			recyclerSearchList.setAdapter(new ListPopularAdapter(dummy));
			attachRecyclerScrollListener(recyclerSearchList);
		}
		if (isOfflineMode) return;
		stopMainShimmer();
		NetworkClient.init(this);
		dongflix_req.startRequestNetwork("GET", CATALOG_URL, "", _dongflix_req_request_listener);
	}

	private void setupMatchingBlurView(View blurTarget, ViewGroup root, float radius) {
		if (!(blurTarget instanceof BlurView)) return;
		BlurView bv = (BlurView) blurTarget;
		bv.setVisibility(View.VISIBLE);
		DongflixPlayerManager.configureGlassBlur(this, bv, radius);
	}

	private void applyGlassCapsuleStyle(View container, final float radiusPx) {
		if (container == null) return;
		container.setOutlineProvider(new ViewOutlineProvider() {
			@Override
			public void getOutline(View view, Outline outline) {
				outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radiusPx);
			}
		});
		container.setClipToOutline(true);
		GradientDrawable strokeDrawable = new GradientDrawable();
		strokeDrawable.setColor(Color.TRANSPARENT);
		strokeDrawable.setCornerRadius(radiusPx);
		strokeDrawable.setStroke(1, Color.parseColor("#12FFFFFF"));
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
			container.setForeground(strokeDrawable);
		} else if (container instanceof FrameLayout) {
			((FrameLayout) container).setForeground(strokeDrawable);
		}
		container.setBackground(null);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			container.setElevation(14f);
		}
	}

	private void setupIos26DraggableNavbar() {
		if (navbarExpanded == null || tabBeranda == null) return;
		final float d = getResources().getDisplayMetrics().density;
		if (liquidDragPill == null) {
			navbarExpanded.setClipChildren(false);
			navbarExpanded.setClipToPadding(false);
			liquidDragPill = new View(this);
			liquidDragPill.setBackground(buildNavbarPillDrawable(false, d));
			FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams((int) (66 * d), (int) (60 * d), Gravity.CENTER_VERTICAL | Gravity.START);
			lp.leftMargin = (int) (6 * d);
			liquidDragPill.setLayoutParams(lp);
			navbarExpanded.addView(liquidDragPill, 1);
		}
		navbarExpanded.post(new Runnable() {
			@Override public void run() { snapPillToTab(activeNavTabIndex, false); }
		});
		navbarExpanded.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
			@Override
			public void onLayoutChange(View v, int left, int top, int right, int bottom,
					int oldLeft, int oldTop, int oldRight, int oldBottom) {
				if ((right - left) > 0 && (right - left) != (oldRight - oldLeft)) {
					snapPillToTab(activeNavTabIndex, false);
				}
			}
		});
	}

	private void snapPillToTab(int idx, boolean animate) {
		if (liquidDragPill == null || tabBeranda == null || tabJelajahi == null || tabPustaka == null || tabAkun == null) return;
		View target;
		if (idx == 1) target = tabJelajahi;
		else if (idx == 2) target = tabPustaka;
		else if (idx == 4 && tabSearchInline != null) target = tabSearchInline;
		else if (idx == 3) target = tabAkun;
		else target = tabBeranda;

		float d = getResources().getDisplayMetrics().density;
		int targetW = target.getWidth();
		if (targetW <= 0 && navbarExpanded != null && navbarExpanded.getWidth() > 0) {
			targetW = (navbarExpanded.getWidth() - (int) (24 * d)) / 5;
		}
		if (targetW <= 0) return;
		int extraW = (int) (12 * d);
		int innerW = (navbarExpanded != null && navbarExpanded.getWidth() > 0)
			? Math.max(targetW, navbarExpanded.getWidth() - (int) (12 * d))
			: (targetW + extraW);
		int pillW = Math.min(innerW, Math.max(targetW, (int) (54 * d)) + extraW);
		ViewGroup.LayoutParams lp = liquidDragPill.getLayoutParams();
		if (lp.width != pillW) {
			lp.width = pillW;
			liquidDragPill.setLayoutParams(lp);
		}
		float rawTx = target.getLeft() > 0
			? (target.getLeft() - (6 * d) - (extraW / 2f))
			: (mapNavTabToSlot(idx) * targetW + (6 * d) - (extraW / 2f));
		float maxTx = Math.max(0f, innerW - pillW);
		float tx = Math.max(0f, Math.min(maxTx, rawTx));
		if (animate) {
			liquidDragPill.animate().cancel();
			liquidDragPill.animate()
				.translationX(tx)
				.scaleX(1f)
				.scaleY(1f)
				.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
				.setDuration(260)
				.start();
		} else {
			liquidDragPill.setTranslationX(tx);
		}
	}

	private void selectNavTabByIndex(int idx, boolean animatePill) {
		View[] pages = {
			findViewById(R.id.main_scroll_view),
			findViewById(R.id.layout_jelajahi),
			findViewById(R.id.layout_favorite),
			findViewById(R.id.layout_profile),
			findViewById(R.id.layout_feed),
			findViewById(R.id.layout_search)
		};
		if (idx == activeNavTabIndex && idx >= 0 && idx < pages.length && idx != 5
			&& pages[idx] != null && pages[idx].getVisibility() == View.VISIBLE) {
			return;
		}
		activeNavTabIndex = idx;
		if (idx != 4) {
			pauseAllFeedReelsVideos();
		}
		if (idx <= 4) {
			snapPillToTab(idx, animatePill);
		}
		for (View p : pages) {
			if (p != null) {
				p.animate().cancel();
				p.setAlpha(1f);
				p.setTranslationY(0f);
				p.setVisibility(View.GONE);
			}
		}
		syncNavbarTabIcons(idx);

		if (idx != 0) {
			hideHomeSkeleton();
		}
		updateFireworksState();
		if (idx == 5) {
			if (pages[5] != null) {
				pages[5].setVisibility(View.VISIBLE);
				pages[5].setAlpha(0f);
				pages[5].animate().alpha(1f).setDuration(150).start();
			}
			showKeyboardOnSearch();
			return;
		}

		hideKeyboard();
		if (idx == 4) {
			resetNavbarToExpanded();
			DongflixPlayerManager.getInstance().setMiniPlayerTabHidden(MainActivity.this, true);
			if (pages[4] != null) {
				pages[4].setVisibility(View.VISIBLE);
				pages[4].setAlpha(0f);
				pages[4].animate().alpha(1f).setDuration(150).start();
			}
			renderFeedSection();
			playOnlyFeedReelAt(currentFeedSnapPos);
			incrementPostViewOnce(currentFeedSnapPos);
			return;
		}
		DongflixPlayerManager.getInstance().setMiniPlayerTabHidden(MainActivity.this, false);
		if (idx == 0) {
			if (pages[0] != null) {
				pages[0].setVisibility(View.VISIBLE);
				pages[0].setAlpha(0f);
				pages[0].animate().alpha(1f).setDuration(150).start();
			}
			setNavbarCompactState(false);
		} else if (idx == 1) {
			if (pages[1] != null) {
				pages[1].setVisibility(View.VISIBLE);
				pages[1].setAlpha(0f);
				pages[1].animate().alpha(1f).setDuration(150).start();
			}
			renderJelajahiGrid();
		} else if (idx == 2) {
			if (pages[2] != null) {
				pages[2].setVisibility(View.VISIBLE);
				pages[2].setAlpha(0f);
				pages[2].animate().alpha(1f).setDuration(150).start();
			}
			if (activePustakaTab == 2) loadLocalDownloads();
			renderActivePustakaTab();
		} else if (idx == 3) {
			if (pages[3] != null) {
				pages[3].setVisibility(View.VISIBLE);
				pages[3].setAlpha(0f);
				pages[3].animate().alpha(1f).setDuration(150).start();
			}
			refreshAccountUi();
		}
	}

	public void _UI() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			Window w = getWindow();
			w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
				| WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
			w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			w.getDecorView().setSystemUiVisibility(
				View.SYSTEM_UI_FLAG_LAYOUT_STABLE
					| View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
					| View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
			);
			w.setStatusBarColor(Color.TRANSPARENT);
			w.setNavigationBarColor(Color.TRANSPARENT);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
				w.setNavigationBarContrastEnforced(false);
			}
		}
		int statusH = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);
		final float d = getResources().getDisplayMetrics().density;

		final View bottomNavShadow = findViewById(R.id.bottom_nav_shadow);
		if (bottomNavShadow != null) {
			bottomNavShadow.setBackground(new GradientDrawable(
				GradientDrawable.Orientation.TOP_BOTTOM,
				new int[]{
					Color.TRANSPARENT,
					Color.parseColor("#990B0C10"),
					Color.parseColor("#F50B0C10")
				}
			));
		}

		final View navWrapper = findViewById(R.id.navbar_wrapper);
		if (navWrapper != null) {
			final int hPad = (int) (26 * d);
			final int minBottomPad = (int) (8 * d);
			final int extraBottomGap = (int) (6 * d);
			navWrapper.setPadding(hPad, 0, hPad, minBottomPad);
			ViewCompat.setOnApplyWindowInsetsListener(navWrapper, new OnApplyWindowInsetsListener() {
				@NonNull
				@Override
				public WindowInsetsCompat onApplyWindowInsets(@NonNull View v, @NonNull WindowInsetsCompat insets) {
					int navInsetBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
					int targetBottomPad = navInsetBottom > 0 ? (navInsetBottom + extraBottomGap) : minBottomPad;
					v.setPadding(hPad, 0, hPad, targetBottomPad);
					if (bottomNavShadow != null) {
						ViewGroup.LayoutParams shadowLp = bottomNavShadow.getLayoutParams();
						if (shadowLp != null) {
							int targetShadowH = Math.max((int) (110 * d), navInsetBottom + (int) (96 * d));
							if (shadowLp.height != targetShadowH) {
								shadowLp.height = targetShadowH;
								bottomNavShadow.setLayoutParams(shadowLp);
							}
						}
					}
					if (DongflixPlayerManager.getInstance().isMiniPlayerActive
						&& DongflixPlayerManager.getInstance().sharedMediaPlayer != null
						&& !isNavbarCompact) {
						DongflixPlayerManager.getInstance().attachMiniPlayerToActivity(MainActivity.this);
					}
					return insets;
				}
			});
			ViewCompat.requestApplyInsets(navWrapper);
		}

		View topHeader = findViewById(R.id.relativelayout69);
		if (topHeader != null) topHeader.setPadding((int) (16 * d), statusH + (int) (8 * d), (int) (16 * d), (int) (10 * d));
		applyHeaderActionIcons();
		if (imgHeroFavorite != null) imgHeroFavorite.setColorFilter(Color.WHITE);
		if (searchBarContainer != null) {
			if (searchBarContainer.getLayoutParams() instanceof LinearLayout.LayoutParams) {
				LinearLayout.LayoutParams sbLp = (LinearLayout.LayoutParams) searchBarContainer.getLayoutParams();
				sbLp.topMargin = statusH + (int) (12 * d);
				searchBarContainer.setLayoutParams(sbLp);
			}
			GradientDrawable sbBg = new GradientDrawable();
			sbBg.setColor(Color.parseColor("#111318"));
			sbBg.setCornerRadius(100f);
			searchBarContainer.setBackground(sbBg);
		}
		if (btnClearSearch != null) {
			GradientDrawable clearBg = new GradientDrawable();
			clearBg.setShape(GradientDrawable.OVAL);
			clearBg.setColor(Color.parseColor("#181B22"));
			btnClearSearch.setBackground(clearBg);
		}
		View headerShadow = findViewById(R.id.header_shadow);
		if (headerShadow != null) {
			headerShadow.setBackground(new GradientDrawable(
				GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Color.parseColor("#E60B0C10"), Color.TRANSPARENT}));
		}
		View heroShadow = findViewById(R.id.hero_shadow);
		if (heroShadow != null) {
			heroShadow.setBackground(new GradientDrawable(
				GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Color.TRANSPARENT, Color.parseColor("#FF0B0C10")}));
		}

		ViewGroup rootMain = findViewById(R.id.root_main_container);
		View navBlur = findViewById(R.id.navbar_blur_bg);
		View compactBlur = findViewById(R.id.compact_home_blur_bg);
		View searchBlur = findViewById(R.id.search_blur_bg);

		setupMatchingBlurView(topActionPillBlurBg, rootMain, 20f);
		if (topActionPillBlurBg instanceof BlurView && !ThemeAccentHelper.isLiteModeEnabled(this)) {
			((BlurView) topActionPillBlurBg).setOverlayColor(Color.parseColor("#2610131A"));
		}
		setupMatchingBlurView(navBlur, rootMain, 25f);
		setupMatchingBlurView(searchBlur, rootMain, 25f);
		if (searchBlur instanceof BlurView) {
			((BlurView) searchBlur).setBlurAutoUpdate(false);
		}
		applyGoogleSansRegularRecursive(rootMain);

		applyGlassCapsuleStyle(topActionPill, 1000f);
		applyGlassCapsuleStyle(navbarExpanded, 1000f);
		applyGlassCapsuleStyle(btnCompactHome, 1000f);
		applyGlassCapsuleStyle(btnCircleSearch, 1000f);
		applySectionTitleColors();
		setupRandomPickCard();
		syncNavbarTabIcons(activeNavTabIndex);
		setupNewYearFireworksOverlay(rootMain);
	}

	private String lastRandomPickSlug = "";

	private void setupRandomPickCard() {
		final View card = findViewById(R.id.card_random_pick);
		final View iconWrap = findViewById(R.id.random_pick_icon_wrap);
		final ImageView ivIcon = findViewById(R.id.img_random_pick_icon);
		final View btnRandom = findViewById(R.id.btn_random_pick);
		final ImageView ivBtnIcon = findViewById(R.id.img_random_pick_btn_icon);
		final TextView tvTitle = findViewById(R.id.tv_random_pick_title);
		final TextView tvSub = findViewById(R.id.tv_random_pick_subtitle);
		final TextView tvBtn = findViewById(R.id.tv_random_pick_btn);
		if (card == null) return;
		float d = getResources().getDisplayMetrics().density;

		GradientDrawable cardBg = new GradientDrawable(
			GradientDrawable.Orientation.TL_BR,
			new int[]{Color.parseColor("#1B2436"), Color.parseColor("#121722"), Color.parseColor("#0F131C")}
		);
		cardBg.setCornerRadius(20f * d);
		cardBg.setStroke(Math.max(1, (int) (1f * d)), ThemeAccentHelper.getPrimaryColorAlpha(this, 0x4D));
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			GradientDrawable mask = new GradientDrawable();
			mask.setCornerRadius(20f * d);
			mask.setColor(Color.WHITE);
			card.setBackground(new android.graphics.drawable.RippleDrawable(
				android.content.res.ColorStateList.valueOf(Color.parseColor("#26FFFFFF")),
				cardBg,
				mask
			));
			card.setClipToOutline(true);
		} else {
			card.setBackground(cardBg);
		}

		if (iconWrap != null) {
			GradientDrawable iBg = new GradientDrawable();
			iBg.setCornerRadius(14f * d);
			iBg.setColor(ThemeAccentHelper.getPrimaryColorAlpha(this, 0x29));
			iBg.setStroke(Math.max(1, (int) (1f * d)), ThemeAccentHelper.getPrimaryColorAlpha(this, 0x55));
			iconWrap.setBackground(iBg);
		}
		if (ivIcon != null) {
			ivIcon.setColorFilter(ThemeAccentHelper.getPrimaryColor(this), PorterDuff.Mode.SRC_IN);
		}
		if (tvTitle != null) tvTitle.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		if (tvSub != null) tvSub.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
		if (tvBtn != null) tvBtn.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);

		if (btnRandom != null) {
			int primary = ThemeAccentHelper.getPrimaryColor(this);
			GradientDrawable btnBg = new GradientDrawable(
				GradientDrawable.Orientation.LEFT_RIGHT,
				new int[]{primary, ThemeAccentHelper.getPrimaryColorAlpha(this, 0xD9)}
			);
			btnBg.setCornerRadius(999f * d);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				GradientDrawable bMask = new GradientDrawable();
				bMask.setCornerRadius(999f * d);
				bMask.setColor(Color.WHITE);
				btnRandom.setBackground(new android.graphics.drawable.RippleDrawable(
					android.content.res.ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
					btnBg,
					bMask
				));
			} else {
				btnRandom.setBackground(btnBg);
			}
		}

		View.OnClickListener pickClick = new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				ArrayList<HashMap<String, Object>> source = (fullCatalogList != null && !fullCatalogList.isEmpty())
					? fullCatalogList : listMap;
				ArrayList<HashMap<String, Object>> pool = new ArrayList<>();
				if (source != null) {
					for (HashMap<String, Object> item : source) {
						if (item == null || item.containsKey("is_loading")) continue;
						String slug = safeStr(item, "slug", "").trim();
						if (!slug.isEmpty()) pool.add(item);
					}
				}
				if (pool.isEmpty()) {
					DongflixToast.show(MainActivity.this, "Daftar donghua sedang dimuat...");
					return;
				}
				java.util.Random rng = new java.util.Random();
				HashMap<String, Object> picked = pool.get(rng.nextInt(pool.size()));
				if (pool.size() > 1 && lastRandomPickSlug.equals(safeStr(picked, "slug", ""))) {
					picked = pool.get((pool.indexOf(picked) + 1) % pool.size());
				}
				final HashMap<String, Object> chosen = picked;
				final String chosenSlug = safeStr(chosen, "slug", "");
				lastRandomPickSlug = chosenSlug;

				if (ivIcon != null) {
					ivIcon.animate().rotationBy(360f).setDuration(320).start();
				}
				if (ivBtnIcon != null) {
					ivBtnIcon.animate().rotationBy(360f).setDuration(320).start();
				}
				card.animate().scaleX(0.97f).scaleY(0.97f).setDuration(100).withEndAction(new Runnable() {
					@Override
					public void run() {
						card.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
						openDetailBySlug(chosenSlug, chosen);
					}
				}).start();
			}
		};
		card.setOnClickListener(pickClick);
		if (btnRandom != null) btnRandom.setOnClickListener(pickClick);
	}

	private void setupNewYearFireworksOverlay(ViewGroup rootMain) {
		if (rootMain == null || fireworksView != null) {
			updateFireworksState();
			return;
		}
		fireworksView = new NewYearFireworksView(this);
		RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT,
			ViewGroup.LayoutParams.MATCH_PARENT
		);
		View scroll = findViewById(R.id.main_scroll_view);
		int insertIdx = scroll != null ? rootMain.indexOfChild(scroll) + 1 : 0;
		if (insertIdx < 0 || insertIdx > rootMain.getChildCount()) insertIdx = rootMain.getChildCount();
		rootMain.addView(fireworksView, insertIdx, lp);
		updateFireworksState();
	}

	private void updateFireworksState() {
		boolean eventActive = NewYearFireworksView.isNewYearEventActive();
		boolean lite = ThemeAccentHelper.isLiteModeEnabled(this);
		boolean shouldRun = eventActive
			&& !isFinishing()
			&& !isDestroyed()
			&& !isOfflineMode
			&& activeNavTabIndex == 0
			&& !lite;
		if (fireworksView != null) {
			fireworksView.setRunning(shouldRun);
		}
		if (newYearYearView != null) {
			newYearYearView.setLiteMode(lite);
			newYearYearView.setRunning(shouldRun);
		}
		if (!eventActive) {
			TextView tvName = findViewById(R.id.text_username);
			if (newYearYearView != null && newYearYearView.getVisibility() == View.VISIBLE) {
				updateGreetingText();
			} else if (tvName != null && tvName.getVisibility() != View.VISIBLE) {
				tvName.setVisibility(View.VISIBLE);
			}
		}
	}

	private boolean isNavbarShrunk = false;

	private void setupScrollResponsiveNavbar() {
		NestedScrollView mainScroll = findViewById(R.id.main_scroll_view);
		if (mainScroll != null) {
			mainScroll.setOnScrollChangeListener(new NestedScrollView.OnScrollChangeListener() {
				@Override
				public void onScrollChange(NestedScrollView v, int scrollX, int scrollY, int oldX, int oldY) {
					int dy = scrollY - oldY;
					if (!DongflixPlayerManager.getInstance().isMiniPlayerActive) {
						if (scrollY <= 20 || dy < -12) {
							setNavbarShrunkState(false);
						} else if (dy > 14 && scrollY > 80) {
							setNavbarShrunkState(true);
						}
						return;
					}
					setNavbarShrunkState(false);
					if (scrollY <= 20 || dy < -12) {
						setNavbarCompactState(false);
					} else if (dy > 14 && scrollY > 80) {
						setNavbarCompactState(true);
					}
				}
			});
		}
	}

	private GradientDrawable buildNavbarPillDrawable(boolean liquidGlass, float d) {
		GradientDrawable pillBg = new GradientDrawable();
		pillBg.setColor(Color.parseColor("#66000000"));
		pillBg.setCornerRadius(1000f);
		return pillBg;
	}

	private void setNavbarShrunkState(boolean shrunk) {
		if (isNavbarShrunk == shrunk || navbarExpanded == null) return;
		isNavbarShrunk = shrunk;
		navbarExpanded.animate().cancel();
		navbarExpanded.animate()
			.scaleX(shrunk ? 0.92f : 1f)
			.scaleY(shrunk ? 0.92f : 1f)
			.alpha(shrunk ? 0.95f : 1f)
			.setInterpolator(new DecelerateInterpolator())
			.setDuration(180)
			.start();
	}

	public void resetNavbarToExpanded() {
		setNavbarShrunkState(false);
		setNavbarCompactState(false);
	}

	private void setNavbarCompactState(boolean compact) {
		boolean miniActive = DongflixPlayerManager.getInstance().isMiniPlayerActive
			&& DongflixPlayerManager.getInstance().sharedMediaPlayer != null;
		if (compact && !miniActive) {
			compact = false;
		}
		if (isNavbarCompact == compact) return;
		isNavbarCompact = compact;
		float d = getResources().getDisplayMetrics().density;

		if (btnCompactHome != null) {
			btnCompactHome.setVisibility(View.GONE);
		}

		View navBlurV = findViewById(R.id.navbar_blur_bg);
		View searchBlurV = findViewById(R.id.search_blur_bg);
		if (compact) {
			if (navBlurV instanceof BlurView) ((BlurView) navBlurV).setBlurAutoUpdate(false);
			if (searchBlurV instanceof BlurView) ((BlurView) searchBlurV).setBlurAutoUpdate(true);
			if (navbarExpanded != null) {
				navbarExpanded.animate().cancel();
				navbarExpanded.setVisibility(View.GONE);
			}
			if (miniPlayerInlineSlot != null) {
				LinearLayout.LayoutParams slotLp = new LinearLayout.LayoutParams(0, (int) (64 * d), 1f);
				slotLp.rightMargin = (int) (10 * d);
				miniPlayerInlineSlot.setLayoutParams(slotLp);
				miniPlayerInlineSlot.setVisibility(View.INVISIBLE);
			}
			if (btnCircleSearch != null) {
				btnCircleSearch.animate().cancel();
				int sz = (int) (64 * d);
				LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(sz, sz);
				btnCircleSearch.setLayoutParams(sLp);
				btnCircleSearch.setAlpha(1f);
				btnCircleSearch.setTranslationY(0f);
				btnCircleSearch.setVisibility(View.VISIBLE);
			}
		} else {
			if (searchBlurV instanceof BlurView) ((BlurView) searchBlurV).setBlurAutoUpdate(false);
			if (navBlurV instanceof BlurView) ((BlurView) navBlurV).setBlurAutoUpdate(true);
			if (btnCircleSearch != null) {
				btnCircleSearch.setVisibility(View.GONE);
			}
			if (miniPlayerInlineSlot != null) {
				miniPlayerInlineSlot.setVisibility(View.GONE);
			}
			if (navbarExpanded != null) {
				navbarExpanded.animate().cancel();
				LinearLayout.LayoutParams navLp = new LinearLayout.LayoutParams(0, (int) (72 * d), 1f);
				navLp.rightMargin = 0;
				navbarExpanded.setLayoutParams(navLp);
				navbarExpanded.setAlpha(1f);
				navbarExpanded.setTranslationY(0f);
				navbarExpanded.setVisibility(View.VISIBLE);
				navbarExpanded.post(new Runnable() {
					@Override
					public void run() {
						snapPillToTab(activeNavTabIndex, false);
					}
				});
			}
		}

		DongflixPlayerManager.getInstance().setCompactScrollMode(this, compact);
	}

	public void _Nav() {
		if (btnCompactHome != null) {
			btnCompactHome.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) { selectNavTabByIndex(0, true); }
			});
		}
		if (btnCircleSearch != null) {
			btnCircleSearch.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					startActivityForResult(new Intent(MainActivity.this, DonghuaSearchActivity.class), REQ_DONGHUA_SEARCH);
				}
			});
		}
		selectNavTabByIndex(0, false);
	}

	private void renderFeedSection() {
		if (layoutFeed == null) return;
		final float d = getResources().getDisplayMetrics().density;
		if (layoutFeed.getChildCount() == 0) {
			int statusH = 0;
			int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
			if (resId > 0) statusH = getResources().getDimensionPixelSize(resId);

			FrameLayout feedFrame = new FrameLayout(this);
			feedFrame.setLayoutParams(new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
			));

			recyclerFeedList = new RecyclerView(this);
			final LinearLayoutManager feedLm = new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false);
			recyclerFeedList.setLayoutManager(feedLm);
			final PagerSnapHelper feedSnap = new PagerSnapHelper();
			feedSnap.attachToRecyclerView(recyclerFeedList);
			recyclerFeedList.setOverScrollMode(View.OVER_SCROLL_NEVER);
			FrameLayout.LayoutParams rflLp = new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
			);
			rflLp.topMargin = statusH;
			recyclerFeedList.setLayoutParams(rflLp);
			feedFrame.addView(recyclerFeedList);

			LinearLayout topOverlay = new LinearLayout(this);
			topOverlay.setOrientation(LinearLayout.VERTICAL);
			topOverlay.setBackground(new GradientDrawable(
				GradientDrawable.Orientation.TOP_BOTTOM,
				new int[]{Color.parseColor("#80000000"), Color.TRANSPARENT}
			));

			LinearLayout header = new LinearLayout(this);
			header.setOrientation(LinearLayout.VERTICAL);
			header.setBackgroundColor(Color.TRANSPARENT);
			header.setPadding((int) (16 * d), statusH + (int) (10 * d), (int) (16 * d), (int) (6 * d));

			// Top bar transparan: [icon Feed] Feed        [Search] [Profile] [Chat] [+]
			LinearLayout topBar = new LinearLayout(this);
			topBar.setOrientation(LinearLayout.HORIZONTAL);
			topBar.setGravity(Gravity.CENTER_VERTICAL);
			topBar.setLayoutParams(new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, (int) (42 * d)
			));

			feedLogoRingWrap = new FrameLayout(this);
			int logoWrapSz = (int) (30 * d);
			LinearLayout.LayoutParams flLp = new LinearLayout.LayoutParams(logoWrapSz, logoWrapSz);
			flLp.rightMargin = (int) (8 * d);
			feedLogoRingWrap.setLayoutParams(flLp);

			ivFeedLogoHeader = new ImageView(this);
			ivFeedLogoHeader.setLayoutParams(new FrameLayout.LayoutParams((int) (22 * d), (int) (22 * d), Gravity.CENTER));
			ivFeedLogoHeader.setImageResource(R.drawable.ic_feed);
			ivFeedLogoHeader.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
			feedLogoRingWrap.addView(ivFeedLogoHeader);
			feedLogoRingWrap.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					if (!STORY_FEATURE_ENABLED) return;
					setFeedStoriesExpanded(!isFeedStoriesExpanded);
				}
			});
			topBar.addView(feedLogoRingWrap);

			TextView tvTitle = new TextView(this);
			tvTitle.setText("Fliix");
			tvTitle.setTextColor(Color.WHITE);
			tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
			tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			topBar.addView(tvTitle);

			ImageView ivFeedSearch = new ImageView(this);
			int actSz = (int) (36 * d);
			int actPad = (int) (7 * d);
			ivFeedSearch.setLayoutParams(new LinearLayout.LayoutParams(actSz, actSz));
			ivFeedSearch.setPadding(actPad, actPad, actPad, actPad);
			ivFeedSearch.setImageResource(R.drawable.ic_search);
			ivFeedSearch.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
			ivFeedSearch.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					pauseAllFeedReelsVideos();
					startActivity(new Intent(MainActivity.this, FliixSearchActivity.class));
				}
			});
			topBar.addView(ivFeedSearch);

			ImageView ivFeedAdd = new ImageView(this);
			LinearLayout.LayoutParams faLp = new LinearLayout.LayoutParams(actSz, actSz);
			faLp.leftMargin = (int) (2 * d);
			ivFeedAdd.setLayoutParams(faLp);
			ivFeedAdd.setPadding(actPad, actPad, actPad, actPad);
			ivFeedAdd.setImageResource(R.drawable.ic_plus);
			ivFeedAdd.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
			ivFeedAdd.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) { showCreatePostSheet(); }
			});
			topBar.addView(ivFeedAdd);

			header.addView(topBar);
			topOverlay.addView(header);

			// Horizontal Stories row (hanya tampil di reels paling atas / pos == 0)
			recyclerFeedStories = new RecyclerView(this);
			recyclerFeedStories.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
			recyclerFeedStories.setClipToPadding(false);
			recyclerFeedStories.setPadding((int) (12 * d), (int) (4 * d), (int) (12 * d), (int) (8 * d));
			recyclerFeedStories.setOverScrollMode(View.OVER_SCROLL_NEVER);
			recyclerFeedStories.setLayoutParams(new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			));
			if (!STORY_FEATURE_ENABLED) {
				recyclerFeedStories.setVisibility(View.GONE);
			}
			topOverlay.addView(recyclerFeedStories);

			feedFrame.addView(topOverlay, new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP
			));
			layoutFeed.addView(feedFrame);

			recyclerFeedList.addOnScrollListener(new RecyclerView.OnScrollListener() {
				@Override
				public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
					int firstVis = feedLm.findFirstVisibleItemPosition();
					if (firstVis > 0 && isFeedStoriesExpanded) {
						setFeedStoriesExpanded(false);
					} else if (firstVis == 0 && dy < -12 && !isFeedStoriesExpanded) {
						setFeedStoriesExpanded(true);
					}
				}
				@Override
				public void onScrollStateChanged(@NonNull RecyclerView rv, int newState) {
					if (newState == RecyclerView.SCROLL_STATE_IDLE) {
						View snapV = feedSnap.findSnapView(feedLm);
						int p = snapV != null ? feedLm.getPosition(snapV) : 0;
						currentFeedSnapPos = p;
						setFeedStoriesExpanded(p == 0);
						playOnlyFeedReelAt(p);
						incrementPostViewOnce(p);
					}
				}
			});
			renderFeedStoriesAdapter();
			loadFeedStories();
			updateFeedAdapterData();
			if (feedPostsList.isEmpty() && !isFeedPostsLoading) {
				loadFeedPosts();
			}
		}
	}

	private void setFeedStoriesExpanded(boolean expanded) {
		if (recyclerFeedStories == null) return;
		if (!STORY_FEATURE_ENABLED) {
			isFeedStoriesExpanded = false;
			recyclerFeedStories.setVisibility(View.GONE);
			return;
		}
		isFeedStoriesExpanded = expanded;
		final float d = getResources().getDisplayMetrics().density;
		recyclerFeedStories.animate().cancel();
		if (expanded) {
			recyclerFeedStories.setVisibility(View.VISIBLE);
			recyclerFeedStories.setPivotX(24 * d);
			recyclerFeedStories.setPivotY(0f);
			recyclerFeedStories.animate()
				.alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
				.setDuration(220)
				.setListener(null)
				.start();
			if (feedLogoRingWrap != null) feedLogoRingWrap.setBackground(null);
			if (ivFeedLogoHeader != null) {
				ivFeedLogoHeader.setLayoutParams(new FrameLayout.LayoutParams((int) (22 * d), (int) (22 * d), Gravity.CENTER));
				ivFeedLogoHeader.setImageResource(R.drawable.ic_feed);
				ivFeedLogoHeader.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
			}
		} else {
			recyclerFeedStories.setPivotX(24 * d);
			recyclerFeedStories.setPivotY(0f);
			recyclerFeedStories.animate()
				.alpha(0f).scaleX(0.25f).scaleY(0.25f).translationY(-44 * d)
				.setDuration(220)
				.setListener(new android.animation.AnimatorListenerAdapter() {
					@Override public void onAnimationEnd(android.animation.Animator animation) {
						if (!isFeedStoriesExpanded && recyclerFeedStories != null) {
							recyclerFeedStories.setVisibility(View.GONE);
						}
					}
				})
				.start();
			if (feedLogoRingWrap != null) {
				GradientDrawable ring = new GradientDrawable();
				ring.setShape(GradientDrawable.OVAL);
				ring.setColor(Color.parseColor("#181C26"));
				ring.setStroke((int) (2 * d), Color.parseColor("#F97316"));
				feedLogoRingWrap.setBackground(ring);
			}
			if (ivFeedLogoHeader != null) {
				int avSz = (int) (24 * d);
				ivFeedLogoHeader.setLayoutParams(new FrameLayout.LayoutParams(avSz, avSz, Gravity.CENTER));
				ivFeedLogoHeader.clearColorFilter();
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivFeedLogoHeader.setClipToOutline(true);
				if (currentPhotoUrl != null && !currentPhotoUrl.isEmpty()) {
					DongflixStickerPanelHelper.loadCircularAvatar(MainActivity.this, currentPhotoUrl, ivFeedLogoHeader, R.drawable.ic_profile);
				} else {
					ivFeedLogoHeader.setImageResource(R.drawable.ic_feed);
					ivFeedLogoHeader.setColorFilter(Color.parseColor("#F97316"), PorterDuff.Mode.SRC_IN);
				}
			}
		}
	}

	private void pauseAllFeedReelsVideos() {
		feedSeekHandler.removeCallbacksAndMessages(null);
		for (int i = activeFeedExoPlayers.size() - 1; i >= 0; i--) {
			try {
				com.google.android.exoplayer2.ExoPlayer p = activeFeedExoPlayers.get(i);
				if (p != null) {
					p.setPlayWhenReady(false);
					p.pause();
				}
			} catch (Exception ignored) {
				activeFeedExoPlayers.remove(i);
			}
		}
		for (int i = activeSoundExoPlayers.size() - 1; i >= 0; i--) {
			try {
				com.google.android.exoplayer2.ExoPlayer sp = activeSoundExoPlayers.get(i);
				if (sp != null) {
					sp.setPlayWhenReady(false);
					sp.pause();
				}
			} catch (Exception ignored) {
				activeSoundExoPlayers.remove(i);
			}
		}
		for (com.google.android.exoplayer2.ExoPlayer ep : feedExoCache.values()) {
			try {
				if (ep != null) {
					ep.setPlayWhenReady(false);
					ep.pause();
				}
			} catch (Exception ignored) {}
		}
		for (com.google.android.exoplayer2.ExoPlayer sp : feedSoundPlayersByPos.values()) {
			try {
				if (sp != null) {
					sp.setPlayWhenReady(false);
					sp.pause();
				}
			} catch (Exception ignored) {}
		}
	}

	private android.text.SpannableString buildRichCaptionSpannable(String text, final Runnable onSuffixClick, String suffix) {
		android.text.SpannableString ss = new android.text.SpannableString(text != null ? text : "");
		if (text == null || text.isEmpty()) return ss;

		int limit = text.length();
		if (suffix != null && !suffix.isEmpty()) {
			int sIdx = text.lastIndexOf(suffix);
			if (sIdx >= 0) {
				limit = sIdx;
				ss.setSpan(new android.text.style.ClickableSpan() {
					@Override public void onClick(@NonNull View widget) {
						if (onSuffixClick != null) onSuffixClick.run();
					}
					@Override public void updateDrawState(@NonNull android.text.TextPaint ds) {
						ds.setColor(Color.parseColor("#CBD5E1"));
						ds.setUnderlineText(false);
						ds.setFakeBoldText(true);
					}
				}, sIdx, text.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
			}
		}

		java.util.regex.Matcher m = java.util.regex.Pattern.compile("([#@][A-Za-z0-9_]+)").matcher(text.substring(0, limit));
		while (m.find()) {
			final String token = m.group(1);
			if (token == null || token.length() < 2) continue;
			final int start = m.start(1);
			final int end = m.end(1);
			final boolean isHash = token.startsWith("#");
			ss.setSpan(new android.text.style.ClickableSpan() {
				@Override public void onClick(@NonNull View widget) {
					pauseAllFeedReelsVideos();
					if (isHash) {
						Intent i = new Intent(MainActivity.this, FliixSearchActivity.class);
						i.putExtra("query", token);
						startActivity(i);
					} else {
						openUserProfileByUsername(token.substring(1));
					}
				}
				@Override public void updateDrawState(@NonNull android.text.TextPaint ds) {
					ds.setColor(Color.parseColor(isHash ? "#94A3B8" : "#FFFFFF"));
					ds.setUnderlineText(false);
					ds.setFakeBoldText(!isHash);
				}
			}, start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
		}
		return ss;
	}

	private void openUserProfileByUsername(final String username) {
		if (username == null || username.trim().isEmpty()) return;
		final String target = username.trim().toLowerCase(Locale.US);
		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users")
			.orderByChild("username").equalTo(target).limitToFirst(1)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snapshot) {
					if (isFinishing() || isDestroyed()) return;
					for (DataSnapshot child : snapshot.getChildren()) {
						String key = child.getKey();
						if (key != null && !key.isEmpty()) {
							Intent pi = new Intent(MainActivity.this, ProfileActivity.class);
							pi.putExtra("email", key.replace(",", "."));
							startActivity(pi);
							return;
						}
					}
					DongflixToast.show(MainActivity.this, "Pengguna @" + username + " tidak ditemukan");
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private android.graphics.drawable.Drawable createWatchStyleCommentIcon(final int type, final int iconColor, final float strokePx) {
		return new android.graphics.drawable.Drawable() {
			private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Path path = new Path();
			{
				strokePaint.setColor(iconColor);
				strokePaint.setStyle(Paint.Style.STROKE);
				strokePaint.setStrokeWidth(strokePx);
				strokePaint.setStrokeCap(Paint.Cap.ROUND);
				strokePaint.setStrokeJoin(Paint.Join.ROUND);
				fillPaint.setColor(iconColor);
				fillPaint.setStyle(Paint.Style.FILL);
			}
			@Override public void draw(@NonNull Canvas canvas) {
				Rect b = getBounds();
				float w = b.width(), h = b.height(), l = b.left, t = b.top;
				if (w <= 0 || h <= 0) return;
				if (type == 0) {
					path.reset();
					path.moveTo(l + w * 0.44f, t + h * 0.28f);
					path.lineTo(l + w * 0.24f, t + h * 0.46f);
					path.lineTo(l + w * 0.44f, t + h * 0.64f);
					canvas.drawPath(path, strokePaint);
					path.reset();
					path.moveTo(l + w * 0.26f, t + h * 0.46f);
					path.lineTo(l + w * 0.56f, t + h * 0.46f);
					path.quadTo(l + w * 0.76f, t + h * 0.46f, l + w * 0.76f, t + h * 0.70f);
					canvas.drawPath(path, strokePaint);
				} else if (type == 2) {
					float r = w * 0.08f;
					canvas.drawRoundRect(new RectF(l + w * 0.26f, t + h * 0.24f, l + w * 0.62f, t + h * 0.62f), r, r, strokePaint);
					canvas.drawRoundRect(new RectF(l + w * 0.38f, t + h * 0.36f, l + w * 0.74f, t + h * 0.74f), r, r, strokePaint);
				} else if (type == 3) {
					path.reset();
					path.moveTo(l + w * 0.50f, t + h * 0.22f);
					path.lineTo(l + w * 0.78f, t + h * 0.74f);
					path.lineTo(l + w * 0.22f, t + h * 0.74f);
					path.close();
					canvas.drawPath(path, strokePaint);
					canvas.drawLine(l + w * 0.50f, t + h * 0.42f, l + w * 0.50f, t + h * 0.56f, strokePaint);
					canvas.drawCircle(l + w * 0.50f, t + h * 0.65f, Math.max(1.3f, strokePx * 0.65f), fillPaint);
				} else {
					canvas.drawLine(l + w * 0.26f, t + h * 0.32f, l + w * 0.74f, t + h * 0.32f, strokePaint);
					canvas.drawLine(l + w * 0.42f, t + h * 0.24f, l + w * 0.58f, t + h * 0.24f, strokePaint);
					canvas.drawRoundRect(new RectF(l + w * 0.32f, t + h * 0.32f, l + w * 0.68f, t + h * 0.75f), w * 0.07f, w * 0.07f, strokePaint);
					canvas.drawLine(l + w * 0.44f, t + h * 0.43f, l + w * 0.44f, t + h * 0.64f, strokePaint);
					canvas.drawLine(l + w * 0.56f, t + h * 0.43f, l + w * 0.56f, t + h * 0.64f, strokePaint);
				}
			}
			@Override public void setAlpha(int alpha) { strokePaint.setAlpha(alpha); fillPaint.setAlpha(alpha); }
			@Override public void setColorFilter(ColorFilter colorFilter) { strokePaint.setColorFilter(colorFilter); fillPaint.setColorFilter(colorFilter); }
			@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
		};
	}

	private String formatRelativePostTime(String isoUtc) {
		if (isoUtc == null || isoUtc.trim().isEmpty()) return "Baru saja";
		try {
			String clean = isoUtc.trim();
			if (clean.length() >= 19) clean = clean.substring(0, 19);
			java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
			sdf.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
			java.util.Date date = sdf.parse(clean);
			if (date == null) return "Baru saja";
			long diffSec = Math.max(0L, (System.currentTimeMillis() - date.getTime()) / 1000L);
			if (diffSec < 5L) return "Baru saja";
			if (diffSec < 60L) return diffSec + " detik yang lalu";
			long diffMin = diffSec / 60L;
			if (diffMin < 60L) return diffMin + " menit yang lalu";
			long diffHr = diffMin / 60L;
			if (diffHr < 24L) return diffHr + " jam yang lalu";
			long diffDay = diffHr / 24L;
			if (diffDay < 7L) return diffDay + " hari yang lalu";

			java.util.Calendar nowCal = java.util.Calendar.getInstance();
			java.util.Calendar postCal = java.util.Calendar.getInstance();
			postCal.setTime(date);
			if (nowCal.get(java.util.Calendar.YEAR) == postCal.get(java.util.Calendar.YEAR)) {
				return new java.text.SimpleDateFormat("dd-MM", Locale.US).format(date);
			}
			return new java.text.SimpleDateFormat("dd-MM-yyyy", Locale.US).format(date);
		} catch (Exception e) {
			return "Baru saja";
		}
	}

	private void playOnlyFeedReelAt(int targetPos) {
		boolean posChanged = (targetPos != lastPlayedFeedPos);
		for (Map.Entry<Integer, com.google.android.exoplayer2.ExoPlayer> entry : feedPlayersByPos.entrySet()) {
			com.google.android.exoplayer2.ExoPlayer p = entry.getValue();
			if (p == null) continue;
			try {
				if (entry.getKey() == targetPos && activeNavTabIndex == 4) {
					if (posChanged) {
						p.seekTo(0L);
					}
					p.play();
				} else {
					p.pause();
				}
			} catch (Exception ignored) {}
		}
		for (Map.Entry<Integer, com.google.android.exoplayer2.ExoPlayer> entry : feedSoundPlayersByPos.entrySet()) {
			com.google.android.exoplayer2.ExoPlayer sp = entry.getValue();
			if (sp == null) continue;
			try {
				if (entry.getKey() == targetPos && activeNavTabIndex == 4) {
					if (posChanged) sp.seekTo(0L);
					sp.play();
				} else {
					sp.pause();
				}
			} catch (Exception ignored) {}
		}
		if (activeNavTabIndex == 4) {
			lastPlayedFeedPos = targetPos;
		}
	}

	private boolean isPostWatchedLocally(String postId) {
		if (postId == null || postId.trim().isEmpty()) return false;
		String raw = getSharedPreferences("dongflix_prefs", MODE_PRIVATE).getString("watched_post_ids", "");
		if (raw == null || raw.isEmpty()) return false;
		for (String s : raw.split(",")) {
			if (postId.trim().equals(s.trim())) return true;
		}
		return false;
	}

	private void markPostWatchedLocally(String postId) {
		if (postId == null || postId.trim().isEmpty()) return;
		String id = postId.trim();
		java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
		String raw = getSharedPreferences("dongflix_prefs", MODE_PRIVATE).getString("watched_post_ids", "");
		if (raw != null && !raw.isEmpty()) {
			for (String s : raw.split(",")) {
				if (!s.trim().isEmpty()) set.add(s.trim());
			}
		}
		set.remove(id);
		set.add(id);
		StringBuilder sb = new StringBuilder();
		int skip = Math.max(0, set.size() - 400);
		int idx = 0;
		for (String s : set) {
			if (idx++ < skip) continue;
			if (sb.length() > 0) sb.append(",");
			sb.append(s);
		}
		getSharedPreferences("dongflix_prefs", MODE_PRIVATE).edit().putString("watched_post_ids", sb.toString()).apply();
	}

	private void incrementPostViewOnce(int pos) {
		if (pos < 0 || pos >= feedPostsList.size()) return;
		HashMap<String, Object> post = feedPostsList.get(pos);
		String mediaType = safeStr(post, "media_type", "text");
		if (!"video".equals(mediaType) && !"image".equals(mediaType)) return;
		String postId = safeStr(post, "id", "").trim();
		if (postId.isEmpty()) return;
		countedViewPostIds.add(postId);
		markPostWatchedLocally(postId);
		int curViews = (int) parseLongSafe(post.get("views_count"));
		int newViews = curViews + 1;
		post.put("views_count", newViews);
		FeedStorageConfig.updatePostViewsInSupabase(postId, newViews);
	}

	private boolean isPostLikedLocally(String postId) {
		if (postId == null || postId.trim().isEmpty()) return false;
		String raw = getSharedPreferences("dongflix_prefs", MODE_PRIVATE).getString("liked_post_ids", "");
		if (raw == null || raw.isEmpty()) return false;
		for (String s : raw.split(",")) {
			if (postId.trim().equals(s.trim())) return true;
		}
		return false;
	}

	private void setPostLikedLocally(String postId, boolean liked) {
		if (postId == null || postId.trim().isEmpty()) return;
		String id = postId.trim();
		java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
		String raw = getSharedPreferences("dongflix_prefs", MODE_PRIVATE).getString("liked_post_ids", "");
		if (raw != null && !raw.isEmpty()) {
			for (String s : raw.split(",")) {
				if (!s.trim().isEmpty()) set.add(s.trim());
			}
		}
		if (liked) set.add(id);
		else set.remove(id);
		StringBuilder sb = new StringBuilder();
		int c = 0;
		for (String s : set) {
			if (c++ > 0) sb.append(",");
			sb.append(s);
			if (c >= 300) break;
		}
		getSharedPreferences("dongflix_prefs", MODE_PRIVATE).edit().putString("liked_post_ids", sb.toString()).apply();
	}

	private void loadFeedPosts() {
		isFeedPostsLoading = true;
		FeedStorageConfig.fetchPostsFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
			@Override
			public void onSuccess(ArrayList<HashMap<String, Object>> posts) {
				if (isFinishing() || isDestroyed()) return;
				isFeedPostsLoading = false;
				feedPostsList.clear();
				if (posts != null && !posts.isEmpty()) {
					ArrayList<HashMap<String, Object>> unwatched = new ArrayList<>();
					ArrayList<HashMap<String, Object>> watched = new ArrayList<>();
					for (HashMap<String, Object> p : posts) {
						String pid = safeStr(p, "id", "").trim();
						if (!pid.isEmpty() && isPostWatchedLocally(pid)) {
							watched.add(p);
						} else {
							unwatched.add(p);
						}
					}
					java.util.Collections.shuffle(unwatched);
					java.util.Collections.shuffle(watched);
					feedPostsList.addAll(unwatched);
					feedPostsList.addAll(watched);
				}
				currentFeedSnapPos = 0;
				updateFeedAdapterData();
				if (recyclerFeedList != null) {
					recyclerFeedList.scrollToPosition(0);
				}
				if (activeNavTabIndex == 4) {
					incrementPostViewOnce(currentFeedSnapPos);
				}
				tryJumpToPendingFliixPost();
			}

			@Override
			public void onError(String message) {
				if (isFinishing() || isDestroyed()) return;
				isFeedPostsLoading = false;
				updateFeedAdapterData();
			}
		});
	}

	private void loadFeedStories() {
		if (!STORY_FEATURE_ENABLED) {
			feedStoriesList.clear();
			latestAllStoryGroups.clear();
			if (recyclerFeedStories != null) recyclerFeedStories.setVisibility(View.GONE);
			return;
		}
		FeedStorageConfig.fetchStoriesFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
			@Override
			public void onSuccess(ArrayList<HashMap<String, Object>> stories) {
				if (isFinishing() || isDestroyed()) return;
				feedStoriesList.clear();
				if (stories != null) feedStoriesList.addAll(stories);
				renderFeedStoriesAdapter();
				tryOpenPendingStoryEmail();
			}

			@Override
			public void onError(String message) {}
		});
	}

	private void resolveFirebaseUserProfile(String email, final Runnable onLoaded) {
		if (email == null || email.trim().isEmpty()) return;
		final String key = email.trim().toLowerCase(Locale.US).replace(".", ",");
		if (firebaseUserProfileCache.containsKey(key) || firebaseUserProfilePending.contains(key)) return;
		firebaseUserProfilePending.add(key);
		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("users")
			.child(key)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot snap) {
					firebaseUserProfilePending.remove(key);
					if (isFinishing() || isDestroyed() || !snap.exists()) return;
					String n = snap.child("name").getValue() != null ? snap.child("name").getValue().toString().trim() : "";
					String p = snap.child("photoURL").getValue() != null ? snap.child("photoURL").getValue().toString().trim() : "";
					String u = snap.child("username").getValue() != null ? snap.child("username").getValue().toString().trim() : "";
					firebaseUserProfileCache.put(key, new String[]{n, p, u});
					if (onLoaded != null) onLoaded.run();
				}
				@Override
				public void onCancelled(@NonNull DatabaseError error) {
					firebaseUserProfilePending.remove(key);
				}
			});
	}

	private String getLiveFirebaseName(String email, String fallback) {
		if (email != null && !email.trim().isEmpty()) {
			String key = email.trim().toLowerCase(Locale.US).replace(".", ",");
			String[] info = firebaseUserProfileCache.get(key);
			if (info != null && info[0] != null && !info[0].isEmpty()) return info[0];
		}
		return (fallback != null && !fallback.isEmpty()) ? fallback : "Pengguna";
	}

	private String getLiveFirebaseAvatar(String email, String fallback) {
		if (email != null && !email.trim().isEmpty()) {
			String key = email.trim().toLowerCase(Locale.US).replace(".", ",");
			String[] info = firebaseUserProfileCache.get(key);
			if (info != null && info[1] != null && !info[1].isEmpty()) return info[1];
		}
		return fallback != null ? fallback : "";
	}

	private java.util.HashSet<String> getViewedStoryIds() {
		java.util.HashSet<String> set = new java.util.HashSet<>();
		String raw = getSharedPreferences("dongflix_prefs", MODE_PRIVATE).getString("viewed_story_ids", "");
		if (raw != null && !raw.isEmpty()) {
			for (String s : raw.split(",")) {
				if (!s.trim().isEmpty()) set.add(s.trim());
			}
		}
		return set;
	}

	private void markStoryAsViewed(String storyId) {
		if (storyId == null || storyId.trim().isEmpty()) return;
		java.util.HashSet<String> set = getViewedStoryIds();
		if (set.add(storyId.trim())) {
			StringBuilder sb = new StringBuilder();
			int c = 0;
			for (String s : set) {
				if (c++ > 0) sb.append(",");
				sb.append(s);
				if (c >= 200) break;
			}
			getSharedPreferences("dongflix_prefs", MODE_PRIVATE).edit().putString("viewed_story_ids", sb.toString()).apply();
		}
	}

	private boolean isStoryGroupAllViewed(ArrayList<HashMap<String, Object>> group, java.util.HashSet<String> viewedIds) {
		if (group == null || group.isEmpty()) return true;
		for (HashMap<String, Object> st : group) {
			String sid = safeStr(st, "id", "").trim();
			if (sid.isEmpty() || !viewedIds.contains(sid)) return false;
		}
		return true;
	}

	private void renderFeedStoriesAdapter() {
		if (recyclerFeedStories == null) return;
		final float d = getResources().getDisplayMetrics().density;
		final int accent = ThemeAccentHelper.getPrimaryColor(this);
		final java.util.HashSet<String> viewedIds = getViewedStoryIds();

		FirebaseUser curFu = FirebaseAuth.getInstance().getCurrentUser();
		String myEmailRaw = (curFu != null && curFu.getEmail() != null) ? curFu.getEmail() : currentUserEmail;
		final String myEmail = myEmailRaw != null ? myEmailRaw.trim().toLowerCase(Locale.US) : "";
		if (!myEmail.isEmpty()) {
			resolveFirebaseUserProfile(myEmail, new Runnable() {
				@Override public void run() { renderFeedStoriesAdapter(); }
			});
		}

		final ArrayList<HashMap<String, Object>> myStories = new ArrayList<>();
		final LinkedHashMap<String, ArrayList<HashMap<String, Object>>> groupedMap = new LinkedHashMap<>();
		for (HashMap<String, Object> st : feedStoriesList) {
			if (st == null) continue;
			String ae = safeStr(st, "author_email", "").trim().toLowerCase(Locale.US);
			if (!ae.isEmpty()) {
				resolveFirebaseUserProfile(ae, new Runnable() {
					@Override public void run() { renderFeedStoriesAdapter(); }
				});
			}
			if (!myEmail.isEmpty() && ae.equals(myEmail)) {
				myStories.add(st);
			} else {
				String groupKey = !ae.isEmpty() ? ae : ("anon_" + safeStr(st, "author_name", "Pengguna"));
				ArrayList<HashMap<String, Object>> bucket = groupedMap.get(groupKey);
				if (bucket == null) {
					bucket = new ArrayList<>();
					groupedMap.put(groupKey, bucket);
				}
				bucket.add(st);
			}
		}

		final ArrayList<ArrayList<HashMap<String, Object>>> unseenGroups = new ArrayList<>();
		final ArrayList<ArrayList<HashMap<String, Object>>> seenGroups = new ArrayList<>();
		for (ArrayList<HashMap<String, Object>> g : groupedMap.values()) {
			if (isStoryGroupAllViewed(g, viewedIds)) {
				seenGroups.add(g);
			} else {
				unseenGroups.add(g);
			}
		}
		final ArrayList<ArrayList<HashMap<String, Object>>> otherGroups = new ArrayList<>();
		otherGroups.addAll(unseenGroups);
		otherGroups.addAll(seenGroups);

		final ArrayList<ArrayList<HashMap<String, Object>>> allGroups = new ArrayList<>();
		final boolean hasMyStories = !myStories.isEmpty();
		if (hasMyStories) {
			allGroups.add(myStories);
		}
		allGroups.addAll(otherGroups);
		latestAllStoryGroups.clear();
		latestAllStoryGroups.addAll(allGroups);
		latestHasMyStories = hasMyStories;

		recyclerFeedStories.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@Override
			public int getItemCount() {
				return 1 + otherGroups.size();
			}

			@NonNull
			@Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				LinearLayout col = new LinearLayout(parent.getContext());
				col.setOrientation(LinearLayout.VERTICAL);
				col.setGravity(Gravity.CENTER_HORIZONTAL);
				LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
					(int) (74 * d), ViewGroup.LayoutParams.WRAP_CONTENT
				);
				cLp.leftMargin = (int) (4 * d);
				cLp.rightMargin = (int) (4 * d);
				col.setLayoutParams(cLp);

				FrameLayout ring = new FrameLayout(parent.getContext());
				ring.setId(android.R.id.background);
				int ringSz = (int) (60 * d);
				ring.setLayoutParams(new LinearLayout.LayoutParams(ringSz, ringSz));

				ImageView ivAvatar = new ImageView(parent.getContext());
				ivAvatar.setId(android.R.id.icon);
				int avSz = (int) (52 * d);
				FrameLayout.LayoutParams avLp = new FrameLayout.LayoutParams(avSz, avSz, Gravity.CENTER);
				ivAvatar.setLayoutParams(avLp);
				ivAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
				GradientDrawable avClip = new GradientDrawable();
				avClip.setShape(GradientDrawable.OVAL);
				avClip.setColor(Color.parseColor("#1B1E28"));
				ivAvatar.setBackground(avClip);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
					ivAvatar.setClipToOutline(true);
				}
				ring.addView(ivAvatar);

				FrameLayout badgePlus = new FrameLayout(parent.getContext());
				badgePlus.setId(android.R.id.button1);
				int bSz = (int) (20 * d);
				FrameLayout.LayoutParams bLp = new FrameLayout.LayoutParams(bSz, bSz, Gravity.BOTTOM | Gravity.END);
				badgePlus.setLayoutParams(bLp);
				GradientDrawable bBg = new GradientDrawable();
				bBg.setShape(GradientDrawable.OVAL);
				bBg.setColor(Color.parseColor("#F97316"));
				bBg.setStroke((int) (2 * d), Color.parseColor("#0B0C10"));
				badgePlus.setBackground(bBg);
				ImageView ivPlusSmall = new ImageView(parent.getContext());
				ivPlusSmall.setImageResource(R.drawable.ic_plus);
				ivPlusSmall.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
				ivPlusSmall.setLayoutParams(new FrameLayout.LayoutParams((int) (12 * d), (int) (12 * d), Gravity.CENTER));
				badgePlus.addView(ivPlusSmall);
				ring.addView(badgePlus);

				col.addView(ring);

				LinearLayout labelRow = new LinearLayout(parent.getContext());
				labelRow.setOrientation(LinearLayout.HORIZONTAL);
				labelRow.setGravity(Gravity.CENTER);
				LinearLayout.LayoutParams lrLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				lrLp.topMargin = (int) (5 * d);
				labelRow.setLayoutParams(lrLp);

				TextView tvName = new TextView(parent.getContext());
				tvName.setId(android.R.id.text1);
				tvName.setTextColor(Color.WHITE);
				tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
				tvName.setMaxLines(1);
				tvName.setSingleLine(true);
				tvName.setEllipsize(TextUtils.TruncateAt.END);
				tvName.setMaxWidth((int) (56 * d));
				labelRow.addView(tvName);

				ImageView ivGlobe = new ImageView(parent.getContext());
				ivGlobe.setId(android.R.id.icon1);
				LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams((int) (11 * d), (int) (11 * d));
				gLp.leftMargin = (int) (3 * d);
				ivGlobe.setLayoutParams(gLp);
				ivGlobe.setImageResource(R.drawable.ic_globe);
				ivGlobe.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);
				labelRow.addView(ivGlobe);

				col.addView(labelRow);
				return new RecyclerView.ViewHolder(col) {};
			}

			@Override
			public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, final int pos) {
				View root = holder.itemView;
				FrameLayout ring = root.findViewById(android.R.id.background);
				ImageView ivAvatar = root.findViewById(android.R.id.icon);
				FrameLayout badgePlus = root.findViewById(android.R.id.button1);
				TextView tvName = root.findViewById(android.R.id.text1);
				ImageView ivGlobe = root.findViewById(android.R.id.icon1);

				if (pos == 0) {
					GradientDrawable selfRing = new GradientDrawable();
					selfRing.setShape(GradientDrawable.OVAL);
					selfRing.setColor(Color.TRANSPARENT);
					selfRing.setStroke((int) (2 * d), hasMyStories ? Color.parseColor("#F97316") : accent);
					ring.setBackground(selfRing);
					badgePlus.setVisibility(hasMyStories ? View.GONE : View.VISIBLE);
					ivGlobe.setVisibility(View.GONE);
					tvName.setText("Story kamu");
					String myPhoto = getLiveFirebaseAvatar(myEmail, currentPhotoUrl != null ? currentPhotoUrl : "");
					if (!myPhoto.isEmpty()) {
						DongflixStickerPanelHelper.loadCircularAvatar(MainActivity.this, myPhoto, ivAvatar, R.drawable.ic_profile);
					} else {
						ivAvatar.setImageResource(R.drawable.ic_profile);
					}
					root.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							if (hasMyStories) {
								openConnectedStoryViewer(allGroups, 0, true);
							} else {
								showCreateStorySheet();
							}
						}
					});
					return;
				}

				final ArrayList<HashMap<String, Object>> group = otherGroups.get(pos - 1);
				final HashMap<String, Object> firstStory = group.get(0);
				boolean allViewed = isStoryGroupAllViewed(group, viewedIds);
				GradientDrawable storyRing = new GradientDrawable();
				storyRing.setShape(GradientDrawable.OVAL);
				storyRing.setColor(Color.TRANSPARENT);
				storyRing.setStroke((int) (2 * d), Color.parseColor(allViewed ? "#64748B" : "#F97316"));
				ring.setBackground(storyRing);
				badgePlus.setVisibility(View.GONE);
				ivGlobe.setVisibility(View.VISIBLE);

				String ae = safeStr(firstStory, "author_email", "");
				String authorName = getLiveFirebaseName(ae, safeStr(firstStory, "author_name", "Pengguna"));
				String authorAvatar = getLiveFirebaseAvatar(ae, safeStr(firstStory, "author_avatar", ""));
				tvName.setText(authorName);
				if (!authorAvatar.isEmpty()) {
					DongflixStickerPanelHelper.loadCircularAvatar(MainActivity.this, authorAvatar, ivAvatar, R.drawable.ic_profile);
				} else {
					ivAvatar.setImageResource(R.drawable.ic_profile);
				}
				root.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						int groupIdx = hasMyStories ? pos : (pos - 1);
						openConnectedStoryViewer(allGroups, groupIdx, hasMyStories);
					}
				});
			}
		});
	}

	private void showCreateStorySheet() {
		if (!STORY_FEATURE_ENABLED) return;
		pauseAllFeedReelsVideos();
		startActivity(new Intent(this, StoryUploadActivity.class));
		if (true) return;
		FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
		if (fu == null) {
			DongflixToast.show(this, "Silakan login terlebih dahulu untuk membuat story");
			selectNavTabByIndex(3, true);
			return;
		}
		final float d = getResources().getDisplayMetrics().density;
		final Dialog dlg = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		if (dlg.getWindow() != null) {
			dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
		}

		final String[] swatches = new String[]{
			"#4F18D8", "#2563EB", "#059669", "#DC2626", "#EA580C", "#C026D3", "#334155"
		};
		final int[] selectedBgIdx = new int[]{0};
		final float[] textSizes = new float[]{24f, 30f, 19f};
		final int[] textSizeIdx = new int[]{0};
		final String[] currentMode = new String[]{"text"};
		pendingStoryMediaUri = null;
		pendingStoryMediaType = "";
		pendingStoryMediaDurationMs = 0L;
		pendingStoryMediaSizeBytes = 0L;

		final FrameLayout root = new FrameLayout(this);
		root.setBackgroundColor(Color.parseColor(swatches[0]));

		// --- TEXT COMPOSER LAYER ---
		final LinearLayout textLayer = new LinearLayout(this);
		textLayer.setOrientation(LinearLayout.VERTICAL);
		textLayer.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		// Top Bar (Text Mode)
		LinearLayout topBarText = new LinearLayout(this);
		topBarText.setOrientation(LinearLayout.HORIZONTAL);
		topBarText.setGravity(Gravity.CENTER_VERTICAL);
		topBarText.setPadding((int) (16 * d), (int) (18 * d), (int) (16 * d), (int) (10 * d));

		FrameLayout btnCloseText = createStoryCircleIconBtn(d, 0, "✕");
		btnCloseText.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { dlg.dismiss(); }
		});
		topBarText.addView(btnCloseText);

		View topSpacer = new View(this);
		topSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
		topBarText.addView(topSpacer);

		FrameLayout btnPickMediaTop = createStoryCircleIconBtn(d, R.drawable.ic_image, null);
		FrameLayout btnToggleAa = createStoryCircleIconBtn(d, 0, "Aa");
		FrameLayout btnCycleColor = createStoryCircleIconBtn(d, R.drawable.ic_palette, null);
		LinearLayout.LayoutParams bSp = new LinearLayout.LayoutParams((int) (38 * d), (int) (38 * d));
		bSp.leftMargin = (int) (8 * d);
		btnToggleAa.setLayoutParams(bSp);
		LinearLayout.LayoutParams bSp2 = new LinearLayout.LayoutParams((int) (38 * d), (int) (38 * d));
		bSp2.leftMargin = (int) (8 * d);
		btnCycleColor.setLayoutParams(bSp2);
		topBarText.addView(btnPickMediaTop);
		topBarText.addView(btnToggleAa);
		topBarText.addView(btnCycleColor);
		textLayer.addView(topBarText);

		final EditText etStoryText = new EditText(this);
		etStoryText.setHint("Tulis story untuk semua pengguna");
		etStoryText.setHintTextColor(Color.parseColor("#B3FFFFFF"));
		etStoryText.setTextColor(Color.WHITE);
		etStoryText.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizes[0]);
		etStoryText.setGravity(Gravity.CENTER);
		etStoryText.setBackground(null);
		etStoryText.setPadding((int) (28 * d), (int) (16 * d), (int) (28 * d), (int) (16 * d));
		etStoryText.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(200)});
		etStoryText.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
		));
		textLayer.addView(etStoryText);

		// Swatches row
		final LinearLayout swatchRow = new LinearLayout(this);
		swatchRow.setOrientation(LinearLayout.HORIZONTAL);
		swatchRow.setGravity(Gravity.CENTER);
		swatchRow.setPadding((int) (16 * d), (int) (6 * d), (int) (16 * d), (int) (10 * d));
		final Runnable refreshSwatches = new Runnable() {
			@Override
			public void run() {
				root.setBackgroundColor(Color.parseColor(swatches[selectedBgIdx[0]]));
				for (int i = 0; i < swatchRow.getChildCount(); i++) {
					View sw = swatchRow.getChildAt(i);
					GradientDrawable gd = new GradientDrawable();
					gd.setShape(GradientDrawable.OVAL);
					gd.setColor(Color.parseColor(swatches[i]));
					gd.setStroke((int) ((i == selectedBgIdx[0] ? 2.5f : 1.2f) * d),
						i == selectedBgIdx[0] ? Color.WHITE : Color.parseColor("#88FFFFFF"));
					sw.setBackground(gd);
				}
			}
		};
		for (int i = 0; i < swatches.length; i++) {
			final int idx = i;
			View sw = new View(this);
			int sz = (int) (26 * d);
			LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(sz, sz);
			if (i > 0) sLp.leftMargin = (int) (10 * d);
			sw.setLayoutParams(sLp);
			sw.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					selectedBgIdx[0] = idx;
					refreshSwatches.run();
				}
			});
			swatchRow.addView(sw);
		}
		refreshSwatches.run();
		textLayer.addView(swatchRow);

		// Bottom row (Text Mode): 0/200 | [Publik] | [Send]
		LinearLayout bottomTextRow = new LinearLayout(this);
		bottomTextRow.setOrientation(LinearLayout.HORIZONTAL);
		bottomTextRow.setGravity(Gravity.CENTER_VERTICAL);
		bottomTextRow.setPadding((int) (16 * d), (int) (6 * d), (int) (16 * d), (int) (16 * d));

		final TextView tvCounter = new TextView(this);
		tvCounter.setText("0/200");
		tvCounter.setTextColor(Color.parseColor("#D9FFFFFF"));
		tvCounter.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		bottomTextRow.addView(tvCounter);

		View btSp1 = new View(this);
		btSp1.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
		bottomTextRow.addView(btSp1);

		bottomTextRow.addView(createPublicPill(d, true));

		View btSp2 = new View(this);
		btSp2.setLayoutParams(new LinearLayout.LayoutParams((int) (10 * d), 1));
		bottomTextRow.addView(btSp2);

		final FrameLayout btnSendText = createStorySendButton(d, true);
		bottomTextRow.addView(btnSendText);
		textLayer.addView(bottomTextRow);

		etStoryText.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) {
				tvCounter.setText((s != null ? s.length() : 0) + "/200");
			}
			@Override public void afterTextChanged(Editable s) {}
		});

		btnToggleAa.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				textSizeIdx[0] = (textSizeIdx[0] + 1) % textSizes.length;
				etStoryText.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizes[textSizeIdx[0]]);
			}
		});
		btnCycleColor.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				selectedBgIdx[0] = (selectedBgIdx[0] + 1) % swatches.length;
				refreshSwatches.run();
			}
		});

		// --- MEDIA PREVIEW LAYER (FOTO & VIDEO) ---
		final LinearLayout mediaLayer = new LinearLayout(this);
		mediaLayer.setOrientation(LinearLayout.VERTICAL);
		mediaLayer.setBackgroundColor(Color.parseColor("#0A0C10"));
		mediaLayer.setVisibility(View.GONE);
		mediaLayer.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		LinearLayout topBarMedia = new LinearLayout(this);
		topBarMedia.setOrientation(LinearLayout.HORIZONTAL);
		topBarMedia.setGravity(Gravity.CENTER_VERTICAL);
		topBarMedia.setPadding((int) (16 * d), (int) (18 * d), (int) (16 * d), (int) (10 * d));

		FrameLayout btnBackMedia = createStoryCircleIconBtn(d, 0, "✕");
		topBarMedia.addView(btnBackMedia);

		final TextView tvMediaBadge = new TextView(this);
		tvMediaBadge.setTextColor(Color.WHITE);
		tvMediaBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvMediaBadge.setPadding((int) (12 * d), (int) (5 * d), (int) (12 * d), (int) (5 * d));
		GradientDrawable mbBg = new GradientDrawable();
		mbBg.setColor(Color.parseColor("#33FFFFFF"));
		mbBg.setCornerRadius(100 * d);
		tvMediaBadge.setBackground(mbBg);
		LinearLayout.LayoutParams mbLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		mbLp.leftMargin = (int) (10 * d);
		tvMediaBadge.setLayoutParams(mbLp);
		topBarMedia.addView(tvMediaBadge);
		mediaLayer.addView(topBarMedia);

		FrameLayout mediaStage = new FrameLayout(this);
		mediaStage.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
		));
		final ImageView ivPreviewPhoto = new ImageView(this);
		ivPreviewPhoto.setScaleType(ImageView.ScaleType.FIT_CENTER);
		mediaStage.addView(ivPreviewPhoto, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		final android.widget.VideoView vvPreviewVideo = new android.widget.VideoView(this);
		mediaStage.addView(vvPreviewVideo, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER
		));
		mediaLayer.addView(mediaStage);

		// Bottom caption + send (Media Mode)
		LinearLayout bottomMediaBox = new LinearLayout(this);
		bottomMediaBox.setOrientation(LinearLayout.VERTICAL);
		bottomMediaBox.setPadding((int) (16 * d), (int) (8 * d), (int) (16 * d), (int) (16 * d));

		final EditText etMediaCaption = new EditText(this);
		etMediaCaption.setHint("Tulis keterangan...");
		etMediaCaption.setHintTextColor(Color.parseColor("#94A3B8"));
		etMediaCaption.setTextColor(Color.WHITE);
		etMediaCaption.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		etMediaCaption.setPadding((int) (16 * d), (int) (11 * d), (int) (16 * d), (int) (11 * d));
		GradientDrawable capBg = new GradientDrawable();
		capBg.setColor(Color.parseColor("#161922"));
		capBg.setCornerRadius(100 * d);
		capBg.setStroke(1, Color.parseColor("#33FFFFFF"));
		etMediaCaption.setBackground(capBg);
		bottomMediaBox.addView(etMediaCaption);

		LinearLayout bottomMediaActions = new LinearLayout(this);
		bottomMediaActions.setOrientation(LinearLayout.HORIZONTAL);
		bottomMediaActions.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams bmaLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		bmaLp.topMargin = (int) (12 * d);
		bottomMediaActions.setLayoutParams(bmaLp);

		bottomMediaActions.addView(createPublicPill(d, false));
		View bmSp = new View(this);
		bmSp.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
		bottomMediaActions.addView(bmSp);
		final FrameLayout btnSendMedia = createStorySendButton(d, false);
		bottomMediaActions.addView(btnSendMedia);
		bottomMediaBox.addView(bottomMediaActions);
		mediaLayer.addView(bottomMediaBox);

		root.addView(textLayer);
		root.addView(mediaLayer);

		btnBackMedia.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				try { vvPreviewVideo.stopPlayback(); } catch (Exception ignored) {}
				pendingStoryMediaUri = null;
				pendingStoryMediaType = "";
				currentMode[0] = "text";
				mediaLayer.setVisibility(View.GONE);
				textLayer.setVisibility(View.VISIBLE);
				refreshSwatches.run();
			}
		});

		btnPickMediaTop.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				final Dialog pickTypeDlg = new Dialog(MainActivity.this);
				pickTypeDlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
				LinearLayout box = new LinearLayout(MainActivity.this);
				box.setOrientation(LinearLayout.VERTICAL);
				box.setPadding((int) (18 * d), (int) (16 * d), (int) (18 * d), (int) (18 * d));
				GradientDrawable bBg = new GradientDrawable();
				bBg.setColor(Color.parseColor("#141821"));
				bBg.setCornerRadius(18 * d);
				box.setBackground(bBg);

				TextView tPhoto = new TextView(MainActivity.this);
				tPhoto.setText("Pilih Foto");
				tPhoto.setTextColor(Color.WHITE);
				tPhoto.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
				tPhoto.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
				tPhoto.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v2) {
						pickTypeDlg.dismiss();
						Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
						pick.setType("image/*");
						startActivityForResult(Intent.createChooser(pick, "Pilih Foto Story"), REQ_FEED_STORY_IMAGE);
					}
				});
				box.addView(tPhoto);

				TextView tVideo = new TextView(MainActivity.this);
				tVideo.setText("Pilih Video (Maksimal 15 detik)");
				tVideo.setTextColor(Color.WHITE);
				tVideo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
				tVideo.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
				tVideo.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v2) {
						pickTypeDlg.dismiss();
						Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
						pick.setType("video/*");
						startActivityForResult(Intent.createChooser(pick, "Pilih Video Story (Maks 15 detik)"), REQ_FEED_STORY_VIDEO);
					}
				});
				box.addView(tVideo);

				pickTypeDlg.setContentView(box);
				if (pickTypeDlg.getWindow() != null) {
					pickTypeDlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
					pickTypeDlg.getWindow().setLayout((int) (280 * d), ViewGroup.LayoutParams.WRAP_CONTENT);
				}
				pickTypeDlg.show();
			}
		});

		onStoryMediaPickedCallback = new Runnable() {
			@Override
			public void run() {
				if (pendingStoryMediaUri == null) return;
				currentMode[0] = pendingStoryMediaType;
				textLayer.setVisibility(View.GONE);
				mediaLayer.setVisibility(View.VISIBLE);
				String sizeMb = String.format(Locale.US, "%.1f", Math.max(0.1, pendingStoryMediaSizeBytes / (1024.0 * 1024.0))).replace('.', ',');
				if ("image".equals(pendingStoryMediaType)) {
					tvMediaBadge.setText("Foto • ±" + sizeMb + " MB");
					vvPreviewVideo.setVisibility(View.GONE);
					ivPreviewPhoto.setVisibility(View.VISIBLE);
					Glide.with(MainActivity.this).load(pendingStoryMediaUri).into(ivPreviewPhoto);
				} else {
					int sec = (int) Math.min(15L, Math.max(1L, pendingStoryMediaDurationMs / 1000L));
					tvMediaBadge.setText(String.format(Locale.US, "0:%02d • ±%s MB", sec, sizeMb));
					ivPreviewPhoto.setVisibility(View.GONE);
					vvPreviewVideo.setVisibility(View.VISIBLE);
					vvPreviewVideo.setVideoURI(pendingStoryMediaUri);
					vvPreviewVideo.setOnPreparedListener(new android.media.MediaPlayer.OnPreparedListener() {
						@Override public void onPrepared(android.media.MediaPlayer mp) {
							mp.setLooping(true);
							vvPreviewVideo.start();
						}
					});
				}
			}
		};

		View.OnClickListener submitListener = new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				final String mode = currentMode[0];
				final String caption = "text".equals(mode)
					? (etStoryText.getText() != null ? etStoryText.getText().toString().trim() : "")
					: (etMediaCaption.getText() != null ? etMediaCaption.getText().toString().trim() : "");

				if ("text".equals(mode) && caption.isEmpty()) {
					DongflixToast.show(MainActivity.this, "Tulis teks story terlebih dahulu");
					return;
				}
				if (!"text".equals(mode) && pendingStoryMediaUri == null) {
					DongflixToast.show(MainActivity.this, "Pilih media terlebih dahulu");
					return;
				}

				final FirebaseUser curUser = FirebaseAuth.getInstance().getCurrentUser();
				final String email = curUser != null && curUser.getEmail() != null ? curUser.getEmail() : "";
				final String aName = (currentDisplayName != null && !currentDisplayName.isEmpty()) ? currentDisplayName : "Pengguna";
				final String aUser = currentUsername != null ? currentUsername : "";
				final String aAvatar = currentPhotoUrl != null ? currentPhotoUrl : "";

				btnSendText.setEnabled(false);
				btnSendMedia.setEnabled(false);
				DongflixToast.show(MainActivity.this, "Mengunggah story...");

				if ("text".equals(mode)) {
					FeedStorageConfig.createStoryInSupabase(email, aName, aUser, aAvatar, "text", "", caption, swatches[selectedBgIdx[0]],
						new FeedStorageConfig.SupabasePostCallback() {
							@Override public void onSuccess() {
								DongflixToast.show(MainActivity.this, "Story berhasil dibagikan");
								dlg.dismiss();
								loadFeedStories();
							}
							@Override public void onError(String message) {
								btnSendText.setEnabled(true);
								btnSendMedia.setEnabled(true);
								DongflixToast.show(MainActivity.this, message);
							}
						});
				} else {
					String mime = getContentResolver().getType(pendingStoryMediaUri);
					String ext = "image".equals(mode) ? "jpg" : "mp4";
					if (mime != null && mime.contains("/")) {
						ext = mime.substring(mime.indexOf('/') + 1);
					}
					FeedStorageConfig.uploadMediaToR2(MainActivity.this, pendingStoryMediaUri, "stories", mime, ext,
						new FeedStorageConfig.R2UploadCallback() {
							@Override public void onSuccess(String publicUrl) {
								FeedStorageConfig.createStoryInSupabase(email, aName, aUser, aAvatar, mode, publicUrl, caption, swatches[selectedBgIdx[0]],
									new FeedStorageConfig.SupabasePostCallback() {
										@Override public void onSuccess() {
											DongflixToast.show(MainActivity.this, "Story berhasil diunggah");
											dlg.dismiss();
											loadFeedStories();
										}
										@Override public void onError(String message) {
											btnSendText.setEnabled(true);
											btnSendMedia.setEnabled(true);
											DongflixToast.show(MainActivity.this, message);
										}
									});
							}
							@Override public void onError(String message) {
								btnSendText.setEnabled(true);
								btnSendMedia.setEnabled(true);
								DongflixToast.show(MainActivity.this, message);
							}
						});
				}
			}
		};
		btnSendText.setOnClickListener(submitListener);
		btnSendMedia.setOnClickListener(submitListener);

		dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
			@Override public void onDismiss(android.content.DialogInterface dialog) {
				onStoryMediaPickedCallback = null;
			}
		});
		dlg.setContentView(root);
		dlg.show();
	}

	private FrameLayout createStoryCircleIconBtn(float d, int iconRes, String labelText) {
		FrameLayout btn = new FrameLayout(this);
		int sz = (int) (38 * d);
		btn.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
		GradientDrawable bg = new GradientDrawable();
		bg.setShape(GradientDrawable.OVAL);
		bg.setColor(Color.parseColor("#44000000"));
		btn.setBackground(bg);
		if (labelText != null) {
			TextView tv = new TextView(this);
			tv.setText(labelText);
			tv.setTextColor(Color.WHITE);
			tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
			tv.setGravity(Gravity.CENTER);
			btn.addView(tv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		} else {
			ImageView iv = new ImageView(this);
			iv.setImageResource(iconRes);
			iv.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
			btn.addView(iv, new FrameLayout.LayoutParams((int) (19 * d), (int) (19 * d), Gravity.CENTER));
		}
		return btn;
	}

	private LinearLayout createPublicPill(float d, boolean lightPill) {
		LinearLayout pill = new LinearLayout(this);
		pill.setOrientation(LinearLayout.HORIZONTAL);
		pill.setGravity(Gravity.CENTER_VERTICAL);
		pill.setPadding((int) (12 * d), (int) (7 * d), (int) (12 * d), (int) (7 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setCornerRadius(100 * d);
		bg.setColor(lightPill ? Color.WHITE : Color.parseColor("#22FFFFFF"));
		if (!lightPill) bg.setStroke(1, Color.parseColor("#44FFFFFF"));
		pill.setBackground(bg);

		ImageView iv = new ImageView(this);
		LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams((int) (13 * d), (int) (13 * d));
		iLp.rightMargin = (int) (5 * d);
		iv.setLayoutParams(iLp);
		iv.setImageResource(R.drawable.ic_globe);
		iv.setColorFilter(lightPill ? Color.parseColor("#0F172A") : Color.WHITE, PorterDuff.Mode.SRC_IN);
		pill.addView(iv);

		TextView tv = new TextView(this);
		tv.setText("Publik");
		tv.setTextColor(lightPill ? Color.parseColor("#0F172A") : Color.WHITE);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		pill.addView(tv);
		return pill;
	}

	private FrameLayout createStorySendButton(float d, boolean translucent) {
		FrameLayout btn = new FrameLayout(this);
		int sz = (int) (42 * d);
		btn.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
		GradientDrawable bg = new GradientDrawable();
		bg.setShape(GradientDrawable.OVAL);
		bg.setColor(translucent ? Color.parseColor("#66FFFFFF") : Color.WHITE);
		btn.setBackground(bg);
		ImageView iv = new ImageView(this);
		iv.setImageResource(R.drawable.ic_send);
		iv.setColorFilter(Color.parseColor("#0F172A"), PorterDuff.Mode.SRC_IN);
		btn.addView(iv, new FrameLayout.LayoutParams((int) (19 * d), (int) (19 * d), Gravity.CENTER));
		return btn;
	}

	private void openConnectedStoryViewer(
		final ArrayList<ArrayList<HashMap<String, Object>>> allGroups,
		int startGroupIdx,
		final boolean firstGroupIsOwn
	) {
		pauseAllFeedReelsVideos();
		if (allGroups == null || allGroups.isEmpty()) return;
		StoryViewerActivity.launch(this, allGroups, startGroupIdx, firstGroupIsOwn,
			new Runnable() {
				@Override public void run() { loadFeedStories(); }
			},
			new Runnable() {
				@Override public void run() { showCreateStorySheet(); }
			}
		);
		if (true) return;
		if (startGroupIdx < 0 || startGroupIdx >= allGroups.size()) startGroupIdx = 0;

		final float d = getResources().getDisplayMetrics().density;
		final Dialog dlg = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		if (dlg.getWindow() != null) {
			dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
		}
		final FrameLayout root = new FrameLayout(this);
		root.setBackgroundColor(Color.parseColor("#07090E"));

		final FrameLayout mediaStage = new FrameLayout(this);
		root.addView(mediaStage, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		LinearLayout topContainer = new LinearLayout(this);
		topContainer.setOrientation(LinearLayout.VERTICAL);
		topContainer.setPadding((int) (12 * d), (int) (14 * d), (int) (12 * d), (int) (10 * d));
		topContainer.setBackground(new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{Color.parseColor("#B3000000"), Color.TRANSPARENT}
		));

		final LinearLayout progressRow = new LinearLayout(this);
		progressRow.setOrientation(LinearLayout.HORIZONTAL);
		progressRow.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (3 * d)
		));
		topContainer.addView(progressRow);

		LinearLayout topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.HORIZONTAL);
		topBar.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams tbLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		tbLp.topMargin = (int) (10 * d);
		topBar.setLayoutParams(tbLp);

		ImageView ivBack = new ImageView(this);
		LinearLayout.LayoutParams bkLp = new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d));
		bkLp.rightMargin = (int) (8 * d);
		ivBack.setLayoutParams(bkLp);
		ivBack.setPadding((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { dlg.dismiss(); }
		});
		topBar.addView(ivBack);

		final ImageView ivAv = new ImageView(this);
		LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d));
		avLp.rightMargin = (int) (10 * d);
		ivAv.setLayoutParams(avLp);
		GradientDrawable avClip = new GradientDrawable();
		avClip.setShape(GradientDrawable.OVAL);
		avClip.setColor(Color.parseColor("#1E293B"));
		ivAv.setBackground(avClip);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivAv.setClipToOutline(true);
		topBar.addView(ivAv);

		LinearLayout nameCol = new LinearLayout(this);
		nameCol.setOrientation(LinearLayout.VERTICAL);
		nameCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		final TextView tvAuthor = new TextView(this);
		tvAuthor.setTextColor(Color.WHITE);
		tvAuthor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		nameCol.addView(tvAuthor);

		LinearLayout timeRow = new LinearLayout(this);
		timeRow.setOrientation(LinearLayout.HORIZONTAL);
		timeRow.setGravity(Gravity.CENTER_VERTICAL);
		final TextView tvTime = new TextView(this);
		tvTime.setTextColor(Color.parseColor("#CBD5E1"));
		tvTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		timeRow.addView(tvTime);
		ImageView ivGl = new ImageView(this);
		LinearLayout.LayoutParams glLp = new LinearLayout.LayoutParams((int) (11 * d), (int) (11 * d));
		glLp.leftMargin = (int) (5 * d);
		ivGl.setLayoutParams(glLp);
		ivGl.setImageResource(R.drawable.ic_globe);
		ivGl.setColorFilter(Color.parseColor("#CBD5E1"), PorterDuff.Mode.SRC_IN);
		timeRow.addView(ivGl);
		nameCol.addView(timeRow);
		topBar.addView(nameCol);

		topContainer.addView(topBar);
		root.addView(topContainer, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP
		));

		final LinearLayout bottomBar = new LinearLayout(this);
		bottomBar.setOrientation(LinearLayout.VERTICAL);
		bottomBar.setPadding((int) (16 * d), (int) (12 * d), (int) (16 * d), (int) (18 * d));
		bottomBar.setBackground(new GradientDrawable(
			GradientDrawable.Orientation.BOTTOM_TOP,
			new int[]{Color.parseColor("#CC000000"), Color.TRANSPARENT}
		));

		final TextView tvBottomCaption = new TextView(this);
		tvBottomCaption.setTextColor(Color.WHITE);
		tvBottomCaption.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvBottomCaption.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams bcLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		bcLp.bottomMargin = (int) (10 * d);
		tvBottomCaption.setLayoutParams(bcLp);
		bottomBar.addView(tvBottomCaption);

		final LinearLayout bottomActionHolder = new LinearLayout(this);
		bottomActionHolder.setOrientation(LinearLayout.HORIZONTAL);
		bottomActionHolder.setGravity(Gravity.CENTER_VERTICAL);
		bottomBar.addView(bottomActionHolder);

		root.addView(bottomBar, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
		));

		final int[] gIdx = new int[]{startGroupIdx};
		final int[] sIdx = new int[]{0};
		final android.animation.ValueAnimator[] activeAnim = new android.animation.ValueAnimator[1];
		final Runnable[] renderStep = new Runnable[1];

		final Runnable goNext = new Runnable() {
			@Override public void run() {
				ArrayList<HashMap<String, Object>> curGroup = allGroups.get(gIdx[0]);
				if (sIdx[0] < curGroup.size() - 1) {
					sIdx[0]++;
					renderStep[0].run();
				} else if (gIdx[0] < allGroups.size() - 1) {
					gIdx[0]++;
					sIdx[0] = 0;
					renderStep[0].run();
				} else {
					dlg.dismiss();
				}
			}
		};

		final Runnable goPrev = new Runnable() {
			@Override public void run() {
				if (sIdx[0] > 0) {
					sIdx[0]--;
					renderStep[0].run();
				} else if (gIdx[0] > 0) {
					gIdx[0]--;
					sIdx[0] = allGroups.get(gIdx[0]).size() - 1;
					renderStep[0].run();
				}
			}
		};

		final android.view.GestureDetector swipeDetector = new android.view.GestureDetector(this,
			new android.view.GestureDetector.SimpleOnGestureListener() {
				@Override
				public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
					if (e1 == null || e2 == null) return false;
					float dx = e2.getX() - e1.getX();
					if (Math.abs(dx) > 100 && Math.abs(velocityX) > 200) {
						if (dx < 0) {
							if (gIdx[0] < allGroups.size() - 1) {
								gIdx[0]++;
								sIdx[0] = 0;
								renderStep[0].run();
							} else {
								dlg.dismiss();
							}
						} else {
							if (gIdx[0] > 0) {
								gIdx[0]--;
								sIdx[0] = 0;
								renderStep[0].run();
							}
						}
						return true;
					}
					return false;
				}
			});

		renderStep[0] = new Runnable() {
			@Override
			public void run() {
				if (activeAnim[0] != null) {
					activeAnim[0].cancel();
					activeAnim[0] = null;
				}
				final ArrayList<HashMap<String, Object>> stories = allGroups.get(gIdx[0]);
				final boolean isOwnStory = firstGroupIsOwn && gIdx[0] == 0;
				final int idx = Math.max(0, Math.min(sIdx[0], stories.size() - 1));
				sIdx[0] = idx;

				// Build progress segments for current group
				progressRow.removeAllViews();
				final ArrayList<View> fillViews = new ArrayList<>();
				for (int i = 0; i < stories.size(); i++) {
					FrameLayout track = new FrameLayout(MainActivity.this);
					LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
					if (i > 0) tLp.leftMargin = (int) (4 * d);
					track.setLayoutParams(tLp);
					GradientDrawable tBg = new GradientDrawable();
					tBg.setCornerRadius(4 * d);
					tBg.setColor(Color.parseColor("#4DFFFFFF"));
					track.setBackground(tBg);

					View fill = new View(MainActivity.this);
					GradientDrawable fBg = new GradientDrawable();
					fBg.setCornerRadius(4 * d);
					fBg.setColor(Color.WHITE);
					fill.setBackground(fBg);
					fill.setPivotX(0f);
					fill.setScaleX(i < idx ? 1f : 0f);
					track.addView(fill, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
					fillViews.add(fill);
					progressRow.addView(track);
				}

				final HashMap<String, Object> st = stories.get(idx);
				final String curStoryId = safeStr(st, "id", "");
				markStoryAsViewed(curStoryId);
				if (!isOwnStory) {
					FirebaseUser curV = FirebaseAuth.getInstance().getCurrentUser();
					String myVEmail = (curV != null && curV.getEmail() != null) ? curV.getEmail() : currentUserEmail;
					FeedStorageConfig.recordStoryViewInSupabase(curStoryId, myVEmail);
				}
				final String authorEmail = safeStr(st, "author_email", "").trim().toLowerCase(Locale.US);
				String mediaType = safeStr(st, "media_type", "text");
				String mediaUrl = safeStr(st, "media_url", "");
				String caption = safeStr(st, "caption", "");
				String bgColor = safeStr(st, "bg_color", "#4F18D8");
				String authorName = isOwnStory ? "Story kamu" : getLiveFirebaseName(authorEmail, safeStr(st, "author_name", "Pengguna"));
				String authorAvatar = getLiveFirebaseAvatar(authorEmail, safeStr(st, "author_avatar", ""));
				String createdAt = safeStr(st, "created_at", "");

				tvAuthor.setText(authorName);
				String timeTxt = "Hari ini";
				if (createdAt.length() >= 16 && createdAt.contains("T")) {
					timeTxt = "Hari ini " + createdAt.substring(11, 16).replace(':', '.');
				}
				tvTime.setText(timeTxt);
				if (!authorAvatar.isEmpty()) {
					DongflixStickerPanelHelper.loadCircularAvatar(MainActivity.this, authorAvatar, ivAv, R.drawable.ic_profile);
				} else {
					ivAv.setImageResource(R.drawable.ic_profile);
				}

				// Rebuild bottom action bar based on own vs other
				bottomActionHolder.removeAllViews();
				if (isOwnStory) {
					final TextView tvInfo = new TextView(MainActivity.this);
					tvInfo.setText("Memuat penonton...");
					tvInfo.setTextColor(Color.parseColor("#CBD5E1"));
					tvInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
					tvInfo.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
					bottomActionHolder.addView(tvInfo);

					final ArrayList<HashMap<String, Object>> curViewers = new ArrayList<>();
					FeedStorageConfig.fetchStoryViewersFromSupabase(curStoryId, new FeedStorageConfig.SupabaseListCallback() {
						@Override public void onSuccess(ArrayList<HashMap<String, Object>> list) {
							curViewers.clear();
							if (list != null) curViewers.addAll(list);
							tvInfo.setText(curViewers.isEmpty() ? "Belum dilihat" : ("Dilihat " + curViewers.size() + " orang"));
						}
						@Override public void onError(String message) {
							tvInfo.setText("Belum dilihat");
						}
					});
					tvInfo.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							if (activeAnim[0] != null) activeAnim[0].pause();
							openStoryViewersSheet(curViewers, new Runnable() {
								@Override public void run() {
									if (activeAnim[0] != null && activeAnim[0].isPaused()) activeAnim[0].resume();
								}
							});
						}
					});

					TextView btnAddStory = new TextView(MainActivity.this);
					btnAddStory.setText("+ Story");
					btnAddStory.setTextColor(Color.parseColor("#0F172A"));
					btnAddStory.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
					btnAddStory.setPadding((int) (16 * d), (int) (8 * d), (int) (16 * d), (int) (8 * d));
					GradientDrawable asBg = new GradientDrawable();
					asBg.setColor(Color.WHITE);
					asBg.setCornerRadius(100 * d);
					btnAddStory.setBackground(asBg);
					btnAddStory.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							dlg.dismiss();
							showCreateStorySheet();
						}
					});
					bottomActionHolder.addView(btnAddStory);

					TextView btnDel = new TextView(MainActivity.this);
					btnDel.setText("Hapus");
					btnDel.setTextColor(Color.parseColor("#F87171"));
					btnDel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
					btnDel.setPadding((int) (12 * d), (int) (8 * d), (int) (8 * d), (int) (8 * d));
					btnDel.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							if (activeAnim[0] != null) activeAnim[0].cancel();
							String sid = safeStr(st, "id", "");
							String mUrl = safeStr(st, "media_url", "");
							FeedStorageConfig.deleteStoryFromSupabase(sid, mUrl, new FeedStorageConfig.SupabasePostCallback() {
								@Override public void onSuccess() {
									DongflixToast.show(MainActivity.this, "Story dihapus");
									dlg.dismiss();
									loadFeedStories();
								}
								@Override public void onError(String message) {
									DongflixToast.show(MainActivity.this, message);
								}
							});
						}
					});
					bottomActionHolder.addView(btnDel);
				} else {
					final EditText etReply = new EditText(MainActivity.this);
					etReply.setHint("Balas...");
					etReply.setHintTextColor(Color.parseColor("#CBD5E1"));
					etReply.setTextColor(Color.WHITE);
					etReply.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
					etReply.setSingleLine(true);
					etReply.setPadding((int) (16 * d), (int) (10 * d), (int) (16 * d), (int) (10 * d));
					GradientDrawable rpBg = new GradientDrawable();
					rpBg.setColor(Color.parseColor("#26FFFFFF"));
					rpBg.setCornerRadius(100 * d);
					rpBg.setStroke(1, Color.parseColor("#44FFFFFF"));
					etReply.setBackground(rpBg);
					etReply.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
					bottomActionHolder.addView(etReply);

					ImageView ivSendReply = new ImageView(MainActivity.this);
					LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams((int) (38 * d), (int) (38 * d));
					srLp.leftMargin = (int) (8 * d);
					ivSendReply.setLayoutParams(srLp);
					ivSendReply.setPadding((int) (9 * d), (int) (9 * d), (int) (9 * d), (int) (9 * d));
					GradientDrawable srBg = new GradientDrawable();
					srBg.setShape(GradientDrawable.OVAL);
					srBg.setColor(Color.WHITE);
					ivSendReply.setBackground(srBg);
					ivSendReply.setImageResource(R.drawable.ic_send);
					ivSendReply.setColorFilter(Color.parseColor("#0F172A"), PorterDuff.Mode.SRC_IN);
					ivSendReply.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							String replyTxt = etReply.getText() != null ? etReply.getText().toString().trim() : "";
							if (replyTxt.isEmpty()) {
								dlg.dismiss();
								openPrivateChatThreadDialog(authorEmail);
								return;
							}
							FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
							String myEm = (fu != null && fu.getEmail() != null) ? fu.getEmail() : currentUserEmail;
							FeedStorageConfig.sendPrivateMessageToSupabase(myEm, authorEmail, replyTxt, safeStr(st, "id", ""),
								new FeedStorageConfig.SupabasePostCallback() {
									@Override public void onSuccess() {
										dlg.dismiss();
										openPrivateChatThreadDialog(authorEmail);
									}
									@Override public void onError(String message) {
										DongflixToast.show(MainActivity.this, message);
									}
								});
						}
					});
					bottomActionHolder.addView(ivSendReply);
				}

				// Render story stage
				mediaStage.removeAllViews();
				root.setBackgroundColor(Color.parseColor("#07090E"));
				final View activeFill = fillViews.get(idx);
				final Runnable startTimer = new Runnable() {
					@Override public void run() {
						startStoryProgressAnimator(activeFill, 5500L, activeAnim, goNext);
					}
				};

				if ("text".equals(mediaType)) {
					try { root.setBackgroundColor(Color.parseColor(bgColor)); } catch (Exception ignored) {}
					TextView tvText = new TextView(MainActivity.this);
					tvText.setText(caption);
					tvText.setTextColor(Color.WHITE);
					tvText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f);
					tvText.setGravity(Gravity.CENTER);
					tvText.setPadding((int) (28 * d), (int) (60 * d), (int) (28 * d), (int) (60 * d));
					mediaStage.addView(tvText, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
					tvBottomCaption.setVisibility(View.GONE);
					startTimer.run();
				} else if ("image".equals(mediaType)) {
					ImageView iv = new ImageView(MainActivity.this);
					iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
					mediaStage.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
					if (!mediaUrl.isEmpty()) Glide.with(MainActivity.this).load(mediaUrl).into(iv);
					tvBottomCaption.setVisibility(caption.isEmpty() ? View.GONE : View.VISIBLE);
					tvBottomCaption.setText(caption);
					startTimer.run();
				} else {
					final android.widget.VideoView vv = new android.widget.VideoView(MainActivity.this);
					mediaStage.addView(vv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
					if (!mediaUrl.isEmpty()) {
						vv.setVideoURI(Uri.parse(mediaUrl));
						vv.setOnPreparedListener(new android.media.MediaPlayer.OnPreparedListener() {
							@Override public void onPrepared(android.media.MediaPlayer mp) {
								mp.setLooping(false);
								long vDur = Math.min(15000L, Math.max(3000L, mp.getDuration()));
								vv.start();
								startStoryProgressAnimator(activeFill, vDur, activeAnim, goNext);
							}
						});
					} else {
						startTimer.run();
					}
					tvBottomCaption.setVisibility(caption.isEmpty() ? View.GONE : View.VISIBLE);
					tvBottomCaption.setText(caption);
				}

				LinearLayout tapZones = new LinearLayout(MainActivity.this);
				tapZones.setOrientation(LinearLayout.HORIZONTAL);
				View leftZone = new View(MainActivity.this);
				leftZone.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.35f));
				leftZone.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) { goPrev.run(); }
				});
				View rightZone = new View(MainActivity.this);
				rightZone.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.65f));
				rightZone.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) { goNext.run(); }
				});
				View.OnTouchListener swipeTouch = new View.OnTouchListener() {
					@Override public boolean onTouch(View v, MotionEvent event) {
						return swipeDetector.onTouchEvent(event);
					}
				};
				leftZone.setOnTouchListener(swipeTouch);
				rightZone.setOnTouchListener(swipeTouch);
				tapZones.addView(leftZone);
				tapZones.addView(rightZone);
				mediaStage.addView(tapZones, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			}
		};

		dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
			@Override public void onDismiss(android.content.DialogInterface dialog) {
				if (activeAnim[0] != null) activeAnim[0].cancel();
				renderFeedStoriesAdapter();
				updateFeedAdapterData();
			}
		});
		renderStep[0].run();
		dlg.setContentView(root);
		dlg.show();
	}

	private void startStoryProgressAnimator(
		final View fillView,
		long durationMs,
		final android.animation.ValueAnimator[] holder,
		final Runnable onComplete
	) {
		if (fillView == null) return;
		final android.animation.ValueAnimator anim = android.animation.ValueAnimator.ofFloat(0f, 1f);
		anim.setDuration(durationMs);
		anim.setInterpolator(new android.view.animation.LinearInterpolator());
		anim.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
			@Override public void onAnimationUpdate(android.animation.ValueAnimator animation) {
				fillView.setScaleX((float) animation.getAnimatedValue());
			}
		});
		anim.addListener(new android.animation.AnimatorListenerAdapter() {
			private boolean cancelled = false;
			@Override public void onAnimationCancel(android.animation.Animator animation) { cancelled = true; }
			@Override public void onAnimationEnd(android.animation.Animator animation) {
				if (!cancelled && onComplete != null) onComplete.run();
			}
		});
		holder[0] = anim;
		anim.start();
	}

	private void openPrivateChatInboxDialog() {
		pauseAllFeedReelsVideos();
		startActivity(new Intent(this, PrivateChatActivity.class));
		if (true) return;
		FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
		if (fu == null) {
			DongflixToast.show(this, "Silakan login terlebih dahulu");
			selectNavTabByIndex(3, true);
			return;
		}
		final String myEmail = fu.getEmail() != null ? fu.getEmail().trim().toLowerCase(Locale.US) : "";
		final float d = getResources().getDisplayMetrics().density;
		final Dialog dlg = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#0B0C10"));

		LinearLayout topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.HORIZONTAL);
		topBar.setGravity(Gravity.CENTER_VERTICAL);
		topBar.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (12 * d));
		ImageView ivBack = new ImageView(this);
		LinearLayout.LayoutParams bkLp = new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d));
		bkLp.rightMargin = (int) (10 * d);
		ivBack.setLayoutParams(bkLp);
		ivBack.setPadding((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { dlg.dismiss(); }
		});
		topBar.addView(ivBack);
		TextView tvTitle = new TextView(this);
		tvTitle.setText("Chat Pribadi");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
		topBar.addView(tvTitle);
		root.addView(topBar);

		final RecyclerView rv = new RecyclerView(this);
		rv.setLayoutManager(new LinearLayoutManager(this));
		rv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
		root.addView(rv);

		FeedStorageConfig.fetchPrivateMessagesForUser(myEmail, new FeedStorageConfig.SupabaseListCallback() {
			@Override
			public void onSuccess(ArrayList<HashMap<String, Object>> msgs) {
				final LinkedHashMap<String, HashMap<String, Object>> peers = new LinkedHashMap<>();
				for (HashMap<String, Object> m : msgs) {
					String s = safeStr(m, "sender_email", "").trim().toLowerCase(Locale.US);
					String r = safeStr(m, "receiver_email", "").trim().toLowerCase(Locale.US);
					String peer = s.equals(myEmail) ? r : s;
					if (!peer.isEmpty() && !peers.containsKey(peer)) {
						peers.put(peer, m);
						resolveFirebaseUserProfile(peer, new Runnable() {
							@Override public void run() { if (rv.getAdapter() != null) rv.getAdapter().notifyDataSetChanged(); }
						});
					}
				}
				final ArrayList<String> peerList = new ArrayList<>(peers.keySet());
				rv.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
					@NonNull @Override
					public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
						LinearLayout row = new LinearLayout(parent.getContext());
						row.setOrientation(LinearLayout.HORIZONTAL);
						row.setGravity(Gravity.CENTER_VERTICAL);
						row.setPadding((int) (16 * d), (int) (12 * d), (int) (16 * d), (int) (12 * d));
						ImageView iv = new ImageView(parent.getContext());
						iv.setId(android.R.id.icon);
						LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams((int) (44 * d), (int) (44 * d));
						iLp.rightMargin = (int) (12 * d);
						iv.setLayoutParams(iLp);
						iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
						GradientDrawable c = new GradientDrawable();
						c.setShape(GradientDrawable.OVAL);
						c.setColor(Color.parseColor("#1B1E28"));
						iv.setBackground(c);
						if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) iv.setClipToOutline(true);
						row.addView(iv);

						LinearLayout col = new LinearLayout(parent.getContext());
						col.setOrientation(LinearLayout.VERTICAL);
						col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
						TextView t1 = new TextView(parent.getContext());
						t1.setId(android.R.id.text1);
						t1.setTextColor(Color.WHITE);
						t1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
						col.addView(t1);
						TextView t2 = new TextView(parent.getContext());
						t2.setId(android.R.id.text2);
						t2.setTextColor(Color.parseColor("#94A3B8"));
						t2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
						t2.setMaxLines(1);
						t2.setEllipsize(TextUtils.TruncateAt.END);
						col.addView(t2);
						row.addView(col);
						return new RecyclerView.ViewHolder(row) {};
					}
					@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
						final String peer = peerList.get(pos);
						HashMap<String, Object> last = peers.get(peer);
						ImageView iv = holder.itemView.findViewById(android.R.id.icon);
						TextView t1 = holder.itemView.findViewById(android.R.id.text1);
						TextView t2 = holder.itemView.findViewById(android.R.id.text2);
						t1.setText(getLiveFirebaseName(peer, peer));
						t2.setText(safeStr(last, "message", ""));
						String av = getLiveFirebaseAvatar(peer, "");
						if (!av.isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(MainActivity.this, av, iv, R.drawable.ic_profile);
						else iv.setImageResource(R.drawable.ic_profile);
						holder.itemView.setOnClickListener(new View.OnClickListener() {
							@Override public void onClick(View v) { openPrivateChatThreadDialog(peer); }
						});
					}
					@Override public int getItemCount() { return peerList.size(); }
				});
			}
			@Override public void onError(String message) { DongflixToast.show(MainActivity.this, message); }
		});

		dlg.setContentView(root);
		dlg.show();
	}

	private void openPrivateChatThreadDialog(final String peerEmail) {
		pauseAllFeedReelsVideos();
		if (peerEmail != null && !peerEmail.trim().isEmpty()) {
			Intent pi = new Intent(this, PrivateChatActivity.class);
			pi.putExtra("peer_email", peerEmail.trim().toLowerCase(Locale.US));
			startActivity(pi);
			return;
		}
		FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
		if (fu == null || peerEmail == null || peerEmail.trim().isEmpty()) return;
		final String myEmail = fu.getEmail() != null ? fu.getEmail().trim().toLowerCase(Locale.US) : "";
		final String peer = peerEmail.trim().toLowerCase(Locale.US);
		final float d = getResources().getDisplayMetrics().density;
		final Dialog dlg = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		if (dlg.getWindow() != null) {
			dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
		}
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#0B0C10"));

		LinearLayout topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.HORIZONTAL);
		topBar.setGravity(Gravity.CENTER_VERTICAL);
		topBar.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (12 * d));
		ImageView ivBack = new ImageView(this);
		LinearLayout.LayoutParams bkLp = new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d));
		bkLp.rightMargin = (int) (10 * d);
		ivBack.setLayoutParams(bkLp);
		ivBack.setPadding((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
		ivBack.setImageResource(R.drawable.ic_back_arrow);
		ivBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { dlg.dismiss(); }
		});
		topBar.addView(ivBack);

		final TextView tvPeer = new TextView(this);
		tvPeer.setText(getLiveFirebaseName(peer, peer));
		tvPeer.setTextColor(Color.WHITE);
		tvPeer.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		topBar.addView(tvPeer);
		root.addView(topBar);
		resolveFirebaseUserProfile(peer, new Runnable() {
			@Override public void run() { tvPeer.setText(getLiveFirebaseName(peer, peer)); }
		});

		final RecyclerView rv = new RecyclerView(this);
		LinearLayoutManager lm = new LinearLayoutManager(this);
		lm.setStackFromEnd(true);
		rv.setLayoutManager(lm);
		rv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
		root.addView(rv);

		final Runnable reloadThread = new Runnable() {
			@Override public void run() {
				FeedStorageConfig.fetchPrivateMessagesForUser(myEmail, new FeedStorageConfig.SupabaseListCallback() {
					@Override public void onSuccess(ArrayList<HashMap<String, Object>> msgs) {
						final ArrayList<HashMap<String, Object>> thread = new ArrayList<>();
						for (int i = msgs.size() - 1; i >= 0; i--) {
							HashMap<String, Object> m = msgs.get(i);
							String s = safeStr(m, "sender_email", "").trim().toLowerCase(Locale.US);
							String r = safeStr(m, "receiver_email", "").trim().toLowerCase(Locale.US);
							if ((s.equals(myEmail) && r.equals(peer)) || (s.equals(peer) && r.equals(myEmail))) {
								thread.add(m);
							}
						}
						final int accent = ThemeAccentHelper.getPrimaryColor(MainActivity.this);
						rv.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
							@NonNull @Override
							public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
								LinearLayout wrap = new LinearLayout(parent.getContext());
								wrap.setOrientation(LinearLayout.VERTICAL);
								wrap.setPadding((int) (14 * d), (int) (4 * d), (int) (14 * d), (int) (4 * d));
								wrap.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
								TextView bubble = new TextView(parent.getContext());
								bubble.setId(android.R.id.text1);
								bubble.setTextColor(Color.WHITE);
								bubble.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
								bubble.setPadding((int) (14 * d), (int) (9 * d), (int) (14 * d), (int) (9 * d));
								wrap.addView(bubble);
								return new RecyclerView.ViewHolder(wrap) {};
							}
							@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
								HashMap<String, Object> m = thread.get(pos);
								boolean isMine = safeStr(m, "sender_email", "").trim().toLowerCase(Locale.US).equals(myEmail);
								LinearLayout wrap = (LinearLayout) holder.itemView;
								wrap.setGravity(isMine ? Gravity.END : Gravity.START);
								TextView bubble = wrap.findViewById(android.R.id.text1);
								bubble.setText(safeStr(m, "message", ""));
								GradientDrawable bg = new GradientDrawable();
								bg.setCornerRadius(14 * d);
								bg.setColor(isMine ? accent : Color.parseColor("#181C26"));
								bubble.setBackground(bg);
							}
							@Override public int getItemCount() { return thread.size(); }
						});
					}
					@Override public void onError(String message) {}
				});
			}
		};
		reloadThread.run();

		LinearLayout inputRow = new LinearLayout(this);
		inputRow.setOrientation(LinearLayout.HORIZONTAL);
		inputRow.setGravity(Gravity.CENTER_VERTICAL);
		inputRow.setPadding((int) (12 * d), (int) (8 * d), (int) (12 * d), (int) (12 * d));
		final EditText etMsg = new EditText(this);
		etMsg.setHint("Tulis pesan...");
		etMsg.setHintTextColor(Color.parseColor("#64748B"));
		etMsg.setTextColor(Color.WHITE);
		etMsg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		etMsg.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (10 * d));
		GradientDrawable eBg = new GradientDrawable();
		eBg.setColor(Color.parseColor("#141923"));
		eBg.setCornerRadius(100 * d);
		etMsg.setBackground(eBg);
		etMsg.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		inputRow.addView(etMsg);

		ImageView ivSend = new ImageView(this);
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (40 * d));
		sLp.leftMargin = (int) (8 * d);
		ivSend.setLayoutParams(sLp);
		ivSend.setPadding((int) (9 * d), (int) (9 * d), (int) (9 * d), (int) (9 * d));
		GradientDrawable sBg = new GradientDrawable();
		sBg.setShape(GradientDrawable.OVAL);
		sBg.setColor(ThemeAccentHelper.getPrimaryColor(this));
		ivSend.setBackground(sBg);
		ivSend.setImageResource(R.drawable.ic_send);
		ivSend.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivSend.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				String txt = etMsg.getText() != null ? etMsg.getText().toString().trim() : "";
				if (txt.isEmpty()) return;
				etMsg.setText("");
				FeedStorageConfig.sendPrivateMessageToSupabase(myEmail, peer, txt, "", new FeedStorageConfig.SupabasePostCallback() {
					@Override public void onSuccess() { reloadThread.run(); }
					@Override public void onError(String message) { DongflixToast.show(MainActivity.this, message); }
				});
			}
		});
		inputRow.addView(ivSend);
		root.addView(inputRow);

		dlg.setContentView(root);
		dlg.show();
	}

	private void showCreatePostSheet() {
		pauseAllFeedReelsVideos();
		FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
		if (fu == null) {
			DongflixToast.show(this, "Silakan login terlebih dahulu untuk membuat postingan");
			selectNavTabByIndex(3, true);
			return;
		}
		Intent i = new Intent(this, FliixUploadActivity.class);
		i.putExtra("author_name", currentDisplayName);
		i.putExtra("author_username", currentUsername);
		i.putExtra("author_avatar", currentPhotoUrl);
		startActivityForResult(i, REQ_FLIIX_UPLOAD);
	}

	private void showCreatePostSheetLegacyUnused() {
		pauseAllFeedReelsVideos();
		FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
		if (fu == null) {
			DongflixToast.show(this, "Silakan login terlebih dahulu untuk membuat postingan");
			selectNavTabByIndex(3, true);
			return;
		}
		final float d = getResources().getDisplayMetrics().density;
		final Dialog dlg = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		if (dlg.getWindow() != null) {
			dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
		}

		final FrameLayout container = new FrameLayout(this);
		container.setBackgroundColor(Color.BLACK);

		pendingPostMediaUri = null;
		pendingPostMediaType = "";
		pendingPostImageUris.clear();

		final com.google.android.exoplayer2.ExoPlayer[] previewPlayer = new com.google.android.exoplayer2.ExoPlayer[]{null};
		final com.google.android.exoplayer2.ExoPlayer[] previewSoundPlayer = new com.google.android.exoplayer2.ExoPlayer[]{null};
		final com.google.android.exoplayer2.ExoPlayer[] musicSheetPlayer = new com.google.android.exoplayer2.ExoPlayer[]{null};
		final Runnable releasePreviewPlayer = new Runnable() {
			@Override public void run() {
				if (previewPlayer[0] != null) {
					try { previewPlayer[0].setPlayWhenReady(false); previewPlayer[0].stop(); previewPlayer[0].release(); } catch (Exception ignored) {}
					previewPlayer[0] = null;
				}
				if (previewSoundPlayer[0] != null) {
					try { previewSoundPlayer[0].setPlayWhenReady(false); previewSoundPlayer[0].stop(); previewSoundPlayer[0].release(); } catch (Exception ignored) {}
					previewSoundPlayer[0] = null;
				}
				if (musicSheetPlayer[0] != null) {
					try { musicSheetPlayer[0].setPlayWhenReady(false); musicSheetPlayer[0].stop(); musicSheetPlayer[0].release(); } catch (Exception ignored) {}
					musicSheetPlayer[0] = null;
				}
			}
		};
		activePreviewReleaseCallback = releasePreviewPlayer;

		// --- STEP 1: GALLERY PICKER (Semua | Video | Foto, + Pilih multi foto) ---
		final LinearLayout stepGallery = new LinearLayout(this);
		stepGallery.setOrientation(LinearLayout.VERTICAL);
		stepGallery.setBackgroundColor(Color.parseColor("#0B0C10"));

		// --- STEP 2: FULLSCREEN PREVIEW (Berikutnya) ---
		final FrameLayout stepPreview = new FrameLayout(this);
		stepPreview.setBackgroundColor(Color.BLACK);
		stepPreview.setVisibility(View.GONE);

		// --- STEP 3: COMPOSE DETAILS (Tambah deskripsi + Thumbnail + # Tagar / @ Sebut + Posting) ---
		final LinearLayout stepCompose = new LinearLayout(this);
		stepCompose.setOrientation(LinearLayout.VERTICAL);
		stepCompose.setBackgroundColor(Color.BLACK);
		stepCompose.setVisibility(View.GONE);

		container.addView(stepGallery, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		container.addView(stepPreview, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		container.addView(stepCompose, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		// =========================================================================
		// BUILD STEP 2 (PREVIEW) & STEP 3 (COMPOSE) HELPERS
		// =========================================================================
		final FrameLayout previewMediaHolder = new FrameLayout(this);
		stepPreview.addView(previewMediaHolder, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		final FrameLayout overlayStage = new FrameLayout(this);
		stepPreview.addView(overlayStage, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		// Top bar: Back (<) + Center Music Pill (♪ Pilih Musik | ✕)
		FrameLayout previewTopBar = new FrameLayout(this);
		previewTopBar.setPadding((int) (12 * d), (int) (14 * d), (int) (12 * d), (int) (12 * d));
		previewTopBar.setBackground(new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{Color.parseColor("#99000000"), Color.TRANSPARENT}
		));

		ImageView ivPreviewBack = new ImageView(this);
		ivPreviewBack.setImageResource(R.drawable.ic_back_arrow);
		ivPreviewBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivPreviewBack.setPadding((int) (10 * d), (int) (10 * d), (int) (10 * d), (int) (10 * d));
		GradientDrawable backPillBg = new GradientDrawable();
		backPillBg.setShape(GradientDrawable.OVAL);
		backPillBg.setColor(Color.parseColor("#66000000"));
		ivPreviewBack.setBackground(backPillBg);
		previewTopBar.addView(ivPreviewBack, new FrameLayout.LayoutParams((int) (42 * d), (int) (42 * d), Gravity.START | Gravity.CENTER_VERTICAL));

		final LinearLayout musicTopPill = new LinearLayout(this);
		musicTopPill.setOrientation(LinearLayout.HORIZONTAL);
		musicTopPill.setGravity(Gravity.CENTER_VERTICAL);
		musicTopPill.setPadding((int) (14 * d), (int) (8 * d), (int) (12 * d), (int) (8 * d));
		GradientDrawable pmBg = new GradientDrawable();
		pmBg.setColor(Color.parseColor("#9912151E"));
		pmBg.setCornerRadius(100 * d);
		pmBg.setStroke(1, Color.parseColor("#33FFFFFF"));
		musicTopPill.setBackground(pmBg);

		final TextView btnPickPostMusic = new TextView(this);
		btnPickPostMusic.setText("♪  Pilih Musik");
		btnPickPostMusic.setTextColor(Color.WHITE);
		btnPickPostMusic.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		btnPickPostMusic.setTypeface(null, Typeface.BOLD);
		btnPickPostMusic.setMaxLines(1);
		btnPickPostMusic.setEllipsize(TextUtils.TruncateAt.END);
		btnPickPostMusic.setMaxWidth((int) (190 * d));
		musicTopPill.addView(btnPickPostMusic);

		final TextView btnClearMusic = new TextView(this);
		btnClearMusic.setText("  |  ✕");
		btnClearMusic.setTextColor(Color.parseColor("#CBD5E1"));
		btnClearMusic.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		btnClearMusic.setTypeface(null, Typeface.BOLD);
		btnClearMusic.setVisibility(View.GONE);
		musicTopPill.addView(btnClearMusic);

		FrameLayout.LayoutParams pmLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
		previewTopBar.addView(musicTopPill, pmLp);
		stepPreview.addView(previewTopBar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

		// Right-side vertical tool rail (Text, Sticker, Crop for Photo, Trim for Video)
		LinearLayout toolRail = new LinearLayout(this);
		toolRail.setOrientation(LinearLayout.VERTICAL);
		toolRail.setGravity(Gravity.CENTER_HORIZONTAL);
		toolRail.setPadding((int) (6 * d), (int) (8 * d), (int) (6 * d), (int) (8 * d));
		GradientDrawable railBg = new GradientDrawable();
		railBg.setColor(Color.parseColor("#660B0C10"));
		railBg.setCornerRadius(22 * d);
		toolRail.setBackground(railBg);

		final TextView btnToolText = new TextView(this);
		btnToolText.setText("Aa\nTeks");
		btnToolText.setGravity(Gravity.CENTER);
		btnToolText.setTextColor(Color.WHITE);
		btnToolText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		btnToolText.setTypeface(null, Typeface.BOLD);
		btnToolText.setPadding((int) (8 * d), (int) (8 * d), (int) (8 * d), (int) (8 * d));
		toolRail.addView(btnToolText);

		final TextView btnToolSticker = new TextView(this);
		btnToolSticker.setText("☺\nStiker");
		btnToolSticker.setGravity(Gravity.CENTER);
		btnToolSticker.setTextColor(Color.WHITE);
		btnToolSticker.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		btnToolSticker.setTypeface(null, Typeface.BOLD);
		btnToolSticker.setPadding((int) (8 * d), (int) (8 * d), (int) (8 * d), (int) (8 * d));
		toolRail.addView(btnToolSticker);

		final TextView btnToolCrop = new TextView(this);
		btnToolCrop.setText("⌗\nCrop");
		btnToolCrop.setGravity(Gravity.CENTER);
		btnToolCrop.setTextColor(Color.WHITE);
		btnToolCrop.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		btnToolCrop.setTypeface(null, Typeface.BOLD);
		btnToolCrop.setPadding((int) (8 * d), (int) (8 * d), (int) (8 * d), (int) (8 * d));
		toolRail.addView(btnToolCrop);

		final TextView btnToolTrim = new TextView(this);
		btnToolTrim.setText("✂\nPotong");
		btnToolTrim.setGravity(Gravity.CENTER);
		btnToolTrim.setTextColor(Color.WHITE);
		btnToolTrim.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		btnToolTrim.setTypeface(null, Typeface.BOLD);
		btnToolTrim.setPadding((int) (8 * d), (int) (8 * d), (int) (8 * d), (int) (8 * d));
		toolRail.addView(btnToolTrim);

		FrameLayout.LayoutParams railLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END | Gravity.CENTER_VERTICAL);
		railLp.rightMargin = (int) (12 * d);
		stepPreview.addView(toolRail, railLp);

		// Bottom container: optional Video Trimmer panel + Next Button
		LinearLayout previewBottomWrap = new LinearLayout(this);
		previewBottomWrap.setOrientation(LinearLayout.VERTICAL);
		previewBottomWrap.setBackground(new GradientDrawable(
			GradientDrawable.Orientation.BOTTOM_TOP,
			new int[]{Color.parseColor("#E6000000"), Color.parseColor("#88000000"), Color.TRANSPARENT}
		));

		final LinearLayout trimPanel = new LinearLayout(this);
		trimPanel.setOrientation(LinearLayout.VERTICAL);
		trimPanel.setVisibility(View.GONE);
		trimPanel.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
		GradientDrawable tpBg = new GradientDrawable();
		tpBg.setColor(Color.parseColor("#E613161F"));
		tpBg.setCornerRadius(16 * d);
		trimPanel.setBackground(tpBg);
		LinearLayout.LayoutParams tpLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		tpLp.setMargins((int) (14 * d), 0, (int) (14 * d), (int) (10 * d));
		trimPanel.setLayoutParams(tpLp);

		LinearLayout trimHeaderRow = new LinearLayout(this);
		trimHeaderRow.setOrientation(LinearLayout.HORIZONTAL);
		trimHeaderRow.setGravity(Gravity.CENTER_VERTICAL);
		trimHeaderRow.setPadding(0, 0, 0, (int) (8 * d));

		final TextView tvTrimInfo = new TextView(this);
		tvTrimInfo.setText("Potong Durasi: 00:00 - 00:00");
		tvTrimInfo.setTextColor(Color.WHITE);
		tvTrimInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvTrimInfo.setTypeface(FontHelper.getSemiBold(this), Typeface.BOLD);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) tvTrimInfo.setFontFeatureSettings("tnum");
		tvTrimInfo.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		trimHeaderRow.addView(tvTrimInfo);

		final TextView tvTrimDurBadge = new TextView(this);
		tvTrimDurBadge.setText("0 dtk");
		tvTrimDurBadge.setTextColor(Color.parseColor("#0B0C10"));
		tvTrimDurBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		tvTrimDurBadge.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) tvTrimDurBadge.setFontFeatureSettings("tnum");
		tvTrimDurBadge.setPadding((int) (9 * d), (int) (3 * d), (int) (9 * d), (int) (3 * d));
		GradientDrawable tdBg = new GradientDrawable();
		tdBg.setColor(Color.parseColor("#38BDF8"));
		tdBg.setCornerRadius(100f);
		tvTrimDurBadge.setBackground(tdBg);
		trimHeaderRow.addView(tvTrimDurBadge);
		trimPanel.addView(trimHeaderRow);

		final LinearLayout trimThumbStrip = new LinearLayout(this);
		trimThumbStrip.setOrientation(LinearLayout.HORIZONTAL);
		trimThumbStrip.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (46 * d)));
		GradientDrawable stripBg = new GradientDrawable();
		stripBg.setColor(Color.parseColor("#0B0C10"));
		stripBg.setCornerRadius(10 * d);
		trimThumbStrip.setBackground(stripBg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) trimThumbStrip.setClipToOutline(true);
		trimPanel.addView(trimThumbStrip);

		final SeekBar sbTrimStart = new SeekBar(this);
		sbTrimStart.setMax(1000);
		sbTrimStart.setProgress(0);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			sbTrimStart.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#38BDF8")));
			sbTrimStart.setThumbTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
		}
		LinearLayout.LayoutParams sbsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		sbsLp.topMargin = (int) (8 * d);
		sbTrimStart.setLayoutParams(sbsLp);
		trimPanel.addView(sbTrimStart);

		final SeekBar sbTrimEnd = new SeekBar(this);
		sbTrimEnd.setMax(1000);
		sbTrimEnd.setProgress(1000);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			sbTrimEnd.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FE2C55")));
			sbTrimEnd.setThumbTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FE2C55")));
		}
		trimPanel.addView(sbTrimEnd);

		previewBottomWrap.addView(trimPanel);

		LinearLayout previewBottomBar = new LinearLayout(this);
		previewBottomBar.setOrientation(LinearLayout.HORIZONTAL);
		previewBottomBar.setGravity(Gravity.CENTER);
		previewBottomBar.setPadding((int) (16 * d), (int) (8 * d), (int) (16 * d), (int) (24 * d));

		final TextView btnPreviewNext = new TextView(this);
		btnPreviewNext.setText("Berikutnya");
		btnPreviewNext.setTextColor(Color.WHITE);
		btnPreviewNext.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		btnPreviewNext.setTypeface(null, Typeface.BOLD);
		btnPreviewNext.setGravity(Gravity.CENTER);
		btnPreviewNext.setPadding(0, (int) (13 * d), 0, (int) (13 * d));
		GradientDrawable nextBg = new GradientDrawable();
		nextBg.setColor(Color.parseColor("#FE2C55"));
		nextBg.setCornerRadius(100 * d);
		btnPreviewNext.setBackground(nextBg);
		previewBottomBar.addView(btnPreviewNext, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		previewBottomWrap.addView(previewBottomBar);
		stepPreview.addView(previewBottomWrap, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

		final long[] videoTotalDurMs = new long[]{0L};
		final long[] trimStartMs = new long[]{0L};
		final long[] trimEndMs = new long[]{0L};
		final int[] currentImagePage = new int[]{0};
		final RecyclerView[] imagePreviewRv = new RecyclerView[]{null};

		final Runnable updateMusicPillUi = new Runnable() {
			@Override public void run() {
				if (pendingUploadSoundUrl.isEmpty()) {
					btnPickPostMusic.setText("♪  Pilih Musik");
					btnClearMusic.setVisibility(View.GONE);
				} else {
					btnPickPostMusic.setText("♪  " + pendingUploadSoundTitle);
					btnClearMusic.setVisibility(View.VISIBLE);
				}
			}
		};

		// Compose (Step 3) UI
		LinearLayout composeTop = new LinearLayout(this);
		composeTop.setOrientation(LinearLayout.HORIZONTAL);
		composeTop.setGravity(Gravity.CENTER_VERTICAL);
		composeTop.setPadding((int) (14 * d), (int) (14 * d), (int) (16 * d), (int) (10 * d));

		ImageView ivComposeBack = new ImageView(this);
		ivComposeBack.setImageResource(R.drawable.ic_back_arrow);
		ivComposeBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivComposeBack.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
		composeTop.addView(ivComposeBack, new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d)));

		View composeSpacer = new View(this);
		composeTop.addView(composeSpacer, new LinearLayout.LayoutParams(0, 1, 1f));

		TextView tvPratinjauTop = new TextView(this);
		tvPratinjauTop.setText("Pratinjau");
		tvPratinjauTop.setTextColor(Color.WHITE);
		tvPratinjauTop.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tvPratinjauTop.setTypeface(null, Typeface.BOLD);
		composeTop.addView(tvPratinjauTop);
		stepCompose.addView(composeTop);

		LinearLayout composeRow = new LinearLayout(this);
		composeRow.setOrientation(LinearLayout.HORIZONTAL);
		composeRow.setPadding((int) (16 * d), (int) (8 * d), (int) (16 * d), (int) (12 * d));

		final EditText etCaption = new EditText(this);
		etCaption.setHint("Tambah deskripsi...");
		etCaption.setHintTextColor(Color.parseColor("#8E8E93"));
		etCaption.setTextColor(Color.WHITE);
		etCaption.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		etCaption.setGravity(Gravity.TOP | Gravity.START);
		etCaption.setMinLines(4);
		etCaption.setMaxLines(6);
		etCaption.setBackground(null);
		etCaption.setPadding(0, 0, (int) (12 * d), 0);
		composeRow.addView(etCaption, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		final ImageView ivComposeThumb = new ImageView(this);
		ivComposeThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
		GradientDrawable thumbBg = new GradientDrawable();
		thumbBg.setColor(Color.parseColor("#1C1C22"));
		thumbBg.setCornerRadius(10 * d);
		ivComposeThumb.setBackground(thumbBg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivComposeThumb.setClipToOutline(true);
		composeRow.addView(ivComposeThumb, new LinearLayout.LayoutParams((int) (92 * d), (int) (122 * d)));
		stepCompose.addView(composeRow);

		// # Tagar & @ Sebut chips
		LinearLayout chipRow = new LinearLayout(this);
		chipRow.setOrientation(LinearLayout.HORIZONTAL);
		chipRow.setPadding((int) (16 * d), (int) (4 * d), (int) (16 * d), (int) (14 * d));
		String[] chipLabels = new String[]{"# Tagar", "@ Sebut"};
		final String[] chipTokens = new String[]{"#", "@"};
		for (int i = 0; i < chipLabels.length; i++) {
			final String tok = chipTokens[i];
			TextView chip = new TextView(this);
			chip.setText(chipLabels[i]);
			chip.setTextColor(Color.WHITE);
			chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			chip.setPadding((int) (12 * d), (int) (7 * d), (int) (12 * d), (int) (7 * d));
			GradientDrawable cBg = new GradientDrawable();
			cBg.setColor(Color.parseColor("#1F1F24"));
			cBg.setCornerRadius(8 * d);
			chip.setBackground(cBg);
			LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			if (i > 0) cLp.leftMargin = (int) (10 * d);
			chip.setLayoutParams(cLp);
			chip.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					String cur = etCaption.getText() != null ? etCaption.getText().toString() : "";
					String next = cur.isEmpty() || cur.endsWith(" ") || cur.endsWith("\n") ? (cur + tok) : (cur + " " + tok);
					etCaption.setText(next);
					etCaption.setSelection(next.length());
					etCaption.requestFocus();
				}
			});
			chipRow.addView(chip);
		}
		stepCompose.addView(chipRow);

		// Autocomplete bar untuk #tagar dan @tag
		final HorizontalScrollView suggestScroll = new HorizontalScrollView(this);
		suggestScroll.setHorizontalScrollBarEnabled(false);
		suggestScroll.setVisibility(View.GONE);
		suggestScroll.setPadding((int) (16 * d), 0, (int) (16 * d), (int) (10 * d));
		final LinearLayout suggestRow = new LinearLayout(this);
		suggestRow.setOrientation(LinearLayout.HORIZONTAL);
		suggestScroll.addView(suggestRow);
		stepCompose.addView(suggestScroll);

		final ArrayList<String[]> cachedMentionUsers = new ArrayList<>();
		final boolean[] mentionUsersLoaded = new boolean[]{false};
		final Runnable loadMentionUsers = new Runnable() {
			@Override public void run() {
				if (mentionUsersLoaded[0]) return;
				mentionUsersLoaded[0] = true;
				if (!sMentionUsersCache.isEmpty() && (System.currentTimeMillis() - sMentionUsersCachedAtMs) < FIREBASE_LIST_CACHE_TTL_MS) {
					cachedMentionUsers.clear();
					cachedMentionUsers.addAll(sMentionUsersCache);
					return;
				}
				FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users")
					.orderByChild("exp")
					.limitToLast(40)
					.addListenerForSingleValueEvent(new ValueEventListener() {
						@Override public void onDataChange(@NonNull DataSnapshot snapshot) {
							cachedMentionUsers.clear();
							for (DataSnapshot ch : snapshot.getChildren()) {
								Object uObj = ch.child("username").getValue();
								Object nObj = ch.child("name").getValue();
								String uname = uObj != null ? uObj.toString().trim().replaceFirst("^@", "") : "";
								String dname = nObj != null ? nObj.toString().trim() : uname;
								if (!uname.isEmpty()) cachedMentionUsers.add(new String[]{uname, dname});
							}
							sMentionUsersCache.clear();
							sMentionUsersCache.addAll(cachedMentionUsers);
							sMentionUsersCachedAtMs = System.currentTimeMillis();
						}
						@Override public void onCancelled(@NonNull DatabaseError error) {}
					});
			}
		};
		loadMentionUsers.run();

		final java.util.LinkedHashSet<String> baseHashtags = new java.util.LinkedHashSet<>(
			java.util.Arrays.asList("donghua", "fliix", "anime", "fyp", "rekomendasi", "edit", "amv", "dongflix")
		);
		for (HashMap<String, Object> fp : feedPostsList) {
			String capStr = stripSoundTag(safeStr(fp, "caption", ""));
			java.util.regex.Matcher hm = java.util.regex.Pattern.compile("#([A-Za-z0-9_]+)").matcher(capStr);
			while (hm.find()) {
				String ht = hm.group(1);
				if (ht != null && !ht.isEmpty()) baseHashtags.add(ht.toLowerCase(Locale.US));
			}
		}

		etCaption.addTextChangedListener(new android.text.TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
			@Override public void afterTextChanged(android.text.Editable s) {
				String full = s != null ? s.toString() : "";
				int cursor = Math.max(0, Math.min(etCaption.getSelectionStart(), full.length()));
				String beforeCursor = full.substring(0, cursor);
				int lastSpace = Math.max(beforeCursor.lastIndexOf(' '), beforeCursor.lastIndexOf('\n'));
				final int tokenStart = lastSpace + 1;
				String token = beforeCursor.substring(tokenStart);
				suggestRow.removeAllViews();

				if (token.startsWith("@")) {
					String q = token.substring(1).toLowerCase(Locale.US);
					int added = 0;
					for (String[] u : cachedMentionUsers) {
						if (q.isEmpty() || u[0].toLowerCase(Locale.US).contains(q) || u[1].toLowerCase(Locale.US).contains(q)) {
							final String insertTok = "@" + u[0] + " ";
							TextView tvS = new TextView(MainActivity.this);
							tvS.setText("@" + u[0] + (u[1].isEmpty() ? "" : " • " + u[1]));
							tvS.setTextColor(Color.parseColor("#F472B6"));
							tvS.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
							tvS.setPadding((int) (11 * d), (int) (6 * d), (int) (11 * d), (int) (6 * d));
							GradientDrawable sBg = new GradientDrawable();
							sBg.setColor(Color.parseColor("#1D192B"));
							sBg.setCornerRadius(100 * d);
							sBg.setStroke(1, Color.parseColor("#44F472B6"));
							tvS.setBackground(sBg);
							LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
							sLp.rightMargin = (int) (8 * d);
							tvS.setLayoutParams(sLp);
							tvS.setOnClickListener(new View.OnClickListener() {
								@Override public void onClick(View v) {
									String cur = etCaption.getText() != null ? etCaption.getText().toString() : "";
									int curEnd = Math.max(tokenStart, Math.min(etCaption.getSelectionStart(), cur.length()));
									String res = cur.substring(0, tokenStart) + insertTok + cur.substring(curEnd);
									etCaption.setText(res);
									etCaption.setSelection(Math.min(res.length(), tokenStart + insertTok.length()));
									suggestScroll.setVisibility(View.GONE);
								}
							});
							suggestRow.addView(tvS);
							added++;
							if (added >= 12) break;
						}
					}
					suggestScroll.setVisibility(added > 0 ? View.VISIBLE : View.GONE);
				} else if (token.startsWith("#")) {
					String q = token.substring(1).toLowerCase(Locale.US);
					java.util.LinkedHashSet<String> matches = new java.util.LinkedHashSet<>();
					if (!q.isEmpty()) matches.add(q);
					for (String ht : baseHashtags) {
						if (q.isEmpty() || ht.contains(q)) matches.add(ht);
					}
					int added = 0;
					for (String ht : matches) {
						final String insertTok = "#" + ht + " ";
						TextView tvS = new TextView(MainActivity.this);
						tvS.setText("#" + ht);
						tvS.setTextColor(Color.parseColor("#38BDF8"));
						tvS.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
						tvS.setPadding((int) (11 * d), (int) (6 * d), (int) (11 * d), (int) (6 * d));
						GradientDrawable sBg = new GradientDrawable();
						sBg.setColor(Color.parseColor("#132033"));
						sBg.setCornerRadius(100 * d);
						sBg.setStroke(1, Color.parseColor("#4438BDF8"));
						tvS.setBackground(sBg);
						LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
						sLp.rightMargin = (int) (8 * d);
						tvS.setLayoutParams(sLp);
						tvS.setOnClickListener(new View.OnClickListener() {
							@Override public void onClick(View v) {
								String cur = etCaption.getText() != null ? etCaption.getText().toString() : "";
								int curEnd = Math.max(tokenStart, Math.min(etCaption.getSelectionStart(), cur.length()));
								String res = cur.substring(0, tokenStart) + insertTok + cur.substring(curEnd);
								etCaption.setText(res);
								etCaption.setSelection(Math.min(res.length(), tokenStart + insertTok.length()));
								suggestScroll.setVisibility(View.GONE);
							}
						});
						suggestRow.addView(tvS);
						added++;
						if (added >= 12) break;
					}
					suggestScroll.setVisibility(added > 0 ? View.VISIBLE : View.GONE);
				} else {
					suggestScroll.setVisibility(View.GONE);
				}
			}
		});

		View div1 = new View(this);
		div1.setBackgroundColor(Color.parseColor("#1E1E24"));
		stepCompose.addView(div1, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (1 * d)));

		LinearLayout infoCol = new LinearLayout(this);
		infoCol.setOrientation(LinearLayout.VERTICAL);
		infoCol.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (14 * d));
		infoCol.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

		TextView tvVisRow = new TextView(this);
		tvVisRow.setText("Semua orang dapat melihat posting ini");
		tvVisRow.setTextColor(Color.WHITE);
		tvVisRow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvVisRow.setPadding(0, (int) (10 * d), 0, (int) (14 * d));
		infoCol.addView(tvVisRow);

		TextView tvQualTitle = new TextView(this);
		tvQualTitle.setText("Kualitas unggahan");
		tvQualTitle.setTextColor(Color.WHITE);
		tvQualTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		tvQualTitle.setPadding(0, (int) (8 * d), 0, (int) (2 * d));
		infoCol.addView(tvQualTitle);

		TextView tvQualSub = new TextView(this);
		tvQualSub.setText("Otomatis jernih (video maksimal 8 MB, maks 3 menit)");
		tvQualSub.setTextColor(Color.parseColor("#8E8E93"));
		tvQualSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		infoCol.addView(tvQualSub);
		stepCompose.addView(infoCol);

		LinearLayout composeBottom = new LinearLayout(this);
		composeBottom.setOrientation(LinearLayout.HORIZONTAL);
		composeBottom.setPadding((int) (16 * d), (int) (10 * d), (int) (16 * d), (int) (22 * d));

		TextView btnCancelCompose = new TextView(this);
		btnCancelCompose.setText("Batal");
		btnCancelCompose.setTextColor(Color.WHITE);
		btnCancelCompose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		btnCancelCompose.setGravity(Gravity.CENTER);
		btnCancelCompose.setPadding(0, (int) (13 * d), 0, (int) (13 * d));
		GradientDrawable cancelBg = new GradientDrawable();
		cancelBg.setColor(Color.parseColor("#1F1F24"));
		cancelBg.setCornerRadius(100 * d);
		btnCancelCompose.setBackground(cancelBg);
		LinearLayout.LayoutParams cbBtnLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		cbBtnLp.rightMargin = (int) (10 * d);
		composeBottom.addView(btnCancelCompose, cbBtnLp);

		final TextView btnSubmit = new TextView(this);
		btnSubmit.setText("Posting");
		btnSubmit.setTextColor(Color.WHITE);
		btnSubmit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		btnSubmit.setTypeface(null, Typeface.BOLD);
		btnSubmit.setGravity(Gravity.CENTER);
		btnSubmit.setPadding(0, (int) (13 * d), 0, (int) (13 * d));
		GradientDrawable postBg = new GradientDrawable();
		postBg.setColor(Color.parseColor("#FE2C55"));
		postBg.setCornerRadius(100 * d);
		btnSubmit.setBackground(postBg);
		composeBottom.addView(btnSubmit, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		stepCompose.addView(composeBottom);

		final Runnable startOrRestartPreviewSound = new Runnable() {
			@Override public void run() {
				if (previewSoundPlayer[0] != null) {
					try { previewSoundPlayer[0].setPlayWhenReady(false); previewSoundPlayer[0].stop(); previewSoundPlayer[0].release(); } catch (Exception ignored) {}
					previewSoundPlayer[0] = null;
				}
				updateMusicPillUi.run();
				if (pendingUploadSoundUrl.isEmpty()) {
					if (previewPlayer[0] != null) {
						try { previewPlayer[0].setVolume(1f); } catch (Exception ignored) {}
					}
					return;
				}
				if (previewPlayer[0] != null) {
					try { previewPlayer[0].setVolume(0f); } catch (Exception ignored) {}
				}
				com.google.android.exoplayer2.ExoPlayer sep = new com.google.android.exoplayer2.ExoPlayer.Builder(MainActivity.this)
					.setMediaSourceFactory(FeedVideoCache.getMediaSourceFactory(MainActivity.this))
					.build();
				sep.setRepeatMode(com.google.android.exoplayer2.Player.REPEAT_MODE_ONE);
				sep.setMediaItem(com.google.android.exoplayer2.MediaItem.fromUri(pendingUploadSoundUrl));
				sep.prepare();
				sep.play();
				previewSoundPlayer[0] = sep;
			}
		};

		final Runnable openStep2Preview = new Runnable() {
			@Override public void run() {
				stepGallery.setVisibility(View.GONE);
				stepCompose.setVisibility(View.GONE);
				stepPreview.setVisibility(View.VISIBLE);
				previewMediaHolder.removeAllViews();
				overlayStage.removeAllViews();
				trimPanel.setVisibility(View.GONE);
				releasePreviewPlayer.run();

				boolean isVideoMode = "video".equals(pendingPostMediaType) && pendingPostMediaUri != null;
				boolean isImageMode = "image".equals(pendingPostMediaType) && !pendingPostImageUris.isEmpty();
				btnToolCrop.setVisibility(isImageMode ? View.VISIBLE : View.GONE);
				btnToolTrim.setVisibility(isVideoMode ? View.VISIBLE : View.GONE);

				if (isVideoMode) {
					long dur = MediaEditHelper.getVideoDurationMs(MainActivity.this, pendingPostMediaUri);
					videoTotalDurMs[0] = dur;
					trimStartMs[0] = 0L;
					trimEndMs[0] = dur;
					sbTrimStart.setProgress(0);
					sbTrimEnd.setProgress(1000);
					tvTrimInfo.setText("Potong: 00:00 - " + formatTrimTime(dur));
					tvTrimDurBadge.setText(Math.max(1L, dur / 1000L) + " dtk");
					trimThumbStrip.removeAllViews();
					MediaEditHelper.extractVideoThumbnails(MainActivity.this, pendingPostMediaUri, 7, new MediaEditHelper.ThumbnailsCallback() {
						@Override public void onThumbnailsReady(ArrayList<Bitmap> frames) {
							if (isFinishing() || isDestroyed() || frames == null) return;
							trimThumbStrip.removeAllViews();
							for (Bitmap bmp : frames) {
								ImageView ivF = new ImageView(MainActivity.this);
								ivF.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
								ivF.setScaleType(ImageView.ScaleType.CENTER_CROP);
								ivF.setImageBitmap(bmp);
								trimThumbStrip.addView(ivF);
							}
						}
					});

					com.google.android.exoplayer2.ExoPlayer ep = new com.google.android.exoplayer2.ExoPlayer.Builder(MainActivity.this).build();
					ep.setRepeatMode(com.google.android.exoplayer2.Player.REPEAT_MODE_ONE);
					if (!pendingUploadSoundUrl.isEmpty()) {
						ep.setVolume(0f);
					}
					ep.setMediaItem(com.google.android.exoplayer2.MediaItem.fromUri(pendingPostMediaUri));
					ep.prepare();
					ep.play();
					previewPlayer[0] = ep;

					final com.google.android.exoplayer2.ui.AspectRatioFrameLayout af =
						new com.google.android.exoplayer2.ui.AspectRatioFrameLayout(MainActivity.this);
					af.setResizeMode(com.google.android.exoplayer2.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT);
					android.view.TextureView tv = new android.view.TextureView(MainActivity.this);
					af.addView(tv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
					ep.setVideoTextureView(tv);
					ep.addListener(new com.google.android.exoplayer2.Player.Listener() {
						@Override public void onVideoSizeChanged(com.google.android.exoplayer2.video.VideoSize vs) {
							if (vs.width > 0 && vs.height > 0) af.setAspectRatio((float) vs.width / (float) vs.height);
						}
					});
					af.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							if (previewPlayer[0] != null) {
								if (previewPlayer[0].isPlaying()) previewPlayer[0].pause();
								else previewPlayer[0].play();
							}
						}
					});
					previewMediaHolder.addView(af, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
				} else if (isImageMode) {
					currentImagePage[0] = 0;
					final RecyclerView rv = new RecyclerView(MainActivity.this);
					rv.setLayoutManager(new LinearLayoutManager(MainActivity.this, LinearLayoutManager.HORIZONTAL, false));
					final PagerSnapHelper snap = new PagerSnapHelper();
					snap.attachToRecyclerView(rv);
					rv.addOnScrollListener(new RecyclerView.OnScrollListener() {
						@Override public void onScrollStateChanged(@NonNull RecyclerView r, int newState) {
							if (newState == RecyclerView.SCROLL_STATE_IDLE) {
								View sv = snap.findSnapView(r.getLayoutManager());
								if (sv != null && r.getLayoutManager() != null) {
									currentImagePage[0] = r.getLayoutManager().getPosition(sv);
								}
							}
						}
					});
					rv.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
						@NonNull @Override
						public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
							ImageView iv = new ImageView(parent.getContext());
							iv.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
							iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
							return new RecyclerView.ViewHolder(iv) {};
						}
						@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int p) {
							Glide.with(MainActivity.this).load(pendingPostImageUris.get(p)).into((ImageView) h.itemView);
						}
						@Override public int getItemCount() { return pendingPostImageUris.size(); }
					});
					imagePreviewRv[0] = rv;
					previewMediaHolder.addView(rv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
				}
				startOrRestartPreviewSound.run();
			}
		};

		SeekBar.OnSeekBarChangeListener trimSeekListener = new SeekBar.OnSeekBarChangeListener() {
			@Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
				if (!fromUser || videoTotalDurMs[0] <= 0) return;
				long sMs = (long) (sbTrimStart.getProgress() / 1000.0 * videoTotalDurMs[0]);
				long eMs = (long) (sbTrimEnd.getProgress() / 1000.0 * videoTotalDurMs[0]);
				if (eMs < sMs + 1000L) {
					if (seekBar == sbTrimStart) {
						sMs = Math.max(0L, eMs - 1000L);
						sbTrimStart.setProgress((int) (sMs * 1000L / videoTotalDurMs[0]));
					} else {
						eMs = Math.min(videoTotalDurMs[0], sMs + 1000L);
						sbTrimEnd.setProgress((int) (eMs * 1000L / videoTotalDurMs[0]));
					}
				}
				trimStartMs[0] = sMs;
				trimEndMs[0] = eMs;
				tvTrimInfo.setText("Potong: " + formatTrimTime(sMs) + " - " + formatTrimTime(eMs));
				tvTrimDurBadge.setText(Math.max(1L, (eMs - sMs) / 1000L) + " dtk");
				if (previewPlayer[0] != null) {
					try { previewPlayer[0].seekTo(sMs); } catch (Exception ignored) {}
				}
			}
			@Override public void onStartTrackingTouch(SeekBar seekBar) {}
			@Override public void onStopTrackingTouch(SeekBar seekBar) {}
		};
		sbTrimStart.setOnSeekBarChangeListener(trimSeekListener);
		sbTrimEnd.setOnSeekBarChangeListener(trimSeekListener);

		btnToolTrim.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (videoTotalDurMs[0] <= 0L && pendingPostMediaUri != null) {
					videoTotalDurMs[0] = MediaEditHelper.getVideoDurationMs(MainActivity.this, pendingPostMediaUri);
					trimEndMs[0] = videoTotalDurMs[0];
					tvTrimInfo.setText("Potong Durasi: 00:00 - " + formatTrimTime(videoTotalDurMs[0]));
				}
				trimPanel.setVisibility(trimPanel.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
			}
		});

		btnToolText.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				showAddOverlayTextDialog(overlayStage, null);
			}
		});

		btnToolSticker.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				showAddOverlayStickerSheet(overlayStage);
			}
		});

		btnToolCrop.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (pendingPostImageUris.isEmpty()) return;
				final int idx = Math.max(0, Math.min(currentImagePage[0], pendingPostImageUris.size() - 1));
				final String[] ratioNames = new String[]{"1:1 (Persegi)", "4:5 (Portrait)", "9:16 (Penuh)", "16:9 (Landscape)"};
				final float[] ratioVals = new float[]{1f, 0.8f, 9f / 16f, 16f / 9f};
				new android.app.AlertDialog.Builder(MainActivity.this)
					.setTitle("Crop Foto")
					.setItems(ratioNames, new android.content.DialogInterface.OnClickListener() {
						@Override public void onClick(android.content.DialogInterface dialog, int which) {
							Uri cropped = MediaEditHelper.cropImageToAspect(MainActivity.this, pendingPostImageUris.get(idx), ratioVals[which]);
							pendingPostImageUris.set(idx, cropped);
							if (imagePreviewRv[0] != null && imagePreviewRv[0].getAdapter() != null) {
								imagePreviewRv[0].getAdapter().notifyItemChanged(idx);
							}
							DongflixToast.show(MainActivity.this, "Foto berhasil di-crop");
						}
					}).show();
			}
		});

		btnClearMusic.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				pendingUploadSoundUrl = "";
				pendingUploadSoundTitle = "";
				pendingUploadSoundAvatar = "";
				startOrRestartPreviewSound.run();
			}
		});

		ivPreviewBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				releasePreviewPlayer.run();
				overlayStage.removeAllViews();
				pendingUploadSoundUrl = "";
				pendingUploadSoundTitle = "";
				pendingUploadSoundAvatar = "";
				updateMusicPillUi.run();
				stepPreview.setVisibility(View.GONE);
				stepGallery.setVisibility(View.VISIBLE);
			}
		});
		btnPickPostMusic.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (previewSoundPlayer[0] != null) {
					try { previewSoundPlayer[0].pause(); } catch (Exception ignored) {}
				}
				if (previewPlayer[0] != null) {
					try { previewPlayer[0].pause(); } catch (Exception ignored) {}
				}
				final com.google.android.material.bottomsheet.BottomSheetDialog mdlg = new com.google.android.material.bottomsheet.BottomSheetDialog(MainActivity.this);
				mdlg.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
					@Override public void onShow(android.content.DialogInterface dialog) {
						View s = mdlg.findViewById(com.google.android.material.R.id.design_bottom_sheet);
						if (s != null) s.setBackgroundColor(Color.TRANSPARENT);
					}
				});
				LinearLayout mRoot = new LinearLayout(MainActivity.this);
				mRoot.setOrientation(LinearLayout.VERTICAL);
				mRoot.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (20 * d));
				GradientDrawable mBg = new GradientDrawable();
				mBg.setColor(Color.parseColor("#111622"));
				mBg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
				mRoot.setBackground(mBg);

				LinearLayout mHeadRow = new LinearLayout(MainActivity.this);
				mHeadRow.setOrientation(LinearLayout.HORIZONTAL);
				mHeadRow.setGravity(Gravity.CENTER_VERTICAL);
				mHeadRow.setPadding(0, 0, 0, (int) (10 * d));

				TextView mTitle = new TextView(MainActivity.this);
				mTitle.setText("Pilih Musik dari Video Fliix");
				mTitle.setTextColor(Color.WHITE);
				mTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
				mTitle.setTypeface(null, Typeface.BOLD);
				mTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
				mHeadRow.addView(mTitle);

				if (!pendingUploadSoundUrl.isEmpty()) {
					TextView tvNoMusic = new TextView(MainActivity.this);
					tvNoMusic.setText("Hapus Musik");
					tvNoMusic.setTextColor(Color.parseColor("#F87171"));
					tvNoMusic.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
					tvNoMusic.setTypeface(null, Typeface.BOLD);
					tvNoMusic.setPadding((int) (8 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
					tvNoMusic.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v2) {
							pendingUploadSoundUrl = "";
							pendingUploadSoundTitle = "";
							pendingUploadSoundAvatar = "";
							mdlg.dismiss();
							startOrRestartPreviewSound.run();
						}
					});
					mHeadRow.addView(tvNoMusic);
				}
				mRoot.addView(mHeadRow);

				final ArrayList<String[]> sounds = new ArrayList<>();
				final java.util.HashSet<String> seenSoundUrls = new java.util.HashSet<>();
				for (HashMap<String, Object> p : feedPostsList) {
					if (!"video".equals(safeStr(p, "media_type", ""))) continue;
					String mu = safeStr(p, "media_url", "");
					String an = safeStr(p, "author_name", "Pengguna");
					String aa = safeStr(p, "author_avatar", "");
					String[] ps = parsePostSound(safeStr(p, "caption", ""));
					String st = (ps != null && !ps[1].isEmpty()) ? ps[1] : ("Suara asli - " + an);
					String actualUrl = (ps != null && !ps[0].isEmpty()) ? ps[0] : mu;
					if (!actualUrl.isEmpty() && seenSoundUrls.add(actualUrl)) {
						sounds.add(new String[]{actualUrl, st, aa});
					}
				}

				if (sounds.isEmpty()) {
					TextView tvEmptyM = new TextView(MainActivity.this);
					tvEmptyM.setText("Belum ada musik Fliix yang tersedia.");
					tvEmptyM.setTextColor(Color.parseColor("#94A3B8"));
					tvEmptyM.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
					tvEmptyM.setPadding(0, (int) (18 * d), 0, (int) (18 * d));
					mRoot.addView(tvEmptyM);
				} else {
					final int[] playingIdx = new int[]{-1};
					final RecyclerView mRv = new RecyclerView(MainActivity.this);
					mRv.setLayoutManager(new LinearLayoutManager(MainActivity.this));
					mRv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (300 * d)));
					mRv.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
						@NonNull @Override
						public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
							LinearLayout row = new LinearLayout(parent.getContext());
							row.setOrientation(LinearLayout.HORIZONTAL);
							row.setGravity(Gravity.CENTER_VERTICAL);
							row.setPadding(0, (int) (9 * d), 0, (int) (9 * d));
							ImageView iv = new ImageView(parent.getContext());
							iv.setId(android.R.id.icon);
							LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) (42 * d), (int) (42 * d));
							lp.rightMargin = (int) (12 * d);
							iv.setLayoutParams(lp);
							iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
							row.addView(iv);
							TextView tv = new TextView(parent.getContext());
							tv.setId(android.R.id.text1);
							tv.setTextColor(Color.WHITE);
							tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
							tv.setMaxLines(1);
							tv.setEllipsize(TextUtils.TruncateAt.END);
							tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
							row.addView(tv);
							TextView btnPrev = new TextView(parent.getContext());
							btnPrev.setId(android.R.id.button1);
							btnPrev.setText("▶");
							btnPrev.setTextColor(Color.parseColor("#38BDF8"));
							btnPrev.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
							btnPrev.setPadding((int) (12 * d), (int) (6 * d), (int) (10 * d), (int) (6 * d));
							row.addView(btnPrev);
							return new RecyclerView.ViewHolder(row) {};
						}
						@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, final int pos) {
							final String[] s = sounds.get(pos);
							ImageView iv = h.itemView.findViewById(android.R.id.icon);
							TextView tv = h.itemView.findViewById(android.R.id.text1);
							TextView btnPrev = h.itemView.findViewById(android.R.id.button1);
							boolean isSel = s[0].equals(pendingUploadSoundUrl);
							tv.setText((isSel ? "✓  " : "♪  ") + s[1]);
							tv.setTextColor(isSel ? Color.parseColor("#38BDF8") : Color.WHITE);
							btnPrev.setText(playingIdx[0] == pos ? "⏸" : "▶");
							if (!s[2].isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(MainActivity.this, s[2], iv, R.drawable.ic_profile);
							else iv.setImageResource(R.drawable.ic_profile);

							btnPrev.setOnClickListener(new View.OnClickListener() {
								@Override public void onClick(View v2) {
									if (musicSheetPlayer[0] != null) {
										try { musicSheetPlayer[0].setPlayWhenReady(false); musicSheetPlayer[0].stop(); musicSheetPlayer[0].release(); } catch (Exception ignored) {}
										musicSheetPlayer[0] = null;
									}
									if (playingIdx[0] == pos) {
										playingIdx[0] = -1;
										if (mRv.getAdapter() != null) mRv.getAdapter().notifyDataSetChanged();
										return;
									}
									playingIdx[0] = pos;
									com.google.android.exoplayer2.ExoPlayer mp = new com.google.android.exoplayer2.ExoPlayer.Builder(MainActivity.this)
										.setMediaSourceFactory(FeedVideoCache.getMediaSourceFactory(MainActivity.this))
										.build();
									mp.setRepeatMode(com.google.android.exoplayer2.Player.REPEAT_MODE_ONE);
									mp.setMediaItem(com.google.android.exoplayer2.MediaItem.fromUri(s[0]));
									mp.prepare();
									mp.play();
									musicSheetPlayer[0] = mp;
									if (mRv.getAdapter() != null) mRv.getAdapter().notifyDataSetChanged();
								}
							});

							h.itemView.setOnClickListener(new View.OnClickListener() {
								@Override public void onClick(View v2) {
									pendingUploadSoundUrl = s[0];
									pendingUploadSoundTitle = s[1];
									pendingUploadSoundAvatar = s[2];
									mdlg.dismiss();
									startOrRestartPreviewSound.run();
								}
							});
						}
						@Override public int getItemCount() { return sounds.size(); }
					});
					mRoot.addView(mRv);
				}

				mdlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
					@Override public void onDismiss(android.content.DialogInterface dialog) {
						if (musicSheetPlayer[0] != null) {
							try { musicSheetPlayer[0].setPlayWhenReady(false); musicSheetPlayer[0].stop(); musicSheetPlayer[0].release(); } catch (Exception ignored) {}
							musicSheetPlayer[0] = null;
						}
						if (stepPreview.getVisibility() == View.VISIBLE) {
							if (previewPlayer[0] != null) {
								try { previewPlayer[0].play(); } catch (Exception ignored) {}
							}
							if (previewSoundPlayer[0] != null && !pendingUploadSoundUrl.isEmpty()) {
								try { previewSoundPlayer[0].play(); } catch (Exception ignored) {}
							}
						}
					}
				});
				mdlg.setContentView(mRoot);
				mdlg.show();
			}
		});
		final String[] cachedVideoOverlayTag = new String[]{""};
		btnPreviewNext.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if ("video".equals(pendingPostMediaType)) {
					cachedVideoOverlayTag[0] = encodeOverlaysTag(overlayStage);
				}
				if (previewPlayer[0] != null) {
					try { previewPlayer[0].setPlayWhenReady(false); previewPlayer[0].pause(); } catch (Exception ignored) {}
				}
				if (previewSoundPlayer[0] != null) {
					try { previewSoundPlayer[0].setPlayWhenReady(false); previewSoundPlayer[0].pause(); } catch (Exception ignored) {}
				}
				final Runnable goToCompose = new Runnable() {
					@Override public void run() {
						stepPreview.setVisibility(View.GONE);
						stepCompose.setVisibility(View.VISIBLE);
						Uri thumbUri = pendingPostMediaUri != null ? pendingPostMediaUri
							: (!pendingPostImageUris.isEmpty() ? pendingPostImageUris.get(0) : null);
						if (thumbUri != null) {
							Glide.with(MainActivity.this).load(thumbUri).centerCrop().into(ivComposeThumb);
						}
					}
				};
				final boolean needsTrim = "video".equals(pendingPostMediaType) && pendingPostMediaUri != null
					&& videoTotalDurMs[0] > 0
					&& (trimStartMs[0] > 250L || trimEndMs[0] < videoTotalDurMs[0] - 400L);
				final boolean needsBakeVideo = "video".equals(pendingPostMediaType) && pendingPostMediaUri != null
					&& overlayStage.getChildCount() > 0;
				final Runnable maybeBakeVideoThenGo = new Runnable() {
					@Override public void run() {
						if (!needsBakeVideo) {
							btnPreviewNext.setEnabled(true);
							btnPreviewNext.setText("Berikutnya");
							goToCompose.run();
							return;
						}
						btnPreviewNext.setEnabled(false);
						btnPreviewNext.setText("Memproses...");
						MediaEditHelper.burnOverlaysIntoVideo(MainActivity.this, pendingPostMediaUri, overlayStage, new MediaEditHelper.TrimCallback() {
							@Override public void onSuccess(Uri burnedUri) {
								btnPreviewNext.setEnabled(true);
								btnPreviewNext.setText("Berikutnya");
								pendingPostMediaUri = burnedUri;
								cachedVideoOverlayTag[0] = "";
								goToCompose.run();
							}
							@Override public void onError(String message) {
								btnPreviewNext.setEnabled(true);
								btnPreviewNext.setText("Berikutnya");
								goToCompose.run();
							}
						});
					}
				};
				if (needsTrim) {
					btnPreviewNext.setEnabled(false);
					btnPreviewNext.setText("Memotong...");
					MediaEditHelper.trimVideo(MainActivity.this, pendingPostMediaUri, trimStartMs[0], trimEndMs[0], new MediaEditHelper.TrimCallback() {
						@Override public void onSuccess(Uri trimmedUri) {
							pendingPostMediaUri = trimmedUri;
							maybeBakeVideoThenGo.run();
						}
						@Override public void onError(String message) {
							maybeBakeVideoThenGo.run();
						}
					});
				} else if (needsBakeVideo) {
					maybeBakeVideoThenGo.run();
				} else if ("image".equals(pendingPostMediaType) && !pendingPostImageUris.isEmpty() && overlayStage.getChildCount() > 0) {
					int idx = Math.max(0, Math.min(currentImagePage[0], pendingPostImageUris.size() - 1));
					Uri edited = MediaEditHelper.compositeOverlaysOnImage(MainActivity.this, pendingPostImageUris.get(idx), overlayStage);
					pendingPostImageUris.set(idx, edited);
					goToCompose.run();
				} else {
					goToCompose.run();
				}
			}
		});
		ivComposeBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				stepCompose.setVisibility(View.GONE);
				stepPreview.setVisibility(View.VISIBLE);
				if (previewPlayer[0] != null) {
					try { previewPlayer[0].play(); } catch (Exception ignored) {}
				}
				if (previewSoundPlayer[0] != null && !pendingUploadSoundUrl.isEmpty()) {
					try { previewSoundPlayer[0].play(); } catch (Exception ignored) {}
				}
			}
		});
		tvPratinjauTop.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				ivComposeBack.performClick();
			}
		});
		btnCancelCompose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { dlg.dismiss(); }
		});

		// =========================================================================
		// BUILD STEP 1 (GALLERY PICKER: Semua | Video | Foto + Pilih multi foto)
		// =========================================================================
		LinearLayout galTop = new LinearLayout(this);
		galTop.setOrientation(LinearLayout.HORIZONTAL);
		galTop.setGravity(Gravity.CENTER_VERTICAL);
		galTop.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (8 * d));

		TextView tvGalClose = new TextView(this);
		tvGalClose.setText("✕");
		tvGalClose.setTextColor(Color.WHITE);
		tvGalClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		tvGalClose.setPadding((int) (4 * d), (int) (4 * d), (int) (12 * d), (int) (4 * d));
		tvGalClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { dlg.dismiss(); }
		});
		galTop.addView(tvGalClose);

		TextView tvGalTitle = new TextView(this);
		tvGalTitle.setText("Terbaru ▾");
		tvGalTitle.setTextColor(Color.WHITE);
		tvGalTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvGalTitle.setTypeface(null, Typeface.BOLD);
		tvGalTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		galTop.addView(tvGalTitle);

		final boolean[] multiSelectMode = new boolean[]{false};
		final ArrayList<Uri> multiSelectedUris = new ArrayList<>();
		final TextView btnMultiToggle = new TextView(this);
		btnMultiToggle.setText("○ Pilih");
		btnMultiToggle.setTextColor(Color.WHITE);
		btnMultiToggle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		btnMultiToggle.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
		GradientDrawable mtBg = new GradientDrawable();
		mtBg.setColor(Color.parseColor("#1F1F24"));
		mtBg.setCornerRadius(100 * d);
		btnMultiToggle.setBackground(mtBg);
		galTop.addView(btnMultiToggle);
		stepGallery.addView(galTop);

		// Tabs: Semua | Video | Foto
		final String[] galFilter = new String[]{"all"};
		final LinearLayout galTabs = new LinearLayout(this);
		galTabs.setOrientation(LinearLayout.HORIZONTAL);
		final String[] fKeys = new String[]{"all", "video", "image"};
		final String[] fTitles = new String[]{"Semua", "Video", "Foto"};
		stepGallery.addView(galTabs, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

		final RecyclerView rvGallery = new RecyclerView(this);
		rvGallery.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(this, 3));
		rvGallery.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
		stepGallery.addView(rvGallery);

		final LinearLayout multiBottomBar = new LinearLayout(this);
		multiBottomBar.setOrientation(LinearLayout.HORIZONTAL);
		multiBottomBar.setGravity(Gravity.CENTER_VERTICAL);
		multiBottomBar.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (18 * d));
		multiBottomBar.setBackgroundColor(Color.parseColor("#121318"));
		multiBottomBar.setVisibility(View.GONE);

		TextView btnSysPick = new TextView(this);
		btnSysPick.setText("File Lain");
		btnSysPick.setTextColor(Color.parseColor("#CBD5E1"));
		btnSysPick.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		btnSysPick.setPadding((int) (12 * d), (int) (9 * d), (int) (12 * d), (int) (9 * d));
		multiBottomBar.addView(btnSysPick);

		View mbSpacer = new View(this);
		multiBottomBar.addView(mbSpacer, new LinearLayout.LayoutParams(0, 1, 1f));

		final TextView btnMultiNext = new TextView(this);
		btnMultiNext.setText("Berikutnya (0/5)");
		btnMultiNext.setTextColor(Color.WHITE);
		btnMultiNext.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnMultiNext.setTypeface(null, Typeface.BOLD);
		btnMultiNext.setPadding((int) (18 * d), (int) (10 * d), (int) (18 * d), (int) (10 * d));
		GradientDrawable mnBg = new GradientDrawable();
		mnBg.setColor(Color.parseColor("#FE2C55"));
		mnBg.setCornerRadius(100 * d);
		btnMultiNext.setBackground(mnBg);
		multiBottomBar.addView(btnMultiNext);
		stepGallery.addView(multiBottomBar);

		final ArrayList<HashMap<String, Object>> allMediaItems = new ArrayList<>();
		final ArrayList<HashMap<String, Object>> shownMediaItems = new ArrayList<>();

		final Runnable refreshGalleryGrid = new Runnable() {
			@Override public void run() {
				shownMediaItems.clear();
				for (HashMap<String, Object> it : allMediaItems) {
					String t = safeStr(it, "type", "");
					if ("all".equals(galFilter[0]) || galFilter[0].equals(t)) {
						shownMediaItems.add(it);
					}
				}
				rvGallery.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
					@NonNull @Override
					public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
						FrameLayout cell = new FrameLayout(parent.getContext());
						int cellSz = parent.getMeasuredWidth() > 0 ? parent.getMeasuredWidth() / 3 : (int) (115 * d);
						RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (cellSz * 1.15f));
						lp.setMargins((int) (1 * d), (int) (1 * d), (int) (1 * d), (int) (1 * d));
						cell.setLayoutParams(lp);
						cell.setBackgroundColor(Color.parseColor("#181A20"));

						ImageView iv = new ImageView(parent.getContext());
						iv.setId(android.R.id.icon);
						iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
						cell.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

						TextView tvDur = new TextView(parent.getContext());
						tvDur.setId(android.R.id.text1);
						tvDur.setTextColor(Color.WHITE);
						tvDur.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
						tvDur.setPadding((int) (5 * d), (int) (2 * d), (int) (5 * d), (int) (2 * d));
						GradientDrawable dBg = new GradientDrawable();
						dBg.setColor(Color.parseColor("#99000000"));
						dBg.setCornerRadius(4 * d);
						tvDur.setBackground(dBg);
						FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
						dlp.rightMargin = (int) (5 * d);
						dlp.bottomMargin = (int) (5 * d);
						cell.addView(tvDur, dlp);

						TextView tvSel = new TextView(parent.getContext());
						tvSel.setId(android.R.id.text2);
						tvSel.setTextColor(Color.WHITE);
						tvSel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
						tvSel.setGravity(Gravity.CENTER);
						FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams((int) (22 * d), (int) (22 * d), Gravity.TOP | Gravity.END);
						slp.topMargin = (int) (6 * d);
						slp.rightMargin = (int) (6 * d);
						cell.addView(tvSel, slp);

						return new RecyclerView.ViewHolder(cell) {};
					}

					@Override
					public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
						final HashMap<String, Object> item = shownMediaItems.get(pos);
						final Uri uri = (Uri) item.get("uri");
						final String type = safeStr(item, "type", "image");
						final long durMs = parseLongSafe(item.get("duration"));

						ImageView iv = h.itemView.findViewById(android.R.id.icon);
						TextView tvDur = h.itemView.findViewById(android.R.id.text1);
						TextView tvSel = h.itemView.findViewById(android.R.id.text2);

						Glide.with(MainActivity.this).load(uri).centerCrop().into(iv);

						if ("video".equals(type)) {
							tvDur.setVisibility(View.VISIBLE);
							long sec = Math.max(0L, durMs / 1000L);
							tvDur.setText(String.format(Locale.US, "%d:%02d", sec / 60L, sec % 60L));
						} else {
							tvDur.setVisibility(View.GONE);
						}

						if (multiSelectMode[0] && "image".equals(type)) {
							tvSel.setVisibility(View.VISIBLE);
							int idx = multiSelectedUris.indexOf(uri);
							GradientDrawable sBg = new GradientDrawable();
							sBg.setShape(GradientDrawable.OVAL);
							if (idx >= 0) {
								sBg.setColor(Color.parseColor("#FE2C55"));
								tvSel.setText(String.valueOf(idx + 1));
							} else {
								sBg.setColor(Color.parseColor("#66000000"));
								sBg.setStroke((int) (1.5f * d), Color.WHITE);
								tvSel.setText("");
							}
							tvSel.setBackground(sBg);
						} else {
							tvSel.setVisibility(View.GONE);
						}

						h.itemView.setOnClickListener(new View.OnClickListener() {
							@Override public void onClick(View v) {
								if (multiSelectMode[0]) {
									if (!"image".equals(type)) {
										DongflixToast.show(MainActivity.this, "Mode pilih banyak hanya untuk foto (maks 5)");
										return;
									}
									if (multiSelectedUris.contains(uri)) {
										multiSelectedUris.remove(uri);
									} else if (multiSelectedUris.size() >= 5) {
										DongflixToast.show(MainActivity.this, "Maksimal 5 foto");
									} else {
										multiSelectedUris.add(uri);
									}
									btnMultiNext.setText("Berikutnya (" + multiSelectedUris.size() + "/5)");
									if (rvGallery.getAdapter() != null) rvGallery.getAdapter().notifyDataSetChanged();
								} else {
									if ("video".equals(type)) {
										long realDur = durMs > 0 ? durMs : VideoCompressor.getDurationMs(MainActivity.this, uri);
										if (realDur > 180999L) {
											DongflixToast.show(MainActivity.this, "Video maksimal 3 menit!");
											return;
										}
										pendingPostMediaUri = uri;
										pendingPostMediaType = "video";
										pendingPostImageUris.clear();
										openStep2Preview.run();
									} else {
										pendingPostImageUris.clear();
										pendingPostImageUris.add(uri);
										pendingPostMediaUri = uri;
										pendingPostMediaType = "image";
										openStep2Preview.run();
									}
								}
							}
						});
					}

					@Override public int getItemCount() { return shownMediaItems.size(); }
				});
			}
		};

		for (int i = 0; i < fKeys.length; i++) {
			final String fk = fKeys[i];
			LinearLayout tabWrap = new LinearLayout(this);
			tabWrap.setOrientation(LinearLayout.VERTICAL);
			tabWrap.setGravity(Gravity.CENTER);
			tabWrap.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			TextView tvTab = new TextView(this);
			tvTab.setText(fTitles[i]);
			tvTab.setGravity(Gravity.CENTER);
			tvTab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			tvTab.setTextColor(fk.equals(galFilter[0]) ? Color.WHITE : Color.parseColor("#8E8E93"));
			tvTab.setPadding(0, (int) (10 * d), 0, (int) (8 * d));
			tabWrap.addView(tvTab);

			View ind = new View(this);
			ind.setBackgroundColor(fk.equals(galFilter[0]) ? Color.WHITE : Color.TRANSPARENT);
			tabWrap.addView(ind, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (2 * d)));

			tabWrap.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					galFilter[0] = fk;
					for (int j = 0; j < galTabs.getChildCount(); j++) {
						LinearLayout tw = (LinearLayout) galTabs.getChildAt(j);
						boolean sel = fKeys[j].equals(galFilter[0]);
						((TextView) tw.getChildAt(0)).setTextColor(sel ? Color.WHITE : Color.parseColor("#8E8E93"));
						tw.getChildAt(1).setBackgroundColor(sel ? Color.WHITE : Color.TRANSPARENT);
					}
					refreshGalleryGrid.run();
				}
			});
			galTabs.addView(tabWrap);
		}

		btnMultiToggle.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				multiSelectMode[0] = !multiSelectMode[0];
				multiSelectedUris.clear();
				GradientDrawable bg = new GradientDrawable();
				bg.setColor(multiSelectMode[0] ? Color.parseColor("#FE2C55") : Color.parseColor("#1F1F24"));
				bg.setCornerRadius(100 * d);
				btnMultiToggle.setBackground(bg);
				btnMultiToggle.setText(multiSelectMode[0] ? "✓ Pilih" : "○ Pilih");
				multiBottomBar.setVisibility(multiSelectMode[0] ? View.VISIBLE : View.GONE);
				btnMultiNext.setText("Berikutnya (0/5)");
				if (rvGallery.getAdapter() != null) rvGallery.getAdapter().notifyDataSetChanged();
			}
		});

		btnMultiNext.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (multiSelectedUris.isEmpty()) {
					DongflixToast.show(MainActivity.this, "Pilih minimal 1 foto");
					return;
				}
				pendingPostImageUris.clear();
				pendingPostImageUris.addAll(multiSelectedUris);
				pendingPostMediaUri = pendingPostImageUris.get(0);
				pendingPostMediaType = "image";
				openStep2Preview.run();
			}
		});

		btnSysPick.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
				pick.setType("image/*");
				pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
				startActivityForResult(Intent.createChooser(pick, "Pilih Foto (Maks 5)"), REQ_FEED_POST_IMAGE);
			}
		});

		onPostMediaPickedCallback = new Runnable() {
			@Override public void run() {
				if (!pendingPostImageUris.isEmpty() || pendingPostMediaUri != null) {
					openStep2Preview.run();
				}
			}
		};

		// Load MediaStore photos & videos in background (request permission if needed)
		boolean hasMediaPerm;
		if (Build.VERSION.SDK_INT >= 33) {
			hasMediaPerm = androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_MEDIA_IMAGES) == android.content.pm.PackageManager.PERMISSION_GRANTED
				|| androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_MEDIA_VIDEO) == android.content.pm.PackageManager.PERMISSION_GRANTED;
			if (!hasMediaPerm) {
				androidx.core.app.ActivityCompat.requestPermissions(this, new String[]{
					android.Manifest.permission.READ_MEDIA_IMAGES,
					android.Manifest.permission.READ_MEDIA_VIDEO
				}, 8209);
			}
		} else {
			hasMediaPerm = androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED;
			if (!hasMediaPerm) {
				androidx.core.app.ActivityCompat.requestPermissions(this, new String[]{
					android.Manifest.permission.READ_EXTERNAL_STORAGE
				}, 8209);
			}
		}

		java.util.concurrent.Executors.newSingleThreadExecutor().execute(new Runnable() {
			@Override public void run() {
				final ArrayList<HashMap<String, Object>> loaded = new ArrayList<>();
				try {
					String[] imgCols = {android.provider.MediaStore.Images.Media._ID, android.provider.MediaStore.Images.Media.DATE_ADDED};
					android.database.Cursor ic = getContentResolver().query(
						android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
						imgCols, null, null, android.provider.MediaStore.Images.Media.DATE_ADDED + " DESC"
					);
					if (ic != null) {
						int count = 0;
						while (ic.moveToNext() && count < 150) {
							long id = ic.getLong(0);
							long date = ic.getLong(1);
							Uri u = android.content.ContentUris.withAppendedId(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id);
							HashMap<String, Object> m = new HashMap<>();
							m.put("uri", u);
							m.put("type", "image");
							m.put("date", date);
							m.put("duration", 0L);
							loaded.add(m);
							count++;
						}
						ic.close();
					}
				} catch (Exception ignored) {}
				try {
					String[] vidCols = {android.provider.MediaStore.Video.Media._ID, android.provider.MediaStore.Video.Media.DATE_ADDED, android.provider.MediaStore.Video.Media.DURATION};
					android.database.Cursor vc = getContentResolver().query(
						android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
						vidCols, null, null, android.provider.MediaStore.Video.Media.DATE_ADDED + " DESC"
					);
					if (vc != null) {
						int count = 0;
						while (vc.moveToNext() && count < 150) {
							long id = vc.getLong(0);
							long date = vc.getLong(1);
							long dur = vc.getLong(2);
							Uri u = android.content.ContentUris.withAppendedId(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id);
							HashMap<String, Object> m = new HashMap<>();
							m.put("uri", u);
							m.put("type", "video");
							m.put("date", date);
							m.put("duration", dur);
							loaded.add(m);
							count++;
						}
						vc.close();
					}
				} catch (Exception ignored) {}

				java.util.Collections.sort(loaded, new java.util.Comparator<HashMap<String, Object>>() {
					@Override public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
						return Long.compare(parseLongSafe(b.get("date")), parseLongSafe(a.get("date")));
					}
				});

				runOnUiThread(new Runnable() {
					@Override public void run() {
						allMediaItems.clear();
						allMediaItems.addAll(loaded);
						refreshGalleryGrid.run();
						if (allMediaItems.isEmpty()) {
							multiBottomBar.setVisibility(View.VISIBLE);
						}
					}
				});
			}
		});

		btnSubmit.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				final String mode = pendingPostMediaType;
				final String rawCap = etCaption.getText() != null ? etCaption.getText().toString().trim() : "";
				final String overlayTag = "video".equals(mode)
					? (!cachedVideoOverlayTag[0].isEmpty() ? cachedVideoOverlayTag[0] : encodeOverlaysTag(overlayStage))
					: "";
				String capBuilder = rawCap;
				if (!pendingUploadSoundUrl.isEmpty()) {
					capBuilder = (capBuilder + "\n[SOUND:" + pendingUploadSoundUrl + "|" + pendingUploadSoundTitle.replace("|", " ").replace("]", "") + "|" + pendingUploadSoundAvatar + "]").trim();
				}
				if (!overlayTag.isEmpty()) {
					capBuilder = (capBuilder + "\n" + overlayTag).trim();
				}
				final String caption = capBuilder;
				if (!"image".equals(mode) && !"video".equals(mode)) {
					DongflixToast.show(MainActivity.this, "Pilih foto atau video terlebih dahulu");
					return;
				}
				if ("image".equals(mode) && pendingPostImageUris.isEmpty()) {
					DongflixToast.show(MainActivity.this, "Pilih minimal 1 foto terlebih dahulu");
					return;
				}
				if ("video".equals(mode) && pendingPostMediaUri == null) {
					DongflixToast.show(MainActivity.this, "Pilih video terlebih dahulu");
					return;
				}
				final FirebaseUser curUser = FirebaseAuth.getInstance().getCurrentUser();
				final String email = curUser != null && curUser.getEmail() != null ? curUser.getEmail() : "";
				final String aName = (currentDisplayName != null && !currentDisplayName.isEmpty()) ? currentDisplayName : "Pengguna";
				final String aUser = currentUsername != null ? currentUsername : "";
				final String aAvatar = currentPhotoUrl != null ? currentPhotoUrl : "";

				btnSubmit.setEnabled(false);
				btnSubmit.setText("Mengunggah...");

				if ("image".equals(mode)) {
					final ArrayList<Uri> toUpload = new ArrayList<>(pendingPostImageUris);
					final ArrayList<String> uploadedUrls = new ArrayList<>();
					uploadPostImagesSequentially(toUpload, 0, uploadedUrls, new Runnable() {
						@Override public void run() {
							String mediaPayload = uploadedUrls.size() == 1
								? uploadedUrls.get(0)
								: new org.json.JSONArray(uploadedUrls).toString();
							FeedStorageConfig.createPostInSupabase(email, aName, aUser, aAvatar, "image", mediaPayload, caption,
								new FeedStorageConfig.SupabasePostCallback() {
									@Override public void onSuccess() {
										DongflixToast.show(MainActivity.this, "Postingan diunggah");
										dlg.dismiss();
										loadFeedPosts();
									}
									@Override public void onError(String message) {
										btnSubmit.setEnabled(true);
										btnSubmit.setText("Posting");
										DongflixToast.show(MainActivity.this, message);
									}
								});
						}
					}, new Runnable() {
						@Override public void run() {
							btnSubmit.setEnabled(true);
							btnSubmit.setText("Posting");
						}
					});
				} else {
					String mime = getContentResolver().getType(pendingPostMediaUri);
					if (mime == null) mime = "video/mp4";
					String ext = "mp4";
					if (mime.contains("/")) ext = mime.substring(mime.indexOf('/') + 1);
					FeedStorageConfig.uploadMediaToR2(MainActivity.this, pendingPostMediaUri, "posts", mime, ext,
						new FeedStorageConfig.R2UploadCallback() {
							@Override public void onSuccess(String publicUrl) {
								FeedStorageConfig.createPostInSupabase(email, aName, aUser, aAvatar, "video", publicUrl, caption,
									new FeedStorageConfig.SupabasePostCallback() {
										@Override public void onSuccess() {
											DailyEventHelper.recordVideoUpload();
											DongflixToast.show(MainActivity.this, "Postingan diunggah");
											dlg.dismiss();
											loadFeedPosts();
										}
										@Override public void onError(String message) {
											btnSubmit.setEnabled(true);
											btnSubmit.setText("Posting");
											DongflixToast.show(MainActivity.this, message);
										}
									});
							}
							@Override public void onError(String message) {
								btnSubmit.setEnabled(true);
								btnSubmit.setText("Posting");
								DongflixToast.show(MainActivity.this, message);
							}
						});
				}
			}
		});

		dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
			@Override public void onDismiss(android.content.DialogInterface dialog) {
				activePreviewReleaseCallback = null;
				onPostMediaPickedCallback = null;
				pendingUploadSoundUrl = "";
				pendingUploadSoundTitle = "";
				pendingUploadSoundAvatar = "";
				releasePreviewPlayer.run();
				if (activeNavTabIndex == 4) {
					playOnlyFeedReelAt(currentFeedSnapPos);
				}
			}
		});
		dlg.setContentView(container);
		dlg.show();
	}

	private String formatTrimTime(long ms) {
		long totalSec = Math.max(0L, ms / 1000L);
		long min = totalSec / 60L;
		long sec = totalSec % 60L;
		return String.format(Locale.US, "%02d:%02d", min, sec);
	}

	private void makeOverlayDraggable(final View v, final Runnable onTap) {
		final float[] downRaw = new float[2];
		final float[] startPos = new float[2];
		final boolean[] moved = new boolean[]{false};
		final boolean[] scaling = new boolean[]{false};
		final android.view.ScaleGestureDetector scaleDetector = new android.view.ScaleGestureDetector(
			this,
			new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
				@Override public boolean onScaleBegin(android.view.ScaleGestureDetector detector) {
					scaling[0] = true;
					moved[0] = true;
					return true;
				}
				@Override public boolean onScale(android.view.ScaleGestureDetector detector) {
					float next = Math.max(0.4f, Math.min(3.5f, v.getScaleX() * detector.getScaleFactor()));
					v.setScaleX(next);
					v.setScaleY(next);
					return true;
				}
			}
		);
		v.setOnTouchListener(new View.OnTouchListener() {
			@Override public boolean onTouch(View view, MotionEvent event) {
				scaleDetector.onTouchEvent(event);
				switch (event.getActionMasked()) {
					case MotionEvent.ACTION_DOWN:
						downRaw[0] = event.getRawX();
						downRaw[1] = event.getRawY();
						startPos[0] = view.getX();
						startPos[1] = view.getY();
						moved[0] = false;
						scaling[0] = false;
						return true;
					case MotionEvent.ACTION_MOVE:
						if (event.getPointerCount() > 1 || scaling[0]) {
							moved[0] = true;
							return true;
						}
						float dx = event.getRawX() - downRaw[0];
						float dy = event.getRawY() - downRaw[1];
						if (Math.abs(dx) > 8f || Math.abs(dy) > 8f) moved[0] = true;
						view.setX(startPos[0] + dx);
						view.setY(startPos[1] + dy);
						return true;
					case MotionEvent.ACTION_UP:
						if (!moved[0] && !scaling[0] && onTap != null) onTap.run();
						scaling[0] = false;
						return true;
					case MotionEvent.ACTION_CANCEL:
						scaling[0] = false;
						return true;
				}
				return false;
			}
		});
	}

	private void showAddOverlayTextDialog(final FrameLayout overlayStage, final TextView existingView) {
		final float d = getResources().getDisplayMetrics().density;
		final int[] colors = new int[]{
			Color.WHITE, Color.BLACK, Color.parseColor("#FE2C55"),
			Color.parseColor("#38BDF8"), Color.parseColor("#FBBF24"), Color.parseColor("#22C55E")
		};
		final int[] selColor = new int[]{existingView != null ? existingView.getCurrentTextColor() : Color.WHITE};
		final boolean[] useBg = new boolean[]{existingView != null && existingView.getBackground() != null};

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (16 * d), (int) (18 * d), (int) (12 * d));
		root.setBackgroundColor(Color.parseColor("#111622"));

		final EditText et = new EditText(this);
		et.setHint("Tulis teks...");
		et.setHintTextColor(Color.parseColor("#64748B"));
		et.setTextColor(selColor[0]);
		et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		et.setTypeface(null, Typeface.BOLD);
		if (existingView != null) et.setText(existingView.getText());
		root.addView(et);

		LinearLayout colorRow = new LinearLayout(this);
		colorRow.setOrientation(LinearLayout.HORIZONTAL);
		colorRow.setPadding(0, (int) (12 * d), 0, (int) (8 * d));
		for (final int col : colors) {
			View dot = new View(this);
			LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d));
			dlp.rightMargin = (int) (10 * d);
			dot.setLayoutParams(dlp);
			GradientDrawable dbg = new GradientDrawable();
			dbg.setShape(GradientDrawable.OVAL);
			dbg.setColor(col);
			dbg.setStroke(2, Color.parseColor("#80FFFFFF"));
			dot.setBackground(dbg);
			dot.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					selColor[0] = col;
					et.setTextColor(col);
				}
			});
			colorRow.addView(dot);
		}
		final TextView tvBgToggle = new TextView(this);
		tvBgToggle.setText(useBg[0] ? "Latar: ON" : "Latar: OFF");
		tvBgToggle.setTextColor(Color.WHITE);
		tvBgToggle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvBgToggle.setPadding((int) (10 * d), (int) (5 * d), (int) (10 * d), (int) (5 * d));
		GradientDrawable tbBg = new GradientDrawable();
		tbBg.setColor(Color.parseColor("#1F2937"));
		tbBg.setCornerRadius(100 * d);
		tvBgToggle.setBackground(tbBg);
		tvBgToggle.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				useBg[0] = !useBg[0];
				tvBgToggle.setText(useBg[0] ? "Latar: ON" : "Latar: OFF");
			}
		});
		colorRow.addView(tvBgToggle);
		root.addView(colorRow);

		android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this)
			.setTitle(existingView == null ? "Tambah Teks" : "Edit Teks")
			.setView(root)
			.setPositiveButton("Simpan", new android.content.DialogInterface.OnClickListener() {
				@Override public void onClick(android.content.DialogInterface dialog, int which) {
					String txt = et.getText() != null ? et.getText().toString().trim() : "";
					if (txt.isEmpty()) return;
					final TextView tv = existingView != null ? existingView : new TextView(MainActivity.this);
					tv.setText(txt);
					tv.setTextColor(selColor[0]);
					tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, existingView != null ? existingView.getTextSize() / d : 22f);
					tv.setTypeface(null, Typeface.BOLD);
					tv.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
					if (useBg[0]) {
						GradientDrawable bg = new GradientDrawable();
						bg.setColor(Color.parseColor("#AA000000"));
						bg.setCornerRadius(10 * d);
						tv.setBackground(bg);
					} else {
						tv.setBackground(null);
						tv.setShadowLayer(4f, 0f, 2f, Color.BLACK);
					}
					if (existingView == null) {
						FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
						overlayStage.addView(tv, lp);
						makeOverlayDraggable(tv, new Runnable() {
							@Override public void run() { showAddOverlayTextDialog(overlayStage, tv); }
						});
					}
				}
			})
			.setNegativeButton("Batal", null);
		if (existingView != null) {
			b.setNeutralButton("Hapus", new android.content.DialogInterface.OnClickListener() {
				@Override public void onClick(android.content.DialogInterface dialog, int which) {
					overlayStage.removeView(existingView);
				}
			});
		}
		b.show();
	}

	private void showAddOverlayStickerSheet(final FrameLayout overlayStage) {
		final float d = getResources().getDisplayMetrics().density;
		final com.google.android.material.bottomsheet.BottomSheetDialog sdlg =
			new com.google.android.material.bottomsheet.BottomSheetDialog(this);
		sdlg.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
			@Override public void onShow(android.content.DialogInterface dialog) {
				View s = sdlg.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (s != null) s.setBackgroundColor(Color.TRANSPARENT);
			}
		});
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (22 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111318"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		TextView title = new TextView(this);
		title.setText("Pilih Stiker");
		title.setTextColor(Color.WHITE);
		title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		title.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		title.setPadding(0, 0, 0, (int) (12 * d));
		root.addView(title);

		final ArrayList<String> stickerUrls = new ArrayList<>();
		final RecyclerView rv = new RecyclerView(this);
		rv.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(this, 4));
		rv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (260 * d)));
		rv.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@NonNull @Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				ImageView iv = new ImageView(parent.getContext());
				int sz = (int) (72 * d);
				iv.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, sz));
				iv.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
				iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
				return new RecyclerView.ViewHolder(iv) {};
			}
			@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
				final String url = stickerUrls.get(pos);
				Glide.with(MainActivity.this).load(url).into((ImageView) h.itemView);
				h.itemView.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						sdlg.dismiss();
						final ImageView ivSt = new ImageView(MainActivity.this);
						ivSt.setTag("overlay_sticker:" + url);
						ivSt.setScaleType(ImageView.ScaleType.FIT_CENTER);
						int stSz = (int) (84 * d);
						FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(stSz, stSz, Gravity.CENTER);
						overlayStage.addView(ivSt, lp);
						Glide.with(MainActivity.this).load(url).into(ivSt);
						makeOverlayDraggable(ivSt, new Runnable() {
							@Override public void run() {
								new android.app.AlertDialog.Builder(MainActivity.this)
									.setMessage("Hapus stiker ini?")
									.setPositiveButton("Hapus", new android.content.DialogInterface.OnClickListener() {
										@Override public void onClick(android.content.DialogInterface dialog, int which) {
											overlayStage.removeView(ivSt);
										}
									})
									.setNegativeButton("Batal", null)
									.show();
							}
						});
					}
				});
			}
			@Override public int getItemCount() { return stickerUrls.size(); }
		});
		root.addView(rv);
		sdlg.setContentView(root);
		sdlg.show();

		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("stickers")
			.limitToFirst(80)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snapshot) {
					stickerUrls.clear();
					for (DataSnapshot ch : snapshot.getChildren()) {
						String url = "";
						if (ch.getValue() instanceof String) {
							url = ch.getValue().toString().trim();
						} else if (ch.child("url").getValue() != null) {
							url = ch.child("url").getValue().toString().trim();
						} else if (ch.child("imageUrl").getValue() != null) {
							url = ch.child("imageUrl").getValue().toString().trim();
						} else if (ch.child("stickerUrl").getValue() != null) {
							url = ch.child("stickerUrl").getValue().toString().trim();
						}
						if (!url.isEmpty()) stickerUrls.add(url);
					}
					if (rv.getAdapter() != null) rv.getAdapter().notifyDataSetChanged();
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private String encodeOverlaysTag(FrameLayout overlayStage) {
		if (overlayStage == null || overlayStage.getChildCount() == 0) return "";
		int w = Math.max(1, overlayStage.getWidth());
		int h = Math.max(1, overlayStage.getHeight());
		float d = getResources().getDisplayMetrics().density;
		try {
			org.json.JSONArray arr = new org.json.JSONArray();
			for (int i = 0; i < overlayStage.getChildCount(); i++) {
				View ch = overlayStage.getChildAt(i);
				org.json.JSONObject o = new org.json.JSONObject();
				float xf = (ch.getX() + ch.getWidth() / 2f) / (float) w;
				float yf = (ch.getY() + ch.getHeight() / 2f) / (float) h;
				o.put("x", Math.round(xf * 1000f) / 1000.0);
				o.put("y", Math.round(yf * 1000f) / 1000.0);
				o.put("sc", Math.round(ch.getScaleX() * 100f) / 100.0);
				if (ch instanceof TextView) {
					TextView tv = (TextView) ch;
					o.put("type", "text");
					o.put("txt", tv.getText().toString());
					o.put("col", tv.getCurrentTextColor());
					o.put("bg", tv.getBackground() != null);
					o.put("sp", Math.round((tv.getTextSize() / d) * 10f) / 10.0);
					arr.put(o);
				} else if (ch instanceof ImageView && ch.getTag() != null && ch.getTag().toString().startsWith("overlay_sticker:")) {
					o.put("type", "sticker");
					o.put("url", ch.getTag().toString().substring("overlay_sticker:".length()));
					arr.put(o);
				}
			}
			if (arr.length() == 0) return "";
			return "[OVERLAYS:" + arr.toString() + "[/OVERLAYS]";
		} catch (Exception e) {
			return "";
		}
	}

	private void renderPostOverlaysOnPage(final FrameLayout page, String rawCap) {
		if (page == null || rawCap == null) return;
		int idx = rawCap.indexOf("[OVERLAYS:");
		if (idx < 0) return;
		int start = idx + "[OVERLAYS:".length();
		int end = rawCap.indexOf("[/OVERLAYS]", start);
		if (end < 0) {
			int legacyEnd = rawCap.indexOf("}]", start);
			if (legacyEnd >= 0) {
				end = legacyEnd + 2;
			} else {
				end = rawCap.indexOf("]", start);
				if (end >= 0) end += 1;
			}
		}
		if (end <= start) return;
		final String json = rawCap.substring(start, end).trim();
		final float d = getResources().getDisplayMetrics().density;
		page.post(new Runnable() {
			@Override public void run() {
				int pw = page.getWidth();
				int ph = page.getHeight();
				if (pw <= 0 || ph <= 0) return;
				try {
					org.json.JSONArray arr = new org.json.JSONArray(json);
					for (int i = 0; i < arr.length(); i++) {
						org.json.JSONObject o = arr.optJSONObject(i);
						if (o == null) continue;
						String type = o.optString("type", "");
						float xf = (float) o.optDouble("x", 0.5);
						float yf = (float) o.optDouble("y", 0.5);
						if ("text".equals(type)) {
							TextView tv = new TextView(MainActivity.this);
							tv.setText(o.optString("txt", ""));
							tv.setTextColor(o.optInt("col", Color.WHITE));
							float sp = (float) o.optDouble("sp", 22.0);
							float sc = (float) o.optDouble("sc", 1.0);
							tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
							tv.setTypeface(FontHelper.getBold(MainActivity.this), Typeface.BOLD);
							tv.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
							if (o.optBoolean("bg", false)) {
								GradientDrawable bg = new GradientDrawable();
								bg.setColor(Color.parseColor("#AA000000"));
								bg.setCornerRadius(10 * d);
								tv.setBackground(bg);
							} else {
								tv.setShadowLayer(4f, 0f, 2f, Color.BLACK);
							}
							tv.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
							FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
							lp.leftMargin = Math.max(0, Math.round(xf * pw - tv.getMeasuredWidth() / 2f));
							lp.topMargin = Math.max(0, Math.round(yf * ph - tv.getMeasuredHeight() / 2f));
							tv.setScaleX(sc);
							tv.setScaleY(sc);
							page.addView(tv, lp);
							tv.bringToFront();
						} else if ("sticker".equals(type)) {
							String url = o.optString("url", "");
							if (!url.isEmpty()) {
								ImageView iv = new ImageView(MainActivity.this);
								int stSz = (int) (84 * d);
								float sc = (float) o.optDouble("sc", 1.0);
								FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(stSz, stSz);
								lp.leftMargin = Math.max(0, Math.round(xf * pw - stSz / 2f));
								lp.topMargin = Math.max(0, Math.round(yf * ph - stSz / 2f));
								iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
								iv.setScaleX(sc);
								iv.setScaleY(sc);
								page.addView(iv, lp);
								iv.bringToFront();
								Glide.with(MainActivity.this).load(url).into(iv);
							}
						}
					}
				} catch (Exception ignored) {}
			}
		});
	}

	private void uploadPostImagesSequentially(
		final ArrayList<Uri> uris,
		final int index,
		final ArrayList<String> outUrls,
		final Runnable onAllDone,
		final Runnable onFail
	) {
		if (index >= uris.size()) {
			if (onAllDone != null) onAllDone.run();
			return;
		}
		Uri u = uris.get(index);
		String mime = getContentResolver().getType(u);
		if (mime == null) mime = "image/jpeg";
		FeedStorageConfig.uploadMediaToR2(this, u, "posts", mime, "jpg", new FeedStorageConfig.R2UploadCallback() {
			@Override public void onSuccess(String publicUrl) {
				outUrls.add(publicUrl);
				uploadPostImagesSequentially(uris, index + 1, outUrls, onAllDone, onFail);
			}
			@Override public void onError(String message) {
				DongflixToast.show(MainActivity.this, message);
				if (onFail != null) onFail.run();
			}
		});
	}

	private int findStoryGroupIndexForEmail(String email) {
		if (email == null || email.trim().isEmpty()) return -1;
		String em = email.trim().toLowerCase(Locale.US);
		for (int i = 0; i < latestAllStoryGroups.size(); i++) {
			ArrayList<HashMap<String, Object>> g = latestAllStoryGroups.get(i);
			if (g != null && !g.isEmpty()) {
				String ae = safeStr(g.get(0), "author_email", "").trim().toLowerCase(Locale.US);
				if (ae.equals(em)) return i;
			}
		}
		return -1;
	}

	private void toggleAllFeedVideoMute() {
		isFeedVideoMuted = !isFeedVideoMuted;
		float vol = isFeedVideoMuted ? 0f : 1f;
		for (int i = activeFeedVideoPlayers.size() - 1; i >= 0; i--) {
			try {
				android.media.MediaPlayer mp = activeFeedVideoPlayers.get(i);
				if (mp != null) mp.setVolume(vol, vol);
			} catch (Exception ignored) {
				activeFeedVideoPlayers.remove(i);
			}
		}
		for (ImageView iv : activeFeedSpeakerIcons) {
			if (iv != null) {
				iv.setImageResource(isFeedVideoMuted ? R.drawable.ic_volume_off : R.drawable.ic_volume_on);
			}
		}
	}

	private void openFullscreenFeedVideoDialog(final String videoUrl) {
		if (videoUrl == null || videoUrl.trim().isEmpty()) return;
		final float d = getResources().getDisplayMetrics().density;
		final Dialog dlg = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		FrameLayout root = new FrameLayout(this);
		root.setBackgroundColor(Color.BLACK);

		final android.widget.VideoView vv = new android.widget.VideoView(this);
		root.addView(vv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));

		final android.media.MediaPlayer[] mpRef = new android.media.MediaPlayer[1];
		final Handler seekHandler = new Handler(Looper.getMainLooper());

		LinearLayout topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.HORIZONTAL);
		topBar.setGravity(Gravity.CENTER_VERTICAL);
		topBar.setPadding((int) (16 * d), (int) (16 * d), (int) (16 * d), (int) (12 * d));
		TextView btnClose = new TextView(this);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.WHITE);
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
		btnClose.setPadding((int) (8 * d), (int) (4 * d), (int) (12 * d), (int) (4 * d));
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { dlg.dismiss(); }
		});
		topBar.addView(btnClose);
		root.addView(topBar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

		LinearLayout bottomControls = new LinearLayout(this);
		bottomControls.setOrientation(LinearLayout.HORIZONTAL);
		bottomControls.setGravity(Gravity.CENTER_VERTICAL);
		bottomControls.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (18 * d));
		bottomControls.setBackgroundColor(Color.parseColor("#99000000"));

		final ImageView ivPlayPause = new ImageView(this);
		ivPlayPause.setLayoutParams(new LinearLayout.LayoutParams((int) (34 * d), (int) (34 * d)));
		ivPlayPause.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
		ivPlayPause.setImageResource(R.drawable.ic_pause);
		ivPlayPause.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		bottomControls.addView(ivPlayPause);

		final SeekBar seekBar = new SeekBar(this);
		LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		sbLp.leftMargin = (int) (6 * d);
		sbLp.rightMargin = (int) (6 * d);
		seekBar.setLayoutParams(sbLp);
		bottomControls.addView(seekBar);

		final TextView tvDur = new TextView(this);
		tvDur.setText("0:00");
		tvDur.setTextColor(Color.WHITE);
		tvDur.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		bottomControls.addView(tvDur);

		final ImageView ivSpk = new ImageView(this);
		LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams((int) (34 * d), (int) (34 * d));
		spLp.leftMargin = (int) (8 * d);
		ivSpk.setLayoutParams(spLp);
		ivSpk.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
		ivSpk.setImageResource(isFeedVideoMuted ? R.drawable.ic_volume_off : R.drawable.ic_volume_on);
		ivSpk.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivSpk.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				toggleAllFeedVideoMute();
				ivSpk.setImageResource(isFeedVideoMuted ? R.drawable.ic_volume_off : R.drawable.ic_volume_on);
				if (mpRef[0] != null) {
					float vol = isFeedVideoMuted ? 0f : 1f;
					try { mpRef[0].setVolume(vol, vol); } catch (Exception ignored) {}
				}
			}
		});
		bottomControls.addView(ivSpk);

		root.addView(bottomControls, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

		final Runnable tick = new Runnable() {
			@Override public void run() {
				try {
					if (vv.isPlaying()) {
						int cur = vv.getCurrentPosition();
						int tot = vv.getDuration();
						if (tot > 0) {
							seekBar.setMax(tot);
							seekBar.setProgress(cur);
							tvDur.setText(String.format(Locale.US, "%d:%02d / %d:%02d",
								(cur / 1000) / 60, (cur / 1000) % 60, (tot / 1000) / 60, (tot / 1000) % 60));
						}
					}
				} catch (Exception ignored) {}
				seekHandler.postDelayed(this, 300);
			}
		};

		vv.setVideoURI(Uri.parse(videoUrl));
		vv.setOnPreparedListener(new android.media.MediaPlayer.OnPreparedListener() {
			@Override public void onPrepared(android.media.MediaPlayer mp) {
				mpRef[0] = mp;
				mp.setLooping(true);
				float vol = isFeedVideoMuted ? 0f : 1f;
				mp.setVolume(vol, vol);
				vv.start();
				seekHandler.post(tick);
			}
		});

		ivPlayPause.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (vv.isPlaying()) {
					vv.pause();
					ivPlayPause.setImageResource(R.drawable.ic_play);
				} else {
					vv.start();
					ivPlayPause.setImageResource(R.drawable.ic_pause);
				}
			}
		});
		seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
			@Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
				if (fromUser) vv.seekTo(progress);
			}
			@Override public void onStartTrackingTouch(SeekBar sb) {}
			@Override public void onStopTrackingTouch(SeekBar sb) {}
		});
		dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
			@Override public void onDismiss(android.content.DialogInterface dialog) {
				seekHandler.removeCallbacksAndMessages(null);
				try { vv.stopPlayback(); } catch (Exception ignored) {}
			}
		});
		dlg.setContentView(root);
		dlg.show();
	}

	private void openPostCommentsSheet(final String postId, final String postAuthorEmail, final TextView tvComRef, final HashMap<String, Object> postRef) {
		final float d = getResources().getDisplayMetrics().density;
		final com.google.android.material.bottomsheet.BottomSheetDialog sheet = new com.google.android.material.bottomsheet.BottomSheetDialog(this);
		sheet.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
			@Override public void onShow(android.content.DialogInterface dialog) {
				View s = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (s != null) s.setBackgroundColor(Color.TRANSPARENT);
			}
		});

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (16 * d), (int) (12 * d), (int) (16 * d), (int) (16 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111622"));
		float r = 22 * d;
		bg.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
		root.setBackground(bg);

		View handle = new View(this);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (4 * d));
		hLp.gravity = Gravity.CENTER_HORIZONTAL;
		hLp.bottomMargin = (int) (12 * d);
		handle.setLayoutParams(hLp);
		GradientDrawable hd = new GradientDrawable();
		hd.setColor(Color.parseColor("#475569"));
		hd.setCornerRadius(4 * d);
		handle.setBackground(hd);
		root.addView(handle);

		final TextView tvTitle = new TextView(this);
		tvTitle.setText("Komentar");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvTitle.setTypeface(null, Typeface.BOLD);
		tvTitle.setPadding(0, 0, 0, (int) (10 * d));
		root.addView(tvTitle);

		final RecyclerView rv = new RecyclerView(this);
		rv.setLayoutManager(new LinearLayoutManager(this));
		rv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (340 * d)));
		root.addView(rv);

		final LinearLayout replyPreviewBar = new LinearLayout(this);
		replyPreviewBar.setOrientation(LinearLayout.HORIZONTAL);
		replyPreviewBar.setGravity(Gravity.CENTER_VERTICAL);
		replyPreviewBar.setBackgroundColor(Color.parseColor("#1A202E"));
		replyPreviewBar.setPadding((int) (12 * d), (int) (7 * d), (int) (12 * d), (int) (7 * d));
		replyPreviewBar.setVisibility(View.GONE);
		final TextView tvReplyTag = new TextView(this);
		tvReplyTag.setTextColor(Color.parseColor("#93C5FD"));
		tvReplyTag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvReplyTag.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		replyPreviewBar.addView(tvReplyTag);
		TextView tvReplyX = new TextView(this);
		tvReplyX.setText("✕");
		tvReplyX.setTextColor(Color.parseColor("#94A3B8"));
		tvReplyX.setPadding((int) (8 * d), 0, 0, 0);
		replyPreviewBar.addView(tvReplyX);

		final String[] replyMention = new String[]{""};
		tvReplyX.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				replyMention[0] = "";
				replyPreviewBar.setVisibility(View.GONE);
			}
		});

		final EditText etCom = new EditText(this);
		final boolean isAdminUser = "Admin".equalsIgnoreCase(currentUserRole);
		FirebaseUser fuCur = FirebaseAuth.getInstance().getCurrentUser();
		final String myCurEm = (fuCur != null && fuCur.getEmail() != null) ? fuCur.getEmail().trim().toLowerCase(Locale.US) : "";

		final Runnable[] reloadRef = new Runnable[]{null};
		final Runnable reloadComments = new Runnable() {
			@Override public void run() {
				FeedStorageConfig.fetchPostCommentsFromSupabase(postId, new FeedStorageConfig.SupabaseListCallback() {
					@Override public void onSuccess(final ArrayList<HashMap<String, Object>> list) {
						tvTitle.setText("Komentar (" + list.size() + ")");
						if (postRef != null) postRef.put("comments_count", list.size());
						if (tvComRef != null) tvComRef.setText(String.valueOf(list.size()));
						FeedStorageConfig.updatePostCommentsCountInSupabase(postId, list.size());
						for (HashMap<String, Object> c : list) {
							String em = safeStr(c, "author_email", "");
							resolveFirebaseUserProfile(em, new Runnable() {
								@Override public void run() { if (rv.getAdapter() != null) rv.getAdapter().notifyDataSetChanged(); }
							});
						}
						rv.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
							@NonNull @Override
							public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
								LinearLayout row = new LinearLayout(parent.getContext());
								row.setOrientation(LinearLayout.HORIZONTAL);
								row.setGravity(Gravity.TOP);
								row.setPadding(0, (int) (8 * d), 0, (int) (8 * d));
								row.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
								ImageView iv = new ImageView(parent.getContext());
								iv.setId(android.R.id.icon);
								LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d));
								iLp.rightMargin = (int) (10 * d);
								iv.setLayoutParams(iLp);
								iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
								GradientDrawable clip = new GradientDrawable();
								clip.setShape(GradientDrawable.OVAL);
								clip.setColor(Color.parseColor("#1B1E28"));
								iv.setBackground(clip);
								if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) iv.setClipToOutline(true);
								row.addView(iv);
								LinearLayout col = new LinearLayout(parent.getContext());
								col.setOrientation(LinearLayout.VERTICAL);
								col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
								TextView t1 = new TextView(parent.getContext());
								t1.setId(android.R.id.text1);
								t1.setTextColor(Color.parseColor("#94A3B8"));
								t1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
								col.addView(t1);
								TextView t2 = new TextView(parent.getContext());
								t2.setId(android.R.id.text2);
								t2.setTextColor(Color.WHITE);
								t2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
								t2.setPadding(0, (int) (2 * d), 0, (int) (3 * d));
								col.addView(t2);
								LinearLayout actRow = new LinearLayout(parent.getContext());
								actRow.setOrientation(LinearLayout.HORIZONTAL);
								actRow.setGravity(Gravity.CENTER_VERTICAL);

								TextView tReply = new TextView(parent.getContext());
								tReply.setId(android.R.id.summary);
								tReply.setText("Balas");
								tReply.setTextColor(Color.parseColor("#64748B"));
								tReply.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
								tReply.setTypeface(null, Typeface.BOLD);
								tReply.setPadding(0, (int) (2 * d), (int) (14 * d), (int) (2 * d));
								actRow.addView(tReply);

								TextView tDel = new TextView(parent.getContext());
								tDel.setId(android.R.id.button1);
								tDel.setText("Hapus");
								tDel.setTextColor(Color.parseColor("#F87171"));
								tDel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
								tDel.setTypeface(null, Typeface.BOLD);
								tDel.setPadding((int) (4 * d), (int) (2 * d), (int) (8 * d), (int) (2 * d));
								tDel.setVisibility(View.GONE);
								actRow.addView(tDel);

								col.addView(actRow);
								row.addView(col);
								return new RecyclerView.ViewHolder(row) {};
							}
							@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
								final HashMap<String, Object> c = list.get(pos);
								final String cid = safeStr(c, "id", "");
								final String ae = safeStr(c, "author_email", "").trim().toLowerCase(Locale.US);
								final String cAuthor = getLiveFirebaseName(ae, ae);
								final String cMsg = safeStr(c, "message", "");
								String cTime = formatRelativePostTime(safeStr(c, "created_at", ""));

								ImageView iv = holder.itemView.findViewById(android.R.id.icon);
								TextView t1 = holder.itemView.findViewById(android.R.id.text1);
								TextView t2 = holder.itemView.findViewById(android.R.id.text2);
								TextView tReply = holder.itemView.findViewById(android.R.id.summary);
								final TextView tDel = holder.itemView.findViewById(android.R.id.button1);
								t1.setText(cAuthor + "  •  " + cTime);
								t2.setText(cMsg);
								final boolean canDel = isAdminUser || (!myCurEm.isEmpty() && myCurEm.equals(ae));
								if (tDel != null) {
									tDel.setVisibility((canDel && !cid.isEmpty()) ? View.VISIBLE : View.GONE);
									tDel.setOnClickListener(new View.OnClickListener() {
										@Override public void onClick(View v) {
											tDel.setEnabled(false);
											FeedStorageConfig.deletePostCommentInSupabase(cid, new FeedStorageConfig.SupabasePostCallback() {
												@Override public void onSuccess() {
													DongflixToast.show(MainActivity.this, "Komentar dihapus");
													if (reloadRef[0] != null) reloadRef[0].run();
												}
												@Override public void onError(String message) {
													tDel.setEnabled(true);
													DongflixToast.show(MainActivity.this, message);
												}
											});
										}
									});
								}
								String av = getLiveFirebaseAvatar(ae, "");
								if (!av.isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(MainActivity.this, av, iv, R.drawable.ic_profile);
								else iv.setImageResource(R.drawable.ic_profile);

								iv.setOnClickListener(new View.OnClickListener() {
									@Override public void onClick(View v) {
										if (!ae.isEmpty()) {
											Intent pi = new Intent(MainActivity.this, ProfileActivity.class);
											pi.putExtra("email", ae);
											startActivity(pi);
										}
									}
								});
								tReply.setOnClickListener(new View.OnClickListener() {
									@Override public void onClick(View v) {
										replyMention[0] = "@" + cAuthor + " ";
										tvReplyTag.setText("Membalas " + cAuthor);
										replyPreviewBar.setVisibility(View.VISIBLE);
										etCom.requestFocus();
									}
								});
								holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
									@Override public boolean onLongClick(View v) {
										final boolean canDel = isAdminUser || (!myCurEm.isEmpty() && myCurEm.equals(ae));
										final com.google.android.material.bottomsheet.BottomSheetDialog cSheet =
											new com.google.android.material.bottomsheet.BottomSheetDialog(MainActivity.this);
										cSheet.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
											@Override public void onShow(android.content.DialogInterface dialog) {
												View bs = cSheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
												if (bs != null) bs.setBackgroundColor(Color.TRANSPARENT);
											}
										});

										LinearLayout sRoot = new LinearLayout(MainActivity.this);
										sRoot.setOrientation(LinearLayout.VERTICAL);
										sRoot.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (18 * d));
										GradientDrawable sBg = new GradientDrawable();
										sBg.setColor(Color.parseColor("#111318"));
										sBg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0f, 0f, 0f, 0f});
										sRoot.setBackground(sBg);

										View handle = new View(MainActivity.this);
										LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (36 * d), (int) (4 * d));
										hLp.gravity = Gravity.CENTER_HORIZONTAL;
										hLp.bottomMargin = (int) (14 * d);
										handle.setLayoutParams(hLp);
										GradientDrawable hBg = new GradientDrawable();
										hBg.setColor(Color.parseColor("#1E222B"));
										hBg.setCornerRadius(100f);
										handle.setBackground(hBg);
										sRoot.addView(handle);

										LinearLayout mainCard = new LinearLayout(MainActivity.this);
										mainCard.setOrientation(LinearLayout.VERTICAL);
										GradientDrawable mcBg = new GradientDrawable();
										mcBg.setColor(Color.parseColor("#12141A"));
										mcBg.setCornerRadius(16 * d);
										mainCard.setBackground(mcBg);

										final String[] rowTitles = !canDel
											? new String[]{"Balas", "Salin komentar", "Laporkan komentar"}
											: new String[]{"Balas", "Salin komentar"};
										final int[] rowIconBg = !canDel
											? new int[]{Color.parseColor("#1C2538"), Color.parseColor("#1C2538"), Color.parseColor("#2B2314")}
											: new int[]{Color.parseColor("#1C2538"), Color.parseColor("#1C2538")};
										final int[] rowIconTint = !canDel
											? new int[]{Color.parseColor("#60A5FA"), Color.parseColor("#60A5FA"), Color.parseColor("#FACC15")}
											: new int[]{Color.parseColor("#60A5FA"), Color.parseColor("#60A5FA")};
										final int[] rowIconTypes = !canDel
											? new int[]{0, 2, 3}
											: new int[]{0, 2};

										for (int rIdx = 0; rIdx < rowTitles.length; rIdx++) {
											if (rIdx > 0) {
												View div = new View(MainActivity.this);
												LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d)));
												dLp.setMargins((int) (16 * d), 0, (int) (16 * d), 0);
												div.setLayoutParams(dLp);
												div.setBackgroundColor(Color.parseColor("#1A1E28"));
												mainCard.addView(div);
											}
											final String op = rowTitles[rIdx];
											LinearLayout rRow = new LinearLayout(MainActivity.this);
											rRow.setOrientation(LinearLayout.HORIZONTAL);
											rRow.setGravity(Gravity.CENTER_VERTICAL);
											rRow.setPadding((int) (16 * d), (int) (13 * d), (int) (16 * d), (int) (13 * d));

											ImageView iconView = new ImageView(MainActivity.this);
											LinearLayout.LayoutParams iwLp = new LinearLayout.LayoutParams((int) (34 * d), (int) (34 * d));
											iwLp.rightMargin = (int) (14 * d);
											iconView.setLayoutParams(iwLp);
											GradientDrawable iwBg = new GradientDrawable();
											iwBg.setCornerRadius(10 * d);
											iwBg.setColor(rowIconBg[rIdx]);
											iconView.setBackground(iwBg);
											iconView.setImageDrawable(createWatchStyleCommentIcon(rowIconTypes[rIdx], rowIconTint[rIdx], Math.max(1.7f, 1.6f * d)));
											rRow.addView(iconView);

											TextView tvOp = new TextView(MainActivity.this);
											tvOp.setText(op);
											tvOp.setTextColor(Color.WHITE);
											tvOp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
											tvOp.setTypeface(FontHelper.getMedium(MainActivity.this));
											rRow.addView(tvOp);

											rRow.setOnClickListener(new View.OnClickListener() {
												@Override public void onClick(View v2) {
													cSheet.dismiss();
													if ("Balas".equals(op)) {
														tReply.performClick();
													} else if ("Salin komentar".equals(op)) {
														android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
														if (cm != null) cm.setPrimaryClip(android.content.ClipData.newPlainText("komentar", cMsg));
														DongflixToast.show(MainActivity.this, "Komentar disalin");
													} else if ("Laporkan komentar".equals(op)) {
														DongflixToast.show(MainActivity.this, "Laporan komentar dikirim");
													}
												}
											});
											mainCard.addView(rRow);
										}
										sRoot.addView(mainCard);

										if (canDel && !cid.isEmpty()) {
											LinearLayout delCard = new LinearLayout(MainActivity.this);
											delCard.setOrientation(LinearLayout.HORIZONTAL);
											delCard.setGravity(Gravity.CENTER_VERTICAL);
											delCard.setPadding((int) (16 * d), (int) (13 * d), (int) (16 * d), (int) (13 * d));
											LinearLayout.LayoutParams dcLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
											dcLp.topMargin = (int) (10 * d);
											delCard.setLayoutParams(dcLp);
											GradientDrawable dcBg = new GradientDrawable();
											dcBg.setColor(Color.parseColor("#241216"));
											dcBg.setCornerRadius(16 * d);
											delCard.setBackground(dcBg);

											ImageView ivDel = new ImageView(MainActivity.this);
											LinearLayout.LayoutParams diwLp = new LinearLayout.LayoutParams((int) (34 * d), (int) (34 * d));
											diwLp.rightMargin = (int) (14 * d);
											ivDel.setLayoutParams(diwLp);
											GradientDrawable diwBg = new GradientDrawable();
											diwBg.setCornerRadius(10 * d);
											diwBg.setColor(Color.parseColor("#3B191E"));
											ivDel.setBackground(diwBg);
											ivDel.setImageDrawable(createWatchStyleCommentIcon(4, Color.parseColor("#F87171"), Math.max(1.7f, 1.6f * d)));
											delCard.addView(ivDel);

											TextView tvDel = new TextView(MainActivity.this);
											tvDel.setText("Hapus");
											tvDel.setTextColor(Color.parseColor("#F87171"));
											tvDel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
											tvDel.setTypeface(FontHelper.getMedium(MainActivity.this));
											delCard.addView(tvDel);

											delCard.setOnClickListener(new View.OnClickListener() {
												@Override public void onClick(View v2) {
													cSheet.dismiss();
													FeedStorageConfig.deletePostCommentInSupabase(cid, new FeedStorageConfig.SupabasePostCallback() {
														@Override public void onSuccess() {
															DongflixToast.show(MainActivity.this, "Komentar dihapus");
															if (reloadRef[0] != null) reloadRef[0].run();
														}
														@Override public void onError(String message) { DongflixToast.show(MainActivity.this, message); }
													});
												}
											});
											sRoot.addView(delCard);
										}

										cSheet.setContentView(sRoot);
										cSheet.show();
										return true;
									}
								});
							}
							@Override public int getItemCount() { return list.size(); }
						});
					}
					@Override public void onError(String message) {}
				});
			}
		};
		reloadRef[0] = reloadComments;
		reloadComments.run();
		root.addView(replyPreviewBar);

		LinearLayout inputRow = new LinearLayout(this);
		inputRow.setOrientation(LinearLayout.HORIZONTAL);
		inputRow.setGravity(Gravity.CENTER_VERTICAL);
		inputRow.setPadding(0, (int) (10 * d), 0, 0);
		etCom.setHint("Tulis komentar...");
		etCom.setHintTextColor(Color.parseColor("#64748B"));
		etCom.setTextColor(Color.WHITE);
		etCom.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		etCom.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (10 * d));
		GradientDrawable eBg = new GradientDrawable();
		eBg.setColor(Color.parseColor("#0B0D12"));
		eBg.setCornerRadius(100 * d);
		etCom.setBackground(eBg);
		etCom.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		inputRow.addView(etCom);

		ImageView ivSend = new ImageView(this);
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams((int) (38 * d), (int) (38 * d));
		sLp.leftMargin = (int) (8 * d);
		ivSend.setLayoutParams(sLp);
		ivSend.setPadding((int) (9 * d), (int) (9 * d), (int) (9 * d), (int) (9 * d));
		GradientDrawable sBg = new GradientDrawable();
		sBg.setShape(GradientDrawable.OVAL);
		sBg.setColor(ThemeAccentHelper.getPrimaryColor(this));
		ivSend.setBackground(sBg);
		ivSend.setImageResource(R.drawable.ic_send);
		ivSend.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivSend.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
				if (fu == null) {
					DongflixToast.show(MainActivity.this, "Silakan login untuk berkomentar");
					return;
				}
				final String rawTxt = etCom.getText() != null ? etCom.getText().toString().trim() : "";
				if (rawTxt.isEmpty()) return;
				final String txt = replyMention[0] + rawTxt;
				replyMention[0] = "";
				replyPreviewBar.setVisibility(View.GONE);
				final String myEm = fu.getEmail() != null ? fu.getEmail() : "";
				etCom.setText("");
				FeedStorageConfig.createPostCommentInSupabase(postId, myEm, txt, new FeedStorageConfig.SupabasePostCallback() {
					@Override public void onSuccess() {
						reloadComments.run();
						if (!postAuthorEmail.isEmpty()) {
							FeedStorageConfig.createFeedNotificationInSupabase(postAuthorEmail, myEm, "comment", postId, "mengomentari: " + txt);
						}
					}
					@Override public void onError(String message) { DongflixToast.show(MainActivity.this, message); }
				});
			}
		});
		inputRow.addView(ivSend);
		root.addView(inputRow);

		sheet.setContentView(root);
		sheet.show();
	}

	private void openSharePostToUserSheet(final HashMap<String, Object> post, final TextView tvShareRef) {
		FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
		if (fu == null || fu.getEmail() == null) {
			DongflixToast.show(this, "Silakan login untuk membagikan ke teman");
			return;
		}
		final String myEmail = fu.getEmail().trim().toLowerCase(Locale.US);
		final String postId = safeStr(post, "id", "");
		final String authorName = safeStr(post, "author_name", "Pengguna");
		final String caption = safeStr(post, "caption", "");
		final String mediaUrl = safeStr(post, "media_url", "");
		final float d = getResources().getDisplayMetrics().density;

		final com.google.android.material.bottomsheet.BottomSheetDialog dlg = new com.google.android.material.bottomsheet.BottomSheetDialog(this);
		dlg.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
			@Override public void onShow(android.content.DialogInterface dialog) {
				android.view.View sheet = dlg.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (sheet != null) sheet.setBackgroundColor(Color.TRANSPARENT);
			}
		});

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (14 * d), (int) (18 * d), (int) (20 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111622"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		View handle = new View(this);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (4 * d));
		hLp.gravity = Gravity.CENTER_HORIZONTAL;
		hLp.bottomMargin = (int) (12 * d);
		handle.setLayoutParams(hLp);
		GradientDrawable hd = new GradientDrawable();
		hd.setColor(Color.parseColor("#475569"));
		hd.setCornerRadius(4 * d);
		handle.setBackground(hd);
		root.addView(handle);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Bagikan ke Teman / Pengguna");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvTitle.setTypeface(null, Typeface.BOLD);
		tvTitle.setPadding(0, 0, 0, (int) (10 * d));
		root.addView(tvTitle);

		final EditText etSearch = new EditText(this);
		etSearch.setHint("Cari nama atau username...");
		etSearch.setHintTextColor(Color.parseColor("#64748B"));
		etSearch.setTextColor(Color.WHITE);
		etSearch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		etSearch.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (10 * d));
		GradientDrawable sBg = new GradientDrawable();
		sBg.setColor(Color.parseColor("#0B0D12"));
		sBg.setCornerRadius(14 * d);
		etSearch.setBackground(sBg);
		LinearLayout.LayoutParams esLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		esLp.bottomMargin = (int) (10 * d);
		etSearch.setLayoutParams(esLp);
		root.addView(etSearch);

		ScrollView sv = new ScrollView(this);
		final LinearLayout listCol = new LinearLayout(this);
		listCol.setOrientation(LinearLayout.VERTICAL);
		sv.addView(listCol);
		root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (320 * d)));

		final ArrayList<String[]> allUsers = new ArrayList<>();
		final Runnable renderUsers = new Runnable() {
			@Override public void run() {
				listCol.removeAllViews();
				String q = etSearch.getText() != null ? etSearch.getText().toString().trim().toLowerCase(Locale.US) : "";
				int shown = 0;
				for (final String[] u : allUsers) {
					final String uEmail = u[0];
					final String uName = u[1];
					final String uUsername = u[2];
					final String uAvatar = u[3];
					if (!q.isEmpty() && !uName.toLowerCase(Locale.US).contains(q) && !uUsername.toLowerCase(Locale.US).contains(q) && !uEmail.contains(q)) {
						continue;
					}
					LinearLayout row = new LinearLayout(MainActivity.this);
					row.setOrientation(LinearLayout.HORIZONTAL);
					row.setGravity(Gravity.CENTER_VERTICAL);
					row.setPadding(0, (int) (8 * d), 0, (int) (8 * d));

					ImageView ivAv = new ImageView(MainActivity.this);
					int avSz = (int) (40 * d);
					LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(avSz, avSz);
					avLp.rightMargin = (int) (12 * d);
					ivAv.setLayoutParams(avLp);
					ivAv.setScaleType(ImageView.ScaleType.CENTER_CROP);
					GradientDrawable avBg = new GradientDrawable();
					avBg.setShape(GradientDrawable.OVAL);
					avBg.setColor(Color.parseColor("#1E293B"));
					ivAv.setBackground(avBg);
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivAv.setClipToOutline(true);
					if (!uAvatar.isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(MainActivity.this, uAvatar, ivAv, R.drawable.ic_profile);
					else ivAv.setImageResource(R.drawable.ic_profile);

					LinearLayout col = new LinearLayout(MainActivity.this);
					col.setOrientation(LinearLayout.VERTICAL);
					col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
					TextView tName = new TextView(MainActivity.this);
					tName.setText(uName);
					tName.setTextColor(Color.WHITE);
					tName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
					col.addView(tName);
					if (!uUsername.isEmpty()) {
						TextView tSub = new TextView(MainActivity.this);
						tSub.setText("@" + uUsername);
						tSub.setTextColor(Color.parseColor("#94A3B8"));
						tSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
						col.addView(tSub);
					}

					TextView tvBtn = new TextView(MainActivity.this);
					tvBtn.setText("Kirim");
					tvBtn.setTextColor(Color.WHITE);
					tvBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
					tvBtn.setPadding((int) (14 * d), (int) (6 * d), (int) (14 * d), (int) (6 * d));
					GradientDrawable bBg = new GradientDrawable();
					bBg.setColor(ThemeAccentHelper.getPrimaryColor(MainActivity.this));
					bBg.setCornerRadius(100 * d);
					tvBtn.setBackground(bBg);

					row.addView(ivAv);
					row.addView(col);
					row.addView(tvBtn);
					row.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							String mediaTypeStr = safeStr(post, "media_type", "video");
							String firstUrl = mediaUrl;
							if (mediaUrl.trim().startsWith("[")) {
								try {
									org.json.JSONArray arr = new org.json.JSONArray(mediaUrl.trim());
									if (arr.length() > 0) firstUrl = arr.optString(0, "");
								} catch (Exception ignored) {}
							}
							String safeAuthor = authorName.replace("|", " ").replace("]", "");
							String msg = "[FLIIX_SHARE:" + postId + "|" + mediaTypeStr + "|" + firstUrl + "|" + safeAuthor + "] " + caption;
							FeedStorageConfig.sendPrivateMessageToSupabase(myEmail, uEmail, msg, "", new FeedStorageConfig.SupabasePostCallback() {
								@Override public void onSuccess() {
									int curShares = (int) parseLongSafe(post.get("shares_count"));
									int nextShares = curShares + 1;
									post.put("shares_count", nextShares);
									if (tvShareRef != null) tvShareRef.setText(String.valueOf(nextShares));
									FeedStorageConfig.updatePostSharesInSupabase(postId, nextShares);
									DongflixToast.show(MainActivity.this, "Dibagikan ke " + uName);
									dlg.dismiss();
								}
								@Override public void onError(String message) {
									DongflixToast.show(MainActivity.this, message);
								}
							});
						}
					});
					listCol.addView(row);
					shown++;
					if (shown >= 40) break;
				}
				if (shown == 0) {
					TextView tvE = new TextView(MainActivity.this);
					tvE.setText("Pengguna tidak ditemukan");
					tvE.setTextColor(Color.parseColor("#94A3B8"));
					tvE.setGravity(Gravity.CENTER);
					tvE.setPadding(0, (int) (24 * d), 0, (int) (24 * d));
					listCol.addView(tvE);
				}
			}
		};

		etSearch.addTextChangedListener(new android.text.TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) { renderUsers.run(); }
			@Override public void afterTextChanged(android.text.Editable s) {}
		});

		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("users")
			.limitToFirst(40)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed()) return;
					allUsers.clear();
					for (DataSnapshot ch : snap.getChildren()) {
						String key = ch.getKey();
						if (key == null) continue;
						String email = key.replace(",", ".").trim().toLowerCase(Locale.US);
						if (email.equals(myEmail)) continue;
						String name = ch.child("name").getValue() != null ? ch.child("name").getValue().toString().trim() : "";
						String uname = ch.child("username").getValue() != null ? ch.child("username").getValue().toString().trim() : "";
						String av = ch.child("photoURL").getValue() != null ? ch.child("photoURL").getValue().toString().trim() : "";
						if (name.isEmpty()) name = !uname.isEmpty() ? uname : (email.contains("@") ? email.substring(0, email.indexOf("@")) : email);
						allUsers.add(new String[]{email, name, uname, av});
					}
					renderUsers.run();
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});

		dlg.setContentView(root);
		dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
			@Override public void onDismiss(android.content.DialogInterface dialog) {
				if (activeNavTabIndex == 4) playOnlyFeedReelAt(currentFeedSnapPos);
			}
		});
		dlg.show();
	}

	private void openStoryViewersSheet(final ArrayList<HashMap<String, Object>> viewers, final Runnable onDismiss) {
		final float d = getResources().getDisplayMetrics().density;
		final com.google.android.material.bottomsheet.BottomSheetDialog dlg = new com.google.android.material.bottomsheet.BottomSheetDialog(this);
		dlg.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
			@Override public void onShow(android.content.DialogInterface dialog) {
				android.view.View sheet = dlg.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (sheet != null) sheet.setBackgroundColor(Color.TRANSPARENT);
			}
		});
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (14 * d), (int) (18 * d), (int) (24 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111622"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		View handle = new View(this);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (4 * d));
		hLp.gravity = Gravity.CENTER_HORIZONTAL;
		hLp.bottomMargin = (int) (14 * d);
		handle.setLayoutParams(hLp);
		GradientDrawable hd = new GradientDrawable();
		hd.setColor(Color.parseColor("#475569"));
		hd.setCornerRadius(4 * d);
		handle.setBackground(hd);
		root.addView(handle);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Dilihat oleh (" + (viewers != null ? viewers.size() : 0) + ")");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvTitle.setTypeface(null, Typeface.BOLD);
		tvTitle.setPadding(0, 0, 0, (int) (12 * d));
		root.addView(tvTitle);

		if (viewers == null || viewers.isEmpty()) {
			TextView tvEmpty = new TextView(this);
			tvEmpty.setText("Belum ada yang melihat story ini.");
			tvEmpty.setTextColor(Color.parseColor("#94A3B8"));
			tvEmpty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
			tvEmpty.setGravity(Gravity.CENTER);
			tvEmpty.setPadding(0, (int) (24 * d), 0, (int) (24 * d));
			root.addView(tvEmpty);
		} else {
			ScrollView sv = new ScrollView(this);
			LinearLayout listCol = new LinearLayout(this);
			listCol.setOrientation(LinearLayout.VERTICAL);
			sv.addView(listCol);
			LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (320 * d));
			root.addView(sv, svLp);

			for (HashMap<String, Object> vMap : viewers) {
				final String vEmail = safeStr(vMap, "viewer_email", "").trim().toLowerCase(Locale.US);
				if (vEmail.isEmpty()) continue;

				LinearLayout row = new LinearLayout(this);
				row.setOrientation(LinearLayout.HORIZONTAL);
				row.setGravity(Gravity.CENTER_VERTICAL);
				row.setPadding(0, (int) (8 * d), 0, (int) (8 * d));

				final ImageView ivAv = new ImageView(this);
				int avSz = (int) (40 * d);
				LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(avSz, avSz);
				avLp.rightMargin = (int) (12 * d);
				ivAv.setLayoutParams(avLp);
				ivAv.setScaleType(ImageView.ScaleType.CENTER_CROP);
				GradientDrawable avBg = new GradientDrawable();
				avBg.setShape(GradientDrawable.OVAL);
				avBg.setColor(Color.parseColor("#1E293B"));
				ivAv.setBackground(avBg);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivAv.setClipToOutline(true);

				final TextView tvName = new TextView(this);
				tvName.setTextColor(Color.WHITE);
				tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
				tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

				String curName = getLiveFirebaseName(vEmail, vEmail.contains("@") ? vEmail.substring(0, vEmail.indexOf("@")) : vEmail);
				String curAv = getLiveFirebaseAvatar(vEmail, "");
				tvName.setText(curName);
				if (!curAv.isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(MainActivity.this, curAv, ivAv, R.drawable.ic_profile);
				else ivAv.setImageResource(R.drawable.ic_profile);

				resolveFirebaseUserProfile(vEmail, new Runnable() {
					@Override public void run() {
						if (isFinishing() || isDestroyed()) return;
						String liveName = getLiveFirebaseName(vEmail, vEmail);
						String liveAv = getLiveFirebaseAvatar(vEmail, "");
						tvName.setText(liveName);
						if (!liveAv.isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(MainActivity.this, liveAv, ivAv, R.drawable.ic_profile);
					}
				});

				row.addView(ivAv);
				row.addView(tvName);
				row.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						dlg.dismiss();
						Intent pi = new Intent(MainActivity.this, ProfileActivity.class);
						pi.putExtra("email", vEmail);
						startActivity(pi);
					}
				});
				listCol.addView(row);
			}
		}

		dlg.setContentView(root);
		dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
			@Override public void onDismiss(android.content.DialogInterface dialog) {
				if (onDismiss != null) onDismiss.run();
			}
		});
		dlg.show();
	}

	private String[] parsePostSound(String rawCap) {
		if (rawCap == null) return null;
		int s = rawCap.indexOf("[SOUND:");
		if (s < 0) return null;
		int e = rawCap.indexOf("]", s);
		if (e < 0) return null;
		String meta = rawCap.substring(s + 7, e);
		String[] parts = meta.split("\\|", -1);
		String url = parts.length > 0 ? parts[0].trim() : "";
		String title = parts.length > 1 ? parts[1].trim() : "Suara asli";
		String avatar = parts.length > 2 ? parts[2].trim() : "";
		if (url.isEmpty()) return null;
		return new String[]{url, title, avatar};
	}

	private String stripSoundTag(String rawCap) {
		if (rawCap == null) return "";
		return rawCap
			.replaceAll("\\s*\\[SOUND:[^\\]]*\\]", "")
			.replaceAll("\\s*\\[OVERLAYS:[\\s\\S]*?\\[/OVERLAYS\\]", "")
			.replaceAll("\\s*\\[OVERLAYS:[^\\]]*\\]\\]?", "")
			.trim();
	}

	private void openSoundDetailsSheet(final String soundUrl, final String soundTitle, final String soundAvatar, final HashMap<String, Object> sourcePost) {
		if (soundUrl == null || soundUrl.isEmpty()) {
			DongflixToast.show(this, "Suara tidak tersedia untuk postingan ini");
			return;
		}
		final float d = getResources().getDisplayMetrics().density;
		final com.google.android.material.bottomsheet.BottomSheetDialog dlg = new com.google.android.material.bottomsheet.BottomSheetDialog(this);
		dlg.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
			@Override public void onShow(android.content.DialogInterface dialog) {
				View s = dlg.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (s != null) s.setBackgroundColor(Color.TRANSPARENT);
			}
		});

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (16 * d), (int) (12 * d), (int) (16 * d), (int) (20 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111319"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		View handle = new View(this);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (4 * d));
		hLp.gravity = Gravity.CENTER_HORIZONTAL;
		hLp.bottomMargin = (int) (14 * d);
		handle.setLayoutParams(hLp);
		GradientDrawable hd = new GradientDrawable();
		hd.setColor(Color.parseColor("#475569"));
		hd.setCornerRadius(4 * d);
		handle.setBackground(hd);
		root.addView(handle);

		LinearLayout headRow = new LinearLayout(this);
		headRow.setOrientation(LinearLayout.HORIZONTAL);
		headRow.setGravity(Gravity.CENTER_VERTICAL);
		headRow.setPadding(0, 0, 0, (int) (14 * d));

		ImageView ivCover = new ImageView(this);
		LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams((int) (64 * d), (int) (64 * d));
		cLp.rightMargin = (int) (14 * d);
		ivCover.setLayoutParams(cLp);
		ivCover.setScaleType(ImageView.ScaleType.CENTER_CROP);
		GradientDrawable cBg = new GradientDrawable();
		cBg.setShape(GradientDrawable.OVAL);
		cBg.setColor(Color.parseColor("#1E293B"));
		cBg.setStroke((int) (2 * d), Color.parseColor("#33FFFFFF"));
		ivCover.setBackground(cBg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivCover.setClipToOutline(true);
		if (soundAvatar != null && !soundAvatar.isEmpty()) Glide.with(this).load(soundAvatar).circleCrop().into(ivCover);
		else ivCover.setImageResource(R.drawable.ic_profile);
		headRow.addView(ivCover);

		final ArrayList<HashMap<String, Object>> matchingPosts = new ArrayList<>();
		for (HashMap<String, Object> p : feedPostsList) {
			String mUrl = safeStr(p, "media_url", "");
			String[] ps = parsePostSound(safeStr(p, "caption", ""));
			if (soundUrl.equals(mUrl) || (ps != null && soundUrl.equals(ps[0]))) {
				matchingPosts.add(p);
			}
		}

		LinearLayout infoCol = new LinearLayout(this);
		infoCol.setOrientation(LinearLayout.VERTICAL);
		infoCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		final TextView tvSTitle = new TextView(this);
		tvSTitle.setText(soundTitle != null && !soundTitle.isEmpty() ? soundTitle : "Suara asli");
		tvSTitle.setTextColor(Color.WHITE);
		tvSTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvSTitle.setTypeface(null, Typeface.BOLD);
		tvSTitle.setMaxLines(2);
		tvSTitle.setEllipsize(TextUtils.TruncateAt.END);
		infoCol.addView(tvSTitle);

		TextView tvCount = new TextView(this);
		tvCount.setText(matchingPosts.size() + " postingan");
		tvCount.setTextColor(Color.parseColor("#94A3B8"));
		tvCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvCount.setPadding(0, (int) (4 * d), 0, 0);
		infoCol.addView(tvCount);

		FirebaseUser fuS = FirebaseAuth.getInstance().getCurrentUser();
		String myEmS = (fuS != null && fuS.getEmail() != null) ? fuS.getEmail().trim().toLowerCase(Locale.US) : "";
		String srcAuthor = sourcePost != null ? safeStr(sourcePost, "author_email", "").trim().toLowerCase(Locale.US) : "";
		boolean canRenameSound = sourcePost != null && ("Admin".equalsIgnoreCase(currentUserRole) || (!myEmS.isEmpty() && myEmS.equals(srcAuthor)));
		if (canRenameSound) {
			TextView tvRename = new TextView(this);
			tvRename.setText("✎ Ubah nama sound");
			tvRename.setTextColor(Color.parseColor("#60A5FA"));
			tvRename.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			tvRename.setTypeface(null, Typeface.BOLD);
			tvRename.setPadding(0, (int) (6 * d), 0, 0);
			tvRename.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					final EditText etName = new EditText(MainActivity.this);
					etName.setText(tvSTitle.getText().toString());
					etName.setTextColor(Color.WHITE);
					etName.setPadding((int) (16 * d), (int) (12 * d), (int) (16 * d), (int) (12 * d));
					new android.app.AlertDialog.Builder(MainActivity.this)
						.setTitle("Ubah Nama Sound")
						.setView(etName)
						.setPositiveButton("Simpan", new android.content.DialogInterface.OnClickListener() {
							@Override public void onClick(android.content.DialogInterface d2, int w) {
								final String nt = etName.getText() != null ? etName.getText().toString().trim() : "";
								if (nt.isEmpty()) return;
								String pid = safeStr(sourcePost, "id", "");
								String cleanCap = stripSoundTag(safeStr(sourcePost, "caption", ""));
								final String newCap = (cleanCap + "\n[SOUND:" + soundUrl + "|" + nt.replace("|", " ").replace("]", "") + "|" + (soundAvatar != null ? soundAvatar : "") + "]").trim();
								FeedStorageConfig.updatePostCaptionInSupabase(pid, newCap, new FeedStorageConfig.SupabasePostCallback() {
									@Override public void onSuccess() {
										sourcePost.put("caption", newCap);
										tvSTitle.setText(nt);
										DongflixToast.show(MainActivity.this, "Nama sound diperbarui");
										if (recyclerFeedList != null && recyclerFeedList.getAdapter() != null) {
											recyclerFeedList.getAdapter().notifyDataSetChanged();
										}
									}
									@Override public void onError(String message) { DongflixToast.show(MainActivity.this, message); }
								});
							}
						})
						.setNegativeButton("Batal", null)
						.show();
				}
			});
			infoCol.addView(tvRename);
		}
		headRow.addView(infoCol);
		root.addView(headRow);

		RecyclerView rvGrid = new RecyclerView(this);
		rvGrid.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(this, 3));
		rvGrid.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (310 * d)));
		rvGrid.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@NonNull @Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				FrameLayout cell = new FrameLayout(parent.getContext());
				int w = parent.getMeasuredWidth() > 0 ? parent.getMeasuredWidth() / 3 : (int) (110 * d);
				RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (w * 1.35f));
				lp.setMargins((int) (1 * d), (int) (1 * d), (int) (1 * d), (int) (1 * d));
				cell.setLayoutParams(lp);
				cell.setBackgroundColor(Color.parseColor("#181A20"));
				ImageView iv = new ImageView(parent.getContext());
				iv.setId(android.R.id.icon);
				iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
				cell.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
				return new RecyclerView.ViewHolder(cell) {};
			}
			@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
				final HashMap<String, Object> mp = matchingPosts.get(pos);
				String mu = safeStr(mp, "media_url", "");
				if (mu.trim().startsWith("[")) {
					try {
						org.json.JSONArray arr = new org.json.JSONArray(mu.trim());
						if (arr.length() > 0) mu = arr.optString(0, "");
					} catch (Exception ignored) {}
				}
				ImageView iv = h.itemView.findViewById(android.R.id.icon);
				Glide.with(MainActivity.this).load(mu).centerCrop().into(iv);
				h.itemView.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						dlg.dismiss();
						String pid = safeStr(mp, "id", "");
						for (int i = 0; i < feedPostsList.size(); i++) {
							if (pid.equals(safeStr(feedPostsList.get(i), "id", ""))) {
								currentFeedSnapPos = i;
								if (recyclerFeedList != null) recyclerFeedList.scrollToPosition(i);
								playOnlyFeedReelAt(i);
								break;
							}
						}
					}
				});
			}
			@Override public int getItemCount() { return matchingPosts.size(); }
		});
		root.addView(rvGrid);

		TextView btnUseSound = new TextView(this);
		btnUseSound.setText("Gunakan suara");
		btnUseSound.setTextColor(Color.WHITE);
		btnUseSound.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		btnUseSound.setTypeface(null, Typeface.BOLD);
		btnUseSound.setGravity(Gravity.CENTER);
		btnUseSound.setPadding(0, (int) (13 * d), 0, (int) (13 * d));
		GradientDrawable uBg = new GradientDrawable();
		uBg.setColor(Color.parseColor("#FE2C55"));
		uBg.setCornerRadius(100 * d);
		btnUseSound.setBackground(uBg);
		LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		uLp.topMargin = (int) (14 * d);
		btnUseSound.setLayoutParams(uLp);
		btnUseSound.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				dlg.dismiss();
				pauseAllFeedReelsVideos();
				Intent i = new Intent(MainActivity.this, FliixUploadActivity.class);
				i.putExtra("author_name", currentDisplayName);
				i.putExtra("author_username", currentUsername);
				i.putExtra("author_avatar", currentPhotoUrl);
				i.putExtra("sound_url", soundUrl);
				i.putExtra("sound_title", soundTitle != null ? soundTitle : "Suara asli");
				i.putExtra("sound_avatar", soundAvatar != null ? soundAvatar : "");
				startActivityForResult(i, REQ_FLIIX_UPLOAD);
			}
		});
		root.addView(btnUseSound);

		dlg.setContentView(root);
		dlg.show();
	}

	private void updateFeedAdapterData() {
		if (recyclerFeedList == null) return;
		activeFeedVideoPlayers.clear();
		activeFeedSpeakerIcons.clear();
		feedPlayersByPos.clear();
		feedSoundPlayersByPos.clear();
		for (com.google.android.exoplayer2.ExoPlayer sp : activeSoundExoPlayers) {
			try { if (sp != null) sp.release(); } catch (Exception ignored) {}
		}
		activeSoundExoPlayers.clear();
		lastPlayedFeedPos = -1;
		for (int i = activeFeedExoPlayers.size() - 1; i >= 0; i--) {
			com.google.android.exoplayer2.ExoPlayer p = activeFeedExoPlayers.get(i);
			if (p != null && !feedExoCache.containsValue(p)) {
				try { p.release(); } catch (Exception ignored) {}
				activeFeedExoPlayers.remove(i);
			} else if (p != null) {
				try { p.pause(); } catch (Exception ignored) {}
			}
		}
		feedSeekHandler.removeCallbacksAndMessages(null);

		final float d = getResources().getDisplayMetrics().density;
		FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
		String myEm = (fu != null && fu.getEmail() != null) ? fu.getEmail() : currentUserEmail;
		final String myEmail = myEm != null ? myEm.trim().toLowerCase(Locale.US) : "";
		final boolean isAdmin = "Admin".equalsIgnoreCase(currentUserRole);
		final java.util.HashSet<String> viewedIds = getViewedStoryIds();

		if (feedPostsList.isEmpty()) {
			recyclerFeedList.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
				@NonNull @Override
				public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
					TextView tv = new TextView(parent.getContext());
					tv.setText(isFeedPostsLoading ? "Memuat postingan..." : "Belum ada postingan.\nTekan tombol + di kanan atas untuk membuat postingan!");
					tv.setTextColor(Color.parseColor("#94A3B8"));
					tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
					tv.setGravity(Gravity.CENTER);
					tv.setPadding((int) (24 * d), (int) (48 * d), (int) (24 * d), (int) (48 * d));
					tv.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
					return new RecyclerView.ViewHolder(tv) {};
				}
				@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {}
				@Override public int getItemCount() { return 1; }
			});
			return;
		}

		recyclerFeedList.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@NonNull
			@Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				FrameLayout page = new FrameLayout(parent.getContext());
				page.setBackgroundColor(Color.parseColor("#05070B"));
				page.setLayoutParams(new RecyclerView.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
				));
				return new RecyclerView.ViewHolder(page) {};
			}

			@Override
			public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
				super.onViewRecycled(holder);
				Object tag = holder.itemView.getTag();
				if (tag instanceof com.google.android.exoplayer2.ExoPlayer) {
					com.google.android.exoplayer2.ExoPlayer ep = (com.google.android.exoplayer2.ExoPlayer) tag;
					int adapterPos = holder.getAdapterPosition();
					if (adapterPos != RecyclerView.NO_POSITION && feedPlayersByPos.get(adapterPos) == ep) {
						feedPlayersByPos.remove(adapterPos);
					}
					com.google.android.exoplayer2.Player.Listener oldL = feedPlayerListeners.remove(ep);
					if (oldL != null) {
						try { ep.removeListener(oldL); } catch (Exception ignored) {}
					}
					try {
						ep.pause();
						ep.clearVideoSurface();
					} catch (Exception ignored) {}
					if (!feedExoCache.containsValue(ep)) {
						activeFeedExoPlayers.remove(ep);
						try { ep.release(); } catch (Exception ignored) {}
					}
					holder.itemView.setTag(null);
				}
			}

			@Override
			public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
				final HashMap<String, Object> post = feedPostsList.get(pos);
				FrameLayout page = (FrameLayout) holder.itemView;
				Object oldTag = page.getTag();
				if (oldTag instanceof com.google.android.exoplayer2.ExoPlayer) {
					com.google.android.exoplayer2.ExoPlayer oldEp = (com.google.android.exoplayer2.ExoPlayer) oldTag;
					if (feedPlayersByPos.get(pos) == oldEp) {
						feedPlayersByPos.remove(pos);
					}
					com.google.android.exoplayer2.Player.Listener oldL = feedPlayerListeners.remove(oldEp);
					if (oldL != null) {
						try { oldEp.removeListener(oldL); } catch (Exception ignored) {}
					}
					try {
						oldEp.pause();
						oldEp.clearVideoSurface();
					} catch (Exception ignored) {}
					if (!feedExoCache.containsValue(oldEp)) {
						activeFeedExoPlayers.remove(oldEp);
						try { oldEp.release(); } catch (Exception ignored) {}
					}
					page.setTag(null);
				}
				page.removeAllViews();

				final String postId = safeStr(post, "id", "");
				final String authorEmail = safeStr(post, "author_email", "").trim().toLowerCase(Locale.US);
				resolveFirebaseUserProfile(authorEmail, new Runnable() {
					@Override public void run() {
						if (recyclerFeedList != null && recyclerFeedList.getAdapter() != null) {
							recyclerFeedList.getAdapter().notifyDataSetChanged();
						}
					}
				});
				final String authorName = getLiveFirebaseName(authorEmail, safeStr(post, "author_name", "Pengguna"));
				final String authorAvatar = getLiveFirebaseAvatar(authorEmail, safeStr(post, "author_avatar", ""));
				String mediaType = safeStr(post, "media_type", "text");
				final String mediaUrl = safeStr(post, "media_url", "");
				final String rawCaption = safeStr(post, "caption", "");
				final String caption = stripSoundTag(rawCaption);
				renderPostOverlaysOnPage(page, rawCaption);
				final String[] postSound = parsePostSound(rawCaption);
				final String effSoundUrl = (postSound != null && !postSound[0].isEmpty())
					? postSound[0]
					: ("video".equals(mediaType) ? mediaUrl : "");
				final String effSoundTitle = (postSound != null && !postSound[1].isEmpty())
					? postSound[1]
					: ("Suara asli - " + authorName);
				final String effSoundAvatar = (postSound != null && !postSound[2].isEmpty())
					? postSound[2]
					: authorAvatar;
				String createdAt = safeStr(post, "created_at", "");
				final int[] likes = new int[]{(int) parseLongSafe(post.get("likes_count"))};

				String timeTxt = formatRelativePostTime(createdAt);
				boolean canDelete = isAdmin || (!myEmail.isEmpty() && myEmail.equals(authorEmail));

				final LinearLayout photoDotsRow = new LinearLayout(MainActivity.this);
				photoDotsRow.setOrientation(LinearLayout.HORIZONTAL);
				photoDotsRow.setGravity(Gravity.CENTER);
				photoDotsRow.setVisibility(View.GONE);

				final SeekBar videoSeekBar = new SeekBar(MainActivity.this);
				videoSeekBar.setVisibility(View.GONE);

				final Runnable[] triggerDoubleTapLike = new Runnable[]{null};
				final ImageView ivDoubleTapHeart = new ImageView(MainActivity.this);
				ivDoubleTapHeart.setImageResource(R.drawable.ic_love_fill);
				ivDoubleTapHeart.setColorFilter(Color.parseColor("#FE2C55"), PorterDuff.Mode.SRC_IN);
				ivDoubleTapHeart.setAlpha(0f);
				ivDoubleTapHeart.setScaleX(0.4f);
				ivDoubleTapHeart.setScaleY(0.4f);

				final com.google.android.exoplayer2.ExoPlayer[] soundEpRef = new com.google.android.exoplayer2.ExoPlayer[]{null};
				if (postSound != null && !postSound[0].isEmpty()) {
					com.google.android.exoplayer2.ExoPlayer sep = new com.google.android.exoplayer2.ExoPlayer.Builder(MainActivity.this)
						.setMediaSourceFactory(FeedVideoCache.getMediaSourceFactory(MainActivity.this))
						.build();
					sep.setRepeatMode(com.google.android.exoplayer2.Player.REPEAT_MODE_ONE);
					sep.setMediaItem(com.google.android.exoplayer2.MediaItem.fromUri(postSound[0]));
					sep.prepare();
					if (activeNavTabIndex == 4 && pos == currentFeedSnapPos) sep.play();
					soundEpRef[0] = sep;
					feedSoundPlayersByPos.put(pos, sep);
					activeSoundExoPlayers.add(sep);
				}

				if ("video".equals(mediaType) && !mediaUrl.isEmpty()) {
					final String cacheKey = !postId.isEmpty() ? postId : mediaUrl;
					com.google.android.exoplayer2.ExoPlayer cachedEp = feedExoCache.get(cacheKey);
					if (cachedEp == null) {
						cachedEp = new com.google.android.exoplayer2.ExoPlayer.Builder(MainActivity.this)
							.setMediaSourceFactory(FeedVideoCache.getMediaSourceFactory(MainActivity.this))
							.setLoadControl(FeedVideoCache.createFastLoadControl())
							.build();
						cachedEp.setRepeatMode(com.google.android.exoplayer2.Player.REPEAT_MODE_ONE);
						cachedEp.setVolume(soundEpRef[0] != null ? 0f : 1f);
						cachedEp.setMediaItem(com.google.android.exoplayer2.MediaItem.fromUri(mediaUrl));
						cachedEp.prepare();
						feedExoCache.put(cacheKey, cachedEp);
					} else {
						cachedEp.setVolume(soundEpRef[0] != null ? 0f : 1f);
					}
					final com.google.android.exoplayer2.ExoPlayer exoPlayer = cachedEp;
					if (!activeFeedExoPlayers.contains(exoPlayer)) {
						activeFeedExoPlayers.add(exoPlayer);
					}
					feedPlayersByPos.put(pos, exoPlayer);
					page.setTag(exoPlayer);

					final ImageView ivAmbient = new ImageView(MainActivity.this);
					ivAmbient.setScaleType(ImageView.ScaleType.CENTER_CROP);
					ivAmbient.setAlpha(0.55f);
					page.addView(ivAmbient, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
					Glide.with(MainActivity.this).load(mediaUrl).override(24, 24).centerCrop().into(ivAmbient);

					final com.google.android.exoplayer2.ui.AspectRatioFrameLayout aspectFrame =
						new com.google.android.exoplayer2.ui.AspectRatioFrameLayout(MainActivity.this);
					aspectFrame.setResizeMode(com.google.android.exoplayer2.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT);
					final android.view.TextureView videoTex = new android.view.TextureView(MainActivity.this);
					aspectFrame.addView(videoTex, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
					final FrameLayout.LayoutParams afLp = new FrameLayout.LayoutParams(
						ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER
					);
					page.addView(aspectFrame, afLp);
					exoPlayer.setVideoTextureView(videoTex);

					com.google.android.exoplayer2.video.VideoSize initVs = exoPlayer.getVideoSize();
					if (initVs.width > 0 && initVs.height > 0) {
						aspectFrame.setAspectRatio((float) initVs.width / (float) initVs.height);
						boolean isPortrait = initVs.height > initVs.width;
						aspectFrame.setResizeMode(com.google.android.exoplayer2.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT);
						afLp.gravity = isPortrait ? (Gravity.TOP | Gravity.CENTER_HORIZONTAL) : Gravity.CENTER;
						aspectFrame.setLayoutParams(afLp);
					}

					final android.animation.ObjectAnimator[] seekPulseAnim = new android.animation.ObjectAnimator[]{null};
					final Runnable updateBufferingPulse = new Runnable() {
						@Override public void run() {
							boolean buffering = exoPlayer.getPlaybackState() == com.google.android.exoplayer2.Player.STATE_BUFFERING;
							if (buffering) {
								if (seekPulseAnim[0] == null) {
									seekPulseAnim[0] = android.animation.ObjectAnimator.ofFloat(videoSeekBar, "alpha", 1f, 0.25f, 1f);
									seekPulseAnim[0].setDuration(550L);
									seekPulseAnim[0].setRepeatCount(android.animation.ValueAnimator.INFINITE);
									seekPulseAnim[0].start();
								}
							} else {
								if (seekPulseAnim[0] != null) {
									seekPulseAnim[0].cancel();
									seekPulseAnim[0] = null;
								}
								videoSeekBar.setAlpha(1f);
							}
						}
					};

					final ImageView ivPauseCenter = new ImageView(MainActivity.this);
					ivPauseCenter.setImageResource(R.drawable.ic_play);
					ivPauseCenter.setColorFilter(Color.parseColor("#CCFFFFFF"), PorterDuff.Mode.SRC_IN);
					ivPauseCenter.setVisibility(View.GONE);
					page.addView(ivPauseCenter, new FrameLayout.LayoutParams((int) (54 * d), (int) (54 * d), Gravity.CENTER));
					ivPauseCenter.bringToFront();

					final Runnable syncPauseIcon = new Runnable() {
						@Override public void run() {
							int st = exoPlayer.getPlaybackState();
							boolean shouldShowPause = !exoPlayer.isPlaying()
								&& !exoPlayer.getPlayWhenReady()
								&& st != com.google.android.exoplayer2.Player.STATE_BUFFERING;
							ivPauseCenter.setVisibility(shouldShowPause ? View.VISIBLE : View.GONE);
							if (shouldShowPause) ivPauseCenter.bringToFront();
						}
					};

					com.google.android.exoplayer2.Player.Listener oldListener = feedPlayerListeners.remove(exoPlayer);
					if (oldListener != null) {
						try { exoPlayer.removeListener(oldListener); } catch (Exception ignored) {}
					}
					com.google.android.exoplayer2.Player.Listener vidListener = new com.google.android.exoplayer2.Player.Listener() {
						@Override
						public void onVideoSizeChanged(com.google.android.exoplayer2.video.VideoSize vs) {
							if (vs.width > 0 && vs.height > 0) {
								aspectFrame.setAspectRatio((float) vs.width / (float) vs.height);
								boolean isPortrait = vs.height > vs.width;
								aspectFrame.setResizeMode(com.google.android.exoplayer2.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT);
								afLp.gravity = isPortrait ? (Gravity.TOP | Gravity.CENTER_HORIZONTAL) : Gravity.CENTER;
								aspectFrame.setLayoutParams(afLp);
							}
						}

						@Override
						public void onIsPlayingChanged(boolean isPlaying) {
							videoTex.setKeepScreenOn(isPlaying);
							syncPauseIcon.run();
							updateBufferingPulse.run();
						}

						@Override
						public void onPlaybackStateChanged(int playbackState) {
							syncPauseIcon.run();
							updateBufferingPulse.run();
						}

						@Override
						public void onPositionDiscontinuity(com.google.android.exoplayer2.Player.PositionInfo oldPosition, com.google.android.exoplayer2.Player.PositionInfo newPosition, int reason) {
							if (reason == com.google.android.exoplayer2.Player.DISCONTINUITY_REASON_AUTO_TRANSITION && activeNavTabIndex == 4 && pos == currentFeedSnapPos) {
								incrementPostViewOnce(pos);
							}
						}
					};
					feedPlayerListeners.put(exoPlayer, vidListener);
					exoPlayer.addListener(vidListener);

					if (activeNavTabIndex == 4 && pos == currentFeedSnapPos) {
						if (lastPlayedFeedPos != pos) {
							exoPlayer.seekTo(0L);
							lastPlayedFeedPos = pos;
						}
						exoPlayer.play();
						videoTex.setKeepScreenOn(true);
						incrementPostViewOnce(pos);
					} else {
						exoPlayer.pause();
						videoTex.setKeepScreenOn(false);
					}
					syncPauseIcon.run();
					updateBufferingPulse.run();

					final android.view.GestureDetector gd = new android.view.GestureDetector(MainActivity.this,
						new android.view.GestureDetector.SimpleOnGestureListener() {
							@Override public boolean onDown(android.view.MotionEvent e) { return true; }
							@Override public boolean onSingleTapConfirmed(android.view.MotionEvent e) {
								if (exoPlayer.isPlaying()) {
									exoPlayer.pause();
									if (soundEpRef[0] != null) soundEpRef[0].pause();
									ivPauseCenter.setVisibility(View.VISIBLE);
								} else {
									exoPlayer.play();
									if (soundEpRef[0] != null) soundEpRef[0].play();
									ivPauseCenter.setVisibility(View.GONE);
								}
								return true;
							}
							@Override public boolean onDoubleTap(android.view.MotionEvent e) {
								if (triggerDoubleTapLike[0] != null) triggerDoubleTapLike[0].run();
								return true;
							}
						});
					aspectFrame.setOnTouchListener(new View.OnTouchListener() {
						@Override public boolean onTouch(View v, android.view.MotionEvent event) {
							return gd.onTouchEvent(event);
						}
					});

					videoSeekBar.setVisibility(View.VISIBLE);
					videoSeekBar.getProgressDrawable().setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
					final GradientDrawable sbThumb = new GradientDrawable();
					sbThumb.setShape(GradientDrawable.OVAL);
					sbThumb.setColor(Color.WHITE);
					sbThumb.setSize((int) (12 * d), (int) (12 * d));
					sbThumb.setAlpha(0);
					videoSeekBar.setThumb(sbThumb);
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
						videoSeekBar.setSplitTrack(false);
					}
					final boolean[] isSeeking = new boolean[]{false};
					videoSeekBar.setOnTouchListener(new View.OnTouchListener() {
						@Override public boolean onTouch(View v, android.view.MotionEvent ev) {
							if (v.getParent() != null) {
								v.getParent().requestDisallowInterceptTouchEvent(true);
							}
							return false;
						}
					});
					videoSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
						@Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
							if (fromUser) exoPlayer.seekTo(progress);
						}
						@Override public void onStartTrackingTouch(SeekBar sb) {
							isSeeking[0] = true;
							sbThumb.setAlpha(255);
							videoSeekBar.invalidate();
						}
						@Override public void onStopTrackingTouch(SeekBar sb) {
							isSeeking[0] = false;
							sbThumb.setAlpha(0);
							exoPlayer.seekTo(sb.getProgress());
							videoSeekBar.invalidate();
						}
					});
					final Runnable seekTick = new Runnable() {
						@Override public void run() {
							try {
								long dur = exoPlayer.getDuration();
								long cur = exoPlayer.getCurrentPosition();
								if (dur > 0 && !isSeeking[0]) {
									videoSeekBar.setMax((int) dur);
									videoSeekBar.setProgress((int) Math.max(0L, cur));
								}
								if (exoPlayer.isPlaying() && videoTex.isAvailable()) {
									android.graphics.Bitmap frameBmp = videoTex.getBitmap(32, 32);
									if (frameBmp != null) {
										ivAmbient.setImageBitmap(frameBmp);
									}
								}
							} catch (Exception ignored) {}
							if (page.getTag() == exoPlayer) {
								feedSeekHandler.postDelayed(this, 120);
							}
						}
					};
					feedSeekHandler.post(seekTick);
				} else if ("image".equals(mediaType) && !mediaUrl.isEmpty()) {
					final ArrayList<String> urls = new ArrayList<>();
					if (mediaUrl.trim().startsWith("[")) {
						try {
							org.json.JSONArray arr = new org.json.JSONArray(mediaUrl.trim());
							for (int i = 0; i < arr.length(); i++) {
								String u = arr.optString(i, "");
								if (!u.isEmpty()) urls.add(u);
							}
						} catch (Exception ignored) {}
					}
					if (urls.isEmpty()) urls.add(mediaUrl);

					ImageView ivAmbientImg = new ImageView(MainActivity.this);
					ivAmbientImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
					ivAmbientImg.setAlpha(0.45f);
					page.addView(ivAmbientImg, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
					Glide.with(MainActivity.this).load(urls.get(0)).override(24, 24).centerCrop().into(ivAmbientImg);

					if (urls.size() == 1) {
						ImageView ivPost = new ImageView(MainActivity.this);
						ivPost.setScaleType(ImageView.ScaleType.FIT_CENTER);
						page.addView(ivPost, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
						Glide.with(MainActivity.this).load(urls.get(0)).into(ivPost);
					} else {
						RecyclerView rvPhotos = new RecyclerView(MainActivity.this);
						rvPhotos.setLayoutManager(new LinearLayoutManager(MainActivity.this, LinearLayoutManager.HORIZONTAL, false));
						final PagerSnapHelper snap = new PagerSnapHelper();
						snap.attachToRecyclerView(rvPhotos);
						rvPhotos.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
							@NonNull @Override
							public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
								ImageView iv = new ImageView(parent.getContext());
								iv.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
								iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
								return new RecyclerView.ViewHolder(iv) {};
							}
							@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int p) {
								Glide.with(MainActivity.this).load(urls.get(p)).into((ImageView) h.itemView);
							}
							@Override public int getItemCount() { return urls.size(); }
						});
						page.addView(rvPhotos, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

						photoDotsRow.setVisibility(View.VISIBLE);
						final int accent = ThemeAccentHelper.getPrimaryColor(MainActivity.this);
						for (int i = 0; i < urls.size(); i++) {
							View dot = new View(MainActivity.this);
							int sz = (int) (6 * d);
							LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(sz, sz);
							if (i > 0) dLp.leftMargin = (int) (5 * d);
							dot.setLayoutParams(dLp);
							GradientDrawable dg = new GradientDrawable();
							dg.setShape(GradientDrawable.OVAL);
							dg.setColor(i == 0 ? accent : Color.parseColor("#4DFFFFFF"));
							dot.setBackground(dg);
							photoDotsRow.addView(dot);
						}
						rvPhotos.addOnScrollListener(new RecyclerView.OnScrollListener() {
							@Override public void onScrollStateChanged(@NonNull RecyclerView rv, int newState) {
								if (newState == RecyclerView.SCROLL_STATE_IDLE && rv.getLayoutManager() != null) {
									View sv = snap.findSnapView(rv.getLayoutManager());
									int p = sv != null ? rv.getLayoutManager().getPosition(sv) : 0;
									for (int k = 0; k < photoDotsRow.getChildCount(); k++) {
										GradientDrawable dg = new GradientDrawable();
										dg.setShape(GradientDrawable.OVAL);
										dg.setColor(k == p ? accent : Color.parseColor("#4DFFFFFF"));
										photoDotsRow.getChildAt(k).setBackground(dg);
									}
								}
							}
						});
					}
				} else {
					LinearLayout textStage = new LinearLayout(MainActivity.this);
					textStage.setGravity(Gravity.CENTER);
					textStage.setPadding((int) (28 * d), (int) (120 * d), (int) (28 * d), (int) (160 * d));
					textStage.setBackground(new GradientDrawable(
						GradientDrawable.Orientation.TOP_BOTTOM,
						new int[]{Color.parseColor("#181D29"), Color.parseColor("#0B0C10")}
					));
					TextView tvBody = new TextView(MainActivity.this);
					tvBody.setText(buildRichCaptionSpannable(caption, null, ""));
					tvBody.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());
					tvBody.setHighlightColor(Color.TRANSPARENT);
					tvBody.setTextColor(Color.WHITE);
					tvBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
					tvBody.setGravity(Gravity.CENTER);
					tvBody.setLineSpacing(5 * d, 1f);
					textStage.addView(tvBody);
					page.addView(textStage, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
				}

				// Bottom cinematic gradient scrim
				View bottomScrim = new View(MainActivity.this);
				bottomScrim.setBackground(new GradientDrawable(
					GradientDrawable.Orientation.BOTTOM_TOP,
					new int[]{Color.parseColor("#E6060912"), Color.parseColor("#990B1120"), Color.TRANSPARENT}
				));
				page.addView(bottomScrim, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (280 * d), Gravity.BOTTOM));

				// Bottom-left overlay: Dots + Author + Caption + SeekBar (with clean margins)
				LinearLayout bottomLeft = new LinearLayout(MainActivity.this);
				bottomLeft.setOrientation(LinearLayout.VERTICAL);
				bottomLeft.setPadding((int) (16 * d), 0, (int) (84 * d), (int) (106 * d));

				if (photoDotsRow.getVisibility() == View.VISIBLE) {
					LinearLayout.LayoutParams pdrLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
					pdrLp.bottomMargin = (int) (10 * d);
					photoDotsRow.setLayoutParams(pdrLp);
					bottomLeft.addView(photoDotsRow);
				}

				LinearLayout authorRow = new LinearLayout(MainActivity.this);
				authorRow.setOrientation(LinearLayout.HORIZONTAL);
				authorRow.setGravity(Gravity.CENTER_VERTICAL);

				final int sgIdx = findStoryGroupIndexForEmail(authorEmail);
				FrameLayout ringWrap = new FrameLayout(MainActivity.this);
				int ringSz = (int) (42 * d);
				LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ringSz, ringSz);
				rLp.rightMargin = (int) (10 * d);
				ringWrap.setLayoutParams(rLp);
				if (sgIdx >= 0) {
					boolean allViewed = isStoryGroupAllViewed(latestAllStoryGroups.get(sgIdx), viewedIds);
					GradientDrawable ringBg = new GradientDrawable();
					ringBg.setShape(GradientDrawable.OVAL);
					ringBg.setColor(Color.TRANSPARENT);
					ringBg.setStroke((int) (2 * d), Color.parseColor(allViewed ? "#64748B" : "#F97316"));
					ringWrap.setBackground(ringBg);
				}
				ImageView ivAv = new ImageView(MainActivity.this);
				int avSz = (int) (35 * d);
				ivAv.setLayoutParams(new FrameLayout.LayoutParams(avSz, avSz, Gravity.CENTER));
				ivAv.setScaleType(ImageView.ScaleType.CENTER_CROP);
				GradientDrawable avBg = new GradientDrawable();
				avBg.setShape(GradientDrawable.OVAL);
				avBg.setColor(Color.parseColor("#1B1E28"));
				ivAv.setBackground(avBg);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivAv.setClipToOutline(true);
				if (!authorAvatar.isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(MainActivity.this, authorAvatar, ivAv, R.drawable.ic_profile);
				else ivAv.setImageResource(R.drawable.ic_profile);
				ringWrap.addView(ivAv);
				authorRow.addView(ringWrap);

				LinearLayout nameCol = new LinearLayout(MainActivity.this);
				nameCol.setOrientation(LinearLayout.VERTICAL);
				TextView tvAuthor = new TextView(MainActivity.this);
				tvAuthor.setText(authorName);
				tvAuthor.setTextColor(Color.WHITE);
				tvAuthor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
				nameCol.addView(tvAuthor);
				TextView tvTime = new TextView(MainActivity.this);
				int viewsCount = (int) parseLongSafe(post.get("views_count"));
				tvTime.setText(("video".equals(mediaType) || "image".equals(mediaType)) ? (timeTxt + " • " + viewsCount + " tayangan") : timeTxt);
				tvTime.setTextColor(Color.parseColor("#CBD5E1"));
				tvTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
				nameCol.addView(tvTime);
				authorRow.addView(nameCol);

				View.OnClickListener profileOrStoryClick = new View.OnClickListener() {
					@Override public void onClick(View v) {
						boolean hasUnviewed = STORY_FEATURE_ENABLED && (sgIdx >= 0 && !isStoryGroupAllViewed(latestAllStoryGroups.get(sgIdx), viewedIds));
						if (hasUnviewed) {
							openConnectedStoryViewer(latestAllStoryGroups, sgIdx, latestHasMyStories);
						} else if (!authorEmail.isEmpty()) {
							Intent pi = new Intent(MainActivity.this, ProfileActivity.class);
							pi.putExtra("email", authorEmail);
							startActivity(pi);
						}
					}
				};
				ringWrap.setOnClickListener(profileOrStoryClick);
				nameCol.setOnClickListener(profileOrStoryClick);
				bottomLeft.addView(authorRow);

				if (!"text".equals(mediaType) && !caption.isEmpty()) {
					final TextView tvCap = new TextView(MainActivity.this);
					tvCap.setTextColor(Color.parseColor("#F1F5F9"));
					tvCap.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
					LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
					cLp.topMargin = (int) (8 * d);
					tvCap.setLayoutParams(cLp);

					tvCap.setMovementMethod(null);
					tvCap.setVerticalScrollBarEnabled(false);
					tvCap.setHorizontalScrollBarEnabled(false);
					tvCap.setHighlightColor(Color.TRANSPARENT);

					final boolean needsToggle = caption.length() > 70 || caption.contains("\n");
					final boolean[] isCapExpanded = new boolean[]{false};
					final String collapsedPreview = needsToggle
						? (caption.replace('\n', ' ').substring(0, Math.min(68, caption.length())).trim() + "... lebih banyak")
						: caption;

					final Runnable[] renderCapRef = new Runnable[]{null};
					final Runnable renderCapText = new Runnable() {
						@Override public void run() {
							if (!needsToggle) {
								tvCap.setMaxLines(3);
								tvCap.setText(buildRichCaptionSpannable(caption, null, ""));
								return;
							}
							String fullTxt = isCapExpanded[0] ? (caption + " ... lebih sedikit") : collapsedPreview;
							String suffix = isCapExpanded[0] ? "... lebih sedikit" : "... lebih banyak";
							android.text.SpannableString ss = buildRichCaptionSpannable(fullTxt, new Runnable() {
								@Override public void run() {
									isCapExpanded[0] = !isCapExpanded[0];
									if (renderCapRef[0] != null) renderCapRef[0].run();
								}
							}, suffix);
							tvCap.setMaxLines(isCapExpanded[0] ? 12 : 2);
							tvCap.setText(ss);
						}
					};
					renderCapRef[0] = renderCapText;
					renderCapText.run();
					tvCap.setOnTouchListener(new View.OnTouchListener() {
						@Override public boolean onTouch(View v, android.view.MotionEvent event) {
							if (event.getActionMasked() == android.view.MotionEvent.ACTION_UP) {
								CharSequence cs = tvCap.getText();
								if (cs instanceof android.text.Spanned && tvCap.getLayout() != null) {
									int x = (int) event.getX() - tvCap.getTotalPaddingLeft() + tvCap.getScrollX();
									int y = (int) event.getY() - tvCap.getTotalPaddingTop() + tvCap.getScrollY();
									int line = tvCap.getLayout().getLineForVertical(y);
									int off = tvCap.getLayout().getOffsetForHorizontal(line, x);
									android.text.style.ClickableSpan[] spans = ((android.text.Spanned) cs).getSpans(off, off, android.text.style.ClickableSpan.class);
									if (spans != null && spans.length > 0) {
										spans[0].onClick(tvCap);
										return true;
									}
								}
								if (needsToggle) {
									isCapExpanded[0] = !isCapExpanded[0];
									renderCapText.run();
									return true;
								}
							}
							return event.getActionMasked() == android.view.MotionEvent.ACTION_DOWN;
						}
					});
					bottomLeft.addView(tvCap);
				}

				if (videoSeekBar.getVisibility() == View.VISIBLE) {
					LinearLayout.LayoutParams vsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (30 * d));
					vsLp.topMargin = (int) (6 * d);
					videoSeekBar.setLayoutParams(vsLp);
					videoSeekBar.setPadding(0, (int) (8 * d), 0, (int) (8 * d));
					bottomLeft.addView(videoSeekBar);
				}
				page.addView(bottomLeft, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START));
				page.addView(ivDoubleTapHeart, new FrameLayout.LayoutParams((int) (88 * d), (int) (88 * d), Gravity.CENTER));

				// Right-side vertical Reels actions: Love (fill), Comment (fill), Bagikan, 3-dot (enlarged & spaced)
				LinearLayout rightActions = new LinearLayout(MainActivity.this);
				rightActions.setOrientation(LinearLayout.VERTICAL);
				rightActions.setGravity(Gravity.CENTER_HORIZONTAL);
				rightActions.setPadding(0, 0, (int) (14 * d), (int) (96 * d));

				final ImageView ivLike = new ImageView(MainActivity.this);
				ivLike.setLayoutParams(new LinearLayout.LayoutParams((int) (34 * d), (int) (34 * d)));
				ivLike.setImageResource(R.drawable.ic_love_fill);
				ivLike.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
				rightActions.addView(ivLike);

				final TextView tvLikes = new TextView(MainActivity.this);
				tvLikes.setText(String.valueOf(likes[0]));
				tvLikes.setTextColor(Color.WHITE);
				tvLikes.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
				LinearLayout.LayoutParams tlLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				tlLp.topMargin = (int) (4 * d);
				tlLp.bottomMargin = (int) (18 * d);
				tvLikes.setLayoutParams(tlLp);
				rightActions.addView(tvLikes);

				final boolean[] isLiked = new boolean[]{isPostLikedLocally(postId)};
				ivLike.setColorFilter(isLiked[0] ? Color.parseColor("#FB7185") : Color.WHITE, PorterDuff.Mode.SRC_IN);
				ivLike.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						isLiked[0] = !isLiked[0];
						setPostLikedLocally(postId, isLiked[0]);
						likes[0] = isLiked[0] ? (likes[0] + 1) : Math.max(0, likes[0] - 1);
						post.put("likes_count", likes[0]);
						ivLike.setColorFilter(isLiked[0] ? Color.parseColor("#FB7185") : Color.WHITE, PorterDuff.Mode.SRC_IN);
						tvLikes.setText(String.valueOf(likes[0]));
						FeedStorageConfig.updatePostLikesInSupabase(postId, likes[0]);
						if (isLiked[0] && !authorEmail.isEmpty()) {
							FeedStorageConfig.createFeedNotificationInSupabase(authorEmail, myEmail, "like", postId, "menyukai postingan Anda");
						}
					}
				});

				triggerDoubleTapLike[0] = new Runnable() {
					@Override public void run() {
						ivDoubleTapHeart.animate().cancel();
						ivDoubleTapHeart.setAlpha(1f);
						ivDoubleTapHeart.setScaleX(0.4f);
						ivDoubleTapHeart.setScaleY(0.4f);
						ivDoubleTapHeart.animate().scaleX(1.15f).scaleY(1.15f).setDuration(180).withEndAction(new Runnable() {
							@Override public void run() {
								ivDoubleTapHeart.animate().alpha(0f).scaleX(1.35f).scaleY(1.35f).setDuration(260).start();
							}
						}).start();
						if (!isLiked[0]) {
							isLiked[0] = true;
							setPostLikedLocally(postId, true);
							likes[0] = likes[0] + 1;
							post.put("likes_count", likes[0]);
							ivLike.setColorFilter(Color.parseColor("#FB7185"), PorterDuff.Mode.SRC_IN);
							tvLikes.setText(String.valueOf(likes[0]));
							FeedStorageConfig.updatePostLikesInSupabase(postId, likes[0]);
							if (!authorEmail.isEmpty()) {
								FeedStorageConfig.createFeedNotificationInSupabase(authorEmail, myEmail, "like", postId, "menyukai postingan Anda");
							}
						}
					}
				};

				ImageView ivComment = new ImageView(MainActivity.this);
				ivComment.setLayoutParams(new LinearLayout.LayoutParams((int) (33 * d), (int) (33 * d)));
				ivComment.setImageResource(R.drawable.ic_comment_fill);
				ivComment.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
				rightActions.addView(ivComment);

				final TextView tvCom = new TextView(MainActivity.this);
				tvCom.setText(String.valueOf((int) parseLongSafe(post.get("comments_count"))));
				tvCom.setTextColor(Color.WHITE);
				tvCom.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
				LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				tcLp.topMargin = (int) (4 * d);
				tcLp.bottomMargin = (int) (18 * d);
				tvCom.setLayoutParams(tcLp);
				rightActions.addView(tvCom);

				View.OnClickListener openCommentsClick = new View.OnClickListener() {
					@Override public void onClick(View v) { openPostCommentsSheet(postId, authorEmail, tvCom, post); }
				};
				ivComment.setOnClickListener(openCommentsClick);
				tvCom.setOnClickListener(openCommentsClick);

				ImageView ivShare = new ImageView(MainActivity.this);
				ivShare.setLayoutParams(new LinearLayout.LayoutParams((int) (32 * d), (int) (32 * d)));
				ivShare.setImageResource(R.drawable.ic_feed_share);
				ivShare.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
				rightActions.addView(ivShare);

				final TextView tvShare = new TextView(MainActivity.this);
				tvShare.setText(String.valueOf((int) parseLongSafe(post.get("shares_count"))));
				tvShare.setTextColor(Color.WHITE);
				tvShare.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
				LinearLayout.LayoutParams tsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				tsLp.topMargin = (int) (4 * d);
				tsLp.bottomMargin = (int) (16 * d);
				tvShare.setLayoutParams(tsLp);
				rightActions.addView(tvShare);

				View.OnClickListener shareClick = new View.OnClickListener() {
					@Override public void onClick(View v) {
						openSharePostToUserSheet(post, tvShare);
					}
				};
				ivShare.setOnClickListener(shareClick);
				tvShare.setOnClickListener(shareClick);

				if (canDelete) {
					TextView tvMenu = new TextView(MainActivity.this);
					tvMenu.setText("⋮");
					tvMenu.setGravity(Gravity.CENTER);
					tvMenu.setTextColor(Color.WHITE);
					tvMenu.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f);
					tvMenu.setLayoutParams(new LinearLayout.LayoutParams((int) (40 * d), (int) (36 * d)));
					tvMenu.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							final Dialog mDlg = new Dialog(MainActivity.this);
							mDlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
							LinearLayout box = new LinearLayout(MainActivity.this);
							box.setOrientation(LinearLayout.VERTICAL);
							box.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (14 * d));
							GradientDrawable bx = new GradientDrawable();
							bx.setColor(Color.parseColor("#141821"));
							bx.setCornerRadius(16 * d);
							box.setBackground(bx);
							TextView tvDel = new TextView(MainActivity.this);
							tvDel.setText("Hapus Postingan");
							tvDel.setTextColor(Color.parseColor("#F87171"));
							tvDel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
							tvDel.setPadding((int) (10 * d), (int) (10 * d), (int) (10 * d), (int) (10 * d));
							tvDel.setOnClickListener(new View.OnClickListener() {
								@Override public void onClick(View v2) {
									mDlg.dismiss();
									FeedStorageConfig.deletePostFromSupabase(postId, mediaUrl, new FeedStorageConfig.SupabasePostCallback() {
										@Override public void onSuccess() {
											DongflixToast.show(MainActivity.this, "Postingan dihapus");
											loadFeedPosts();
										}
										@Override public void onError(String message) {
											DongflixToast.show(MainActivity.this, message);
										}
									});
								}
							});
							box.addView(tvDel);
							mDlg.setContentView(box);
							if (mDlg.getWindow() != null) {
								mDlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
								mDlg.getWindow().setLayout((int) (240 * d), ViewGroup.LayoutParams.WRAP_CONTENT);
							}
							mDlg.show();
						}
					});
					rightActions.addView(tvMenu);
				}

				if (!effSoundUrl.isEmpty()) {
					FrameLayout discWrap = new FrameLayout(MainActivity.this);
					LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams((int) (42 * d), (int) (42 * d));
					dLp.topMargin = (int) (14 * d);
					discWrap.setLayoutParams(dLp);
					GradientDrawable vinylBg = new GradientDrawable();
					vinylBg.setShape(GradientDrawable.OVAL);
					vinylBg.setColor(Color.parseColor("#14161D"));
					vinylBg.setStroke((int) (2 * d), Color.parseColor("#4DFFFFFF"));
					discWrap.setBackground(vinylBg);

					ImageView ivDiscAv = new ImageView(MainActivity.this);
					ivDiscAv.setLayoutParams(new FrameLayout.LayoutParams((int) (24 * d), (int) (24 * d), Gravity.CENTER));
					ivDiscAv.setScaleType(ImageView.ScaleType.CENTER_CROP);
					GradientDrawable daBg = new GradientDrawable();
					daBg.setShape(GradientDrawable.OVAL);
					daBg.setColor(Color.parseColor("#1E293B"));
					ivDiscAv.setBackground(daBg);
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivDiscAv.setClipToOutline(true);
					if (!effSoundAvatar.isEmpty()) Glide.with(MainActivity.this).load(effSoundAvatar).circleCrop().into(ivDiscAv);
					else ivDiscAv.setImageResource(R.drawable.ic_profile);
					discWrap.addView(ivDiscAv);

					android.animation.ObjectAnimator spin = android.animation.ObjectAnimator.ofFloat(discWrap, "rotation", 0f, 360f);
					spin.setDuration(3500);
					spin.setRepeatCount(android.animation.ValueAnimator.INFINITE);
					spin.setInterpolator(new android.view.animation.LinearInterpolator());
					spin.start();

					discWrap.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							openSoundDetailsSheet(effSoundUrl, effSoundTitle, effSoundAvatar, post);
						}
					});
					rightActions.addView(discWrap);
				}

				page.addView(rightActions, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END));
			}

			@Override
			public int getItemCount() {
				return feedPostsList.size();
			}
		});
	}

	public void setGridViewHeightBasedOnChildren(final GridView gv, final int columns) {
		gv.post(new Runnable() {
			@Override
			public void run() {
				if (gv.getAdapter() == null || gv.getAdapter().getCount() == 0) return;
				int items = gv.getAdapter().getCount();
				int rows = (int) Math.ceil((double) items / columns);
				float d = getResources().getDisplayMetrics().density;
				int hGap = (int) (12 * d), vGap = (int) (16 * d), padBot = (int) (16 * d);
				int colW = (gv.getWidth() - gv.getPaddingLeft() - gv.getPaddingRight() - (hGap * (columns - 1))) / columns;
				View itemV = gv.getAdapter().getView(0, null, gv);
				itemV.measure(View.MeasureSpec.makeMeasureSpec(colW, View.MeasureSpec.EXACTLY),
					View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
				ViewGroup.LayoutParams lp = gv.getLayoutParams();
				lp.height = (itemV.getMeasuredHeight() * rows) + (vGap * Math.max(0, rows - 1)) + padBot;
				gv.setLayoutParams(lp);
				gv.requestLayout();
			}
		});
	}

	public class JelajahiGridAdapter extends RecyclerView.Adapter<JelajahiGridAdapter.ViewHolder> {
		private static final int VIEW_TYPE_ITEM = 0;
		private static final int VIEW_TYPE_LOADER = 1;
		private final ArrayList<HashMap<String, Object>> data;
		public JelajahiGridAdapter(ArrayList<HashMap<String, Object>> arr) { this.data = arr; }
		@Override
		public int getItemViewType(int position) {
			if (position >= 0 && position < data.size() && data.get(position) != null
					&& Boolean.TRUE.equals(data.get(position).get("is_paging_loader"))) {
				return VIEW_TYPE_LOADER;
			}
			return VIEW_TYPE_ITEM;
		}
		@NonNull @Override
		public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
			float d = parent.getResources().getDisplayMetrics().density;
			if (viewType == VIEW_TYPE_LOADER) {
				FrameLayout box = new FrameLayout(parent.getContext());
				box.setLayoutParams(new RecyclerView.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
				box.setPadding(0, (int) (14 * d), 0, (int) (20 * d));
				ProgressBar pb = new ProgressBar(parent.getContext());
				int sz = (int) (24 * d);
				FrameLayout.LayoutParams pLp = new FrameLayout.LayoutParams(sz, sz);
				pLp.gravity = Gravity.CENTER;
				pb.setLayoutParams(pLp);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
					pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#3B82F6")));
				}
				box.addView(pb);
				return new ViewHolder(box);
			}
			View v = getLayoutInflater().inflate(R.layout.custom_anime, parent, false);
			RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			int halfGap = (int) (4 * d);
			lp.setMargins(halfGap, 0, halfGap, (int) (14 * d));
			v.setLayoutParams(lp);
			applyGoogleSansRegularRecursive(v);
			return new ViewHolder(v);
		}
		@Override
		public void onBindViewHolder(@NonNull ViewHolder holder, int pos) {
			if (getItemViewType(pos) == VIEW_TYPE_LOADER) return;
			View v = holder.itemView;
			float d = v.getResources().getDisplayMetrics().density;
			TextView tvTitle = v.findViewById(R.id.text_title);
			TextView tvStatus = v.findViewById(R.id.text_status);
			TextView tvEp = v.findViewById(R.id.text_episode);
			if (tvTitle != null) {
				tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
				tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
				tvTitle.setIncludeFontPadding(false);
			}
			if (tvStatus != null) tvStatus.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			if (tvEp != null) tvEp.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			ImageView imgCover = v.findViewById(R.id.img_cover);
			View view2 = v.findViewById(R.id.view2);
			final HashMap<String, Object> item = data.get(pos);
			if (item == null) return;
			if (item.containsKey("is_loading")) {
				if (tvTitle != null) { tvTitle.setText(""); tvTitle.setBackground(createMainShimmerDrawable(8 * d)); }
				if (tvStatus != null) { tvStatus.setText(""); tvStatus.setBackground(createMainShimmerDrawable(50f)); }
				if (tvEp != null) { tvEp.setText(""); tvEp.setBackground(createMainShimmerDrawable(6 * d)); }
				if (imgCover != null) { imgCover.setImageResource(android.R.color.transparent); imgCover.setBackground(createMainShimmerDrawable(16 * d)); }
				if (view2 != null) view2.setVisibility(View.GONE);
				v.setOnClickListener(null);
			} else {
				if (imgCover != null) imgCover.setBackgroundColor(Color.TRANSPARENT);
				if (tvTitle != null) {
					tvTitle.setBackgroundColor(Color.TRANSPARENT);
					tvTitle.setIncludeFontPadding(false);
					tvTitle.setText(cleanText(safeStr(item, "title", "")));
				}
				if (tvEp != null) { tvEp.setVisibility(View.VISIBLE); tvEp.setBackgroundColor(Color.TRANSPARENT); tvEp.setText(safeStr(item, "episode", "")); }
				if (view2 != null) {
					view2.setVisibility(View.VISIBLE);
					view2.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
						new int[]{Color.parseColor("#E60B0C10"), Color.parseColor("#800B0C10"), Color.TRANSPARENT}));
				}
				if (tvStatus != null) {
					GradientDrawable badge = new GradientDrawable();
					badge.setCornerRadius(50f);
					badge.setColor(0xB33B82F6);
					tvStatus.setBackground(badge);
					tvStatus.setText(safeStr(item, "status", ""));
				}
				String cov = normalizeCoverUrl(safeStr(item, "cover", ""));
				if (imgCover != null && !cov.isEmpty() && !isFinishing() && !isDestroyed()) {
					Glide.with(MainActivity.this).load(Uri.parse(cov)).into(imgCover);
				}
				v.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View view) { openDetailBySlug(safeStr(item, "slug", ""), item); }
				});
			}
		}
		@Override public int getItemCount() { return data.size(); }
		class ViewHolder extends RecyclerView.ViewHolder { ViewHolder(@NonNull View v) { super(v); } }

		private String resolveContinueWatchingImageUrl(HashMap<String, Object> item) {
			if (item == null) return "";
			String banner = normalizeCoverUrl(safeStr(item, "banner", ""));
			if (banner.isEmpty()) banner = normalizeCoverUrl(safeStr(item, "bannerUrl", ""));
			if (banner.isEmpty()) banner = normalizeCoverUrl(safeStr(item, "banner_url", ""));
			if (!banner.isEmpty()) return banner;

			String slug = safeStr(item, "slug", "");
			if (!slug.isEmpty() && fullCatalogList != null) {
				for (HashMap<String, Object> cat : fullCatalogList) {
					if (cat != null && slug.equalsIgnoreCase(safeStr(cat, "slug", ""))) {
						String catBanner = normalizeCoverUrl(safeStr(cat, "banner", ""));
						if (catBanner.isEmpty()) catBanner = normalizeCoverUrl(safeStr(cat, "bannerUrl", ""));
						if (catBanner.isEmpty()) catBanner = normalizeCoverUrl(safeStr(cat, "banner_url", ""));
						if (!catBanner.isEmpty()) return catBanner;
						break;
					}
				}
			}
			String cov = normalizeCoverUrl(safeStr(item, "cover", ""));
			if (!cov.isEmpty()) return cov;
			return normalizeCoverUrl(safeStr(item, "poster", ""));
		}
	}

	public class ContinueWatchingAdapter extends RecyclerView.Adapter<ContinueWatchingAdapter.ViewHolder> {
		private final ArrayList<HashMap<String, Object>> data;
		public ContinueWatchingAdapter(ArrayList<HashMap<String, Object>> arr) { this.data = arr; }
		@NonNull @Override
		public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
			float d = parent.getResources().getDisplayMetrics().density;
			FrameLayout card = new FrameLayout(parent.getContext());
			RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams((int) (196 * d), (int) (104 * d));
			lp.rightMargin = (int) (10 * d);
			card.setLayoutParams(lp);
			GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
				new int[]{Color.parseColor("#071830"), Color.parseColor("#0C2847")});
			bg.setCornerRadius(14 * d);
			card.setBackground(bg);
			card.setClipToOutline(true);
			ImageView thumb = new ImageView(parent.getContext());
			thumb.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
			thumb.setAlpha(0.75f);
			thumb.setTag("thumb");
			card.addView(thumb);
			View scrim = new View(parent.getContext());
			scrim.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
				new int[]{Color.parseColor("#E6030A14"), Color.parseColor("#55030A14"), Color.TRANSPARENT}));
			card.addView(scrim);
			TextView tvRemaining = new TextView(parent.getContext());
			FrameLayout.LayoutParams remLp = new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END
			);
			remLp.setMargins((int) (8 * d), (int) (7 * d), (int) (8 * d), 0);
			tvRemaining.setLayoutParams(remLp);
			tvRemaining.setPadding((int) (9 * d), (int) (3 * d), (int) (9 * d), (int) (3 * d));
			tvRemaining.setTextColor(Color.WHITE);
			tvRemaining.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
			tvRemaining.setTypeface(FontHelper.getMedium(parent.getContext()), Typeface.NORMAL);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				tvRemaining.setFontFeatureSettings("tnum");
			}
			tvRemaining.setMaxLines(1);
			tvRemaining.setEllipsize(TextUtils.TruncateAt.END);
			GradientDrawable remBg = new GradientDrawable();
			remBg.setColor(Color.parseColor("#BF0A0E17"));
			remBg.setCornerRadius(100f);
			tvRemaining.setBackground(remBg);
			tvRemaining.setTag("remaining");
			card.addView(tvRemaining);
			LinearLayout col = new LinearLayout(parent.getContext());
			col.setOrientation(LinearLayout.VERTICAL);
			col.setPadding((int) (11 * d), (int) (8 * d), (int) (11 * d), (int) (8 * d));
			col.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
			TextView tvTitle = new TextView(parent.getContext());
			tvTitle.setTextColor(Color.WHITE);
			tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			tvTitle.setTypeface(FontHelper.getSemiBold(parent.getContext()), Typeface.NORMAL);
			tvTitle.setSingleLine(true);
			tvTitle.setMaxLines(1);
			tvTitle.setEllipsize(TextUtils.TruncateAt.END);
			tvTitle.setTag("title");
			TextView tvEp = new TextView(parent.getContext());
			tvEp.setTextColor(Color.parseColor("#CBD5E1"));
			tvEp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
			tvEp.setTypeface(FontHelper.getMedium(parent.getContext()), Typeface.NORMAL);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				tvEp.setFontFeatureSettings("tnum");
			}
			tvEp.setMaxLines(1);
			tvEp.setEllipsize(TextUtils.TruncateAt.END);
			tvEp.setTag("ep");
			col.addView(tvTitle);
			col.addView(tvEp);
			card.addView(col);
			FrameLayout barTrack = new FrameLayout(parent.getContext());
			barTrack.setLayoutParams(new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, Math.max(2, (int) (2 * d)), Gravity.BOTTOM | Gravity.START
			));
			barTrack.setBackgroundColor(Color.parseColor("#26FFFFFF"));
			View barFill = new View(parent.getContext());
			barFill.setLayoutParams(new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT));
			barFill.setBackgroundColor(Color.parseColor("#38BDF8"));
			barFill.setTag("bar_fill");
			barTrack.addView(barFill);
			card.addView(barTrack);
			return new ViewHolder(card);
		}
		@Override
		public void onBindViewHolder(@NonNull ViewHolder holder, int pos) {
			final HashMap<String, Object> item = data.get(pos);
			if (item == null) return;
			ImageView thumb = holder.itemView.findViewWithTag("thumb");
			TextView tvRemaining = holder.itemView.findViewWithTag("remaining");
			TextView tvTitle = holder.itemView.findViewWithTag("title");
			TextView tvEp = holder.itemView.findViewWithTag("ep");
			final View barFill = holder.itemView.findViewWithTag("bar_fill");
			String epRaw = safeStr(item, "episode", "1").trim();
			String cov = resolveContinueWatchingImageUrl(item);
			if (tvRemaining != null) tvRemaining.setText(formatRemainingMinutesText(item));
			if (tvTitle != null) tvTitle.setText(cleanText(safeStr(item, "title", "Donghua")));
			if (tvEp != null) tvEp.setText(epRaw.toUpperCase(Locale.US).startsWith("EP") ? epRaw.toUpperCase(Locale.US) : "EP " + epRaw);
			if (thumb != null && !cov.isEmpty() && !isFinishing() && !isDestroyed()) {
				Glide.with(MainActivity.this).load(Uri.parse(cov)).into(thumb);
			}
			final long posMs = parseLongSafe(item.get("positionMs"));
			final long durMs = parseLongSafe(item.get("durationMs"));
			if (barFill != null && barFill.getParent() instanceof View) {
				final View parentTrack = (View) barFill.getParent();
				parentTrack.post(new Runnable() {
					@Override
					public void run() {
						int totalW = parentTrack.getWidth();
						if (totalW <= 0) return;
						float d = barFill.getResources().getDisplayMetrics().density;
						int fillW;
						if (durMs > 0L && posMs > 0L) {
							float ratio = Math.max(0f, Math.min(1f, (float) posMs / (float) durMs));
							fillW = Math.max(Math.round(6 * d), Math.round(totalW * ratio));
						} else if (durMs > 0L && posMs <= 0L) {
							fillW = 0;
						} else {
							fillW = totalW / 2;
						}
						FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(fillW, ViewGroup.LayoutParams.MATCH_PARENT);
						lp.leftMargin = 0;
						barFill.setLayoutParams(lp);
					}
				});
			}
			holder.itemView.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) { openWatchBySlug(safeStr(item, "slug", "")); }
			});
		}
		@Override public int getItemCount() { return data.size(); }
		class ViewHolder extends RecyclerView.ViewHolder { ViewHolder(@NonNull View v) { super(v); } }

		private String resolveContinueWatchingImageUrl(HashMap<String, Object> item) {
			if (item == null) return "";
			String banner = normalizeCoverUrl(safeStr(item, "banner", ""));
			if (banner.isEmpty()) banner = normalizeCoverUrl(safeStr(item, "bannerUrl", ""));
			if (banner.isEmpty()) banner = normalizeCoverUrl(safeStr(item, "banner_url", ""));
			if (!banner.isEmpty()) return banner;

			String slug = safeStr(item, "slug", "");
			if (!slug.isEmpty() && fullCatalogList != null) {
				for (HashMap<String, Object> cat : fullCatalogList) {
					if (cat != null && slug.equalsIgnoreCase(safeStr(cat, "slug", ""))) {
						String catBanner = normalizeCoverUrl(safeStr(cat, "banner", ""));
						if (catBanner.isEmpty()) catBanner = normalizeCoverUrl(safeStr(cat, "bannerUrl", ""));
						if (catBanner.isEmpty()) catBanner = normalizeCoverUrl(safeStr(cat, "banner_url", ""));
						if (!catBanner.isEmpty()) return catBanner;
						break;
					}
				}
			}
			String cov = normalizeCoverUrl(safeStr(item, "cover", ""));
			if (!cov.isEmpty()) return cov;
			return normalizeCoverUrl(safeStr(item, "poster", ""));
		}
	}

	public class HorizontalPosterAdapter extends RecyclerView.Adapter<HorizontalPosterAdapter.ViewHolder> {
		private final ArrayList<HashMap<String, Object>> data;
		private final int cardWidthDp, cardHeightDp;
		private final boolean showRankBadge;
		public HorizontalPosterAdapter(ArrayList<HashMap<String, Object>> arr, int wDp, int hDp) {
			this(arr, wDp, hDp, false);
		}
		public HorizontalPosterAdapter(ArrayList<HashMap<String, Object>> arr, int wDp, int hDp, boolean showRankBadge) {
			this.data = arr;
			this.cardWidthDp = wDp;
			this.cardHeightDp = hDp;
			this.showRankBadge = showRankBadge;
		}
		@Override
		public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
			float d = parent.getResources().getDisplayMetrics().density;
			int wPx = (int) (cardWidthDp * d), hPx = (int) (cardHeightDp * d);
			LinearLayout root = new LinearLayout(parent.getContext());
			root.setOrientation(LinearLayout.VERTICAL);
			RecyclerView.LayoutParams rlp = new RecyclerView.LayoutParams(wPx, ViewGroup.LayoutParams.WRAP_CONTENT);
			rlp.rightMargin = (int) (10 * d);
			root.setLayoutParams(rlp);
			CardView card = new CardView(parent.getContext());
			card.setLayoutParams(new LinearLayout.LayoutParams(wPx, hPx));
			card.setRadius(16 * d);
			card.setCardElevation(0f);
			card.setCardBackgroundColor(Color.parseColor("#111318"));
			FrameLayout overlay = new FrameLayout(parent.getContext());
			overlay.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			ImageView imgCover = new ImageView(parent.getContext());
			imgCover.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
			imgCover.setScaleType(ImageView.ScaleType.CENTER_CROP);
			imgCover.setTag("img_cover");
			overlay.addView(imgCover);
			View scrim = new View(parent.getContext());
			scrim.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (60 * d), Gravity.BOTTOM));
			scrim.setTag("bottom_scrim");
			overlay.addView(scrim);
			LinearLayout topRow = new LinearLayout(parent.getContext());
			topRow.setOrientation(LinearLayout.HORIZONTAL);
			topRow.setGravity(Gravity.CENTER_VERTICAL);
			FrameLayout.LayoutParams trLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START);
			trLp.setMargins((int) (8 * d), (int) (8 * d), (int) (8 * d), 0);
			topRow.setLayoutParams(trLp);

			TextView tvStatus = new TextView(parent.getContext());
			tvStatus.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
			tvStatus.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));
			tvStatus.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
			tvStatus.setTextColor(Color.WHITE);
			tvStatus.setMaxLines(1);
			tvStatus.setTag("text_status");
			topRow.addView(tvStatus);

			TextView tvRank = new TextView(parent.getContext());
			LinearLayout.LayoutParams rkLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			rkLp.leftMargin = (int) (5 * d);
			tvRank.setLayoutParams(rkLp);
			tvRank.setPadding((int) (7 * d), (int) (3 * d), (int) (7 * d), (int) (3 * d));
			tvRank.setTypeface(FontHelper.getBold(parent.getContext()), Typeface.BOLD);
			tvRank.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				tvRank.setFontFeatureSettings("tnum");
			}
			tvRank.setTextColor(Color.WHITE);
			tvRank.setMaxLines(1);
			tvRank.setVisibility(View.GONE);
			tvRank.setTag("text_rank");
			topRow.addView(tvRank);

			overlay.addView(topRow);
			TextView tvEp = new TextView(parent.getContext());
			FrameLayout.LayoutParams eLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START);
			eLp.setMargins((int) (9 * d), 0, (int) (9 * d), (int) (8 * d));
			tvEp.setLayoutParams(eLp);
			tvEp.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvEp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
			tvEp.setTextColor(Color.WHITE);
			tvEp.setMaxLines(1);
			tvEp.setEllipsize(TextUtils.TruncateAt.END);
			tvEp.setTag("text_episode");
			overlay.addView(tvEp);
			card.addView(overlay);
			root.addView(card);
			TextView tvTitle = new TextView(parent.getContext());
			LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT
			);
			tLp.topMargin = (int) (7 * d);
			tvTitle.setLayoutParams(tLp);
			tvTitle.setTypeface(FontHelper.getRegular(parent.getContext()), Typeface.NORMAL);
			tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			tvTitle.setTextColor(Color.WHITE);
			tvTitle.setIncludeFontPadding(false);
			tvTitle.setLineSpacing(0f, 1.15f);
			tvTitle.setMinLines(2);
			tvTitle.setMaxLines(2);
			tvTitle.setEllipsize(TextUtils.TruncateAt.END);
			tvTitle.setTag("text_title");
			root.addView(tvTitle);
			applyGoogleSansRegularRecursive(root);
			return new ViewHolder(root);
		}
		private GradientDrawable cachedScrimDrawable;
		private GradientDrawable cachedStatusBadge;
		@Override
		public void onBindViewHolder(ViewHolder holder, final int pos) {
			View v = holder.itemView;
			float d = v.getResources().getDisplayMetrics().density;
			if (v.getLayoutParams() instanceof RecyclerView.LayoutParams) {
				RecyclerView.LayoutParams rlp = (RecyclerView.LayoutParams) v.getLayoutParams();
				rlp.rightMargin = (pos == data.size() - 1) ? 0 : (int) (10 * d);
				v.setLayoutParams(rlp);
			}
			ImageView imgCover = v.findViewWithTag("img_cover");
			View scrim = v.findViewWithTag("bottom_scrim");
			TextView tvStatus = v.findViewWithTag("text_status");
			TextView tvRank = v.findViewWithTag("text_rank");
			TextView tvEp = v.findViewWithTag("text_episode");
			TextView tvTitle = v.findViewWithTag("text_title");
			final HashMap<String, Object> item = data.get(pos);
			if (item == null) return;
			if (item.containsKey("is_loading")) {
				if (imgCover != null) { imgCover.setImageResource(android.R.color.transparent); imgCover.setBackground(createMainShimmerDrawable(16 * d)); }
				if (scrim != null) scrim.setVisibility(View.GONE);
				if (tvStatus != null) { tvStatus.setText(""); tvStatus.setVisibility(View.INVISIBLE); }
				if (tvRank != null) { tvRank.setText(""); tvRank.setVisibility(View.GONE); }
				if (tvEp != null) { tvEp.setText(""); tvEp.setVisibility(View.INVISIBLE); }
				if (tvTitle != null) {
					tvTitle.setText("");
					tvTitle.setMinHeight((int) (36 * d));
					tvTitle.setBackground(createMainShimmerDrawable(8 * d));
				}
				v.setOnClickListener(null);
			} else {
				if (imgCover != null) imgCover.setBackgroundColor(Color.TRANSPARENT);
				if (scrim != null) {
					scrim.setVisibility(View.VISIBLE);
					if (cachedScrimDrawable == null) {
						cachedScrimDrawable = new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
							new int[]{Color.parseColor("#E60B0C10"), Color.parseColor("#800B0C10"), Color.TRANSPARENT});
					}
					scrim.setBackground(cachedScrimDrawable);
				}
				if (tvStatus != null) {
					tvStatus.setVisibility(View.VISIBLE);
					if (cachedStatusBadge == null) {
						cachedStatusBadge = new GradientDrawable();
						cachedStatusBadge.setCornerRadius(100f);
					}
					cachedStatusBadge.setColor(ThemeAccentHelper.getPrimaryColorAlpha(MainActivity.this, 0xB3));
					tvStatus.setBackground(cachedStatusBadge);
					tvStatus.setText(safeStr(item, "status", ""));
				}
				if (tvRank != null) {
					if (showRankBadge) {
						styleRankBadge(tvRank, pos + 1, d);
					} else {
						tvRank.setVisibility(View.GONE);
					}
				}
				if (tvEp != null) { tvEp.setVisibility(View.VISIBLE); tvEp.setText(safeStr(item, "episode", "")); }
				if (tvTitle != null) {
					tvTitle.setMinHeight(0);
					tvTitle.setBackgroundColor(Color.TRANSPARENT);
					tvTitle.setText(cleanText(safeStr(item, "title", "")));
				}
				String cov = normalizeCoverUrl(safeStr(item, "cover", ""));
				if (imgCover != null && !cov.isEmpty() && !isFinishing() && !isDestroyed()) {
					Glide.with(MainActivity.this).load(Uri.parse(cov)).into(imgCover);
				}
				v.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View view) { openDetailBySlug(safeStr(item, "slug", ""), item); }
				});
			}
		}
		@Override public int getItemCount() { return data.size(); }
		public class ViewHolder extends RecyclerView.ViewHolder { public ViewHolder(View v) { super(v); } }
	}

	public class PustakaListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
		private final ArrayList<HashMap<String, Object>> data;
		private final int mode;
		public PustakaListAdapter(ArrayList<HashMap<String, Object>> arr, int mode, String sectionLabel) {
			this.data = arr;
			this.mode = mode;
		}
		@NonNull @Override
		public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
			float d = parent.getResources().getDisplayMetrics().density;
			View v = getLayoutInflater().inflate(R.layout.custom_anime, parent, false);
			RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			int halfGap = (int) (4 * d);
			lp.setMargins(halfGap, 0, halfGap, (int) (14 * d));
			v.setLayoutParams(lp);
			applyGoogleSansRegularRecursive(v);
			return new ItemViewHolder(v);
		}
		@Override
		public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
			final HashMap<String, Object> item = data.get(pos);
			if (item == null) return;
			View v = holder.itemView;
			ImageView imgCover = v.findViewById(R.id.img_cover);
			View view2 = v.findViewById(R.id.view2);
			TextView tvStatus = v.findViewById(R.id.text_status);
			TextView tvEp = v.findViewById(R.id.text_episode);
			TextView tvTitle = v.findViewById(R.id.text_title);

			if (tvStatus != null) tvStatus.setVisibility(View.GONE);
			if (view2 != null) {
				view2.setVisibility(View.VISIBLE);
				view2.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
					new int[]{Color.parseColor("#E60B0C10"), Color.parseColor("#800B0C10"), Color.TRANSPARENT}));
			}
			final String title = cleanText(safeStr(item, "title", mode == 2 ? "Video Offline" : "Donghua"));
			if (tvTitle != null) {
				tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
				tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
				tvTitle.setIncludeFontPadding(false);
				tvTitle.setText(title);
			}
			if (tvEp != null) {
				String ep = safeStr(item, "episode", "");
				if (ep.isEmpty()) {
					tvEp.setVisibility(View.GONE);
				} else {
					tvEp.setVisibility(View.VISIBLE);
					tvEp.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
					tvEp.setText(ep);
				}
			}

			if (mode == 2) {
				final String cov = normalizeCoverUrl(safeStr(item, "cover", ""));
				if (imgCover != null) {
					if (!cov.isEmpty() && !isFinishing() && !isDestroyed()) {
						Glide.with(MainActivity.this).load(Uri.parse(cov)).placeholder(R.drawable.default_image).error(R.drawable.default_image).into(imgCover);
					} else {
						imgCover.setImageResource(R.drawable.default_image);
					}
				}
				@SuppressWarnings("unchecked")
				final ArrayList<HashMap<String, Object>> episodes =
					item.get("episodes") instanceof ArrayList ? (ArrayList<HashMap<String, Object>>) item.get("episodes") : new ArrayList<HashMap<String, Object>>();
				v.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View view) {
						showDownloadedEpisodesBottomSheet(title, cov, episodes);
					}
				});
			} else {
				String cov = normalizeCoverUrl(safeStr(item, "cover", ""));
				if (cov.isEmpty()) cov = normalizeCoverUrl(safeStr(item, "poster", ""));
				if (imgCover != null && !cov.isEmpty() && !isFinishing() && !isDestroyed()) {
					Glide.with(MainActivity.this).load(Uri.parse(cov)).into(imgCover);
				}
				final String slug = safeStr(item, "slug", "");
				boolean isSel = isPustakaSelectionMode && !slug.isEmpty() && selectedPustakaSlugs.contains(slug);
				float d = v.getResources().getDisplayMetrics().density;
				if (isSel) {
					GradientDrawable selBg = new GradientDrawable();
					selBg.setColor(Color.parseColor("#1A3B82F6"));
					selBg.setCornerRadius(12 * d);
					selBg.setStroke(Math.max(2, (int) (2 * d)), ThemeAccentHelper.getPrimaryColor(MainActivity.this));
					v.setBackground(selBg);
				} else {
					v.setBackgroundColor(Color.TRANSPARENT);
				}
				v.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View view) {
						if (isPustakaSelectionMode) {
							if (!slug.isEmpty()) {
								if (selectedPustakaSlugs.contains(slug)) selectedPustakaSlugs.remove(slug);
								else selectedPustakaSlugs.add(slug);
								if (selectedPustakaSlugs.isEmpty()) {
									exitPustakaSelectionMode();
								} else {
									updatePustakaSelectionHeader();
									notifyDataSetChanged();
								}
							}
							return;
						}
						openDetailBySlug(slug, item);
					}
				});
				v.setOnLongClickListener(new View.OnLongClickListener() {
					@Override
					public boolean onLongClick(View view) {
						if (!isPustakaSelectionMode) {
							enterPustakaSelectionMode(slug);
						} else if (!slug.isEmpty()) {
							if (selectedPustakaSlugs.contains(slug)) selectedPustakaSlugs.remove(slug);
							else selectedPustakaSlugs.add(slug);
							updatePustakaSelectionHeader();
							notifyDataSetChanged();
						}
						return true;
					}
				});
			}
		}
		@Override public int getItemCount() { return data.size(); }
		class ItemViewHolder extends RecyclerView.ViewHolder { ItemViewHolder(@NonNull View v) { super(v); } }
	}

	public class Gridview1Adapter extends BaseAdapter {
		ArrayList<HashMap<String, Object>> data;
		private GradientDrawable cachedScrim;
		private GradientDrawable cachedBadge;
		public Gridview1Adapter(ArrayList<HashMap<String, Object>> arr) { this.data = arr; }
		@Override public int getCount() { return data.size(); }
		@Override public HashMap<String, Object> getItem(int idx) { return data.get(idx); }
		@Override public long getItemId(int idx) { return idx; }
		private class GridHolder {
			TextView tvTitle, tvStatus, tvEp;
			ImageView imgCover;
			View view2;
		}
		@Override
		public View getView(final int pos, View convertView, ViewGroup parent) {
			View v = convertView;
			GridHolder h;
			if (v == null) {
				v = getLayoutInflater().inflate(R.layout.custom_anime, parent, false);
				applyGoogleSansRegularRecursive(v);
				h = new GridHolder();
				h.tvTitle = v.findViewById(R.id.text_title);
				h.tvStatus = v.findViewById(R.id.text_status);
				h.tvEp = v.findViewById(R.id.text_episode);
				h.imgCover = v.findViewById(R.id.img_cover);
				h.view2 = v.findViewById(R.id.view2);
				v.setTag(h);
			} else {
				h = (GridHolder) v.getTag();
			}
			float d = v.getResources().getDisplayMetrics().density;
			HashMap<String, Object> item = data.get(pos);
			if (item != null && item.containsKey("is_loading")) {
				if (h.tvTitle != null) { h.tvTitle.setText(""); h.tvTitle.setBackground(createMainShimmerDrawable(8 * d)); }
				if (h.tvStatus != null) { h.tvStatus.setText(""); h.tvStatus.setBackground(createMainShimmerDrawable(50f)); }
				if (h.tvEp != null) { h.tvEp.setText(""); h.tvEp.setBackground(createMainShimmerDrawable(6 * d)); }
				if (h.imgCover != null) { h.imgCover.setImageResource(android.R.color.transparent); h.imgCover.setBackground(createMainShimmerDrawable(16 * d)); }
				if (h.view2 != null) h.view2.setVisibility(View.GONE);
			} else {
				if (h.imgCover != null) h.imgCover.setBackgroundColor(Color.TRANSPARENT);
				if (h.tvTitle != null) {
					h.tvTitle.setBackgroundColor(Color.TRANSPARENT);
					h.tvTitle.setIncludeFontPadding(false);
					h.tvTitle.setText(cleanText(safeStr(item, "title", "")));
				}
				if (h.tvEp != null) { h.tvEp.setVisibility(View.VISIBLE); h.tvEp.setBackgroundColor(Color.TRANSPARENT); h.tvEp.setText(safeStr(item, "episode", "")); }
				if (h.view2 != null) {
					h.view2.setVisibility(View.VISIBLE);
					if (cachedScrim == null) {
						cachedScrim = new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
							new int[]{Color.parseColor("#E60B0C10"), Color.parseColor("#800B0C10"), Color.TRANSPARENT});
					}
					h.view2.setBackground(cachedScrim);
				}
				if (h.tvStatus != null) {
					if (cachedBadge == null) {
						cachedBadge = new GradientDrawable();
						cachedBadge.setCornerRadius(50f);
						cachedBadge.setColor(0xB33B82F6);
					}
					h.tvStatus.setBackground(cachedBadge);
					h.tvStatus.setText(safeStr(item, "status", ""));
				}
				String cov = normalizeCoverUrl(safeStr(item, "cover", ""));
				if (h.imgCover != null && !cov.isEmpty() && !isFinishing() && !isDestroyed()) {
					Glide.with(MainActivity.this).load(Uri.parse(cov)).into(h.imgCover);
				}
			}
			return v;
		}
	}

	public class ListPopularAdapter extends RecyclerView.Adapter<ListPopularAdapter.ViewHolder> {
		ArrayList<HashMap<String, Object>> data;
		private GradientDrawable cachedBadge;
		public ListPopularAdapter(ArrayList<HashMap<String, Object>> arr) { this.data = arr; }
		@Override
		public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
			View v = getLayoutInflater().inflate(R.layout.item_popular_donghua, parent, false);
			v.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
			applyGoogleSansRegularRecursive(v);
			return new ViewHolder(v);
		}
		@Override
		public void onBindViewHolder(ViewHolder holder, final int pos) {
			View v = holder.itemView;
			float d = v.getResources().getDisplayMetrics().density;
			final HashMap<String, Object> item = data.get(pos);
			if (item == null) return;
			if (item.containsKey("is_loading")) {
				if (holder.tvTitle != null) { holder.tvTitle.setText(""); holder.tvTitle.setBackground(createMainShimmerDrawable(100f)); }
				if (holder.tvDesc != null) { holder.tvDesc.setText(""); holder.tvDesc.setBackground(createMainShimmerDrawable(6 * d)); }
				if (holder.tvGenre != null) { holder.tvGenre.setText(""); holder.tvGenre.setBackground(createMainShimmerDrawable(6 * d)); }
				if (holder.tvStatus != null) { holder.tvStatus.setText("                    "); holder.tvStatus.setBackground(createMainShimmerDrawable(100f)); }
				if (holder.imgCover != null) { holder.imgCover.setImageResource(android.R.color.transparent); holder.imgCover.setBackground(createMainShimmerDrawable(16 * d)); }
			} else {
				if (holder.tvTitle != null) { holder.tvTitle.setBackgroundColor(Color.TRANSPARENT); holder.tvTitle.setText(cleanText(safeStr(item, "title", ""))); }
				if (holder.tvDesc != null) { holder.tvDesc.setBackgroundColor(Color.TRANSPARENT); holder.tvDesc.setText(cleanText(safeStr(item, "synopsis", ""))); }
				if (holder.tvGenre != null) { holder.tvGenre.setBackgroundColor(Color.TRANSPARENT); holder.tvGenre.setText(safeStr(item, "genres", "").replace("[", "").replace("]", "")); }
				if (holder.imgCover != null) holder.imgCover.setBackgroundColor(Color.TRANSPARENT);
				if (holder.tvStatus != null) {
					if (cachedBadge == null) {
						cachedBadge = new GradientDrawable();
						cachedBadge.setCornerRadius(50f);
						cachedBadge.setColor(0xFF111111);
					}
					holder.tvStatus.setBackground(cachedBadge);
					holder.tvStatus.setText(safeStr(item, "episode", "") + " / " + safeStr(item, "status", ""));
				}
				String cov = normalizeCoverUrl(safeStr(item, "cover", ""));
				if (holder.imgCover != null && !cov.isEmpty() && !isFinishing() && !isDestroyed()) {
					Glide.with(MainActivity.this).load(Uri.parse(cov)).into(holder.imgCover);
				}
				View clickTarget = holder.linear35 != null ? holder.linear35 : v;
				clickTarget.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View view) { openDetailBySlug(safeStr(item, "slug", ""), item); }
				});
			}
		}
		@Override public int getItemCount() { return data.size(); }
		public class ViewHolder extends RecyclerView.ViewHolder {
			TextView tvTitle, tvDesc, tvGenre, tvStatus;
			ImageView imgCover;
			View linear35;
			public ViewHolder(View v) {
				super(v);
				String pkg = getPackageName();
				tvTitle = v.findViewById(getResources().getIdentifier("text_popular_title", "id", pkg));
				tvDesc = v.findViewById(getResources().getIdentifier("text_popular_desc", "id", pkg));
				tvGenre = v.findViewById(getResources().getIdentifier("text_popular_genre", "id", pkg));
				tvStatus = v.findViewById(getResources().getIdentifier("text_popular_status", "id", pkg));
				imgCover = v.findViewById(getResources().getIdentifier("img_popular_cover", "id", pkg));
				linear35 = v.findViewById(getResources().getIdentifier("linear35", "id", pkg));
			}
		}
	}

	@Override
	public void onBackPressed() {
		if (activeNavTabIndex == 2 && isPustakaSelectionMode) {
			exitPustakaSelectionMode();
			return;
		}
		if (activeNavTabIndex == 2 && isPustakaSearchOpen) {
			setPustakaSearchOpen(false);
			return;
		}
		if (!isOfflineMode && activeNavTabIndex != 0) {
			selectNavTabByIndex(0, true);
			return;
		}
		super.onBackPressed();
	}
}
