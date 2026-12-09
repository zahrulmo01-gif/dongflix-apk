package com.dongflix

import android.app.AlertDialog
import android.app.PictureInPictureParams
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Rational
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.WindowManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.collections.ArrayList
import kotlin.collections.HashMap
import kotlin.math.max

class WatchActivity : ComponentActivity() {

    companion object {
        private const val FIREBASE_DB_URL =
            "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app"
        private const val CATALOG_URL = "https://dongflix-api1.zahrulmo01.workers.dev/"
        private const val ADMIN_EMAIL = "zahrulms01@gmail.com"

        private val DEFAULT_STICKERS = listOf(
            "https://cdn-icons-png.flaticon.com/128/9408/9408175.png",
            "https://media.tenor.com/On7KVXhzuf8AAAAj/chibi-cat.gif",
            "https://cdn-icons-png.flaticon.com/128/9408/9408201.png",
            "https://media.tenor.com/2s_jOsl0e8MAAAAj/dance-happy.gif",
            "https://cdn-icons-png.flaticon.com/128/9408/9408166.png",
            "https://media.tenor.com/kHIdycPoP6AAAAAj/anime-cry.gif",
            "https://cdn-icons-png.flaticon.com/128/9408/9408224.png",
            "https://media.tenor.com/gK2J_J7KkE8AAAAj/cute-love.gif"
        )
    }

    private var currentSlug by mutableStateOf("")
    private var isFullscreenOnly by mutableStateOf(false)
    private var localFilePath by mutableStateOf("")
    private var detailTitle by mutableStateOf("Memuat...")
    private var detailSynopsis by mutableStateOf("")
    private var detailStatus by mutableStateOf("Ongoing")
    private var detailYear by mutableStateOf("2026")
    private var detailFirstGenre by mutableStateOf("-")
    private var detailAllGenres by mutableStateOf("-")
    private var detailCover by mutableStateOf("")
    private var detailDurationText by mutableStateOf("20 menit")
    private var detailViewsCount by mutableStateOf(0L)

    private var likeCount by mutableStateOf(0L)
    private var dislikeCount by mutableStateOf(0L)
    private var userReaction by mutableStateOf("")
    private var isFavoriteSaved by mutableStateOf(false)

    private val episodeList = mutableStateListOf<HashMap<String, Any?>>()
    private val rekomendasiList = mutableStateListOf<HashMap<String, Any?>>()
    private var currentEpisodeIndex by mutableStateOf(0)
    private var isNewestFirst by mutableStateOf(true)

    private val currentEpisodeServerNames = mutableStateListOf<String>()
    private val currentEpisodeServerUrls = mutableStateListOf<String>()
    private var selectedServerIndex by mutableStateOf(0)

    private val qualityNames = mutableStateListOf<String>()
    private val qualityUrls = mutableStateListOf<String>()
    private var selectedQualityIndex by mutableStateOf(0)
    private var isAutoQualityMode by mutableStateOf(true)
    private var manualLockedQualityLabel = ""

    private var currentPlayingUrl by mutableStateOf("")
    private var currentStreamReferer = ""
    private var dmSessionCookie = ""

    private var isPlayerLoading by mutableStateOf(true)
    private var isPlayingState by mutableStateOf(false)
    private var currentPosMs by mutableStateOf(0)
    private var durationMs by mutableStateOf(0)
    private var isFullscreen by mutableStateOf(false)
    private var isFillModeActive by mutableStateOf(false)
    private var isScreenLocked by mutableStateOf(false)
    private var areControlsVisible by mutableStateOf(true)
    private var currentPlaybackSpeed by mutableStateOf(1.0f)
    private var isHolding2xSpeed by mutableStateOf(false)
    private var seekFeedbackText by mutableStateOf("")
    private var wasInPipMode = false

    private var downloadStatus by mutableStateOf("idle") // idle, downloading, completed, failed
    private var downloadProgress by mutableStateOf(0)

    private val userProfileMap = mutableStateMapOf<String, HashMap<String, String>>()
    private val allUsersList = mutableStateListOf<HashMap<String, String>>()
    private val commentsList = mutableStateListOf<HashMap<String, Any?>>()
    private val stickerList = mutableStateListOf<String>()

    private var mediaPlayer: MediaPlayer? = null
    private var playerSurface: Surface? = null
    private var textureViewRef: TextureView? = null
    private var snifferWebViewRef: WebView? = null
    private val uiHandler = Handler(Looper.getMainLooper())
    private var extractionRequestToken = 0
    private var hasRetriedExpiredStream = false
    private var hasAutoDowngradedCurrentStream = false
    private var hasRewardedWatchExp = false
    private var lastViewedSlugEpisodeKey = ""
    private var lastHistorySyncMs = 0L
    private var savedSeekPosition = 0
    private var currentVideoWidth = 0
    private var currentVideoHeight = 0
    private var isResumingFromMiniPlayer = false
    private var measuredDownMbps = -1.0
    private var networkReqStartMs = 0L

    private lateinit var reqWatch: RequestNetwork
    private var commentsRef: DatabaseReference? = null
    private var commentsListener: ValueEventListener? = null
    private var statsRef: DatabaseReference? = null
    private var statsListener: ValueEventListener? = null
    private var viewsTotalRef: DatabaseReference? = null
    private var viewsTotalListener: ValueEventListener? = null
    private var favoriteRef: DatabaseReference? = null
    private var favoriteListener: ValueEventListener? = null
    private var downloadProgressReceiver: BroadcastReceiver? = null

    private var stallWatcher: QualityController.StallWatcher? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        DongflixThemeHelper.enableEdgeToEdgeTransparentBars(this)

        currentSlug = intent.getStringExtra("slug")?.trim() ?: ""
        localFilePath = intent.getStringExtra("local_file_path")?.trim() ?: ""
        isFullscreenOnly = intent.getBooleanExtra("fullscreen_only", false)
        val localTitle = intent.getStringExtra("local_title")?.trim() ?: ""
        val localEp = intent.getStringExtra("local_episode")?.trim() ?: ""

        reqWatch = RequestNetwork(this)
        stickerList.addAll(DEFAULT_STICKERS)

