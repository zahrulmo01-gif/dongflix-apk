package com.dongflix

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.util.Locale

class SettingsActivity : ComponentActivity() {

    companion object {
        private const val REQ_EDIT_PROFILE = 405
        private const val FIREBASE_DB_URL =
            "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app"
        private const val SUPPORT_EMAIL = "admin@dongflix.my.id"
        private const val PREFS_NAME = "dongflix_prefs"
        private const val KEY_THEME = "app_theme"
        private const val KEY_DEFAULT_QUALITY = "default_quality"
    }

    private var userEmail by mutableStateOf("")
    private var displayName by mutableStateOf("R Z")
    private var username by mutableStateOf("rulsz")
    private var bio by mutableStateOf("")
    private var photoUrl by mutableStateOf("")
    private var avatarFrame by mutableStateOf("")
    private var frameName by mutableStateOf("Tanpa bingkai")
    private var isMiniActive by mutableStateOf(false)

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

        readIntentExtras()
        updateMiniPlayerState()
        val outfitFamily = FontFamily(loadOutfitTypeface())
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val appVersionRaw = UpdateCheckerDialog.getAppVersionName(this)
        val formattedVer = getFormattedAppVersion()

        setContent {
            var pipEnabled by remember { mutableStateOf(prefs.getBoolean("pip_enabled", false)) }
            var miniEnabled by remember { mutableStateOf(prefs.getBoolean("mini_player_enabled", true)) }
            val savedTheme = remember { prefs.getString(KEY_THEME, "Gelap") ?: "Gelap" }
            val savedQuality = remember { prefs.getString(KEY_DEFAULT_QUALITY, "Otomatis") ?: "Otomatis" }

            SettingsScreen(
                userEmail = userEmail,
                displayName = displayName,
                username = username,
                bio = bio,
                photoUrl = photoUrl,
                avatarFrame = avatarFrame,
                frameName = frameName,
                appVersionRaw = appVersionRaw,
                formattedVersion = formattedVer,
                savedTheme = savedTheme,
                savedQuality = savedQuality,
                pipEnabled = pipEnabled,
                miniPlayerEnabled = miniEnabled,
                isMiniActive = isMiniActive,
                fontFamily = outfitFamily,
                onBackClick = { finish() },
                onBetaToast = { DongflixToast.show(this, "Fitur ini masih beta") },
                onTogglePip = {
                    val next = !pipEnabled
                    pipEnabled = next
                    prefs.edit().putBoolean("pip_enabled", next).apply()
                    DongflixToast.show(this, if (next) "PiP diaktifkan" else "PiP dinonaktifkan")
                },
                onToggleMiniPlayer = {
                    val next = !miniEnabled
                    miniEnabled = next
                    prefs.edit().putBoolean("mini_player_enabled", next).apply()
                    if (!next) DongflixPlayerManager.getInstance().stopAndCloseEverything(this)
                    DongflixToast.show(this, if (next) "Mini Player diaktifkan" else "Mini Player dinonaktifkan")
                },
                onCheckUpdate = { UpdateCheckerDialog.checkManualForUpdate(this) },
                onLogout = {
                    FirebaseAuth.getInstance().signOut()
                    startActivity(Intent(this, LoginActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    })
                    finish()
                },
                onCopyEmail = { email ->
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Email", email))
                    DongflixToast.show(this, "Email disalin")
                },
                onOpenEditProfile = {
                    val i = Intent(this, EditProfileActivity::class.java).apply {
                        putExtra("name", displayName)
                        putExtra("username", username)
                        putExtra("bio", bio)
                        putExtra("photoURL", photoUrl)
                        putExtra("avatarFrame", avatarFrame)
                    }
                    @Suppress("DEPRECATION")
                    startActivityForResult(i, REQ_EDIT_PROFILE)
                },
                onConfirmDeleteAccount = { executeDeleteAccount() },
                onContactSupport = { openSupportEmail() }
            )
        }

