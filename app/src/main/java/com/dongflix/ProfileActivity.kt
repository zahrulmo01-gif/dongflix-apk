package com.dongflix

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

class ProfileActivity : ComponentActivity() {

    companion object {
        private const val FIREBASE_DB_URL =
            "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app"
        private const val ADMIN_EMAIL = "zahrulms01@gmail.com"

        @JvmStatic
        fun open(
            ctx: Context?,
            targetUserKey: String?,
            fallbackName: String?,
            fallbackPhoto: String?,
            fallbackTag: String?
        ) {
            if (ctx == null || targetUserKey.isNullOrBlank()) return
            val i = Intent(ctx, ProfileActivity::class.java).apply {
                putExtra("target_user_key", targetUserKey.trim())
                if (fallbackName != null) putExtra("fallback_name", fallbackName)
                if (fallbackPhoto != null) putExtra("fallback_photo", fallbackPhoto)
                if (fallbackTag != null) putExtra("fallback_tag", fallbackTag)
            }
            ctx.startActivity(i)
        }
    }

    data class FollowUserMeta(
        val key: String,
        val name: String,
        val handle: String,
        val photo: String,
        val frame: String
    )

    data class FavItem(val title: String, val poster: String, val slug: String)
    data class HistoryItem(val title: String, val poster: String, val episode: String, val slug: String, val ts: Long)

    private var targetUserKey = ""
    private var myUserKey = ""
    private var myEmail = ""
    private var myUid = ""
    private var isOwnProfile = false

    private var loadedName by mutableStateOf("Pengguna")
    private var loadedUsername by mutableStateOf("")
    private var loadedBio by mutableStateOf("")
    private var loadedPhotoUrl by mutableStateOf("")
    private var loadedFrameUrl by mutableStateOf("")
    private var loadedExp by mutableLongStateOf(0L)
    private var loadedIsAdmin by mutableStateOf(false)
    private var loadedFollowersCount by mutableLongStateOf(0L)
    private var loadedFollowingCount by mutableLongStateOf(0L)
    private var isFollowing by mutableStateOf(false)

    private val favoritesList = mutableStateListOf<FavItem>()
    private val historyList = mutableStateListOf<HistoryItem>()
    private val followerKeys = mutableStateListOf<String>()
    private val followingKeys = mutableStateListOf<String>()

