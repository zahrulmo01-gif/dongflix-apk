package com.dongflix

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

class NotificationActivity : ComponentActivity() {

    companion object {
        private const val FIREBASE_DB_URL =
            "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app"
    }

    private var notifRef: DatabaseReference? = null
    private var notifListener: ValueEventListener? = null

    private val notificationsState = mutableStateListOf<HashMap<String, Any>>()
    private var isLoadingState by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currentUser = FirebaseAuth.getInstance().currentUser
        val email = currentUser?.email
        if (currentUser == null || email == null) {
            finish()
            return
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            window.statusBarColor = AndroidColor.TRANSPARENT
            window.navigationBarColor = AndroidColor.parseColor("#0B0C10")
        }

        val currentUserKey = email.trim().lowercase(Locale.US).replace(".", ",")
        val ref = FirebaseDatabase.getInstance(FIREBASE_DB_URL)
            .getReference("notifications")
            .child(currentUserKey)
        notifRef = ref

        val outfitFamily = FontFamily(loadAppFont())
        val bellRes = resolveBellIconRes()

        setContent {
            NotificationScreen(
                isLoading = isLoadingState,
                items = notificationsState,
                fontFamily = outfitFamily,
                bellIconRes = bellRes,
                onBackClick = { finish() },
                onClearAllClick = { showClearAllNotificationsDialog() },
                onItemClick = { slug ->
                    if (slug.isNotEmpty() && !"live-chat".equals(slug, ignoreCase = true)) {
                        startActivity(Intent(this, WatchActivity::class.java).apply {
                            putExtra("slug", slug)
                        })
                    } else {
                        startActivity(Intent(this, ChatActivity::class.java))
                    }
                }
            )
        }

        startListeningNotifications(ref)
    }

    private fun loadAppFont(): Typeface {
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

    private fun resolveBellIconRes(): Int {
        val id = resources.getIdentifier("ic_notifications", "drawable", packageName)
        if (id > 0) return id
        val id2 = resources.getIdentifier("ic_notification", "drawable", packageName)
        return if (id2 > 0) id2 else android.R.drawable.ic_popup_reminder
    }

    private fun showClearAllNotificationsDialog() {
        val ref = notifRef ?: return
        if (isFinishing || isDestroyed) return
        AlertDialog.Builder(this)
            .setTitle("Hapus Semua Notifikasi")
            .setMessage("Hapus semua notifikasi yang ada?")
            .setPositiveButton("Hapus") { _, _ ->
                ref.removeValue()
                DongflixToast.show(this, "Semua notifikasi dihapus")
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun startListeningNotifications(ref: DatabaseReference) {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (isFinishing || isDestroyed) return
                isLoadingState = false

                val items = ArrayList<HashMap<String, Any>>()
                if (snapshot.exists()) {
                    for (child in snapshot.children) {
                        val raw = child.value
                        if (raw is Map<*, *>) {
                            val map = HashMap<String, Any>()
                            for ((k, v) in raw) {
                                if (k != null && v != null) map[k.toString()] = v
                            }
                            val id = child.key ?: ""
                            map["_id"] = id
                            items.add(map)

                            if (id.isNotEmpty() && map["read"] != true) {
                                ref.child(id).child("read").setValue(true)
                            }
                        }
                    }
                }

                items.sortWith { a, b ->
                    parseLong(b["timestamp"]).compareTo(parseLong(a["timestamp"]))
                }

                notificationsState.clear()
                notificationsState.addAll(items)
            }

            override fun onCancelled(error: DatabaseError) {
                isLoadingState = false
            }
        }
        notifListener = listener
        ref.limitToLast(50).addValueEventListener(listener)
    }

    override fun onDestroy() {
        DongflixToast.dismissCurrent()
        val ref = notifRef
        val listener = notifListener
        if (ref != null && listener != null) {
            ref.removeEventListener(listener)
        }
        super.onDestroy()
    }
}

private fun safeStr(map: Map<String, Any>, key: String, fallback: String): String {
    val v = map[key]
    return v?.toString()?.trim() ?: fallback
}

private fun parseLong(o: Any?): Long {
    if (o == null) return 0L
    if (o is Number) return o.toLong()
    return o.toString().trim().toLongOrNull() ?: 0L
}

private fun formatDateHeader(ts: Long): String {
    return SimpleDateFormat("dd, MMMM yyyy", Locale("id", "ID")).format(Date(ts))
}

private fun formatClock(ts: Long): String {
    return SimpleDateFormat("HH.mm", Locale.getDefault()).format(Date(ts))
}

