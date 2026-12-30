package com.dongflix;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.TimeZone;

public class PrivateChatActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
	private static final String CACHE_PREFS = "dongflix_private_chat_cache";
	private static final String BROADCAST_PEER = "__ADMIN_BROADCAST__";
	private static final String LIVE_CHAT_PEER = "__LIVE_CHAT__";
	private static final String ANNOUNCEMENT_PEER = "__ANNOUNCEMENT__";
	private String liveChatLastPreview = "Ketuk untuk buka obrolan global";
	private String liveChatLastIso = "";
	private boolean liveChatLoaded = false;
	private final ArrayList<HashMap<String, Object>> announcementMessages = new ArrayList<>();
	private final HashMap<String, HashSet<String>> announcementViewsByMsg = new HashMap<>();
	private final HashSet<String> announcementRecordedMine = new HashSet<>();
	private final HashMap<String, HashMap<String, Integer>> announcementPollVotes = new HashMap<>();
	private String announcementLastPreview = "Belum ada pengumuman";
	private String announcementLastIso = "";
	private boolean announcementLoaded = false;
	private LinearLayout threadInputBar;
	private TextView tvReadOnlyAnnouncementBar;
	private ImageView ivPollBtn;
	private ImageView ivAnnImageBtn;
	private static final String ADMIN_EMAIL = "zahrulms01@gmail.com";
	private static final int REQ_PICK_STICKER = 9412;
	private static final int REQ_PICK_ANN_IMAGE = 9415;

	private String myEmail = "";
	private String peerEmail = "";
	private boolean openedFromProfile = false;
	private ImageView ivSendBtn;
	private ImageView ivStickerToggle;
	private DongflixStickerPanelHelper.StickerPanel stickerPanel;

	private LinearLayout inboxContainer;
	private FrameLayout threadWrapper;
	private LinearLayout threadContainer;
	private RecyclerView rvInbox;
	private TextView tvInboxEmpty;
	private RecyclerView rvThread;
	private EditText etSearchInbox;
	private EditText etMsgInput;
	private LinearLayout replyBar;
	private TextView tvReplyPreview;
	private String activeReplyQuote = "";
	private String editingMessageId = "";
	private boolean wasThreadVisible = false;
	private boolean shouldForceScrollThread = true;
	private LinearLayout threadTopNormal;
	private LinearLayout threadTopSelection;
	private LinearLayout inboxTopNormal;
	private LinearLayout inboxTopSelection;
	private LinearLayout inboxTopSearch;
	private LinearLayout inboxSearchTrigger;
	private boolean isInboxSearchOpen = false;
	private TextView tvInboxTitle;
	private ImageView ivInboxArchiveTop;
	private boolean isViewingArchived = false;
	private TextView tvInboxSelCount;
	private TextView tvThreadSelCount;
	private ImageView ivSelReply, ivSelEdit, ivSelCopy, ivSelForward, ivSelDelete;
	private final HashSet<Integer> selectedMsgPositions = new HashSet<>();
	private final HashSet<String> selectedInboxPeers = new HashSet<>();
	private final HashSet<String> pinnedPeers = new HashSet<>();
	private final HashSet<String> archivedPeers = new HashSet<>();
	private final HashSet<String> deletedPeers = new HashSet<>();
	private RecyclerView.Adapter<RecyclerView.ViewHolder> threadAdapter;
	private String lastThreadSig = "";
	private TextView tvThreadName;
	private TextView tvThreadSub;
	private ImageView ivThreadAvatar;
	private FrameLayout threadAvatarRing;

	private final ArrayList<HashMap<String, Object>> allMessages = new ArrayList<>();
	private final ArrayList<HashMap<String, Object>> threadMessages = new ArrayList<>();
	private final ArrayList<String[]> allFirebaseUsers = new ArrayList<>();
	private final ArrayList<String[]> searchResults = new ArrayList<>();
	private final Handler searchDebounceHandler = new Handler(Looper.getMainLooper());
	private Runnable searchDebounceRunnable;
	private String activeSearchToken = "";
	private final HashMap<String, String[]> userCache = new HashMap<>();
	private final HashSet<String> pendingProfiles = new HashSet<>();
	private final HashSet<String> storyAuthorEmails = new HashSet<>();
	private LinearLayout typingBubbleRow;
	private ImageView ivTypingAvatar;
	private final ArrayList<android.animation.ObjectAnimator> typingAnimators = new ArrayList<>();
	private boolean isKeyboardShowing = false;
	private boolean isCurrentlyMarkedTyping = false;
	private String activeTypingPairKey = "";
	private com.google.firebase.database.DatabaseReference activePeerTypingRef;
	private ValueEventListener activePeerTypingListener;
	private final HashSet<String> inboxTypingPeers = new HashSet<>();
	private final HashMap<String, com.google.firebase.database.DatabaseReference> inboxTypingRefs = new HashMap<>();
	private final HashMap<String, ValueEventListener> inboxTypingListeners = new HashMap<>();
	private android.view.ViewTreeObserver.OnGlobalLayoutListener keyboardLayoutListener;
	private FrameLayout rootLayout;

	private final Handler pollHandler = new Handler(Looper.getMainLooper());
	private final Runnable pollRunnable = new Runnable() {
		@Override public void run() {
			if (!isFinishing() && !isDestroyed()) {
				if (ANNOUNCEMENT_PEER.equals(peerEmail)) {
					loadAnnouncementsFromNetwork();
				} else {
					fetchMessagesFromNetwork(false);
				}
				pollHandler.postDelayed(this, 3500);
			}
		}
	};

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
		if (fu == null || fu.getEmail() == null) {
			DongflixToast.show(this, "Silakan login terlebih dahulu");
			finish();
			return;
		}
		myEmail = fu.getEmail().trim().toLowerCase(Locale.US);
		String peerExtra = getIntent().getStringExtra("peer_email");
		peerEmail = peerExtra != null ? peerExtra.trim().toLowerCase(Locale.US) : "";
		openedFromProfile = getIntent().getBooleanExtra("from_profile", false);

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().setStatusBarColor(Color.parseColor("#0B0C10"));
			getWindow().setNavigationBarColor(Color.parseColor("#0B0C10"));
		}
		loadInboxFlags();

		buildUi();
		loadCachedMessages();
		loadChatSettingsFromSupabase();
		loadActiveStoryAuthors();
		loadLiveChatPreview();
		loadAnnouncementsFromNetwork();
		fetchMessagesFromNetwork(true);
		pollHandler.postDelayed(pollRunnable, 3500);
	}

	@Override
	protected void onResume() {
		super.onResume();
		DongflixPlayerManager pm = DongflixPlayerManager.getInstance();
		if (pm.sharedMediaPlayer != null) {
			try {
				if (pm.sharedMediaPlayer.isPlaying()) pm.sharedMediaPlayer.pause();
			} catch (Exception ignored) {}
		}
		pm.removeMiniPlayerFromActivity(this);
	}

	private void loadActiveStoryAuthors() {
		FeedStorageConfig.fetchStoriesFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
			@Override public void onSuccess(ArrayList<HashMap<String, Object>> stories) {
				if (isFinishing() || isDestroyed()) return;
				storyAuthorEmails.clear();
				if (stories != null) {
					for (HashMap<String, Object> s : stories) {
						String em = safeStr(s, "author_email", "").trim().toLowerCase(Locale.US);
						if (!em.isEmpty()) storyAuthorEmails.add(em);
					}
				}
				if (peerEmail.isEmpty() && rvInbox != null && rvInbox.getAdapter() != null) {
					rvInbox.getAdapter().notifyDataSetChanged();
				} else if (!peerEmail.isEmpty()) {
					updateThreadHeader();
				}
			}
			@Override public void onError(String message) {}
		});
	}

	private void openProfileOrStory(String email) {
		if (email == null || email.isEmpty()) return;
		if (storyAuthorEmails.contains(email)) {
			Intent mi = new Intent(this, MainActivity.class);
			mi.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
			mi.putExtra("open_story_email", email);
			startActivity(mi);
		} else {
			Intent pi = new Intent(this, ProfileActivity.class);
			pi.putExtra("email", email);
			startActivity(pi);
		}
	}

	@Override
	protected void onPause() {
		super.onPause();
		updateMyTypingState(false);
	}

	@Override
	protected void onDestroy() {
		updateMyTypingState(false);
		detachPeerTypingListener();
		clearInboxTypingListeners();
		stopTypingAnimation();
		if (rootLayout != null && keyboardLayoutListener != null) {
			rootLayout.getViewTreeObserver().removeOnGlobalLayoutListener(keyboardLayoutListener);
		}
		if (inboxSkeletonHelper != null) inboxSkeletonHelper.stop();
		searchDebounceHandler.removeCallbacksAndMessages(null);
		pollHandler.removeCallbacksAndMessages(null);
		super.onDestroy();
	}

	private LinearLayout inboxSkeletonView;
	private SkeletonPlaceholderHelper inboxSkeletonHelper;
	private boolean inboxLoadedOnce = false;

	private void buildUi() {
		final float d = getResources().getDisplayMetrics().density;
		FrameLayout root = new FrameLayout(this);
		rootLayout = root;
		root.setBackgroundColor(Color.parseColor("#0B0C10"));

		// 1. INBOX VIEW (Daftar Chat + Cari Pengguna)
		inboxContainer = new LinearLayout(this);
		inboxContainer.setOrientation(LinearLayout.VERTICAL);

		LinearLayout inboxTop = new LinearLayout(this);
		inboxTopNormal = inboxTop;
		inboxTop.setOrientation(LinearLayout.VERTICAL);
		inboxTop.setBackgroundColor(Color.TRANSPARENT);

		FrameLayout inboxTopBar = new FrameLayout(this);
		inboxTopBar.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (10 * d));
		inboxTopBar.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		FrameLayout btnInboxBack = new FrameLayout(this);
		int backBtnSz = (int) (38 * d);
		btnInboxBack.setLayoutParams(new FrameLayout.LayoutParams(
			backBtnSz, backBtnSz, Gravity.START | Gravity.CENTER_VERTICAL
		));
		GradientDrawable backBg = new GradientDrawable();
		backBg.setShape(GradientDrawable.OVAL);
		backBg.setColor(Color.parseColor("#12141A"));
		backBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#12FFFFFF"));
		btnInboxBack.setBackground(backBg);

		ImageView ivInboxBack = new ImageView(this);
		int arrowSz = (int) (18 * d);
		ivInboxBack.setLayoutParams(new FrameLayout.LayoutParams(arrowSz, arrowSz, Gravity.CENTER));
		ivInboxBack.setImageResource(R.drawable.ic_back_arrow);
		ivInboxBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		btnInboxBack.addView(ivInboxBack);
		btnInboxBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (isViewingArchived) {
					setViewingArchived(false);
				} else {
					finish();
				}
			}
		});

		tvInboxTitle = new TextView(this);
		tvInboxTitle.setText("Pesan");
		tvInboxTitle.setTextColor(Color.WHITE);
		tvInboxTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvInboxTitle.setTypeface(FontHelper.getRegular(this), Typeface.NORMAL);
		tvInboxTitle.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
		));

		LinearLayout inboxRightActions = new LinearLayout(this);
		inboxRightActions.setOrientation(LinearLayout.HORIZONTAL);
		inboxRightActions.setGravity(Gravity.CENTER_VERTICAL);
		inboxRightActions.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END | Gravity.CENTER_VERTICAL
		));

		ivInboxArchiveTop = buildSelHeaderIcon(R.drawable.ic_archive, Color.WHITE, d, new View.OnClickListener() {
			@Override public void onClick(View v) {
				setViewingArchived(true);
			}
		});
		ivInboxArchiveTop.setVisibility(View.GONE);
		inboxRightActions.addView(ivInboxArchiveTop);

		if (ADMIN_EMAIL.equalsIgnoreCase(myEmail)) {
			ImageView ivAdminBroadcast = buildSelHeaderIcon(R.drawable.ic_crown_admin, Color.parseColor("#FACC15"), d, new View.OnClickListener() {
				@Override public void onClick(View v) {
					peerEmail = BROADCAST_PEER;
					updateModeVisibility();
				}
			});
			inboxRightActions.addView(ivAdminBroadcast);
		}

		inboxTopBar.addView(btnInboxBack);
		inboxTopBar.addView(tvInboxTitle);
		inboxTopBar.addView(inboxRightActions);
		inboxTop.addView(inboxTopBar);
		inboxContainer.addView(inboxTop);

		// Inbox Selection Header
		inboxTopSelection = new LinearLayout(this);
		inboxTopSelection.setOrientation(LinearLayout.HORIZONTAL);
		inboxTopSelection.setGravity(Gravity.CENTER_VERTICAL);
		inboxTopSelection.setBackgroundColor(Color.parseColor("#0B0C10"));
		inboxTopSelection.setPadding((int) (12 * d), (int) (12 * d), (int) (12 * d), (int) (12 * d));
		inboxTopSelection.setVisibility(View.GONE);

		TextView tvInbClose = new TextView(this);
		tvInbClose.setText("✕");
		tvInbClose.setTextColor(Color.WHITE);
		tvInbClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		tvInbClose.setPadding((int) (8 * d), (int) (4 * d), (int) (12 * d), (int) (4 * d));
		tvInbClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { clearInboxSelection(); }
		});
		inboxTopSelection.addView(tvInbClose);

		tvInboxSelCount = new TextView(this);
		tvInboxSelCount.setText("0 dipilih");
		tvInboxSelCount.setTextColor(Color.WHITE);
		tvInboxSelCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvInboxSelCount.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvInboxSelCount.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		inboxTopSelection.addView(tvInboxSelCount);

		inboxTopSelection.addView(buildSelHeaderIcon(R.drawable.ic_pin, Color.WHITE, d, new View.OnClickListener() {
			@Override public void onClick(View v) { handleInboxPin(); }
		}));
		inboxTopSelection.addView(buildSelHeaderIcon(R.drawable.ic_archive, Color.WHITE, d, new View.OnClickListener() {
			@Override public void onClick(View v) { handleInboxArchive(); }
		}));
		inboxTopSelection.addView(buildSelHeaderIcon(R.drawable.ic_delete, Color.parseColor("#FB7185"), d, new View.OnClickListener() {
			@Override public void onClick(View v) { handleInboxDelete(); }
		}));
		inboxContainer.addView(inboxTopSelection);

		// Inbox Search Header (slides in when search trigger is tapped)
		inboxTopSearch = new LinearLayout(this);
		inboxTopSearch.setOrientation(LinearLayout.HORIZONTAL);
		inboxTopSearch.setGravity(Gravity.CENTER_VERTICAL);
		inboxTopSearch.setBackgroundColor(Color.parseColor("#0B0C10"));
		inboxTopSearch.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
		inboxTopSearch.setVisibility(View.GONE);

		LinearLayout searchHeaderPill = new LinearLayout(this);
		searchHeaderPill.setOrientation(LinearLayout.HORIZONTAL);
		searchHeaderPill.setGravity(Gravity.CENTER_VERTICAL);
		GradientDrawable shBg = new GradientDrawable();
		shBg.setColor(Color.parseColor("#161922"));
		shBg.setCornerRadius(14 * d);
		searchHeaderPill.setBackground(shBg);
		searchHeaderPill.setPadding((int) (12 * d), (int) (4 * d), (int) (6 * d), (int) (4 * d));
		searchHeaderPill.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (42 * d)));

		ImageView ivSearchHeadIcon = new ImageView(this);
		ivSearchHeadIcon.setImageResource(R.drawable.ic_search);
		ivSearchHeadIcon.setColorFilter(Color.parseColor("#64748B"), PorterDuff.Mode.SRC_IN);
		LinearLayout.LayoutParams shiLp = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
		shiLp.rightMargin = (int) (10 * d);
		ivSearchHeadIcon.setLayoutParams(shiLp);
		searchHeaderPill.addView(ivSearchHeadIcon);

		etSearchInbox = new EditText(this);
		etSearchInbox.setHint("Cari pengguna");
		etSearchInbox.setHintTextColor(Color.parseColor("#64748B"));
		etSearchInbox.setTextColor(Color.WHITE);
		etSearchInbox.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		etSearchInbox.setSingleLine(true);
		etSearchInbox.setBackground(null);
		etSearchInbox.setPadding(0, 0, (int) (6 * d), 0);
		etSearchInbox.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		etSearchInbox.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) {
				String q = s != null ? s.toString().trim() : "";
				scheduleUserSearch(q);
				renderInbox();
			}
			@Override public void afterTextChanged(Editable s) {}
		});
		searchHeaderPill.addView(etSearchInbox);

		TextView tvSearchClose = new TextView(this);
		tvSearchClose.setText("✕");
		tvSearchClose.setTextColor(Color.parseColor("#94A3B8"));
		tvSearchClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvSearchClose.setGravity(Gravity.CENTER);
		tvSearchClose.setLayoutParams(new LinearLayout.LayoutParams((int) (34 * d), (int) (34 * d)));
		tvSearchClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { setInboxSearchOpen(false); }
		});
		searchHeaderPill.addView(tvSearchClose);

		inboxTopSearch.addView(searchHeaderPill);
		inboxContainer.addView(inboxTopSearch);

		inboxSearchTrigger = new LinearLayout(this);
		inboxSearchTrigger.setOrientation(LinearLayout.HORIZONTAL);
		inboxSearchTrigger.setGravity(Gravity.CENTER_VERTICAL);
		inboxSearchTrigger.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (10 * d));
		GradientDrawable sBg = new GradientDrawable();
		sBg.setColor(Color.parseColor("#161922"));
		sBg.setCornerRadius(14 * d);
		inboxSearchTrigger.setBackground(sBg);
		LinearLayout.LayoutParams esLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		esLp.setMargins((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (8 * d));
		inboxSearchTrigger.setLayoutParams(esLp);

		ImageView ivSearchTrigIcon = new ImageView(this);
		ivSearchTrigIcon.setImageResource(R.drawable.ic_search);
		ivSearchTrigIcon.setColorFilter(Color.parseColor("#64748B"), PorterDuff.Mode.SRC_IN);
		LinearLayout.LayoutParams stiLp = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
		stiLp.rightMargin = (int) (10 * d);
		ivSearchTrigIcon.setLayoutParams(stiLp);
		inboxSearchTrigger.addView(ivSearchTrigIcon);

		TextView tvSearchTrig = new TextView(this);
		tvSearchTrig.setText("Cari pengguna");
		tvSearchTrig.setTextColor(Color.parseColor("#64748B"));
		tvSearchTrig.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		inboxSearchTrigger.addView(tvSearchTrig);

		inboxSearchTrigger.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { setInboxSearchOpen(true); }
		});
		inboxContainer.addView(inboxSearchTrigger);

		inboxSkeletonHelper = new SkeletonPlaceholderHelper();
		inboxSkeletonView = inboxSkeletonHelper.createListSkeleton(this, 6, true);
		inboxSkeletonView.setPadding((int) (16 * d), (int) (8 * d), (int) (16 * d), (int) (8 * d));
		inboxContainer.addView(inboxSkeletonView);
		inboxSkeletonHelper.start();

		rvInbox = new RecyclerView(this);
		rvInbox.setLayoutManager(new LinearLayoutManager(this));
		rvInbox.setVisibility(View.GONE);
		inboxContainer.addView(rvInbox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

		tvInboxEmpty = new TextView(this);
		tvInboxEmpty.setText("Belum ada pesan masuk");
		tvInboxEmpty.setTextColor(Color.parseColor("#94A3B8"));
		tvInboxEmpty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvInboxEmpty.setGravity(Gravity.CENTER);
		tvInboxEmpty.setVisibility(View.GONE);
		inboxContainer.addView(tvInboxEmpty, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

		// 2. THREAD VIEW (Chat Global-like UI, tanpa banner)
		// Wrap with fixed full-screen-height ImageView so keyboard never squishes the wallpaper
		threadWrapper = new FrameLayout(this);
		ImageView ivWallpaper = new ImageView(this);
		ivWallpaper.setImageResource(R.drawable.bg_chat_doodle);
		ivWallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
		android.util.DisplayMetrics realDm = new android.util.DisplayMetrics();
		getWindowManager().getDefaultDisplay().getRealMetrics(realDm);
		int fullScreenH = Math.max(realDm.heightPixels, getResources().getDisplayMetrics().heightPixels) + (int) (120 * d);
		threadWrapper.addView(ivWallpaper, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, fullScreenH, Gravity.TOP
		));
		threadContainer = new LinearLayout(this);
		threadContainer.setOrientation(LinearLayout.VERTICAL);
		threadContainer.setBackgroundColor(Color.TRANSPARENT);
		threadWrapper.addView(threadContainer, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));

		LinearLayout threadTop = new LinearLayout(this);
		threadTopNormal = threadTop;
		threadTop.setOrientation(LinearLayout.HORIZONTAL);
		threadTop.setGravity(Gravity.CENTER_VERTICAL);
		final GradientDrawable thGrad = new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{
				Color.parseColor("#FF0E1118"),
				Color.parseColor("#FF0E1118"),
				Color.parseColor("#CC0E1118"),
				Color.parseColor("#550E1118"),
				Color.parseColor("#000E1118")
			}
		);
		threadTop.setBackground(thGrad);
		threadTop.setPadding((int) (12 * d), (int) (12 * d), (int) (16 * d), (int) (50 * d));

		ImageView ivThreadBack = new ImageView(this);
		ivThreadBack.setImageResource(R.drawable.ic_back_arrow);
		ivThreadBack.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivThreadBack.setPadding((int) (6 * d), (int) (6 * d), (int) (8 * d), (int) (6 * d));
		ivThreadBack.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				handleThreadBack();
			}
		});
		threadTop.addView(ivThreadBack, new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d)));

		threadAvatarRing = new FrameLayout(this);
		int ringSz = (int) (42 * d);
		LinearLayout.LayoutParams tavLp = new LinearLayout.LayoutParams(ringSz, ringSz);
		tavLp.leftMargin = (int) (4 * d);
		tavLp.rightMargin = (int) (10 * d);
		threadAvatarRing.setLayoutParams(tavLp);

		ivThreadAvatar = new ImageView(this);
		int avSz = (int) (36 * d);
		ivThreadAvatar.setLayoutParams(new FrameLayout.LayoutParams(avSz, avSz, Gravity.CENTER));
		ivThreadAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
		GradientDrawable avBg = new GradientDrawable();
		avBg.setShape(GradientDrawable.OVAL);
		avBg.setColor(Color.parseColor("#1E293B"));
		ivThreadAvatar.setBackground(avBg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivThreadAvatar.setClipToOutline(true);
		threadAvatarRing.addView(ivThreadAvatar);
		threadTop.addView(threadAvatarRing);

		LinearLayout nameCol = new LinearLayout(this);
		nameCol.setOrientation(LinearLayout.VERTICAL);
		nameCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		tvThreadName = new TextView(this);
		tvThreadName.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		tvThreadName.setTextColor(Color.WHITE);
		tvThreadName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvThreadName.setTypeface(null, Typeface.BOLD);
		tvThreadName.setMaxLines(1);
		tvThreadName.setEllipsize(TextUtils.TruncateAt.END);
		nameCol.addView(tvThreadName);

		tvThreadSub = new TextView(this);
		tvThreadSub.setTextColor(Color.parseColor("#94A3B8"));
		tvThreadSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvThreadSub.setMaxLines(1);
		nameCol.addView(tvThreadSub);

		View.OnClickListener openPeerProfile = new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (!peerEmail.isEmpty()) {
					Intent pi = new Intent(PrivateChatActivity.this, ProfileActivity.class);
					pi.putExtra("email", peerEmail);
					startActivity(pi);
				}
			}
		};
		threadAvatarRing.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { openProfileOrStory(peerEmail); }
		});
		nameCol.setOnClickListener(openPeerProfile);
		threadTop.addView(nameCol);

		// Selection Mode Header (exact same fading gradient, zero stroke)
		threadTopSelection = new LinearLayout(this);
		threadTopSelection.setOrientation(LinearLayout.HORIZONTAL);
		threadTopSelection.setGravity(Gravity.CENTER_VERTICAL);
		threadTopSelection.setBackground(thGrad.getConstantState() != null ? thGrad.getConstantState().newDrawable().mutate() : thGrad);
		threadTopSelection.setPadding((int) (12 * d), (int) (12 * d), (int) (12 * d), (int) (50 * d));
		threadTopSelection.setVisibility(View.GONE);

		TextView tvSelClose = new TextView(this);
		tvSelClose.setText("✕");
		tvSelClose.setTextColor(Color.WHITE);
		tvSelClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		tvSelClose.setPadding((int) (8 * d), (int) (4 * d), (int) (12 * d), (int) (4 * d));
		tvSelClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { clearMessageSelection(); }
		});
		threadTopSelection.addView(tvSelClose);

		tvThreadSelCount = new TextView(this);
		tvThreadSelCount.setText("0 terpilih");
		tvThreadSelCount.setTextColor(Color.WHITE);
		tvThreadSelCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvThreadSelCount.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvThreadSelCount.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		threadTopSelection.addView(tvThreadSelCount);

		ivSelReply = buildSelHeaderIcon(R.drawable.ic_reply, Color.WHITE, d, new View.OnClickListener() {
			@Override public void onClick(View v) { handleSelReply(); }
		});
		ivSelEdit = buildSelHeaderIcon(R.drawable.ic_edit_profile_pen, Color.WHITE, d, new View.OnClickListener() {
			@Override public void onClick(View v) { handleSelEdit(); }
		});
		ivSelCopy = buildSelHeaderIcon(R.drawable.ic_copy, Color.WHITE, d, new View.OnClickListener() {
			@Override public void onClick(View v) { handleSelCopy(); }
		});
		ivSelForward = buildSelHeaderIcon(R.drawable.ic_share, Color.WHITE, d, new View.OnClickListener() {
			@Override public void onClick(View v) { handleSelForward(); }
		});
		ivSelDelete = buildSelHeaderIcon(R.drawable.ic_delete, Color.parseColor("#FB7185"), d, new View.OnClickListener() {
			@Override public void onClick(View v) { handleSelDelete(); }
		});
		threadTopSelection.addView(ivSelReply);
		threadTopSelection.addView(ivSelEdit);
		threadTopSelection.addView(ivSelCopy);
		threadTopSelection.addView(ivSelForward);
		threadTopSelection.addView(ivSelDelete);

		// Overlay header directly above rvThread so message bubbles scroll cleanly beneath the fading gradient
		FrameLayout threadMessagesFrame = new FrameLayout(this);
		rvThread = new RecyclerView(this);
		LinearLayoutManager lm = new LinearLayoutManager(this);
		lm.setStackFromEnd(true);
		rvThread.setLayoutManager(lm);
		rvThread.setPadding(0, (int) (80 * d), 0, (int) (16 * d));
		rvThread.setClipToPadding(false);
		threadMessagesFrame.addView(rvThread, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		threadMessagesFrame.addView(threadTop, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP
		));
		threadMessagesFrame.addView(threadTopSelection, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP
		));
		threadContainer.addView(threadMessagesFrame, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

		// Typing indicator bubble (••• waving animation)
		typingBubbleRow = new LinearLayout(this);
		typingBubbleRow.setOrientation(LinearLayout.HORIZONTAL);
		typingBubbleRow.setGravity(Gravity.CENTER_VERTICAL);
		typingBubbleRow.setClipChildren(false);
		typingBubbleRow.setClipToPadding(false);
		typingBubbleRow.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
		typingBubbleRow.setVisibility(View.GONE);

		ivTypingAvatar = new ImageView(this);
		LinearLayout.LayoutParams typAvLp = new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d));
		typAvLp.rightMargin = (int) (8 * d);
		ivTypingAvatar.setLayoutParams(typAvLp);
		ivTypingAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
		GradientDrawable typAvBg = new GradientDrawable();
		typAvBg.setShape(GradientDrawable.OVAL);
		typAvBg.setColor(Color.parseColor("#1E293B"));
		ivTypingAvatar.setBackground(typAvBg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivTypingAvatar.setClipToOutline(true);
		typingBubbleRow.addView(ivTypingAvatar);

		LinearLayout typingBubble = new LinearLayout(this);
		typingBubble.setOrientation(LinearLayout.HORIZONTAL);
		typingBubble.setGravity(Gravity.CENTER_VERTICAL);
		typingBubble.setClipChildren(false);
		typingBubble.setClipToPadding(false);
		typingBubble.setPadding((int) (14 * d), (int) (15 * d), (int) (14 * d), (int) (13 * d));
		GradientDrawable typBg = new GradientDrawable();
		typBg.setColor(Color.parseColor("#1B2030"));
		float tr = 18 * d;
		typBg.setCornerRadii(new float[]{tr, tr, tr, tr, tr, tr, 4 * d, 4 * d});
		typingBubble.setBackground(typBg);
		for (int di = 0; di < 3; di++) {
			View dot = new View(this);
			int ds = (int) (6.5f * d);
			LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ds, ds);
			if (di > 0) dlp.leftMargin = (int) (5.5f * d);
			dot.setLayoutParams(dlp);
			GradientDrawable dbg = new GradientDrawable();
			dbg.setShape(GradientDrawable.OVAL);
			dbg.setColor(Color.parseColor("#CBD5E1"));
			dot.setBackground(dbg);
			typingBubble.addView(dot);

			android.animation.ObjectAnimator anim = android.animation.ObjectAnimator.ofFloat(dot, "translationY", 1f * d, -4f * d, 1f * d);
			anim.setDuration(680L);
			anim.setRepeatCount(android.animation.ValueAnimator.INFINITE);
			anim.setStartDelay(di * 130L);
			anim.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
			typingAnimators.add(anim);
		}
		typingBubbleRow.addView(typingBubble);
		threadContainer.addView(typingBubbleRow);

		replyBar = new LinearLayout(this);
		replyBar.setOrientation(LinearLayout.HORIZONTAL);
		replyBar.setGravity(Gravity.CENTER_VERTICAL);
		replyBar.setBackgroundColor(Color.parseColor("#181C26"));
		replyBar.setPadding((int) (14 * d), (int) (8 * d), (int) (14 * d), (int) (8 * d));
		replyBar.setVisibility(View.GONE);
		tvReplyPreview = new TextView(this);
		tvReplyPreview.setTextColor(Color.parseColor("#CBD5E1"));
		tvReplyPreview.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvReplyPreview.setMaxLines(1);
		tvReplyPreview.setEllipsize(TextUtils.TruncateAt.END);
		tvReplyPreview.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		replyBar.addView(tvReplyPreview);
		TextView tvReplyClose = new TextView(this);
		tvReplyClose.setText("✕");
		tvReplyClose.setTextColor(Color.parseColor("#94A3B8"));
		tvReplyClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tvReplyClose.setPadding((int) (10 * d), (int) (2 * d), (int) (4 * d), (int) (2 * d));
		tvReplyClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				activeReplyQuote = "";
				editingMessageId = "";
				replyBar.setVisibility(View.GONE);
			}
		});
		replyBar.addView(tvReplyClose);
		threadContainer.addView(replyBar);

		LinearLayout inputBar = new LinearLayout(this);
		threadInputBar = inputBar;
		inputBar.setOrientation(LinearLayout.HORIZONTAL);
		inputBar.setGravity(Gravity.CENTER_VERTICAL);
		inputBar.setBackgroundColor(Color.TRANSPARENT);
		inputBar.setPadding((int) (12 * d), (int) (8 * d), (int) (12 * d), (int) (12 * d));

		LinearLayout pillBox = new LinearLayout(this);
		pillBox.setOrientation(LinearLayout.HORIZONTAL);
		pillBox.setGravity(Gravity.CENTER_VERTICAL);
		pillBox.setMinimumHeight((int) (48 * d));
		GradientDrawable inBg = new GradientDrawable();
		inBg.setColor(Color.parseColor("#191D28"));
		inBg.setCornerRadius(999f);
		pillBox.setBackground(inBg);
		pillBox.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		etMsgInput = new EditText(this);
		etMsgInput.setHint("Tulis pesan...");
		etMsgInput.setHintTextColor(Color.parseColor("#64748B"));
		etMsgInput.setTextColor(Color.WHITE);
		etMsgInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		etMsgInput.setMaxLines(3);
		etMsgInput.setMinHeight((int) (48 * d));
		etMsgInput.setBackground(null);
		etMsgInput.setPadding((int) (18 * d), (int) (12 * d), (int) (8 * d), (int) (12 * d));
		etMsgInput.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		pillBox.addView(etMsgInput);

		ivPollBtn = new ImageView(this);
		LinearLayout.LayoutParams polLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (40 * d));
		polLp.rightMargin = (int) (2 * d);
		ivPollBtn.setLayoutParams(polLp);
		ivPollBtn.setPadding((int) (9 * d), (int) (9 * d), (int) (9 * d), (int) (9 * d));
		ivPollBtn.setImageResource(R.drawable.ic_poll);
		ivPollBtn.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);
		ivPollBtn.setVisibility(View.GONE);
		ivPollBtn.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { showCreatePollDialog(); }
		});
		pillBox.addView(ivPollBtn);

		ivAnnImageBtn = new ImageView(this);
		LinearLayout.LayoutParams imgLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (40 * d));
		imgLp.rightMargin = (int) (2 * d);
		ivAnnImageBtn.setLayoutParams(imgLp);
		ivAnnImageBtn.setPadding((int) (9 * d), (int) (9 * d), (int) (9 * d), (int) (9 * d));
		ivAnnImageBtn.setImageResource(R.drawable.ic_image);
		ivAnnImageBtn.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);
		ivAnnImageBtn.setVisibility(View.GONE);
		ivAnnImageBtn.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { openAnnouncementImagePicker(); }
		});
		pillBox.addView(ivAnnImageBtn);

		ivStickerToggle = new ImageView(this);
		LinearLayout.LayoutParams stkLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (40 * d));
		stkLp.rightMargin = (int) (6 * d);
		ivStickerToggle.setLayoutParams(stkLp);
		ivStickerToggle.setPadding((int) (9 * d), (int) (9 * d), (int) (9 * d), (int) (9 * d));
		ivStickerToggle.setImageResource(R.drawable.ic_sticker);
		ivStickerToggle.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);
		ivStickerToggle.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { toggleStickerPanel(); }
		});
		pillBox.addView(ivStickerToggle);
		inputBar.addView(pillBox);

		ivSendBtn = new ImageView(this);
		LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams((int) (48 * d), (int) (48 * d));
		sLp.leftMargin = (int) (8 * d);
		ivSendBtn.setLayoutParams(sLp);
		ivSendBtn.setPadding((int) (12 * d), (int) (12 * d), (int) (12 * d), (int) (12 * d));
		GradientDrawable sendBg = new GradientDrawable();
		sendBg.setShape(GradientDrawable.OVAL);
		sendBg.setColor(ThemeAccentHelper.getPrimaryColor(this));
		ivSendBtn.setBackground(sendBg);
		ivSendBtn.setImageResource(R.drawable.ic_send);
		ivSendBtn.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivSendBtn.setVisibility(View.GONE);
		ivSendBtn.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { sendMessage(); }
		});
		inputBar.addView(ivSendBtn);

		etMsgInput.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) {
				if (ivSendBtn != null) {
					boolean hasText = s != null && !s.toString().trim().isEmpty();
					ivSendBtn.setVisibility(hasText ? View.VISIBLE : View.GONE);
				}
			}
			@Override public void afterTextChanged(Editable s) {}
		});
		etMsgInput.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (stickerPanel != null && stickerPanel.isOpen()) {
					hideStickerPanel();
				}
			}
		});
		etMsgInput.setOnFocusChangeListener(new View.OnFocusChangeListener() {
			@Override public void onFocusChange(View v, boolean hasFocus) {
				if (hasFocus && stickerPanel != null && stickerPanel.isOpen()) {
					hideStickerPanel();
				}
				updateMyTypingState(!peerEmail.isEmpty() && hasFocus && isKeyboardShowing);
			}
		});
		keyboardLayoutListener = new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
			@Override public void onGlobalLayout() {
				if (rootLayout == null) return;
				android.graphics.Rect r = new android.graphics.Rect();
				rootLayout.getWindowVisibleDisplayFrame(r);
				int screenHeight = rootLayout.getRootView().getHeight();
				int keypadHeight = screenHeight - r.bottom;
				boolean nowShowing = keypadHeight > screenHeight * 0.15f;
				if (nowShowing) {
					DongflixStickerPanelHelper.saveKeyboardHeight(PrivateChatActivity.this, keypadHeight);
					if (stickerPanel != null) {
						stickerPanel.setHeight(keypadHeight);
						if (stickerPanel.isOpen()) hideStickerPanel();
					}
				}
				if (nowShowing != isKeyboardShowing) {
					isKeyboardShowing = nowShowing;
					updateMyTypingState(!peerEmail.isEmpty() && isKeyboardShowing);
				}
			}
		};
		root.getViewTreeObserver().addOnGlobalLayoutListener(keyboardLayoutListener);
		threadContainer.addView(inputBar);

		tvReadOnlyAnnouncementBar = new TextView(this);
		tvReadOnlyAnnouncementBar.setText("Hanya admin yang dapat mengirim pesan");
		tvReadOnlyAnnouncementBar.setTextColor(Color.parseColor("#94A3B8"));
		tvReadOnlyAnnouncementBar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvReadOnlyAnnouncementBar.setTypeface(FontHelper.getMedium(this), Typeface.NORMAL);
		tvReadOnlyAnnouncementBar.setGravity(Gravity.CENTER);
		tvReadOnlyAnnouncementBar.setPadding((int) (16 * d), (int) (14 * d), (int) (16 * d), (int) (16 * d));
		tvReadOnlyAnnouncementBar.setBackgroundColor(Color.parseColor("#0E1118"));
		tvReadOnlyAnnouncementBar.setVisibility(View.GONE);
		threadContainer.addView(tvReadOnlyAnnouncementBar);

		stickerPanel = new DongflixStickerPanelHelper.StickerPanel(
			this,
			new DongflixStickerPanelHelper.OnStickerSelectedListener() {
				@Override public void onStickerSelected(String stickerUrl) {
					sendStickerMessage(stickerUrl);
				}
			},
			new DongflixStickerPanelHelper.OnAddStickerClickListener() {
				@Override public void onAddStickerClicked() {
					DongflixStickerPanelHelper.launchImagePicker(PrivateChatActivity.this);
				}
			}
		);
		threadContainer.addView(stickerPanel.root);

		root.addView(inboxContainer, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		root.addView(threadWrapper, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		setContentView(root);
		updateModeVisibility();
	}

	private void updateModeVisibility() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().setStatusBarColor(Color.parseColor(peerEmail.isEmpty() ? "#0B0C10" : "#0E1118"));
		}
		float w = getResources().getDisplayMetrics().widthPixels;
		if (peerEmail.isEmpty()) {
			hideStickerPanel();
			updateMyTypingState(false);
			detachPeerTypingListener();
			hideTypingBubble();
			editingMessageId = "";
			if (wasThreadVisible) {
				wasThreadVisible = false;
				inboxContainer.setVisibility(View.VISIBLE);
				inboxContainer.setTranslationX(-w * 0.25f);
				inboxContainer.animate().translationX(0f).setDuration(220L).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
				threadWrapper.animate().translationX(w).setDuration(220L).setInterpolator(new android.view.animation.DecelerateInterpolator())
					.withEndAction(new Runnable() {
						@Override public void run() {
							threadWrapper.setVisibility(View.GONE);
							threadWrapper.setTranslationX(0f);
						}
					}).start();
			} else {
				inboxContainer.setVisibility(View.VISIBLE);
				threadWrapper.setVisibility(View.GONE);
			}
			renderInbox();
		} else {
			shouldForceScrollThread = true;
			if (!wasThreadVisible && inboxContainer.getVisibility() == View.VISIBLE) {
				wasThreadVisible = true;
				threadWrapper.setVisibility(View.VISIBLE);
				threadWrapper.setTranslationX(w);
				threadWrapper.animate().translationX(0f).setDuration(240L).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
				inboxContainer.animate().translationX(-w * 0.25f).setDuration(240L).setInterpolator(new android.view.animation.DecelerateInterpolator())
					.withEndAction(new Runnable() {
						@Override public void run() {
							if (!peerEmail.isEmpty()) {
								inboxContainer.setVisibility(View.GONE);
								inboxContainer.setTranslationX(0f);
							}
						}
					}).start();
			} else {
				wasThreadVisible = true;
				inboxContainer.setVisibility(View.GONE);
				threadWrapper.setVisibility(View.VISIBLE);
			}
			updateThreadHeader();
			boolean isAnn = ANNOUNCEMENT_PEER.equals(peerEmail);
			boolean isAdm = ADMIN_EMAIL.equalsIgnoreCase(myEmail);
			if (threadInputBar != null) threadInputBar.setVisibility((isAnn && !isAdm) ? View.GONE : View.VISIBLE);
			if (tvReadOnlyAnnouncementBar != null) tvReadOnlyAnnouncementBar.setVisibility((isAnn && !isAdm) ? View.VISIBLE : View.GONE);
			if (ivPollBtn != null) ivPollBtn.setVisibility((isAnn && isAdm) ? View.VISIBLE : View.GONE);
			if (ivAnnImageBtn != null) ivAnnImageBtn.setVisibility((isAnn && isAdm) ? View.VISIBLE : View.GONE);
			if (isAnn) {
				hideTypingBubble();
				detachPeerTypingListener();
				loadAnnouncementsFromNetwork();
				renderThread();
				recordViewsForLoadedAnnouncements();
			} else {
				renderThread();
				markConversationReadIfNeeded();
				attachPeerTypingListener();
			}
		}
	}

	private void updateThreadHeader() {
		final float d = getResources().getDisplayMetrics().density;
		if (BROADCAST_PEER.equals(peerEmail)) {
			tvThreadName.setText("Broadcast Admin");
			tvThreadName.setCompoundDrawables(null, null, null, null);
			tvThreadSub.setText("Kirim pesan ke semua pengguna");
			ivThreadAvatar.setImageResource(R.drawable.ic_crown_admin);
			ivThreadAvatar.setColorFilter(Color.parseColor("#FACC15"), PorterDuff.Mode.SRC_IN);
			if (threadAvatarRing != null) threadAvatarRing.setBackground(null);
			return;
		}
		if (ANNOUNCEMENT_PEER.equals(peerEmail)) {
			tvThreadName.setText("Announcement");
			tvThreadName.setCompoundDrawables(null, null, null, null);
			tvThreadSub.setText("Pengumuman resmi Dongflix");
			ivThreadAvatar.setImageResource(R.drawable.ic_announcement);
			ivThreadAvatar.setColorFilter(Color.parseColor("#38BDF8"), PorterDuff.Mode.SRC_IN);
			ivThreadAvatar.setPadding((int) (8 * d), (int) (8 * d), (int) (8 * d), (int) (8 * d));
			GradientDrawable abg = new GradientDrawable();
			abg.setShape(GradientDrawable.OVAL);
			abg.setColor(Color.parseColor("#1D2E40"));
			ivThreadAvatar.setBackground(abg);
			if (threadAvatarRing != null) threadAvatarRing.setBackground(null);
			return;
		}
		ivThreadAvatar.setPadding(0, 0, 0, 0);
		ivThreadAvatar.setBackground(null);
		ivThreadAvatar.clearColorFilter();
		String[] info = getCachedUser(peerEmail);
		tvThreadName.setText(info[0]);
		applyUserRoleBadge(tvThreadName, info.length > 3 ? info[3] : "", d);
		tvThreadSub.setText(!info[2].isEmpty() ? ("@" + info[2]) : peerEmail);
		if (!info[1].isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(this, info[1], ivThreadAvatar, R.drawable.ic_profile);
		else ivThreadAvatar.setImageDrawable(createInitialsDrawable(info[0], d));
		if (threadAvatarRing != null) {
			if (storyAuthorEmails.contains(peerEmail)) {
				GradientDrawable ring = new GradientDrawable();
				ring.setShape(GradientDrawable.OVAL);
				ring.setColor(Color.TRANSPARENT);
				ring.setStroke((int) (2 * d), Color.parseColor("#F97316"));
				threadAvatarRing.setBackground(ring);
			} else {
				threadAvatarRing.setBackground(null);
			}
		}
		resolveProfile(peerEmail, new Runnable() {
			@Override public void run() {
				String[] live = getCachedUser(peerEmail);
				tvThreadName.setText(live[0]);
				applyUserRoleBadge(tvThreadName, live.length > 3 ? live[3] : "", d);
				tvThreadSub.setText(!live[2].isEmpty() ? ("@" + live[2]) : peerEmail);
				if (!live[1].isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(PrivateChatActivity.this, live[1], ivThreadAvatar, R.drawable.ic_profile);
			}
		});
	}

	private void sendMessage() {
		if (peerEmail.isEmpty()) return;
		final String raw = etMsgInput.getText() != null ? etMsgInput.getText().toString().trim() : "";
		if (raw.isEmpty()) return;
		etMsgInput.setText("");

		if (!editingMessageId.isEmpty()) {
			final String targetEditId = editingMessageId;
			editingMessageId = "";
			if (replyBar != null) replyBar.setVisibility(View.GONE);
			if (ANNOUNCEMENT_PEER.equals(peerEmail)) {
				FeedStorageConfig.editAnnouncementInSupabase(targetEditId, raw, new FeedStorageConfig.SupabasePostCallback() {
					@Override public void onSuccess() { loadAnnouncementsFromNetwork(); }
					@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
				});
			} else {
				FeedStorageConfig.editPrivateMessageInSupabase(targetEditId, raw, new FeedStorageConfig.SupabasePostCallback() {
					@Override public void onSuccess() { fetchMessagesFromNetwork(false); }
					@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
				});
			}
			return;
		}

		final String txt = activeReplyQuote.isEmpty() ? raw : ("↪ " + activeReplyQuote + "\n" + raw);
		activeReplyQuote = "";
		if (replyBar != null) replyBar.setVisibility(View.GONE);
		shouldForceScrollThread = true;

		if (ANNOUNCEMENT_PEER.equals(peerEmail)) {
			if (!ADMIN_EMAIL.equalsIgnoreCase(myEmail)) return;
			FeedStorageConfig.createAnnouncementInSupabase(myEmail, txt, "", "text", "", "[]", new FeedStorageConfig.SupabasePostCallback() {
				@Override public void onSuccess() { loadAnnouncementsFromNetwork(); }
				@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
			});
			return;
		}

		if (BROADCAST_PEER.equals(peerEmail)) {
			sendBroadcastToAllUsers(txt);
			return;
		}

		HashMap<String, Object> optMsg = new HashMap<>();
		optMsg.put("sender_email", myEmail);
		optMsg.put("receiver_email", peerEmail);
		optMsg.put("message", txt);
		optMsg.put("created_at", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(new Date()));
		allMessages.add(0, optMsg);
		renderThread();

		FeedStorageConfig.sendPrivateMessageToSupabase(myEmail, peerEmail, txt, "", new FeedStorageConfig.SupabasePostCallback() {
			@Override public void onSuccess() { fetchMessagesFromNetwork(false); }
			@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
		});
	}

	private void fetchMessagesFromNetwork(final boolean forceScroll) {
		FeedStorageConfig.fetchPrivateMessagesForUser(myEmail, new FeedStorageConfig.SupabaseListCallback() {
			@Override public void onSuccess(ArrayList<HashMap<String, Object>> msgs) {
				if (isFinishing() || isDestroyed()) return;
				inboxLoadedOnce = true;
				allMessages.clear();
				if (msgs != null) allMessages.addAll(msgs);
				saveCachedMessages();
				if (peerEmail.isEmpty()) renderInbox();
				else {
					markConversationReadIfNeeded();
					renderThread();
				}
			}
			@Override public void onError(String message) {
				if (isFinishing() || isDestroyed()) return;
				inboxLoadedOnce = true;
				if (peerEmail.isEmpty()) renderInbox();
			}
		});
	}

	private void loadCachedMessages() {
		SharedPreferences sp = getSharedPreferences(CACHE_PREFS, MODE_PRIVATE);
		String raw = sp.getString("msgs_" + myEmail, "");
		if (raw == null || raw.isEmpty()) return;
		try {
			JSONArray arr = new JSONArray(raw);
			allMessages.clear();
			for (int i = 0; i < arr.length(); i++) {
				JSONObject o = arr.optJSONObject(i);
				if (o == null) continue;
				HashMap<String, Object> m = new HashMap<>();
				m.put("id", o.optString("id", ""));
				m.put("sender_email", o.optString("sender_email", ""));
				m.put("receiver_email", o.optString("receiver_email", ""));
				m.put("message", o.optString("message", ""));
				m.put("story_ref", o.optString("story_ref", ""));
				m.put("created_at", o.optString("created_at", ""));
				m.put("is_read", o.optString("is_read", "false"));
				allMessages.add(m);
			}
			if (peerEmail.isEmpty()) renderInbox();
			else renderThread();
		} catch (Exception ignored) {}
	}

	private void saveCachedMessages() {
		try {
			JSONArray arr = new JSONArray();
			int cap = Math.min(allMessages.size(), 100);
			for (int i = 0; i < cap; i++) {
				HashMap<String, Object> m = allMessages.get(i);
				JSONObject o = new JSONObject();
				o.put("id", safeStr(m, "id", ""));
				o.put("sender_email", safeStr(m, "sender_email", ""));
				o.put("receiver_email", safeStr(m, "receiver_email", ""));
				o.put("message", safeStr(m, "message", ""));
				o.put("story_ref", safeStr(m, "story_ref", ""));
				o.put("created_at", safeStr(m, "created_at", ""));
				o.put("is_read", safeStr(m, "is_read", "false"));
				arr.put(o);
			}
			getSharedPreferences(CACHE_PREFS, MODE_PRIVATE).edit().putString("msgs_" + myEmail, arr.toString()).apply();
		} catch (Exception ignored) {}
	}

	private void renderInbox() {
		if (rvInbox == null) return;
		if (!inboxLoadedOnce && allMessages.isEmpty()) return;
		if (inboxSkeletonView != null) inboxSkeletonView.setVisibility(View.GONE);
		if (inboxSkeletonHelper != null) inboxSkeletonHelper.stop();
		rvInbox.setVisibility(View.VISIBLE);
		final float d = getResources().getDisplayMetrics().density;
		updateInboxHeaderState();
		String q = etSearchInbox != null && etSearchInbox.getText() != null
			? etSearchInbox.getText().toString().trim().toLowerCase(Locale.US) : "";

		final ArrayList<String[]> items = new ArrayList<>();
		final HashMap<String, Integer> unreadCounts = new HashMap<>();
		LinkedHashMap<String, HashMap<String, Object>> convos = new LinkedHashMap<>();
		for (HashMap<String, Object> m : allMessages) {
			String s = safeStr(m, "sender_email", "").trim().toLowerCase(Locale.US);
			String r = safeStr(m, "receiver_email", "").trim().toLowerCase(Locale.US);
			String peer = s.equals(myEmail) ? r : s;
			if (!peer.isEmpty() && !peer.equals(myEmail)) {
				if (!convos.containsKey(peer)) convos.put(peer, m);
				if (s.equals(peer) && r.equals(myEmail) && !"true".equalsIgnoreCase(safeStr(m, "is_read", ""))) {
					Integer cur = unreadCounts.get(peer);
					unreadCounts.put(peer, (cur == null ? 0 : cur) + 1);
				}
			}
		}
		final ArrayList<String> activeInboxPeers = new ArrayList<>();
		if (isInboxSearchOpen && !q.isEmpty()) {
			HashSet<String> seen = new HashSet<>();
			for (String peer : convos.keySet()) {
				String[] info = getCachedUser(peer);
				String hay = (info[0] + " " + info[2] + " " + peer).toLowerCase(Locale.US);
				if (hay.contains(q) && seen.add(peer)) {
					items.add(new String[]{peer, info[0], "", info[1]});
				}
			}
			for (String[] u : searchResults) {
				String hay = (u[1] + " " + u[2] + " " + u[0]).toLowerCase(Locale.US);
				if (hay.contains(q) && seen.add(u[0])) {
					items.add(new String[]{u[0], u[1], "", u[3]});
				}
			}
		} else {
			for (String peer : convos.keySet()) {
				if (deletedPeers.contains(peer)) continue;
				if (!isInboxSearchOpen) {
					boolean isArch = archivedPeers.contains(peer);
					if (isViewingArchived != isArch) continue;
				}
				activeInboxPeers.add(peer);
				resolveProfile(peer, new Runnable() {
					@Override public void run() { if (rvInbox.getAdapter() != null) rvInbox.getAdapter().notifyDataSetChanged(); }
				});
				String[] info = getCachedUser(peer);
				String lastMsg = safeStr(convos.get(peer), "message", "");
				String lastRef = safeStr(convos.get(peer), "story_ref", "");
				String lastAt = safeStr(convos.get(peer), "created_at", "");
				if (lastMsg.isEmpty() && lastRef.startsWith("http")) lastMsg = "Stiker";
				items.add(new String[]{peer, info[0], lastMsg, info[1], lastAt});
			}
			// Include Live Chat (Chat Global) and Announcement in inbox list sorted chronologically by newest message
			if (!isInboxSearchOpen && !isViewingArchived && liveChatLoaded) {
				items.add(new String[]{LIVE_CHAT_PEER, "Chat Global", liveChatLastPreview, "", liveChatLastIso});
			}
			if (!isInboxSearchOpen && !isViewingArchived && announcementLoaded) {
				items.add(new String[]{ANNOUNCEMENT_PEER, "Announcement", announcementLastPreview, "", announcementLastIso});
			}
			// Pinned conversation stays at top; remaining conversations sorted newest-first
			if (!isInboxSearchOpen) {
				java.util.Collections.sort(items, new java.util.Comparator<String[]>() {
					@Override public int compare(String[] a, String[] b) {
						boolean pa = pinnedPeers.contains(a[0]);
						boolean pb = pinnedPeers.contains(b[0]);
						if (pa != pb) return pa ? -1 : 1;
						long ta = parseIsoUtcMillis(a.length > 4 ? a[4] : "");
						long tb = parseIsoUtcMillis(b.length > 4 ? b[4] : "");
						return Long.compare(tb, ta);
					}
				});
			}
		}
		if (!isInboxSearchOpen) syncInboxTypingListeners(activeInboxPeers);

		if (tvInboxEmpty != null) {
			boolean showEmpty = items.isEmpty() && !isInboxSearchOpen;
			tvInboxEmpty.setVisibility(showEmpty ? View.VISIBLE : View.GONE);
			rvInbox.setVisibility(showEmpty ? View.GONE : View.VISIBLE);
		}
		final int badgeColor = ThemeAccentHelper.getPrimaryColor(this);
		rvInbox.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@NonNull @Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				LinearLayout row = new LinearLayout(parent.getContext());
				row.setOrientation(LinearLayout.HORIZONTAL);
				row.setGravity(Gravity.CENTER_VERTICAL);
				row.setPadding((int) (16 * d), (int) (11 * d), (int) (16 * d), (int) (11 * d));
				row.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

				FrameLayout avRing = new FrameLayout(parent.getContext());
				avRing.setId(android.R.id.background);
				LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams((int) (56 * d), (int) (56 * d));
				iLp.rightMargin = (int) (12 * d);
				avRing.setLayoutParams(iLp);

				ImageView iv = new ImageView(parent.getContext());
				iv.setId(android.R.id.icon);
				iv.setLayoutParams(new FrameLayout.LayoutParams((int) (50 * d), (int) (50 * d), Gravity.CENTER));
				iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
				GradientDrawable bg = new GradientDrawable();
				bg.setShape(GradientDrawable.OVAL);
				bg.setColor(Color.parseColor("#1E293B"));
				iv.setBackground(bg);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) iv.setClipToOutline(true);
				avRing.addView(iv);
				row.addView(avRing);

				LinearLayout col = new LinearLayout(parent.getContext());
				col.setOrientation(LinearLayout.VERTICAL);
				col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

				LinearLayout nameWrap = new LinearLayout(parent.getContext());
				nameWrap.setOrientation(LinearLayout.HORIZONTAL);
				nameWrap.setGravity(Gravity.CENTER_VERTICAL);
				nameWrap.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

				TextView t1 = new TextView(parent.getContext());
				t1.setId(android.R.id.text1);
				t1.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
				t1.setTextColor(Color.WHITE);
				t1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
				t1.setTypeface(null, Typeface.BOLD);
				t1.setMaxLines(1);
				t1.setEllipsize(TextUtils.TruncateAt.END);
				nameWrap.addView(t1);
				col.addView(nameWrap);

				TextView t2 = new TextView(parent.getContext());
				t2.setId(android.R.id.text2);
				t2.setTextColor(Color.parseColor("#94A3B8"));
				t2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
				t2.setMaxLines(1);
				t2.setEllipsize(TextUtils.TruncateAt.END);
				LinearLayout.LayoutParams t2Lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				t2Lp.topMargin = (int) (3.5f * d);
				t2.setLayoutParams(t2Lp);
				col.addView(t2);
				row.addView(col);

				LinearLayout rightCol = new LinearLayout(parent.getContext());
				rightCol.setOrientation(LinearLayout.VERTICAL);
				rightCol.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
				rightCol.setMinimumWidth((int) (46 * d));
				LinearLayout.LayoutParams rmLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				rmLp.leftMargin = (int) (8 * d);
				rightCol.setLayoutParams(rmLp);

				TextView tvInboxTime = new TextView(parent.getContext());
				tvInboxTime.setTag("inbox_time");
				tvInboxTime.setTextColor(Color.parseColor("#64748B"));
				tvInboxTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
				tvInboxTime.setSingleLine(true);
				tvInboxTime.setMaxLines(1);
				tvInboxTime.setEllipsize(null);
				tvInboxTime.setGravity(Gravity.END);
				tvInboxTime.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
				rightCol.addView(tvInboxTime);

				LinearLayout rightMeta = new LinearLayout(parent.getContext());
				rightMeta.setOrientation(LinearLayout.HORIZONTAL);
				rightMeta.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
				LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				metaLp.topMargin = (int) (4 * d);
				rightMeta.setLayoutParams(metaLp);

				ImageView ivPin = new ImageView(parent.getContext());
				ivPin.setTag("pin_icon");
				LinearLayout.LayoutParams pinLp = new LinearLayout.LayoutParams((int) (15 * d), (int) (15 * d));
				ivPin.setLayoutParams(pinLp);
				ivPin.setImageResource(R.drawable.ic_pin);
				ivPin.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);
				ivPin.setVisibility(View.GONE);
				rightMeta.addView(ivPin);

				TextView tvUnread = new TextView(parent.getContext());
				tvUnread.setTag("unread_badge");
				tvUnread.setTextColor(Color.WHITE);
				tvUnread.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
				tvUnread.setTypeface(null, Typeface.BOLD);
				tvUnread.setGravity(Gravity.CENTER);
				tvUnread.setMinWidth((int) (20 * d));
				tvUnread.setPadding((int) (6 * d), (int) (2 * d), (int) (6 * d), (int) (2 * d));
				GradientDrawable uBg = new GradientDrawable();
				uBg.setColor(badgeColor);
				uBg.setCornerRadius(999f);
				tvUnread.setBackground(uBg);
				LinearLayout.LayoutParams ubLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, (int) (20 * d));
				ubLp.leftMargin = (int) (6 * d);
				tvUnread.setLayoutParams(ubLp);
				tvUnread.setVisibility(View.GONE);
				rightMeta.addView(tvUnread);

				rightCol.addView(rightMeta);
				row.addView(rightCol);
				return new RecyclerView.ViewHolder(row) {};
			}

			@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
				final String[] it = items.get(pos);
				String[] live = getCachedUser(it[0]);
				FrameLayout avRing = holder.itemView.findViewById(android.R.id.background);
				ImageView iv = holder.itemView.findViewById(android.R.id.icon);
				TextView t1 = holder.itemView.findViewById(android.R.id.text1);
				TextView t2 = holder.itemView.findViewById(android.R.id.text2);
				ImageView ivPin = holder.itemView.findViewWithTag("pin_icon");
				TextView tvUnread = holder.itemView.findViewWithTag("unread_badge");
				t1.setText(live[0]);
				applyUserRoleBadge(t1, live.length > 3 ? live[3] : "", d);
				TextView tvInboxTime = holder.itemView.findViewWithTag("inbox_time");
				if (isInboxSearchOpen) {
					if (ivPin != null) ivPin.setVisibility(View.GONE);
					if (tvUnread != null) tvUnread.setVisibility(View.GONE);
					if (tvInboxTime != null) tvInboxTime.setVisibility(View.GONE);
					t2.setVisibility(View.GONE);
				} else {
					if (tvInboxTime != null) {
						String ts = it.length > 4 ? formatInboxTimestamp(it[4]) : "";
						tvInboxTime.setText(ts);
						tvInboxTime.setVisibility(ts.isEmpty() ? View.GONE : View.VISIBLE);
					}
					t2.setVisibility(View.VISIBLE);
					if (ivPin != null) ivPin.setVisibility(pinnedPeers.contains(it[0]) ? View.VISIBLE : View.GONE);
					Integer uCountObj = unreadCounts.get(it[0]);
					int uCount = uCountObj == null ? 0 : uCountObj;
					if (tvUnread != null) {
						if (uCount > 0) {
							tvUnread.setText(uCount > 99 ? "99+" : String.valueOf(uCount));
							tvUnread.setVisibility(View.VISIBLE);
						} else {
							tvUnread.setVisibility(View.GONE);
						}
					}
					if (inboxTypingPeers.contains(it[0])) {
						t2.setText("Mengetik...");
						t2.setTextColor(Color.parseColor("#38BDF8"));
					} else {
						String previewTxt = it[2];
						if (previewTxt.startsWith("[FLIIX_SHARE:")) previewTxt = "Membagikan video Fliix";
						else if (previewTxt.startsWith(TelegramReportHelper.REPORT_CARD_PREFIX)) previewTxt = TelegramReportHelper.getReportPreview(previewTxt);
						t2.setText(previewTxt);
						t2.setTextColor(Color.parseColor("#94A3B8"));
					}
				}
				if (ANNOUNCEMENT_PEER.equals(it[0])) {
					t1.setText("Announcement");
					t1.setCompoundDrawables(null, null, null, null);
					t2.setText(it[2]);
					t2.setTextColor(Color.parseColor("#94A3B8"));
					t2.setVisibility(View.VISIBLE);
					if (ivPin != null) ivPin.setVisibility(View.GONE);
					int annUnread = countUnreadAnnouncements();
					if (tvUnread != null) {
						if (annUnread > 0) {
							tvUnread.setText(annUnread > 99 ? "99+" : String.valueOf(annUnread));
							tvUnread.setVisibility(View.VISIBLE);
						} else {
							tvUnread.setVisibility(View.GONE);
						}
					}
					TextView tvAnnTime = holder.itemView.findViewWithTag("inbox_time");
					if (tvAnnTime != null) {
						String ts = it.length > 4 ? formatInboxTimestamp(it[4]) : "";
						tvAnnTime.setText(ts);
						tvAnnTime.setVisibility(ts.isEmpty() ? View.GONE : View.VISIBLE);
					}
					iv.setImageResource(R.drawable.ic_announcement);
					iv.setColorFilter(Color.parseColor("#38BDF8"), PorterDuff.Mode.SRC_IN);
					iv.setPadding((int) (13 * d), (int) (13 * d), (int) (13 * d), (int) (13 * d));
					GradientDrawable annBg = new GradientDrawable();
					annBg.setShape(GradientDrawable.OVAL);
					annBg.setColor(Color.parseColor("#1D2E40"));
					iv.setBackground(annBg);
					if (avRing != null) { avRing.setBackground(null); avRing.setOnClickListener(null); }
					holder.itemView.setBackgroundColor(Color.TRANSPARENT);
					holder.itemView.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							if (!selectedInboxPeers.isEmpty()) return;
							peerEmail = ANNOUNCEMENT_PEER;
							updateModeVisibility();
						}
					});
					holder.itemView.setOnLongClickListener(null);
					return;
				}
				if (LIVE_CHAT_PEER.equals(it[0])) {
					t1.setText("Chat Global");
					t1.setCompoundDrawables(null, null, null, null);
					t2.setText(it[2]);
					t2.setTextColor(Color.parseColor("#94A3B8"));
					t2.setVisibility(View.VISIBLE);
					if (ivPin != null) ivPin.setVisibility(View.GONE);
					if (tvUnread != null) tvUnread.setVisibility(View.GONE);
					TextView tvLcTime = holder.itemView.findViewWithTag("inbox_time");
					if (tvLcTime != null) {
						String ts = it.length > 4 ? formatInboxTimestamp(it[4]) : "";
						tvLcTime.setText(ts);
						tvLcTime.setVisibility(ts.isEmpty() ? View.GONE : View.VISIBLE);
					}
					iv.setImageResource(R.drawable.ic_chat);
					iv.setColorFilter(Color.parseColor("#38BDF8"), PorterDuff.Mode.SRC_IN);
					iv.setPadding((int) (12 * d), (int) (12 * d), (int) (12 * d), (int) (12 * d));
					GradientDrawable lcBg = new GradientDrawable();
					lcBg.setShape(GradientDrawable.OVAL);
					lcBg.setColor(Color.parseColor("#1D2E40"));
					iv.setBackground(lcBg);
					if (avRing != null) { avRing.setBackground(null); avRing.setOnClickListener(null); }
					holder.itemView.setBackgroundColor(Color.TRANSPARENT);
					holder.itemView.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							if (!selectedInboxPeers.isEmpty()) return;
							startActivity(new Intent(PrivateChatActivity.this, ChatActivity.class));
						}
					});
					holder.itemView.setOnLongClickListener(null);
					return;
				}
				iv.clearColorFilter();
				iv.setPadding(0, 0, 0, 0);
				iv.setBackground(null);
				String av = !live[1].isEmpty() ? live[1] : it[3];
				if (!av.isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(PrivateChatActivity.this, av, iv, R.drawable.ic_profile);
				else iv.setImageDrawable(createInitialsDrawable(live[0], d));
				boolean isInbSel = selectedInboxPeers.contains(it[0]);
				holder.itemView.setBackgroundColor(isInbSel ? Color.parseColor("#2438BDF8") : Color.TRANSPARENT);
				if (avRing != null) {
					if (storyAuthorEmails.contains(it[0])) {
						GradientDrawable ring = new GradientDrawable();
						ring.setShape(GradientDrawable.OVAL);
						ring.setColor(Color.TRANSPARENT);
						ring.setStroke((int) (2 * d), Color.parseColor("#F97316"));
						avRing.setBackground(ring);
						avRing.setOnClickListener(new View.OnClickListener() {
							@Override public void onClick(View v) { openProfileOrStory(it[0]); }
						});
					} else {
						avRing.setBackground(null);
						avRing.setOnClickListener(null);
					}
				}
				holder.itemView.setOnClickListener(new View.OnClickListener() {
					@Override public void onClick(View v) {
						if (!selectedInboxPeers.isEmpty()) {
							toggleInboxSelection(it[0]);
							return;
						}
						if (isInboxSearchOpen) {
							setInboxSearchOpen(false);
						}
						peerEmail = it[0];
						updateModeVisibility();
					}
				});
				holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
					@Override public boolean onLongClick(View v) {
						toggleInboxSelection(it[0]);
						return true;
					}
				});
			}

			@Override public int getItemCount() { return items.size(); }
		});
	}

	private void renderThread() {
		if (rvThread == null) return;
		final float d = getResources().getDisplayMetrics().density;
		threadMessages.clear();
		final boolean isAnnThread = ANNOUNCEMENT_PEER.equals(peerEmail);
		if (isAnnThread) {
			threadMessages.addAll(announcementMessages);
		} else {
			for (int i = allMessages.size() - 1; i >= 0; i--) {
				HashMap<String, Object> m = allMessages.get(i);
				String s = safeStr(m, "sender_email", "").trim().toLowerCase(Locale.US);
				String r = safeStr(m, "receiver_email", "").trim().toLowerCase(Locale.US);
				if ((s.equals(myEmail) && r.equals(peerEmail)) || (s.equals(peerEmail) && r.equals(myEmail))) {
					threadMessages.add(m);
				}
			}
		}

		final int accent = ThemeAccentHelper.getPrimaryColor(this);
		int readOutCount = 0;
		for (HashMap<String, Object> tm : threadMessages) {
			if (myEmail.equals(safeStr(tm, "sender_email", "").trim().toLowerCase(Locale.US))
				&& "true".equalsIgnoreCase(safeStr(tm, "is_read", ""))) {
				readOutCount++;
			}
		}
		int totalAnnViews = 0;
		int totalAnnVotes = 0;
		if (isAnnThread) {
			for (HashSet<String> vs : announcementViewsByMsg.values()) totalAnnViews += vs.size();
			for (HashMap<String, Integer> pv : announcementPollVotes.values()) totalAnnVotes += pv.size();
		}
		StringBuilder sigBuilder = new StringBuilder();
		sigBuilder.append(peerEmail).append('|').append(threadMessages.size()).append('|').append(readOutCount)
			.append('|').append(totalAnnViews).append('|').append(totalAnnVotes);
		if (!threadMessages.isEmpty()) {
			HashMap<String, Object> last = threadMessages.get(threadMessages.size() - 1);
			sigBuilder.append('|').append(safeStr(last, "id", ""))
				.append('|').append(safeStr(last, "message", ""))
				.append('|').append(safeStr(last, "is_read", ""));
		}
		String newSig = sigBuilder.toString();

		if (threadAdapter == null) {
			threadAdapter = new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
				@NonNull @Override
				public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
					LinearLayout outer = new LinearLayout(parent.getContext());
					outer.setOrientation(LinearLayout.VERTICAL);
					outer.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

					TextView tvDatePill = new TextView(parent.getContext());
					tvDatePill.setTag("date_pill");
					tvDatePill.setTextColor(Color.parseColor("#CBD5E1"));
					tvDatePill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
					tvDatePill.setTypeface(FontHelper.getSemiBold(parent.getContext()), Typeface.NORMAL);
					tvDatePill.setPadding((int) (12 * d), (int) (4 * d), (int) (12 * d), (int) (4 * d));
					GradientDrawable dpBg = new GradientDrawable();
					dpBg.setColor(Color.parseColor("#181D29"));
					dpBg.setCornerRadius(999f);
					tvDatePill.setBackground(dpBg);
					LinearLayout.LayoutParams dpLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
					dpLp.gravity = Gravity.CENTER_HORIZONTAL;
					dpLp.topMargin = (int) (10 * d);
					dpLp.bottomMargin = (int) (6 * d);
					tvDatePill.setLayoutParams(dpLp);
					tvDatePill.setVisibility(View.GONE);
					outer.addView(tvDatePill);

					LinearLayout row = new LinearLayout(parent.getContext());
					row.setTag("msg_row");
					row.setOrientation(LinearLayout.HORIZONTAL);
					row.setPadding((int) (12 * d), (int) (4 * d), (int) (12 * d), (int) (4 * d));
					row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

					ImageView ivAv = new ImageView(parent.getContext());
					ivAv.setId(android.R.id.icon);
					LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams((int) (30 * d), (int) (30 * d));
					avLp.rightMargin = (int) (8 * d);
					avLp.gravity = Gravity.BOTTOM;
					ivAv.setLayoutParams(avLp);
					ivAv.setScaleType(ImageView.ScaleType.CENTER_CROP);
					GradientDrawable abg = new GradientDrawable();
					abg.setShape(GradientDrawable.OVAL);
					abg.setColor(Color.parseColor("#1E293B"));
					ivAv.setBackground(abg);
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) ivAv.setClipToOutline(true);
					row.addView(ivAv);

					LinearLayout bubbleCol = new LinearLayout(parent.getContext());
					bubbleCol.setId(android.R.id.content);
					bubbleCol.setOrientation(LinearLayout.VERTICAL);
					bubbleCol.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
					bubbleCol.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (8 * d));

					FrameLayout shareCard = new FrameLayout(parent.getContext());
					shareCard.setId(android.R.id.widget_frame);
					LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams((int) (185 * d), (int) (235 * d));
					scLp.bottomMargin = (int) (6 * d);
					shareCard.setLayoutParams(scLp);
					GradientDrawable scBg = new GradientDrawable();
					scBg.setColor(Color.parseColor("#0D111A"));
					scBg.setCornerRadius(12 * d);
					shareCard.setBackground(scBg);
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) shareCard.setClipToOutline(true);

					ImageView ivShareThumb = new ImageView(parent.getContext());
					ivShareThumb.setId(android.R.id.icon1);
					ivShareThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
					shareCard.addView(ivShareThumb, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

					ImageView ivSharePlay = new ImageView(parent.getContext());
					ivSharePlay.setId(android.R.id.icon2);
					ivSharePlay.setImageResource(R.drawable.ic_play);
					ivSharePlay.setColorFilter(Color.parseColor("#E6FFFFFF"), PorterDuff.Mode.SRC_IN);
					shareCard.addView(ivSharePlay, new FrameLayout.LayoutParams((int) (42 * d), (int) (42 * d), Gravity.CENTER));

					TextView tvShareBadge = new TextView(parent.getContext());
					tvShareBadge.setId(android.R.id.summary);
					tvShareBadge.setTextColor(Color.WHITE);
					tvShareBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
					tvShareBadge.setPadding((int) (8 * d), (int) (5 * d), (int) (8 * d), (int) (6 * d));
					tvShareBadge.setBackground(new GradientDrawable(
						GradientDrawable.Orientation.BOTTOM_TOP,
						new int[]{Color.parseColor("#CC000000"), Color.TRANSPARENT}
					));
					shareCard.addView(tvShareBadge, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

					shareCard.setVisibility(View.GONE);
					bubbleCol.addView(shareCard);

					LinearLayout pollBox = new LinearLayout(parent.getContext());
					pollBox.setTag("poll_box");
					pollBox.setOrientation(LinearLayout.VERTICAL);
					pollBox.setVisibility(View.GONE);
					pollBox.setLayoutParams(new LinearLayout.LayoutParams((int) (245 * d), ViewGroup.LayoutParams.WRAP_CONTENT));
					bubbleCol.addView(pollBox);

					TextView tvMsg = new TextView(parent.getContext());
					tvMsg.setId(android.R.id.text1);
					tvMsg.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
					tvMsg.setTextColor(Color.WHITE);
					tvMsg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
					tvMsg.setLineSpacing(2 * d, 1f);
					bubbleCol.addView(tvMsg);

					LinearLayout metaRow = new LinearLayout(parent.getContext());
					metaRow.setOrientation(LinearLayout.HORIZONTAL);
					metaRow.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
					LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
					tLp.topMargin = (int) (4 * d);
					tLp.gravity = Gravity.END;
					metaRow.setLayoutParams(tLp);

					ImageView ivEye = new ImageView(parent.getContext());
					ivEye.setTag("msg_eye");
					LinearLayout.LayoutParams eyeLp = new LinearLayout.LayoutParams((int) (13 * d), (int) (13 * d));
					eyeLp.rightMargin = (int) (3 * d);
					ivEye.setLayoutParams(eyeLp);
					ivEye.setImageResource(R.drawable.ic_watch_views);
					ivEye.setColorFilter(Color.parseColor("#B3FFFFFF"), PorterDuff.Mode.SRC_IN);
					ivEye.setVisibility(View.GONE);
					metaRow.addView(ivEye);

					TextView tvViewCount = new TextView(parent.getContext());
					tvViewCount.setTag("msg_view_count");
					tvViewCount.setTextColor(Color.parseColor("#B3FFFFFF"));
					tvViewCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
					LinearLayout.LayoutParams vcLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
					vcLp.rightMargin = (int) (6 * d);
					tvViewCount.setLayoutParams(vcLp);
					tvViewCount.setVisibility(View.GONE);
					metaRow.addView(tvViewCount);

					TextView tvTime = new TextView(parent.getContext());
					tvTime.setId(android.R.id.text2);
					tvTime.setTextColor(Color.parseColor("#B3FFFFFF"));
					tvTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
					metaRow.addView(tvTime);

					ImageView ivTick = new ImageView(parent.getContext());
					ivTick.setTag("msg_tick");
					LinearLayout.LayoutParams tkLp = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
					tkLp.leftMargin = (int) (4 * d);
					ivTick.setLayoutParams(tkLp);
					ivTick.setImageResource(R.drawable.ic_check);
					metaRow.addView(ivTick);

					bubbleCol.addView(metaRow);
					row.addView(bubbleCol);
					outer.addView(row);
					return new RecyclerView.ViewHolder(outer) {};
				}

				@Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
					HashMap<String, Object> m = threadMessages.get(pos);
					boolean isMine = safeStr(m, "sender_email", "").trim().toLowerCase(Locale.US).equals(myEmail);
					LinearLayout outer = (LinearLayout) holder.itemView;
					TextView tvDatePill = outer.findViewWithTag("date_pill");
					LinearLayout row = outer.findViewWithTag("msg_row");
					row.setGravity(isMine ? Gravity.END : Gravity.START);

					String curDate = safeStr(m, "created_at", "");
					String curLabel = formatDatePillLabel(curDate);
					String prevLabel = pos > 0 ? formatDatePillLabel(safeStr(threadMessages.get(pos - 1), "created_at", "")) : "";
					if (!curLabel.isEmpty() && !curLabel.equals(prevLabel)) {
						tvDatePill.setText(curLabel);
						tvDatePill.setVisibility(View.VISIBLE);
					} else {
						tvDatePill.setVisibility(View.GONE);
					}

					ImageView ivAv = row.findViewById(android.R.id.icon);
					LinearLayout bubbleCol = row.findViewById(android.R.id.content);
					FrameLayout shareCard = row.findViewById(android.R.id.widget_frame);
					ImageView ivShareThumb = row.findViewById(android.R.id.icon1);
					ImageView ivSharePlay = row.findViewById(android.R.id.icon2);
					TextView tvShareBadge = row.findViewById(android.R.id.summary);
					TextView tvMsg = row.findViewById(android.R.id.text1);
					LinearLayout pollBox = row.findViewWithTag("poll_box");
					ImageView ivEye = row.findViewWithTag("msg_eye");
					TextView tvViewCount = row.findViewWithTag("msg_view_count");
					TextView tvTime = row.findViewById(android.R.id.text2);
					ImageView ivTick = row.findViewWithTag("msg_tick");

					final boolean isAnnMsg = ANNOUNCEMENT_PEER.equals(peerEmail);
					if (isMine && !isAnnMsg) {
						ivAv.setVisibility(View.GONE);
					} else if (isAnnMsg) {
						ivAv.setVisibility(View.VISIBLE);
						ivAv.setImageResource(R.drawable.ic_announcement);
						ivAv.setColorFilter(Color.parseColor("#38BDF8"), PorterDuff.Mode.SRC_IN);
						ivAv.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
						GradientDrawable pAvBg = new GradientDrawable();
						pAvBg.setShape(GradientDrawable.OVAL);
						pAvBg.setColor(Color.parseColor("#1D2E40"));
						ivAv.setBackground(pAvBg);
					} else {
						ivAv.clearColorFilter();
						ivAv.setPadding(0, 0, 0, 0);
						ivAv.setVisibility(View.VISIBLE);
						String[] peerInfo = getCachedUser(peerEmail);
						if (!peerInfo[1].isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(PrivateChatActivity.this, peerInfo[1], ivAv, R.drawable.ic_profile);
						else ivAv.setImageDrawable(createInitialsDrawable(peerInfo[0], d));
					}
					if (isAnnMsg) row.setGravity(Gravity.START);

					GradientDrawable bg = new GradientDrawable();
					bg.setColor(isMine ? accent : Color.parseColor("#1B2030"));
					float r = 18 * d;
					float tail = 4 * d;
					if (isAnnMsg) {
						bg.setColor(Color.parseColor("#1B2030"));
						bg.setCornerRadii(new float[]{r, r, r, r, r, r, tail, tail});
					} else if (isMine) {
						bg.setCornerRadii(new float[]{r, r, r, r, tail, tail, r, r});
						bg.setStroke((int) (1 * d), Color.parseColor("#33FFFFFF"));
					} else {
						bg.setCornerRadii(new float[]{r, r, r, r, r, r, tail, tail});
					}
					bubbleCol.setBackground(bg);

					String rawMsg = safeStr(m, "message", "");
					String storyRef = safeStr(m, "story_ref", "").trim();
					String msgType = safeStr(m, "msg_type", "text");
					if (pollBox != null) {
						pollBox.removeAllViews();
						pollBox.setVisibility(View.GONE);
					}
					if ("poll".equals(msgType) && pollBox != null) {
						bubbleCol.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (8 * d));
						LinearLayout.LayoutParams pLp = (LinearLayout.LayoutParams) pollBox.getLayoutParams();
						pLp.width = (int) (245 * d);
						pollBox.setLayoutParams(pLp);
						shareCard.setVisibility(View.GONE);
						tvMsg.setVisibility(View.GONE);
						pollBox.setVisibility(View.VISIBLE);
						bindPollIntoBox(pollBox, m, d, accent);
					} else if (rawMsg.startsWith(TelegramReportHelper.REPORT_CARD_PREFIX) && pollBox != null) {
						bubbleCol.setBackground(null);
						bubbleCol.setPadding(0, (int) (2 * d), 0, (int) (2 * d));
						int cardW = Math.min((int) (286 * d), getResources().getDisplayMetrics().widthPixels - (int) (72 * d));
						LinearLayout.LayoutParams pLp = (LinearLayout.LayoutParams) pollBox.getLayoutParams();
						pLp.width = cardW;
						pollBox.setLayoutParams(pLp);
						shareCard.setVisibility(View.GONE);
						shareCard.setOnClickListener(null);
						tvMsg.setVisibility(View.GONE);
						pollBox.setVisibility(View.VISIBLE);
						bindReportCardIntoBox(pollBox, rawMsg, d);
					} else if (rawMsg.isEmpty() && storyRef.startsWith("http")) {
						// Sticker or Announcement photo: render without empty text bubble
						final boolean isAnnPhoto = "image".equals(msgType)
							|| storyRef.toLowerCase(Locale.US).contains("/announcements/");
						bubbleCol.setBackground(null);
						bubbleCol.setPadding(0, (int) (2 * d), 0, (int) (2 * d));
						LinearLayout.LayoutParams scLp = (LinearLayout.LayoutParams) shareCard.getLayoutParams();
						if (isAnnPhoto) {
							if (ANNOUNCEMENT_PEER.equals(peerEmail)) {
								if (bubbleCol.getParent() instanceof LinearLayout) {
									((LinearLayout) bubbleCol.getParent()).setGravity(Gravity.START);
								}
								bubbleCol.setGravity(Gravity.START);
								scLp.gravity = Gravity.START;
							}
							int maxPhotoW = Math.min((int) (290 * d), getResources().getDisplayMetrics().widthPixels - (int) (78 * d));
							scLp.width = ViewGroup.LayoutParams.WRAP_CONTENT;
							scLp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
							scLp.bottomMargin = (int) (4 * d);
							ivShareThumb.setLayoutParams(new FrameLayout.LayoutParams(
								ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.START | Gravity.TOP
							));
							ivShareThumb.setAdjustViewBounds(true);
							ivShareThumb.setMaxWidth(Math.max((int) (180 * d), maxPhotoW));
							ivShareThumb.setMaxHeight((int) (380 * d));
							ivShareThumb.setScaleType(ImageView.ScaleType.FIT_START);
						} else {
							scLp.gravity = Gravity.NO_GRAVITY;
							scLp.width = (int) (140 * d);
							scLp.height = (int) (140 * d);
							scLp.bottomMargin = (int) (2 * d);
							ivShareThumb.setLayoutParams(new FrameLayout.LayoutParams(
								ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
							));
							ivShareThumb.setAdjustViewBounds(false);
							ivShareThumb.setMaxWidth(Integer.MAX_VALUE);
							ivShareThumb.setMaxHeight(Integer.MAX_VALUE);
							ivShareThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
						}
						shareCard.setLayoutParams(scLp);
						GradientDrawable stRoundBg = new GradientDrawable();
						stRoundBg.setColor(Color.TRANSPARENT);
						stRoundBg.setCornerRadius((isAnnPhoto ? 16 : 14) * d);
						shareCard.setBackground(stRoundBg);
						if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) shareCard.setClipToOutline(true);
						shareCard.setVisibility(View.VISIBLE);
						ivSharePlay.setVisibility(View.GONE);
						tvShareBadge.setVisibility(View.GONE);
						DongflixStickerPanelHelper.loadAnimatedSticker(PrivateChatActivity.this, storyRef, ivShareThumb);
						final int stPos = pos;
						final String photoUrl = storyRef;
						shareCard.setOnClickListener(new View.OnClickListener() {
							@Override public void onClick(View v) {
								if (!selectedMsgPositions.isEmpty()) {
									toggleMessageSelection(stPos);
								} else if (isAnnPhoto) {
									showAnnouncementImageViewerDialog(photoUrl);
								}
							}
						});
						shareCard.setOnLongClickListener(new View.OnLongClickListener() {
							@Override public boolean onLongClick(View v) {
								toggleMessageSelection(stPos);
								return true;
							}
						});
						tvMsg.setVisibility(View.GONE);
					} else if (rawMsg.startsWith("[FLIIX_SHARE:") && rawMsg.contains("]")) {
						bubbleCol.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (8 * d));
						ivShareThumb.setLayoutParams(new FrameLayout.LayoutParams(
							ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
						));
						ivShareThumb.setAdjustViewBounds(false);
						ivShareThumb.setMaxHeight(Integer.MAX_VALUE);
						ivShareThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
						LinearLayout.LayoutParams scLp = (LinearLayout.LayoutParams) shareCard.getLayoutParams();
						scLp.width = (int) (185 * d);
						scLp.height = (int) (235 * d);
						scLp.bottomMargin = (int) (6 * d);
						shareCard.setLayoutParams(scLp);
						GradientDrawable scBg = new GradientDrawable();
						scBg.setColor(Color.parseColor("#0D111A"));
						scBg.setCornerRadius(12 * d);
						shareCard.setBackground(scBg);
						tvShareBadge.setVisibility(View.VISIBLE);
						tvMsg.setVisibility(View.VISIBLE);
						int endIdx = rawMsg.indexOf("]");
						String meta = rawMsg.substring("[FLIIX_SHARE:".length(), endIdx);
						String extraCap = rawMsg.substring(endIdx + 1).trim();
						String[] parts = meta.split("\\|", -1);
						final String sPostId = parts.length > 0 ? parts[0] : "";
						String sType = parts.length > 1 ? parts[1] : "video";
						String sUrl = parts.length > 2 ? parts[2] : "";
						String sAuthor = parts.length > 3 ? parts[3] : "Pengguna";

						shareCard.setVisibility(View.VISIBLE);
						ivSharePlay.setVisibility("video".equals(sType) ? View.VISIBLE : View.GONE);
						tvShareBadge.setText(("video".equals(sType) ? "Video Fliix • " : "Foto Fliix • ") + sAuthor);
						if (!sUrl.isEmpty()) {
							Glide.with(PrivateChatActivity.this).load(sUrl).centerCrop().into(ivShareThumb);
						}
						tvMsg.setText(extraCap.isEmpty() ? "Ketuk untuk buka di Fliix" : extraCap);
						shareCard.setOnClickListener(new View.OnClickListener() {
							@Override public void onClick(View v) {
								Intent vi = new Intent(PrivateChatActivity.this, FliixViewerActivity.class);
								vi.putExtra("post_id", sPostId);
								startActivity(vi);
							}
						});
					} else {
						bubbleCol.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (8 * d));
						shareCard.setVisibility(View.GONE);
						shareCard.setOnClickListener(null);
						tvMsg.setVisibility(View.VISIBLE);
						if (rawMsg.startsWith("↪ ") && rawMsg.contains("\n")) {
							int nl = rawMsg.indexOf('\n');
							android.text.SpannableString ss = new android.text.SpannableString(rawMsg);
							ss.setSpan(new android.text.style.ForegroundColorSpan(Color.parseColor("#94A3B8")), 0, nl, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
							ss.setSpan(new android.text.style.RelativeSizeSpan(0.84f), 0, nl, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
							ss.setSpan(new android.text.style.BackgroundColorSpan(Color.parseColor("#26FFFFFF")), 0, nl, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
							tvMsg.setText(ss);
						} else {
							tvMsg.setText(rawMsg);
						}
					}

					tvMsg.setMaxWidth((int) (260 * d));
					tvTime.setText(formatShortTime(curDate));

					if (isAnnMsg) {
						ivTick.setVisibility(View.GONE);
						String msgId = safeStr(m, "id", "");
						HashSet<String> viewers = announcementViewsByMsg.get(msgId);
						int vc = viewers != null ? viewers.size() : 0;
						if (ivEye != null) ivEye.setVisibility(View.VISIBLE);
						if (tvViewCount != null) {
							tvViewCount.setText(String.valueOf(vc));
							tvViewCount.setVisibility(View.VISIBLE);
						}
					} else {
						if (ivEye != null) ivEye.setVisibility(View.GONE);
						if (tvViewCount != null) tvViewCount.setVisibility(View.GONE);
						if (isMine) {
							ivTick.setVisibility(View.VISIBLE);
							boolean isSeen = "true".equalsIgnoreCase(safeStr(m, "is_read", ""))
								|| "true".equalsIgnoreCase(safeStr(m, "seen", ""));
							ivTick.setColorFilter(Color.parseColor(isSeen ? "#38BDF8" : "#CBD5E1"), PorterDuff.Mode.SRC_IN);
						} else {
							ivTick.setVisibility(View.GONE);
						}
					}

					final int posIndex = pos;
					boolean isSel = selectedMsgPositions.contains(posIndex);
					row.setBackgroundColor(isSel ? Color.parseColor("#2438BDF8") : Color.TRANSPARENT);
					bubbleCol.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							if (!selectedMsgPositions.isEmpty()) {
								toggleMessageSelection(posIndex);
							}
						}
					});
					bubbleCol.setOnLongClickListener(new View.OnLongClickListener() {
						@Override public boolean onLongClick(View v) {
							toggleMessageSelection(posIndex);
							return true;
						}
					});
				}

				@Override public int getItemCount() { return threadMessages.size(); }
			};
			rvThread.setAdapter(threadAdapter);
			lastThreadSig = newSig;
			if (!threadMessages.isEmpty() && shouldForceScrollThread) {
				rvThread.scrollToPosition(threadMessages.size() - 1);
				shouldForceScrollThread = false;
			}
			return;
		}

		if (!newSig.equals(lastThreadSig) || shouldForceScrollThread) {
			lastThreadSig = newSig;
			threadAdapter.notifyDataSetChanged();
			if (!threadMessages.isEmpty() && shouldForceScrollThread) {
				rvThread.scrollToPosition(threadMessages.size() - 1);
				shouldForceScrollThread = false;
			}
		}
	}

	private void showChatMessageActionsSheet(final String msgId, final String msgText, final boolean isMine) {
		final float d = getResources().getDisplayMetrics().density;
		final com.google.android.material.bottomsheet.BottomSheetDialog dlg = new com.google.android.material.bottomsheet.BottomSheetDialog(this);
		dlg.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
			@Override public void onShow(android.content.DialogInterface dialog) {
				View s = dlg.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (s != null) s.setBackgroundColor(Color.TRANSPARENT);
			}
		});
		LinearLayout box = new LinearLayout(this);
		box.setOrientation(LinearLayout.VERTICAL);
		box.setPadding((int) (18 * d), (int) (14 * d), (int) (18 * d), (int) (22 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#131722"));
		bg.setCornerRadii(new float[]{20 * d, 20 * d, 20 * d, 20 * d, 0, 0, 0, 0});
		box.setBackground(bg);

		String[] actions = (isMine && !msgId.isEmpty())
			? new String[]{"Balas", "Salin", "Edit", "Hapus"}
			: new String[]{"Balas", "Salin"};
		for (final String act : actions) {
			TextView tv = new TextView(this);
			tv.setText(act);
			tv.setTextColor("Hapus".equals(act) ? Color.parseColor("#FB7185") : Color.WHITE);
			tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
			tv.setPadding((int) (8 * d), (int) (13 * d), (int) (8 * d), (int) (13 * d));
			tv.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					dlg.dismiss();
					if ("Balas".equals(act)) {
						activeReplyQuote = msgText.length() > 60 ? msgText.substring(0, 60) + "..." : msgText;
						tvReplyPreview.setText("Membalas: " + activeReplyQuote);
						replyBar.setVisibility(View.VISIBLE);
						etMsgInput.requestFocus();
					} else if ("Salin".equals(act)) {
						android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
						if (cm != null) cm.setPrimaryClip(android.content.ClipData.newPlainText("pesan", msgText));
						DongflixToast.show(PrivateChatActivity.this, "Pesan disalin");
					} else if ("Edit".equals(act)) {
						editingMessageId = msgId;
						activeReplyQuote = "";
						if (tvReplyPreview != null) tvReplyPreview.setText("Mengedit pesan...");
						if (replyBar != null) replyBar.setVisibility(View.VISIBLE);
						if (etMsgInput != null) {
							etMsgInput.setText(msgText);
							etMsgInput.setSelection(msgText.length());
							etMsgInput.requestFocus();
						}
					} else if ("Hapus".equals(act)) {
						FeedStorageConfig.deletePrivateMessageInSupabase(msgId, new FeedStorageConfig.SupabasePostCallback() {
							@Override public void onSuccess() { fetchMessagesFromNetwork(false); }
							@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
						});
					}
				}
			});
			box.addView(tv);
		}
		dlg.setContentView(box);
		dlg.show();
	}

	private void scheduleUserSearch(final String rawQuery) {
		if (searchDebounceRunnable != null) {
			searchDebounceHandler.removeCallbacks(searchDebounceRunnable);
		}
		final String trimmed = rawQuery != null ? rawQuery.trim() : "";
		if (trimmed.length() < 2) {
			activeSearchToken = "";
			searchResults.clear();
			return;
		}
		activeSearchToken = trimmed.toLowerCase(Locale.US);
		searchDebounceRunnable = new Runnable() {
			@Override public void run() {
				runCaseInsensitivePrefixSearch(trimmed);
			}
		};
		searchDebounceHandler.postDelayed(searchDebounceRunnable, 300L);
	}

	private void runCaseInsensitivePrefixSearch(final String rawQuery) {
		final String token = rawQuery.toLowerCase(Locale.US);
		if (!token.equals(activeSearchToken) || isFinishing() || isDestroyed()) return;

		String lower = rawQuery.toLowerCase(Locale.US);
		String cap = lower.substring(0, 1).toUpperCase(Locale.US) + lower.substring(1);
		String upper = rawQuery.toUpperCase(Locale.US);

		final HashSet<String> variants = new HashSet<>();
		variants.add(lower);
		variants.add(cap);
		if (!rawQuery.equals(lower) && !rawQuery.equals(cap)) variants.add(rawQuery);
		if (rawQuery.length() <= 4) variants.add(upper);

		final HashMap<String, String[]> merged = new HashMap<>();
		final String[] fields = new String[]{"username", "name"};
		com.google.firebase.database.DatabaseReference usersRef =
			FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users");

		for (String field : fields) {
			for (String v : variants) {
				usersRef.orderByChild(field)
					.startAt(v)
					.endAt(v + "\uf8ff")
					.limitToFirst(15)
					.addListenerForSingleValueEvent(new ValueEventListener() {
						@Override public void onDataChange(@NonNull DataSnapshot snap) {
							if (isFinishing() || isDestroyed() || !token.equals(activeSearchToken)) return;
							boolean added = false;
							for (DataSnapshot ch : snap.getChildren()) {
								String key = ch.getKey();
								if (key == null) continue;
								String em = key.replace(",", ".").trim().toLowerCase(Locale.US);
								if (em.equals(myEmail)) continue;
								String n = ch.child("name").getValue() != null ? ch.child("name").getValue().toString().trim() : "";
								String u = ch.child("username").getValue() != null ? ch.child("username").getValue().toString().trim() : "";
								String av = ch.child("photoURL").getValue() != null ? ch.child("photoURL").getValue().toString().trim() : "";
								if (n.isEmpty()) n = !u.isEmpty() ? u : (em.contains("@") ? em.substring(0, em.indexOf("@")) : em);
								userCache.put(em, new String[]{n, av, u});
								if (!merged.containsKey(em)) {
									merged.put(em, new String[]{em, n, u, av});
									added = true;
								}
							}
							if (added) {
								searchResults.clear();
								searchResults.addAll(merged.values());
								if (peerEmail.isEmpty()) renderInbox();
							}
						}
						@Override public void onCancelled(@NonNull DatabaseError error) {}
					});
			}
		}
	}

	private void loadFirebaseUsersList() {
		// Kept intentionally empty; user search now uses debounced prefix queries (limitToFirst(15)).
	}

	private void resolveProfile(final String email, final Runnable onDone) {
		if (email == null || email.isEmpty()) return;
		if (userCache.containsKey(email) || pendingProfiles.contains(email)) return;
		pendingProfiles.add(email);
		String key = email.replace(".", ",");
		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users").child(key)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snap) {
					pendingProfiles.remove(email);
					if (snap.exists()) {
						String n = snap.child("name").getValue() != null ? snap.child("name").getValue().toString().trim() : "";
						String av = snap.child("photoURL").getValue() != null ? snap.child("photoURL").getValue().toString().trim() : "";
						String u = snap.child("username").getValue() != null ? snap.child("username").getValue().toString().trim() : "";
						if (n.isEmpty()) n = !u.isEmpty() ? u : email;
						String role = "";
						String st = snap.child("status").getValue() != null ? snap.child("status").getValue().toString().trim() : "";
						String rl = snap.child("role").getValue() != null ? snap.child("role").getValue().toString().trim() : "";
						boolean isAdm = "zahrulms01@gmail.com".equalsIgnoreCase(email) || "admin".equalsIgnoreCase(st) || "admin".equalsIgnoreCase(rl);
						boolean isDon = Boolean.TRUE.equals(snap.child("isDonatur").getValue()) || "donatur".equalsIgnoreCase(st) || "true".equalsIgnoreCase(String.valueOf(snap.child("isDonatur").getValue()));
						if (isAdm) role = "admin";
						else if (isDon) role = "donatur";
						userCache.put(email, new String[]{n, av, u, role});
						if (onDone != null) onDone.run();
					}
				}
				@Override public void onCancelled(@NonNull DatabaseError error) { pendingProfiles.remove(email); }
			});
	}

	private String[] getCachedUser(String email) {
		String[] info = userCache.get(email);
		if (info != null) return info;
		String fb = email.contains("@") ? email.substring(0, email.indexOf("@")) : email;
		return new String[]{fb, "", "", ""};
	}

	private void applyUserRoleBadge(TextView tv, String role, float d) {
		if (tv == null) return;
		int iconRes = 0;
		if ("admin".equalsIgnoreCase(role)) iconRes = R.drawable.ic_crown_admin;
		else if ("moderator".equalsIgnoreCase(role)) iconRes = R.drawable.ic_moderator_badge;
		else if ("donatur".equalsIgnoreCase(role)) iconRes = R.drawable.ic_verified_blue;
		if (iconRes != 0) {
			android.graphics.drawable.Drawable dr = androidx.core.content.ContextCompat.getDrawable(this, iconRes);
			if (dr != null) {
				int sz = (int) (15 * d);
				dr.setBounds(0, 0, sz, sz);
				tv.setCompoundDrawables(null, null, dr, null);
				tv.setCompoundDrawablePadding((int) (4 * d));
				return;
			}
		}
		tv.setCompoundDrawables(null, null, null, null);
	}

	private void loadLiveChatPreview() {
		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("live_chat")
			.limitToLast(1)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snapshot) {
					if (isFinishing() || isDestroyed()) return;
					for (DataSnapshot child : snapshot.getChildren()) {
						String author = child.child("author").getValue() != null ? String.valueOf(child.child("author").getValue()).trim() : "";
						if (author.isEmpty() && child.child("username").getValue() != null) {
							author = String.valueOf(child.child("username").getValue()).trim();
						}
						if (author.isEmpty()) author = "Anonim";
						String text = child.child("text").getValue() != null ? String.valueOf(child.child("text").getValue()).trim() : "";
						String st = child.child("stickerUrl").getValue() != null ? String.valueOf(child.child("stickerUrl").getValue()).trim() : "";
						if (text.isEmpty() && !st.isEmpty()) text = "Stiker";
						if (text.isEmpty()) text = "Obrolan baru";
						liveChatLastPreview = author + ": " + text;

						Object tsObj = child.child("timestamp").getValue();
						long tsMs = 0L;
						if (tsObj instanceof Number) tsMs = ((Number) tsObj).longValue();
						else if (tsObj != null) {
							try { tsMs = Long.parseLong(tsObj.toString().trim()); } catch (Exception ignored) {}
						}
						if (tsMs > 0L) {
							SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
							iso.setTimeZone(TimeZone.getTimeZone("UTC"));
							liveChatLastIso = iso.format(new Date(tsMs));
						}
						liveChatLoaded = true;
						break;
					}
					if (!liveChatLoaded) liveChatLoaded = true;
					renderInbox();
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private long parseIsoUtcMillis(String isoUtc) {
		if (isoUtc == null || isoUtc.length() < 16) return 0L;
		try {
			SimpleDateFormat inFmt = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
			inFmt.setTimeZone(TimeZone.getTimeZone("UTC"));
			Date d = inFmt.parse(isoUtc.substring(0, 19));
			return d != null ? d.getTime() : 0L;
		} catch (Exception e) {
			return 0L;
		}
	}

	private String formatInboxTimestamp(String isoUtc) {
		if (isoUtc == null || isoUtc.length() < 16) return "";
		try {
			SimpleDateFormat inFmt = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
			inFmt.setTimeZone(TimeZone.getTimeZone("UTC"));
			Date d = inFmt.parse(isoUtc.substring(0, 19));
			if (d == null) return "";
			TimeZone wib = TimeZone.getTimeZone("Asia/Jakarta");
			SimpleDateFormat dayKey = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
			dayKey.setTimeZone(wib);
			String msgDay = dayKey.format(d);
			long nowMs = System.currentTimeMillis();
			if (msgDay.equals(dayKey.format(new Date(nowMs)))) {
				SimpleDateFormat hm = new SimpleDateFormat("HH.mm", Locale.US);
				hm.setTimeZone(wib);
				return hm.format(d);
			}
			if (msgDay.equals(dayKey.format(new Date(nowMs - 86400000L)))) {
				return "Kemarin";
			}
			long diffDays = (nowMs - d.getTime()) / 86400000L;
			if (diffDays >= 0 && diffDays < 7) {
				SimpleDateFormat dayName = new SimpleDateFormat("EEEE", new Locale("id", "ID"));
				dayName.setTimeZone(wib);
				return dayName.format(d);
			}
			SimpleDateFormat shortDate = new SimpleDateFormat("dd/MM/yy", Locale.US);
			shortDate.setTimeZone(wib);
			return shortDate.format(d);
		} catch (Exception e) {
			return "";
		}
	}

	private String formatShortTime(String isoUtc) {
		if (isoUtc == null || isoUtc.length() < 16) return "";
		try {
			String clean = isoUtc.substring(0, 19);
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
			sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
			Date d = sdf.parse(clean);
			if (d == null) return "";
			return new SimpleDateFormat("HH:mm", Locale.US).format(d);
		} catch (Exception e) {
			return "";
		}
	}

	private ImageView buildSelHeaderIcon(int resId, int tintColor, float d, View.OnClickListener onClick) {
		ImageView iv = new ImageView(this);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) (38 * d), (int) (38 * d));
		lp.leftMargin = (int) (2 * d);
		iv.setLayoutParams(lp);
		iv.setPadding((int) (9 * d), (int) (9 * d), (int) (9 * d), (int) (9 * d));
		iv.setImageResource(resId);
		iv.setColorFilter(tintColor, PorterDuff.Mode.SRC_IN);
		iv.setOnClickListener(onClick);
		return iv;
	}

	private void toggleMessageSelection(int pos) {
		if (pos < 0 || pos >= threadMessages.size()) return;
		if (selectedMsgPositions.contains(pos)) selectedMsgPositions.remove(pos);
		else selectedMsgPositions.add(pos);
		updateSelectionHeaderUI();
		if (rvThread.getAdapter() != null) rvThread.getAdapter().notifyDataSetChanged();
	}

	private void clearMessageSelection() {
		selectedMsgPositions.clear();
		updateSelectionHeaderUI();
		if (rvThread.getAdapter() != null) rvThread.getAdapter().notifyDataSetChanged();
	}

	private void updateSelectionHeaderUI() {
		int count = selectedMsgPositions.size();
		if (count <= 0) {
			if (threadTopSelection != null) threadTopSelection.setVisibility(View.GONE);
			if (threadTopNormal != null) threadTopNormal.setVisibility(View.VISIBLE);
			return;
		}
		if (threadTopNormal != null) threadTopNormal.setVisibility(View.GONE);
		if (threadTopSelection != null) threadTopSelection.setVisibility(View.VISIBLE);
		if (tvThreadSelCount != null) tvThreadSelCount.setText(count + " terpilih");

		boolean allMine = true;
		boolean singleHasId = false;
		for (int p : selectedMsgPositions) {
			if (p < 0 || p >= threadMessages.size()) continue;
			HashMap<String, Object> m = threadMessages.get(p);
			String sender = safeStr(m, "sender_email", "").toLowerCase(Locale.US);
			if (!myEmail.equals(sender)) allMine = false;
			if (count == 1 && !safeStr(m, "id", "").isEmpty()) singleHasId = true;
		}
		if (ivSelReply != null) ivSelReply.setVisibility(count == 1 ? View.VISIBLE : View.GONE);
		if (ivSelEdit != null) ivSelEdit.setVisibility((count == 1 && allMine && singleHasId) ? View.VISIBLE : View.GONE);
		if (ivSelDelete != null) ivSelDelete.setVisibility((allMine && count > 0) ? View.VISIBLE : View.GONE);
	}

	private void handleSelReply() {
		if (selectedMsgPositions.size() != 1) return;
		int pos = selectedMsgPositions.iterator().next();
		if (pos < 0 || pos >= threadMessages.size()) return;
		HashMap<String, Object> m = threadMessages.get(pos);
		String raw = safeStr(m, "message", "").trim();
		if (raw.startsWith("↪ ") && raw.contains("\n")) {
			raw = raw.substring(raw.indexOf('\n') + 1).trim();
		}
		if (raw.isEmpty()) raw = "Pesan";
		editingMessageId = "";
		activeReplyQuote = raw.length() > 60 ? raw.substring(0, 60) + "..." : raw;
		if (tvReplyPreview != null) tvReplyPreview.setText("Membalas: " + activeReplyQuote);
		if (replyBar != null) replyBar.setVisibility(View.VISIBLE);
		clearMessageSelection();
		if (etMsgInput != null) etMsgInput.requestFocus();
	}

	private void handleSelEdit() {
		if (selectedMsgPositions.size() != 1) return;
		int pos = selectedMsgPositions.iterator().next();
		if (pos < 0 || pos >= threadMessages.size()) return;
		HashMap<String, Object> m = threadMessages.get(pos);
		String msgId = safeStr(m, "id", "");
		String msgText = safeStr(m, "message", "");
		clearMessageSelection();
		if (msgId.isEmpty()) return;
		editingMessageId = msgId;
		activeReplyQuote = "";
		if (tvReplyPreview != null) tvReplyPreview.setText("Mengedit pesan...");
		if (replyBar != null) replyBar.setVisibility(View.VISIBLE);
		if (etMsgInput != null) {
			etMsgInput.setText(msgText);
			etMsgInput.setSelection(msgText.length());
			etMsgInput.requestFocus();
		}
	}

	private void handleSelCopy() {
		StringBuilder sb = new StringBuilder();
		ArrayList<Integer> sorted = new ArrayList<>(selectedMsgPositions);
		java.util.Collections.sort(sorted);
		for (int p : sorted) {
			if (p < 0 || p >= threadMessages.size()) continue;
			if (sb.length() > 0) sb.append("\n");
			sb.append(safeStr(threadMessages.get(p), "message", ""));
		}
		android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
		if (cm != null && sb.length() > 0) {
			cm.setPrimaryClip(android.content.ClipData.newPlainText("pesan", sb.toString()));
			DongflixToast.show(this, "Pesan disalin");
		}
		clearMessageSelection();
	}

	private void handleSelForward() {
		final StringBuilder sb = new StringBuilder();
		ArrayList<Integer> sorted = new ArrayList<>(selectedMsgPositions);
		java.util.Collections.sort(sorted);
		for (int p : sorted) {
			if (p < 0 || p >= threadMessages.size()) continue;
			if (sb.length() > 0) sb.append("\n");
			sb.append(safeStr(threadMessages.get(p), "message", ""));
		}
		final String forwardTxt = sb.toString().trim();
		clearMessageSelection();
		if (forwardTxt.isEmpty()) return;

		ArrayList<String[]> targets = new ArrayList<>(allFirebaseUsers);
		if (targets.isEmpty()) {
			for (String em : userCache.keySet()) {
				if (em.equals(myEmail)) continue;
				String[] info = userCache.get(em);
				if (info != null) targets.add(new String[]{em, info[0], info[2], info[1]});
			}
		}
		if (targets.isEmpty()) {
			DongflixToast.show(this, "Belum ada daftar pengguna");
			return;
		}
		final String[] names = new String[targets.size()];
		final String[] emails = new String[targets.size()];
		for (int i = 0; i < targets.size(); i++) {
			String[] u = targets.get(i);
			names[i] = u[1] + (u[2].isEmpty() ? "" : " (@" + u[2] + ")");
			emails[i] = u[0];
		}
		new android.app.AlertDialog.Builder(this)
			.setTitle("Teruskan pesan ke...")
			.setItems(names, new android.content.DialogInterface.OnClickListener() {
				@Override public void onClick(android.content.DialogInterface d1, int which) {
					final String destEmail = emails[which];
					FeedStorageConfig.sendPrivateMessageToSupabase(myEmail, destEmail, forwardTxt, "", new FeedStorageConfig.SupabasePostCallback() {
						@Override public void onSuccess() {
							DongflixToast.show(PrivateChatActivity.this, "Pesan diteruskan ke " + names[which]);
							fetchMessagesFromNetwork(false);
						}
						@Override public void onError(String message) {
							DongflixToast.show(PrivateChatActivity.this, message);
						}
					});
				}
			})
			.setNegativeButton("Batal", null)
			.show();
	}

	private void handleSelDelete() {
		final ArrayList<String> ids = new ArrayList<>();
		for (int p : selectedMsgPositions) {
			if (p < 0 || p >= threadMessages.size()) continue;
			String id = safeStr(threadMessages.get(p), "id", "");
			if (!id.isEmpty()) ids.add(id);
		}
		clearMessageSelection();
		if (ids.isEmpty()) return;
		if (ANNOUNCEMENT_PEER.equals(peerEmail)) {
			if (!ADMIN_EMAIL.equalsIgnoreCase(myEmail)) return;
			for (String id : ids) {
				FeedStorageConfig.deleteAnnouncementInSupabase(id, new FeedStorageConfig.SupabasePostCallback() {
					@Override public void onSuccess() { loadAnnouncementsFromNetwork(); }
					@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
				});
			}
			return;
		}
		for (String id : ids) {
			FeedStorageConfig.deletePrivateMessageInSupabase(id, new FeedStorageConfig.SupabasePostCallback() {
				@Override public void onSuccess() { fetchMessagesFromNetwork(false); }
				@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
			});
		}
	}

	private void loadInboxFlags() {
		SharedPreferences sp = getSharedPreferences(CACHE_PREFS, MODE_PRIVATE);
		pinnedPeers.clear();
		archivedPeers.clear();
		deletedPeers.clear();
		pinnedPeers.addAll(sp.getStringSet("pinned_" + myEmail, new HashSet<String>()));
		archivedPeers.addAll(sp.getStringSet("archived_" + myEmail, new HashSet<String>()));
		deletedPeers.addAll(sp.getStringSet("deleted_" + myEmail, new HashSet<String>()));
	}

	private void saveInboxFlags() {
		getSharedPreferences(CACHE_PREFS, MODE_PRIVATE).edit()
			.putStringSet("pinned_" + myEmail, new HashSet<>(pinnedPeers))
			.putStringSet("archived_" + myEmail, new HashSet<>(archivedPeers))
			.putStringSet("deleted_" + myEmail, new HashSet<>(deletedPeers))
			.apply();
	}

	private void toggleInboxSelection(String peer) {
		if (peer == null || peer.isEmpty()) return;
		if (selectedInboxPeers.contains(peer)) selectedInboxPeers.remove(peer);
		else selectedInboxPeers.add(peer);
		updateInboxSelectionHeader();
		renderInbox();
	}

	private void clearInboxSelection() {
		selectedInboxPeers.clear();
		updateInboxSelectionHeader();
		renderInbox();
	}

	private void updateInboxSelectionHeader() {
		int c = selectedInboxPeers.size();
		if (c <= 0) {
			if (inboxTopSelection != null) inboxTopSelection.setVisibility(View.GONE);
			if (inboxTopNormal != null) inboxTopNormal.setVisibility(View.VISIBLE);
		} else {
			if (inboxTopNormal != null) inboxTopNormal.setVisibility(View.GONE);
			if (inboxTopSelection != null) inboxTopSelection.setVisibility(View.VISIBLE);
			if (tvInboxSelCount != null) tvInboxSelCount.setText(c + " dipilih");
		}
	}

	private void updateInboxHeaderState() {
		if (tvInboxTitle != null) {
			tvInboxTitle.setText(isViewingArchived ? "Diarsipkan" : "Pesan");
		}
		if (ivInboxArchiveTop != null) {
			ivInboxArchiveTop.setVisibility((!isViewingArchived && !archivedPeers.isEmpty()) ? View.VISIBLE : View.GONE);
		}
	}

	private void loadChatSettingsFromSupabase() {
		FeedStorageConfig.fetchPrivateChatSettings(myEmail, new FeedStorageConfig.SupabaseListCallback() {
			@Override public void onSuccess(ArrayList<HashMap<String, Object>> settings) {
				if (isFinishing() || isDestroyed() || settings == null) return;
				pinnedPeers.clear();
				archivedPeers.clear();
				for (HashMap<String, Object> s : settings) {
					String p = safeStr(s, "peer_email", "").trim().toLowerCase(Locale.US);
					if (p.isEmpty()) continue;
					if ("true".equalsIgnoreCase(safeStr(s, "is_pinned", ""))) pinnedPeers.add(p);
					if ("true".equalsIgnoreCase(safeStr(s, "is_archived", ""))) archivedPeers.add(p);
				}
				saveInboxFlags();
				updateInboxHeaderState();
				if (peerEmail.isEmpty()) renderInbox();
			}
			@Override public void onError(String message) {}
		});
	}

	private void markConversationReadIfNeeded() {
		if (peerEmail.isEmpty() || myEmail.isEmpty()) return;
		boolean hasUnread = false;
		for (HashMap<String, Object> m : allMessages) {
			String s = safeStr(m, "sender_email", "").trim().toLowerCase(Locale.US);
			String r = safeStr(m, "receiver_email", "").trim().toLowerCase(Locale.US);
			if (s.equals(peerEmail) && r.equals(myEmail) && !"true".equalsIgnoreCase(safeStr(m, "is_read", ""))) {
				m.put("is_read", "true");
				hasUnread = true;
			}
		}
		if (hasUnread) {
			saveCachedMessages();
			FeedStorageConfig.markPrivateConversationReadInSupabase(myEmail, peerEmail);
		}
	}

	private void setViewingArchived(boolean archived) {
		if (isViewingArchived == archived) return;
		isViewingArchived = archived;
		updateInboxHeaderState();
		renderInbox();
		if (inboxContainer != null) {
			float w = getResources().getDisplayMetrics().widthPixels;
			inboxContainer.animate().cancel();
			inboxContainer.setTranslationX(archived ? w * 0.35f : -w * 0.35f);
			inboxContainer.animate().translationX(0f).setDuration(220L)
				.setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
		}
	}

	private String buildTypingPairKey(String a, String b) {
		String ka = a.replace(".", ",");
		String kb = b.replace(".", ",");
		return ka.compareTo(kb) <= 0 ? (ka + "__" + kb) : (kb + "__" + ka);
	}

	private void updateMyTypingState(boolean typing) {
		if (myEmail.isEmpty()) return;
		String targetPeer = peerEmail;
		if (typing && !targetPeer.isEmpty()) {
			String pair = buildTypingPairKey(myEmail, targetPeer);
			activeTypingPairKey = pair;
			isCurrentlyMarkedTyping = true;
			com.google.firebase.database.DatabaseReference ref = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
				.getReference("private_chat_typing").child(pair).child(myEmail.replace(".", ","));
			ref.onDisconnect().removeValue();
			ref.setValue(System.currentTimeMillis());
		} else if (isCurrentlyMarkedTyping && !activeTypingPairKey.isEmpty()) {
			isCurrentlyMarkedTyping = false;
			FirebaseDatabase.getInstance(FIREBASE_DB_URL)
				.getReference("private_chat_typing").child(activeTypingPairKey).child(myEmail.replace(".", ","))
				.removeValue();
		}
	}

	private void attachPeerTypingListener() {
		detachPeerTypingListener();
		if (myEmail.isEmpty() || peerEmail.isEmpty()) return;
		String pair = buildTypingPairKey(myEmail, peerEmail);
		activePeerTypingRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("private_chat_typing").child(pair).child(peerEmail.replace(".", ","));
		activePeerTypingListener = new ValueEventListener() {
			@Override public void onDataChange(@NonNull DataSnapshot snap) {
				if (isFinishing() || isDestroyed() || peerEmail.isEmpty()) return;
				if (snap.exists() && snap.getValue() != null) {
					showTypingBubble();
				} else {
					hideTypingBubble();
				}
			}
			@Override public void onCancelled(@NonNull DatabaseError error) {}
		};
		activePeerTypingRef.addValueEventListener(activePeerTypingListener);
	}

	private void detachPeerTypingListener() {
		if (activePeerTypingRef != null && activePeerTypingListener != null) {
			activePeerTypingRef.removeEventListener(activePeerTypingListener);
		}
		activePeerTypingRef = null;
		activePeerTypingListener = null;
	}

	private void syncInboxTypingListeners(ArrayList<String> peers) {
		if (myEmail.isEmpty()) return;
		HashSet<String> keep = new HashSet<>(peers);
		ArrayList<String> toRemove = new ArrayList<>();
		for (String existing : inboxTypingRefs.keySet()) {
			if (!keep.contains(existing)) toRemove.add(existing);
		}
		for (String rem : toRemove) {
			com.google.firebase.database.DatabaseReference r = inboxTypingRefs.remove(rem);
			ValueEventListener l = inboxTypingListeners.remove(rem);
			if (r != null && l != null) r.removeEventListener(l);
			inboxTypingPeers.remove(rem);
		}
		for (final String p : peers) {
			if (inboxTypingRefs.containsKey(p)) continue;
			String pair = buildTypingPairKey(myEmail, p);
			com.google.firebase.database.DatabaseReference ref = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
				.getReference("private_chat_typing").child(pair).child(p.replace(".", ","));
			ValueEventListener listener = new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed()) return;
					boolean typingNow = snap.exists() && snap.getValue() != null;
					boolean changed = typingNow ? inboxTypingPeers.add(p) : inboxTypingPeers.remove(p);
					if (changed && peerEmail.isEmpty() && rvInbox != null && rvInbox.getAdapter() != null) {
						rvInbox.getAdapter().notifyDataSetChanged();
					}
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {}
			};
			inboxTypingRefs.put(p, ref);
			inboxTypingListeners.put(p, listener);
			ref.addValueEventListener(listener);
		}
	}

	private void clearInboxTypingListeners() {
		for (String p : inboxTypingRefs.keySet()) {
			com.google.firebase.database.DatabaseReference r = inboxTypingRefs.get(p);
			ValueEventListener l = inboxTypingListeners.get(p);
			if (r != null && l != null) r.removeEventListener(l);
		}
		inboxTypingRefs.clear();
		inboxTypingListeners.clear();
		inboxTypingPeers.clear();
	}

	private void showTypingBubble() {
		if (typingBubbleRow == null) return;
		if (ivTypingAvatar != null) {
			String[] peerInfo = getCachedUser(peerEmail);
			final float d = getResources().getDisplayMetrics().density;
			if (!peerInfo[1].isEmpty()) DongflixStickerPanelHelper.loadCircularAvatar(this, peerInfo[1], ivTypingAvatar, R.drawable.ic_profile);
			else ivTypingAvatar.setImageDrawable(createInitialsDrawable(peerInfo[0], d));
		}
		typingBubbleRow.setVisibility(View.VISIBLE);
		for (android.animation.ObjectAnimator a : typingAnimators) {
			if (!a.isStarted()) a.start();
		}
	}

	private void hideTypingBubble() {
		if (typingBubbleRow != null) typingBubbleRow.setVisibility(View.GONE);
		stopTypingAnimation();
	}

	private void stopTypingAnimation() {
		for (android.animation.ObjectAnimator a : typingAnimators) {
			a.cancel();
		}
	}

	private void handleInboxPin() {
		if (selectedInboxPeers.isEmpty()) return;
		final String target = selectedInboxPeers.iterator().next();
		final boolean wasPinned = pinnedPeers.contains(target);
		// Unpin all currently pinned peers first (max 1 pinned chat)
		ArrayList<String> oldPinned = new ArrayList<>(pinnedPeers);
		for (String oldP : oldPinned) {
			pinnedPeers.remove(oldP);
			if (!oldP.equals(target) || wasPinned) {
				FeedStorageConfig.upsertPrivateChatSetting(myEmail, oldP, false, archivedPeers.contains(oldP), new FeedStorageConfig.SupabasePostCallback() {
					@Override public void onSuccess() {}
					@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
				});
			}
		}
		if (!wasPinned) {
			pinnedPeers.add(target);
			FeedStorageConfig.upsertPrivateChatSetting(myEmail, target, true, archivedPeers.contains(target), new FeedStorageConfig.SupabasePostCallback() {
				@Override public void onSuccess() {}
				@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
			});
		}
		saveInboxFlags();
		DongflixToast.show(this, wasPinned ? "Semat dilepas" : "Obrolan disematkan");
		clearInboxSelection();
	}

	private void handleInboxArchive() {
		final ArrayList<String> targets = new ArrayList<>(selectedInboxPeers);
		final boolean targetArchive = !isViewingArchived;
		for (String p : targets) {
			if (targetArchive) archivedPeers.add(p);
			else archivedPeers.remove(p);
			final boolean curPin = pinnedPeers.contains(p);
			FeedStorageConfig.upsertPrivateChatSetting(myEmail, p, curPin, targetArchive, new FeedStorageConfig.SupabasePostCallback() {
				@Override public void onSuccess() {}
				@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
			});
		}
		saveInboxFlags();
		if (isViewingArchived && archivedPeers.isEmpty()) isViewingArchived = false;
		updateInboxHeaderState();
		DongflixToast.show(this, targetArchive ? "Obrolan diarsipkan" : "Obrolan dikeluarkan dari arsip");
		clearInboxSelection();
	}

	private void handleInboxDelete() {
		final ArrayList<String> targets = new ArrayList<>(selectedInboxPeers);
		clearInboxSelection();
		if (targets.isEmpty()) return;
		for (final String p : targets) {
			FeedStorageConfig.deletePrivateConversationInSupabase(myEmail, p, new FeedStorageConfig.SupabasePostCallback() {
				@Override public void onSuccess() {
					deletedPeers.remove(p);
					pinnedPeers.remove(p);
					archivedPeers.remove(p);
					saveInboxFlags();
					for (int i = allMessages.size() - 1; i >= 0; i--) {
						HashMap<String, Object> m = allMessages.get(i);
						String s = safeStr(m, "sender_email", "").trim().toLowerCase(Locale.US);
						String r = safeStr(m, "receiver_email", "").trim().toLowerCase(Locale.US);
						if ((s.equals(myEmail) && r.equals(p)) || (s.equals(p) && r.equals(myEmail))) {
							allMessages.remove(i);
						}
					}
					saveCachedMessages();
					updateInboxHeaderState();
					renderInbox();
					DongflixToast.show(PrivateChatActivity.this, "Obrolan dihapus");
				}
				@Override public void onError(String message) {
					DongflixToast.show(PrivateChatActivity.this, message);
				}
			});
		}
	}

	private android.graphics.drawable.Drawable createInitialsDrawable(String name, float d) {
		String initials = "?";
		if (name != null) {
			String clean = name.trim();
			if (!clean.isEmpty()) {
				initials = clean.substring(0, 1).toUpperCase(Locale.US);
			}
		}
		int size = Math.max(48, (int) (44 * d));
		android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888);
		android.graphics.Canvas c = new android.graphics.Canvas(bmp);
		android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
		p.setColor(Color.parseColor("#2B38BDF8"));
		c.drawCircle(size / 2f, size / 2f, size / 2f, p);
		p.setColor(Color.parseColor("#7DD3FC"));
		p.setTextSize(size * 0.38f);
		p.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
		p.setTextAlign(android.graphics.Paint.Align.CENTER);
		android.graphics.Paint.FontMetrics fm = p.getFontMetrics();
		float ty = size / 2f - (fm.ascent + fm.descent) / 2f;
		c.drawText(initials, size / 2f, ty, p);
		return new android.graphics.drawable.BitmapDrawable(getResources(), bmp);
	}

	private String formatDatePillLabel(String isoUtc) {
		if (isoUtc == null || isoUtc.length() < 10) return "";
		try {
			SimpleDateFormat inFmt = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
			inFmt.setTimeZone(TimeZone.getTimeZone("UTC"));
			Date d = inFmt.parse(isoUtc.length() >= 19 ? isoUtc.substring(0, 19) : (isoUtc.substring(0, 10) + "T00:00:00"));
			if (d == null) return "";
			SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
			keyFmt.setTimeZone(TimeZone.getTimeZone("Asia/Jakarta"));
			String msgDay = keyFmt.format(d);
			String today = keyFmt.format(new Date());
			if (today.equals(msgDay)) return "Hari Ini";
			String yesterday = keyFmt.format(new Date(System.currentTimeMillis() - 86400000L));
			if (yesterday.equals(msgDay)) return "Kemarin";
			SimpleDateFormat outFmt = new SimpleDateFormat("dd MMM yyyy", new Locale("id", "ID"));
			outFmt.setTimeZone(TimeZone.getTimeZone("Asia/Jakarta"));
			return outFmt.format(d);
		} catch (Exception e) {
			return "";
		}
	}

	private void setInboxSearchOpen(boolean open) {
		if (isInboxSearchOpen == open) return;
		isInboxSearchOpen = open;
		final float d = getResources().getDisplayMetrics().density;
		android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
		if (open) {
			if (inboxTopNormal != null) inboxTopNormal.setVisibility(View.GONE);
			if (inboxSearchTrigger != null) inboxSearchTrigger.setVisibility(View.GONE);
			if (inboxTopSearch != null) {
				inboxTopSearch.setVisibility(View.VISIBLE);
				inboxTopSearch.setTranslationY(46 * d);
				inboxTopSearch.setAlpha(0f);
				inboxTopSearch.animate().translationY(0f).alpha(1f).setDuration(220L)
					.setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
			}
			if (etSearchInbox != null) {
				etSearchInbox.requestFocus();
				if (imm != null) imm.showSoftInput(etSearchInbox, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
			}
		} else {
			if (etSearchInbox != null) {
				etSearchInbox.setText("");
				etSearchInbox.clearFocus();
				if (imm != null) imm.hideSoftInputFromWindow(etSearchInbox.getWindowToken(), 0);
			}
			if (inboxTopSearch != null) {
				inboxTopSearch.animate().translationY(40 * d).alpha(0f).setDuration(180L)
					.withEndAction(new Runnable() {
						@Override public void run() {
							if (!isInboxSearchOpen) {
								inboxTopSearch.setVisibility(View.GONE);
								inboxTopSearch.setTranslationY(0f);
								inboxTopSearch.setAlpha(1f);
							}
						}
					}).start();
			}
			if (inboxTopNormal != null) {
				inboxTopNormal.setVisibility(View.VISIBLE);
				inboxTopNormal.setAlpha(0f);
				inboxTopNormal.animate().alpha(1f).setDuration(180L).start();
			}
			if (inboxSearchTrigger != null) {
				inboxSearchTrigger.setVisibility(View.VISIBLE);
				inboxSearchTrigger.setTranslationY(-36 * d);
				inboxSearchTrigger.setAlpha(0f);
				inboxSearchTrigger.animate().translationY(0f).alpha(1f).setDuration(220L)
					.setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
			}
		}
		renderInbox();
	}

	private void handleThreadBack() {
		if (!selectedInboxPeers.isEmpty()) {
			clearInboxSelection();
			return;
		}
		if (!selectedMsgPositions.isEmpty()) {
			clearMessageSelection();
			return;
		}
		if (peerEmail.isEmpty() && isInboxSearchOpen) {
			setInboxSearchOpen(false);
			return;
		}
		if (!peerEmail.isEmpty() && stickerPanel != null && stickerPanel.isOpen()) {
			hideStickerPanel();
			return;
		}
		if (!peerEmail.isEmpty() && !openedFromProfile) {
			peerEmail = "";
			updateModeVisibility();
		} else if (isViewingArchived) {
			setViewingArchived(false);
		} else {
			finish();
		}
	}

	@Override
	public void onBackPressed() {
		if (!selectedInboxPeers.isEmpty()) {
			clearInboxSelection();
			return;
		}
		if (!selectedMsgPositions.isEmpty()) {
			clearMessageSelection();
			return;
		}
		if (peerEmail.isEmpty() && isInboxSearchOpen) {
			setInboxSearchOpen(false);
			return;
		}
		if (!peerEmail.isEmpty() && stickerPanel != null && stickerPanel.isOpen()) {
			hideStickerPanel();
			return;
		}
		if (!peerEmail.isEmpty() && !openedFromProfile) {
			peerEmail = "";
			updateModeVisibility();
		} else if (isViewingArchived) {
			setViewingArchived(false);
		} else {
			super.onBackPressed();
		}
	}

	private void toggleStickerPanel() {
		if (stickerPanel == null) return;
		android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
		if (stickerPanel.isOpen()) {
			hideStickerPanel();
			if (etMsgInput != null) {
				etMsgInput.requestFocus();
				if (imm != null) imm.showSoftInput(etMsgInput, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
			}
		} else {
			if (etMsgInput != null && imm != null) {
				imm.hideSoftInputFromWindow(etMsgInput.getWindowToken(), 0);
			}
			stickerPanel.show();
			if (ivStickerToggle != null) {
				ivStickerToggle.setImageResource(R.drawable.ic_keyboard);
			}
			if (rvThread != null && !threadMessages.isEmpty()) {
				rvThread.postDelayed(new Runnable() {
					@Override public void run() {
						if (rvThread != null && !threadMessages.isEmpty()) {
							rvThread.scrollToPosition(threadMessages.size() - 1);
						}
					}
				}, 80L);
			}
		}
	}

	private void hideStickerPanel() {
		if (stickerPanel != null) stickerPanel.hide();
		if (ivStickerToggle != null) ivStickerToggle.setImageResource(R.drawable.ic_sticker);
	}

	private void sendBroadcastToAllUsers(final String txt) {
		DongflixToast.show(this, "Mengirim pesan ke semua pengguna...");
		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users")
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override public void onDataChange(@NonNull DataSnapshot snap) {
					int sentCount = 0;
					for (DataSnapshot ch : snap.getChildren()) {
						String key = ch.getKey();
						if (key == null) continue;
						String dest = key.replace(",", ".").trim().toLowerCase(Locale.US);
						if (dest.isEmpty() || !dest.contains("@") || dest.equals(myEmail)) continue;
						sentCount++;
						FeedStorageConfig.sendPrivateMessageToSupabase(myEmail, dest, txt, "", null);
					}
					HashMap<String, Object> local = new HashMap<>();
					local.put("sender_email", myEmail);
					local.put("receiver_email", BROADCAST_PEER);
					local.put("message", txt);
					local.put("created_at", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(new Date()));
					allMessages.add(0, local);
					renderThread();
					DongflixToast.show(PrivateChatActivity.this, "Broadcast dikirim ke " + sentCount + " pengguna");
				}
				@Override public void onCancelled(@NonNull DatabaseError error) {
					DongflixToast.show(PrivateChatActivity.this, "Gagal memuat daftar pengguna");
				}
			});
	}

	private void sendStickerMessage(final String url) {
		if (peerEmail.isEmpty() || url == null || url.trim().isEmpty()) return;
		shouldForceScrollThread = true;
		if (ANNOUNCEMENT_PEER.equals(peerEmail)) {
			if (!ADMIN_EMAIL.equalsIgnoreCase(myEmail)) return;
			FeedStorageConfig.createAnnouncementInSupabase(myEmail, "", url, "sticker", "", "[]", new FeedStorageConfig.SupabasePostCallback() {
				@Override public void onSuccess() { loadAnnouncementsFromNetwork(); }
				@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
			});
			return;
		}
		HashMap<String, Object> optMsg = new HashMap<>();
		optMsg.put("sender_email", myEmail);
		optMsg.put("receiver_email", peerEmail);
		optMsg.put("message", "");
		optMsg.put("story_ref", url);
		optMsg.put("created_at", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(new Date()));
		allMessages.add(0, optMsg);
		renderThread();
		FeedStorageConfig.sendPrivateMessageToSupabase(myEmail, peerEmail, "", url, new FeedStorageConfig.SupabasePostCallback() {
			@Override public void onSuccess() { fetchMessagesFromNetwork(false); }
			@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
		});
	}

	private void showAnnouncementImageViewerDialog(final String url) {
		if (url == null || url.trim().isEmpty() || isFinishing() || isDestroyed()) return;
		float d = getResources().getDisplayMetrics().density;
		final android.app.Dialog dlg = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);

		FrameLayout root = new FrameLayout(this);
		root.setBackgroundColor(Color.parseColor("#F0000000"));
		root.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		root.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { dlg.dismiss(); }
		});

		ImageView ivFull = new ImageView(this);
		ivFull.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER
		));
		ivFull.setScaleType(ImageView.ScaleType.FIT_CENTER);
		ivFull.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { dlg.dismiss(); }
		});
		DongflixStickerPanelHelper.loadAnimatedSticker(this, url, ivFull);
		root.addView(ivFull);

		TextView btnClose = new TextView(this);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.WHITE);
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		btnClose.setGravity(Gravity.CENTER);
		int closeSz = (int) (38 * d);
		FrameLayout.LayoutParams cLp = new FrameLayout.LayoutParams(closeSz, closeSz, Gravity.TOP | Gravity.END);
		cLp.topMargin = (int) (38 * d);
		cLp.rightMargin = (int) (18 * d);
		btnClose.setLayoutParams(cLp);
		GradientDrawable cBg = new GradientDrawable();
		cBg.setShape(GradientDrawable.OVAL);
		cBg.setColor(Color.parseColor("#88000000"));
		btnClose.setBackground(cBg);
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { dlg.dismiss(); }
		});
		root.addView(btnClose);

		dlg.setContentView(root);
		dlg.show();
	}

	private void openAnnouncementImagePicker() {
		try {
			Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
			intent.setType("image/*");
			intent.addCategory(Intent.CATEGORY_OPENABLE);
			if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT) {
				intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/jpeg", "image/png", "image/webp", "image/gif"});
			}
			startActivityForResult(Intent.createChooser(intent, "Pilih gambar pengumuman"), REQ_PICK_ANN_IMAGE);
		} catch (Exception e) {
			DongflixToast.show(this, "Tidak dapat membuka galeri");
		}
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (DongflixStickerPanelHelper.handlePendingActivityResult(this, requestCode, resultCode, data)) {
			return;
		}
		if (requestCode == REQ_PICK_ANN_IMAGE && resultCode == RESULT_OK && data != null && data.getData() != null) {
			if (!ANNOUNCEMENT_PEER.equals(peerEmail) || !ADMIN_EMAIL.equalsIgnoreCase(myEmail)) return;
			final android.net.Uri uri = data.getData();
			String animMime = DongflixStickerPanelHelper.detectAnimatedMime(this, uri);
			String rawMime = getContentResolver().getType(uri);
			final String uploadMime;
			final String uploadExt;
			if ("image/gif".equals(animMime)) {
				uploadMime = "image/gif";
				uploadExt = "gif";
			} else if ("image/webp".equals(animMime)) {
				uploadMime = "image/webp";
				uploadExt = "webp";
			} else if (rawMime != null && rawMime.toLowerCase(Locale.US).contains("png")) {
				uploadMime = "image/png";
				uploadExt = "png";
			} else {
				uploadMime = "image/jpeg";
				uploadExt = "jpg";
			}
			DongflixToast.show(this, "Mengunggah gambar...");
			FeedStorageConfig.uploadMediaToR2(this, uri, "announcements", uploadMime, uploadExt, new FeedStorageConfig.R2UploadCallback() {
				@Override
				public void onSuccess(final String publicUrl) {
					runOnUiThread(new Runnable() {
						@Override
						public void run() {
							if (isFinishing() || isDestroyed()) return;
							FeedStorageConfig.createAnnouncementInSupabase(myEmail, "", publicUrl, "image", "", "[]", new FeedStorageConfig.SupabasePostCallback() {
								@Override public void onSuccess() { loadAnnouncementsFromNetwork(); }
								@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
							});
						}
					});
				}
				@Override
				public void onError(final String message) {
					runOnUiThread(new Runnable() {
						@Override public void run() {
							if (!isFinishing() && !isDestroyed()) {
								DongflixToast.show(PrivateChatActivity.this, "Gagal unggah: " + message);
							}
						}
					});
				}
			});
		}
	}

	private void openPrivateStickerPicker() {
		toggleStickerPanel();
	}

	private void bindReportCardIntoBox(LinearLayout box, final String rawMsg, float d) {
		box.removeAllViews();
		String body = rawMsg.startsWith(TelegramReportHelper.REPORT_CARD_PREFIX)
			? rawMsg.substring(TelegramReportHelper.REPORT_CARD_PREFIX.length()).trim()
			: rawMsg.trim();

		String title = "Laporan Baru";
		String slugVal = "";
		final StringBuilder extraLines = new StringBuilder();
		ArrayList<String[]> fields = new ArrayList<>();

		String[] lines = body.split("\\r?\\n");
		for (String rawLine : lines) {
			String line = rawLine.trim();
			if (line.isEmpty()) continue;
			int colon = line.indexOf(':');
			if (colon <= 0 && "Laporan Baru".equals(title)) {
				title = TelegramReportHelper.prettifyReportTitle(line);
				continue;
			}
			if (colon > 0 && !line.startsWith("http://") && !line.startsWith("https://")) {
				String key = line.substring(0, colon).trim();
				String val = line.substring(colon + 1).trim();
				if (key.length() <= 24 && !val.isEmpty()) {
					if ("slug".equalsIgnoreCase(key) && !"-".equals(val)) {
						slugVal = val;
					}
					String keyLow = key.toLowerCase(Locale.US);
					boolean isReporterEmail = keyLow.contains("email") || "pelapor".equals(keyLow);
					if (!"url".equalsIgnoreCase(key) && !isReporterEmail) {
						fields.add(new String[]{key, val});
					}
					continue;
				}
			}
			if (extraLines.length() > 0) extraLines.append("\n");
			extraLines.append(line);
		}

		String titleLow = title.toLowerCase(Locale.US);
		int accentColor = Color.parseColor("#F59E0B");
		int chipBgColor = Color.parseColor("#2A2212");
		String chipLabel = "LAPORAN";
		if (titleLow.contains("error") || titleLow.contains("crash")) {
			accentColor = Color.parseColor("#EF4444");
			chipBgColor = Color.parseColor("#2D1519");
			chipLabel = "ERROR";
		} else if (titleLow.contains("donasi")) {
			accentColor = Color.parseColor("#10B981");
			chipBgColor = Color.parseColor("#102920");
			chipLabel = "DONASI";
		} else if (titleLow.contains("episode")) {
			accentColor = Color.parseColor("#38BDF8");
			chipBgColor = Color.parseColor("#122433");
			chipLabel = "EPISODE";
		}

		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		card.setLayoutParams(cardLp);
		GradientDrawable cardBg = new GradientDrawable();
		cardBg.setColor(Color.parseColor("#141824"));
		cardBg.setCornerRadius(16 * d);
		cardBg.setStroke(Math.max(1, Math.round(1 * d)), Color.parseColor("#24FFFFFF"));
		card.setBackground(cardBg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			card.setClipToOutline(true);
		}

		// Colored top accent bar
		View topStripe = new View(this);
		topStripe.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(3, Math.round(3.5f * d))));
		topStripe.setBackgroundColor(accentColor);
		card.addView(topStripe);

		LinearLayout inner = new LinearLayout(this);
		inner.setOrientation(LinearLayout.VERTICAL);
		inner.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
		card.addView(inner);

		// Header row: title + category badge
		LinearLayout hdr = new LinearLayout(this);
		hdr.setOrientation(LinearLayout.HORIZONTAL);
		hdr.setGravity(Gravity.CENTER_VERTICAL);
		inner.addView(hdr);

		View iconDot = new View(this);
		LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams((int) (9 * d), (int) (9 * d));
		dotLp.rightMargin = (int) (8 * d);
		iconDot.setLayoutParams(dotLp);
		GradientDrawable dotBg = new GradientDrawable();
		dotBg.setShape(GradientDrawable.OVAL);
		dotBg.setColor(accentColor);
		iconDot.setBackground(dotBg);
		hdr.addView(iconDot);

		TextView tvTitle = new TextView(this);
		tvTitle.setText(title);
		tvTitle.setTextColor(Color.parseColor("#F8FAFC"));
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvTitle.setTypeface(FontHelper.getBold(this));
		tvTitle.setMaxLines(1);
		tvTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
		LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		titleLp.rightMargin = (int) (8 * d);
		tvTitle.setLayoutParams(titleLp);
		hdr.addView(tvTitle);

		TextView tvChip = new TextView(this);
		tvChip.setText(chipLabel);
		tvChip.setTextColor(accentColor);
		tvChip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
		tvChip.setTypeface(FontHelper.getBold(this));
		tvChip.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));
		GradientDrawable chipBg = new GradientDrawable();
		chipBg.setColor(chipBgColor);
		chipBg.setCornerRadius(99 * d);
		tvChip.setBackground(chipBg);
		hdr.addView(tvChip);

		// Divider
		View div = new View(this);
		LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Math.round(1 * d)));
		divLp.topMargin = (int) (10 * d);
		divLp.bottomMargin = (int) (8 * d);
		div.setLayoutParams(divLp);
		div.setBackgroundColor(Color.parseColor("#1AFFFFFF"));
		inner.addView(div);

		// Key-value rows
		for (int i = 0; i < fields.size(); i++) {
			String[] kv = fields.get(i);
			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.TOP);
			LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			if (i > 0) rLp.topMargin = (int) (6 * d);
			row.setLayoutParams(rLp);

			TextView tvK = new TextView(this);
			tvK.setText(kv[0]);
			tvK.setTextColor(Color.parseColor("#94A3B8"));
			tvK.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			tvK.setTypeface(FontHelper.getRegular(this));
			LinearLayout.LayoutParams kLp = new LinearLayout.LayoutParams((int) (88 * d), ViewGroup.LayoutParams.WRAP_CONTENT);
			kLp.rightMargin = (int) (8 * d);
			tvK.setLayoutParams(kLp);

			TextView tvV = new TextView(this);
			tvV.setText(kv[1]);
			tvV.setTextColor(Color.parseColor("#F1F5F9"));
			tvV.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			tvV.setTypeface(FontHelper.getMedium(this));
			tvV.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			row.addView(tvK);
			row.addView(tvV);
			inner.addView(row);
		}

		if (extraLines.length() > 0) {
			TextView tvExtra = new TextView(this);
			String extraStr = extraLines.toString();
			if (extraStr.length() > 360) extraStr = extraStr.substring(0, 360) + "...";
			tvExtra.setText(extraStr);
			tvExtra.setTextColor(Color.parseColor("#CBD5E1"));
			tvExtra.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			tvExtra.setTypeface(FontHelper.getRegular(this));
			LinearLayout.LayoutParams exLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			exLp.topMargin = (int) (8 * d);
			tvExtra.setLayoutParams(exLp);
			tvExtra.setPadding((int) (10 * d), (int) (8 * d), (int) (10 * d), (int) (8 * d));
			GradientDrawable exBg = new GradientDrawable();
			exBg.setColor(Color.parseColor("#0D111A"));
			exBg.setCornerRadius(10 * d);
			tvExtra.setBackground(exBg);
			inner.addView(tvExtra);
		}

		// Quick action button for episode reports
		if (!slugVal.isEmpty()) {
			final String targetSlug = slugVal;
			TextView btnOpen = new TextView(this);
			btnOpen.setText("Buka Donghua");
			btnOpen.setGravity(Gravity.CENTER);
			btnOpen.setTextColor(Color.parseColor("#0B0C10"));
			btnOpen.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			btnOpen.setTypeface(FontHelper.getBold(this));
			LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (36 * d));
			bLp.topMargin = (int) (12 * d);
			btnOpen.setLayoutParams(bLp);
			GradientDrawable bBg = new GradientDrawable();
			bBg.setColor(accentColor);
			bBg.setCornerRadius(10 * d);
			btnOpen.setBackground(bBg);
			btnOpen.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					Intent di = new Intent(PrivateChatActivity.this, DetailActivity.class);
					di.putExtra("slug", targetSlug);
					startActivity(di);
					overridePendingTransition(R.anim.slide_up_enter, R.anim.no_anim);
				}
			});
			inner.addView(btnOpen);
		}

		box.addView(card);
	}

	private String safeStr(HashMap<String, Object> m, String key, String fb) {
		if (m == null) return fb;
		Object v = m.get(key);
		return v != null ? v.toString() : fb;
	}

	private void loadAnnouncementsFromNetwork() {
		FeedStorageConfig.fetchAnnouncementsFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
			@Override public void onSuccess(ArrayList<HashMap<String, Object>> msgs) {
				if (isFinishing() || isDestroyed()) return;
				announcementLoaded = true;
				announcementMessages.clear();
				if (msgs != null) announcementMessages.addAll(msgs);
				if (!announcementMessages.isEmpty()) {
					HashMap<String, Object> last = announcementMessages.get(announcementMessages.size() - 1);
					String t = safeStr(last, "msg_type", "text");
					String body = safeStr(last, "message", "");
					if ("poll".equals(t)) announcementLastPreview = "Pol: " + body;
					else if ("image".equals(t) || safeStr(last, "story_ref", "").toLowerCase(Locale.US).contains("/announcements/")) announcementLastPreview = "Foto";
					else if ("sticker".equals(t) || (body.isEmpty() && safeStr(last, "story_ref", "").startsWith("http"))) announcementLastPreview = "Stiker";
					else announcementLastPreview = body;
					announcementLastIso = safeStr(last, "created_at", "");
				} else {
					announcementLastPreview = "Belum ada pengumuman";
					announcementLastIso = "";
				}
				if (ANNOUNCEMENT_PEER.equals(peerEmail)) {
					recordViewsForLoadedAnnouncements();
					renderThread();
				} else if (peerEmail.isEmpty()) {
					renderInbox();
				}
			}
			@Override public void onError(String message) {
				if (isFinishing() || isDestroyed()) return;
				announcementLoaded = true;
				if (peerEmail.isEmpty()) renderInbox();
			}
		});
		FeedStorageConfig.fetchAnnouncementViewsFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
			@Override public void onSuccess(ArrayList<HashMap<String, Object>> rows) {
				if (isFinishing() || isDestroyed()) return;
				announcementViewsByMsg.clear();
				if (rows != null) {
					for (HashMap<String, Object> r : rows) {
						String aid = safeStr(r, "announcement_id", "").trim();
						String ve = safeStr(r, "viewer_email", "").trim().toLowerCase(Locale.US);
						if (aid.isEmpty() || ve.isEmpty()) continue;
						HashSet<String> set = announcementViewsByMsg.get(aid);
						if (set == null) {
							set = new HashSet<>();
							announcementViewsByMsg.put(aid, set);
						}
						set.add(ve);
					}
				}
				if (ANNOUNCEMENT_PEER.equals(peerEmail)) renderThread();
				else if (peerEmail.isEmpty()) renderInbox();
			}
			@Override public void onError(String message) {}
		});
		FeedStorageConfig.fetchAnnouncementPollVotesFromSupabase(new FeedStorageConfig.SupabaseListCallback() {
			@Override public void onSuccess(ArrayList<HashMap<String, Object>> rows) {
				if (isFinishing() || isDestroyed()) return;
				announcementPollVotes.clear();
				if (rows != null) {
					for (HashMap<String, Object> r : rows) {
						String aid = safeStr(r, "announcement_id", "").trim();
						String ve = safeStr(r, "voter_email", "").trim().toLowerCase(Locale.US);
						int idx = -1;
						try { idx = Integer.parseInt(safeStr(r, "option_index", "-1")); } catch (Exception ignored) {}
						if (aid.isEmpty() || ve.isEmpty() || idx < 0) continue;
						HashMap<String, Integer> map = announcementPollVotes.get(aid);
						if (map == null) {
							map = new HashMap<>();
							announcementPollVotes.put(aid, map);
						}
						map.put(ve, idx);
					}
				}
				if (ANNOUNCEMENT_PEER.equals(peerEmail)) renderThread();
			}
			@Override public void onError(String message) {}
		});
	}

	private int countUnreadAnnouncements() {
		int c = 0;
		for (HashMap<String, Object> m : announcementMessages) {
			String aid = safeStr(m, "id", "").trim();
			if (aid.isEmpty()) continue;
			HashSet<String> viewers = announcementViewsByMsg.get(aid);
			if ((viewers == null || !viewers.contains(myEmail)) && !announcementRecordedMine.contains(aid)) {
				c++;
			}
		}
		return c;
	}

	private void recordViewsForLoadedAnnouncements() {
		if (myEmail.isEmpty() || announcementMessages.isEmpty()) return;
		for (HashMap<String, Object> m : announcementMessages) {
			String aid = safeStr(m, "id", "").trim();
			if (aid.isEmpty() || announcementRecordedMine.contains(aid)) continue;
			announcementRecordedMine.add(aid);
			HashSet<String> viewers = announcementViewsByMsg.get(aid);
			if (viewers == null) {
				viewers = new HashSet<>();
				announcementViewsByMsg.put(aid, viewers);
			}
			if (!viewers.contains(myEmail)) {
				viewers.add(myEmail);
				FeedStorageConfig.recordAnnouncementViewInSupabase(aid, myEmail);
			}
		}
	}

	private void bindPollIntoBox(LinearLayout pollBox, HashMap<String, Object> m, final float d, final int accent) {
		final String aid = safeStr(m, "id", "").trim();
		String question = safeStr(m, "message", "");
		String desc = safeStr(m, "poll_description", "").trim();
		String optsRaw = safeStr(m, "poll_options", "[]");
		ArrayList<String> options = new ArrayList<>();
		try {
			JSONArray arr = new JSONArray(optsRaw);
			for (int i = 0; i < arr.length(); i++) {
				String s = arr.optString(i, "").trim();
				if (!s.isEmpty()) options.add(s);
			}
		} catch (Exception ignored) {}

		TextView tvQ = new TextView(this);
		tvQ.setText(question);
		tvQ.setTextColor(Color.WHITE);
		tvQ.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tvQ.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		pollBox.addView(tvQ);

		if (!desc.isEmpty()) {
			TextView tvDesc = new TextView(this);
			tvDesc.setText(desc);
			tvDesc.setTextColor(Color.parseColor("#CBD5E1"));
			tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			dlp.topMargin = (int) (3 * d);
			tvDesc.setLayoutParams(dlp);
			pollBox.addView(tvDesc);
		}

		HashMap<String, Integer> votesMap = announcementPollVotes.get(aid);
		int[] counts = new int[options.size()];
		int totalVotes = 0;
		int myVote = -1;
		if (votesMap != null) {
			Integer mine = votesMap.get(myEmail);
			if (mine != null) myVote = mine;
			for (Integer v : votesMap.values()) {
				if (v != null && v >= 0 && v < counts.length) {
					counts[v]++;
					totalVotes++;
				}
			}
		}

		for (int i = 0; i < options.size(); i++) {
			final int optIdx = i;
			final boolean isSelected = (myVote == i);
			final int pct = totalVotes > 0 ? Math.round((counts[i] * 100f) / totalVotes) : 0;

			final FrameLayout optRow = new FrameLayout(this);
			LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			olp.topMargin = (int) (8 * d);
			optRow.setLayoutParams(olp);
			GradientDrawable oBg = new GradientDrawable();
			oBg.setColor(Color.parseColor("#121724"));
			oBg.setCornerRadius(12 * d);
			optRow.setBackground(oBg);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) optRow.setClipToOutline(true);

			if (myVote >= 0 && pct > 0) {
				final View bar = new View(this);
				GradientDrawable barBg = new GradientDrawable();
				barBg.setColor(Color.argb(isSelected ? 105 : 44, Color.red(accent), Color.green(accent), Color.blue(accent)));
				barBg.setCornerRadius(12 * d);
				bar.setBackground(barBg);
				optRow.addView(bar, new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.START));
				optRow.post(new Runnable() {
					@Override public void run() {
						ViewGroup.LayoutParams bp = bar.getLayoutParams();
						bp.width = Math.max((int) (10 * d), (int) (optRow.getWidth() * (pct / 100f)));
						bar.setLayoutParams(bp);
					}
				});
			}

			LinearLayout inner = new LinearLayout(this);
			inner.setOrientation(LinearLayout.HORIZONTAL);
			inner.setGravity(Gravity.CENTER_VERTICAL);
			inner.setPadding((int) (12 * d), (int) (11 * d), (int) (12 * d), (int) (11 * d));

			FrameLayout radioWrap = new FrameLayout(this);
			LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams((int) (20 * d), (int) (20 * d));
			rLp.rightMargin = (int) (10 * d);
			radioWrap.setLayoutParams(rLp);
			GradientDrawable radioBg = new GradientDrawable();
			radioBg.setShape(GradientDrawable.OVAL);
			radioBg.setColor(isSelected ? accent : Color.parseColor("#242B3D"));
			radioWrap.setBackground(radioBg);
			if (isSelected) {
				ImageView ivChk = new ImageView(this);
				ivChk.setImageResource(R.drawable.ic_check);
				ivChk.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
				ivChk.setPadding((int) (3 * d), (int) (3 * d), (int) (3 * d), (int) (3 * d));
				radioWrap.addView(ivChk, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
			}
			inner.addView(radioWrap);

			TextView tvOpt = new TextView(this);
			tvOpt.setText(options.get(i));
			tvOpt.setTextColor(Color.WHITE);
			tvOpt.setTypeface(isSelected ? FontHelper.getSemiBold(this) : FontHelper.getMedium(this), Typeface.NORMAL);
			tvOpt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
			tvOpt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			inner.addView(tvOpt);

			if (myVote >= 0) {
				TextView tvPct = new TextView(this);
				tvPct.setText(pct + "%");
				tvPct.setTextColor(isSelected ? Color.WHITE : Color.parseColor("#94A3B8"));
				tvPct.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
				tvPct.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
				LinearLayout.LayoutParams pctLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
				pctLp.leftMargin = (int) (8 * d);
				tvPct.setLayoutParams(pctLp);
				inner.addView(tvPct);
			}
			optRow.addView(inner);
			optRow.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					if (aid.isEmpty() || myEmail.isEmpty()) return;
					HashMap<String, Integer> localMap = announcementPollVotes.get(aid);
					if (localMap == null) {
						localMap = new HashMap<>();
						announcementPollVotes.put(aid, localMap);
					}
					localMap.put(myEmail, optIdx);
					lastThreadSig = "";
					renderThread();
					FeedStorageConfig.upsertAnnouncementPollVoteInSupabase(aid, myEmail, optIdx, new FeedStorageConfig.SupabasePostCallback() {
						@Override public void onSuccess() {}
						@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
					});
				}
			});
			pollBox.addView(optRow);
		}

		TextView tvVotes = new TextView(this);
		tvVotes.setText(totalVotes == 0 ? "Belum ada suara" : (totalVotes + " suara"));
		tvVotes.setTextColor(Color.parseColor("#94A3B8"));
		tvVotes.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		vlp.topMargin = (int) (7 * d);
		tvVotes.setLayoutParams(vlp);
		pollBox.addView(tvVotes);
	}

	private void showCreatePollDialog() {
		if (!ADMIN_EMAIL.equalsIgnoreCase(myEmail)) return;
		final float d = getResources().getDisplayMetrics().density;
		final int accent = ThemeAccentHelper.getPrimaryColor(this);
		final android.app.Dialog dlg = new android.app.Dialog(this, android.R.style.Theme_Translucent_NoTitleBar);
		dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);

		FrameLayout backdrop = new FrameLayout(this);
		backdrop.setBackgroundColor(Color.parseColor("#99000000"));
		backdrop.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } });

		LinearLayout sheet = new LinearLayout(this);
		sheet.setOrientation(LinearLayout.VERTICAL);
		sheet.setClickable(true);
		GradientDrawable shBg = new GradientDrawable();
		shBg.setColor(Color.parseColor("#181A20"));
		shBg.setCornerRadii(new float[]{24 * d, 24 * d, 24 * d, 24 * d, 0, 0, 0, 0});
		sheet.setBackground(shBg);
		sheet.setPadding((int) (16 * d), (int) (10 * d), (int) (16 * d), (int) (20 * d));
		FrameLayout.LayoutParams shLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
		backdrop.addView(sheet, shLp);

		View handle = new View(this);
		GradientDrawable hBg = new GradientDrawable();
		hBg.setColor(Color.parseColor("#475569"));
		hBg.setCornerRadius(999f);
		handle.setBackground(hBg);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (36 * d), (int) (4 * d));
		hLp.gravity = Gravity.CENTER_HORIZONTAL;
		hLp.bottomMargin = (int) (12 * d);
		sheet.addView(handle, hLp);

		LinearLayout topBar = new LinearLayout(this);
		topBar.setOrientation(LinearLayout.HORIZONTAL);
		topBar.setGravity(Gravity.CENTER_VERTICAL);
		TextView btnClose = new TextView(this);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.WHITE);
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		btnClose.setGravity(Gravity.CENTER);
		GradientDrawable cbBg = new GradientDrawable();
		cbBg.setShape(GradientDrawable.OVAL);
		cbBg.setColor(Color.parseColor("#2A2D36"));
		btnClose.setBackground(cbBg);
		btnClose.setLayoutParams(new LinearLayout.LayoutParams((int) (38 * d), (int) (38 * d)));
		btnClose.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } });
		topBar.addView(btnClose);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Pol Baru");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.NORMAL);
		tvTitle.setGravity(Gravity.CENTER);
		tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		topBar.addView(tvTitle);

		TextView btnSend = new TextView(this);
		btnSend.setText("Kirim");
		btnSend.setTextColor(Color.WHITE);
		btnSend.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnSend.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
		btnSend.setPadding((int) (16 * d), (int) (8 * d), (int) (16 * d), (int) (8 * d));
		GradientDrawable sbBg = new GradientDrawable();
		sbBg.setColor(accent);
		sbBg.setCornerRadius(999f);
		btnSend.setBackground(sbBg);
		topBar.addView(btnSend);
		sheet.addView(topBar);

		android.widget.ScrollView sc = new android.widget.ScrollView(this);
		LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		scLp.topMargin = (int) (16 * d);
		LinearLayout form = new LinearLayout(this);
		form.setOrientation(LinearLayout.VERTICAL);

		TextView lblQ = new TextView(this);
		lblQ.setText("PERTANYAAN");
		lblQ.setTextColor(Color.parseColor("#94A3B8"));
		lblQ.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		lblQ.setPadding((int) (10 * d), 0, 0, (int) (6 * d));
		form.addView(lblQ);

		LinearLayout qCard = new LinearLayout(this);
		qCard.setOrientation(LinearLayout.VERTICAL);
		GradientDrawable cardBg = new GradientDrawable();
		cardBg.setColor(Color.parseColor("#22252E"));
		cardBg.setCornerRadius(16 * d);
		qCard.setBackground(cardBg);

		final EditText etQ = new EditText(this);
		etQ.setHint("Buat Pertanyaan");
		etQ.setHintTextColor(Color.parseColor("#64748B"));
		etQ.setTextColor(Color.WHITE);
		etQ.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		etQ.setBackground(null);
		etQ.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
		qCard.addView(etQ);

		View div = new View(this);
		div.setBackgroundColor(Color.parseColor("#1FFFFFFF"));
		qCard.addView(div, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (0.7f * d))));

		final EditText etDesc = new EditText(this);
		etDesc.setHint("Tambah Deskripsi (opsional)");
		etDesc.setHintTextColor(Color.parseColor("#64748B"));
		etDesc.setTextColor(Color.WHITE);
		etDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		etDesc.setBackground(null);
		etDesc.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
		qCard.addView(etDesc);
		form.addView(qCard);

		TextView lblOpt = new TextView(this);
		lblOpt.setText("OPSI");
		lblOpt.setTextColor(Color.parseColor("#94A3B8"));
		lblOpt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		lblOpt.setPadding((int) (10 * d), (int) (18 * d), 0, (int) (6 * d));
		form.addView(lblOpt);

		LinearLayout optCard = new LinearLayout(this);
		optCard.setOrientation(LinearLayout.VERTICAL);
		GradientDrawable optCardBg = new GradientDrawable();
		optCardBg.setColor(Color.parseColor("#22252E"));
		optCardBg.setCornerRadius(16 * d);
		optCard.setBackground(optCardBg);

		final LinearLayout optList = new LinearLayout(this);
		optList.setOrientation(LinearLayout.VERTICAL);
		optCard.addView(optList);

		final ArrayList<EditText> optInputs = new ArrayList<>();
		final TextView tvHint = new TextView(this);
		tvHint.setTextColor(Color.parseColor("#94A3B8"));
		tvHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvHint.setPadding((int) (10 * d), (int) (8 * d), 0, 0);

		final Runnable addOptRow = new Runnable() {
			@Override public void run() {
				if (optInputs.size() >= 12) return;
				if (!optInputs.isEmpty()) {
					View dLine = new View(PrivateChatActivity.this);
					dLine.setBackgroundColor(Color.parseColor("#1FFFFFFF"));
					optList.addView(dLine, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (0.7f * d))));
				}
				EditText et = new EditText(PrivateChatActivity.this);
				et.setHint("Pilihan");
				et.setHintTextColor(Color.parseColor("#64748B"));
				et.setTextColor(Color.WHITE);
				et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
				et.setBackground(null);
				et.setSingleLine(true);
				et.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
				optInputs.add(et);
				optList.addView(et);
				int left = Math.max(0, 12 - optInputs.size());
				tvHint.setText("Anda dapat tambah " + left + " opsi lagi.");
			}
		};
		addOptRow.run();
		addOptRow.run();

		View addDiv = new View(this);
		addDiv.setBackgroundColor(Color.parseColor("#1FFFFFFF"));
		optCard.addView(addDiv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (0.7f * d))));

		TextView btnAddOpt = new TextView(this);
		btnAddOpt.setText("+  Tambah Jawaban");
		btnAddOpt.setTextColor(Color.parseColor("#94A3B8"));
		btnAddOpt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		btnAddOpt.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
		btnAddOpt.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { addOptRow.run(); }
		});
		optCard.addView(btnAddOpt);
		form.addView(optCard);
		form.addView(tvHint);

		sc.addView(form);
		sheet.addView(sc, scLp);

		btnSend.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				String q = etQ.getText() != null ? etQ.getText().toString().trim() : "";
				String desc = etDesc.getText() != null ? etDesc.getText().toString().trim() : "";
				JSONArray arr = new JSONArray();
				for (EditText et : optInputs) {
					String val = et.getText() != null ? et.getText().toString().trim() : "";
					if (!val.isEmpty()) arr.put(val);
				}
				if (q.isEmpty()) { DongflixToast.show(PrivateChatActivity.this, "Isi pertanyaan dulu"); return; }
				if (arr.length() < 2) { DongflixToast.show(PrivateChatActivity.this, "Minimal 2 pilihan jawaban"); return; }
				dlg.dismiss();
				shouldForceScrollThread = true;
				FeedStorageConfig.createAnnouncementInSupabase(myEmail, q, "", "poll", desc, arr.toString(), new FeedStorageConfig.SupabasePostCallback() {
					@Override public void onSuccess() { loadAnnouncementsFromNetwork(); }
					@Override public void onError(String message) { DongflixToast.show(PrivateChatActivity.this, message); }
				});
			}
		});

		dlg.setContentView(backdrop);
		dlg.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
		dlg.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
		dlg.show();
	}
}
