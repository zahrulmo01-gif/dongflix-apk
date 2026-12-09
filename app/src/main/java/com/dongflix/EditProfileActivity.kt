package com.dongflix

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Base64
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class EditProfileActivity : ComponentActivity() {

    companion object {
        private const val CLOUDINARY_CLOUD_NAME = "pqyvpk17"
        private const val CLOUDINARY_UPLOAD_PRESET = "dongflix"
        private const val CLOUDINARY_UPLOAD_URL =
            "https://api.cloudinary.com/v1_1/$CLOUDINARY_CLOUD_NAME/image/upload"
    }

    private data class FrameOption(
        val id: String,
        val name: String,
        val url: String
    )

    private lateinit var auth: FirebaseAuth
    private lateinit var db: DatabaseReference
    private var emailKey: String? = null
    private var currentPhotoUrl: String? = null
    private var currentFrameId: String? = null
    private var currentFrameName: String? = null

    private var initialName = ""
    private var initialUsername = ""
    private var initialBio = ""
    private var initialFrameId = ""

    private val frameOptions = mutableStateListOf<FrameOption>()
    private var frameListener: ValueEventListener? = null
    private val httpClient = OkHttpClient()
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.parseColor("#0B0C10")

        auth = FirebaseAuth.getInstance()
        val user = auth.currentUser
        if (user == null || user.email == null) {
            DongflixToast.show(this, "Sesi login berakhir")
            finish()
            return
        }

        emailKey = user.email!!.lowercase(Locale.ROOT).trim().replace(".", ",")
        db = FirebaseDatabase.getInstance(
            "https://donghu-91808-default-rtdb.asia-southeast1.firebasedatabase.app"
        ).reference

        setContent {
            EditProfileScreen()
        }
    }

    @Composable
    private fun EditProfileScreen() {
        val ctx = LocalContext.current

        var nameText by remember { mutableStateOf("") }
        var usernameText by remember { mutableStateOf("") }
        var bioText by remember { mutableStateOf("") }
        var photoUrlState by remember { mutableStateOf("") }
        var selectedFrameId by remember { mutableStateOf("") }
        var selectedFrameName by remember { mutableStateOf("") }

        var isLoaded by remember { mutableStateOf(false) }
        var isSaving by remember { mutableStateOf(false) }
        var isUploadingPhoto by remember { mutableStateOf(false) }
        var isCheckingUsername by remember { mutableStateOf(false) }
        var isUsernameValid by remember { mutableStateOf(true) }
        var usernameStatusText by remember { mutableStateOf("") }
        var usernameStatusType by remember { mutableStateOf("none") } // none, checking, ok, err

        var showFrameDialog by remember { mutableStateOf(false) }
        var cropBitmap by remember { mutableStateOf<Bitmap?>(null) }

        val usernameRunnableRef = remember { arrayOfNulls<Runnable>(1) }

        // Load user & frames once
        LaunchedEffect(emailKey) {
            val ek = emailKey ?: return@LaunchedEffect
            db.child("users").child(ek).addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        initialName = snapshot.child("name").getValue(String::class.java)
                            ?: snapshot.child("username").getValue(String::class.java) ?: ""
                        initialUsername = (snapshot.child("username").getValue(String::class.java) ?: "")
                            .lowercase(Locale.ROOT).trim()
                        initialBio = snapshot.child("bio").getValue(String::class.java) ?: ""
                        currentPhotoUrl = snapshot.child("photoURL").getValue(String::class.java) ?: ""
                        currentFrameId = snapshot.child("avatarFrame").getValue(String::class.java) ?: ""
                        currentFrameName = snapshot.child("avatarFrameName").getValue(String::class.java) ?: ""
                        initialFrameId = currentFrameId ?: ""

                        nameText = initialName
                        usernameText = initialUsername
                        bioText = initialBio
                        photoUrlState = currentPhotoUrl ?: ""
                        selectedFrameId = initialFrameId
                        selectedFrameName = currentFrameName ?: ""
                    }
                    isLoaded = true
                }

                override fun onCancelled(error: DatabaseError) {
                    isLoaded = true
                }
            })

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    frameOptions.clear()
                    frameOptions.add(FrameOption("", "Tanpa Bingkai", ""))
                    for (child in snapshot.children) {
                        val id = child.key ?: continue
                        val url = child.child("url").getValue(String::class.java)
                            ?: child.child("image").getValue(String::class.java)
                            ?: child.getValue(String::class.java) ?: continue
                        if (url.isNotBlank()) {
                            val fname = child.child("name").getValue(String::class.java) ?: id
                            frameOptions.add(FrameOption(id, fname, url))
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            }
            frameListener = listener
            db.child("avatar_frames").addValueEventListener(listener)
        }

        val galleryLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val uri: Uri? = result.data?.data
                if (uri != null) {
                    try {
                        val input: InputStream? = contentResolver.openInputStream(uri)
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeStream(input, null, opts)
                        input?.close()

                        var sampleSize = 1
                        val maxDim = max(opts.outWidth, opts.outHeight)
                        while (maxDim / sampleSize > 1600) sampleSize *= 2

                        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                        val input2 = contentResolver.openInputStream(uri)
                        val bmp = BitmapFactory.decodeStream(input2, null, decodeOpts)
                        input2?.close()
                        if (bmp != null) {
                            cropBitmap = bmp
                        } else {
                            DongflixToast.show(ctx, "Gagal memuat gambar")
                        }
                    } catch (e: Exception) {
                        DongflixToast.show(ctx, "Gagal membaca gambar: ${e.message}")
                    }
                }
            }
        }

        val hasChanges = remember(nameText, usernameText, bioText, selectedFrameId, isLoaded) {
            if (!isLoaded) false
            else {
                nameText.trim() != initialName ||
                    usernameText.trim().lowercase(Locale.ROOT) != initialUsername ||
                    bioText.trim() != initialBio ||
                    selectedFrameId != initialFrameId
            }
        }

        val canSave = hasChanges && isUsernameValid && !isCheckingUsername && !isSaving && !isUploadingPhoto

        val selectedFrameUrl = remember(selectedFrameId, frameOptions.size) {
            frameOptions.firstOrNull { it.id == selectedFrameId }?.url ?: ""
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0C10))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF151821))
                                .border(1.dp, Color(0x14FFFFFF), CircleShape)
                                .clickable { finish() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.ArrowBackIosNew,
                                contentDescription = "Kembali",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Edit Profil",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (canSave) Color(0xFF38BDF8) else Color(0xFF1A1E29))
                            .clickable(enabled = canSave) {
                                isSaving = true
                                val finalName = nameText.trim()
                                val finalUser = usernameText.trim().lowercase(Locale.ROOT)
                                val finalBio = bioText.trim()
                                if (finalName.isEmpty()) {
                                    DongflixToast.show(ctx, "Nama tampilan tidak boleh kosong")
                                    isSaving = false
                                    return@clickable
                                }
                                if (finalUser.length < 3) {
                                    DongflixToast.show(ctx, "Username minimal 3 karakter")
                                    isSaving = false
                                    return@clickable
                                }

                                val updates = HashMap<String, Any?>()
                                updates["name"] = finalName
                                updates["username"] = finalUser
                                updates["bio"] = finalBio
                                updates["avatarFrame"] = selectedFrameId.ifEmpty { null }
                                updates["avatarFrameName"] = selectedFrameName.ifEmpty { null }

                                db.child("users").child(emailKey!!).updateChildren(updates)
                                    .addOnSuccessListener {
                                        isSaving = false
                                        DongflixToast.show(ctx, "Profil berhasil diperbarui!")
                                        setResult(Activity.RESULT_OK)
                                        finish()
                                    }
                                    .addOnFailureListener { err ->
                                        isSaving = false
                                        DongflixToast.show(ctx, "Gagal menyimpan: ${err.message}")
                                    }
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = Color(0xFF0B0C10),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = "Simpan",
                                color = if (canSave) Color(0xFF0B0C10) else Color(0xFF64748B),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0x10FFFFFF), thickness = 1.dp)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Avatar preview + edit badge
                    Box(
                        modifier = Modifier.size(116.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            factory = { context ->
                                AvatarDecorationView(context, 92, false)
                            },
                            update = { view ->
                                view.bind(
                                    photoUrlState.ifEmpty { null },
                                    nameText.ifEmpty { "Pengguna" },
                                    selectedFrameUrl.ifEmpty { null },
                                    1.0f,
                                    0f,
                                    0f
                                )
                            },
                            modifier = Modifier.size(116.dp)
                        )

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF38BDF8))
                                .border(2.dp, Color(0xFF0B0C10), CircleShape)
                                .clickable(enabled = !isUploadingPhoto) {
                                    val intent = Intent(Intent.ACTION_PICK)
                                    intent.type = "image/*"
                                    galleryLauncher.launch(intent)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isUploadingPhoto) {
                                CircularProgressIndicator(
                                    color = Color(0xFF0B0C10),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.CameraAlt,
                                    contentDescription = "Ubah Foto",
                                    tint = Color(0xFF0B0C10),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isUploadingPhoto) "Mengunggah foto profil..." else "Ketuk ikon kamera untuk ganti foto",
                        color = Color(0xFF8E95A5),
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Frame picker card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF141720))
                            .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(14.dp))
                            .clickable { showFrameDialog = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bingkai Avatar",
                                color = Color(0xFF8E95A5),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = selectedFrameName.ifEmpty { "Tanpa Bingkai" },
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Pilih >",
                            color = Color(0xFF38BDF8),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Name field
                    EditFieldCard(
                        label = "Nama Tampilan",
                        value = nameText,
                        placeholder = "Masukkan nama tampilan...",
                        singleLine = true,
                        onValueChange = { nameText = it }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Username field
                    EditFieldCard(
                        label = "Username",
                        value = usernameText,
                        placeholder = "username_unik",
                        singleLine = true,
                        prefix = "@",
                        onValueChange = { raw ->
                            val clean = raw.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_.]"), "")
                            usernameText = clean
                            usernameRunnableRef[0]?.let { mainHandler.removeCallbacks(it) }

                            if (clean == initialUsername && clean.length >= 3) {
                                isUsernameValid = true
                                isCheckingUsername = false
                                usernameStatusText = ""
                                usernameStatusType = "none"
                            } else if (clean.length < 3 || clean.length > 20 || !clean.matches(Regex("^[a-z0-9_.]{3,20}$"))) {
                                isUsernameValid = false
                                isCheckingUsername = false
                                usernameStatusText = "3-20 karakter (huruf kecil, angka, _ atau .)"
                                usernameStatusType = "err"
                            } else {
                                isCheckingUsername = true
                                isUsernameValid = false
                                usernameStatusText = "Memeriksa ketersediaan..."
                                usernameStatusType = "checking"
                                val r = Runnable {
                                    db.child("users").orderByChild("username").equalTo(clean).limitToFirst(1)
                                        .addListenerForSingleValueEvent(object : ValueEventListener {
                                            override fun onDataChange(snapshot: DataSnapshot) {
                                                isCheckingUsername = false
                                                var takenByOther = false
                                                if (snapshot.exists()) {
                                                    for (c in snapshot.children) {
                                                        if (c.key != emailKey) {
                                                            takenByOther = true
                                                            break
                                                        }
                                                    }
                                                }
                                                if (takenByOther) {
                                                    isUsernameValid = false
                                                    usernameStatusText = "Username sudah digunakan"
                                                    usernameStatusType = "err"
                                                } else {
                                                    isUsernameValid = true
                                                    usernameStatusText = "Username tersedia"
                                                    usernameStatusType = "ok"
                                                }
                                            }

                                            override fun onCancelled(error: DatabaseError) {
                                                isCheckingUsername = false
                                                isUsernameValid = true
                                                usernameStatusText = ""
                                                usernameStatusType = "none"
                                            }
                                        })
                                }
                                usernameRunnableRef[0] = r
                                mainHandler.postDelayed(r, 320)
                            }
                        }
                    )

                    if (usernameStatusType != "none") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = usernameStatusText,
                            color = when (usernameStatusType) {
                                "ok" -> Color(0xFF22C55E)
                                "err" -> Color(0xFFEF4444)
                                else -> Color(0xFF38BDF8)
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Bio field
                    EditFieldCard(
                        label = "Bio Singkat",
                        value = bioText,
                        placeholder = "Ceritakan sedikit tentang dirimu...",
                        singleLine = false,
                        minHeight = 96,
                        onValueChange = { if (it.length <= 160) bioText = it }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${bioText.length}/160",
                        color = Color(0xFF64748B),
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }

        if (showFrameDialog) {
            Dialog(
                onDismissRequest = { showFrameDialog = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF141720))
                        .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pilih Bingkai Avatar",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { showFrameDialog = false },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color(0xFF94A3B8))
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Column(
                            modifier = Modifier
                                .heightIn(max = 380.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            frameOptions.forEach { opt ->
                                val isSel = opt.id == selectedFrameId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSel) Color(0x2238BDF8) else Color(0xFF0E1017))
                                        .border(
                                            1.dp,
                                            if (isSel) Color(0xFF38BDF8) else Color(0x12FFFFFF),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            selectedFrameId = opt.id
                                            selectedFrameName = opt.name
                                            showFrameDialog = false
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AndroidView(
                                        factory = { c -> AvatarDecorationView(c, 40, false) },
                                        update = { v ->
                                            v.bind(
                                                photoUrlState.ifEmpty { null },
                                                nameText.ifEmpty { "U" },
                                                opt.url.ifEmpty { null },
                                                1.0f,
                                                0f,
                                                0f
                                            )
                                        },
                                        modifier = Modifier.size(50.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = opt.name,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSel) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Dipilih",
                                            tint = Color(0xFF38BDF8),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val currentCrop = cropBitmap
        if (currentCrop != null) {
            var cropViewRef by remember { mutableStateOf<CircleCropView?>(null) }
            Dialog(
                onDismissRequest = { cropBitmap = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF07080C))
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { cropBitmap = null }) {
                            Text("Batal", color = Color(0xFF94A3B8), fontSize = 14.sp)
                        }
                        Text(
                            text = "Sesuaikan Foto",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = {
                            val cropped = cropViewRef?.getCroppedCircleBitmap(512)
                            cropBitmap = null
                            if (cropped != null) {
                                isUploadingPhoto = true
                                uploadCroppedAvatar(cropped) { uploadedUrl ->
                                    isUploadingPhoto = false
                                    if (!uploadedUrl.isNullOrEmpty()) {
                                        currentPhotoUrl = uploadedUrl
                                        photoUrlState = uploadedUrl
                                        db.child("users").child(emailKey!!).child("photoURL").setValue(uploadedUrl)
                                        DongflixToast.show(ctx, "Foto profil diperbarui!")
                                    } else {
                                        DongflixToast.show(ctx, "Gagal mengunggah foto")
                                    }
                                }
                            }
                        }) {
                            Text("Gunakan", color = Color(0xFF38BDF8), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        AndroidView(
                            factory = { context ->
                                CircleCropView(context, currentCrop).also { cropViewRef = it }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Text(
                        text = "Geser dan cubit untuk memperbesar/memperkecil",
                        color = Color(0xFF8E95A5),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(vertical = 16.dp)
                    )
                }
            }
        }
    }

    @Composable
    private fun EditFieldCard(
        label: String,
        value: String,
        placeholder: String,
        singleLine: Boolean,
        minHeight: Int = 46,
        prefix: String = "",
        onValueChange: (String) -> Unit
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                color = Color(0xFF8E95A5),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF141720))
                    .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
                ) {
                    if (prefix.isNotEmpty()) {
                        Text(
                            text = prefix,
                            color = Color(0xFF38BDF8),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                color = Color(0xFF525A6B),
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = onValueChange,
                            singleLine = singleLine,
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 14.sp
                            ),
                            cursorBrush = SolidColor(Color(0xFF38BDF8)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    private fun uploadCroppedAvatar(bitmap: Bitmap, callback: (String?) -> Unit) {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, baos)
        val bytes = baos.toByteArray()

        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "file",
                "avatar_${System.currentTimeMillis()}.jpg",
                RequestBody.create("image/jpeg".toMediaTypeOrNull(), bytes)
            )
            .addFormDataPart("upload_preset", CLOUDINARY_UPLOAD_PRESET)
            .build()

        val req = Request.Builder()
            .url(CLOUDINARY_UPLOAD_URL)
            .post(body)
            .build()

        httpClient.newCall(req).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                mainHandler.post { callback(null) }
            }

            override fun onResponse(call: Call, response: Response) {
                val respStr = response.body?.string() ?: ""
                val url = try {
                    JSONObject(respStr).optString("secure_url", "")
                } catch (_: Exception) {
                    ""
                }
                mainHandler.post {
                    callback(url.ifEmpty { null })
                }
            }
        })
    }

    override fun onDestroy() {
        super.onDestroy()
        frameListener?.let { db.child("avatar_frames").removeEventListener(it) }
    }

    private class CircleCropView(
        context: android.content.Context,
        private val sourceBitmap: Bitmap
    ) : View(context) {

        private val imgMatrix = Matrix()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#B3000000")
            style = Paint.Style.FILL
        }
        private val circleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        private val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }

        private var initialized = false
        private var lastX = 0f
        private var lastY = 0f
        private var activePointerId = MotionEvent.INVALID_POINTER_ID
        private var currentScale = 1f
        private var minScale = 1f
        private val maxScale = 6f

        private val scaleDetector = ScaleGestureDetector(
            context,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    val factor = detector.scaleFactor
                    val target = (currentScale * factor).coerceIn(minScale, maxScale)
                    val delta = target / currentScale
                    currentScale = target
                    imgMatrix.postScale(delta, delta, detector.focusX, detector.focusY)
                    constrainMatrix()
                    invalidate()
                    return true
                }
            }
        )

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            if (w > 0 && h > 0 && !initialized) {
                initialized = true
                val radius = min(w, h) * 0.38f
                val diameter = radius * 2f
                val sx = diameter / sourceBitmap.width.toFloat()
                val sy = diameter / sourceBitmap.height.toFloat()
                minScale = max(sx, sy)
                currentScale = minScale
                imgMatrix.reset()
                imgMatrix.postScale(currentScale, currentScale)
                val scaledW = sourceBitmap.width * currentScale
                val scaledH = sourceBitmap.height * currentScale
                imgMatrix.postTranslate((w - scaledW) / 2f, (h - scaledH) / 2f)
            }
        }

        private fun constrainMatrix() {
            val w = width.toFloat()
            val h = height.toFloat()
            val radius = min(w, h) * 0.38f
            val cx = w / 2f
            val cy = h / 2f
            val vals = FloatArray(9)
            imgMatrix.getValues(vals)
            val tx = vals[Matrix.MTRANS_X]
            val ty = vals[Matrix.MTRANS_Y]
            val sw = sourceBitmap.width * vals[Matrix.MSCALE_X]
            val sh = sourceBitmap.height * vals[Matrix.MSCALE_Y]

            var dx = 0f
            var dy = 0f
            val leftBound = cx - radius
            val rightBound = cx + radius
            val topBound = cy - radius
            val bottomBound = cy + radius

            if (tx > leftBound) dx = leftBound - tx
            else if (tx + sw < rightBound) dx = rightBound - (tx + sw)

            if (ty > topBound) dy = topBound - ty
            else if (ty + sh < bottomBound) dy = bottomBound - (ty + sh)

            imgMatrix.postTranslate(dx, dy)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawBitmap(sourceBitmap, imgMatrix, paint)
            val layer = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayPaint)
            val cx = width / 2f
            val cy = height / 2f
            val radius = min(width, height) * 0.38f
            canvas.drawCircle(cx, cy, radius, clearPaint)
            canvas.restoreToCount(layer)
            canvas.drawCircle(cx, cy, radius, circleStrokePaint)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            scaleDetector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastX = event.x
                    lastY = event.y
                    activePointerId = event.getPointerId(0)
                }
                MotionEvent.ACTION_MOVE -> {
                    val idx = event.findPointerIndex(activePointerId)
                    if (idx != -1 && !scaleDetector.isInProgress) {
                        val x = event.getX(idx)
                        val y = event.getY(idx)
                        imgMatrix.postTranslate(x - lastX, y - lastY)
                        constrainMatrix()
                        invalidate()
                        lastX = x
                        lastY = y
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    activePointerId = MotionEvent.INVALID_POINTER_ID
                }
                MotionEvent.ACTION_POINTER_UP -> {
                    val pIdx = event.actionIndex
                    val pId = event.getPointerId(pIdx)
                    if (pId == activePointerId) {
                        val newIdx = if (pIdx == 0) 1 else 0
                        lastX = event.getX(newIdx)
                        lastY = event.getY(newIdx)
                        activePointerId = event.getPointerId(newIdx)
                    }
                }
            }
            return true
        }

        fun getCroppedCircleBitmap(outputSize: Int): Bitmap {
            val out = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val cx = width / 2f
            val cy = height / 2f
            val radius = min(width, height) * 0.38f
            val scaleToOut = outputSize / (radius * 2f)

            val cropMatrix = Matrix(imgMatrix)
            cropMatrix.postTranslate(-(cx - radius), -(cy - radius))
            cropMatrix.postScale(scaleToOut, scaleToOut)

            val clipPath = Path().apply {
                addCircle(outputSize / 2f, outputSize / 2f, outputSize / 2f, Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            canvas.drawBitmap(sourceBitmap, cropMatrix, paint)
            return out
        }
    }
}
