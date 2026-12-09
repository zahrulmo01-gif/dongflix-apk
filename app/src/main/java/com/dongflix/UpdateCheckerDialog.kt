package com.dongflix

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.*
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.*
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.*
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

object UpdateCheckerDialog {

    const val DEFAULT_RAW_UPDATE_URL =
        "https://raw.githubusercontent.com/zahrulmo01-gif/dongflixapk/main/update-apk.json"

    private val IO_EXECUTOR = Executors.newCachedThreadPool()
    private val MAIN_HANDLER = Handler(Looper.getMainLooper())
    private var activeDialog: Dialog? = null
    private var activeChangelogDialog: Dialog? = null
    private var rocketAnimatorSet: AnimatorSet? = null
    private var lastDownloadedApkFile: File? = null
    private var lastDownloadedVersion = ""

    class UpdateInfo {
        var version = ""
        var updateRaw = ""
        var closedl = false
        var directUpdate = false
        var linkup = ""
    }

    @JvmStatic
    fun getAppVersionName(ctx: Context?): String {
        if (ctx == null) return "1.0.0"
        return try {
            val v = ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
            if (v.isNullOrEmpty()) "1.0.0" else v
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    @JvmStatic
    fun checkForUpdate(activity: Activity?) {
        checkForUpdate(activity, DEFAULT_RAW_UPDATE_URL, false, false)
    }

    @JvmStatic
    fun checkManualForUpdate(activity: Activity?) {
        checkForUpdate(activity, DEFAULT_RAW_UPDATE_URL, false, true)
    }

    @JvmStatic
    @JvmOverloads
    fun checkForUpdate(
        activity: Activity?,
        rawUrl: String?,
        forceShowForTest: Boolean,
        showStatusToast: Boolean = false
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) return
        var targetUrl = if (rawUrl.isNullOrBlank()) DEFAULT_RAW_UPDATE_URL else rawUrl.trim()
        if (forceShowForTest) {
            targetUrl = appendCacheBuster(targetUrl)
        }
        val finalUrl = targetUrl
        IO_EXECUTOR.execute {
            try {
                val rawJson = fetchTextFromUrl(finalUrl)
                val info = parseUpdateJson(rawJson)
                MAIN_HANDLER.post {
                    if (activity.isFinishing || activity.isDestroyed) return@post
                    if (info == null) {
                        if (forceShowForTest || showStatusToast) {
                            DongflixToast.show(activity, "Data update tidak valid")
                        }
                        return@post
                    }
                    val currentVersion = getAppVersionName(activity)
                    if (forceShowForTest || isRemoteVersionNewer(info.version, currentVersion)) {
                        showDialog(activity, info, forceShowForTest)
                    } else if (showStatusToast) {
                        DongflixToast.show(activity, "Aplikasi sudah versi terbaru ($currentVersion)")
                    }
                }
            } catch (e: Exception) {
                MAIN_HANDLER.post {
                    if (activity.isFinishing || activity.isDestroyed) return@post
                    if (forceShowForTest) {
                        DongflixToast.show(activity, "Gagal mengambil raw GitHub: ${e.message}")
                    } else if (showStatusToast) {
                        DongflixToast.show(activity, "Gagal memeriksa pembaruan")
                    }
                }
            }
        }
    }

    @JvmStatic
    fun showTestDialog(activity: Activity?, rawUrl: String?) {
        checkForUpdate(activity, rawUrl, true, false)
    }

    @JvmStatic
    fun showBottomSheet(
        activity: Activity?,
        version: String?,
        updateText: String?,
        closedlStr: String?,
        directUpdateStr: String?,
        linkupUrl: String?,
        isTestMode: Boolean
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) return
        val info = UpdateInfo().apply {
            this.version = version?.trim() ?: ""
            this.updateRaw = updateText ?: ""
            val closeNorm = closedlStr?.trim()?.lowercase(Locale.US) ?: "false"
            this.closedl = "true" == closeNorm
            val directNorm = directUpdateStr?.trim()?.lowercase(Locale.US) ?: "false"
            this.directUpdate = "true" == directNorm
            this.linkup = linkupUrl?.trim() ?: ""
        }
        showDialog(activity, info, isTestMode)
    }

