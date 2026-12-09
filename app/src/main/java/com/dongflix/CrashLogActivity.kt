package com.dongflix

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth

class CrashLogActivity : ComponentActivity() {

    companion object {
        const val EXTRA_CRASH_LOG = "extra_crash_log"
        private const val MAX_TELEGRAM_MSG_LEN = 3800
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.statusBarColor = AndroidColor.parseColor("#0B0C10")
            window.navigationBarColor = AndroidColor.parseColor("#0B0C10")
        }

        val rawLog = intent?.getStringExtra(EXTRA_CRASH_LOG)?.trim().orEmpty().ifEmpty {
            "Tidak ada detail stack trace yang tersimpan."
        }
        val crashLogText = buildFormattedCrashReport(rawLog)

        setContent {
            var isSending by remember { mutableStateOf(false) }
            var reportLabel by remember { mutableStateOf("Laporkan Error") }

            CrashLogScreen(
                crashLogText = crashLogText,
                isSending = isSending,
                reportLabel = reportLabel,
                onReportClick = {
                    if (isSending) return@CrashLogScreen
                    isSending = true
                    reportLabel = "Mengirim Error..."
                    Toast.makeText(this, "Mengirim laporan error...", Toast.LENGTH_SHORT).show()

                    var payloadBody = "LAPORAN ERROR APLIKASI DONGFLIX\n\n$crashLogText"
                    if (payloadBody.length > MAX_TELEGRAM_MSG_LEN) {
                        payloadBody = payloadBody.substring(0, MAX_TELEGRAM_MSG_LEN) + "\n\n...(terpotong)"
                    }
                    TelegramReportHelper.sendMessage(this, payloadBody) { success ->
                        isSending = false
                        if (!isFinishing && !isDestroyed) {
                            reportLabel = if (success) "Terkirim - Kirim Ulang" else "Laporkan Error"
                            Toast.makeText(
                                this@CrashLogActivity,
                                if (success) "Laporan error berhasil dikirim ke Telegram" else "Gagal mengirim laporan error",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                onCopyClick = { copyCrashLogToClipboard(crashLogText) },
                onRestartClick = { restartAppSafely() },
                onCloseClick = { finishAffinity() }
            )
        }
    }

    private fun getUserEmailSafe(): String {
        return try {
            val email = FirebaseAuth.getInstance().currentUser?.email?.trim()
            if (!email.isNullOrEmpty()) email else "Anonim / Belum Login"
        } catch (_: Throwable) {
            "Anonim / Belum Login"
        }
    }

    private fun buildFormattedCrashReport(stackTrace: String): String {
        var verName = "unknown"
        try {
            val pi = packageManager.getPackageInfo(packageName, 0)
            if (pi?.versionName != null) verName = pi.versionName
        } catch (_: Throwable) {
        }

        return "Package : $packageName\n" +
            "Version : $verName\n" +
            "User    : ${getUserEmailSafe()}\n" +
            "Device  : ${Build.MANUFACTURER} ${Build.MODEL}\n" +
            "Android : ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\n" +
            "----------------------------------------\n" +
            stackTrace
    }

    private fun copyCrashLogToClipboard(crashLogText: String) {
        try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Dongflix Crash Log", crashLogText))
            Toast.makeText(this, "Log error berhasil disalin", Toast.LENGTH_SHORT).show()
        } catch (_: Throwable) {
            Toast.makeText(this, "Gagal menyalin log", Toast.LENGTH_SHORT).show()
        }
    }

    private fun restartAppSafely() {
        try {
            packageManager.getLaunchIntentForPackage(packageName)?.let { launch ->
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                startActivity(launch)
            }
        } catch (_: Throwable) {
        }
        finish()
        Process.killProcess(Process.myPid())
    }
}

@Composable
private fun CrashLogScreen(
    crashLogText: String,
    isSending: Boolean,
    reportLabel: String,
    onReportClick: () -> Unit,
    onCopyClick: () -> Unit,
    onRestartClick: () -> Unit,
    onCloseClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0C10))
            .systemBarsPadding()
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(100.dp))
                .background(Color(0x24F87171))
                .border(1.dp, Color(0x55F87171), RoundedCornerShape(100.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = "APLIKASI MENGALAMI FORCE CLOSE",
                color = Color(0xFFF87171),
                fontSize = 10.5.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(text = "Laporan Error Aplikasi", color = Color.White, fontSize = 21.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Salin atau laporkan log error di bawah untuk melacak penyebab crash.",
            color = Color(0xFF94A3B8),
            fontSize = 12.5.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0B0C10))
                .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(18.dp))
        ) {
            SelectionContainer {
                Text(
                    text = crashLogText,
                    color = Color(0xFFE2E8F0),
                    fontSize = 11.5.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 16.sp,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .alpha(if (isSending) 0.6f else 1f)
                .clip(RoundedCornerShape(100.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFFDC2626), Color(0xFFB91C1C))))
                .clickable(enabled = !isSending, onClick = onReportClick),
            contentAlignment = Alignment.Center
        ) {
            Text(text = reportLabel, color = Color.White, fontSize = 14.sp)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF2563EB), Color(0xFF0284C7))))
                .clickable(onClick = onCopyClick),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "Salin Log Error", color = Color.White, fontSize = 14.sp)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(Color(0xFF12141A))
                    .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(100.dp))
                    .clickable(onClick = onRestartClick),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "Buka Ulang", color = Color.White, fontSize = 13.5.sp)
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .weight(0.75f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(Color(0xFF12141A))
                    .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(100.dp))
                    .clickable(onClick = onCloseClick),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "Tutup", color = Color(0xFF94A3B8), fontSize = 13.5.sp)
            }
        }
    }
}
