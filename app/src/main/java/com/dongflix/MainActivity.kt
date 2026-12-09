package com.dongflix

import android.Manifest
import android.app.Activity
import android.app.Dialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog as ComposeDialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.collections.ArrayList
import kotlin.collections.HashMap
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

class MainActivity : ComponentActivity() {

    companion object {
        private const val FIREBASE_DB_URL =
            "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app"
        private const val CATALOG_URL = "https://dongflix-api1.zahrulmo01.workers.dev/"
        private const val ADMIN_EMAIL = "zahrulms01@gmail.com"
    }

    private data class HeroLeaderEntry(
        val key: String = "",
        val name: String = "Pengguna",
        val photoUrl: String = "",
        val frameUrl: String = "",
        val exp: Long = 0L,
        val watchMs: Long = 0L
    )

    private var currentUserKey by mutableStateOf("")
    private var currentUserEmail by mutableStateOf("")
    private var currentDisplayName by mutableStateOf("R Z")
    private var currentUsername by mutableStateOf("rulsz")
    private var currentBio by mutableStateOf("")
    private var currentPhotoUrl by mutableStateOf("")
    private var currentFrameUrl by mutableStateOf("")
    private var currentUserRole by mutableStateOf("Member")
    private var currentUserExp by mutableStateOf(0L)
    private var currentTodayExp by mutableStateOf(0L)
    private var currentTodayExpDate by mutableStateOf("")
    private val checkedInDates = mutableStateListOf<String>()
    private var isClaimingCheckin by mutableStateOf(false)

    private val listMap = mutableStateListOf<HashMap<String, Any?>>()
    private val fullCatalogList = mutableStateListOf<HashMap<String, Any?>>()
    private val historyList = mutableStateListOf<HashMap<String, Any?>>()
    private val favoritesList = mutableStateListOf<HashMap<String, Any?>>()
    private val downloadsList = mutableStateListOf<HashMap<String, Any?>>()

    private val viewsTotalMap = mutableStateMapOf<String, Long>()
    private val viewsDailyMap = mutableStateMapOf<String, Long>()
    private val heroLbEntries = mutableStateListOf<HeroLeaderEntry>()
    private val chatTickerMessages = mutableStateListOf<HashMap<String, String>>()

    private var isMainLoading by mutableStateOf(true)
    private var isRefreshingCatalog by mutableStateOf(false)
    private var isOfflineMode by mutableStateOf(false)
    private var activeNavTabIndex by mutableStateOf(0)
    private var activePustakaTab by mutableStateOf(0)
    private var isNavbarCompact by mutableStateOf(false)

    private var viewsTotalRef: DatabaseReference? = null
    private var viewsDailyTodayRef: DatabaseReference? = null
    private var userProfileRef: DatabaseReference? = null
    private var viewsTotalListener: ValueEventListener? = null
    private var viewsDailyListener: ValueEventListener? = null
    private var userProfileListener: ValueEventListener? = null
    private var chatTickerListener: ValueEventListener? = null

    private lateinit var dongflixReq: RequestNetwork
    private lateinit var favPrefs: SharedPreferences
    private var isDownloadReceiverRegistered = false