    private fun appendCacheBuster(url: String): String {
        val sep = if (url.contains("?")) "&" else "?"
        return "$url${sep}t=${System.currentTimeMillis()}"
    }

    private fun fetchTextFromUrl(rawUrl: String): String {
        var conn: HttpURLConnection? = null
        var reader: BufferedReader? = null
        try {
            val url = URL(rawUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 15000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "Dongflix-Updater")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                ?: throw Exception("HTTP $code")
            reader = BufferedReader(InputStreamReader(stream, "UTF-8"))
            val sb = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                sb.append(line).append('\n')
            }
            if (code !in 200..299) throw Exception("HTTP $code")
            return sb.toString()
        } finally {
            try { reader?.close() } catch (_: Exception) {}
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    private fun parseUpdateJson(rawText: String?): UpdateInfo? {
        if (rawText == null) return null
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return null
        val obj: JSONObject = if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            if (arr.length() == 0) return null
            arr.getJSONObject(0)
        } else {
            JSONObject(trimmed)
        }
        return UpdateInfo().apply {
            version = obj.optString("version", "").trim()
            updateRaw = obj.optString("update", "")
            val closeRaw = obj.optString("closedl", "false").trim().lowercase(Locale.US)
            closedl = "true" == closeRaw
            val directRaw = obj.optString("direct_update", obj.optString("directUpdate", "false")).trim().lowercase(Locale.US)
            directUpdate = "true" == directRaw
            linkup = obj.optString("linkup", obj.optString("url", "")).trim()
        }
    }

    private fun isRemoteVersionNewer(remoteVer: String, currentVer: String): Boolean {
        if (remoteVer.isEmpty()) return false
        if (currentVer.isEmpty()) return true
        val rParts = remoteVer.replace(Regex("[^0-9.]"), "").split(".")
        val cParts = currentVer.replace(Regex("[^0-9.]"), "").split(".")
        val len = maxOf(rParts.size, cParts.size)
        for (i in 0 until len) {
            val r = rParts.getOrNull(i)?.toIntOrNull() ?: 0
            val c = cParts.getOrNull(i)?.toIntOrNull() ?: 0
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun hasChangelogContent(info: UpdateInfo?): Boolean {
        if (info == null) return false
        return parseUpdateBullets(info.updateRaw).isNotEmpty()
    }

    private fun parseUpdateBullets(raw: String?): List<String> {
        val list = ArrayList<String>()
        if (raw.isNullOrBlank()) return list
        val normalized = raw.replace("\r\n", "\n")
        val parts = normalized.split(Regex(",\\s*Butir\\s+"))
        for (part in parts) {
            var cleaned = part.trim()
            if (cleaned.endsWith(",")) cleaned = cleaned.substring(0, cleaned.length - 1).trim()
            if (cleaned.startsWith("Butir ")) cleaned = cleaned.substring(6).trim()
            if (cleaned.isNotEmpty()) list.add(cleaned)
        }
        return list
    }

    private fun resolveFont(ctx: Context): Typeface {
        val candidates = arrayOf(
            "fonts/outfit_regular.ttf",
            "fonts/outfit_medium.ttf",
            "fonts/outfit.ttf",
            "fonts/Outfit-Regular.ttf",
            "fonts/productsans_reg.ttf"
        )
        for (path in candidates) {
            try {
                return Typeface.createFromAsset(ctx.assets, path)
            } catch (_: Exception) {
            }
        }
        return Typeface.DEFAULT
    }

    private fun createRocketDrawable(): Drawable {
        return object : Drawable() {
            private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.WHITE
            }
            private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.parseColor("#2563EB")
            }
            private val flamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.parseColor("#38BDF8")
            }

            override fun draw(canvas: Canvas) {
                val b = RectF(bounds)
                val cx = b.centerX()
                val cy = b.centerY()
                val s = minOf(b.width(), b.height()) / 64f

                canvas.save()
                canvas.translate(cx, cy)
                canvas.scale(s, s)
                canvas.rotate(45f)

                val hull = Path().apply {
                    moveTo(0f, -22f)
                    cubicTo(9f, -12f, 10f, 3f, 7f, 12f)
                    lineTo(-7f, 12f)
                    cubicTo(-10f, 3f, -9f, -12f, 0f, -22f)
                    close()
                }
                canvas.drawPath(hull, bodyPaint)

                val leftFin = Path().apply {
                    moveTo(-7f, 4f); lineTo(-14f, 13f); lineTo(-6f, 12f); close()
                }
                canvas.drawPath(leftFin, accentPaint)

                val rightFin = Path().apply {
                    moveTo(7f, 4f); lineTo(14f, 13f); lineTo(6f, 12f); close()
                }
                canvas.drawPath(rightFin, accentPaint)

                canvas.drawCircle(0f, -5f, 3.8f, accentPaint)

                val flame = Path().apply {
                    moveTo(-4f, 13f); lineTo(0f, 23f); lineTo(4f, 13f); close()
                }
                canvas.drawPath(flame, flamePaint)
                canvas.restore()
            }

            override fun setAlpha(alpha: Int) {
                bodyPaint.alpha = alpha; accentPaint.alpha = alpha; flamePaint.alpha = alpha
            }

            override fun setColorFilter(colorFilter: ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
        }
    }

