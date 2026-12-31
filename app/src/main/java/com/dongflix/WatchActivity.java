package com.dongflix;

import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SurfaceTexture;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.LinearInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

public class WatchActivity extends AppCompatActivity {

	private static final String FIREBASE_DB_URL = "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app";
	private static final String CATALOG_URL = "https://dongflix-api1.zahrulmo01.workers.dev/";
	private static final String ADMIN_EMAIL = "zahrulms01@gmail.com";
	private static final String TELEGRAM_BOT_TOKEN = "9267448781:AAH2nBl4ajhCtTV1xg8_xi9-Qp05VU7kgVA";
	private static final String TELEGRAM_CHAT_ID = "1163053213";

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

	private ArrayList<HashMap<String, Object>> eps = new ArrayList<>();
	private RequestNetwork req_watch;
	private RequestNetwork.RequestListener _req_watch_request_listener;

	private TextureView playerTextureView;
	private WebView hiddenSnifferWebView;
	private FrameLayout layoutPlayer;
	private View rootWatchView, scrollContentView, playerControlsOverlay, gradientTop, gradientBottom, topBar, bottomControls, dividerLineView, cinemaTopGlow, cinemaPlayerGlow;
	private ImageView btnBack, btnCast, btnLock, btnSettings, btnPrevEpisode, btnRewind, btnPlay, btnForward, btnNextEpisode, btnFullscreen, imagePoster, iconCommentChevron, iconExpandDetail, imageActionReportView;
	private ImageView iconMetaDuration, iconMetaViews, iconActionLike, iconActionDislike, iconActionFavorite;
	private TextView textPlayerTitle, textPlayerClock, textTime, btnFullscreenEpisodes, btnQuality, textJudul, textRating, textYear, textGenre, textActionServer, textSortEpisodes, textCommentPreviewLabel, textCommentCount;
	private TextView textDurationMeta, textViewsMeta, textLikeCount, textDislikeCount, textActionFavorite, textActionReportView;
	private LinearLayout animSeekLeft, animSeekRight, btnUnlockScreen, pillSpeedHold, btnFill, btnOpenDetail, btnSortEpisodes, btnActionServer, btnActionDownload, btnActionShare, btnActionReport, btnCommentSection;
	private LinearLayout pillLikeDislike, btnActionLike, btnActionDislike, btnActionFavorite, btnActionTiming, btnSkipOp;
	private TextView tvSkipOpLabel;
	private int epIntroStartMs = -1, epIntroEndMs = -1, epOutroStartMs = -1, epOutroEndMs = -1;
	private boolean skipOpTargetIsOutro = false;
	private long skipCooldownUntilMs = 0L;
	private boolean isKeepScreenOnApplied = false;
	private volatile int playbackSessionToken = 0;
	private boolean waitingForPlaybackStart = false;
	private Runnable prepareWatchdogRunnable;
	private View defaultQualityToastView;
	private Runnable defaultQualityToastHideRunnable;
	private String loadedTimingEpisodeKey = "";
	private ProgressBar playerLoading, miniVideoProgressBar;
	private SeekBar playerSeekBar;
	private RecyclerView recyclerEpisode, recyclerRekomendasi;

	private BroadcastReceiver downloadProgressReceiver;
	private ProgressBar downloadActionProgressRing;
	private ImageView imageActionDownloadView;
	private TextView textActionDownloadView;

	private String currentSlug = "";
	private String detailTitle = "";
	private String detailSynopsis = "";
	private String detailStatus = "Ongoing";
	private String detailYear = "2026";
	private String detailFirstGenre = "-";
	private String detailAllGenres = "-";
	private String detailCover = "";
	private String detailDurationText = "20 menit";
	private long detailViewsCount = 0L;
	private long likeCount = 0L;
	private long dislikeCount = 0L;
	private String userReaction = "";
	private boolean isFavoriteSaved = false;
	private boolean hasRetriedExpiredStream = false;
	private int streamRetryCount = 0;
	private static final int MAX_STREAM_RETRIES = 4;
	private boolean hasAutoDowngradedCurrentStream = false;
	private final java.util.HashSet<Integer> triedAutoDowngradeIndices = new java.util.HashSet<>();
	private double measuredDownMbps = -1.0;
	private long networkReqStartMs = 0L;
	private boolean isLightDimModeActive = false;
	private boolean isAmbientCinemaActive = false;
	private boolean hasVideoRenderedOnce = false;
	private int ambientPrimaryColor = Color.parseColor("#1E3A5F");
	private int ambientSecondaryColor = Color.parseColor("#0D1829");
	private long lastAmbientSampleMs = 0L;
	private int cachedStatusBarInsetPx = 0;
	private int defaultPortraitStatusBarPx = 0;
	private int cachedNavBarInsetPx = 0;
	private View watchMainColumnView;
	private String lastViewedSlugEpisodeKey = "";
	private ArrayList<String> currentGenresList = new ArrayList<>();

	private boolean isNewestFirst = true;
	private boolean isScreenLocked = false;
	private Runnable hideUnlockBtnRunnable;

	private boolean isHolding2xSpeed = false;

	private ValueAnimator shimmerAnimator;
	private float shimmerPhase = 0f;
	private boolean isDetailLoading = true;
	private boolean isEpisodesLoading = true;
	private boolean isRekomLoading = true;

	public DongflixExoPlayer mediaPlayer;
	public Handler playerHandler;
	public Surface playerSurface;
	public Runnable progressLoop;
	public Runnable hideControlsRunnable;
	public Runnable autoDowngradeRunnable;
	public Runnable snifferTimeoutRunnable;
	public boolean areControlsVisible = true;
	public String currentPlayingUrl = "";
	public String currentStreamReferer = "";
	public boolean isFullscreen = false;
	public int savedSeekPosition = 0;
	private int lastKnownPositionMs = 0;
	private long lastVideoFrameRenderMs = 0L;
	private int lastObservedProgressMs = -1;
	private long lastProgressAdvanceMs = 0L;
	private long lastSurfaceRecoverMs = 0L;
	private boolean isMinimizedToMiniPlayer = false;
	private long lastWatchAccumulateMs = 0L;

	public int currentVideoWidth = 0;
	public int currentVideoHeight = 0;
	public boolean isFillModeActive = false;

	public boolean isAutoQualityMode = true;
	public int selectedQualityIndex = 0;
	private String manualLockedQualityLabel = "";
	public float currentPlaybackSpeed = 1.0f;

	public int currentEpisodeIndex = 0;
	public ArrayList<HashMap<String, Object>> episodeList = new ArrayList<>();
	private android.widget.HorizontalScrollView seasonTabsScroll;
	private LinearLayout seasonTabsRow;
	private final ArrayList<String> seasonTabNames = new ArrayList<>();
	private final ArrayList<ArrayList<Integer>> seasonGlobalIndices = new ArrayList<>();
	private int selectedSeasonTabIndex = 0;

	public ArrayList<String> currentEpisodeServerNames = new ArrayList<>();
	public ArrayList<String> currentEpisodeServerUrls = new ArrayList<>();
	public int selectedServerIndex = 0;

	public ArrayList<String> qualityNames = new ArrayList<>();
	public ArrayList<String> qualityUrls = new ArrayList<>();

	public String dmSessionCookie = "";
	private int extractionRequestToken = 0;
	private String lastExtractTarget = "";
	private boolean webEmbedFallbackActive = false;
	private int lastPlayPosValue = -1;
	private long lastPlayPosChangeMs = 0L;
	private long lastStallTickMs = 0L;
	private long lastDowngradeAtMs = 0L;
	private boolean isSnifferActive = false;
	private boolean isPlayingSniffedMedia = false;
	private String activeSnifferEmbedUrl = "";
	private boolean isResumingFromMiniPlayer = false;

	private String pendingHistoryEpisode = "";
	private int pendingHistoryEpisodeIndex = -1;
	private long pendingHistoryPositionMs = 0L;
	private boolean historyLoaded = false;
	private boolean initialEpisodeStarted = false;
	private long lastHistorySyncMs = 0L;
	private boolean hasRewardedWatchExp = false;

	private DatabaseReference commentsRef;
	private ValueEventListener commentsListener;
	private DatabaseReference statsRef;
	private ValueEventListener statsListener;
	private DatabaseReference viewsTotalRef;
	private ValueEventListener viewsTotalListener;
	private DatabaseReference favoriteRef;
	private ValueEventListener favoriteListener;
	private final Map<String, HashMap<String, String>> userProfileMap = new HashMap<>();
	private final List<HashMap<String, String>> allUsersDirectory = new ArrayList<>();
	private final ArrayList<HashMap<String, Object>> mainCommentList = new ArrayList<>();
	private final Map<String, List<HashMap<String, Object>>> repliesByParentMap = new HashMap<>();
	private final Map<String, Set<String>> commentLikesByCommentId = new HashMap<>();
	private final ArrayList<String> stickerList = new ArrayList<>();
	private DongflixStickerPanelHelper.StickerPanel activeInlineStickerPanel;
	private ImageView activeInlineStickerBtn;

	private TikTokCommentAdapter activeCommentSheetAdapter;
	private TextView activeCommentSheetHeader;
	private TextView inlineCommentHeaderTitle;
	private LinearLayout floatingCommentBar;
	private LinearLayout emptyCommentStateView;
	private LinearLayout commentSkeletonView;
	private SkeletonPlaceholderHelper commentSkeletonHelper;
	private boolean isCommentsLoading = true;
	private boolean sortCommentsNewestFirst = true;
	private Typeface outfitFont;

	private interface OnStickerPickedListener {
		void onStickerPicked(String url);
	}

	private interface OnCommentActionListener {
		void onReplyRequested(String threadParentId, String targetUserKey, String mentionTag);
		void onEditRequested(String commentId, String oldText);
	}

	private interface OnSheetItemClickListener {
		void onItemClick(int index);
	}

	private static class ScoredAnimeItem {
		final HashMap<String, Object> item;
		final int score;

		ScoredAnimeItem(HashMap<String, Object> item, int score) {
			this.item = item;
			this.score = score;
		}
	}

	private static java.lang.ref.WeakReference<WatchActivity> activeInstanceRef;

	@Override
	protected void onCreate(Bundle _savedInstanceState) {
		super.onCreate(_savedInstanceState);
		// Close any previously open WatchActivity so pressing Back never returns to a stale player
		WatchActivity prev = activeInstanceRef != null ? activeInstanceRef.get() : null;
		if (prev != null && prev != this && !prev.isFinishing()) {
			prev.finish();
		}
		activeInstanceRef = new java.lang.ref.WeakReference<>(this);
		setContentView(R.layout.activity_watch);
		DongflixPlayerManager.getInstance().initWithApplication(getApplication());
		initialize(_savedInstanceState);
		initializeLogic();
	}

	private String getSanitizedSlugKey() {
		return currentSlug.replaceAll("[.#$\\[\\]/]", "_");
	}

	private String formatViewsText(long views) {
		long v = Math.max(0L, views);
		if (v >= 1_000_000L) {
			double jt = v / 1_000_000.0;
			String s = (jt >= 10.0)
				? String.format(Locale.US, "%.0f", jt)
				: String.format(Locale.US, "%.1f", jt).replace(".0", "").replace(".", ",");
			return s + " jt ditonton";
		} else if (v >= 1_000L) {
			double rb = v / 1_000.0;
			String s = (rb >= 10.0)
				? String.format(Locale.US, "%.0f", rb)
				: String.format(Locale.US, "%.1f", rb).replace(".0", "").replace(".", ",");
			return s + " rb ditonton";
		}
		return v + " ditonton";
	}

	private String cleanSynopsisText(String raw) {
		if (raw == null) return "";
		String cleaned = raw
				.replaceAll("\\[[^\\x20-\\x7E]+\\]", "")
				.replaceAll("[^\\x20-\\x7E\\n]", "")
				.replaceAll("(?is)Anichin\\s+Situs\\s+Streaming\\s+Donghua\\s+dan\\s+Anime\\s+Subtitle\\s+Indonesia", "")
				.replaceAll("(?is)Anichin\\s+adalah\\s+salah\\s+satu\\s+situs\\s+streaming\\s+terbaik\\s+yang\\s+menyediakan\\s+berbagai\\s+serial\\s+donghua\\s*\\(animasi\\s+China\\)\\s*dengan\\s+subtitle\\s+Indonesia\\.?", "")
				.replaceAll("(?is)Support\\s+Kami\\s+dengan\\s+cara\\s+Klik\\s+anichin\\.co\\s+lalu\\s+masuk\\s+lagi,?\\s*Terima\\s*kasih\\.?", "")
				.replaceAll("\\n{3,}", "\n\n")
				.trim();
		return cleaned;
	}

	private String formatServerDisplayName(String rawName) {
		if (rawName == null || rawName.trim().isEmpty()) return "DF Server";
		String low = rawName.trim().toLowerCase(Locale.US);
		if (low.contains("ok.ru") || low.contains("odnoklassniki") || low.equals("ok") || low.startsWith("ok ")) {
			return "DF Server";
		}
		if (low.equals("df server 2")) {
			return "DF Server 2";
		}
		String cleaned = rawName.trim()
			.replaceAll("(?i)\\s*[\\[(]\\s*ads\\s*[\\])]", "")
			.replaceAll("(?i)\\bads\\b", "")
			.replaceAll("\\s{2,}", " ")
			.trim();
		return cleaned.isEmpty() ? "DF Server" : cleaned;
	}

	private Drawable createUiIconDrawable(final int iconType, final int color, final float strokePx) {
		return new Drawable() {
			private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Path path = new Path();

			{
				strokePaint.setColor(color);
				strokePaint.setStyle(Paint.Style.STROKE);
				strokePaint.setStrokeWidth(strokePx);
				strokePaint.setStrokeCap(Paint.Cap.ROUND);
				strokePaint.setStrokeJoin(Paint.Join.ROUND);

				fillPaint.setColor(color);
				fillPaint.setStyle(Paint.Style.FILL);
			}

			@Override
			public void draw(@NonNull Canvas canvas) {
				Rect b = getBounds();
				float w = b.width();
				float h = b.height();
				if (w <= 0 || h <= 0) return;
				float l = b.left;
				float t = b.top;

				if (iconType == 1) {
					float cx = l + w * 0.50f;
					float cy = t + h * 0.44f;
					float r = Math.min(w, h) * 0.25f;
					canvas.drawCircle(cx, cy, r, strokePaint);
					canvas.drawLine(cx - r * 0.55f, cy + r * 1.15f, cx + r * 0.55f, cy + r * 1.15f, strokePaint);
					canvas.drawLine(l + w * 0.50f, t + h * 0.08f, l + w * 0.50f, t + h * 0.16f, strokePaint);
					canvas.drawLine(l + w * 0.14f, cy, l + w * 0.22f, cy, strokePaint);
					canvas.drawLine(l + w * 0.78f, cy, l + w * 0.86f, cy, strokePaint);
				} else if (iconType == 2) {
					float cx = l + w * 0.50f;
					float cy = t + h * 0.50f;
					float r = Math.min(w, h) * 0.34f;
					path.reset();
					path.moveTo(cx, cy - r);
					path.quadTo(cx, cy, cx + r, cy);
					path.quadTo(cx, cy, cx, cy + r);
					path.quadTo(cx, cy, cx - r, cy);
					path.quadTo(cx, cy, cx, cy - r);
					path.close();
					canvas.drawPath(path, fillPaint);
				} else if (iconType == 3) {
					float cx = l + w * 0.50f;
					float cy = t + h * 0.50f;
					float r = Math.min(w, h) * 0.36f;
					canvas.drawCircle(cx, cy, r, strokePaint);
					canvas.drawLine(cx, cy, cx, cy - r * 0.52f, strokePaint);
					canvas.drawLine(cx, cy, cx + r * 0.42f, cy + r * 0.18f, strokePaint);
				} else if (iconType == 4) {
					float cx = l + w * 0.50f;
					float cy = t + h * 0.50f;
					float rx = w * 0.40f;
					float ry = h * 0.24f;
					path.reset();
					path.moveTo(cx - rx, cy);
					path.quadTo(cx, cy - ry * 1.6f, cx + rx, cy);
					path.quadTo(cx, cy + ry * 1.6f, cx - rx, cy);
					path.close();
					canvas.drawPath(path, strokePaint);
					canvas.drawCircle(cx, cy, Math.max(2f, Math.min(w, h) * 0.10f), fillPaint);
				} else if (iconType == 6) {
					path.reset();
					path.moveTo(l + w * 0.36f, t + h * 0.46f);
					path.lineTo(l + w * 0.54f, t + h * 0.18f);
					path.quadTo(l + w * 0.62f, t + h * 0.16f, l + w * 0.60f, t + h * 0.32f);
					path.lineTo(l + w * 0.56f, t + h * 0.46f);
					path.lineTo(l + w * 0.82f, t + h * 0.46f);
					path.quadTo(l + w * 0.88f, t + h * 0.48f, l + w * 0.84f, t + h * 0.58f);
					path.lineTo(l + w * 0.78f, t + h * 0.78f);
					path.quadTo(l + w * 0.75f, t + h * 0.84f, l + w * 0.66f, t + h * 0.84f);
					path.lineTo(l + w * 0.36f, t + h * 0.84f);
					path.close();
					canvas.drawPath(path, strokePaint);
					canvas.drawRect(new RectF(l + w * 0.16f, t + h * 0.44f, l + w * 0.36f, t + h * 0.85f), strokePaint);
				} else if (iconType == 7) {
					path.reset();
					path.moveTo(l + w * 0.36f, t + h * 0.54f);
					path.lineTo(l + w * 0.54f, t + h * 0.82f);
					path.quadTo(l + w * 0.62f, t + h * 0.84f, l + w * 0.60f, t + h * 0.68f);
					path.lineTo(l + w * 0.56f, t + h * 0.54f);
					path.lineTo(l + w * 0.82f, t + h * 0.54f);
					path.quadTo(l + w * 0.88f, t + h * 0.52f, l + w * 0.84f, t + h * 0.42f);
					path.lineTo(l + w * 0.78f, t + h * 0.22f);
					path.quadTo(l + w * 0.75f, t + h * 0.16f, l + w * 0.66f, t + h * 0.16f);
					path.lineTo(l + w * 0.36f, t + h * 0.16f);
					path.close();
					canvas.drawPath(path, strokePaint);
					canvas.drawRect(new RectF(l + w * 0.16f, t + h * 0.15f, l + w * 0.36f, t + h * 0.56f), strokePaint);
				} else if (iconType == 8) {
					path.reset();
					path.moveTo(l + w * 0.24f, t + h * 0.18f);
					path.lineTo(l + w * 0.76f, t + h * 0.18f);
					path.lineTo(l + w * 0.76f, t + h * 0.84f);
					path.lineTo(l + w * 0.50f, t + h * 0.66f);
					path.lineTo(l + w * 0.24f, t + h * 0.84f);
					path.close();
					canvas.drawPath(path, isFavoriteSaved ? fillPaint : strokePaint);
				} else if (iconType == 9) {
					canvas.drawLine(l + w * 0.16f, t + h * 0.30f, l + w * 0.84f, t + h * 0.30f, strokePaint);
					canvas.drawCircle(l + w * 0.36f, t + h * 0.30f, w * 0.10f, fillPaint);
					canvas.drawLine(l + w * 0.16f, t + h * 0.70f, l + w * 0.84f, t + h * 0.70f, strokePaint);
					canvas.drawCircle(l + w * 0.64f, t + h * 0.70f, w * 0.10f, fillPaint);
				} else if (iconType == 10) {
					RectF arc = new RectF(l + w * 0.14f, t + h * 0.22f, l + w * 0.86f, t + h * 0.94f);
					canvas.drawArc(arc, 180f, 180f, false, strokePaint);
					canvas.drawLine(l + w * 0.50f, t + h * 0.60f, l + w * 0.70f, t + h * 0.38f, strokePaint);
					canvas.drawCircle(l + w * 0.50f, t + h * 0.60f, w * 0.07f, fillPaint);
				} else if (iconType == 11) {
					RectF r1 = new RectF(l + w * 0.18f, t + h * 0.20f, l + w * 0.82f, t + h * 0.44f);
					RectF r2 = new RectF(l + w * 0.18f, t + h * 0.56f, l + w * 0.82f, t + h * 0.80f);
					canvas.drawRoundRect(r1, w * 0.08f, w * 0.08f, strokePaint);
					canvas.drawRoundRect(r2, w * 0.08f, w * 0.08f, strokePaint);
				}
			}

			@Override public void setAlpha(int alpha) { strokePaint.setAlpha(alpha); fillPaint.setAlpha(alpha); }
			@Override public void setColorFilter(ColorFilter colorFilter) { strokePaint.setColorFilter(colorFilter); fillPaint.setColorFilter(colorFilter); }
			@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
		};
	}

	private void initStaticIcons() {
		float d = getResources().getDisplayMetrics().density;
		float stroke = Math.max(1.5f, 1.5f * d);
		if (iconMetaDuration != null) {
			iconMetaDuration.setImageResource(R.drawable.ic_watch_duration);
			iconMetaDuration.setColorFilter(Color.parseColor("#9CA3AF"), PorterDuff.Mode.SRC_IN);
		}
		if (iconMetaViews != null) {
			iconMetaViews.setImageResource(R.drawable.ic_watch_views);
			iconMetaViews.setColorFilter(Color.parseColor("#9CA3AF"), PorterDuff.Mode.SRC_IN);
		}
		if (iconActionLike != null) {
			iconActionLike.setImageResource(R.drawable.ic_watch_like);
			iconActionLike.setColorFilter(Color.parseColor("#E5E7EB"), PorterDuff.Mode.SRC_IN);
		}
		if (iconActionDislike != null) {
			iconActionDislike.setImageResource(R.drawable.ic_watch_unlike);
			iconActionDislike.setColorFilter(Color.parseColor("#E5E7EB"), PorterDuff.Mode.SRC_IN);
		}
		if (iconActionFavorite != null) {
			iconActionFavorite.setImageResource(R.drawable.ic_watch_save);
			iconActionFavorite.setColorFilter(Color.parseColor("#E5E7EB"), PorterDuff.Mode.SRC_IN);
		}
	}

	private void refreshFavoriteVisuals() {
		int col = isFavoriteSaved ? Color.parseColor("#38BDF8") : Color.parseColor("#E5E7EB");
		if (iconActionFavorite != null) {
			iconActionFavorite.setImageResource(isFavoriteSaved ? R.drawable.ic_watch_saved : R.drawable.ic_watch_save);
			iconActionFavorite.setColorFilter(col, PorterDuff.Mode.SRC_IN);
		}
		if (textActionFavorite != null) {
			textActionFavorite.setText(isFavoriteSaved ? "Tersimpan" : "Simpan");
			textActionFavorite.setTextColor(col);
		}
	}

	private void attachFavoriteListener() {
		if (favoriteRef != null && favoriteListener != null) {
			favoriteRef.removeEventListener(favoriteListener);
		}
		String uKey = getCurrentUserKey();
		if (uKey.isEmpty() || currentSlug.isEmpty()) {
			isFavoriteSaved = false;
			refreshFavoriteVisuals();
			return;
		}

		DongflixPlayerManager favMgr = DongflixPlayerManager.getInstance();
		if (isResumingFromMiniPlayer && favMgr.hasCachedStats && currentSlug.equals(favMgr.cachedStatsSlug)) {
			isFavoriteSaved = favMgr.cachedIsFavoriteSaved;
			refreshFavoriteVisuals();
			return;
		}

		favoriteRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("user_favorites")
			.child(uKey)
			.child(currentSlug);

		favoriteListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snap) {
				if (isFinishing() || isDestroyed()) return;
				isFavoriteSaved = snap.exists() && snap.getValue() != null;
				DongflixPlayerManager pm = DongflixPlayerManager.getInstance();
				if (currentSlug.equals(pm.cachedStatsSlug)) {
					pm.cachedIsFavoriteSaved = isFavoriteSaved;
				}
				refreshFavoriteVisuals();
			}

			@Override public void onCancelled(@NonNull DatabaseError error) {}
		};
		favoriteRef.addValueEventListener(favoriteListener);
	}

	private void toggleFavorite() {
		if (currentSlug.isEmpty()) return;
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user == null) {
			DongflixToast.show(this, "Silakan login untuk menyimpan ke favorit");
			return;
		}
		String uKey = getCurrentUserKey();
		if (uKey.isEmpty()) return;

		DatabaseReference favSlugRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("user_favorites")
			.child(uKey)
			.child(currentSlug);

		if (isFavoriteSaved) {
			favSlugRef.removeValue();
			isFavoriteSaved = false;
			refreshFavoriteVisuals();
			DongflixToast.show(this, "Dihapus dari favorit");
		} else {
			String titleToSave = !detailTitle.isEmpty() ? detailTitle : (textJudul != null ? textJudul.getText().toString() : currentSlug);
			Map<String, Object> favData = new HashMap<>();
			favData.put("slug", currentSlug);
			favData.put("title", titleToSave);
			favData.put("cover", detailCover);
			favData.put("status", detailStatus);
			favData.put("savedAt", System.currentTimeMillis());
			favSlugRef.setValue(favData);
			isFavoriteSaved = true;
			refreshFavoriteVisuals();
			DongflixToast.show(this, "Tersimpan ke favorit");
		}
	}

	private void applyLightDimVisualState() {
		float dimAlpha = isLightDimModeActive ? 0.14f : 1.0f;
		if (scrollContentView != null) {
			scrollContentView.setAlpha(dimAlpha);
		}
		if (dividerLineView != null) {
			dividerLineView.setAlpha(isLightDimModeActive ? 0.08f : 1.0f);
		}
	}

	private void updatePlayerContainerBackground() {
		if (layoutPlayer == null) return;
		if (!hasVideoRenderedOnce) {
			layoutPlayer.setBackgroundColor(Color.BLACK);
		} else if (isAmbientCinemaActive) {
			layoutPlayer.setBackgroundColor(Color.TRANSPARENT);
		} else if (isFullscreen) {
			layoutPlayer.setBackgroundColor(Color.BLACK);
		} else {
			layoutPlayer.setBackgroundColor(Color.parseColor("#0B0C10"));
		}
	}

	private void updateCinemaGradientDrawables(int primaryColor, int secondaryColor) {
		if (cinemaTopGlow == null || cinemaPlayerGlow == null) return;
		if (!isAmbientCinemaActive) {
			cinemaTopGlow.setVisibility(View.GONE);
			cinemaPlayerGlow.setVisibility(View.GONE);
			updatePlayerContainerBackground();
			if (isFullscreen && rootWatchView != null) {
				rootWatchView.setBackgroundColor(Color.BLACK);
			}
			return;
		}

		float d = getResources().getDisplayMetrics().density;
		if (isFullscreen) {
			if (rootWatchView != null) rootWatchView.setBackgroundColor(Color.BLACK);
			if (layoutPlayer != null) layoutPlayer.setBackgroundColor(Color.TRANSPARENT);

			ViewGroup.LayoutParams pLp = cinemaPlayerGlow.getLayoutParams();
			if (pLp != null && (pLp.width != ViewGroup.LayoutParams.MATCH_PARENT || pLp.height != ViewGroup.LayoutParams.MATCH_PARENT)) {
				pLp.width = ViewGroup.LayoutParams.MATCH_PARENT;
				pLp.height = ViewGroup.LayoutParams.MATCH_PARENT;
				cinemaPlayerGlow.setLayoutParams(pLp);
			}
			int edgeGlow = Color.argb(175, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor));
			int midGlow = Color.argb(120, Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor));
			GradientDrawable fullGrad = new GradientDrawable(
				GradientDrawable.Orientation.LEFT_RIGHT,
				new int[]{edgeGlow, midGlow, Color.argb(36, Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor)), midGlow, edgeGlow}
			);
			cinemaPlayerGlow.setBackground(fullGrad);
			cinemaPlayerGlow.setVisibility(View.VISIBLE);

			GradientDrawable topFullGrad = new GradientDrawable(
				GradientDrawable.Orientation.TOP_BOTTOM,
				new int[]{Color.argb(135, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor)), Color.TRANSPARENT}
			);
			cinemaTopGlow.setBackground(topFullGrad);
			cinemaTopGlow.setVisibility(View.VISIBLE);
			return;
		}

		updatePlayerContainerBackground();
		int topPad = cachedStatusBarInsetPx > 0 ? cachedStatusBarInsetPx : defaultPortraitStatusBarPx;
		int topColor = Color.argb(235, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor));
		int midColor = Color.argb(165, Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor));

		ViewGroup.LayoutParams topLp = cinemaTopGlow.getLayoutParams();
		int targetTopH = topPad + (int) (130 * d);
		if (topLp != null && topLp.height != targetTopH) {
			topLp.height = targetTopH;
			cinemaTopGlow.setLayoutParams(topLp);
		}

		GradientDrawable topGrad = new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{topColor, Color.argb(120, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor)), Color.TRANSPARENT}
		);
		cinemaTopGlow.setBackground(topGrad);
		cinemaTopGlow.setVisibility(View.VISIBLE);

		if (layoutPlayer != null && layoutPlayer.getHeight() > 0) {
			ViewGroup.LayoutParams lp = cinemaPlayerGlow.getLayoutParams();
			int targetH = topPad + layoutPlayer.getHeight() + (int) (190 * d);
			if (lp != null && lp.height != targetH) {
				lp.height = targetH;
				cinemaPlayerGlow.setLayoutParams(lp);
			}
		}

		GradientDrawable playerGlowGrad = new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{
				Color.argb(95, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor)),
				topColor,
				midColor,
				Color.argb(56, Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor)),
				Color.TRANSPARENT
			}
		);
		cinemaPlayerGlow.setBackground(playerGlowGrad);
		cinemaPlayerGlow.setVisibility(View.VISIBLE);
	}

	private void sampleAmbientColorsFromTextureView() {
		if (!isAmbientCinemaActive || playerTextureView == null || !playerTextureView.isAvailable()) return;
		long now = System.currentTimeMillis();
		if (now - lastAmbientSampleMs < 220L) return;
		lastAmbientSampleMs = now;

		try {
			Bitmap frame = playerTextureView.getBitmap(24, 14);
			if (frame == null) return;

			long rSum = 0L, gSum = 0L, bSum = 0L, count = 0L;
			int w = frame.getWidth();
			int h = frame.getHeight();
			for (int y = 0; y < h; y += 2) {
				for (int x = 0; x < w; x += 2) {
					int px = frame.getPixel(x, y);
					rSum += Color.red(px);
					gSum += Color.green(px);
					bSum += Color.blue(px);
					count++;
				}
			}
			frame.recycle();
			if (count <= 0L) return;

			float avgR = rSum / (float) count;
			float avgG = gSum / (float) count;
			float avgB = bSum / (float) count;

			float[] hsv = new float[3];
			Color.RGBToHSV((int) avgR, (int) avgG, (int) avgB, hsv);
			hsv[1] = Math.min(1.0f, Math.max(0.32f, hsv[1] * 1.35f));
			hsv[2] = Math.min(0.95f, Math.max(0.28f, hsv[2] * 1.15f));
			int targetPrimary = Color.HSVToColor(hsv);
			hsv[2] = Math.max(0.16f, hsv[2] * 0.65f);
			int targetSecondary = Color.HSVToColor(hsv);

			ambientPrimaryColor = blendColorSmooth(ambientPrimaryColor, targetPrimary, 0.35f);
			ambientSecondaryColor = blendColorSmooth(ambientSecondaryColor, targetSecondary, 0.35f);
			updateCinemaGradientDrawables(ambientPrimaryColor, ambientSecondaryColor);
		} catch (Exception ignored) {}
	}

	private int blendColorSmooth(int from, int to, float factor) {
		int r = (int) (Color.red(from) + (Color.red(to) - Color.red(from)) * factor);
		int g = (int) (Color.green(from) + (Color.green(to) - Color.green(from)) * factor);
		int b = (int) (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * factor);
		return Color.rgb(Math.max(0, Math.min(255, r)), Math.max(0, Math.min(255, g)), Math.max(0, Math.min(255, b)));
	}

	private void refreshChipVisuals() {
		if (rootWatchView != null) {
			rootWatchView.setBackgroundColor(Color.parseColor("#0B0C10"));
		}
		if (scrollContentView != null) {
			scrollContentView.setBackgroundColor(Color.TRANSPARENT);
		}
		updateCinemaGradientDrawables(ambientPrimaryColor, ambientSecondaryColor);
		applyLightDimVisualState();
	}

	private void refreshLikeDislikeVisuals() {
		float d = getResources().getDisplayMetrics().density;
		float stroke = Math.max(1.5f, 1.5f * d);
		boolean liked = "like".equals(userReaction);
		boolean disliked = "dislike".equals(userReaction);

		if (textLikeCount != null) {
			textLikeCount.setText(String.valueOf(Math.max(0L, likeCount)));
			textLikeCount.setTextColor(liked ? Color.parseColor("#38BDF8") : Color.parseColor("#E5E7EB"));
		}
		if (textDislikeCount != null) {
			textDislikeCount.setText(String.valueOf(Math.max(0L, dislikeCount)));
			textDislikeCount.setTextColor(disliked ? Color.parseColor("#F87171") : Color.parseColor("#E5E7EB"));
		}
		if (iconActionLike != null) {
			iconActionLike.setImageResource(R.drawable.ic_watch_like);
			iconActionLike.setColorFilter(
				liked ? Color.parseColor("#38BDF8") : Color.parseColor("#E5E7EB"),
				PorterDuff.Mode.SRC_IN
			);
		}
		if (iconActionDislike != null) {
			iconActionDislike.setImageResource(R.drawable.ic_watch_unlike);
			iconActionDislike.setColorFilter(
				disliked ? Color.parseColor("#F87171") : Color.parseColor("#E5E7EB"),
				PorterDuff.Mode.SRC_IN
			);
		}
	}

	private void attachStatsListener() {
		if (currentSlug.isEmpty()) return;
		if (statsRef != null && statsListener != null) {
			statsRef.removeEventListener(statsListener);
		}
		if (viewsTotalRef != null && viewsTotalListener != null) {
			viewsTotalRef.removeEventListener(viewsTotalListener);
		}

		DongflixPlayerManager stMgr = DongflixPlayerManager.getInstance();
		if (isResumingFromMiniPlayer && stMgr.hasCachedStats && currentSlug.equals(stMgr.cachedStatsSlug)) {
			likeCount = stMgr.cachedLikeCount;
			dislikeCount = stMgr.cachedDislikeCount;
			detailViewsCount = stMgr.cachedViewsCount;
			userReaction = stMgr.cachedUserReaction != null ? stMgr.cachedUserReaction : "";
			refreshLikeDislikeVisuals();
			if (textViewsMeta != null) {
				textViewsMeta.setText(formatViewsText(detailViewsCount));
			}
			return;
		}

		String slugKey = getSanitizedSlugKey();
		statsRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("media_stats")
			.child(slugKey);

		statsListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snap) {
				if (isFinishing() || isDestroyed()) return;
				likeCount = parseLongSafe(snap.child("likes").getValue(), 0L);
				dislikeCount = parseLongSafe(snap.child("dislikes").getValue(), 0L);

				String uKey = getCurrentUserKey();
				if (!uKey.isEmpty()) {
					Object rObj = snap.child("reactions").child(uKey).getValue();
					userReaction = rObj != null ? rObj.toString().trim() : "";
				} else {
					userReaction = "";
				}
				DongflixPlayerManager pm = DongflixPlayerManager.getInstance();
				pm.cachedStatsSlug = currentSlug;
				pm.cachedLikeCount = likeCount;
				pm.cachedDislikeCount = dislikeCount;
				pm.cachedUserReaction = userReaction;
				pm.hasCachedStats = true;
				refreshLikeDislikeVisuals();
			}

			@Override public void onCancelled(@NonNull DatabaseError error) {}
		};
		statsRef.addValueEventListener(statsListener);

		viewsTotalRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("views_total")
			.child(currentSlug);

		viewsTotalListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snap) {
				if (isFinishing() || isDestroyed()) return;
				detailViewsCount = parseLongSafe(snap.getValue(), 0L);
				DongflixPlayerManager pm = DongflixPlayerManager.getInstance();
				pm.cachedStatsSlug = currentSlug;
				pm.cachedViewsCount = detailViewsCount;
				pm.hasCachedStats = true;
				if (textViewsMeta != null) {
					textViewsMeta.setText(formatViewsText(detailViewsCount));
				}
			}

			@Override public void onCancelled(@NonNull DatabaseError error) {}
		};
		viewsTotalRef.addValueEventListener(viewsTotalListener);
	}

	private void incrementEpisodeViewCount() {
		if (currentSlug.isEmpty()) return;
		String epMarker = currentSlug + "#" + currentEpisodeIndex;
		if (epMarker.equals(lastViewedSlugEpisodeKey)) return;
		lastViewedSlugEpisodeKey = epMarker;

		DatabaseReference targetRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("views_total")
			.child(currentSlug);

		Calendar cal = Calendar.getInstance();
		String todayStr = String.format(Locale.US, "%04d-%02d-%02d",
			cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("views_daily")
			.child(todayStr)
			.child(currentSlug)
			.runTransaction(new Transaction.Handler() {
				@NonNull
				@Override
				public Transaction.Result doTransaction(@NonNull MutableData currentData) {
					long curDaily = parseLongSafe(currentData.getValue(), 0L);
					currentData.setValue(curDaily + 1L);
					return Transaction.success(currentData);
				}

				@Override
				public void onComplete(DatabaseError error, boolean committed, DataSnapshot currentData) {}
			});

		targetRef.runTransaction(new Transaction.Handler() {
			@NonNull
			@Override
			public Transaction.Result doTransaction(@NonNull MutableData currentData) {
				long curTotal = parseLongSafe(currentData.getValue(), 0L);
				currentData.setValue(curTotal + 1L);
				return Transaction.success(currentData);
			}

			@Override
			public void onComplete(DatabaseError error, boolean committed, DataSnapshot currentData) {
				if (committed && currentData != null) {
					detailViewsCount = parseLongSafe(currentData.getValue(), detailViewsCount + 1L);
					runOnUiThread(new Runnable() {
						@Override
						public void run() {
							if (textViewsMeta != null) {
								textViewsMeta.setText(formatViewsText(detailViewsCount));
							}
						}
					});
				}
			}
		});
	}

	private void toggleReaction(final String targetReaction) {
		if (currentSlug.isEmpty()) return;
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user == null) {
			DongflixToast.show(this, "Silakan login untuk memberi like atau dislike");
			return;
		}
		final String uKey = getCurrentUserKey();
		if (uKey.isEmpty()) return;

		String slugKey = getSanitizedSlugKey();
		DatabaseReference slugStatsRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("media_stats")
			.child(slugKey);

		final String prevReactionBeforeClick = userReaction;
		slugStatsRef.runTransaction(new Transaction.Handler() {
			@NonNull
			@Override
			public Transaction.Result doTransaction(@NonNull MutableData currentData) {
				long curLikes = parseLongSafe(currentData.child("likes").getValue(), 0L);
				long curDislikes = parseLongSafe(currentData.child("dislikes").getValue(), 0L);
				Object prevObj = currentData.child("reactions").child(uKey).getValue();
				String prev = prevObj != null ? prevObj.toString().trim() : "";

				String next;
				if (targetReaction.equals(prev)) {
					next = "";
					if ("like".equals(prev)) curLikes = Math.max(0L, curLikes - 1L);
					else if ("dislike".equals(prev)) curDislikes = Math.max(0L, curDislikes - 1L);
				} else {
					next = targetReaction;
					if ("like".equals(prev)) curLikes = Math.max(0L, curLikes - 1L);
					else if ("dislike".equals(prev)) curDislikes = Math.max(0L, curDislikes - 1L);

					if ("like".equals(next)) curLikes += 1L;
					else if ("dislike".equals(next)) curDislikes += 1L;
				}

				currentData.child("likes").setValue(curLikes);
				currentData.child("dislikes").setValue(curDislikes);
				if (next.isEmpty()) {
					currentData.child("reactions").child(uKey).setValue(null);
				} else {
					currentData.child("reactions").child(uKey).setValue(next);
				}
				return Transaction.success(currentData);
			}

			@Override
			public void onComplete(DatabaseError error, boolean committed, DataSnapshot currentData) {
				if (committed && currentData != null) {
					likeCount = parseLongSafe(currentData.child("likes").getValue(), likeCount);
					dislikeCount = parseLongSafe(currentData.child("dislikes").getValue(), dislikeCount);
					FirebaseDatabase.getInstance(FIREBASE_DB_URL)
						.getReference("likes_total")
						.child(slugKey)
						.setValue(likeCount);
					Object rObj = currentData.child("reactions").child(uKey).getValue();
					userReaction = rObj != null ? rObj.toString().trim() : "";
					DatabaseReference userLikedRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
						.getReference("users").child(uKey).child("liked").child(slugKey);
					if ("like".equals(userReaction)) {
						Map<String, Object> msMeta = new HashMap<>();
						msMeta.put("slug", currentSlug);
						msMeta.put("title", getCurrentTitleForDownload());
						msMeta.put("cover", detailCover != null ? detailCover : "");
						FirebaseDatabase.getInstance(FIREBASE_DB_URL)
							.getReference("media_stats").child(slugKey).updateChildren(msMeta);
						Map<String, Object> likedMeta = new HashMap<>();
						likedMeta.put("slug", currentSlug);
						likedMeta.put("title", getCurrentTitleForDownload());
						likedMeta.put("cover", detailCover != null ? detailCover : "");
						likedMeta.put("updatedAt", System.currentTimeMillis());
						userLikedRef.setValue(likedMeta);
					} else {
						userLikedRef.removeValue();
					}
					if ("like".equals(userReaction) && !"like".equals(prevReactionBeforeClick)) {
						addExpToCurrentUser(300L + new java.util.Random().nextInt(100));
					}
					runOnUiThread(new Runnable() {
						@Override
						public void run() {
							refreshLikeDislikeVisuals();
						}
					});
				}
			}
		});
	}

	private int findDfServer2Index() {
		if (currentEpisodeServerNames == null || currentEpisodeServerUrls == null) return -1;
		int count = Math.min(currentEpisodeServerNames.size(), currentEpisodeServerUrls.size());
		for (int i = 0; i < count; i++) {
			String name = currentEpisodeServerNames.get(i);
			if (name != null && "df server 2".equals(name.trim().toLowerCase(Locale.US))) {
				return i;
			}
		}
		return -1;
	}

	private boolean tryFallbackToDfServer2(int resumeMs) {
		if (currentEpisodeServerNames == null || currentEpisodeServerUrls == null) return false;
		int curIdx = (selectedServerIndex >= 0 && selectedServerIndex < currentEpisodeServerUrls.size()) ? selectedServerIndex : 0;
		String curName = curIdx < currentEpisodeServerNames.size() ? currentEpisodeServerNames.get(curIdx) : "";
		String curUrl = curIdx < currentEpisodeServerUrls.size() ? currentEpisodeServerUrls.get(curIdx) : "";
		// Only auto-fallback from DF Server (OK.ru), never loop if already on DF Server 2 or manual Dailymotion
		if ("df server 2".equals(curName.trim().toLowerCase(Locale.US)) || StreamExtractorHelper.isDailymotionTarget(curName, curUrl)) return false;
		int dmIdx = findDfServer2Index();
		if (dmIdx < 0 || dmIdx == curIdx) return false;

		selectedServerIndex = dmIdx;
		streamRetryCount = 0;
		hasRetriedExpiredStream = false;
		webEmbedFallbackActive = false;
		String dmName = currentEpisodeServerNames.get(dmIdx);
		String dmUrl = currentEpisodeServerUrls.get(dmIdx);
		if (textActionServer != null) {
			textActionServer.setText(formatServerDisplayName(dmName));
		}
		updateDividerProgressBarVisibility();
		DongflixToast.show(WatchActivity.this, "DF Server bermasalah, beralih ke DF Server 2...");
		extractStream(dmName, dmUrl, Math.max(0, resumeMs));
		return true;
	}

	private void reloadCurrentServerAfterStreamFailure() {
		setCenterLoadingVisible(true);
		int resumeMs = 0;
		if (mediaPlayer != null) {
			try { resumeMs = mediaPlayer.getCurrentPosition(); } catch (Exception ignored) {}
		}
		if (resumeMs <= 0) resumeMs = Math.max(savedSeekPosition, lastKnownPositionMs);
		final int finalResumeMs = Math.max(0, resumeMs);

		if (currentEpisodeServerUrls != null && !currentEpisodeServerUrls.isEmpty()) {
			// Give DF Server 1 quick retry for transient errors, then auto-switch to DF Server 2
			if (streamRetryCount >= 1 && tryFallbackToDfServer2(finalResumeMs)) {
				return;
			}
		}

		if (currentEpisodeServerUrls != null && !currentEpisodeServerUrls.isEmpty() && streamRetryCount < MAX_STREAM_RETRIES) {
			streamRetryCount++;
			hasRetriedExpiredStream = (streamRetryCount >= 2);
			webEmbedFallbackActive = false;

			if (!isAutoQualityMode && manualLockedQualityLabel.isEmpty()
				&& qualityNames != null && selectedQualityIndex >= 0 && selectedQualityIndex < qualityNames.size()) {
				String curLabel = qualityNames.get(selectedQualityIndex);
				if (curLabel != null && !"Auto".equalsIgnoreCase(curLabel.trim())) {
					manualLockedQualityLabel = curLabel;
				}
			}

			int idx = (selectedServerIndex >= 0 && selectedServerIndex < currentEpisodeServerUrls.size()) ? selectedServerIndex : 0;
			final String srvName = (currentEpisodeServerNames != null && idx < currentEpisodeServerNames.size()) ? currentEpisodeServerNames.get(idx) : "Server";
			final String srvUrl = currentEpisodeServerUrls.get(idx);
			if (textActionServer != null) {
				textActionServer.setText(formatServerDisplayName(srvName));
			}

			StreamExtractorHelper.invalidateCache(srvUrl);

			DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
			mgr.cachedDetailSlug = currentSlug;
			mgr.cachedDetailTitle = detailTitle;
			mgr.cachedDetailCover = detailCover;
			mgr.cachedDetailSynopsis = detailSynopsis;
			mgr.cachedDetailGenres = detailAllGenres;
			mgr.cachedDetailStatus = detailStatus;
			mgr.cachedDetailYear = detailYear;
			if (episodeList != null && !episodeList.isEmpty()) {
				mgr.cachedEpisodeList = new ArrayList<>(episodeList);
			}

			long delayMs = streamRetryCount == 1 ? 150L : 500L;
			if (playerHandler != null) {
				playerHandler.postDelayed(new Runnable() {
					@Override
					public void run() {
						if (isFinishing() || isDestroyed()) return;
						extractStream(srvName, srvUrl, finalResumeMs);
					}
				}, delayMs);
			} else {
				extractStream(srvName, srvUrl, finalResumeMs);
			}
			return;
		}

		if (shouldFallbackToWebEmbed()) return;

		setCenterLoadingVisible(false);
		if (btnPlay != null) {
			btnPlay.setEnabled(true);
			btnPlay.setAlpha(1.0f);
			btnPlay.setImageResource(R.drawable.ic_player_play);
		}
		DongflixToast.show(WatchActivity.this, "Mencoba memuat ulang stream...");
	}

	private static int labelToInt(String label) {
		if (label == null || "Auto".equalsIgnoreCase(label.trim())) return 0;
		try {
			return Integer.parseInt(StreamExtractorHelper.normalizeResolutionToP(label).replaceAll("[^0-9]", ""));
		} catch (Exception e) {
			return 0;
		}
	}

	private int findIndexForQualityLabel(String targetLabel) {
		if (qualityNames == null || targetLabel == null || targetLabel.isEmpty()) return -1;
		for (int i = 0; i < qualityNames.size(); i++) {
			String q = qualityNames.get(i);
			if (q == null) continue;
			if ("Auto".equalsIgnoreCase(targetLabel.trim()) && "Auto".equalsIgnoreCase(q.trim())) return i;
			if (!"Auto".equalsIgnoreCase(q.trim())
				&& StreamExtractorHelper.normalizeResolutionToP(q).equalsIgnoreCase(targetLabel.trim())) {
				return i;
			}
		}
		return -1;
	}

	private void chooseInitialQualityAndPlay(final int seekMs, final int token) {
		if (qualityUrls == null || qualityUrls.isEmpty()) {
			reloadCurrentServerAfterStreamFailure();
			return;
		}

		hasAutoDowngradedCurrentStream = false;
		triedAutoDowngradeIndices.clear();

		int idx;
		String activeSrv = (currentEpisodeServerNames != null && selectedServerIndex >= 0 && selectedServerIndex < currentEpisodeServerNames.size())
			? currentEpisodeServerNames.get(selectedServerIndex).toLowerCase(Locale.US)
			: "";
		boolean isDfServer = activeSrv.isEmpty() || activeSrv.contains("df server") || activeSrv.contains("ok") || activeSrv.contains("odnoklassniki") || activeSrv.contains("daily");
		String savedDefQual = getSharedPreferences(ThemeAccentHelper.PREFS_NAME, MODE_PRIVATE)
			.getString(ThemeAccentHelper.KEY_DEFAULT_QUALITY, "Otomatis");

		if (!isAutoQualityMode && !manualLockedQualityLabel.isEmpty()) {
			int lockedIdx = findIndexForQualityLabel(manualLockedQualityLabel);
			if (lockedIdx >= 0 && lockedIdx < qualityUrls.size()) {
				idx = lockedIdx;
			} else if (selectedQualityIndex >= 0 && selectedQualityIndex < qualityUrls.size()) {
				idx = selectedQualityIndex;
			} else {
				idx = 0;
			}
		} else if (!isAutoQualityMode && selectedQualityIndex >= 0 && selectedQualityIndex < qualityUrls.size()) {
			idx = selectedQualityIndex;
		} else if (isDfServer && savedDefQual != null && !"Otomatis".equalsIgnoreCase(savedDefQual.trim())) {
			int prefIdx = findIndexForQualityLabel(savedDefQual.trim());
			if (prefIdx >= 0 && prefIdx < qualityUrls.size()) {
				idx = prefIdx;
				isAutoQualityMode = false;
				manualLockedQualityLabel = qualityNames.get(idx);
			} else {
				isAutoQualityMode = true;
				idx = getRecommendedQualityIndex();
				if (idx < 0 || idx >= qualityUrls.size()) idx = 0;
			}
		} else {
			isAutoQualityMode = true;
			idx = getRecommendedQualityIndex();
			if (idx < 0 || idx >= qualityUrls.size()) idx = 0;
		}

		selectedQualityIndex = idx;
		updateQualityBadgeText();
		playVideoUrl(qualityUrls.get(idx), seekMs);
	}

	private void seekPlayerExact(DongflixExoPlayer mp, int posMs) {
		if (mp == null || posMs < 0) return;
		try {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				mp.seekTo((long) posMs, MediaPlayer.SEEK_CLOSEST);
			} else {
				mp.seekTo(posMs);
			}
		} catch (Exception ignored) {}
	}

	/** Hanya jalan di mode Auto dan maksimal 1x per pemutaran stream agar tidak naik-turun terus. */
	private void detectPlaybackStall(int cur) {
		long now = System.currentTimeMillis();
		if (now - lastStallTickMs > 1500L || cur != lastPlayPosValue) {
			lastPlayPosValue = cur;
			lastPlayPosChangeMs = now;
			lastStallTickMs = now;
			return;
		}
		lastStallTickMs = now;
		if (now - lastPlayPosChangeMs >= 1800L) {
			setCenterLoadingVisible(true);
		}
		if (!isAutoQualityMode || hasAutoDowngradedCurrentStream) return;
		if (now - lastPlayPosChangeMs >= 9000L && now - lastDowngradeAtMs >= 15000L) {
			lastPlayPosChangeMs = now;
			triggerAutoDowngrade();
		}
	}

	private String buildWebEmbedUrl(String target) {
		if (target == null) return "";
		String low = target.toLowerCase(Locale.US);
		String dmId = StreamExtractorHelper.extractDailymotionId(target);
		if (!dmId.isEmpty() && (low.contains("dailymotion") || low.contains("dai.ly") || StreamExtractorHelper.isExtractableServer("daily", target))) {
			return "https://geo.dailymotion.com/player/xid0t.html?video=" + Uri.encode(dmId);
		}
		return target;
	}

	/** HLS gagal di MediaPlayer (non OK.ru) -> putar lewat player web server tsb. */
	private boolean shouldFallbackToWebEmbed() {
		if (webEmbedFallbackActive) return false;
		String cur = currentPlayingUrl != null ? currentPlayingUrl.toLowerCase(Locale.US) : "";
		String tgt = lastExtractTarget != null ? lastExtractTarget.trim() : "";
		if (!cur.contains(".m3u8") || tgt.isEmpty() || tgt.toLowerCase(Locale.US).contains("ok.ru")) return false;
		webEmbedFallbackActive = true;
		DongflixToast.show(this, "Memutar lewat player web server ini");
		showSnifferPlayerInLayout(buildWebEmbedUrl(tgt));
		return true;
	}

	private void updateDividerProgressBarVisibility() {
		if (dividerLineView == null && miniVideoProgressBar == null) return;
		if (isFullscreen) {
			if (dividerLineView != null) dividerLineView.setVisibility(View.GONE);
			return;
		}
		if (dividerLineView != null) dividerLineView.setVisibility(View.VISIBLE);

		boolean isLoadingNow = playerLoading != null && playerLoading.getVisibility() == View.VISIBLE;
		boolean controlsShown = areControlsVisible
			|| (playerControlsOverlay != null && playerControlsOverlay.getVisibility() == View.VISIBLE);
		boolean isDf = true;
		if (webEmbedFallbackActive || (hiddenSnifferWebView != null && hiddenSnifferWebView.getVisibility() == View.VISIBLE)) {
			isDf = false;
		} else if (currentEpisodeServerNames != null && selectedServerIndex >= 0 && selectedServerIndex < currentEpisodeServerNames.size()) {
			String srv = currentEpisodeServerNames.get(selectedServerIndex);
			String srvUrl = (currentEpisodeServerUrls != null && selectedServerIndex < currentEpisodeServerUrls.size())
				? currentEpisodeServerUrls.get(selectedServerIndex)
				: "";
			String disp = formatServerDisplayName(srv);
			String dispUp = disp != null ? disp.trim().toUpperCase(Locale.US) : "";
			isDf = dispUp.startsWith("DF") || dispUp.contains("DAILY") || StreamExtractorHelper.isExtractableServer(srv, srvUrl);
		} else if (textActionServer != null) {
			String disp = textActionServer.getText().toString().trim().toUpperCase(Locale.US);
			if (!disp.isEmpty() && !disp.equals("SERVER")) {
				isDf = disp.startsWith("DF") || disp.contains("DAILY");
			}
		}
		boolean showProgress = isDf && hasVideoRenderedOnce && !isLoadingNow && !controlsShown;
		if (miniVideoProgressBar != null) {
			miniVideoProgressBar.setVisibility(showProgress ? View.VISIBLE : View.INVISIBLE);
		}
		if (dividerLineView != null) {
			dividerLineView.setBackgroundColor(Color.parseColor(showProgress ? "#111318" : "#1E2430"));
		}
	}

	private void setCenterLoadingVisible(boolean visible) {
		if (playerLoading == null) return;
		if (visible) {
			try {
				playerLoading.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(ThemeAccentHelper.getPrimaryColor(this)));
			} catch (Exception ignored) {}
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				playerLoading.setElevation(16f * getResources().getDisplayMetrics().density);
			}
			playerLoading.setVisibility(View.VISIBLE);
			playerLoading.bringToFront();
		} else {
			playerLoading.setVisibility(View.GONE);
		}
		if (btnPlay != null) {
			btnPlay.setVisibility(visible ? View.INVISIBLE : View.VISIBLE);
		}
		if (playerTextureView != null) {
			playerTextureView.setAlpha(visible ? 0.45f : 1.0f);
		}
		updateDividerProgressBarVisibility();
	}

	private void stopActivePlayerFast() {
		if (playerHandler != null) {
			if (progressLoop != null) playerHandler.removeCallbacks(progressLoop);
			if (autoDowngradeRunnable != null) playerHandler.removeCallbacks(autoDowngradeRunnable);
			if (prepareWatchdogRunnable != null) playerHandler.removeCallbacks(prepareWatchdogRunnable);
		}
		final DongflixExoPlayer stalePlayer = mediaPlayer;
		mediaPlayer = null;
		if (stalePlayer != null) {
			try {
				stalePlayer.setOnErrorListener(null);
				stalePlayer.setOnPreparedListener(null);
				stalePlayer.setOnInfoListener(null);
				stalePlayer.setOnBufferingUpdateListener(null);
				stalePlayer.setOnVideoSizeChangedListener(null);
				stalePlayer.release();
			} catch (Exception ignored) {}
		}
	}

	private void showSnifferPlayerInLayout(final String embedUrl) {
		if (embedUrl == null || embedUrl.trim().isEmpty() || layoutPlayer == null) return;
		activeSnifferEmbedUrl = embedUrl.trim();
		isSnifferActive = false;
		if (playerHandler != null && snifferTimeoutRunnable != null) {
			playerHandler.removeCallbacks(snifferTimeoutRunnable);
		}
		stopActivePlayerFast();
		setCenterLoadingVisible(false);
		webEmbedFallbackActive = true;
		updateDividerProgressBarVisibility();
		if (playerTextureView != null) {
			playerTextureView.setVisibility(View.GONE);
		}
		if (playerControlsOverlay != null) {
			playerControlsOverlay.setVisibility(View.GONE);
		}
		if (btnPlay != null) {
			btnPlay.setEnabled(true);
			btnPlay.setAlpha(1.0f);
		}

		if (hiddenSnifferWebView == null) {
			hiddenSnifferWebView = new WebView(WatchActivity.this);
			layoutPlayer.addView(hiddenSnifferWebView, 0);
		}

		hiddenSnifferWebView.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT,
			ViewGroup.LayoutParams.MATCH_PARENT
		));
		hiddenSnifferWebView.setAlpha(1f);
		hiddenSnifferWebView.setVisibility(View.VISIBLE);
		hiddenSnifferWebView.bringToFront();

		boolean isDtube = activeSnifferEmbedUrl.toLowerCase(Locale.US).contains("dtube");
		if (!isDtube && currentEpisodeServerNames != null && selectedServerIndex >= 0 && selectedServerIndex < currentEpisodeServerNames.size()) {
			String sName = currentEpisodeServerNames.get(selectedServerIndex);
			if (sName != null && sName.toLowerCase(Locale.US).contains("dtube")) {
				isDtube = true;
			}
		}
		float d = getResources().getDisplayMetrics().density;
		View existingFsBtn = layoutPlayer.findViewWithTag("iframe_fs_btn");
		if (existingFsBtn == null) {
			ImageView iframeFs = new ImageView(WatchActivity.this);
			iframeFs.setTag("iframe_fs_btn");
			iframeFs.setPadding((int)(8 * d), (int)(8 * d), (int)(8 * d), (int)(8 * d));
			iframeFs.setImageResource(R.drawable.ic_fullscreen);
			GradientDrawable fsBg = new GradientDrawable();
			fsBg.setShape(GradientDrawable.OVAL);
			fsBg.setColor(0x99000000);
			iframeFs.setBackground(fsBg);
			iframeFs.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					toggleFullscreen();
				}
			});
			layoutPlayer.addView(iframeFs);
			existingFsBtn = iframeFs;
		}
		FrameLayout.LayoutParams fsLp = new FrameLayout.LayoutParams(
			(int)(36 * d),
			(int)(36 * d),
			(isDtube ? Gravity.TOP : Gravity.BOTTOM) | Gravity.END
		);
		if (isDtube) {
			fsLp.setMargins(0, (int)(12 * d), (int)(12 * d), 0);
		} else {
			fsLp.setMargins(0, 0, (int)(12 * d), (int)(12 * d));
		}
		existingFsBtn.setLayoutParams(fsLp);
		existingFsBtn.setVisibility(View.VISIBLE);
		existingFsBtn.bringToFront();

		WebSettings ws = hiddenSnifferWebView.getSettings();
		ws.setJavaScriptEnabled(true);
		ws.setDomStorageEnabled(true);
		ws.setSupportMultipleWindows(false);
		ws.setJavaScriptCanOpenWindowsAutomatically(false);
		ws.setMediaPlaybackRequiresUserGesture(false);
		ws.setUserAgentString("Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36");

		final String allowedHost = Uri.parse(activeSnifferEmbedUrl).getHost() != null
			? Uri.parse(activeSnifferEmbedUrl).getHost().toLowerCase(Locale.US) : "";

		hiddenSnifferWebView.setWebChromeClient(new WebChromeClient());
		hiddenSnifferWebView.setWebViewClient(new WebViewClient() {
			@Override
			public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && request != null && request.getUrl() != null) {
					String targetHost = request.getUrl().getHost() != null
						? request.getUrl().getHost().toLowerCase(Locale.US) : "";
					if (allowedHost.isEmpty() || !targetHost.contains(allowedHost)) {
						return true;
					}
				}
				return true;
			}

			@Override
			public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && request != null && request.getUrl() != null) {
					String u = request.getUrl().toString().toLowerCase(Locale.US);
					if (u.contains("doubleclick") || u.contains("googlesyndication") || u.contains("adsterra")
						|| u.contains("popads") || u.contains("propellerads") || u.contains("exoclick")
						|| u.contains("monetag") || u.contains("/ads/") || u.contains("adservice")) {
						return new WebResourceResponse("text/plain", "utf-8", null);
					}
				}
				return super.shouldInterceptRequest(view, request);
			}

			@Override
			public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
				super.onReceivedError(view, errorCode, description, failingUrl);
				if (failingUrl != null && failingUrl.equals(activeSnifferEmbedUrl)) {
					runOnUiThread(new Runnable() {
						@Override
						public void run() {
							stopHiddenSniffer();
							reloadCurrentServerAfterStreamFailure();
						}
					});
				}
			}
		});

		Map<String, String> headers = new HashMap<>();
		headers.put("Referer", currentStreamReferer.isEmpty() ? "https://geo.dailymotion.com/" : currentStreamReferer);
		hiddenSnifferWebView.loadUrl(activeSnifferEmbedUrl, headers);
	}

	private String getCurrentEpisodeLabelForDownload() {
		String epLabel = "EP " + (currentEpisodeIndex + 1);
		if (episodeList != null && currentEpisodeIndex >= 0 && currentEpisodeIndex < episodeList.size()) {
			Object epObj = episodeList.get(currentEpisodeIndex).get("episode");
			if (epObj != null && !epObj.toString().trim().isEmpty()) {
				epLabel = "EP " + epObj.toString().replace("Ep ", "").replace("Eps ", "").trim();
			}
		}
		return epLabel;
	}

	private String getCurrentTitleForDownload() {
		if (!detailTitle.isEmpty()) return detailTitle;
		if (textJudul != null && !textJudul.getText().toString().trim().isEmpty()) {
			return textJudul.getText().toString().trim();
		}
		return currentSlug;
	}

	private String getActiveEpisodeTaskId() {
		return DongflixDownloadManager.computeTaskId(
			getCurrentTitleForDownload(),
			getCurrentEpisodeLabelForDownload()
		);
	}

	private void initDownloadButtonRing() {
		if (btnActionDownload == null) return;
		downloadActionProgressRing = findViewById(R.id.downloadActionProgressRing);
		imageActionDownloadView = findViewById(R.id.imageActionDownload);
		textActionDownloadView = findViewById(R.id.textActionDownload);

		if (downloadActionProgressRing != null) {
			final float d = getResources().getDisplayMetrics().density;
			downloadActionProgressRing.setMax(100);
			downloadActionProgressRing.setProgressDrawable(new Drawable() {
				private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
				private final Paint fgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
				private final RectF oval = new RectF();

				{
					bgPaint.setColor(Color.parseColor("#263B82F6"));
					bgPaint.setStyle(Paint.Style.STROKE);
					bgPaint.setStrokeWidth(2.2f * d);

					fgPaint.setColor(Color.parseColor("#3B82F6"));
					fgPaint.setStyle(Paint.Style.STROKE);
					fgPaint.setStrokeWidth(2.4f * d);
					fgPaint.setStrokeCap(Paint.Cap.ROUND);
				}

				@Override
				public void draw(@NonNull Canvas canvas) {
					Rect b = getBounds();
					if (b.width() <= 0 || b.height() <= 0) return;
					float pad = 1.2f * d;
					float radius = b.height() * 0.5f;
					oval.set(b.left + pad, b.top + pad, b.right - pad, b.bottom - pad);
					canvas.drawRoundRect(oval, radius, radius, bgPaint);

					int max = Math.max(1, downloadActionProgressRing.getMax());
					int cur = Math.max(0, Math.min(max, downloadActionProgressRing.getProgress()));
					if (cur > 0) {
						Path path = new Path();
						path.addRoundRect(oval, radius, radius, Path.Direction.CW);
						PathMeasure pm = new PathMeasure(path, false);
						float totalLen = pm.getLength();
						Path subPath = new Path();
						pm.getSegment(0f, totalLen * (cur / (float) max), subPath, true);
						canvas.drawPath(subPath, fgPaint);
					}
				}

				@Override public void setAlpha(int alpha) { bgPaint.setAlpha(alpha); fgPaint.setAlpha(alpha); }
				@Override public void setColorFilter(ColorFilter cf) { fgPaint.setColorFilter(cf); }
				@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
			});
		}

		if (downloadProgressReceiver == null) {
			downloadProgressReceiver = new BroadcastReceiver() {
				@Override
				public void onReceive(Context context, Intent intent) {
					if (intent == null || isFinishing() || isDestroyed()) return;
					if (!DongflixDownloadManager.ACTION_DOWNLOAD_PROGRESS.equals(intent.getAction())) return;
					String updatedTaskId = intent.getStringExtra("task_id");
					if (updatedTaskId != null && updatedTaskId.equals(getActiveEpisodeTaskId())) {
						refreshDownloadButtonForCurrentEpisode();
					}
				}
			};
		}
	}

	private void refreshDownloadButtonForCurrentEpisode() {
		if (btnActionDownload == null) return;
		if (downloadActionProgressRing == null && findViewById(R.id.downloadActionProgressRing) != null) {
			initDownloadButtonRing();
		}

		String activeTaskId = getActiveEpisodeTaskId();
		HashMap<String, Object> task = DongflixDownloadManager.getInstance().getTaskById(this, activeTaskId);
		String status = (task != null && task.get("status") != null) ? String.valueOf(task.get("status")) : "";
		int progress = (task != null && task.get("progress") != null) ? (int) parseLongSafe(task.get("progress"), 0L) : 0;

		if ("downloading".equals(status)) {
			btnActionDownload.setEnabled(false);
			btnActionDownload.setClickable(false);
			btnActionDownload.setAlpha(0.75f);
			if (downloadActionProgressRing != null) {
				downloadActionProgressRing.setVisibility(View.VISIBLE);
				downloadActionProgressRing.setProgress(Math.max(2, Math.min(100, progress)));
				downloadActionProgressRing.invalidate();
			}
			if (imageActionDownloadView != null) {
				imageActionDownloadView.clearColorFilter();
			}
			if (textActionDownloadView != null) {
				textActionDownloadView.setText(progress + "%");
				textActionDownloadView.setTextColor(Color.parseColor("#9CA3AF"));
			}
			if (downloadActionProgressRing != null) {
				btnActionDownload.post(new Runnable() {
					@Override
					public void run() {
						if (btnActionDownload == null || downloadActionProgressRing == null) return;
						int w = btnActionDownload.getWidth();
						int h = btnActionDownload.getHeight();
						if (w > 0 && h > 0) {
							ViewGroup.LayoutParams lp = downloadActionProgressRing.getLayoutParams();
							if (lp != null && (lp.width != w || lp.height != h)) {
								lp.width = w;
								lp.height = h;
								downloadActionProgressRing.setLayoutParams(lp);
							}
						}
					}
				});
			}
		} else if ("completed".equals(status)) {
			btnActionDownload.setEnabled(false);
			btnActionDownload.setClickable(false);
			btnActionDownload.setAlpha(0.55f);
			if (downloadActionProgressRing != null) {
				downloadActionProgressRing.setVisibility(View.GONE);
				downloadActionProgressRing.setProgress(100);
			}
			if (imageActionDownloadView != null) {
				int checkId = getResources().getIdentifier("ic_check", "drawable", getPackageName());
				if (checkId != 0) {
					imageActionDownloadView.setImageResource(checkId);
				} else {
					imageActionDownloadView.setImageResource(android.R.drawable.checkbox_on_background);
				}
				imageActionDownloadView.setColorFilter(Color.parseColor("#6B7280"), PorterDuff.Mode.SRC_IN);
			}
			if (textActionDownloadView != null) {
				textActionDownloadView.setText("Downloaded");
				textActionDownloadView.setTextColor(Color.parseColor("#6B7280"));
			}
		} else {
			btnActionDownload.setEnabled(true);
			btnActionDownload.setClickable(true);
			btnActionDownload.setAlpha(1.0f);
			if (downloadActionProgressRing != null) {
				downloadActionProgressRing.setVisibility(View.GONE);
				downloadActionProgressRing.setProgress(0);
			}
			if (imageActionDownloadView != null) {
				int dlId = getResources().getIdentifier("ic_download", "drawable", getPackageName());
				if (dlId != 0) {
					imageActionDownloadView.setImageResource(dlId);
				}
				imageActionDownloadView.clearColorFilter();
			}
			if (textActionDownloadView != null) {
				textActionDownloadView.setText("Download");
				textActionDownloadView.setTextColor(Color.parseColor("#E5E7EB"));
			}
		}
	}
	private String getReporterEmail() {
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user != null && user.getEmail() != null && !user.getEmail().trim().isEmpty()) {
			return user.getEmail().trim();
		}
		return "Anonim / Belum Login";
	}

	public void showReportBottomSheet() {
		final Dialog[] dialogHolder = new Dialog[1];
		final float d = getResources().getDisplayMetrics().density;

		final String[] reasons = new String[]{
			"Konten tidak bisa dibuka / Link Rusak",
			"Konten tidak layak untuk ditampilkan",
			"DMCA Owner",
			"Lainnya"
		};
		final int[] selectedIdx = new int[]{0};

		final BottomSheetDialog sheet = new BottomSheetDialog(this);
		if (sheet.getWindow() != null) {
			sheet.getWindow().setSoftInputMode(
				WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
				| WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
			);
		}

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (12 * d), (int) (18 * d), (int) (22 * d));

		GradientDrawable sheetBg = new GradientDrawable();
		sheetBg.setColor(Color.parseColor("#111318"));
		sheetBg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0f, 0f, 0f, 0f});
		root.setBackground(sheetBg);

		View handle = new View(this);
		LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams((int) (38 * d), (int) (4 * d));
		handleLp.gravity = Gravity.CENTER_HORIZONTAL;
		handleLp.bottomMargin = (int) (12 * d);
		handle.setLayoutParams(handleLp);
		GradientDrawable handleBg = new GradientDrawable();
		handleBg.setColor(Color.parseColor("#1E222B"));
		handleBg.setCornerRadius(100f);
		handle.setBackground(handleBg);
		root.addView(handle);

		FrameLayout header = new FrameLayout(this);
		LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (40 * d)
		);
		headerLp.bottomMargin = (int) (10 * d);
		header.setLayoutParams(headerLp);

		TextView tvHeader = new TextView(this);
		tvHeader.setText("Lapor Episode");
		tvHeader.setTextColor(Color.WHITE);
		tvHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tvHeader.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvHeader.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.START | Gravity.CENTER_VERTICAL
		));

		TextView btnClose = new TextView(this);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.parseColor("#CBD5E1"));
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnClose.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnClose.setGravity(Gravity.CENTER);
		btnClose.setLayoutParams(new FrameLayout.LayoutParams(
			(int) (32 * d), (int) (32 * d), Gravity.END | Gravity.CENTER_VERTICAL
		));
		GradientDrawable closeBg = new GradientDrawable();
		closeBg.setShape(GradientDrawable.OVAL);
		closeBg.setColor(Color.parseColor("#111318"));
		btnClose.setBackground(closeBg);
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				sheet.dismiss();
			}
		});

		header.addView(tvHeader);
		header.addView(btnClose);
		root.addView(header);

		final ArrayList<LinearLayout> optionRows = new ArrayList<>();
		final ArrayList<TextView> checkBadges = new ArrayList<>();
		final ArrayList<TextView> labelViews = new ArrayList<>();

		final LinearLayout customBox = new LinearLayout(this);
		customBox.setOrientation(LinearLayout.VERTICAL);
		customBox.setVisibility(View.GONE);
		customBox.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
		LinearLayout.LayoutParams customBoxLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		customBoxLp.topMargin = (int) (2 * d);
		customBoxLp.bottomMargin = (int) (10 * d);
		customBox.setLayoutParams(customBoxLp);
		GradientDrawable customBoxBg = new GradientDrawable();
		customBoxBg.setColor(Color.parseColor("#111318"));
		customBoxBg.setCornerRadius(14 * d);
		customBox.setBackground(customBoxBg);

		final EditText etCustomReason = new EditText(this);
		etCustomReason.setHint("Tulis alasan laporan lainnya...");
		etCustomReason.setHintTextColor(Color.parseColor("#8E8E93"));
		etCustomReason.setTextColor(Color.WHITE);
		etCustomReason.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		etCustomReason.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		etCustomReason.setMinLines(2);
		etCustomReason.setMaxLines(4);
		etCustomReason.setBackgroundColor(Color.TRANSPARENT);
		etCustomReason.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		customBox.addView(etCustomReason);

		final Runnable refreshSelectionState = new Runnable() {
			@Override
			public void run() {
				for (int i = 0; i < optionRows.size(); i++) {
					boolean active = (i == selectedIdx[0]);
					LinearLayout row = optionRows.get(i);
					TextView badge = checkBadges.get(i);
					TextView lbl = labelViews.get(i);

					GradientDrawable rowBg = new GradientDrawable();
					rowBg.setCornerRadius(12 * d);
					rowBg.setColor(active ? Color.parseColor("#181C26") : Color.parseColor("#12141A"));
					row.setBackground(rowBg);

					lbl.setTextColor(active ? Color.WHITE : Color.parseColor("#E5E7EB"));

					if (active) {
						GradientDrawable cBg = new GradientDrawable();
						cBg.setShape(GradientDrawable.OVAL);
						cBg.setColor(Color.parseColor("#38BDF8"));
						badge.setBackground(cBg);
						badge.setText("");
						Drawable ck = getResources().getDrawable(R.drawable.ic_check).mutate();
						ck.setColorFilter(Color.parseColor("#111318"), PorterDuff.Mode.SRC_IN);
						int sz = (int) (12 * d);
						ck.setBounds(0, 0, sz, sz);
						badge.setCompoundDrawables(ck, null, null, null);
						badge.setPadding((int) (3 * d), 0, 0, 0);
					} else {
						GradientDrawable cBg = new GradientDrawable();
						cBg.setShape(GradientDrawable.OVAL);
						cBg.setColor(Color.parseColor("#1E222B"));
						badge.setBackground(cBg);
						badge.setCompoundDrawables(null, null, null, null);
						badge.setPadding(0, 0, 0, 0);
						badge.setText("");
					}
				}
				customBox.setVisibility(selectedIdx[0] == reasons.length - 1 ? View.VISIBLE : View.GONE);
			}
		};

		for (int i = 0; i < reasons.length; i++) {
			final int idx = i;
			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			row.setPadding((int) (14 * d), (int) (13 * d), (int) (14 * d), (int) (13 * d));
			LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rowLp.bottomMargin = (int) (8 * d);
			row.setLayoutParams(rowLp);

			TextView lbl = new TextView(this);
			lbl.setText(reasons[i]);
			lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			lbl.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			lbl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			TextView badge = new TextView(this);
			badge.setLayoutParams(new LinearLayout.LayoutParams((int) (20 * d), (int) (20 * d)));
			badge.setGravity(Gravity.CENTER);
			badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
			badge.setTypeface(getOutfitTypeface(), Typeface.NORMAL);

			row.addView(lbl);
			row.addView(badge);

			row.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					selectedIdx[0] = idx;
					refreshSelectionState.run();
				}
			});

			optionRows.add(row);
			checkBadges.add(badge);
			labelViews.add(lbl);
			root.addView(row);
		}

		root.addView(customBox);

		LinearLayout bottomRow = new LinearLayout(this);
		bottomRow.setOrientation(LinearLayout.HORIZONTAL);
		bottomRow.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams bRowLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		bRowLp.topMargin = (int) (6 * d);
		bottomRow.setLayoutParams(bRowLp);

		TextView btnCancel = new TextView(this);
		btnCancel.setText("Batal");
		btnCancel.setTextColor(Color.parseColor("#CBD5E1"));
		btnCancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnCancel.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnCancel.setGravity(Gravity.CENTER);
		btnCancel.setPadding(0, (int) (11 * d), 0, (int) (11 * d));
		LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		cancelLp.rightMargin = (int) (8 * d);
		btnCancel.setLayoutParams(cancelLp);
		GradientDrawable cancelBg = new GradientDrawable();
		cancelBg.setColor(Color.parseColor("#111318"));
		cancelBg.setCornerRadius(1000f);
		btnCancel.setBackground(cancelBg);
		btnCancel.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				sheet.dismiss();
			}
		});

		TextView btnSendReport = new TextView(this);
		btnSendReport.setText("Lapor");
		btnSendReport.setTextColor(Color.WHITE);
		btnSendReport.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnSendReport.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnSendReport.setGravity(Gravity.CENTER);
		btnSendReport.setPadding(0, (int) (11 * d), 0, (int) (11 * d));
		LinearLayout.LayoutParams sendLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		sendLp.leftMargin = (int) (8 * d);
		btnSendReport.setLayoutParams(sendLp);
		GradientDrawable sendBg = new GradientDrawable();
		sendBg.setColor(Color.parseColor("#2563EB"));
		sendBg.setCornerRadius(1000f);
		btnSendReport.setBackground(sendBg);
		btnSendReport.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				String chosenReason = reasons[selectedIdx[0]];
				String extraNote = etCustomReason.getText().toString().trim();
				if (selectedIdx[0] == reasons.length - 1 && extraNote.isEmpty()) {
					DongflixToast.show(WatchActivity.this, "Silakan tulis alasan laporan terlebih dahulu");
					return;
				}
				sheet.dismiss();
				sendReportToTelegramBot(chosenReason, extraNote);
			}
		});

		bottomRow.addView(btnCancel);
		bottomRow.addView(btnSendReport);
		root.addView(bottomRow);

		refreshSelectionState.run();
		dialogHolder[0] = sheet;
		sheet.setContentView(root);
		sheet.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override
			public void onShow(DialogInterface dialog) {
				FrameLayout bottomSheet = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (bottomSheet != null) {
					bottomSheet.setBackgroundColor(Color.TRANSPARENT);
					bottomSheet.setBackgroundTintList(null);
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
						bottomSheet.setElevation(0f);
					}
					BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
					behavior.setSkipCollapsed(true);
					behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
				}
			}
		});
		sheet.show();
	}

	private void dispatchTelegramMessage(final String fullMessage) {
		DongflixToast.show(this, "Mengirim laporan...");
		TelegramReportHelper.sendMessage(this, fullMessage, new TelegramReportHelper.ReportCallback() {
			@Override
			public void onResult(boolean sent) {
				if (isFinishing() || isDestroyed()) return;
				DongflixToast.show(
					WatchActivity.this,
					sent ? "Laporan berhasil dikirim" : "Gagal mengirim laporan, coba lagi"
				);
			}
		});
	}

	private void sendReportToTelegramBot(final String reason, final String extraNote) {
		final String reporterEmail = getReporterEmail();
		final String titleStr = getCurrentTitleForDownload();
		final String epStr = getCurrentEpisodeLabelForDownload();
		final String serverStr = (textActionServer != null && !textActionServer.getText().toString().trim().isEmpty())
			? textActionServer.getText().toString().trim()
			: "DF Server";
		final String urlStr = (currentPlayingUrl != null && !currentPlayingUrl.trim().isEmpty())
			? currentPlayingUrl.trim()
			: (currentEpisodeServerUrls != null && selectedServerIndex >= 0 && selectedServerIndex < currentEpisodeServerUrls.size()
				? currentEpisodeServerUrls.get(selectedServerIndex) : "-");

		final StringBuilder msg = new StringBuilder();
		msg.append("LAPORAN EPISODE DONGFLIX\n\n");
		msg.append("Email Pelapor: ").append(reporterEmail).append("\n");
		msg.append("Judul: ").append(titleStr).append("\n");
		msg.append("Slug: ").append(currentSlug.isEmpty() ? "-" : currentSlug).append("\n");
		msg.append("Episode: ").append(epStr).append("\n");
		msg.append("Server: ").append(serverStr).append("\n");
		msg.append("Alasan: ").append(reason).append("\n");
		if (!extraNote.isEmpty()) {
			msg.append("Detail: ").append(extraNote).append("\n");
		}
		if (!urlStr.isEmpty() && !"-".equals(urlStr)) {
			msg.append("URL: ").append(urlStr);
		}

		dispatchTelegramMessage(msg.toString());
	}

	private void sendCommentReportToTelegramBot(
		final String commentId,
		final String authorName,
		final String authorEmail,
		final String commentText,
		final String stickerUrl
	) {
		final String reporterEmail = getReporterEmail();
		final String titleStr = getCurrentTitleForDownload();

		final StringBuilder msg = new StringBuilder();
		msg.append("LAPORAN KOMENTAR DONGFLIX\n\n");
		msg.append("Email Pelapor: ").append(reporterEmail).append("\n");
		msg.append("Judul Donghua: ").append(titleStr).append("\n");
		msg.append("Slug: ").append(currentSlug.isEmpty() ? "-" : currentSlug).append("\n");
		msg.append("ID Komentar: ").append(commentId.isEmpty() ? "-" : commentId).append("\n");
		msg.append("Penulis Komentar: ").append(authorName == null || authorName.isEmpty() ? "-" : authorName).append("\n");
		msg.append("Email Penulis: ").append(authorEmail == null || authorEmail.isEmpty() ? "-" : authorEmail).append("\n");
		msg.append("Isi Komentar: ").append(commentText == null || commentText.trim().isEmpty() ? "(Hanya Stiker)" : commentText.trim());
		if (stickerUrl != null && !stickerUrl.trim().isEmpty()) {
			msg.append("\nStiker: ").append(stickerUrl.trim());
		}

		dispatchTelegramMessage(msg.toString());
	}

	private Drawable createActionMenuIcon(final int type, final int iconColor, final float strokePx) {
		return new Drawable() {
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

			@Override
			public void draw(@NonNull Canvas canvas) {
				Rect b = getBounds();
				float w = b.width();
				float h = b.height();
				if (w <= 0 || h <= 0) return;
				float l = b.left;
				float t = b.top;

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
				} else if (type == 1) {
					path.reset();
					path.moveTo(l + w * 0.28f, t + h * 0.72f);
					path.lineTo(l + w * 0.32f, t + h * 0.56f);
					path.lineTo(l + w * 0.64f, t + h * 0.24f);
					path.lineTo(l + w * 0.76f, t + h * 0.36f);
					path.lineTo(l + w * 0.44f, t + h * 0.68f);
					path.close();
					canvas.drawPath(path, strokePaint);
				} else if (type == 2) {
					float r = w * 0.08f;
					RectF backRect = new RectF(l + w * 0.26f, t + h * 0.24f, l + w * 0.62f, t + h * 0.62f);
					canvas.drawRoundRect(backRect, r, r, strokePaint);
					RectF frontRect = new RectF(l + w * 0.38f, t + h * 0.36f, l + w * 0.74f, t + h * 0.74f);
					canvas.drawRoundRect(frontRect, r, r, strokePaint);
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
					RectF body = new RectF(l + w * 0.32f, t + h * 0.32f, l + w * 0.68f, t + h * 0.75f);
					canvas.drawRoundRect(body, w * 0.07f, w * 0.07f, strokePaint);
					canvas.drawLine(l + w * 0.44f, t + h * 0.43f, l + w * 0.44f, t + h * 0.64f, strokePaint);
					canvas.drawLine(l + w * 0.56f, t + h * 0.43f, l + w * 0.56f, t + h * 0.64f, strokePaint);
				}
			}

			@Override public void setAlpha(int alpha) { strokePaint.setAlpha(alpha); fillPaint.setAlpha(alpha); }
			@Override public void setColorFilter(ColorFilter colorFilter) { strokePaint.setColorFilter(colorFilter); fillPaint.setColorFilter(colorFilter); }
			@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
		};
	}

	private LinearLayout buildChatStyleActionRow(
		String labelText,
		int textColor,
		int badgeBgColor,
		int iconType,
		int iconColor,
		float d
	) {
		LinearLayout row = new LinearLayout(this);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding((int) (16 * d), (int) (13 * d), (int) (16 * d), (int) (13 * d));
		row.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		ImageView iconView = new ImageView(this);
		LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams((int) (34 * d), (int) (34 * d));
		iconLp.rightMargin = (int) (14 * d);
		iconView.setLayoutParams(iconLp);
		GradientDrawable badgeBg = new GradientDrawable();
		badgeBg.setCornerRadius(10 * d);
		badgeBg.setColor(badgeBgColor);
		iconView.setBackground(badgeBg);
		iconView.setImageDrawable(createActionMenuIcon(iconType, iconColor, Math.max(1.7f, 1.6f * d)));

		TextView tvLabel = new TextView(this);
		tvLabel.setText(labelText);
		tvLabel.setTextColor(textColor);
		tvLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvLabel.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvLabel.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		row.addView(iconView);
		row.addView(tvLabel);
		return row;
	}

	private void showDeleteCommentConfirmDialog(final String commentId) {
		if (commentId == null || commentId.trim().isEmpty() || currentSlug.isEmpty()) return;
		float d = getResources().getDisplayMetrics().density;

		final Dialog dialog = new Dialog(this);
		dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding((int) (20 * d), (int) (20 * d), (int) (20 * d), (int) (18 * d));

		GradientDrawable cardBg = new GradientDrawable();
		cardBg.setColor(Color.parseColor("#12141A"));
		cardBg.setCornerRadius(20 * d);
		card.setBackground(cardBg);

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Hapus komentar?");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		card.addView(tvTitle);

		TextView tvDesc = new TextView(this);
		tvDesc.setText("Komentar yang dihapus tidak dapat dikembalikan.");
		tvDesc.setTextColor(Color.parseColor("#94A3B8"));
		tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvDesc.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		descLp.topMargin = (int) (6 * d);
		descLp.bottomMargin = (int) (20 * d);
		tvDesc.setLayoutParams(descLp);
		card.addView(tvDesc);

		LinearLayout btnRow = new LinearLayout(this);
		btnRow.setOrientation(LinearLayout.HORIZONTAL);
		btnRow.setGravity(Gravity.END);
		btnRow.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));

		TextView btnCancel = new TextView(this);
		btnCancel.setText("Batal");
		btnCancel.setTextColor(Color.parseColor("#CBD5E1"));
		btnCancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnCancel.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnCancel.setGravity(Gravity.CENTER);
		btnCancel.setPadding((int) (18 * d), (int) (10 * d), (int) (18 * d), (int) (10 * d));
		LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		cancelLp.rightMargin = (int) (10 * d);
		btnCancel.setLayoutParams(cancelLp);
		GradientDrawable cancelBg = new GradientDrawable();
		cancelBg.setColor(Color.parseColor("#181C26"));
		cancelBg.setCornerRadius(100f);
		btnCancel.setBackground(cancelBg);
		btnCancel.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { dialog.dismiss(); }
		});

		TextView btnConfirmDelete = new TextView(this);
		btnConfirmDelete.setText("Hapus");
		btnConfirmDelete.setTextColor(Color.WHITE);
		btnConfirmDelete.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnConfirmDelete.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnConfirmDelete.setGravity(Gravity.CENTER);
		btnConfirmDelete.setPadding((int) (20 * d), (int) (10 * d), (int) (20 * d), (int) (10 * d));
		GradientDrawable delBg = new GradientDrawable();
		delBg.setColor(Color.parseColor("#DC2626"));
		delBg.setCornerRadius(100f);
		btnConfirmDelete.setBackground(delBg);
		btnConfirmDelete.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				String cleanKey = getSanitizedSlugKey();
				FirebaseDatabase.getInstance(FIREBASE_DB_URL)
					.getReference("comments")
					.child(cleanKey)
					.child(commentId)
					.removeValue();
				dialog.dismiss();
			}
		});

		btnRow.addView(btnCancel);
		btnRow.addView(btnConfirmDelete);
		card.addView(btnRow);

		dialog.setContentView(card);
		Window win = dialog.getWindow();
		if (win != null) {
			win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
			int screenW = getResources().getDisplayMetrics().widthPixels;
			int dialogW = isLandscapeOrFullscreen()
				? Math.min((int) (360 * d), screenW - (int) (48 * d))
				: Math.min((int) (340 * d), screenW - (int) (36 * d));
			win.setLayout(dialogW, ViewGroup.LayoutParams.WRAP_CONTENT);
		}
		dialog.show();
	}

	private void showCommentLongPressSheet(
		final String commentId,
		final String threadParentId,
		final String ownerEmail,
		final String ownerUid,
		final String authorName,
		final String mentionHandle,
		final String commentText,
		final String stickerUrl,
		final OnCommentActionListener actionListener
	) {
		final float d = getResources().getDisplayMetrics().density;
		final BottomSheetDialog sheet = new BottomSheetDialog(this);

		FirebaseUser curUser = FirebaseAuth.getInstance().getCurrentUser();
		String curEmail = (curUser != null && curUser.getEmail() != null) ? curUser.getEmail().trim() : "";
		String curUid = (curUser != null && curUser.getUid() != null) ? curUser.getUid().trim() : "";

		HashMap<String, String> curProf = resolveUserProfile(curEmail, curUid);
		boolean isAdminUser = isUserAdmin(curProf, curEmail);
		boolean isOwnComment = false;
		if (curUser != null) {
			if (!ownerEmail.isEmpty() && curEmail.equalsIgnoreCase(ownerEmail.trim())) {
				isOwnComment = true;
			} else if (!ownerUid.isEmpty() && curUid.equals(ownerUid.trim())) {
				isOwnComment = true;
			}
		}

		final String targetUserKey = sanitizeUserKey(ownerEmail, ownerUid);
		final boolean isStickerOnly = (commentText == null || commentText.trim().isEmpty())
			&& (stickerUrl != null && !stickerUrl.trim().isEmpty());

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (18 * d));

		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111318"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0f, 0f, 0f, 0f});
		root.setBackground(bg);

		View handle = new View(this);
		LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams((int) (36 * d), (int) (4 * d));
		handleLp.gravity = Gravity.CENTER_HORIZONTAL;
		handleLp.bottomMargin = (int) (14 * d);
		handle.setLayoutParams(handleLp);
		GradientDrawable handleBg = new GradientDrawable();
		handleBg.setColor(Color.parseColor("#1E222B"));
		handleBg.setCornerRadius(100f);
		handle.setBackground(handleBg);
		root.addView(handle);

		LinearLayout mainCard = new LinearLayout(this);
		mainCard.setOrientation(LinearLayout.VERTICAL);
		mainCard.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		GradientDrawable mainCardBg = new GradientDrawable();
		mainCardBg.setColor(Color.parseColor("#12141A"));
		mainCardBg.setCornerRadius(16 * d);
		mainCard.setBackground(mainCardBg);

		int visibleRowCount = 0;

		LinearLayout rowReply = buildChatStyleActionRow(
			"Balas",
			Color.WHITE,
			Color.parseColor("#1C2538"),
			0,
			Color.parseColor("#60A5FA"),
			d
		);
		rowReply.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				sheet.dismiss();
				if (actionListener != null) {
					actionListener.onReplyRequested(threadParentId, targetUserKey, mentionHandle);
				}
			}
		});
		mainCard.addView(rowReply);
		visibleRowCount++;

		if (isOwnComment && !isStickerOnly) {
			View divEdit = new View(this);
			LinearLayout.LayoutParams divEditLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d))
			);
			divEditLp.setMargins((int) (16 * d), 0, (int) (16 * d), 0);
			divEdit.setLayoutParams(divEditLp);
			divEdit.setBackgroundColor(Color.parseColor("#1A1E28"));
			mainCard.addView(divEdit);

			LinearLayout rowEdit = buildChatStyleActionRow(
				"Edit komentar",
				Color.WHITE,
				Color.parseColor("#1C2538"),
				1,
				Color.parseColor("#60A5FA"),
				d
			);
			rowEdit.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					sheet.dismiss();
					if (actionListener != null) {
						actionListener.onEditRequested(commentId, commentText);
					}
				}
			});
			mainCard.addView(rowEdit);
			visibleRowCount++;
		}

		if (!isStickerOnly && commentText != null && !commentText.trim().isEmpty()) {
			if (visibleRowCount > 0) {
				View divCopy = new View(this);
				LinearLayout.LayoutParams divCopyLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d))
				);
				divCopyLp.setMargins((int) (16 * d), 0, (int) (16 * d), 0);
				divCopy.setLayoutParams(divCopyLp);
				divCopy.setBackgroundColor(Color.parseColor("#1A1E28"));
				mainCard.addView(divCopy);
			}

			LinearLayout rowCopy = buildChatStyleActionRow(
				"Salin komentar",
				Color.WHITE,
				Color.parseColor("#1C2538"),
				2,
				Color.parseColor("#60A5FA"),
				d
			);
			rowCopy.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					sheet.dismiss();
					ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
					if (cm != null) {
						cm.setPrimaryClip(ClipData.newPlainText("komentar", commentText));
						DongflixToast.show(WatchActivity.this, "Komentar disalin");
					}
				}
			});
			mainCard.addView(rowCopy);
			visibleRowCount++;
		}

		if (!isOwnComment) {
			if (visibleRowCount > 0) {
				View divReport = new View(this);
				LinearLayout.LayoutParams divReportLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d))
				);
				divReportLp.setMargins((int) (16 * d), 0, (int) (16 * d), 0);
				divReport.setLayoutParams(divReportLp);
				divReport.setBackgroundColor(Color.parseColor("#1A1E28"));
				mainCard.addView(divReport);
			}

			LinearLayout rowReport = buildChatStyleActionRow(
				"Laporkan komentar",
				Color.WHITE,
				Color.parseColor("#2B2314"),
				3,
				Color.parseColor("#FACC15"),
				d
			);
			rowReport.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					sheet.dismiss();
					sendCommentReportToTelegramBot(commentId, authorName, ownerEmail, commentText, stickerUrl);
				}
			});
			mainCard.addView(rowReport);
		}

		root.addView(mainCard);

		if (isOwnComment || isAdminUser) {
			LinearLayout deleteCard = buildChatStyleActionRow(
				"Hapus",
				Color.parseColor("#F87171"),
				Color.parseColor("#3B191E"),
				4,
				Color.parseColor("#F87171"),
				d
			);
			LinearLayout.LayoutParams delCardLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			delCardLp.topMargin = (int) (10 * d);
			deleteCard.setLayoutParams(delCardLp);
			GradientDrawable delCardBg = new GradientDrawable();
			delCardBg.setColor(Color.parseColor("#241216"));
			delCardBg.setCornerRadius(16 * d);
			deleteCard.setBackground(delCardBg);
			deleteCard.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					sheet.dismiss();
					showDeleteCommentConfirmDialog(commentId);
				}
			});
			root.addView(deleteCard);
		}

		sheet.setContentView(root);
		sheet.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override
			public void onShow(DialogInterface dialog) {
				FrameLayout bottomSheet = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (bottomSheet != null) {
					bottomSheet.setBackgroundColor(Color.TRANSPARENT);
					bottomSheet.setBackgroundTintList(null);
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
						bottomSheet.setElevation(0f);
					}
					BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
					behavior.setSkipCollapsed(true);
					behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
				}
			}
		});
		sheet.show();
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

	private void dispatchCommentNotifications(
		String text,
		String stickerUrl,
		String replyTargetUserKey,
		String senderName,
		String senderUsername,
		String senderEmail,
		long senderExp,
		boolean senderIsAdmin,
		long timestamp
	) {
		FirebaseDatabase db = FirebaseDatabase.getInstance(FIREBASE_DB_URL);
		String snippet = !text.isEmpty() ? text : (!stickerUrl.isEmpty() ? "[Stiker/GIF]" : "Komentar");
		String myKey = getCurrentUserKey().toLowerCase(Locale.US);
		Set<String> notifiedKeys = new HashSet<>();

		if (replyTargetUserKey != null && !replyTargetUserKey.trim().isEmpty()) {
			String normTarget = replyTargetUserKey.trim().toLowerCase(Locale.US);
			if (!normTarget.equals(myKey) && notifiedKeys.add(normTarget)) {
				pushNotificationToUser(
					db,
					replyTargetUserKey.trim(),
					"reply",
					senderName,
					senderUsername,
					senderEmail,
					senderExp,
					senderIsAdmin,
					snippet,
					timestamp
				);
			}
		}

		if (!text.isEmpty()) {
			String lowerText = text.toLowerCase(Locale.US);
			for (HashMap<String, String> prof : allUsersDirectory) {
				if (prof == null) continue;
				String uKey = prof.get("key") != null ? prof.get("key").trim() : "";
				String uEmail = prof.get("email") != null ? prof.get("email").trim().toLowerCase(Locale.US) : "";
				String targetKey = !uKey.isEmpty() ? uKey : sanitizeUserKey(uEmail, "");
				if (targetKey.isEmpty() || targetKey.equalsIgnoreCase(myKey)) continue;

				String uname = prof.get("username") != null
					? prof.get("username").trim().replaceFirst("^@", "").toLowerCase(Locale.US) : "";
				String dname = prof.get("name") != null
					? prof.get("name").trim().toLowerCase(Locale.US) : "";

				boolean tagged = (!uname.isEmpty() && lowerText.contains("@" + uname))
					|| (!dname.isEmpty() && lowerText.contains("@" + dname));

				if (tagged && notifiedKeys.add(targetKey.toLowerCase(Locale.US))) {
					pushNotificationToUser(
						db,
						targetKey,
						"mention",
						senderName,
						senderUsername,
						senderEmail,
						senderExp,
						senderIsAdmin,
						text,
						timestamp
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
		notifPayload.put("slug", currentSlug);
		notifPayload.put("episode", getCurrentEpisodeLabelForDownload());
		notifPayload.put("timestamp", timestamp);
		notifPayload.put("read", false);

		String notifId = db.getReference("notifications").child(targetUserKey).push().getKey();
		if (notifId != null) {
			db.getReference("notifications").child(targetUserKey).child(notifId).setValue(notifPayload);
		}
	}

	private Typeface getOutfitTypeface() {
		if (outfitFont != null) return outfitFont;
		outfitFont = FontHelper.getRegular(this);
		return outfitFont;
	}

	private void applyOutfitToAllViews() {
		Typeface tf = getOutfitTypeface();
		View content = getWindow().getDecorView().findViewById(android.R.id.content);
		if (content == null) return;

		Queue<View> queue = new LinkedList<>();
		queue.add(content);
		while (!queue.isEmpty()) {
			View v = queue.poll();
			if (v instanceof TextView) {
				TextView tv = (TextView) v;
				boolean isTitleBold = (tv.getId() == R.id.textJudul || tv.getId() == R.id.textview85);
				tv.setTypeface(tf, isTitleBold ? Typeface.BOLD : Typeface.NORMAL);
				if (tv.getId() == R.id.textJudul) {
					tv.setAllCaps(false);
				}
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
					tv.setLetterSpacing(-0.01f);
				}
			} else if (v instanceof ViewGroup) {
				ViewGroup vg = (ViewGroup) v;
				for (int i = 0; i < vg.getChildCount(); i++) {
					queue.add(vg.getChildAt(i));
				}
			}
		}
	}

	private Drawable resolveVectorDrawable(String resName, Drawable fallback) {
		int id = getResources().getIdentifier(resName, "drawable", getPackageName());
		if (id != 0) {
			Drawable d = ContextCompat.getDrawable(this, id);
			if (d != null) return d.mutate();
		}
		return fallback;
	}

	private Drawable createStickerSvgDrawable(final int color, final float strokePx) {
		return new Drawable() {
			private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Path path = new Path();

			{
				strokePaint.setColor(color);
				strokePaint.setStyle(Paint.Style.STROKE);
				strokePaint.setStrokeWidth(strokePx);
				strokePaint.setStrokeCap(Paint.Cap.ROUND);
				strokePaint.setStrokeJoin(Paint.Join.ROUND);

				fillPaint.setColor(color);
				fillPaint.setStyle(Paint.Style.FILL);
			}

			@Override
			public void draw(@NonNull Canvas canvas) {
				Rect b = getBounds();
				float w = b.width();
				float h = b.height();
				if (w <= 0 || h <= 0) return;

				float cx = b.exactCenterX();
				float cy = b.exactCenterY();
				float r = Math.min(w, h) * 0.40f;

				RectF oval = new RectF(cx - r, cy - r, cx + r, cy + r);
				path.reset();
				path.addArc(oval, 90f, 270f);
				path.lineTo(cx + r, cy);
				path.quadTo(cx, cy, cx, cy + r);
				canvas.drawPath(path, strokePaint);

				path.reset();
				path.moveTo(cx, cy + r);
				path.lineTo(cx + r, cy);
				canvas.drawPath(path, strokePaint);

				float eyeR = Math.max(1.5f, r * 0.11f);
				canvas.drawCircle(cx - r * 0.34f, cy - r * 0.18f, eyeR, fillPaint);
				canvas.drawCircle(cx + r * 0.24f, cy - r * 0.28f, eyeR, fillPaint);

				RectF smileRect = new RectF(cx - r * 0.42f, cy - r * 0.22f, cx + r * 0.32f, cy + r * 0.36f);
				canvas.drawArc(smileRect, 25f, 120f, false, strokePaint);
			}

			@Override public void setAlpha(int alpha) { strokePaint.setAlpha(alpha); fillPaint.setAlpha(alpha); }
			@Override public void setColorFilter(ColorFilter colorFilter) { strokePaint.setColorFilter(colorFilter); fillPaint.setColorFilter(colorFilter); }
			@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
		};
	}

	private Drawable createSendSvgDrawable(final int color, final float strokePx) {
		return new Drawable() {
			private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Path path = new Path();

			{
				paint.setColor(color);
				paint.setStyle(Paint.Style.STROKE);
				paint.setStrokeWidth(strokePx);
				paint.setStrokeCap(Paint.Cap.ROUND);
				paint.setStrokeJoin(Paint.Join.ROUND);
			}

			@Override
			public void draw(@NonNull Canvas canvas) {
				Rect b = getBounds();
				float w = b.width();
				float h = b.height();
				if (w <= 0 || h <= 0) return;

				float p = Math.min(w, h) * 0.18f;
				float x1 = b.left + p;
				float y1 = b.top + p;
				float x2 = b.right - p;
				float y2 = b.bottom - p;
				float midX = b.exactCenterX();
				float midY = b.exactCenterY();

				path.reset();
				path.moveTo(x2, y1);
				path.lineTo(midX + (w * 0.12f), y2);
				path.lineTo(midX - (w * 0.04f), midY + (h * 0.04f));
				path.lineTo(x1, midY - (h * 0.12f));
				path.close();

				path.moveTo(x2, y1);
				path.lineTo(midX - (w * 0.04f), midY + (h * 0.04f));
				canvas.drawPath(path, paint);
			}

			@Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
			@Override public void setColorFilter(ColorFilter colorFilter) { paint.setColorFilter(colorFilter); }
			@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
		};
	}

	private String formatRelativeOrDateTime(long ts) {
		if (ts <= 0L) return "Baru saja";
		long now = System.currentTimeMillis();
		long diffMs = now - ts;
		if (diffMs < 60_000L) {
			return "Baru saja";
		}
		long minutes = diffMs / 60_000L;
		if (minutes < 60L) {
			return minutes + " menit yang lalu";
		}
		long hours = diffMs / 3_600_000L;
		if (hours < 24L) {
			return hours + " jam yang lalu";
		}
		long days = diffMs / 86_400_000L;
		if (days <= 7L) {
			return days + " hari yang lalu";
		}

		Calendar commentCal = Calendar.getInstance();
		commentCal.setTimeInMillis(ts);
		Calendar nowCal = Calendar.getInstance();
		nowCal.setTimeInMillis(now);

		int month = commentCal.get(Calendar.MONTH) + 1;
		int day = commentCal.get(Calendar.DAY_OF_MONTH);
		if (commentCal.get(Calendar.YEAR) != nowCal.get(Calendar.YEAR)) {
			int year2 = commentCal.get(Calendar.YEAR) % 100;
			return String.format(Locale.US, "%d-%d-%02d", month, day, year2);
		}
		return String.format(Locale.US, "%d-%d", month, day);
	}

	private String sanitizeUserKey(String email, String uid) {
		if (email != null && !email.trim().isEmpty()) {
			return email.trim().toLowerCase(Locale.US).replace(".", ",");
		}
		return uid != null ? uid.trim() : "";
	}

	private String getCurrentUserKey() {
		FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
		if (user == null) return "";
		return sanitizeUserKey(user.getEmail(), user.getUid());
	}

	private int calculateLevel(long expVal) {
		if (expVal <= 0L) return 1;
		return (int) ((expVal - 1L) / 1000L) + 1;
	}

	private void addExpToCurrentUser(final long amount) {
		final String key = getCurrentUserKey();
		if (key.isEmpty() || amount <= 0L) return;

		final String todayDate = DailyEventHelper.getTodayDate();
		DatabaseReference userRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("users")
			.child(key);

		userRef.runTransaction(new Transaction.Handler() {
			@NonNull
			@Override
			public Transaction.Result doTransaction(@NonNull MutableData currentData) {
				long cur = parseLongSafe(currentData.child("exp").getValue(), 0L);
				currentData.child("exp").setValue(cur + amount);

				Object dObj = currentData.child("expTodayDate").getValue();
				String savedDate = dObj != null ? dObj.toString().trim() : "";
				long curToday = todayDate.equals(savedDate) ? parseLongSafe(currentData.child("expToday").getValue(), 0L) : 0L;
				currentData.child("expTodayDate").setValue(todayDate);
				currentData.child("expToday").setValue(curToday + amount);
				return Transaction.success(currentData);
			}

			@Override
			public void onComplete(DatabaseError error, boolean committed, DataSnapshot currentData) {
				if (committed && currentData != null) {
					long updatedExp = parseLongSafe(currentData.child("exp").getValue(), 0L);
					HashMap<String, String> prof = userProfileMap.get(key);
					if (prof != null) {
						prof.put("exp", String.valueOf(updatedExp));
						if (activeCommentSheetAdapter != null) activeCommentSheetAdapter.notifyDataSetChanged();
					}
				}
			}
		});
	}

	private boolean isUserAdmin(HashMap<String, String> prof, String email) {
		if (prof != null) {
			String st = prof.get("status");
			if (st != null && !st.trim().isEmpty()) {
				return "admin".equalsIgnoreCase(st.trim());
			}
		}
		return email != null && !email.trim().isEmpty() && ADMIN_EMAIL.equalsIgnoreCase(email.trim());
	}

	private final java.util.HashSet<String> pendingUserProfileKeys = new java.util.HashSet<>();
	private final java.util.HashSet<String> missingUserProfileKeys = new java.util.HashSet<>();

	private void ensureUserProfileLoaded(final String rawKey) {
		if (rawKey == null || rawKey.trim().isEmpty()) return;
		final String key = rawKey.trim();
		if (userProfileMap.containsKey(key) || pendingUserProfileKeys.contains(key) || missingUserProfileKeys.contains(key)) {
			return;
		}
		pendingUserProfileKeys.add(key);
		FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users").child(key)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot child) {
					pendingUserProfileKeys.remove(key);
					if (isFinishing() || isDestroyed()) return;
					if (!child.exists()) {
						missingUserProfileKeys.add(key);
						return;
					}
					String email = child.child("email").getValue() != null ? child.child("email").getValue().toString().trim() : "";
					String username = child.child("username").getValue() != null ? child.child("username").getValue().toString().trim() : "";
					String name = child.child("name").getValue() != null ? child.child("name").getValue().toString().trim() : "";
					String photo = child.child("photoURL").getValue() != null ? child.child("photoURL").getValue().toString().trim() : "";
					String frame = child.child("avatarFrame").getValue() != null ? child.child("avatarFrame").getValue().toString().trim() : "";
					String status = child.child("status").getValue() != null ? child.child("status").getValue().toString().trim() : "";
					long exp = parseLongSafe(child.child("exp").getValue(), 0L);

					String fallbackUser = !username.isEmpty() ? username
						: (!email.isEmpty() && email.contains("@") ? email.substring(0, email.indexOf("@")) : key);
					String displayName = !name.isEmpty() ? name : fallbackUser;

					HashMap<String, String> profile = new HashMap<>();
					profile.put("key", key);
					profile.put("email", email.toLowerCase(Locale.US));
					profile.put("username", fallbackUser);
					profile.put("name", displayName);
					profile.put("photoURL", photo);
					profile.put("avatarFrame", frame);
					profile.put("status", status);
					profile.put("exp", String.valueOf(exp));
					profile.put("isDonatur", Boolean.TRUE.equals(child.child("isDonatur").getValue(Boolean.class)) ? "true" : "false");
					profile.put("nameColor", child.child("nameColor").getValue() != null ? child.child("nameColor").getValue().toString().trim() : "");
					profile.put("nameFont", child.child("nameFont").getValue() != null ? child.child("nameFont").getValue().toString().trim() : "");

					userProfileMap.put(key, profile);
					if (!email.isEmpty()) userProfileMap.put(email.toLowerCase(Locale.US).replace(".", ","), profile);
					String uidVal = child.child("uid").getValue() != null ? child.child("uid").getValue().toString().trim() : "";
					if (!uidVal.isEmpty()) userProfileMap.put(uidVal, profile);

					if (activeCommentSheetAdapter != null) {
						activeCommentSheetAdapter.notifyDataSetChanged();
					}
				}

				@Override
				public void onCancelled(@NonNull DatabaseError error) {
					pendingUserProfileKeys.remove(key);
				}
			});
	}

	private void loadUsersAndStickersFromFirebase() {
		DongflixPlayerManager uMgr = DongflixPlayerManager.getInstance();
		if (isResumingFromMiniPlayer && !uMgr.cachedStickerList.isEmpty()) {
			stickerList.clear();
			stickerList.addAll(uMgr.cachedStickerList);
			if (!uMgr.cachedUserProfileMap.isEmpty()) {
				userProfileMap.putAll(uMgr.cachedUserProfileMap);
			}
			return;
		}

		DatabaseReference rootDb = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference();
		FirebaseUser curU = FirebaseAuth.getInstance().getCurrentUser();
		if (curU != null) {
			String curKey = sanitizeUserKey(curU.getEmail(), curU.getUid());
			if (!curKey.isEmpty()) ensureUserProfileLoaded(curKey);
		}

		stickerList.clear();
		Collections.addAll(stickerList, DEFAULT_STICKERS);

		rootDb.child("stickers").addListenerForSingleValueEvent(new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snap) {
				if (snap.exists()) {
					ArrayList<String> loaded = new ArrayList<>();
					for (DataSnapshot child : snap.getChildren()) {
						Object val = child.getValue();
						if (val instanceof String && !val.toString().trim().isEmpty()) {
							loaded.add(val.toString().trim());
						} else if (val instanceof Map) {
							Map<?, ?> m = (Map<?, ?>) val;
							Object u = m.get("url") != null ? m.get("url") : (m.get("link") != null ? m.get("link") : m.get("image"));
							if (u != null && !u.toString().trim().isEmpty()) {
								loaded.add(u.toString().trim());
							}
						}
					}
					if (!loaded.isEmpty()) {
						stickerList.clear();
						stickerList.addAll(loaded);
						DongflixPlayerManager pm = DongflixPlayerManager.getInstance();
						pm.cachedStickerList.clear();
						pm.cachedStickerList.addAll(loaded);
					}
				}
			}

			@Override public void onCancelled(@NonNull DatabaseError error) {}
		});
	}

	private HashMap<String, String> resolveUserProfile(String email, String uid) {
		String key = sanitizeUserKey(email, uid);
		if (!key.isEmpty() && userProfileMap.containsKey(key)) {
			return userProfileMap.get(key);
		}
		if (uid != null && !uid.trim().isEmpty() && userProfileMap.containsKey(uid.trim())) {
			return userProfileMap.get(uid.trim());
		}
		if (!key.isEmpty()) {
			ensureUserProfileLoaded(key);
		}
		HashMap<String, String> fallback = new HashMap<>();
		String derived = (email != null && email.contains("@")) ? email.substring(0, email.indexOf("@")) : "User";
		fallback.put("email", email != null ? email.toLowerCase(Locale.US) : "");
		fallback.put("username", derived);
		fallback.put("name", derived);
		fallback.put("photoURL", "");
		fallback.put("avatarFrame", "");
		fallback.put("exp", "0");
		return fallback;
	}

	private void bindAvatarOrInitial(ImageView avatarView, TextView initialView, String photoUrl, String displayName) {
		String initial = (displayName != null && !displayName.trim().isEmpty())
			? displayName.trim().substring(0, 1).toUpperCase(Locale.US)
			: "U";

		if (photoUrl != null && !photoUrl.trim().isEmpty()) {
			if (avatarView != null) {
				avatarView.setVisibility(View.VISIBLE);
				avatarView.clearColorFilter();
				avatarView.setPadding(0, 0, 0, 0);
				if (!isFinishing() && !isDestroyed()) {
					DongflixStickerPanelHelper.loadCircularAvatar(WatchActivity.this, photoUrl.trim(), avatarView, R.drawable.ic_profile);
				}
			}
			if (initialView != null) initialView.setVisibility(View.GONE);
		} else {
			if (avatarView != null) avatarView.setVisibility(View.GONE);
			if (initialView != null) {
				initialView.setVisibility(View.VISIBLE);
				initialView.setText(initial);
				GradientDrawable circle = new GradientDrawable();
				circle.setShape(GradientDrawable.OVAL);
				circle.setColor(Color.parseColor("#252934"));
				initialView.setBackground(circle);
			}
		}
	}

	private void loadWatchHistoryFromFirebase() {
		String userKey = getCurrentUserKey();
		if (userKey.isEmpty() || currentSlug.isEmpty()) {
			historyLoaded = true;
			tryStartEpisodeFromHistoryIfReady();
			return;
		}

		if (playerHandler == null) {
			playerHandler = new Handler(Looper.getMainLooper());
		}
		playerHandler.postDelayed(new Runnable() {
			@Override
			public void run() {
				if (!historyLoaded && !isFinishing() && !isDestroyed()) {
					historyLoaded = true;
					tryStartEpisodeFromHistoryIfReady();
				}
			}
		}, 1200L);

		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("user_history")
			.child(userKey)
			.child(currentSlug)
			.addListenerForSingleValueEvent(new ValueEventListener() {
				@Override
				public void onDataChange(@NonNull DataSnapshot snap) {
					if (isFinishing() || isDestroyed()) return;
					boolean hadHistory = false;
					if (snap.exists()) {
						hadHistory = true;
						Object epObj = snap.child("episode").getValue();
						pendingHistoryEpisode = epObj != null ? epObj.toString().trim() : "";
						pendingHistoryEpisodeIndex = (int) parseLongSafe(snap.child("episodeIndex").getValue(), -1L);
						pendingHistoryPositionMs = parseLongSafe(snap.child("positionMs").getValue(), 0L);
						if (pendingHistoryPositionMs <= 0L) {
							pendingHistoryPositionMs = parseLongSafe(snap.child("currentTime").getValue(), 0L) * 1000L;
						}
					}
					boolean alreadyStarted = initialEpisodeStarted;
					historyLoaded = true;
					if (!alreadyStarted) {
						tryStartEpisodeFromHistoryIfReady();
					} else if (hadHistory && !isResumingFromMiniPlayer && episodeList != null && !episodeList.isEmpty()) {
						int histIdx = resolveHistoryEpisodeIndex();
						int resumeMs = (pendingHistoryPositionMs > 0L && pendingHistoryPositionMs < Integer.MAX_VALUE)
							? (int) pendingHistoryPositionMs : 0;
						if (histIdx >= 0 && histIdx != currentEpisodeIndex) {
							playEpisodeByIndex(histIdx, resumeMs);
						}
					}
				}

				@Override
				public void onCancelled(@NonNull DatabaseError error) {
					historyLoaded = true;
					tryStartEpisodeFromHistoryIfReady();
				}
			});
	}

	private int resolveHistoryEpisodeIndex() {
		if (episodeList == null || episodeList.isEmpty()) return 0;
		if (pendingHistoryEpisodeIndex >= 0 && pendingHistoryEpisodeIndex < episodeList.size()) {
			return pendingHistoryEpisodeIndex;
		}
		if (!pendingHistoryEpisode.isEmpty()) {
			String cleanTarget = pendingHistoryEpisode.replaceAll("(?i)^ep(isode)?\\s*", "").trim();
			for (int i = 0; i < episodeList.size(); i++) {
				HashMap<String, Object> item = episodeList.get(i);
				String epVal = item.get("episode") != null
					? item.get("episode").toString().replaceAll("(?i)^ep(isode)?\\s*", "").trim()
					: "";
				if (!cleanTarget.isEmpty() && cleanTarget.equalsIgnoreCase(epVal)) {
					return i;
				}
			}
		}
		return 0;
	}

	private void tryStartEpisodeFromHistoryIfReady() {
		if (!historyLoaded || initialEpisodeStarted || isResumingFromMiniPlayer) return;
		if (episodeList == null || episodeList.isEmpty()) return;

		initialEpisodeStarted = true;
		int targetIdx = resolveHistoryEpisodeIndex();

		int resumeMs = (pendingHistoryPositionMs > 0L && pendingHistoryPositionMs < Integer.MAX_VALUE)
			? (int) pendingHistoryPositionMs : 0;

		playEpisodeByIndex(targetIdx, resumeMs);
	}

	private boolean isPlaceholderTitle(String t) {
		if (t == null) return true;
		String s = t.trim().toLowerCase(Locale.US);
		return s.isEmpty()
			|| "null".equals(s)
			|| "dongflix".equals(s)
			|| s.startsWith("loading")
			|| s.startsWith("memuat");
	}

	private void saveWatchHistoryToFirebase(int posMs, int durMs, boolean force) {
		long now = System.currentTimeMillis();
		if (!force && (now - lastHistorySyncMs) < 5000L) return;

		String userKey = getCurrentUserKey();
		if (userKey.isEmpty() || currentSlug.isEmpty()) return;

		lastHistorySyncMs = now;
		String epLabel = String.valueOf(currentEpisodeIndex + 1);
		if (episodeList != null && currentEpisodeIndex >= 0 && currentEpisodeIndex < episodeList.size()) {
			Object epObj = episodeList.get(currentEpisodeIndex).get("episode");
			if (epObj != null && !epObj.toString().trim().isEmpty()) {
				epLabel = epObj.toString().replace("Ep ", "").replace("Eps ", "").trim();
			}
		}

		long safePos = Math.max(0L, posMs);
		long safeDur = Math.max(0L, durMs);
		long posMin = safePos / 60000L;
		long posSec = (safePos / 1000L) % 60L;
		String remainingText = safeDur > safePos
			? String.format(Locale.US, "Menit %02d:%02d • Sisa %d mnt", posMin, posSec, Math.max(1L, (safeDur - safePos) / 60000L))
			: String.format(Locale.US, "Terakhir di %02d:%02d", posMin, posSec);

		String rawDetail = detailTitle != null ? detailTitle.trim() : "";
		String rawText = textJudul != null && textJudul.getText() != null ? textJudul.getText().toString().trim() : "";
		DongflixPlayerManager hMgr = DongflixPlayerManager.getInstance();
		String mgrTitle = (currentSlug.equals(hMgr.cachedDetailSlug) && hMgr.cachedDetailTitle != null) ? hMgr.cachedDetailTitle.trim() : "";
		if (mgrTitle.isEmpty() && currentSlug.equals(hMgr.activeSlug) && hMgr.activeTitle != null) {
			mgrTitle = hMgr.activeTitle.trim();
		}
		String titleToSave = "";
		if (!isPlaceholderTitle(rawDetail)) titleToSave = rawDetail;
		else if (!isPlaceholderTitle(mgrTitle)) titleToSave = mgrTitle;
		else if (!isPlaceholderTitle(rawText)) titleToSave = rawText;

		String coverToSave = detailCover != null ? detailCover.trim() : "";
		if (coverToSave.isEmpty() && currentSlug.equals(hMgr.cachedDetailSlug) && hMgr.cachedDetailCover != null) {
			coverToSave = hMgr.cachedDetailCover.trim();
		}
		if (coverToSave.isEmpty() && currentSlug.equals(hMgr.activeSlug) && hMgr.activeCoverUrl != null) {
			coverToSave = hMgr.activeCoverUrl.trim();
		}

		// If the video & details haven't loaded yet, don't create/overwrite history with empty fields
		if (titleToSave.isEmpty() && coverToSave.isEmpty() && safePos <= 0L && safeDur <= 0L) {
			return;
		}

		Map<String, Object> data = new HashMap<>();
		data.put("slug", currentSlug);
		if (!titleToSave.isEmpty()) {
			data.put("title", titleToSave);
		}
		if (!coverToSave.isEmpty()) {
			data.put("cover", coverToSave);
		}
		data.put("episode", epLabel);
		data.put("episodeIndex", currentEpisodeIndex);
		data.put("positionMs", safePos);
		data.put("durationMs", safeDur);
		data.put("remainingText", remainingText);
		data.put("updatedAt", now);

		FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("user_history")
			.child(userKey)
			.child(currentSlug)
			.updateChildren(data);

		// Akumulasi total & harian waktu tonton untuk Leaderboard Watch
		try {
			if (mediaPlayer != null && mediaPlayer.isPlaying()) {
				DailyEventHelper.recordDonghuaWatch(currentSlug);
				long nowMs = System.currentTimeMillis();
				if (lastWatchAccumulateMs == 0L) {
					lastWatchAccumulateMs = nowMs;
				} else {
					long deltaMs = nowMs - lastWatchAccumulateMs;
					if (deltaMs >= 10000L) {
						lastWatchAccumulateMs = nowMs;
						final long clampedDelta = Math.min(deltaMs, 60000L);
						final String todayStr = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new java.util.Date(nowMs));
						final DatabaseReference userRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
							.getReference("users")
							.child(userKey);
						Map<String, Object> wUpdates = new HashMap<>();
						wUpdates.put("watchTotalMs", com.google.firebase.database.ServerValue.increment(clampedDelta));
						userRef.updateChildren(wUpdates);
						userRef.child("watchTodayDate").addListenerForSingleValueEvent(new ValueEventListener() {
							@Override
							public void onDataChange(@NonNull DataSnapshot s) {
								String prevDate = s.getValue() != null ? s.getValue().toString() : "";
								if (todayStr.equals(prevDate)) {
									userRef.child("watchTodayMs").setValue(com.google.firebase.database.ServerValue.increment(clampedDelta));
								} else {
									Map<String, Object> resetDay = new HashMap<>();
									resetDay.put("watchTodayDate", todayStr);
									resetDay.put("watchTodayMs", clampedDelta);
									userRef.updateChildren(resetDay);
								}
							}
							@Override public void onCancelled(@NonNull DatabaseError e) {}
						});
					}
				}
			}
		} catch (Exception ignored) {}
	}

	private long parseLongSafe(Object val, long fallback) {
		if (val == null) return fallback;
		if (val instanceof Number) return ((Number) val).longValue();
		try {
			return Long.parseLong(val.toString().trim());
		} catch (Exception e) {
			return fallback;
		}
	}

	private void startBackgroundDownloadForCurrentEpisode() {
		String activeTaskId = getActiveEpisodeTaskId();
		HashMap<String, Object> existing = DongflixDownloadManager.getInstance().getTaskById(this, activeTaskId);
		if (existing != null) {
			String st = String.valueOf(existing.get("status"));
			if ("downloading".equals(st)) {
				DongflixToast.show(this, "Episode ini sedang diunduh");
				refreshDownloadButtonForCurrentEpisode();
				return;
			}
			if ("completed".equals(st)) {
				refreshDownloadButtonForCurrentEpisode();
				return;
			}
		}

		if (currentPlayingUrl == null || currentPlayingUrl.trim().isEmpty()) {
			DongflixToast.show(this, "Stream video belum siap untuk diunduh");
			return;
		}

		// Tampilkan dialog pilih resolusi sebelum mengunduh (simpan juga judul & thumbnail)
		final ArrayList<String> dlLabels = new ArrayList<>();
		final ArrayList<String> dlUrls = new ArrayList<>();
		if (qualityNames != null && qualityUrls != null && !qualityNames.isEmpty() && qualityNames.size() == qualityUrls.size()) {
			for (int i = 0; i < qualityNames.size(); i++) {
				String qn = qualityNames.get(i) != null ? qualityNames.get(i).trim() : "";
				String qu = qualityUrls.get(i) != null ? qualityUrls.get(i).trim() : "";
				if (qu.isEmpty() || "Auto".equalsIgnoreCase(qn)) continue;
				dlLabels.add(qn);
				dlUrls.add(qu);
			}
		}
		if (dlUrls.isEmpty()) {
			String curLabel = (qualityNames != null && selectedQualityIndex >= 0 && selectedQualityIndex < qualityNames.size())
				? qualityNames.get(selectedQualityIndex) : "Kualitas Saat Ini";
			dlLabels.add(curLabel);
			dlUrls.add(currentPlayingUrl.trim());
		}

		final BottomSheetDialog sheet = new BottomSheetDialog(this);
		float d = getResources().getDisplayMetrics().density;
		int accent = ThemeAccentHelper.getPrimaryColor(this);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (14 * d), (int) (18 * d), (int) (24 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#11141C"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(bg);

		View handle = new View(this);
		LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams((int) (40 * d), (int) (4 * d));
		hLp.gravity = Gravity.CENTER_HORIZONTAL;
		hLp.bottomMargin = (int) (14 * d);
		handle.setLayoutParams(hLp);
		GradientDrawable hBg = new GradientDrawable();
		hBg.setColor(Color.parseColor("#334155"));
		hBg.setCornerRadius(999f);
		handle.setBackground(hBg);
		root.addView(handle);

		TextView tvHead = new TextView(this);
		tvHead.setText("Pilih Resolusi Unduhan");
		tvHead.setTextColor(Color.WHITE);
		tvHead.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
		tvHead.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		root.addView(tvHead);

		TextView tvSub = new TextView(this);
		tvSub.setText(getCurrentTitleForDownload() + " • " + getCurrentEpisodeLabelForDownload());
		tvSub.setTextColor(Color.parseColor("#94A3B8"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		subLp.topMargin = (int) (4 * d);
		subLp.bottomMargin = (int) (14 * d);
		tvSub.setLayoutParams(subLp);
		root.addView(tvSub);

		for (int i = 0; i < dlLabels.size(); i++) {
			final String resLabel = dlLabels.get(i);
			final String resUrl = dlUrls.get(i);
			LinearLayout opt = new LinearLayout(this);
			opt.setOrientation(LinearLayout.HORIZONTAL);
			opt.setGravity(Gravity.CENTER_VERTICAL);
			opt.setPadding((int) (14 * d), (int) (13 * d), (int) (14 * d), (int) (13 * d));
			LinearLayout.LayoutParams oLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			oLp.bottomMargin = (int) (8 * d);
			opt.setLayoutParams(oLp);
			GradientDrawable oBg = new GradientDrawable();
			oBg.setColor(Color.parseColor("#181C26"));
			oBg.setCornerRadius(12 * d);
			oBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#14FFFFFF"));
			opt.setBackground(oBg);

			ImageView ivDl = new ImageView(this);
			LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
			icLp.rightMargin = (int) (12 * d);
			ivDl.setLayoutParams(icLp);
			ivDl.setImageResource(R.drawable.ic_download);
			ivDl.setColorFilter(accent, PorterDuff.Mode.SRC_IN);

			TextView tvRes = new TextView(this);
			tvRes.setText(resLabel);
			tvRes.setTextColor(Color.WHITE);
			tvRes.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			tvRes.setTypeface(FontHelper.getSemiBold(this), Typeface.NORMAL);
			tvRes.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			opt.addView(ivDl);
			opt.addView(tvRes);
			opt.setOnClickListener(new View.OnClickListener() {
				@Override public void onClick(View v) {
					sheet.dismiss();
					DongflixToast.show(WatchActivity.this, "Mengunduh (" + resLabel + ") di latar belakang");
					DongflixDownloadManager.getInstance().startDownload(
						WatchActivity.this,
						getCurrentTitleForDownload(),
						getCurrentEpisodeLabelForDownload(),
						resUrl,
						currentSlug,
						currentStreamReferer,
						dmSessionCookie,
						detailCover
					);
					refreshDownloadButtonForCurrentEpisode();
				}
			});
			root.addView(opt);
		}

		sheet.setContentView(root);
		View bs = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
		if (bs != null) bs.setBackgroundColor(Color.TRANSPARENT);
		sheet.show();
	}

	private void applyShapeRipple(View v, float cornerRadiusDp, int fillColor, int strokeColor) {
		if (v == null) return;
		float d = getResources().getDisplayMetrics().density;
		GradientDrawable content = new GradientDrawable();
		if (cornerRadiusDp < 0f) {
			content.setShape(GradientDrawable.OVAL);
		} else {
			content.setShape(GradientDrawable.RECTANGLE);
			content.setCornerRadius(cornerRadiusDp * d);
		}
		content.setColor(fillColor);
		if (strokeColor != 0) {
			content.setStroke(Math.max(1, (int) (1 * d)), strokeColor);
		}
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			GradientDrawable mask = new GradientDrawable();
			if (cornerRadiusDp < 0f) {
				mask.setShape(GradientDrawable.OVAL);
			} else {
				mask.setShape(GradientDrawable.RECTANGLE);
				mask.setCornerRadius(cornerRadiusDp * d);
			}
			mask.setColor(Color.WHITE);
			android.content.res.ColorStateList rippleColor = android.content.res.ColorStateList.valueOf(Color.parseColor("#33FFFFFF"));
			v.setBackground(new android.graphics.drawable.RippleDrawable(rippleColor, content, mask));
		} else {
			v.setBackground(content);
		}
	}

	private void clearCommentInputFocus() {
		View focused = getCurrentFocus();
		if (focused != null) focused.clearFocus();
		if (rootWatchView != null) rootWatchView.requestFocus();
		if (floatingCommentBar != null) {
			View et = floatingCommentBar.findViewWithTag("inline_comment_input");
			if (et != null) et.clearFocus();
		}
		try {
			InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
			if (imm != null && getWindow() != null && getWindow().getDecorView() != null) {
				imm.hideSoftInputFromWindow(getWindow().getDecorView().getWindowToken(), 0);
			}
		} catch (Exception ignored) {}
	}

	private void setupCommentSection() {
		setupInlineCommentsSection();
		attachCommentsListener();
	}

	private void setupInlineCommentsSection() {
		LinearLayout inlineBox = findViewById(R.id.inlineCommentsContainer);
		floatingCommentBar = findViewById(R.id.floatingCommentBar);
		if (inlineBox == null) return;
		inlineBox.removeAllViews();
		if (floatingCommentBar != null) floatingCommentBar.removeAllViews();
		final float d = getResources().getDisplayMetrics().density;

		// Header row: "Komentar (15)" on left + "Terbaru v" dropdown pill on right
		LinearLayout headerRow = new LinearLayout(this);
		headerRow.setOrientation(LinearLayout.HORIZONTAL);
		headerRow.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams hrLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		hrLp.topMargin = (int) (14 * d);
		hrLp.bottomMargin = (int) (6 * d);
		headerRow.setLayoutParams(hrLp);

		inlineCommentHeaderTitle = new TextView(this);
		inlineCommentHeaderTitle.setText("Komentar (0)");
		inlineCommentHeaderTitle.setTextColor(Color.WHITE);
		inlineCommentHeaderTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
		inlineCommentHeaderTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			inlineCommentHeaderTitle.setFontFeatureSettings("tnum");
		}
		inlineCommentHeaderTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		headerRow.addView(inlineCommentHeaderTitle);

		final LinearLayout sortPill = new LinearLayout(this);
		sortPill.setOrientation(LinearLayout.HORIZONTAL);
		sortPill.setGravity(Gravity.CENTER_VERTICAL);
		sortPill.setPadding((int) (13 * d), (int) (7 * d), (int) (11 * d), (int) (7 * d));
		applyShapeRipple(sortPill, 100f, Color.parseColor("#12141A"), Color.parseColor("#24FFFFFF"));

		final TextView tvSortLabel = new TextView(this);
		tvSortLabel.setText(sortCommentsNewestFirst ? "Terbaru" : "Terlama");
		tvSortLabel.setTextColor(Color.parseColor("#E2E8F0"));
		tvSortLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvSortLabel.setTypeface(FontHelper.getMedium(this));
		sortPill.addView(tvSortLabel);

		ImageView ivSortChevron = new ImageView(this);
		LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams((int) (13 * d), (int) (13 * d));
		scLp.leftMargin = (int) (5 * d);
		ivSortChevron.setLayoutParams(scLp);
		ivSortChevron.setImageResource(R.drawable.ic_chevron_down);
		ivSortChevron.setColorFilter(Color.parseColor("#CBD5E1"), PorterDuff.Mode.SRC_IN);
		sortPill.addView(ivSortChevron);

		sortPill.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				LinearLayout menuCard = new LinearLayout(WatchActivity.this);
				menuCard.setOrientation(LinearLayout.VERTICAL);
				menuCard.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
				GradientDrawable mcBg = new GradientDrawable();
				mcBg.setColor(Color.parseColor("#141822"));
				mcBg.setCornerRadius(14 * d);
				mcBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#26FFFFFF"));
				menuCard.setBackground(mcBg);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
					menuCard.setElevation(14 * d);
				}

				final android.widget.PopupWindow pw = new android.widget.PopupWindow(
					menuCard,
					(int) (144 * d),
					ViewGroup.LayoutParams.WRAP_CONTENT,
					true
				);
				pw.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
				pw.setOutsideTouchable(true);

				final String[] opts = {"Terbaru", "Terlama"};
				for (int i = 0; i < opts.length; i++) {
					final boolean pickNewest = (i == 0);
					final boolean active = (sortCommentsNewestFirst == pickNewest);
					LinearLayout row = new LinearLayout(WatchActivity.this);
					row.setOrientation(LinearLayout.HORIZONTAL);
					row.setGravity(Gravity.CENTER_VERTICAL);
					row.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
					applyShapeRipple(row, 10f, active ? Color.parseColor("#1E293B") : Color.TRANSPARENT, 0);

					TextView tvOpt = new TextView(WatchActivity.this);
					tvOpt.setText(opts[i]);
					tvOpt.setTextColor(active ? Color.parseColor("#38BDF8") : Color.parseColor("#E2E8F0"));
					tvOpt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
					tvOpt.setTypeface(active ? FontHelper.getBold(WatchActivity.this) : FontHelper.getMedium(WatchActivity.this));
					tvOpt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
					row.addView(tvOpt);

					if (active) {
						ImageView ivCheck = new ImageView(WatchActivity.this);
						ivCheck.setLayoutParams(new LinearLayout.LayoutParams((int) (16 * d), (int) (16 * d)));
						ivCheck.setImageResource(R.drawable.ic_check);
						ivCheck.setColorFilter(Color.parseColor("#38BDF8"), PorterDuff.Mode.SRC_IN);
						row.addView(ivCheck);
					}

					row.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							pw.dismiss();
							sortCommentsNewestFirst = pickNewest;
							tvSortLabel.setText(sortCommentsNewestFirst ? "Terbaru" : "Terlama");
							Collections.sort(mainCommentList, new Comparator<HashMap<String, Object>>() {
								@Override public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
									long tA = parseLongSafe(a.get("timestamp"), 0L);
									long tB = parseLongSafe(b.get("timestamp"), 0L);
									return sortCommentsNewestFirst ? Long.compare(tB, tA) : Long.compare(tA, tB);
								}
							});
							if (activeCommentSheetAdapter != null) activeCommentSheetAdapter.notifyDataSetChanged();
						}
					});
					menuCard.addView(row);
				}

				pw.showAsDropDown(sortPill, -(int) (44 * d), (int) (6 * d));
			}
		});
		headerRow.addView(sortPill);
		inlineBox.addView(headerRow);

		commentSkeletonHelper = new SkeletonPlaceholderHelper();
		commentSkeletonView = commentSkeletonHelper.createListSkeleton(this, 3, true);
		commentSkeletonView.setPadding(0, (int) (8 * d), 0, (int) (8 * d));
		commentSkeletonView.setVisibility(isCommentsLoading ? View.VISIBLE : View.GONE);
		inlineBox.addView(commentSkeletonView);
		if (isCommentsLoading) commentSkeletonHelper.start();

		emptyCommentStateView = new LinearLayout(this);
		emptyCommentStateView.setOrientation(LinearLayout.VERTICAL);
		emptyCommentStateView.setGravity(Gravity.CENTER);
		emptyCommentStateView.setPadding((int) (16 * d), (int) (34 * d), (int) (16 * d), (int) (34 * d));
		emptyCommentStateView.setVisibility(!isCommentsLoading && mainCommentList.isEmpty() ? View.VISIBLE : View.GONE);

		ImageView ivEmptyChat = new ImageView(this);
		ivEmptyChat.setLayoutParams(new LinearLayout.LayoutParams((int) (42 * d), (int) (42 * d)));
		ivEmptyChat.setImageResource(R.drawable.ic_chat);
		ivEmptyChat.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);
		emptyCommentStateView.addView(ivEmptyChat);

		TextView tvEmptyTitle = new TextView(this);
		tvEmptyTitle.setText("Belum ada komentar.");
		tvEmptyTitle.setTextColor(Color.WHITE);
		tvEmptyTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		tvEmptyTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		LinearLayout.LayoutParams etTitleLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		etTitleLp.topMargin = (int) (10 * d);
		tvEmptyTitle.setLayoutParams(etTitleLp);
		emptyCommentStateView.addView(tvEmptyTitle);

		TextView tvEmptySub = new TextView(this);
		tvEmptySub.setText("Jadilah yang pertama!");
		tvEmptySub.setTextColor(Color.parseColor("#94A3B8"));
		tvEmptySub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvEmptySub.setTypeface(FontHelper.getRegular(this));
		LinearLayout.LayoutParams etSubLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		etSubLp.topMargin = (int) (4 * d);
		tvEmptySub.setLayoutParams(etSubLp);
		emptyCommentStateView.addView(tvEmptySub);

		inlineBox.addView(emptyCommentStateView);

		final RecyclerView rvComments = new RecyclerView(this);
		rvComments.setLayoutManager(new LinearLayoutManager(this));
		rvComments.setNestedScrollingEnabled(false);
		rvComments.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		rvComments.setPadding(0, (int) (4 * d), 0, (int) (18 * d));

		final String[] selectedStickerUrl = {""};
		final String[] activeReplyParentId = {""};
		final String[] activeReplyTargetUserKey = {""};
		final String[] activeEditCommentId = {""};

		final ImageView ivStickerPreview = new ImageView(this);
		final FrameLayout stickerPreviewBox = new FrameLayout(this);
		stickerPreviewBox.setVisibility(View.GONE);
		LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams((int) (60 * d), (int) (60 * d));
		spLp.leftMargin = (int) (14 * d);
		spLp.topMargin = (int) (6 * d);
		spLp.bottomMargin = (int) (2 * d);
		stickerPreviewBox.setLayoutParams(spLp);
		ivStickerPreview.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		ivStickerPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);

		TextView btnRemoveSticker = new TextView(this);
		btnRemoveSticker.setText("✕");
		btnRemoveSticker.setTextColor(Color.WHITE);
		btnRemoveSticker.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
		btnRemoveSticker.setGravity(Gravity.CENTER);
		applyShapeRipple(btnRemoveSticker, -1f, Color.parseColor("#EF4444"), 0);
		btnRemoveSticker.setLayoutParams(new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.TOP | Gravity.END));
		stickerPreviewBox.addView(ivStickerPreview);
		stickerPreviewBox.addView(btnRemoveSticker);

		final LinearLayout replyBanner = new LinearLayout(this);
		replyBanner.setOrientation(LinearLayout.HORIZONTAL);
		replyBanner.setGravity(Gravity.CENTER_VERTICAL);
		replyBanner.setVisibility(View.GONE);
		replyBanner.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
		LinearLayout.LayoutParams rbLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		rbLp.leftMargin = (int) (12 * d);
		rbLp.rightMargin = (int) (12 * d);
		rbLp.topMargin = (int) (6 * d);
		replyBanner.setLayoutParams(rbLp);
		GradientDrawable rbBg = new GradientDrawable();
		rbBg.setColor(Color.parseColor("#141822"));
		rbBg.setCornerRadius(10 * d);
		replyBanner.setBackground(rbBg);

		final TextView tvReplyBanner = new TextView(this);
		tvReplyBanner.setTextColor(Color.parseColor("#38BDF8"));
		tvReplyBanner.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvReplyBanner.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		TextView btnCancelReply = new TextView(this);
		btnCancelReply.setText("✕");
		btnCancelReply.setTextColor(Color.parseColor("#94A3B8"));
		btnCancelReply.setPadding((int) (8 * d), (int) (2 * d), (int) (4 * d), (int) (2 * d));
		applyShapeRipple(btnCancelReply, -1f, Color.TRANSPARENT, 0);
		replyBanner.addView(tvReplyBanner);
		replyBanner.addView(btnCancelReply);

		final EditText etInput = new EditText(this);
		etInput.setTag("inline_comment_input");
		etInput.setHint("Tulis komentar...");
		etInput.setHintTextColor(Color.parseColor("#8E8E93"));
		etInput.setTextColor(Color.WHITE);
		etInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		etInput.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		etInput.setMaxLines(3);
		etInput.setBackgroundColor(Color.TRANSPARENT);
		etInput.setPadding((int) (16 * d), (int) (11 * d), (int) (8 * d), (int) (11 * d));
		etInput.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		final ImageView btnSticker = new ImageView(this);
		LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d));
		stLp.rightMargin = (int) (6 * d);
		btnSticker.setLayoutParams(stLp);
		btnSticker.setPadding((int) (7 * d), (int) (7 * d), (int) (7 * d), (int) (7 * d));
		btnSticker.setImageResource(R.drawable.ic_sticker);
		btnSticker.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);
		applyShapeRipple(btnSticker, -1f, Color.TRANSPARENT, 0);

		final ImageView btnSendIcon = new ImageView(this);
		LinearLayout.LayoutParams sndLp = new LinearLayout.LayoutParams((int) (42 * d), (int) (42 * d));
		sndLp.leftMargin = (int) (8 * d);
		btnSendIcon.setLayoutParams(sndLp);
		btnSendIcon.setPadding((int) (10 * d), (int) (10 * d), (int) (10 * d), (int) (10 * d));
		btnSendIcon.setImageResource(R.drawable.ic_send);
		btnSendIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		applyShapeRipple(btnSendIcon, -1f, Color.parseColor("#2563EB"), 0);
		btnSendIcon.setVisibility(View.GONE);

		final Runnable updateSendVisibility = new Runnable() {
			@Override public void run() {
				boolean hasText = etInput.getText() != null && etInput.getText().toString().trim().length() > 0;
				boolean hasSticker = selectedStickerUrl[0] != null && !selectedStickerUrl[0].isEmpty();
				btnSendIcon.setVisibility((hasText || hasSticker) ? View.VISIBLE : View.GONE);
			}
		};

		etInput.addTextChangedListener(new android.text.TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) {
				updateSendVisibility.run();
			}
			@Override public void afterTextChanged(android.text.Editable s) {}
		});

		LinearLayout inputRow = new LinearLayout(this);
		inputRow.setOrientation(LinearLayout.HORIZONTAL);
		inputRow.setGravity(Gravity.CENTER_VERTICAL);
		inputRow.setPadding((int) (14 * d), (int) (8 * d), (int) (14 * d), (int) (10 * d));
		LinearLayout inputPill = new LinearLayout(this);
		inputPill.setOrientation(LinearLayout.HORIZONTAL);
		inputPill.setGravity(Gravity.CENTER_VERTICAL);
		inputPill.setMinimumHeight((int) (46 * d));
		inputPill.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		GradientDrawable ipBg = new GradientDrawable();
		ipBg.setColor(Color.parseColor("#1A1E29"));
		ipBg.setCornerRadius(100f);
		inputPill.setBackground(ipBg);
		inputPill.addView(etInput);
		inputPill.addView(btnSticker);
		inputRow.addView(inputPill);
		inputRow.addView(btnSendIcon);

		btnRemoveSticker.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				selectedStickerUrl[0] = "";
				stickerPreviewBox.setVisibility(View.GONE);
				updateSendVisibility.run();
			}
		});
		btnCancelReply.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				activeReplyParentId[0] = "";
				activeReplyTargetUserKey[0] = "";
				activeEditCommentId[0] = "";
				btnSticker.setVisibility(View.VISIBLE);
				replyBanner.setVisibility(View.GONE);
				etInput.setText("");
				updateSendVisibility.run();
			}
		});
		final DongflixStickerPanelHelper.StickerPanel inlineStickerPanel = new DongflixStickerPanelHelper.StickerPanel(
			this,
			new DongflixStickerPanelHelper.OnStickerSelectedListener() {
				@Override public void onStickerSelected(String url) {
					selectedStickerUrl[0] = url;
					stickerPreviewBox.setVisibility(View.VISIBLE);
					Glide.with(WatchActivity.this).load(url).into(ivStickerPreview);
					updateSendVisibility.run();
				}
			},
			null
		);
		activeInlineStickerPanel = inlineStickerPanel;
		activeInlineStickerBtn = btnSticker;
		etInput.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (inlineStickerPanel.isOpen()) {
					inlineStickerPanel.hide();
					btnSticker.setImageDrawable(resolveVectorDrawable("ic_sticker", createStickerSvgDrawable(Color.parseColor("#CBD5E1"), Math.max(1.6f, 1.5f * d))));
				}
			}
		});
		btnSticker.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
				if (inlineStickerPanel.isOpen()) {
					inlineStickerPanel.hide();
					btnSticker.setImageDrawable(resolveVectorDrawable("ic_sticker", createStickerSvgDrawable(Color.parseColor("#CBD5E1"), Math.max(1.6f, 1.5f * d))));
					etInput.requestFocus();
					if (imm != null) imm.showSoftInput(etInput, InputMethodManager.SHOW_IMPLICIT);
				} else {
					if (imm != null) imm.hideSoftInputFromWindow(etInput.getWindowToken(), 0);
					inlineStickerPanel.show();
					btnSticker.setImageResource(R.drawable.ic_keyboard);
				}
			}
		});

		activeCommentSheetAdapter = new TikTokCommentAdapter(
			mainCommentList,
			repliesByParentMap,
			new OnCommentActionListener() {
				@Override public void onReplyRequested(String threadParentId, String targetUserKey, String mentionTag) {
					activeEditCommentId[0] = "";
					btnSticker.setVisibility(View.VISIBLE);
					activeReplyParentId[0] = threadParentId;
					activeReplyTargetUserKey[0] = targetUserKey != null ? targetUserKey : "";
					replyBanner.setVisibility(View.VISIBLE);
					tvReplyBanner.setText("Balas @" + mentionTag);
					String prefix = "@" + mentionTag + " ";
					etInput.setText(prefix);
					etInput.setSelection(prefix.length());
					etInput.requestFocus();
				}
				@Override public void onEditRequested(String commentId, String oldText) {
					activeReplyParentId[0] = "";
					activeReplyTargetUserKey[0] = "";
					selectedStickerUrl[0] = "";
					stickerPreviewBox.setVisibility(View.GONE);
					btnSticker.setVisibility(View.GONE);
					activeEditCommentId[0] = commentId;
					replyBanner.setVisibility(View.VISIBLE);
					tvReplyBanner.setText("Edit komentar");
					etInput.setText(oldText != null ? oldText : "");
					etInput.setSelection(etInput.getText().length());
					etInput.requestFocus();
				}
			}
		);
		rvComments.setAdapter(activeCommentSheetAdapter);

		btnSendIcon.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				final String text = etInput.getText().toString().trim();
				final String stUrl = selectedStickerUrl[0];
				final String pId = activeReplyParentId[0];
				final String replyTargetKey = activeReplyTargetUserKey[0];
				final String editId = activeEditCommentId[0];
				if (currentSlug.isEmpty()) return;
				FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
				if (u == null) {
					DongflixToast.show(WatchActivity.this, "Silakan login untuk berkomentar");
					return;
				}
				String cleanSlugKey = getSanitizedSlugKey();
				if (!editId.isEmpty()) {
					if (text.isEmpty()) return;
					Map<String, Object> upd = new HashMap<>();
					upd.put("text", text);
					upd.put("edited", true);
					FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("comments")
						.child(cleanSlugKey).child(editId).updateChildren(upd);
					etInput.setText("");
					activeEditCommentId[0] = "";
					btnSticker.setVisibility(View.VISIBLE);
					replyBanner.setVisibility(View.GONE);
					DongflixToast.show(WatchActivity.this, "Komentar diperbarui");
					return;
				}
				if (text.isEmpty() && stUrl.isEmpty()) return;
				final HashMap<String, String> p = resolveUserProfile(u.getEmail(), u.getUid());
				final String senderEmail = u.getEmail() != null ? u.getEmail().trim() : "";
				final String senderName = p.get("name") != null ? p.get("name") : "User";
				final String senderUsername = p.get("username") != null ? p.get("username") : senderName;
				final long senderExp = parseLongSafe(p.get("exp"), 0L);
				final boolean isAdm = isUserAdmin(p, senderEmail);
				final long nowTs = System.currentTimeMillis();
				Map<String, Object> payload = new HashMap<>();
				payload.put("uid", u.getUid());
				payload.put("email", senderEmail);
				payload.put("text", text);
				payload.put("stickerUrl", stUrl);
				payload.put("timestamp", nowTs);
				payload.put("isAdmin", isAdm);
				if (!pId.isEmpty()) payload.put("parentId", pId);
				FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("comments")
					.child(cleanSlugKey).child(String.valueOf(nowTs)).setValue(payload)
					.addOnCompleteListener(new OnCompleteListener<Void>() {
						@Override public void onComplete(@NonNull Task<Void> task) {
							if (task.isSuccessful()) {
								String senderKey = !senderEmail.isEmpty() ? senderEmail.toLowerCase(Locale.US).replace(".", ",") : u.getUid();
								Map<String, Object> idx = new HashMap<>();
								idx.put("slug", cleanSlugKey);
								idx.put("text", text);
								idx.put("stickerUrl", stUrl);
								idx.put("timestamp", nowTs);
								FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("user_comments")
									.child(senderKey).child(String.valueOf(nowTs)).setValue(idx);
								dispatchCommentNotifications(text, stUrl, replyTargetKey, senderName, senderUsername, senderEmail, senderExp, isAdm, nowTs);
							}
						}
					});
				addExpToCurrentUser(500L + new java.util.Random().nextInt(100));
				DailyEventHelper.recordDonghuaComment();
				etInput.setText("");
				selectedStickerUrl[0] = "";
				activeReplyParentId[0] = "";
				activeReplyTargetUserKey[0] = "";
				stickerPreviewBox.setVisibility(View.GONE);
				replyBanner.setVisibility(View.GONE);
			}
		});

		inlineBox.addView(rvComments);
		if (floatingCommentBar != null) {
			floatingCommentBar.setBackgroundColor(Color.TRANSPARENT);
			floatingCommentBar.addView(replyBanner);
			floatingCommentBar.addView(stickerPreviewBox);
			floatingCommentBar.addView(inputRow);
			floatingCommentBar.addView(inlineStickerPanel.root);
		} else {
			inlineBox.addView(replyBanner);
			inlineBox.addView(stickerPreviewBox);
			inlineBox.addView(inputRow);
			inlineBox.addView(inlineStickerPanel.root);
		}
	}

	private void attachCommentsListener() {
		if (currentSlug.isEmpty()) {
			isCommentsLoading = false;
			if (commentSkeletonView != null) commentSkeletonView.setVisibility(View.GONE);
			if (commentSkeletonHelper != null) commentSkeletonHelper.stop();
			return;
		}
		String cleanKey = getSanitizedSlugKey();
		DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		if (isResumingFromMiniPlayer && mgr.hasCachedComments && cleanKey.equals(mgr.cachedCommentsSlug)) {
			if (!mgr.cachedUserProfileMap.isEmpty()) {
				userProfileMap.putAll(mgr.cachedUserProfileMap);
			}
			mainCommentList.clear();
			mainCommentList.addAll(mgr.cachedMainComments);
			repliesByParentMap.clear();
			for (Map.Entry<String, List<HashMap<String, Object>>> en : mgr.cachedRepliesByParent.entrySet()) {
				repliesByParentMap.put(en.getKey(), new ArrayList<>(en.getValue()));
			}
			commentLikesByCommentId.clear();
			for (Map.Entry<String, Set<String>> en : mgr.cachedCommentLikes.entrySet()) {
				commentLikesByCommentId.put(en.getKey(), new HashSet<>(en.getValue()));
			}
			int total = mgr.cachedCommentsTotalCount;
			isCommentsLoading = false;
			if (commentSkeletonView != null) commentSkeletonView.setVisibility(View.GONE);
			if (commentSkeletonHelper != null) commentSkeletonHelper.stop();
			if (textCommentCount != null) textCommentCount.setText(String.valueOf(total));
			if (inlineCommentHeaderTitle != null) inlineCommentHeaderTitle.setText("Komentar (" + total + ")");
			if (emptyCommentStateView != null) emptyCommentStateView.setVisibility(mainCommentList.isEmpty() ? View.VISIBLE : View.GONE);
			if (activeCommentSheetHeader != null) activeCommentSheetHeader.setText("Komentar " + total);
			if (activeCommentSheetAdapter != null) activeCommentSheetAdapter.notifyDataSetChanged();
			return;
		}

		detachCommentsListener();
		isCommentsLoading = true;
		if (commentSkeletonView != null) commentSkeletonView.setVisibility(View.VISIBLE);
		if (emptyCommentStateView != null) emptyCommentStateView.setVisibility(View.GONE);
		if (commentSkeletonHelper != null) commentSkeletonHelper.start();

		commentsRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
			.getReference("comments")
			.child(cleanKey);

		final String cacheKey = cleanKey;
		commentsListener = new ValueEventListener() {
			@Override
			public void onDataChange(@NonNull DataSnapshot snap) {
				if (isFinishing() || isDestroyed()) return;

				ArrayList<HashMap<String, Object>> allItems = new ArrayList<>();
				if (snap.exists()) {
					for (DataSnapshot child : snap.getChildren()) {
						Object val = child.getValue();
						if (val instanceof Map) {
							HashMap<String, Object> map = new HashMap<>();
							for (Map.Entry<?, ?> e : ((Map<?, ?>) val).entrySet()) {
								if (e.getKey() != null) map.put(e.getKey().toString(), e.getValue());
							}
							map.put("id", child.getKey());
							allItems.add(map);
						}
					}
				}

				mainCommentList.clear();
				repliesByParentMap.clear();

				for (HashMap<String, Object> item : allItems) {
					String id = item.get("id") != null ? item.get("id").toString() : "";
					String parentId = item.get("parentId") != null ? item.get("parentId").toString().trim() : "";
					if (!parentId.isEmpty() && !"null".equalsIgnoreCase(parentId) && !"undefined".equalsIgnoreCase(parentId) && !parentId.equals(id)) {
						List<HashMap<String, Object>> list = repliesByParentMap.get(parentId);
						if (list == null) {
							list = new ArrayList<>();
							repliesByParentMap.put(parentId, list);
						}
						list.add(item);
					} else {
						mainCommentList.add(item);
					}
				}

				Collections.sort(mainCommentList, new Comparator<HashMap<String, Object>>() {
					@Override
					public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
						long tA = parseLongSafe(a.get("timestamp"), 0L);
						long tB = parseLongSafe(b.get("timestamp"), 0L);
						return sortCommentsNewestFirst ? Long.compare(tB, tA) : Long.compare(tA, tB);
					}
				});

				for (List<HashMap<String, Object>> rList : repliesByParentMap.values()) {
					Collections.sort(rList, new Comparator<HashMap<String, Object>>() {
						@Override
						public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
							long tA = parseLongSafe(a.get("timestamp"), 0L);
							long tB = parseLongSafe(b.get("timestamp"), 0L);
							return Long.compare(tA, tB);
						}
					});
				}

				int total = allItems.size();
				DongflixPlayerManager pm = DongflixPlayerManager.getInstance();
				pm.cachedCommentsSlug = cacheKey;
				pm.cachedMainComments.clear();
				pm.cachedMainComments.addAll(mainCommentList);
				pm.cachedRepliesByParent.clear();
				for (Map.Entry<String, List<HashMap<String, Object>>> en : repliesByParentMap.entrySet()) {
					pm.cachedRepliesByParent.put(en.getKey(), new ArrayList<>(en.getValue()));
				}
				pm.cachedCommentsTotalCount = total;
				pm.hasCachedComments = true;

				isCommentsLoading = false;
				if (commentSkeletonView != null) commentSkeletonView.setVisibility(View.GONE);
				if (commentSkeletonHelper != null) commentSkeletonHelper.stop();
				if (textCommentCount != null) textCommentCount.setText(String.valueOf(total));
				if (inlineCommentHeaderTitle != null) inlineCommentHeaderTitle.setText("Komentar (" + total + ")");
				if (emptyCommentStateView != null) emptyCommentStateView.setVisibility(mainCommentList.isEmpty() ? View.VISIBLE : View.GONE);
				if (activeCommentSheetHeader != null) activeCommentSheetHeader.setText("Komentar " + total);
				if (activeCommentSheetAdapter != null) activeCommentSheetAdapter.notifyDataSetChanged();
			}

			@Override public void onCancelled(@NonNull DatabaseError error) {
				isCommentsLoading = false;
				if (commentSkeletonView != null) commentSkeletonView.setVisibility(View.GONE);
				if (commentSkeletonHelper != null) commentSkeletonHelper.stop();
				if (emptyCommentStateView != null) emptyCommentStateView.setVisibility(mainCommentList.isEmpty() ? View.VISIBLE : View.GONE);
			}
		};

		commentsRef.limitToLast(50).addValueEventListener(commentsListener);
		refreshCommentLikesFromSupabase(cleanKey);
	}

	private void refreshCommentLikesFromSupabase(final String videoKey) {
		FeedStorageConfig.fetchCommentLikesFromSupabase(videoKey, new FeedStorageConfig.SupabaseCommentLikesCallback() {
			@Override
			public void onSuccess(Map<String, Set<String>> likesByCommentId) {
				if (isFinishing() || isDestroyed()) return;
				commentLikesByCommentId.clear();
				if (likesByCommentId != null) {
					commentLikesByCommentId.putAll(likesByCommentId);
				}
				DongflixPlayerManager pm = DongflixPlayerManager.getInstance();
				if (videoKey.equals(pm.cachedCommentsSlug)) {
					pm.cachedCommentLikes.clear();
					for (Map.Entry<String, Set<String>> en : commentLikesByCommentId.entrySet()) {
						pm.cachedCommentLikes.put(en.getKey(), new HashSet<>(en.getValue()));
					}
				}
				if (activeCommentSheetAdapter != null) {
					activeCommentSheetAdapter.notifyDataSetChanged();
				}
			}

			@Override
			public void onError(String message) {
			}
		});
	}

	private void detachCommentsListener() {
		if (commentsRef != null && commentsListener != null) {
			commentsRef.removeEventListener(commentsListener);
		}
		if (statsRef != null && statsListener != null) {
			statsRef.removeEventListener(statsListener);
		}
		if (viewsTotalRef != null && viewsTotalListener != null) {
			viewsTotalRef.removeEventListener(viewsTotalListener);
		}
		if (favoriteRef != null && favoriteListener != null) {
			favoriteRef.removeEventListener(favoriteListener);
		}
	}

	private void openTikTokCommentSheet() {
		final float d = getResources().getDisplayMetrics().density;
		final int screenH = getResources().getDisplayMetrics().heightPixels;
		final int[] videoBottomHolder = new int[]{(int) (220 * d)};
		if (layoutPlayer != null && layoutPlayer.getHeight() > 0) {
			int[] loc = new int[2];
			layoutPlayer.getLocationOnScreen(loc);
			videoBottomHolder[0] = loc[1] + layoutPlayer.getHeight();
		}
		final int baseSheetHeight = Math.max((int) (280 * d), screenH - videoBottomHolder[0]);

		final BottomSheetDialog sheet = new BottomSheetDialog(this);
		if (sheet.getWindow() != null) {
			sheet.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
			sheet.getWindow().setSoftInputMode(
				WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
				| WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
			);
		}

		final LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, baseSheetHeight));

		GradientDrawable sheetBg = new GradientDrawable();
		sheetBg.setColor(Color.parseColor("#111318"));
		sheetBg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0f, 0f, 0f, 0f});
		root.setBackground(sheetBg);

		View handle = new View(this);
		LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams((int) (38 * d), (int) (4 * d));
		handleLp.gravity = Gravity.CENTER_HORIZONTAL;
		handleLp.topMargin = (int) (10 * d);
		handle.setLayoutParams(handleLp);
		GradientDrawable handleBg = new GradientDrawable();
		handleBg.setColor(Color.parseColor("#1E222B"));
		handleBg.setCornerRadius(100f);
		handle.setBackground(handleBg);
		root.addView(handle);

		FrameLayout header = new FrameLayout(this);
		header.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (44 * d)));
		header.setPadding((int) (16 * d), 0, (int) (12 * d), 0);

		int totalCount = 0;
		for (List<HashMap<String, Object>> r : repliesByParentMap.values()) totalCount += r.size();
		totalCount += mainCommentList.size();

		TextView tvHeader = new TextView(this);
		tvHeader.setText("Komentar " + totalCount);
		tvHeader.setTextColor(Color.WHITE);
		tvHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvHeader.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvHeader.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
		));
		activeCommentSheetHeader = tvHeader;

		TextView btnClose = new TextView(this);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.parseColor("#CBD5E1"));
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnClose.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnClose.setGravity(Gravity.CENTER);
		btnClose.setLayoutParams(new FrameLayout.LayoutParams((int) (32 * d), (int) (32 * d), Gravity.END | Gravity.CENTER_VERTICAL));
		GradientDrawable closeBg = new GradientDrawable();
		closeBg.setShape(GradientDrawable.OVAL);
		closeBg.setColor(Color.parseColor("#111318"));
		btnClose.setBackground(closeBg);
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { sheet.dismiss(); }
		});

		header.addView(tvHeader);
		header.addView(btnClose);
		root.addView(header);

		final RecyclerView rvComments = new RecyclerView(this);
		rvComments.setLayoutManager(new LinearLayoutManager(this));
		rvComments.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
		rvComments.setPadding((int) (14 * d), (int) (6 * d), (int) (14 * d), (int) (8 * d));
		rvComments.setClipToPadding(false);

		final String[] selectedStickerUrl = {""};
		final String[] activeReplyParentId = {""};
		final String[] activeReplyTargetUserKey = {""};
		final String[] activeEditCommentId = {""};

		final ImageView ivStickerPreview = new ImageView(this);
		final FrameLayout stickerPreviewBox = new FrameLayout(this);
		stickerPreviewBox.setVisibility(View.GONE);
		LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams((int) (64 * d), (int) (64 * d));
		spLp.leftMargin = (int) (54 * d);
		spLp.bottomMargin = (int) (6 * d);
		stickerPreviewBox.setLayoutParams(spLp);
		ivStickerPreview.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		ivStickerPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);

		TextView btnRemoveSticker = new TextView(this);
		btnRemoveSticker.setText("✕");
		btnRemoveSticker.setTextColor(Color.WHITE);
		btnRemoveSticker.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
		btnRemoveSticker.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnRemoveSticker.setGravity(Gravity.CENTER);
		btnRemoveSticker.setBackgroundColor(Color.parseColor("#EF4444"));
		btnRemoveSticker.setLayoutParams(new FrameLayout.LayoutParams((int) (18 * d), (int) (18 * d), Gravity.TOP | Gravity.END));
		stickerPreviewBox.addView(ivStickerPreview);
		stickerPreviewBox.addView(btnRemoveSticker);

		final LinearLayout replyBanner = new LinearLayout(this);
		replyBanner.setOrientation(LinearLayout.HORIZONTAL);
		replyBanner.setGravity(Gravity.CENTER_VERTICAL);
		replyBanner.setVisibility(View.GONE);
		replyBanner.setPadding((int) (16 * d), (int) (5 * d), (int) (16 * d), (int) (5 * d));
		replyBanner.setBackgroundColor(Color.parseColor("#12151D"));

		final TextView tvReplyBanner = new TextView(this);
		tvReplyBanner.setTextColor(Color.parseColor("#38BDF8"));
		tvReplyBanner.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		tvReplyBanner.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvReplyBanner.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		final EditText etInput = new EditText(this);
		etInput.setHint("Tambahkan komentar...");
		etInput.setHintTextColor(Color.parseColor("#8E8E93"));
		etInput.setTextColor(Color.WHITE);
		etInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		etInput.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		etInput.setMaxLines(3);
		etInput.setBackgroundColor(Color.TRANSPARENT);
		etInput.setPadding((int) (12 * d), (int) (8 * d), (int) (8 * d), (int) (8 * d));
		etInput.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		final ImageView btnSticker = new ImageView(this);
		btnSticker.setLayoutParams(new LinearLayout.LayoutParams((int) (32 * d), (int) (32 * d)));
		btnSticker.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
		btnSticker.setImageDrawable(resolveVectorDrawable("ic_sticker", createStickerSvgDrawable(Color.parseColor("#CBD5E1"), Math.max(1.6f, 1.5f * d))));
		btnSticker.setColorFilter(Color.parseColor("#CBD5E1"), PorterDuff.Mode.SRC_IN);

		TextView btnCancelReply = new TextView(this);
		btnCancelReply.setText("Batal");
		btnCancelReply.setTextColor(Color.parseColor("#94A3B8"));
		btnCancelReply.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
		btnCancelReply.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnCancelReply.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				activeReplyParentId[0] = "";
				activeReplyTargetUserKey[0] = "";
				activeEditCommentId[0] = "";
				btnSticker.setVisibility(View.VISIBLE);
				replyBanner.setVisibility(View.GONE);
				etInput.setText("");
			}
		});
		replyBanner.addView(tvReplyBanner);
		replyBanner.addView(btnCancelReply);

		activeCommentSheetAdapter = new TikTokCommentAdapter(
			mainCommentList,
			repliesByParentMap,
			new OnCommentActionListener() {
				@Override
				public void onReplyRequested(String threadParentId, String targetUserKey, String mentionTag) {
					activeEditCommentId[0] = "";
					btnSticker.setVisibility(View.VISIBLE);
					activeReplyParentId[0] = threadParentId;
					activeReplyTargetUserKey[0] = targetUserKey != null ? targetUserKey : "";
					replyBanner.setVisibility(View.VISIBLE);
					tvReplyBanner.setText("Balas @" + mentionTag);

					String prefix = "@" + mentionTag + " ";
					etInput.setText(prefix);
					etInput.setSelection(prefix.length());
					etInput.requestFocus();
					InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
					if (imm != null) imm.showSoftInput(etInput, InputMethodManager.SHOW_IMPLICIT);
				}

				@Override
				public void onEditRequested(String commentId, String oldText) {
					activeReplyParentId[0] = "";
					activeReplyTargetUserKey[0] = "";
					selectedStickerUrl[0] = "";
					stickerPreviewBox.setVisibility(View.GONE);
					btnSticker.setVisibility(View.GONE);
					activeEditCommentId[0] = commentId;
					replyBanner.setVisibility(View.VISIBLE);
					tvReplyBanner.setText("Edit komentar");

					String initialText = oldText != null ? oldText : "";
					etInput.setText(initialText);
					etInput.setSelection(initialText.length());
					etInput.requestFocus();
					InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
					if (imm != null) imm.showSoftInput(etInput, InputMethodManager.SHOW_IMPLICIT);
				}
			}
		);
		rvComments.setAdapter(activeCommentSheetAdapter);
		root.addView(rvComments);

		final RecyclerView rvMentionList = new RecyclerView(this);
		rvMentionList.setLayoutManager(new LinearLayoutManager(this));
		rvMentionList.setVisibility(View.GONE);
		LinearLayout.LayoutParams mListLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (140 * d)
		);
		mListLp.setMargins((int) (14 * d), 0, (int) (14 * d), (int) (6 * d));
		rvMentionList.setLayoutParams(mListLp);
		GradientDrawable mListBg = new GradientDrawable();
		mListBg.setColor(Color.parseColor("#12151E"));
		mListBg.setCornerRadius(14 * d);
		rvMentionList.setBackground(mListBg);
		rvMentionList.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));

		final ArrayList<HashMap<String, String>> filteredMentions = new ArrayList<>();
		final RecyclerView.Adapter<RecyclerView.ViewHolder> mentionAdapter = new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@NonNull
			@Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				LinearLayout row = new LinearLayout(parent.getContext());
				row.setOrientation(LinearLayout.HORIZONTAL);
				row.setGravity(Gravity.CENTER_VERTICAL);
				RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				lp.bottomMargin = (int) (4 * d);
				row.setLayoutParams(lp);
				row.setPadding((int) (8 * d), (int) (6 * d), (int) (10 * d), (int) (6 * d));
				GradientDrawable rBg = new GradientDrawable();
				rBg.setColor(Color.parseColor("#181C26"));
				rBg.setCornerRadius(10 * d);
				row.setBackground(rBg);

				ImageView av = new ImageView(parent.getContext());
				LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams((int) (26 * d), (int) (26 * d));
				avLp.rightMargin = (int) (10 * d);
				av.setLayoutParams(avLp);
				av.setScaleType(ImageView.ScaleType.CENTER_CROP);
				av.setTag("m_av");

				TextView avIni = new TextView(parent.getContext());
				LinearLayout.LayoutParams iniLp = new LinearLayout.LayoutParams((int) (26 * d), (int) (26 * d));
				iniLp.rightMargin = (int) (10 * d);
				avIni.setLayoutParams(iniLp);
				avIni.setGravity(Gravity.CENTER);
				avIni.setTextColor(Color.WHITE);
				avIni.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
				avIni.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
				avIni.setTag("m_ini");

				LinearLayout txtCol = new LinearLayout(parent.getContext());
				txtCol.setOrientation(LinearLayout.VERTICAL);
				txtCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

				TextView tvN = new TextView(parent.getContext());
				tvN.setTextColor(Color.WHITE);
				tvN.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
				tvN.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
				tvN.setTag("m_name");

				TextView tvU = new TextView(parent.getContext());
				tvU.setTextColor(Color.parseColor("#38BDF8"));
				tvU.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
				tvU.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
				tvU.setTag("m_user");

				txtCol.addView(tvN);
				txtCol.addView(tvU);
				row.addView(av);
				row.addView(avIni);
				row.addView(txtCol);
				return new RecyclerView.ViewHolder(row) {};
			}

			@Override
			public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
				HashMap<String, String> u = filteredMentions.get(pos);
				String name = u.get("name") != null ? u.get("name") : "User";
				final String tag = u.get("username") != null && !u.get("username").isEmpty() ? u.get("username") : name;
				String photo = u.get("photoURL");

				ImageView av = holder.itemView.findViewWithTag("m_av");
				TextView avIni = holder.itemView.findViewWithTag("m_ini");
				TextView tvN = holder.itemView.findViewWithTag("m_name");
				TextView tvU = holder.itemView.findViewWithTag("m_user");

				bindAvatarOrInitial(av, avIni, photo, name);
				if (tvN != null) tvN.setText(name);
				if (tvU != null) tvU.setText("@" + tag);

				holder.itemView.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						String cur = etInput.getText().toString();
						int cursorPos = Math.min(cur.length(), Math.max(0, etInput.getSelectionStart()));
						int atPos = cur.substring(0, cursorPos).lastIndexOf('@');
						if (atPos >= 0) {
							String next = cur.substring(0, atPos) + "@" + tag + " " + cur.substring(cursorPos);
							etInput.setText(next);
							etInput.setSelection(Math.min(next.length(), atPos + tag.length() + 2));
						}
						rvMentionList.setVisibility(View.GONE);
					}
				});
			}

			@Override
			public int getItemCount() {
				return filteredMentions.size();
			}
		};
		rvMentionList.setAdapter(mentionAdapter);

		root.addView(rvMentionList);
		root.addView(replyBanner);
		root.addView(stickerPreviewBox);

		View inputDivider = new View(this);
		inputDivider.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (1 * d))
		));
		inputDivider.setBackgroundColor(Color.parseColor("#1E222B"));
		root.addView(inputDivider);

		final LinearLayout bottomBar = new LinearLayout(this);
		bottomBar.setOrientation(LinearLayout.HORIZONTAL);
		bottomBar.setGravity(Gravity.CENTER_VERTICAL);
		bottomBar.setPadding((int) (14 * d), (int) (8 * d), (int) (14 * d), (int) (12 * d));
		bottomBar.setBackgroundColor(Color.parseColor("#0D0F14"));

		FirebaseUser curUser = FirebaseAuth.getInstance().getCurrentUser();
		HashMap<String, String> myProf = curUser != null
			? resolveUserProfile(curUser.getEmail(), curUser.getUid())
			: new HashMap<String, String>();
		String myName = myProf.get("name") != null ? myProf.get("name") : "U";
		String myPhoto = myProf.get("photoURL") != null ? myProf.get("photoURL") : "";
		String myFrame = myProf.get("avatarFrame") != null ? myProf.get("avatarFrame") : "";

		AvatarDecorationView myAvatarDecor = new AvatarDecorationView(this, 32, false);
		LinearLayout.LayoutParams myAvLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		myAvLp.rightMargin = (int) (10 * d);
		myAvatarDecor.setLayoutParams(myAvLp);
		myAvatarDecor.bind(myPhoto, myName, "");
		bottomBar.addView(myAvatarDecor);

		LinearLayout inputPill = new LinearLayout(this);
		inputPill.setOrientation(LinearLayout.HORIZONTAL);
		inputPill.setGravity(Gravity.CENTER_VERTICAL);
		inputPill.setPadding((int) (4 * d), (int) (2 * d), (int) (6 * d), (int) (2 * d));
		LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		inputPill.setLayoutParams(pillLp);
		GradientDrawable pillInputBg = new GradientDrawable();
		pillInputBg.setColor(Color.parseColor("#1B1F2A"));
		pillInputBg.setCornerRadius(1000f);
		pillInputBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#26FFFFFF"));
		inputPill.setBackground(pillInputBg);

		final ImageView btnSendIcon = new ImageView(this);
		LinearLayout.LayoutParams sendLp = new LinearLayout.LayoutParams((int) (36 * d), (int) (36 * d));
		sendLp.leftMargin = (int) (8 * d);
		btnSendIcon.setLayoutParams(sendLp);
		btnSendIcon.setPadding((int) (8 * d), (int) (8 * d), (int) (8 * d), (int) (8 * d));
		btnSendIcon.setImageDrawable(resolveVectorDrawable("ic_send", createSendSvgDrawable(Color.WHITE, Math.max(1.8f, 1.7f * d))));
		btnSendIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
		GradientDrawable sendBg = new GradientDrawable();
		sendBg.setShape(GradientDrawable.OVAL);
		sendBg.setColor(Color.parseColor("#2563EB"));
		btnSendIcon.setBackground(sendBg);
		btnSendIcon.setVisibility(View.GONE);

		final Runnable refreshSendVisibility = new Runnable() {
			@Override
			public void run() {
				boolean hasText = !etInput.getText().toString().trim().isEmpty();
				boolean hasSticker = !selectedStickerUrl[0].isEmpty() && activeEditCommentId[0].isEmpty();
				btnSendIcon.setVisibility((hasText || hasSticker) ? View.VISIBLE : View.GONE);
			}
		};

		final DongflixStickerPanelHelper.StickerPanel commentStickerPanel = new DongflixStickerPanelHelper.StickerPanel(
			this,
			new DongflixStickerPanelHelper.OnStickerSelectedListener() {
				@Override public void onStickerSelected(String url) {
					selectedStickerUrl[0] = url;
					ivStickerPreview.setImageURI(null);
					Glide.with(WatchActivity.this).load(Uri.parse(url)).into(ivStickerPreview);
					stickerPreviewBox.setVisibility(View.VISIBLE);
					refreshSendVisibility.run();
				}
			},
			null
		);

		etInput.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (commentStickerPanel.isOpen()) {
					commentStickerPanel.hide();
					btnSticker.setImageDrawable(resolveVectorDrawable("ic_sticker", createStickerSvgDrawable(Color.parseColor("#CBD5E1"), Math.max(1.6f, 1.5f * d))));
				}
			}
		});

		btnSticker.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
				if (commentStickerPanel.isOpen()) {
					commentStickerPanel.hide();
					btnSticker.setImageDrawable(resolveVectorDrawable("ic_sticker", createStickerSvgDrawable(Color.parseColor("#CBD5E1"), Math.max(1.6f, 1.5f * d))));
					etInput.requestFocus();
					if (imm != null) imm.showSoftInput(etInput, InputMethodManager.SHOW_IMPLICIT);
				} else {
					if (imm != null) imm.hideSoftInputFromWindow(etInput.getWindowToken(), 0);
					commentStickerPanel.show();
					btnSticker.setImageResource(R.drawable.ic_keyboard);
				}
			}
		});

		btnRemoveSticker.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				selectedStickerUrl[0] = "";
				stickerPreviewBox.setVisibility(View.GONE);
				refreshSendVisibility.run();
			}
		});

		etInput.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
			@Override
			public void onTextChanged(CharSequence s, int start, int before, int count) {
				refreshSendVisibility.run();

				String full = s.toString();
				int cursor = Math.min(full.length(), Math.max(0, etInput.getSelectionStart()));
				String beforeCursor = full.substring(0, cursor);
				int atIdx = beforeCursor.lastIndexOf('@');
				if (atIdx >= 0 && (atIdx == 0 || Character.isWhitespace(beforeCursor.charAt(atIdx - 1)))) {
					String q = beforeCursor.substring(atIdx + 1).toLowerCase(Locale.US);
					filteredMentions.clear();
					for (HashMap<String, String> u : allUsersDirectory) {
						String n = u.get("name") != null ? u.get("name").toLowerCase(Locale.US) : "";
						String un = u.get("username") != null ? u.get("username").toLowerCase(Locale.US) : "";
						if (q.isEmpty() || n.contains(q) || un.contains(q)) {
							filteredMentions.add(u);
							if (filteredMentions.size() >= 8) break;
						}
					}
					mentionAdapter.notifyDataSetChanged();
					rvMentionList.setVisibility(filteredMentions.isEmpty() ? View.GONE : View.VISIBLE);
				} else {
					rvMentionList.setVisibility(View.GONE);
				}
			}
			@Override public void afterTextChanged(Editable s) {}
		});

		inputPill.addView(etInput);
		inputPill.addView(btnSticker);

		btnSendIcon.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				final String text = etInput.getText().toString().trim();
				final String stUrl = selectedStickerUrl[0];
				final String pId = activeReplyParentId[0];
				final String replyTargetKey = activeReplyTargetUserKey[0];
				final String editId = activeEditCommentId[0];

				if (currentSlug.isEmpty()) return;

				FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
				if (u == null) {
					DongflixToast.show(WatchActivity.this, "Silakan login untuk berkomentar");
					return;
				}

				String cleanSlugKey = getSanitizedSlugKey();

				if (!editId.isEmpty()) {
					if (text.isEmpty()) {
						DongflixToast.show(WatchActivity.this, "Komentar tidak boleh kosong");
						return;
					}
					Map<String, Object> upd = new HashMap<>();
					upd.put("text", text);
					upd.put("edited", true);
					FirebaseDatabase.getInstance(FIREBASE_DB_URL)
						.getReference("comments")
						.child(cleanSlugKey)
						.child(editId)
						.updateChildren(upd);

					etInput.setText("");
					activeEditCommentId[0] = "";
					btnSticker.setVisibility(View.VISIBLE);
					replyBanner.setVisibility(View.GONE);
					rvMentionList.setVisibility(View.GONE);
					refreshSendVisibility.run();
					DongflixToast.show(WatchActivity.this, "Komentar diperbarui");

					InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
					if (imm != null) imm.hideSoftInputFromWindow(etInput.getWindowToken(), 0);
					return;
				}

				if (text.isEmpty() && stUrl.isEmpty()) return;

				final String uKey = sanitizeUserKey(u.getEmail(), u.getUid());
				final HashMap<String, String> p = resolveUserProfile(u.getEmail(), u.getUid());
				final String senderEmail = u.getEmail() != null ? u.getEmail().trim() : "";
				final String senderName = p.get("name") != null ? p.get("name") : "User";
				final String senderUsername = p.get("username") != null ? p.get("username") : senderName;
				final long senderExp = parseLongSafe(p.get("exp"), 0L);
				final boolean isAdm = isUserAdmin(p, senderEmail);
				final long nowTs = System.currentTimeMillis();

				Map<String, Object> payload = new HashMap<>();
				payload.put("uid", u.getUid());
				payload.put("email", senderEmail);
				payload.put("text", text);
				payload.put("stickerUrl", stUrl);
				payload.put("timestamp", nowTs);
				payload.put("isAdmin", isAdm);
				if (!pId.isEmpty()) {
					payload.put("parentId", pId);
				}

				String entryId = String.valueOf(nowTs);
				FirebaseDatabase.getInstance(FIREBASE_DB_URL)
					.getReference("comments")
					.child(cleanSlugKey)
					.child(entryId)
					.setValue(payload)
					.addOnCompleteListener(new OnCompleteListener<Void>() {
						@Override
						public void onComplete(@NonNull Task<Void> task) {
							if (task.isSuccessful()) {
								dispatchCommentNotifications(
									text,
									stUrl,
									replyTargetKey,
									senderName,
									senderUsername,
									senderEmail,
									senderExp,
									isAdm,
									nowTs
								);
							}
						}
					});

				addExpToCurrentUser(500L + new java.util.Random().nextInt(100));
				DailyEventHelper.recordDonghuaComment();

				etInput.setText("");
				selectedStickerUrl[0] = "";
				activeReplyParentId[0] = "";
				activeReplyTargetUserKey[0] = "";
				stickerPreviewBox.setVisibility(View.GONE);
				replyBanner.setVisibility(View.GONE);
				rvMentionList.setVisibility(View.GONE);
				refreshSendVisibility.run();

				if (!uKey.isEmpty() && !userProfileMap.containsKey(uKey)) {
					userProfileMap.put(uKey, p);
				}

				InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
				if (imm != null) imm.hideSoftInputFromWindow(etInput.getWindowToken(), 0);
			}
		});

		bottomBar.addView(inputPill);
		bottomBar.addView(btnSendIcon);
		root.addView(bottomBar);
		root.addView(commentStickerPanel.root);

		sheet.setOnKeyListener(new DialogInterface.OnKeyListener() {
			@Override public boolean onKey(DialogInterface dialog, int keyCode, android.view.KeyEvent event) {
				if (keyCode == android.view.KeyEvent.KEYCODE_BACK && event.getAction() == android.view.KeyEvent.ACTION_UP) {
					if (commentStickerPanel.isOpen()) {
						commentStickerPanel.hide();
						btnSticker.setImageDrawable(resolveVectorDrawable("ic_sticker", createStickerSvgDrawable(Color.parseColor("#CBD5E1"), Math.max(1.6f, 1.5f * d))));
						return true;
					}
				}
				return false;
			}
		});

		sheet.setContentView(root);

		final BottomSheetBehavior<FrameLayout>[] behaviorRef = new BottomSheetBehavior[1];
		rvComments.addOnScrollListener(new RecyclerView.OnScrollListener() {
			@Override
			public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
				if (behaviorRef[0] != null) {
					boolean atTop = !recyclerView.canScrollVertically(-1);
					behaviorRef[0].setDraggable(atTop);
				}
			}
		});

		final View dialogDecor = sheet.getWindow() != null ? sheet.getWindow().getDecorView() : null;
		final ViewTreeObserver.OnGlobalLayoutListener keyboardLayoutListener = new ViewTreeObserver.OnGlobalLayoutListener() {
			@Override
			public void onGlobalLayout() {
				if (dialogDecor == null) return;
				Rect r = new Rect();
				dialogDecor.getWindowVisibleDisplayFrame(r);
				int fullH = dialogDecor.getRootView().getHeight();
				int keypadHeight = Math.max(0, fullH - r.bottom);

				int availableAboveKeyboard = Math.max((int) (180 * d), r.bottom - videoBottomHolder[0]);
				int targetH = keypadHeight > (int) (100 * d)
					? Math.min(baseSheetHeight, availableAboveKeyboard)
					: baseSheetHeight;

				ViewGroup.LayoutParams lp = root.getLayoutParams();
				if (lp != null && lp.height != targetH) {
					lp.height = targetH;
					root.setLayoutParams(lp);
				}
				bottomBar.setPadding(
					(int) (14 * d),
					(int) (8 * d),
					(int) (14 * d),
					keypadHeight > (int) (100 * d) ? (int) (10 * d) : (int) (12 * d)
				);

				FrameLayout bottomSheet = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (bottomSheet != null) {
					ViewGroup.LayoutParams bLp = bottomSheet.getLayoutParams();
					if (bLp != null && bLp.height != targetH) {
						bLp.height = targetH;
						bottomSheet.setLayoutParams(bLp);
					}
					BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
					behaviorRef[0] = behavior;
					behavior.setPeekHeight(targetH);
					behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
				}
			}
		};

		if (dialogDecor != null) {
			dialogDecor.getViewTreeObserver().addOnGlobalLayoutListener(keyboardLayoutListener);
		}

		sheet.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override
			public void onShow(DialogInterface dialog) {
				FrameLayout bottomSheet = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (bottomSheet != null) {
					bottomSheet.setBackgroundColor(Color.TRANSPARENT);
					bottomSheet.setBackgroundTintList(null);
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
						bottomSheet.setElevation(0f);
					}
					ViewGroup.LayoutParams lp = bottomSheet.getLayoutParams();
					lp.height = baseSheetHeight;
					bottomSheet.setLayoutParams(lp);
					BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
					behaviorRef[0] = behavior;
					behavior.setPeekHeight(baseSheetHeight);
					behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
					behavior.setSkipCollapsed(true);
					behavior.setDraggable(!rvComments.canScrollVertically(-1));
				}
			}
		});
		sheet.setOnDismissListener(new DialogInterface.OnDismissListener() {
			@Override
			public void onDismiss(DialogInterface dialog) {
				if (dialogDecor != null) {
					dialogDecor.getViewTreeObserver().removeOnGlobalLayoutListener(keyboardLayoutListener);
				}
				activeCommentSheetAdapter = null;
				activeCommentSheetHeader = null;
			}
		});
		sheet.show();
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (DongflixStickerPanelHelper.handlePendingActivityResult(this, requestCode, resultCode, data)) {
			return;
		}
	}

	private void openStickerPickerDialog(final OnStickerPickedListener listener) {
		DongflixStickerPanelHelper.showStickerPickerDialog(
			this,
			new DongflixStickerPanelHelper.OnStickerSelectedListener() {
				@Override public void onStickerSelected(String url) {
					if (listener != null) listener.onStickerPicked(url);
				}
			}
		);
		if (true) return;
		final float d = getResources().getDisplayMetrics().density;
		final BottomSheetDialog picker = new BottomSheetDialog(this);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (12 * d), (int) (18 * d), (int) (22 * d));

		GradientDrawable bg = new GradientDrawable();
		bg.setColor(Color.parseColor("#111318"));
		bg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0f, 0f, 0f, 0f});
		root.setBackground(bg);

		View handle = new View(this);
		LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams((int) (38 * d), (int) (4 * d));
		handleLp.gravity = Gravity.CENTER_HORIZONTAL;
		handleLp.bottomMargin = (int) (12 * d);
		handle.setLayoutParams(handleLp);
		GradientDrawable handleBg = new GradientDrawable();
		handleBg.setColor(Color.parseColor("#1E222B"));
		handleBg.setCornerRadius(100f);
		handle.setBackground(handleBg);
		root.addView(handle);

		FrameLayout pHeader = new FrameLayout(this);
		pHeader.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (36 * d)));
		LinearLayout.LayoutParams hLp = (LinearLayout.LayoutParams) pHeader.getLayoutParams();
		hLp.bottomMargin = (int) (10 * d);

		TextView title = new TextView(this);
		title.setText("Pilih Stiker");
		title.setTextColor(Color.WHITE);
		title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
		title.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		title.setLayoutParams(new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.START | Gravity.CENTER_VERTICAL
		));

		TextView btnClose = new TextView(this);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.parseColor("#CBD5E1"));
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		btnClose.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		btnClose.setGravity(Gravity.CENTER);
		btnClose.setLayoutParams(new FrameLayout.LayoutParams((int) (30 * d), (int) (30 * d), Gravity.END | Gravity.CENTER_VERTICAL));
		GradientDrawable cCloseBg = new GradientDrawable();
		cCloseBg.setShape(GradientDrawable.OVAL);
		cCloseBg.setColor(Color.parseColor("#111318"));
		btnClose.setBackground(cCloseBg);
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { picker.dismiss(); }
		});

		pHeader.addView(title);
		pHeader.addView(btnClose);
		root.addView(pHeader);

		RecyclerView rvStickers = new RecyclerView(this);
		rvStickers.setLayoutManager(new GridLayoutManager(this, 4));
		rvStickers.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, (int) (240 * d)
		));

		rvStickers.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
			@NonNull
			@Override
			public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
				FrameLayout cell = new FrameLayout(parent.getContext());
				RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, (int) (76 * d)
				);
				lp.setMargins((int) (5 * d), (int) (5 * d), (int) (5 * d), (int) (5 * d));
				cell.setLayoutParams(lp);
				GradientDrawable cBg = new GradientDrawable();
				cBg.setColor(Color.parseColor("#12141A"));
				cBg.setCornerRadius(14 * d);
				cell.setBackground(cBg);

				ImageView iv = new ImageView(parent.getContext());
				iv.setLayoutParams(new FrameLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
				));
				iv.setPadding((int) (10 * d), (int) (10 * d), (int) (10 * d), (int) (10 * d));
				iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
				iv.setTag("sticker_img");
				cell.addView(iv);
				return new RecyclerView.ViewHolder(cell) {};
			}

			@Override
			public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
				final String url = stickerList.get(pos);
				ImageView iv = holder.itemView.findViewWithTag("sticker_img");
				if (iv != null && !isFinishing() && !isDestroyed()) {
					DongflixStickerPanelHelper.loadAnimatedSticker(WatchActivity.this, url, iv);
				}
				holder.itemView.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						picker.dismiss();
						if (listener != null) listener.onStickerPicked(url);
					}
				});
			}

			@Override
			public int getItemCount() {
				return stickerList.size();
			}
		});

		root.addView(rvStickers);
		picker.setContentView(root);
		picker.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override
			public void onShow(DialogInterface dialog) {
				FrameLayout bottomSheet = picker.findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (bottomSheet != null) {
					bottomSheet.setBackgroundColor(Color.TRANSPARENT);
					bottomSheet.setBackgroundTintList(null);
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
						bottomSheet.setElevation(0f);
					}
				}
			}
		});
		picker.show();
	}

	private class TikTokCommentAdapter extends RecyclerView.Adapter<TikTokCommentAdapter.ViewHolder> {
		private final List<HashMap<String, Object>> mainItems;
		private final Map<String, List<HashMap<String, Object>>> repliesMap;
		private final OnCommentActionListener actionListener;
		private final Set<String> expandedParents = new HashSet<>();

		TikTokCommentAdapter(
			List<HashMap<String, Object>> mainItems,
			Map<String, List<HashMap<String, Object>>> repliesMap,
			OnCommentActionListener actionListener
		) {
			this.mainItems = mainItems;
			this.repliesMap = repliesMap;
			this.actionListener = actionListener;
		}

		@NonNull
		@Override
		public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
			float d = parent.getResources().getDisplayMetrics().density;

			LinearLayout card = new LinearLayout(parent.getContext());
			card.setOrientation(LinearLayout.HORIZONTAL);
			card.setGravity(Gravity.TOP);
			card.setClipChildren(false);
			card.setClipToPadding(false);
			RecyclerView.LayoutParams cardLp = new RecyclerView.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			cardLp.bottomMargin = (int) (14 * d);
			card.setLayoutParams(cardLp);
			card.setPadding((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));

			AvatarDecorationView avatarDecor = new AvatarDecorationView(parent.getContext(), 34, false);
			LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			avLp.rightMargin = (int) (8 * d);
			avatarDecor.setLayoutParams(avLp);
			avatarDecor.setTag("avatar_decor");

			LinearLayout col = new LinearLayout(parent.getContext());
			col.setOrientation(LinearLayout.VERTICAL);
			col.setPadding(0, (int) (3 * d), 0, 0);
			col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			LinearLayout nameLine = new LinearLayout(parent.getContext());
			nameLine.setOrientation(LinearLayout.HORIZONTAL);
			nameLine.setGravity(Gravity.CENTER_VERTICAL);

			ShimmerTextView tvName = new ShimmerTextView(parent.getContext());
			tvName.setDefaultTextColor(Color.parseColor("#CBD5E1"));
			tvName.setTextColor(Color.parseColor("#CBD5E1"));
			tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			tvName.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvName.setTag("name");

			UserBadgeView userBadge = new UserBadgeView(parent.getContext());
			LinearLayout.LayoutParams ubLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			ubLp.leftMargin = (int) (6 * d);
			userBadge.setLayoutParams(ubLp);
			userBadge.setTag("user_badge");

			nameLine.addView(tvName);
			nameLine.addView(userBadge);

			TextView tvBody = new TextView(parent.getContext());
			tvBody.setTextColor(Color.WHITE);
			tvBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
			tvBody.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvBody.setLineSpacing(2 * d, 1.08f);
			LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			bodyLp.topMargin = (int) (3 * d);
			tvBody.setLayoutParams(bodyLp);
			tvBody.setTag("body");

			ImageView ivSticker = new ImageView(parent.getContext());
			LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams((int) (110 * d), (int) (110 * d));
			stLp.topMargin = (int) (6 * d);
			ivSticker.setLayoutParams(stLp);
			ivSticker.setScaleType(ImageView.ScaleType.FIT_CENTER);
			ivSticker.setTag("sticker");

			LinearLayout footerRow = new LinearLayout(parent.getContext());
			footerRow.setOrientation(LinearLayout.HORIZONTAL);
			footerRow.setGravity(Gravity.CENTER_VERTICAL);
			LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			fLp.topMargin = (int) (5 * d);
			footerRow.setLayoutParams(fLp);

			TextView tvTime = new TextView(parent.getContext());
			tvTime.setTextColor(Color.parseColor("#94A3B8"));
			tvTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			tvTime.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvTime.setTag("time");

			TextView btnReply = new TextView(parent.getContext());
			btnReply.setText("Balas");
			btnReply.setTextColor(Color.parseColor("#CBD5E1"));
			btnReply.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
			btnReply.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			LinearLayout.LayoutParams rBtnLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rBtnLp.leftMargin = (int) (14 * d);
			btnReply.setLayoutParams(rBtnLp);
			btnReply.setTag("btn_reply");

			footerRow.addView(tvTime);
			footerRow.addView(btnReply);

			LinearLayout toggleRow = new LinearLayout(parent.getContext());
			toggleRow.setOrientation(LinearLayout.HORIZONTAL);
			toggleRow.setGravity(Gravity.CENTER_VERTICAL);
			LinearLayout.LayoutParams tglBoxLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			tglBoxLp.topMargin = (int) (8 * d);
			toggleRow.setLayoutParams(tglBoxLp);
			toggleRow.setTag("toggle_box");

			View dash = new View(parent.getContext());
			LinearLayout.LayoutParams dashLp = new LinearLayout.LayoutParams((int) (20 * d), Math.max(1, (int) (1 * d)));
			dashLp.rightMargin = (int) (8 * d);
			dash.setLayoutParams(dashLp);
			dash.setBackgroundColor(Color.parseColor("#475569"));

			TextView btnToggleReplies = new TextView(parent.getContext());
			btnToggleReplies.setTextColor(Color.parseColor("#94A3B8"));
			btnToggleReplies.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			btnToggleReplies.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			btnToggleReplies.setTag("toggle_replies");

			ImageView ivToggleChevron = new ImageView(parent.getContext());
			LinearLayout.LayoutParams chevLp = new LinearLayout.LayoutParams((int) (13 * d), (int) (13 * d));
			chevLp.leftMargin = (int) (4 * d);
			ivToggleChevron.setLayoutParams(chevLp);
			ivToggleChevron.setImageResource(R.drawable.ic_chevron_down);
			ivToggleChevron.setColorFilter(Color.parseColor("#94A3B8"), PorterDuff.Mode.SRC_IN);
			ivToggleChevron.setTag("toggle_chevron");

			toggleRow.addView(dash);
			toggleRow.addView(btnToggleReplies);
			toggleRow.addView(ivToggleChevron);

			LinearLayout repliesWrapper = new LinearLayout(parent.getContext());
			repliesWrapper.setOrientation(LinearLayout.VERTICAL);
			repliesWrapper.setClipChildren(false);
			LinearLayout.LayoutParams repWrapLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			repWrapLp.topMargin = (int) (8 * d);
			repliesWrapper.setLayoutParams(repWrapLp);
			repliesWrapper.setTag("replies_wrapper");

			LinearLayout repliesContainer = new LinearLayout(parent.getContext());
			repliesContainer.setOrientation(LinearLayout.VERTICAL);
			repliesContainer.setClipChildren(false);
			repliesContainer.setLayoutParams(new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			));
			repliesContainer.setTag("replies_container");
			repliesWrapper.addView(repliesContainer);

			col.addView(nameLine);
			col.addView(tvBody);
			col.addView(ivSticker);
			col.addView(footerRow);
			col.addView(toggleRow);

			LinearLayout leftAvatarCol = new LinearLayout(parent.getContext());
			leftAvatarCol.setOrientation(LinearLayout.VERTICAL);
			leftAvatarCol.setGravity(Gravity.CENTER_HORIZONTAL);
			LinearLayout.LayoutParams lacLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT
			);
			lacLp.rightMargin = (int) (8 * d);
			leftAvatarCol.setLayoutParams(lacLp);

			if (avatarDecor.getLayoutParams() instanceof LinearLayout.LayoutParams) {
				((LinearLayout.LayoutParams) avatarDecor.getLayoutParams()).rightMargin = 0;
			}
			leftAvatarCol.addView(avatarDecor);

			LinearLayout contentAndRepliesCol = new LinearLayout(parent.getContext());
			contentAndRepliesCol.setOrientation(LinearLayout.VERTICAL);
			contentAndRepliesCol.setClipChildren(false);
			contentAndRepliesCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			LinearLayout topRow = new LinearLayout(parent.getContext());
			topRow.setOrientation(LinearLayout.HORIZONTAL);
			topRow.setGravity(Gravity.TOP);
			topRow.setLayoutParams(new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			));
			topRow.addView(col);

			LinearLayout likeBox = buildCommentLikeBox(parent.getContext(), d);
			likeBox.setTag("like_box");
			topRow.addView(likeBox);

			contentAndRepliesCol.addView(topRow);
			contentAndRepliesCol.addView(repliesWrapper);

			card.addView(leftAvatarCol);
			card.addView(contentAndRepliesCol);
			return new ViewHolder(card);
		}

		private LinearLayout buildCommentLikeBox(Context ctx, float d) {
			LinearLayout box = new LinearLayout(ctx);
			box.setOrientation(LinearLayout.VERTICAL);
			box.setGravity(Gravity.CENTER_HORIZONTAL);
			box.setPadding((int) (8 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
			LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			lp.leftMargin = (int) (4 * d);
			box.setLayoutParams(lp);

			ImageView ivLike = new ImageView(ctx);
			ivLike.setLayoutParams(new LinearLayout.LayoutParams((int) (16 * d), (int) (16 * d)));
			ivLike.setImageResource(R.drawable.ic_love_fill);
			ivLike.setColorFilter(Color.parseColor("#64748B"), PorterDuff.Mode.SRC_IN);
			ivLike.setTag("like_icon");

			TextView tvCount = new TextView(ctx);
			tvCount.setTextColor(Color.parseColor("#94A3B8"));
			tvCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
			tvCount.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
				tvCount.setFontFeatureSettings("tnum");
			}
			LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			cLp.topMargin = (int) (2 * d);
			tvCount.setLayoutParams(cLp);
			tvCount.setTag("like_count");
			tvCount.setVisibility(View.GONE);

			box.addView(ivLike);
			box.addView(tvCount);
			return box;
		}

		private void bindCommentLikeBox(LinearLayout likeBox, final String commentId) {
			if (likeBox == null || commentId == null || commentId.isEmpty()) return;
			final ImageView ivLike = likeBox.findViewWithTag("like_icon");
			final TextView tvCount = likeBox.findViewWithTag("like_count");
			final FirebaseUser curUser = FirebaseAuth.getInstance().getCurrentUser();
			final String myKey = curUser != null ? sanitizeUserKey(curUser.getEmail(), curUser.getUid()) : "";

			Set<String> likers = commentLikesByCommentId.get(commentId);
			int count = likers != null ? likers.size() : 0;
			boolean liked = !myKey.isEmpty() && likers != null && likers.contains(myKey);
			updateLikeVisual(ivLike, tvCount, liked, count);

			likeBox.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (curUser == null || myKey.isEmpty()) {
						DongflixToast.show(WatchActivity.this, "Login dulu untuk menyukai komentar");
						return;
					}
					Set<String> set = commentLikesByCommentId.get(commentId);
					if (set == null) {
						set = new HashSet<>();
						commentLikesByCommentId.put(commentId, set);
					}
					final boolean wasLiked = set.contains(myKey);
					final boolean nowLiked = !wasLiked;
					if (nowLiked) set.add(myKey);
					else set.remove(myKey);
					updateLikeVisual(ivLike, tvCount, nowLiked, set.size());
					if (ivLike != null) {
						ivLike.setScaleX(0.8f);
						ivLike.setScaleY(0.8f);
						ivLike.animate().scaleX(1f).scaleY(1f).setDuration(160).start();
					}
					final Set<String> targetSet = set;
					FeedStorageConfig.setCommentLikeInSupabase(
						getSanitizedSlugKey(),
						commentId,
						myKey,
						nowLiked,
						new FeedStorageConfig.SupabasePostCallback() {
							@Override public void onSuccess() {}
							@Override
							public void onError(String message) {
								if (isFinishing() || isDestroyed()) return;
								if (wasLiked) targetSet.add(myKey);
								else targetSet.remove(myKey);
								updateLikeVisual(ivLike, tvCount, wasLiked, targetSet.size());
								DongflixToast.show(WatchActivity.this, "Gagal menyimpan like");
							}
						}
					);
				}
			});
		}

		private void updateLikeVisual(ImageView ivLike, TextView tvCount, boolean liked, int count) {
			if (ivLike != null) {
				ivLike.setColorFilter(
					liked ? Color.parseColor("#EF4444") : Color.parseColor("#64748B"),
					PorterDuff.Mode.SRC_IN
				);
			}
			if (tvCount != null) {
				if (count > 0) {
					tvCount.setVisibility(View.VISIBLE);
					tvCount.setText(String.valueOf(count));
					tvCount.setTextColor(liked ? Color.parseColor("#EF4444") : Color.parseColor("#94A3B8"));
				} else {
					tvCount.setVisibility(View.GONE);
				}
			}
		}

		@Override
		public void onBindViewHolder(@NonNull ViewHolder holder, int pos) {
			final HashMap<String, Object> item = mainItems.get(pos);
			final String commentId = item.get("id") != null ? item.get("id").toString() : "";
			final String email = item.get("email") != null ? item.get("email").toString() : "";
			final String uid = item.get("uid") != null ? item.get("uid").toString() : "";
			final String text = item.get("text") != null ? item.get("text").toString() : "";
			final String stickerUrl = item.get("stickerUrl") != null ? item.get("stickerUrl").toString().trim() : "";
			final String ownerUserKey = sanitizeUserKey(email, uid);
			long ts = parseLongSafe(item.get("timestamp"), System.currentTimeMillis());

			HashMap<String, String> prof = resolveUserProfile(email, uid);
			final String displayName = prof.get("name");
			final String mentionHandle = prof.get("username") != null && !prof.get("username").isEmpty()
				? prof.get("username") : displayName;
			String photoUrl = prof.get("photoURL");
			String frameUrl = prof.get("avatarFrame");
			long exp = parseLongSafe(prof.get("exp"), 0L);
			boolean isAdmin = isUserAdmin(prof, email);
			int level = calculateLevel(exp);

			float d = holder.itemView.getResources().getDisplayMetrics().density;
			AvatarDecorationView avatarDecor = holder.itemView.findViewWithTag("avatar_decor");
			TextView tvName = holder.itemView.findViewWithTag("name");
			UserBadgeView userBadge = holder.itemView.findViewWithTag("user_badge");
			TextView tvBody = holder.itemView.findViewWithTag("body");
			ImageView ivSticker = holder.itemView.findViewWithTag("sticker");
			TextView tvTime = holder.itemView.findViewWithTag("time");
			TextView btnReply = holder.itemView.findViewWithTag("btn_reply");
			View toggleBox = holder.itemView.findViewWithTag("toggle_box");
			TextView btnToggleReplies = holder.itemView.findViewWithTag("toggle_replies");
			ImageView ivToggleChevron = holder.itemView.findViewWithTag("toggle_chevron");
			View repliesWrapper = holder.itemView.findViewWithTag("replies_wrapper");
			LinearLayout repliesContainer = holder.itemView.findViewWithTag("replies_container");

			final String finalPhoto = photoUrl;
			final String finalTag = isAdmin ? "Admin" : "Member";
			View.OnClickListener openCommentProfileClick = new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					ProfileActivity.open(WatchActivity.this, ownerUserKey, displayName, finalPhoto, finalTag);
				}
			};
			if (avatarDecor != null) {
				avatarDecor.bind(photoUrl, displayName, frameUrl);
				avatarDecor.setOnClickListener(openCommentProfileClick);
			}

			boolean isDonatur = "true".equals(prof.get("isDonatur"));
			boolean isModerator = "moderator".equalsIgnoreCase(prof.get("status"));
			String nameColor = prof.get("nameColor") != null ? prof.get("nameColor") : "";
			String nameFont = prof.get("nameFont") != null ? prof.get("nameFont") : "";
			if (tvName != null) {
				tvName.setText(displayName);
				if (tvName instanceof ShimmerTextView) {
					((ShimmerTextView) tvName).applyCustomNameColor(nameColor, isAdmin || isDonatur);
					((ShimmerTextView) tvName).applyCustomNameFont(nameFont, isAdmin || isDonatur, FontHelper.getBold(WatchActivity.this));
					((ShimmerTextView) tvName).setAlternatingNames(displayName, isAdmin ? "Sect Master" : null);
				}
				tvName.setOnClickListener(openCommentProfileClick);
			}
			if (userBadge != null) {
				userBadge.bindUserBadges(exp, isAdmin, isDonatur, isModerator);
				userBadge.setOnClickListener(openCommentProfileClick);
			}
			if (tvBody != null) {
				tvBody.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
				tvBody.setText(formatMentionsSpannable(text));
			}
			if (ivSticker != null) {
				if (!stickerUrl.isEmpty() && !isFinishing() && !isDestroyed()) {
					final int radiusPx = Math.round(12 * d);
					ivSticker.setVisibility(View.VISIBLE);
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
						ivSticker.setOutlineProvider(new android.view.ViewOutlineProvider() {
							@Override
							public void getOutline(View view, android.graphics.Outline outline) {
								outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radiusPx);
							}
						});
						ivSticker.setClipToOutline(true);
					}
					Glide.with(WatchActivity.this)
						.load(Uri.parse(stickerUrl))
						.transform(new com.bumptech.glide.load.resource.bitmap.RoundedCorners(radiusPx))
						.into(ivSticker);
				} else {
					ivSticker.setVisibility(View.GONE);
				}
			}
			if (tvTime != null) {
				tvTime.setText(formatRelativeOrDateTime(ts));
			}

			LinearLayout likeBox = holder.itemView.findViewWithTag("like_box");
			bindCommentLikeBox(likeBox, commentId);

			FirebaseUser curUser = FirebaseAuth.getInstance().getCurrentUser();
			if (btnReply != null) {
				btnReply.setVisibility(curUser != null ? View.VISIBLE : View.GONE);
				btnReply.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						if (actionListener != null) {
							actionListener.onReplyRequested(commentId, ownerUserKey, mentionHandle);
						}
					}
				});
			}

			holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
				@Override
				public boolean onLongClick(View v) {
					showCommentLongPressSheet(commentId, commentId, email, uid, displayName, mentionHandle, text, stickerUrl, actionListener);
					return true;
				}
			});

			final List<HashMap<String, Object>> replies = repliesMap.get(commentId);
			final boolean isExpanded = expandedParents.contains(commentId);
			if (toggleBox != null && btnToggleReplies != null && repliesWrapper != null && repliesContainer != null) {
				if (replies != null && !replies.isEmpty()) {
					toggleBox.setVisibility(View.VISIBLE);
					btnToggleReplies.setText(isExpanded
						? "Sembunyikan balasan"
						: "Lihat " + replies.size() + " balasan");
					if (ivToggleChevron != null) {
						ivToggleChevron.setRotation(isExpanded ? 180f : 0f);
					}
					repliesWrapper.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
					repliesContainer.removeAllViews();

					if (isExpanded) {
						for (int ri = 0; ri < replies.size(); ri++) {
							boolean hasNextReply = ri < replies.size() - 1;
							repliesContainer.addView(buildReplyRowView(repliesContainer.getContext(), commentId, replies.get(ri), d, hasNextReply));
						}
					}

					toggleBox.setOnClickListener(new View.OnClickListener() {
						@Override
						public void onClick(View v) {
							if (expandedParents.contains(commentId)) {
								expandedParents.remove(commentId);
							} else {
								expandedParents.add(commentId);
							}
							notifyItemChanged(holder.getAdapterPosition());
						}
					});
				} else {
					toggleBox.setVisibility(View.GONE);
					repliesWrapper.setVisibility(View.GONE);
					repliesContainer.removeAllViews();
				}
			}
		}

		private View buildReplyRowView(Context ctx, final String threadParentId, HashMap<String, Object> rItem, float d, boolean hasNextReply) {
			final String replyId = rItem.get("id") != null ? rItem.get("id").toString() : "";
			final String rEmail = rItem.get("email") != null ? rItem.get("email").toString() : "";
			final String rUid = rItem.get("uid") != null ? rItem.get("uid").toString() : "";
			final String rText = rItem.get("text") != null ? rItem.get("text").toString() : "";
			final String rSticker = rItem.get("stickerUrl") != null ? rItem.get("stickerUrl").toString().trim() : "";
			final String rOwnerUserKey = sanitizeUserKey(rEmail, rUid);
			long rTs = parseLongSafe(rItem.get("timestamp"), System.currentTimeMillis());

			HashMap<String, String> rProf = resolveUserProfile(rEmail, rUid);
			final String rName = rProf.get("name");
			final String replyHandle = rProf.get("username") != null && !rProf.get("username").isEmpty()
				? rProf.get("username") : rName;
			String rPhoto = rProf.get("photoURL");
			String rFrame = rProf.get("avatarFrame");
			long rExp = parseLongSafe(rProf.get("exp"), 0L);
			boolean rAdmin = isUserAdmin(rProf, rEmail);
			int rLevel = calculateLevel(rExp);

			LinearLayout row = new LinearLayout(ctx);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.TOP);
			row.setClipChildren(false);
			LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			lp.bottomMargin = hasNextReply ? (int) (2 * d) : (int) (10 * d);
			row.setLayoutParams(lp);
			row.setPadding((int) (2 * d), (int) (2 * d), (int) (2 * d), hasNextReply ? 0 : (int) (2 * d));

			LinearLayout replyAvatarCol = new LinearLayout(ctx);
			replyAvatarCol.setOrientation(LinearLayout.VERTICAL);
			replyAvatarCol.setGravity(Gravity.CENTER_HORIZONTAL);
			LinearLayout.LayoutParams rAvColLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT
			);
			rAvColLp.rightMargin = (int) (7 * d);
			replyAvatarCol.setLayoutParams(rAvColLp);

			AvatarDecorationView replyAvatarDecor = new AvatarDecorationView(ctx, 24, false);
			replyAvatarDecor.setLayoutParams(new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			));
			replyAvatarDecor.bind(rPhoto, rName, rFrame);
			replyAvatarCol.addView(replyAvatarDecor);

			if (hasNextReply) {
				View rLine = new View(ctx);
				LinearLayout.LayoutParams rLineLp = new LinearLayout.LayoutParams(
					Math.max(2, (int) (1.8f * d)), 0, 1f
				);
				rLineLp.topMargin = (int) (5 * d);
				rLineLp.bottomMargin = (int) (5 * d);
				rLine.setLayoutParams(rLineLp);
				rLine.setMinimumHeight((int) (10 * d));
				GradientDrawable rLineBg = new GradientDrawable();
				rLineBg.setColor(Color.parseColor("#3F4756"));
				rLineBg.setCornerRadius(999f);
				rLine.setBackground(rLineBg);
				replyAvatarCol.addView(rLine);
			}

			LinearLayout col = new LinearLayout(ctx);
			col.setOrientation(LinearLayout.VERTICAL);
			col.setPadding(0, (int) (2 * d), 0, hasNextReply ? (int) (8 * d) : 0);
			col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

			LinearLayout nRow = new LinearLayout(ctx);
			nRow.setOrientation(LinearLayout.HORIZONTAL);
			nRow.setGravity(Gravity.CENTER_VERTICAL);

			boolean rDonatur = "true".equals(rProf.get("isDonatur"));
			boolean rModerator = "moderator".equalsIgnoreCase(rProf.get("status"));
			String rNameColor = rProf.get("nameColor") != null ? rProf.get("nameColor") : "";
			String rNameFont = rProf.get("nameFont") != null ? rProf.get("nameFont") : "";
			ShimmerTextView tvN = new ShimmerTextView(ctx);
			tvN.setText(rName);
			tvN.setDefaultTextColor(Color.parseColor("#CBD5E1"));
			tvN.applyCustomNameColor(rNameColor, rAdmin || rDonatur);
			tvN.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			tvN.applyCustomNameFont(rNameFont, rAdmin || rDonatur, getOutfitTypeface());
			tvN.setAlternatingNames(rName, rAdmin ? "Sect Master" : null);
			nRow.addView(tvN);

			UserBadgeView rBadge = new UserBadgeView(ctx);
			LinearLayout.LayoutParams rbLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rbLp.leftMargin = (int) (6 * d);
			rBadge.setLayoutParams(rbLp);
			rBadge.bindUserBadges(rExp, rAdmin, rDonatur, rModerator);
			nRow.addView(rBadge);

			final String finalRPhoto = rPhoto;
			View.OnClickListener openReplyProfile = new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					ProfileActivity.open(WatchActivity.this, rOwnerUserKey, rName, finalRPhoto, rAdmin ? "Admin" : "Member");
				}
			};
			replyAvatarDecor.setOnClickListener(openReplyProfile);
			nRow.setOnClickListener(openReplyProfile);

			TextView tvB = new TextView(ctx);
			tvB.setText(formatMentionsSpannable(rText));
			tvB.setTextColor(Color.WHITE);
			tvB.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			tvB.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvB.setVisibility(rText.isEmpty() ? View.GONE : View.VISIBLE);

			ImageView ivS = new ImageView(ctx);
			LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams((int) (92 * d), (int) (92 * d));
			sLp.topMargin = (int) (4 * d);
			ivS.setLayoutParams(sLp);
			ivS.setScaleType(ImageView.ScaleType.FIT_CENTER);
			if (!rSticker.isEmpty() && !isFinishing() && !isDestroyed()) {
				final int rRadiusPx = Math.round(10 * d);
				ivS.setVisibility(View.VISIBLE);
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
					ivS.setOutlineProvider(new android.view.ViewOutlineProvider() {
						@Override
						public void getOutline(View view, android.graphics.Outline outline) {
							outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), rRadiusPx);
						}
					});
					ivS.setClipToOutline(true);
				}
				Glide.with(WatchActivity.this)
					.load(Uri.parse(rSticker))
					.transform(new com.bumptech.glide.load.resource.bitmap.RoundedCorners(rRadiusPx))
					.into(ivS);
			} else {
				ivS.setVisibility(View.GONE);
			}

			LinearLayout rFooterRow = new LinearLayout(ctx);
			rFooterRow.setOrientation(LinearLayout.HORIZONTAL);
			rFooterRow.setGravity(Gravity.CENTER_VERTICAL);
			LinearLayout.LayoutParams rfLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rfLp.topMargin = (int) (4 * d);
			rFooterRow.setLayoutParams(rfLp);

			TextView tvT = new TextView(ctx);
			tvT.setText(formatRelativeOrDateTime(rTs));
			tvT.setTextColor(Color.parseColor("#94A3B8"));
			tvT.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
			tvT.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			rFooterRow.addView(tvT);

			FirebaseUser curUser = FirebaseAuth.getInstance().getCurrentUser();
			if (curUser != null) {
				TextView btnReplyNested = new TextView(ctx);
				btnReplyNested.setText("Balas");
				btnReplyNested.setTextColor(Color.parseColor("#CBD5E1"));
				btnReplyNested.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
				btnReplyNested.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
				LinearLayout.LayoutParams rnLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				rnLp.leftMargin = (int) (14 * d);
				btnReplyNested.setLayoutParams(rnLp);
				btnReplyNested.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						if (actionListener != null) {
							actionListener.onReplyRequested(threadParentId, rOwnerUserKey, replyHandle);
						}
					}
				});
				rFooterRow.addView(btnReplyNested);
			}

			col.addView(nRow);
			col.addView(tvB);
			col.addView(ivS);
			col.addView(rFooterRow);

			row.addView(replyAvatarCol);
			row.addView(col);
			LinearLayout rLikeBox = buildCommentLikeBox(ctx, d);
			bindCommentLikeBox(rLikeBox, replyId);
			row.addView(rLikeBox);
			row.setOnLongClickListener(new View.OnLongClickListener() {
				@Override
				public boolean onLongClick(View v) {
					showCommentLongPressSheet(replyId, threadParentId, rEmail, rUid, rName, replyHandle, rText, rSticker, actionListener);
					return true;
				}
			});
			return row;
		}

		@Override
		public int getItemCount() {
			return mainItems.size();
		}

		class ViewHolder extends RecyclerView.ViewHolder {
			ViewHolder(@NonNull View itemView) { super(itemView); }
		}
	}
	private void initialize(Bundle _savedInstanceState) {
		req_watch = new RequestNetwork(this);

		rootWatchView = findViewById(R.id.rootWatchLayout);
		cinemaTopGlow = findViewById(R.id.cinemaTopGlow);
		cinemaPlayerGlow = findViewById(R.id.cinemaPlayerGlow);
		scrollContentView = findViewById(R.id.vscroll16);
		playerTextureView = findViewById(R.id.playerTextureView);
		layoutPlayer = findViewById(R.id.layoutPlayer);
		playerControlsOverlay = findViewById(R.id.playerControlsOverlay);
		gradientTop = findViewById(R.id.gradientTop);
		gradientBottom = findViewById(R.id.gradientBottom);
		topBar = findViewById(R.id.topBar);
		bottomControls = findViewById(R.id.bottomControls);
		dividerLineView = findViewById(R.id.dividerContainer);
		miniVideoProgressBar = findViewById(R.id.miniVideoProgressBar);

		animSeekLeft = findViewById(R.id.animSeekLeft);
		animSeekRight = findViewById(R.id.animSeekRight);
		btnUnlockScreen = findViewById(R.id.btnUnlockScreen);
		pillSpeedHold = findViewById(R.id.pillSpeedHold);

		btnBack = findViewById(R.id.btnBack);
		btnCast = findViewById(R.id.btnCast);
		btnLock = findViewById(R.id.btnLock);
		btnSettings = findViewById(R.id.btnSettings);
		btnPrevEpisode = findViewById(R.id.btnPrevEpisode);
		btnRewind = findViewById(R.id.btnRewind);
		btnPlay = findViewById(R.id.btnPlay);
		btnForward = findViewById(R.id.btnForward);
		btnNextEpisode = findViewById(R.id.btnNextEpisode);
		btnFullscreen = findViewById(R.id.btnFullscreen);
		imagePoster = findViewById(R.id.imagePoster);
		iconExpandDetail = findViewById(R.id.iconExpandDetail);
		imageActionReportView = findViewById(R.id.imageActionReport);
		textActionReportView = findViewById(R.id.textActionReport);

		textPlayerTitle = findViewById(R.id.textPlayerTitle);
		textPlayerClock = findViewById(R.id.textPlayerClock);
		updatePlayerClock();
		textTime = findViewById(R.id.textTime);
		btnFullscreenEpisodes = findViewById(R.id.btnFullscreenEpisodes);
		btnQuality = findViewById(R.id.btnQuality);
		textJudul = findViewById(R.id.textJudul);
		textRating = findViewById(R.id.textRating);
		textYear = findViewById(R.id.textYear);
		textGenre = findViewById(R.id.textGenre);
		textActionServer = findViewById(R.id.textActionServer);
		textSortEpisodes = findViewById(R.id.textSortEpisodes);

		iconMetaDuration = findViewById(R.id.iconMetaDuration);
		iconMetaViews = findViewById(R.id.iconMetaViews);
		textDurationMeta = findViewById(R.id.textDurationMeta);
		textViewsMeta = findViewById(R.id.textViewsMeta);

		pillLikeDislike = findViewById(R.id.pillLikeDislike);
		btnActionLike = findViewById(R.id.btnActionLike);
		btnActionDislike = findViewById(R.id.btnActionDislike);
		iconActionLike = findViewById(R.id.iconActionLike);
		iconActionDislike = findViewById(R.id.iconActionDislike);
		textLikeCount = findViewById(R.id.textLikeCount);
		textDislikeCount = findViewById(R.id.textDislikeCount);

		btnActionFavorite = findViewById(R.id.btnActionFavorite);
		iconActionFavorite = findViewById(R.id.iconActionFavorite);
		textActionFavorite = findViewById(R.id.textActionFavorite);

		btnCommentSection = null;
		textCommentPreviewLabel = null;
		textCommentCount = null;
		iconCommentChevron = null;

		btnFill = findViewById(R.id.btnFill);
		btnOpenDetail = findViewById(R.id.btnOpenDetail);
		btnSortEpisodes = findViewById(R.id.btnSortEpisodes);
		btnActionServer = findViewById(R.id.btnActionServer);
		btnActionDownload = findViewById(R.id.btnActionDownload);
		btnActionShare = findViewById(R.id.btnActionShare);
		btnActionReport = findViewById(R.id.btnActionReport);

		playerLoading = findViewById(R.id.playerLoading);
		playerSeekBar = findViewById(R.id.playerSeekBar);
		recyclerEpisode = findViewById(R.id.recyclerEpisode);
		recyclerRekomendasi = findViewById(R.id.recyclerRekomendasi);

		initStaticIcons();
		initDownloadButtonRing();

		_req_watch_request_listener = new RequestNetwork.RequestListener() {
			@Override
			public void onResponse(String _param1, String _param2, HashMap<String, Object> _param3) {
				final String _tag = _param1;
				final String _response = _param2;
				if (networkReqStartMs > 0L && _response != null && _response.length() >= 32768) {
					long elapsedMs = Math.max(1L, System.currentTimeMillis() - networkReqStartMs);
					double mbps = (_response.length() * 8.0) / (elapsedMs * 1000.0);
					measuredDownMbps = (measuredDownMbps < 0.0) ? mbps : (measuredDownMbps * 0.6 + mbps * 0.4);
				}
				if (_tag.equals("slug")) {
					DongflixPlayerManager.getInstance().cachedEpisodesJson = _response;
					handleEpisodesJson(_response, false);
				} else {
					DongflixPlayerManager.getInstance().cachedAllCatalogJson = _response;
					handleCatalogJson(_response);
				}
			}

			@Override
			public void onErrorResponse(String _param1, String _param2) {
				if (_param1.equals("slug")) isEpisodesLoading = false;
				else {
					isDetailLoading = false;
					isRekomLoading = false;
					clearDetailShimmer();
				}
				checkStopShimmerIfDone();
			}
		};
	}

	private void handleEpisodesJson(String _response, boolean fromCache) {
		isEpisodesLoading = false;
		eps = null;
		if (_response != null) {
			String trimmed = _response.trim();
			try {
				if (trimmed.startsWith("[")) {
					eps = new Gson().fromJson(trimmed, new TypeToken<ArrayList<HashMap<String, Object>>>(){}.getType());
				} else if (trimmed.startsWith("{")) {
					JSONObject obj = new JSONObject(trimmed);
					JSONArray arr = obj.optJSONArray("episodes");
					if (arr == null) arr = obj.optJSONArray("data");
					if (arr != null) {
						eps = new Gson().fromJson(arr.toString(), new TypeToken<ArrayList<HashMap<String, Object>>>(){}.getType());
					}
				}
			} catch (Throwable ignored) {
				eps = null;
			}
		}
		if (eps != null) {
			eps.removeAll(Collections.singleton(null));
		}
		if (eps != null && !eps.isEmpty()) {
			isNewestFirst = false;
			if (textSortEpisodes != null) textSortEpisodes.setText("Terlama");

			episodeList = eps;
			organizeEpisodesAndBuildSeasons(true);

			if (isResumingFromMiniPlayer && mediaPlayer != null) {
				DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
				currentEpisodeIndex = Math.max(0, Math.min(episodeList.size() - 1, mgr.activeEpisodeIndex));
				syncSeasonTabForCurrentEpisode();
				updateEpisodeNavButtons();
				refreshDownloadButtonForCurrentEpisode();
				loadEpisodeTimingFromSupabase();
			} else {
				if (!historyLoaded) {
					preExtractEpisodeAt(0);
				}
				tryStartEpisodeFromHistoryIfReady();
			}
		}
		checkStopShimmerIfDone();
	}

	private String extractRawSeasonLabel(HashMap<String, Object> item) {
		if (item == null) return "";
		Object sObj = item.get("season");
		if (sObj != null) {
			String s = sObj.toString().trim();
			if (!s.isEmpty() && !"null".equalsIgnoreCase(s)) {
				if (s.matches("^\\d+$")) return "Season " + Integer.parseInt(s);
				return s;
			}
		}
		String epStr = item.get("episode") != null ? item.get("episode").toString().trim() : "";
		String titleStr = item.get("title") != null ? item.get("title").toString().trim() : "";
		String combined = !epStr.isEmpty() ? epStr : titleStr;
		if (combined.isEmpty()) return "";

		java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?i)\\b(?:season|musim)\\s*(\\d{1,2})\\b").matcher(combined);
		if (m.find()) return "Season " + Integer.parseInt(m.group(1));

		m = java.util.regex.Pattern.compile("(?i)(?:^|\\b)S(\\d{1,2})(?=\\s*(?:E|Ep|Eps|Episode|[._-]|\\b))").matcher(combined);
		if (m.find()) return "Season " + Integer.parseInt(m.group(1));

		m = java.util.regex.Pattern.compile("(?i)\\bPart\\s*(\\d{1,2})\\b").matcher(combined);
		if (m.find()) return "Part " + Integer.parseInt(m.group(1));

		if (combined.matches("(?i).*\\b(ova)\\b.*")) return "OVA";
		if (combined.matches("(?i).*\\b(movie|film)\\b.*")) return "Movie";
		if (combined.matches("(?i).*\\b(special|sp)\\b.*") && !combined.matches("(?i).*\\bepisode\\s*\\d+.*")) return "Special";
		return "";
	}

	private int getSeasonSortOrder(String seasonLabel) {
		if (seasonLabel == null || seasonLabel.isEmpty()) return 1;
		String low = seasonLabel.toLowerCase(Locale.US);
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)").matcher(low);
		if (low.startsWith("season") && m.find()) return Integer.parseInt(m.group(1));
		if (low.startsWith("part") && m.find()) return 100 + Integer.parseInt(m.group(1));
		if (low.contains("ova")) return 500;
		if (low.contains("special")) return 510;
		if (low.contains("movie")) return 520;
		return 600;
	}

	private double extractEpisodeSortNumber(HashMap<String, Object> item, int fallbackIdx) {
		if (item == null) return fallbackIdx;
		String raw = "";
		if (item.get("episode") != null) raw = item.get("episode").toString().trim();
		else if (item.get("title") != null) raw = item.get("title").toString().trim();
		if (raw.isEmpty()) return fallbackIdx;

		String stripped = raw
			.replaceAll("(?i)\\b(?:season|musim|part)\\s*\\d{1,2}\\b", " ")
			.replaceAll("(?i)(?:^|\\b)S\\d{1,2}(?=\\s*(?:E|Ep|Eps|Episode|[._-]|\\b))", " ")
			.trim();
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)").matcher(stripped);
		if (m.find()) {
			try { return Double.parseDouble(m.group(1)); } catch (Exception ignored) {}
		}
		return fallbackIdx;
	}

	private String formatCleanEpisodeChip(HashMap<String, Object> item, int fallbackNum) {
		if (item == null) return String.valueOf(fallbackNum);
		String raw = "";
		if (item.get("episode") != null) raw = item.get("episode").toString().trim();
		else if (item.get("title") != null) raw = item.get("title").toString().trim();
		if (raw.isEmpty()) return String.valueOf(fallbackNum);

		String cleaned = raw
			.replaceAll("(?i)\\b(?:season|musim|part)\\s*\\d{1,2}\\b", "")
			.replaceAll("(?i)(?:^|\\b)S\\d{1,2}(?=\\s*(?:E|Ep|Eps|Episode|[._-]|\\b))", "")
			.replaceAll("(?i)\\b(?:episodes?|eps?)\\b\\.?", "")
			.replaceAll("(?i)^\\s*E(?=\\d)", "")
			.replaceAll("^[\\s._:-]+|[\\s._:-]+$", "")
			.replaceAll("\\s+", " ")
			.trim();
		if (cleaned.isEmpty()) {
			java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)").matcher(raw);
			if (m.find()) return m.group(1);
			return String.valueOf(fallbackNum);
		}
		if (cleaned.equalsIgnoreCase("special")) return "SP";
		return cleaned;
	}

	private void organizeEpisodesAndBuildSeasons(boolean sortByOrder) {
		if (episodeList == null || episodeList.isEmpty()) return;

		if (sortByOrder) {
			final HashMap<HashMap<String, Object>, Integer> origIdxMap = new HashMap<>();
			final HashMap<HashMap<String, Object>, Integer> seasonOrderMap = new HashMap<>();
			final HashMap<HashMap<String, Object>, Double> epNumMap = new HashMap<>();

			boolean anyExplicitSeason = false;
			for (int i = 0; i < episodeList.size(); i++) {
				HashMap<String, Object> it = episodeList.get(i);
				origIdxMap.put(it, i);
				String sl = extractRawSeasonLabel(it);
				if (!sl.isEmpty()) anyExplicitSeason = true;
			}
			for (int i = 0; i < episodeList.size(); i++) {
				HashMap<String, Object> it = episodeList.get(i);
				String sl = extractRawSeasonLabel(it);
				if (sl.isEmpty() && anyExplicitSeason) sl = "Season 1";
				seasonOrderMap.put(it, getSeasonSortOrder(sl));
				epNumMap.put(it, extractEpisodeSortNumber(it, i + 1));
			}

			Collections.sort(episodeList, new Comparator<HashMap<String, Object>>() {
				@Override
				public int compare(HashMap<String, Object> a, HashMap<String, Object> b) {
					int sa = seasonOrderMap.get(a) != null ? seasonOrderMap.get(a) : 1;
					int sb = seasonOrderMap.get(b) != null ? seasonOrderMap.get(b) : 1;
					if (sa != sb) return Integer.compare(sa, sb);
					double ea = epNumMap.get(a) != null ? epNumMap.get(a) : 0;
					double eb = epNumMap.get(b) != null ? epNumMap.get(b) : 0;
					if (Double.compare(ea, eb) != 0) return Double.compare(ea, eb);
					int oa = origIdxMap.get(a) != null ? origIdxMap.get(a) : 0;
					int ob = origIdxMap.get(b) != null ? origIdxMap.get(b) : 0;
					return Integer.compare(oa, ob);
				}
			});
			if (isNewestFirst) {
				Collections.reverse(episodeList);
			}
		}

		rebuildSeasonGroupsAndTabs(true);
	}

	private void rebuildSeasonGroupsAndTabs(boolean autoSelectCurrent) {
		seasonTabNames.clear();
		seasonGlobalIndices.clear();
		if (episodeList == null || episodeList.isEmpty()) return;

		boolean anyExplicitSeason = false;
		for (int i = 0; i < episodeList.size(); i++) {
			if (!extractRawSeasonLabel(episodeList.get(i)).isEmpty()) {
				anyExplicitSeason = true;
				break;
			}
		}

		java.util.LinkedHashMap<String, ArrayList<Integer>> grouped = new java.util.LinkedHashMap<>();
		for (int i = 0; i < episodeList.size(); i++) {
			String sl = extractRawSeasonLabel(episodeList.get(i));
			if (sl.isEmpty()) sl = anyExplicitSeason ? "Season 1" : "Semua";
			ArrayList<Integer> bucket = grouped.get(sl);
			if (bucket == null) {
				bucket = new ArrayList<>();
				grouped.put(sl, bucket);
			}
			bucket.add(i);
		}

		ArrayList<String> orderedKeys = new ArrayList<>(grouped.keySet());
		Collections.sort(orderedKeys, new Comparator<String>() {
			@Override
			public int compare(String a, String b) {
				return Integer.compare(getSeasonSortOrder(a), getSeasonSortOrder(b));
			}
		});
		for (String k : orderedKeys) {
			seasonTabNames.add(k);
			seasonGlobalIndices.add(grouped.get(k));
		}

		if (autoSelectCurrent) {
			selectedSeasonTabIndex = findSeasonTabIndexForGlobal(currentEpisodeIndex);
		} else if (selectedSeasonTabIndex < 0 || selectedSeasonTabIndex >= seasonTabNames.size()) {
			selectedSeasonTabIndex = 0;
		}

		renderSeasonTabsBar();
		bindEpisodeRecyclerForSelectedSeason(false);
	}

	private int findSeasonTabIndexForGlobal(int globalIdx) {
		for (int s = 0; s < seasonGlobalIndices.size(); s++) {
			if (seasonGlobalIndices.get(s).contains(globalIdx)) return s;
		}
		return 0;
	}

	private void syncSeasonTabForCurrentEpisode() {
		if (seasonGlobalIndices.isEmpty()) return;
		int targetTab = findSeasonTabIndexForGlobal(currentEpisodeIndex);
		if (targetTab != selectedSeasonTabIndex) {
			selectedSeasonTabIndex = targetTab;
			renderSeasonTabsBar();
		}
		bindEpisodeRecyclerForSelectedSeason(true);
	}

	private int findNextChronologicalEpisodeIndex() {
		if (episodeList == null || episodeList.size() <= 1) return -1;
		if (currentEpisodeIndex < 0 || currentEpisodeIndex >= episodeList.size()) return -1;

		HashMap<String, Object> curItem = episodeList.get(currentEpisodeIndex);
		int curSeason = getSeasonSortOrder(extractRawSeasonLabel(curItem));
		double curNum = extractEpisodeSortNumber(curItem, currentEpisodeIndex + 1);

		int[] candidates = new int[]{currentEpisodeIndex - 1, currentEpisodeIndex + 1};
		for (int cand : candidates) {
			if (cand < 0 || cand >= episodeList.size()) continue;
			HashMap<String, Object> candItem = episodeList.get(cand);
			int candSeason = getSeasonSortOrder(extractRawSeasonLabel(candItem));
			double candNum = extractEpisodeSortNumber(candItem, cand + 1);
			if (candSeason > curSeason || (candSeason == curSeason && candNum > curNum)) {
				return cand;
			}
		}
		return -1;
	}

	private void updateFullscreenPlayerTitle() {
		if (textPlayerTitle == null || isOfflineLocalPlayback()) return;
		String baseTitle = !detailTitle.isEmpty()
			? detailTitle.trim()
			: (textJudul != null ? textJudul.getText().toString().trim() : "");
		if (baseTitle.isEmpty()) return;
		String epChip = "";
		if (episodeList != null && currentEpisodeIndex >= 0 && currentEpisodeIndex < episodeList.size()) {
			epChip = formatCleanEpisodeChip(episodeList.get(currentEpisodeIndex), currentEpisodeIndex + 1);
		}
		if (epChip.isEmpty()) {
			textPlayerTitle.setText(baseTitle);
		} else {
			String low = epChip.toLowerCase(Locale.US);
			if (low.startsWith("ep") || low.startsWith("ova") || low.startsWith("movie") || low.startsWith("sp")) {
				textPlayerTitle.setText(baseTitle + " " + epChip);
			} else {
				textPlayerTitle.setText(baseTitle + " Ep " + epChip);
			}
		}
	}

	private void ensureSeasonTabsBarView() {
		if (seasonTabsScroll != null || recyclerEpisode == null) return;
		if (!(recyclerEpisode.getParent() instanceof LinearLayout)) return;
		LinearLayout parent = (LinearLayout) recyclerEpisode.getParent();
		float d = getResources().getDisplayMetrics().density;

		seasonTabsScroll = new android.widget.HorizontalScrollView(this);
		seasonTabsScroll.setHorizontalScrollBarEnabled(false);
		seasonTabsScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
		LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		scLp.topMargin = (int) (10 * d);
		seasonTabsScroll.setLayoutParams(scLp);
		seasonTabsScroll.setVisibility(View.GONE);

		seasonTabsRow = new LinearLayout(this);
		seasonTabsRow.setOrientation(LinearLayout.HORIZONTAL);
		seasonTabsRow.setGravity(Gravity.CENTER_VERTICAL);
		seasonTabsScroll.addView(seasonTabsRow);

		int idx = parent.indexOfChild(recyclerEpisode);
		if (idx >= 0) parent.addView(seasonTabsScroll, idx);
		else parent.addView(seasonTabsScroll);
	}

	private void renderSeasonTabsBar() {
		ensureSeasonTabsBarView();
		if (seasonTabsScroll == null || seasonTabsRow == null) return;
		if (seasonTabNames.size() <= 1) {
			seasonTabsScroll.setVisibility(View.GONE);
			return;
		}

		seasonTabsScroll.setVisibility(View.VISIBLE);
		seasonTabsRow.removeAllViews();
		float d = getResources().getDisplayMetrics().density;

		for (int i = 0; i < seasonTabNames.size(); i++) {
			final int tabIdx = i;
			boolean isSel = (i == selectedSeasonTabIndex);
			TextView tab = new TextView(this);
			tab.setText(seasonTabNames.get(i));
			tab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
			tab.setTypeface(getOutfitTypeface(), isSel ? Typeface.BOLD : Typeface.NORMAL);
			tab.setTextColor(isSel ? Color.parseColor("#0B0C10") : Color.parseColor("#CBD5E1"));
			tab.setPadding((int) (14 * d), (int) (7 * d), (int) (14 * d), (int) (7 * d));

			GradientDrawable bg;
			if (isSel) {
				bg = new GradientDrawable(
					GradientDrawable.Orientation.TL_BR,
					new int[]{Color.parseColor("#60A5FA"), Color.parseColor("#E0F2FE")}
				);
			} else {
				bg = new GradientDrawable();
				bg.setColor(Color.parseColor("#141824"));
				bg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#24FFFFFF"));
			}
			bg.setCornerRadius(100f * d);
			tab.setBackground(bg);

			LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			tLp.rightMargin = (int) (8 * d);
			tab.setLayoutParams(tLp);
			tab.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (selectedSeasonTabIndex == tabIdx) return;
					selectedSeasonTabIndex = tabIdx;
					renderSeasonTabsBar();
					bindEpisodeRecyclerForSelectedSeason(false);
				}
			});
			seasonTabsRow.addView(tab);
		}
	}

	private void bindEpisodeRecyclerForSelectedSeason(boolean scrollToCurrent) {
		if (recyclerEpisode == null || seasonGlobalIndices.isEmpty()) return;
		if (selectedSeasonTabIndex < 0 || selectedSeasonTabIndex >= seasonGlobalIndices.size()) {
			selectedSeasonTabIndex = 0;
		}
		ArrayList<Integer> indices = seasonGlobalIndices.get(selectedSeasonTabIndex);
		recyclerEpisode.setAdapter(new RecyclerEpisodeAdapter(episodeList, indices));
		if (scrollToCurrent) {
			int localPos = indices.indexOf(currentEpisodeIndex);
			if (localPos >= 0) {
				recyclerEpisode.scrollToPosition(localPos);
			}
		}
	}

	private void handleCatalogJson(String _response) {
		isDetailLoading = false;
		isRekomLoading = false;
		clearDetailShimmer();

		String targetSlug = currentSlug;
		if (targetSlug != null && !targetSlug.isEmpty()) {
			try {
				JSONArray jsonArray = new JSONArray(_response);
				for (int i = 0; i < jsonArray.length(); i++) {
					JSONObject obj = jsonArray.getJSONObject(i);
					if (targetSlug.equals(obj.optString("slug"))) {
						detailTitle = obj.optString("title");
						detailSynopsis = cleanSynopsisText(obj.optString("synopsis"));
						detailStatus = obj.optString("status", "Ongoing");
						if (detailStatus.isEmpty()) detailStatus = "Ongoing";

						String durRaw = obj.optString("duration", "").trim();
						if (!durRaw.isEmpty()) {
							String onlyNum = durRaw.replaceAll("[^0-9]", "");
							detailDurationText = !onlyNum.isEmpty() ? (onlyNum + " menit") : durRaw;
						}

						detailCover = obj.optString("cover").trim();
						if (detailCover.contains("i.ibb.co.com")) {
							detailCover = detailCover.replace("i.ibb.co.com", "i.ibb.co");
						}
						if (detailCover.startsWith("http://")) {
							detailCover = detailCover.replace("http://", "https://");
						}
						String released = obj.optString("released");

						detailFirstGenre = "-";
						currentGenresList.clear();
						StringBuilder allGenresSb = new StringBuilder();
						JSONArray genresArray = obj.optJSONArray("genres");
						if (genresArray != null && genresArray.length() > 0) {
							detailFirstGenre = genresArray.optString(0);
							for (int g = 0; g < genresArray.length(); g++) {
								String gStr = genresArray.optString(g).trim();
								if (!gStr.isEmpty()) {
									currentGenresList.add(gStr.toLowerCase());
									if (allGenresSb.length() > 0) allGenresSb.append(", ");
									allGenresSb.append(gStr);
								}
							}
						}
						detailAllGenres = allGenresSb.length() > 0 ? allGenresSb.toString() : detailFirstGenre;

						if (released.length() >= 4) {
							detailYear = released.substring(released.length() - 4);
						}

						if (textJudul != null) {
							textJudul.setAllCaps(false);
							textJudul.setText(detailTitle);
						}
						if (textRating != null) textRating.setText(detailStatus);
						if (textYear != null) textYear.setText(detailYear);
						if (textGenre != null) textGenre.setText(detailFirstGenre);
						if (textDurationMeta != null) textDurationMeta.setText(detailDurationText);
						if (textViewsMeta != null) textViewsMeta.setText(formatViewsText(detailViewsCount));

						if (imagePoster != null && !detailCover.isEmpty() && !isFinishing() && !isDestroyed()) {
							Glide.with(getApplicationContext()).load(Uri.parse(detailCover)).circleCrop().into(imagePoster);
						}

						DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
						mgr.activeTitle = detailTitle;
						mgr.activeCoverUrl = detailCover;
						refreshDownloadButtonForCurrentEpisode();
						break;
					}
				}

				ArrayList<HashMap<String, Object>> allList = new Gson().fromJson(_response, new TypeToken<ArrayList<HashMap<String, Object>>>(){}.getType());
				if (allList != null) {
					allList.removeAll(Collections.singleton(null));
				}
				if (false && allList != null && recyclerRekomendasi != null) {
					ArrayList<HashMap<String, Object>> smartRekomList = getSmartRecommendations(allList, targetSlug, 6);
					recyclerRekomendasi.setAdapter(new RecyclerRekomendasiAdapter(smartRekomList));
				}
			} catch (Throwable e) {
				e.printStackTrace();
			}
		}
		applyOutfitToAllViews();
		checkStopShimmerIfDone();
	}

	private Set<String> extractKeywords(String text) {
		Set<String> keywords = new HashSet<>();
		if (text == null || text.isEmpty()) return keywords;

		Set<String> stopWords = new HashSet<>(Arrays.asList(
			"yang", "dan", "di", "ke", "dari", "ini", "itu", "untuk", "dengan", "pada", "adalah",
			"sebagai", "dalam", "tidak", "akan", "oleh", "ia", "dia", "mereka", "nya", "atau",
			"the", "of", "and", "in", "to", "a", "is", "for", "with", "on", "as", "by", "at",
			"sub", "indo", "episode", "season", "donghua", "anime", "cerita", "kisah", "dunia"
		));

		String[] tokens = text.toLowerCase().replaceAll("[^a-z0-9\\s]", " ").split("\\s+");
		for (String t : tokens) {
			if (t.length() >= 3 && !stopWords.contains(t)) {
				keywords.add(t);
			}
		}
		return keywords;
	}

	private ArrayList<HashMap<String, Object>> getSmartRecommendations(
			ArrayList<HashMap<String, Object>> allList,
			String currentSlug,
			int maxCount) {

		final Set<String> baseTitleWords = extractKeywords(detailTitle);
		final Set<String> baseSynopsisWords = extractKeywords(detailSynopsis);
		final Set<String> baseGenres = new HashSet<>(currentGenresList);

		ArrayList<ScoredAnimeItem> scoredItems = new ArrayList<>();

		for (HashMap<String, Object> item : allList) {
			String slug = item.get("slug") != null ? item.get("slug").toString() : "";
			if (slug.isEmpty() || slug.equals(currentSlug)) continue;

			int score = 0;

			Object rawGenres = item.get("genres");
			if (rawGenres instanceof List) {
				for (Object gObj : (List<?>) rawGenres) {
					if (gObj != null && baseGenres.contains(gObj.toString().trim().toLowerCase())) {
						score += 12;
					}
				}
			} else if (rawGenres != null) {
				String gStr = rawGenres.toString().toLowerCase();
				for (String bg : baseGenres) {
					if (gStr.contains(bg)) score += 12;
				}
			}

			String itemTitle = item.get("title") != null ? item.get("title").toString() : "";
			Set<String> itemTitleWords = extractKeywords(itemTitle);
			for (String w : itemTitleWords) {
				if (baseTitleWords.contains(w)) {
					score += 15;
				}
			}

			String itemSynopsis = item.get("synopsis") != null ? item.get("synopsis").toString() : "";
			Set<String> itemSynopsisWords = extractKeywords(itemSynopsis);
			for (String sw : itemSynopsisWords) {
				if (baseSynopsisWords.contains(sw)) {
					score += 4;
				}
			}

			String itemStatus = item.get("status") != null ? item.get("status").toString() : "";
			if (!detailStatus.isEmpty() && detailStatus.equalsIgnoreCase(itemStatus)) {
				score += 2;
			}

			scoredItems.add(new ScoredAnimeItem(item, score));
		}

		Collections.sort(scoredItems, new Comparator<ScoredAnimeItem>() {
			@Override
			public int compare(ScoredAnimeItem a, ScoredAnimeItem b) {
				return Integer.compare(b.score, a.score);
			}
		});

		ArrayList<HashMap<String, Object>> result = new ArrayList<>();
		for (int i = 0; i < Math.min(maxCount, scoredItems.size()); i++) {
			result.add(scoredItems.get(i).item);
		}
		return result;
	}

	private Drawable createShimmerDrawable(final float cornerRadiusPx) {
		GradientDrawable gd = new GradientDrawable();
		gd.setColor(Color.parseColor("#131620"));
		gd.setCornerRadius(cornerRadiusPx);
		return gd;
	}

	private Integer savedTitleTextColor = null;
	private Integer savedDurationTextColor = null;
	private Integer savedViewsTextColor = null;

	private void startLoadingShimmer() {
		float d = getResources().getDisplayMetrics().density;

		if (imagePoster != null) {
			imagePoster.setImageDrawable(createShimmerDrawable(24 * d));
		}
		if (textJudul != null) {
			if (savedTitleTextColor == null) savedTitleTextColor = textJudul.getCurrentTextColor();
			textJudul.setTextColor(Color.TRANSPARENT);
			textJudul.setText("                        ");
			textJudul.setBackground(createShimmerDrawable(6 * d));
		}
		if (textDurationMeta != null) {
			if (savedDurationTextColor == null) savedDurationTextColor = textDurationMeta.getCurrentTextColor();
			textDurationMeta.setTextColor(Color.TRANSPARENT);
			textDurationMeta.setText("        ");
			textDurationMeta.setBackground(createShimmerDrawable(4 * d));
		}
		if (textViewsMeta != null) {
			if (savedViewsTextColor == null) savedViewsTextColor = textViewsMeta.getCurrentTextColor();
			textViewsMeta.setTextColor(Color.TRANSPARENT);
			textViewsMeta.setText("         ");
			textViewsMeta.setBackground(createShimmerDrawable(4 * d));
		}

		if (recyclerEpisode != null) {
			recyclerEpisode.setAdapter(new ShimmerEpisodeAdapter(6));
		}

		if (recyclerRekomendasi != null) {
			recyclerRekomendasi.setAdapter(new ShimmerRekomendasiAdapter(6));
		}
	}

	private void clearDetailShimmer() {
		if (textJudul != null) {
			textJudul.setBackground(null);
			if (savedTitleTextColor != null) textJudul.setTextColor(savedTitleTextColor);
		}
		if (textDurationMeta != null) {
			textDurationMeta.setBackground(null);
			if (savedDurationTextColor != null) textDurationMeta.setTextColor(savedDurationTextColor);
		}
		if (textViewsMeta != null) {
			textViewsMeta.setBackground(null);
			if (savedViewsTextColor != null) textViewsMeta.setTextColor(savedViewsTextColor);
		}
	}

	private void checkStopShimmerIfDone() {
		if (!isDetailLoading && !isEpisodesLoading && !isRekomLoading) {
			if (commentSkeletonHelper != null) {
			commentSkeletonHelper.stop();
		}
		if (shimmerAnimator != null) {
				shimmerAnimator.cancel();
				shimmerAnimator = null;
			}
		}
	}

	private void initializeLogic() {
		getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

		Window window = getWindow();
		WindowCompat.setDecorFitsSystemWindows(window, false);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
			window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			window.setStatusBarColor(Color.TRANSPARENT);
			window.setNavigationBarColor(Color.parseColor("#0B0C10"));
		}

		watchMainColumnView = findViewById(R.id.watchMainColumn);
		int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
		if (resId > 0) {
			defaultPortraitStatusBarPx = getResources().getDimensionPixelSize(resId);
		}
		if (defaultPortraitStatusBarPx <= 0) {
			defaultPortraitStatusBarPx = (int) (28 * getResources().getDisplayMetrics().density);
		}
		cachedStatusBarInsetPx = defaultPortraitStatusBarPx;
		if (rootWatchView != null) {
			rootWatchView.setPadding(0, 0, 0, 0);
			androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(rootWatchView, new androidx.core.view.OnApplyWindowInsetsListener() {
				@NonNull
				@Override
				public WindowInsetsCompat onApplyWindowInsets(@NonNull View v, @NonNull WindowInsetsCompat insets) {
					int st = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
					int cut = insets.getInsets(WindowInsetsCompat.Type.displayCutout()).top;
					int topInset = Math.max(st, cut);
					int nb = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
					int ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
					if (!isFullscreen && topInset > 0) {
						cachedStatusBarInsetPx = topInset;
					}
					if (!isFullscreen) {
						cachedNavBarInsetPx = Math.max(nb, ime);
					}
					applyWatchMainColumnInsets();
					updateCinemaGradientDrawables(ambientPrimaryColor, ambientSecondaryColor);
					return insets;
				}
			});
			applyWatchMainColumnInsets();
		}

		if (layoutPlayer != null) {
			layoutPlayer.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
				@Override
				public void onLayoutChange(View v, int left, int top, int right, int bottom, int oldLeft, int oldTop, int oldRight, int oldBottom) {
					if ((right - left) != (oldRight - oldLeft) || (bottom - top) != (oldBottom - oldTop)) {
						adjustVideoAspectRatio();
						updateCinemaGradientDrawables(ambientPrimaryColor, ambientSecondaryColor);
					}
				}
			});
		}

		if (btnLock != null) {
			btnLock.setVisibility(View.GONE);
		}

		String slug = getIntent().getStringExtra("slug");
		if (slug == null || slug.trim().isEmpty()) {
			Uri deepUri = getIntent().getData();
			if (deepUri != null) {
				String qSlug = deepUri.getQueryParameter("slug");
				if (qSlug != null && !qSlug.trim().isEmpty()) {
					slug = qSlug.trim();
				} else {
					List<String> segs = deepUri.getPathSegments();
					if (segs != null && !segs.isEmpty()) {
						if ("share".equalsIgnoreCase(segs.get(0)) && segs.size() > 1) {
							slug = segs.get(1);
						} else {
							slug = segs.get(0);
						}
					}
				}
				String qEp = deepUri.getQueryParameter("ep");
				if (qEp == null || qEp.trim().isEmpty()) qEp = deepUri.getQueryParameter("episode");
				if (qEp != null && !qEp.trim().isEmpty()) {
					pendingHistoryEpisode = qEp.trim();
				}
			}
		}
		currentSlug = slug != null ? slug.trim() : "";
		final String localFilePath = getIntent().getStringExtra("local_file_path");
		final boolean isFullscreenOnly = getIntent().getBooleanExtra("fullscreen_only", false);
		final String localTitle = getIntent().getStringExtra("local_title");
		final String localEpisode = getIntent().getStringExtra("local_episode");

		DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		boolean resumeFlag = getIntent().getBooleanExtra("resume_mini_player", false);
		boolean canResumeMini = (resumeFlag || (mgr.isMiniPlayerActive && currentSlug.equals(mgr.activeSlug))) && mgr.sharedMediaPlayer != null;
		isResumingFromMiniPlayer = canResumeMini;

		_WatchUI();
		setupCommentSection();
		attachStatsListener();
		attachFavoriteListener();
		updateBottomDividerState();
		loadUsersAndStickersFromFirebase();
		refreshDownloadButtonForCurrentEpisode();

		if (recyclerEpisode != null) {
			recyclerEpisode.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
		}

		if (recyclerRekomendasi != null) {
			recyclerRekomendasi.setLayoutManager(new GridLayoutManager(this, 3));
			recyclerRekomendasi.setNestedScrollingEnabled(false);
		}

		if (canResumeMini) {
			initialEpisodeStarted = true;
			hasVideoRenderedOnce = true;
			mediaPlayer = mgr.sharedMediaPlayer;
			mgr.isMiniPlayerActive = false;
			if (playerLoading != null) playerLoading.setVisibility(View.GONE);
			if (playerTextureView != null) {
				playerTextureView.setVisibility(View.VISIBLE);
				playerTextureView.setAlpha(1f);
				if (playerTextureView.isAvailable() && playerTextureView.getSurfaceTexture() != null) {
					try {
						playerSurface = new Surface(playerTextureView.getSurfaceTexture());
						mediaPlayer.setSurface(playerSurface);
					} catch (Exception ignored) {}
				}
			}

			currentPlayingUrl = mgr.activeStreamUrl;
			currentEpisodeIndex = mgr.activeEpisodeIndex;
			selectedServerIndex = mgr.activeSelectedServerIndex;
			selectedQualityIndex = mgr.activeSelectedQualityIndex;
			isAutoQualityMode = mgr.activeIsAutoQuality;

			if (!mgr.activeEpisodeList.isEmpty()) {
				episodeList = new ArrayList<>(mgr.activeEpisodeList);
			}
			if (!mgr.activeServerNames.isEmpty()) {
				currentEpisodeServerNames = new ArrayList<>(mgr.activeServerNames);
				currentEpisodeServerUrls = new ArrayList<>(mgr.activeServerUrls);
			}
			if (!mgr.activeQualityNames.isEmpty()) {
				qualityNames.clear();
				for (String q : mgr.activeQualityNames) {
					qualityNames.add("Auto".equalsIgnoreCase(q.trim()) ? "Auto" : StreamExtractorHelper.normalizeResolutionToP(q));
				}
				qualityUrls = new ArrayList<>(mgr.activeQualityUrls);
				if (!isAutoQualityMode && selectedQualityIndex >= 0 && selectedQualityIndex < qualityNames.size()) {
					manualLockedQualityLabel = qualityNames.get(selectedQualityIndex);
				}
				updateQualityBadgeText();
			}
			if (textActionServer != null && !mgr.activeServerName.isEmpty()) {
				textActionServer.setText(formatServerDisplayName(mgr.activeServerName));
			}

			if (textJudul != null && !mgr.cachedDetailTitle.isEmpty() && currentSlug.equals(mgr.cachedDetailSlug)) {
				detailTitle = mgr.cachedDetailTitle;
				detailCover = mgr.cachedDetailCover;
				detailSynopsis = mgr.cachedDetailSynopsis;
				detailAllGenres = mgr.cachedDetailGenres;
				detailStatus = mgr.cachedDetailStatus;
				detailYear = mgr.cachedDetailYear;
				textJudul.setAllCaps(false);
				textJudul.setText(detailTitle);
				if (textGenre != null) textGenre.setText(detailAllGenres);
			}
			final String cachedCatalogSnap = mgr.cachedAllCatalogJson;
			final String cachedEpisodesSnap = mgr.cachedEpisodesJson;
			if (!cachedCatalogSnap.isEmpty() && !cachedEpisodesSnap.isEmpty()) {
				handleCatalogJson(cachedCatalogSnap);
				handleEpisodesJson(cachedEpisodesSnap, true);
			} else {
				View postTarget = playerTextureView != null ? playerTextureView : rootWatchView;
				Runnable restoreTask = new Runnable() {
					@Override
					public void run() {
						if (isFinishing() || isDestroyed()) return;
						if (!cachedCatalogSnap.isEmpty()) {
							handleCatalogJson(cachedCatalogSnap);
						} else {
							req_watch.startRequestNetwork("GET", CATALOG_URL, "", _req_watch_request_listener);
						}
						if (!cachedEpisodesSnap.isEmpty()) {
							handleEpisodesJson(cachedEpisodesSnap, true);
						} else {
							req_watch.startRequestNetwork("GET", CATALOG_URL + "?slug=" + currentSlug, "slug", _req_watch_request_listener);
						}
					}
				};
				if (postTarget != null) postTarget.post(restoreTask);
				else restoreTask.run();
			}
			refreshDownloadButtonForCurrentEpisode();
		} else if (localFilePath != null && !localFilePath.trim().isEmpty()) {
			// Hentikan miniplayer aktif saat memutar video mode offline
			mgr.stopAndCloseEverything(this);
			isResumingFromMiniPlayer = false;
			initialEpisodeStarted = true;
			detailTitle = (localTitle != null && !localTitle.trim().isEmpty()) ? localTitle.trim() : "Video Offline";
			String epDisp = (localEpisode != null && !localEpisode.trim().isEmpty()) ? localEpisode.trim() : "";
			if (textPlayerTitle != null) {
				textPlayerTitle.setText(epDisp.isEmpty() ? detailTitle : (detailTitle + " - " + epDisp));
			}
			if (textJudul != null) textJudul.setText(detailTitle);
			currentPlayingUrl = localFilePath.trim();
			final int savedOfflinePos = getSharedPreferences("dongflix_offline_progress", MODE_PRIVATE)
				.getInt("pos_" + currentPlayingUrl, 0);
			View postRoot = playerTextureView != null ? playerTextureView : rootWatchView;
			if (postRoot != null) {
				postRoot.post(new Runnable() {
					@Override
					public void run() {
						if (isFinishing() || isDestroyed()) return;
						if (isFullscreenOnly && !isFullscreen) {
							toggleFullscreen();
						}
						if (btnFullscreen != null) {
							btnFullscreen.setVisibility(isFullscreenOnly ? View.GONE : View.VISIBLE);
						}
						if (btnFullscreenEpisodes != null && isFullscreenOnly) {
							btnFullscreenEpisodes.setVisibility(View.GONE);
						}
						playVideoUrl(currentPlayingUrl, savedOfflinePos);
					}
				});
			}
		} else {
			mgr.stopAndCloseEverything(this);
			setCenterLoadingVisible(true);
			startLoadingShimmer();
			loadWatchHistoryFromFirebase();
			networkReqStartMs = System.currentTimeMillis();
			String cachedCatalog = mgr.cachedAllCatalogJson;
			if (cachedCatalog != null && !cachedCatalog.isEmpty()) {
				handleCatalogJson(cachedCatalog);
			} else {
				if (playerHandler == null) playerHandler = new Handler(Looper.getMainLooper());
				playerHandler.postDelayed(new Runnable() {
					@Override public void run() {
						if (isFinishing() || isDestroyed()) return;
						req_watch.startRequestNetwork("GET", CATALOG_URL, "", _req_watch_request_listener);
					}
				}, 2500L);
			}
			StreamExtractorHelper.fetchDetailJson(currentSlug, new StreamExtractorHelper.DetailJsonCallback() {
				@Override
				public void onResult(String json) {
					if (isFinishing() || isDestroyed()) return;
					if (json != null && !json.isEmpty()) {
						DongflixPlayerManager.getInstance().cachedEpisodesJson = json;
						handleEpisodesJson(json, true);
					} else {
						req_watch.startRequestNetwork("GET", CATALOG_URL + "?slug=" + currentSlug, "slug", _req_watch_request_listener);
					}
				}
			});
		}

		_initPlayerViews();
		applyOutfitToAllViews();

		if (isResumingFromMiniPlayer && mediaPlayer != null) {
			try {
				mediaPlayer.setOnVideoSizeChangedListener(new DongflixExoPlayer.OnVideoSizeChangedListener() {
					@Override
					public void onVideoSizeChanged(DongflixExoPlayer mp, int width, int height) {
						if (width > 0 && height > 0) {
							currentVideoWidth = width;
							currentVideoHeight = height;
							adjustVideoAspectRatio();
						}
					}
				});
				int dur = mediaPlayer.getDuration();
				if (playerSeekBar != null && dur > 0) playerSeekBar.setMax(dur);
				if (btnPlay != null) {
					btnPlay.setEnabled(true);
					btnPlay.setAlpha(1.0f);
					btnPlay.setImageResource(mediaPlayer.isPlaying() ? R.drawable.ic_player_pause : R.drawable.ic_player_play);
				}
				int vw = mediaPlayer.getVideoWidth();
				int vh = mediaPlayer.getVideoHeight();
				if (vw > 0 && vh > 0) {
					currentVideoWidth = vw;
					currentVideoHeight = vh;
					adjustVideoAspectRatio();
				}
				if (playerHandler != null && progressLoop != null) {
					playerHandler.removeCallbacks(progressLoop);
					playerHandler.post(progressLoop);
				}
				attachBufferingListenerToPlayer(mediaPlayer);
				resetControlsTimer();
			} catch (Exception ignored) {}
		}
	}

	public void _WatchUI() {
		GradientDrawable topGrad = new GradientDrawable(
			GradientDrawable.Orientation.TOP_BOTTOM,
			new int[]{0xCC000000, 0x00000000}
		);
		if (gradientTop != null) gradientTop.setBackground(topGrad);

		GradientDrawable botGrad = new GradientDrawable(
			GradientDrawable.Orientation.BOTTOM_TOP,
			new int[]{0xCC000000, 0x00000000}
		);
		if (gradientBottom != null) gradientBottom.setBackground(botGrad);

		View[] seekPills = {animSeekLeft, animSeekRight, pillSpeedHold};
		for (View pill : seekPills) {
			if (pill != null) {
				GradientDrawable pillBg = new GradientDrawable();
				pillBg.setCornerRadius(100f);
				pillBg.setColor(0xB3000000);
				pill.setBackground(pillBg);
			}
		}

		if (btnUnlockScreen != null) {
			GradientDrawable lockBg = new GradientDrawable();
			lockBg.setCornerRadius(100f);
			lockBg.setColor(0xCC0B0D11);
			btnUnlockScreen.setBackground(lockBg);
		}

		if (btnFullscreenEpisodes != null) {
			btnFullscreenEpisodes.setBackgroundColor(Color.TRANSPARENT);
		}

		if (iconExpandDetail != null) {
			iconExpandDetail.setColorFilter(Color.parseColor("#CBD5E1"), PorterDuff.Mode.SRC_IN);
		}

		refreshChipVisuals();

		if (btnSortEpisodes != null) {
			GradientDrawable sortBg = new GradientDrawable();
			sortBg.setCornerRadius(100f);
			sortBg.setColor(Color.parseColor("#12141A"));
			btnSortEpisodes.setBackground(sortBg);
		}

		if (btnSortEpisodes != null) {
			applyShapeRipple(btnSortEpisodes, 100f, Color.parseColor("#12141A"), Color.parseColor("#24FFFFFF"));
		}

		float d = getResources().getDisplayMetrics().density;
		View[] actionPills = {pillLikeDislike, btnActionFavorite, btnActionServer, btnActionDownload, btnActionShare, btnActionReport};
		for (View btn : actionPills) {
			if (btn != null) {
				applyShapeRipple(btn, 100f, Color.parseColor("#12141A"), Color.parseColor("#24FFFFFF"));
			}
		}
		if (btnActionLike != null) applyShapeRipple(btnActionLike, 100f, Color.TRANSPARENT, 0);
		if (btnActionDislike != null) applyShapeRipple(btnActionDislike, 100f, Color.TRANSPARENT, 0);
		if (btnFill != null) applyShapeRipple(btnFill, 100f, Color.TRANSPARENT, 0);
		if (btnOpenDetail != null) applyShapeRipple(btnOpenDetail, 12f, Color.TRANSPARENT, 0);

		if (imageActionReportView != null) {
			imageActionReportView.setColorFilter(Color.parseColor("#F87171"), PorterDuff.Mode.SRC_IN);
		}
		if (textActionReportView != null) {
			textActionReportView.setTextColor(Color.parseColor("#F87171"));
		}

		refreshLikeDislikeVisuals();
		refreshFavoriteVisuals();
		initSkipOpAndTimingUi();
	}

	private void initSkipOpAndTimingUi() {
		float d = getResources().getDisplayMetrics().density;

		LinearLayout bottomRightBar = findViewById(R.id.linear2);
		if (bottomRightBar != null && btnSkipOp == null) {
			btnSkipOp = new LinearLayout(this);
			btnSkipOp.setOrientation(LinearLayout.HORIZONTAL);
			btnSkipOp.setGravity(Gravity.CENTER_VERTICAL);
			btnSkipOp.setPadding((int) (6 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
			btnSkipOp.setClickable(true);
			btnSkipOp.setFocusable(true);
			btnSkipOp.setVisibility(View.GONE);
			applyShapeRipple(btnSkipOp, 100f, Color.TRANSPARENT, 0);

			tvSkipOpLabel = new TextView(this);
			tvSkipOpLabel.setText("Lewati Intro");
			tvSkipOpLabel.setTextColor(Color.WHITE);
			tvSkipOpLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
			tvSkipOpLabel.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			btnSkipOp.addView(tvSkipOpLabel);

			ImageView ivSkip = new ImageView(this);
			LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
			ivLp.leftMargin = (int) (4 * d);
			ivSkip.setLayoutParams(ivLp);
			ivSkip.setImageResource(R.drawable.ic_next);
			ivSkip.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
			btnSkipOp.addView(ivSkip);

			LinearLayout.LayoutParams skipLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			skipLp.leftMargin = (int) (10 * d);
			btnSkipOp.setLayoutParams(skipLp);
			btnSkipOp.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					boolean isOutro = skipOpTargetIsOutro;
					int targetMs = isOutro ? epOutroEndMs : epIntroEndMs;
					if (mediaPlayer != null && targetMs > 0) {
						try {
							int dur = mediaPlayer.getDuration();
							int safeTarget = (dur > 0) ? Math.min(targetMs, Math.max(0, dur - 500)) : targetMs;
							skipCooldownUntilMs = System.currentTimeMillis() + 2000L;
							seekPlayerExact(mediaPlayer, safeTarget);
							savedSeekPosition = safeTarget;
							lastKnownPositionMs = safeTarget;
							lastObservedProgressMs = safeTarget;
							lastProgressAdvanceMs = System.currentTimeMillis();
							if (playerSeekBar != null) {
								playerSeekBar.setProgress(safeTarget);
							}
							btnSkipOp.setVisibility(View.GONE);
							resetControlsTimer();
							android.widget.Toast.makeText(WatchActivity.this,
								isOutro ? "Melewati Outro" : "Melewati Intro",
								android.widget.Toast.LENGTH_SHORT).show();
						} catch (Exception ignored) {}
					}
				}
			});
			int fsIdx = (btnFullscreen != null) ? bottomRightBar.indexOfChild(btnFullscreen) : -1;
			if (fsIdx >= 0) {
				bottomRightBar.addView(btnSkipOp, fsIdx);
			} else {
				bottomRightBar.addView(btnSkipOp);
			}
		}

		if (btnActionShare != null && btnActionTiming == null && btnActionShare.getParent() instanceof LinearLayout) {
			LinearLayout actionRow = (LinearLayout) btnActionShare.getParent();
			btnActionTiming = new LinearLayout(this);
			btnActionTiming.setOrientation(LinearLayout.HORIZONTAL);
			btnActionTiming.setGravity(Gravity.CENTER_VERTICAL);
			btnActionTiming.setPadding((int) (16 * d), (int) (10 * d), (int) (16 * d), (int) (10 * d));
			btnActionTiming.setClickable(true);
			btnActionTiming.setFocusable(true);
			LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			pillLp.leftMargin = (int) (10 * d);
			btnActionTiming.setLayoutParams(pillLp);

			ImageView ivTiming = new ImageView(this);
			LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams((int) (17 * d), (int) (17 * d));
			ivLp.rightMargin = (int) (6 * d);
			ivTiming.setLayoutParams(ivLp);
			ivTiming.setImageResource(R.drawable.ic_timing_clock);
			ivTiming.setColorFilter(Color.parseColor("#E5E7EB"), PorterDuff.Mode.SRC_IN);
			btnActionTiming.addView(ivTiming);

			TextView tvTiming = new TextView(this);
			tvTiming.setText("Tambahkan Timing");
			tvTiming.setTextColor(Color.parseColor("#E5E7EB"));
			tvTiming.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			tvTiming.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			btnActionTiming.addView(tvTiming);

			applyShapeRipple(btnActionTiming, 100f, Color.parseColor("#12141A"), Color.parseColor("#24FFFFFF"));
			btnActionTiming.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showAddTimingBottomSheet();
				}
			});

			int insertIdx = actionRow.indexOfChild(btnActionShare) + 1;
			if (insertIdx <= 0 || insertIdx > actionRow.getChildCount()) {
				actionRow.addView(btnActionTiming);
			} else {
				actionRow.addView(btnActionTiming, insertIdx);
			}
		}
	}

	private String getCurrentEpisodeLabel() {
		if (episodeList != null && currentEpisodeIndex >= 0 && currentEpisodeIndex < episodeList.size()) {
			HashMap<String, Object> item = episodeList.get(currentEpisodeIndex);
			if (item != null) {
				Object epObj = item.get("episode");
				if (epObj != null && !epObj.toString().trim().isEmpty()) {
					return epObj.toString().trim();
				}
				Object titleObj = item.get("title");
				if (titleObj != null && !titleObj.toString().trim().isEmpty()) {
					return titleObj.toString().trim();
				}
			}
		}
		return "ep_" + (currentEpisodeIndex + 1);
	}

	private String getCurrentEpisodeTimingKey() {
		String slug = (currentSlug != null && !currentSlug.trim().isEmpty())
			? currentSlug.trim().toLowerCase(Locale.US)
			: (detailTitle != null ? detailTitle.trim().toLowerCase(Locale.US) : "unknown");
		return slug + "::" + getCurrentEpisodeLabel().toLowerCase(Locale.US);
	}

	private void loadEpisodeTimingFromSupabase() {
		final String key = getCurrentEpisodeTimingKey();
		loadedTimingEpisodeKey = key;
		epIntroStartMs = -1;
		epIntroEndMs = -1;
		epOutroStartMs = -1;
		epOutroEndMs = -1;
		skipCooldownUntilMs = 0L;
		if (btnSkipOp != null) btnSkipOp.setVisibility(View.GONE);

		FeedStorageConfig.fetchEpisodeTimingFromSupabase(key, new FeedStorageConfig.EpisodeTimingCallback() {
			@Override
			public void onLoaded(int introStartSec, int introEndSec, int outroStartSec, int outroEndSec) {
				if (isFinishing() || isDestroyed()) return;
				if (!key.equals(loadedTimingEpisodeKey)) return;
				epIntroStartMs = (introStartSec >= 0 && introEndSec > introStartSec) ? introStartSec * 1000 : -1;
				epIntroEndMs = (introStartSec >= 0 && introEndSec > introStartSec) ? introEndSec * 1000 : -1;
				epOutroStartMs = (outroStartSec >= 0 && outroEndSec > outroStartSec) ? outroStartSec * 1000 : -1;
				epOutroEndMs = (outroStartSec >= 0 && outroEndSec > outroStartSec) ? outroEndSec * 1000 : -1;
				if (mediaPlayer != null) {
					try {
						updateSkipOpButtonVisibility(mediaPlayer.getCurrentPosition());
					} catch (Exception ignored) {}
				}
			}
		});
	}

	private void updateSkipOpButtonVisibility(int curMs) {
		if (btnSkipOp == null || tvSkipOpLabel == null) return;
		if (System.currentTimeMillis() < skipCooldownUntilMs) return;
		boolean inPip = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode());
		if (inPip || isMinimizedToMiniPlayer || isScreenLocked || curMs < 0) {
			if (btnSkipOp.getVisibility() != View.GONE) btnSkipOp.setVisibility(View.GONE);
			return;
		}
		boolean inIntro = epIntroStartMs >= 0 && epIntroEndMs > epIntroStartMs && curMs >= epIntroStartMs && curMs < epIntroEndMs;
		boolean inOutro = epOutroStartMs >= 0 && epOutroEndMs > epOutroStartMs && curMs >= epOutroStartMs && curMs < epOutroEndMs;
		if (inIntro) {
			skipOpTargetIsOutro = false;
			if (!"Lewati Intro".equals(tvSkipOpLabel.getText().toString())) tvSkipOpLabel.setText("Lewati Intro");
			if (btnSkipOp.getVisibility() != View.VISIBLE) btnSkipOp.setVisibility(View.VISIBLE);
		} else if (inOutro) {
			skipOpTargetIsOutro = true;
			if (!"Lewati Outro".equals(tvSkipOpLabel.getText().toString())) tvSkipOpLabel.setText("Lewati Outro");
			if (btnSkipOp.getVisibility() != View.VISIBLE) btnSkipOp.setVisibility(View.VISIBLE);
		} else {
			if (btnSkipOp.getVisibility() != View.GONE) btnSkipOp.setVisibility(View.GONE);
		}
	}

	private int parseTimingToSeconds(String raw) {
		if (raw == null) return -1;
		String s = raw.trim();
		if (s.isEmpty()) return -1;
		try {
			if (!s.contains(":")) {
				int sec = Integer.parseInt(s);
				return sec >= 0 ? sec : -1;
			}
			String[] parts = s.split(":");
			if (parts.length == 2) {
				int m = Integer.parseInt(parts[0].trim());
				int sec = Integer.parseInt(parts[1].trim());
				if (m < 0 || sec < 0 || sec >= 60) return -1;
				return m * 60 + sec;
			} else if (parts.length == 3) {
				int h = Integer.parseInt(parts[0].trim());
				int m = Integer.parseInt(parts[1].trim());
				int sec = Integer.parseInt(parts[2].trim());
				if (h < 0 || m < 0 || m >= 60 || sec < 0 || sec >= 60) return -1;
				return h * 3600 + m * 60 + sec;
			}
		} catch (Exception ignored) {}
		return -1;
	}

	private String formatSecondsToTiming(int totalSec) {
		if (totalSec < 0) return "";
		int h = totalSec / 3600;
		int m = (totalSec % 3600) / 60;
		int s = totalSec % 60;
		if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
		return String.format(Locale.US, "%d:%02d", m, s);
	}

	private void showAddTimingBottomSheet() {
		final float d = getResources().getDisplayMetrics().density;
		final int accent = ThemeAccentHelper.getPrimaryColor(this);

		final BottomSheetDialog sheet = new BottomSheetDialog(this);
		if (sheet.getWindow() != null) {
			sheet.getWindow().setSoftInputMode(
				WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
				| WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
			);
		}

		ScrollView scroll = new ScrollView(this);
		scroll.setFillViewport(true);
		scroll.setVerticalScrollBarEnabled(false);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int) (18 * d), (int) (12 * d), (int) (18 * d), (int) (24 * d));
		GradientDrawable sheetBg = new GradientDrawable();
		sheetBg.setColor(Color.parseColor("#0E1118"));
		sheetBg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0f, 0f, 0f, 0f});
		root.setBackground(sheetBg);

		View handle = new View(this);
		LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams((int) (38 * d), (int) (4 * d));
		handleLp.gravity = Gravity.CENTER_HORIZONTAL;
		handleLp.bottomMargin = (int) (14 * d);
		handle.setLayoutParams(handleLp);
		GradientDrawable handleBg = new GradientDrawable();
		handleBg.setColor(Color.parseColor("#2A303E"));
		handleBg.setCornerRadius(100f);
		handle.setBackground(handleBg);
		root.addView(handle);

		LinearLayout headerRow = new LinearLayout(this);
		headerRow.setOrientation(LinearLayout.HORIZONTAL);
		headerRow.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		headerLp.bottomMargin = (int) (14 * d);
		headerRow.setLayoutParams(headerLp);

		LinearLayout titleCol = new LinearLayout(this);
		titleCol.setOrientation(LinearLayout.VERTICAL);
		titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvTitle = new TextView(this);
		tvTitle.setText("Tambahkan Timing");
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.BOLD);
		titleCol.addView(tvTitle);

		TextView tvSub = new TextView(this);
		tvSub.setText("Bantu tandai intro dan outro episode ini");
		tvSub.setTextColor(Color.parseColor("#8B95A8"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvSub.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		subLp.topMargin = (int) (2 * d);
		tvSub.setLayoutParams(subLp);
		titleCol.addView(tvSub);
		headerRow.addView(titleCol);

		TextView btnClose = new TextView(this);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.parseColor("#CBD5E1"));
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		btnClose.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams((int) (34 * d), (int) (34 * d));
		btnClose.setLayoutParams(closeLp);
		GradientDrawable closeBg = new GradientDrawable();
		closeBg.setShape(GradientDrawable.OVAL);
		closeBg.setColor(Color.parseColor("#181C26"));
		btnClose.setBackground(closeBg);
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { sheet.dismiss(); }
		});
		headerRow.addView(btnClose);
		root.addView(headerRow);

		// Info card (only info 1 and info 4 per user request; items 2 & 3 removed)
		LinearLayout infoBox = new LinearLayout(this);
		infoBox.setOrientation(LinearLayout.VERTICAL);
		infoBox.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
		LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		infoLp.bottomMargin = (int) (16 * d);
		infoBox.setLayoutParams(infoLp);
		GradientDrawable infoBg = new GradientDrawable();
		infoBg.setCornerRadius(14 * d);
		infoBg.setColor(Color.parseColor("#141824"));
		infoBg.setStroke((int) Math.max(1f, d), Color.parseColor("#242B3D"));
		infoBox.setBackground(infoBg);

		String[] infoTexts = new String[]{
			"Tulis waktunya seperti di pemutar: 1:30 untuk episode, 1:52:30 untuk film panjang. Detik polos seperti 90 juga boleh.",
			"Cukup isi bagian yang kamu tahu, intro saja atau outro saja boleh."
		};
		for (int i = 0; i < infoTexts.length; i++) {
			LinearLayout infoRow = new LinearLayout(this);
			infoRow.setOrientation(LinearLayout.HORIZONTAL);
			infoRow.setGravity(Gravity.TOP);
			if (i > 0) {
				LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				rLp.topMargin = (int) (10 * d);
				infoRow.setLayoutParams(rLp);
			}
			ImageView ivInfo = new ImageView(this);
			LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams((int) (15 * d), (int) (15 * d));
			iconLp.rightMargin = (int) (8 * d);
			iconLp.topMargin = (int) (2 * d);
			ivInfo.setLayoutParams(iconLp);
			ivInfo.setImageResource(R.drawable.ic_info_circle);
			ivInfo.setColorFilter(Color.parseColor("#8B95A8"), PorterDuff.Mode.SRC_IN);
			infoRow.addView(ivInfo);

			TextView tvInfo = new TextView(this);
			tvInfo.setText(infoTexts[i]);
			tvInfo.setTextColor(Color.parseColor("#CBD5E1"));
			tvInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.2f);
			tvInfo.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvInfo.setLineSpacing(2 * d, 1f);
			tvInfo.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			infoRow.addView(tvInfo);
			infoBox.addView(infoRow);
		}
		root.addView(infoBox);

		final EditText[] timingFields = new EditText[4];
		String[] sectionTitles = new String[]{"Intro", "Outro"};
		String[][] fieldLabels = new String[][]{{"Intro mulai", "Intro selesai"}, {"Outro mulai", "Outro selesai"}};
		String[][] fieldHints = new String[][]{{"0:30", "2:00"}, {"21:40", "23:00"}};
		String[] prefill = new String[]{
			epIntroStartMs >= 0 ? formatSecondsToTiming(epIntroStartMs / 1000) : "",
			epIntroEndMs >= 0 ? formatSecondsToTiming(epIntroEndMs / 1000) : "",
			epOutroStartMs >= 0 ? formatSecondsToTiming(epOutroStartMs / 1000) : "",
			epOutroEndMs >= 0 ? formatSecondsToTiming(epOutroEndMs / 1000) : ""
		};

		for (int secIdx = 0; secIdx < 2; secIdx++) {
			TextView tvSec = new TextView(this);
			tvSec.setText(sectionTitles[secIdx]);
			tvSec.setTextColor(Color.WHITE);
			tvSec.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
			tvSec.setTypeface(getOutfitTypeface(), Typeface.BOLD);
			LinearLayout.LayoutParams secLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			secLp.bottomMargin = (int) (8 * d);
			if (secIdx > 0) secLp.topMargin = (int) (8 * d);
			tvSec.setLayoutParams(secLp);
			root.addView(tvSec);

			LinearLayout pairRow = new LinearLayout(this);
			pairRow.setOrientation(LinearLayout.HORIZONTAL);
			pairRow.setLayoutParams(new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			));

			for (int col = 0; col < 2; col++) {
				int fIdx = secIdx * 2 + col;
				LinearLayout colBox = new LinearLayout(this);
				colBox.setOrientation(LinearLayout.VERTICAL);
				LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
				if (col == 0) colLp.rightMargin = (int) (6 * d);
				else colLp.leftMargin = (int) (6 * d);
				colBox.setLayoutParams(colLp);

				TextView tvLbl = new TextView(this);
				tvLbl.setText(fieldLabels[secIdx][col]);
				tvLbl.setTextColor(Color.parseColor("#8B95A8"));
				tvLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
				tvLbl.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
				LinearLayout.LayoutParams lblLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				lblLp.bottomMargin = (int) (5 * d);
				tvLbl.setLayoutParams(lblLp);
				colBox.addView(tvLbl);

				EditText et = new EditText(this);
				et.setHint(fieldHints[secIdx][col]);
				et.setText(prefill[fIdx]);
				et.setHintTextColor(Color.parseColor("#5C667A"));
				et.setTextColor(Color.WHITE);
				et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
				et.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
				et.setSingleLine(true);
				et.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
				et.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(9)});
				et.setPadding((int) (12 * d), (int) (11 * d), (int) (12 * d), (int) (11 * d));
				GradientDrawable etBg = new GradientDrawable();
				etBg.setCornerRadius(12 * d);
				etBg.setColor(Color.parseColor("#141824"));
				etBg.setStroke((int) Math.max(1f, d), Color.parseColor("#2A3245"));
				et.setBackground(etBg);
				colBox.addView(et);
				timingFields[fIdx] = et;

				final TextView tvCount = new TextView(this);
				tvCount.setText(prefill[fIdx].length() + "/9");
				tvCount.setTextColor(Color.parseColor("#64748B"));
				tvCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
				tvCount.setGravity(Gravity.END);
				LinearLayout.LayoutParams cntLp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
				);
				cntLp.topMargin = (int) (3 * d);
				tvCount.setLayoutParams(cntLp);
				colBox.addView(tvCount);

				et.addTextChangedListener(new TextWatcher() {
					@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
					@Override public void onTextChanged(CharSequence s, int start, int before, int count) {
						tvCount.setText((s != null ? s.length() : 0) + "/9");
					}
					@Override public void afterTextChanged(Editable s) {}
				});

				pairRow.addView(colBox);
			}
			root.addView(pairRow);
		}

		TextView tvNoteLbl = new TextView(this);
		tvNoteLbl.setText("Catatan");
		tvNoteLbl.setTextColor(Color.WHITE);
		tvNoteLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
		tvNoteLbl.setTypeface(getOutfitTypeface(), Typeface.BOLD);
		LinearLayout.LayoutParams noteLblLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		noteLblLp.topMargin = (int) (8 * d);
		noteLblLp.bottomMargin = (int) (6 * d);
		tvNoteLbl.setLayoutParams(noteLblLp);
		root.addView(tvNoteLbl);

		final EditText etNote = new EditText(this);
		etNote.setHint("Catatan tambahan (opsional)");
		etNote.setHintTextColor(Color.parseColor("#5C667A"));
		etNote.setTextColor(Color.WHITE);
		etNote.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		etNote.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		etNote.setMinLines(2);
		etNote.setMaxLines(3);
		etNote.setGravity(Gravity.TOP | Gravity.START);
		etNote.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
		GradientDrawable noteBg = new GradientDrawable();
		noteBg.setCornerRadius(12 * d);
		noteBg.setColor(Color.parseColor("#141824"));
		noteBg.setStroke((int) Math.max(1f, d), Color.parseColor("#2A3245"));
		etNote.setBackground(noteBg);
		LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		noteLp.bottomMargin = (int) (18 * d);
		etNote.setLayoutParams(noteLp);
		root.addView(etNote);

		final TextView btnSubmit = new TextView(this);
		btnSubmit.setText("Tambahkan Timing");
		btnSubmit.setTextColor(Color.WHITE);
		btnSubmit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
		btnSubmit.setTypeface(getOutfitTypeface(), Typeface.BOLD);
		btnSubmit.setGravity(Gravity.CENTER);
		btnSubmit.setPadding((int) (16 * d), (int) (13 * d), (int) (16 * d), (int) (13 * d));
		btnSubmit.setLayoutParams(new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		));
		applyShapeRipple(btnSubmit, 100f * d, accent, 0);
		btnSubmit.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				String sIntroStart = timingFields[0].getText().toString().trim();
				String sIntroEnd = timingFields[1].getText().toString().trim();
				String sOutroStart = timingFields[2].getText().toString().trim();
				String sOutroEnd = timingFields[3].getText().toString().trim();

				boolean hasIntroInput = !sIntroStart.isEmpty() || !sIntroEnd.isEmpty();
				boolean hasOutroInput = !sOutroStart.isEmpty() || !sOutroEnd.isEmpty();
				if (!hasIntroInput && !hasOutroInput) {
					android.widget.Toast.makeText(WatchActivity.this, "Isi minimal timing Intro atau Outro", android.widget.Toast.LENGTH_SHORT).show();
					return;
				}

				final int introStartSec = hasIntroInput ? parseTimingToSeconds(sIntroStart) : -1;
				final int introEndSec = hasIntroInput ? parseTimingToSeconds(sIntroEnd) : -1;
				if (hasIntroInput && (introStartSec < 0 || introEndSec <= introStartSec)) {
					android.widget.Toast.makeText(WatchActivity.this, "Format Intro tidak valid (selesai harus > mulai)", android.widget.Toast.LENGTH_SHORT).show();
					return;
				}

				final int outroStartSec = hasOutroInput ? parseTimingToSeconds(sOutroStart) : -1;
				final int outroEndSec = hasOutroInput ? parseTimingToSeconds(sOutroEnd) : -1;
				if (hasOutroInput && (outroStartSec < 0 || outroEndSec <= outroStartSec)) {
					android.widget.Toast.makeText(WatchActivity.this, "Format Outro tidak valid (selesai harus > mulai)", android.widget.Toast.LENGTH_SHORT).show();
					return;
				}

				btnSubmit.setEnabled(false);
				btnSubmit.setAlpha(0.6f);
				btnSubmit.setText("Menyimpan...");

				FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
				String submittedBy = (user != null && user.getEmail() != null) ? user.getEmail() : "";
				final String key = getCurrentEpisodeTimingKey();
				String epLabel = getCurrentEpisodeLabel();

				FeedStorageConfig.upsertEpisodeTimingInSupabase(
					key,
					currentSlug != null ? currentSlug : "",
					epLabel,
					introStartSec,
					introEndSec,
					outroStartSec,
					outroEndSec,
					etNote.getText().toString().trim(),
					submittedBy,
					new FeedStorageConfig.SupabasePostCallback() {
						@Override
						public void onSuccess() {
							if (isFinishing() || isDestroyed()) return;
							loadedTimingEpisodeKey = key;
							epIntroStartMs = (introStartSec >= 0 && introEndSec > introStartSec) ? introStartSec * 1000 : -1;
							epIntroEndMs = (introStartSec >= 0 && introEndSec > introStartSec) ? introEndSec * 1000 : -1;
							epOutroStartMs = (outroStartSec >= 0 && outroEndSec > outroStartSec) ? outroStartSec * 1000 : -1;
							epOutroEndMs = (outroStartSec >= 0 && outroEndSec > outroStartSec) ? outroEndSec * 1000 : -1;
							if (mediaPlayer != null) {
								try {
									updateSkipOpButtonVisibility(mediaPlayer.getCurrentPosition());
								} catch (Exception ignored) {}
							}
							android.widget.Toast.makeText(WatchActivity.this, "Timing berhasil disimpan", android.widget.Toast.LENGTH_SHORT).show();
							sheet.dismiss();
						}

						@Override
						public void onError(String message) {
							if (isFinishing() || isDestroyed()) return;
							btnSubmit.setEnabled(true);
							btnSubmit.setAlpha(1f);
							btnSubmit.setText("Tambahkan Timing");
							android.widget.Toast.makeText(WatchActivity.this, message != null ? message : "Gagal menyimpan timing", android.widget.Toast.LENGTH_SHORT).show();
						}
					}
				);
			}
		});
		root.addView(btnSubmit);

		scroll.addView(root);
		sheet.setContentView(scroll);
		sheet.setOnShowListener(new DialogInterface.OnShowListener() {
			@Override
			public void onShow(DialogInterface dialog) {
				FrameLayout bs = ((BottomSheetDialog) dialog).findViewById(com.google.android.material.R.id.design_bottom_sheet);
				if (bs != null) {
					bs.setBackgroundColor(Color.TRANSPARENT);
					BottomSheetBehavior.from(bs).setState(BottomSheetBehavior.STATE_EXPANDED);
				}
			}
		});
		sheet.show();
	}

	private void updateBottomDividerState() {
		updateDividerProgressBarVisibility();
	}

	private void applyPlaybackSpeedValue(float speed) {
		if (mediaPlayer != null) {
			try {
				mediaPlayer.setPlaybackSpeed(speed);
			} catch (Exception ignored) {}
		}
	}

	private void startHold2xSpeed() {
		if (isScreenLocked || mediaPlayer == null || !mediaPlayer.isPlaying()) return;
		isHolding2xSpeed = true;
		applyPlaybackSpeedValue(2.0f);
		if (pillSpeedHold != null) {
			pillSpeedHold.setVisibility(View.VISIBLE);
			pillSpeedHold.bringToFront();
		}
	}

	private void stopHold2xSpeed() {
		if (!isHolding2xSpeed) return;
		isHolding2xSpeed = false;
		applyPlaybackSpeedValue(currentPlaybackSpeed);
		if (pillSpeedHold != null) {
			pillSpeedHold.setVisibility(View.GONE);
		}
	}

	public void adjustVideoAspectRatio() {
		if (playerTextureView == null || layoutPlayer == null) return;

		layoutPlayer.post(new Runnable() {
			@Override
			public void run() {
				if (playerTextureView == null || layoutPlayer == null) return;
				int containerWidth = layoutPlayer.getWidth();
				int containerHeight = layoutPlayer.getHeight();
				if (containerWidth <= 0 || containerHeight <= 0) return;

				if (currentVideoWidth <= 0 || currentVideoHeight <= 0) {
					FrameLayout.LayoutParams defLp = new FrameLayout.LayoutParams(
						containerWidth, containerHeight, Gravity.CENTER
					);
					playerTextureView.setLayoutParams(defLp);
					return;
				}

				float videoAspect = (float) currentVideoWidth / currentVideoHeight;
				float containerAspect = (float) containerWidth / containerHeight;

				int targetWidth;
				int targetHeight;

				if (isFillModeActive) {
					if (videoAspect > containerAspect) {
						targetHeight = containerHeight;
						targetWidth = Math.round(containerHeight * videoAspect);
					} else {
						targetWidth = containerWidth;
						targetHeight = Math.round(containerWidth / videoAspect);
					}
				} else {
					if (videoAspect > containerAspect) {
						targetWidth = containerWidth;
						targetHeight = Math.round(containerWidth / videoAspect);
					} else {
						targetHeight = containerHeight;
						targetWidth = Math.round(containerHeight * videoAspect);
					}
				}

				FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(targetWidth, targetHeight, Gravity.CENTER);
				playerTextureView.setLayoutParams(lp);
				playerTextureView.setScaleX(1.0f);
				playerTextureView.setScaleY(1.0f);
				playerTextureView.requestLayout();
			}
		});
	}

	private void showSeekAnimation(final View animView) {
		if (animView == null) return;
		animView.animate().cancel();
		animView.setVisibility(View.VISIBLE);
		animView.setAlpha(1f);
		animView.animate()
			.alpha(0f)
			.setStartDelay(450)
			.setDuration(250)
			.withEndAction(new Runnable() {
				@Override
				public void run() {
					animView.setVisibility(View.GONE);
				}
			})
			.start();
	}

	private void lockScreenControls() {
		isScreenLocked = true;
		hideControls();
		showUnlockPillTemporarily();
		DongflixToast.show(this, "Layar dikunci");
	}

	private void unlockScreenControls() {
		isScreenLocked = false;
		if (btnUnlockScreen != null) {
			btnUnlockScreen.setVisibility(View.GONE);
		}
		if (playerHandler != null && hideUnlockBtnRunnable != null) {
			playerHandler.removeCallbacks(hideUnlockBtnRunnable);
		}
		showControls();
		DongflixToast.show(this, "Kunci layar dibuka");
	}

	private void showUnlockPillTemporarily() {
		if (btnUnlockScreen == null) return;
		btnUnlockScreen.setVisibility(View.VISIBLE);
		btnUnlockScreen.bringToFront();
		if (playerHandler != null && hideUnlockBtnRunnable != null) {
			playerHandler.removeCallbacks(hideUnlockBtnRunnable);
			playerHandler.postDelayed(hideUnlockBtnRunnable, 2500);
		}
	}

	public void toggleSortEpisodes() {
		if (episodeList == null || episodeList.size() <= 1) return;

		HashMap<String, Object> currentlyPlayingItem = episodeList.get(currentEpisodeIndex);
		Collections.reverse(episodeList);
		isNewestFirst = !isNewestFirst;

		for (int i = 0; i < episodeList.size(); i++) {
			if (episodeList.get(i) == currentlyPlayingItem) {
				currentEpisodeIndex = i;
				break;
			}
		}

		if (textSortEpisodes != null) {
			textSortEpisodes.setText(isNewestFirst ? "Terbaru" : "Terlama");
		}

		rebuildSeasonGroupsAndTabs(true);
		syncSeasonTabForCurrentEpisode();
		updateEpisodeNavButtons();
		refreshDownloadButtonForCurrentEpisode();
	}

	private boolean isLandscapeOrFullscreen() {
		return isFullscreen || getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
	}

	private Dialog createAdaptiveSheetDialog(View contentView) {
		return createAdaptiveSheetDialog(contentView, false);
	}

	private Dialog createAdaptiveSheetDialog(View contentView, final boolean allowVideoInteraction) {
		float d = getResources().getDisplayMetrics().density;

		if (isLandscapeOrFullscreen()) {
			final Dialog sideDialog = new Dialog(this, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen);
			sideDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

			GradientDrawable panelBg = new GradientDrawable();
			panelBg.setColor(Color.parseColor("#111318"));
			panelBg.setCornerRadii(new float[]{18 * d, 18 * d, 0, 0, 0, 0, 18 * d, 18 * d});
			contentView.setBackground(panelBg);

			if (contentView instanceof ViewGroup && ((ViewGroup) contentView).getChildCount() > 0) {
				View firstChild = ((ViewGroup) contentView).getChildAt(0);
				if (!(firstChild instanceof LinearLayout)) {
					firstChild.setVisibility(View.GONE);
				}
			}
			contentView.setPadding((int)(22 * d), (int)(20 * d), (int)(22 * d), (int)(20 * d));

			sideDialog.setContentView(contentView);
			sideDialog.setCanceledOnTouchOutside(true);

			Window window = sideDialog.getWindow();
			if (window != null) {
				window.setLayout((int)(340 * d), ViewGroup.LayoutParams.MATCH_PARENT);
				window.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
				window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
				window.setDimAmount(0.45f);
				window.getDecorView().setSystemUiVisibility(
					View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
					| View.SYSTEM_UI_FLAG_FULLSCREEN
					| View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
				);
			}

			sideDialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
				@Override
				public void onDismiss(DialogInterface dialog) {
					if (isFullscreen) {
						getWindow().getDecorView().setSystemUiVisibility(
							View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
							| View.SYSTEM_UI_FLAG_FULLSCREEN
							| View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
						);
					}
				}
			});

			sideDialog.show();
			return sideDialog;
		} else {
			final BottomSheetDialog sheetDialog = new BottomSheetDialog(this);
			final BottomSheetBehavior<FrameLayout>[] sheetBehaviorHolder = new BottomSheetBehavior[1];
			final ScrollView[] scrollableChildHolder = new ScrollView[1];

			if (contentView instanceof ViewGroup) {
				ViewGroup vg = (ViewGroup) contentView;
				for (int i = 0; i < vg.getChildCount(); i++) {
					View child = vg.getChildAt(i);
					if (child instanceof ScrollView) {
						final ScrollView sv = (ScrollView) child;
						scrollableChildHolder[0] = sv;
						sv.setNestedScrollingEnabled(true);
						sv.getViewTreeObserver().addOnScrollChangedListener(new ViewTreeObserver.OnScrollChangedListener() {
							@Override
							public void onScrollChanged() {
								if (sheetBehaviorHolder[0] != null) {
									sheetBehaviorHolder[0].setDraggable(sv.getScrollY() <= 0);
								}
							}
						});
					}
				}
			}

			sheetDialog.setContentView(contentView);

			if (allowVideoInteraction) {
				sheetDialog.setCanceledOnTouchOutside(false);
				Window sheetWindow = sheetDialog.getWindow();
				if (sheetWindow != null) {
					sheetWindow.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
					sheetWindow.setDimAmount(0f);
					sheetWindow.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
					sheetWindow.addFlags(WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH);
				}
			}

			sheetDialog.setOnShowListener(new DialogInterface.OnShowListener() {
				@Override
				public void onShow(DialogInterface dialog) {
					BottomSheetDialog dialogObj = (BottomSheetDialog) dialog;
					FrameLayout bottomSheet = dialogObj.findViewById(com.google.android.material.R.id.design_bottom_sheet);
					if (bottomSheet != null) {
						bottomSheet.setBackgroundColor(Color.TRANSPARENT);
						bottomSheet.setBackgroundTintList(null);
						if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
							bottomSheet.setElevation(0f);
						}

						Rect visibleFrame = new Rect();
						getWindow().getDecorView().getWindowVisibleDisplayFrame(visibleFrame);

						int playerBottom = 0;
						View dividerContainer = findViewById(R.id.dividerContainer);
						View anchorView = (dividerContainer != null && dividerContainer.getVisibility() == View.VISIBLE)
							? dividerContainer
							: layoutPlayer;
						if (anchorView != null) {
							int[] loc = new int[2];
							anchorView.getLocationOnScreen(loc);
							playerBottom = loc[1] + anchorView.getHeight();
						}

						int targetSheetHeight = visibleFrame.bottom - playerBottom;
						if (targetSheetHeight > (int)(200 * getResources().getDisplayMetrics().density)) {
							ViewGroup.LayoutParams sheetLp = bottomSheet.getLayoutParams();
							sheetLp.height = targetSheetHeight;
							bottomSheet.setLayoutParams(sheetLp);
						}

						BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
						sheetBehaviorHolder[0] = behavior;
						behavior.setPeekHeight(targetSheetHeight);
						behavior.setSkipCollapsed(true);
						behavior.setState(BottomSheetBehavior.STATE_EXPANDED);

						boolean isAtTop = scrollableChildHolder[0] == null || scrollableChildHolder[0].getScrollY() <= 0;
						behavior.setDraggable(isAtTop);
					}
				}
			});
			sheetDialog.show();
			return sheetDialog;
		}
	}

	private LinearLayout buildAdaptiveHeader(String titleText, final Dialog[] holderDialog) {
		float d = getResources().getDisplayMetrics().density;

		LinearLayout header = new LinearLayout(this);
		header.setOrientation(LinearLayout.HORIZONTAL);
		header.setGravity(Gravity.CENTER_VERTICAL);
		header.setPadding(0, 0, 0, (int)(16 * d));

		TextView tvTitle = new TextView(this);
		tvTitle.setText(titleText);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(19f);
		tvTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		header.addView(tvTitle);

		TextView btnClose = new TextView(this);
		LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams((int)(32 * d), (int)(32 * d));
		btnClose.setLayoutParams(closeLp);
		btnClose.setGravity(Gravity.CENTER);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.parseColor("#CBD5E1"));
		btnClose.setTextSize(14f);
		btnClose.setTypeface(getOutfitTypeface(), Typeface.NORMAL);

		GradientDrawable closeBg = new GradientDrawable();
		closeBg.setShape(GradientDrawable.OVAL);
		closeBg.setColor(Color.parseColor("#111318"));
		btnClose.setBackground(closeBg);

		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (holderDialog[0] != null) holderDialog[0].dismiss();
			}
		});
		header.addView(btnClose);

		return header;
	}

	public void showSettingsBottomSheet() {
		final Dialog[] dialogHolder = new Dialog[1];
		float d = getResources().getDisplayMetrics().density;
		final float stroke = Math.max(1.5f, 1.5f * d);

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int)(20 * d), (int)(12 * d), (int)(20 * d), (int)(24 * d));

		GradientDrawable sheetBg = new GradientDrawable();
		sheetBg.setColor(Color.parseColor("#111318"));
		sheetBg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(sheetBg);

		View handle = new View(this);
		LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams((int)(38 * d), (int)(4 * d));
		handleLp.gravity = Gravity.CENTER_HORIZONTAL;
		handleLp.bottomMargin = (int)(12 * d);
		handle.setLayoutParams(handleLp);
		GradientDrawable handleBg = new GradientDrawable();
		handleBg.setColor(Color.parseColor("#1E222B"));
		handleBg.setCornerRadius(100f);
		handle.setBackground(handleBg);
		root.addView(handle);

		root.addView(buildAdaptiveHeader("Pengaturan Pemutaran", dialogHolder));

		String currentQualityLabel = (btnQuality != null) ? btnQuality.getText().toString() : "Auto";
		String currentSpeedLabel = (Math.abs(currentPlaybackSpeed - 1.0f) < 0.01f) ? "Normal" : currentPlaybackSpeed + "x";
		String currentServerLabel = (textActionServer != null) ? formatServerDisplayName(textActionServer.getText().toString()) : "DF Server";

		boolean autoSkipOn = isAutoSkipNextEnabled();
		final int accentBlue = ThemeAccentHelper.getPrimaryColor(this);

		String[] menuTitles = new String[]{"Kualitas", "Kecepatan Putar", "Server Streaming", "Lampu", "Sinematik", "Skip Otomatis"};
		final String[] menuValues = new String[]{
			currentQualityLabel,
			currentSpeedLabel,
			currentServerLabel,
			isLightDimModeActive ? "Aktif" : "Nonaktif",
			isAmbientCinemaActive ? "Aktif" : "Nonaktif",
			autoSkipOn ? "Aktif" : "Nonaktif"
		};
		int[] iconTypes = new int[]{9, 10, 11, 1, 2, -1};

		for (int i = 0; i < menuTitles.length; i++) {
			final int idx = i;
			LinearLayout row = new LinearLayout(this);
			row.setOrientation(LinearLayout.HORIZONTAL);
			row.setGravity(Gravity.CENTER_VERTICAL);
			row.setPadding((int)(4 * d), (int)(14 * d), (int)(4 * d), (int)(14 * d));

			final ImageView ivIcon = new ImageView(this);
			LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams((int)(20 * d), (int)(20 * d));
			icLp.rightMargin = (int)(14 * d);
			ivIcon.setLayoutParams(icLp);
			int iconColor = Color.parseColor("#E5E7EB");
			if (idx == 3 && isLightDimModeActive) iconColor = Color.parseColor("#FBBF24");
			else if (idx == 4 && isAmbientCinemaActive) iconColor = Color.parseColor("#38BDF8");
			else if (idx == 5 && autoSkipOn) iconColor = accentBlue;
			if (idx == 5) {
				ivIcon.setImageResource(R.drawable.ic_next);
				ivIcon.setColorFilter(iconColor, PorterDuff.Mode.SRC_IN);
			} else {
				ivIcon.setImageDrawable(createUiIconDrawable(iconTypes[i], iconColor, stroke));
			}
			row.addView(ivIcon);

			TextView tvLeft = new TextView(this);
			tvLeft.setText(menuTitles[i]);
			tvLeft.setTextColor(Color.WHITE);
			tvLeft.setTextSize(15f);
			tvLeft.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			tvLeft.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
			row.addView(tvLeft);

			final TextView tvRight = new TextView(this);
			tvRight.setText(menuValues[i]);
			int rightColor = Color.parseColor("#D1D5DB");
			if (idx == 3 && isLightDimModeActive) rightColor = Color.parseColor("#FBBF24");
			else if (idx == 4 && isAmbientCinemaActive) rightColor = Color.parseColor("#38BDF8");
			else if (idx == 5 && autoSkipOn) rightColor = accentBlue;
			tvRight.setTextColor(rightColor);
			tvRight.setTextSize(14f);
			tvRight.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			row.addView(tvRight);

			if (idx < 3) {
				ImageView ivChev = new ImageView(this);
				LinearLayout.LayoutParams chLp = new LinearLayout.LayoutParams((int) (14 * d), (int) (14 * d));
				chLp.leftMargin = (int) (6 * d);
				ivChev.setLayoutParams(chLp);
				ivChev.setImageResource(R.drawable.ic_chevron_right);
				ivChev.setColorFilter(Color.parseColor("#9CA3AF"), PorterDuff.Mode.SRC_IN);
				row.addView(ivChev);
			}

			row.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (idx < 3) {
						if (dialogHolder[0] != null) dialogHolder[0].dismiss();
						if (idx == 0) showQualityDialog();
						else if (idx == 1) showSpeedDialog();
						else if (idx == 2) showServerDialog();
					} else if (idx == 3) {
						isLightDimModeActive = !isLightDimModeActive;
						applyLightDimVisualState();
						tvRight.setText(isLightDimModeActive ? "Aktif" : "Nonaktif");
						int c = isLightDimModeActive ? Color.parseColor("#FBBF24") : Color.parseColor("#D1D5DB");
						tvRight.setTextColor(c);
						ivIcon.setImageDrawable(createUiIconDrawable(1, isLightDimModeActive ? c : Color.parseColor("#E5E7EB"), stroke));
						DongflixToast.show(WatchActivity.this, isLightDimModeActive ? "Mode Lampu aktif" : "Mode Lampu normal");
					} else if (idx == 4) {
						isAmbientCinemaActive = !isAmbientCinemaActive;
						lastAmbientSampleMs = 0L;
						refreshChipVisuals();
						if (isAmbientCinemaActive) sampleAmbientColorsFromTextureView();
						tvRight.setText(isAmbientCinemaActive ? "Aktif" : "Nonaktif");
						int c = isAmbientCinemaActive ? Color.parseColor("#38BDF8") : Color.parseColor("#D1D5DB");
						tvRight.setTextColor(c);
						ivIcon.setImageDrawable(createUiIconDrawable(2, isAmbientCinemaActive ? c : Color.parseColor("#E5E7EB"), stroke));
						DongflixToast.show(WatchActivity.this, isAmbientCinemaActive ? "Mode Sinematik aktif" : "Mode Sinematik nonaktif");
					} else if (idx == 5) {
						boolean nextVal = !isAutoSkipNextEnabled();
						getSharedPreferences("dongflix_prefs", MODE_PRIVATE).edit()
							.putBoolean("auto_skip_next_episode", nextVal).apply();
						tvRight.setText(nextVal ? "Aktif" : "Nonaktif");
						int c = nextVal ? accentBlue : Color.parseColor("#D1D5DB");
						tvRight.setTextColor(c);
						ivIcon.setColorFilter(nextVal ? accentBlue : Color.parseColor("#E5E7EB"), PorterDuff.Mode.SRC_IN);
						DongflixToast.show(WatchActivity.this, nextVal ? "Skip Otomatis aktif" : "Skip Otomatis nonaktif");
					}
				}
			});

			root.addView(row);
		}

		dialogHolder[0] = createAdaptiveSheetDialog(root);
	}

	private boolean isAutoSkipNextEnabled() {
		return getSharedPreferences("dongflix_prefs", MODE_PRIVATE).getBoolean("auto_skip_next_episode", true);
	}

	public void showDetailBottomSheet() {
		final Dialog[] dialogHolder = new Dialog[1];
		float d = getResources().getDisplayMetrics().density;

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int)(20 * d), (int)(12 * d), (int)(20 * d), (int)(28 * d));

		GradientDrawable sheetBg = new GradientDrawable();
		sheetBg.setColor(Color.parseColor("#111318"));
		sheetBg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(sheetBg);

		View handle = new View(this);
		LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams((int)(38 * d), (int)(4 * d));
		handleLp.gravity = Gravity.CENTER_HORIZONTAL;
		handleLp.bottomMargin = (int)(12 * d);
		handle.setLayoutParams(handleLp);
		GradientDrawable handleBg = new GradientDrawable();
		handleBg.setColor(Color.parseColor("#1E222B"));
		handleBg.setCornerRadius(100f);
		handle.setBackground(handleBg);
		root.addView(handle);

		root.addView(buildAdaptiveHeader("Sinopsis", dialogHolder));

		ScrollView scrollView = new ScrollView(this);
		scrollView.setVerticalScrollBarEnabled(false);

		LinearLayout content = new LinearLayout(this);
		content.setOrientation(LinearLayout.VERTICAL);
		scrollView.addView(content);

		LinearLayout infoHeaderRow = new LinearLayout(this);
		infoHeaderRow.setOrientation(LinearLayout.HORIZONTAL);
		infoHeaderRow.setGravity(Gravity.TOP);
		LinearLayout.LayoutParams infoRowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		infoRowLp.bottomMargin = (int)(18 * d);
		infoHeaderRow.setLayoutParams(infoRowLp);

		CardView posterCard = new CardView(this);
		LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams((int)(96 * d), (int)(134 * d));
		cardLp.rightMargin = (int)(16 * d);
		posterCard.setLayoutParams(cardLp);
		posterCard.setRadius(8 * d);
		posterCard.setCardElevation(0f);
		posterCard.setCardBackgroundColor(Color.parseColor("#12141A"));

		ImageView ivSheetPoster = new ImageView(this);
		ivSheetPoster.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		ivSheetPoster.setScaleType(ImageView.ScaleType.CENTER_CROP);
		if (!detailCover.isEmpty()) {
			Glide.with(getApplicationContext()).load(Uri.parse(detailCover)).into(ivSheetPoster);
		}
		posterCard.addView(ivSheetPoster);
		infoHeaderRow.addView(posterCard);

		LinearLayout rightCol = new LinearLayout(this);
		rightCol.setOrientation(LinearLayout.VERTICAL);
		rightCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvSheetTitle = new TextView(this);
		tvSheetTitle.setText(detailTitle.isEmpty() ? textJudul.getText().toString() : detailTitle);
		tvSheetTitle.setTextColor(Color.WHITE);
		tvSheetTitle.setTextSize(18f);
		tvSheetTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvSheetTitle.setMaxLines(2);
		tvSheetTitle.setEllipsize(TextUtils.TruncateAt.END);
		rightCol.addView(tvSheetTitle);

		TextView tvSubGenres = new TextView(this);
		tvSubGenres.setText(detailAllGenres);
		tvSubGenres.setTextColor(Color.parseColor("#9CA3AF"));
		tvSubGenres.setTextSize(13f);
		tvSubGenres.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvSubGenres.setMaxLines(1);
		tvSubGenres.setEllipsize(TextUtils.TruncateAt.END);
		tvSubGenres.setPadding(0, (int)(6 * d), 0, (int)(10 * d));
		rightCol.addView(tvSubGenres);

		LinearLayout badgeRow = new LinearLayout(this);
		badgeRow.setOrientation(LinearLayout.HORIZONTAL);
		badgeRow.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams badgeRowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		badgeRowLp.bottomMargin = (int)(12 * d);
		badgeRow.setLayoutParams(badgeRowLp);

		String[] badgeItems = new String[]{detailStatus, detailYear, detailFirstGenre};
		for (int b = 0; b < badgeItems.length; b++) {
			TextView bView = new TextView(this);
			bView.setText(badgeItems[b]);
			bView.setTextSize(12f);
			bView.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			bView.setTextColor(Color.parseColor("#CBD5E1"));
			bView.setPadding((int)(8 * d), (int)(4 * d), (int)(8 * d), (int)(4 * d));

			GradientDrawable bBg = new GradientDrawable();
			bBg.setCornerRadius(5 * d);
			bBg.setColor(Color.parseColor("#12141A"));
			bView.setBackground(bBg);

			LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			if (b < badgeItems.length - 1) bLp.rightMargin = (int)(8 * d);
			bView.setLayoutParams(bLp);
			badgeRow.addView(bView);
		}
		rightCol.addView(badgeRow);

		LinearLayout studioRow = new LinearLayout(this);
		studioRow.setOrientation(LinearLayout.HORIZONTAL);
		studioRow.setGravity(Gravity.CENTER_VERTICAL);

		CardView miniThumb = new CardView(this);
		LinearLayout.LayoutParams miniLp = new LinearLayout.LayoutParams((int)(22 * d), (int)(22 * d));
		miniLp.rightMargin = (int)(8 * d);
		miniThumb.setLayoutParams(miniLp);
		miniThumb.setRadius(11 * d);
		miniThumb.setCardElevation(0f);
		miniThumb.setCardBackgroundColor(Color.parseColor("#12141A"));

		ImageView ivMini = new ImageView(this);
		ivMini.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
		ivMini.setScaleType(ImageView.ScaleType.CENTER_CROP);
		ivMini.setImageResource(R.drawable.logo_dongflix);
		miniThumb.addView(ivMini);
		studioRow.addView(miniThumb);

		TextView tvEpSummary = new TextView(this);
		int epTotal = (episodeList != null) ? episodeList.size() : 0;
		tvEpSummary.setText("Dongflix • " + epTotal + " Episode");
		tvEpSummary.setTextColor(Color.parseColor("#E5E7EB"));
		tvEpSummary.setTextSize(13f);
		tvEpSummary.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		studioRow.addView(tvEpSummary);

		rightCol.addView(studioRow);
		infoHeaderRow.addView(rightCol);
		content.addView(infoHeaderRow);

		String cleanSinopsis = cleanSynopsisText(detailSynopsis);
		TextView tvSinopsisBody = new TextView(this);
		tvSinopsisBody.setText(cleanSinopsis.isEmpty() ? "Sinopsis belum tersedia untuk donghua ini." : cleanSinopsis);
		tvSinopsisBody.setTextColor(Color.parseColor("#9CA3AF"));
		tvSinopsisBody.setTextSize(13.5f);
		tvSinopsisBody.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvSinopsisBody.setLineSpacing(5 * d, 1f);
		content.addView(tvSinopsisBody);

		root.addView(scrollView);
		dialogHolder[0] = createAdaptiveSheetDialog(root, true);
	}

	private void showCleanOptionBottomSheet(String title, ArrayList<String> optionTitles, int activeIdx, final OnSheetItemClickListener listener) {
		final Dialog[] dialogHolder = new Dialog[1];
		float d = getResources().getDisplayMetrics().density;

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int)(20 * d), (int)(12 * d), (int)(20 * d), (int)(24 * d));

		GradientDrawable sheetBg = new GradientDrawable();
		sheetBg.setColor(Color.parseColor("#111318"));
		sheetBg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(sheetBg);

		View handle = new View(this);
		LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams((int)(38 * d), (int)(4 * d));
		handleLp.gravity = Gravity.CENTER_HORIZONTAL;
		handleLp.bottomMargin = (int)(12 * d);
		handle.setLayoutParams(handleLp);
		GradientDrawable handleBg = new GradientDrawable();
		handleBg.setColor(Color.parseColor("#1E222B"));
		handleBg.setCornerRadius(100f);
		handle.setBackground(handleBg);
		root.addView(handle);

		root.addView(buildAdaptiveHeader(title, dialogHolder));

		ScrollView scrollView = new ScrollView(this);
		scrollView.setVerticalScrollBarEnabled(false);
		LinearLayout listContainer = new LinearLayout(this);
		listContainer.setOrientation(LinearLayout.VERTICAL);
		scrollView.addView(listContainer);

		for (int i = 0; i < optionTitles.size(); i++) {
			final int index = i;
			boolean isSelected = (i == activeIdx);

			LinearLayout itemRow = new LinearLayout(this);
			itemRow.setOrientation(LinearLayout.HORIZONTAL);
			itemRow.setGravity(Gravity.CENTER_VERTICAL);
			itemRow.setPadding((int)(16 * d), (int)(14 * d), (int)(16 * d), (int)(14 * d));

			LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT
			);
			rowLp.bottomMargin = (int)(4 * d);
			itemRow.setLayoutParams(rowLp);

			if (isSelected) {
				GradientDrawable selectedBg = new GradientDrawable();
				selectedBg.setCornerRadius(12 * d);
				selectedBg.setColor(Color.parseColor("#1E3A8A"));
				itemRow.setBackground(selectedBg);
			} else {
				itemRow.setBackgroundColor(Color.TRANSPARENT);
			}

			TextView tvName = new TextView(this);
			tvName.setText(optionTitles.get(i));
			tvName.setTextColor(isSelected ? Color.WHITE : Color.parseColor("#E5E7EB"));
			tvName.setTextSize(15f);
			tvName.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
			LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
			tvName.setLayoutParams(nameLp);
			itemRow.addView(tvName);

			if (isSelected) {
				FrameLayout checkCircle = new FrameLayout(this);
				checkCircle.setLayoutParams(new LinearLayout.LayoutParams((int)(20 * d), (int)(20 * d)));
				GradientDrawable circleBg = new GradientDrawable();
				circleBg.setShape(GradientDrawable.OVAL);
				circleBg.setColor(Color.parseColor("#38BDF8"));
				checkCircle.setBackground(circleBg);

				ImageView ivCheck = new ImageView(this);
				ivCheck.setLayoutParams(new FrameLayout.LayoutParams((int)(13 * d), (int)(13 * d), Gravity.CENTER));
				ivCheck.setImageResource(R.drawable.ic_check);
				ivCheck.setColorFilter(Color.parseColor("#111318"), PorterDuff.Mode.SRC_IN);
				checkCircle.addView(ivCheck);

				itemRow.addView(checkCircle);
			}

			itemRow.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (dialogHolder[0] != null) dialogHolder[0].dismiss();
					listener.onItemClick(index);
				}
			});

			listContainer.addView(itemRow);
		}

		root.addView(scrollView);
		dialogHolder[0] = createAdaptiveSheetDialog(root);
	}

	public void showAllEpisodesBottomSheet() {
		if (episodeList == null || episodeList.isEmpty()) {
			DongflixToast.show(WatchActivity.this, "Daftar episode belum dimuat");
			return;
		}

		final Dialog[] dialogHolder = new Dialog[1];
		final float d = getResources().getDisplayMetrics().density;

		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setPadding((int)(18 * d), (int)(12 * d), (int)(18 * d), (int)(20 * d));

		GradientDrawable sheetBg = new GradientDrawable();
		sheetBg.setColor(Color.parseColor("#111318"));
		sheetBg.setCornerRadii(new float[]{22 * d, 22 * d, 22 * d, 22 * d, 0, 0, 0, 0});
		root.setBackground(sheetBg);

		View handle = new View(this);
		LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams((int)(38 * d), (int)(4 * d));
		handleLp.gravity = Gravity.CENTER_HORIZONTAL;
		handleLp.bottomMargin = (int)(14 * d);
		handle.setLayoutParams(handleLp);
		GradientDrawable handleBg = new GradientDrawable();
		handleBg.setColor(Color.parseColor("#1E222B"));
		handleBg.setCornerRadius(100f);
		handle.setBackground(handleBg);
		root.addView(handle);

		// Header: "Semua Episode" + "<Title> • <N> episode" + circular close button
		LinearLayout headRow = new LinearLayout(this);
		headRow.setOrientation(LinearLayout.HORIZONTAL);
		headRow.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams hrLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		hrLp.bottomMargin = (int)(14 * d);
		headRow.setLayoutParams(hrLp);

		LinearLayout titleCol = new LinearLayout(this);
		titleCol.setOrientation(LinearLayout.VERTICAL);
		titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		TextView tvHead = new TextView(this);
		tvHead.setText("Semua Episode");
		tvHead.setTextColor(Color.WHITE);
		tvHead.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
		tvHead.setTypeface(getOutfitTypeface(), Typeface.BOLD);
		titleCol.addView(tvHead);

		String showTitle = !detailTitle.isEmpty() ? detailTitle
			: (textJudul != null ? textJudul.getText().toString().trim() : "Donghua");
		TextView tvSub = new TextView(this);
		tvSub.setText(showTitle + " • " + episodeList.size() + " episode");
		tvSub.setTextColor(Color.parseColor("#94A3B8"));
		tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvSub.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		tvSub.setMaxLines(1);
		tvSub.setEllipsize(TextUtils.TruncateAt.END);
		LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		subLp.topMargin = (int)(2 * d);
		tvSub.setLayoutParams(subLp);
		titleCol.addView(tvSub);
		headRow.addView(titleCol);

		TextView btnClose = new TextView(this);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.WHITE);
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
		btnClose.setGravity(Gravity.CENTER);
		btnClose.setLayoutParams(new LinearLayout.LayoutParams((int)(32 * d), (int)(32 * d)));
		GradientDrawable closeBg = new GradientDrawable();
		closeBg.setShape(GradientDrawable.OVAL);
		closeBg.setColor(Color.parseColor("#1D212B"));
		btnClose.setBackground(closeBg);
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				if (dialogHolder[0] != null) dialogHolder[0].dismiss();
			}
		});
		headRow.addView(btnClose);
		root.addView(headRow);

		final boolean hasMultipleSeasons = seasonTabNames.size() > 1 && seasonGlobalIndices.size() == seasonTabNames.size();
		final int[] activeSeason = new int[]{hasMultipleSeasons ? findSeasonTabIndexForGlobal(currentEpisodeIndex) : 0};
		final int chunkSize = 100;
		final int[] activeRange = new int[]{0};
		if (hasMultipleSeasons) {
			ArrayList<Integer> initSeasonList = seasonGlobalIndices.get(activeSeason[0]);
			int localCur = initSeasonList.indexOf(currentEpisodeIndex);
			if (localCur >= 0) activeRange[0] = localCur / chunkSize;
		} else {
			activeRange[0] = Math.max(0, currentEpisodeIndex / chunkSize);
		}

		final LinearLayout sheetSeasonRow = new LinearLayout(this);
		if (hasMultipleSeasons) {
			android.widget.HorizontalScrollView sheetSeasonScroll = new android.widget.HorizontalScrollView(this);
			sheetSeasonScroll.setHorizontalScrollBarEnabled(false);
			LinearLayout.LayoutParams sscLp = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
			);
			sscLp.bottomMargin = (int)(10 * d);
			sheetSeasonScroll.setLayoutParams(sscLp);
			sheetSeasonRow.setOrientation(LinearLayout.HORIZONTAL);
			sheetSeasonScroll.addView(sheetSeasonRow);
			root.addView(sheetSeasonScroll);
		}

		final android.widget.HorizontalScrollView rangeScroll = new android.widget.HorizontalScrollView(this);
		rangeScroll.setHorizontalScrollBarEnabled(false);
		LinearLayout.LayoutParams rscLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		rscLp.bottomMargin = (int)(14 * d);
		rangeScroll.setLayoutParams(rscLp);
		final LinearLayout rangeRow = new LinearLayout(this);
		rangeRow.setOrientation(LinearLayout.HORIZONTAL);
		rangeScroll.addView(rangeRow);
		root.addView(rangeScroll);

		final ScrollView scrollView = new ScrollView(this);
		scrollView.setVerticalScrollBarEnabled(false);
		final LinearLayout gridContainer = new LinearLayout(this);
		gridContainer.setOrientation(LinearLayout.VERTICAL);
		scrollView.addView(gridContainer);

		final int columns = isLandscapeOrFullscreen() ? 4 : 6;
		final View[] activeRowRef = new View[1];

		final Runnable[] renderRangeGridRef = new Runnable[]{null};
		final Runnable renderRangeGrid = new Runnable() {
			@Override public void run() {
				if (hasMultipleSeasons) {
					sheetSeasonRow.removeAllViews();
					for (int sIdx = 0; sIdx < seasonTabNames.size(); sIdx++) {
						final int sI = sIdx;
						boolean isSelS = (sIdx == activeSeason[0]);
						TextView sPill = new TextView(WatchActivity.this);
						sPill.setText(seasonTabNames.get(sIdx));
						sPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
						sPill.setTypeface(getOutfitTypeface(), isSelS ? Typeface.BOLD : Typeface.NORMAL);
						sPill.setTextColor(isSelS ? Color.parseColor("#0B0C10") : Color.parseColor("#CBD5E1"));
						sPill.setPadding((int)(14 * d), (int)(7 * d), (int)(14 * d), (int)(7 * d));
						GradientDrawable sBg;
						if (isSelS) {
							sBg = new GradientDrawable(
								GradientDrawable.Orientation.TL_BR,
								new int[]{Color.parseColor("#60A5FA"), Color.parseColor("#E0F2FE")}
							);
						} else {
							sBg = new GradientDrawable();
							sBg.setColor(Color.parseColor("#1B1F2A"));
						}
						sBg.setCornerRadius(100f);
						sPill.setBackground(sBg);
						LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
							ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
						);
						sLp.rightMargin = (int)(8 * d);
						sPill.setLayoutParams(sLp);
						sPill.setOnClickListener(new View.OnClickListener() {
							@Override public void onClick(View v) {
								if (activeSeason[0] == sI) return;
								activeSeason[0] = sI;
								activeRange[0] = 0;
								if (renderRangeGridRef[0] != null) renderRangeGridRef[0].run();
							}
						});
						sheetSeasonRow.addView(sPill);
					}
				}

				ArrayList<Integer> activeIndices;
				if (hasMultipleSeasons) {
					activeIndices = seasonGlobalIndices.get(activeSeason[0]);
				} else {
					activeIndices = new ArrayList<>(episodeList.size());
					for (int k = 0; k < episodeList.size(); k++) activeIndices.add(k);
				}

				int totalInTab = activeIndices.size();
				int numRanges = Math.max(1, (int) Math.ceil((double) totalInTab / chunkSize));
				if (activeRange[0] >= numRanges) activeRange[0] = 0;

				rangeRow.removeAllViews();
				rangeScroll.setVisibility(numRanges > 1 ? View.VISIBLE : View.GONE);
				for (int rIdx = 0; rIdx < numRanges; rIdx++) {
					final int rangeI = rIdx;
					int startNum = (rIdx * chunkSize) + 1;
					int endNum = Math.min(totalInTab, (rIdx + 1) * chunkSize);
					boolean isSelRange = (rIdx == activeRange[0]);

					TextView pill = new TextView(WatchActivity.this);
					pill.setText(startNum + "-" + endNum);
					pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
					pill.setTypeface(getOutfitTypeface(), Typeface.BOLD);
					pill.setTextColor(isSelRange ? Color.parseColor("#0B0C10") : Color.parseColor("#CBD5E1"));
					pill.setPadding((int)(14 * d), (int)(7 * d), (int)(14 * d), (int)(7 * d));
					GradientDrawable pBg;
					if (isSelRange) {
						pBg = new GradientDrawable(
							GradientDrawable.Orientation.TL_BR,
							new int[]{Color.parseColor("#60A5FA"), Color.parseColor("#E0F2FE")}
						);
					} else {
						pBg = new GradientDrawable();
						pBg.setColor(Color.parseColor("#1B1F2A"));
					}
					pBg.setCornerRadius(100f);
					pill.setBackground(pBg);
					LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
						ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
					);
					pLp.rightMargin = (int)(8 * d);
					pill.setLayoutParams(pLp);
					pill.setOnClickListener(new View.OnClickListener() {
						@Override public void onClick(View v) {
							activeRange[0] = rangeI;
							if (renderRangeGridRef[0] != null) renderRangeGridRef[0].run();
						}
					});
					rangeRow.addView(pill);
				}

				gridContainer.removeAllViews();
				activeRowRef[0] = null;
				int startIdx = activeRange[0] * chunkSize;
				int endIdx = Math.min(totalInTab, startIdx + chunkSize);
				int countInRange = Math.max(0, endIdx - startIdx);
				int rows = (int) Math.ceil((double) countInRange / columns);

				for (int r = 0; r < rows; r++) {
					LinearLayout rowLayout = new LinearLayout(WatchActivity.this);
					rowLayout.setOrientation(LinearLayout.HORIZONTAL);
					LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
						ViewGroup.LayoutParams.MATCH_PARENT,
						ViewGroup.LayoutParams.WRAP_CONTENT
					);
					rowLp.bottomMargin = (int)(9 * d);
					rowLayout.setLayoutParams(rowLp);

					for (int c = 0; c < columns; c++) {
						int localIdx = startIdx + (r * columns) + c;
						LinearLayout.LayoutParams cellLp = new LinearLayout.LayoutParams(0, (int)(48 * d), 1f);
						if (c < columns - 1) cellLp.rightMargin = (int)(9 * d);

						if (localIdx < endIdx) {
							final int epIdx = activeIndices.get(localIdx);
							boolean isActive = (epIdx == currentEpisodeIndex);
							if (isActive) activeRowRef[0] = rowLayout;
							HashMap<String, Object> itemData = episodeList.get(epIdx);
							String epLabel = formatCleanEpisodeChip(itemData, localIdx + 1);

							TextView cellBtn = new TextView(WatchActivity.this);
							cellBtn.setLayoutParams(cellLp);
							cellBtn.setGravity(Gravity.CENTER);
							cellBtn.setSingleLine(true);
							cellBtn.setMaxLines(1);
							cellBtn.setEllipsize(TextUtils.TruncateAt.END);
							cellBtn.setPadding((int)(4 * d), 0, (int)(4 * d), 0);
							cellBtn.setText(epLabel);
							cellBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, isLandscapeOrFullscreen() ? 13f : 14f);
							cellBtn.setTypeface(getOutfitTypeface(), Typeface.BOLD);
							if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
								cellBtn.setFontFeatureSettings("tnum");
							}
							cellBtn.setTextColor(isActive ? Color.parseColor("#0B0C10") : Color.WHITE);

							GradientDrawable cellBg;
							if (isActive) {
								cellBg = new GradientDrawable(
									GradientDrawable.Orientation.TL_BR,
									new int[]{Color.parseColor("#60A5FA"), Color.parseColor("#E0F2FE")}
								);
							} else {
								cellBg = new GradientDrawable();
								cellBg.setColor(Color.parseColor("#1B1F2A"));
								cellBg.setStroke(Math.max(1, (int)(1 * d)), Color.parseColor("#1FFFFFFF"));
							}
							cellBg.setCornerRadius(12 * d);
							cellBtn.setBackground(cellBg);

							cellBtn.setOnClickListener(new View.OnClickListener() {
								@Override
								public void onClick(View v) {
									if (dialogHolder[0] != null) dialogHolder[0].dismiss();
									if (currentEpisodeIndex != epIdx || mediaPlayer == null || !mediaPlayer.isPlaying()) {
										playEpisodeByIndex(epIdx, 0);
									}
								}
							});

							rowLayout.addView(cellBtn);
						} else {
							View spacer = new View(WatchActivity.this);
							spacer.setLayoutParams(cellLp);
							rowLayout.addView(spacer);
						}
					}
					gridContainer.addView(rowLayout);
				}
			}
		};
		renderRangeGridRef[0] = renderRangeGrid;
		renderRangeGrid.run();

		root.addView(scrollView);
		dialogHolder[0] = createAdaptiveSheetDialog(root);
		if (activeRowRef[0] != null) {
			final int topPad = (int) (40 * d);
			scrollView.post(new Runnable() {
				@Override
				public void run() {
					int targetY = Math.max(0, activeRowRef[0].getTop() - topPad);
					scrollView.smoothScrollTo(0, targetY);
				}
			});
		}
	}

	public void showServerDialog() {
		if (currentEpisodeServerNames == null || currentEpisodeServerNames.isEmpty()) {
			DongflixToast.show(WatchActivity.this, "Daftar server belum siap");
			return;
		}

		ArrayList<String> displayServerNames = new ArrayList<>();
		for (String srv : currentEpisodeServerNames) {
			displayServerNames.add(formatServerDisplayName(srv));
		}

		showCleanOptionBottomSheet(
			"Server",
			displayServerNames,
			selectedServerIndex,
			new OnSheetItemClickListener() {
				@Override
				public void onItemClick(int which) {
					selectedServerIndex = which;
					streamRetryCount = 0;
					hasRetriedExpiredStream = false;
					webEmbedFallbackActive = false;
					String chosenName = currentEpisodeServerNames.get(which);
					String chosenUrl = currentEpisodeServerUrls.get(which);

					if (textActionServer != null) {
						textActionServer.setText(formatServerDisplayName(chosenName));
					}
					updateDividerProgressBarVisibility();
					int curPos = 0;
					DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		mgr.cachedDetailSlug = currentSlug;
		mgr.cachedDetailTitle = detailTitle;
		mgr.cachedDetailCover = detailCover;
		mgr.cachedDetailSynopsis = detailSynopsis;
		mgr.cachedDetailGenres = detailAllGenres;
		mgr.cachedDetailStatus = detailStatus;
		mgr.cachedDetailYear = detailYear;
		if (episodeList != null && !episodeList.isEmpty()) {
			mgr.cachedEpisodeList = new ArrayList<>(episodeList);
		}
		if (mediaPlayer != null) {
						try { curPos = mediaPlayer.getCurrentPosition(); } catch (Exception ignored) {}
					}
					if (curPos <= 0) curPos = Math.max(savedSeekPosition, lastKnownPositionMs);

					stopHiddenSniffer();
					stopActivePlayerFast();
					String disp = formatServerDisplayName(chosenName).trim().toUpperCase(Locale.US);
					if (!disp.startsWith("DF")) {
						showSnifferPlayerInLayout(buildWebEmbedUrl(chosenUrl));
					} else {
						if (playerTextureView != null) playerTextureView.setVisibility(View.VISIBLE);
						if (playerControlsOverlay != null) playerControlsOverlay.setVisibility(View.VISIBLE);
						setCenterLoadingVisible(true);
						extractStream(chosenName, chosenUrl, curPos);
					}
				}
			}
		);
	}

	public void showQualityDialog() {
		if (qualityNames == null || qualityUrls == null || qualityNames.isEmpty() || qualityUrls.isEmpty()) {
			DongflixToast.show(WatchActivity.this, "Pilihan resolusi belum siap");
			return;
		}

		if (selectedQualityIndex < 0 || selectedQualityIndex >= qualityNames.size()) {
			selectedQualityIndex = 0;
		}

		final ArrayList<String> titles = new ArrayList<>();
		final ArrayList<String> targetUrls = new ArrayList<>();
		final ArrayList<Integer> targetRealIndices = new ArrayList<>();

		String rawActive = qualityNames.get(selectedQualityIndex);
		String currentActiveRes = "Auto".equalsIgnoreCase(rawActive.trim())
			? "Auto"
			: StreamExtractorHelper.normalizeResolutionToP(rawActive);

		if (isAutoQualityMode && !"Auto".equals(currentActiveRes)) {
			titles.add("Auto (" + currentActiveRes + ")");
		} else {
			titles.add("Auto");
		}
		int recIdx = getRecommendedQualityIndex();
		if (recIdx < 0 || recIdx >= qualityUrls.size()) recIdx = 0;
		targetUrls.add(qualityUrls.get(recIdx));
		targetRealIndices.add(recIdx);

		for (int i = 0; i < qualityNames.size() && i < qualityUrls.size(); i++) {
			String q = qualityNames.get(i);
			if (q == null || "Auto".equalsIgnoreCase(q.trim())) continue;
			String normP = StreamExtractorHelper.normalizeResolutionToP(q);
			if (!titles.contains(normP)) {
				titles.add(normP);
				targetUrls.add(qualityUrls.get(i));
				targetRealIndices.add(i);
			}
		}

		int activeSheetIdx = 0;
		if (!isAutoQualityMode) {
			String matchLabel = !manualLockedQualityLabel.isEmpty() ? manualLockedQualityLabel : currentActiveRes;
			for (int i = 1; i < titles.size(); i++) {
				if (titles.get(i).equalsIgnoreCase(matchLabel)) {
					activeSheetIdx = i;
					break;
				}
			}
		}

		showCleanOptionBottomSheet(
			"Kualitas",
			titles,
			activeSheetIdx,
			new OnSheetItemClickListener() {
				@Override
				public void onItemClick(int which) {
					if (which < 0 || which >= targetUrls.size()) return;

					int currentPos = 0;
					DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		mgr.cachedDetailSlug = currentSlug;
		mgr.cachedDetailTitle = detailTitle;
		mgr.cachedDetailCover = detailCover;
		mgr.cachedDetailSynopsis = detailSynopsis;
		mgr.cachedDetailGenres = detailAllGenres;
		mgr.cachedDetailStatus = detailStatus;
		mgr.cachedDetailYear = detailYear;
		if (episodeList != null && !episodeList.isEmpty()) {
			mgr.cachedEpisodeList = new ArrayList<>(episodeList);
		}
		if (mediaPlayer != null) {
						try {
							currentPos = mediaPlayer.getCurrentPosition();
						} catch (Exception ignored) {}
					}
					if (currentPos <= 0) currentPos = Math.max(savedSeekPosition, lastKnownPositionMs);

					webEmbedFallbackActive = false;
					hasRetriedExpiredStream = false;

					if (playerHandler != null && autoDowngradeRunnable != null) {
						playerHandler.removeCallbacks(autoDowngradeRunnable);
					}

					if (which == 0) {
						isAutoQualityMode = true;
						manualLockedQualityLabel = "";
						hasAutoDowngradedCurrentStream = false;
		triedAutoDowngradeIndices.clear();
						int autoIdx = getRecommendedQualityIndex();
						if (autoIdx < 0 || autoIdx >= qualityUrls.size()) autoIdx = 0;
						selectedQualityIndex = autoIdx;
						updateQualityBadgeText();
						waitingForPlaybackStart = true;
						setCenterLoadingVisible(true);
						playVideoUrl(qualityUrls.get(autoIdx), currentPos);
					} else {
						isAutoQualityMode = false;
						final String pickedRes = titles.get(which);
						manualLockedQualityLabel = pickedRes;
						hasAutoDowngradedCurrentStream = true;
						selectedQualityIndex = targetRealIndices.get(which);
						updateQualityBadgeText();
						waitingForPlaybackStart = true;
						setCenterLoadingVisible(true);
						playVideoUrl(targetUrls.get(which), currentPos);
						showApplyDefaultQualityBanner(pickedRes);
					}
				}
			}
		);
	}

	private void dismissDefaultQualityBanner() {
		if (playerHandler != null && defaultQualityToastHideRunnable != null) {
			playerHandler.removeCallbacks(defaultQualityToastHideRunnable);
		}
		if (defaultQualityToastView != null) {
			try {
				ViewGroup parent = (ViewGroup) defaultQualityToastView.getParent();
				if (parent != null) parent.removeView(defaultQualityToastView);
			} catch (Exception ignored) {}
			defaultQualityToastView = null;
		}
	}

	private void showApplyDefaultQualityBanner(final String resLabel) {
		if (resLabel == null || resLabel.trim().isEmpty() || isFinishing() || isDestroyed()) return;
		String currentDefault = getSharedPreferences(ThemeAccentHelper.PREFS_NAME, MODE_PRIVATE)
			.getString(ThemeAccentHelper.KEY_DEFAULT_QUALITY, "Otomatis");
		if (resLabel.trim().equalsIgnoreCase(currentDefault != null ? currentDefault.trim() : "")) return;

		View content = findViewById(android.R.id.content);
		if (!(content instanceof FrameLayout)) return;
		FrameLayout rootContent = (FrameLayout) content;

		dismissDefaultQualityBanner();

		float d = getResources().getDisplayMetrics().density;
		int accent = ThemeAccentHelper.getPrimaryColor(this);

		LinearLayout bar = new LinearLayout(this);
		bar.setOrientation(LinearLayout.HORIZONTAL);
		bar.setGravity(Gravity.CENTER_VERTICAL);
		bar.setPadding((int) (14 * d), (int) (10 * d), (int) (10 * d), (int) (10 * d));
		GradientDrawable bg = new GradientDrawable();
		bg.setCornerRadius(14 * d);
		bg.setColor(Color.parseColor("#F0111520"));
		bg.setStroke((int) Math.max(1f, d), Color.parseColor("#2E374B"));
		bar.setBackground(bg);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			bar.setElevation(14 * d);
		}

		TextView tvMsg = new TextView(this);
		tvMsg.setText("Terapkan " + resLabel + " ke default?");
		tvMsg.setTextColor(Color.WHITE);
		tvMsg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvMsg.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams msgLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
		msgLp.rightMargin = (int) (10 * d);
		tvMsg.setLayoutParams(msgLp);
		bar.addView(tvMsg);

		TextView btnApply = new TextView(this);
		btnApply.setText("Terapkan");
		btnApply.setTextColor(Color.WHITE);
		btnApply.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		btnApply.setTypeface(getOutfitTypeface(), Typeface.BOLD);
		btnApply.setPadding((int) (12 * d), (int) (7 * d), (int) (12 * d), (int) (7 * d));
		applyShapeRipple(btnApply, 100f * d, accent, 0);
		LinearLayout.LayoutParams applyLp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
		);
		applyLp.rightMargin = (int) (6 * d);
		btnApply.setLayoutParams(applyLp);
		btnApply.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				getSharedPreferences(ThemeAccentHelper.PREFS_NAME, MODE_PRIVATE)
					.edit()
					.putString(ThemeAccentHelper.KEY_DEFAULT_QUALITY, resLabel.trim())
					.apply();
				dismissDefaultQualityBanner();
				DongflixToast.show(WatchActivity.this, "Kualitas default diatur ke " + resLabel);
			}
		});
		bar.addView(btnApply);

		TextView btnClose = new TextView(this);
		btnClose.setText("✕");
		btnClose.setTextColor(Color.parseColor("#CBD5E1"));
		btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		btnClose.setGravity(Gravity.CENTER);
		LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams((int) (28 * d), (int) (28 * d));
		btnClose.setLayoutParams(closeLp);
		GradientDrawable closeBg = new GradientDrawable();
		closeBg.setShape(GradientDrawable.OVAL);
		closeBg.setColor(Color.parseColor("#1E2433"));
		btnClose.setBackground(closeBg);
		btnClose.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				dismissDefaultQualityBanner();
			}
		});
		bar.addView(btnClose);

		FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
			Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
		);
		lp.leftMargin = (int) (16 * d);
		lp.rightMargin = (int) (16 * d);
		lp.bottomMargin = (int) (26 * d);
		bar.setLayoutParams(lp);
		bar.setAlpha(0f);
		bar.setTranslationY(16 * d);

		defaultQualityToastView = bar;
		rootContent.addView(bar);
		bar.animate().alpha(1f).translationY(0f).setDuration(180L).start();

		if (playerHandler == null) playerHandler = new Handler(Looper.getMainLooper());
		defaultQualityToastHideRunnable = new Runnable() {
			@Override
			public void run() {
				dismissDefaultQualityBanner();
			}
		};
		playerHandler.postDelayed(defaultQualityToastHideRunnable, 6500L);
	}

	public void showSpeedDialog() {
		final ArrayList<String> speedLabels = new ArrayList<>();
		speedLabels.add("0.5x");
		speedLabels.add("0.75x");
		speedLabels.add("Normal (1x)");
		speedLabels.add("1.25x");
		speedLabels.add("1.5x");
		speedLabels.add("1.75x");
		speedLabels.add("2x");

		final float[] speedVals = new float[]{0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f};
		int activeIdx = 2;
		for (int i = 0; i < speedVals.length; i++) {
			if (Math.abs(speedVals[i] - currentPlaybackSpeed) < 0.01f) {
				activeIdx = i;
				break;
			}
		}

		showCleanOptionBottomSheet(
			"Kecepatan Putar",
			speedLabels,
			activeIdx,
			new OnSheetItemClickListener() {
				@Override
				public void onItemClick(int which) {
					float selectedSpeed = speedVals[which];
					currentPlaybackSpeed = selectedSpeed;
					applyPlaybackSpeedValue(selectedSpeed);
				}
			}
		);
	}

	private boolean isOfflineLocalPlayback() {
		String lp = getIntent() != null ? getIntent().getStringExtra("local_file_path") : null;
		return (getIntent() != null && getIntent().getBooleanExtra("fullscreen_only", false))
			|| (lp != null && !lp.trim().isEmpty());
	}

	private void saveOfflineProgressIfNeeded() {
		if (!isOfflineLocalPlayback() || mediaPlayer == null || currentPlayingUrl == null || currentPlayingUrl.isEmpty()) return;
		try {
			int pos = mediaPlayer.getCurrentPosition();
			int dur = mediaPlayer.getDuration();
			if (pos > 0) {
				int toSave = (dur > 0 && pos >= dur - 5000) ? 0 : pos;
				getSharedPreferences("dongflix_offline_progress", MODE_PRIVATE)
					.edit()
					.putInt("pos_" + currentPlayingUrl, toSave)
					.putInt("dur_" + currentPlayingUrl, Math.max(0, dur))
					.apply();
			}
		} catch (Exception ignored) {}
	}

	private void minimizeToMiniPlayer() {
		clearCommentInputFocus();
		if (isOfflineLocalPlayback()) {
			saveOfflineProgressIfNeeded();
			DongflixPlayerManager.getInstance().stopAndCloseEverything(this);
			finish();
			return;
		}
		if (!getSharedPreferences("dongflix_prefs", MODE_PRIVATE).getBoolean("mini_player_enabled", true)) {
			DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		mgr.cachedDetailSlug = currentSlug;
		mgr.cachedDetailTitle = detailTitle;
		mgr.cachedDetailCover = detailCover;
		mgr.cachedDetailSynopsis = detailSynopsis;
		mgr.cachedDetailGenres = detailAllGenres;
		mgr.cachedDetailStatus = detailStatus;
		mgr.cachedDetailYear = detailYear;
		if (episodeList != null && !episodeList.isEmpty()) {
			mgr.cachedEpisodeList = new ArrayList<>(episodeList);
		}
		if (mediaPlayer != null) {
				try {
					saveWatchHistoryToFirebase(mediaPlayer.getCurrentPosition(), mediaPlayer.getDuration(), true);
				} catch (Exception ignored) {}
			}
			DongflixPlayerManager.getInstance().stopAndCloseEverything(this);
			finish();
			overridePendingTransition(R.anim.no_anim, R.anim.slide_down_exit);
			return;
		}
		DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		mgr.cachedDetailSlug = currentSlug;
		if (!isPlaceholderTitle(detailTitle)) mgr.cachedDetailTitle = detailTitle;
		if (detailCover != null && !detailCover.isEmpty()) mgr.cachedDetailCover = detailCover;
		if (detailSynopsis != null && !detailSynopsis.isEmpty()) mgr.cachedDetailSynopsis = detailSynopsis;
		if (detailAllGenres != null && !detailAllGenres.isEmpty()) mgr.cachedDetailGenres = detailAllGenres;
		if (detailStatus != null && !detailStatus.isEmpty()) mgr.cachedDetailStatus = detailStatus;
		if (detailYear != null && !detailYear.isEmpty()) mgr.cachedDetailYear = detailYear;
		if (detailDurationText != null && !detailDurationText.isEmpty()) mgr.cachedDetailDurationText = detailDurationText;
		if (episodeList != null && !episodeList.isEmpty()) {
			mgr.cachedEpisodeList = new ArrayList<>(episodeList);
		}
		mgr.cachedStatsSlug = currentSlug;
		mgr.cachedLikeCount = likeCount;
		mgr.cachedDislikeCount = dislikeCount;
		mgr.cachedViewsCount = detailViewsCount;
		mgr.cachedUserReaction = userReaction != null ? userReaction : "";
		mgr.cachedIsFavoriteSaved = isFavoriteSaved;
		mgr.hasCachedStats = true;
		if (!userProfileMap.isEmpty()) {
			mgr.cachedUserProfileMap.putAll(userProfileMap);
		}
		if (!stickerList.isEmpty()) {
			mgr.cachedStickerList.clear();
			mgr.cachedStickerList.addAll(stickerList);
		}
		if (!isCommentsLoading) {
			String cKey = getSanitizedSlugKey();
			if (!cKey.isEmpty()) {
				mgr.cachedCommentsSlug = cKey;
				mgr.cachedMainComments.clear();
				mgr.cachedMainComments.addAll(mainCommentList);
				mgr.cachedRepliesByParent.clear();
				for (Map.Entry<String, List<HashMap<String, Object>>> en : repliesByParentMap.entrySet()) {
					mgr.cachedRepliesByParent.put(en.getKey(), new ArrayList<>(en.getValue()));
				}
				mgr.cachedCommentLikes.clear();
				for (Map.Entry<String, Set<String>> en : commentLikesByCommentId.entrySet()) {
					mgr.cachedCommentLikes.put(en.getKey(), new HashSet<>(en.getValue()));
				}
				mgr.hasCachedComments = true;
			}
		}
		if (mediaPlayer != null) {
			saveOfflineProgressIfNeeded();
			try {
				saveWatchHistoryToFirebase(mediaPlayer.getCurrentPosition(), mediaPlayer.getDuration(), true);
			} catch (Exception ignored) {}
		}

		isMinimizedToMiniPlayer = true;
		mgr.isMiniPlayerActive = true;
		mgr.activeSlug = currentSlug;
		String safeActiveTitle = !isPlaceholderTitle(detailTitle)
			? detailTitle
			: (!isPlaceholderTitle(mgr.cachedDetailTitle) ? mgr.cachedDetailTitle : (textJudul != null && !isPlaceholderTitle(textJudul.getText().toString()) ? textJudul.getText().toString() : "Dongflix"));
		mgr.activeTitle = safeActiveTitle;
		mgr.activeCoverUrl = !detailCover.isEmpty() ? detailCover : mgr.cachedDetailCover;
		mgr.activeStreamUrl = currentPlayingUrl;
		mgr.activeEpisodeIndex = currentEpisodeIndex;
		mgr.activeEpisodeList = new ArrayList<>(episodeList);

		mgr.activeServerName = (textActionServer != null) ? textActionServer.getText().toString() : "";
		mgr.activeSelectedServerIndex = selectedServerIndex;
		mgr.activeServerNames = new ArrayList<>(currentEpisodeServerNames);
		mgr.activeServerUrls = new ArrayList<>(currentEpisodeServerUrls);
		mgr.activeQualityNames = new ArrayList<>(qualityNames);
		mgr.activeQualityUrls = new ArrayList<>(qualityUrls);
		mgr.activeSelectedQualityIndex = selectedQualityIndex;
		mgr.activeIsAutoQuality = isAutoQualityMode;

		if (episodeList != null && currentEpisodeIndex >= 0 && currentEpisodeIndex < episodeList.size()) {
			Object epObj = episodeList.get(currentEpisodeIndex).get("episode");
			mgr.activeEpisodeLabel = epObj != null ? epObj.toString().replace("Ep ", "").replace("Eps ", "").trim() : String.valueOf(currentEpisodeIndex + 1);
		} else {
			mgr.activeEpisodeLabel = "Memuat...";
		}

		if (mediaPlayer != null && !currentPlayingUrl.isEmpty()) {
			mgr.sharedMediaPlayer = mediaPlayer;
			try {
				mgr.anchorPlaybackPosMs = mediaPlayer.getCurrentPosition();
				mgr.anchorElapsedMs = android.os.SystemClock.elapsedRealtime();
				mgr.userPausedMiniPlayer = !mediaPlayer.isPlaying();
			} catch (Exception ignored) {
				mgr.userPausedMiniPlayer = false;
			}
			mgr.updatePlaybackNotification(this);
			mediaPlayer = null;
		} else {
			mgr.userPausedMiniPlayer = false;
		}
		DongflixPlayerManager.getInstance().minimizeWatchActivity(this);
	}

	@Override
	protected void onNewIntent(Intent intent) {
		super.onNewIntent(intent);
		setIntent(intent);
		isMinimizedToMiniPlayer = false;
		lastVideoFrameRenderMs = System.currentTimeMillis() + 3000L;
		if (intent == null) return;
		boolean resumeMini = intent.getBooleanExtra("resume_mini_player", false)
			|| intent.getBooleanExtra("from_mini_player", false)
			|| intent.getBooleanExtra("skip_reload", false);
		String incomingSlug = intent.getStringExtra("slug");
		if (resumeMini && (incomingSlug == null || incomingSlug.trim().isEmpty() || incomingSlug.trim().equals(currentSlug))) {
			DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
			mgr.isMiniPlayerActive = false;
			isResumingFromMiniPlayer = true;
			savedSeekPosition = 0;
			if (mgr.sharedMediaPlayer != null) {
				mediaPlayer = mgr.sharedMediaPlayer;
				try {
					if (playerTextureView != null && playerTextureView.isAvailable()) {
						if (playerSurface == null) {
							playerSurface = new Surface(playerTextureView.getSurfaceTexture());
						}
						mediaPlayer.setSurface(playerSurface);
						mgr.releasePersistentMiniSurface();
						if (mgr.anchorPlaybackPosMs > 0 && mgr.anchorElapsedMs > 0L) {
							int expectedPos = mgr.anchorPlaybackPosMs + (int) Math.max(0L, android.os.SystemClock.elapsedRealtime() - mgr.anchorElapsedMs);
							if (mediaPlayer.getCurrentPosition() < expectedPos - 800) {
								seekPlayerExact(mediaPlayer, expectedPos);
							}
							mgr.anchorPlaybackPosMs = -1;
						}
					}
					if (!mgr.userPausedMiniPlayer && !mediaPlayer.isPlaying()) {
						mediaPlayer.start();
					}
					if (btnPlay != null) {
						btnPlay.setEnabled(true);
						btnPlay.setAlpha(1.0f);
						btnPlay.setImageResource(mediaPlayer.isPlaying() ? R.drawable.ic_player_pause : R.drawable.ic_player_play);
					}
					int dur = mediaPlayer.getDuration();
					if (playerSeekBar != null && dur > 0) playerSeekBar.setMax(dur);
				} catch (Exception ignored) {}
			}
			adjustVideoAspectRatio();
			updateQualityBadgeText();
			updateEpisodeNavButtons();
			if (playerHandler != null && progressLoop != null) {
				playerHandler.removeCallbacks(progressLoop);
				playerHandler.post(progressLoop);
			}
			attachBufferingListenerToPlayer(mediaPlayer);
			resetControlsTimer();
			return;
		}
		if (incomingSlug != null && !incomingSlug.trim().isEmpty() && !incomingSlug.trim().equals(currentSlug)) {
			finish();
			startActivity(intent);
		}
	}

	@Override
	public void onDestroy() {
		if (activeInstanceRef != null && activeInstanceRef.get() == this) {
			activeInstanceRef = null;
		}
		extractionRequestToken++;
		detachCommentsListener();
		if (downloadProgressReceiver != null) {
			try {
				unregisterReceiver(downloadProgressReceiver);
			} catch (Exception ignored) {}
			downloadProgressReceiver = null;
		}
		DongflixToast.dismissCurrent();
		if (commentSkeletonHelper != null) {
			commentSkeletonHelper.stop();
		}
		if (shimmerAnimator != null) {
			shimmerAnimator.cancel();
			shimmerAnimator = null;
		}
		if (playerHandler != null) {
			if (progressLoop != null) playerHandler.removeCallbacks(progressLoop);
			if (hideControlsRunnable != null) playerHandler.removeCallbacks(hideControlsRunnable);
			if (autoDowngradeRunnable != null) playerHandler.removeCallbacks(autoDowngradeRunnable);
			if (snifferTimeoutRunnable != null) playerHandler.removeCallbacks(snifferTimeoutRunnable);
			if (hideUnlockBtnRunnable != null) playerHandler.removeCallbacks(hideUnlockBtnRunnable);
			playerHandler.removeCallbacksAndMessages(null);
		}

		if (mediaPlayer != null && !DongflixPlayerManager.getInstance().isMiniPlayerActive) {
			try {
				if (mediaPlayer.isPlaying()) {
					mediaPlayer.stop();
				}
				mediaPlayer.reset();
				mediaPlayer.release();
			} catch (Exception ignored) {}
			mediaPlayer = null;
		}

		if (hiddenSnifferWebView != null) {
			try {
				hiddenSnifferWebView.stopLoading();
				hiddenSnifferWebView.destroy();
			} catch (Exception ignored) {}
			hiddenSnifferWebView = null;
		}

		if (playerSurface != null) {
			playerSurface.release();
			playerSurface = null;
		}

		updateKeepScreenOnState(false);
		super.onDestroy();
	}

	private void updateKeepScreenOnState(boolean keepOn) {
		if (isKeepScreenOnApplied == keepOn) return;
		isKeepScreenOnApplied = keepOn;
		try {
			if (keepOn) {
				getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
			} else {
				getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
			}
			if (playerTextureView != null) playerTextureView.setKeepScreenOn(keepOn);
			if (layoutPlayer != null) layoutPlayer.setKeepScreenOn(keepOn);
		} catch (Exception ignored) {}
	}

	private boolean wasInPipMode = false;

	@Override
	public void onUserLeaveHint() {
		super.onUserLeaveHint();
		if (isOfflineLocalPlayback()) return;
		boolean pipEnabled = getSharedPreferences("dongflix_prefs", MODE_PRIVATE).getBoolean("pip_enabled", false);
		if (pipEnabled
				&& Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
				&& mediaPlayer != null
				&& !isFinishing()
				&& !isDestroyed()
				&& !DongflixPlayerManager.getInstance().isMiniPlayerActive) {
			try {
				if (mediaPlayer.isPlaying()) {
					android.app.PictureInPictureParams.Builder pipBuilder = new android.app.PictureInPictureParams.Builder();
					if (currentVideoWidth > 0 && currentVideoHeight > 0) {
						pipBuilder.setAspectRatio(new android.util.Rational(currentVideoWidth, currentVideoHeight));
					} else {
						pipBuilder.setAspectRatio(new android.util.Rational(16, 9));
					}
					enterPictureInPictureMode(pipBuilder.build());
				}
			} catch (Exception ignored) {}
		}
	}

	@Override
	public void onPictureInPictureModeChanged(boolean isInPictureInPictureMode, android.content.res.Configuration newConfig) {
		super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig);
		boolean exitedPip = !isInPictureInPictureMode && wasInPipMode;
		wasInPipMode = isInPictureInPictureMode;
		if (playerControlsOverlay != null) {
			playerControlsOverlay.setVisibility(isInPictureInPictureMode ? View.GONE : View.VISIBLE);
		}
		if (btnUnlockScreen != null && isInPictureInPictureMode) {
			btnUnlockScreen.setVisibility(View.GONE);
		}
		if (exitedPip && getLifecycle().getCurrentState() != androidx.lifecycle.Lifecycle.State.RESUMED) {
			DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		mgr.cachedDetailSlug = currentSlug;
		mgr.cachedDetailTitle = detailTitle;
		mgr.cachedDetailCover = detailCover;
		mgr.cachedDetailSynopsis = detailSynopsis;
		mgr.cachedDetailGenres = detailAllGenres;
		mgr.cachedDetailStatus = detailStatus;
		mgr.cachedDetailYear = detailYear;
		if (episodeList != null && !episodeList.isEmpty()) {
			mgr.cachedEpisodeList = new ArrayList<>(episodeList);
		}
		if (mediaPlayer != null) {
				try {
					if (mediaPlayer.isPlaying()) {
						mediaPlayer.pause();
					}
				} catch (Exception ignored) {}
				if (btnPlay != null) {
					btnPlay.setImageResource(R.drawable.ic_player_play);
				}
			}
		}
	}

	@Override
	protected void onStop() {
		super.onStop();
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode()) {
			return;
		}
		if (mediaPlayer != null && !DongflixPlayerManager.getInstance().isMiniPlayerActive) {
			try {
				if (mediaPlayer.isPlaying()) {
					mediaPlayer.pause();
				}
			} catch (Exception ignored) {}
			if (btnPlay != null) {
				btnPlay.setImageResource(R.drawable.ic_player_play);
			}
		}
	}

	@Override
	public void onPause() {
		super.onPause();
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode()) {
			return;
		}
		stopHold2xSpeed();
		DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		mgr.cachedDetailSlug = currentSlug;
		mgr.cachedDetailTitle = detailTitle;
		mgr.cachedDetailCover = detailCover;
		mgr.cachedDetailSynopsis = detailSynopsis;
		mgr.cachedDetailGenres = detailAllGenres;
		mgr.cachedDetailStatus = detailStatus;
		mgr.cachedDetailYear = detailYear;
		if (episodeList != null && !episodeList.isEmpty()) {
			mgr.cachedEpisodeList = new ArrayList<>(episodeList);
		}
		if (mediaPlayer != null) {
			saveOfflineProgressIfNeeded();
			try {
				saveWatchHistoryToFirebase(mediaPlayer.getCurrentPosition(), mediaPlayer.getDuration(), true);
			} catch (Exception ignored) {}
			if (mediaPlayer.isPlaying() && !DongflixPlayerManager.getInstance().isMiniPlayerActive) {
				mediaPlayer.pause();
				if (btnPlay != null) {
					btnPlay.setImageResource(R.drawable.ic_player_play);
				}
			}
		}
	}

	@Override
	public void finish() {
		super.finish();
		overridePendingTransition(0, R.anim.slide_down_exit);
	}

	@Override
	public void onResume() {
		super.onResume();
		clearCommentInputFocus();
		isMinimizedToMiniPlayer = false;
		lastVideoFrameRenderMs = System.currentTimeMillis() + 3000L;
		if (downloadProgressReceiver != null) {
			try {
				ContextCompat.registerReceiver(
					this,
					downloadProgressReceiver,
					new IntentFilter(DongflixDownloadManager.ACTION_DOWNLOAD_PROGRESS),
					ContextCompat.RECEIVER_NOT_EXPORTED
				);
			} catch (Exception ignored) {}
		}
		refreshDownloadButtonForCurrentEpisode();
		if (isFullscreen) {
			applyFullscreenSystemUi(true);
			adjustVideoAspectRatio();
		}
	}

	@Override
	public void onConfigurationChanged(@NonNull Configuration newConfig) {
		super.onConfigurationChanged(newConfig);
		if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE && !isFullscreen) {
			toggleFullscreen();
		} else if (newConfig.orientation == Configuration.ORIENTATION_PORTRAIT && isFullscreen) {
			toggleFullscreen();
		} else {
			adjustVideoAspectRatio();
		}
	}

	@Override
	public void onBackPressed() {
		if (activeInlineStickerPanel != null && activeInlineStickerPanel.isOpen()) {
			activeInlineStickerPanel.hide();
			if (activeInlineStickerBtn != null) {
				float d = getResources().getDisplayMetrics().density;
				activeInlineStickerBtn.setImageDrawable(resolveVectorDrawable("ic_sticker", createStickerSvgDrawable(Color.parseColor("#CBD5E1"), Math.max(1.6f, 1.5f * d))));
			}
			return;
		}
		if (isScreenLocked) {
			showUnlockPillTemporarily();
			return;
		}
		if (getIntent().getBooleanExtra("fullscreen_only", false)) {
			finish();
			return;
		}
		if (isFullscreen) {
			toggleFullscreen();
		} else if (!isFinishing()) {
			// Saat belum selesai memuat/memutar, langsung tutup tanpa lag minimizeToMiniPlayer
			if (!isResumingFromMiniPlayer && (mediaPlayer == null || currentPlayingUrl.isEmpty())) {
				if (playerHandler != null) playerHandler.removeCallbacksAndMessages(null);
				finish();
				return;
			}
			minimizeToMiniPlayer();
		}
	}

	public int getRecommendedQualityIndex() {
		if (qualityNames == null || qualityNames.isEmpty()) return 0;

		int targetHeight = 480;
		int signalLevel = -1; // 0 (very weak) .. 4 (excellent)
		boolean isWifi = false;
		int linkMbps = -1;
		try {
			ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
			if (cm != null) {
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
					NetworkCapabilities caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
					if (caps != null) {
						isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
						linkMbps = caps.getLinkDownstreamBandwidthKbps() / 1000;
					}
				} else {
					NetworkInfo info = cm.getActiveNetworkInfo();
					if (info != null && info.isConnected()) {
						isWifi = (info.getType() == ConnectivityManager.TYPE_WIFI);
					}
				}
			}
			if (isWifi) {
				android.net.wifi.WifiManager wm = (android.net.wifi.WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
				if (wm != null && wm.getConnectionInfo() != null) {
					int rssi = wm.getConnectionInfo().getRssi();
					if (rssi < 0 && rssi > -127) {
						signalLevel = android.net.wifi.WifiManager.calculateSignalLevel(rssi, 5);
					}
				}
			} else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
				android.telephony.TelephonyManager tm = (android.telephony.TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
				if (tm != null && tm.getSignalStrength() != null) {
					signalLevel = tm.getSignalStrength().getLevel();
				}
			}
		} catch (Exception ignored) {}

		if (measuredDownMbps > 0.0) {
			if (measuredDownMbps >= 4.5 && (signalLevel < 0 || signalLevel >= 3)) targetHeight = 720;
			else if (measuredDownMbps >= 1.8 && (signalLevel < 0 || signalLevel >= 2)) targetHeight = 480;
			else targetHeight = 360;
		} else if (signalLevel >= 0) {
			if (signalLevel >= 3 && isWifi) targetHeight = 720;
			else if (signalLevel >= 2) targetHeight = 480;
			else targetHeight = 360;
		} else if (linkMbps > 0) {
			if (isWifi && linkMbps >= 10) targetHeight = 720;
			else if (linkMbps >= 3) targetHeight = 480;
			else targetHeight = 360;
		} else {
			targetHeight = isWifi ? 720 : 480;
		}

		return findClosestQualityIndexForHeight(targetHeight);
	}

	private int findClosestQualityIndexForHeight(int targetHeight) {
		int bestIdx = 0;
		int smallestDiff = Integer.MAX_VALUE;
		for (int i = 0; i < qualityNames.size(); i++) {
			String q = qualityNames.get(i);
			if (q == null || "Auto".equalsIgnoreCase(q.trim())) continue;
			int resVal = labelToInt(q);
			if (resVal > 0) {
				int diff = Math.abs(resVal - targetHeight);
				if (diff < smallestDiff) {
					smallestDiff = diff;
					bestIdx = i;
				}
			}
		}
		return bestIdx;
	}

	public void triggerAutoDowngrade() {
		if (!isAutoQualityMode || qualityNames == null || qualityUrls == null || qualityNames.size() <= 1) return;
		long nowMs = System.currentTimeMillis();
		if (nowMs - lastDowngradeAtMs < 10000L) return;

		int currentRes = Integer.MAX_VALUE;
		if (selectedQualityIndex >= 0 && selectedQualityIndex < qualityNames.size()) {
			triedAutoDowngradeIndices.add(selectedQualityIndex);
			String curLabel = qualityNames.get(selectedQualityIndex);
			if (!"Auto".equalsIgnoreCase(curLabel.trim())) {
				int parsedCur = labelToInt(curLabel);
				if (parsedCur > 0) currentRes = parsedCur;
			} else if (currentVideoHeight > 0) {
				currentRes = currentVideoHeight;
			}
		}

		// Jump directly to signal-appropriate resolution instead of stepping down one by one
		int signalTargetIdx = getRecommendedQualityIndex();
		int signalTargetRes = (signalTargetIdx >= 0 && signalTargetIdx < qualityNames.size())
			? labelToInt(qualityNames.get(signalTargetIdx)) : 360;
		int desiredRes = (signalTargetRes > 0 && signalTargetRes < currentRes)
			? signalTargetRes
			: (currentRes > 480 ? 480 : 360);

		int lowerIdx = -1;
		int bestDiff = Integer.MAX_VALUE;
		for (int i = 0; i < qualityNames.size() && i < qualityUrls.size(); i++) {
			if (i == selectedQualityIndex || triedAutoDowngradeIndices.contains(i)) continue;
			String q = qualityNames.get(i);
			String candUrl = qualityUrls.get(i);
			if (q == null || "Auto".equalsIgnoreCase(q.trim()) || candUrl == null || candUrl.trim().isEmpty()) continue;
			if (currentPlayingUrl != null && candUrl.trim().equals(currentPlayingUrl.trim())) continue;
			int resVal = labelToInt(q);
			if (resVal > 0 && resVal < currentRes) {
				int diff = Math.abs(resVal - desiredRes);
				if (diff < bestDiff) {
					bestDiff = diff;
					lowerIdx = i;
				}
			}
		}

		if (lowerIdx != -1) {
			triedAutoDowngradeIndices.add(lowerIdx);
			hasAutoDowngradedCurrentStream = true;
			lastDowngradeAtMs = nowMs;
			selectedQualityIndex = lowerIdx;
			int currentPos = 0;
			DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
			mgr.cachedDetailSlug = currentSlug;
			mgr.cachedDetailTitle = detailTitle;
			mgr.cachedDetailCover = detailCover;
			mgr.cachedDetailSynopsis = detailSynopsis;
			mgr.cachedDetailGenres = detailAllGenres;
			mgr.cachedDetailStatus = detailStatus;
			mgr.cachedDetailYear = detailYear;
			if (episodeList != null && !episodeList.isEmpty()) {
				mgr.cachedEpisodeList = new ArrayList<>(episodeList);
			}
			if (mediaPlayer != null) {
				try {
					currentPos = mediaPlayer.getCurrentPosition();
				} catch (Exception ignored) {}
			}
			currentPos = Math.max(currentPos, Math.max(savedSeekPosition, lastKnownPositionMs));
			if (currentPos > 0) lastKnownPositionMs = currentPos;

			updateQualityBadgeText();
			playVideoUrl(qualityUrls.get(lowerIdx), currentPos);
		} else {
			hasAutoDowngradedCurrentStream = true;
		}
	}

	public void updateQualityBadgeText() {
		if (btnQuality == null || qualityNames == null || qualityNames.isEmpty()) return;
		if (!isAutoQualityMode && !manualLockedQualityLabel.isEmpty()) {
			btnQuality.setText(manualLockedQualityLabel);
			return;
		}
		if (selectedQualityIndex < 0 || selectedQualityIndex >= qualityNames.size()) selectedQualityIndex = 0;
		String raw = qualityNames.get(selectedQualityIndex);
		if ("Auto".equalsIgnoreCase(raw.trim())) {
			btnQuality.setText("Auto");
			return;
		}
		String activeRes = StreamExtractorHelper.normalizeResolutionToP(raw);
		if (isAutoQualityMode) {
			btnQuality.setText("Auto (" + activeRes + ")");
		} else {
			btnQuality.setText(activeRes);
		}
	}

	private void applyBufferPercentToSeekBars(DongflixExoPlayer mp, int percent) {
		if (mp == null || percent < 0) return;
		try {
			int duration = mp.getDuration();
			if (duration > 0 && playerSeekBar != null) {
				int cacheMillis = (int) ((duration * (long) percent) / 100L);
				playerSeekBar.setSecondaryProgress(cacheMillis);
				playerSeekBar.invalidate();
			}
			if (miniVideoProgressBar != null) {
				miniVideoProgressBar.setSecondaryProgress(percent * 10);
				miniVideoProgressBar.invalidate();
			}
		} catch (Exception ignored) {}
	}

	private void attachBufferingListenerToPlayer(final DongflixExoPlayer mp) {
		if (mp == null) return;
		int savedPct = DongflixPlayerManager.getInstance().lastBufferPercent;
		if (savedPct > 0) {
			applyBufferPercentToSeekBars(mp, savedPct);
		}
		mp.setOnBufferingUpdateListener(new DongflixExoPlayer.OnBufferingUpdateListener() {
			@Override
			public void onBufferingUpdate(DongflixExoPlayer player, int percent) {
				if (isFinishing() || isDestroyed() || player != mediaPlayer) return;
				DongflixPlayerManager.getInstance().lastBufferPercent = percent;
				applyBufferPercentToSeekBars(player, percent);
			}
		});
	}

	public void resetControlsTimer() {
		if (playerHandler != null && hideControlsRunnable != null) {
			playerHandler.removeCallbacks(hideControlsRunnable);
			if (mediaPlayer == null || mediaPlayer.isPlaying()) {
				playerHandler.postDelayed(hideControlsRunnable, 3500);
			}
		}
	}

	public void showControls() {
		if (isScreenLocked) {
			showUnlockPillTemporarily();
			return;
		}
		if (playerControlsOverlay != null) {
			playerControlsOverlay.setVisibility(View.VISIBLE);
			playerControlsOverlay.bringToFront();
		}
		if (playerLoading != null && playerLoading.getVisibility() == View.VISIBLE) {
			playerLoading.bringToFront();
		}
		areControlsVisible = true;
		updateBottomDividerState();
		updatePlayerClock();
		resetControlsTimer();
	}

	public void hideControls() {
		if (playerControlsOverlay != null) {
			playerControlsOverlay.setVisibility(View.GONE);
		}
		if (btnUnlockScreen != null) {
			btnUnlockScreen.setVisibility(View.GONE);
		}
		if (playerLoading != null && playerLoading.getVisibility() == View.VISIBLE) {
			playerLoading.bringToFront();
		}
		areControlsVisible = false;
		updateBottomDividerState();
		if (playerHandler != null && hideControlsRunnable != null) {
			playerHandler.removeCallbacks(hideControlsRunnable);
		}
	}

	public void toggleControls() {
		if (isScreenLocked) {
			if (btnUnlockScreen != null && btnUnlockScreen.getVisibility() == View.VISIBLE) {
				btnUnlockScreen.setVisibility(View.GONE);
			} else {
				showUnlockPillTemporarily();
			}
			return;
		}
		if (areControlsVisible) {
			hideControls();
		} else {
			showControls();
		}
	}

	public void updateEpisodeNavButtons() {
		int totalItems = (episodeList != null) ? episodeList.size() : 0;

		if (btnPrevEpisode != null) {
			btnPrevEpisode.setEnabled(currentEpisodeIndex > 0);
			btnPrevEpisode.setAlpha(currentEpisodeIndex > 0 ? 1.0f : 0.35f);
		}

		if (btnNextEpisode != null) {
			boolean hasNext = currentEpisodeIndex < (totalItems - 1) && totalItems > 1;
			btnNextEpisode.setEnabled(hasNext);
			btnNextEpisode.setAlpha(hasNext ? 1.0f : 0.35f);
		}
	}

	public void playEpisodeByIndex(final int targetIndex) {
		playEpisodeByIndex(targetIndex, 0);
	}

	public void playEpisodeByIndex(final int targetIndex, final int initialSeekMs) {
		if (episodeList == null || episodeList.isEmpty()) return;
		if (targetIndex < 0 || targetIndex >= episodeList.size()) return;

		currentEpisodeIndex = targetIndex;
		hasRetriedExpiredStream = false;
		streamRetryCount = 0;
		savedSeekPosition = Math.max(0, initialSeekMs);
		lastKnownPositionMs = savedSeekPosition;
		updateEpisodeNavButtons();
		refreshDownloadButtonForCurrentEpisode();
		loadEpisodeTimingFromSupabase();

		runOnUiThread(new Runnable() {
			@Override
			public void run() {
				waitingForPlaybackStart = true;
				setCenterLoadingVisible(true);
				if (btnPlay != null) {
					btnPlay.setEnabled(false);
					btnPlay.setAlpha(0.5f);
				}

				HashMap<String, Object> item = episodeList.get(targetIndex);
				if (!item.containsKey("servers")) {
					setCenterLoadingVisible(false);
					if (btnPlay != null) {
						btnPlay.setEnabled(true);
						btnPlay.setAlpha(1.0f);
					}
					return;
				}

				currentEpisodeServerNames.clear();
				currentEpisodeServerUrls.clear();

				try {
					Object rawServers = item.get("servers");
					JSONArray sArray;
					if (rawServers instanceof JSONArray) {
						sArray = (JSONArray) rawServers;
					} else if (rawServers instanceof ArrayList) {
						sArray = new JSONArray((ArrayList<?>) rawServers);
					} else {
						sArray = new JSONArray(rawServers.toString());
					}

					ArrayList<String> dfNames = new ArrayList<>();
					ArrayList<String> dfUrls = new ArrayList<>();
					ArrayList<String> df2Names = new ArrayList<>();
					ArrayList<String> df2Urls = new ArrayList<>();
					ArrayList<String> otherNames = new ArrayList<>();
					ArrayList<String> otherUrls = new ArrayList<>();

					for (int i = 0; i < sArray.length(); i++) {
						JSONObject sObj;
						Object itemObj = sArray.get(i);
						if (itemObj instanceof HashMap) {
							sObj = new JSONObject((HashMap<?, ?>) itemObj);
						} else {
							sObj = sArray.getJSONObject(i);
						}

						String sName = sObj.optString("name", "Server " + (i + 1));
						String sLink = sObj.optString("link");
						if (sLink.isEmpty()) sLink = sObj.optString("id");
						if (sLink.isEmpty()) sLink = sObj.optString("url");
						if (sLink.isEmpty()) continue;

						String lowName = sName.toLowerCase(Locale.US);
						if (lowName.contains("ok") || lowName.contains("odnoklassniki") || sLink.toLowerCase(Locale.US).contains("ok.ru")) {
							dfNames.add(sName);
							dfUrls.add(sLink);
						} else if (StreamExtractorHelper.isDailymotionTarget(sName, sLink)) {
							if (!"df server 2".equals(lowName.trim())) {
								df2Names.add("DF Server 2");
								df2Urls.add(sLink);
								otherNames.add(sName);
								otherUrls.add(sLink);
							} else {
								df2Names.add(sName);
								df2Urls.add(sLink);
							}
						} else {
							otherNames.add(sName);
							otherUrls.add(sLink);
						}
					}

					currentEpisodeServerNames.addAll(dfNames);
					currentEpisodeServerUrls.addAll(dfUrls);
					currentEpisodeServerNames.addAll(df2Names);
					currentEpisodeServerUrls.addAll(df2Urls);
					currentEpisodeServerNames.addAll(otherNames);
					currentEpisodeServerUrls.addAll(otherUrls);
				} catch (Exception ignored) {
					setCenterLoadingVisible(false);
					if (btnPlay != null) {
						btnPlay.setEnabled(true);
						btnPlay.setAlpha(1.0f);
					}
					return;
				}

				if (currentEpisodeServerUrls.isEmpty()) {
					setCenterLoadingVisible(false);
					if (btnPlay != null) {
						btnPlay.setEnabled(true);
						btnPlay.setAlpha(1.0f);
					}
					return;
				}

				int targetServerIdx = 0;
				for (int i = 0; i < currentEpisodeServerNames.size(); i++) {
					String name = currentEpisodeServerNames.get(i).toLowerCase();
					if (name.contains("ok") || name.contains("odnoklassniki")) {
						targetServerIdx = i;
						break;
					}
				}

				selectedServerIndex = targetServerIdx;
				String chosenServerName = currentEpisodeServerNames.get(targetServerIdx);
				String chosenServerUrl = currentEpisodeServerUrls.get(targetServerIdx);

				// Kick off stream extraction immediately before non-critical UI/Firebase updates
				extractStream(chosenServerName, chosenServerUrl, savedSeekPosition);

				if (textActionServer != null) {
					textActionServer.setText(formatServerDisplayName(chosenServerName));
				}
				updateDividerProgressBarVisibility();
				syncSeasonTabForCurrentEpisode();
				updateFullscreenPlayerTitle();
				saveWatchHistoryToFirebase(savedSeekPosition, 0, true);
			}
		});
	}

	private void stopHiddenSniffer() {
		isSnifferActive = false;
		activeSnifferEmbedUrl = "";
		if (playerHandler != null && snifferTimeoutRunnable != null) {
			playerHandler.removeCallbacks(snifferTimeoutRunnable);
		}
		View iframeFsBtn = layoutPlayer != null ? layoutPlayer.findViewWithTag("iframe_fs_btn") : null;
		if (iframeFsBtn != null) iframeFsBtn.setVisibility(View.GONE);
		if (hiddenSnifferWebView != null) {
			try {
				hiddenSnifferWebView.removeJavascriptInterface("DfDmBridge");
				hiddenSnifferWebView.stopLoading();
				hiddenSnifferWebView.setVisibility(View.GONE);
				hiddenSnifferWebView.setAlpha(0f);
				hiddenSnifferWebView.loadUrl("about:blank");
			} catch (Exception ignored) {}
		}
	}

	private void extractDailymotionViaWebView(
		final String vidId,
		final String rawTargetUrl,
		final String fallbackEmbed,
		final int seekOnReadyMs,
		final int reqToken
	) {
		runOnUiThread(new Runnable() {
			@Override
			public void run() {
				if (reqToken != extractionRequestToken || isFinishing() || isDestroyed()) return;
				try {
					stopHiddenSniffer();
					isSnifferActive = true;
					final String webFallback = (rawTargetUrl != null && rawTargetUrl.toLowerCase(Locale.US).contains("dongflix-dailymotion"))
						? rawTargetUrl.trim()
						: fallbackEmbed;
					activeSnifferEmbedUrl = webFallback != null ? webFallback : "";
					setCenterLoadingVisible(true);

					if (hiddenSnifferWebView == null && layoutPlayer != null) {
						hiddenSnifferWebView = new WebView(WatchActivity.this);
						FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(1, 1);
						hiddenSnifferWebView.setLayoutParams(lp);
						hiddenSnifferWebView.setAlpha(0f);
						hiddenSnifferWebView.setVisibility(View.INVISIBLE);
						layoutPlayer.addView(hiddenSnifferWebView, 0);
					}
					if (hiddenSnifferWebView == null) {
						showSnifferPlayerInLayout(activeSnifferEmbedUrl);
						return;
					}

					hiddenSnifferWebView.setLayoutParams(new FrameLayout.LayoutParams(1, 1));
					hiddenSnifferWebView.setAlpha(0f);
					hiddenSnifferWebView.setVisibility(View.INVISIBLE);

					WebSettings ws = hiddenSnifferWebView.getSettings();
					ws.setJavaScriptEnabled(true);
					ws.setDomStorageEnabled(true);
					ws.setLoadsImagesAutomatically(false);
					ws.setBlockNetworkImage(true);
					ws.setUserAgentString(WebSettings.getDefaultUserAgent(WatchActivity.this));

					try {
						android.webkit.CookieManager cm = android.webkit.CookieManager.getInstance();
						cm.setAcceptCookie(true);
						if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
							cm.setAcceptThirdPartyCookies(hiddenSnifferWebView, true);
						}
					} catch (Exception ignored) {}

					final String safeId = vidId.replaceAll("[^a-zA-Z0-9_-]", "");
					final String extractorUrl = "https://geo.dailymotion.com/__df_dm_extract.html";
					final String html = "<!doctype html><html><head><meta charset='utf-8'></head><body><script>"
						+ "(async function(){"
						+ "try{"
						+ "var id='" + safeId + "';"
						+ "var u1='https://www.dailymotion.com/player/metadata/video/'+encodeURIComponent(id)+'?embedder=https%3A%2F%2Fgeo.dailymotion.com%2F&app=com.dailymotion.neon&client_type=website';"
						+ "var r1=await fetch(u1,{credentials:'include'});"
						+ "var meta=r1.ok?await r1.json():null;"
						+ "if(!meta||!meta.qualities){"
						+ "var r1b=await fetch('https://www.dailymotion.com/player/metadata/video/'+encodeURIComponent(id),{credentials:'include'});"
						+ "if(r1b.ok)meta=await r1b.json();"
						+ "}"
						+ "if(!meta){DfDmBridge.onError('meta_empty');return;}"
						+ "if(meta.error&&!meta.qualities){DfDmBridge.onError('dm_err_'+(meta.error.code||meta.error.status_code||'deleted'));return;}"
						+ "var mUrl='';"
						+ "var autoArr=meta.qualities&&meta.qualities.auto;"
						+ "if(autoArr&&autoArr.length){for(var i=0;i<autoArr.length;i++){if(autoArr[i]&&autoArr[i].url){mUrl=autoArr[i].url;break;}}}"
						+ "if(!mUrl){DfDmBridge.onError('no_master');return;}"
						+ "var r2=await fetch(mUrl,{credentials:'include'});"
						+ "if(!r2.ok){DfDmBridge.onError('master_'+r2.status);return;}"
						+ "var txt=await r2.text();"
						+ "if(!txt||txt.indexOf('#EXTM3U')===-1){DfDmBridge.onError('bad_m3u8');return;}"
						+ "DfDmBridge.onMaster(mUrl,txt);"
						+ "}catch(e){DfDmBridge.onError(String(e));}"
						+ "})();"
						+ "</script></body></html>";

					hiddenSnifferWebView.removeJavascriptInterface("DfDmBridge");
					hiddenSnifferWebView.addJavascriptInterface(new Object() {
						@android.webkit.JavascriptInterface
						public void onMaster(final String masterUrl, final String m3u8Text) {
							runOnUiThread(new Runnable() {
								@Override
								public void run() {
									if (reqToken != extractionRequestToken || !isSnifferActive || isFinishing() || isDestroyed()) return;
									String dmCookie = "";
									try {
										String c = android.webkit.CookieManager.getInstance().getCookie("https://www.dailymotion.com");
										if (c != null) dmCookie = c;
									} catch (Exception ignored) {}
									ArrayList<String> builtNames = new ArrayList<>();
									ArrayList<String> builtUrls = new ArrayList<>();
									boolean ok = StreamExtractorHelper.buildDailymotionStreamsFromMaster(
										safeId, rawTargetUrl, masterUrl, m3u8Text, dmCookie, builtNames, builtUrls
									);
									stopHiddenSniffer();
									if (ok && !builtUrls.isEmpty()) {
										currentStreamReferer = "https://geo.dailymotion.com/";
										if (!dmCookie.isEmpty()) dmSessionCookie = dmCookie;
										qualityNames.clear();
										qualityUrls.clear();
										qualityNames.addAll(builtNames);
										qualityUrls.addAll(builtUrls);
										chooseInitialQualityAndPlay(seekOnReadyMs, reqToken);
									} else {
										showSnifferPlayerInLayout(activeSnifferEmbedUrl.isEmpty() ? webFallback : activeSnifferEmbedUrl);
									}
								}
							});
						}

						@android.webkit.JavascriptInterface
						public void onError(final String reason) {
							runOnUiThread(new Runnable() {
								@Override
								public void run() {
									if (reqToken != extractionRequestToken || !isSnifferActive || isFinishing() || isDestroyed()) return;
									String fb = activeSnifferEmbedUrl.isEmpty() ? webFallback : activeSnifferEmbedUrl;
									stopHiddenSniffer();
									if (reason != null && (reason.contains("DM002") || reason.contains("410"))) {
										setCenterLoadingVisible(false);
										DongflixToast.show(WatchActivity.this, "Video Dailymotion sudah tidak tersedia");
									} else if (fb != null && !fb.isEmpty()) {
										showSnifferPlayerInLayout(fb);
									} else {
										setCenterLoadingVisible(false);
									}
								}
							});
						}
					}, "DfDmBridge");

					hiddenSnifferWebView.setWebChromeClient(new WebChromeClient());
					hiddenSnifferWebView.setWebViewClient(new WebViewClient() {
						@Override
						public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
							if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && request != null && request.getUrl() != null) {
								if (extractorUrl.equals(request.getUrl().toString())) {
									try {
										Map<String, String> rh = new HashMap<>();
										rh.put("Cache-Control", "no-store");
										return new WebResourceResponse(
											"text/html",
											"UTF-8",
											200,
											"OK",
											rh,
											new java.io.ByteArrayInputStream(html.getBytes("UTF-8"))
										);
									} catch (Exception ignored) {}
								}
							}
							return super.shouldInterceptRequest(view, request);
						}
					});

					if (playerHandler != null) {
						snifferTimeoutRunnable = new Runnable() {
							@Override
							public void run() {
								if (reqToken == extractionRequestToken && isSnifferActive && !isFinishing() && !isDestroyed()) {
									String fb = activeSnifferEmbedUrl.isEmpty() ? webFallback : activeSnifferEmbedUrl;
									stopHiddenSniffer();
									if (fb != null && !fb.isEmpty()) {
										showSnifferPlayerInLayout(fb);
									} else {
										setCenterLoadingVisible(false);
									}
								}
							}
						};
						playerHandler.postDelayed(snifferTimeoutRunnable, 8000L);
					}

					hiddenSnifferWebView.loadUrl(extractorUrl);
				} catch (Exception e) {
					showSnifferPlayerInLayout(fallbackEmbed);
				}
			}
		});
	}

	private void sniffStreamForPlayer(final String embedUrl, final int seekOnReadyMs, final int reqToken) {
		runOnUiThread(new Runnable() {
			@Override
			public void run() {
				if (reqToken != extractionRequestToken || isFinishing() || isDestroyed()) return;
				try {
					stopHiddenSniffer();
					isSnifferActive = true;
					activeSnifferEmbedUrl = embedUrl != null ? embedUrl.trim() : "";
					setCenterLoadingVisible(true);

					if (hiddenSnifferWebView == null && layoutPlayer != null) {
						hiddenSnifferWebView = new WebView(WatchActivity.this);
						FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(1, 1);
						hiddenSnifferWebView.setLayoutParams(lp);
						hiddenSnifferWebView.setAlpha(0f);
						hiddenSnifferWebView.setVisibility(View.INVISIBLE);
						layoutPlayer.addView(hiddenSnifferWebView, 0);
					}

					if (hiddenSnifferWebView != null) {
						hiddenSnifferWebView.setLayoutParams(new FrameLayout.LayoutParams(1, 1));
						hiddenSnifferWebView.setAlpha(0f);
						hiddenSnifferWebView.setVisibility(View.INVISIBLE);

						WebSettings ws = hiddenSnifferWebView.getSettings();
						ws.setJavaScriptEnabled(true);
						ws.setDomStorageEnabled(true);
						ws.setMediaPlaybackRequiresUserGesture(false);
						ws.setLoadsImagesAutomatically(false);
						ws.setBlockNetworkImage(true);
						ws.setUserAgentString("Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36");

						hiddenSnifferWebView.setWebChromeClient(new WebChromeClient());
						hiddenSnifferWebView.setWebViewClient(new WebViewClient() {
							@Override
							public void onPageFinished(WebView view, String url) {
								super.onPageFinished(view, url);
								if (reqToken == extractionRequestToken && isSnifferActive && view != null) {
									view.evaluateJavascript(
										"(function(){try{var p=document.querySelector('[class*=\"play\"],button,video');if(p){if(p.tagName==='VIDEO'){p.muted=true;p.play().catch(function(){});}else{p.click();}}}catch(e){}})();",
										null
									);
								}
							}

							@Override
							public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
								if (reqToken == extractionRequestToken && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && request != null && request.getUrl() != null) {
									final String reqUrl = request.getUrl().toString();
									String low = reqUrl.toLowerCase(Locale.US);
									boolean isSegment = low.endsWith(".ts") || low.contains(".ts?")
										|| low.endsWith(".m4s") || low.contains(".m4s?")
										|| low.contains("/seg-") || low.contains("fragment");
									if (!isSegment && (low.contains(".m3u8") || low.contains(".mp4") || low.contains("okcdn.ru"))
										&& !low.contains("ads") && !low.contains("analytics") && !low.contains("tracker")) {
										runOnUiThread(new Runnable() {
											@Override
											public void run() {
												if (reqToken == extractionRequestToken && isSnifferActive) {
													String fallbackEmbed = activeSnifferEmbedUrl;
													isSnifferActive = false;
													if (playerHandler != null && snifferTimeoutRunnable != null) {
														playerHandler.removeCallbacks(snifferTimeoutRunnable);
													}
													isPlayingSniffedMedia = true;
													activeSnifferEmbedUrl = fallbackEmbed;
													qualityNames.clear();
													qualityUrls.clear();
													qualityNames.add(StreamExtractorHelper.normalizeResolutionToP(reqUrl));
													qualityUrls.add(reqUrl);
													selectedQualityIndex = 0;
													updateQualityBadgeText();
													playVideoUrl(reqUrl, seekOnReadyMs);
												}
											}
										});
									} else if (low.contains(".png") || low.contains(".jpg") || low.contains(".jpeg")
										|| low.contains(".gif") || low.contains(".webp") || low.contains(".svg")
										|| low.contains(".woff") || low.contains(".ttf")
										|| low.contains("doubleclick") || low.contains("googlesyndication")
										|| low.contains("analytics") || low.contains("facebook.net")) {
										return new WebResourceResponse("text/plain", "utf-8", new java.io.ByteArrayInputStream(new byte[0]));
									}
								}
								return super.shouldInterceptRequest(view, request);
							}
						});

						if (playerHandler != null) {
							snifferTimeoutRunnable = new Runnable() {
								@Override
								public void run() {
									if (reqToken == extractionRequestToken && isSnifferActive) {
										String targetEmbed = activeSnifferEmbedUrl;
										if (!targetEmbed.isEmpty()) {
											showSnifferPlayerInLayout(targetEmbed);
										} else {
											stopHiddenSniffer();
											reloadCurrentServerAfterStreamFailure();
										}
									}
								}
							};
							playerHandler.postDelayed(snifferTimeoutRunnable, 7000L);
						}

						Map<String, String> extraHeaders = new HashMap<>();
						extraHeaders.put("Referer", currentStreamReferer.isEmpty() ? "https://geo.dailymotion.com/" : currentStreamReferer);
						hiddenSnifferWebView.loadUrl(embedUrl, extraHeaders);
					}
				} catch (Exception e) {
					reloadCurrentServerAfterStreamFailure();
				}
			}
		});
	}

	public void playVideoUrl(final String rawUrl, final int targetSeek) {
		if (rawUrl == null || rawUrl.trim().isEmpty()) {
			reloadCurrentServerAfterStreamFailure();
			return;
		}

		View iframeFsBtn = layoutPlayer != null ? layoutPlayer.findViewWithTag("iframe_fs_btn") : null;
		if (iframeFsBtn != null) iframeFsBtn.setVisibility(View.GONE);

		if (hiddenSnifferWebView != null && hiddenSnifferWebView.getVisibility() == View.VISIBLE) {
			try {
				hiddenSnifferWebView.stopLoading();
				hiddenSnifferWebView.setVisibility(View.GONE);
				hiddenSnifferWebView.setAlpha(0f);
				hiddenSnifferWebView.loadUrl("about:blank");
			} catch (Exception ignored) {}
		}

		if (playerTextureView != null) {
			playerTextureView.setVisibility(View.VISIBLE);
		}
		if (playerControlsOverlay != null) {
			playerControlsOverlay.setVisibility(View.VISIBLE);
		}

		String normalized = rawUrl.trim();
		if (normalized.startsWith("Https://")) {
			normalized = "https://" + normalized.substring(8);
		} else if (normalized.startsWith("Http://")) {
			normalized = "http://" + normalized.substring(7);
		}
		final String cleanUrl = normalized;
		currentPlayingUrl = cleanUrl;
		savedSeekPosition = targetSeek;
		final int playToken = extractionRequestToken;
		final int sessionToken = ++playbackSessionToken;

		runOnUiThread(new Runnable() {
			@Override
			public void run() {
				if (playToken != extractionRequestToken || sessionToken != playbackSessionToken || isFinishing() || isDestroyed()) return;
				updateDividerProgressBarVisibility();
				waitingForPlaybackStart = true;
				setCenterLoadingVisible(true);
				if (btnPlay != null) {
					btnPlay.setEnabled(false);
					btnPlay.setAlpha(0.5f);
				}

				if (playerHandler != null) {
					if (progressLoop != null) playerHandler.removeCallbacks(progressLoop);
					if (autoDowngradeRunnable != null) playerHandler.removeCallbacks(autoDowngradeRunnable);
					if (prepareWatchdogRunnable != null) playerHandler.removeCallbacks(prepareWatchdogRunnable);
				}

				try {
					lastPlayPosValue = -1;
					lastPlayPosChangeMs = System.currentTimeMillis();
					lastStallTickMs = 0L;

					// Reuse existing ExoPlayer instance across episode & resolution switches for instant playback
					DongflixExoPlayer mpInstance = mediaPlayer;
					if (mpInstance == null) {
						mpInstance = new DongflixExoPlayer(WatchActivity.this);
						mediaPlayer = mpInstance;
					} else {
						mpInstance.setOnErrorListener(null);
						mpInstance.setOnPreparedListener(null);
						mpInstance.setOnInfoListener(null);
						mpInstance.setOnBufferingUpdateListener(null);
						mpInstance.setOnVideoSizeChangedListener(null);
						mpInstance.setOnCompletionListener(null);
					}

					if (playerTextureView != null && playerTextureView.isAvailable()) {
						SurfaceTexture st = playerTextureView.getSurfaceTexture();
						if (st != null) {
							if (playerSurface == null || !playerSurface.isValid()) {
								playerSurface = new Surface(st);
							}
							mpInstance.setSurface(playerSurface);
						}
					} else if (playerSurface != null && playerSurface.isValid()) {
						mpInstance.setSurface(playerSurface);
					}

					final Map<String, String> headers = new HashMap<>();
					headers.put("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36");

					if (cleanUrl.contains("ok.ru") || cleanUrl.contains("odnoklassniki") || cleanUrl.contains("okcdn")) {
						headers.put("Referer", "https://ok.ru/");
					} else if (cleanUrl.contains("dailymotion") || cleanUrl.contains("dmcdn") || cleanUrl.contains("/dm_hls/")
						|| (currentStreamReferer != null && currentStreamReferer.contains("dailymotion"))) {
						headers.put("Referer", "https://geo.dailymotion.com/");
						headers.put("Origin", "https://geo.dailymotion.com");
						if (dmSessionCookie != null && !dmSessionCookie.isEmpty()) {
							headers.put("Cookie", dmSessionCookie);
						}
					} else if (cleanUrl.contains("rumble")) {
						headers.put("Referer", "https://rumble.com/");
					} else if (cleanUrl.contains("odysee") || cleanUrl.contains("odycdn")) {
						headers.put("Referer", "https://odysee.com/");
					} else if (currentStreamReferer != null && !currentStreamReferer.isEmpty()) {
						headers.put("Referer", currentStreamReferer);
					}

					headers.put("Accept", "*/*");
					mpInstance.setAudioStreamType(AudioManager.STREAM_MUSIC);
					if (cleanUrl.startsWith("/") || cleanUrl.startsWith("file://")) {
						String filePath = cleanUrl.startsWith("file://") ? cleanUrl.substring(7) : cleanUrl;
						mpInstance.setDataSource(WatchActivity.this, Uri.fromFile(new java.io.File(filePath)), headers);
					} else {
						mpInstance.setDataSource(WatchActivity.this, Uri.parse(cleanUrl), headers);
					}
					if (savedSeekPosition > 0) {
						mpInstance.setStartPositionMs(savedSeekPosition);
					}

					mpInstance.setOnVideoSizeChangedListener(new DongflixExoPlayer.OnVideoSizeChangedListener() {
						@Override
						public void onVideoSizeChanged(DongflixExoPlayer mp, int width, int height) {
							if (playToken != extractionRequestToken || sessionToken != playbackSessionToken) return;
							if (width > 0 && height > 0) {
								currentVideoWidth = width;
								currentVideoHeight = height;
								adjustVideoAspectRatio();
							}
						}
					});

					DongflixPlayerManager.getInstance().lastBufferPercent = 0;
					attachBufferingListenerToPlayer(mpInstance);

					mpInstance.setOnInfoListener(new DongflixExoPlayer.OnInfoListener() {
						@Override
						public boolean onInfo(DongflixExoPlayer mp, int what, int extra) {
							if (playToken != extractionRequestToken || sessionToken != playbackSessionToken) return false;
							if (what == MediaPlayer.MEDIA_INFO_BUFFERING_START) {
								setCenterLoadingVisible(true);
								if (btnPlay != null) {
									btnPlay.setEnabled(false);
									btnPlay.setAlpha(0.5f);
								}
								if (playerHandler != null && autoDowngradeRunnable != null && isAutoQualityMode && !hasAutoDowngradedCurrentStream) {
									playerHandler.removeCallbacks(autoDowngradeRunnable);
									playerHandler.postDelayed(autoDowngradeRunnable, 9000);
								}
							} else if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
								if (playerHandler != null && autoDowngradeRunnable != null) {
									playerHandler.removeCallbacks(autoDowngradeRunnable);
								}
								waitingForPlaybackStart = false;
								setCenterLoadingVisible(false);
								if (btnPlay != null) {
									btnPlay.setEnabled(true);
									btnPlay.setAlpha(1.0f);
								}
							} else if (what == MediaPlayer.MEDIA_INFO_BUFFERING_END) {
								if (playerHandler != null && autoDowngradeRunnable != null) {
									playerHandler.removeCallbacks(autoDowngradeRunnable);
								}
								if (!waitingForPlaybackStart) {
									setCenterLoadingVisible(false);
									if (btnPlay != null) {
										btnPlay.setEnabled(true);
										btnPlay.setAlpha(1.0f);
									}
								}
							}
							return false;
						}
					});

					mpInstance.setOnPreparedListener(new DongflixExoPlayer.OnPreparedListener() {
						@Override
						public void onPrepared(DongflixExoPlayer mp) {
							if (playToken != extractionRequestToken || sessionToken != playbackSessionToken || isFinishing() || isDestroyed()) return;
							isPlayingSniffedMedia = false;
							hasRetriedExpiredStream = false;
							streamRetryCount = 0;
							if (playerHandler != null && autoDowngradeRunnable != null) {
								playerHandler.removeCallbacks(autoDowngradeRunnable);
							}
							if (playerHandler != null && prepareWatchdogRunnable != null) {
								playerHandler.removeCallbacks(prepareWatchdogRunnable);
							}
							updateQualityBadgeText();
							if (btnPlay != null) {
								btnPlay.setEnabled(true);
								btnPlay.setAlpha(1.0f);
								btnPlay.setImageResource(R.drawable.ic_player_pause);
							}

							if (playerTextureView != null && playerTextureView.isAvailable() && playerSurface == null) {
								playerSurface = new Surface(playerTextureView.getSurfaceTexture());
								mp.setSurface(playerSurface);
							}

							int vw = mp.getVideoWidth();
							int vh = mp.getVideoHeight();
							if (vw > 0 && vh > 0) {
								currentVideoWidth = vw;
								currentVideoHeight = vh;
								adjustVideoAspectRatio();
							}

							int duration = mp.getDuration();
							if (duration > 0 && textDurationMeta != null) {
								long mins = Math.max(1L, Math.round(duration / 60000.0));
								detailDurationText = mins + " menit";
								textDurationMeta.setText(detailDurationText);
							}
							if (playerSeekBar != null) playerSeekBar.setMax(duration);

							savedSeekPosition = 0;
							mp.start();
							hasVideoRenderedOnce = true;
							updatePlayerContainerBackground();
							lastVideoFrameRenderMs = 0L;
							lastProgressAdvanceMs = System.currentTimeMillis();
							lastObservedProgressMs = mp.getCurrentPosition();
							if (isMinimizedToMiniPlayer) {
								DongflixPlayerManager.getInstance().onBackgroundPlayerPrepared(mp, currentPlayingUrl);
								mediaPlayer = null;
							}
							if (playerHandler != null) {
								playerHandler.postDelayed(new Runnable() {
									@Override public void run() {
										if (playToken == extractionRequestToken && !isFinishing() && !isDestroyed()) {
											preExtractNextEpisode();
										}
									}
								}, 3000L);
							}
							lastAmbientSampleMs = 0L;
							sampleAmbientColorsFromTextureView();
							incrementEpisodeViewCount();

							if (!hasRewardedWatchExp) {
								hasRewardedWatchExp = true;
								addExpToCurrentUser(100L + new java.util.Random().nextInt(100));
							}

							float targetSpeed = isHolding2xSpeed ? 2.0f : currentPlaybackSpeed;
							if (targetSpeed != 1.0f) {
								applyPlaybackSpeedValue(targetSpeed);
							}

							if (playerHandler != null && progressLoop != null) {
								playerHandler.removeCallbacks(progressLoop);
								playerHandler.post(progressLoop);
							}
							updateEpisodeNavButtons();
							resetControlsTimer();
						}
					});

					mpInstance.setOnErrorListener(new DongflixExoPlayer.OnErrorListener() {
						@Override
						public boolean onError(DongflixExoPlayer mp, int what, int extra) {
							if (playToken != extractionRequestToken || sessionToken != playbackSessionToken || isFinishing() || isDestroyed()) return true;
							if (playerHandler != null && autoDowngradeRunnable != null) {
								playerHandler.removeCallbacks(autoDowngradeRunnable);
							}
							if (playerHandler != null && prepareWatchdogRunnable != null) {
								playerHandler.removeCallbacks(prepareWatchdogRunnable);
							}
							if (cleanUrl.contains("ipfs.io/ipfs/")) {
								String altIpfs = cleanUrl.replace("https://ipfs.io/ipfs/", "https://dweb.link/ipfs/");
								playVideoUrl(altIpfs, savedSeekPosition);
								return true;
							}
							reloadCurrentServerAfterStreamFailure();
							return true;
						}
					});

					mpInstance.setOnCompletionListener(new DongflixExoPlayer.OnCompletionListener() {
						@Override
						public void onCompletion(DongflixExoPlayer mp) {
							if (playToken != extractionRequestToken || sessionToken != playbackSessionToken || isFinishing() || isDestroyed()) return;
							waitingForPlaybackStart = false;
							setCenterLoadingVisible(false);
							if (isAutoSkipNextEnabled() && !isOfflineLocalPlayback() && episodeList != null && !episodeList.isEmpty()) {
								int nextIdx = findNextChronologicalEpisodeIndex();
								if (nextIdx >= 0 && nextIdx < episodeList.size()) {
									DongflixToast.show(WatchActivity.this, "Memutar episode berikutnya...");
									playEpisodeByIndex(nextIdx, 0);
									return;
								}
							}
							try { mp.pause(); } catch (Exception ignored) {}
							if (btnPlay != null) {
								btnPlay.setEnabled(true);
								btnPlay.setAlpha(1.0f);
								btnPlay.setImageResource(R.drawable.ic_player_play);
							}
							updateKeepScreenOnState(false);
							showControls();
						}
					});

					mpInstance.prepareAsync();

					if (playerHandler == null) {
						playerHandler = new Handler(Looper.getMainLooper());
					}
					if (prepareWatchdogRunnable != null) {
						playerHandler.removeCallbacks(prepareWatchdogRunnable);
					}
					prepareWatchdogRunnable = new Runnable() {
						@Override
						public void run() {
							if (playToken != extractionRequestToken || sessionToken != playbackSessionToken || isFinishing() || isDestroyed()) return;
							if (mediaPlayer != null) {
								try {
									if (mediaPlayer.isPlaying()) return;
								} catch (Exception ignored) {}
							}
							reloadCurrentServerAfterStreamFailure();
						}
					};
					playerHandler.postDelayed(prepareWatchdogRunnable, 10000L);

				} catch (Exception e) {
					if (playToken != extractionRequestToken || sessionToken != playbackSessionToken) return;
					reloadCurrentServerAfterStreamFailure();
				}
			}
		});
	}

	private void applyWatchMainColumnInsets() {
		if (watchMainColumnView == null) watchMainColumnView = findViewById(R.id.watchMainColumn);
		if (watchMainColumnView == null) return;
		if (isFullscreen) {
			watchMainColumnView.setPadding(0, 0, 0, 0);
		} else {
			int topPad = cachedStatusBarInsetPx > 0 ? cachedStatusBarInsetPx : defaultPortraitStatusBarPx;
			watchMainColumnView.setPadding(0, topPad, 0, cachedNavBarInsetPx);
		}
	}

	private void applyFullscreenSystemUi(boolean fullscreen) {
		Window window = getWindow();
		WindowCompat.setDecorFitsSystemWindows(window, false);
		int portraitBg = Color.parseColor("#0B0C10");
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
			window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			window.setStatusBarColor(Color.TRANSPARENT);
			window.setNavigationBarColor(fullscreen ? Color.TRANSPARENT : portraitBg);
		}
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
			window.setNavigationBarContrastEnforced(false);
		}
		window.setBackgroundDrawable(new ColorDrawable(fullscreen ? Color.BLACK : portraitBg));
		View decorView = window.getDecorView();
		if (fullscreen) {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
				WindowManager.LayoutParams lp = window.getAttributes();
				lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
				window.setAttributes(lp);
			}
			window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
				WindowInsetsControllerCompat ctrl = WindowCompat.getInsetsController(window, decorView);
				if (ctrl != null) {
					ctrl.hide(WindowInsetsCompat.Type.systemBars());
					ctrl.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
				}
			} else {
				decorView.setSystemUiVisibility(
					View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
					| View.SYSTEM_UI_FLAG_LAYOUT_STABLE
					| View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
					| View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
					| View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
					| View.SYSTEM_UI_FLAG_FULLSCREEN
				);
			}
		} else {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
				WindowManager.LayoutParams lp = window.getAttributes();
				lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
				window.setAttributes(lp);
			}
			window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
				WindowInsetsControllerCompat ctrl = WindowCompat.getInsetsController(window, decorView);
				if (ctrl != null) {
					ctrl.show(WindowInsetsCompat.Type.systemBars());
				}
			} else {
				decorView.setSystemUiVisibility(
					View.SYSTEM_UI_FLAG_LAYOUT_STABLE
					| View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
					| View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
				);
			}
		}
		applyWatchMainColumnInsets();
		if (rootWatchView != null) {
			androidx.core.view.ViewCompat.requestApplyInsets(rootWatchView);
		}
		if (!fullscreen && watchMainColumnView != null) {
			Runnable ensurePortraitInsets = new Runnable() {
				@Override
				public void run() {
					if (isFinishing() || isDestroyed() || isFullscreen) return;
					int bg = Color.parseColor("#0B0C10");
					Window w = getWindow();
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
						w.setStatusBarColor(Color.TRANSPARENT);
						w.setNavigationBarColor(bg);
					}
					w.setBackgroundDrawable(new ColorDrawable(bg));
					w.getDecorView().setBackgroundColor(bg);
					if (rootWatchView != null) {
						rootWatchView.setBackgroundColor(bg);
					}
					applyWatchMainColumnInsets();
					updateCinemaGradientDrawables(ambientPrimaryColor, ambientSecondaryColor);
					if (rootWatchView != null) {
						androidx.core.view.ViewCompat.requestApplyInsets(rootWatchView);
					}
				}
			};
			watchMainColumnView.postDelayed(ensurePortraitInsets, 160L);
			watchMainColumnView.postDelayed(ensurePortraitInsets, 420L);
		}
	}

	private void showFirstFullscreenTutorialIfNeeded() {
		if (layoutPlayer == null || isFinishing() || isDestroyed()) return;
		android.content.SharedPreferences prefs = getSharedPreferences("dongflix_prefs", MODE_PRIVATE);
		if (prefs.getBoolean("fullscreen_tutorial_shown", false)) return;
		prefs.edit().putBoolean("fullscreen_tutorial_shown", true).apply();

		View existing = layoutPlayer.findViewWithTag("FULLSCREEN_TUTORIAL_OVERLAY");
		if (existing != null) return;

		final boolean wasPlaying;
		boolean playing = false;
		DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		mgr.cachedDetailSlug = currentSlug;
		mgr.cachedDetailTitle = detailTitle;
		mgr.cachedDetailCover = detailCover;
		mgr.cachedDetailSynopsis = detailSynopsis;
		mgr.cachedDetailGenres = detailAllGenres;
		mgr.cachedDetailStatus = detailStatus;
		mgr.cachedDetailYear = detailYear;
		if (episodeList != null && !episodeList.isEmpty()) {
			mgr.cachedEpisodeList = new ArrayList<>(episodeList);
		}
		if (mediaPlayer != null) {
			try {
				if (mediaPlayer.isPlaying()) {
					playing = true;
					mediaPlayer.pause();
				}
			} catch (Exception ignored) {}
		}
		wasPlaying = playing;

		final float d = getResources().getDisplayMetrics().density;
		if (playerControlsOverlay != null) {
			playerControlsOverlay.setVisibility(View.VISIBLE);
			areControlsVisible = true;
		}
		if (playerHandler != null && hideControlsRunnable != null) {
			playerHandler.removeCallbacks(hideControlsRunnable);
		}

		final ArrayList<View> targetViews = new ArrayList<>();
		final ArrayList<String> targetTitles = new ArrayList<>();
		final ArrayList<String> targetDescs = new ArrayList<>();

		Object[][] candidates = new Object[][]{
			{btnLock, "Kunci Layar", "Kunci sentuhan layar agar tidak tersentuh tanpa sengaja saat menonton."},
			{btnFullscreenEpisodes, "Daftar Episode", "Pilih atau ganti episode lain dengan cepat tanpa keluar layar penuh."},
			{btnSettings, "Pengaturan Pemutar", "Atur kecepatan putar dan preferensi pemutar lainnya."},
			{btnQuality, "Kualitas Video", "Pilih resolusi video yang sesuai dengan kecepatan internetmu."},
			{btnFill, "Mode Layar (Fill)", "Sesuaikan rasio tampilan video agar pas atau penuh di layar."},
			{btnPlay, "Putar / Jeda", "Ketuk untuk menjeda atau melanjutkan video."},
			{playerSeekBar, "Garis Waktu", "Geser untuk melompat ke bagian video yang diinginkan."},
			{layoutPlayer, "Ketuk 2x Kiri / Kanan", "Ketuk dua kali sisi kiri layar untuk mundur 10 detik, atau sisi kanan untuk maju 10 detik."},
			{layoutPlayer, "Tahan Layar (Pendam)", "Tekan dan tahan layar di mana saja untuk mempercepat pemutaran 2x sementara."},
			{layoutPlayer, "Geser Kiri & Kanan", "Geser atas/bawah di sisi kiri untuk kecerahan layar, dan di sisi kanan untuk volume suara."}
		};
		for (Object[] c : candidates) {
			View tv = (View) c[0];
			if (tv != null && tv.getVisibility() == View.VISIBLE) {
				targetViews.add(tv);
				targetTitles.add((String) c[1]);
				targetDescs.add((String) c[2]);
			}
		}
		if (targetViews.isEmpty()) {
			if (wasPlaying && mediaPlayer != null) {
				try { mediaPlayer.start(); } catch (Exception ignored) {}
			}
			return;
		}

		final int[] stepIdx = new int[]{0};
		final android.graphics.RectF holeRect = new android.graphics.RectF();

		final FrameLayout overlay = new FrameLayout(this);
		overlay.setTag("FULLSCREEN_TUTORIAL_OVERLAY");
		overlay.setClickable(true);
		overlay.setFocusable(true);

		final View spotlightCanvas = new View(this) {
			private final android.graphics.Paint scrimPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
			private final android.graphics.Paint clearPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
			private final android.graphics.Paint ringPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
			{
				setLayerType(View.LAYER_TYPE_SOFTWARE, null);
				scrimPaint.setColor(Color.parseColor("#CC05070B"));
				clearPaint.setXfermode(new android.graphics.PorterDuffXfermode(PorterDuff.Mode.CLEAR));
				ringPaint.setStyle(android.graphics.Paint.Style.STROKE);
				ringPaint.setStrokeWidth(2.2f * d);
				ringPaint.setColor(Color.parseColor("#38BDF8"));
			}
			@Override protected void onDraw(android.graphics.Canvas canvas) {
				super.onDraw(canvas);
				canvas.drawRect(0, 0, getWidth(), getHeight(), scrimPaint);
				if (!holeRect.isEmpty()) {
					float rad = Math.min(holeRect.height() / 2f, 16f * d);
					canvas.drawRoundRect(holeRect, rad, rad, clearPaint);
					canvas.drawRoundRect(holeRect, rad, rad, ringPaint);
				}
			}
		};
		overlay.addView(spotlightCanvas, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

		final LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.VERTICAL);
		card.setPadding((int) (18 * d), (int) (14 * d), (int) (18 * d), (int) (14 * d));
		GradientDrawable cardBg = new GradientDrawable();
		cardBg.setColor(Color.parseColor("#F5141822"));
		cardBg.setCornerRadius(16 * d);
		cardBg.setStroke(Math.max(1, (int) (1 * d)), Color.parseColor("#2AFFFFFF"));
		card.setBackground(cardBg);

		LinearLayout topRow = new LinearLayout(this);
		topRow.setOrientation(LinearLayout.HORIZONTAL);
		topRow.setGravity(Gravity.CENTER_VERTICAL);
		final TextView tvStepBadge = new TextView(this);
		tvStepBadge.setTextColor(Color.parseColor("#38BDF8"));
		tvStepBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
		tvStepBadge.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		tvStepBadge.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));
		GradientDrawable sbBg = new GradientDrawable();
		sbBg.setColor(Color.parseColor("#1E293B"));
		sbBg.setCornerRadius(99 * d);
		tvStepBadge.setBackground(sbBg);
		topRow.addView(tvStepBadge);

		View spTop = new View(this);
		spTop.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
		topRow.addView(spTop);

		TextView btnSkip = new TextView(this);
		btnSkip.setText("Lewati");
		btnSkip.setTextColor(Color.parseColor("#94A3B8"));
		btnSkip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		btnSkip.setTypeface(FontHelper.getMedium(this));
		btnSkip.setPadding((int) (8 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
		topRow.addView(btnSkip);
		card.addView(topRow);

		final TextView tvTitle = new TextView(this);
		tvTitle.setTextColor(Color.WHITE);
		tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
		tvTitle.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		LinearLayout.LayoutParams ttLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		ttLp.topMargin = (int) (8 * d);
		tvTitle.setLayoutParams(ttLp);
		card.addView(tvTitle);

		final TextView tvDesc = new TextView(this);
		tvDesc.setTextColor(Color.parseColor("#CBD5E1"));
		tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
		tvDesc.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		LinearLayout.LayoutParams tdLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		tdLp.topMargin = (int) (4 * d);
		tdLp.bottomMargin = (int) (12 * d);
		tvDesc.setLayoutParams(tdLp);
		card.addView(tvDesc);

		final TextView btnNext = new TextView(this);
		btnNext.setText("Lanjut");
		btnNext.setTextColor(Color.WHITE);
		btnNext.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		btnNext.setTypeface(FontHelper.getBold(this), Typeface.BOLD);
		btnNext.setGravity(Gravity.CENTER);
		btnNext.setPadding((int) (16 * d), (int) (9 * d), (int) (16 * d), (int) (9 * d));
		GradientDrawable okBg = new GradientDrawable();
		okBg.setColor(ThemeAccentHelper.getPrimaryColor(this));
		okBg.setCornerRadius(999f);
		btnNext.setBackground(okBg);
		card.addView(btnNext);

		final FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams((int) (300 * d), ViewGroup.LayoutParams.WRAP_CONTENT);
		overlay.addView(card, cardLp);

		final Runnable finishTour = new Runnable() {
			@Override public void run() {
				if (layoutPlayer != null) layoutPlayer.removeView(overlay);
				if (wasPlaying && mediaPlayer != null) {
					try { mediaPlayer.start(); } catch (Exception ignored) {}
				}
				resetControlsTimer();
			}
		};

		final Runnable renderStep = new Runnable() {
			@Override public void run() {
				int idx = stepIdx[0];
				if (idx < 0 || idx >= targetViews.size()) {
					finishTour.run();
					return;
				}
				View target = targetViews.get(idx);
				tvStepBadge.setText((idx + 1) + " / " + targetViews.size());
				tvTitle.setText(targetTitles.get(idx));
				tvDesc.setText(targetDescs.get(idx));
				btnNext.setText(idx == targetViews.size() - 1 ? "Selesai" : "Lanjut");

				int[] ovLoc = new int[2];
				int[] tgLoc = new int[2];
				overlay.getLocationOnScreen(ovLoc);
				target.getLocationOnScreen(tgLoc);
				float pad = 8f * d;
				float left, top, right, bottom;
				if (target == layoutPlayer) {
					float w = Math.max(1f, overlay.getWidth());
					float h = Math.max(1f, overlay.getHeight());
					left = w * 0.22f;
					top = h * 0.26f;
					right = w * 0.78f;
					bottom = h * 0.70f;
				} else {
					left = (tgLoc[0] - ovLoc[0]) - pad;
					top = (tgLoc[1] - ovLoc[1]) - pad;
					right = left + target.getWidth() + pad * 2f;
					bottom = top + target.getHeight() + pad * 2f;
				}
				holeRect.set(left, top, right, bottom);
				spotlightCanvas.invalidate();

				int ovW = Math.max(1, overlay.getWidth());
				int ovH = Math.max(1, overlay.getHeight());
				int cardW = (int) (300 * d);
				int marginSide = (int) (16 * d);
				int targetCenterX = Math.round((left + right) / 2f);
				int cLeft = Math.max(marginSide, Math.min(ovW - cardW - marginSide, targetCenterX - cardW / 2));
				boolean showBelow = top < ovH * 0.48f;
				cardLp.leftMargin = cLeft;
				if (showBelow) {
					cardLp.gravity = Gravity.TOP | Gravity.START;
					cardLp.topMargin = Math.min(ovH - (int) (175 * d), Math.round(bottom + 12f * d));
					cardLp.bottomMargin = 0;
				} else {
					cardLp.gravity = Gravity.BOTTOM | Gravity.START;
					cardLp.bottomMargin = Math.min(ovH - (int) (175 * d), Math.round((ovH - top) + 12f * d));
					cardLp.topMargin = 0;
				}
				card.setLayoutParams(cardLp);
			}
		};

		btnSkip.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) { finishTour.run(); }
		});
		btnNext.setOnClickListener(new View.OnClickListener() {
			@Override public void onClick(View v) {
				stepIdx[0]++;
				if (stepIdx[0] >= targetViews.size()) {
					finishTour.run();
				} else {
					renderStep.run();
				}
			}
		});

		layoutPlayer.addView(overlay, new ViewGroup.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
		));
		overlay.bringToFront();
		overlay.post(renderStep);
	}

	public void toggleFullscreen() {
		if (getIntent().getBooleanExtra("fullscreen_only", false) && isFullscreen) {
			return;
		}
		final View rootWatch = findViewById(R.id.rootWatchLayout);
		final View scrollContent = findViewById(R.id.vscroll16);
		final FrameLayout playContainer = findViewById(R.id.frame_layout5);
		final float density = getResources().getDisplayMetrics().density;

		if (!isFullscreen) {
			isFullscreen = true;
			try { setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE); } catch (IllegalStateException ignored) {}

			if (rootWatch != null) {
				rootWatch.setPadding(0, 0, 0, 0);
				rootWatch.setBackgroundColor(Color.BLACK);
			}
			getWindow().getDecorView().setBackgroundColor(Color.BLACK);
			applyFullscreenSystemUi(true);

			if (scrollContent != null) scrollContent.setVisibility(View.GONE);
			if (floatingCommentBar != null) floatingCommentBar.setVisibility(View.GONE);
			updateCinemaGradientDrawables(ambientPrimaryColor, ambientSecondaryColor);

			if (layoutPlayer != null) {
				ViewGroup.LayoutParams lp = layoutPlayer.getLayoutParams();
				lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
				lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
				layoutPlayer.setLayoutParams(lp);
			}

			if (textPlayerTitle != null) {
				updateFullscreenPlayerTitle();
				textPlayerTitle.setTextSize(16f);
				textPlayerTitle.setVisibility(View.VISIBLE);
			}

			if (textPlayerClock != null) {
				updatePlayerClock();
				textPlayerClock.setTextSize(14f);
				textPlayerClock.setVisibility(View.VISIBLE);
			}

			int topGapFull = (int) (20 * density);
			if (btnFill != null) {
				LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btnFill.getLayoutParams();
				lp.rightMargin = topGapFull;
				btnFill.setLayoutParams(lp);
			}
			ImageView ivFillIcon = findViewById(R.id.imageview4);
			if (ivFillIcon != null) {
				ViewGroup.LayoutParams lp = ivFillIcon.getLayoutParams();
				lp.width = (int) (26 * density);
				lp.height = (int) (26 * density);
				ivFillIcon.setLayoutParams(lp);
			}
			TextView tvFillLabel = findViewById(R.id.textview4);
			if (tvFillLabel != null) {
				tvFillLabel.setVisibility(View.GONE);
			}
			if (btnCast != null) {
				LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btnCast.getLayoutParams();
				lp.width = (int) (26 * density);
				lp.height = (int) (26 * density);
				lp.rightMargin = topGapFull;
				btnCast.setLayoutParams(lp);
			}
			if (btnLock != null) {
				LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btnLock.getLayoutParams();
				lp.width = (int) (26 * density);
				lp.height = (int) (26 * density);
				lp.rightMargin = topGapFull;
				btnLock.setLayoutParams(lp);
				btnLock.setVisibility(View.VISIBLE);
			}
			if (btnSettings != null) {
				LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btnSettings.getLayoutParams();
				lp.width = (int) (26 * density);
				lp.height = (int) (26 * density);
				btnSettings.setLayoutParams(lp);
			}

			if (btnFullscreenEpisodes != null) {
				btnFullscreenEpisodes.setBackgroundColor(Color.TRANSPARENT);
				btnFullscreenEpisodes.setVisibility(View.VISIBLE);
			}

			int sideMarginFull = (int) (28 * density);
			if (btnPrevEpisode != null) {
				RelativeLayout.LayoutParams lp = (RelativeLayout.LayoutParams) btnPrevEpisode.getLayoutParams();
				lp.width = (int) (32 * density);
				lp.height = (int) (32 * density);
				lp.setMargins(sideMarginFull, 0, 0, 0);
				btnPrevEpisode.setLayoutParams(lp);
			}

			if (btnNextEpisode != null) {
				RelativeLayout.LayoutParams lp = (RelativeLayout.LayoutParams) btnNextEpisode.getLayoutParams();
				lp.width = (int) (32 * density);
				lp.height = (int) (32 * density);
				lp.setMargins(0, 0, sideMarginFull, 0);
				btnNextEpisode.setLayoutParams(lp);
			}

			int gapCenterFull = (int) (36 * density);
			if (btnRewind != null) {
				LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btnRewind.getLayoutParams();
				lp.width = (int) (42 * density);
				lp.height = (int) (42 * density);
				btnRewind.setLayoutParams(lp);
			}

			if (playContainer != null) {
				LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) playContainer.getLayoutParams();
				lp.width = (int) (70 * density);
				lp.height = (int) (70 * density);
				lp.setMargins(gapCenterFull, 0, gapCenterFull, 0);
				playContainer.setLayoutParams(lp);
			}

			if (btnPlay != null) {
				ViewGroup.LayoutParams lp = btnPlay.getLayoutParams();
				lp.width = (int) (60 * density);
				lp.height = (int) (60 * density);
				btnPlay.setLayoutParams(lp);
				int padPlay = (int) (6 * density);
				btnPlay.setPadding(padPlay, padPlay, padPlay, padPlay);
			}

			if (btnForward != null) {
				LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btnForward.getLayoutParams();
				lp.width = (int) (42 * density);
				lp.height = (int) (42 * density);
				btnForward.setLayoutParams(lp);
			}

			if (btnBack != null) {
				ViewGroup.LayoutParams lp = btnBack.getLayoutParams();
				lp.width = (int) (28 * density);
				lp.height = (int) (28 * density);
				btnBack.setLayoutParams(lp);
			}
			if (btnFullscreen != null) {
				btnFullscreen.setImageResource(R.drawable.ic_fullscreen_exit);
				ViewGroup.LayoutParams lp = btnFullscreen.getLayoutParams();
				lp.width = (int) (26 * density);
				lp.height = (int) (26 * density);
				btnFullscreen.setLayoutParams(lp);
			}
			if (btnQuality != null) btnQuality.setTextSize(14f);
			if (textTime != null) textTime.setTextSize(13.5f);

			int padHoriz = (int) (28 * density);
			int padTop = (int) (18 * density);
			int padBottom = (int) (12 * density);
			if (topBar != null) topBar.setPadding(padHoriz, padTop, padHoriz, (int)(6 * density));
			if (bottomControls != null) bottomControls.setPadding(padHoriz, 0, padHoriz, padBottom);
			showFirstFullscreenTutorialIfNeeded();
		} else {
			isFullscreen = false;
			setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);

			if (rootWatch != null) {
				rootWatch.setPadding(0, 0, 0, 0);
				rootWatch.setBackgroundColor(Color.parseColor("#0B0C10"));
			}
			getWindow().getDecorView().setBackgroundColor(Color.parseColor("#0B0C10"));
			applyFullscreenSystemUi(false);
			if (rootWatch != null) {
				rootWatch.post(new Runnable() {
					@Override public void run() {
						androidx.core.view.ViewCompat.requestApplyInsets(rootWatch);
						applyWatchMainColumnInsets();
					}
				});
			}
			updateCinemaGradientDrawables(ambientPrimaryColor, ambientSecondaryColor);

			int heightPx = (int) (220 * density);
			if (layoutPlayer != null) {
				ViewGroup.LayoutParams lp = layoutPlayer.getLayoutParams();
				lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
				lp.height = heightPx;
				layoutPlayer.setLayoutParams(lp);
			}

			if (scrollContent != null) scrollContent.setVisibility(View.VISIBLE);
			if (floatingCommentBar != null) floatingCommentBar.setVisibility(View.VISIBLE);
			if (textPlayerTitle != null) textPlayerTitle.setVisibility(View.GONE);
			if (textPlayerClock != null) textPlayerClock.setVisibility(View.GONE);
			int topGapNormal = (int) (14 * density);
			if (btnFill != null) {
				LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btnFill.getLayoutParams();
				lp.rightMargin = topGapNormal;
				btnFill.setLayoutParams(lp);
			}
			ImageView ivFillIconNormal = findViewById(R.id.imageview4);
			if (ivFillIconNormal != null) {
				ViewGroup.LayoutParams lp = ivFillIconNormal.getLayoutParams();
				lp.width = (int) (22 * density);
				lp.height = (int) (22 * density);
				ivFillIconNormal.setLayoutParams(lp);
			}
			TextView tvFillLabelNormal = findViewById(R.id.textview4);
			if (tvFillLabelNormal != null) {
				tvFillLabelNormal.setVisibility(View.GONE);
			}
			if (btnCast != null) {
				LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btnCast.getLayoutParams();
				lp.width = (int) (22 * density);
				lp.height = (int) (22 * density);
				lp.rightMargin = topGapNormal;
				btnCast.setLayoutParams(lp);
			}
			if (btnLock != null) {
				LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btnLock.getLayoutParams();
				lp.width = (int) (22 * density);
				lp.height = (int) (22 * density);
				lp.rightMargin = topGapNormal;
				btnLock.setLayoutParams(lp);
				btnLock.setVisibility(View.GONE);
			}
			if (btnSettings != null) {
				LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btnSettings.getLayoutParams();
				lp.width = (int) (22 * density);
				lp.height = (int) (22 * density);
				btnSettings.setLayoutParams(lp);
			}
			if (btnFullscreenEpisodes != null) btnFullscreenEpisodes.setVisibility(View.GONE);

			int sideMarginNormal = (int) (12 * density);
			if (btnPrevEpisode != null) {
				RelativeLayout.LayoutParams lp = (RelativeLayout.LayoutParams) btnPrevEpisode.getLayoutParams();
				lp.width = (int) (28 * density);
				lp.height = (int) (28 * density);
				lp.setMargins(sideMarginNormal, 0, 0, 0);
				btnPrevEpisode.setLayoutParams(lp);
			}

			if (btnNextEpisode != null) {
				RelativeLayout.LayoutParams lp = (RelativeLayout.LayoutParams) btnNextEpisode.getLayoutParams();
				lp.width = (int) (28 * density);
				lp.height = (int) (28 * density);
				lp.setMargins(0, 0, sideMarginNormal, 0);
				btnNextEpisode.setLayoutParams(lp);
			}

			int gapCenterNormal = (int) (22 * density);
			if (btnRewind != null) {
				LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btnRewind.getLayoutParams();
				lp.width = (int) (36 * density);
				lp.height = (int) (36 * density);
				btnRewind.setLayoutParams(lp);
			}

			if (playContainer != null) {
				LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) playContainer.getLayoutParams();
				lp.width = (int) (60 * density);
				lp.height = (int) (60 * density);
				lp.setMargins(gapCenterNormal, 0, gapCenterNormal, 0);
				playContainer.setLayoutParams(lp);
			}

			if (btnPlay != null) {
				ViewGroup.LayoutParams lp = btnPlay.getLayoutParams();
				lp.width = (int) (48 * density);
				lp.height = (int) (48 * density);
				btnPlay.setLayoutParams(lp);
				int padPlay = (int) (9 * density);
				btnPlay.setPadding(padPlay, padPlay, padPlay, padPlay);
			}

			if (btnForward != null) {
				LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btnForward.getLayoutParams();
				lp.width = (int) (36 * density);
				lp.height = (int) (36 * density);
				btnForward.setLayoutParams(lp);
			}

			if (btnBack != null) {
				ViewGroup.LayoutParams lp = btnBack.getLayoutParams();
				lp.width = (int) (28 * density);
				lp.height = (int) (28 * density);
				btnBack.setLayoutParams(lp);
			}
			if (btnFullscreen != null) {
				btnFullscreen.setImageResource(R.drawable.ic_fullscreen);
				ViewGroup.LayoutParams lp = btnFullscreen.getLayoutParams();
				lp.width = (int) (24 * density);
				lp.height = (int) (24 * density);
				btnFullscreen.setLayoutParams(lp);
			}
			if (btnQuality != null) btnQuality.setTextSize(13f);
			if (textTime != null) textTime.setTextSize(13f);

			int defPadX = (int) (16 * density);
			int defPadTop = (int) (14 * density);
			int defPadBottom = (int) (6 * density);
			if (topBar != null) topBar.setPadding(defPadX, defPadTop, defPadX, (int)(6 * density));
			if (bottomControls != null) bottomControls.setPadding(0, 0, 0, defPadBottom);
		}

		View iframeFsBtn = layoutPlayer != null ? layoutPlayer.findViewWithTag("iframe_fs_btn") : null;
		if (iframeFsBtn instanceof ImageView) {
			((ImageView) iframeFsBtn).setImageResource(isFullscreen ? R.drawable.ic_fullscreen_exit : R.drawable.ic_fullscreen);
		}

		updateBottomDividerState();
		adjustVideoAspectRatio();
		if (playerHandler != null) {
			playerHandler.postDelayed(new Runnable() {
				@Override
				public void run() {
					adjustVideoAspectRatio();
				}
			}, 250L);
		}
		resetControlsTimer();
	}

	private void updatePlayerClock() {
		if (textPlayerClock == null) return;
		try {
			textPlayerClock.setText(new java.text.SimpleDateFormat("HH.mm", Locale.getDefault()).format(new java.util.Date()));
		} catch (Exception ignored) {}
	}

	public void _initPlayerViews() {
		final boolean[] isUserTrackingSeekBar = new boolean[]{false};
		playerHandler = new Handler(Looper.getMainLooper());

		autoDowngradeRunnable = new Runnable() {
			@Override
			public void run() {
				triggerAutoDowngrade();
			}
		};

		hideUnlockBtnRunnable = new Runnable() {
			@Override
			public void run() {
				if (btnUnlockScreen != null) {
					btnUnlockScreen.setVisibility(View.GONE);
				}
			}
		};

		if (btnPlay != null) btnPlay.setBackgroundColor(Color.TRANSPARENT);

		final float density = getResources().getDisplayMetrics().density;
		final int barHeight = (int) (4 * density);
		final int cornerRadius = (int) (2 * density);
		final int gapSize = (int) (4 * density);

		Drawable customTrackDrawable = new Drawable() {
			private final Paint paintBg = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Paint paintCache = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Paint paintProgress = new Paint(Paint.ANTI_ALIAS_FLAG);

			{
				paintBg.setColor(0x33FFFFFF);
				paintCache.setColor(0x80CCCCCC);
				paintProgress.setColor(0xFF3B82F6);
			}

			@Override
			public void draw(Canvas canvas) {
				Rect bounds = getBounds();
				float width = bounds.width();
				float top = bounds.centerY() - (barHeight / 2f);
				float bottom = bounds.centerY() + (barHeight / 2f);

				int max = playerSeekBar.getMax();
				if (max <= 0) max = 1;

				float progressRatio = (float) playerSeekBar.getProgress() / max;
				float cacheRatio = (float) playerSeekBar.getSecondaryProgress() / max;

				float progressRight = bounds.left + (width * progressRatio);
				float cacheRight = bounds.left + (width * cacheRatio);

				if (cacheRight > bounds.left) {
					canvas.drawRoundRect(new RectF(bounds.left, top, cacheRight, bottom), cornerRadius, cornerRadius, paintCache);
				}

				if (progressRight > bounds.left) {
					canvas.drawRoundRect(new RectF(bounds.left, top, progressRight, bottom), cornerRadius, cornerRadius, paintProgress);
				}

				float bgStart = Math.max(cacheRight, progressRight) + gapSize;
				if (bgStart < bounds.right) {
					canvas.drawRoundRect(new RectF(bgStart, top, bounds.right, bottom), cornerRadius, cornerRadius, paintBg);
				}
			}

			@Override public void setAlpha(int alpha) {}
			@Override public void setColorFilter(ColorFilter colorFilter) {}
			@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
		};

		Drawable miniTrackDrawable = new Drawable() {
			private final Paint paintBg = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Paint paintCache = new Paint(Paint.ANTI_ALIAS_FLAG);
			private final Paint paintProgress = new Paint(Paint.ANTI_ALIAS_FLAG);

			{
				paintBg.setColor(0x33FFFFFF);
				paintCache.setColor(0x80CCCCCC);
				paintProgress.setColor(0xFF3B82F6);
			}

			@Override
			public void draw(Canvas canvas) {
				if (miniVideoProgressBar == null) return;
				Rect bounds = getBounds();
				float width = bounds.width();
				float top = bounds.top;
				float bottom = bounds.bottom;

				int max = miniVideoProgressBar.getMax();
				if (max <= 0) max = 1000;

				float progressRatio = (float) miniVideoProgressBar.getProgress() / max;
				float cacheRatio = (float) miniVideoProgressBar.getSecondaryProgress() / max;

				float progressRight = bounds.left + (width * progressRatio);
				float cacheRight = bounds.left + (width * cacheRatio);

				if (cacheRight > bounds.left) {
					canvas.drawRect(bounds.left, top, cacheRight, bottom, paintCache);
				}

				if (progressRight > bounds.left) {
					canvas.drawRect(bounds.left, top, progressRight, bottom, paintProgress);
				}

				float bgStart = Math.max(cacheRight, progressRight) + gapSize;
				if (bgStart < bounds.right) {
					canvas.drawRect(bgStart, top, bounds.right, bottom, paintBg);
				}
			}

			@Override public void setAlpha(int alpha) {}
			@Override public void setColorFilter(ColorFilter colorFilter) {}
			@Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
		};

		if (miniVideoProgressBar != null) {
			miniVideoProgressBar.setProgressDrawable(miniTrackDrawable);
		}

		if (playerSeekBar != null) {
			playerSeekBar.setProgressDrawable(customTrackDrawable);

			final int normalThumbSize = (int) (12 * density);
			final int activeThumbSize = (int) (16 * density);

			final GradientDrawable normalThumb = new GradientDrawable();
			normalThumb.setShape(GradientDrawable.OVAL);
			normalThumb.setColor(0xFF3B82F6);
			normalThumb.setSize(normalThumbSize, normalThumbSize);
			normalThumb.setBounds(0, 0, normalThumbSize, normalThumbSize);

			final GradientDrawable activeThumb = new GradientDrawable();
			activeThumb.setShape(GradientDrawable.OVAL);
			activeThumb.setColor(0xFF3B82F6);
			activeThumb.setSize(activeThumbSize, activeThumbSize);
			activeThumb.setBounds(0, 0, activeThumbSize, activeThumbSize);

			playerSeekBar.setThumb(normalThumb);
			playerSeekBar.setThumbOffset(normalThumbSize / 2);

			playerSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
				@Override
				public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
					seekBar.invalidate();
					if (fromUser && textTime != null) {
						int curSec = (progress / 1000) % 60;
						int curMin = (progress / (1000 * 60)) % 60;
						int total = (mediaPlayer != null) ? mediaPlayer.getDuration() : 0;
						int totSec = (total / 1000) % 60;
						int totMin = (total / (1000 * 60)) % 60;
						textTime.setText(String.format("%02d:%02d / %02d:%02d", curMin, curSec, totMin, totSec));
					}
				}

				@Override
				public void onStartTrackingTouch(SeekBar seekBar) {
					isUserTrackingSeekBar[0] = true;
					seekBar.setThumb(activeThumb);
					seekBar.setThumbOffset(activeThumbSize / 2);

					if (playerHandler != null && hideControlsRunnable != null) {
						playerHandler.removeCallbacks(hideControlsRunnable);
					}
				}

				@Override
				public void onStopTrackingTouch(SeekBar seekBar) {
					DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		mgr.cachedDetailSlug = currentSlug;
		mgr.cachedDetailTitle = detailTitle;
		mgr.cachedDetailCover = detailCover;
		mgr.cachedDetailSynopsis = detailSynopsis;
		mgr.cachedDetailGenres = detailAllGenres;
		mgr.cachedDetailStatus = detailStatus;
		mgr.cachedDetailYear = detailYear;
		if (episodeList != null && !episodeList.isEmpty()) {
			mgr.cachedEpisodeList = new ArrayList<>(episodeList);
		}
		if (mediaPlayer != null) {
						mediaPlayer.seekTo(seekBar.getProgress());
						lastKnownPositionMs = seekBar.getProgress();
						saveWatchHistoryToFirebase(seekBar.getProgress(), mediaPlayer.getDuration(), true);
					}
					seekBar.setThumb(normalThumb);
					seekBar.setThumbOffset(normalThumbSize / 2);

					isUserTrackingSeekBar[0] = false;
					resetControlsTimer();
				}
			});
		}

		hideControlsRunnable = new Runnable() {
			@Override
			public void run() {
				if (mediaPlayer != null && !mediaPlayer.isPlaying()) {
					return;
				}
				hideControls();
			}
		};

		final GestureDetector playerGestureDetector = new GestureDetector(WatchActivity.this, new GestureDetector.SimpleOnGestureListener() {
			@Override
			public boolean onSingleTapConfirmed(MotionEvent e) {
				toggleControls();
				return true;
			}

			@Override
			public void onLongPress(MotionEvent e) {
				startHold2xSpeed();
			}

			@Override
			public boolean onDoubleTap(MotionEvent e) {
				if (isScreenLocked) {
					showUnlockPillTemporarily();
					return true;
				}
				if (mediaPlayer == null || layoutPlayer == null) return false;

				float touchX = e.getX();
				int viewWidth = layoutPlayer.getWidth();

				if (touchX < (viewWidth / 2f)) {
					int targetPos = Math.max(0, mediaPlayer.getCurrentPosition() - 10000);
					mediaPlayer.seekTo(targetPos);
					lastKnownPositionMs = targetPos;
					if (playerSeekBar != null) {
						playerSeekBar.setProgress(targetPos);
						playerSeekBar.invalidate();
					}
					showSeekAnimation(animSeekLeft);
				} else {
					int targetPos = Math.min(mediaPlayer.getDuration(), mediaPlayer.getCurrentPosition() + 10000);
					mediaPlayer.seekTo(targetPos);
					lastKnownPositionMs = targetPos;
					if (playerSeekBar != null) {
						playerSeekBar.setProgress(targetPos);
						playerSeekBar.invalidate();
					}
					showSeekAnimation(animSeekRight);
				}
				resetControlsTimer();
				return true;
			}

			@Override
			public boolean onDown(MotionEvent e) {
				return true;
			}
		});

		final float gDens = getResources().getDisplayMetrics().density;
		final LinearLayout gestureHudPill = new LinearLayout(WatchActivity.this);
		gestureHudPill.setOrientation(LinearLayout.VERTICAL);
		gestureHudPill.setGravity(Gravity.CENTER);
		gestureHudPill.setPadding((int) (18 * gDens), (int) (10 * gDens), (int) (18 * gDens), (int) (10 * gDens));
		GradientDrawable gHudBg = new GradientDrawable();
		gHudBg.setColor(Color.parseColor("#CC111622"));
		gHudBg.setCornerRadius(999f);
		gHudBg.setStroke(Math.max(1, (int) (1 * gDens)), Color.parseColor("#33FFFFFF"));
		gestureHudPill.setBackground(gHudBg);
		gestureHudPill.setVisibility(View.GONE);

		final TextView tvGestureHud = new TextView(WatchActivity.this);
		tvGestureHud.setTextColor(Color.WHITE);
		tvGestureHud.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
		tvGestureHud.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
		gestureHudPill.addView(tvGestureHud);

		final ProgressBar pbGestureHud = new ProgressBar(WatchActivity.this, null, android.R.attr.progressBarStyleHorizontal);
		pbGestureHud.setMax(100);
		LinearLayout.LayoutParams pbHudLp = new LinearLayout.LayoutParams((int) (120 * gDens), (int) (4 * gDens));
		pbHudLp.topMargin = (int) (6 * gDens);
		pbGestureHud.setLayoutParams(pbHudLp);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			pbGestureHud.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#38BDF8")));
		}
		gestureHudPill.addView(pbGestureHud);

		if (layoutPlayer instanceof FrameLayout) {
			FrameLayout.LayoutParams hudLp = new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL
			);
			hudLp.topMargin = (int) (32 * gDens);
			((FrameLayout) layoutPlayer).addView(gestureHudPill, hudLp);
		}

		final Runnable hideGestureHudRunnable = new Runnable() {
			@Override
			public void run() {
				gestureHudPill.setVisibility(View.GONE);
			}
		};
		final AudioManager gestureAudioMgr = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
		final float[] swipeStartX = new float[]{0f};
		final float[] swipeStartY = new float[]{0f};
		final int[] swipeMode = new int[]{0}; // 0=none, 1=brightness(left), 2=volume(right)
		final float[] startBrightness = new float[]{0.5f};
		final int[] startVolume = new int[]{0};
		final View rootWatchBg = findViewById(R.id.rootWatchLayout);
		final View watchScrollContent = findViewById(R.id.vscroll16);
		final View watchVideoBox = findViewById(R.id.frame_layout5);
		final float[] dragStartRawX = new float[]{0f};
		final float[] dragStartRawY = new float[]{0f};
		final float[] dragLastRawY = new float[]{0f};
		final long[] dragLastTime = new long[]{0L};
		final float[] dragVelY = new float[]{0f};
		final boolean[] isDraggingDownToClose = new boolean[]{false};
		final boolean[] isClosingByDrag = new boolean[]{false};

		View.OnTouchListener playerTouchListener = new View.OnTouchListener() {
			private void applyCollapseProgress(float ty) {
				float maxTravel = Math.max(240f * gDens, (rootWatchBg != null ? rootWatchBg.getHeight() : 700) * 0.65f);
				float progress = Math.max(0f, Math.min(1f, ty / maxTravel));
				if (rootWatchBg != null) {
					int bgAlpha = Math.round(255f * (1f - progress * 0.92f));
					rootWatchBg.setBackgroundColor(Color.argb(bgAlpha, 0x0B, 0x0C, 0x10));
				}
				if (watchScrollContent != null) {
					watchScrollContent.setTranslationY(ty * 0.65f);
					watchScrollContent.setAlpha(Math.max(0f, 1f - progress * 2.2f));
				}
				if (watchVideoBox != null) {
					watchVideoBox.setTranslationY(ty);
					float s = 1f - 0.14f * progress;
					watchVideoBox.setScaleX(s);
					watchVideoBox.setScaleY(s);
				}
			}

			@Override
			public boolean onTouch(View v, MotionEvent event) {
				if (isClosingByDrag[0]) return true;
				int action = event.getActionMasked();
				if (action == MotionEvent.ACTION_DOWN) {
					resetControlsTimer();
					swipeStartX[0] = event.getX();
					swipeStartY[0] = event.getY();
					swipeMode[0] = 0;
					dragStartRawX[0] = event.getRawX();
					dragStartRawY[0] = event.getRawY();
					dragLastRawY[0] = dragStartRawY[0];
					dragLastTime[0] = android.os.SystemClock.uptimeMillis();
					dragVelY[0] = 0f;
					isDraggingDownToClose[0] = false;
				} else if (action == MotionEvent.ACTION_MOVE && !isFullscreen && !isScreenLocked && !isHolding2xSpeed && watchVideoBox != null) {
					float rx = event.getRawX();
					float ry = event.getRawY();
					float dx = rx - dragStartRawX[0];
					float dy = ry - dragStartRawY[0];
					long now = android.os.SystemClock.uptimeMillis();
					long dt = now - dragLastTime[0];
					if (dt > 0L) {
						dragVelY[0] = (ry - dragLastRawY[0]) / dt;
						dragLastRawY[0] = ry;
						dragLastTime[0] = now;
					}
					if (!isDraggingDownToClose[0] && dy > (14f * gDens) && dy > Math.abs(dx) * 1.25f) {
						isDraggingDownToClose[0] = true;
						if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true);
					}
					if (isDraggingDownToClose[0]) {
						applyCollapseProgress(Math.max(0f, dy));
						return true;
					}
				} else if (action == MotionEvent.ACTION_MOVE && isFullscreen && !isScreenLocked && !isHolding2xSpeed && layoutPlayer != null) {
					float dx = event.getX() - swipeStartX[0];
					float dy = event.getY() - swipeStartY[0];
					if (swipeMode[0] == 0 && Math.abs(dy) > (24f * gDens) && Math.abs(dy) > Math.abs(dx) * 1.3f) {
						int w = Math.max(1, layoutPlayer.getWidth());
						swipeMode[0] = (swipeStartX[0] < w / 2f) ? 1 : 2;
						if (swipeMode[0] == 1) {
							float curB = getWindow().getAttributes().screenBrightness;
							startBrightness[0] = curB >= 0f ? curB : 0.5f;
						} else if (gestureAudioMgr != null) {
							startVolume[0] = gestureAudioMgr.getStreamVolume(AudioManager.STREAM_MUSIC);
						}
					}
					if (swipeMode[0] == 1) {
						float h = Math.max(1f, layoutPlayer.getHeight() * 0.65f);
						float nextB = Math.max(0.05f, Math.min(1.0f, startBrightness[0] + (-dy / h)));
						WindowManager.LayoutParams lp = getWindow().getAttributes();
						lp.screenBrightness = nextB;
						getWindow().setAttributes(lp);
						int pct = Math.round(nextB * 100f);
						tvGestureHud.setText("Kecerahan  " + pct + "%");
						pbGestureHud.setProgress(pct);
						if (playerHandler != null) playerHandler.removeCallbacks(hideGestureHudRunnable);
						gestureHudPill.setVisibility(View.VISIBLE);
						return true;
					} else if (swipeMode[0] == 2 && gestureAudioMgr != null) {
						int maxVol = Math.max(1, gestureAudioMgr.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
						float h = Math.max(1f, layoutPlayer.getHeight() * 0.65f);
						int deltaVol = Math.round((-dy / h) * maxVol);
						int nextVol = Math.max(0, Math.min(maxVol, startVolume[0] + deltaVol));
						gestureAudioMgr.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0);
						int pct = Math.round((nextVol * 100f) / maxVol);
						tvGestureHud.setText("Volume  " + pct + "%");
						pbGestureHud.setProgress(pct);
						if (playerHandler != null) playerHandler.removeCallbacks(hideGestureHudRunnable);
						gestureHudPill.setVisibility(View.VISIBLE);
						return true;
					}
				} else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
					if (isDraggingDownToClose[0] && watchVideoBox != null) {
						isDraggingDownToClose[0] = false;
						final float startTy = Math.max(0f, event.getRawY() - dragStartRawY[0]);
						if (action == MotionEvent.ACTION_UP && (startTy >= 115f * gDens || dragVelY[0] > 0.60f)) {
							isClosingByDrag[0] = true;
							float endTy = Math.max(320f * gDens, (rootWatchBg != null ? rootWatchBg.getHeight() : 700) * 0.72f);
							android.animation.ValueAnimator anim = android.animation.ValueAnimator.ofFloat(startTy, endTy);
							anim.setDuration(180L);
							anim.setInterpolator(new android.view.animation.DecelerateInterpolator());
							anim.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
								@Override
								public void onAnimationUpdate(android.animation.ValueAnimator animation) {
									applyCollapseProgress((float) animation.getAnimatedValue());
								}
							});
							anim.addListener(new android.animation.AnimatorListenerAdapter() {
								@Override
								public void onAnimationEnd(android.animation.Animator animation) {
									onBackPressed();
									overridePendingTransition(0, 0);
									isClosingByDrag[0] = false;
									if (watchVideoBox != null) {
										watchVideoBox.postDelayed(new Runnable() {
											@Override public void run() { applyCollapseProgress(0f); }
										}, 300L);
									}
								}
							});
							anim.start();
						} else {
							android.animation.ValueAnimator anim = android.animation.ValueAnimator.ofFloat(startTy, 0f);
							anim.setDuration(220L);
							anim.setInterpolator(new android.view.animation.DecelerateInterpolator());
							anim.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
								@Override
								public void onAnimationUpdate(android.animation.ValueAnimator animation) {
									applyCollapseProgress((float) animation.getAnimatedValue());
								}
							});
							anim.start();
						}
						return true;
					}
					if (isHolding2xSpeed) {
						stopHold2xSpeed();
						return true;
					}
					if (swipeMode[0] != 0) {
						swipeMode[0] = 0;
						if (playerHandler != null) {
							playerHandler.removeCallbacks(hideGestureHudRunnable);
							playerHandler.postDelayed(hideGestureHudRunnable, 650);
						} else {
							gestureHudPill.setVisibility(View.GONE);
						}
						return true;
					}
				}
				return playerGestureDetector.onTouchEvent(event);
			}
		};

		if (layoutPlayer != null) {
			layoutPlayer.setOnTouchListener(playerTouchListener);
		}

		if (playerControlsOverlay != null) {
			playerControlsOverlay.setOnTouchListener(playerTouchListener);
		}

		if (playerTextureView != null) {
			playerTextureView.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
				@Override
				public void onSurfaceTextureAvailable(SurfaceTexture surfaceTexture, int width, int height) {
					lastVideoFrameRenderMs = System.currentTimeMillis() + 3000L;
					playerSurface = new Surface(surfaceTexture);
					DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		mgr.cachedDetailSlug = currentSlug;
		mgr.cachedDetailTitle = detailTitle;
		mgr.cachedDetailCover = detailCover;
		mgr.cachedDetailSynopsis = detailSynopsis;
		mgr.cachedDetailGenres = detailAllGenres;
		mgr.cachedDetailStatus = detailStatus;
		mgr.cachedDetailYear = detailYear;
		if (episodeList != null && !episodeList.isEmpty()) {
			mgr.cachedEpisodeList = new ArrayList<>(episodeList);
		}
		if (mediaPlayer != null) {
						try {
							mediaPlayer.setSurface(playerSurface);
							mgr.releasePersistentMiniSurface();
							if (isResumingFromMiniPlayer && mgr.anchorPlaybackPosMs > 0 && mgr.anchorElapsedMs > 0L) {
								int expectedPos = mgr.anchorPlaybackPosMs + (int) Math.max(0L, android.os.SystemClock.elapsedRealtime() - mgr.anchorElapsedMs);
								if (mediaPlayer.getCurrentPosition() < expectedPos - 800) {
									seekPlayerExact(mediaPlayer, expectedPos);
								}
								mgr.anchorPlaybackPosMs = -1;
							}
							if (isResumingFromMiniPlayer && !mgr.userPausedMiniPlayer
									&& !mediaPlayer.isPlaying()) {
								mediaPlayer.start();
								if (btnPlay != null) btnPlay.setImageResource(R.drawable.ic_player_pause);
							}
						} catch (Exception ignored) {}
					}
					adjustVideoAspectRatio();
				}
				@Override public void onSurfaceTextureSizeChanged(SurfaceTexture surface, int width, int height) {
					adjustVideoAspectRatio();
				}
				@Override
				public boolean onSurfaceTextureDestroyed(SurfaceTexture surfaceTexture) {
					if (playerSurface != null) {
						playerSurface.release();
						playerSurface = null;
					}
					if (mediaPlayer != null && !DongflixPlayerManager.getInstance().isMiniPlayerActive) {
						mediaPlayer.release();
						mediaPlayer = null;
					}
					return true;
				}
				@Override public void onSurfaceTextureUpdated(SurfaceTexture surface) {
					lastVideoFrameRenderMs = System.currentTimeMillis();
					if (!hasVideoRenderedOnce) {
						hasVideoRenderedOnce = true;
						updatePlayerContainerBackground();
					}
					if (isAmbientCinemaActive) {
						sampleAmbientColorsFromTextureView();
					}
				}
			});
		}

		progressLoop = new Runnable() {
			@Override
			public void run() {
				try {
					boolean keepAwake = (mediaPlayer != null && mediaPlayer.isPlaying() && !isMinimizedToMiniPlayer);
					updateKeepScreenOnState(keepAwake);
					if (isAmbientCinemaActive) {
						sampleAmbientColorsFromTextureView();
					}
					if (mediaPlayer != null && mediaPlayer.isPlaying() && !isUserTrackingSeekBar[0]) {
						int cur = mediaPlayer.getCurrentPosition();
						int tot = mediaPlayer.getDuration();
						if (cur > 0) lastKnownPositionMs = cur;
						updateSkipOpButtonVisibility(cur);

						long nowMs = System.currentTimeMillis();
						if (cur != lastObservedProgressMs) {
							lastObservedProgressMs = cur;
							lastProgressAdvanceMs = nowMs;
							if (!isMinimizedToMiniPlayer && lastVideoFrameRenderMs > 0L && cur > 2500 && (nowMs - lastVideoFrameRenderMs) > 3500L) {
								// Timer berjalan tapi frame video macet -> tampilkan loading & pulihkan surface otomatis
								setCenterLoadingVisible(true);
								if ((nowMs - lastSurfaceRecoverMs) > 8000L && playerTextureView != null && playerTextureView.isAvailable()) {
									lastSurfaceRecoverMs = nowMs;
									lastVideoFrameRenderMs = 0L;
									try {
										SurfaceTexture st = playerTextureView.getSurfaceTexture();
										if (st != null) {
											if (playerSurface == null || !playerSurface.isValid()) {
												playerSurface = new Surface(st);
											}
											mediaPlayer.setSurface(playerSurface);
											seekPlayerExact(mediaPlayer, mediaPlayer.getCurrentPosition());
										}
									} catch (Exception ignored) {}
								}
							} else {
								waitingForPlaybackStart = false;
								setCenterLoadingVisible(false);
							}
						} else if (lastProgressAdvanceMs > 0L && (nowMs - lastProgressAdvanceMs) >= 2500L) {
							setCenterLoadingVisible(true);
						}

						if (playerSeekBar != null) {
							playerSeekBar.setProgress(cur);
							playerSeekBar.invalidate();
						}

						if (miniVideoProgressBar != null && tot > 0) {
							int permille = (int) ((cur * 1000L) / tot);
							miniVideoProgressBar.setProgress(permille);
							miniVideoProgressBar.invalidate();
						}

						if (textTime != null) {
							int curSec = (cur / 1000) % 60;
							int curMin = (cur / (1000 * 60)) % 60;
							int totSec = (tot / 1000) % 60;
							int totMin = (tot / (1000 * 60)) % 60;
							textTime.setText(String.format("%02d:%02d / %02d:%02d", curMin, curSec, totMin, totSec));
						}

						detectPlaybackStall(cur);
						saveWatchHistoryToFirebase(cur, tot, false);
					}
				} catch (Exception ignored) {}

				if (playerHandler != null) {
					playerHandler.postDelayed(this, 500);
				}
			}
		};

		if (btnPlay != null) {
			btnPlay.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					resetControlsTimer();
					DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		mgr.cachedDetailSlug = currentSlug;
		mgr.cachedDetailTitle = detailTitle;
		mgr.cachedDetailCover = detailCover;
		mgr.cachedDetailSynopsis = detailSynopsis;
		mgr.cachedDetailGenres = detailAllGenres;
		mgr.cachedDetailStatus = detailStatus;
		mgr.cachedDetailYear = detailYear;
		if (episodeList != null && !episodeList.isEmpty()) {
			mgr.cachedEpisodeList = new ArrayList<>(episodeList);
		}
		if (mediaPlayer != null) {
						if (mediaPlayer.isPlaying()) {
							mediaPlayer.pause();
							setCenterLoadingVisible(false);
							btnPlay.setImageResource(R.drawable.ic_player_play);
							updateKeepScreenOnState(false);
							saveWatchHistoryToFirebase(mediaPlayer.getCurrentPosition(), mediaPlayer.getDuration(), true);
						} else {
							long nowMs = System.currentTimeMillis();
							lastProgressAdvanceMs = nowMs;
							lastVideoFrameRenderMs = nowMs;
							lastPlayPosChangeMs = nowMs;
							int curPos = 0, durMs = 0;
							try {
								curPos = mediaPlayer.getCurrentPosition();
								durMs = mediaPlayer.getDuration();
							} catch (Exception ignored) {}
							if (mediaPlayer.isEnded() || (durMs > 0 && curPos >= durMs - 800)) {
								seekPlayerExact(mediaPlayer, 0);
								lastKnownPositionMs = 0;
								lastObservedProgressMs = 0;
								if (playerSeekBar != null) playerSeekBar.setProgress(0);
							}
							mediaPlayer.start();
							btnPlay.setImageResource(R.drawable.ic_player_pause);
							updateKeepScreenOnState(true);
							resetControlsTimer();
						}
					}
				}
			});
		}

		if (btnRewind != null) {
			btnRewind.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					resetControlsTimer();
					DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		mgr.cachedDetailSlug = currentSlug;
		mgr.cachedDetailTitle = detailTitle;
		mgr.cachedDetailCover = detailCover;
		mgr.cachedDetailSynopsis = detailSynopsis;
		mgr.cachedDetailGenres = detailAllGenres;
		mgr.cachedDetailStatus = detailStatus;
		mgr.cachedDetailYear = detailYear;
		if (episodeList != null && !episodeList.isEmpty()) {
			mgr.cachedEpisodeList = new ArrayList<>(episodeList);
		}
		if (mediaPlayer != null) {
						int targetPos = Math.max(0, mediaPlayer.getCurrentPosition() - 10000);
						mediaPlayer.seekTo(targetPos);
						lastKnownPositionMs = targetPos;
						if (playerSeekBar != null) {
							playerSeekBar.setProgress(targetPos);
							playerSeekBar.invalidate();
						}
						showSeekAnimation(animSeekLeft);
					}
				}
			});
		}

		if (btnForward != null) {
			btnForward.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					resetControlsTimer();
					DongflixPlayerManager mgr = DongflixPlayerManager.getInstance();
		mgr.cachedDetailSlug = currentSlug;
		mgr.cachedDetailTitle = detailTitle;
		mgr.cachedDetailCover = detailCover;
		mgr.cachedDetailSynopsis = detailSynopsis;
		mgr.cachedDetailGenres = detailAllGenres;
		mgr.cachedDetailStatus = detailStatus;
		mgr.cachedDetailYear = detailYear;
		if (episodeList != null && !episodeList.isEmpty()) {
			mgr.cachedEpisodeList = new ArrayList<>(episodeList);
		}
		if (mediaPlayer != null) {
						int targetPos = Math.min(mediaPlayer.getDuration(), mediaPlayer.getCurrentPosition() + 10000);
						mediaPlayer.seekTo(targetPos);
						lastKnownPositionMs = targetPos;
						if (playerSeekBar != null) {
							playerSeekBar.setProgress(targetPos);
							playerSeekBar.invalidate();
						}
						showSeekAnimation(animSeekRight);
					}
				}
			});
		}

		if (btnPrevEpisode != null) {
			btnPrevEpisode.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					resetControlsTimer();
					if (currentEpisodeIndex > 0) {
						playEpisodeByIndex(currentEpisodeIndex - 1, 0);
					}
				}
			});
		}

		if (btnNextEpisode != null) {
			btnNextEpisode.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					resetControlsTimer();
					int totalItems = (episodeList != null) ? episodeList.size() : 0;
					if (currentEpisodeIndex < (totalItems - 1)) {
						playEpisodeByIndex(currentEpisodeIndex + 1, 0);
					}
				}
			});
		}

		if (btnLock != null) {
			btnLock.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					lockScreenControls();
				}
			});
		}

		if (btnUnlockScreen != null) {
			btnUnlockScreen.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					unlockScreenControls();
				}
			});
		}

		if (btnCast != null) {
			btnCast.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					resetControlsTimer();
					try {
						startActivity(new Intent(Settings.ACTION_CAST_SETTINGS));
					} catch (Exception e) {
						DongflixToast.show(WatchActivity.this, "Fitur Cast tidak tersedia di perangkat ini");
					}
				}
			});
		}

		if (btnSettings != null) {
			btnSettings.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					resetControlsTimer();
					showSettingsBottomSheet();
				}
			});
		}

		if (btnQuality != null) {
			btnQuality.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					resetControlsTimer();
					showQualityDialog();
				}
			});
		}

		if (btnFullscreenEpisodes != null) {
			btnFullscreenEpisodes.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					resetControlsTimer();
					showAllEpisodesBottomSheet();
				}
			});
		}

		if (btnOpenDetail != null) {
			btnOpenDetail.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showDetailBottomSheet();
				}
			});
		}

		if (btnActionLike != null) {
			btnActionLike.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					toggleReaction("like");
				}
			});
		}

		if (btnActionDislike != null) {
			btnActionDislike.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					toggleReaction("dislike");
				}
			});
		}

		if (btnActionFavorite != null) {
			btnActionFavorite.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					toggleFavorite();
				}
			});
		}

		if (btnSortEpisodes != null) {
			btnSortEpisodes.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					toggleSortEpisodes();
				}
			});
		}

		TextView btnSeeAllEpisodes = findViewById(R.id.textview85);
		if (btnSeeAllEpisodes != null) {
			float dSee = getResources().getDisplayMetrics().density;
			btnSeeAllEpisodes.setTextColor(Color.parseColor("#38BDF8"));
			btnSeeAllEpisodes.setTypeface(getOutfitTypeface(), Typeface.BOLD);
			btnSeeAllEpisodes.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
			Drawable chev = resolveVectorDrawable("ic_chevron_right", null);
			if (chev != null) {
				chev = chev.mutate();
				chev.setColorFilter(Color.parseColor("#38BDF8"), PorterDuff.Mode.SRC_IN);
				int icSz = (int) (13 * dSee);
				chev.setBounds(0, 0, icSz, icSz);
				btnSeeAllEpisodes.setCompoundDrawables(null, null, chev, null);
				btnSeeAllEpisodes.setCompoundDrawablePadding((int) (3 * dSee));
			}
			btnSeeAllEpisodes.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showAllEpisodesBottomSheet();
				}
			});
		}

		if (btnFill != null) {
			btnFill.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					resetControlsTimer();
					isFillModeActive = !isFillModeActive;
					adjustVideoAspectRatio();
					DongflixToast.show(WatchActivity.this, isFillModeActive ? "Mode: Fill" : "Mode: Original");
				}
			});
		}

		if (btnActionServer != null) {
			btnActionServer.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showServerDialog();
				}
			});
		}

		if (btnActionDownload != null) {
			btnActionDownload.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					startBackgroundDownloadForCurrentEpisode();
				}
			});
		}

		if (btnActionShare != null) {
			btnActionShare.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					String titleStr = getCurrentTitleForDownload();
					String epStr = getCurrentEpisodeLabelForDownload();
					String shareText = "Nonton " + titleStr + " (" + epStr + ") Sub Indo di Dongflix!\nhttps://dongflix.my.id/share/" + currentSlug;
					Intent shareIntent = new Intent(Intent.ACTION_SEND);
					shareIntent.setType("text/plain");
					shareIntent.putExtra(Intent.EXTRA_SUBJECT, titleStr + " - " + epStr);
					shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
					startActivity(Intent.createChooser(shareIntent, "Bagikan Episode"));
				}
			});
		}

		if (btnActionReport != null) {
			btnActionReport.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showReportBottomSheet();
				}
			});
		}

		if (btnFullscreen != null) {
			btnFullscreen.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					resetControlsTimer();
					toggleFullscreen();
				}
			});
		}

		if (btnBack != null) {
			btnBack.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (isOfflineLocalPlayback()) {
						saveOfflineProgressIfNeeded();
						DongflixPlayerManager.getInstance().stopAndCloseEverything(WatchActivity.this);
						finish();
						return;
					}
					if (isFullscreen) {
						toggleFullscreen();
					} else {
						minimizeToMiniPlayer();
					}
				}
			});
		}

		updateEpisodeNavButtons();
	}

	private void prewarmVideoStream(final String videoUrl, final java.util.Map<String, String> headers) {
		if (videoUrl == null || videoUrl.isEmpty()) return;
		new Thread(new Runnable() {
			@Override
			public void run() {
				java.net.HttpURLConnection conn = null;
				try {
					conn = (java.net.HttpURLConnection) new java.net.URL(videoUrl).openConnection();
					conn.setConnectTimeout(5000);
					conn.setReadTimeout(5000);
					conn.setRequestProperty("Range", "bytes=0-1048575");
					if (headers != null) {
						for (java.util.Map.Entry<String, String> e : headers.entrySet()) {
							conn.setRequestProperty(e.getKey(), e.getValue());
						}
					}
					java.io.InputStream is = conn.getInputStream();
					byte[] buf = new byte[16384];
					int total = 0;
					while (total < 1048576) {
						int r = is.read(buf);
						if (r <= 0) break;
						total += r;
					}
					is.close();
				} catch (Throwable ignored) {
				} finally {
					if (conn != null) conn.disconnect();
				}
			}
		}).start();
	}

	private void preExtractNextEpisode() {
		if (episodeList == null || episodeList.isEmpty()) return;
		preExtractEpisodeAt(currentEpisodeIndex - 1);
		preExtractEpisodeAt(currentEpisodeIndex + 1);
	}

	private void preExtractEpisodeAt(int nextIdx) {
		if (episodeList == null || nextIdx < 0 || nextIdx >= episodeList.size()) return;
		HashMap<String, Object> nextEp = episodeList.get(nextIdx);
		if (nextEp == null || !nextEp.containsKey("servers")) return;
		try {
			Object rawServers = nextEp.get("servers");
			JSONArray sArray;
			if (rawServers instanceof JSONArray) {
				sArray = (JSONArray) rawServers;
			} else if (rawServers instanceof ArrayList) {
				sArray = new JSONArray((ArrayList<?>) rawServers);
			} else {
				sArray = new JSONArray(rawServers.toString());
			}
			String chosenName = "";
			String chosenLink = "";
			for (int i = 0; i < sArray.length(); i++) {
				Object itemObj = sArray.get(i);
				JSONObject sObj = (itemObj instanceof HashMap) ? new JSONObject((HashMap<?, ?>) itemObj) : sArray.getJSONObject(i);
				String sName = sObj.optString("name", "");
				String sLink = sObj.optString("link", "");
				if (sLink.isEmpty()) sLink = sObj.optString("id", "");
				if (sLink.isEmpty()) sLink = sObj.optString("url", "");
				if (sLink.isEmpty()) continue;
				if (chosenLink.isEmpty()) {
					chosenName = sName;
					chosenLink = sLink;
				}
				String low = sName.toLowerCase(Locale.US);
				if (low.contains("ok") || low.contains("odnoklassniki") || low.contains("df server") || sLink.toLowerCase(Locale.US).contains("ok.ru")) {
					chosenName = sName;
					chosenLink = sLink;
					break;
				}
			}
			if (!chosenLink.isEmpty()) {
				StreamExtractorHelper.preExtract(chosenName, chosenLink);
			}
		} catch (Throwable ignored) {}
	}

	public void extractStream(final String server, final String targetUrl) {
		extractStream(server, targetUrl, 0);
	}

	public void extractStream(final String server, final String targetUrl, final int seekOnReadyMs) {
		if (targetUrl == null || targetUrl.trim().isEmpty()) return;
		StreamExtractorHelper.init(this);

		final int reqToken = ++extractionRequestToken;
		lastExtractTarget = targetUrl != null ? targetUrl : "";
		webEmbedFallbackActive = false;
		stopHiddenSniffer();
		if (mediaPlayer != null) {
			try { mediaPlayer.pause(); } catch (Exception ignored) {}
		}
		setCenterLoadingVisible(true);

		StreamExtractorHelper.extract(server, targetUrl, new StreamExtractorHelper.ExtractionCallback() {
			@Override
			public void onSuccess(ArrayList<String> qualityLabels, ArrayList<String> streamUrls, String referer, String dmCookie) {
				if (reqToken != extractionRequestToken || isFinishing() || isDestroyed()) return;
				currentStreamReferer = referer != null ? referer : "";
				if (dmCookie != null && !dmCookie.isEmpty()) {
					dmSessionCookie = dmCookie;
				}

				qualityNames.clear();
				qualityUrls.clear();
				if (qualityLabels != null) qualityNames.addAll(qualityLabels);
				if (streamUrls != null) qualityUrls.addAll(streamUrls);

				if (qualityUrls.isEmpty()) {
					reloadCurrentServerAfterStreamFailure();
					return;
				}

				chooseInitialQualityAndPlay(seekOnReadyMs, reqToken);
			}

			@Override
			public void onNeedSniffer(String snifferUrl, String referer) {
				if (reqToken != extractionRequestToken || isFinishing() || isDestroyed()) return;
				currentStreamReferer = referer != null ? referer : "";
				if (StreamExtractorHelper.isDailymotionTarget(server, targetUrl)
					|| (snifferUrl != null && snifferUrl.toLowerCase(Locale.US).contains("dailymotion"))) {
					String dmId = StreamExtractorHelper.extractDailymotionId(targetUrl);
					if (dmId.isEmpty()) dmId = StreamExtractorHelper.extractDailymotionId(snifferUrl);
					if (!dmId.isEmpty()) {
						extractDailymotionViaWebView(dmId, targetUrl, buildWebEmbedUrl(snifferUrl), seekOnReadyMs, reqToken);
						return;
					}
				}
				String dispSrv = formatServerDisplayName(server).trim().toUpperCase(Locale.US);
				if ("DF SERVER".equals(dispSrv) && tryFallbackToDfServer2(seekOnReadyMs)) {
					return;
				}
				if (!dispSrv.startsWith("DF")) {
					showSnifferPlayerInLayout(buildWebEmbedUrl(snifferUrl));
				} else {
					sniffStreamForPlayer(snifferUrl, seekOnReadyMs, reqToken);
				}
			}
		});
	}

	public class ShimmerEpisodeAdapter extends RecyclerView.Adapter<ShimmerEpisodeAdapter.ViewHolder> {
		private final int count;
		public ShimmerEpisodeAdapter(int count) { this.count = count; }

		@Override
		public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
			float d = parent.getContext().getResources().getDisplayMetrics().density;
			View v = new View(parent.getContext());
			RecyclerView.LayoutParams params = new RecyclerView.LayoutParams((int)(54 * d), (int)(44 * d));
			params.setMarginEnd((int)(8 * d));
			v.setLayoutParams(params);
			v.setBackground(createShimmerDrawable(10 * d));
			return new ViewHolder(v);
		}

		@Override public void onBindViewHolder(ViewHolder holder, int position) {}
		@Override public int getItemCount() { return count; }
		public class ViewHolder extends RecyclerView.ViewHolder { public ViewHolder(View v) { super(v); } }
	}

	public class ShimmerRekomendasiAdapter extends RecyclerView.Adapter<ShimmerRekomendasiAdapter.ViewHolder> {
		private final int count;
		public ShimmerRekomendasiAdapter(int count) { this.count = count; }

		@Override
		public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
			Context ctx = parent.getContext();
			float d = ctx.getResources().getDisplayMetrics().density;

			LinearLayout box = new LinearLayout(ctx);
			box.setOrientation(LinearLayout.VERTICAL);
			GridLayoutManager.LayoutParams lp = new GridLayoutManager.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT
			);
			lp.setMargins((int)(4 * d), 0, (int)(4 * d), (int)(14 * d));
			box.setLayoutParams(lp);

			View coverStub = new View(ctx);
			LinearLayout.LayoutParams covLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int)(145 * d));
			coverStub.setLayoutParams(covLp);
			coverStub.setBackground(createShimmerDrawable(10 * d));
			box.addView(coverStub);

			View titleStub = new View(ctx);
			LinearLayout.LayoutParams titLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int)(14 * d));
			titLp.topMargin = (int)(8 * d);
			titleStub.setLayoutParams(titLp);
			titleStub.setBackground(createShimmerDrawable(5 * d));
			box.addView(titleStub);

			return new ViewHolder(box);
		}

		@Override public void onBindViewHolder(ViewHolder holder, int position) {}
		@Override public int getItemCount() { return count; }
		public class ViewHolder extends RecyclerView.ViewHolder { public ViewHolder(View v) { super(v); } }
	}

	public class RecyclerEpisodeAdapter extends RecyclerView.Adapter<RecyclerEpisodeAdapter.ViewHolder> {

		ArrayList<HashMap<String, Object>> _data;
		ArrayList<Integer> _globalIndices;

		public RecyclerEpisodeAdapter(ArrayList<HashMap<String, Object>> _arr) {
			_data = _arr;
			_globalIndices = new ArrayList<>();
			if (_arr != null) {
				for (int i = 0; i < _arr.size(); i++) _globalIndices.add(i);
			}
		}

		public RecyclerEpisodeAdapter(ArrayList<HashMap<String, Object>> _arr, ArrayList<Integer> globalIndices) {
			_data = _arr;
			_globalIndices = globalIndices != null ? globalIndices : new ArrayList<Integer>();
		}

		@Override
		public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
			LayoutInflater _inflater = getLayoutInflater();
			View _v = _inflater.inflate(R.layout.eps_list, parent, false);
			return new ViewHolder(_v);
		}

		@Override
		public void onBindViewHolder(ViewHolder _holder, final int _position) {
			final int pos = _position;
			final int globalPos = (pos >= 0 && pos < _globalIndices.size()) ? _globalIndices.get(pos) : pos;
			final View itemView = _holder.itemView;
			final float density = itemView.getContext().getResources().getDisplayMetrics().density;

			int minW = (int) (50 * density);
			int boxH = (int) (46 * density);
			int marginEndPx = (int) (8 * density);

			RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, boxH);
			params.setMarginEnd(marginEndPx);
			itemView.setLayoutParams(params);
			itemView.setMinimumWidth(minW);

			TextView tvEpisode = itemView.findViewById(R.id.textview1);
			if (tvEpisode != null) {
				tvEpisode.setGravity(Gravity.CENTER);
				tvEpisode.setSingleLine(true);
				tvEpisode.setMaxLines(1);
				tvEpisode.setEllipsize(TextUtils.TruncateAt.END);
				tvEpisode.setMinWidth(minW);
				tvEpisode.setPadding((int) (10 * density), 0, (int) (10 * density), 0);
			}
			final boolean isActive = (globalPos == currentEpisodeIndex);

			GradientDrawable itemBg;
			if (isActive) {
				itemBg = new GradientDrawable(
					GradientDrawable.Orientation.TL_BR,
					new int[]{Color.parseColor("#60A5FA"), Color.parseColor("#E0F2FE")}
				);
				if (tvEpisode != null) {
					tvEpisode.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
					tvEpisode.setTextColor(Color.parseColor("#0B0C10"));
					tvEpisode.setTypeface(getOutfitTypeface(), Typeface.BOLD);
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
						tvEpisode.setFontFeatureSettings("tnum");
					}
				}
			} else {
				itemBg = new GradientDrawable();
				itemBg.setColor(Color.parseColor("#12141A"));
				itemBg.setStroke(Math.max(1, (int) (1 * density)), Color.parseColor("#24FFFFFF"));
				if (tvEpisode != null) {
					tvEpisode.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
					tvEpisode.setTextColor(0xFFCBD5E1);
					tvEpisode.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
						tvEpisode.setFontFeatureSettings("tnum");
					}
				}
			}
			itemBg.setCornerRadius(12 * density);
			itemView.setBackground(itemBg);

			if (tvEpisode != null && _data != null && globalPos >= 0 && globalPos < _data.size()) {
				tvEpisode.setText(formatCleanEpisodeChip(_data.get(globalPos), pos + 1));
			}

			itemView.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					if (currentEpisodeIndex == globalPos && mediaPlayer != null && mediaPlayer.isPlaying()) {
						return;
					}
					playEpisodeByIndex(globalPos, 0);
				}
			});
		}

		@Override
		public int getItemCount() {
			return _globalIndices != null ? _globalIndices.size() : 0;
		}

		public class ViewHolder extends RecyclerView.ViewHolder {
			public ViewHolder(View v) {
				super(v);
			}
		}
	}

	public class RecyclerRekomendasiAdapter extends RecyclerView.Adapter<RecyclerRekomendasiAdapter.ViewHolder> {

		ArrayList<HashMap<String, Object>> _data;

		public RecyclerRekomendasiAdapter(ArrayList<HashMap<String, Object>> _arr) {
			_data = _arr;
		}

		@Override
		public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
			View v = getLayoutInflater().inflate(R.layout.custom_anime, parent, false);
			return new ViewHolder(v);
		}

		@Override
		public void onBindViewHolder(ViewHolder holder, int position) {
			final HashMap<String, Object> item = _data.get(position);
			View view = holder.itemView;
			float d = view.getResources().getDisplayMetrics().density;

			GridLayoutManager.LayoutParams lp = new GridLayoutManager.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT
			);
			lp.setMargins((int)(4 * d), 0, (int)(4 * d), (int)(14 * d));
			view.setLayoutParams(lp);

			TextView textTitle = view.findViewById(R.id.text_title);
			TextView textStatus = view.findViewById(R.id.text_status);
			TextView textEpisode = view.findViewById(R.id.text_episode);
			ImageView imgCover = view.findViewById(R.id.img_cover);
			View view2 = view.findViewById(R.id.view2);

			if (textStatus != null) {
				GradientDrawable statusBg = new GradientDrawable();
				statusBg.setCornerRadius(100f);
				statusBg.setColor(ThemeAccentHelper.getPrimaryColorAlpha(WatchActivity.this, 0xB3));
				textStatus.setBackground(statusBg);
				textStatus.setTextColor(Color.WHITE);
				textStatus.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
				textStatus.setText(item.get("status") != null ? item.get("status").toString() : "");
			}
			if (view2 != null) {
				view2.setBackground(new GradientDrawable(
					GradientDrawable.Orientation.BOTTOM_TOP,
					new int[]{Color.parseColor("#E6000000"), Color.parseColor("#80000000"), Color.TRANSPARENT}
				));
			}
			if (textTitle != null) {
				textTitle.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
				textTitle.setIncludeFontPadding(false);
				textTitle.setText(item.get("title") != null ? item.get("title").toString() : "");
			}
			if (textEpisode != null) {
				textEpisode.setTypeface(getOutfitTypeface(), Typeface.NORMAL);
				textEpisode.setText(item.get("episode") != null ? item.get("episode").toString() : "");
			}

			String coverUrl = item.get("cover") != null ? item.get("cover").toString().trim() : "";
			if (coverUrl.contains("i.ibb.co.com")) coverUrl = coverUrl.replace("i.ibb.co.com", "i.ibb.co");
			if (coverUrl.startsWith("http://")) coverUrl = coverUrl.replace("http://", "https://");
			if (imgCover != null && !coverUrl.isEmpty()) {
				Glide.with(getApplicationContext()).load(Uri.parse(coverUrl)).into(imgCover);
			}

			view.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					String nextSlug = item.get("slug") != null ? item.get("slug").toString() : "";
					if (!nextSlug.isEmpty()) {
						StreamExtractorHelper.prefetchForSlug(nextSlug);
						Intent intent = new Intent(WatchActivity.this, DetailActivity.class);
						intent.putExtra("slug", nextSlug);
						if (item.get("title") != null) intent.putExtra("title", item.get("title").toString());
						if (item.get("cover") != null) intent.putExtra("cover", item.get("cover").toString());
						if (item.get("banner") != null) intent.putExtra("banner", item.get("banner").toString());
						startActivity(intent);
						overridePendingTransition(R.anim.slide_up_enter, R.anim.no_anim);
					}
				}
			});
		}

		@Override
		public int getItemCount() {
			return _data.size();
		}

		public class ViewHolder extends RecyclerView.ViewHolder {
			public ViewHolder(View v) {
				super(v);
			}
		}
	}
}