    private val downloadProgressReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            loadLocalDownloads()
        }
    }

    private val editProfileLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            FirebaseAuth.getInstance().currentUser?.let { loadLoggedInUserProfile(it) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DongflixThemeHelper.enableEdgeToEdgeTransparentBars(this)

        isOfflineMode = intent.getBooleanExtra("offline_mode", false)
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null && !isOfflineMode) {
            val loginIntent = Intent(this, LoginActivity::class.java)
            loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            startActivity(loginIntent)
            finish()
            return
        }

        DongflixPlayerManager.getInstance().initWithApplication(application)
        favPrefs = getSharedPreferences("dongflix_favorites", Context.MODE_PRIVATE)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 201)
        }

        registerDownloadReceiverSafely()
        dongflixReq = RequestNetwork(this)
        loadLocalDownloads()

        if (isOfflineMode) {
            activeNavTabIndex = 2
            activePustakaTab = 2
            isMainLoading = false
            DongflixToast.show(this, "Mode Offline: hanya menampilkan unduhan")
        } else {
            fetchCatalog()
            currentUser?.let { u ->
                loadLoggedInUserProfile(u)
                loadUserHistoryAndFavoritesFromFirebase(u)
            }
            attachFirebasePopularityListeners()
            attachGlobalChatTickerListener()
            loadHeroLeaderboardData()
            UpdateCheckerDialog.checkForUpdate(this)
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!isOfflineMode && activeNavTabIndex != 0) {
                    activeNavTabIndex = 0
                    isNavbarCompact = false
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        setContent {
            DongflixComposeTheme {
                MainScreen()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        registerDownloadReceiverSafely()
        loadLocalDownloads()
        val mgr = DongflixPlayerManager.getInstance()
        if (mgr.isMiniPlayerActive && mgr.sharedMediaPlayer != null) {
            mgr.openMiniPlayerImmediately(this)
        } else {
            resetNavbarToExpanded()
        }
    }

    fun resetNavbarToExpanded() {
        isNavbarCompact = false
    }

    private fun registerDownloadReceiverSafely() {
        if (isDownloadReceiverRegistered) return
        try {
            ContextCompat.registerReceiver(
                this,
                downloadProgressReceiver,
                IntentFilter(DongflixDownloadManager.ACTION_DOWNLOAD_PROGRESS),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isDownloadReceiverRegistered = true
        } catch (_: Exception) {}
    }

    private fun fetchCatalog() {
        isRefreshingCatalog = true
        dongflixReq.startRequestNetwork("GET", CATALOG_URL, "", object : RequestNetwork.RequestListener {
            override fun onResponse(tag: String, response: String, responseHeaders: HashMap<String, Any>) {
                if (isFinishing || isDestroyed) return
                isMainLoading = false
                isRefreshingCatalog = false
                DongflixPlayerManager.getInstance().cachedAllCatalogJson = response
                val parsed: ArrayList<HashMap<String, Any?>> = try {
                    Gson().fromJson(response, object : TypeToken<ArrayList<HashMap<String, Any?>>>() {}.type)
                        ?: ArrayList()
                } catch (_: Exception) {
                    ArrayList()
                }
                fullCatalogList.clear()
                fullCatalogList.addAll(parsed)
                listMap.clear()
                listMap.addAll(parsed.take(12))
            }

            override fun onErrorResponse(tag: String, message: String) {
                if (isFinishing || isDestroyed) return
                isMainLoading = false
                isRefreshingCatalog = false
            }
        })
    }

    private fun safeStr(map: Map<String, Any?>?, key: String, fallback: String = ""): String {
        val v = map?.get(key) ?: return fallback
        return v.toString()
    }

    private fun normalizeCoverUrl(raw: String?): String {
        val url = raw?.trim()?.replace("i.ibb.co.com", "i.ibb.co") ?: return ""
        return if (url.startsWith("http://")) url.replace("http://", "https://") else url
    }

    private fun cleanText(input: String?): String {
        if (input == null) return ""
        return input
            .replace("â€™", "'")
            .replace("â€œ", "\"")
            .replace("â€ ", "\"")
            .replace("â€“", "-")
            .replace(Regex("\\[[^\\x20-\\x7E]+\\]"), "")
            .replace(Regex("[^\\x20-\\x7E\\n]"), "")
            .trim()
    }

    private fun parseLongSafe(o: Any?): Long {
        if (o == null) return 0L
        if (o is Number) return o.toLong()
        return try {
            o.toString().trim().toLong()
        } catch (_: Exception) {
            0L
        }
    }

    private fun getGreeting(): String {
        val hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hr in 5..10 -> "Selamat Pagi"
            hr in 11..14 -> "Selamat Siang"
            hr in 15..17 -> "Selamat Sore"
            else -> "Selamat Malam"
        }
    }

    private fun formatRemainingMinutesText(item: Map<String, Any?>): String {
        val posMs = parseLongSafe(item["positionMs"])
        val durMs = parseLongSafe(item["durationMs"])
        if (durMs > 0L && posMs >= 0L) {
            val remMs = max(0L, durMs - posMs)
            if (remMs == 0L) return "Selesai"
            val remMin = max(1L, ceil(remMs / 60000.0).toLong())
            return if (remMin >= 60L) "${remMin / 60L}j ${remMin % 60L}m lagi" else "$remMin mnt lagi"
        }
        val remRaw = safeStr(item, "remainingText").trim()
        return remRaw.ifEmpty { "Lanjutkan" }
    }

    private fun loadLoggedInUserProfile(user: FirebaseUser) {
        val email = user.email?.trim()?.lowercase(Locale.US) ?: ""
        currentUserEmail = email
        currentUserKey = if (email.isNotEmpty()) email.replace(".", ",") else user.uid
        if (currentUserKey.isEmpty()) return

        userProfileListener?.let { userProfileRef?.removeEventListener(it) }
        userProfileRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
            .getReference("users").child(currentUserKey)

        val listener = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                if (isFinishing || isDestroyed || !snap.exists()) return
                val n = snap.child("name").value?.toString()?.trim() ?: ""
                val un = snap.child("username").value?.toString()?.trim() ?: ""
                if (n.isNotEmpty()) currentDisplayName = n
                else if (un.isNotEmpty()) currentDisplayName = un
                if (un.isNotEmpty()) currentUsername = un
                currentBio = snap.child("bio").value?.toString()?.trim() ?: ""
                currentPhotoUrl = snap.child("photoURL").value?.toString()?.trim() ?: ""
                currentFrameUrl = snap.child("avatarFrame").value?.toString()?.trim() ?: ""
                currentUserExp = parseLongSafe(snap.child("exp").value)
                currentTodayExp = parseLongSafe(snap.child("expToday").value)
                currentTodayExpDate = snap.child("expTodayDate").value?.toString()?.trim() ?: ""

                val st = snap.child("status").value?.toString()?.trim() ?: ""
                val isAdm = if (st.isNotEmpty()) "admin".equals(st, ignoreCase = true)
                else ADMIN_EMAIL.equals(email, ignoreCase = true)
                currentUserRole = if (isAdm) "Admin" else "Member"

                checkedInDates.clear()
                snap.child("checkin").child("days").children.forEach { d ->
                    val k = d.key
                    if (!k.isNullOrEmpty() && d.value == true) checkedInDates.add(k)
                }
                snap.child("checkin").child("lastDate").value?.toString()?.trim()?.let { ld ->
                    if (ld.isNotEmpty() && !checkedInDates.contains(ld)) checkedInDates.add(ld)
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        userProfileListener = listener
        userProfileRef?.addValueEventListener(listener)
    }

    private fun loadUserHistoryAndFavoritesFromFirebase(user: FirebaseUser) {
        val email = user.email?.trim()?.lowercase(Locale.US) ?: return
        val key = email.replace(".", ",")
        val userNode = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users").child(key)

        userNode.child("history").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                if (isFinishing || isDestroyed) return
                val parsed = ArrayList<HashMap<String, Any?>>()
                if (snap.exists()) {
                    for (child in snap.children) {
                        val item = extractMapFromSnapshot(child)
                        if (item.isNotEmpty()) {
                            if (!item.containsKey("slug") && child.key != null) item["slug"] = child.key
                            parsed.add(item)
                        }
                    }
                    parsed.sortByDescending {
                        parseLongSafe(it["updatedAt"] ?: it["timestamp"])
                    }
                }
                historyList.clear()
                historyList.addAll(parsed)
            }

            override fun onCancelled(error: DatabaseError) {}
        })

        userNode.child("favorites").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                if (isFinishing || isDestroyed) return
                val parsedFavs = ArrayList<HashMap<String, Any?>>()
                if (snap.exists()) {
                    for (child in snap.children) {
                        val item = extractMapFromSnapshot(child)
                        if (item.isNotEmpty()) {
                            if (!item.containsKey("slug") && child.key != null) item["slug"] = child.key
                            parsedFavs.add(item)
                        }
                    }
                }
                favoritesList.clear()
                favoritesList.addAll(parsedFavs)
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun extractMapFromSnapshot(snap: DataSnapshot): HashMap<String, Any?> {
        val map = HashMap<String, Any?>()
        if (!snap.exists()) return map
        val v = snap.value
        if (v is Map<*, *>) {
            for ((k, value) in v) {
                if (k != null) map[k.toString()] = value
            }
        } else if (v is String && v.trim().startsWith("{")) {
            try {
                val jsonMap: HashMap<String, Any?>? = Gson().fromJson(
                    v.trim(), object : TypeToken<HashMap<String, Any?>>() {}.type
                )
                if (jsonMap != null) map.putAll(jsonMap)
            } catch (_: Exception) {}
        }
        return map
    }

    private fun attachFirebasePopularityListeners() {
        val cal = Calendar.getInstance()
        val todayStr = String.format(
            Locale.US, "%04d-%02d-%02d",
            cal[Calendar.YEAR], cal[Calendar.MONTH] + 1, cal[Calendar.DAY_OF_MONTH]
        )
        val rootDb = FirebaseDatabase.getInstance(FIREBASE_DB_URL).reference
        viewsTotalRef = rootDb.child("views_total")
        viewsDailyTodayRef = rootDb.child("views_daily").child(todayStr)

        val tListener = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                if (isFinishing || isDestroyed) return
                viewsTotalMap.clear()
                for (c in snap.children) {
                    val k = c.key ?: continue
                    viewsTotalMap[k] = parseLongSafe(c.value)
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        val dListener = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                if (isFinishing || isDestroyed) return
                viewsDailyMap.clear()
                for (c in snap.children) {
                    val k = c.key ?: continue
                    viewsDailyMap[k] = parseLongSafe(c.value)
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        viewsTotalListener = tListener
        viewsDailyListener = dListener
        viewsTotalRef?.addValueEventListener(tListener)
        viewsDailyTodayRef?.addValueEventListener(dListener)
    }

    private fun loadHeroLeaderboardData() {
        FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (isFinishing || isDestroyed || !snapshot.exists()) return
                    heroLbEntries.clear()
                    for (userSnap in snapshot.children) {
                        val key = userSnap.key ?: ""
                        val n = userSnap.child("name").value?.toString()?.trim() ?: ""
                        val un = userSnap.child("username").value?.toString()?.trim() ?: ""
                        val name = n.ifEmpty { un.ifEmpty { "Pengguna" } }
                        val photoUrl = userSnap.child("photoURL").value?.toString()?.trim() ?: ""
                        val frameUrl = userSnap.child("avatarFrame").value?.toString()?.trim() ?: ""
                        val exp = parseLongSafe(userSnap.child("exp").value)
                        var wMs = 0L
                        for (h in userSnap.child("history").children) {
                            wMs += parseLongSafe(h.child("positionMs").value)
                        }
                        heroLbEntries.add(HeroLeaderEntry(key, name, photoUrl, frameUrl, exp, wMs))
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun attachGlobalChatTickerListener() {
        val ref = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("live_chat").limitToLast(5)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                chatTickerMessages.clear()
                for (child in snapshot.children) {
                    var author = child.child("author").value?.toString()?.trim() ?: ""
                    if (author.isEmpty()) author = child.child("username").value?.toString()?.trim() ?: ""
                    if (author.isEmpty()) author = "Anonim"
                    var text = child.child("text").value?.toString()?.trim() ?: ""
                    val sticker = child.child("stickerUrl").value?.toString()?.trim() ?: ""
                    if (text.isEmpty() && sticker.isNotEmpty()) text = "[Stiker]"
                    if (text.isEmpty()) continue
                    val photo = child.child("photoURL").value?.toString()?.trim() ?: ""
                    val frame = child.child("avatarFrame").value?.toString()?.trim() ?: ""
                    chatTickerMessages.add(
                        hashMapOf(
                            "author" to author,
                            "text" to text,
                            "photoURL" to photo,
                            "avatarFrame" to frame
                        )
                    )
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        chatTickerListener = listener
        ref.addValueEventListener(listener)
    }

    private fun loadLocalDownloads() {
        val found = ArrayList<HashMap<String, Any?>>()
        val seenPaths = HashSet<String>()
        for (t in DongflixDownloadManager.getInstance().getTasks(this)) {
            val path = safeStr(t, "file_path")
            val status = safeStr(t, "status", "downloading")
            val pct = parseLongSafe(t["progress"]).toInt()
            val dl = parseLongSafe(t["downloaded"])
            val tot = parseLongSafe(t["total"])
            val row = HashMap<String, Any?>(t)
            row["is_active_download"] = (status != "completed")
            row["size_mb"] = when (status) {
                "completed" -> {
                    val sz = if (tot > 0L) tot else dl
                    String.format(Locale.US, "%.1f MB", sz / (1024f * 1024f))
                }
                "failed" -> "Gagal"
                else -> String.format(Locale.US, "%d%% • %.1f MB", pct, dl / (1024f * 1024f))
            }
            if (path.isNotEmpty()) seenPaths.add(path)
            found.add(row)
        }
        try {
            val dirs = arrayOf(
                getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
                getExternalFilesDir(Environment.DIRECTORY_MOVIES),
                filesDir
            )
            for (dir in dirs) {
                if (dir != null && dir.exists() && dir.isDirectory && dir.canRead()) {
                    collectDownloadFiles(dir, found, seenPaths, 0)
                }
            }
        } catch (_: Exception) {}
        downloadsList.clear()
        downloadsList.addAll(found)
    }

    private fun collectDownloadFiles(
        dir: File,
        out: ArrayList<HashMap<String, Any?>>,
        seenPaths: HashSet<String>,
        depth: Int
    ) {
        if (depth > 3) return
        val children = try {
            dir.listFiles()
        } catch (_: Exception) {
            null
        } ?: return
        for (f in children) {
            if (!f.exists() || !f.canRead()) continue
            if (f.isDirectory) {
                collectDownloadFiles(f, out, seenPaths, depth + 1)
            } else if (f.length() > 0L) {
                val lower = f.name.lowercase(Locale.US)
                if (lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".webm")) {
                    if (seenPaths.contains(f.absolutePath)) continue
                    seenPaths.add(f.absolutePath)
                    out.add(
                        hashMapOf(
                            "title" to f.name.replace(Regex("\\.[^.]+$"), "").replace("_", " "),
                            "episode" to "Offline",
                            "status" to "completed",
                            "progress" to 100,
                            "is_active_download" to false,
                            "file_path" to f.absolutePath,
                            "size_mb" to String.format(Locale.US, "%.1f MB", f.length() / (1024f * 1024f))
                        )
                    )
                }
            }
        }
    }

    private fun buildGroupedDownloads(): List<HashMap<String, Any?>> {
        val grouped = LinkedHashMap<String, ArrayList<HashMap<String, Any?>>>()
        for (item in downloadsList) {
            val title = safeStr(item, "title", "Donghua Offline").trim().ifEmpty { "Donghua Offline" }
            val list = grouped.getOrPut(title) { ArrayList() }
            list.add(item)
        }
        return grouped.entries.map { (title, eps) ->
            val first = eps.firstOrNull()
            val slug = safeStr(first, "slug")
            val matchCatalog = fullCatalogList.firstOrNull { safeStr(it, "slug") == slug || safeStr(it, "title") == title }
            val cover = normalizeCoverUrl(safeStr(matchCatalog, "cover"))
            hashMapOf<String, Any?>(
                "title" to title,
                "cover" to cover,
                "slug" to slug,
                "episodes" to eps,
                "episode_count" to eps.size
            )
        }
    }

    private fun getMergedFavoritesList(): List<HashMap<String, Any?>> {
        val dedup = LinkedHashMap<String, HashMap<String, Any?>>()
        for (item in favoritesList) {
            val s = safeStr(item, "slug")
            if (s.isNotEmpty()) dedup[s] = item
        }
        for ((k, v) in favPrefs.all) {
            if (k.startsWith("fav_") && v is String) {
                try {
                    val m: HashMap<String, Any?>? = Gson().fromJson(
                        v, object : TypeToken<HashMap<String, Any?>>() {}.type
                    )
                    if (m != null) {
                        val s = safeStr(m, "slug", k.substring(4))
                        if (!dedup.containsKey(s)) dedup[s] = m
                    }
                } catch (_: Exception) {}
            }
        }
        return ArrayList(dedup.values)
    }

    private fun openWatchBySlug(slug: String, epPath: String = "", positionMs: Long = 0L) {
        if (slug.isEmpty()) return
        val intent = Intent(this, WatchActivity::class.java)
        intent.putExtra("slug", slug)
        if (epPath.isNotEmpty()) intent.putExtra("epPath", epPath)
        if (positionMs > 0L) intent.putExtra("positionMs", positionMs)
        startActivity(intent)
    }

    private fun openCatalog(sectionTitle: String, filterKey: String) {
        val intent = Intent(this, CatalogActivity::class.java)
        intent.putExtra("section_title", sectionTitle)
        intent.putExtra("filter_type", filterKey)
        startActivity(intent)
    }

    private fun sortCatalogByViews(
        src: List<HashMap<String, Any?>>,
        primary: Map<String, Long>,
        secondary: Map<String, Long>?
    ): List<HashMap<String, Any?>> {
        return src.sortedWith { a, b ->
            val sA = safeStr(a, "slug")
            val sB = safeStr(b, "slug")
            val pA = primary[sA] ?: 0L
            val pB = primary[sB] ?: 0L
            if (pB != pA) return@sortedWith pB.compareTo(pA)
            if (secondary == null) return@sortedWith 0
            val secA = secondary[sA] ?: 0L
            val secB = secondary[sB] ?: 0L
            secB.compareTo(secA)
        }
    }

    private fun filterCatalogByGenreOrStatus(key: String): List<HashMap<String, Any?>> {
        if (key == "all") return fullCatalogList
        return fullCatalogList.filter { item ->
            val status = safeStr(item, "status").lowercase(Locale.US)
            val genres = safeStr(item, "genres").lowercase(Locale.US)
            val title = safeStr(item, "title").lowercase(Locale.US)
            when (key) {
                "ongoing" -> status.contains("ongoing")
                "completed" -> status.contains("completed") || status.contains("tamat")
                "cultivation" -> genres.contains("cultiv") || genres.contains("fantasy") || genres.contains("xianxia") || genres.contains("martial")
                "romance" -> genres.contains("roman")
                "comedy" -> genres.contains("comed")
                "mystery" -> genres.contains("myster") || genres.contains("thriller")
                "movie" -> genres.contains("movie") || status.contains("movie") || title.contains("movie")
                else -> true
            }
        }
    }

    private fun claimDailyCheckin() {
        if (isClaimingCheckin) return
        val user = FirebaseAuth.getInstance().currentUser ?: return
        if (currentUserKey.isEmpty()) return
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (checkedInDates.contains(todayStr)) {
            DongflixToast.show(this, "Cek-in hari ini sudah diklaim")
            return
        }
        isClaimingCheckin = true
        checkedInDates.add(todayStr)
        val newExp = currentUserExp + 100L
        val newTodayExp = if (todayStr == currentTodayExpDate) currentTodayExp + 100L else 100L
        currentUserExp = newExp
        currentTodayExp = newTodayExp
        currentTodayExpDate = todayStr

        val userNode = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
            .getReference("users").child(currentUserKey)
        val updates = hashMapOf<String, Any>(
            "exp" to newExp,
            "expToday" to newTodayExp,
            "expTodayDate" to todayStr,
            "checkin/lastDate" to todayStr,
            "checkin/days/$todayStr" to true
        )
        userNode.updateChildren(updates)
        isClaimingCheckin = false
        DongflixToast.show(this, "Cek-in berhasil! +100 EXP")
    }

    @Composable
    private fun MainScreen() {
        var downloadSheetData by remember { mutableStateOf<Triple<String, String, ArrayList<HashMap<String, Any?>>>?>(null) }
        var showMyCommentsDialog by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0C10))
        ) {
            when (activeNavTabIndex) {
                0 -> BerandaTab(onScrollCompactChanged = { compact -> isNavbarCompact = compact })
                1 -> JelajahiTab(onScrollCompactChanged = { compact -> isNavbarCompact = compact })
                2 -> PustakaTab(
                    onOpenDownloadSheet = { title, cover, eps ->
                        downloadSheetData = Triple(title, cover, eps)
                    }
                )
                4 -> CariTab()
                3 -> AkunTab(onOpenMyComments = { showMyCommentsDialog = true })
            }

            // Bottom gradient shadow (removes system navbar background look)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(148.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xCC0B0C10), Color(0xFF0B0C10))
                        )
                    )
            )

            // Bottom area: MiniPlayer Inline Slot + Floating Liquid Navbar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val hasMiniPlayer = DongflixPlayerManager.getInstance().isMiniPlayerActive &&
                    DongflixPlayerManager.getInstance().sharedMediaPlayer != null

                AnimatedVisibility(
                    visible = !(isNavbarCompact && hasMiniPlayer),
                    enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
                ) {
                    AndroidView(
                        factory = { ctx ->
                            FrameLayout(ctx).apply {
                                id = R.id.mini_player_inline_slot
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!isOfflineMode) {
                    FloatingLiquidNavbar(
                        activeTab = activeNavTabIndex,
                        compact = isNavbarCompact,
                        hasMiniPlayer = hasMiniPlayer,
                        onSelectTab = { idx ->
                            activeNavTabIndex = idx
                            if (idx != 0 && idx != 1) isNavbarCompact = false
                        },
                        onExpand = { isNavbarCompact = false }
                    )
                }
            }
        }

        // Downloaded Episodes BottomSheet
        val dlSheet = downloadSheetData
        if (dlSheet != null) {
            DownloadedEpisodesSheet(
                title = dlSheet.first,
                episodes = dlSheet.third,
                onDismiss = { downloadSheetData = null }
            )
        }

        // My Comments Dialog
        if (showMyCommentsDialog) {
            MyCommentsDialog(onDismiss = { showMyCommentsDialog = false })
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun BerandaTab(onScrollCompactChanged: (Boolean) -> Unit) {
        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
        val isCompactNow by remember {
            derivedStateOf {
                listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 220
            }
        }
        LaunchedEffect(isCompactNow) {
            onScrollCompactChanged(isCompactNow)
        }

        val todaySorted = remember(fullCatalogList.size, viewsDailyMap.size, viewsTotalMap.size) {
            sortCatalogByViews(fullCatalogList, viewsDailyMap, viewsTotalMap).take(8)
        }
        val popularDongflix = remember(fullCatalogList.size, viewsTotalMap.size, viewsDailyMap.size) {
            sortCatalogByViews(fullCatalogList, viewsTotalMap, viewsDailyMap).take(10)
        }
        val romanceList = remember(fullCatalogList.size) { filterCatalogByGenreOrStatus("romance").take(10) }
        val cultivationList = remember(fullCatalogList.size) { filterCatalogByGenreOrStatus("cultivation").take(10) }
        val completedList = remember(fullCatalogList.size) { filterCatalogByGenreOrStatus("completed").take(10) }
        val comedyList = remember(fullCatalogList.size) { filterCatalogByGenreOrStatus("comedy").take(10) }
        val mysteryList = remember(fullCatalogList.size) { filterCatalogByGenreOrStatus("mystery").take(10) }
        val movieList = remember(fullCatalogList.size) { filterCatalogByGenreOrStatus("movie").take(10) }

        val firstCover = remember(listMap.size) {
            if (listMap.isNotEmpty()) normalizeCoverUrl(safeStr(listMap[0], "cover")) else ""
        }
        val pagerCount = remember(listMap.size) { min(5, max(1, listMap.size + 1)) }
        val pagerState = rememberPagerState(pageCount = { pagerCount })

        LaunchedEffect(pagerCount) {
            while (true) {
                delay(4500L)
                if (pagerCount > 1 && !pagerState.isScrollInProgress) {
                    val next = (pagerState.currentPage + 1) % pagerCount
                    pagerState.animateScrollToPage(next)
                }
            }
        }

        val bgCoverUrl = remember(pagerState.currentPage, listMap.size, firstCover) {
            if (pagerState.currentPage == 0) firstCover
            else {
                val item = listMap.getOrNull(pagerState.currentPage - 1)
                normalizeCoverUrl(safeStr(item, "cover")).ifEmpty { firstCover }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // Blurred ambient cover background behind top header + hero
            if (bgCoverUrl.isNotEmpty()) {
                AsyncImage(
                    model = bgCoverUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(430.dp)
                        .blur(42.dp)
                        .alpha(0.45f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(440.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x550B0C10), Color(0xAA0B0C10), Color(0xFF0B0C10))
                            )
                        )
                )
            }

            androidx.compose.foundation.lazy.LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 152.dp)
            ) {
                item(key = "top_header_hero") {
                    Column(modifier = Modifier.statusBarsPadding()) {
                // Top Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF151821))
                            .border(1.dp, Color(0x22FFFFFF), CircleShape)
                            .clickable { activeNavTabIndex = 3 },
                        contentAlignment = Alignment.Center
                    ) {
                        if (currentPhotoUrl.isNotEmpty()) {
                            AsyncImage(
                                model = currentPhotoUrl,
                                contentDescription = "Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = currentDisplayName.take(1).uppercase(Locale.US),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = getGreeting(),
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp
                        )
                        Text(
                            text = currentDisplayName,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Top action pill (Notif + Chat) - matching activity_main.xml
                    Row(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x66141824))
                            .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(50))
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { startActivity(Intent(this@MainActivity, NotificationActivity::class.java)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = androidx.compose.ui.res.painterResource(R.drawable.ic_notifications),
                                contentDescription = "Notifikasi",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .width(1.dp)
                                .height(18.dp)
                                .background(Color(0x26FFFFFF))
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { startActivity(Intent(this@MainActivity, ChatActivity::class.java)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = androidx.compose.ui.res.painterResource(R.drawable.ic_chat),
                                contentDescription = "Chat",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Hero Slider (Slide 0 = Leaderboard, Slides 1..4 = Donghua Cards)
                if (isMainLoading && listMap.isEmpty()) {
                    ShimmerPlaceholderBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(228.dp)
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                } else {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        pageSpacing = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(228.dp)
                    ) { page ->
                        if (page == 0) {
                            HeroLeaderboardSlide()
                        } else {
                            val item = listMap.getOrNull(page - 1)
                            if (item != null) {
                                HeroDonghuaSlide(item)
                            }
                        }
                    }
                }

                // Pager Dots
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(pagerCount) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .width(if (active) 16.dp else 5.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (active) Color.White else Color(0x80FFFFFF))
                        )
                    }
                }

                // Chat Global Ticker
                Spacer(modifier = Modifier.height(12.dp))
                GlobalChatTickerBar(
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                    }
                }

                // Lanjutkan Menonton
                if (historyList.isNotEmpty()) {
                    item(key = "continue_watching") {
                        Column {
                            Spacer(modifier = Modifier.height(18.dp))
                            SectionHeaderRow(
                                title = "Lanjutkan Menonton",
                                actionLabel = "Lihat Semua",
                                onAction = { activeNavTabIndex = 2; activePustakaTab = 0 }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(historyList.take(10)) { h ->
                                    ContinueWatchingCard(h)
                                }
                            }
                        }
                    }
                }

                // Baru Diupdate (3-column grid)
                item(key = "baru_diupdate") {
                    Column {
                        Spacer(modifier = Modifier.height(18.dp))
                        SectionHeaderRow(
                            title = "Baru Diupdate",
                            actionLabel = "Lihat Semua",
                            onAction = { openCatalog("Baru Diupdate", "all") }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (isMainLoading && listMap.isEmpty()) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                repeat(2) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        repeat(3) {
                                            ShimmerPlaceholderBox(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(165.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            BaruDiupdateGrid(listMap.take(12))
                        }
                    }
                }

                // Horizontal Sections
                item(key = "sec_today") { HorizontalCategorySection("Populer Hari Ini", todaySorted) { openCatalog("Populer Hari Ini", "all") } }
                item(key = "sec_pop") { HorizontalCategorySection("Populer di Dongflix", popularDongflix) { openCatalog("Populer di Dongflix", "popular_dongflix") } }
                item(key = "sec_rom") { HorizontalCategorySection("Romantis Tipis-Tipis", romanceList) { openCatalog("Romantis Tipis-Tipis", "romance") } }
                item(key = "sec_cul") { HorizontalCategorySection("Kultivasi & Keabadian", cultivationList) { openCatalog("Kultivasi & Keabadian", "cultivation") } }
                item(key = "sec_com") { HorizontalCategorySection("Donghua Tamat", completedList) { openCatalog("Donghua Tamat", "completed") } }
                item(key = "sec_cmd") { HorizontalCategorySection("Komedi Ringan", comedyList) { openCatalog("Komedi Ringan", "comedy") } }
                item(key = "sec_mys") { HorizontalCategorySection("Misteri & Teka-Teki", mysteryList) { openCatalog("Misteri & Teka-Teki", "mystery") } }
                item(key = "sec_mov") { HorizontalCategorySection("Donghua Movie", movieList) { openCatalog("Donghua Movie", "movie") } }
            }
        }
    }

    @Composable
    private fun HeroLeaderboardSlide() {
        var metric by remember { mutableStateOf("EXP") }
        val sorted = remember(heroLbEntries.size, metric) {
            heroLbEntries.sortedByDescending { if (metric == "Watch") it.watchMs else it.exp }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xB8181412), Color(0xCC0E1015))
                    )
                )
                .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(22.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        startActivity(Intent(this@MainActivity, LeaderboardActivity::class.java))
                    }
                ) {
                    Text(
                        text = "Leaderboard",
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        painter = androidx.compose.ui.res.painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = Color(0xFFCBD5E1),
                        modifier = Modifier.size(15.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x24FFFFFF))
                        .padding(3.dp)
                ) {
                    listOf("EXP" to "EXP", "Watch" to "Nonton").forEach { (valKey, label) ->
                        val active = metric == valKey
                        Text(
                            text = label,
                            color = if (active) Color(0xFF0B0C10) else Color(0xFFCBD5E1),
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) Color.White else Color.Transparent)
                                .clickable { metric = valKey }
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (sorted.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Memuat peringkat...", color = Color(0xFF94A3B8), fontSize = 12.5.sp)
                }
            } else {
                val p1 = sorted.getOrNull(0)
                val p2 = sorted.getOrNull(1)
                val p3 = sorted.getOrNull(2)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    p2?.let { HeroPodiumAvatar(it, 2, 46, metric) }
                    p1?.let { HeroPodiumAvatar(it, 1, 60, metric) }
                    p3?.let { HeroPodiumAvatar(it, 3, 44, metric) }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(sorted.take(10).mapIndexed { i, e -> i + 1 to e }) { (rank, entry) ->
                        val scoreStr = if (metric == "Watch") {
                            "${max(0L, entry.watchMs / 60000L)} mnt"
                        } else if (entry.exp >= 1000L) {
                            String.format(Locale.US, "%.1frb", entry.exp / 1000.0).replace(".", ",")
                        } else "${entry.exp}"
                        Row(
                            modifier = Modifier
                                .widthIn(min = 195.dp, max = 230.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x1EFFFFFF))
                                .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(50))
                                .clickable {
                                    ProfileActivity.open(this@MainActivity, entry.key, entry.name, entry.photoUrl, "Member")
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "#$rank",
                                color = if (rank == 1) Color(0xFFFBBF24) else Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            AndroidView(
                                factory = { c -> AvatarDecorationView(c, 22, false) },
                                update = { v -> v.bind(entry.photoUrl, entry.name, entry.frameUrl) }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = entry.name,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = scoreStr,
                                color = Color(0xFFE2E8F0),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun HeroPodiumAvatar(entry: HeroLeaderEntry, rank: Int, sizeDp: Int, metric: String) {
        val rankColor = when (rank) {
            1 -> Color(0xFFFBBF24)
            2 -> Color(0xFFE2E8F0)
            else -> Color(0xFFD97706)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.clickable {
                ProfileActivity.open(this@MainActivity, entry.key, entry.name, entry.photoUrl, "Member")
            }
        ) {
            Box(contentAlignment = Alignment.BottomCenter) {
                AndroidView(
                    factory = { c -> AvatarDecorationView(c, sizeDp, false) },
                    update = { v -> v.bind(entry.photoUrl, entry.name, entry.frameUrl) }
                )
                Text(
                    text = "#$rank",
                    color = rankColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xDD111318))
                        .border(1.dp, rankColor.copy(alpha = 0.6f), RoundedCornerShape(50))
                        .padding(horizontal = 7.dp, vertical = 1.dp)
                )
            }
        }
    }

    @Composable
    private fun HeroDonghuaSlide(item: HashMap<String, Any?>) {
        val cover = normalizeCoverUrl(safeStr(item, "cover"))
        val slug = safeStr(item, "slug")
        val title = cleanText(safeStr(item, "title"))
        val synopsis = cleanText(safeStr(item, "synopsis"))
        val epRaw = cleanText(safeStr(item, "episode")).trim()
        val epBadge = when {
            epRaw.isEmpty() -> "Donghua"
            epRaw.lowercase(Locale.US).startsWith("ep") -> epRaw
            else -> "Ep $epRaw"
        }
        val stBadge = cleanText(safeStr(item, "status")).trim().uppercase(Locale.US).ifEmpty { "ONGOING" }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF14161D))
                .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(22.dp))
                .clickable { openWatchBySlug(slug) }
        ) {
            AsyncImage(
                model = cover,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0x8C0B0C10), Color(0xEC0B0C10))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = epBadge,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x80111318))
                            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                    Text(
                        text = stBadge,
                        color = Color(0xFF93C5FD),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x2E3B82F6))
                            .border(1.dp, Color(0x6660A5FA), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                if (synopsis.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = synopsis,
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }

    @Composable
    private fun GlobalChatTickerBar(modifier: Modifier = Modifier) {
        var idx by remember { mutableStateOf(0) }
        LaunchedEffect(chatTickerMessages.size) {
            while (chatTickerMessages.size > 1) {
                delay(3500L)
                idx = (idx + 1) % chatTickerMessages.size
            }
        }

        val dotTransition = rememberInfiniteTransition(label = "onlineDot")
        val dotAlpha by dotTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.2f,
            animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
            label = "dotAlpha"
        )

        val currentMsg = chatTickerMessages.getOrNull(idx.coerceIn(0, max(0, chatTickerMessages.size - 1)))

        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF12151E))
                .border(1.dp, Color(0x18FFFFFF), RoundedCornerShape(50))
                .clickable { startActivity(Intent(this@MainActivity, ChatActivity::class.java)) }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                Icon(
                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_chat),
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(19.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(7.dp)
                        .alpha(dotAlpha)
                        .clip(CircleShape)
                        .background(Color(0xFF22C55E))
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Chat Global",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .width(1.dp)
                    .height(14.dp)
                    .background(Color(0x28FFFFFF))
            )

            if (currentMsg == null) {
                Text(
                    text = "Belum ada pesan. Mulai ngobrol yuk",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            } else {
                val author = currentMsg["author"] ?: "Anonim"
                val text = currentMsg["text"] ?: ""
                val photo = currentMsg["photoURL"] ?: ""
                val frame = currentMsg["avatarFrame"] ?: ""

                AndroidView(
                    factory = { c -> AvatarDecorationView(c, 22, false) },
                    update = { v -> v.bind(photo, author, frame) }
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)) {
                            append("$author : ")
                        }
                        withStyle(SpanStyle(color = Color(0xFFE2E8F0))) {
                            append(text)
                        }
                    },
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                Icons.Rounded.ArrowForward,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }

    @Composable
    private fun SectionHeaderRow(title: String, actionLabel: String, onAction: () -> Unit) {
        val parts = title.trim().split(" ", limit = 2)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                        append(parts.getOrElse(0) { title })
                    }
                    if (parts.size > 1) {
                        withStyle(SpanStyle(color = Color(0xFF94A3B8), fontWeight = FontWeight.Medium)) {
                            append(" ${parts[1]}")
                        }
                    }
                },
                fontSize = 16.sp
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onAction)
            ) {
                Text(text = actionLabel, color = Color(0xFF94A3B8), fontSize = 12.5.sp)
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }

    @Composable
    private fun ContinueWatchingCard(item: HashMap<String, Any?>) {
        val title = cleanText(safeStr(item, "title", "Donghua"))
        val cover = normalizeCoverUrl(safeStr(item, "cover").ifEmpty { safeStr(item, "poster") })
        val epRaw = safeStr(item, "episode", "1").trim()
        val epText = if (epRaw.uppercase(Locale.US).startsWith("EP")) epRaw.uppercase(Locale.US) else "EP $epRaw"
        val rem = formatRemainingMinutesText(item)
        val slug = safeStr(item, "slug")
        val epPath = safeStr(item, "epPath")
        val posMs = parseLongSafe(item["positionMs"])
        val durMs = parseLongSafe(item["durationMs"])
        val progress = when {
            durMs > 0L && posMs > 0L -> (posMs.toFloat() / durMs.toFloat()).coerceIn(0.05f, 1f)
            durMs > 0L && posMs <= 0L -> 0f
            else -> 0.5f
        }

        Box(
            modifier = Modifier
                .width(196.dp)
                .height(104.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF071830), Color(0xFF0C2847))))
                .dongflixPressClick { openWatchBySlug(slug, epPath, posMs) }
        ) {
            if (cover.isNotEmpty()) {
                AsyncImage(
                    model = cover,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.75f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0x55030A14), Color(0xE6030A14))
                        )
                    )
            )
            Text(
                text = rem,
                color = Color.White,
                fontSize = 10.sp,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 7.dp, end = 7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xB30A0E17))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 11.dp, vertical = 8.dp)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = epText,
                    color = Color(0xFFCBD5E1),
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color(0x26FFFFFF))
            ) {
                if (progress > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .background(Color(0xFF38BDF8))
                    )
                }
            }
        }
    }

    @Composable
    private fun BaruDiupdateGrid(items: List<HashMap<String, Any?>>) {
        val rows = items.chunked(3)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        PosterCard(item, Modifier.weight(1f))
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    @Composable
    private fun HorizontalCategorySection(
        title: String,
        items: List<HashMap<String, Any?>>,
        onSeeAll: () -> Unit
    ) {
        if (items.isEmpty()) return
        Spacer(modifier = Modifier.height(18.dp))
        SectionHeaderRow(title = title, actionLabel = "Lihat Semua", onAction = onSeeAll)
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items) { item ->
                PosterCard(item, Modifier.width(114.dp))
            }
        }
    }

    @Composable
    private fun PosterCard(item: HashMap<String, Any?>, modifier: Modifier = Modifier) {
        val title = cleanText(safeStr(item, "title"))
        val cover = normalizeCoverUrl(safeStr(item, "cover"))
        val epRaw = cleanText(safeStr(item, "episode")).trim()
        val epText = when {
            epRaw.isEmpty() -> ""
            epRaw.lowercase(Locale.US).startsWith("ep") -> epRaw
            else -> "Ep $epRaw"
        }
        val status = safeStr(item, "status")
        val slug = safeStr(item, "slug")
        val isCompleted = status.lowercase(Locale.US).let { it.contains("completed") || it.contains("tamat") }

        Column(
            modifier = modifier
                .padding(bottom = 4.dp)
                .clickable { openWatchBySlug(slug) }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF111111))
            ) {
                AsyncImage(
                    model = cover,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(55.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xCC000000))
                            )
                        )
                )
                if (status.isNotEmpty()) {
                    Text(
                        text = if (isCompleted) "Completed" else "Ongoing",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (isCompleted) Color(0xBB16A34A) else Color(0xBB2563EB))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (epText.isNotEmpty()) {
                    Text(
                        text = epText,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                lineHeight = 15.sp,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(36.dp)
            )
        }
    }

    @Composable
    private fun JelajahiTab(onScrollCompactChanged: (Boolean) -> Unit) {
        var activeFilter by remember { mutableStateOf("all") }
        var visibleLimit by remember { mutableStateOf(15) }
        val gridState = rememberLazyGridState()

        val filteredList = remember(fullCatalogList.size, activeFilter) {
            filterCatalogByGenreOrStatus(activeFilter)
        }
        val displayedList = remember(filteredList, visibleLimit) {
            filteredList.take(visibleLimit)
        }

        val firstVisible by remember { derivedStateOf { gridState.firstVisibleItemIndex } }
        LaunchedEffect(firstVisible) {
            onScrollCompactChanged(firstVisible > 3)
        }

        // Pagination every 15 items without jumping back to top
        val shouldLoadMore by remember(filteredList.size, visibleLimit) {
            derivedStateOf {
                val lastIdx = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                visibleLimit < filteredList.size && lastIdx >= displayedList.size - 3
            }
        }
        LaunchedEffect(shouldLoadMore) {
            if (shouldLoadMore) {
                delay(250L)
                visibleLimit = min(filteredList.size, visibleLimit + 15)
            }
        }

        val filters = listOf(
            "Semua" to "all",
            "Ongoing" to "ongoing",
            "Tamat" to "completed",
            "Kultivasi" to "cultivation",
            "Romantis" to "romance",
            "Komedi" to "comedy",
            "Misteri" to "mystery",
            "Movie" to "movie"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Jelajahi",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${filteredList.size} judul",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF141822))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filters.forEach { (label, key) ->
                    val sel = activeFilter == key
                    Text(
                        text = label,
                        color = if (sel) Color.White else Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (sel) Color(0xFF2563EB) else Color(0xFF111318))
                            .clickable {
                                activeFilter = key
                                visibleLimit = 15
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 145.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(displayedList) { _, item ->
                    PosterCard(item)
                }
                if (visibleLimit < filteredList.size) {
                    item(span = { GridItemSpan(3) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = Color(0xFF38BDF8),
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun PustakaTab(
        onOpenDownloadSheet: (String, String, ArrayList<HashMap<String, Any?>>) -> Unit
    ) {
        val groupedDownloads = remember(downloadsList.size, downloadsList.toList(), fullCatalogList.size) {
            buildGroupedDownloads()
        }
        val mergedFavorites = remember(favoritesList.size, activePustakaTab) {
            getMergedFavoritesList()
        }
        val activeData: List<HashMap<String, Any?>> = when (activePustakaTab) {
            0 -> historyList
            1 -> mergedFavorites
            else -> groupedDownloads
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isOfflineMode) "Unduhan Offline" else "Pustaka",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${activeData.size} item",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF141822))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            if (!isOfflineMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF13161E))
                        .padding(4.dp)
                ) {
                    listOf("Riwayat", "Daftarku", "Unduhan").forEachIndexed { idx, label ->
                        val sel = activePustakaTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) Color.White else Color.Transparent)
                                .clickable { activePustakaTab = idx }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (sel) Color(0xFF0B0C10) else Color(0xFF94A3B8),
                                fontSize = 13.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (activeData.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = androidx.compose.ui.res.painterResource(
                                when (activePustakaTab) {
                                    0 -> R.drawable.ic_play1
                                    1 -> R.drawable.ic_bookmark
                                    else -> R.drawable.ic_download
                                }
                            ),
                            contentDescription = null,
                            tint = Color(0xFF475569),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = when (activePustakaTab) {
                                0 -> "Belum ada riwayat tontonan"
                                1 -> "Daftarku masih kosong"
                                else -> "Belum ada unduhan"
                            },
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when (activePustakaTab) {
                                0 -> "Episode yang kamu tonton akan muncul di sini."
                                1 -> "Simpan donghua favoritmu untuk ditonton nanti."
                                else -> "Video yang kamu unduh akan tersimpan di sini."
                            },
                            color = Color(0xFF94A3B8),
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 140.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(activeData) { item ->
                        if (activePustakaTab == 2) {
                            val title = safeStr(item, "title", "Donghua Offline")
                            val cover = safeStr(item, "cover")
                            val epCount = parseLongSafe(item["episode_count"]).toInt()
                            @Suppress("UNCHECKED_CAST")
                            val eps = item["episodes"] as? ArrayList<HashMap<String, Any?>> ?: ArrayList()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF13161E))
                                    .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(14.dp))
                                    .clickable { onOpenDownloadSheet(title, cover, eps) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(64.dp)
                                        .height(84.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF1D2230)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (cover.isNotEmpty()) {
                                        AsyncImage(
                                            model = cover,
                                            contentDescription = title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            painter = androidx.compose.ui.res.painterResource(R.drawable.ic_download),
                                            contentDescription = null,
                                            tint = Color(0xFF64748B),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "$epCount Episode",
                                        color = Color(0xFF38BDF8),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_chevron_right),
                                    contentDescription = null,
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            val title = cleanText(safeStr(item, "title"))
                            val cover = normalizeCoverUrl(safeStr(item, "poster").ifEmpty { safeStr(item, "cover") })
                            val slug = safeStr(item, "slug")
                            val sub = if (activePustakaTab == 0) {
                                "${safeStr(item, "episode", "Ep 1")} • ${formatRemainingMinutesText(item)}"
                            } else {
                                safeStr(item, "status", "Tersimpan")
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF13161E))
                                    .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(14.dp))
                                    .clickable {
                                        openWatchBySlug(
                                            slug,
                                            safeStr(item, "epPath"),
                                            parseLongSafe(item["positionMs"])
                                        )
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = cover,
                                    contentDescription = title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(64.dp)
                                        .height(84.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF1D2230))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = sub, color = Color(0xFF94A3B8), fontSize = 12.sp)
                                }
                                IconButton(onClick = {
                                    if (activePustakaTab == 0) {
                                        if (slug.isNotEmpty() && currentUserKey.isNotEmpty()) {
                                            FirebaseDatabase.getInstance(FIREBASE_DB_URL)
                                                .getReference("users").child(currentUserKey)
                                                .child("history").child(slug).removeValue()
                                        }
                                        historyList.remove(item)
                                    } else {
                                        if (slug.isNotEmpty()) {
                                            favPrefs.edit().remove("fav_$slug").apply()
                                            if (currentUserKey.isNotEmpty()) {
                                                FirebaseDatabase.getInstance(FIREBASE_DB_URL)
                                                    .getReference("users").child(currentUserKey)
                                                    .child("favorites").child(slug).removeValue()
                                            }
                                        }
                                        favoritesList.remove(item)
                                    }
                                }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Hapus",
                                        tint = Color(0xFF94A3B8)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun DownloadedEpisodesSheet(
        title: String,
        episodes: ArrayList<HashMap<String, Any?>>,
        onDismiss: () -> Unit
    ) {
        val ctx = LocalContext.current
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = Color(0xFF111318),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(vertical = 12.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF2A3040))
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${episodes.size} Episode Tersedia Offline",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    episodes.forEach { epItem ->
                        val epLabel = safeStr(epItem, "episode", "Episode")
                        val path = safeStr(epItem, "file_path")
                        val url = safeStr(epItem, "url")
                        val st = safeStr(epItem, "status", "completed")
                        val isActive = epItem["is_active_download"] == true
                        val pct = parseLongSafe(epItem["progress"]).toInt().coerceIn(0, 100)
                        val sizeMb = safeStr(epItem, "size_mb")

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF181B22))
                                .border(1.dp, Color(0x1EFFFFFF), RoundedCornerShape(14.dp))
                                .clickable {
                                    if (st == "failed" && url.isNotEmpty()) {
                                        onDismiss()
                                        DongflixToast.show(ctx, "Mengulang unduhan di latar belakang...")
                                        DongflixDownloadManager.getInstance().startDownload(ctx, title, epLabel, url)
                                        return@clickable
                                    }
                                    if (isActive) {
                                        DongflixToast.show(ctx, "Unduhan masih berjalan ($pct%)")
                                        return@clickable
                                    }
                                    val videoFile = File(path)
                                    if (path.isEmpty() || !videoFile.exists() || videoFile.length() <= 0L) {
                                        DongflixToast.show(ctx, "File video tidak ditemukan atau rusak")
                                        return@clickable
                                    }
                                    onDismiss()
                                    val intent = Intent(this@MainActivity, WatchActivity::class.java).apply {
                                        putExtra("local_file_path", path)
                                        putExtra("local_title", title)
                                        putExtra("local_episode", epLabel)
                                        putExtra("fullscreen_only", true)
                                    }
                                    startActivity(intent)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = epLabel, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = when {
                                        st == "failed" -> "Unduhan gagal - Ketuk untuk coba lagi"
                                        isActive -> "Mengunduh $pct%"
                                        else -> "Offline" + if (sizeMb.isEmpty()) "" else " - $sizeMb"
                                    },
                                    color = when {
                                        st == "failed" -> Color(0xFFF87171)
                                        isActive -> Color(0xFF38BDF8)
                                        else -> Color(0xFF94A3B8)
                                    },
                                    fontSize = 11.5.sp
                                )
                            }
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Putar",
                                tint = Color(0xFF3B82F6),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Hapus",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier
                                    .size(22.dp)
                                    .clickable {
                                        val taskId = safeStr(epItem, "id")
                                        if (taskId.isNotEmpty()) {
                                            DongflixDownloadManager.getInstance().removeTask(ctx, taskId)
                                        }
                                        if (path.isNotEmpty()) {
                                            try {
                                                File(path).delete()
                                            } catch (_: Exception) {}
                                        }
                                        loadLocalDownloads()
                                        onDismiss()
                                        DongflixToast.show(ctx, "Episode offline dihapus")
                                    }
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun CariTab() {
        var query by remember { mutableStateOf("") }
        val popularSlice = remember(fullCatalogList.size, viewsTotalMap.size) {
            sortCatalogByViews(fullCatalogList, viewsTotalMap, viewsDailyMap).take(10)
        }
        val results = remember(query, fullCatalogList.size, popularSlice) {
            val q = query.trim().lowercase(Locale.US)
            if (q.isEmpty()) popularSlice
            else fullCatalogList.filter {
                safeStr(it, "title").lowercase(Locale.US).contains(q) ||
                    safeStr(it, "genres").lowercase(Locale.US).contains(q)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF141822))
                    .border(1.dp, Color(0x1CFFFFFF), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("Cari judul atau genre...", color = Color(0xFF64748B), fontSize = 14.sp)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                        cursorBrush = SolidColor(Color(0xFF38BDF8)),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Hapus",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { query = "" }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            if (query.isEmpty()) {
                Text(
                    text = "Populer di Dongflix",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(results) { item ->
                    val title = cleanText(safeStr(item, "title"))
                    val desc = cleanText(safeStr(item, "synopsis"))
                    val genres = safeStr(item, "genres").replace("[", "").replace("]", "")
                    val status = "${safeStr(item, "episode")} / ${safeStr(item, "status")}"
                    val cover = normalizeCoverUrl(safeStr(item, "cover"))
                    val slug = safeStr(item, "slug")

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF13161E))
                            .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(14.dp))
                            .clickable { openWatchBySlug(slug) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = cover,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(72.dp)
                                .height(98.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1D2230))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            if (desc.isNotEmpty()) {
                                Text(
                                    text = desc,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            if (genres.isNotEmpty()) {
                                Text(
                                    text = genres,
                                    color = Color(0xFF64748B),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = status,
                                color = Color(0xFF38BDF8),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFF111111))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun AkunTab(onOpenMyComments: () -> Unit) {
        val level = remember(currentUserExp) { UserBadgeView.computeLevelFromExp(currentUserExp) }
        val expInLevel = remember(currentUserExp) {
            if (currentUserExp <= 0L) 0L else ((currentUserExp - 1L) % 1000L) + 1L
        }
        val levelRatio = (expInLevel / 1000f).coerceIn(0f, 1f)
        val totalWatchMins = remember(historyList.size) {
            historyList.sumOf { parseLongSafe(it["positionMs"]) } / 60000L
        }
        val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        val claimedToday = checkedInDates.contains(todayStr)

        // Compute current week dates Mon..Sun
        val weekCal = remember {
            Calendar.getInstance().apply {
                firstDayOfWeek = Calendar.MONDAY
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            }
        }
        val weekDays = remember {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val labels = listOf("S", "S", "R", "K", "J", "S", "M")
            (0 until 7).map { offset ->
                val c = weekCal.clone() as Calendar
                c.add(Calendar.DAY_OF_MONTH, offset)
                labels[offset] to sdf.format(c.time)
            }
        }
        val claimedWeekCount = weekDays.count { checkedInDates.contains(it.second) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .padding(bottom = 140.dp)
        ) {
            // Profile Header Card (Horizontal: Avatar + Name/@username + Lihat Profil)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF111318))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AndroidView(
                        factory = { c -> AvatarDecorationView(c, 64, false) },
                        update = { v -> v.bind(currentPhotoUrl, currentDisplayName, currentFrameUrl) }
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentDisplayName,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "@$currentUsername",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Lihat Profil",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF12151C))
                            .border(1.dp, Color(0x1CFFFFFF), RoundedCornerShape(50))
                            .dongflixPressClick {
                                ProfileActivity.open(
                                    this@MainActivity,
                                    currentUserKey,
                                    currentDisplayName,
                                    currentPhotoUrl,
                                    ""
                                )
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color(0x14FFFFFF))
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AccountStatColumn("$totalWatchMins mnt", "Menit Nonton")
                    AccountStatColumn("${getMergedFavoritesList().size}", "Tersimpan")
                    AccountStatColumn("$currentUserExp", "Total EXP")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Lifetime Premium Banner (Crown icon + Shimmer + Sparkles)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0F2138), Color(0xFF101827), Color(0xFF111318))
                        )
                    )
                    .border(1.dp, Color(0x3838BDF8), RoundedCornerShape(18.dp))
            ) {
                CardShimmerSweepOverlay(tint = Color(0x2038BDF8), modifier = Modifier.matchParentSize())
                SparkleOverlay(color = Color(0x8838BDF8), modifier = Modifier.matchParentSize())
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E3A5F)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = DongflixThemeHelper.SparkleIconVector,
                            contentDescription = "Premium",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Premium Aktif Seumur Hidup", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Streaming bebas iklan & unduhan offline", color = Color(0xFF94A3B8), fontSize = 11.5.sp)
                    }
                    Text(
                        text = "AKTIF",
                        color = Color(0xFF38BDF8),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x1838BDF8))
                            .border(1.dp, Color(0x4438BDF8), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Level Card (Shimmer + Gold Sparkles)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF211C10), Color(0xFF13120F), Color(0xFF111318))
                        )
                    )
                    .border(1.dp, Color(0x38D4AF37), RoundedCornerShape(18.dp))
            ) {
                CardShimmerSweepOverlay(tint = Color(0x1AFBBF24), modifier = Modifier.matchParentSize())
                SparkleOverlay(color = Color(0x88FBBF24), modifier = Modifier.matchParentSize())
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Level kamu", color = Color(0xFFE5D7B2), fontSize = 13.sp)
                        Spacer(modifier = Modifier.weight(1f))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF2B2415))
                                .border(1.dp, Color(0x38D4AF37), RoundedCornerShape(50))
                                .clickable { startActivity(Intent(this@MainActivity, LeaderboardActivity::class.java)) }
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Lihat Leaderboard", color = Color(0xFFE5C77B), fontSize = 11.5.sp)
                            Icon(
                                painter = androidx.compose.ui.res.painterResource(R.drawable.ic_chevron_right),
                                contentDescription = null,
                                tint = Color(0xFFE5C77B),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = Color(0x28D4AF37),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 5.dp.toPx())
                                )
                                drawArc(
                                    color = Color(0xFFD4AF37),
                                    startAngle = -90f,
                                    sweepAngle = 360f * levelRatio,
                                    useCenter = false,
                                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("LV", color = Color(0xFFE5C77B), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (currentUserRole == "Admin") "999+" else "$level",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Kumpulkan EXP", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${1000L - expInLevel} XP lagi • ${(levelRatio * 100).toInt()}%",
                                color = Color(0xFFD6C7A3),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Daily Check-in Card (Shimmer + Orange Sparkles)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF45120A), Color(0xFF280B07), Color(0xFF1A0806))
                        )
                    )
                    .border(1.dp, Color(0x33FB7185), RoundedCornerShape(18.dp))
            ) {
                CardShimmerSweepOverlay(tint = Color(0x18FB7185), modifier = Modifier.matchParentSize())
                SparkleOverlay(color = Color(0x88FB923C), modifier = Modifier.matchParentSize())
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = Color(0x28FFFFFF),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 5.dp.toPx())
                                )
                                drawArc(
                                    color = Color(0xFFF97316),
                                    startAngle = -90f,
                                    sweepAngle = 360f * (claimedWeekCount / 7f),
                                    useCenter = false,
                                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Text("$claimedWeekCount/7", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "EVENT MINGGUAN",
                                color = Color(0xFFFED7AA),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0x24FFFFFF))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Cek-in Harian", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (claimedToday) "Cek-in hari ini selesai" else "Cek-in hari ini siap diklaim • +100 EXP",
                                color = Color(0xFFE2E8F0),
                                fontSize = 11.5.sp
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (claimedToday) Color(0x26FFFFFF) else Color(0xFFFFE4DC))
                                .clickable(enabled = !claimedToday) { claimDailyCheckin() }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (claimedToday) Color(0xFFCBD5E1) else Color(0xFF1D0B08),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (claimedToday) "DIKLAIM" else "KLAIM",
                                color = if (claimedToday) Color(0xFFCBD5E1) else Color(0xFF1D0B08),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(top = 12.dp)
                                .height(2.dp)
                                .background(Color(0x33FFFFFF))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                        weekDays.forEach { (dayChar, dateKey) ->
                            val isChecked = checkedInDates.contains(dateKey)
                            val isToday = dateKey == todayStr
                            val isPast = dateKey < todayStr
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isChecked -> Color(0xFFF97316)
                                                else -> Color(0xFF1A0B08)
                                            }
                                        )
                                        .border(
                                            1.5.dp,
                                            if (isToday && !isChecked) Color.White else Color.Transparent,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isChecked) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    } else if (isPast) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(12.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(dayChar, color = Color(0xFFE2E8F0), fontSize = 10.sp)
                            }
                        }
                    }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Account Menu Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF111318))
                    .padding(6.dp)
            ) {
                AccountMenuRow(R.drawable.ic_settings, "Pengaturan", "Akun, pembaruan aplikasi, dan preferensi") {
                    val intent = Intent(this@MainActivity, SettingsActivity::class.java).apply {
                        putExtra("email", currentUserEmail)
                        putExtra("name", currentDisplayName)
                        putExtra("username", currentUsername)
                        putExtra("bio", currentBio)
                        putExtra("photoURL", currentPhotoUrl)
                        putExtra("avatarFrame", currentFrameUrl)
                    }
                    editProfileLauncher.launch(intent)
                }
                AccountMenuRow(R.drawable.ic_chat, "Komentar Saya", "Lihat semua komentar yang pernah kamu tulis") {
                    onOpenMyComments()
                }
                AccountMenuRow(R.drawable.ic_pustaka, "Pustaka & Riwayat", "Lihat riwayat tontonan dan favorit tersimpan") {
                    activeNavTabIndex = 2
                }
                AccountMenuRow(R.drawable.ic_send, "Chat & Komunitas", "Buka ruang obrolan dan request judul donghua") {
                    startActivity(Intent(this@MainActivity, ChatActivity::class.java))
                }
            }
        }
    }

    @Composable
    private fun AccountStatColumn(value: String, label: String) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = value, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(text = label, color = Color(0xFF94A3B8), fontSize = 11.sp)
        }
    }

    @Composable
    private fun AccountMenuRow(
        iconRes: Int,
        title: String,
        subtitle: String,
        onClick: () -> Unit
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF181C26)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = androidx.compose.ui.res.painterResource(iconRes),
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(text = subtitle, color = Color(0xFF94A3B8), fontSize = 11.5.sp)
            }
            Icon(
                painter = androidx.compose.ui.res.painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = Color(0xFF64748B),
                modifier = Modifier.size(16.dp)
            )
        }
    }

    @Composable
    private fun MyCommentsDialog(onDismiss: () -> Unit) {
        var statusText by remember { mutableStateOf("Memuat komentar kamu...") }
        val comments = remember { mutableStateListOf<Triple<String, String, Long>>() }

        LaunchedEffect(Unit) {
            val curU = FirebaseAuth.getInstance().currentUser
            val myUid = curU?.uid ?: ""
            FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("comments")
                .addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snap: DataSnapshot) {
                        val mine = mutableListOf<Triple<String, String, Long>>()
                        for (slugSnap in snap.children) {
                            val slugKey = slugSnap.key ?: ""
                            for (itemSnap in slugSnap.children) {
                                val m = itemSnap.value as? Map<*, *> ?: continue
                                val cEmail = m["email"]?.toString()?.trim() ?: ""
                                val cUid = m["uid"]?.toString()?.trim() ?: ""
                                val match = (currentUserEmail.isNotEmpty() && currentUserEmail.equals(cEmail, ignoreCase = true)) ||
                                    (myUid.isNotEmpty() && myUid == cUid)
                                if (match) {
                                    val txt = m["text"]?.toString()?.trim()?.ifEmpty { null }
                                        ?: if (!m["stickerUrl"]?.toString().isNullOrEmpty()) "[Stiker]" else ""
                                    val ts = parseLongSafe(m["timestamp"])
                                    mine.add(Triple(slugKey, txt, ts))
                                }
                            }
                        }
                        mine.sortByDescending { it.third }
                        comments.clear()
                        comments.addAll(mine)
                        statusText = if (mine.isEmpty()) "Kamu belum menulis komentar apa pun." else "Total ${mine.size} komentar"
                    }

                    override fun onCancelled(error: DatabaseError) {
                        statusText = "Gagal memuat komentar."
                    }
                })
        }

        ComposeDialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF111318))
                    .border(1.dp, Color(0x1EFFFFFF), RoundedCornerShape(20.dp))
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Komentar Saya", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color(0xFF94A3B8))
                    }
                }
                Text(statusText, color = Color(0xFF94A3B8), fontSize = 12.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    comments.forEach { (slug, body, _) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF12151C))
                                .clickable {
                                    onDismiss()
                                    openWatchBySlug(slug)
                                }
                                .padding(12.dp)
                        ) {
                            Text(slug.replace("_", "-"), color = Color(0xFF38BDF8), fontSize = 11.5.sp)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(body, color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun FloatingLiquidNavbar(
        activeTab: Int,
        compact: Boolean,
        hasMiniPlayer: Boolean,
        onSelectTab: (Int) -> Unit,
        onExpand: () -> Unit
    ) {
        data class NavSlot(val tabIdx: Int, val iconNormal: Int, val iconBold: Int, val desc: String)
        val slots = listOf(
            NavSlot(0, R.drawable.ic_home, R.drawable.ic_home_bold, "Beranda"),
            NavSlot(1, R.drawable.ic_jelajahi, R.drawable.ic_jelajahi_bold, "Jelajahi"),
            NavSlot(2, R.drawable.ic_pustaka, R.drawable.ic_pustaka_bold, "Pustaka"),
            NavSlot(4, R.drawable.ic_search, R.drawable.ic_search_bold, "Cari"),
            NavSlot(3, R.drawable.ic_profile, R.drawable.ic_profile, "Akun")
        )

        val activeSlotIndex = slots.indexOfFirst { it.tabIdx == activeTab }.coerceIn(0, 4)
        val effectiveCompact = compact && hasMiniPlayer

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = effectiveCompact,
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220)))
                        .togetherWith(fadeOut(tween(180)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180)))
                },
                label = "navCompactAnim"
            ) { isComp ->
                if (isComp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val mgr = DongflixPlayerManager.getInstance()
                        val isPlaying = try { mgr.sharedMediaPlayer?.isPlaying == true } catch (_: Exception) { false }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                                .height(62.dp)
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(50))
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    eightbitlab.com.blurview.BlurView(ctx).also { bv ->
                                        DongflixPlayerManager.configureGlassBlur(this@MainActivity, bv, 20f)
                                    }
                                },
                                modifier = Modifier.matchParentSize()
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0x6612151E))
                                    .dongflixPressClick {
                                        val intent = Intent(this@MainActivity, WatchActivity::class.java).apply {
                                            putExtra("slug", mgr.activeSlug)
                                            putExtra("resume_mini_player", true)
                                        }
                                        startActivity(intent)
                                    }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (mgr.activeCoverUrl.isNotEmpty()) {
                                    AsyncImage(
                                        model = mgr.activeCoverUrl,
                                        contentDescription = mgr.activeTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mgr.activeTitle.ifEmpty { "Dongflix" },
                                        color = Color.White,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Ep ${mgr.activeEpisodeLabel}",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 10.5.sp,
                                        maxLines = 1
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        mgr.sharedMediaPlayer?.let { mp ->
                                            try {
                                                if (mp.isPlaying) {
                                                    mp.pause()
                                                    mgr.userPausedMiniPlayer = true
                                                } else {
                                                    mp.start()
                                                    mgr.userPausedMiniPlayer = false
                                                }
                                                mgr.updatePlaybackNotification(this@MainActivity)
                                            } catch (_: Exception) {}
                                        }
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(
                                            if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play1
                                        ),
                                        contentDescription = "Play/Pause",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .border(1.dp, Color(0x28FFFFFF), CircleShape)
                                .dongflixPressClick { onSelectTab(4) },
                            contentAlignment = Alignment.Center
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    eightbitlab.com.blurview.BlurView(ctx).also { bv ->
                                        DongflixPlayerManager.configureGlassBlur(this@MainActivity, bv, 20f)
                                    }
                                },
                                modifier = Modifier.matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(Color(0x6612151E)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_search),
                                    contentDescription = "Cari",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                } else {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                            .clip(RoundedCornerShape(50))
                            .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(50))
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                eightbitlab.com.blurview.BlurView(ctx).also { bv ->
                                    DongflixPlayerManager.configureGlassBlur(this@MainActivity, bv, 20f)
                                }
                            },
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color(0x6612151E))
                                .padding(horizontal = 6.dp)
                        ) {
                            val slotWidth = (this@BoxWithConstraints.maxWidth - 12.dp) / 5f
                            var dragAccumPx by remember { mutableStateOf(0f) }
                            val targetOffset by animateDpAsState(
                                targetValue = slotWidth * activeSlotIndex,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "pillOffset"
                            )

                            Box(
                                modifier = Modifier
                                    .offset(x = targetOffset)
                                    .width(slotWidth)
                                    .fillMaxHeight()
                                    .padding(vertical = 6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0x28FFFFFF))
                                    .border(0.8.dp, Color(0x22FFFFFF), RoundedCornerShape(50))
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(activeSlotIndex) {
                                        detectHorizontalDragGestures(
                                            onDragStart = { dragAccumPx = 0f },
                                            onHorizontalDrag = { _, dragAmount ->
                                                dragAccumPx += dragAmount
                                            },
                                            onDragEnd = {
                                                val slotPx = size.width / 5f
                                                if (slotPx > 0f) {
                                                    val deltaSlots = kotlin.math.round(dragAccumPx / slotPx).toInt()
                                                    if (deltaSlots != 0) {
                                                        val nextSlot = (activeSlotIndex + deltaSlots).coerceIn(0, 4)
                                                        onSelectTab(slots[nextSlot].tabIdx)
                                                    }
                                                }
                                                dragAccumPx = 0f
                                            }
                                        )
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                slots.forEach { slot ->
                                    val isSel = activeTab == slot.tabIdx
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .dongflixPressClick { onSelectTab(slot.tabIdx) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = androidx.compose.ui.res.painterResource(
                                                if (isSel) slot.iconBold else slot.iconNormal
                                            ),
                                            contentDescription = slot.desc,
                                            tint = if (isSel) Color.White else Color(0xFF94A3B8),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        viewsTotalListener?.let { viewsTotalRef?.removeEventListener(it) }
        viewsDailyListener?.let { viewsDailyTodayRef?.removeEventListener(it) }
        userProfileListener?.let { userProfileRef?.removeEventListener(it) }
        chatTickerListener?.let {
            FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("live_chat").removeEventListener(it)
        }
        if (isDownloadReceiverRegistered) {
            try {
                unregisterReceiver(downloadProgressReceiver)
            } catch (_: Exception) {}
            isDownloadReceiverRegistered = false
        }
        DongflixPlayerManager.getInstance().removeMiniPlayerFromActivity(this)
        super.onDestroy()
    }
}
