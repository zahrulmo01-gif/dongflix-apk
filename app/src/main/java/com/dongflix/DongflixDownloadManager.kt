package com.dongflix

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.*
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.Future

class DongflixDownloadManager private constructor() {

    private val executor = Executors.newCachedThreadPool()
    private val gson = Gson()

    companion object {
        const val ACTION_DOWNLOAD_PROGRESS = "com.dongflix.ACTION_DOWNLOAD_PROGRESS"
        private const val PREFS_NAME = "dongflix_bg_downloads"
        private const val KEY_TASKS = "tasks_json"
        private const val CHANNEL_ID = "dongflix_downloads"

        @Volatile
        private var instance: DongflixDownloadManager? = null

        @JvmStatic
        @Synchronized
        fun getInstance(): DongflixDownloadManager {
            return instance ?: DongflixDownloadManager().also { instance = it }
        }

        @JvmStatic
        fun computeTaskId(title: String?, episode: String?): String {
            val safeTitle = if (title.isNullOrBlank()) "Donghua" else title.trim()
            val safeEp = if (episode.isNullOrBlank()) "Episode" else episode.trim()
            return kotlin.math.abs("${safeTitle}_$safeEp".hashCode()).toString()
        }
    }

    @Synchronized
    fun getTaskById(context: Context?, taskId: String?): HashMap<String, Any>? {
        if (context == null || taskId.isNullOrEmpty()) return null
        val tasks = getTasks(context)
        for (t in tasks) {
            if (taskId == t["id"]?.toString()) {
                return HashMap(t)
            }
        }
        return null
    }