    private fun createDownloadArrowDrawable(): Drawable {
        return object : Drawable() {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }

            override fun draw(canvas: Canvas) {
                val b = RectF(bounds)
                val w = b.width()
                val h = b.height()
                paint.strokeWidth = maxOf(2f, w * 0.11f)
                val cx = b.centerX()
                val topY = b.top + h * 0.20f
                val midBottomY = b.top + h * 0.62f
                val headSpread = w * 0.22f

                canvas.drawLine(cx, topY, cx, midBottomY, paint)
                canvas.drawLine(cx - headSpread, midBottomY - headSpread * 0.8f, cx, midBottomY, paint)
                canvas.drawLine(cx + headSpread, midBottomY - headSpread * 0.8f, cx, midBottomY, paint)
                val baseY = b.top + h * 0.82f
                canvas.drawLine(b.left + w * 0.22f, baseY, b.right - w * 0.22f, baseY, paint)
            }

            override fun setAlpha(alpha: Int) { paint.alpha = alpha }
            override fun setColorFilter(colorFilter: ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
        }
    }

    private fun startRocketAnimation(target: View?, d: Float) {
        stopRocketAnimation()
        if (target == null) return
        val moveY = ObjectAnimator.ofFloat(target, View.TRANSLATION_Y, -6f * d, 6f * d).apply {
            duration = 1400; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
        }
        val scaleX = ObjectAnimator.ofFloat(target, View.SCALE_X, 0.96f, 1.04f).apply {
            duration = 1400; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
        }
        val scaleY = ObjectAnimator.ofFloat(target, View.SCALE_Y, 0.96f, 1.04f).apply {
            duration = 1400; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
        }
        rocketAnimatorSet = AnimatorSet().apply {
            playTogether(moveY, scaleX, scaleY)
            start()
        }
    }

    private fun stopRocketAnimation() {
        rocketAnimatorSet?.let {
            try { it.cancel() } catch (_: Exception) {}
            rocketAnimatorSet = null
        }
    }

    private fun showDialog(activity: Activity, info: UpdateInfo, isTestMode: Boolean) {
        dismissActiveDialog()
        val d = activity.resources.displayMetrics.density
        val tf = resolveFont(activity)

        val canClose = !info.closedl
        val dialog = Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen).apply {
            setCancelable(canClose)
            setCanceledOnTouchOutside(canClose)
            setOnDismissListener { stopRocketAnimation() }
        }

        val screenRoot = FrameLayout(activity).apply {
            setBackgroundColor(Color.parseColor("#0B0C10"))
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }

        val contentCol = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((26 * d).toInt(), (36 * d).toInt(), (26 * d).toInt(), (36 * d).toInt())
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }

        val holderSz = (112 * d).toInt()
        val rocketHolder = FrameLayout(activity).apply {
            layoutParams = LinearLayout.LayoutParams(holderSz, holderSz).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = (32 * d).toInt()
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#111318"))
                setStroke(maxOf(1, (1 * d).toInt()), Color.parseColor("#2638BDF8"))
            }
        }
        val rSz = (68 * d).toInt()
        val ivRocket = ImageView(activity).apply {
            layoutParams = FrameLayout.LayoutParams(rSz, rSz, Gravity.CENTER)
            setImageDrawable(createRocketDrawable())
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        rocketHolder.addView(ivRocket)
        contentCol.addView(rocketHolder)
        startRocketAnimation(rocketHolder, d)

        val verStr = if (info.version.isEmpty()) "Terbaru" else "Versi ${info.version}"
        val tvVersion = TextView(activity).apply {
            text = (if (isTestMode) "Uji Coba • " else "") + verStr
            setTextColor(Color.parseColor("#38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(tf, Typeface.NORMAL)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = (8 * d).toInt()
            }
        }
        contentCol.addView(tvVersion)

        val tvTitle = TextView(activity).apply {
            text = "Pembaruan\nAplikasi\nTersedia"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 32f)
            setTypeface(tf, Typeface.NORMAL)
            setLineSpacing(2 * d, 1.05f)
        }
        contentCol.addView(tvTitle)

        val tvDesc = TextView(activity).apply {
            text = "Perbarui aplikasi untuk menikmati fitur terbaru, peningkatan performa, dan perbaikan bug."
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            setTypeface(tf, Typeface.NORMAL)
            setLineSpacing(3 * d, 1.2f)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = (14 * d).toInt()
                bottomMargin = (24 * d).toInt()
            }
        }
        contentCol.addView(tvDesc)

        val progressBox = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding((14 * d).toInt(), (12 * d).toInt(), (14 * d).toInt(), (12 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = (16 * d).toInt()
            }
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#111318"))
                cornerRadius = 14 * d
                setStroke(maxOf(1, (1 * d).toInt()), Color.parseColor("#111318"))
            }
        }
        val tvProgressStatus = TextView(activity).apply {
            text = "Mengunduh... 0%"
            setTextColor(Color.parseColor("#38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTypeface(tf, Typeface.NORMAL)
        }
        val progressBar = ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (7 * d).toInt()).apply {
                topMargin = (8 * d).toInt()
            }
        }
        progressBox.addView(tvProgressStatus)
        progressBox.addView(progressBar)
        contentCol.addView(progressBox)

        val tvChangelogLink = TextView(activity).apply {
            text = "Lihat Perubahan"
            setTextColor(Color.parseColor("#38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(tf, Typeface.NORMAL)
            gravity = Gravity.CENTER
            setPadding(0, (6 * d).toInt(), 0, (6 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = (14 * d).toInt()
            }
            visibility = if (hasChangelogContent(info)) View.VISIBLE else View.GONE
            setOnClickListener { showChangelogSheet(activity, info, tf, d) }
        }
        contentCol.addView(tvChangelogLink)

        val btnPrimary = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (52 * d).toInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2563EB"))
                cornerRadius = 14 * d
            }
        }
        val bIcSz = (18 * d).toInt()
        val ivBtnIcon = ImageView(activity).apply {
            layoutParams = LinearLayout.LayoutParams(bIcSz, bIcSz).apply { rightMargin = (8 * d).toInt() }
            setImageDrawable(createDownloadArrowDrawable())
            setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
        }
        val tvBtnLabel = TextView(activity).apply {
            text = "Update Sekarang"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(tf, Typeface.NORMAL)
        }
        btnPrimary.addView(ivBtnIcon)
        btnPrimary.addView(tvBtnLabel)
        contentCol.addView(btnPrimary)

        val btnLater = TextView(activity).apply {
            text = "Nanti Saja"
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setTypeface(tf, Typeface.NORMAL)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (42 * d).toInt()).apply {
                topMargin = (8 * d).toInt()
            }
            visibility = if (canClose) View.VISIBLE else View.GONE
            setOnClickListener { if (canClose) dialog.dismiss() }
        }
        contentCol.addView(btnLater)

        btnPrimary.setOnClickListener {
            if (info.linkup.isEmpty()) {
                DongflixToast.show(activity, "Tautan pembaruan belum tersedia")
                return@setOnClickListener
            }
            if (info.directUpdate) {
                openExternalLink(activity, info.linkup)
                if (canClose) dialog.dismiss()
                return@setOnClickListener
            }
            val cachedFile = lastDownloadedApkFile
            if (cachedFile != null && cachedFile.exists() && cachedFile.length() > 1024L &&
                info.version == lastDownloadedVersion
            ) {
                progressBox.visibility = View.VISIBLE
                progressBar.progress = 100
                tvProgressStatus.text = "Membuka pemasangan..."
                installApkInApp(activity, cachedFile)
                return@setOnClickListener
            }
            startInAppApkDownload(
                activity, dialog, info, btnPrimary, tvBtnLabel, btnLater,
                progressBox, progressBar, tvProgressStatus, tf
            )
        }

        screenRoot.addView(contentCol)
        dialog.setContentView(screenRoot)
        dialog.window?.let { win ->
            win.setBackgroundDrawable(ColorDrawable(Color.parseColor("#0B0C10")))
            win.setFormat(PixelFormat.TRANSLUCENT)
            win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                win.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
                win.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                win.statusBarColor = Color.TRANSPARENT
                win.navigationBarColor = Color.parseColor("#0B0C10")
            }
        }
        activeDialog = dialog
        dialog.show()
    }

    private fun showChangelogSheet(activity: Activity, info: UpdateInfo, tf: Typeface, d: Float) {
        activeChangelogDialog?.let {
            try { if (it.isShowing) it.dismiss() } catch (_: Exception) {}
            activeChangelogDialog = null
        }
        val sheet = Dialog(activity)
        sheet.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((18 * d).toInt(), (18 * d).toInt(), (18 * d).toInt(), (16 * d).toInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#111318"))
                cornerRadius = 20 * d
                setStroke(maxOf(1, (1 * d).toInt()), Color.parseColor("#111318"))
            }
        }

        val tvTitle = TextView(activity).apply {
            text = "Perubahan v${info.version}"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setTypeface(tf, Typeface.NORMAL)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = (12 * d).toInt()
            }
        }
        root.addView(tvTitle)

        val maxH = minOf((300 * d).toInt(), activity.resources.displayMetrics.heightPixels / 2)
        val scroll = ScrollView(activity).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, maxH)
        }
        val listBox = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        for (item in parseUpdateBullets(info.updateRaw)) {
            val row = TextView(activity).apply {
                text = "• $item"
                setTextColor(Color.parseColor("#E2E8F0"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTypeface(tf, Typeface.NORMAL)
                setLineSpacing(2 * d, 1.15f)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = (9 * d).toInt()
                }
            }
            listBox.addView(row)
        }
        scroll.addView(listBox)
        root.addView(scroll)

        val btnDone = TextView(activity).apply {
            text = "Tutup"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setTypeface(tf, Typeface.NORMAL)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (42 * d).toInt()).apply {
                topMargin = (14 * d).toInt()
            }
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2563EB"))
                cornerRadius = 100f
            }
            setOnClickListener { sheet.dismiss() }
        }
        root.addView(btnDone)

        sheet.setContentView(root)
        sheet.window?.let { win ->
            win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            win.setFormat(PixelFormat.TRANSLUCENT)
            val screenW = activity.resources.displayMetrics.widthPixels
            win.setLayout(minOf((365 * d).toInt(), screenW - (24 * d).toInt()), ViewGroup.LayoutParams.WRAP_CONTENT)
            win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            win.setDimAmount(0.7f)
        }
        activeChangelogDialog = sheet
        sheet.show()
    }

    private fun openExternalLink(activity: Activity, url: String) {
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            DongflixToast.show(activity, "Gagal membuka browser")
        }
    }

    private fun startInAppApkDownload(
        activity: Activity,
        dialog: Dialog,
        info: UpdateInfo,
        btnPrimary: View,
        tvBtnLabel: TextView,
        btnLater: TextView,
        progressBox: LinearLayout,
        progressBar: ProgressBar,
        tvProgressStatus: TextView,
        tf: Typeface
    ) {
        btnPrimary.isEnabled = false
        btnPrimary.alpha = 0.6f
        btnLater.isEnabled = false
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)
        progressBox.visibility = View.VISIBLE
        tvProgressStatus.text = "Menyiapkan unduhan... 0%"

        IO_EXECUTOR.execute {
            var conn: HttpURLConnection? = null
            var input: InputStream? = null
            var out: FileOutputStream? = null
            try {
                var dir = activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                if (dir == null) dir = activity.cacheDir
                if (!dir!!.exists()) dir.mkdirs()
                val safeVer = if (info.version.isEmpty()) "update" else info.version.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val apkFile = File(dir, "dongflix_$safeVer.apk")
                if (apkFile.exists()) apkFile.delete()

                conn = (URL(info.linkup).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 20000
                    readTimeout = 30000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Dongflix-InApp-Updater")
                }

                val code = conn.responseCode
                if (code !in 200..299) throw Exception("HTTP $code")

                val totalBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) conn.contentLengthLong else conn.contentLength.toLong()
                input = conn.inputStream
                out = FileOutputStream(apkFile)
                val buf = ByteArray(8192)
                var downloaded = 0L
                var lastPct = -1
                var read: Int
                while (input.read(buf).also { read = it } != -1) {
                    out.write(buf, 0, read)
                    downloaded += read
                    if (totalBytes > 0L) {
                        val pct = minOf(100L, (downloaded * 100L) / totalBytes).toInt()
                        if (pct != lastPct) {
                            lastPct = pct
                            val dlNow = downloaded
                            val totNow = totalBytes
                            MAIN_HANDLER.post {
                                progressBar.progress = pct
                                tvProgressStatus.text = String.format(
                                    Locale.US, "Mengunduh... %d%% (%.1f / %.1f MB)",
                                    pct, dlNow / (1024f * 1024f), totNow / (1024f * 1024f)
                                )
                            }
                        }
                    } else {
                        val dlNow = downloaded
                        MAIN_HANDLER.post {
                            tvProgressStatus.text = String.format(Locale.US, "Mengunduh... %.1f MB", dlNow / (1024f * 1024f))
                        }
                    }
                }
                out.flush()

                if (!apkFile.exists() || apkFile.length() < 1024L) {
                    throw Exception("Berkas APK tidak valid")
                }
                lastDownloadedApkFile = apkFile
                lastDownloadedVersion = info.version

                MAIN_HANDLER.post {
                    progressBar.progress = 100
                    tvProgressStatus.text = "Unduhan selesai. Membuka pemasangan..."
                    installApkInApp(activity, apkFile)
                    if (!info.closedl) {
                        dialog.setCancelable(true)
                        btnLater.isEnabled = true
                    }
                    btnPrimary.isEnabled = true
                    btnPrimary.alpha = 1f
                    tvBtnLabel.text = "Pasang Ulang"
                    tvBtnLabel.setTypeface(tf, Typeface.NORMAL)
                }
            } catch (ex: Exception) {
                MAIN_HANDLER.post {
                    tvProgressStatus.text = "Gagal: ${ex.message}"
                    btnPrimary.isEnabled = true
                    btnPrimary.alpha = 1f
                    tvBtnLabel.text = "Coba Lagi"
                    tvBtnLabel.setTypeface(tf, Typeface.NORMAL)
                    if (!info.closedl) {
                        dialog.setCancelable(true)
                        btnLater.isEnabled = true
                    }
                    DongflixToast.show(activity, "Unduhan gagal")
                }
            } finally {
                try { out?.close() } catch (_: Exception) {}
                try { input?.close() } catch (_: Exception) {}
                try { conn?.disconnect() } catch (_: Exception) {}
            }
        }
    }

    private fun installApkInApp(activity: Activity?, apkFile: File?) {
        if (activity == null || apkFile == null || !apkFile.exists()) {
            DongflixToast.show(activity, "Berkas APK tidak ditemukan")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.packageManager.canRequestPackageInstalls()) {
            DongflixToast.show(activity, "Aktifkan izin pasang lalu tekan Pasang Ulang")
            try {
                activity.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${activity.packageName}"))
                )
            } catch (_: Exception) {
            }
            return
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW)
            val apkUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", apkFile)
            } else {
                Uri.fromFile(apkFile)
            }
            intent.setDataAndType(apkUri, "application/vnd.android.package-archive")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            activity.startActivity(intent)
        } catch (e: Exception) {
            DongflixToast.show(activity, "Gagal membuka installer: ${e.message}")
        }
    }

    @JvmStatic
    fun dismissActiveDialog() {
        stopRocketAnimation()
        activeChangelogDialog?.let {
            try { if (it.isShowing) it.dismiss() } catch (_: Exception) {}
            activeChangelogDialog = null
        }
        activeDialog?.let {
            try { if (it.isShowing) it.dismiss() } catch (_: Exception) {}
            activeDialog = null
        }
    }
}