        loadLatestProfileFromFirebase()
    }

    override fun onResume() {
        super.onResume()
        updateMiniPlayerState()
    }

    private fun updateMiniPlayerState() {
        val mgr = DongflixPlayerManager.getInstance()
        isMiniActive = mgr.isMiniPlayerActive && mgr.sharedMediaPlayer != null
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_EDIT_PROFILE && resultCode == RESULT_OK) {
            loadLatestProfileFromFirebase()
            setResult(RESULT_OK)
        }
    }

    override fun onDestroy() {
        UpdateCheckerDialog.dismissActiveDialog()
        DongflixToast.dismissCurrent()
        super.onDestroy()
    }

    private fun readIntentExtras() {
        val inIntent = intent ?: return
        userEmail = inIntent.getStringExtra("email") ?: ""
        if (userEmail.isEmpty()) {
            userEmail = FirebaseAuth.getInstance().currentUser?.email ?: ""
        }
        displayName = inIntent.getStringExtra("name") ?: "R Z"
        username = inIntent.getStringExtra("username") ?: "rulsz"
        bio = inIntent.getStringExtra("bio") ?: ""
        photoUrl = inIntent.getStringExtra("photoURL") ?: ""
        avatarFrame = inIntent.getStringExtra("avatarFrame") ?: ""
    }

    private fun loadLatestProfileFromFirebase() {
        val user = FirebaseAuth.getInstance().currentUser
        val rawEmail = user?.email
        if (user == null || rawEmail.isNullOrEmpty()) return
        val em = rawEmail.trim().lowercase(Locale.US)
        userEmail = em
        val key = em.replace(".", ",")
        FirebaseDatabase.getInstance(FIREBASE_DB_URL)
            .getReference("users")
            .child(key)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snap: DataSnapshot) {
                    if (isFinishing || isDestroyed || !snap.exists()) return
                    snap.child("name").value?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { displayName = it }
                    snap.child("username").value?.toString()?.trim()?.replace(Regex("^@"), "")?.takeIf { it.isNotEmpty() }?.let { username = it }
                    snap.child("bio").value?.toString()?.trim()?.let { bio = it }
                    snap.child("photoURL").value?.toString()?.trim()?.let { photoUrl = it }
                    snap.child("avatarFrame").value?.toString()?.trim()?.let { avatarFrame = it }
                    snap.child("avatarFrameName").value?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { frameName = it }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun getFormattedAppVersion(): String {
        return try {
            val pi = packageManager.getPackageInfo(packageName, 0)
            val verName = if (pi.versionName.isNullOrEmpty()) "1.0.0" else pi.versionName
            val verCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
            "$verName ($verCode)"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    private fun executeDeleteAccount() {
        DongflixToast.show(this, "Menghapus akun...")
        val user = FirebaseAuth.getInstance().currentUser
        val email = user?.email
        if (!email.isNullOrEmpty()) {
            val key = email.trim().lowercase(Locale.US).replace(".", ",")
            FirebaseDatabase.getInstance(FIREBASE_DB_URL).getReference("users").child(key).removeValue()
        }
        if (user != null) {
            user.delete().addOnCompleteListener { task ->
                if (isFinishing || isDestroyed) return@addOnCompleteListener
                FirebaseAuth.getInstance().signOut()
                if (task.isSuccessful) {
                    DongflixToast.show(this, "Akun berhasil dihapus")
                } else {
                    DongflixToast.show(this, "Data dihapus. Silakan masuk ulang jika perlu re-auth.")
                }
                startActivity(Intent(this, LoginActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                })
                finish()
            }
        } else {
            startActivity(Intent(this, LoginActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            })
            finish()
        }
    }

    private fun openSupportEmail() {
        try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Email Dongflix", SUPPORT_EMAIL))
        } catch (_: Exception) {
        }
        try {
            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:$SUPPORT_EMAIL")
                putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
                putExtra(Intent.EXTRA_SUBJECT, "Dukungan Aplikasi Dongflix")
            }
            startActivity(Intent.createChooser(emailIntent, "Hubungi Kami via Email"))
        } catch (_: Exception) {
            DongflixToast.show(this, "Email disalin: $SUPPORT_EMAIL")
        }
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    userEmail: String,
    displayName: String,
    username: String,
    bio: String,
    photoUrl: String,
    avatarFrame: String,
    frameName: String,
    appVersionRaw: String,
    formattedVersion: String,
    savedTheme: String,
    savedQuality: String,
    pipEnabled: Boolean,
    miniPlayerEnabled: Boolean,
    isMiniActive: Boolean,
    fontFamily: FontFamily,
    onBackClick: () -> Unit,
    onBetaToast: () -> Unit,
    onTogglePip: () -> Unit,
    onToggleMiniPlayer: () -> Unit,
    onCheckUpdate: () -> Unit,
    onLogout: () -> Unit,
    onCopyEmail: (String) -> Unit,
    onOpenEditProfile: () -> Unit,
    onConfirmDeleteAccount: () -> Unit,
    onContactSupport: () -> Unit
) {
    var showAccountSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var infoDialogContent by remember { mutableStateOf<Pair<String, String>?>(null) }

    val cleanName = displayName.trim().ifEmpty { "R Z" }
    val cleanHandle = username.trim().replace(Regex("^@"), "").ifEmpty { "rulsz" }
    val emailPart = if (userEmail.isEmpty()) "" else "$userEmail • "

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0C10))
            .statusBarsPadding()
    ) {
        // Top bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .align(Alignment.CenterStart)
                    .clip(CircleShape)
                    .background(Color(0xFF12141A))
                    .border(1.dp, Color(0xFF1E2433), CircleShape)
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
            Text(
                text = "Pengaturan",
                color = Color.White,
                fontSize = 17.sp,
                fontFamily = fontFamily,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = if (isMiniActive) 104.dp else 32.dp
                )
        ) {
            SettingsSectionLabel("Akun", fontFamily, 8)
            SettingsCard {
                Column(modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 12.dp)) {
                    Text(
                        text = "$cleanName (@$cleanHandle)",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontFamily = fontFamily
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${emailPart}Versi $appVersionRaw",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        fontFamily = fontFamily
                    )
                }
                SettingsDivider()
                SettingsRowItem(
                    iconRes = R.drawable.ic_profile,
                    title = "Detail Akun",
                    subtitle = "Email, username, nama tampilan, dan hapus akun",
                    pillLabel = "Buka",
                    accentColor = Color.White,
                    pillTextColor = Color(0xFF38BDF8),
                    fontFamily = fontFamily,
                    onClick = { showAccountSheet = true }
                )
            }

            SettingsSectionLabel("Pengaturan aplikasi", fontFamily, 18)
            SettingsCard {
                SettingsValueRowItem(
                    iconRes = R.drawable.ic_fill,
                    title = "Tema",
                    subtitle = "Tampilan warna aplikasi",
                    valueText = savedTheme,
                    valueColor = Color(0xFF38BDF8),
                    fontFamily = fontFamily,
                    onClick = onBetaToast
                )
                SettingsDivider()
                SettingsValueRowItem(
                    iconRes = R.drawable.ic_server,
                    title = "Kualitas Default",
                    subtitle = "Resolusi pemutaran bawaan",
                    valueText = savedQuality,
                    valueColor = Color(0xFF38BDF8),
                    fontFamily = fontFamily,
                    onClick = onBetaToast
                )
                SettingsDivider()
                SettingsValueRowItem(
                    iconRes = R.drawable.ic_fullscreen,
                    title = "Picture-in-Picture (PiP)",
                    subtitle = "Putar video dalam jendela mengambang",
                    valueText = if (pipEnabled) "Aktif" else "Nonaktif",
                    valueColor = if (pipEnabled) Color(0xFF3B82F6) else Color(0xFF94A3B8),
                    fontFamily = fontFamily,
                    onClick = onTogglePip
                )
                SettingsDivider()
                SettingsValueRowItem(
                    iconRes = R.drawable.ic_play1,
                    title = "Mini Player",
                    subtitle = "Kecilkan pemutar saat kembali ke beranda",
                    valueText = if (miniPlayerEnabled) "Aktif" else "Nonaktif",
                    valueColor = if (miniPlayerEnabled) Color(0xFF3B82F6) else Color(0xFF94A3B8),
                    fontFamily = fontFamily,
                    onClick = onToggleMiniPlayer
                )
            }

            SettingsSectionLabel("Pembaruan aplikasi", fontFamily, 18)
            SettingsCard {
                SettingsRowItem(
                    iconRes = R.drawable.ic_download,
                    title = "Cek Pembaruan Aplikasi",
                    subtitle = "Periksa versi terbaru dari update-apk.json",
                    pillLabel = "Cek",
                    accentColor = Color.White,
                    pillTextColor = Color(0xFF94A3B8),
                    fontFamily = fontFamily,
                    onClick = onCheckUpdate
                )
            }

            SettingsSectionLabel("Sesi akun", fontFamily, 18)
            SettingsCard {
                SettingsRowItem(
                    iconRes = android.R.drawable.ic_lock_power_off,
                    title = "Keluar Akun",
                    subtitle = "Keluar dari sesi akun saat ini",
                    pillLabel = "Keluar",
                    accentColor = Color(0xFFF87171),
                    pillTextColor = Color(0xFFF87171),
                    fontFamily = fontFamily,
                    onClick = onLogout
                )
            }

            SettingsSectionLabel("Tentang aplikasi", fontFamily, 18)
            SettingsCard {
                SettingsRowItem(
                    iconRes = R.drawable.ic_lock,
                    title = "Kebijakan Privasi",
                    subtitle = "Informasi pengelolaan dan perlindungan data pengguna",
                    pillLabel = null,
                    accentColor = Color.White,
                    pillTextColor = Color(0xFF64748B),
                    fontFamily = fontFamily,
                    onClick = {
                        infoDialogContent = "Kebijakan Privasi" to
                            "Dongflix menghormati privasi pengguna. Data profil seperti nama, username, bio, dan foto profil digunakan untuk menampilkan identitas akun di dalam aplikasi serta menyinkronkan preferensi pengguna.\n\nKami tidak menjual data pribadi pengguna kepada pihak ketiga. Untuk permintaan terkait data akun, silakan hubungi admin@dongflix.my.id."
                    }
                )
                SettingsDivider()
                SettingsRowItem(
                    iconRes = R.drawable.ic_bookmark,
                    title = "Syarat & Ketentuan",
                    subtitle = "Ketentuan penggunaan layanan dan konten aplikasi",
                    pillLabel = null,
                    accentColor = Color.White,
                    pillTextColor = Color(0xFF64748B),
                    fontFamily = fontFamily,
                    onClick = {
                        infoDialogContent = "Syarat & Ketentuan" to
                            "Dengan menggunakan aplikasi Dongflix, Anda setuju untuk menggunakan layanan secara wajar, tidak menyalahgunakan fitur aplikasi, serta mematuhi ketentuan yang berlaku.\n\nKetersediaan fitur dan pembaruan aplikasi dapat berubah sewaktu-waktu untuk menjaga kualitas dan stabilitas layanan."
                    }
                )
                SettingsDivider()
                SettingsRowItem(
                    iconRes = R.drawable.ic_chat,
                    title = "Hubungi Kami",
                    subtitle = "admin@dongflix.my.id",
                    pillLabel = "Email",
                    accentColor = Color(0xFF38BDF8),
                    pillTextColor = Color(0xFF38BDF8),
                    fontFamily = fontFamily,
                    onClick = onContactSupport
                )
                SettingsDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = android.R.drawable.ic_dialog_info),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Versi Aplikasi",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontFamily = fontFamily,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formattedVersion,
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        fontFamily = fontFamily
                    )
                }
            }
        }
    }

    if (showAccountSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAccountSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF12141A),
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 22.dp)
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .align(Alignment.CenterHorizontally)
                        .clip(CircleShape)
                        .background(Color(0xFF334155))
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text("Detail Akun", color = Color.White, fontSize = 17.sp, fontFamily = fontFamily)
                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    AndroidView(
                        factory = { ctx -> AvatarDecorationView(ctx, 56, false) },
                        update = { view -> view.bind(photoUrl, displayName, avatarFrame) }
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cleanName, color = Color.White, fontSize = 15.5.sp, fontFamily = fontFamily)
                        Text("@$cleanHandle", color = Color(0xFF38BDF8), fontSize = 12.5.sp, fontFamily = fontFamily)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF111318))
                        .border(1.dp, Color(0xFF1E2433), RoundedCornerShape(16.dp))
                ) {
                    SheetInfoRow("Email", userEmail.ifEmpty { "-" }, "Salin", fontFamily) {
                        if (userEmail.isNotEmpty()) onCopyEmail(userEmail)
                    }
                    SettingsDivider()
                    SheetInfoRow("Username", "@$cleanHandle", null, fontFamily, null)
                    SettingsDivider()
                    SheetInfoRow("Nama Tampilan", displayName.ifEmpty { "-" }, null, fontFamily, null)
                    SettingsDivider()
                    SheetInfoRow("Bingkai", if (avatarFrame.isEmpty()) "Tanpa bingkai" else frameName, null, fontFamily, null)
                    SettingsDivider()
                    SheetInfoRow("Bio", bio.ifEmpty { "Belum ada bio" }, null, fontFamily, null)
                }

                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF2563EB))
                        .clickable {
                            showAccountSheet = false
                            onOpenEditProfile()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Ubah Profil", color = Color.White, fontSize = 14.sp, fontFamily = fontFamily)
                }

                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF111318))
                        .border(1.dp, Color(0x44F87171), RoundedCornerShape(14.dp))
                        .clickable {
                            showAccountSheet = false
                            showDeleteConfirm = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Hapus Akun", color = Color(0xFFF87171), fontSize = 14.sp, fontFamily = fontFamily)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = Color(0xFF12141A),
            title = {
                Text("Hapus Akun?", color = Color(0xFFF87171), fontSize = 17.sp, fontFamily = fontFamily)
            },
            text = {
                Text(
                    "Tindakan ini akan menghapus data profil dan akun Anda secara permanen dan tidak dapat dibatalkan.",
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.sp,
                    fontFamily = fontFamily
                )
            },
            dismissButton = {
                Text(
                    text = "Batal",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.5.sp,
                    fontFamily = fontFamily,
                    modifier = Modifier
                        .clickable { showDeleteConfirm = false }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            },
            confirmButton = {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFDC2626))
                        .clickable {
                            showDeleteConfirm = false
                            onConfirmDeleteAccount()
                        }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text("Hapus", color = Color.White, fontSize = 13.5.sp, fontFamily = fontFamily)
                }
            }
        )
    }

    infoDialogContent?.let { (title, message) ->
        AlertDialog(
            onDismissRequest = { infoDialogContent = null },
            containerColor = Color(0xFF12141A),
            title = {
                Text(title, color = Color.White, fontSize = 17.sp, fontFamily = fontFamily)
            },
            text = {
                Text(
                    text = message,
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.sp,
                    fontFamily = fontFamily,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF2563EB))
                        .clickable { infoDialogContent = null }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text("Tutup", color = Color.White, fontSize = 13.5.sp, fontFamily = fontFamily)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionLabel(title: String, fontFamily: FontFamily, topMarginDp: Int) {
    Text(
        text = title,
        color = Color(0xFF94A3B8),
        fontSize = 12.5.sp,
        fontFamily = fontFamily,
        modifier = Modifier.padding(start = 4.dp, top = topMarginDp.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF12141A))
            .border(1.dp, Color(0xFF1E2433), RoundedCornerShape(16.dp)),
        content = content
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 1.dp,
        color = Color(0x1AFFFFFF)
    )
}

@Composable
private fun SettingsValueRowItem(
    iconRes: Int,
    title: String,
    subtitle: String,
    valueText: String,
    valueColor: Color,
    fontFamily: FontFamily,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontFamily = fontFamily)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = Color(0xFF64748B), fontSize = 11.5.sp, fontFamily = fontFamily)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(valueText, color = valueColor, fontSize = 12.5.sp, fontFamily = fontFamily)
        Spacer(modifier = Modifier.width(6.dp))
        Text("›", color = Color(0xFF64748B), fontSize = 16.sp, fontFamily = fontFamily)
    }
}

