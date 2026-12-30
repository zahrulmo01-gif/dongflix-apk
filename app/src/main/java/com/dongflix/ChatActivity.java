package com.dongflix;

import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.Base64;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.LinearInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import com.bumptech.glide.Glide;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ChatActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
	private static final String ADMIN_EMAIL = "zahrulms01@gmail.com";
	private static final String CLOUDINARY_UPLOAD_URL = "https://api.cloudinary.com/v1_1/pqyvpk17/image/upload";
	private static final String CLOUDINARY_UPLOAD_PRESET = "dongflix";
	private static final String CATALOG_URL = "https://dongflix-api1.zahrulmo01.workers.dev/";
	private static final int REQ_PICK_CHAT_IMAGE = 701;
	private static final String PREFS_CHAT_TEST = "dongflix_chat_test";
	private static final String KEY_TEST_MODE_ACTIVE = "test_mode_active";
	private static final String KEY_TEST_SEND_AS_ME = "test_send_as_me";
	private static final String KEY_TEST_MESSAGES = "test_messages";
	private static final Pattern BRACKET_TOKEN_PATTERN = Pattern.compile("\\[([^\\]\\s]+)\\]");
	private static final String PINNED_WARNING_MESSAGE =
		"hati hati penipuan, jangan bagikan info pribadi disini, kami tidak bertanggung jawab jika data pribadi anda disalah gunakan.";

	private static final int ICON_REPLY = 1;
	private static final int ICON_EDIT = 2;
	private static final int ICON_COPY = 3;
	private static final int ICON_REPORT = 4;
	private static final int ICON_DELETE = 5;

	private static final int CHAT_PAGE_SIZE = 30;
	private static final long FAST_TIMEOUT_MS = 2500L;
	private boolean initialBottomScrollDone = false;
	private boolean restoreExactScrollY = false;
	private int scrollPrevPos = -1;
	private int scrollPrevOffset = 0;
	private final java.util.HashSet<String> pendingUserProfileKeys = new java.util.HashSet<>();
	private final java.util.HashSet<String> missingUserProfileKeys = new java.util.HashSet<>();

	private static final String[] DEFAULT_STICKERS = {
		"https://cdn-icons-png.flaticon.com/128/9408/9408175.png",
		"https://media.tenor.com/On7KVXhzuf8AAAAj/chibi-cat.gif",
		"https://cdn-icons-png.flaticon.com/128/9408/9408201.png",
		"https://media.tenor.com/2s_jOsl0e8MAAAAj/dance-happy.gif",
		"https://cdn-icons-png.flaticon.com/128/9408/9408166.png",
		"https://media.tenor.com/kHIdycPoP6AAAAAj/anime-cry.gif",
		"https://cdn-icons-png.flaticon.com/128/9408/9408224.png",
		"https://media.tenor.com/gK2J_J7KkE8AAAAj/cute-love.gif"
	};

	private FirebaseUser currentUser;
	private DatabaseReference liveChatRef;
	private DatabaseReference usersRef;
	private ValueEventListener chatListener;
	private ValueEventListener usersListener;

	private final Handler uiHandler = new Handler(Looper.getMainLooper());
	private Runnable loadTimeoutRunnable;

	private FrameLayout chatRoot;
	private FrameLayout headerOverlayWrapper;
	private LinearLayout chatHeader;
	private ImageView headerProfileAvatar;
	private FrameLayout pinnedMessageCard;
	private LinearLayout chatBottomBar;
	private androidx.recyclerview.widget.RecyclerView chatRecyclerView;
	private androidx.recyclerview.widget.LinearLayoutManager chatLayoutManager;
	private ChatRowAdapter chatAdapter;
	private final ArrayList<View> chatRowViews = new ArrayList<>();
	private final HashMap<String, Integer> messagePosMap = new HashMap<>();
	private LinearLayout loadingPlaceholderOverlay;
	private FrameLayout sendBtn;

	private LinearLayout replyBanner;
	private TextView replyTargetAuthor, replyTargetSnippet;

	private LinearLayout editBanner;
	private TextView editTargetPreview;
	private String editingMessageId = "";

	private LinearLayout stickerPreviewBox;
	private ImageView stickerPreviewImg;
	private LinearLayout attachmentPreviewStrip;
	private FrameLayout imageAttachPreviewBox, donghuaAttachPreviewBox;
	private ImageView ivImageAttachPreview, ivDonghuaAttachCover;
	private TextView tvDonghuaAttachTitle;
	private String pendingImageUrl = "";
	private String pendingDonghuaSlug = "";
	private String pendingDonghuaTitle = "";
	private String pendingDonghuaCover = "";
	private LinearLayout mentionMenu;
	private EditText chatInput;
	private LinearLayout stickerPanel;
	private LinearLayout stickerGridContainer;
	private ImageView stickerToggleIcon;
	private DongflixStickerPanelHelper.StickerPanel sharedStickerPanel;

	private final Map<String, HashMap<String, Object>> liveUsersMap = new HashMap<>();
	private final List<HashMap<String, Object>> allUsersList = new ArrayList<>();
	private final List<String> stickerUrls = new ArrayList<>();
	private final Map<String, View> messageRowMap = new LinkedHashMap<>();
	private List<HashMap<String, Object>> latestMessages = new ArrayList<>();
	private final ArrayList<HashMap<String, Object>> catalogDonghuaList = new ArrayList<>();
	private final HashMap<String, HashMap<String, Object>> catalogBySlug = new HashMap<>();
	private final ArrayList<HashMap<String, Object>> localTestMessages = new ArrayList<>();
	private boolean isTestModeActive = false;
	private boolean testSendAsMe = true;
	private boolean isUploadingChatImage = false;
	private LinearLayout testModeBanner;
	private TextView tvTestModeBannerLabel;

	private String selectedStickerUrl = "";
	private String replyToId = "";
	private String replyToUserKey = "";
	private String replyToAuthor = "";
	private String replyToSnippet = "";

	private boolean wasMiniPlayerActiveBeforeChat = false;
	private boolean wasPlayingBeforeChat = false;

	private ValueAnimator chatShimmerAnimator;
	private float chatShimmerPhase = 0f;
	private boolean isChatLoading = true;
	private Typeface appFont;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);

		currentUser = FirebaseAuth.getInstance().getCurrentUser();
		if (currentUser == null) {
			startActivity(new Intent(this, LoginActivity.class));
			finish();
			return;
		}

		pauseAndHideMiniPlayerForChat();

		FirebaseDatabase db = FirebaseDatabase.getInstance(FIREBASE_DB_URL);
		liveChatRef = db.getReference("live_chat");
		usersRef = db.getReference("users");

		loadTestModePrefs();
		buildActivityLayout();
		applyAppFontToHierarchy(chatRoot);
		setupKeyboardFollowBehavior();
		showLoadingPlaceholders();
		armFastLoadTimeout();
		startListeningUsersRealtime();
		loadStickersFromFirebase();
		loadCatalogForChat();
		startListeningMessages();
	}

	private String normalizeAvatarSource(String raw) {
		if (raw == null) return "";
		String trimmed = raw.trim();
		if (trimmed.isEmpty()) return "";
		if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
			return trimmed;
		}
		if (trimmed.startsWith("data:image")) {
			return trimmed;
		}
		if (trimmed.length() > 64 && trimmed.matches("^[A-Za-z0-9+/=\\r\\n]+$")) {
			return "data:image/jpeg;base64," + trimmed.replaceAll("\\s+", "");
		}
		return "";
	}

	private Bitmap decodeBase64AvatarBitmap(String dataOrBase64) {
		if (dataOrBase64 == null || dataOrBase64.isEmpty()) return null;
		try {
			String payload = dataOrBase64;
			int commaIdx = payload.indexOf(",");
			if (payload.startsWith("data:image") && commaIdx >= 0) {
				payload = payload.substring(commaIdx + 1);
			}
			payload = payload.replaceAll("\\s+", "");
			byte[] decoded = Base64.decode(payload, Base64.DEFAULT);
			if (decoded == null || decoded.length == 0) return null;

			BitmapFactory.Options opts = new BitmapFactory.Options();
			opts.inJustDecodeBounds = true;
			BitmapFactory.decodeByteArray(decoded, 0, decoded.length, opts);
			int sample = 1;
			while ((opts.outWidth / sample) > 256 || (opts.outHeight / sample) > 256) {
				sample *= 2;
			}

			BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
			decodeOpts.inSampleSize = Math.max(1, sample);
			return BitmapFactory.decodeByteArray(decoded, 0, decoded.length, decodeOpts);
		} catch (Throwable ignored) {
			return null;
		}
	}

	private void armFastLoadTimeout() {
		clearFastLoadTimeout();
		loadTimeoutRunnable = new Runnable() {
			@Override
			public void run() {
				if (isFinishing() || isDestroyed()) return;
				isChatLoading = false;
				stopChatShimmer();
				if (!latestMessages.isEmpty()) {
					renderMessages(latestMessages);
				} else {
					bindHeaderProfileAvatar();
				}
			}
		};
		uiHandler.postDelayed(loadTimeoutRunnable, FAST_TIMEOUT_MS);
	}

	private void clearFastLoadTimeout() {
		if (loadTimeoutRunnable != null) {
			uiHandler.removeCallbacks(loadTimeoutRunnable);
			loadTimeoutRunnable = null;
		}
	}

	private Typeface getAppFont() {
		if (appFont != null) return appFont;
		appFont = FontHelper.getRegular(this);
		return appFont;
	}

	private void styleText(TextView tv) {
		if (tv == null) return;
		tv.setTypeface(getAppFont(), Typeface.NORMAL);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			tv.setLetterSpacing(-0.01f);
		}
	}

	private void applyAppFontToHierarchy(View root) {
		if (root == null) return;
		if (root instanceof TextView) {
			styleText((TextView) root);
		} else if (root instanceof ViewGroup) {
			ViewGroup vg = (ViewGroup) root;
			for (int i = 0; i < vg.getChildCount(); i++) {
				applyAppFontToHierarchy(vg.getChildAt(i));
			}
		}
	}

	private void pauseAndHideMiniPlayerForChat() {
		DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		wasMiniPlayerActiveBeforeChat = mgr.isMiniPlayerActive;
		mgr.removeMiniPlayerFromActivity(this);
		mgr.isMiniPlayerActive = false;

		if (mgr.sharedMediaPlayer != null) {
			try {
				wasPlayingBeforeChat = mgr.sharedMediaPlayer.isPlaying();
				if (wasPlayingBeforeChat) {
					mgr.sharedMediaPlayer.pause();
				}
			} catch (Exception ignored) {}
		}
		mgr.updatePlaybackNotification(this);
	}

	private void restoreMiniPlayerAfterChat() {
		DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		if (wasMiniPlayerActiveBeforeChat && mgr.sharedMediaPlayer != null) {
			mgr.isMiniPlayerActive = true;
			mgr.attachMiniPlayerToActivity(this);
			if (wasPlayingBeforeChat) {
				try {
					if (!mgr.sharedMediaPlayer.isPlaying()) {
						mgr.sharedMediaPlayer.start();
					}
				} catch (Exception ignored) {}
			}
			mgr.updatePlaybackNotification(this);
		}
	}

	private GradientDrawable createSolidSurface(float cornerRadiusPx, int fillColor, int strokeColor) {
		float d = getResources().getDisplayMetrics().density;
		GradientDrawable gd = new GradientDrawable();
		gd.setColor(fillColor);
		gd.setCornerRadius(cornerRadiusPx);
		if (strokeColor != Color.TRANSPARENT) {
			gd.setStroke(Math.max(1, (int) (1 * d)), strokeColor);
		}
		return gd;
	}

	private Drawable createChatShimmerDrawable(final float cornerRadiusPx) {
		return new Drawable() {
			private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Paint shimmerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Matrix shaderMatrix = new Matrix();
			private LinearGradient gradient;
			private int lastWidth = -1;

			{
				basePaint.setColor(Color.parseColor("#141822"));
			}

			@Override
			public void draw(Canvas canvas) {
				Rect b = getBounds();
				int w = b.width();
				int h = b.height();
				if (w <= 0 || h <= 0) return;

				RectF rect = new RectF(b);
				canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, basePaint);

				if (gradient == null || lastWidth != w) {
					lastWidth = w;
					gradient = new LinearGradient(
						0, 0, w, 0,
						new int[]{
							Color.TRANSPARENT,
							Color.parseColor("#1AFFFFFF"),
							Color.parseColor("#33FFFFFF"),
							Color.parseColor("#1AFFFFFF"),
							Color.TRANSPARENT
						},
						new float[]{0f, 0.35f, 0.5f, 0.65f, 1f},
						Shader.TileMode.CLAMP
					);
					shimmerPaint.setShader(gradient);
				}

				float translateX = -w + (2f * w * chatShimmerPhase);
				shaderMatrix.setTranslate(translateX, 0);
				gradient.setLocalMatrix(shaderMatrix);
				canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, shimmerPaint);
			}

			@Override public void setAlpha(int alpha) {}
			@Override public void setColorFilter(ColorFilter colorFilter) {}
			@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
		};
	}

	private void startChatShimmer() {
		stopChatShimmer();
		isChatLoading = true;
		chatShimmerAnimator = ValueAnimator.ofFloat(0f, 1f);
		chatShimmerAnimator.setDuration(1200);
		chatShimmerAnimator.setRepeatCount(ValueAnimator.INFINITE);
		chatShimmerAnimator.setInterpolator(new LinearInterpolator());
		chatShimmerAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
			@Override
			public void onAnimationUpdate(ValueAnimator animation) {
				if (!isChatLoading || loadingPlaceholderOverlay == null) return;
				chatShimmerPhase = (float) animation.getAnimatedValue();
				invalidateShimmerRecursive(loadingPlaceholderOverlay);
			}
		});
		chatShimmerAnimator.start();
	}

	private void invalidateShimmerRecursive(View v) {
		if (v == null) return;
		v.invalidate();
		if (v instanceof ViewGroup) {
			ViewGroup vg = (ViewGroup) v;
			for (int k = 0; k < vg.getChildCount(); k++) {
				invalidateShimmerRecursive(vg.getChildAt(k));
			}
		}
	}

	private void stopChatShimmer() {
		isChatLoading = false;
		if (chatShimmerAnimator != null) {
			chatShimmerAnimator.cancel();
			chatShimmerAnimator = null;
		}
	}

	private void showLoadingPlaceholders() {
		if (loadingPlaceholderOverlay == null) return;
		loadingPlaceholderOverlay.removeAllViews();
		loadingPlaceholderOverlay.setVisibility(View.VISIBLE);
		isChatLoading = true;

		float d = getResources().getDisplayMetrics().density;
		boolean[] minePattern = {false, true, false, true, false};
		int[] lineWidthsDp = {195, 225, 175, 210, 185};

		for (int i = 0; i < minePattern.length; i++) {
			boolean isMine = minePattern[i];
			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(isMine ? Gravity.END : Gravity.START);
			LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rowLp.bottomMargin = (int) (12 * d);
			row.setLayoutParams(rowLp);

			LinearLayout bubblePh = new LinearLayout(this);
			bubblePh.setOrientation(LinearLayout.VERTICAL);
			bubblePh.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
			bubblePh.setBackground(createChatShimmerDrawable(22 * d));
			LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
				(int) (lineWidthsDp[i] * d), ViewGroup.LayoutParams.WRAP_CONTENT
			);
			bLp.gravity = isMine ? Gravity.END : Gravity.START;
			bubblePh.setLayoutParams(bLp);

			View line1 = new View(this);
			line1.setLayoutParams(new LinearLayout.LayoutParams((int) (110 * d), (int) (10 * d)));
			line1.setBackground(createChatShimmerDrawable(6 * d));

			View line2 = new View(this);
			LinearLayout.LayoutParams l2Lp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, (int) (12 * d)
			);
			l2Lp.topMargin = (int) (8 * d);
			line2.setLayoutParams(l2Lp);
			line2.setBackground(createChatShimmerDrawable(6 * d));

			bubblePh.addView(line1);
			bubblePh.addView(line2);

			if (isMine) {
				row.addView(bubblePh);
			} else {
				View avatarPh = new View(this);
				int avSize = (int) (36 * d);
				LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(avSize, avSize);
				avLp.rightMargin = (int) (8 * d);
				avatarPh.setLayoutParams(avLp);
				avatarPh.setBackground(createChatShimmerDrawable(100f));
				row.addView(avatarPh);
				row.addView(bubblePh);
			}
			loadingPlaceholderOverlay.addView(row);
		}
		startChatShimmer();
	}

	private long parseLongVal(Object o) {
		if (o == null) return 0L;
		if (o instanceof Number) return ((Number) o).longValue();
		try {
			return Long.parseLong(o.toString().trim());
		} catch (Exception e) {
			return 0L;
		}
	}

	private String formatClock(long ts) {
		return new SimpleDateFormat("HH.mm", Locale.getDefault()).format(new Date(ts));
	}

	private String getDateKey(long ts) {
		return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(ts));
	}

	private String getDateDividerLabel(long ts) {
		Calendar msgCal = Calendar.getInstance();
		msgCal.setTimeInMillis(ts);

		Calendar nowCal = Calendar.getInstance();
		if (msgCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
			&& msgCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)) {
			return "HARI INI";
		}

		Calendar yestCal = Calendar.getInstance();
		yestCal.add(Calendar.DAY_OF_YEAR, -1);
		if (msgCal.get(Calendar.YEAR) == yestCal.get(Calendar.YEAR)
			&& msgCal.get(Calendar.DAY_OF_YEAR) == yestCal.get(Calendar.DAY_OF_YEAR)) {
			return "KEMARIN";
		}

		return new SimpleDateFormat("dd MMMM yyyy", new Locale("id", "ID")).format(new Date(ts)).toUpperCase(Locale.US);
	}

	private void syncScrollPaddingWithHeader() {
		if (headerOverlayWrapper == null || chatRecyclerView == null) return;
		final float d = getResources().getDisplayMetrics().density;

		headerOverlayWrapper.post(new Runnable() {
			@Override
			public void run() {
				int headerHeight = headerOverlayWrapper.getHeight();
				if (headerHeight <= 0) return;

				int topPad = Math.max(0, headerHeight - (int) (38 * d));
				if (chatRecyclerView.getPaddingTop() != topPad) {
					chatRecyclerView.setPadding(
						chatRecyclerView.getPaddingLeft(),
						topPad,
						chatRecyclerView.getPaddingRight(),
						chatRecyclerView.getPaddingBottom()
					);
				}
				if (loadingPlaceholderOverlay != null && loadingPlaceholderOverlay.getPaddingTop() != topPad) {
					loadingPlaceholderOverlay.setPadding(
						loadingPlaceholderOverlay.getPaddingLeft(),
						topPad,
						loadingPlaceholderOverlay.getPaddingRight(),
						loadingPlaceholderOverlay.getPaddingBottom()
					);
				}
			}
		});
	}

	private void updateSendButtonVisibility() {
		if (sendBtn == null) return;
		String currentText = chatInput != null ? chatInput.getText().toString().trim() : "";
		boolean hasContent = !currentText.isEmpty()
			|| !selectedStickerUrl.isEmpty()
			|| !pendingImageUrl.isEmpty()
			|| !pendingDonghuaSlug.isEmpty();
		sendBtn.setVisibility(hasContent ? View.VISIBLE : View.GONE);
	}

	private void setupKeyboardFollowBehavior() {
		if (chatRoot == null || chatBottomBar == null) return;
		final float d = getResources().getDisplayMetrics().density;

		ViewCompat.setOnApplyWindowInsetsListener(chatRoot, new androidx.core.view.OnApplyWindowInsetsListener() {
			@Override
			public WindowInsetsCompat onApplyWindowInsets(@NonNull View v, @NonNull WindowInsetsCompat insets) {
				Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
				Insets nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
				int bottomPadding = (sharedStickerPanel != null && sharedStickerPanel.isOpen())
					? (int) (8 * d)
					: (ime.bottom > 0 ? ime.bottom + (int) (8 * d) : nav.bottom + (int) (14 * d));

				chatBottomBar.setPadding(
					(int) (14 * d),
					(int) (6 * d),
					(int) (14 * d),
					bottomPadding
				);

				if (chatRecyclerView != null) {
					int extraScrollPad = (int) (84 * d) + bottomPadding;
					chatRecyclerView.setPadding(
						chatRecyclerView.getPaddingLeft(),
						chatRecyclerView.getPaddingTop(),
						chatRecyclerView.getPaddingRight(),
						extraScrollPad
					);
					syncScrollPaddingWithHeader();
					if (ime.bottom > 0) {
						chatRecyclerView.postDelayed(new Runnable() {
							@Override
							public void run() {
								jumpScrollToBottomInstant();
							}
						}, 70);
					}
				}
				return insets;
			}
		});

		if (chatInput != null) {
			chatInput.setOnFocusChangeListener(new View.OnFocusChangeListener() {
				@Override
				public void onFocusChange(View v, boolean hasFocus) {
					if (hasFocus && chatRecyclerView != null) {
						chatRecyclerView.postDelayed(new Runnable() {
							@Override
							public void run() {
								jumpScrollToBottomInstant();
							}
						}, 140);
					}
				}
			});
		}
	}

	private void buildActivityLayout() {
		WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			Window w = getWindow();
			w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
			w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			w.setStatusBarColor(Color.TRANSPARENT);
		}

		float d = getResources().getDisplayMetrics().density;
		int statusBarHeight = 0;
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) statusBarHeight = getResources().getDimensionPixelSize(resId);

		chatRoot = new FrameLayout(this);
		chatRoot.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		chatRoot.setBackgroundColor(Color.parseColor("#050608"));

		chatRecyclerView = new androidx.recyclerview.widget.RecyclerView(this);
		chatRecyclerView.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		chatRecyclerView.setPadding(
			(int) (14 * d),
			statusBarHeight + (int) (118 * d),
			(int) (14 * d),
			(int) (96 * d)
		);
		chatRecyclerView.setClipToPadding(false);
		chatRecyclerView.setVerticalScrollBarEnabled(false);
		chatRecyclerView.setItemAnimator(null);
		chatLayoutManager = new androidx.recyclerview.widget.LinearLayoutManager(this);
		chatLayoutManager.setStackFromEnd(true);
		chatRecyclerView.setLayoutManager(chatLayoutManager);
		chatAdapter = new ChatRowAdapter(chatRowViews);
		chatRecyclerView.setAdapter(chatAdapter);
		chatRecyclerView.setAlpha(0f);
		chatRoot.addView(chatRecyclerView);

		loadingPlaceholderOverlay = new LinearLayout(this);
		loadingPlaceholderOverlay.setOrientation(LinearLayout.VERTICAL);
		loadingPlaceholderOverlay.setBackgroundColor(Color.parseColor("#050608"));
		loadingPlaceholderOverlay.setPadding(
			(int) (14 * d),
			statusBarHeight + (int) (118 * d),
			(int) (14 * d),
			(int) (96 * d)
		);
		loadingPlaceholderOverlay.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		chatRoot.addView(loadingPlaceholderOverlay);

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			getWindow().setStatusBarColor(Color.parseColor("#0E1118"));
		}

		headerOverlayWrapper = new FrameLayout(this);
		headerOverlayWrapper.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP
		));
		headerOverlayWrapper.setBackgroundColor(Color.TRANSPARENT);
		headerOverlayWrapper.setClipChildren(false);
		headerOverlayWrapper.setClipToPadding(false);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			headerOverlayWrapper.setElevation(16f);
		}

		LinearLayout headerStack = new LinearLayout(this);
		headerStack.setOrientation(LinearLayout.VERTICAL);
		headerStack.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		headerStack.setPadding(0, 0, 0, 0);
		headerStack.setClipChildren(false);
		headerStack.setClipToPadding(false);

		if (statusBarHeight > 0) {
			View statusBarSpacer = new View(this);
			statusBarSpacer.setBackgroundColor(Color.parseColor("#FF0E1118"));
			headerStack.addView(statusBarSpacer, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, statusBarHeight
			));
		}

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

		chatHeader = new LinearLayout(this);
		chatHeader.setOrientation(LinearLayout.HORIZONTAL);
		chatHeader.setGravity(Gravity.CENTER_VERTICAL);
		chatHeader.setBackground(thGrad);
		chatHeader.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		chatHeader.setPadding((int) (12 * d), (int) (12 * d), (int) (16 * d), (int) (50 * d));

		ImageView backArrow = new ImageView(this);
		backArrow.setImageResource(R.drawable.ic_back_arrow);
		backArrow.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		backArrow.setPadding((int) (6 * d), (int) (6 * d), (int) (8 * d), (int) (6 * d));
		backArrow.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				finish();
			}
		});
		chatHeader.addView(backArrow, new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d)));

		FrameLayout profileBtn = new FrameLayout(this);
		int ringSz = (int) (42 * d);
		LinearLayout.LayoutParams tavLp = new LinearLayout.LayoutParams(ringSz, ringSz);
		tavLp.leftMargin = (int) (4 * d);
		tavLp.rightMargin = (int) (10 * d);
		profileBtn.setLayoutParams(tavLp);

		headerProfileAvatar = new ImageView(this);
		int avSz = (int) (36 * d);
		headerProfileAvatar.setLayoutParams(new FrameLayout.LayoutParams(avSz, avSz, Gravity.CENTER));
		headerProfileAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
		GradientDrawable avBg = new GradientDrawable();
		avBg.setShape(GradientDrawable.OVAL);
		avBg.setColor(Color.parseColor("#1D4ED8"));
		headerProfileAvatar.setBackground(avBg);
		headerProfileAvatar.setOutlineProvider(new ViewOutlineProvider() {
			@Override
			public void getOutline(View view, Outline outline) {
				outline.setOval(0, 0, view.getWidth(), view.getHeight());
			}
		});
		headerProfileAvatar.setClipToOutline(true);
		bindHeaderProfileAvatar();
		profileBtn.addView(headerProfileAvatar);
		profileBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (currentUser == null) {
					startActivity(new Intent(ChatActivity.this, LoginActivity.class));
					return;
				}
				String email = currentUser.getEmail() != null ? currentUser.getEmail().trim().toLowerCase(Locale.US) : "";
				String userKey = !email.isEmpty() ? email.replace(".", ",") : currentUser.getUid();
				HashMap<String, Object> prof = findUserProfile(currentUser.getUid(), email);
				String name = (prof != null && prof.get("name") != null) ? prof.get("name").toString().trim() : "";
				String photo = (prof != null && prof.get("photoURL") != null) ? prof.get("photoURL").toString().trim() : "";
				String status = (prof != null && prof.get("status") != null) ? prof.get("status").toString().trim() : "Member";
				if (isUserAdmin(prof, email)) {
					showAdminProfileOrTestModeSheet(userKey, name, photo, status);
				} else {
					ProfileActivity.open(ChatActivity.this, userKey, name, photo, status);
				}
			}
		});
		chatHeader.addView(profileBtn);

		LinearLayout titleCol = new LinearLayout(this);
		titleCol.setOrientation(LinearLayout.VERTICAL);
		titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvTitle = new TextView(this);
		tvTitle.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		tvTitle.setText("Live Chat");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		tvTitle.setTypeface(null, Typeface.BOLD);
		tvTitle.setMaxLines(1);
		tvTitle.setEllipsize(TextUtils.TruncateAt.END);
		styleText(tvTitle);

		TextView tvOnline = new TextView(this);
		tvOnline.setText("online");
		tvOnline.setTextColor(Color.parseColor("#94A3B8"));
		tvOnline.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		tvOnline.setMaxLines(1);
		styleText(tvOnline);

		titleCol.addView(tvTitle);
		titleCol.addView(tvOnline);
		chatHeader.addView(titleCol);

		ImageView ivPinInfo = new ImageView(this);
		ivPinInfo.setImageResource(R.drawable.ic_info_circle);
		ivPinInfo.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		ivPinInfo.setPadding((int) (7 * d), (int) (7 * d), (int) (7 * d), (int) (7 * d));
		ivPinInfo.setContentDescription("Pesan Tersemat");
		ivPinInfo.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (pinnedMessageCard == null) return;
				boolean show = pinnedMessageCard.getVisibility() != View.VISIBLE;
				pinnedMessageCard.setVisibility(show ? View.VISIBLE : View.GONE);
			}
		});
		chatHeader.addView(ivPinInfo, new LinearLayout.LayoutParams((int) (32 * d), (int) (32 * d)));
		headerStack.addView(chatHeader);

		pinnedMessageCard = buildPinnedMessageBanner(d);
		pinnedMessageCard.setVisibility(View.GONE);
		if (pinnedMessageCard.getLayoutParams() instanceof LinearLayout.LayoutParams) {
			((LinearLayout.LayoutParams) pinnedMessageCard.getLayoutParams()).topMargin = (int) (-36 * d);
		}
		headerStack.addView(pinnedMessageCard);

		headerOverlayWrapper.addView(headerStack, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		chatRoot.addView(headerOverlayWrapper);
		syncScrollPaddingWithHeader();

		chatBottomBar = new LinearLayout(this);
		chatBottomBar.setOrientation(LinearLayout.VERTICAL);
		chatBottomBar.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		chatBottomBar.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (8 * d));
		chatBottomBar.setBackgroundColor(Color.TRANSPARENT);
		chatBottomBar.setClipChildren(false);
		chatBottomBar.setClipToPadding(false);

		editBanner = new LinearLayout(this);
		editBanner.setOrientation(LinearLayout.HORIZONTAL);
		editBanner.setGravity(Gravity.CENTER_VERTICAL);
		GradientDrawable edBg = new GradientDrawable();
		edBg.setColor(Color.parseColor("#F0141720"));
		edBg.setCornerRadius(14 * d);
		editBanner.setBackground(edBg);
		editBanner.setPadding((int) (12 * d), (int) (8 * d), (int) (12 * d), (int) (8 * d));
		LinearLayout.LayoutParams edLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		edLp.bottomMargin = (int) (6 * d);
		editBanner.setLayoutParams(edLp);
		editBanner.setVisibility(View.GONE);

		LinearLayout editTextCol = new LinearLayout(this);
		editTextCol.setOrientation(LinearLayout.VERTICAL);
		editTextCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView editLabel = new TextView(this);
		editLabel.setText("Edit pesan");
		editLabel.setTextColor(Color.parseColor("#38BDF8"));
		editLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		styleText(editLabel);

		editTargetPreview = new TextView(this);
		editTargetPreview.setTextColor(Color.parseColor("#94A3B8"));
		editTargetPreview.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		editTargetPreview.setMaxLines(1);
		editTargetPreview.setEllipsize(TextUtils.TruncateAt.END);
		styleText(editTargetPreview);

		editTextCol.addView(editLabel);
		editTextCol.addView(editTargetPreview);

		TextView cancelEditBtn = new TextView(this);
		cancelEditBtn.setText("✕");
		cancelEditBtn.setTextColor(Color.parseColor("#CBD5E1"));
		cancelEditBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
		cancelEditBtn.setPadding((int) (8 * d), 0, (int) (4 * d), 0);
		styleText(cancelEditBtn);
		cancelEditBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (chatInput != null) {
					chatInput.setText("");
				}
				cancelEditMode();
			}
		});

		editBanner.addView(editTextCol);
		editBanner.addView(cancelEditBtn);
		chatBottomBar.addView(editBanner);

		replyBanner = new LinearLayout(this);
		replyBanner.setOrientation(LinearLayout.HORIZONTAL);
		replyBanner.setGravity(Gravity.CENTER_VERTICAL);
		GradientDrawable repBg = new GradientDrawable();
		repBg.setColor(Color.parseColor("#F0141720"));
		repBg.setCornerRadius(14 * d);
		replyBanner.setBackground(repBg);
		replyBanner.setPadding((int) (12 * d), (int) (8 * d), (int) (12 * d), (int) (8 * d));
		LinearLayout.LayoutParams repLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		repLp.bottomMargin = (int) (6 * d);
		replyBanner.setLayoutParams(repLp);
		replyBanner.setVisibility(View.GONE);

		LinearLayout replyTextCol = new LinearLayout(this);
		replyTextCol.setOrientation(LinearLayout.VERTICAL);
		replyTextCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		replyTargetAuthor = new TextView(this);
		replyTargetAuthor.setTextColor(Color.parseColor("#38BDF8"));
		replyTargetAuthor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		styleText(replyTargetAuthor);

		replyTargetSnippet = new TextView(this);
		replyTargetSnippet.setTextColor(Color.parseColor("#94A3B8"));
		replyTargetSnippet.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		replyTargetSnippet.setMaxLines(1);
		replyTargetSnippet.setEllipsize(TextUtils.TruncateAt.END);
		styleText(replyTargetSnippet);

		replyTextCol.addView(replyTargetAuthor);
		replyTextCol.addView(replyTargetSnippet);

		TextView cancelReplyBtn = new TextView(this);
		cancelReplyBtn.setText("✕");
		cancelReplyBtn.setTextColor(Color.parseColor("#CBD5E1"));
		cancelReplyBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
		cancelReplyBtn.setPadding((int) (8 * d), 0, (int) (4 * d), 0);
		styleText(cancelReplyBtn);
		cancelReplyBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				clearReplyTarget();
			}
		});

		replyBanner.addView(replyTextCol);
		replyBanner.addView(cancelReplyBtn);
		chatBottomBar.addView(replyBanner);

		stickerPreviewBox = new LinearLayout(this);
		stickerPreviewBox.setOrientation(LinearLayout.HORIZONTAL);
		stickerPreviewBox.setGravity(Gravity.CENTER_VERTICAL);
		stickerPreviewBox.setVisibility(View.GONE);
		LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		spLp.bottomMargin = (int) (6 * d);
		stickerPreviewBox.setLayoutParams(spLp);

		stickerPreviewImg = new ImageView(this);
		int prevPx = (int) (58 * d);
		stickerPreviewImg.setLayoutParams(new LinearLayout.LayoutParams(prevPx, prevPx));
		stickerPreviewImg.setScaleType(ImageView.ScaleType.FIT_CENTER);

		TextView removeStickerBtn = new TextView(this);
		removeStickerBtn.setText("  ✕");
		removeStickerBtn.setTextColor(Color.parseColor("#CBD5E1"));
		removeStickerBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
		styleText(removeStickerBtn);
		removeStickerBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				selectedStickerUrl = "";
				stickerPreviewBox.setVisibility(View.GONE);
				updateSendButtonVisibility();
			}
		});

		stickerPreviewBox.addView(stickerPreviewImg);
		stickerPreviewBox.addView(removeStickerBtn);
		chatBottomBar.addView(stickerPreviewBox);

		attachmentPreviewStrip = buildAttachmentPreviewStrip(d);
		chatBottomBar.addView(attachmentPreviewStrip);

		mentionMenu = new LinearLayout(this);
		mentionMenu.setOrientation(LinearLayout.VERTICAL);
		GradientDrawable mBg = new GradientDrawable();
		mBg.setColor(Color.parseColor("#F212151E"));
		mBg.setCornerRadius(14 * d);
		mentionMenu.setBackground(mBg);
		mentionMenu.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
		LinearLayout.LayoutParams mmLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		mmLp.bottomMargin = (int) (6 * d);
		mentionMenu.setLayoutParams(mmLp);
		mentionMenu.setVisibility(View.GONE);
		chatBottomBar.addView(mentionMenu);

		testModeBanner = buildTestModeBanner(d);
		chatBottomBar.addView(testModeBanner);
		refreshTestModeBanner();

		FrameLayout inputGlassFrame = new FrameLayout(this);
		LinearLayout.LayoutParams igLp = new LinearLayout.LayoutParams(
			0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
		);
		inputGlassFrame.setMinimumHeight((int) (50 * d));
		inputGlassFrame.setLayoutParams(igLp);
		inputGlassFrame.setBackground(createSolidSurface(25 * d, Color.parseColor("#191D28"), Color.parseColor("#24FFFFFF")));
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			inputGlassFrame.setElevation(12f);
		}

		LinearLayout inputRow = new LinearLayout(this);
		inputRow.setOrientation(LinearLayout.HORIZONTAL);
		inputRow.setGravity(Gravity.CENTER_VERTICAL);
		inputRow.setMinimumHeight((int) (50 * d));
		inputRow.setPadding((int) (14 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));

		chatInput = new EditText(this);
		LinearLayout.LayoutParams ciLp = new LinearLayout.LayoutParams(
			0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
		);
		ciLp.rightMargin = (int) (6 * d);
		chatInput.setLayoutParams(ciLp);
		chatInput.setBackground(null);
		chatInput.setPadding((int) (2 * d), (int) (6 * d), (int) (2 * d), (int) (6 * d));
		chatInput.setTextColor(Color.WHITE);
		chatInput.setHint("Kirim pesan...");
		chatInput.setHintTextColor(Color.parseColor("#94A3B8"));
		chatInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
		chatInput.setLineSpacing(2 * d, 1.05f);
		chatInput.setSingleLine(false);
		chatInput.setMinLines(1);
		chatInput.setMaxLines(3);
		chatInput.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
		styleText(chatInput);

		chatInput.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override
			public void onTextChanged(CharSequence s, int start, int before, int count) {
				updateMentionDropdown(s.toString());
				updateSendButtonVisibility();
			}
			@Override public void afterTextChanged(Editable s) {}
		});

		FrameLayout imageBtn = new FrameLayout(this);
		int imgBtnPx = (int) (38 * d);
		LinearLayout.LayoutParams imgBtnLp = new LinearLayout.LayoutParams(imgBtnPx, imgBtnPx);
		imgBtnLp.gravity = Gravity.CENTER_VERTICAL;
		imgBtnLp.rightMargin = (int) (6 * d);
		imageBtn.setLayoutParams(imgBtnLp);
		GradientDrawable imgBtnBg = new GradientDrawable();
		imgBtnBg.setShape(GradientDrawable.OVAL);
		imgBtnBg.setColor(Color.parseColor("#26FFFFFF"));
		imageBtn.setBackground(imgBtnBg);

		ImageView imageIcon = new ImageView(this);
		int imgIconSize = (int) (18 * d);
		imageIcon.setLayoutParams(new FrameLayout.LayoutParams(imgIconSize, imgIconSize, Gravity.CENTER));
		imageIcon.setImageResource(R.drawable.ic_set_banner_hide);
		imageIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		imageIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
		imageBtn.addView(imageIcon);
		imageBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				openChatImagePicker();
			}
		});

		FrameLayout stickerBtn = new FrameLayout(this);
		int stBtnPx = (int) (38 * d);
		LinearLayout.LayoutParams stBtnLp = new LinearLayout.LayoutParams(stBtnPx, stBtnPx);
		stBtnLp.gravity = Gravity.CENTER_VERTICAL;
		stickerBtn.setLayoutParams(stBtnLp);
		GradientDrawable stBtnBg = new GradientDrawable();
		stBtnBg.setShape(GradientDrawable.OVAL);
		stBtnBg.setColor(Color.parseColor("#26FFFFFF"));
		stickerBtn.setBackground(stBtnBg);

		ImageView stickerIcon = new ImageView(this);
		stickerToggleIcon = stickerIcon;
		int stIconSize = (int) (20 * d);
		stickerIcon.setLayoutParams(new FrameLayout.LayoutParams(stIconSize, stIconSize, Gravity.CENTER));
		stickerIcon.setImageResource(R.drawable.ic_sticker);
		stickerIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		stickerIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
		stickerBtn.addView(stickerIcon);
		stickerBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				toggleStickerPanel();
			}
		});
		chatInput.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (sharedStickerPanel != null && sharedStickerPanel.isOpen()) {
					sharedStickerPanel.hide();
					if (stickerToggleIcon != null) stickerToggleIcon.setImageResource(R.drawable.ic_sticker);
				}
			}
		});

		sendBtn = new FrameLayout(this);
		int sendPx = (int) (50 * d);
		LinearLayout.LayoutParams sendLp = new LinearLayout.LayoutParams(sendPx, sendPx);
		sendLp.gravity = Gravity.CENTER_VERTICAL;
		sendLp.leftMargin = (int) (8 * d);
		sendBtn.setLayoutParams(sendLp);
		sendBtn.setVisibility(View.GONE);
		GradientDrawable sendBg = new GradientDrawable();
		sendBg.setShape(GradientDrawable.OVAL);
		sendBg.setColor(ThemeAccentHelper.getPrimaryColor(this));
		sendBtn.setBackground(sendBg);

		ImageView sendIcon = new ImageView(this);
		int sendIconSize = (int) (22 * d);
		sendIcon.setLayoutParams(new FrameLayout.LayoutParams(sendIconSize, sendIconSize, Gravity.CENTER));
		sendIcon.setImageResource(R.drawable.ic_send);
		sendIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		sendIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
		sendBtn.addView(sendIcon);
		sendBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				sendMessage();
			}
		});

		inputRow.addView(chatInput);
		inputRow.addView(imageBtn);
		inputRow.addView(stickerBtn);
		inputGlassFrame.addView(inputRow, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		LinearLayout composerRow = new LinearLayout(this);
		composerRow.setOrientation(LinearLayout.HORIZONTAL);
		composerRow.setGravity(Gravity.CENTER_VERTICAL);
		composerRow.addView(inputGlassFrame);
		composerRow.addView(sendBtn);
		chatBottomBar.addView(composerRow);

		sharedStickerPanel = new DongflixStickerPanelHelper.StickerPanel(
			this,
			new DongflixStickerPanelHelper.OnStickerSelectedListener() {
				@Override public void onStickerSelected(String url) {
					selectedStickerUrl = url;
					if (stickerPreviewImg != null && stickerPreviewBox != null) {
						Glide.with(getApplicationContext())
							.load(Uri.parse(url))
							.diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.DATA)
							.dontTransform()
							.into(stickerPreviewImg);
						stickerPreviewBox.setVisibility(View.VISIBLE);
					}
					if (sharedStickerPanel != null) sharedStickerPanel.hide();
					if (stickerToggleIcon != null) stickerToggleIcon.setImageResource(R.drawable.ic_sticker);
					updateSendButtonVisibility();
					ViewCompat.requestApplyInsets(chatRoot);
				}
			},
			null
		);
		final LinearLayout bottomDock = new LinearLayout(this);
		bottomDock.setOrientation(LinearLayout.VERTICAL);
		bottomDock.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
		));
		bottomDock.addView(chatBottomBar);
		bottomDock.addView(sharedStickerPanel.root);
		bottomDock.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
			@Override public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or2, int ob) {
				int newH = b - t;
				if (chatRecyclerView != null && newH > 0 && chatRecyclerView.getPaddingBottom() != newH) {
					boolean grew = newH > chatRecyclerView.getPaddingBottom();
					chatRecyclerView.setPadding(
						chatRecyclerView.getPaddingLeft(),
						chatRecyclerView.getPaddingTop(),
						chatRecyclerView.getPaddingRight(),
						newH
					);
					if (grew) {
						chatRecyclerView.post(new Runnable() {
							@Override public void run() {
								jumpScrollToBottomInstant();
							}
						});
					}
				}
			}
		});
		chatRoot.addView(bottomDock);
		setContentView(chatRoot);
	}

	private FrameLayout buildPinnedMessageBanner(float d) {
		final FrameLayout pinBox = new FrameLayout(this);
		LinearLayout.LayoutParams pinLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		pinLp.leftMargin = (int) (14 * d);
		pinLp.rightMargin = (int) (14 * d);
		pinLp.topMargin = (int) (2 * d);
		pinLp.bottomMargin = (int) (2 * d);
		pinBox.setLayoutParams(pinLp);
		pinBox.setBackground(createSolidSurface(18 * d, Color.parseColor("#EE161B28"), Color.parseColor("#28FFFFFF")));
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			pinBox.setElevation(12f);
		}

		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (12 * d), (int) (9 * d), (int) (12 * d), (int) (9 * d));

		View accentBar = new View(this);
		LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
			Math.max(2, (int) (3 * d)), (int) (34 * d)
		);
		barLp.rightMargin = (int) (10 * d);
		accentBar.setLayoutParams(barLp);
		GradientDrawable barBg = new GradientDrawable();
		barBg.setColor(Color.WHITE);
		barBg.setCornerRadius(100f);
		accentBar.setBackground(barBg);

		LinearLayout textCol = new LinearLayout(this);
		textCol.setOrientation(LinearLayout.VERTICAL);
		textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvPinTitle = new TextView(this);
		tvPinTitle.setText("Pesan Tersemat");
		tvPinTitle.setTextColor(Color.WHITE);
		tvPinTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		styleText(tvPinTitle);

		final TextView tvPinBody = new TextView(this);
		tvPinBody.setText(PINNED_WARNING_MESSAGE);
		tvPinBody.setTextColor(Color.parseColor("#E2E8F0"));
		tvPinBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvPinBody.setMaxLines(2);
		tvPinBody.setEllipsize(TextUtils.TruncateAt.END);
		styleText(tvPinBody);
		LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		bLp.topMargin = (int) (2 * d);
		tvPinBody.setLayoutParams(bLp);

		textCol.addView(tvPinTitle);
		textCol.addView(tvPinBody);

		TextView btnDismissPin = new TextView(this);
		btnDismissPin.setText("✕");
		btnDismissPin.setTextColor(Color.WHITE);
		btnDismissPin.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnDismissPin.setGravity(Gravity.CENTER);
		styleText(btnDismissPin);
		LinearLayout.LayoutParams disLp = new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d));
		disLp.leftMargin = (int) (8 * d);
		btnDismissPin.setLayoutParams(disLp);
		btnDismissPin.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				pinBox.setVisibility(View.GONE);
				syncScrollPaddingWithHeader();
			}
		});

		row.addView(accentBar);
		row.addView(textCol);
		row.addView(btnDismissPin);

		row.setOnClickListener(new View.OnClickListener() {
			private boolean expanded = false;

			@Override
			public void onClick(View v) {
				expanded = !expanded;
				tvPinBody.setMaxLines(expanded ? 6 : 2);
				syncScrollPaddingWithHeader();
			}
		});

		pinBox.addView(row, new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		return pinBox;
	}

	private String resolveUserKeyFromEmail(String email) {
		if (email == null || email.trim().isEmpty()) return "";
		return email.trim().toLowerCase(Locale.US).replace(".", ",");
	}

	private HashMap<String, Object> findUserProfile(String uid, String email) {
		String emailKey = resolveUserKeyFromEmail(email);
		if (!emailKey.isEmpty() && liveUsersMap.containsKey(emailKey)) {
			return liveUsersMap.get(emailKey);
		}
		if (uid != null && !uid.trim().isEmpty() && liveUsersMap.containsKey(uid.trim())) {
			return liveUsersMap.get(uid.trim());
		}
		return null;
	}

	private String resolveNotifUserKey(String uid, String email) {
		String emailKey = resolveUserKeyFromEmail(email);
		if (!emailKey.isEmpty()) return emailKey;
		return uid != null ? uid.trim() : "";
	}

	private void startListeningUsersRealtime() {
		if (currentUser != null) {
			String myKey = resolveNotifUserKey(currentUser.getUid(), currentUser.getEmail());
			if (!myKey.isEmpty()) loadUserProfileIfNeeded(myKey);
		}
	}

	private static final HashMap<String, HashMap<String, Object>> sCachedLiveUsersMap = new HashMap<>();
	private final android.os.Handler deferredRenderHandler = new android.os.Handler(android.os.Looper.getMainLooper());
	private final Runnable deferredRenderRunnable = new Runnable() {
		@Override public void run() {
			if (isFinishing() || isDestroyed() || latestMessages.isEmpty()) return;
			if (initialBottomScrollDone && chatRecyclerView != null && chatLayoutManager != null) {
				restoreExactScrollY = true;
				scrollPrevPos = chatLayoutManager.findFirstVisibleItemPosition();
				View firstView = scrollPrevPos >= 0 ? chatLayoutManager.findViewByPosition(scrollPrevPos) : null;
				scrollPrevOffset = firstView != null ? (firstView.getTop() - chatRecyclerView.getPaddingTop()) : 0;
			}
			renderMessages(latestMessages);
		}
	};

	private void scheduleDeferredRender() {
		deferredRenderHandler.removeCallbacks(deferredRenderRunnable);
		deferredRenderHandler.postDelayed(deferredRenderRunnable, 120L);
	}

	private void loadUserProfileIfNeeded(final String rawKey) {
		if (rawKey == null || rawKey.trim().isEmpty()) return;
		final String key = rawKey.trim();
		if (liveUsersMap.containsKey(key) || pendingUserProfileKeys.contains(key) || missingUserProfileKeys.contains(key)) {
			return;
		}
		HashMap<String, Object> cachedProf = sCachedLiveUsersMap.get(key);
		if (cachedProf != null) {
			liveUsersMap.put(key, cachedProf);
			String cEmail = cachedProf.get("email") != null ? cachedProf.get("email").toString().trim().toLowerCase(Locale.US) : "";
			if (!cEmail.isEmpty()) liveUsersMap.put(resolveUserKeyFromEmail(cEmail), cachedProf);
			String cUid = cachedProf.get("uid") != null ? cachedProf.get("uid").toString().trim() : "";
			if (!cUid.isEmpty()) liveUsersMap.put(cUid, cachedProf);
			allUsersList.add(cachedProf);
			scheduleDeferredRender();
			return;
		}
		pendingUserProfileKeys.add(key);
		usersRef.child(key).addListenerForSingleValueEvent(new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot child) {
				pendingUserProfileKeys.remove(key);
				if (isFinishing() || isDestroyed()) return;
				if (!child.exists() || !(child.getValue() instanceof Map)) {
					missingUserProfileKeys.add(key);
					return;
				}
				HashMap<String, Object> uMap = new HashMap<>();
				for (Map.Entry<?, ?> e : ((Map<?, ?>) child.getValue()).entrySet()) {
					if (e.getKey() != null) uMap.put(e.getKey().toString(), e.getValue());
				}
				String rawPhoto = uMap.get("photoURL") != null ? uMap.get("photoURL").toString() : "";
				uMap.put("photoURL", normalizeAvatarSource(rawPhoto));
				String rawFrame = uMap.get("avatarFrame") != null ? uMap.get("avatarFrame").toString().trim() : "";
				uMap.put("avatarFrame", rawFrame);
				String rawBanner = uMap.get("bannerUrl") != null ? uMap.get("bannerUrl").toString().trim()
					: (uMap.get("bannerURL") != null ? uMap.get("bannerURL").toString().trim() : "");
				uMap.put("bannerUrl", rawBanner);
				uMap.put("_userId", key);

				liveUsersMap.put(key, uMap);
				sCachedLiveUsersMap.put(key, uMap);
				String email = uMap.get("email") != null ? uMap.get("email").toString().trim().toLowerCase(Locale.US) : "";
				if (!email.isEmpty()) {
					String eKey = resolveUserKeyFromEmail(email);
					liveUsersMap.put(eKey, uMap);
					sCachedLiveUsersMap.put(eKey, uMap);
				}
				String uid = uMap.get("uid") != null ? uMap.get("uid").toString().trim() : "";
				if (!uid.isEmpty()) {
					liveUsersMap.put(uid, uMap);
					sCachedLiveUsersMap.put(uid, uMap);
				}

				allUsersList.add(uMap);
				bindHeaderProfileAvatar();
				if (!latestMessages.isEmpty()) {
					scheduleDeferredRender();
				}
			}

			@Override
			public void onCancelled(@NonNull DatabaseError error) {
				pendingUserProfileKeys.remove(key);
			}
		});
	}

	private void bindHeaderProfileAvatar() {
		if (headerProfileAvatar == null || currentUser == null) return;
		String email = currentUser.getEmail() != null ? currentUser.getEmail().trim().toLowerCase(Locale.US) : "";
		HashMap<String, Object> prof = findUserProfile(currentUser.getUid(), email);

		String photoSrc = "";
		if (prof != null && prof.get("photoURL") != null) {
			photoSrc = normalizeAvatarSource(prof.get("photoURL").toString());
		}
		if (photoSrc.isEmpty() && currentUser.getPhotoUrl() != null) {
			photoSrc = normalizeAvatarSource(currentUser.getPhotoUrl().toString());
		}

		if (!photoSrc.isEmpty()) {
			headerProfileAvatar.setPadding(0, 0, 0, 0);
			headerProfileAvatar.clearColorFilter();
			headerProfileAvatar.setBackgroundColor(Color.parseColor("#161A24"));
			if (photoSrc.startsWith("data:image")) {
				try {
					int commaIdx = photoSrc.indexOf(",");
					String b64 = commaIdx >= 0 ? photoSrc.substring(commaIdx + 1) : photoSrc;
					byte[] raw = Base64.decode(b64.replaceAll("\\s+", ""), Base64.DEFAULT);
					if (raw != null && raw.length > 0) {
						Glide.with(getApplicationContext())
							.load(raw)
							.circleCrop()
							.into(headerProfileAvatar);
						return;
					}
				} catch (Throwable ignored) {}
			} else {
				DongflixStickerPanelHelper.loadCircularAvatar(this, photoSrc, headerProfileAvatar, R.drawable.ic_profile);
				return;
			}
		}

		String displayName = (prof != null && prof.get("name") != null) ? prof.get("name").toString().trim() : "";
		String src = !displayName.isEmpty() ? displayName : (!email.isEmpty() ? email : "D");
		String letter = src.substring(0, 1).toUpperCase(Locale.US);
		int sizePx = Math.max(72, (int) (36 * getResources().getDisplayMetrics().density));
		Bitmap bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
		Canvas c = new Canvas(bmp);
		Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
		p.setColor(Color.parseColor("#1D4ED8"));
		c.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, p);
		p.setColor(Color.WHITE);
		p.setTypeface(Typeface.DEFAULT_BOLD);
		p.setTextAlign(Paint.Align.CENTER);
		p.setTextSize(sizePx * 0.46f);
		Paint.FontMetrics fm = p.getFontMetrics();
		float y = sizePx / 2f - (fm.ascent + fm.descent) / 2f;
		c.drawText(letter, sizePx / 2f, y, p);
		headerProfileAvatar.setPadding(0, 0, 0, 0);
		headerProfileAvatar.clearColorFilter();
		headerProfileAvatar.setBackgroundColor(Color.TRANSPARENT);
		headerProfileAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
		headerProfileAvatar.setImageBitmap(bmp);
	}

	private void showCurrentUserProfileInfo() {
		if (currentUser == null) return;
		String email = currentUser.getEmail() != null ? currentUser.getEmail().trim().toLowerCase(Locale.US) : "-";
		HashMap<String, Object> prof = findUserProfile(currentUser.getUid(), email);

		String name = (prof != null && prof.get("name") != null && !prof.get("name").toString().trim().isEmpty())
			? prof.get("name").toString().trim()
			: (email.contains("@") ? email.split("@")[0] : "Member");
		String uname = (prof != null && prof.get("username") != null && !prof.get("username").toString().trim().isEmpty())
			? "@" + prof.get("username").toString().trim().replaceFirst("^@", "")
			: "-";
		long exp = prof != null ? parseLongVal(prof.get("exp")) : 0L;
		boolean isAdm = isUserAdmin(prof, email);
		int level = UserBadgeView.computeLevelFromExp(exp);

		new AlertDialog.Builder(this)
			.setTitle(name)
			.setMessage(
				"Username: " + uname
					+ "\nEmail: " + email
					+ "\nLevel: " + (isAdm ? "Lv999+ (Admin)" : "Lv" + level + " (" + exp + " XP)")
			)
			.setPositiveButton("Tutup", null)
			.show();
	}

	private Drawable createVectorActionIcon(final int iconType, final int color) {
		return new Drawable() {
			private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

			{
				paint.setColor(color);
				paint.setStyle(Paint.Style.STROKE);
				paint.setStrokeCap(Paint.Cap.ROUND);
				paint.setStrokeJoin(Paint.Join.ROUND);
			}

			@Override
			public void draw(Canvas canvas) {
				Rect b = getBounds();
				float w = b.width();
				float h = b.height();
				if (w <= 0 || h <= 0) return;

				paint.setStrokeWidth(Math.max(2f, w * 0.1f));
				Path p = new Path();

				if (iconType == ICON_REPLY) {
					p.moveTo(w * 0.42f, h * 0.25f);
					p.lineTo(w * 0.18f, h * 0.46f);
					p.lineTo(w * 0.42f, h * 0.67f);
					p.moveTo(w * 0.20f, h * 0.46f);
					p.quadTo(w * 0.78f, h * 0.44f, w * 0.80f, h * 0.76f);
					canvas.drawPath(p, paint);
				} else if (iconType == ICON_EDIT) {
					p.moveTo(w * 0.64f, h * 0.20f);
					p.lineTo(w * 0.80f, h * 0.36f);
					p.lineTo(w * 0.36f, h * 0.80f);
					p.lineTo(w * 0.18f, h * 0.82f);
					p.lineTo(w * 0.20f, h * 0.64f);
					p.close();
					canvas.drawPath(p, paint);
				} else if (iconType == ICON_COPY) {
					canvas.drawRoundRect(new RectF(w * 0.34f, h * 0.34f, w * 0.80f, h * 0.82f), w * 0.10f, h * 0.10f, paint);
					p.moveTo(w * 0.66f, h * 0.26f);
					p.lineTo(w * 0.66f, h * 0.20f);
					p.lineTo(w * 0.20f, h * 0.20f);
					p.lineTo(w * 0.20f, h * 0.66f);
					p.lineTo(w * 0.26f, h * 0.66f);
					canvas.drawPath(p, paint);
				} else if (iconType == ICON_REPORT) {
					p.moveTo(w * 0.50f, h * 0.18f);
					p.lineTo(w * 0.84f, h * 0.80f);
					p.lineTo(w * 0.16f, h * 0.80f);
					p.close();
					canvas.drawPath(p, paint);
					canvas.drawLine(w * 0.50f, h * 0.42f, w * 0.50f, h * 0.58f, paint);
					canvas.drawPoint(w * 0.50f, h * 0.69f, paint);
				} else if (iconType == ICON_DELETE) {
					canvas.drawLine(w * 0.20f, h * 0.28f, w * 0.80f, h * 0.28f, paint);
					p.moveTo(w * 0.38f, h * 0.28f);
					p.lineTo(w * 0.38f, h * 0.18f);
					p.lineTo(w * 0.62f, h * 0.18f);
					p.lineTo(w * 0.62f, h * 0.28f);
					p.moveTo(w * 0.28f, h * 0.28f);
					p.lineTo(w * 0.32f, h * 0.82f);
					p.lineTo(w * 0.68f, h * 0.82f);
					p.lineTo(w * 0.72f, h * 0.28f);
					canvas.drawPath(p, paint);
					canvas.drawLine(w * 0.44f, h * 0.42f, w * 0.44f, h * 0.68f, paint);
					canvas.drawLine(w * 0.56f, h * 0.42f, w * 0.56f, h * 0.68f, paint);
				}
			}

			@Override public void setAlpha(int alpha) {}
			@Override public void setColorFilter(ColorFilter colorFilter) {}
			@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
		};
	}

	private boolean isGifOrStickerOnlyMessage(String text, String stickerUrl) {
		return text.trim().isEmpty() && !stickerUrl.trim().isEmpty();
	}

	private void showMessageActionsBottomSheet(
		final String msgId,
		final String senderNotifKey,
		final String authorName,
		final String text,
		final String stickerUrl,
		final boolean isMine,
		final boolean isCurrentUserAdmin
	) {
		if (isFinishing() || isDestroyed()) return;
		final float d = getResources().getDisplayMetrics().density;
		final boolean isGifOnly = isGifOrStickerOnlyMessage(text, stickerUrl);

		final Dialog sheet = new Dialog(this);
		sheet.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (20 * d));
		root.setLayoutParams(new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#0D0F14"));
		float r = 24 * d;
		bg.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
		root.setBackground(bg);

		View handle = new View(this);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (36 * d), (int) (4 * d));
		hLp.gravity = Gravity.CENTER_HORIZONTAL;
		hLp.bottomMargin = (int) (14 * d);
		handle.setLayoutParams(hLp);
		GradientDrawable hBg = new GradientDrawable();
		hBg.setColor(Color.parseColor("#3F4451"));
		hBg.setCornerRadius(100f);
		handle.setBackground(hBg);
		root.addView(handle);

		LinearLayout primaryGroup = new LinearLayout(this);
		primaryGroup.setOrientation(LinearLayout.VERTICAL);
		primaryGroup.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		GradientDrawable grpBg = new GradientDrawable();
		grpBg.setColor(Color.parseColor("#161922"));
		grpBg.setCornerRadius(18 * d);
		primaryGroup.setBackground(grpBg);

		primaryGroup.addView(buildDarkSheetRowWithIcon(
			"Balas",
			ICON_REPLY,
			Color.parseColor("#F1F5F9"),
			Color.parseColor("#38BDF8"),
			Color.parseColor("#111318"),
			d,
			new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					sheet.dismiss();
					cancelEditMode();
					replyToId = msgId;
					replyToUserKey = senderNotifKey;
					replyToAuthor = authorName;
					replyToSnippet = !text.isEmpty() ? text : (!stickerUrl.isEmpty() ? "[Stiker/GIF]" : "Pesan");
					if (replyBanner != null && replyTargetAuthor != null && replyTargetSnippet != null) {
						replyTargetAuthor.setText(replyToAuthor);
						replyTargetSnippet.setText(replyToSnippet);
						replyBanner.setVisibility(View.VISIBLE);
					}
					if (chatInput != null) chatInput.requestFocus();
				}
			}
		));

		if (isMine && !text.isEmpty()) {
			primaryGroup.addView(buildDarkSheetDivider(d));
			primaryGroup.addView(buildDarkSheetRowWithIcon(
				"Edit pesan",
				ICON_EDIT,
				Color.parseColor("#F1F5F9"),
				Color.parseColor("#38BDF8"),
				Color.parseColor("#111318"),
				d,
				new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						sheet.dismiss();
						startInlineEditMessage(msgId, text);
					}
				}
			));
		}

		if (!isGifOnly) {
			primaryGroup.addView(buildDarkSheetDivider(d));
			primaryGroup.addView(buildDarkSheetRowWithIcon(
				"Salin pesan",
				ICON_COPY,
				Color.parseColor("#F1F5F9"),
				Color.parseColor("#38BDF8"),
				Color.parseColor("#111318"),
				d,
				new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						sheet.dismiss();
						if (text.trim().isEmpty()) {
							DongflixToast.show(ChatActivity.this, "Pesan GIF tidak bisa disalin");
							return;
						}
						ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
						if (cm != null) {
							cm.setPrimaryClip(ClipData.newPlainText("Pesan Live Chat", text));
							DongflixToast.show(ChatActivity.this, "Pesan disalin");
						}
					}
				}
			));
		}

		if (!isMine) {
			primaryGroup.addView(buildDarkSheetDivider(d));
			primaryGroup.addView(buildDarkSheetRowWithIcon(
				"Laporkan pesan",
				ICON_REPORT,
				Color.parseColor("#F1F5F9"),
				Color.parseColor("#FBBF24"),
				Color.parseColor("#242018"),
				d,
				new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						sheet.dismiss();
						String reporter = (currentUser != null && currentUser.getEmail() != null)
							? currentUser.getEmail() : "Anonim";
						String content = (text != null && !text.isEmpty()) ? text : (!stickerUrl.isEmpty() ? "[Stiker]" : "-");
						String payload = "LAPORAN PESAN CHAT GLOBAL DONGFLIX\n\n"
							+ "Pelapor: " + reporter + "\n"
							+ "Pengirim: " + authorName + "\n"
							+ "ID Pesan: " + (msgId.isEmpty() ? "-" : msgId) + "\n"
							+ "Isi Pesan: " + content;
						DongflixToast.show(ChatActivity.this, "Mengirim laporan pesan...");
						TelegramReportHelper.sendMessage(ChatActivity.this, payload, new TelegramReportHelper.ReportCallback() {
							@Override
							public void onResult(boolean success) {
								if (isFinishing() || isDestroyed()) return;
								DongflixToast.show(
									ChatActivity.this,
									success ? "Pesan dari " + authorName + " telah dilaporkan" : "Gagal mengirim laporan"
								);
							}
						});
					}
				}
			));
		}

		root.addView(primaryGroup);

		if (isMine || isCurrentUserAdmin) {
			LinearLayout deleteCard = buildDarkSheetRowWithIcon(
				"Hapus",
				ICON_DELETE,
				Color.parseColor("#EF4444"),
				Color.parseColor("#EF4444"),
				Color.parseColor("#2A1519"),
				d,
				new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						sheet.dismiss();
						if (msgId.isEmpty()) return;
						if (msgId.equals(editingMessageId)) cancelEditMode();
						new AlertDialog.Builder(ChatActivity.this)
							.setTitle("Hapus Pesan")
							.setMessage("Hapus pesan ini dari live chat?")
							.setPositiveButton("Hapus", new DialogInterface.OnClickListener() {
								@Override
								public void onClick(DialogInterface dialog, int which) {
									liveChatRef.child(msgId).removeValue();
								}
							})
							.setNegativeButton("Batal", null)
							.show();
					}
				}
			);
			LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			delLp.topMargin = (int) (10 * d);
			deleteCard.setLayoutParams(delLp);
			GradientDrawable delBg = new GradientDrawable();
			delBg.setColor(Color.parseColor("#1D1215"));
			delBg.setCornerRadius(18 * d);
			deleteCard.setBackground(delBg);
			root.addView(deleteCard);
		}

		sheet.setContentView(root);
		Window win = sheet.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			win.setGravity(Gravity.BOTTOM);
			win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
			win.setDimAmount(0.72f);
		}
		sheet.show();
	}

	private LinearLayout buildDarkSheetRowWithIcon(
		String label,
		int iconType,
		int textColor,
		int iconTint,
		int iconBadgeColor,
		float d,
		View.OnClickListener listener
	) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (16 * d), (int) (13 * d), (int) (16 * d), (int) (13 * d));
		row.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		FrameLayout iconBadge = new FrameLayout(this);
		int badgeSize = (int) (32 * d);
		LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(badgeSize, badgeSize);
		bLp.rightMargin = (int) (13 * d);
		iconBadge.setLayoutParams(bLp);
		GradientDrawable badgeBg = new GradientDrawable();
		badgeBg.setColor(iconBadgeColor);
		badgeBg.setCornerRadius(10 * d);
		iconBadge.setBackground(badgeBg);

		ImageView iv = new ImageView(this);
		int icSize = (int) (17 * d);
		iv.setLayoutParams(new FrameLayout.LayoutParams(icSize, icSize, Gravity.CENTER));
		iv.setImageDrawable(createVectorActionIcon(iconType, iconTint));
		iconBadge.addView(iv);

		TextView tv = new TextView(this);
		tv.setText(label);
		tv.setTextColor(textColor);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		styleText(tv);
		tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		row.addView(iconBadge);
		row.addView(tv);
		row.setOnClickListener(listener);
		return row;
	}

	private View buildDarkSheetDivider(float d) {
		View div = new View(this);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d))
		);
		lp.leftMargin = (int) (16 * d);
		lp.rightMargin = (int) (16 * d);
		div.setLayoutParams(lp);
		div.setBackgroundColor(Color.parseColor("#232836"));
		return div;
	}

	private void startInlineEditMessage(String msgId, String originalText) {
		if (msgId.isEmpty() || chatInput == null) return;
		clearReplyTarget();
		editingMessageId = msgId;
		if (editBanner != null) {
			if (editTargetPreview != null) editTargetPreview.setText(originalText);
			editBanner.setVisibility(View.VISIBLE);
		}
		chatInput.setText(originalText);
		chatInput.setSelection(originalText.length());
		chatInput.requestFocus();
		updateSendButtonVisibility();
	}

	private void cancelEditMode() {
		editingMessageId = "";
		if (editBanner != null) editBanner.setVisibility(View.GONE);
		if (editTargetPreview != null) editTargetPreview.setText("");
		updateSendButtonVisibility();
	}

	private void toggleStickerPanel() {
		if (sharedStickerPanel == null) return;
		android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
		if (sharedStickerPanel.isOpen()) {
			sharedStickerPanel.hide();
			if (stickerToggleIcon != null) stickerToggleIcon.setImageResource(R.drawable.ic_sticker);
			ViewCompat.requestApplyInsets(chatRoot);
			if (chatInput != null) {
				chatInput.requestFocus();
				if (imm != null) imm.showSoftInput(chatInput, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
			}
		} else {
			if (chatInput != null && imm != null) {
				imm.hideSoftInputFromWindow(chatInput.getWindowToken(), 0);
			}
			sharedStickerPanel.show();
			if (chatBottomBar != null) {
				float d = getResources().getDisplayMetrics().density;
				chatBottomBar.setPadding((int) (14 * d), (int) (6 * d), (int) (14 * d), (int) (8 * d));
			}
			if (stickerToggleIcon != null) stickerToggleIcon.setImageResource(R.drawable.ic_keyboard);
		}
	}

	private void loadStickersFromFirebase() {
		stickerUrls.clear();
		Collections.addAll(stickerUrls, DEFAULT_STICKERS);

		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("stickers")
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot snapshot) {
					if (!snapshot.exists()) return;
					List<String> fetched = new ArrayList<>();
					for (DataSnapshot child : snapshot.getChildren()) {
						Object val = child.getValue();
						if (val instanceof String && !val.toString().trim().isEmpty()) {
							fetched.add(val.toString().trim());
						} else if (val instanceof Map) {
							Map<?, ?> m = (Map<?, ?>) val;
							Object u = m.get("url") != null ? m.get("url") : (m.get("link") != null ? m.get("link") : m.get("image"));
							if (u != null && !u.toString().trim().isEmpty()) {
								fetched.add(u.toString().trim());
							}
						}
					}
					if (!fetched.isEmpty()) {
						stickerUrls.clear();
						stickerUrls.addAll(fetched);
						if (stickerPanel != null && stickerPanel.getVisibility() == View.VISIBLE) {
							renderStickerRow();
						}
					}
				}

				@Override
				public void onCancelled(@NonNull DatabaseError error) {}
			});
	}

	private void renderStickerRow() {
		if (stickerGridContainer == null) return;
		stickerGridContainer.removeAllViews();
		float d = getResources().getDisplayMetrics().density;

		for (final String url : stickerUrls) {
			FrameLayout box = new FrameLayout(this);
			int boxSize = (int) (68 * d);
			LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(boxSize, boxSize);
			lp.rightMargin = (int) (8 * d);
			box.setLayoutParams(lp);
			GradientDrawable bg = new GradientDrawable();
			bg.setColor(Color.parseColor("#141A29"));
			bg.setCornerRadius(14 * d);
			box.setBackground(bg);

			ImageView img = new ImageView(this);
			int pad = (int) (6 * d);
			img.setPadding(pad, pad, pad, pad);
			img.setScaleType(ImageView.ScaleType.FIT_CENTER);
			Glide.with(getApplicationContext()).load(Uri.parse(url)).into(img);

			box.addView(img, new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
			));
			box.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					selectedStickerUrl = url;
					if (stickerPreviewImg != null && stickerPreviewBox != null) {
						Glide.with(getApplicationContext()).load(Uri.parse(url)).into(stickerPreviewImg);
						stickerPreviewBox.setVisibility(View.VISIBLE);
					}
					stickerPanel.setVisibility(View.GONE);
					updateSendButtonVisibility();
				}
			});
			stickerGridContainer.addView(box);
		}
	}

	private void updateMentionDropdown(String fullText) {
		if (mentionMenu == null) return;
		int cursor = chatInput != null ? chatInput.getSelectionStart() : fullText.length();
		String before = fullText.substring(0, Math.max(0, Math.min(cursor, fullText.length())));
		int atIdx = before.lastIndexOf('@');
		int hashIdx = before.lastIndexOf('#');

		if (hashIdx > atIdx && (hashIdx == 0 || Character.isWhitespace(before.charAt(hashIdx - 1)))) {
			String q = before.substring(hashIdx + 1).toLowerCase(Locale.US);
			List<HashMap<String, Object>> dMatches = new ArrayList<>();
			for (HashMap<String, Object> item : catalogDonghuaList) {
				if (item == null) continue;
				String title = item.get("title") != null ? item.get("title").toString().trim() : "";
				String slug = item.get("slug") != null ? item.get("slug").toString().trim() : "";
				if (slug.isEmpty()) continue;
				if (q.isEmpty() || title.toLowerCase(Locale.US).contains(q) || slug.toLowerCase(Locale.US).contains(q)) {
					dMatches.add(item);
				}
				if (dMatches.size() >= 6) break;
			}
			if (dMatches.isEmpty()) {
				mentionMenu.setVisibility(View.GONE);
				return;
			}
			mentionMenu.removeAllViews();
			mentionMenu.setVisibility(View.VISIBLE);
			float d = getResources().getDisplayMetrics().density;
			for (HashMap<String, Object> item : dMatches) {
				final String title = item.get("title") != null ? item.get("title").toString().trim() : "";
				final String slug = item.get("slug") != null ? item.get("slug").toString().trim() : "";
				final String cover = item.get("cover") != null ? item.get("cover").toString().trim() : "";
				String ep = item.get("episode") != null ? item.get("episode").toString().trim() : "";
				TextView itemTv = new TextView(this);
				itemTv.setText("# " + title + (ep.isEmpty() ? "" : " (" + ep + ")"));
				itemTv.setTextColor(Color.parseColor("#38BDF8"));
				itemTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
				itemTv.setMaxLines(1);
				itemTv.setEllipsize(TextUtils.TruncateAt.END);
				itemTv.setPadding((int) (10 * d), (int) (8 * d), (int) (10 * d), (int) (8 * d));
				styleText(itemTv);
				itemTv.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						String currentVal = chatInput.getText().toString();
						int pos = chatInput.getSelectionStart();
						String pre = currentVal.substring(0, Math.max(0, Math.min(pos, currentVal.length())));
						int lastHash = pre.lastIndexOf('#');
						String post = currentVal.substring(Math.max(0, Math.min(pos, currentVal.length())));
						String updated = ((lastHash >= 0 ? pre.substring(0, lastHash) : pre) + post).replaceAll("^\\s+", "");
						chatInput.setText(updated);
						chatInput.setSelection(Math.min(updated.length(), lastHash >= 0 ? lastHash : updated.length()));
						pendingDonghuaSlug = slug;
						pendingDonghuaTitle = title;
						pendingDonghuaCover = cover;
						refreshAttachmentPreviewStrip();
						updateSendButtonVisibility();
						mentionMenu.setVisibility(View.GONE);
					}
				});
				mentionMenu.addView(itemTv);
			}
			return;
		}

		if (atIdx == -1 || (atIdx > 0 && !Character.isWhitespace(before.charAt(atIdx - 1)))) {
			mentionMenu.setVisibility(View.GONE);
			return;
		}

		String query = before.substring(atIdx + 1).toLowerCase(Locale.US);
		List<HashMap<String, Object>> matches = new ArrayList<>();
		for (HashMap<String, Object> u : allUsersList) {
			String uname = u.get("username") != null ? u.get("username").toString().toLowerCase(Locale.US) : "";
			String dname = u.get("name") != null ? u.get("name").toString().toLowerCase(Locale.US) : "";
			if (uname.contains(query) || dname.contains(query)) {
				matches.add(u);
			}
			if (matches.size() >= 6) break;
		}

		if (matches.isEmpty()) {
			mentionMenu.setVisibility(View.GONE);
			return;
		}

		mentionMenu.removeAllViews();
		mentionMenu.setVisibility(View.VISIBLE);
		float d = getResources().getDisplayMetrics().density;

		for (HashMap<String, Object> u : matches) {
			String name = u.get("name") != null ? u.get("name").toString() : "User";
			final String tagHandle = u.get("username") != null && !u.get("username").toString().trim().isEmpty()
				? u.get("username").toString().trim()
				: name;

			TextView itemTv = new TextView(this);
			itemTv.setText(name + " (@" + tagHandle + ")");
			itemTv.setTextColor(Color.parseColor("#38BDF8"));
			itemTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			itemTv.setPadding((int) (10 * d), (int) (8 * d), (int) (10 * d), (int) (8 * d));
			styleText(itemTv);
			itemTv.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					String currentVal = chatInput.getText().toString();
					int pos = chatInput.getSelectionStart();
					String pre = currentVal.substring(0, Math.max(0, Math.min(pos, currentVal.length())));
					int lastAt = pre.lastIndexOf('@');
					String post = currentVal.substring(Math.max(0, Math.min(pos, currentVal.length())));
					String updated = (lastAt >= 0 ? pre.substring(0, lastAt) : pre) + "@" + tagHandle + " " + post;
					chatInput.setText(updated);
					chatInput.setSelection(Math.min(updated.length(), (lastAt >= 0 ? lastAt : pre.length()) + tagHandle.length() + 2));
					mentionMenu.setVisibility(View.GONE);
				}
			});
			mentionMenu.addView(itemTv);
		}
	}

	private void startListeningMessages() {
		if (chatListener != null) {
			try { liveChatRef.removeEventListener(chatListener); } catch (Throwable ignored) {}
		}
		chatListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snapshot) {
				if (isFinishing() || isDestroyed()) return;
				clearFastLoadTimeout();
				renderSnapshotMessages(snapshot);
			}

			@Override
			public void onCancelled(@NonNull DatabaseError error) {
				clearFastLoadTimeout();
				isChatLoading = false;
				stopChatShimmer();
			}
		};
		liveChatRef.limitToLast(CHAT_PAGE_SIZE).addValueEventListener(chatListener);
	}

	private void renderSnapshotMessages(@NonNull DataSnapshot snapshot) {
		List<HashMap<String, Object>> msgList = new ArrayList<>();
		if (snapshot.exists()) {
			for (DataSnapshot child : snapshot.getChildren()) {
				String id = child.getKey();
				Object raw = child.getValue();
				if (id != null && raw instanceof Map) {
					HashMap<String, Object> m = new HashMap<>();
					for (Map.Entry<?, ?> e : ((Map<?, ?>) raw).entrySet()) {
						if (e.getKey() != null) m.put(e.getKey().toString(), e.getValue());
					}
					m.put("_id", id);
					msgList.add(m);
				}
			}
		}
		Collections.sort(msgList, new Comparator<HashMap<String, Object>>() {
			@Override
			public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
				return Long.compare(parseLongVal(a.get("timestamp")), parseLongVal(b.get("timestamp")));
			}
		});
		if (msgList.size() > CHAT_PAGE_SIZE) {
			msgList = new ArrayList<>(msgList.subList(msgList.size() - CHAT_PAGE_SIZE, msgList.size()));
		}
		latestMessages = new ArrayList<>(msgList);
		if (isTestModeActive && !localTestMessages.isEmpty()) {
			List<HashMap<String, Object>> combined = new ArrayList<>(msgList);
			combined.addAll(localTestMessages);
			Collections.sort(combined, new Comparator<HashMap<String, Object>>() {
				@Override
				public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
					return Long.compare(parseLongVal(a.get("timestamp")), parseLongVal(b.get("timestamp")));
				}
			});
			renderMessages(combined);
		} else {
			renderMessages(msgList);
		}
	}

	private String getSenderIdentity(HashMap<String, Object> item) {
		if (item == null) return "";
		String uid = item.get("uid") != null ? item.get("uid").toString().trim() : "";
		if (!uid.isEmpty()) return "uid:" + uid;
		String email = item.get("email") != null ? item.get("email").toString().trim().toLowerCase(Locale.US) : "";
		if (!email.isEmpty()) return "email:" + email;
		String author = item.get("author") != null ? item.get("author").toString().trim().toLowerCase(Locale.US) : "";
		return "author:" + author;
	}

	private String extractBannerUrl(HashMap<String, Object> prof) {
		if (prof == null) return "";
		if (prof.get("bannerUrl") != null && !prof.get("bannerUrl").toString().trim().isEmpty()) {
			return prof.get("bannerUrl").toString().trim();
		}
		if (prof.get("bannerURL") != null && !prof.get("bannerURL").toString().trim().isEmpty()) {
			return prof.get("bannerURL").toString().trim();
		}
		return "";
	}

	private void renderMessages(List<HashMap<String, Object>> msgList) {
		if (chatRecyclerView == null || chatAdapter == null) return;
		chatRowViews.clear();
		messageRowMap.clear();
		messagePosMap.clear();

		float d = getResources().getDisplayMetrics().density;
		String myEmail = currentUser != null && currentUser.getEmail() != null ? currentUser.getEmail().toLowerCase(Locale.US) : "";
		String myUidStr = currentUser != null ? currentUser.getUid() : "";
		HashMap<String, Object> myProf = findUserProfile(myUidStr, myEmail);
		final boolean isCurrentUserAdmin = isUserAdmin(myProf, myEmail);

		String lastDateKey = "";

		for (int i = 0; i < msgList.size(); i++) {
			final HashMap<String, Object> item = msgList.get(i);
			final String msgId = item.get("_id") != null ? item.get("_id").toString() : "";
			long ts = parseLongVal(item.get("timestamp"));
			if (ts <= 0L) ts = System.currentTimeMillis();

			String dateKey = getDateKey(ts);
			if (!dateKey.equals(lastDateKey)) {
				lastDateKey = dateKey;
				chatRowViews.add(buildDateDivider(getDateDividerLabel(ts), d));
			}

			String currentSenderId = getSenderIdentity(item);
			boolean isFirstInGroup = true;
			if (i > 0) {
				HashMap<String, Object> prev = msgList.get(i - 1);
				long prevTs = parseLongVal(prev.get("timestamp"));
				if (prevTs <= 0L) prevTs = ts;
				if (dateKey.equals(getDateKey(prevTs)) && currentSenderId.equals(getSenderIdentity(prev))) {
					isFirstInGroup = false;
				}
			}

			boolean isLastInGroup = true;
			if (i < msgList.size() - 1) {
				HashMap<String, Object> next = msgList.get(i + 1);
				long nextTs = parseLongVal(next.get("timestamp"));
				if (nextTs <= 0L) nextTs = ts;
				if (dateKey.equals(getDateKey(nextTs)) && currentSenderId.equals(getSenderIdentity(next))) {
					isLastInGroup = false;
				}
			}

			String email = item.get("email") != null ? item.get("email").toString() : "";
			String uid = item.get("uid") != null ? item.get("uid").toString() : "";
			final String senderNotifKey = resolveNotifUserKey(uid, email);

			HashMap<String, Object> liveProf = findUserProfile(uid, email);
			if (liveProf == null && !senderNotifKey.isEmpty()) {
				loadUserProfileIfNeeded(senderNotifKey);
			}

			final String authorName = (liveProf != null && liveProf.get("name") != null && !liveProf.get("name").toString().trim().isEmpty())
				? liveProf.get("name").toString().trim()
				: (item.get("author") != null && !item.get("author").toString().trim().isEmpty()
					? item.get("author").toString().trim()
					: (email.contains("@") ? email.split("@")[0] : "User"));

			String photoUrl = "";
			if (liveProf != null && liveProf.get("photoURL") != null) {
				photoUrl = normalizeAvatarSource(liveProf.get("photoURL").toString());
			}
			if (photoUrl.isEmpty() && item.get("photoURL") != null) {
				photoUrl = normalizeAvatarSource(item.get("photoURL").toString());
			}

			String frameUrl = "";
			if (liveProf != null && liveProf.get("avatarFrame") != null) {
				frameUrl = liveProf.get("avatarFrame").toString().trim();
			}
			if (frameUrl.isEmpty() && item.get("avatarFrame") != null) {
				frameUrl = item.get("avatarFrame").toString().trim();
			}

			long exp = liveProf != null && liveProf.get("exp") != null
				? parseLongVal(liveProf.get("exp"))
				: parseLongVal(item.get("exp"));

			boolean isTestMsg = Boolean.TRUE.equals(item.get("isTestMessage"));
			boolean isMsgAdmin = isTestMsg
				? Boolean.TRUE.equals(item.get("isAdmin"))
				: (isUserAdmin(liveProf, email) || Boolean.TRUE.equals(item.get("isAdmin")));
			boolean isDonatur = (liveProf != null && Boolean.TRUE.equals(liveProf.get("isDonatur")))
				|| Boolean.TRUE.equals(item.get("isDonatur"));
			String liveStatus = liveProf != null && liveProf.get("status") != null
				? liveProf.get("status").toString().trim()
				: (item.get("status") != null ? item.get("status").toString().trim() : "");
			boolean isModerator = "moderator".equalsIgnoreCase(liveStatus);
			String nameColor = liveProf != null && liveProf.get("nameColor") != null
				? liveProf.get("nameColor").toString().trim()
				: (item.get("nameColor") != null ? item.get("nameColor").toString().trim() : "");
			String nameFont = liveProf != null && liveProf.get("nameFont") != null
				? liveProf.get("nameFont").toString().trim()
				: (item.get("nameFont") != null ? item.get("nameFont").toString().trim() : "");
			final boolean isMine = isTestMsg
				? Boolean.TRUE.equals(item.get("isMineTest"))
				: ((!myEmail.isEmpty() && myEmail.equalsIgnoreCase(email))
					|| (currentUser != null && currentUser.getUid().equals(uid)));
			boolean isEdited = Boolean.TRUE.equals(item.get("edited"));

			String bannerUrl = "";
			if (!ThemeAccentHelper.isHideChatBannerEnabled(this) && !ThemeAccentHelper.isLiteModeEnabled(this)) {
				bannerUrl = isMine ? extractBannerUrl(myProf) : extractBannerUrl(liveProf);
				if (bannerUrl.isEmpty()) {
					bannerUrl = extractBannerUrl(liveProf != null ? liveProf : myProf);
				}
			}

			final String text = item.get("text") != null ? item.get("text").toString() : "";
			final String stickerUrl = item.get("stickerUrl") != null ? item.get("stickerUrl").toString() : "";

			FrameLayout itemOuterFrame = new FrameLayout(this);
			LinearLayout.LayoutParams outerLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			outerLp.bottomMargin = isLastInGroup ? (int) (12 * d) : (int) (4 * d);
			itemOuterFrame.setLayoutParams(outerLp);

			if (!bannerUrl.isEmpty()) {
				float cardRadius = 18 * d;
				itemOuterFrame.setBackground(createSolidSurface(cardRadius, Color.parseColor("#11131C"), Color.parseColor("#1AFFFFFF")));
				itemOuterFrame.setClipToOutline(true);

				ImageView ivBanner = new ImageView(this) {
					@Override
					protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
						if (MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.EXACTLY) {
							setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), 0);
						} else {
							super.onMeasure(widthMeasureSpec, heightMeasureSpec);
						}
					}
				};
				ivBanner.setLayoutParams(new FrameLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
				));
				ivBanner.setScaleType(ImageView.ScaleType.CENTER_CROP);
				if (!isFinishing() && !isDestroyed()) {
					DongflixStickerPanelHelper.loadAnimatedBanner(this, bannerUrl, ivBanner);
				}
				itemOuterFrame.addView(ivBanner);

				View bannerScrim = new View(this);
				bannerScrim.setLayoutParams(new FrameLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
				));
				bannerScrim.setBackgroundColor(Color.parseColor("#8A050608"));
				itemOuterFrame.addView(bannerScrim);
			}

			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(isMine ? Gravity.END : (Gravity.START | Gravity.BOTTOM));
			row.setClipChildren(false);
			if (!bannerUrl.isEmpty()) {
				row.setPadding((int) (8 * d), (int) (8 * d), (int) (8 * d), (int) (8 * d));
			}
			row.setLayoutParams(new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			));

			final String finalPhotoUrl = photoUrl;
			final String finalTag = isMsgAdmin ? "Admin" : "Member";
			View.OnClickListener openProfileClick = new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					ProfileActivity.open(ChatActivity.this, senderNotifKey, authorName, finalPhotoUrl, finalTag);
				}
			};

			AvatarDecorationView avatarDecor = null;
			if (!isMine) {
				avatarDecor = new AvatarDecorationView(this, 36, false);
				LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				avLp.rightMargin = (int) (6 * d);
				avLp.bottomMargin = (int) (16 * d);
				avatarDecor.setLayoutParams(avLp);
				avatarDecor.bind(photoUrl, authorName, frameUrl);
				if (isLastInGroup) {
					avatarDecor.setVisibility(View.VISIBLE);
					avatarDecor.setOnClickListener(openProfileClick);
				} else {
					avatarDecor.setVisibility(View.INVISIBLE);
					avatarDecor.setOnClickListener(null);
				}
			}

			LinearLayout bubbleCol = new LinearLayout(this);
			bubbleCol.setOrientation(LinearLayout.VERTICAL);
			bubbleCol.setClipChildren(false);
			bubbleCol.setGravity(isMine ? Gravity.END : Gravity.START);
			LinearLayout.LayoutParams bColLp = new LinearLayout.LayoutParams(
				0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
			);
			bubbleCol.setLayoutParams(bColLp);

			if (!isMine && isFirstInGroup) {
				LinearLayout metaRow = new LinearLayout(this);
				metaRow.setOrientation(LinearLayout.HORIZONTAL);
				metaRow.setGravity(Gravity.CENTER_VERTICAL);
				LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				metaLp.bottomMargin = (int) (4 * d);
				metaLp.leftMargin = (int) (6 * d);
				metaRow.setLayoutParams(metaLp);

				ShimmerTextView tvSender = new ShimmerTextView(this);
				tvSender.setText(authorName);
				int defSenderColor = isMsgAdmin ? Color.parseColor("#FBBF24") : Color.parseColor("#7DD3FC");
				tvSender.setDefaultTextColor(defSenderColor);
				tvSender.applyCustomNameColor(nameColor, isMsgAdmin || isDonatur);
				tvSender.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
				tvSender.setMaxLines(1);
				tvSender.setSingleLine(true);
				tvSender.setEllipsize(TextUtils.TruncateAt.END);
				tvSender.setLayoutParams(new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
				));
				styleText(tvSender);
				tvSender.applyCustomNameFont(nameFont, isMsgAdmin || isDonatur, FontHelper.getBold(this));

				UserBadgeView badgeView = new UserBadgeView(this);
				badgeView.bindUserBadges(exp, isMsgAdmin, isDonatur, isModerator);
				LinearLayout.LayoutParams bvLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				bvLp.leftMargin = (int) (6 * d);
				badgeView.setLayoutParams(bvLp);

				metaRow.addView(tvSender);
				metaRow.addView(badgeView);
				metaRow.setOnClickListener(openProfileClick);
				bubbleCol.addView(metaRow);
			}

			Object replyObj = item.get("replyTo");
			if (replyObj instanceof Map) {
				Map<?, ?> rMap = (Map<?, ?>) replyObj;
				final String targetId = rMap.get("id") != null ? rMap.get("id").toString() : "";
				String rAuthor = rMap.get("author") != null ? rMap.get("author").toString().trim() : "";
				String rSnippet = rMap.get("snippet") != null ? rMap.get("snippet").toString().trim() : "";

				LinearLayout outsideReplyRow = new LinearLayout(this);
				outsideReplyRow.setOrientation(LinearLayout.HORIZONTAL);
				outsideReplyRow.setGravity(Gravity.CENTER_VERTICAL);
				LinearLayout.LayoutParams qOutLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				qOutLp.gravity = isMine ? Gravity.END : Gravity.START;
				qOutLp.bottomMargin = (int) (4 * d);
				if (isMine) qOutLp.rightMargin = (int) (6 * d);
				else qOutLp.leftMargin = (int) (6 * d);
				outsideReplyRow.setLayoutParams(qOutLp);

				View replyBar = new View(this);
				LinearLayout.LayoutParams rbLp = new LinearLayout.LayoutParams(
					Math.max(2, (int) (2.5f * d)), (int) (24 * d)
				);
				rbLp.rightMargin = (int) (7 * d);
				replyBar.setLayoutParams(rbLp);
				GradientDrawable rbBg = new GradientDrawable();
				rbBg.setColor(Color.parseColor("#94A3B8"));
				rbBg.setCornerRadius(100f);
				replyBar.setBackground(rbBg);

				TextView tvOutsideReply = new TextView(this);
				String combinedReply = !rAuthor.isEmpty() ? (rAuthor + ": " + rSnippet) : rSnippet;
				tvOutsideReply.setText(combinedReply);
				tvOutsideReply.setTextColor(Color.parseColor("#CBD5E1"));
				tvOutsideReply.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
				tvOutsideReply.setMaxLines(2);
				tvOutsideReply.setEllipsize(TextUtils.TruncateAt.END);
				styleText(tvOutsideReply);

				outsideReplyRow.addView(replyBar);
				outsideReplyRow.addView(tvOutsideReply);
				outsideReplyRow.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						Integer targetPos = messagePosMap.get(targetId);
						if (targetPos != null && chatRecyclerView != null) {
							chatRecyclerView.smoothScrollToPosition(targetPos);
						}
					}
				});
				bubbleCol.addView(outsideReplyRow);
			}

			LinearLayout bubble = new LinearLayout(this);
			bubble.setOrientation(LinearLayout.VERTICAL);
			boolean isStickerOnly = isGifOrStickerOnlyMessage(text, stickerUrl);
			if (isStickerOnly) {
				bubble.setPadding(0, (int) (2 * d), 0, (int) (2 * d));
				bubble.setBackground(null);
			} else {
				float rCorner = 22 * d;
				bubble.setPadding((int) (16 * d), (int) (11 * d), (int) (16 * d), (int) (11 * d));

				GradientDrawable bubbleBg = new GradientDrawable();
				if (isMine) {
					bubbleBg.setColors(new int[]{Color.parseColor("#16325C"), Color.parseColor("#0D1C36")});
					bubbleBg.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
					bubbleBg.setCornerRadius(rCorner);
				} else {
					bubbleBg.setColors(new int[]{Color.parseColor("#22252F"), Color.parseColor("#171921")});
					bubbleBg.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
					bubbleBg.setCornerRadius(rCorner);
				}
				bubble.setBackground(bubbleBg);
			}
			LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			bLp.gravity = isMine ? Gravity.END : Gravity.START;
			bubble.setLayoutParams(bLp);

			if (!text.isEmpty()) {
				ArrayList<String> imageUrls = new ArrayList<>();
				ArrayList<String> donghuaSlugs = new ArrayList<>();
				StringBuffer cleanSb = new StringBuffer();
				Matcher tokMatcher = BRACKET_TOKEN_PATTERN.matcher(text);
				while (tokMatcher.find()) {
					String inner = tokMatcher.group(1) != null ? tokMatcher.group(1).trim() : "";
					if (isBracketImageUrl(inner)) {
						imageUrls.add(inner);
						tokMatcher.appendReplacement(cleanSb, "");
					} else if (!inner.isEmpty() && catalogBySlug.containsKey(inner.toLowerCase(Locale.US))) {
						donghuaSlugs.add(inner);
						tokMatcher.appendReplacement(cleanSb, "");
					} else {
						tokMatcher.appendReplacement(cleanSb, Matcher.quoteReplacement(tokMatcher.group(0)));
					}
				}
				tokMatcher.appendTail(cleanSb);
				String displayBody = cleanSb.toString().trim();

				for (final String imgUrl : imageUrls) {
					final ImageView chatImg = new ImageView(this);
					LinearLayout.LayoutParams imgLp = new LinearLayout.LayoutParams(
						(int) (210 * d), ViewGroup.LayoutParams.WRAP_CONTENT
					);
					imgLp.bottomMargin = (int) (6 * d);
					chatImg.setLayoutParams(imgLp);
					chatImg.setAdjustViewBounds(true);
					chatImg.setMaxHeight((int) (240 * d));
					chatImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
					chatImg.setOutlineProvider(new ViewOutlineProvider() {
						@Override
						public void getOutline(View view, Outline outline) {
							outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), 12 * d);
						}
					});
					chatImg.setClipToOutline(true);
					Glide.with(getApplicationContext()).load(Uri.parse(imgUrl)).into(chatImg);
					chatImg.setOnClickListener(new View.OnClickListener() {
						@Override
						public void onClick(View v) {
							showFullImagePreviewDialog(imgUrl);
						}
					});
					bubble.addView(chatImg);
				}

				for (final String dSlug : donghuaSlugs) {
					HashMap<String, Object> dItem = catalogBySlug.get(dSlug.toLowerCase(Locale.US));
					if (dItem != null) {
						bubble.addView(buildChatDonghuaCard(dItem, dSlug, d));
					}
				}

				if (!displayBody.isEmpty()) {
					TextView tvBody = new TextView(this);
					tvBody.setText(formatMentionsSpannable(displayBody));
					tvBody.setTextColor(Color.parseColor("#F8FAFC"));
					tvBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
					styleText(tvBody);
					tvBody.setLayoutParams(new LinearLayout.LayoutParams(
						ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
					));
					bubble.addView(tvBody);
				}
			}

			if (!stickerUrl.isEmpty()) {
				ImageView stImg = new ImageView(this);
				int stSize = (int) (124 * d);
				LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(stSize, stSize);
				if (!text.isEmpty()) {
					stLp.topMargin = (int) (6 * d);
				}
				stImg.setLayoutParams(stLp);
				stImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
				GradientDrawable stBg = new GradientDrawable();
				stBg.setColor(Color.TRANSPARENT);
				stBg.setCornerRadius(14 * d);
				stImg.setBackground(stBg);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
					stImg.setClipToOutline(true);
				}
				DongflixStickerPanelHelper.loadAnimatedSticker(this, stickerUrl, stImg);
				bubble.addView(stImg);
			}

			bubble.setOnClickListener(null);
			bubble.setOnLongClickListener(new View.OnLongClickListener() {
				@Override
				public boolean onLongClick(View v) {
					showMessageActionsBottomSheet(msgId, senderNotifKey, authorName, text, stickerUrl, isMine, isCurrentUserAdmin);
					return true;
				}
			});

			bubbleCol.addView(bubble);

			TextView tvTime = new TextView(this);
			tvTime.setText((isTestMsg ? "Tes • " : (isEdited ? "diedit • " : "")) + formatClock(ts));
			tvTime.setTextColor(Color.parseColor("#94A3B8"));
			tvTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
			styleText(tvTime);
			LinearLayout.LayoutParams timeLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			timeLp.gravity = isMine ? Gravity.END : Gravity.START;
			timeLp.topMargin = (int) (3 * d);
			if (isMine) {
				timeLp.rightMargin = (int) (6 * d);
			} else {
				timeLp.leftMargin = (int) (6 * d);
			}
			tvTime.setLayoutParams(timeLp);
			bubbleCol.addView(tvTime);

			if (!isMine && avatarDecor != null) {
				row.addView(avatarDecor);
			}
			row.addView(bubbleCol);

			itemOuterFrame.addView(row);

			if (!msgId.isEmpty()) {
				messageRowMap.put(msgId, itemOuterFrame);
				messagePosMap.put(msgId, chatRowViews.size());
			}
			chatRowViews.add(itemOuterFrame);
		}

		final boolean byExactY = restoreExactScrollY;
		final int prevPos = scrollPrevPos;
		final int prevOffset = scrollPrevOffset;
		restoreExactScrollY = false;
		chatAdapter.notifyDataSetChanged();

		if (!initialBottomScrollDone && !byExactY) {
			chatRecyclerView.setAlpha(0f);
			if (loadingPlaceholderOverlay != null && loadingPlaceholderOverlay.getVisibility() != View.VISIBLE) {
				loadingPlaceholderOverlay.setVisibility(View.VISIBLE);
			}
			jumpScrollToBottomInstant();
			chatRecyclerView.post(new Runnable() {
				@Override
				public void run() {
					if (isFinishing() || isDestroyed()) return;
					jumpScrollToBottomInstant();
					revealChatAtBottom();
				}
			});
		} else {
			if (byExactY && prevPos >= 0 && prevPos < chatRowViews.size() && chatLayoutManager != null) {
				chatLayoutManager.scrollToPositionWithOffset(prevPos, prevOffset);
			} else {
				jumpScrollToBottomInstant();
			}
			revealChatAtBottom();
		}
	}

	private void revealChatAtBottom() {
		isChatLoading = false;
		stopChatShimmer();
		if (loadingPlaceholderOverlay != null) {
			loadingPlaceholderOverlay.setVisibility(View.GONE);
		}
		if (chatRecyclerView != null) {
			chatRecyclerView.setAlpha(1f);
		}
		initialBottomScrollDone = true;
	}

	private void jumpScrollToBottomInstant() {
		if (chatRecyclerView == null || chatLayoutManager == null || chatRowViews.isEmpty()) return;
		chatLayoutManager.scrollToPositionWithOffset(chatRowViews.size() - 1, 0);
	}

	private static class ChatRowAdapter extends androidx.recyclerview.widget.RecyclerView.Adapter<ChatRowAdapter.RowVH> {
		private final ArrayList<View> rows;

		ChatRowAdapter(ArrayList<View> rows) {
			this.rows = rows;
		}

		@Override
		public int getItemViewType(int position) {
			return position;
		}

		@NonNull
		@Override
		public RowVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
			FrameLayout holder = new FrameLayout(parent.getContext());
			holder.setLayoutParams(new androidx.recyclerview.widget.RecyclerView.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			));
			holder.setClipChildren(false);
			holder.setClipToPadding(false);
			return new RowVH(holder);
		}

		@Override
		public void onBindViewHolder(@NonNull RowVH holder, int position) {
			FrameLayout container = (FrameLayout) holder.itemView;
			container.removeAllViews();
			if (position >= 0 && position < rows.size()) {
				View child = rows.get(position);
				if (child.getParent() instanceof ViewGroup) {
					((ViewGroup) child.getParent()).removeView(child);
				}
				container.addView(child);
			}
		}

		@Override
		public int getItemCount() {
			return rows.size();
		}

		static class RowVH extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
			RowVH(@NonNull View itemView) {
				super(itemView);
			}
		}
	}

	private View buildDateDivider(String label, float d) {
		FrameLayout wrap = new FrameLayout(this);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.topMargin = (int) (6 * d);
		lp.bottomMargin = (int) (10 * d);
		wrap.setLayoutParams(lp);

		TextView badge = new TextView(this);
		badge.setText(label);
		badge.setTextColor(Color.parseColor("#E2E8F0"));
		badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
		styleText(badge);
		badge.setPadding((int) (14 * d), (int) (4 * d), (int) (14 * d), (int) (4 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#181E2B"));
		bg.setCornerRadius(100f);
		badge.setBackground(bg);

		FrameLayout.LayoutParams bLp = new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
		);
		wrap.addView(badge, bLp);
		return wrap;
	}

	private SpannableString formatMentionsSpannable(String raw) {
		SpannableString ss = new SpannableString(raw);
		int idx = 0;
		while (idx < raw.length()) {
			int at = raw.indexOf('@', idx);
			if (at < 0) break;
			int end = at + 1;
			while (end < raw.length() && !Character.isWhitespace(raw.charAt(end))) {
				end++;
			}
			if (end > at + 1) {
				ss.setSpan(new ForegroundColorSpan(Color.parseColor("#38BDF8")), at, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
				ss.setSpan(new StyleSpan(Typeface.NORMAL), at, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
			}
			idx = end;
		}
		return ss;
	}

	private void clearReplyTarget() {
		replyToId = "";
		replyToUserKey = "";
		replyToAuthor = "";
		replyToSnippet = "";
		if (replyBanner != null) replyBanner.setVisibility(View.GONE);
	}

	private void dispatchChatNotifications(
		String text,
		String stickerUrl,
		String senderAuthor,
		String senderUsername,
		String senderEmail,
		long senderExp,
		boolean senderIsAdmin,
		long timestamp
	) {
		FirebaseDatabase db = FirebaseDatabase.getInstance(FIREBASE_DB_URL);
		String snippet = !text.isEmpty() ? text : (!stickerUrl.isEmpty() ? "[Stiker/GIF]" : "Pesan");
		String myNotifKey = resolveNotifUserKey(currentUser != null ? currentUser.getUid() : "", senderEmail);
		Set<String> notifiedKeys = new HashSet<>();

		if (!replyToId.isEmpty() && !replyToUserKey.isEmpty()) {
			String normTarget = replyToUserKey.trim().toLowerCase(Locale.US);
			if (!normTarget.equals(myNotifKey) && notifiedKeys.add(normTarget)) {
				pushNotificationToUser(
					db, replyToUserKey.trim(), "reply",
					senderAuthor, senderUsername, senderEmail, senderExp, senderIsAdmin,
					snippet, timestamp
				);
			}
		}

		if (!text.isEmpty()) {
			String lowerText = text.toLowerCase(Locale.US);
			for (HashMap<String, Object> prof : allUsersList) {
				if (prof == null) continue;
				String uId = prof.get("_userId") != null ? prof.get("_userId").toString() : "";
				String uEmail = prof.get("email") != null ? prof.get("email").toString().trim().toLowerCase(Locale.US) : "";
				String targetKey = resolveNotifUserKey(uId, uEmail);
				if (targetKey.isEmpty() || targetKey.equalsIgnoreCase(myNotifKey)) continue;

				String uname = prof.get("username") != null ? prof.get("username").toString().trim().replaceFirst("^@", "").toLowerCase(Locale.US) : "";
				String dname = prof.get("name") != null ? prof.get("name").toString().trim().toLowerCase(Locale.US) : "";

				boolean tagged = (!uname.isEmpty() && lowerText.contains("@" + uname))
					|| (!dname.isEmpty() && lowerText.contains("@" + dname));

				if (tagged && notifiedKeys.add(targetKey.toLowerCase(Locale.US))) {
					pushNotificationToUser(
						db, targetKey, "mention",
						senderAuthor, senderUsername, senderEmail, senderExp, senderIsAdmin,
						text, timestamp
					);
				}
			}
		}
	}

	private void pushNotificationToUser(
		FirebaseDatabase db,
		String targetUserKey,
		String type,
		String actorName,
		String actorUsername,
		String actorEmail,
		long actorExp,
		boolean actorIsAdmin,
		String snippet,
		long timestamp
	) {
		if (targetUserKey == null || targetUserKey.trim().isEmpty()) return;
		Map<String, Object> notifPayload = new HashMap<>();
		notifPayload.put("type", type);
		notifPayload.put("actorName", actorName);
		notifPayload.put("actorUsername", actorUsername);
		notifPayload.put("actorEmail", actorEmail);
		notifPayload.put("actorExp", actorExp);
		notifPayload.put("actorIsAdmin", actorIsAdmin);
		notifPayload.put("snippet", snippet);
		notifPayload.put("timestamp", timestamp);
		notifPayload.put("read", false);

		String notifId = db.getReference("notifications").child(targetUserKey).push().getKey();
		if (notifId != null) {
			db.getReference("notifications").child(targetUserKey).child(notifId).setValue(notifPayload);
		}
	}

	private void sendMessage() {
		if (currentUser == null || chatInput == null) return;
		String text = chatInput.getText().toString().trim();

		if (!editingMessageId.isEmpty()) {
			if (text.isEmpty()) {
				DongflixToast.show(this, "Pesan tidak boleh kosong");
				return;
			}
			final String targetId = editingMessageId;
			Map<String, Object> updates = new HashMap<>();
			updates.put("text", text);
			updates.put("edited", true);
			liveChatRef.child(targetId).updateChildren(updates).addOnCompleteListener(new OnCompleteListener<Void>() {
				@Override
				public void onComplete(@NonNull Task<Void> task) {
					if (task.isSuccessful()) {
						chatInput.setText("");
						cancelEditMode();
					} else {
						DongflixToast.show(ChatActivity.this, "Gagal menyimpan perubahan pesan");
					}
				}
			});
			return;
		}

		if (text.isEmpty() && selectedStickerUrl.isEmpty() && pendingImageUrl.isEmpty() && pendingDonghuaSlug.isEmpty()) return;

		StringBuilder composed = new StringBuilder();
		if (!pendingImageUrl.isEmpty()) {
			composed.append("[").append(pendingImageUrl).append("]");
		}
		if (!pendingDonghuaSlug.isEmpty()) {
			if (composed.length() > 0) composed.append("\n");
			composed.append("[").append(pendingDonghuaSlug).append("]");
		}
		if (!text.isEmpty()) {
			if (composed.length() > 0) composed.append(" ");
			composed.append(text);
		}
		final String finalWireText = composed.toString().trim();

		String email = currentUser.getEmail() != null ? currentUser.getEmail().trim().toLowerCase(Locale.US) : "";
		HashMap<String, Object> prof = findUserProfile(currentUser.getUid(), email);

		final String author = (prof != null && prof.get("name") != null && !prof.get("name").toString().trim().isEmpty())
			? prof.get("name").toString().trim()
			: (email.contains("@") ? email.split("@")[0] : "User");

		final String username = (prof != null && prof.get("username") != null)
			? prof.get("username").toString()
			: (email.contains("@") ? email.split("@")[0] : "");

		String photo = prof != null && prof.get("photoURL") != null
			? normalizeAvatarSource(prof.get("photoURL").toString())
			: "";
		// Never copy base64 images into live_chat messages to prevent RTDB bandwidth spikes.
		if (photo.startsWith("data:image")) photo = "";

		String frame = prof != null && prof.get("avatarFrame") != null
			? prof.get("avatarFrame").toString().trim()
			: "";

		final long exp = prof != null && prof.get("exp") != null ? parseLongVal(prof.get("exp")) : 0L;
		final boolean isAdm = isUserAdmin(prof, email);
		final long nowTs = System.currentTimeMillis();
		final String sentText = finalWireText;
		final String sentSticker = selectedStickerUrl;

		if (isTestModeActive && isAdm) {
			boolean asMe = testSendAsMe;
			HashMap<String, Object> testPayload = new HashMap<>();
			testPayload.put("_id", "test_" + nowTs);
			testPayload.put("isTestMessage", true);
			testPayload.put("isMineTest", asMe);
			testPayload.put("uid", asMe ? currentUser.getUid() : "test_user_sim");
			testPayload.put("email", asMe ? email : "tesuser@dongflix.local");
			testPayload.put("author", asMe ? author : "User Tes");
			testPayload.put("username", asMe ? username : "usertes");
			testPayload.put("photoURL", asMe ? photo : "");
			testPayload.put("avatarFrame", asMe ? frame : "");
			testPayload.put("exp", asMe ? exp : 1200L);
			testPayload.put("text", sentText);
			testPayload.put("stickerUrl", sentSticker);
			testPayload.put("timestamp", nowTs);
			testPayload.put("isAdmin", asMe);
			if (!replyToId.isEmpty()) {
				HashMap<String, Object> repMap = new HashMap<>();
				repMap.put("id", replyToId);
				repMap.put("userKey", replyToUserKey);
				repMap.put("author", replyToAuthor);
				repMap.put("snippet", replyToSnippet);
				testPayload.put("replyTo", repMap);
			}
			localTestMessages.add(testPayload);
			saveLocalTestMessages();
			chatInput.setText("");
			selectedStickerUrl = "";
			pendingImageUrl = "";
			pendingDonghuaSlug = "";
			pendingDonghuaTitle = "";
			pendingDonghuaCover = "";
			refreshAttachmentPreviewStrip();
			if (stickerPreviewBox != null) stickerPreviewBox.setVisibility(View.GONE);
			clearReplyTarget();
			updateSendButtonVisibility();
			renderMessagesWithLocalTest();
			return;
		}

		HashMap<String, Object> payload = new HashMap<>();
		payload.put("uid", currentUser.getUid());
		payload.put("email", email);
		payload.put("author", author);
		payload.put("username", username);
		payload.put("photoURL", photo);
		payload.put("avatarFrame", frame);
		payload.put("exp", exp);
		payload.put("text", sentText);
		payload.put("stickerUrl", sentSticker);
		payload.put("timestamp", nowTs);
		payload.put("isAdmin", isAdm);

		if (!replyToId.isEmpty()) {
			HashMap<String, Object> repMap = new HashMap<>();
			repMap.put("id", replyToId);
			repMap.put("userKey", replyToUserKey);
			repMap.put("author", replyToAuthor);
			repMap.put("snippet", replyToSnippet);
			payload.put("replyTo", repMap);
		}

		String key = String.valueOf(nowTs);
		liveChatRef.child(key).setValue(payload).addOnCompleteListener(new OnCompleteListener<Void>() {
			@Override
			public void onComplete(@NonNull Task<Void> task) {
				if (task.isSuccessful()) {
					dispatchChatNotifications(sentText, sentSticker, author, username, email, exp, isAdm, nowTs);
					addExpToCurrentUser(500L + new java.util.Random().nextInt(100));
					chatInput.setText("");
					selectedStickerUrl = "";
					pendingImageUrl = "";
					pendingDonghuaSlug = "";
					pendingDonghuaTitle = "";
					pendingDonghuaCover = "";
					refreshAttachmentPreviewStrip();
					if (stickerPreviewBox != null) stickerPreviewBox.setVisibility(View.GONE);
					clearReplyTarget();
					updateSendButtonVisibility();
				} else {
					DongflixToast.show(ChatActivity.this, "Gagal mengirim pesan");
				}
			}
		});
	}

	private boolean isUserAdmin(HashMap<String, Object> prof, String email) {
		if (prof != null && prof.get("status") != null) {
			String st = prof.get("status").toString().trim();
			if (!st.isEmpty()) return "admin".equalsIgnoreCase(st);
		}
		return email != null && !email.trim().isEmpty() && ADMIN_EMAIL.equalsIgnoreCase(email.trim());
	}

	private void loadTestModePrefs() {
		android.content.SharedPreferences sp = getSharedPreferences(PREFS_CHAT_TEST, MODE_PRIVATE);
		isTestModeActive = sp.getBoolean(KEY_TEST_MODE_ACTIVE, false);
		testSendAsMe = sp.getBoolean(KEY_TEST_SEND_AS_ME, true);
		String raw = sp.getString(KEY_TEST_MESSAGES, "");
		localTestMessages.clear();
		if (raw != null && !raw.isEmpty()) {
			try {
				ArrayList<HashMap<String, Object>> parsed = new Gson().fromJson(
					raw, new TypeToken<ArrayList<HashMap<String, Object>>>(){}.getType()
				);
				if (parsed != null) localTestMessages.addAll(parsed);
			} catch (Throwable ignored) {}
		}
	}

	private void saveLocalTestMessages() {
		try {
			getSharedPreferences(PREFS_CHAT_TEST, MODE_PRIVATE)
				.edit()
				.putBoolean(KEY_TEST_MODE_ACTIVE, isTestModeActive)
				.putBoolean(KEY_TEST_SEND_AS_ME, testSendAsMe)
				.putString(KEY_TEST_MESSAGES, new Gson().toJson(localTestMessages))
				.apply();
		} catch (Throwable ignored) {}
	}

	private LinearLayout buildTestModeBanner(float d) {
		LinearLayout bar = new LinearLayout(this);
		bar.setOrientation(LinearLayout.HORIZONTAL);
		bar.setGravity(Gravity.CENTER_VERTICAL);
		bar.setBackground(createSolidSurface(14 * d, Color.parseColor("#E61E293B"), Color.parseColor("#4438BDF8")));
		bar.setPadding((int) (12 * d), (int) (7 * d), (int) (10 * d), (int) (7 * d));
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.bottomMargin = (int) (6 * d);
		bar.setLayoutParams(lp);

		tvTestModeBannerLabel = new TextView(this);
		tvTestModeBannerLabel.setTextColor(Color.parseColor("#38BDF8"));
		tvTestModeBannerLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvTestModeBannerLabel.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		styleText(tvTestModeBannerLabel);

		TextView btnSwitch = new TextView(this);
		btnSwitch.setText("Ganti");
		btnSwitch.setTextColor(Color.WHITE);
		btnSwitch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		btnSwitch.setPadding((int) (10 * d), (int) (4 * d), (int) (10 * d), (int) (4 * d));
		btnSwitch.setBackground(createSolidSurface(50f, Color.parseColor("#2563EB"), Color.TRANSPARENT));
		styleText(btnSwitch);
		btnSwitch.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				testSendAsMe = !testSendAsMe;
				saveLocalTestMessages();
				refreshTestModeBanner();
			}
		});

		TextView btnClose = new TextView(this);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.parseColor("#94A3B8"));
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		btnClose.setPadding((int) (10 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
		styleText(btnClose);
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				isTestModeActive = false;
				saveLocalTestMessages();
				refreshTestModeBanner();
				renderMessagesWithLocalTest();
			}
		});

		bar.addView(tvTestModeBannerLabel);
		bar.addView(btnSwitch);
		bar.addView(btnClose);
		return bar;
	}

	private void refreshTestModeBanner() {
		if (testModeBanner == null) return;
		testModeBanner.setVisibility(isTestModeActive ? View.VISIBLE : View.GONE);
		if (tvTestModeBannerLabel != null) {
			tvTestModeBannerLabel.setText("Mode Tes (Lokal) • Kirim sebagai: " + (testSendAsMe ? "Me (Admin)" : "User"));
		}
	}

	private void renderMessagesWithLocalTest() {
		if (isTestModeActive && !localTestMessages.isEmpty()) {
			List<HashMap<String, Object>> combined = new ArrayList<>(latestMessages);
			combined.addAll(localTestMessages);
			Collections.sort(combined, new Comparator<HashMap<String, Object>>() {
				@Override
				public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
					return Long.compare(parseLongVal(a.get("timestamp")), parseLongVal(b.get("timestamp")));
				}
			});
			renderMessages(combined);
		} else {
			renderMessages(latestMessages);
		}
	}

	private void showAdminProfileOrTestModeSheet(final String userKey, final String name, final String photo, final String status) {
		final BottomSheetDialog sheet = new BottomSheetDialog(this);
		float d = getResources().getDisplayMetrics().density;
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(Color.parseColor("#0E1118"));
		root.setPadding((int) (18 * d), (int) (18 * d), (int) (18 * d), (int) (24 * d));

		TextView title = new TextView(this);
		title.setText("Menu Admin");
		title.setTextColor(Color.WHITE);
		title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		title.setPadding(0, 0, 0, (int) (12 * d));
		styleText(title);
		root.addView(title);

		TextView btnProfile = buildAdminSheetBtn("Lihat Profil Saya", Color.WHITE, Color.parseColor("#161B26"), d);
		btnProfile.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				sheet.dismiss();
				ProfileActivity.open(ChatActivity.this, userKey, name, photo, status);
			}
		});
		root.addView(btnProfile);

		TextView btnToggleTest = buildAdminSheetBtn(
			isTestModeActive ? "Matikan Mode Tes (Lokal)" : "Aktifkan Mode Tes (Lokal)",
			isTestModeActive ? Color.parseColor("#F87171") : Color.parseColor("#38BDF8"),
			Color.parseColor("#161B26"),
			d
		);
		btnToggleTest.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				isTestModeActive = !isTestModeActive;
				saveLocalTestMessages();
				refreshTestModeBanner();
				renderMessagesWithLocalTest();
				sheet.dismiss();
				DongflixToast.show(ChatActivity.this, isTestModeActive ? "Mode Tes aktif (simpan lokal)" : "Mode Tes dimatikan");
			}
		});
		root.addView(btnToggleTest);

		TextView btnRole = buildAdminSheetBtn(
			"Mode Tes Kirim Sebagai: " + (testSendAsMe ? "Me (Admin) → Ganti ke User" : "User → Ganti ke Me"),
			Color.WHITE,
			Color.parseColor("#161B26"),
			d
		);
		btnRole.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				isTestModeActive = true;
				testSendAsMe = !testSendAsMe;
				saveLocalTestMessages();
				refreshTestModeBanner();
				renderMessagesWithLocalTest();
				sheet.dismiss();
				DongflixToast.show(ChatActivity.this, "Kirim sebagai: " + (testSendAsMe ? "Me (Admin)" : "User"));
			}
		});
		root.addView(btnRole);

		if (!localTestMessages.isEmpty()) {
			TextView btnClearTest = buildAdminSheetBtn("Hapus Semua Pesan Tes Lokal", Color.parseColor("#EF4444"), Color.parseColor("#241418"), d);
			btnClearTest.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					localTestMessages.clear();
					saveLocalTestMessages();
					renderMessagesWithLocalTest();
					sheet.dismiss();
					DongflixToast.show(ChatActivity.this, "Pesan tes lokal dihapus");
				}
			});
			root.addView(btnClearTest);
		}

		sheet.setContentView(root);
		sheet.show();
	}

	private TextView buildAdminSheetBtn(String label, int textColor, int bgColor, float d) {
		TextView tv = new TextView(this);
		tv.setText(label);
		tv.setTextColor(textColor);
		tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		tv.setPadding((int) (14 * d), (int) (13 * d), (int) (14 * d), (int) (13 * d));
		tv.setBackground(createSolidSurface(14 * d, bgColor, Color.parseColor("#1F2937")));
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		lp.bottomMargin = (int) (8 * d);
		tv.setLayoutParams(lp);
		styleText(tv);
		return tv;
	}

	private void loadCatalogForChat() {
		String cached = DongflixPlayerManager.getInstance().cachedAllCatalogJson;
		if (cached != null && !cached.isEmpty()) {
			parseCatalogForChat(cached);
			return;
		}
		RequestNetwork rn = new RequestNetwork(this);
		rn.startRequestNetwork("GET", CATALOG_URL, "chat_cat", new RequestNetwork.RequestListener() {
			@Override
			public void onResponse(String tag, String response, HashMap<String, Object> responseHeaders) {
				if (isFinishing() || isDestroyed()) return;
				if (response != null && !response.isEmpty()) {
					DongflixPlayerManager.getInstance().cachedAllCatalogJson = response;
					parseCatalogForChat(response);
				}
			}

			@Override
			public void onErrorResponse(String tag, String message) {}
		});
	}

	private void parseCatalogForChat(String json) {
		try {
			ArrayList<HashMap<String, Object>> parsed = new Gson().fromJson(
				json, new TypeToken<ArrayList<HashMap<String, Object>>>(){}.getType()
			);
			if (parsed == null) return;
			catalogDonghuaList.clear();
			catalogBySlug.clear();
			for (HashMap<String, Object> item : parsed) {
				if (item == null) continue;
				String slug = item.get("slug") != null ? item.get("slug").toString().trim() : "";
				if (!slug.isEmpty()) {
					catalogDonghuaList.add(item);
					catalogBySlug.put(slug.toLowerCase(Locale.US), item);
				}
			}
			if (!latestMessages.isEmpty()) {
				renderMessagesWithLocalTest();
			}
		} catch (Throwable ignored) {}
	}

	private boolean isBracketImageUrl(String inner) {
		if (inner == null) return false;
		String low = inner.trim().toLowerCase(Locale.US);
		if (!low.startsWith("https://") && !low.startsWith("http://")) return false;
		return low.contains("res.cloudinary.com")
			|| low.endsWith(".jpg") || low.endsWith(".jpeg") || low.endsWith(".png")
			|| low.endsWith(".gif") || low.endsWith(".webp")
			|| low.contains("/image/upload/");
	}

	private LinearLayout buildChatDonghuaCard(HashMap<String, Object> item, final String slug, float d) {
		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.HORIZONTAL);
		card.setGravity(Gravity.CENTER_VERTICAL);
		card.setBackground(createSolidSurface(12 * d, Color.parseColor("#141B2D"), Color.parseColor("#2E3B52")));
		card.setPadding((int) (8 * d), (int) (8 * d), (int) (10 * d), (int) (8 * d));
		LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
			(int) (220 * d), ViewGroup.LayoutParams.WRAP_CONTENT
		);
		cLp.bottomMargin = (int) (6 * d);
		card.setLayoutParams(cLp);

		ImageView coverIv = new ImageView(this);
		LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams((int) (42 * d), (int) (56 * d));
		ivLp.rightMargin = (int) (10 * d);
		coverIv.setLayoutParams(ivLp);
		coverIv.setScaleType(ImageView.ScaleType.CENTER_CROP);
		coverIv.setOutlineProvider(new ViewOutlineProvider() {
			@Override
			public void getOutline(View view, Outline outline) {
				outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), 8 * d);
			}
		});
		coverIv.setClipToOutline(true);
		String cover = item.get("cover") != null ? item.get("cover").toString().trim() : "";
		if (cover.contains("i.ibb.co.com")) cover = cover.replace("i.ibb.co.com", "i.ibb.co");
		if (!cover.isEmpty()) {
			Glide.with(getApplicationContext()).load(Uri.parse(cover)).centerCrop().into(coverIv);
		}
		card.addView(coverIv);

		LinearLayout col = new LinearLayout(this);
		col.setOrientation(LinearLayout.VERTICAL);
		col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvTitle = new TextView(this);
		tvTitle.setText(item.get("title") != null ? item.get("title").toString().trim() : slug);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvTitle.setMaxLines(2);
		tvTitle.setEllipsize(TextUtils.TruncateAt.END);
		styleText(tvTitle);
		col.addView(tvTitle);

		String ep = item.get("episode") != null ? item.get("episode").toString().trim() : "";
		String st = item.get("status") != null ? item.get("status").toString().trim() : "";
		String sub = ep + (!ep.isEmpty() && !st.isEmpty() ? " • " : "") + st;
		if (!sub.isEmpty()) {
			TextView tvSub = new TextView(this);
			tvSub.setText(sub);
			tvSub.setTextColor(Color.parseColor("#38BDF8"));
			tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
			tvSub.setMaxLines(1);
			styleText(tvSub);
			col.addView(tvSub);
		}
		card.addView(col);

		card.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				StreamExtractorHelper.prefetchForSlug(slug);
				Intent di = new Intent(ChatActivity.this, DetailActivity.class);
				di.putExtra("slug", slug);
				startActivity(di);
				overridePendingTransition(R.anim.slide_up_enter, R.anim.no_anim);
			}
		});
		return card;
	}

	private void showFullImagePreviewDialog(String imgUrl) {
		final Dialog dlg = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
		FrameLayout root = new FrameLayout(this);
		root.setBackgroundColor(Color.BLACK);
		ImageView iv = new ImageView(this);
		iv.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
		Glide.with(getApplicationContext()).load(Uri.parse(imgUrl)).into(iv);
		root.addView(iv);
		root.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				dlg.dismiss();
			}
		});
		dlg.setContentView(root);
		dlg.show();
	}

	private void openChatImagePicker() {
		if (isUploadingChatImage) {
			DongflixToast.show(this, "Sedang mengunggah gambar...");
			return;
		}
		try {
			Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
			intent.setType("image/*");
			intent.addCategory(Intent.CATEGORY_OPENABLE);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
				intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/jpeg", "image/png", "image/webp", "image/gif"});
			}
			startActivityForResult(Intent.createChooser(intent, "Pilih Gambar"), REQ_PICK_CHAT_IMAGE);
		} catch (Exception e) {
			DongflixToast.show(this, "Tidak dapat membuka galeri");
		}
	}

	@Override
	public void onBackPressed() {
		if (sharedStickerPanel != null && sharedStickerPanel.isOpen()) {
			sharedStickerPanel.hide();
			if (stickerToggleIcon != null) stickerToggleIcon.setImageResource(R.drawable.ic_sticker);
			ViewCompat.requestApplyInsets(chatRoot);
			return;
		}
		super.onBackPressed();
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (DongflixStickerPanelHelper.handlePendingActivityResult(this, requestCode, resultCode, data)) {
			return;
		}
		if (requestCode == REQ_PICK_CHAT_IMAGE && resultCode == RESULT_OK && data != null && data.getData() != null) {
			uploadChatImageToCloudinary(data.getData());
		}
	}

	private LinearLayout buildAttachmentPreviewStrip(float d) {
		LinearLayout strip = new LinearLayout(this);
		strip.setOrientation(LinearLayout.HORIZONTAL);
		strip.setGravity(Gravity.CENTER_VERTICAL);
		strip.setPadding((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (6 * d));
		strip.setVisibility(View.GONE);

		imageAttachPreviewBox = new FrameLayout(this);
		int imgBoxSz = (int) (62 * d);
		LinearLayout.LayoutParams ibLp = new LinearLayout.LayoutParams(imgBoxSz, imgBoxSz);
		ibLp.rightMargin = (int) (8 * d);
		imageAttachPreviewBox.setLayoutParams(ibLp);
		imageAttachPreviewBox.setBackground(createSolidSurface(12 * d, Color.parseColor("#181E2B"), Color.parseColor("#2AFFFFFF")));
		imageAttachPreviewBox.setVisibility(View.GONE);

		ivImageAttachPreview = new ImageView(this);
		ivImageAttachPreview.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		ivImageAttachPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
		imageAttachPreviewBox.addView(ivImageAttachPreview);

		TextView btnRmImg = new TextView(this);
		btnRmImg.setText("×");
		btnRmImg.setTextColor(Color.WHITE);
		btnRmImg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
		btnRmImg.setGravity(Gravity.CENTER);
		GradientDrawable rmBg1 = new GradientDrawable();
		rmBg1.setShape(GradientDrawable.OVAL);
		rmBg1.setColor(Color.parseColor("#CC000000"));
		btnRmImg.setBackground(rmBg1);
		FrameLayout.LayoutParams r1Lp = new FrameLayout.LayoutParams((int) (20 * d), (int) (20 * d), Gravity.TOP | Gravity.END);
		r1Lp.setMargins(0, (int) (3 * d), (int) (3 * d), 0);
		btnRmImg.setLayoutParams(r1Lp);
		btnRmImg.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				pendingImageUrl = "";
				refreshAttachmentPreviewStrip();
				updateSendButtonVisibility();
			}
		});
		imageAttachPreviewBox.addView(btnRmImg);
		strip.addView(imageAttachPreviewBox);

		donghuaAttachPreviewBox = new FrameLayout(this);
		LinearLayout.LayoutParams dbLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		donghuaAttachPreviewBox.setLayoutParams(dbLp);
		donghuaAttachPreviewBox.setBackground(createSolidSurface(12 * d, Color.parseColor("#162338"), Color.parseColor("#4438BDF8")));
		donghuaAttachPreviewBox.setPadding((int) (8 * d), (int) (6 * d), (int) (8 * d), (int) (6 * d));
		donghuaAttachPreviewBox.setVisibility(View.GONE);

		LinearLayout dRow = new LinearLayout(this);
		dRow.setOrientation(LinearLayout.HORIZONTAL);
		dRow.setGravity(Gravity.CENTER_VERTICAL);

		ivDonghuaAttachCover = new ImageView(this);
		LinearLayout.LayoutParams dcLp = new LinearLayout.LayoutParams((int) (30 * d), (int) (40 * d));
		dcLp.rightMargin = (int) (8 * d);
		ivDonghuaAttachCover.setLayoutParams(dcLp);
		ivDonghuaAttachCover.setScaleType(ImageView.ScaleType.CENTER_CROP);
		dRow.addView(ivDonghuaAttachCover);

		tvDonghuaAttachTitle = new TextView(this);
		tvDonghuaAttachTitle.setTextColor(Color.WHITE);
		tvDonghuaAttachTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvDonghuaAttachTitle.setMaxLines(1);
		tvDonghuaAttachTitle.setEllipsize(TextUtils.TruncateAt.END);
		tvDonghuaAttachTitle.setMaxWidth((int) (180 * d));
		styleText(tvDonghuaAttachTitle);
		dRow.addView(tvDonghuaAttachTitle);

		TextView btnRmDong = new TextView(this);
		btnRmDong.setText("×");
		btnRmDong.setTextColor(Color.parseColor("#94A3B8"));
		btnRmDong.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		btnRmDong.setPadding((int) (8 * d), 0, (int) (2 * d), 0);
		btnRmDong.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				pendingDonghuaSlug = "";
				pendingDonghuaTitle = "";
				pendingDonghuaCover = "";
				refreshAttachmentPreviewStrip();
				updateSendButtonVisibility();
			}
		});
		dRow.addView(btnRmDong);
		donghuaAttachPreviewBox.addView(dRow);
		strip.addView(donghuaAttachPreviewBox);
		return strip;
	}

	private void refreshAttachmentPreviewStrip() {
		if (attachmentPreviewStrip == null) return;
		boolean hasImg = !pendingImageUrl.isEmpty();
		boolean hasDong = !pendingDonghuaSlug.isEmpty();
		if (!hasImg && !hasDong) {
			attachmentPreviewStrip.setVisibility(View.GONE);
			return;
		}
		attachmentPreviewStrip.setVisibility(View.VISIBLE);
		if (imageAttachPreviewBox != null) {
			imageAttachPreviewBox.setVisibility(hasImg ? View.VISIBLE : View.GONE);
			if (hasImg && ivImageAttachPreview != null && !isFinishing() && !isDestroyed()) {
				Glide.with(this).load(Uri.parse(pendingImageUrl)).centerCrop().into(ivImageAttachPreview);
			}
		}
		if (donghuaAttachPreviewBox != null) {
			donghuaAttachPreviewBox.setVisibility(hasDong ? View.VISIBLE : View.GONE);
			if (hasDong) {
				if (tvDonghuaAttachTitle != null) {
					tvDonghuaAttachTitle.setText(pendingDonghuaTitle.isEmpty() ? pendingDonghuaSlug : pendingDonghuaTitle);
				}
				if (ivDonghuaAttachCover != null && !isFinishing() && !isDestroyed()) {
					if (!pendingDonghuaCover.isEmpty()) {
						Glide.with(this).load(Uri.parse(pendingDonghuaCover)).placeholder(R.drawable.default_image).centerCrop().into(ivDonghuaAttachCover);
					} else {
						ivDonghuaAttachCover.setImageResource(R.drawable.default_image);
					}
				}
			}
		}
	}

	private void uploadChatImageToCloudinary(final Uri uri) {
		isUploadingChatImage = true;
		DongflixToast.show(this, "Mengunggah gambar...");
		new Thread(new Runnable() {
			@Override
			public void run() {
				HttpURLConnection conn = null;
				try {
					String mime = getContentResolver().getType(uri);
					boolean isGif = mime != null && "image/gif".equalsIgnoreCase(mime.trim());
					byte[] uploadBytes;
					String fileName = isGif ? "chat.gif" : "chat.jpg";
					String sendMime = isGif ? "image/gif" : "image/jpeg";

					InputStream in = getContentResolver().openInputStream(uri);
					if (in == null) throw new Exception("Gagal membaca gambar");
					ByteArrayOutputStream rawOut = new ByteArrayOutputStream();
					byte[] buf = new byte[8192];
					int n;
					while ((n = in.read(buf)) != -1) {
						rawOut.write(buf, 0, n);
					}
					in.close();
					byte[] rawBytes = rawOut.toByteArray();

					if (isGif || (rawBytes.length >= 6 && new String(rawBytes, 0, 6).startsWith("GIF8"))) {
						uploadBytes = rawBytes;
						fileName = "chat.gif";
						sendMime = "image/gif";
					} else {
						Bitmap bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.length);
						if (bmp == null) throw new Exception("Format gambar tidak didukung");
						int maxDim = 1280;
						int w = bmp.getWidth();
						int h = bmp.getHeight();
						if (w > maxDim || h > maxDim) {
							float sc = Math.min((float) maxDim / w, (float) maxDim / h);
							bmp = Bitmap.createScaledBitmap(bmp, Math.max(1, Math.round(w * sc)), Math.max(1, Math.round(h * sc)), true);
						}
						ByteArrayOutputStream jpgOut = new ByteArrayOutputStream();
						bmp.compress(Bitmap.CompressFormat.JPEG, 85, jpgOut);
						uploadBytes = jpgOut.toByteArray();
					}

					String boundary = "----DongflixChatUpload" + System.currentTimeMillis();
					String lineEnd = "\r\n";
					String twoHyphens = "--";
					conn = (HttpURLConnection) new URL(CLOUDINARY_UPLOAD_URL).openConnection();
					conn.setDoInput(true);
					conn.setDoOutput(true);
					conn.setUseCaches(false);
					conn.setRequestMethod("POST");
					conn.setConnectTimeout(15000);
					conn.setReadTimeout(25000);
					conn.setRequestProperty("Content-Type", "multipart/form-data;boundary=" + boundary);

					DataOutputStream dos = new DataOutputStream(conn.getOutputStream());
					dos.writeBytes(twoHyphens + boundary + lineEnd);
					dos.writeBytes("Content-Disposition: form-data; name=\"upload_preset\"" + lineEnd + lineEnd);
					dos.writeBytes(CLOUDINARY_UPLOAD_PRESET + lineEnd);
					dos.writeBytes(twoHyphens + boundary + lineEnd);
					dos.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"" + lineEnd);
					dos.writeBytes("Content-Type: " + sendMime + lineEnd + lineEnd);
					dos.write(uploadBytes);
					dos.writeBytes(lineEnd);
					dos.writeBytes(twoHyphens + boundary + twoHyphens + lineEnd);
					dos.flush();
					dos.close();

					int status = conn.getResponseCode();
					InputStream respStream = (status >= 200 && status < 300) ? conn.getInputStream() : conn.getErrorStream();
					BufferedReader br = new BufferedReader(new InputStreamReader(respStream));
					StringBuilder sb = new StringBuilder();
					String line;
					while ((line = br.readLine()) != null) sb.append(line);
					br.close();

					if (status < 200 || status >= 300) throw new Exception("HTTP " + status);
					org.json.JSONObject obj = new org.json.JSONObject(sb.toString());
					String secureUrl = obj.optString("secure_url", obj.optString("url", "")).trim();
					if (secureUrl.isEmpty()) throw new Exception("URL gambar kosong");
					if (secureUrl.startsWith("http://")) secureUrl = secureUrl.replace("http://", "https://");

					final String uploadedUrl = secureUrl;
					runOnUiThread(new Runnable() {
						@Override
						public void run() {
							isUploadingChatImage = false;
							if (isFinishing() || isDestroyed()) return;
							pendingImageUrl = uploadedUrl;
							refreshAttachmentPreviewStrip();
							updateSendButtonVisibility();
							DongflixToast.show(ChatActivity.this, "Gambar siap, tambahkan pesan lalu kirim");
						}
					});
				} catch (final Exception e) {
					runOnUiThread(new Runnable() {
						@Override
						public void run() {
							isUploadingChatImage = false;
							if (!isFinishing() && !isDestroyed()) {
								DongflixToast.show(ChatActivity.this, "Gagal unggah gambar");
							}
						}
					});
				} finally {
					if (conn != null) conn.disconnect();
				}
			}
		}).start();
	}

	private void addExpToCurrentUser(final long amount) {
		if (currentUser == null || amount <= 0L) return;
		String myEmail = currentUser.getEmail();
		String key = (myEmail != null && !myEmail.trim().isEmpty())
			? myEmail.trim().toLowerCase(Locale.US).replace(".", ",")
			: currentUser.getUid();
		if (key == null || key.isEmpty()) return;
		final String todayDate = DailyEventHelper.getTodayDate();
		DatabaseReference userRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("users").child(key);
		userRef.runTransaction(new com.google.firebase.database.Transaction.Handler() {
			@NonNull
			@Override
			public com.google.firebase.database.Transaction.Result doTransaction(@NonNull com.google.firebase.database.MutableData currentData) {
				long cur = parseLongVal(currentData.child("exp").getValue());
				currentData.child("exp").setValue(cur + amount);

				Object dObj = currentData.child("expTodayDate").getValue();
				String savedDate = dObj != null ? dObj.toString().trim() : "";
				long curToday = todayDate.equals(savedDate) ? parseLongVal(currentData.child("expToday").getValue()) : 0L;
				currentData.child("expTodayDate").setValue(todayDate);
				currentData.child("expToday").setValue(curToday + amount);
				return com.google.firebase.database.Transaction.success(currentData);
			}
			@Override
			public void onComplete(DatabaseError error, boolean committed, DataSnapshot currentData) {}
		});
	}

	@Override
	public void finish() {
		DongflixToast.dismissCurrent();
		restoreMiniPlayerAfterChat();
		super.finish();
	}

	@Override
	protected void onDestroy() {
		clearFastLoadTimeout();
		isChatLoading = false;
		stopChatShimmer();
		DongflixToast.dismissCurrent();
		if (liveChatRef != null && chatListener != null) {
			liveChatRef.removeEventListener(chatListener);
		}
		if (usersRef != null && usersListener != null) {
			usersRef.removeEventListener(usersListener);
		}
		deferredRenderHandler.removeCallbacks(deferredRenderRunnable);
		super.onDestroy();
	}
}
