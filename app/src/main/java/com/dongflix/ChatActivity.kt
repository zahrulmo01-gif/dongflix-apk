package com.dongflix

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.collections.HashMap

class ChatActivity : ComponentActivity() {

    companion object {
        private const val FIREBASE_DB_URL =
            "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app"
        private const val ADMIN_EMAIL = "zahrulms01@gmail.com"
        private const val PINNED_WARNING_MESSAGE =
            "hati hati penipuan, jangan bagikan info pribadi disini, kami tidak bertanggung jawab jika data pribadi anda disalah gunakan."
        private const val MAX_VISIBLE_MESSAGES = 25
        private const val FAST_TIMEOUT_MS = 2500L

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

    private data class ChatMsg(
        val id: String,
        val uid: String,
        val email: String,
        val author: String,
        val username: String,
        val photoURL: String,
        val avatarFrame: String,
        val exp: Long,
        val text: String,
        val stickerUrl: String,
        val timestamp: Long,
        val isAdmin: Boolean,
        val edited: Boolean,
        val replyId: String = "",
        val replyAuthor: String = "",
        val replySnippet: String = "",
        val replyUserKey: String = ""
    )

    private var currentUser: FirebaseUser? = null
    private lateinit var liveChatRef: DatabaseReference
    private lateinit var usersRef: DatabaseReference
    private var chatListener: ValueEventListener? = null
    private var usersListener: ValueEventListener? = null
    private val uiHandler = Handler(Looper.getMainLooper())
    private var loadTimeoutRunnable: Runnable? = null

    private val liveUsersMap = mutableStateMapOf<String, HashMap<String, Any?>>()
    private val allUsersList = mutableStateListOf<HashMap<String, Any?>>()
    private val stickerUrls = mutableStateListOf<String>()
    private val rawMessages = mutableStateListOf<HashMap<String, Any?>>()
    private var isChatLoadingState by mutableStateOf(true)

    private var wasMiniPlayerActiveBeforeChat = false
    private var wasPlayingBeforeChat = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DongflixThemeHelper.enableEdgeToEdgeTransparentBars(this)

        currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        pauseAndHideMiniPlayerForChat()

        val db = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
        liveChatRef = db.getReference("live_chat")
        usersRef = db.getReference("users")

        armFastLoadTimeout()
        startListeningUsersRealtime()
        loadStickersFromFirebase()
        startListeningMessages()

        setContent {
            DongflixComposeTheme {
                ChatScreen()
            }
        }
    }

    private fun pauseAndHideMiniPlayerForChat() {
        val mgr = DongflixPlayerManager.getInstance()
        wasMiniPlayerActiveBeforeChat = mgr.isMiniPlayerActive
        mgr.removeMiniPlayerFromActivity(this)
        mgr.isMiniPlayerActive = false
        mgr.sharedMediaPlayer?.let { player ->
            try {
                wasPlayingBeforeChat = player.isPlaying
                if (wasPlayingBeforeChat) player.pause()
            } catch (_: Exception) {}
        }
        mgr.updatePlaybackNotification(this)
    }

    private fun restoreMiniPlayerAfterChat() {
        val mgr = DongflixPlayerManager.getInstance()
        if (wasMiniPlayerActiveBeforeChat && mgr.sharedMediaPlayer != null) {
            mgr.isMiniPlayerActive = true
            mgr.attachMiniPlayerToActivity(this)
            if (wasPlayingBeforeChat) {
                try {
                    if (mgr.sharedMediaPlayer?.isPlaying == false) {
                        mgr.sharedMediaPlayer?.start()
                    }
                } catch (_: Exception) {}
            }
            mgr.updatePlaybackNotification(this)
        }
    }

    private fun armFastLoadTimeout() {
        clearFastLoadTimeout()
        loadTimeoutRunnable = Runnable {
            if (!isFinishing && !isDestroyed) {
                isChatLoadingState = false
            }
        }
        uiHandler.postDelayed(loadTimeoutRunnable!!, FAST_TIMEOUT_MS)
    }

    private fun clearFastLoadTimeout() {
        loadTimeoutRunnable?.let { uiHandler.removeCallbacks(it) }
        loadTimeoutRunnable = null
    }