@Composable
private fun NotificationScreen(
    isLoading: Boolean,
    items: List<HashMap<String, Any>>,
    fontFamily: FontFamily,
    bellIconRes: Int,
    onBackClick: () -> Unit,
    onClearAllClick: () -> Unit,
    onItemClick: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B0E))
    ) {
        if (isLoading) {
            NotificationShimmerList()
        } else if (items.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 150.dp, start = 24.dp, end = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Belum ada notifikasi",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontFamily = fontFamily
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Saat seseorang membalas atau menyebut kamu di komentar atau live chat, notifikasinya akan muncul di sini.",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.5.sp,
                    fontFamily = fontFamily,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 72.dp, bottom = 28.dp)
            ) {
                itemsIndexed(items) { index, item ->
                    val type = safeStr(item, "type", "mention")
                    val source = safeStr(item, "source", "")
                    val slug = safeStr(item, "slug", "")
                    val title = safeStr(item, "title", "")
                    val episode = safeStr(item, "episode", "")
                    val actorName = safeStr(item, "actorName", "Pengguna")
                    val snippet = safeStr(item, "snippet", "")
                    var ts = parseLong(item["timestamp"])
                    if (ts <= 0L) ts = System.currentTimeMillis()

                    val dateHeader = formatDateHeader(ts)
                    val prevDateHeader = if (index > 0) {
                        var prevTs = parseLong(items[index - 1]["timestamp"])
                        if (prevTs <= 0L) prevTs = System.currentTimeMillis()
                        formatDateHeader(prevTs)
                    } else ""

                    val isCommentNotif = "comment".equals(source, ignoreCase = true) ||
                        (slug.isNotEmpty() && !"live-chat".equals(slug, ignoreCase = true))

                    val actionPhrase = if (isCommentNotif) {
                        val contextLabel = when {
                            title.isNotEmpty() -> title + if (episode.isNotEmpty()) " ($episode)" else ""
                            slug.isNotEmpty() -> slug
                            else -> "komentar"
                        }
                        if ("reply".equals(type, ignoreCase = true)) {
                            "$actorName membalas komentar di $contextLabel: $snippet"
                        } else {
                            "$actorName menyebut di komentar $contextLabel: $snippet"
                        }
                    } else {
                        if ("reply".equals(type, ignoreCase = true)) {
                            "$actorName membalas di #live-chat: $snippet"
                        } else {
                            "$actorName menyebut di #live-chat: $snippet"
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onItemClick(slug) }
                            .padding(top = 10.dp)
                    ) {
                        if (dateHeader != prevDateHeader) {
                            Text(
                                text = dateHeader,
                                color = Color(0xFFE2E8F0),
                                fontSize = 14.sp,
                                fontFamily = fontFamily,
                                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = bellIconRes),
                                contentDescription = null,
                                tint = Color(0xFFE2E8F0),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = "Notifikasi",
                                color = Color(0xFFCBD5E1),
                                fontSize = 12.5.sp,
                                fontFamily = fontFamily
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = formatClock(ts),
                                color = Color(0xFF94A3B8),
                                fontSize = 11.5.sp,
                                fontFamily = fontFamily
                            )
                        }

                        Text(
                            text = actionPhrase,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontFamily = fontFamily,
                            lineHeight = 19.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(thickness = 1.dp, color = Color(0xFF262932))
                    }
                }
            }
        }

        // Top floating glass header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(0x99141824))
                    .border(1.dp, Color(0x33FFFFFF), CircleShape)
                    .clickable(onClick = onBackClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_back_arrow),
                    contentDescription = "Kembali",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(CircleShape)
                    .background(Color(0x99141824))
                    .border(1.dp, Color(0x33FFFFFF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Notifikasi",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontFamily = fontFamily
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(0x99141824))
                    .border(1.dp, Color(0x33FFFFFF), CircleShape)
                    .clickable(onClick = onClearAllClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = android.R.drawable.ic_menu_close_clear_cancel),
                    contentDescription = "Hapus Semua",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun NotificationShimmerList() {
    val transition = rememberInfiniteTransition(label = "notif_shimmer")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF141822),
            Color(0xFF232836),
            Color(0xFF141822)
        ),
        start = Offset(phase * 600f - 300f, 0f),
        end = Offset(phase * 600f + 300f, 0f)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 72.dp, bottom = 28.dp)
    ) {
        repeat(5) {
            Column(modifier = Modifier.padding(top = 12.dp, bottom = 14.dp)) {
                Box(
                    modifier = Modifier
                        .size(width = 130.dp, height = 13.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(brush)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(width = 85.dp, height = 12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(width = 38.dp, height = 11.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(brush)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(13.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(brush)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(width = 210.dp, height = 13.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(brush)
                )
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(thickness = 1.dp, color = Color(0xFF1E222B))
            }
        }
    }
}