    private var targetUserRef: DatabaseReference? = null
    private var targetUserListener: ValueEventListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            window.statusBarColor = AndroidColor.TRANSPARENT
            window.navigationBarColor = AndroidColor.parseColor("#0B0C10")
        }

        FirebaseAuth.getInstance().currentUser?.let { cur ->
            myUid = cur.uid
            myEmail = cur.email?.trim() ?: ""
            myUserKey = if (myEmail.isNotEmpty()) myEmail.lowercase(Locale.US).replace(".", ",") else myUid
        }

        targetUserKey = intent.getStringExtra("target_user_key")?.trim().orEmpty()
        if (targetUserKey.isEmpty()) targetUserKey = myUserKey
        isOwnProfile = myUserKey.isNotEmpty() && myUserKey.equals(targetUserKey, ignoreCase = true)

        intent.getStringExtra("fallback_name")?.trim()?.takeIf { it.isNotEmpty() }?.let { loadedName = it }
        intent.getStringExtra("fallback_photo")?.trim()?.takeIf { it.isNotEmpty() }?.let { loadedPhotoUrl = it }

        val outfitFamily = FontFamily(loadOutfitTypeface())

        setContent {
            ProfileScreen(
                isOwnProfile = isOwnProfile,
                isFollowing = isFollowing,
                name = loadedName,
                username = loadedUsername,
                bio = loadedBio,
                photoUrl = loadedPhotoUrl,
                frameUrl = loadedFrameUrl,
                exp = loadedExp,
                isAdmin = loadedIsAdmin,
                followersCount = loadedFollowersCount,
                followingCount = loadedFollowingCount,
                favorites = favoritesList,
                history = historyList,
                followerKeys = followerKeys,
                followingKeys = followingKeys,
                fontFamily = outfitFamily,
                onBackClick = { finish() },
                onMainActionClick = { handleMainActionClick() },
                onBlockedFollowListClick = {
                    DongflixToast.show(this, "Follower & following hanya bisa dilihat pengguna")
                },
                onLoadFollowMeta = { key, onLoaded -> loadFollowUserMeta(key, onLoaded) },
                onOpenUserProfile = { meta ->
                    open(this, meta.key, meta.name, meta.photo, "")
                },
                onOpenWatch = { slug ->
                    if (slug.isNotEmpty()) {
                        startActivity(Intent(this, WatchActivity::class.java).apply { putExtra("slug", slug) })
                    }
                },
                onCopyProfileLink = {
                    val handleSlug = loadedUsername.ifEmpty { targetUserKey }
                    val profileUrl = "https://dongflix.my.id/profil/${Uri.encode(handleSlug)}"
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Profil Dongflix", profileUrl))
                    DongflixToast.show(this, "Link profil disalin")
                },
                onShareProfile = {
                    val handleSlug = loadedUsername.ifEmpty { targetUserKey }
                    val profileUrl = "https://dongflix.my.id/profil/${Uri.encode(handleSlug)}"
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Lihat profil $loadedName di Dongflix: $profileUrl")
                    }
                    startActivity(Intent.createChooser(shareIntent, "Bagikan Profil"))
                },
                onReportProfile = {
                    val payload = "LAPORAN PROFIL PENGGUNA DONGFLIX\n\n" +
                        "Pelapor: ${myEmail.ifEmpty { "Anonim" }}\n" +
                        "Target User: $loadedName ($targetUserKey)\n" +
                        "Username: @${loadedUsername.ifEmpty { "-" }}"
                    DongflixToast.show(this, "Mengirim laporan pengguna...")
                    TelegramReportHelper.sendMessage(this, payload) { success ->
                        if (isFinishing || isDestroyed) return@sendMessage
                        DongflixToast.show(
                            this,
                            if (success) "Pengguna berhasil dilaporkan" else "Gagal mengirim laporan"
                        )
                    }
                }
            )
        }

        attachUserListener()
    }

    private fun handleMainActionClick() {
        if (isOwnProfile) {
            startActivity(Intent(this, EditProfileActivity::class.java).apply {
                putExtra("name", loadedName)
                putExtra("username", loadedUsername)
                putExtra("bio", loadedBio)
                putExtra("photoURL", loadedPhotoUrl)
                putExtra("avatarFrame", loadedFrameUrl)
            })
            return
        }
        if (myUserKey.isEmpty()) {
            DongflixToast.show(this, "Silakan login terlebih dahulu untuk mengikuti akun ini")
            return
        }
        if (targetUserKey.isEmpty()) return

        val usersRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users")
        if (isFollowing) {
            usersRef.child(targetUserKey).child("followers").child(myUserKey).removeValue()
            val nextFollowers = maxOf(0L, loadedFollowersCount - 1L)
            loadedFollowersCount = nextFollowers
            usersRef.child(targetUserKey).child("followersCount").setValue(nextFollowers)
            usersRef.child(myUserKey).child("following").child(targetUserKey).removeValue()
            usersRef.child(myUserKey).child("followingCount").addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snap: DataSnapshot) {
                    val cur = parseLongVal(snap.value)
                    usersRef.child(myUserKey).child("followingCount").setValue(maxOf(0L, cur - 1L))
                }

                override fun onCancelled(error: DatabaseError) {}
            })
            isFollowing = false
            DongflixToast.show(this, "Berhenti mengikuti")
        } else {
            val fData = HashMap<String, Any>().apply {
                put("uid", myUid)
                put("email", myEmail)
                put("timestamp", System.currentTimeMillis())
            }
            usersRef.child(targetUserKey).child("followers").child(myUserKey).setValue(fData)
            val nextFollowers = loadedFollowersCount + 1L
            loadedFollowersCount = nextFollowers
            usersRef.child(targetUserKey).child("followersCount").setValue(nextFollowers)
            usersRef.child(myUserKey).child("following").child(targetUserKey).setValue(true)
            usersRef.child(myUserKey).child("followingCount").addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snap: DataSnapshot) {
                    val cur = parseLongVal(snap.value)
                    usersRef.child(myUserKey).child("followingCount").setValue(cur + 1L)
                }

                override fun onCancelled(error: DatabaseError) {}
            })
            isFollowing = true
            DongflixToast.show(this, "Berhasil mengikuti $loadedName")
        }
    }

    private fun loadFollowUserMeta(uKey: String, onLoaded: (FollowUserMeta) -> Unit) {
        FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users").child(uKey)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snap: DataSnapshot) {
                    if (isFinishing || isDestroyed || !snap.exists()) return
                    var n = strVal(snap, "name")
                    val un = strVal(snap, "username")
                    if (n.isEmpty()) n = un.ifEmpty { uKey }
                    val ph = strVal(snap, "photoURL")
                    val fr = strVal(snap, "avatarFrame")
                    onLoaded(
                        FollowUserMeta(
                            key = uKey,
                            name = n,
                            handle = if (un.isEmpty()) "Pengguna Dongflix" else "@$un",
                            photo = ph,
                            frame = fr
                        )
                    )
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun attachUserListener() {
        if (targetUserKey.isEmpty()) return
        val ref = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users").child(targetUserKey)
        targetUserRef = ref
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (isFinishing || isDestroyed || !snapshot.exists()) return

                var name = strVal(snapshot, "name")
                loadedUsername = strVal(snapshot, "username")
                if (name.isEmpty()) name = loadedUsername
                if (name.isEmpty()) name = "Pengguna"
                loadedName = name

                loadedBio = strVal(snapshot, "bio")
                loadedPhotoUrl = strVal(snapshot, "photoURL")
                loadedFrameUrl = strVal(snapshot, "avatarFrame")
                val email = strVal(snapshot, "email")
                val status = strVal(snapshot, "status")
                loadedIsAdmin = if (status.isNotEmpty()) "admin".equals(status, ignoreCase = true) else ADMIN_EMAIL.equals(email, ignoreCase = true)
                loadedExp = parseLongVal(snapshot.child("exp").value)

                var fCount = parseLongVal(snapshot.child("followersCount").value)
                if (fCount == 0L && snapshot.child("followers").exists()) {
                    fCount = snapshot.child("followers").childrenCount
                }
                var fgCount = parseLongVal(snapshot.child("followingCount").value)
                if (fgCount == 0L && snapshot.child("following").exists()) {
                    fgCount = snapshot.child("following").childrenCount
                }
                loadedFollowersCount = fCount
                loadedFollowingCount = fgCount
                isFollowing = myUserKey.isNotEmpty() && snapshot.child("followers").hasChild(myUserKey)

                followerKeys.clear()
                if (snapshot.child("followers").exists()) {
                    for (c in snapshot.child("followers").children) {
                        c.key?.trim()?.takeIf { it.isNotEmpty() }?.let { followerKeys.add(it) }
                    }
                }
                followingKeys.clear()
                if (snapshot.child("following").exists()) {
                    for (c in snapshot.child("following").children) {
                        c.key?.trim()?.takeIf { it.isNotEmpty() }?.let { followingKeys.add(it) }
                    }
                }

                favoritesList.clear()
                if (snapshot.child("favorites").exists()) {
                    for (c in snapshot.child("favorites").children) {
                        val t = strVal(c, "title")
                        var p = strVal(c, "poster")
                        if (p.isEmpty()) p = strVal(c, "cover")
                        var s = strVal(c, "slug")
                        if (s.isEmpty()) s = strVal(c, "mainPath")
                        if (s.isEmpty() && c.key != null) s = c.key!!
                        favoritesList.add(FavItem(t, p, s))
                    }
                }

                historyList.clear()
                if (snapshot.child("history").exists()) {
                    val temp = ArrayList<HistoryItem>()
                    for (c in snapshot.child("history").children) {
                        val t = strVal(c, "title")
                        var p = strVal(c, "poster")
                        if (p.isEmpty()) p = strVal(c, "cover")
                        val ep = strVal(c, "episode").ifEmpty { "Ep 1" }
                        var s = strVal(c, "slug")
                        if (s.isEmpty()) s = strVal(c, "mainPath")
                        if (s.isEmpty() && c.key != null) s = c.key!!
                        var ts = parseLongVal(c.child("timestamp").value)
                        if (ts == 0L) ts = parseLongVal(c.child("updatedAt").value)
                        temp.add(HistoryItem(t, p, ep, s, ts))
                    }
                    temp.sortByDescending { it.ts }
                    historyList.addAll(temp)
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        targetUserListener = listener
        ref.addValueEventListener(listener)
    }

    private fun strVal(s: DataSnapshot, key: String): String {
        val o = s.child(key).value
        return o?.toString()?.trim() ?: ""
    }

    private fun parseLongVal(o: Any?): Long {
        if (o is Number) return o.toLong()
        return o?.toString()?.trim()?.toLongOrNull() ?: 0L
    }

    private fun loadOutfitTypeface(): Typeface {
        val candidates = arrayOf(
            "fonts/outfit_regular.ttf",
            "fonts/outfit_medium.ttf",
            "fonts/outfit.ttf",
            "fonts/Outfit-Regular.ttf",
            "fonts/productsans_reg.ttf"
        )
        for (path in candidates) {
            try {
                return Typeface.createFromAsset(assets, path)
            } catch (_: Exception) {
            }
        }
        return Typeface.DEFAULT
    }

    override fun onDestroy() {
        val ref = targetUserRef
        val listener = targetUserListener
        if (ref != null && listener != null) {
            ref.removeEventListener(listener)
        }
        super.onDestroy()
    }
}

private fun formatProfileTimeAgo(ts: Long): String {
    if (ts <= 0L) return "Baru saja"
    val sec = maxOf(0L, (System.currentTimeMillis() - ts) / 1000L)
    if (sec < 60L) return "Baru saja"
    val min = sec / 60L
    if (min < 60L) return "${min}m lalu"
    val hrs = min / 60L
    if (hrs < 24L) return "${hrs}j lalu"
    val days = hrs / 24L
    if (days < 30L) return "${days}h lalu"
    return SimpleDateFormat("dd MMM", Locale("id", "ID")).format(Date(ts))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileScreen(
    isOwnProfile: Boolean,
    isFollowing: Boolean,
    name: String,
    username: String,
    bio: String,
    photoUrl: String,
    frameUrl: String,
    exp: Long,
    isAdmin: Boolean,
    followersCount: Long,
    followingCount: Long,
    favorites: List<ProfileActivity.FavItem>,
    history: List<ProfileActivity.HistoryItem>,
    followerKeys: List<String>,
    followingKeys: List<String>,
    fontFamily: FontFamily,
    onBackClick: () -> Unit,
    onMainActionClick: () -> Unit,
    onBlockedFollowListClick: () -> Unit,
    onLoadFollowMeta: (String, (ProfileActivity.FollowUserMeta) -> Unit) -> Unit,
    onOpenUserProfile: (ProfileActivity.FollowUserMeta) -> Unit,
    onOpenWatch: (String) -> Unit,
    onCopyProfileLink: () -> Unit,
    onShareProfile: () -> Unit,
    onReportProfile: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var followSheetMode by remember { mutableStateOf<Boolean?>(null) } // true=followers, false=following

    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val collapseStart = with(density) { 45.dp.toPx() }
    val collapseEnd = with(density) { 125.dp.toPx() }
    val collapseT = ((scrollState.value - collapseStart) / (collapseEnd - collapseStart)).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0C10))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .navigationBarsPadding()
        ) {
            // Top blue ambient glow section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF162B50), Color(0xFF0F1A30), Color(0xFF0B0C10))
                        )
                    )
                    .statusBarsPadding()
                    .padding(start = 20.dp, top = 68.dp, end = 20.dp, bottom = 22.dp)
            ) {
                Box(modifier = Modifier.alpha(1f - 0.65f * collapseT)) {
                    AndroidView(
                        factory = { ctx -> AvatarDecorationView(ctx, 86, false) },
                        update = { view -> view.bind(photoUrl, name, frameUrl) }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = name,
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AndroidView(
                        factory = { ctx -> UserBadgeView(ctx) },
                        update = { view -> view.bindUserBadges(exp, isAdmin) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = bio.ifEmpty { "No bio yet" },
                    color = Color(0xFF8E95A5),
                    fontSize = 14.5.sp,
                    fontFamily = fontFamily,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .clickable {
                                if (isOwnProfile) followSheetMode = true else onBlockedFollowListClick()
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = followersCount.toString(),
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        )
                        Text(
                            text = " Followers",
                            color = Color(0xFF8E95A5),
                            fontSize = 14.5.sp,
                            fontFamily = fontFamily
                        )
                    }
                    Spacer(modifier = Modifier.width(32.dp))
                    Row(
                        modifier = Modifier
                            .clickable {
                                if (isOwnProfile) followSheetMode = false else onBlockedFollowListClick()
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = followingCount.toString(),
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        )
                        Text(
                            text = " Following",
                            color = Color(0xFF8E95A5),
                            fontSize = 14.5.sp,
                            fontFamily = fontFamily
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                val isSecondary = isOwnProfile || isFollowing
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(CircleShape)
                        .background(if (isSecondary) Color(0xFF181B22) else Color.White)
                        .then(
                            if (isSecondary) Modifier.border(1.dp, Color(0x26FFFFFF), CircleShape) else Modifier
                        )
                        .clickable(onClick = onMainActionClick),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when {
                            isOwnProfile -> "Edit Profil"
                            isFollowing -> "Following"
                            else -> "+ Follow"
                        },
                        color = if (isSecondary) Color.White else Color.Black,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    )
                }
            }

            // Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                listOf(Icons.Rounded.Menu, Icons.Rounded.Refresh).forEachIndexed { idx, icon ->
                    val selected = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { activeTab = idx }
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color.White else Color(0xFF64748B),
                            modifier = Modifier
                                .size(22.dp)
                                .align(Alignment.Center)
                        )
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 36.dp)
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = Color(0x14FFFFFF))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                if (activeTab == 0) {
                    if (favorites.isEmpty()) {
                        Text(
                            text = "Belum ada item dalam koleksi.",
                            color = Color(0xFF8E95A5),
                            fontSize = 13.sp,
                            fontFamily = fontFamily,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp)
                        )
                    } else {
                        favorites.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { fav ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color(0xFF12151E))
                                            .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(16.dp))
                                            .clickable { onOpenWatch(fav.slug) }
                                    ) {
                                        if (fav.poster.isNotEmpty()) {
                                            AsyncImage(
                                                model = fav.poster,
                                                contentDescription = fav.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                                repeat(3 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    if (!isOwnProfile) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 42.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF12151E))
                                    .border(1.dp, Color(0x1AFFFFFF), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_lock),
                                    contentDescription = null,
                                    tint = Color(0xFF8E95A5),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Hanya pengguna pemilik yang dapat mengakses riwayat tontonan ini.",
                                color = Color(0xFF8E95A5),
                                fontSize = 13.5.sp,
                                fontFamily = fontFamily,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else if (history.isEmpty()) {
                        Text(
                            text = "Belum ada riwayat tontonan.",
                            color = Color(0xFF8E95A5),
                            fontSize = 13.sp,
                            fontFamily = fontFamily,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp)
                        )
                    } else {
                        history.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF12151E))
                                    .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(14.dp))
                                    .clickable { onOpenWatch(item.slug) }
                                    .padding(start = 10.dp, top = 10.dp, end = 12.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(100.dp)
                                        .height(56.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF090D16))
                                ) {
                                    if (item.poster.isNotEmpty()) {
                                        AsyncImage(
                                            model = item.poster,
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xE60284C7))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = item.episode,
                                            color = Color.White,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = fontFamily
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = fontFamily,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "Terakhir ditonton - ${formatProfileTimeAgo(item.ts)}",
                                        color = Color(0xFF8E95A5),
                                        fontSize = 11.sp,
                                        fontFamily = fontFamily
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Collapsible transparent-to-dark top bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(if (collapseT <= 0.01f) Color.Transparent else Color(0xFF10131A).copy(alpha = 0.93f * collapseT))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0x9912141A))
                        .border(1.dp, Color(0x2EFFFFFF), CircleShape)
                        .clickable(onClick = onBackClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_back_arrow),
                        contentDescription = "Kembali",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .alpha(if (collapseT > 0.05f) collapseT else 0f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (collapseT > 0.05f) {
                        AndroidView(
                            factory = { ctx -> AvatarDecorationView(ctx, 28, false) },
                            update = { view -> view.bind(photoUrl, name, frameUrl) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = name,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0x9912141A))
                        .border(1.dp, Color(0x2EFFFFFF), CircleShape)
                        .clickable { showOptionsSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Opsi",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (collapseT > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .alpha(collapseT)
                        .background(Color(0x1EFFFFFF))
                )
            }
        }
    }

    if (showOptionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOptionsSheet = false },
            containerColor = Color(0xFF111318),
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .align(Alignment.CenterHorizontally)
                        .clip(CircleShape)
                        .background(Color(0xFF2A3040))
                )
                Spacer(modifier = Modifier.height(16.dp))

                ProfileOptionRow("Salin Link Profil", Icons.Rounded.Share, Color(0xFF38BDF8), fontFamily) {
                    showOptionsSheet = false
                    onCopyProfileLink()
                }
                ProfileOptionRow("Bagikan Profil", Icons.Rounded.Share, Color(0xFFA78BFA), fontFamily) {
                    showOptionsSheet = false
                    onShareProfile()
                }
                if (!isOwnProfile) {
                    ProfileOptionRow("Laporkan Pengguna", Icons.Rounded.Warning, Color(0xFFF87171), fontFamily) {
                        showOptionsSheet = false
                        onReportProfile()
                    }
                }
            }
        }
    }

    followSheetMode?.let { isFollowers ->
        val keys = if (isFollowers) followerKeys else followingKeys
        ModalBottomSheet(
            onDismissRequest = { followSheetMode = null },
            containerColor = Color(0xFF111318),
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .align(Alignment.CenterHorizontally)
                        .clip(CircleShape)
                        .background(Color(0xFF2A3040))
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = if (isFollowers) "Daftar Followers" else "Daftar Following",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                )
                Spacer(modifier = Modifier.height(14.dp))

                if (keys.isEmpty()) {
                    Text(
                        text = if (isFollowers) "Belum ada followers." else "Belum mengikuti siapa pun.",
                        color = Color(0xFF8E95A5),
                        fontSize = 13.5.sp,
                        fontFamily = fontFamily,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        keys.forEach { uKey ->
                            var meta by remember(uKey) {
                                mutableStateOf(
                                    ProfileActivity.FollowUserMeta(uKey, uKey, "Memuat...", "", "")
                                )
                            }
                            LaunchedEffect(uKey) {
                                onLoadFollowMeta(uKey) { loaded -> meta = loaded }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF181B22))
                                    .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(14.dp))
                                    .clickable {
                                        followSheetMode = null
                                        onOpenUserProfile(meta)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AndroidView(
                                    factory = { ctx -> AvatarDecorationView(ctx, 34, false) },
                                    update = { view -> view.bind(meta.photo, meta.name, meta.frame) }
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = meta.name,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = fontFamily,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = meta.handle,
                                        color = Color(0xFF8E95A5),
                                        fontSize = 11.5.sp,
                                        fontFamily = fontFamily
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

@Composable
private fun ProfileOptionRow(
    label: String,
    icon: ImageVector,
    tint: Color,
    fontFamily: FontFamily,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF181B22))
            .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = fontFamily
        )
    }
}