    private fun normalizeAvatarSource(raw: String?): String {
        val trimmed = raw?.trim() ?: return ""
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("https://") || trimmed.startsWith("http://") || trimmed.startsWith("data:image")) {
            return trimmed
        }
        if (trimmed.length > 64 && trimmed.matches(Regex("^[A-Za-z0-9+/=\\r\\n]+$"))) {
            return "data:image/jpeg;base64," + trimmed.replace(Regex("\\s+"), "")
        }
        return ""
    }

    private fun resolveUserKeyFromEmail(email: String?): String {
        val e = email?.trim() ?: return ""
        if (e.isEmpty()) return ""
        return e.lowercase(Locale.US).replace(".", ",")
    }

    private fun resolveNotifUserKey(uid: String?, email: String?): String {
        val ek = resolveUserKeyFromEmail(email)
        if (ek.isNotEmpty()) return ek
        return uid?.trim() ?: ""
    }

    private fun findUserProfile(uid: String?, email: String?): HashMap<String, Any?>? {
        val ek = resolveUserKeyFromEmail(email)
        if (ek.isNotEmpty() && liveUsersMap.containsKey(ek)) return liveUsersMap[ek]
        val u = uid?.trim() ?: ""
        if (u.isNotEmpty() && liveUsersMap.containsKey(u)) return liveUsersMap[u]
        return null
    }

    private fun parseLongVal(o: Any?): Long {
        if (o == null) return 0L
        if (o is Number) return o.toLong()
        return try {
            o.toString().trim().toLong()
        } catch (_: Exception) {
            0L
        }
    }

    private fun isUserAdmin(prof: Map<String, Any?>?, email: String?): Boolean {
        val st = prof?.get("status")?.toString()?.trim() ?: ""
        if (st.isNotEmpty()) return "admin".equals(st, ignoreCase = true)
        return !email.isNullOrBlank() && ADMIN_EMAIL.equals(email.trim(), ignoreCase = true)
    }

    private fun startListeningUsersRealtime() {
        usersListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (isFinishing || isDestroyed) return
                liveUsersMap.clear()
                allUsersList.clear()
                if (snapshot.exists()) {
                    for (child in snapshot.children) {
                        val nodeKey = child.key ?: continue
                        val rawMap = child.value as? Map<*, *> ?: continue
                        val uMap = HashMap<String, Any?>()
                        for ((k, v) in rawMap) {
                            if (k != null) uMap[k.toString()] = v
                        }
                        uMap["photoURL"] = normalizeAvatarSource(uMap["photoURL"]?.toString())
                        uMap["avatarFrame"] = uMap["avatarFrame"]?.toString()?.trim() ?: ""
                        uMap["_userId"] = nodeKey

                        liveUsersMap[nodeKey] = uMap
                        val email = uMap["email"]?.toString()?.trim()?.lowercase(Locale.US) ?: ""
                        if (email.isNotEmpty()) liveUsersMap[resolveUserKeyFromEmail(email)] = uMap
                        val uid = uMap["uid"]?.toString()?.trim() ?: ""
                        if (uid.isNotEmpty()) liveUsersMap[uid] = uMap
                        allUsersList.add(uMap)
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        usersRef.addValueEventListener(usersListener!!)
    }

    private fun loadStickersFromFirebase() {
        stickerUrls.clear()
        stickerUrls.addAll(DEFAULT_STICKERS)
        FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("stickers")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (!snapshot.exists()) return
                    val fetched = mutableListOf<String>()
                    for (child in snapshot.children) {
                        val valObj = child.value
                        if (valObj is String && valObj.trim().isNotEmpty()) {
                            fetched.add(valObj.trim())
                        } else if (valObj is Map<*, *>) {
                            val u = valObj["url"] ?: valObj["link"] ?: valObj["image"]
                            if (u != null && u.toString().trim().isNotEmpty()) {
                                fetched.add(u.toString().trim())
                            }
                        }
                    }
                    if (fetched.isNotEmpty()) {
                        stickerUrls.clear()
                        stickerUrls.addAll(fetched)
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun startListeningMessages() {
        chatListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (isFinishing || isDestroyed) return
                clearFastLoadTimeout()
                isChatLoadingState = false
                val msgList = mutableListOf<HashMap<String, Any?>>()
                if (snapshot.exists()) {
                    for (child in snapshot.children) {
                        val raw = child.value as? Map<*, *> ?: continue
                        val m = HashMap<String, Any?>()
                        for ((k, v) in raw) {
                            if (k != null) m[k.toString()] = v
                        }
                        m["_id"] = child.key
                        msgList.add(m)
                    }
                }
                msgList.sortBy { parseLongVal(it["timestamp"]) }
                val trimmed = if (msgList.size > MAX_VISIBLE_MESSAGES) {
                    msgList.subList(msgList.size - MAX_VISIBLE_MESSAGES, msgList.size)
                } else msgList
                rawMessages.clear()
                rawMessages.addAll(trimmed)
            }

            override fun onCancelled(error: DatabaseError) {
                clearFastLoadTimeout()
                isChatLoadingState = false
            }
        }
        liveChatRef.limitToLast(MAX_VISIBLE_MESSAGES).addValueEventListener(chatListener!!)
    }

    private fun showCurrentUserProfileInfo() {
        val user = currentUser ?: return
        val email = user.email?.trim()?.lowercase(Locale.US) ?: "-"
        val prof = findUserProfile(user.uid, email)
        val name = prof?.get("name")?.toString()?.trim()?.ifEmpty { null }
            ?: if (email.contains("@")) email.split("@")[0] else "Member"
        val uname = prof?.get("username")?.toString()?.trim()?.replaceFirst("^@", "")?.ifEmpty { null }
            ?.let { "@$it" } ?: "-"
        val exp = parseLongVal(prof?.get("exp"))
        val isAdm = isUserAdmin(prof, email)
        val level = UserBadgeView.computeLevelFromExp(exp)

        AlertDialog.Builder(this)
            .setTitle(name)
            .setMessage(
                "Username: $uname\nEmail: $email\nLevel: " +
                    if (isAdm) "Lv999+ (Admin)" else "Lv$level ($exp XP)"
            )
            .setPositiveButton("Tutup", null)
            .show()
    }

    private fun formatClock(ts: Long): String =
        SimpleDateFormat("HH.mm", Locale.getDefault()).format(Date(ts))

    private fun getDateKey(ts: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ts))

    private fun getDateDividerLabel(ts: Long): String {
        val msgCal = Calendar.getInstance().apply { timeInMillis = ts }
        val nowCal = Calendar.getInstance()
        if (msgCal[Calendar.YEAR] == nowCal[Calendar.YEAR] &&
            msgCal[Calendar.DAY_OF_YEAR] == nowCal[Calendar.DAY_OF_YEAR]
        ) return "HARI INI"

        val yestCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        if (msgCal[Calendar.YEAR] == yestCal[Calendar.YEAR] &&
            msgCal[Calendar.DAY_OF_YEAR] == yestCal[Calendar.DAY_OF_YEAR]
        ) return "KEMARIN"

        return SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))
            .format(Date(ts)).uppercase(Locale.US)
    }

    @OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
    @Composable
    private fun ChatScreen() {
        val ctx = LocalContext.current
        val scope = rememberCoroutineScope()
        val listState = rememberLazyListState()

        var inputText by remember { mutableStateOf("") }
        var selectedStickerUrl by remember { mutableStateOf("") }
        var showStickerPanel by remember { mutableStateOf(false) }

        var editingMessageId by remember { mutableStateOf("") }
        var editPreviewText by remember { mutableStateOf("") }

        var replyToId by remember { mutableStateOf("") }
        var replyToUserKey by remember { mutableStateOf("") }
        var replyToAuthor by remember { mutableStateOf("") }
        var replyToSnippet by remember { mutableStateOf("") }

        var showPinned by remember { mutableStateOf(true) }
        var pinExpanded by remember { mutableStateOf(false) }

        var actionSheetMsg by remember { mutableStateOf<ChatMsg?>(null) }

        val myEmail = currentUser?.email?.lowercase(Locale.US) ?: ""
        val myUidStr = currentUser?.uid ?: ""
        val myProf = findUserProfile(myUidStr, myEmail)
        val isCurrentUserAdmin = isUserAdmin(myProf, myEmail)

        val myHeaderPhoto = remember(myProf, liveUsersMap.size) {
            val p = normalizeAvatarSource(myProf?.get("photoURL")?.toString())
            if (p.isNotEmpty()) p else normalizeAvatarSource(currentUser?.photoUrl?.toString())
        }

        val resolvedMessages = remember(rawMessages.size, rawMessages.toList(), liveUsersMap.size) {
            rawMessages.map { item ->
                val msgId = item["_id"]?.toString() ?: ""
                val ts = parseLongVal(item["timestamp"]).let { if (it <= 0L) System.currentTimeMillis() else it }
                val email = item["email"]?.toString() ?: ""
                val uid = item["uid"]?.toString() ?: ""
                val liveProf = findUserProfile(uid, email)

                val authorName = liveProf?.get("name")?.toString()?.trim()?.ifEmpty { null }
                    ?: item["author"]?.toString()?.trim()?.ifEmpty { null }
                    ?: if (email.contains("@")) email.split("@")[0] else "User"

                var photoUrl = normalizeAvatarSource(liveProf?.get("photoURL")?.toString())
                if (photoUrl.isEmpty()) photoUrl = normalizeAvatarSource(item["photoURL"]?.toString())

                var frameUrl = liveProf?.get("avatarFrame")?.toString()?.trim() ?: ""
                if (frameUrl.isEmpty()) frameUrl = item["avatarFrame"]?.toString()?.trim() ?: ""

                val exp = if (liveProf?.get("exp") != null) parseLongVal(liveProf["exp"]) else parseLongVal(item["exp"])
                val isAdm = isUserAdmin(liveProf, email) || (item["isAdmin"] == true)
                val replyMap = item["replyTo"] as? Map<*, *>

                ChatMsg(
                    id = msgId,
                    uid = uid,
                    email = email,
                    author = authorName,
                    username = liveProf?.get("username")?.toString() ?: item["username"]?.toString() ?: "",
                    photoURL = photoUrl,
                    avatarFrame = frameUrl,
                    exp = exp,
                    text = item["text"]?.toString() ?: "",
                    stickerUrl = item["stickerUrl"]?.toString() ?: "",
                    timestamp = ts,
                    isAdmin = isAdm,
                    edited = (item["edited"] == true),
                    replyId = replyMap?.get("id")?.toString() ?: "",
                    replyAuthor = replyMap?.get("author")?.toString() ?: "",
                    replySnippet = replyMap?.get("snippet")?.toString() ?: "",
                    replyUserKey = replyMap?.get("userKey")?.toString() ?: ""
                )
            }
        }

        LaunchedEffect(resolvedMessages.size) {
            if (resolvedMessages.isNotEmpty()) {
                listState.animateScrollToItem(resolvedMessages.size - 1)
            }
        }

        val mentionMatches = remember(inputText, allUsersList.size) {
            val atIdx = inputText.lastIndexOf('@')
            if (atIdx == -1 || (atIdx > 0 && !inputText[atIdx - 1].isWhitespace())) {
                emptyList()
            } else {
                val q = inputText.substring(atIdx + 1).lowercase(Locale.US)
                allUsersList.filter { u ->
                    val uname = u["username"]?.toString()?.lowercase(Locale.US) ?: ""
                    val dname = u["name"]?.toString()?.lowercase(Locale.US) ?: ""
                    uname.contains(q) || dname.contains(q)
                }.take(6)
            }
        }

        val imageLoader = remember {
            coil.ImageLoader.Builder(ctx)
                .components {
                    if (android.os.Build.VERSION.SDK_INT >= 28) {
                        add(ImageDecoderDecoder.Factory())
                    } else {
                        add(GifDecoder.Factory())
                    }
                }
                .build()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF050608))
        ) {
            // Messages List
            if (isChatLoadingState && resolvedMessages.isEmpty()) {
                ChatLoadingSkeleton(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = if (showPinned) 168.dp else 110.dp, bottom = 100.dp, start = 14.dp, end = 14.dp)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = if (showPinned) 176.dp else 114.dp,
                        bottom = 112.dp,
                        start = 14.dp,
                        end = 14.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(resolvedMessages, key = { idx, item -> item.id.ifEmpty { "msg_$idx" } }) { idx, msg ->
                        val dateKey = getDateKey(msg.timestamp)
                        val prevDateKey = if (idx > 0) getDateKey(resolvedMessages[idx - 1].timestamp) else ""
                        if (dateKey != prevDateKey) {
                            DateDividerPill(getDateDividerLabel(msg.timestamp))
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        val isMine = (myEmail.isNotEmpty() && myEmail.equals(msg.email, ignoreCase = true)) ||
                            (myUidStr.isNotEmpty() && myUidStr == msg.uid)
                        val senderNotifKey = resolveNotifUserKey(msg.uid, msg.email)

                        ChatBubbleRow(
                            msg = msg,
                            isMine = isMine,
                            imageLoader = imageLoader,
                            onProfileClick = {
                                val tag = if (msg.isAdmin) "Admin" else "Member"
                                ProfileActivity.open(this@ChatActivity, senderNotifKey, msg.author, msg.photoURL, tag)
                            },
                            onReplyClick = { targetId ->
                                val targetIdx = resolvedMessages.indexOfFirst { it.id == targetId }
                                if (targetIdx >= 0) {
                                    scope.launch { listState.animateScrollToItem(targetIdx) }
                                }
                            },
                            onLongPress = {
                                actionSheetMsg = msg
                            }
                        )
                    }
                }
            }

            // Top Glass Header + Pinned Banner
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 8.dp, start = 14.dp, end = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(0xAA141824))
                            .border(1.dp, Color(0x33FFFFFF), CircleShape)
                            .clickable { finish() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = androidx.compose.ui.res.painterResource(R.drawable.ic_back_arrow),
                            contentDescription = "Kembali",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(23.dp))
                            .background(Color(0xAA141824))
                            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(23.dp)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Live Chat",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "online",
                            color = Color(0xFF22C55E),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(0xAA141824))
                            .border(1.dp, Color(0x33FFFFFF), CircleShape)
                            .clickable { showCurrentUserProfileInfo() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (myHeaderPhoto.isNotEmpty()) {
                            AsyncImage(
                                model = myHeaderPhoto,
                                contentDescription = "Profil",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Person,
                                contentDescription = "Profil",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                if (showPinned) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xB8161B28))
                            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(18.dp))
                            .clickable { pinExpanded = !pinExpanded }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pesan Tersemat",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = PINNED_WARNING_MESSAGE,
                                color = Color(0xFFE2E8F0),
                                fontSize = 11.5.sp,
                                maxLines = if (pinExpanded) 6 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Tutup",
                            tint = Color.White,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { showPinned = false }
                                .padding(2.dp)
                        )
                    }
                }
            }

            // Bottom Input Bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                if (editingMessageId.isNotEmpty()) {
                    BannerStrip(
                        title = "Edit pesan",
                        subtitle = editPreviewText,
                        onCancel = {
                            editingMessageId = ""
                            editPreviewText = ""
                            inputText = ""
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                if (replyToId.isNotEmpty()) {
                    BannerStrip(
                        title = replyToAuthor,
                        subtitle = replyToSnippet,
                        onCancel = {
                            replyToId = ""
                            replyToUserKey = ""
                            replyToAuthor = ""
                            replyToSnippet = ""
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                if (selectedStickerUrl.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(ctx).data(selectedStickerUrl).build(),
                            imageLoader = imageLoader,
                            contentDescription = "Stiker",
                            modifier = Modifier.size(58.dp),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Hapus stiker",
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { selectedStickerUrl = "" }
                        )
                    }
                }

                if (mentionMatches.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xF212151E))
                            .padding(6.dp)
                    ) {
                        mentionMatches.forEach { u ->
                            val name = u["name"]?.toString() ?: "User"
                            val handle = u["username"]?.toString()?.trim()?.ifEmpty { null } ?: name
                            Text(
                                text = "$name (@$handle)",
                                color = Color(0xFF38BDF8),
                                fontSize = 12.5.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val lastAt = inputText.lastIndexOf('@')
                                        val prefix = if (lastAt >= 0) inputText.substring(0, lastAt) else inputText
                                        inputText = "$prefix@$handle "
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                // Glass input capsule
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xB8141824))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(24.dp))
                        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (inputText.isEmpty()) {
                            Text(
                                text = "Kirim pesan...",
                                color = Color(0xFF94A3B8),
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            maxLines = 3,
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                            cursorBrush = SolidColor(Color(0xFF38BDF8)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0x26FFFFFF))
                            .clickable { showStickerPanel = !showStickerPanel },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = androidx.compose.ui.res.painterResource(R.drawable.ic_sticker),
                            contentDescription = "Stiker",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF38BDF8))
                            .clickable {
                                val text = inputText.trim()
                                if (editingMessageId.isNotEmpty()) {
                                    if (text.isEmpty()) {
                                        DongflixToast.show(ctx, "Pesan tidak boleh kosong")
                                        return@clickable
                                    }
                                    val targetId = editingMessageId
                                    val updates = hashMapOf<String, Any>(
                                        "text" to text,
                                        "edited" to true
                                    )
                                    liveChatRef.child(targetId).updateChildren(updates)
                                        .addOnCompleteListener { t ->
                                            if (t.isSuccessful) {
                                                inputText = ""
                                                editingMessageId = ""
                                                editPreviewText = ""
                                            } else {
                                                DongflixToast.show(ctx, "Gagal menyimpan perubahan pesan")
                                            }
                                        }
                                    return@clickable
                                }

                                if (text.isEmpty() && selectedStickerUrl.isEmpty()) return@clickable

                                val user = currentUser ?: return@clickable
                                val email = user.email?.trim()?.lowercase(Locale.US) ?: ""
                                val prof = findUserProfile(user.uid, email)
                                val author = prof?.get("name")?.toString()?.trim()?.ifEmpty { null }
                                    ?: if (email.contains("@")) email.split("@")[0] else "User"
                                val username = prof?.get("username")?.toString()
                                    ?: if (email.contains("@")) email.split("@")[0] else ""
                                val photo = normalizeAvatarSource(prof?.get("photoURL")?.toString())
                                val frame = prof?.get("avatarFrame")?.toString()?.trim() ?: ""
                                val exp = parseLongVal(prof?.get("exp"))
                                val isAdm = isUserAdmin(prof, email)
                                val nowTs = System.currentTimeMillis()
                                val sentText = text
                                val sentSticker = selectedStickerUrl

                                val payload = HashMap<String, Any>()
                                payload["uid"] = user.uid
                                payload["email"] = email
                                payload["author"] = author
                                payload["username"] = username
                                payload["photoURL"] = photo
                                payload["avatarFrame"] = frame
                                payload["exp"] = exp
                                payload["text"] = sentText
                                payload["stickerUrl"] = sentSticker
                                payload["timestamp"] = nowTs
                                payload["isAdmin"] = isAdm

                                if (replyToId.isNotEmpty()) {
                                    payload["replyTo"] = hashMapOf(
                                        "id" to replyToId,
                                        "userKey" to replyToUserKey,
                                        "author" to replyToAuthor,
                                        "snippet" to replyToSnippet
                                    )
                                }

                                val rIdSnap = replyToId
                                val rKeySnap = replyToUserKey
                                liveChatRef.child(nowTs.toString()).setValue(payload)
                                    .addOnCompleteListener { task ->
                                        if (task.isSuccessful) {
                                            dispatchChatNotifications(
                                                sentText, sentSticker, author, username, email,
                                                exp, isAdm, nowTs, rIdSnap, rKeySnap
                                            )
                                            addExpToCurrentUser(500L + Random().nextInt(100))
                                            inputText = ""
                                            selectedStickerUrl = ""
                                            replyToId = ""
                                            replyToUserKey = ""
                                            replyToAuthor = ""
                                            replyToSnippet = ""
                                        } else {
                                            DongflixToast.show(ctx, "Gagal mengirim pesan")
                                        }
                                    }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Send,
                            contentDescription = "Kirim",
                            tint = Color(0xFF07101C),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = showStickerPanel) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xF212151E))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Pilih Stiker & GIF",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            stickerUrls.forEach { stUrl ->
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF141A29))
                                        .clickable {
                                            selectedStickerUrl = stUrl
                                            showStickerPanel = false
                                        }
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(ctx).data(stUrl).build(),
                                        imageLoader = imageLoader,
                                        contentDescription = "Stiker",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Long-press action bottom sheet
        val targetMsg = actionSheetMsg
        if (targetMsg != null) {
            val isMine = (myEmail.isNotEmpty() && myEmail.equals(targetMsg.email, ignoreCase = true)) ||
                (myUidStr.isNotEmpty() && myUidStr == targetMsg.uid)
            val isGifOnly = targetMsg.text.trim().isEmpty() && targetMsg.stickerUrl.trim().isNotEmpty()
            val senderNotifKey = resolveNotifUserKey(targetMsg.uid, targetMsg.email)

            ModalBottomSheet(
                onDismissRequest = { actionSheetMsg = null },
                containerColor = Color(0xFF0D0F14),
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(vertical = 10.dp)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF3F4451))
                    )
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .navigationBarsPadding()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF161922))
                    ) {
                        SheetActionRow("Balas", Icons.Rounded.ArrowBack, Color(0xFF38BDF8), Color(0xFF111318)) {
                            actionSheetMsg = null
                            editingMessageId = ""
                            editPreviewText = ""
                            replyToId = targetMsg.id
                            replyToUserKey = senderNotifKey
                            replyToAuthor = targetMsg.author
                            replyToSnippet = targetMsg.text.ifEmpty {
                                if (targetMsg.stickerUrl.isNotEmpty()) "[Stiker/GIF]" else "Pesan"
                            }
                        }

                        if (isMine && targetMsg.text.isNotEmpty()) {
                            HorizontalDivider(color = Color(0xFF232836), modifier = Modifier.padding(horizontal = 16.dp))
                            SheetActionRow("Edit pesan", Icons.Rounded.Edit, Color(0xFF38BDF8), Color(0xFF111318)) {
                                actionSheetMsg = null
                                replyToId = ""
                                replyToUserKey = ""
                                replyToAuthor = ""
                                replyToSnippet = ""
                                editingMessageId = targetMsg.id
                                editPreviewText = targetMsg.text
                                inputText = targetMsg.text
                            }
                        }

                        if (!isGifOnly) {
                            HorizontalDivider(color = Color(0xFF232836), modifier = Modifier.padding(horizontal = 16.dp))
                            SheetActionRow("Salin pesan", Icons.Rounded.Add, Color(0xFF38BDF8), Color(0xFF111318)) {
                                actionSheetMsg = null
                                if (targetMsg.text.trim().isEmpty()) {
                                    DongflixToast.show(ctx, "Pesan GIF tidak bisa disalin")
                                } else {
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Pesan Live Chat", targetMsg.text))
                                    DongflixToast.show(ctx, "Pesan disalin")
                                }
                            }
                        }

                        if (!isMine) {
                            HorizontalDivider(color = Color(0xFF232836), modifier = Modifier.padding(horizontal = 16.dp))
                            SheetActionRow("Laporkan pesan", Icons.Rounded.Warning, Color(0xFFFBBF24), Color(0xFF242018)) {
                                actionSheetMsg = null
                                val reporter = currentUser?.email ?: "Anonim"
                                val content = targetMsg.text.ifEmpty { if (targetMsg.stickerUrl.isNotEmpty()) "[Stiker]" else "-" }
                                val payload = "LAPORAN PESAN CHAT GLOBAL DONGFLIX\n\n" +
                                    "Pelapor: $reporter\n" +
                                    "Pengirim: ${targetMsg.author}\n" +
                                    "ID Pesan: ${targetMsg.id.ifEmpty { "-" }}\n" +
                                    "Isi Pesan: $content"
                                DongflixToast.show(ctx, "Mengirim laporan pesan...")
                                TelegramReportHelper.sendMessage(this@ChatActivity, payload) { success ->
                                    if (!isFinishing && !isDestroyed) {
                                        DongflixToast.show(
                                            ctx,
                                            if (success) "Pesan dari ${targetMsg.author} telah dilaporkan" else "Gagal mengirim laporan"
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isMine || isCurrentUserAdmin) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF1D1215))
                        ) {
                            SheetActionRow(
                                label = "Hapus",
                                icon = Icons.Rounded.Delete,
                                iconTint = Color(0xFFEF4444),
                                badgeBg = Color(0xFF2A1519),
                                labelColor = Color(0xFFEF4444)
                            ) {
                                actionSheetMsg = null
                                if (targetMsg.id.isNotEmpty()) {
                                    if (targetMsg.id == editingMessageId) {
                                        editingMessageId = ""
                                        editPreviewText = ""
                                    }
                                    AlertDialog.Builder(this@ChatActivity)
                                        .setTitle("Hapus Pesan")
                                        .setMessage("Hapus pesan ini dari live chat?")
                                        .setPositiveButton("Hapus") { _, _ ->
                                            liveChatRef.child(targetMsg.id).removeValue()
                                        }
                                        .setNegativeButton("Batal", null)
                                        .show()
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }

    @Composable
    private fun BannerStrip(title: String, subtitle: String, onCancel: () -> Unit) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xF0141720))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, color = Color(0xFF38BDF8), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                Text(text = subtitle, color = Color(0xFF94A3B8), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(
                Icons.Rounded.Close,
                contentDescription = "Batal",
                tint = Color(0xFFCBD5E1),
                modifier = Modifier
                    .size(20.dp)
                    .clickable(onClick = onCancel)
            )
        }
    }

    @Composable
    private fun SheetActionRow(
        label: String,
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        iconTint: Color,
        badgeBg: Color,
        labelColor: Color = Color(0xFFF1F5F9),
        onClick: () -> Unit
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(13.dp))
            Text(text = label, color = labelColor, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }

    @Composable
    private fun DateDividerPill(label: String) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = Color(0xFFE2E8F0),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF181E2B))
                    .border(1.dp, Color(0x24FFFFFF), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            )
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun ChatBubbleRow(
        msg: ChatMsg,
        isMine: Boolean,
        imageLoader: coil.ImageLoader,
        onProfileClick: () -> Unit,
        onReplyClick: (String) -> Unit,
        onLongPress: () -> Unit
    ) {
        val ctx = LocalContext.current
        val bubbleBrush = if (isMine) {
            Brush.verticalGradient(listOf(Color(0xFF13294B), Color(0xFF0B172B)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFF1E2028), Color(0xFF14161C)))
        }
        val bubbleShape = if (isMine) {
            RoundedCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
        } else {
            RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Top
        ) {
            if (!isMine) {
                Box(modifier = Modifier.clickable(onClick = onProfileClick)) {
                    AndroidView(
                        factory = { c -> AvatarDecorationView(c, 36, false) },
                        update = { v -> v.bind(msg.photoURL, msg.author, msg.avatarFrame) }
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            Column(
                modifier = Modifier
                    .widthIn(min = 185.dp, max = 285.dp)
                    .padding(top = 3.dp)
                    .clip(bubbleShape)
                    .background(bubbleBrush)
                    .combinedClickable(
                        onClick = {},
                        onLongClick = onLongPress
                    )
                    .padding(start = 14.dp, end = 16.dp, top = 11.dp, bottom = 10.dp)
            ) {
                if (msg.replyId.isNotEmpty() || msg.replyAuthor.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 7.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x66070B14))
                            .clickable { if (msg.replyId.isNotEmpty()) onReplyClick(msg.replyId) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = msg.replyAuthor,
                            color = Color(0xFF38BDF8),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = msg.replySnippet,
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onProfileClick)
                ) {
                    Text(
                        text = msg.author,
                        color = if (msg.isAdmin) Color(0xFFFBBF24) else Color(0xFF7DD3FC),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    AndroidView(
                        factory = { c -> UserBadgeView(c) },
                        update = { bv -> bv.bindUserBadges(msg.exp, msg.isAdmin) }
                    )
                }

                if (msg.text.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = buildMentionAnnotatedString(msg.text),
                        color = Color(0xFFF8FAFC),
                        fontSize = 13.5.sp
                    )
                }

                if (msg.stickerUrl.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    AsyncImage(
                        model = ImageRequest.Builder(ctx).data(msg.stickerUrl).build(),
                        imageLoader = imageLoader,
                        contentDescription = "Stiker",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(124.dp)
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = (if (msg.edited) "diedit • " else "") + formatClock(msg.timestamp),
                    color = Color(0xFF94A3B8),
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.End)
                )
            }

            if (isMine) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(modifier = Modifier.clickable(onClick = onProfileClick)) {
                    AndroidView(
                        factory = { c -> AvatarDecorationView(c, 36, false) },
                        update = { v -> v.bind(msg.photoURL, msg.author, msg.avatarFrame) }
                    )
                }
            }
        }
    }

    private fun buildMentionAnnotatedString(raw: String): AnnotatedString = buildAnnotatedString {
        append(raw)
        var idx = 0
        while (idx < raw.length) {
            val at = raw.indexOf('@', idx)
            if (at < 0) break
            var end = at + 1
            while (end < raw.length && !raw[end].isWhitespace()) end++
            if (end > at + 1) {
                addStyle(SpanStyle(color = Color(0xFF38BDF8)), at, end)
            }
            idx = end
        }
    }

    @Composable
    private fun ChatLoadingSkeleton(modifier: Modifier = Modifier) {
        val transition = rememberInfiniteTransition(label = "shimmer")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
            label = "phase"
        )
        val shimmerBrush = Brush.linearGradient(
            colors = listOf(Color(0xFF141822), Color(0xFF23293A), Color(0xFF141822)),
            start = Offset(phase * 400f - 200f, 0f),
            end = Offset(phase * 400f + 200f, 0f)
        )
        val pattern = listOf(false to 195, true to 225, false to 175, true to 210, false to 185)
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            pattern.forEach { (mine, widthDp) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                ) {
                    if (!mine) {
                        Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(shimmerBrush))
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Column(
                        modifier = Modifier
                            .width(widthDp.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(shimmerBrush)
                            .padding(14.dp)
                    ) {
                        Box(modifier = Modifier.width(110.dp).height(10.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x22FFFFFF)))
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x22FFFFFF)))
                    }
                    if (mine) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(shimmerBrush))
                    }
                }
            }
        }
    }

    private fun dispatchChatNotifications(
        text: String,
        stickerUrl: String,
        senderAuthor: String,
        senderUsername: String,
        senderEmail: String,
        senderExp: Long,
        senderIsAdmin: Boolean,
        timestamp: Long,
        replyId: String,
        replyUserKey: String
    ) {
        val db = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
        val snippet = text.ifEmpty { if (stickerUrl.isNotEmpty()) "[Stiker/GIF]" else "Pesan" }
        val myNotifKey = resolveNotifUserKey(currentUser?.uid, senderEmail)
        val notifiedKeys = HashSet<String>()

        if (replyId.isNotEmpty() && replyUserKey.isNotEmpty()) {
            val normTarget = replyUserKey.trim().lowercase(Locale.US)
            if (normTarget != myNotifKey && notifiedKeys.add(normTarget)) {
                pushNotificationToUser(
                    db, replyUserKey.trim(), "reply",
                    senderAuthor, senderUsername, senderEmail, senderExp, senderIsAdmin, snippet, timestamp
                )
            }
        }

        if (text.isNotEmpty()) {
            val lowerText = text.lowercase(Locale.US)
            for (prof in allUsersList) {
                val uId = prof["_userId"]?.toString() ?: ""
                val uEmail = prof["email"]?.toString()?.trim()?.lowercase(Locale.US) ?: ""
                val targetKey = resolveNotifUserKey(uId, uEmail)
                if (targetKey.isEmpty() || targetKey.equals(myNotifKey, ignoreCase = true)) continue

                val uname = prof["username"]?.toString()?.trim()?.replaceFirst("^@", "")?.lowercase(Locale.US) ?: ""
                val dname = prof["name"]?.toString()?.trim()?.lowercase(Locale.US) ?: ""

                val tagged = (uname.isNotEmpty() && lowerText.contains("@$uname")) ||
                    (dname.isNotEmpty() && lowerText.contains("@$dname"))

                if (tagged && notifiedKeys.add(targetKey.lowercase(Locale.US))) {
                    pushNotificationToUser(
                        db, targetKey, "mention",
                        senderAuthor, senderUsername, senderEmail, senderExp, senderIsAdmin, text, timestamp
                    )
                }
            }
        }
    }

    private fun pushNotificationToUser(
        db: FirebaseDatabase,
        targetUserKey: String,
        type: String,
        actorName: String,
        actorUsername: String,
        actorEmail: String,
        actorExp: Long,
        actorIsAdmin: Boolean,
        snippet: String,
        timestamp: Long
    ) {
        if (targetUserKey.trim().isEmpty()) return
        val notifPayload = hashMapOf<String, Any>(
            "type" to type,
            "actorName" to actorName,
            "actorUsername" to actorUsername,
            "actorEmail" to actorEmail,
            "actorExp" to actorExp,
            "actorIsAdmin" to actorIsAdmin,
            "snippet" to snippet,
            "timestamp" to timestamp,
            "read" to false
        )
        val notifId = db.getReference("notifications").child(targetUserKey).push().key
        if (notifId != null) {
            db.getReference("notifications").child(targetUserKey).child(notifId).setValue(notifPayload)
        }
    }

    private fun addExpToCurrentUser(amount: Long) {
        val user = currentUser ?: return
        if (amount <= 0L) return
        val myEmail = user.email
        val key = if (!myEmail.isNullOrBlank()) {
            myEmail.trim().lowercase(Locale.US).replace(".", ",")
        } else user.uid
        if (key.isEmpty()) return

        val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val userRef = FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users").child(key)
        userRef.runTransaction(object : Transaction.Handler {
            override fun doTransaction(currentData: MutableData): Transaction.Result {
                val cur = parseLongVal(currentData.child("exp").value)
                currentData.child("exp").value = cur + amount

                val savedDate = currentData.child("expTodayDate").value?.toString()?.trim() ?: ""
                val curToday = if (todayDate == savedDate) parseLongVal(currentData.child("expToday").value) else 0L
                currentData.child("expTodayDate").value = todayDate
                currentData.child("expToday").value = curToday + amount
                return Transaction.success(currentData)
            }

            override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {}
        })
    }

    override fun finish() {
        DongflixToast.dismissCurrent()
        restoreMiniPlayerAfterChat()
        super.finish()
    }

    override fun onDestroy() {
        clearFastLoadTimeout()
        DongflixToast.dismissCurrent()
        chatListener?.let { liveChatRef.removeEventListener(it) }
        usersListener?.let { usersRef.removeEventListener(it) }
        super.onDestroy()
    }
}
