package com.dongflix

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Patterns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.launch

class LoginActivity : ComponentActivity() {

    companion object {
        private const val DB_URL =
            "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app"
    }

    private lateinit var mAuth: FirebaseAuth
    private lateinit var usersRef: DatabaseReference
    private val mainHandler = Handler(Looper.getMainLooper())
    private var usernameDebounceRunnable: Runnable? = null

    private var isUsernameValidAndFree = false
    private var verifiedUsername = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mAuth = FirebaseAuth.getInstance()
        usersRef = FirebaseDatabase.getInstance(DB_URL).getReference("users")

        if (mAuth.currentUser != null) {
            goToMainActivity()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.statusBarColor = AndroidColor.parseColor("#0B0C10")
            window.navigationBarColor = AndroidColor.parseColor("#0B0C10")
        }

        val versionLabel = resolveVersionLabel()

        setContent {
            LoginFlowScreen(
                versionLabel = versionLabel,
                onCheckUsername = { raw, onStatus ->
                    queueUsernameAvailabilityCheck(raw, onStatus)
                },
                onSubmitAuth = { isRegister, name, username, account, password, setBusy ->
                    submitAuth(isRegister, name, username, account, password, setBusy)
                }
            )
        }
    }

    private fun resolveVersionLabel(): String {
        return try {
            val pi = packageManager.getPackageInfo(packageName, 0)
            val vn = pi?.versionName?.trim()
            if (!vn.isNullOrEmpty()) "v$vn" else "v1.0"
        } catch (_: Throwable) {
            "v1.0"
        }
    }

    private fun normalizeUsername(raw: String?): String {
        if (raw == null) return ""
        return raw.trim().lowercase().replace(Regex("^@"), "").replace(Regex("[^a-z0-9_]"), "")
    }

    private fun emailToKey(email: String): String = email.trim().lowercase().replace(".", ",")

    private fun queueUsernameAvailabilityCheck(
        rawText: String,
        onStatus: (visible: Boolean, statusType: Int, msg: String, color: Color) -> Unit
    ) {
        usernameDebounceRunnable?.let { mainHandler.removeCallbacks(it) }
        val uname = normalizeUsername(rawText)
        isUsernameValidAndFree = false
        verifiedUsername = ""

        if (uname.isEmpty()) {
            onStatus(false, 0, "", Color(0xFFA1A1AA))
            return
        }
        if (uname.length < 3) {
            onStatus(true, 1, "Username minimal 3 karakter", Color(0xFFD4D4D8))
            return
        }

        onStatus(true, 0, "Memeriksa @$uname...", Color(0xFFA1A1AA))
        val r = Runnable {
            verifyUsernameAvailability(uname, onStatus, null)
        }
        usernameDebounceRunnable = r
        mainHandler.postDelayed(r, 400L)
    }

    private fun verifyUsernameAvailability(
        uname: String,
        onStatus: ((Boolean, Int, String, Color) -> Unit)?,
        afterCheck: (() -> Unit)?
    ) {
        usersRef.orderByChild("username").equalTo(uname)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (isFinishing || isDestroyed) return
                    val exists = snapshot.exists() && snapshot.childrenCount > 0
                    isUsernameValidAndFree = !exists
                    verifiedUsername = if (!exists) uname else ""
                    if (exists) {
                        onStatus?.invoke(true, 3, "Username @$uname sudah dipakai", Color.White)
                    } else {
                        onStatus?.invoke(true, 2, "Username @$uname tersedia", Color.White)
                    }
                    afterCheck?.invoke()
                }

                override fun onCancelled(error: DatabaseError) {
                    afterCheck?.invoke()
                }
            })
    }

    private fun submitAuth(
        isRegisterMode: Boolean,
        nameRaw: String,
        usernameRaw: String,
        accountRaw: String,
        password: String,
        setBusy: (Boolean) -> Unit
    ) {
        if (password.length < 6) {
            DongflixToast.show(this, "Kata sandi minimal 6 karakter")
            return
        }

        if (!isRegisterMode) {
            val accountInput = accountRaw.trim().lowercase()
            if (accountInput.isEmpty()) {
                DongflixToast.show(this, "Masukkan username atau email")
                return
            }

            setBusy(true)
            if (accountInput.contains("@")) {
                performEmailLogin(accountInput, password, setBusy)
            } else {
                val targetUname = normalizeUsername(accountInput)
                if (targetUname.isEmpty()) {
                    setBusy(false)
                    DongflixToast.show(this, "Username tidak valid")
                    return
                }
                usersRef.orderByChild("username").equalTo(targetUname)
                    .addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {
                            var resolvedEmail = ""
                            if (snapshot.exists()) {
                                for (child in snapshot.children) {
                                    val em = child.child("email").value?.toString()?.trim()?.lowercase()
                                    if (!em.isNullOrEmpty()) {
                                        resolvedEmail = em
                                        break
                                    }
                                }
                            }
                            if (resolvedEmail.isEmpty()) {
                                setBusy(false)
                                DongflixToast.show(this@LoginActivity, "Username @$targetUname tidak ditemukan")
                                return
                            }
                            performEmailLogin(resolvedEmail, password, setBusy)
                        }

                        override fun onCancelled(error: DatabaseError) {
                            setBusy(false)
                            DongflixToast.show(this@LoginActivity, "Gagal memeriksa username")
                        }
                    })
            }
        } else {
            val nameVal = nameRaw.trim()
            val unameVal = normalizeUsername(usernameRaw)
            val emailVal = accountRaw.trim().lowercase()

            if (nameVal.isEmpty()) {
                DongflixToast.show(this, "Nama tidak boleh kosong")
                return
            }
            if (unameVal.length < 3) {
                DongflixToast.show(this, "Username minimal 3 karakter")
                return
            }
            if (emailVal.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(emailVal).matches()) {
                DongflixToast.show(this, "Alamat email tidak valid")
                return
            }

            setBusy(true)
            verifyUsernameAvailability(unameVal, null) {
                if (isFinishing || isDestroyed) return@verifyUsernameAvailability
                if (!isUsernameValidAndFree || unameVal != verifiedUsername) {
                    setBusy(false)
                    DongflixToast.show(this@LoginActivity, "Username @$unameVal sudah digunakan")
                    return@verifyUsernameAvailability
                }
                performRegister(nameVal, unameVal, emailVal, password, setBusy)
            }
        }
    }

    private fun performEmailLogin(email: String, password: String, setBusy: (Boolean) -> Unit) {
        mAuth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (!task.isSuccessful) {
                    setBusy(false)
                    DongflixToast.show(this, task.exception?.message ?: "Gagal masuk")
                    return@addOnCompleteListener
                }
                val activeEmail = mAuth.currentUser?.email ?: email
                val key = emailToKey(activeEmail)
                usersRef.child(key).addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        var showName = activeEmail.split("@")[0]
                        snapshot.child("name").value?.toString()?.let { showName = it }
                        setBusy(false)
                        DongflixToast.show(this@LoginActivity, "Halo, $showName")
                        goToMainActivity()
                    }

                    override fun onCancelled(error: DatabaseError) {
                        setBusy(false)
                        goToMainActivity()
                    }
                })
            }
    }

    private fun performRegister(
        nameVal: String,
        unameVal: String,
        emailVal: String,
        password: String,
        setBusy: (Boolean) -> Unit
    ) {
        mAuth.createUserWithEmailAndPassword(emailVal, password)
            .addOnCompleteListener(this) { task ->
                if (!task.isSuccessful) {
                    setBusy(false)
                    DongflixToast.show(this, task.exception?.message ?: "Gagal mendaftar")
                    return@addOnCompleteListener
                }

                val key = emailToKey(emailVal)
                val data = HashMap<String, Any>().apply {
                    put("email", emailVal)
                    put("name", nameVal)
                    put("username", unameVal)
                    put("bio", "Dongflix — Streaming Donghua Sub Indo")
                    put("exp", 100)
                    put("followersCount", 0)
                    put("followingCount", 0)
                    put("photoURL", "")
                    put("updatedAt", System.currentTimeMillis())
                }

                usersRef.child(key).setValue(data).addOnCompleteListener {
                    setBusy(false)
                    DongflixToast.show(this@LoginActivity, "Akun berhasil dibuat, selamat datang $nameVal")
                    goToMainActivity()
                }
            }
    }

    private fun goToMainActivity() {
        DongflixToast.dismissCurrent()
        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        })
        finish()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LoginFlowScreen(
    versionLabel: String,
    onCheckUsername: (String, (Boolean, Int, String, Color) -> Unit) -> Unit,
    onSubmitAuth: (Boolean, String, String, String, String, (Boolean) -> Unit) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0C10))
            .systemBarsPadding()
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                0 -> IntroSlide(versionLabel = versionLabel) {
                    scope.launch { pagerState.animateScrollToPage(1) }
                }
                1 -> NoticeSlide {
                    scope.launch { pagerState.animateScrollToPage(2) }
                }
                else -> AuthSlide(
                    onCheckUsername = onCheckUsername,
                    onSubmitAuth = onSubmitAuth
                )
            }
        }

        if (pagerState.currentPage < 2) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    repeat(3) { idx ->
                        val active = idx == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .width(if (active) 22.dp else 8.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(if (active) Color.White else Color(0xFF3F3F46))
                                .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (pagerState.currentPage == 0) "Lanjut" else "Masuk",
                        color = Color.Black,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun IntroSlide(versionLabel: String, onNext: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0C10))
            .padding(start = 24.dp, top = 26.dp, end = 24.dp, bottom = 126.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "01 / 03",
                color = Color(0xFFA1A1AA),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF141418))
                    .border(1.dp, Color(0xFF27272A), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = versionLabel,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = "Selamat datang di\nDongflix",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 32.sp
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Jelajahi, tonton, dan ikuti serial donghua & anime favoritmu dalam satu tampilan monokrom yang ringkas.",
            color = Color(0xFFA1A1AA),
            fontSize = 13.5.sp,
            lineHeight = 19.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(2.dp)
                .background(Color.White)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 22.dp, bottom = 12.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF111318))
                .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(24.dp))
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_splash_logo),
                contentDescription = "Dongflix Logo",
                modifier = Modifier.size(164.dp)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onNext)
            ) {
                Text(
                    text = "Geser untuk lanjut",
                    color = Color(0xFFE4E4E7),
                    fontSize = 12.5.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Color(0xFFE4E4E7),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun NoticeSlide(onNext: () -> Unit) {
    val points = listOf(
        "Dongflix menyediakan akses katalog dan pemutar untuk tautan video yang tersedia secara publik di internet. Kami tidak menyimpan maupun mengunggah berkas video di server aplikasi.",
        "Seluruh merek dagang dan materi milik pemilik resminya. Hubungi kontak resmi Dongflix untuk pertanyaan atau permintaan terkait konten.",
        "Dengan melanjutkan ke halaman masuk, kamu setuju menggunakan aplikasi ini secara wajar dan mematuhi ketentuan yang berlaku."
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0C10))
            .padding(start = 24.dp, top = 26.dp, end = 24.dp, bottom = 126.dp)
    ) {
        Text(
            text = "02 / 03",
            color = Color(0xFFA1A1AA),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .size(48.dp)
                .align(Alignment.CenterHorizontally)
                .clip(CircleShape)
                .background(Color(0xFF141418))
                .border(1.dp, Color(0xFF27272A), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Sebelum Memulai",
            color = Color.White,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF111318))
                .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            points.forEach { p ->
                Text(
                    text = p,
                    color = Color(0xFFD4D4D8),
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clickable(onClick = onNext),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Geser ke halaman masuk",
                color = Color(0xFFE4E4E7),
                fontSize = 12.5.sp
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = Color(0xFFE4E4E7),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun AuthSlide(
    onCheckUsername: (String, (Boolean, Int, String, Color) -> Unit) -> Unit,
    onSubmitAuth: (Boolean, String, String, String, String, (Boolean) -> Unit) -> Unit
) {
    var isRegisterMode by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var isPassVisible by remember { mutableStateOf(false) }

    var nameVal by remember { mutableStateOf("") }
    var usernameVal by remember { mutableStateOf("") }
    var accountVal by remember { mutableStateOf("") }
    var passwordVal by remember { mutableStateOf("") }

    var statusVisible by remember { mutableStateOf(false) }
    var statusType by remember { mutableIntStateOf(0) }
    var statusMsg by remember { mutableStateOf("") }
    var statusColor by remember { mutableStateOf(Color(0xFFA1A1AA)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0C10))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 36.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_splash_logo),
            contentDescription = "Dongflix",
            modifier = Modifier.size(46.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (isRegisterMode) "Buat akun tontonan\nyang cocok buatmu." else "Masuk ke dunia\ntontonanmu.",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 30.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (isRegisterMode) {
                "Simpan daftar tontonan, lanjutkan progres, dan ikut diskusi di Dongflix."
            } else {
                "Lanjutkan donghua dan anime favoritmu dengan pengalaman yang lebih personal."
            },
            color = Color(0xFFA1A1AA),
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Spacer(modifier = Modifier.height(20.dp))

        if (isRegisterMode) {
            MonoTextField(
                value = nameVal,
                onValueChange = { nameVal = it },
                hint = "Nama"
            )
            Spacer(modifier = Modifier.height(10.dp))
            MonoTextField(
                value = usernameVal,
                onValueChange = { next ->
                    usernameVal = next
                    onCheckUsername(next) { vis, type, msg, col ->
                        statusVisible = vis
                        statusType = type
                        statusMsg = msg
                        statusColor = col
                    }
                },
                hint = "Username"
            )
            if (statusVisible) {
                Row(
                    modifier = Modifier.padding(top = 6.dp, start = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (statusType > 0) {
                        val icon = when (statusType) {
                            2 -> Icons.Rounded.Check
                            3 -> Icons.Rounded.Close
                            else -> Icons.Rounded.Warning
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(text = statusMsg, color = statusColor, fontSize = 11.5.sp)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        MonoTextField(
            value = accountVal,
            onValueChange = { accountVal = it },
            hint = if (isRegisterMode) "Email" else "Username atau Email"
        )
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF111318))
                .border(1.dp, Color(0xFF27272A), RoundedCornerShape(16.dp))
                .padding(start = 16.dp, end = 46.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = passwordVal,
                onValueChange = { passwordVal = it },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                cursorBrush = SolidColor(Color.White),
                visualTransformation = if (isPassVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (passwordVal.isEmpty()) {
                        Text(text = "Kata Sandi", color = Color(0xFF71717A), fontSize = 14.sp)
                    }
                    inner()
                }
            )
            Icon(
                imageVector = if (isPassVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = null,
                tint = Color(0xFFA1A1AA),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 32.dp)
                    .size(20.dp)
                    .clickable { isPassVisible = !isPassVisible }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(enabled = !isBusy) {
                    onSubmitAuth(isRegisterMode, nameVal, usernameVal, accountVal, passwordVal) { busy ->
                        isBusy = busy
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    color = Color.Black,
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp
                )
            } else {
                Text(
                    text = if (isRegisterMode) "Daftar" else "Masuk",
                    color = Color.Black,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        val switchText = buildAnnotatedString {
            append(if (isRegisterMode) "Sudah punya akun? " else "Belum punya akun? ")
            withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                append(if (isRegisterMode) "Masuk" else "Daftar")
            }
        }
        Text(
            text = switchText,
            color = Color(0xFFA1A1AA),
            fontSize = 13.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clickable(enabled = !isBusy) { isRegisterMode = !isRegisterMode }
        )

        Spacer(modifier = Modifier.height(18.dp))

        val legalText = buildAnnotatedString {
            append("Dengan masuk atau mendaftar, kamu menyetujui ")
            withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) { append("Ketentuan Layanan") }
            append(", ")
            withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) { append("Kebijakan Privasi") }
            append(", dan ")
            withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) { append("Catatan Dongflix") }
            append(".")
        }
        Text(
            text = legalText,
            color = Color(0xFF71717A),
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            lineHeight = 15.sp,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun MonoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF111318))
            .border(1.dp, Color(0xFF27272A), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
            cursorBrush = SolidColor(Color.White),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(text = hint, color = Color(0xFF71717A), fontSize = 14.sp)
                }
                inner()
            }
        )
    }
}
