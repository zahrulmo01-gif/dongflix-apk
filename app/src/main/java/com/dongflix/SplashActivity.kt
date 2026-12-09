package com.dongflix

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : ComponentActivity() {

    private val handler = Handler(Looper.getMainLooper())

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

        val isOnline = isNetworkAvailable()
        val appIconId = resources.getIdentifier("ic_launcher", "mipmap", packageName)
        val outfitFamily = FontFamily(loadOutfitTypeface())
        val versionText = resolveAppVersionText()
        val statusText = if (isOnline) "Menyiapkan aplikasi..." else "Mode offline - memuat unduhan..."

        setContent {
            SplashScreen(
                iconResId = appIconId,
                statusText = statusText,
                versionText = versionText,
                fontFamily = outfitFamily
            )
        }

        handler.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed
            if (!isOnline) {
                val offlineIntent = Intent(this@SplashActivity, MainActivity::class.java).apply {
                    putExtra("offline_mode", true)
                }
                startActivity(offlineIntent)
                overridePendingTransition(android.R.anim.fade_in, 0)
                finish()
                return@postDelayed
            }
            val user = FirebaseAuth.getInstance().currentUser
            val next = Intent(
                this@SplashActivity,
                if (user != null) MainActivity::class.java else LoginActivity::class.java
            )
            startActivity(next)
            overridePendingTransition(android.R.anim.fade_in, 0)
            finish()
        }, 1200L)
    }

    private fun isNetworkAvailable(): Boolean {
        return try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val caps = cm.getNetworkCapabilities(cm.activeNetwork)
                caps != null && (
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                    )
            } else {
                @Suppress("DEPRECATION")
                val info = cm.activeNetworkInfo
                @Suppress("DEPRECATION")
                info != null && info.isConnected
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveAppVersionText(): String {
        return try {
            val info = packageManager.getPackageInfo(packageName, 0)
            val vName = info.versionName ?: "6.0"
            @Suppress("DEPRECATION")
            val vCode = info.versionCode
            "V$vName ($vCode)"
        } catch (_: Exception) {
            "V6.0"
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

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}

@Composable
private fun SplashScreen(
    iconResId: Int,
    statusText: String,
    versionText: String,
    fontFamily: FontFamily
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0C10))
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (iconResId > 0) {
                Image(
                    painter = painterResource(id = iconResId),
                    contentDescription = "Dongflix",
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
                Spacer(modifier = Modifier.height(14.dp))
            }
            Text(
                text = "Dongflix",
                color = Color.White,
                fontSize = 24.sp,
                fontFamily = fontFamily
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = statusText,
                color = Color(0xFF94A3B8),
                fontSize = 13.sp,
                fontFamily = fontFamily
            )
        }

        Text(
            text = versionText,
            color = Color(0xFF64748B),
            fontSize = 12.sp,
            fontFamily = fontFamily,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
        )
    }
}