    @Synchronized
    fun getTasks(context: Context?): MutableList<HashMap<String, Any>> {
        if (context == null) return ArrayList()
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_TASKS, "")
        if (raw.isNullOrBlank()) return ArrayList()
        return try {
            val type = object : TypeToken<MutableList<HashMap<String, Any>>>() {}.type
            gson.fromJson<MutableList<HashMap<String, Any>>>(raw, type) ?: ArrayList()
        } catch (_: Exception) {
            ArrayList()
        }
    }

    @Synchronized
    private fun saveTasks(context: Context?, list: List<HashMap<String, Any>>?) {
        if (context == null || list == null) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TASKS, gson.toJson(list))
            .apply()
    }

    @Synchronized
    fun removeTask(context: Context?, taskId: String?) {
        if (context == null || taskId.isNullOrEmpty()) return
        val current = getTasks(context)
        val next = ArrayList<HashMap<String, Any>>()
        for (item in current) {
            if (taskId != item["id"]?.toString()) {
                next.add(HashMap(item))
            }
        }
        saveTasks(context, next)
    }

    @JvmOverloads
    fun startDownload(
        context: Context?,
        title: String?,
        episode: String?,
        streamUrl: String?,
        slug: String? = "",
        referer: String? = "",
        cookie: String? = ""
    ) {
        if (context == null || streamUrl.isNullOrBlank()) return
        val appCtx = context.applicationContext
        val safeTitle = if (title.isNullOrBlank()) "Donghua" else title.trim()
        val safeEp = if (episode.isNullOrBlank()) "Episode" else episode.trim()
        val safeSlug = slug?.trim() ?: ""
        val cleanUrl = streamUrl.trim()
        val safeReferer = resolveReferer(cleanUrl, referer)
        val safeCookie = cookie?.trim() ?: ""
        val taskId = computeTaskId(safeTitle, safeEp)

        val existing = getTaskById(appCtx, taskId)
        if (existing != null) {
            val curStatus = existing["status"]?.toString()
            val existingPath = existing["file_path"]?.toString()
            if ("downloading" == curStatus) return
            if ("completed" == curStatus && existingPath != null &&
                File(existingPath).let { it.exists() && it.length() > 0L }
            ) {
                broadcastUpdate(appCtx, taskId, 100, "completed", safeSlug, safeTitle, safeEp)
                return
            }
        }

        var dir = appCtx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        if (dir == null) dir = appCtx.filesDir
        if (!dir.exists()) dir.mkdirs()

        var baseName = "${safeTitle}_$safeEp"
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .replace(Regex("_+"), "_")
        if (baseName.length > 64) baseName = baseName.substring(0, 64)
        val targetFile = File(dir, "$baseName.mp4")

        val task = HashMap<String, Any>().apply {
            put("id", taskId)
            put("slug", safeSlug)
            put("title", safeTitle)
            put("episode", safeEp)
            put("url", cleanUrl)
            put("file_path", targetFile.absolutePath)
            put("downloaded", 0L)
            put("total", 0L)
            put("progress", 0)
            put("status", "downloading")
        }

        upsertTask(appCtx, task)
        broadcastUpdate(appCtx, taskId, 0, "downloading", safeSlug, safeTitle, safeEp)
        startDownloadService(appCtx, "$safeTitle • $safeEp", 0)

        executor.execute {
            try {
                val lowerUrl = cleanUrl.lowercase(Locale.US)
                if (lowerUrl.contains(".m3u8")) {
                    downloadHlsToFile(appCtx, taskId, safeSlug, safeTitle, safeEp, cleanUrl, safeReferer, safeCookie, targetFile)
                } else {
                    downloadDirectFile(appCtx, taskId, safeSlug, safeTitle, safeEp, cleanUrl, safeReferer, safeCookie, targetFile)
                }

                if (!targetFile.exists() || targetFile.length() <= 1024L) {
                    throw Exception("File kosong atau tidak valid")
                }

                val fileLen = targetFile.length()
                updateTask(appCtx, taskId, fileLen, fileLen, 100, "completed")
                postSystemNotification(appCtx, taskId.hashCode(), "$safeTitle • $safeEp", 100, true)
                broadcastUpdate(appCtx, taskId, 100, "completed", safeSlug, safeTitle, safeEp)
            } catch (_: Exception) {
                try {
                    if (targetFile.exists()) targetFile.delete()
                } catch (_: Exception) {
                }
                updateTask(appCtx, taskId, 0L, 0L, 0, "failed")
                postSystemNotification(appCtx, taskId.hashCode(), "$safeTitle • $safeEp", 0, false)
                broadcastUpdate(appCtx, taskId, 0, "failed", safeSlug, safeTitle, safeEp)
            } finally {
                stopDownloadServiceIfIdle(appCtx)
            }
        }
    }

    private fun startDownloadService(appCtx: Context, title: String, pct: Int) {
        try {
            val svc = Intent(appCtx, DongflixDownloadService::class.java).apply {
                action = DongflixDownloadService.ACTION_START
                putExtra("title", title)
                putExtra("progress", pct)
            }
            ContextCompat.startForegroundService(appCtx, svc)
        } catch (_: Throwable) {
        }
    }

    private fun stopDownloadServiceIfIdle(appCtx: Context) {
        try {
            for (t in getTasks(appCtx)) {
                if ("downloading" == t["status"]?.toString()) return
            }
            val svc = Intent(appCtx, DongflixDownloadService::class.java).apply {
                action = DongflixDownloadService.ACTION_STOP
            }
            appCtx.startService(svc)
        } catch (_: Throwable) {
        }
    }

    private fun resolveReferer(url: String, referer: String?): String {
        if (!referer.isNullOrBlank()) return referer.trim()
        val lower = url.lowercase(Locale.US)
        return when {
            lower.contains("ok.ru") || lower.contains("odnoklassniki") || lower.contains("okcdn") -> "https://ok.ru/"
            lower.contains("dailymotion") || lower.contains("dmcdn") -> "https://geo.dailymotion.com/"
            lower.contains("rumble") -> "https://rumble.com/"
            lower.contains("odysee") || lower.contains("odycdn") -> "https://odysee.com/"
            else -> "https://dongflix.my.id/"
        }
    }

    private fun openStreamConnection(targetUrl: String, referer: String?, cookie: String?): HttpURLConnection {
        var current = targetUrl
        for (i in 0 until 6) {
            val url = URL(current)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 25000
                instanceFollowRedirects = false
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                )
                setRequestProperty("Accept", "*/*")
                setRequestProperty("Accept-Language", "id-ID,id;q=0.9,en-US;q=0.8,en;q=0.7")
                if (!referer.isNullOrEmpty()) {
                    setRequestProperty("Referer", referer)
                    try {
                        val rUri = Uri.parse(referer)
                        if (rUri.scheme != null && rUri.host != null) {
                            setRequestProperty("Origin", "${rUri.scheme}://${rUri.host}")
                        }
                    } catch (_: Exception) {
                    }
                }
                if (!cookie.isNullOrEmpty()) {
                    setRequestProperty("Cookie", cookie)
                }
            }

            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_MOVED_TEMP || code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_SEE_OTHER || code == 307 || code == 308
            ) {
                var loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrEmpty()) break
                if (loc.startsWith("//")) loc = "https:$loc"
                else if (loc.startsWith("/")) loc = "${url.protocol}://${url.host}$loc"
                current = loc
                continue
            }
            return conn
        }
        throw Exception("Terlalu banyak redirect")
    }

    private fun downloadDirectFile(
        appCtx: Context,
        taskId: String,
        safeSlug: String,
        safeTitle: String,
        safeEp: String,
        targetUrl: String,
        referer: String,
        cookie: String,
        targetFile: File
    ) {
        var conn: HttpURLConnection? = null
        var input: InputStream? = null
        var out: BufferedOutputStream? = null
        try {
            conn = openStreamConnection(targetUrl, referer, cookie)
            val code = conn.responseCode
            if (code !in 200..299) throw Exception("HTTP $code")

            val contentType = conn.contentType
            if (contentType != null && contentType.lowercase(Locale.US).contains("text/html")) {
                throw Exception("Respons berupa halaman HTML, bukan stream video")
            }

            val total = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) conn.contentLengthLong else conn.contentLength.toLong()
            input = BufferedInputStream(conn.inputStream, 64 * 1024)
            out = BufferedOutputStream(FileOutputStream(targetFile), 128 * 1024)

            val buf = ByteArray(64 * 1024)
            var downloaded = 0L
            var lastPct = -1
            var lastTime = 0L
            var n: Int

            while (input.read(buf).also { n = it } != -1) {
                out.write(buf, 0, n)
                downloaded += n

                val pct = if (total > 0L) {
                    minOf(99L, (downloaded * 100L) / total).toInt()
                } else {
                    minOf(95, (downloaded / (512 * 1024L)).toInt())
                }

                val now = System.currentTimeMillis()
                if (pct != lastPct && now - lastTime > 750L) {
                    lastPct = pct
                    lastTime = now
                    updateTask(appCtx, taskId, downloaded, total, pct, "downloading")
                    startDownloadService(appCtx, "$safeTitle • $safeEp", pct)
                    broadcastUpdate(appCtx, taskId, pct, "downloading", safeSlug, safeTitle, safeEp)
                }
            }
            out.flush()
        } finally {
            try { input?.close() } catch (_: Exception) {}
            try { out?.close() } catch (_: Exception) {}
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    private fun downloadHlsToFile(
        appCtx: Context,
        taskId: String,
        safeSlug: String,
        safeTitle: String,
        safeEp: String,
        playlistUrl: String,
        referer: String,
        cookie: String,
        targetFile: File
    ) {
        var activePlaylist = playlistUrl
        var segments = parseM3u8Segments(activePlaylist, referer, cookie)
        if (segments.isEmpty()) {
            throw Exception("Segmen HLS kosong atau terenkripsi/diblokir")
        }
        if (segments.size == 1 && segments[0].lowercase(Locale.US).contains(".m3u8")) {
            activePlaylist = segments[0]
            segments = parseM3u8Segments(activePlaylist, referer, cookie)
        }
        if (segments.isEmpty()) {
            throw Exception("Tidak ada segmen video yang bisa diunduh")
        }

        var out: BufferedOutputStream? = null
        val segPool = Executors.newFixedThreadPool(4)
        var totalBytes = 0L
        val totalSegs = segments.size
        var lastNotifyMs = 0L
        try {
            out = BufferedOutputStream(FileOutputStream(targetFile), 128 * 1024)
            val batchSize = 4
            var start = 0
            while (start < totalSegs) {
                val end = minOf(totalSegs, start + batchSize)
                val futures = ArrayList<Future<ByteArray?>>()
                for (i in start until end) {
                    val segUrl = segments[i]
                    futures.add(segPool.submit(Callable<ByteArray?> {
                        var sConn: HttpURLConnection? = null
                        var sIn: InputStream? = null
                        try {
                            sConn = openStreamConnection(segUrl, referer, cookie)
                            val sCode = sConn.responseCode
                            if (sCode !in 200..299) return@Callable null
                            sIn = sConn.inputStream
                            val baos = ByteArrayOutputStream(64 * 1024)
                            val buf = ByteArray(32 * 1024)
                            var n: Int
                            while (sIn.read(buf).also { n = it } != -1) {
                                baos.write(buf, 0, n)
                            }
                            baos.toByteArray()
                        } catch (_: Exception) {
                            null
                        } finally {
                            try { sIn?.close() } catch (_: Exception) {}
                            try { sConn?.disconnect() } catch (_: Exception) {}
                        }
                    }))
                }
                for (f in futures) {
                    try {
                        val data = f.get()
                        if (data != null && data.isNotEmpty()) {
                            out.write(data)
                            totalBytes += data.size
                        }
                    } catch (_: Exception) {
                    }
                }
                val pct = minOf(99, ((end * 100L) / totalSegs).toInt())
                val now = System.currentTimeMillis()
                if (now - lastNotifyMs > 750L || end == totalSegs) {
                    lastNotifyMs = now
                    updateTask(appCtx, taskId, totalBytes, 0L, pct, "downloading")
                    startDownloadService(appCtx, "$safeTitle • $safeEp", pct)
                    broadcastUpdate(appCtx, taskId, pct, "downloading", safeSlug, safeTitle, safeEp)
                }
                start += batchSize
            }
            out.flush()
        } finally {
            segPool.shutdownNow()
            try { out?.close() } catch (_: Exception) {}
        }
    }

    private fun parseM3u8Segments(m3u8Url: String, referer: String, cookie: String): List<String> {
        val list = ArrayList<String>()
        var conn: HttpURLConnection? = null
        var reader: BufferedReader? = null
        try {
            conn = openStreamConnection(m3u8Url, referer, cookie)
            val code = conn.responseCode
            if (code !in 200..299) throw Exception("HTTP $code")
            reader = BufferedReader(InputStreamReader(conn.inputStream, "UTF-8"))
            var line: String?
            var lastVariantOrSegment = ""
            while (reader.readLine().also { line = it } != null) {
                val trimmed = line!!.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
                val resolved = resolveUrl(m3u8Url, trimmed)
                if (resolved.lowercase(Locale.US).contains(".m3u8")) {
                    lastVariantOrSegment = resolved
                } else {
                    list.add(resolved)
                }
            }
            if (list.isEmpty() && lastVariantOrSegment.isNotEmpty()) {
                list.add(lastVariantOrSegment)
            }
            return list
        } finally {
            try { reader?.close() } catch (_: Exception) {}
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    private fun resolveUrl(base: String, rel: String): String {
        if (rel.startsWith("http://") || rel.startsWith("https://")) return rel
        if (rel.startsWith("//")) return "https:$rel"
        return try {
            URL(URL(base), rel).toString()
        } catch (_: Exception) {
            rel
        }
    }

    @Synchronized
    private fun upsertTask(ctx: Context, item: HashMap<String, Any>) {
        val tasks = getTasks(ctx)
        val id = item["id"]?.toString()
        var replaced = false
        for (i in tasks.indices) {
            if (id == tasks[i]["id"]?.toString()) {
                tasks[i] = item
                replaced = true
                break
            }
        }
        if (!replaced) tasks.add(0, item)
        saveTasks(ctx, tasks)
    }

    @Synchronized
    private fun updateTask(ctx: Context, taskId: String, dl: Long, tot: Long, pct: Int, status: String) {
        val tasks = getTasks(ctx)
        for (t in tasks) {
            if (taskId == t["id"]?.toString()) {
                t["downloaded"] = dl
                t["total"] = tot
                t["progress"] = pct
                t["status"] = status
                break
            }
        }
        saveTasks(ctx, tasks)
    }

    private fun broadcastUpdate(
        ctx: Context,
        taskId: String,
        pct: Int,
        status: String,
        slug: String,
        title: String,
        ep: String
    ) {
        val i = Intent(ACTION_DOWNLOAD_PROGRESS).apply {
            setPackage(ctx.packageName)
            putExtra("task_id", taskId)
            putExtra("progress", pct)
            putExtra("status", status)
            putExtra("slug", slug)
            putExtra("title", title)
            putExtra("episode", ep)
        }
        ctx.sendBroadcast(i)
    }

    private fun postSystemNotification(ctx: Context, id: Int, label: String, pct: Int, done: Boolean) {
        try {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Unduhan Dongflix", NotificationManager.IMPORTANCE_LOW)
                )
            }
            val b = NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(if (done) android.R.drawable.stat_sys_download_done else android.R.drawable.stat_sys_download)
                .setContentTitle(if (done) "Unduhan Selesai" else "Mengunduh Video")
                .setContentText(if (done) "$label siap diputar offline" else String.format(Locale.US, "%s (%d%%)", label, pct))
                .setOnlyAlertOnce(true)
                .setOngoing(!done)
                .setAutoCancel(done)
            if (!done) b.setProgress(100, pct, false)
            nm.notify(id, b.build())
        } catch (_: Throwable) {
        }
    }
}