@Composable
private fun SettingsRowItem(
    iconRes: Int,
    title: String,
    subtitle: String,
    pillLabel: String?,
    accentColor: Color,
    pillTextColor: Color,
    fontFamily: FontFamily,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = accentColor, fontSize = 14.sp, fontFamily = fontFamily)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = Color(0xFF64748B), fontSize = 11.5.sp, fontFamily = fontFamily)
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (!pillLabel.isNullOrEmpty()) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF181C26))
                    .border(1.dp, Color(0xFF1E2433), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(pillLabel, color = pillTextColor, fontSize = 11.sp, fontFamily = fontFamily)
            }
        } else {
            Text("›", color = Color(0xFF64748B), fontSize = 16.sp, fontFamily = fontFamily)
        }
    }
}

@Composable
private fun SheetInfoRow(
    label: String,
    valText: String,
    pill: String?,
    fontFamily: FontFamily,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFF94A3B8),
            fontSize = 12.5.sp,
            fontFamily = fontFamily,
            modifier = Modifier.width(102.dp)
        )
        Text(
            text = valText,
            color = Color.White,
            fontSize = 13.sp,
            fontFamily = fontFamily,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        if (!pill.isNullOrEmpty()) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF181C26))
                    .border(1.dp, Color(0xFF1E2433), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(pill, color = Color(0xFF38BDF8), fontSize = 11.sp, fontFamily = fontFamily)
            }
        }
    }
}