        registerDownloadReceiver()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isFullscreen && !isFullscreenOnly) {
                    toggleFullscreen(false)
                } else if (isFullscreenOnly) {
                    stopActivePlayerFast()
                    finish()
                } else {
                    minimizeToMiniPlayer()
                }
            }
        })

        if (localFilePath.isNotEmpty()) {
            detailTitle = localTitle.ifEmpty { "Video Offline" }
            if (isFullscreenOnly) toggleFullscreen(true)
            playVideoUrl(localFilePath, 0)
        } else {
            attachStatsListener()
            attachFavoriteListener()
            attachCommentsListener()
            loadUsersAndStickers()
            checkResumeOrFetch()
        }

        setContent {
            DongflixComposeTheme {
                WatchScreen()
            }
        }
    }

    private fun registerDownloadReceiver() {
        downloadProgressReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                refreshDownloadStatus()
            }
        }
        try {
            ContextCompat.registerReceiver(
                this,
                downloadProgressReceiver,
                IntentFilter(DongflixDownloadManager.ACTION_DOWNLOAD_PROGRESS),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        } catch (_: Exception) {}
    }

    private fun checkResumeOrFetch() {
        val mgr = DongflixPlayerManager.getInstance()
        val resumeFlag = intent.getBooleanExtra("resume_mini_player", false)
        if ((resumeFlag || (mgr.isMiniPlayerActive && currentSlug == mgr.activeSlug)) && mgr.sharedMediaPlayer != null) {
            isResumingFromMiniPlayer = true
            mediaPlayer = mgr.sharedMediaPlayer
            mgr.isMiniPlayerActive = false

            currentPlayingUrl = mgr.activeStreamUrl
            currentEpisodeIndex = mgr.activeEpisodeIndex
            selectedServerIndex = mgr.activeSelectedServerIndex
            selectedQualityIndex = mgr.activeSelectedQualityIndex
            isAutoQualityMode = mgr.activeIsAutoQuality

            if (mgr.activeEpisodeList.isNotEmpty()) {
                episodeList.clear()
                mgr.activeEpisodeList.forEach { episodeList.add(HashMap(it)) }
            }
            if (mgr.activeServerNames.isNotEmpty()) {
                currentEpisodeServerNames.clear()
                currentEpisodeServerNames.addAll(mgr.activeServerNames)
                currentEpisodeServerUrls.clear()
                currentEpisodeServerUrls.addAll(mgr.activeServerUrls)
            }
            if (mgr.activeQualityNames.isNotEmpty()) {
                qualityNames.clear()
                qualityNames.addAll(mgr.activeQualityNames)
                qualityUrls.clear()
                qualityUrls.addAll(mgr.activeQualityUrls)
            }
            if (mgr.cachedAllCatalogJson.isNotEmpty()) handleCatalogJson(mgr.cachedAllCatalogJson)
            if (mgr.cachedEpisodesJson.isNotEmpty()) handleEpisodesJson(mgr.cachedEpisodesJson, true)

            mediaPlayer?.let { mp ->
                try {
                    isPlayerLoading = false
                    isPlayingState = mp.isPlaying
                    durationMs = mp.duration.coerceAtLeast(0)
                    currentPosMs = mp.currentPosition.coerceAtLeast(0)
                    currentVideoWidth = mp.videoWidth
                    currentVideoHeight = mp.videoHeight
                    playerSurface?.let { if (it.isValid) mp.setSurface(it) }
                } catch (_: Exception) {}
            }
            refreshDownloadStatus()
        } else {
            mgr.stopAndCloseEverything(this)
            networkReqStartMs = System.currentTimeMillis()
            val listener = object : RequestNetwork.RequestListener {
                override fun onResponse(tag: String, response: String, responseHeaders: HashMap<String, Any>) {
                    if (isFinishing || isDestroyed) return
                    if (networkReqStartMs > 0L && response.length > 1024) {
                        val elapsedMs = max(1L, System.currentTimeMillis() - networkReqStartMs)
                        val mbps = (response.length * 8.0) / (elapsedMs * 1000.0)
                        if (measuredDownMbps < 0.0 || mbps > measuredDownMbps) measuredDownMbps = mbps
                    }
                    if (tag == "slug") {
                        DongflixPlayerManager.getInstance().cachedEpisodesJson = response
                        handleEpisodesJson(response, false)
                    } else {
                        DongflixPlayerManager.getInstance().cachedAllCatalogJson = response
                        handleCatalogJson(response)
                    }
                }

                override fun onErrorResponse(tag: String, message: String) {}
            }
            reqWatch.startRequestNetwork("GET", CATALOG_URL, "", listener)
            reqWatch.startRequestNetwork("GET", "$CATALOG_URL?slug=$currentSlug", "slug", listener)
        }
    }

    private fun handleEpisodesJson(response: String, fromCache: Boolean) {
        val parsed: ArrayList<HashMap<String, Any?>> = try {
            Gson().fromJson(response, object : TypeToken<ArrayList<HashMap<String, Any?>>>() {}.type)
                ?: ArrayList()
        } catch (_: Exception) {
            ArrayList()
        }
        if (parsed.isEmpty()) return
        parsed.reverse()
        isNewestFirst = true
        episodeList.clear()
        episodeList.addAll(parsed)

        if (fromCache || isResumingFromMiniPlayer) {
            currentEpisodeIndex = DongflixPlayerManager.getInstance().activeEpisodeIndex
                .coerceIn(0, max(0, episodeList.size - 1))
            refreshDownloadStatus()
        } else {
            val reqEpPath = intent.getStringExtra("epPath")?.trim() ?: ""
            val reqPosMs = intent.getLongExtra("positionMs", 0L).toInt()
            var targetIdx = (episodeList.size - 1).coerceAtLeast(0)
            if (reqEpPath.isNotEmpty()) {
                val foundIdx = episodeList.indexOfFirst {
                    it["path"]?.toString()?.trim() == reqEpPath || it["link"]?.toString()?.trim() == reqEpPath
                }
                if (foundIdx >= 0) targetIdx = foundIdx
            }
            playEpisodeByIndex(targetIdx, reqPosMs)
        }
    }

    private fun handleCatalogJson(response: String) {
        try {
            val jsonArray = JSONArray(response)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                if (currentSlug == obj.optString("slug")) {
                    detailTitle = obj.optString("title")
                    detailSynopsis = obj.optString("synopsis")
                        .replace(Regex("\\[[^\\x20-\\x7E]+\\]"), "")
                        .replace(Regex("[^\\x20-\\x7E\\n]"), "")
                        .trim()
                    detailStatus = obj.optString("status", "Ongoing").ifEmpty { "Ongoing" }
                    val durRaw = obj.optString("duration", "").trim()
                    if (durRaw.isNotEmpty()) {
                        val onlyNum = durRaw.replace(Regex("[^0-9]"), "")
                        detailDurationText = if (onlyNum.isNotEmpty()) "$onlyNum menit" else durRaw
                    }
                    var cov = obj.optString("cover").trim().replace("i.ibb.co.com", "i.ibb.co")
                    if (cov.startsWith("http://")) cov = cov.replace("http://", "https://")
                    detailCover = cov

                    val released = obj.optString("released")
                    if (released.length >= 4) detailYear = released.takeLast(4)

                    val genresArray = obj.optJSONArray("genres")
                    val gList = mutableListOf<String>()
                    if (genresArray != null) {
                        for (g in 0 until genresArray.length()) {
                            val gs = genresArray.optString(g).trim()
                            if (gs.isNotEmpty()) gList.add(gs)
                        }
                    }
                    detailFirstGenre = gList.firstOrNull() ?: "-"
                    detailAllGenres = if (gList.isNotEmpty()) gList.joinToString(", ") else "-"
                    DongflixPlayerManager.getInstance().activeTitle = detailTitle
                    DongflixPlayerManager.getInstance().activeCoverUrl = detailCover
                    refreshDownloadStatus()
                    break
                }
            }
            val allList: ArrayList<HashMap<String, Any?>> = Gson().fromJson(
                response, object : TypeToken<ArrayList<HashMap<String, Any?>>>() {}.type
            ) ?: ArrayList()
            rekomendasiList.clear()
            rekomendasiList.addAll(
                allList.filter { it["slug"]?.toString() != currentSlug }.take(6)
            )
        } catch (_: Exception) {}
    }

    private fun playEpisodeByIndex(targetIndex: Int, initialSeekMs: Int = 0) {
        if (targetIndex < 0 || targetIndex >= episodeList.size) return
        currentEpisodeIndex = targetIndex
        hasRetriedExpiredStream = false
        savedSeekPosition = max(0, initialSeekMs)
        refreshDownloadStatus()
        incrementEpisodeViewCount()

        val item = episodeList[targetIndex]
        val rawServers = item["servers"] ?: return
        currentEpisodeServerNames.clear()
        currentEpisodeServerUrls.clear()

        try {
            val sArray = when (rawServers) {
                is JSONArray -> rawServers
                is List<*> -> JSONArray(rawServers)
                else -> JSONArray(rawServers.toString())
            }
            for (i in 0 until sArray.length()) {
                val obj = sArray.getJSONObject(i)
                val sName = obj.optString("name", "Server ${i + 1}")
                val sLink = obj.optString("link")
                if (sLink.isNotEmpty()) {
                    currentEpisodeServerNames.add(sName)
                    currentEpisodeServerUrls.add(sLink)
                }
            }
        } catch (_: Exception) {
            return
        }

        if (currentEpisodeServerUrls.isEmpty()) return
        var targetSrv = 0
        for (i in currentEpisodeServerNames.indices) {
            val n = currentEpisodeServerNames[i].lowercase(Locale.US)
            if (n.contains("ok") || n.contains("odnoklassniki")) {
                targetSrv = i
                break
            }
        }
        selectedServerIndex = targetSrv
        extractStream(currentEpisodeServerNames[targetSrv], currentEpisodeServerUrls[targetSrv], savedSeekPosition)
    }

    private fun extractStream(server: String, targetUrl: String, seekOnReadyMs: Int = 0) {
        if (targetUrl.trim().isEmpty()) return
        val reqToken = ++extractionRequestToken
        stopActivePlayerFast()
        isPlayerLoading = true

        StreamExtractorHelper.extract(server, targetUrl, object : StreamExtractorHelper.ExtractionCallback {
            override fun onSuccess(
                qualityLabels: ArrayList<String>,
                streamUrls: ArrayList<String>,
                referer: String,
                dmCookie: String
            ) {
                if (reqToken != extractionRequestToken || isFinishing || isDestroyed) return
                currentStreamReferer = referer
                if (dmCookie.isNotEmpty()) dmSessionCookie = dmCookie
                qualityNames.clear()
                qualityUrls.clear()
                qualityNames.addAll(qualityLabels)
                qualityUrls.addAll(streamUrls)
                if (qualityUrls.isEmpty()) return

                val kbps = if (measuredDownMbps > 0.0) (measuredDownMbps * 1000).toInt()
                else QualityController.estimateKbps(this@WatchActivity)
                selectedQualityIndex = if (isAutoQualityMode || manualLockedQualityLabel.isEmpty()) {
                    isAutoQualityMode = true
                    QualityController.initialIndex(this@WatchActivity, qualityNames, kbps)
                } else {
                    val idx = qualityNames.indexOfFirst {
                        StreamExtractorHelper.normalizeResolutionToP(it).equals(manualLockedQualityLabel, ignoreCase = true)
                    }
                    if (idx >= 0) idx else 0
                }
                playVideoUrl(qualityUrls[selectedQualityIndex.coerceIn(0, qualityUrls.lastIndex)], seekOnReadyMs)
            }

            override fun onNeedSniffer(snifferUrl: String, referer: String) {
                if (reqToken != extractionRequestToken || isFinishing || isDestroyed) return
                currentStreamReferer = referer
                uiHandler.post {
                    snifferWebViewRef?.let { wv ->
                        wv.loadUrl(snifferUrl)
                    }
                }
            }
        })
    }

    private fun playVideoUrl(rawUrl: String, targetSeek: Int) {
        if (rawUrl.trim().isEmpty()) return
        var cleanUrl = rawUrl.trim()
        if (cleanUrl.startsWith("Https://")) cleanUrl = "https://" + cleanUrl.substring(8)
        else if (cleanUrl.startsWith("Http://")) cleanUrl = "http://" + cleanUrl.substring(7)

        currentPlayingUrl = cleanUrl
        savedSeekPosition = targetSeek
        hasAutoDowngradedCurrentStream = false
        stallWatcher?.release()
        isPlayerLoading = true
        stopActivePlayerFast()

        try {
            val mp = MediaPlayer()
            mediaPlayer = mp
            playerSurface?.let { if (it.isValid) mp.setSurface(it) }

            val headers = HashMap<String, String>()
            headers["User-Agent"] =
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
            when {
                cleanUrl.contains("ok.ru") || cleanUrl.contains("odnoklassniki") || cleanUrl.contains("okcdn") ->
                    headers["Referer"] = "https://ok.ru/"
                cleanUrl.contains("dailymotion") || cleanUrl.contains("dmcdn") -> {
                    headers["Referer"] = "https://geo.dailymotion.com/"
                    headers["Origin"] = "https://geo.dailymotion.com"
                    if (dmSessionCookie.isNotEmpty()) headers["Cookie"] = dmSessionCookie
                }
                cleanUrl.contains("rumble") -> headers["Referer"] = "https://rumble.com/"
                cleanUrl.contains("odysee") || cleanUrl.contains("odycdn") -> headers["Referer"] = "https://odysee.com/"
                currentStreamReferer.isNotEmpty() -> headers["Referer"] = currentStreamReferer
            }
            headers["Accept"] = "*/*"

            if (cleanUrl.startsWith("/") || cleanUrl.startsWith("file://")) {
                val fp = if (cleanUrl.startsWith("file://")) cleanUrl.substring(7) else cleanUrl
                mp.setDataSource(this, Uri.fromFile(File(fp)))
            } else {
                mp.setDataSource(this, Uri.parse(cleanUrl), headers)
            }
            mp.setAudioStreamType(AudioManager.STREAM_MUSIC)

            mp.setOnPreparedListener { readyMp ->
                if (isFinishing || isDestroyed) return@setOnPreparedListener
                isPlayerLoading = false
                stallWatcher?.onBufferingEnd()
                durationMs = readyMp.duration.coerceAtLeast(0)
                currentVideoWidth = readyMp.videoWidth
                currentVideoHeight = readyMp.videoHeight
                textureViewRef?.let { applyTextureTransform(it) }
                if (savedSeekPosition > 0) readyMp.seekTo(savedSeekPosition)
                readyMp.start()
                isPlayingState = true
                if (!hasRewardedWatchExp && !isFullscreenOnly) {
                    hasRewardedWatchExp = true
                    addExpToCurrentUser(100L + Random().nextInt(100))
                }
            }

            mp.setOnVideoSizeChangedListener { _, w, h ->
                if (w > 0 && h > 0) {
                    currentVideoWidth = w
                    currentVideoHeight = h
                    textureViewRef?.let { applyTextureTransform(it) }
                }
            }

            if (isAutoQualityMode && qualityNames.size > 1) {
                stallWatcher = QualityController.StallWatcher(
                    qualityNames.toList(),
                    selectedQualityIndex,
                    object : QualityController.StallWatcher.OnDowngrade {
                        override fun onDowngrade(newIndex: Int, newLabel: String) {
                            if (!isAutoQualityMode || isFinishing || isDestroyed) return
                            if (newIndex in 0 until qualityUrls.size) {
                                hasAutoDowngradedCurrentStream = true
                                selectedQualityIndex = newIndex
                                DongflixToast.show(this@WatchActivity, "Jaringan lambat, kualitas diturunkan ke $newLabel")
                                playVideoUrl(qualityUrls[newIndex], currentPosMs)
                            }
                        }
                    }
                )
                mp.setOnInfoListener { _, what, _ ->
                    when (what) {
                        MediaPlayer.MEDIA_INFO_BUFFERING_START -> stallWatcher?.onBufferingStart(isPlayerLoading)
                        MediaPlayer.MEDIA_INFO_BUFFERING_END -> stallWatcher?.onBufferingEnd()
                    }
                    false
                }
            }

            mp.setOnCompletionListener {
                isPlayingState = false
                if (!isFullscreenOnly && currentEpisodeIndex > 0) {
                    playEpisodeByIndex(currentEpisodeIndex - 1, 0)
                }
            }

            mp.setOnErrorListener { _, _, _ ->
                isPlayerLoading = false
                if (isAutoQualityMode && !hasAutoDowngradedCurrentStream) {
                    val nextIdx = QualityController.lowerIndex(qualityNames, selectedQualityIndex)
                    if (nextIdx >= 0 && nextIdx < qualityUrls.size) {
                        hasAutoDowngradedCurrentStream = true
                        selectedQualityIndex = nextIdx
                        val lbl = qualityNames.getOrNull(nextIdx) ?: ""
                        DongflixToast.show(this, "Kualitas diturunkan ke $lbl")
                        playVideoUrl(qualityUrls[nextIdx], currentPosMs)
                        return@setOnErrorListener true
                    }
                }
                DongflixToast.show(this, "Gagal memuat stream, coba server lain")
                true
            }

            mp.prepareAsync()
        } catch (_: Exception) {
            isPlayerLoading = false
        }
    }

    private fun stopActivePlayerFast() {
        mediaPlayer?.let { mp ->
            try {
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            } catch (_: Exception) {}
        }
        mediaPlayer = null
        isPlayingState = false
    }

    private fun toggleFullscreen(enable: Boolean) {
        isFullscreen = enable
        requestedOrientation = if (enable) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (enable) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun minimizeToMiniPlayer() {
        val prefs = getSharedPreferences("dongflix_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("mini_player_enabled", true)) {
            saveWatchHistoryToFirebase(currentPosMs, durationMs)
            DongflixPlayerManager.getInstance().stopAndCloseEverything(this)
            finish()
            return
        }
        saveWatchHistoryToFirebase(currentPosMs, durationMs)
        val mp = mediaPlayer
        if (mp != null && currentPlayingUrl.isNotEmpty()) {
            val mgr = DongflixPlayerManager.getInstance()
            mgr.sharedMediaPlayer = mp
            mgr.isMiniPlayerActive = true
            mgr.userPausedMiniPlayer = try { !mp.isPlaying } catch (_: Exception) { false }
            mgr.activeSlug = currentSlug
            mgr.activeTitle = detailTitle
            mgr.activeCoverUrl = detailCover
            mgr.activeStreamUrl = currentPlayingUrl
            mgr.activeEpisodeIndex = currentEpisodeIndex
            val nonNullEpisodes = ArrayList<HashMap<String, Any>>()
            episodeList.forEach { epMap ->
                val cleanMap = HashMap<String, Any>()
                epMap.forEach { (k, v) -> if (v != null) cleanMap[k] = v }
                nonNullEpisodes.add(cleanMap)
            }
            mgr.activeEpisodeList = nonNullEpisodes
            mgr.activeServerName = currentEpisodeServerNames.getOrNull(selectedServerIndex) ?: ""
            mgr.activeSelectedServerIndex = selectedServerIndex
            mgr.activeServerNames = ArrayList(currentEpisodeServerNames)
            mgr.activeServerUrls = ArrayList(currentEpisodeServerUrls)
            mgr.activeQualityNames = ArrayList(qualityNames)
            mgr.activeQualityUrls = ArrayList(qualityUrls)
            mgr.activeSelectedQualityIndex = selectedQualityIndex
            mgr.activeIsAutoQuality = isAutoQualityMode
            mgr.activeEpisodeLabel = episodeList.getOrNull(currentEpisodeIndex)
                ?.get("episode")?.toString()?.replace("Ep ", "")?.replace("Eps ", "")?.trim()
                ?: (currentEpisodeIndex + 1).toString()
            mgr.updatePlaybackNotification(this)
            try { mp.setSurface(null) } catch (_: Exception) {}
            mediaPlayer = null
        }
        finish()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val pipEnabled = getSharedPreferences("dongflix_prefs", Context.MODE_PRIVATE)
            .getBoolean("pip_enabled", false)
        if (pipEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            mediaPlayer != null && !isFinishing && !isDestroyed &&
            !DongflixPlayerManager.getInstance().isMiniPlayerActive
        ) {
            try {
                if (mediaPlayer?.isPlaying == true) {
                    val ratio = if (currentVideoWidth > 0 && currentVideoHeight > 0) {
                        Rational(currentVideoWidth, currentVideoHeight)
                    } else Rational(16, 9)
                    enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(ratio).build())
                }
            } catch (_: Exception) {}
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        val exitedPip = !isInPictureInPictureMode && wasInPipMode
        wasInPipMode = isInPictureInPictureMode
        areControlsVisible = !isInPictureInPictureMode
        if (exitedPip && lifecycle.currentState != androidx.lifecycle.Lifecycle.State.RESUMED) {
            try {
                if (mediaPlayer?.isPlaying == true) {
                    mediaPlayer?.pause()
                    isPlayingState = false
                }
            } catch (_: Exception) {}
        }
    }

    override fun onPause() {
        super.onPause()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode) return
        if (mediaPlayer != null && !DongflixPlayerManager.getInstance().isMiniPlayerActive) {
            saveWatchHistoryToFirebase(currentPosMs, durationMs)
            try {
                if (mediaPlayer?.isPlaying == true) {
                    mediaPlayer?.pause()
                    isPlayingState = false
                }
            } catch (_: Exception) {}
        }
    }

    private fun getSanitizedSlugKey(): String = currentSlug.replace(".", "_").replace("/", "_")

    private fun getCurrentUserKey(): String {
        val u = FirebaseAuth.getInstance().currentUser ?: return ""
        val email = u.email?.trim()?.lowercase(Locale.US) ?: ""
        return if (email.isNotEmpty()) email.replace(".", ",") else u.uid
    }

    private fun saveWatchHistoryToFirebase(posMs: Int, durMs: Int) {
        if (currentSlug.isEmpty() || isFullscreenOnly) return
        val uKey = getCurrentUserKey()
        if (uKey.isEmpty()) return
        val epItem = episodeList.getOrNull(currentEpisodeIndex)
        val epLabel = epItem?.get("episode")?.toString() ?: "Ep ${currentEpisodeIndex + 1}"
        val epPath = epItem?.get("path")?.toString() ?: epItem?.get("link")?.toString() ?: ""

        val payload = hashMapOf<String, Any>(
            "slug" to currentSlug,
            "title" to detailTitle,
            "poster" to detailCover,
            "episode" to epLabel,
            "epPath" to epPath,
            "positionMs" to posMs.toLong(),
            "durationMs" to durMs.toLong(),
            "updatedAt" to System.currentTimeMillis()
        )
        FirebaseDatabase.getInstance(FIREBASE_DB_URL)
            .getReference("users").child(uKey).child("history").child(getSanitizedSlugKey())
            .setValue(payload)
    }

    private fun attachStatsListener() {
        if (currentSlug.isEmpty()) return
        val slugKey = getSanitizedSlugKey()
        val uKey = getCurrentUserKey()
        statsRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("media_stats").child(slugKey)
        statsListener = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                likeCount = (snap.child("likes").value as? Number)?.toLong() ?: 0L
                dislikeCount = (snap.child("dislikes").value as? Number)?.toLong() ?: 0L
                userReaction = if (uKey.isNotEmpty()) {
                    snap.child("reactions").child(uKey).value?.toString()?.trim() ?: ""
                } else ""
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        statsRef?.addValueEventListener(statsListener!!)

        viewsTotalRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("views_total").child(currentSlug)
        viewsTotalListener = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                detailViewsCount = (snap.value as? Number)?.toLong() ?: 0L
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        viewsTotalRef?.addValueEventListener(viewsTotalListener!!)
    }

    private fun incrementEpisodeViewCount() {
        if (currentSlug.isEmpty()) return
        val marker = "$currentSlug#$currentEpisodeIndex"
        if (marker == lastViewedSlugEpisodeKey) return
        lastViewedSlugEpisodeKey = marker
        FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("views_total").child(currentSlug)
            .runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val cur = (currentData.value as? Number)?.toLong() ?: 0L
                    currentData.value = cur + 1L
                    return Transaction.success(currentData)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {}
            })
    }

    private fun toggleReaction(target: String) {
        if (currentSlug.isEmpty()) return
        val uKey = getCurrentUserKey()
        if (uKey.isEmpty()) {
            DongflixToast.show(this, "Silakan login untuk memberi like atau dislike")
            return
        }
        val prevBefore = userReaction
        statsRef?.runTransaction(object : Transaction.Handler {
            override fun doTransaction(currentData: MutableData): Transaction.Result {
                var curLikes = (currentData.child("likes").value as? Number)?.toLong() ?: 0L
                var curDislikes = (currentData.child("dislikes").value as? Number)?.toLong() ?: 0L
                val prev = currentData.child("reactions").child(uKey).value?.toString()?.trim() ?: ""
                val next = if (target == prev) {
                    if (prev == "like") curLikes = max(0L, curLikes - 1L)
                    else if (prev == "dislike") curDislikes = max(0L, curDislikes - 1L)
                    ""
                } else {
                    if (prev == "like") curLikes = max(0L, curLikes - 1L)
                    else if (prev == "dislike") curDislikes = max(0L, curDislikes - 1L)
                    if (target == "like") curLikes += 1L else if (target == "dislike") curDislikes += 1L
                    target
                }
                currentData.child("likes").value = curLikes
                currentData.child("dislikes").value = curDislikes
                currentData.child("reactions").child(uKey).value = if (next.isEmpty()) null else next
                return Transaction.success(currentData)
            }

            override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                if (committed && currentData != null) {
                    val nextR = currentData.child("reactions").child(uKey).value?.toString()?.trim() ?: ""
                    if (nextR == "like" && prevBefore != "like") {
                        addExpToCurrentUser(300L + Random().nextInt(100))
                    }
                }
            }
        })
    }

    private fun attachFavoriteListener() {
        val uKey = getCurrentUserKey()
        if (uKey.isEmpty() || currentSlug.isEmpty()) return
        favoriteRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
            .getReference("users").child(uKey).child("favorites").child(getSanitizedSlugKey())
        favoriteListener = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                isFavoriteSaved = snap.exists()
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        favoriteRef?.addValueEventListener(favoriteListener!!)
    }

    private fun toggleFavorite() {
        val uKey = getCurrentUserKey()
        if (uKey.isEmpty()) {
            DongflixToast.show(this, "Silakan login untuk menyimpan favorit")
            return
        }
        val favPrefs = getSharedPreferences("dongflix_favorites", Context.MODE_PRIVATE)
        if (isFavoriteSaved) {
            favoriteRef?.removeValue()
            favPrefs.edit().remove("fav_$currentSlug").apply()
            DongflixToast.show(this, "Dihapus dari Daftarku")
        } else {
            val payload = hashMapOf<String, Any>(
                "slug" to currentSlug,
                "title" to detailTitle,
                "poster" to detailCover,
                "status" to detailStatus,
                "updatedAt" to System.currentTimeMillis()
            )
            favoriteRef?.setValue(payload)
            favPrefs.edit().putString("fav_$currentSlug", Gson().toJson(payload)).apply()
            DongflixToast.show(this, "Disimpan ke Daftarku")
        }
    }

    private fun refreshDownloadStatus() {
        val epLabel = episodeList.getOrNull(currentEpisodeIndex)?.get("episode")?.toString()
            ?: "Ep ${currentEpisodeIndex + 1}"
        val taskId = DongflixDownloadManager.computeTaskId(detailTitle, epLabel)
        val task = DongflixDownloadManager.getInstance().getTaskById(this, taskId)
        if (task == null) {
            downloadStatus = "idle"
            downloadProgress = 0
        } else {
            downloadStatus = task["status"]?.toString() ?: "downloading"
            downloadProgress = (task["progress"] as? Number)?.toInt() ?: 0
        }
    }

    private fun attachCommentsListener() {
        if (currentSlug.isEmpty()) return
        commentsRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
            .getReference("comments").child(getSanitizedSlugKey())
        commentsListener = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                val list = mutableListOf<HashMap<String, Any?>>()
                for (c in snap.children) {
                    val m = c.value as? Map<*, *> ?: continue
                    val copy = HashMap<String, Any?>()
                    for ((k, v) in m) if (k != null) copy[k.toString()] = v
                    copy["_id"] = c.key
                    list.add(copy)
                }
                list.sortByDescending { (it["timestamp"] as? Number)?.toLong() ?: 0L }
                commentsList.clear()
                commentsList.addAll(list)
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        commentsRef?.addValueEventListener(commentsListener!!)
    }

    private fun loadUsersAndStickers() {
        val db = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
        db.getReference("users").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                userProfileMap.clear()
                allUsersList.clear()
                for (c in snap.children) {
                    val k = c.key ?: continue
                    val m = c.value as? Map<*, *> ?: continue
                    val u = HashMap<String, String>()
                    for ((mk, mv) in m) if (mk != null && mv != null) u[mk.toString()] = mv.toString()
                    u["_key"] = k
                    userProfileMap[k] = u
                    allUsersList.add(u)
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
        db.getReference("stickers").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                if (!snap.exists()) return
                val fetched = mutableListOf<String>()
                for (c in snap.children) {
                    val v = c.value
                    if (v is String && v.trim().isNotEmpty()) fetched.add(v.trim())
                }
                if (fetched.isNotEmpty()) {
                    stickerList.clear()
                    stickerList.addAll(fetched)
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun addExpToCurrentUser(amount: Long) {
        val uKey = getCurrentUserKey()
        if (uKey.isEmpty() || amount <= 0L) return
        val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users").child(uKey)
            .runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val cur = (currentData.child("exp").value as? Number)?.toLong() ?: 0L
                    currentData.child("exp").value = cur + amount
                    val savedDate = currentData.child("expTodayDate").value?.toString()?.trim() ?: ""
                    val curToday = if (todayDate == savedDate) {
                        (currentData.child("expToday").value as? Number)?.toLong() ?: 0L
                    } else 0L
                    currentData.child("expTodayDate").value = todayDate
                    currentData.child("expToday").value = curToday + amount
                    return Transaction.success(currentData)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {}
            })
    }

    private fun applyTextureTransform(tv: TextureView) {
        val vw = currentVideoWidth.toFloat()
        val vh = currentVideoHeight.toFloat()
        val tw = tv.width.toFloat()
        val th = tv.height.toFloat()
        if (vw <= 0f || vh <= 0f || tw <= 0f || th <= 0f) return
        val videoAspect = vw / vh
        val viewAspect = tw / th
        val sx: Float
        val sy: Float
        if (isFillModeActive) {
            if (videoAspect > viewAspect) {
                sx = videoAspect / viewAspect
                sy = 1f
            } else {
                sx = 1f
                sy = viewAspect / videoAspect
            }
        } else {
            if (videoAspect > viewAspect) {
                sx = 1f
                sy = viewAspect / videoAspect
            } else {
                sx = videoAspect / viewAspect
                sy = 1f
            }
        }
        val m = Matrix()
        m.setScale(sx, sy, tw / 2f, th / 2f)
        tv.setTransform(m)
    }

    private fun formatTime(ms: Int): String {
        val totalSec = max(0, ms / 1000)
        val m = totalSec / 60
        val s = totalSec % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    private fun formatViewsText(views: Long): String = when {
        views >= 1_000_000L -> String.format(Locale.US, "%.1fjt ditonton", views / 1_000_000.0)
        views >= 1_000L -> String.format(Locale.US, "%.0frb ditonton", views / 1_000.0)
        else -> "$views ditonton"
    }

    @Composable
    private fun WatchScreen() {
        val ctx = LocalContext.current

        var showAllEpisodesSheet by remember { mutableStateOf(false) }
        var showCommentSheet by remember { mutableStateOf(false) }
        var showDetailSheet by remember { mutableStateOf(false) }
        var showSettingsSheet by remember { mutableStateOf(false) }
        var showSpeedDialog by remember { mutableStateOf(false) }
        var showServerDialog by remember { mutableStateOf(false) }
        var showQualityDialog by remember { mutableStateOf(false) }
        var showReportSheet by remember { mutableStateOf(false) }
        var isLightDimModeActive by remember { mutableStateOf(false) }
        var isAmbientCinemaActive by remember { mutableStateOf(false) }

        // Progress polling loop
        LaunchedEffect(isPlayingState) {
            while (true) {
                mediaPlayer?.let { mp ->
                    try {
                        if (mp.isPlaying) {
                            currentPosMs = mp.currentPosition
                            if (durationMs <= 0) durationMs = mp.duration.coerceAtLeast(0)
                            if (System.currentTimeMillis() - lastHistorySyncMs > 15000L) {
                                lastHistorySyncMs = System.currentTimeMillis()
                                saveWatchHistoryToFirebase(currentPosMs, durationMs)
                            }
                        }
                    } catch (_: Exception) {}
                }
                delay(500L)
            }
        }

        // Auto-hide controls
        LaunchedEffect(areControlsVisible, isPlayingState) {
            if (areControlsVisible && isPlayingState) {
                delay(4000L)
                areControlsVisible = false
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0C10))
                .then(if (!isFullscreen) Modifier.statusBarsPadding() else Modifier)
        ) {
            // Video Player Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isFullscreen) Modifier.fillMaxHeight() else Modifier.height(220.dp))
                    .background(
                        if (isAmbientCinemaActive) {
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(Color(0xFF0A1628), Color.Black, Color(0xFF0A1628))
                            )
                        } else {
                            androidx.compose.ui.graphics.SolidColor(Color.Black)
                        }
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { areControlsVisible = !areControlsVisible },
                            onDoubleTap = { offset ->
                                val halfW = size.width / 2f
                                val mp = mediaPlayer ?: return@detectTapGestures
                                try {
                                    val delta = if (offset.x < halfW) -10000 else 10000
                                    val next = (mp.currentPosition + delta).coerceIn(0, max(0, mp.duration))
                                    mp.seekTo(next)
                                    currentPosMs = next
                                    seekFeedbackText = if (delta < 0) "-10d" else "+10d"
                                } catch (_: Exception) {}
                            },
                            onLongPress = {
                                if (mediaPlayer?.isPlaying == true) {
                                    isHolding2xSpeed = true
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                        try {
                                            mediaPlayer?.playbackParams =
                                                (mediaPlayer?.playbackParams ?: PlaybackParams()).setSpeed(2.0f)
                                        } catch (_: Exception) {}
                                    }
                                }
                            },
                            onPress = {
                                tryAwaitRelease()
                                if (isHolding2xSpeed) {
                                    isHolding2xSpeed = false
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                        try {
                                            mediaPlayer?.playbackParams =
                                                (mediaPlayer?.playbackParams ?: PlaybackParams()).setSpeed(currentPlaybackSpeed)
                                        } catch (_: Exception) {}
                                    }
                                }
                            }
                        )
                    }
            ) {
                AndroidView(
                    factory = { c ->
                        TextureView(c).apply {
                            textureViewRef = this
                            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                                    playerSurface?.release()
                                    playerSurface = Surface(st)
                                    mediaPlayer?.setSurface(playerSurface)
                                }

                                override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                                    applyTextureTransform(this@apply)
                                }
                                override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                    playerSurface?.release()
                                    playerSurface = null
                                    return true
                                }

                                override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                            }
                        }
                    },
                    update = { tv -> applyTextureTransform(tv) },
                    modifier = Modifier.fillMaxSize()
                )

                // Hidden Sniffer WebView
                AndroidView(
                    factory = { c ->
                        WebView(c).apply {
                            snifferWebViewRef = this
                            visibility = View.GONE
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    val url = request?.url?.toString() ?: ""
                                    if (url.contains(".mp4") || url.contains(".m3u8")) {
                                        uiHandler.post {
                                            if (currentPlayingUrl != url) {
                                                playVideoUrl(url, savedSeekPosition)
                                            }
                                        }
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }
                            }
                        }
                    },
                    modifier = Modifier.size(1.dp)
                )

                if (seekFeedbackText.isNotEmpty()) {
                    LaunchedEffect(seekFeedbackText) {
                        delay(700L)
                        seekFeedbackText = ""
                    }
                    Text(
                        text = seekFeedbackText,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xAA000000))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                if (isHolding2xSpeed) {
                    Text(
                        text = "2x Kecepatan >>",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xAA000000))
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                if (isPlayerLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 3.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(38.dp)
                    )
                }

                if (areControlsVisible) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x55000000))
                    ) {
                        // Top bar
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                if (isFullscreen && !isFullscreenOnly) toggleFullscreen(false)
                                else if (isFullscreenOnly) {
                                    stopActivePlayerFast()
                                    finish()
                                } else minimizeToMiniPlayer()
                            }) {
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_back_arrow),
                                    contentDescription = "Tutup",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clickable { isFillModeActive = !isFillModeActive }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_fill),
                                    contentDescription = "Fill",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isFillModeActive) "Fit" else "Fill",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            IconButton(onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mediaPlayer != null) {
                                    try {
                                        val ratio = if (currentVideoWidth > 0 && currentVideoHeight > 0) {
                                            Rational(currentVideoWidth, currentVideoHeight)
                                        } else Rational(16, 9)
                                        enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(ratio).build())
                                    } catch (_: Exception) {}
                                }
                            }) {
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_cast),
                                    contentDescription = "PiP",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(onClick = { showSettingsSheet = true }) {
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_settings),
                                    contentDescription = "Pengaturan",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Center controls
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isFullscreenOnly && episodeList.isNotEmpty()) {
                                IconButton(onClick = {
                                    if (currentEpisodeIndex < episodeList.size - 1) {
                                        playEpisodeByIndex(currentEpisodeIndex + 1, 0)
                                    }
                                }) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(R.drawable.ic_prev),
                                        contentDescription = "Prev",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            IconButton(onClick = {
                                mediaPlayer?.let { mp ->
                                    try {
                                        val p = (mp.currentPosition - 10000).coerceAtLeast(0)
                                        mp.seekTo(p)
                                        currentPosMs = p
                                    } catch (_: Exception) {}
                                }
                            }) {
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_rewind),
                                    contentDescription = "-10s",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .clickable {
                                        val mp = mediaPlayer ?: return@clickable
                                        try {
                                            if (mp.isPlaying) {
                                                mp.pause()
                                                isPlayingState = false
                                            } else {
                                                mp.start()
                                                isPlayingState = true
                                            }
                                        } catch (_: Exception) {}
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(
                                        if (isPlayingState) R.drawable.ic_pause else R.drawable.ic_play1
                                    ),
                                    contentDescription = "Play/Pause",
                                    tint = Color.Black,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            IconButton(onClick = {
                                mediaPlayer?.let { mp ->
                                    try {
                                        val p = (mp.currentPosition + 10000).coerceAtMost(max(0, mp.duration))
                                        mp.seekTo(p)
                                        currentPosMs = p
                                    } catch (_: Exception) {}
                                }
                            }) {
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_forward),
                                    contentDescription = "+10s",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            if (!isFullscreenOnly && episodeList.isNotEmpty()) {
                                IconButton(onClick = {
                                    if (currentEpisodeIndex > 0) {
                                        playEpisodeByIndex(currentEpisodeIndex - 1, 0)
                                    }
                                }) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(R.drawable.ic_next),
                                        contentDescription = "Next",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        // Bottom bar
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${formatTime(currentPosMs)} / ${formatTime(durationMs)}",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                val qLabel = qualityNames.getOrNull(selectedQualityIndex) ?: "Auto"
                                Text(
                                    text = if (isAutoQualityMode) "Auto ($qLabel)" else qLabel,
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clickable { showQualityDialog = true }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                                if (!isFullscreenOnly) {
                                    IconButton(
                                        onClick = { toggleFullscreen(!isFullscreen) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            painter = androidx.compose.ui.res.painterResource(
                                                if (isFullscreen) R.drawable.ic_fullscreen_exit else R.drawable.ic_fullscreen
                                            ),
                                            contentDescription = "Fullscreen",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            Slider(
                                value = if (durationMs > 0) currentPosMs.toFloat() / durationMs.toFloat() else 0f,
                                onValueChange = { ratio ->
                                    val target = (ratio * durationMs).toInt()
                                    currentPosMs = target
                                    mediaPlayer?.seekTo(target)
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFF38BDF8),
                                    activeTrackColor = Color(0xFF38BDF8),
                                    inactiveTrackColor = Color(0x44FFFFFF)
                                ),
                                modifier = Modifier.height(22.dp)
                            )
                        }
                    }
                }
            }

            // Thin divider / mini progress bar under player
            if (!isFullscreen) {
                val miniRatio = if (durationMs > 0) (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(Color(0xFF111318))
                ) {
                    if (!areControlsVisible && miniRatio > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(miniRatio)
                                .fillMaxHeight()
                                .background(Color(0xFF3B82F6))
                        )
                    }
                }
            }

            // Below Player Content
            if (!isFullscreen && !isFullscreenOnly) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .navigationBarsPadding()
                ) {
                    // Title + Meta row matching screenshot & activity_watch.xml
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDetailSheet = true },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF12141A))
                        ) {
                            if (detailCover.isNotEmpty()) {
                                AsyncImage(
                                    model = detailCover,
                                    contentDescription = detailTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = detailTitle,
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_chevron_right),
                                    contentDescription = null,
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(detailDurationText, color = Color(0xFF94A3B8), fontSize = 12.sp)
                                Text("  •  ", color = Color(0xFF64748B), fontSize = 12.sp)
                                Text(formatViewsText(detailViewsCount), color = Color(0xFF94A3B8), fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Action Pills Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Like | Dislike pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF151822))
                                .border(1.dp, Color(0x18FFFFFF), RoundedCornerShape(50))
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { toggleReaction("like") }
                            ) {
                                Icon(
                                    imageVector = DongflixThemeHelper.ThumbUpVector,
                                    contentDescription = "Like",
                                    tint = if (userReaction == "like") Color(0xFF38BDF8) else Color(0xFFE5E7EB),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "$likeCount",
                                    color = if (userReaction == "like") Color(0xFF38BDF8) else Color(0xFFE5E7EB),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 10.dp)
                                    .width(1.dp)
                                    .height(14.dp)
                                    .background(Color(0xFF2B303C))
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { toggleReaction("dislike") }
                            ) {
                                Icon(
                                    imageVector = DongflixThemeHelper.ThumbDownVector,
                                    contentDescription = "Dislike",
                                    tint = if (userReaction == "dislike") Color(0xFFEF4444) else Color(0xFF94A3B8),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "$dislikeCount",
                                    color = if (userReaction == "dislike") Color(0xFFEF4444) else Color(0xFF94A3B8),
                                    fontSize = 13.sp
                                )
                            }
                        }

                        // Favorit pill
                        ActionPill(
                            iconRes = if (isFavoriteSaved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark,
                            label = if (isFavoriteSaved) "Tersimpan" else "Simpan",
                            tint = if (isFavoriteSaved) Color(0xFF38BDF8) else Color(0xFFE5E7EB)
                        ) { toggleFavorite() }

                        // Server pill
                        val srvName = currentEpisodeServerNames.getOrNull(selectedServerIndex) ?: "Server"
                        ActionPill(R.drawable.ic_server, srvName, Color(0xFFE5E7EB)) { showServerDialog = true }

                        // Download pill
                        ActionPill(
                            iconRes = R.drawable.ic_download,
                            label = when (downloadStatus) {
                                "completed" -> "Tersimpan"
                                "downloading" -> "$downloadProgress%"
                                else -> "Unduh"
                            },
                            tint = if (downloadStatus == "completed") Color(0xFF22C55E) else Color(0xFFE5E7EB)
                        ) {
                            val epLabel = episodeList.getOrNull(currentEpisodeIndex)?.get("episode")?.toString()
                                ?: "Ep ${currentEpisodeIndex + 1}"
                            if (currentPlayingUrl.isNotEmpty()) {
                                DongflixToast.show(ctx, "Mengunduh $epLabel...")
                                DongflixDownloadManager.getInstance().startDownload(
                                    ctx, detailTitle, epLabel, currentPlayingUrl, currentSlug, currentStreamReferer, dmSessionCookie
                                )
                            } else {
                                DongflixToast.show(ctx, "Stream belum siap untuk diunduh")
                            }
                        }

                        // Report pill
                        ActionPill(R.drawable.ic_report, "Laporkan", Color(0xFFF87171)) {
                            showReportSheet = true
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Daftar Episode Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Daftar Episode", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFF151822))
                                    .clickable {
                                        isNewestFirst = !isNewestFirst
                                        val curObj = episodeList.getOrNull(currentEpisodeIndex)
                                        episodeList.reverse()
                                        if (curObj != null) {
                                            val newIdx = episodeList.indexOf(curObj)
                                            if (newIdx >= 0) currentEpisodeIndex = newIdx
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_sort),
                                    contentDescription = null,
                                    tint = Color(0xFFCBD5E1),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isNewestFirst) "Terbaru" else "Terlama",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 11.5.sp
                                )
                            }
                            Text(
                                text = "Lihat semua",
                                color = Color(0xFF38BDF8),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { showAllEpisodesSheet = true }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(episodeList) { idx, epItem ->
                            val isCur = idx == currentEpisodeIndex
                            val epLabel = epItem["episode"]?.toString()?.replace("Ep ", "")?.replace("Eps ", "")?.trim()
                                ?: "${idx + 1}"
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 50.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCur) Color(0xFF2563EB) else Color(0xFF151822))
                                    .border(1.dp, if (isCur) Color(0xFF3B82F6) else Color(0x18FFFFFF), RoundedCornerShape(10.dp))
                                    .clickable { playEpisodeByIndex(idx, 0) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = epLabel,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Komentar Bar (no avatar frame inside bar)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF13161F))
                            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(50))
                            .clickable { showCommentSheet = true }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Komentar",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${commentsList.size}",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            painter = androidx.compose.ui.res.painterResource(R.drawable.ic_chevron_right),
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Rekomendasi Serupa
                    if (rekomendasiList.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(18.dp))
                        Text("Rekomendasi Serupa", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))
                        val rows = rekomendasiList.chunked(3)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { r ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    r.forEach { rec ->
                                        val recTitle = rec["title"]?.toString() ?: ""
                                        val recCover = (rec["cover"]?.toString() ?: "").replace("i.ibb.co.com", "i.ibb.co")
                                        val recSlug = rec["slug"]?.toString() ?: ""
                                        val recStatus = rec["status"]?.toString() ?: "Ongoing"
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    val intent = Intent(this@WatchActivity, WatchActivity::class.java)
                                                    intent.putExtra("slug", recSlug)
                                                    startActivity(intent)
                                                    finish()
                                                }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(0.72f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color(0xFF151822))
                                            ) {
                                                AsyncImage(
                                                    model = recCover,
                                                    contentDescription = recTitle,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Text(
                                                    text = recStatus,
                                                    color = Color.White,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(6.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color(0xBB2563EB))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = recTitle,
                                                color = Color.White,
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    repeat(3 - r.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
            }
            if (isLightDimModeActive && !isFullscreen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xA8000000))
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) { isLightDimModeActive = false }
                )
            }
        }

        // Report Video Sheet
        if (showReportSheet) {
            ReportVideoBottomSheet(
                onDismiss = { showReportSheet = false },
                onSelectReason = { reason ->
                    showReportSheet = false
                    val epLabel = episodeList.getOrNull(currentEpisodeIndex)?.get("episode")?.toString() ?: "-"
                    val srv = currentEpisodeServerNames.getOrNull(selectedServerIndex) ?: "-"
                    val payload = "LAPORAN VIDEO ERROR DONGFLIX\nAlasan: $reason\nJudul: $detailTitle\nEpisode: $epLabel\nServer: $srv\nSlug: $currentSlug"
                    DongflixToast.show(ctx, "Mengirim laporan...")
                    TelegramReportHelper.sendMessage(this@WatchActivity, payload) { ok ->
                        DongflixToast.show(ctx, if (ok) "Laporan terkirim" else "Gagal mengirim laporan")
                    }
                }
            )
        }

        // All Episodes Sheet with auto-scroll to currentEpisodeIndex
        if (showAllEpisodesSheet) {
            AllEpisodesSheet(
                onDismiss = { showAllEpisodesSheet = false },
                onPickEpisode = { idx ->
                    showAllEpisodesSheet = false
                    playEpisodeByIndex(idx, 0)
                }
            )
        }

        // Comment Sheet
        if (showCommentSheet) {
            CommentBottomSheet(onDismiss = { showCommentSheet = false })
        }

        // Detail Sheet
        if (showDetailSheet) {
            DetailInfoSheet(onDismiss = { showDetailSheet = false })
        }

        // Settings BottomSheet (5 items matching WatchActivity.java)
        if (showSettingsSheet) {
            SettingsBottomSheet(
                currentQuality = qualityNames.getOrNull(selectedQualityIndex)?.let {
                    if (isAutoQualityMode) "Auto ($it)" else it
                } ?: "Auto",
                currentSpeed = if (kotlin.math.abs(currentPlaybackSpeed - 1.0f) < 0.01f) "Normal" else "${currentPlaybackSpeed}x",
                currentServer = currentEpisodeServerNames.getOrNull(selectedServerIndex) ?: "DF Server",
                lightDimActive = isLightDimModeActive,
                cinemaActive = isAmbientCinemaActive,
                onDismiss = { showSettingsSheet = false },
                onOpenQuality = { showSettingsSheet = false; showQualityDialog = true },
                onOpenSpeed = { showSettingsSheet = false; showSpeedDialog = true },
                onOpenServer = { showSettingsSheet = false; showServerDialog = true },
                onToggleLightDim = {
                    isLightDimModeActive = !isLightDimModeActive
                    DongflixToast.show(ctx, if (isLightDimModeActive) "Mode Lampu aktif" else "Mode Lampu normal")
                },
                onToggleCinema = {
                    isAmbientCinemaActive = !isAmbientCinemaActive
                    DongflixToast.show(ctx, if (isAmbientCinemaActive) "Mode Sinematik aktif" else "Mode Sinematik nonaktif")
                }
            )
        }

        // Server Picker BottomSheet
        if (showServerDialog) {
            OptionPickerBottomSheet(
                title = "Pilih Server",
                options = currentEpisodeServerNames,
                selectedIndex = selectedServerIndex,
                onDismiss = { showServerDialog = false },
                onSelect = { which ->
                    showServerDialog = false
                    selectedServerIndex = which
                    extractStream(currentEpisodeServerNames[which], currentEpisodeServerUrls[which], currentPosMs)
                }
            )
        }

        // Quality Picker BottomSheet
        if (showQualityDialog) {
            OptionPickerBottomSheet(
                title = "Pilih Kualitas",
                options = qualityNames,
                selectedIndex = selectedQualityIndex,
                onDismiss = { showQualityDialog = false },
                onSelect = { which ->
                    showQualityDialog = false
                    isAutoQualityMode = qualityNames[which].equals("Auto", ignoreCase = true)
                    manualLockedQualityLabel = if (isAutoQualityMode) "" else qualityNames[which]
                    selectedQualityIndex = which
                    playVideoUrl(qualityUrls[which], currentPosMs)
                }
            )
        }

        // Speed Picker BottomSheet
        if (showSpeedDialog) {
            val speedVals = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
            val speedLabels = listOf("0.5x", "0.75x", "Normal (1.0x)", "1.25x", "1.5x", "2.0x")
            val curSpIdx = speedVals.indexOfFirst { kotlin.math.abs(it - currentPlaybackSpeed) < 0.05f }.coerceAtLeast(2)
            OptionPickerBottomSheet(
                title = "Kecepatan Putar",
                options = speedLabels,
                selectedIndex = curSpIdx,
                onDismiss = { showSpeedDialog = false },
                onSelect = { which ->
                    showSpeedDialog = false
                    val nextSp = speedVals[which]
                    currentPlaybackSpeed = nextSp
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && mediaPlayer != null) {
                        try {
                            val wasPlaying = mediaPlayer?.isPlaying == true
                            val params = mediaPlayer?.playbackParams ?: PlaybackParams()
                            params.speed = nextSp
                            mediaPlayer?.playbackParams = params
                            if (!wasPlaying) mediaPlayer?.pause()
                        } catch (_: Exception) {}
                    }
                }
            )
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun SettingsBottomSheet(
        currentQuality: String,
        currentSpeed: String,
        currentServer: String,
        lightDimActive: Boolean,
        cinemaActive: Boolean,
        onDismiss: () -> Unit,
        onOpenQuality: () -> Unit,
        onOpenSpeed: () -> Unit,
        onOpenServer: () -> Unit,
        onToggleLightDim: () -> Unit,
        onToggleCinema: () -> Unit
    ) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = Color(0xFF111318),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 26.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = "Pengaturan Pemutaran",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                SettingsSheetRow("Kualitas", "$currentQuality  >", Color(0xFFD1D5DB), onOpenQuality)
                SettingsSheetRow("Kecepatan Putar", "$currentSpeed  >", Color(0xFFD1D5DB), onOpenSpeed)
                SettingsSheetRow("Server Streaming", "$currentServer  >", Color(0xFFD1D5DB), onOpenServer)
                SettingsSheetRow(
                    "Lampu",
                    if (lightDimActive) "Aktif" else "Nonaktif",
                    if (lightDimActive) Color(0xFFFBBF24) else Color(0xFFD1D5DB),
                    onToggleLightDim
                )
                SettingsSheetRow(
                    "Sinematik",
                    if (cinemaActive) "Aktif" else "Nonaktif",
                    if (cinemaActive) Color(0xFF38BDF8) else Color(0xFFD1D5DB),
                    onToggleCinema
                )
            }
        }
    }

    @Composable
    private fun SettingsSheetRow(label: String, value: String, valueColor: Color, onClick: () -> Unit) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .dongflixPressClick(onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, color = Color.White, fontSize = 15.sp)
            Text(text = value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun OptionPickerBottomSheet(
        title: String,
        options: List<String>,
        selectedIndex: Int,
        onDismiss: () -> Unit,
        onSelect: (Int) -> Unit
    ) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = Color(0xFF111318),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 26.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEachIndexed { idx, opt ->
                        val isSel = idx == selectedIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSel) Color(0x2238BDF8) else Color(0xFF161922))
                                .border(
                                    1.dp,
                                    if (isSel) Color(0xFF38BDF8) else Color(0x14FFFFFF),
                                    RoundedCornerShape(12.dp)
                                )
                                .dongflixPressClick { onSelect(idx) }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = opt,
                                color = if (isSel) Color(0xFF38BDF8) else Color.White,
                                fontSize = 14.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                            )
                            if (isSel) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Dipilih",
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ActionPill(
        iconRes: Int,
        label: String,
        tint: Color,
        onClick: () -> Unit
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF151822))
                .border(1.dp, Color(0x18FFFFFF), RoundedCornerShape(50))
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = androidx.compose.ui.res.painterResource(iconRes),
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = label, color = tint, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun AllEpisodesSheet(
        onDismiss: () -> Unit,
        onPickEpisode: (Int) -> Unit
    ) {
        val listState = rememberLazyListState()
        LaunchedEffect(Unit) {
            if (currentEpisodeIndex in episodeList.indices) {
                listState.scrollToItem(currentEpisodeIndex)
            }
        }
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = Color(0xFF111318)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = "Semua Episode (${episodeList.size})",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                LazyColumn(
                    state = listState,
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(episodeList) { idx, ep ->
                        val isCur = idx == currentEpisodeIndex
                        val epLabel = ep["episode"]?.toString() ?: "Episode ${idx + 1}"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isCur) Color(0xFF2563EB) else Color(0xFF181B24))
                                .clickable { onPickEpisode(idx) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = epLabel,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium
                            )
                            if (isCur) {
                                Text("Sedang diputar", color = Color(0xFFBFDBFE), fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun DetailInfoSheet(onDismiss: () -> Unit) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = Color(0xFF111318)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp)
                    .navigationBarsPadding()
            ) {
                Text(detailTitle, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text("$detailStatus • $detailYear • $detailAllGenres", color = Color(0xFF38BDF8), fontSize = 12.5.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = detailSynopsis.ifEmpty { "Tidak ada sinopsis." },
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp
                )
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ReportVideoBottomSheet(
        onDismiss: () -> Unit,
        onSelectReason: (String) -> Unit
    ) {
        val reasons = listOf(
            "Video tidak bisa diputar",
            "Buffering / Lambat",
            "Audio / Subtitle bermasalah",
            "Episode salah / Tertukar"
        )
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = Color(0xFF0E1016),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 22.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Laporkan Masalah Video",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                reasons.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF141822))
                            .border(1.dp, Color(0x18FFFFFF), RoundedCornerShape(14.dp))
                            .dongflixPressClick { onSelectReason(reason) }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = androidx.compose.ui.res.painterResource(R.drawable.ic_report),
                            contentDescription = null,
                            tint = Color(0xFFF87171),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(reason, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun CommentBottomSheet(onDismiss: () -> Unit) {
        val ctx = LocalContext.current
        var input by remember { mutableStateOf("") }
        var replyTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
        var selectedStickerUrl by remember { mutableStateOf("") }
        var showStickerPicker by remember { mutableStateOf(false) }
        var longPressedComment by remember { mutableStateOf<HashMap<String, Any?>?>(null) }
        var editingCommentId by remember { mutableStateOf<String?>(null) }
        var pendingDeleteCommentId by remember { mutableStateOf<String?>(null) }

        val myEmail = FirebaseAuth.getInstance().currentUser?.email?.lowercase(Locale.US) ?: ""
        val myUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        val myUserKey = getCurrentUserKey()
        val myProf = userProfileMap[myUserKey]
        val isCurAdmin = (myProf?.get("status")?.equals("admin", true) == true) ||
            ADMIN_EMAIL.equals(myEmail, ignoreCase = true)

        val mentionMatches = remember(input, allUsersList.size) {
            val atIdx = input.lastIndexOf('@')
            if (atIdx == -1 || (atIdx > 0 && !input[atIdx - 1].isWhitespace())) {
                emptyList()
            } else {
                val q = input.substring(atIdx + 1).lowercase(Locale.US)
                allUsersList.filter { u ->
                    val uname = u["username"]?.lowercase(Locale.US) ?: ""
                    val dname = u["name"]?.lowercase(Locale.US) ?: ""
                    uname.contains(q) || dname.contains(q)
                }.take(5)
            }
        }

        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = Color(0xFF0E1016),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 400.dp, max = 580.dp)
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = "Komentar (${commentsList.size})",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(commentsList) { c ->
                        val cId = c["_id"]?.toString() ?: ""
                        val email = c["email"]?.toString() ?: ""
                        val uKey = if (email.isNotEmpty()) email.lowercase(Locale.US).replace(".", ",") else c["uid"]?.toString() ?: ""
                        val prof = userProfileMap[uKey]
                        val author = prof?.get("name")?.ifEmpty { null } ?: c["author"]?.toString() ?: "Member"
                        val photo = prof?.get("photoURL") ?: c["photoURL"]?.toString() ?: ""
                        val frame = prof?.get("avatarFrame") ?: c["avatarFrame"]?.toString() ?: ""
                        val exp = prof?.get("exp")?.toLongOrNull() ?: (c["exp"] as? Number)?.toLong() ?: 0L
                        val isAdm = (prof?.get("status")?.equals("admin", true) == true) ||
                            ADMIN_EMAIL.equals(email, ignoreCase = true)
                        val isMine = (myEmail.isNotEmpty() && myEmail.equals(email, ignoreCase = true)) ||
                            (myUid.isNotEmpty() && myUid == c["uid"]?.toString())
                        val text = c["text"]?.toString() ?: ""
                        val stUrl = c["stickerUrl"]?.toString() ?: ""
                        val replyTo = c["replyToAuthor"]?.toString() ?: ""
                        val likesMap = c["likes"] as? Map<*, *>
                        val cLikeCount = likesMap?.size ?: 0
                        val iLiked = myUserKey.isNotEmpty() && likesMap?.containsKey(myUserKey) == true

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .dongflixCombinedClick(
                                    onLongClick = { longPressedComment = c },
                                    onClick = {}
                                )
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(modifier = Modifier.dongflixPressClick {
                                ProfileActivity.open(this@WatchActivity, uKey, author, photo, if (isAdm) "Admin" else "Member")
                            }) {
                                AndroidView(
                                    factory = { context -> AvatarDecorationView(context, 34, false) },
                                    update = { v -> v.bind(photo, author, frame) }
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = author,
                                        color = if (isAdm) Color(0xFFFBBF24) else Color(0xFF7DD3FC),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    AndroidView(
                                        factory = { context -> UserBadgeView(context) },
                                        update = { bv -> bv.bindUserBadges(exp, isAdm) }
                                    )
                                }
                                if (replyTo.isNotEmpty()) {
                                    Text("Membalas @$replyTo", color = Color(0xFF38BDF8), fontSize = 11.sp)
                                }
                                if (text.isNotEmpty()) {
                                    Text(text, color = Color(0xFFF1F5F9), fontSize = 13.5.sp)
                                }
                                if (stUrl.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    AsyncImage(
                                        model = stUrl,
                                        contentDescription = "Stiker",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(88.dp)
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 5.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable {
                                            if (myUserKey.isEmpty() || cId.isEmpty()) return@clickable
                                            val ref = commentsRef?.child(cId)?.child("likes")?.child(myUserKey)
                                            if (iLiked) ref?.removeValue() else ref?.setValue(true)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = DongflixThemeHelper.ThumbUpVector,
                                            contentDescription = "Like",
                                            tint = if (iLiked) Color(0xFF38BDF8) else Color(0xFF94A3B8),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        if (cLikeCount > 0) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                "$cLikeCount",
                                                color = if (iLiked) Color(0xFF38BDF8) else Color(0xFF94A3B8),
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    Text(
                                        "Balas",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.sp,
                                        modifier = Modifier.clickable { replyTarget = cId to author }
                                    )
                                    Text(
                                        "Laporkan",
                                        color = Color(0xFFF87171),
                                        fontSize = 11.sp,
                                        modifier = Modifier.clickable {
                                            val payload = "LAPORAN KOMENTAR DONGFLIX\nDonghua: $detailTitle\nPengirim: $author\nIsi: $text"
                                            TelegramReportHelper.sendMessage(this@WatchActivity, payload) { ok ->
                                                DongflixToast.show(ctx, if (ok) "Komentar dilaporkan" else "Gagal melapor")
                                            }
                                        }
                                    )
                                    if ((isMine || isCurAdmin) && cId.isNotEmpty()) {
                                        Text(
                                            "Hapus",
                                            color = Color(0xFFEF4444),
                                            fontSize = 11.sp,
                                            modifier = Modifier.clickable {
                                                commentsRef?.child(cId)?.removeValue()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (mentionMatches.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF141822))
                            .padding(6.dp)
                    ) {
                        mentionMatches.forEach { u ->
                            val name = u["name"] ?: "User"
                            val handle = u["username"]?.ifEmpty { null } ?: name
                            Text(
                                text = "$name (@$handle)",
                                color = Color(0xFF38BDF8),
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val lastAt = input.lastIndexOf('@')
                                        val pre = if (lastAt >= 0) input.substring(0, lastAt) else input
                                        input = "$pre@$handle "
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (editingCommentId != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Mengedit komentar", color = Color(0xFF38BDF8), fontSize = 12.sp)
                        Text(
                            "Batal",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                editingCommentId = null
                                input = ""
                            }
                        )
                    }
                } else if (replyTarget != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Membalas ${replyTarget!!.second}", color = Color(0xFF38BDF8), fontSize = 12.sp)
                        Text("Batal", color = Color(0xFF94A3B8), fontSize = 12.sp, modifier = Modifier.clickable { replyTarget = null })
                    }
                }

                if (selectedStickerUrl.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        AsyncImage(model = selectedStickerUrl, contentDescription = null, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp).clickable { selectedStickerUrl = "" })
                    }
                }

                if (showStickerPicker) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stickerList.forEach { st ->
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF141A29))
                                    .clickable {
                                        selectedStickerUrl = st
                                        showStickerPicker = false
                                    }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(model = st, contentDescription = null, modifier = Modifier.fillMaxSize())
                            }
                        }
                    }
                }

                // Comment input row (without avatar frame)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF161A24))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = androidx.compose.ui.res.painterResource(R.drawable.ic_sticker),
                        contentDescription = "Stiker",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { showStickerPicker = !showStickerPicker }
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (input.isEmpty()) {
                            Text("Tulis komentar...", color = Color(0xFF64748B), fontSize = 13.5.sp)
                        }
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it },
                            textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp),
                            cursorBrush = SolidColor(Color(0xFF38BDF8)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        painter = androidx.compose.ui.res.painterResource(R.drawable.ic_send),
                        contentDescription = "Kirim",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier
                            .size(20.dp)
                            .clickable {
                                val clean = input.trim()
                                if (clean.isEmpty() && selectedStickerUrl.isEmpty()) return@clickable
                                val u = FirebaseAuth.getInstance().currentUser
                                if (u == null) {
                                    DongflixToast.show(ctx, "Login dulu untuk berkomentar")
                                    return@clickable
                                }
                                val uKey = getCurrentUserKey()
                                val prof = userProfileMap[uKey]
                                val author = prof?.get("name")?.ifEmpty { null } ?: u.email?.substringBefore("@") ?: "Member"
                                val payload = hashMapOf<String, Any>(
                                    "uid" to u.uid,
                                    "email" to (u.email ?: ""),
                                    "author" to author,
                                    "photoURL" to (prof?.get("photoURL") ?: ""),
                                    "avatarFrame" to (prof?.get("avatarFrame") ?: ""),
                                    "exp" to (prof?.get("exp")?.toLongOrNull() ?: 0L),
                                    "text" to clean,
                                    "stickerUrl" to selectedStickerUrl,
                                    "timestamp" to System.currentTimeMillis()
                                )
                                replyTarget?.let {
                                    payload["replyToId"] = it.first
                                    payload["replyToAuthor"] = it.second
                                }
                                val curEditId = editingCommentId
                                if (curEditId != null) {
                                    commentsRef?.child(curEditId)?.updateChildren(
                                        mapOf("text" to clean, "edited" to true)
                                    )?.addOnSuccessListener {
                                        editingCommentId = null
                                        input = ""
                                        selectedStickerUrl = ""
                                        DongflixToast.show(ctx, "Komentar diperbarui")
                                    }
                                    return@clickable
                                }
                                val id = commentsRef?.push()?.key ?: return@clickable
                                commentsRef?.child(id)?.setValue(payload)?.addOnSuccessListener {
                                    addExpToCurrentUser(500L + Random().nextInt(100))
                                    input = ""
                                    selectedStickerUrl = ""
                                    replyTarget = null
                                }
                            }
                    )
                }
            }
        }

        val lp = longPressedComment
        if (lp != null) {
            val lpId = lp["_id"]?.toString() ?: ""
            val lpEmail = lp["email"]?.toString() ?: ""
            val lpAuthor = userProfileMap[if (lpEmail.isNotEmpty()) lpEmail.lowercase(Locale.US).replace(".", ",") else lp["uid"]?.toString() ?: ""]?.get("name")?.ifEmpty { null }
                ?: lp["author"]?.toString() ?: "Member"
            val lpText = lp["text"]?.toString() ?: ""
            val lpSt = lp["stickerUrl"]?.toString() ?: ""
            val lpIsMine = (myEmail.isNotEmpty() && myEmail.equals(lpEmail, ignoreCase = true)) ||
                (myUid.isNotEmpty() && myUid == lp["uid"]?.toString())
            val lpIsStickerOnly = lpText.isEmpty() && lpSt.isNotEmpty()

            ModalBottomSheet(
                onDismissRequest = { longPressedComment = null },
                containerColor = Color(0xFF0E1016),
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 22.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        lpAuthor,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (lpText.isNotEmpty()) {
                        Text(
                            lpText,
                            color = Color(0xFF94A3B8),
                            fontSize = 12.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    CommentSheetActionItem("Balas komentar", Color.White) {
                        replyTarget = lpId to lpAuthor
                        editingCommentId = null
                        longPressedComment = null
                    }
                    if (lpIsMine && !lpIsStickerOnly && lpId.isNotEmpty()) {
                        CommentSheetActionItem("Edit komentar", Color.White) {
                            editingCommentId = lpId
                            replyTarget = null
                            input = lpText
                            longPressedComment = null
                        }
                    }
                    if (lpText.isNotEmpty()) {
                        CommentSheetActionItem("Salin komentar", Color.White) {
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("comment", lpText))
                            DongflixToast.show(ctx, "Komentar disalin")
                            longPressedComment = null
                        }
                    }
                    CommentSheetActionItem("Laporkan komentar", Color(0xFFFBBF24)) {
                        val payload = "LAPORAN KOMENTAR DONGFLIX\nDonghua: $detailTitle\nPengirim: $lpAuthor\nIsi: $lpText"
                        TelegramReportHelper.sendMessage(this@WatchActivity, payload) { ok ->
                            DongflixToast.show(ctx, if (ok) "Komentar dilaporkan" else "Gagal melapor")
                        }
                        longPressedComment = null
                    }
                    if ((lpIsMine || isCurAdmin) && lpId.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x28EF4444))
                                .border(1.dp, Color(0x44EF4444), RoundedCornerShape(14.dp))
                                .dongflixPressClick {
                                    pendingDeleteCommentId = lpId
                                    longPressedComment = null
                                }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Hapus komentar", color = Color(0xFFEF4444), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        val delId = pendingDeleteCommentId
        if (delId != null) {
            AlertDialog(
                onDismissRequest = { pendingDeleteCommentId = null },
                containerColor = Color(0xFF141822),
                title = { Text("Hapus Komentar?", color = Color.White, fontWeight = FontWeight.Bold) },
                text = { Text("Komentar yang dihapus tidak dapat dikembalikan.", color = Color(0xFF94A3B8), fontSize = 13.sp) },
                confirmButton = {
                    TextButton(onClick = {
                        commentsRef?.child(delId)?.removeValue()
                        pendingDeleteCommentId = null
                        DongflixToast.show(ctx, "Komentar dihapus")
                    }) {
                        Text("Hapus", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteCommentId = null }) {
                        Text("Batal", color = Color(0xFF94A3B8))
                    }
                }
            )
        }
    }

    @Composable
    private fun CommentSheetActionItem(label: String, textColor: Color, onClick: () -> Unit) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF141822))
                .border(1.dp, Color(0x18FFFFFF), RoundedCornerShape(14.dp))
                .dongflixPressClick { onClick() }
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = textColor, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
        }
    }

    override fun onDestroy() {
        extractionRequestToken++
        commentsListener?.let { commentsRef?.removeEventListener(it) }
        statsListener?.let { statsRef?.removeEventListener(it) }
        viewsTotalListener?.let { viewsTotalRef?.removeEventListener(it) }
        favoriteListener?.let { favoriteRef?.removeEventListener(it) }
        downloadProgressReceiver?.let {
            try { unregisterReceiver(it) } catch (_: Exception) {}
        }
        if (mediaPlayer != null && !DongflixPlayerManager.getInstance().isMiniPlayerActive) {
            stopActivePlayerFast()
        }
        try {
            snifferWebViewRef?.stopLoading()
            snifferWebViewRef?.destroy()
        } catch (_: Exception) {}
        super.onDestroy()
    }
}
